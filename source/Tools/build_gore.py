"""Build of the SMB GORE Java parts for ZombieBuddy, official ZombieBuddy system only.

Usage (from anywhere):
  python -I source/Tools/build_gore.py --game-jar <42.22.2 projectzomboid.jar> --zombiebuddy-jar <ZombieBuddy.jar 2.3.4>
      --viewpoint-jar <Viewpoint.jar 0.1.7> --jdk <jdk-25.0.4 folder> [--out <new folder>]

- Compiles source/Development/java/src against the pinned 42.22.2 game JAR and ZombieBuddy 2.3.4, twice, requiring the
  same bytes. The tree of the repository is never written.
- Source gates: no typographic dash and no Java comment.
- JAR gates: only com/simbaproduz/gore/**; the ZombieBuddy package com.simbaproduz.gore holds only Main, GoreEntrada,
  GoreEncaixe and GorePatch classes; nothing the natural form forbids (java/lang/instrument, Instrumentation,
  ClassFileTransformer, g_instrumentation, retransformClasses, redefineClasses, addTransformer, java/lang/classfile,
  objectweb/asm, ClassWriter); no class of the SMB Runtime era (transformers, Runtime module).
- Table proof (source/Development/java/mesa): every @Patch matches exactly the intended game method by the ZombieBuddy
  matcher on 42.22.2; the entry check of methods and fields passes on client and server.
- The GORE3D layer (source/Development/gore3d/src, media/java/client/SMB_GORE3D.jar) is compiled twice against the pinned
  game, ZombieBuddy, Viewpoint 0.1.7 and the new SMB_GORE.jar, requiring the same bytes; same forbidden scan; table proof:
  every layer @Patch matches exactly one Viewpoint 0.1.7 method by the same matcher.
- At the end both JARs are compared with the ones in Contents/.
"""
import argparse
import hashlib
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "source" / "Development" / "java" / "src"
MESA = ROOT / "source" / "Development" / "java" / "mesa" / "com" / "simbaproduz" / "gore" / "GoreEncaixeProva.java"
MESA_3D = ROOT / "source" / "Development" / "java" / "mesa" / "com" / "simbaproduz" / "gore" / "Gore3DProva.java"
CAMADA = ROOT / "source" / "Development" / "gore3d" / "src"
CONTENTS_JAR = ROOT / "Contents" / "mods" / "SMB_GORE" / "42" / "media" / "java" / "SMB_GORE.jar"
CONTENTS_JAR_3D = ROOT / "Contents" / "mods" / "SMB_GORE3D" / "42" / "media" / "java" / "client" / "SMB_GORE3D.jar"
GAME_PIN = "3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287"
ZOMBIEBUDDY_PIN = "EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2"
VIEWPOINT_PIN = "8D0D5A73227D3BA0724CAB076F621435EBAED8ED2C73BFAF7D32A90B0A249E1F"
DATE_3D = "2026-11-16T00:00:00Z"
PATCHES_3D = 19
PATCHES = 125
VERSAO = "0.3.0"
DATE = "2026-07-28T00:00:00Z"
FORBIDDEN = [b"java/lang/instrument", b"Instrumentation", b"ClassFileTransformer", b"g_instrumentation", b"retransformClasses",
             b"redefineClasses", b"addTransformer", b"java/lang/classfile", b"objectweb/asm", b"ClassWriter", b"smbruntime"]
GONE = ("GoreTransformador", "GoreTransformadorObjetos", "GoreRuntimeModule", "GoreLabAgent")

JDK = GAME = ZOMBIEBUDDY = VIEWPOINT = None


def sha(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def run(cmd: list, cwd: Path | None = None) -> str:
    result = subprocess.run([str(c) for c in cmd], cwd=cwd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if result.returncode != 0:
        raise SystemExit(f"failed ({result.returncode}): {' '.join(map(str, cmd))}\n{result.stdout}\n{result.stderr}")
    return result.stdout + result.stderr


def gates(tree: Path) -> None:
    for source in sorted(tree.rglob("*.java")) + [MESA, MESA_3D]:
        text = source.read_text(encoding="utf-8")
        if any(c in text for c in ("\u2014", "\u2013", "\u2015")):
            raise SystemExit(f"typographic dash in {source.name}")
        if "//" in text or "/*" in text or "*/" in text:
            raise SystemExit(f"Java comment gate rejected: {source}")


def build_once(label: str, out: Path, tree: Path, game_jar: Path, manifest: Path) -> Path:
    classes = out / label / "classes"
    classes.mkdir(parents=True)
    fontes = out / label / "fontes.txt"
    fontes.write_text("\n".join(str(p) for p in sorted(tree.rglob("*.java"))), encoding="utf-8")
    run([JDK / "javac.exe", "-encoding", "UTF-8", "--release", "25", "-Xlint:all,-restricted", "-Werror", "-classpath",
         f"{game_jar};{ZOMBIEBUDDY}", "-d", classes, f"@{fontes}"])
    jar = out / f"SMB_GORE.{label}.jar"
    run([JDK / "jar.exe", "--create", "--file", jar, "--manifest", manifest, f"--date={DATE}", "-C", classes, "."])
    return jar


def check_entries(jar: Path) -> list[str]:
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        found = []
        for name in names:
            if name.endswith(".class"):
                data = archive.read(name)
                found += [f"{name}: {f.decode()}" for f in FORBIDDEN if f in data]
    if found:
        raise SystemExit("the JAR uses what the natural form forbids:\n" + "\n".join(found))
    classes = [n for n in names if n.endswith(".class")]
    foreign = [n for n in classes if not n.startswith("com/simbaproduz/gore/")]
    if foreign:
        raise SystemExit(f"foreign classes in the JAR: {foreign}")
    probes = [n for n in classes if re.search(r"/[^/$]*(Probe|Prova|Test|Agent|Premain|Lab)[^/$]*(\$[^/]*)?\.class$", n)]
    if probes:
        raise SystemExit(f"probe classes in the JAR: {probes}")
    mains = [n for n in classes if n.endswith("/Main.class")]
    if mains != ["com/simbaproduz/gore/Main.class"]:
        raise SystemExit(f"ZombieBuddy entry outside com.simbaproduz.gore: {mains}")
    entry = sorted(n for n in classes if re.fullmatch(r"com/simbaproduz/gore/[^/]+\.class", n))
    strange = [n for n in entry if not re.match(r"(Main|GoreEntrada|GoreEncaixe|GorePatch[A-Za-z]+)[.$]", n.split("/")[-1])]
    if strange:
        raise SystemExit(f"only Main, GoreEntrada, GoreEncaixe and GorePatch classes may live in com.simbaproduz.gore: {strange}")
    patches = [n for n in entry if re.fullmatch(r"com/simbaproduz/gore/GorePatch[A-Za-z]+\.class", n)]
    if len(patches) != PATCHES:
        raise SystemExit(f"expected {PATCHES} @Patch classes, found {len(patches)}")
    for gone in GONE:
        if f"com/simbaproduz/gore/runtime/{gone}.class" in names:
            raise SystemExit(f"Runtime era class still in the JAR: {gone}")
    for required in ("GoreCorte", "GoreLua", "GoreNatural", "GoreCamada3D", "GoreVigia"):
        if f"com/simbaproduz/gore/runtime/{required}.class" not in names:
            raise SystemExit(f"JAR incomplete: {required}")
    return names


def build_camada(out: Path, gore_jar: Path) -> Path:
    tree = out / "camada-src"
    shutil.copytree(CAMADA, tree)
    gates(tree)
    feitos = []
    for label in ("camada-primary", "camada-repro"):
        classes = out / label / "classes"
        classes.mkdir(parents=True)
        fontes = out / label / "fontes.txt"
        fontes.write_text("\n".join(str(p) for p in sorted(tree.rglob("*.java"))), encoding="utf-8")
        run([JDK / "javac.exe", "-encoding", "UTF-8", "--release", "25", "-Xlint:all", "-Werror", "-classpath",
             f"{GAME};{ZOMBIEBUDDY};{VIEWPOINT};{gore_jar}", "-d", classes, f"@{fontes}"])
        jar = out / f"SMB_GORE3D.{label}.jar"
        run([JDK / "jar.exe", "--create", "--file", jar, f"--date={DATE_3D}", "-C", classes, "."])
        feitos.append(jar)
    if sha(feitos[0]) != sha(feitos[1]):
        raise SystemExit("SMB_GORE3D.jar is not byte-reproducible")
    jar = out / "SMB_GORE3D.jar"
    feitos[0].rename(jar)
    feitos[1].unlink()
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        found = [f"{n}: {f.decode()}" for n in names if n.endswith(".class") for f in FORBIDDEN if f in archive.read(n)]
    if found:
        raise SystemExit("the GORE3D JAR uses what the natural form forbids:\n" + "\n".join(found))
    foreign = [n for n in names if n.endswith(".class") and not re.fullmatch(r"com/simbaproduz/gore/vp/[^/]+\.class", n)]
    if foreign:
        raise SystemExit(f"GORE3D classes outside com.simbaproduz.gore.vp: {foreign}")
    for required in ("Main", "Ponte", "PegadaNoChao", "ArteDoChao"):
        if f"com/simbaproduz/gore/vp/{required}.class" not in names:
            raise SystemExit(f"GORE3D JAR incomplete: {required}")
    mesa = out / "mesa-3d-classes"
    mesa.mkdir()
    run([JDK / "javac.exe", "-encoding", "UTF-8", "--release", "25", "-Xlint:all", "-classpath",
         f"{gore_jar};{ZOMBIEBUDDY};{GAME}", "-d", mesa, MESA_3D])
    cmd = [str(JDK / "java.exe"), "-Xverify:all", "-classpath", f"{mesa};{gore_jar};{jar};{ZOMBIEBUDDY};{VIEWPOINT};{GAME}",
           "com.simbaproduz.gore.Gore3DProva", str(jar), str(PATCHES_3D)]
    result = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    (out / "mesa-3d-viewpoint-0.1.7.txt").write_text(result.stdout + result.stderr, encoding="utf-8")
    if result.returncode != 0 or "GORE3D_MESA_PASS" not in result.stdout:
        raise SystemExit(f"GORE3D table proof failed:\n{result.stdout}\n{result.stderr}")
    print("MESA 3D Viewpoint 0.1.7: PASS")
    print(f"JAR3D {jar} {sha(jar)} entries={len(names)}")
    return jar


def run_mesa(jar: Path, out: Path) -> None:
    mesa = out / "mesa-classes"
    mesa.mkdir()
    run([JDK / "javac.exe", "-encoding", "UTF-8", "--release", "25", "-Xlint:all", "-classpath",
         f"{jar};{ZOMBIEBUDDY};{GAME}", "-d", mesa, MESA])
    label = "42.22.2"
    cmd = [str(JDK / "java.exe"), "-Xverify:all", "-classpath", f"{mesa};{jar};{ZOMBIEBUDDY};{GAME}",
           "com.simbaproduz.gore.GoreEncaixeProva", label, str(PATCHES)]
    result = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    (out / f"mesa-{label}.txt").write_text(result.stdout + result.stderr, encoding="utf-8")
    if result.returncode != 0 or f"GORE_ENCAIXE_MESA_PASS build={label}" not in result.stdout:
        falhas = [l for l in result.stdout.splitlines() if "FALHOU" in l]
        raise SystemExit(f"@Patch table proof failed on {label}:\n" + "\n".join(falhas[:40]) + "\n" + result.stderr[-2000:])
    print(f"MESA {label}: PASS")


def main() -> int:
    global JDK, GAME, ZOMBIEBUDDY, VIEWPOINT
    parser = argparse.ArgumentParser()
    parser.add_argument("--game-jar", required=True)
    parser.add_argument("--zombiebuddy-jar", required=True)
    parser.add_argument("--viewpoint-jar", required=True)
    parser.add_argument("--jdk", required=True)
    parser.add_argument("--out", default=str(ROOT / "out"))
    args = parser.parse_args()
    JDK = Path(args.jdk) / "bin"
    GAME = Path(args.game_jar)
    ZOMBIEBUDDY = Path(args.zombiebuddy_jar)
    VIEWPOINT = Path(args.viewpoint_jar)
    out = Path(args.out)
    if out.exists():
        raise SystemExit(f"output folder already exists: {out}")
    if sha(GAME) != GAME_PIN:
        raise SystemExit("projectzomboid.jar is not the 42.22.2 build these JARs were made with")
    if sha(ZOMBIEBUDDY) != ZOMBIEBUDDY_PIN:
        raise SystemExit("ZombieBuddy.jar off its pin (2.3.4, EB79B987)")
    if sha(VIEWPOINT) != VIEWPOINT_PIN:
        raise SystemExit("Viewpoint.jar off its pin (0.1.7, 8D0D5A73)")
    out.mkdir(parents=True)
    tree = out / "src"
    shutil.copytree(SRC, tree)
    gates(tree)
    manifest = out / "MANIFEST.MF"
    manifest.write_bytes((f"Manifest-Version: 1.0\nImplementation-Title: SMB GORE\nImplementation-Version: {VERSAO}\n"
                          "Implementation-Vendor-Id: com.simbaproduz\n\n").encode("utf-8"))
    first = build_once("primary", out, tree, GAME, manifest)
    second = build_once("repro", out, tree, GAME, manifest)
    if sha(first) != sha(second):
        raise SystemExit("SMB_GORE.jar is not byte-reproducible")
    jar = out / "SMB_GORE.jar"
    first.rename(jar)
    second.unlink()
    names = check_entries(jar)
    print(f"JAR {jar} {sha(jar)} entries={len(names)}")
    run_mesa(jar, out)
    jar3d = build_camada(out, jar)
    print(f"BUILD_GORE_ZOMBIEBUDDY_PASS sha256={sha(jar)} gore3d={sha(jar3d)}")
    print(f"CONTENTS SMB_GORE.jar   {sha(CONTENTS_JAR)}")
    print(f"CONTENTS SMB_GORE3D.jar {sha(CONTENTS_JAR_3D)}")
    if sha(jar) != sha(CONTENTS_JAR) or sha(jar3d) != sha(CONTENTS_JAR_3D):
        raise SystemExit("the built JARs are NOT the same as the ones in Contents")
    print("SAME_AS_CONTENTS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
