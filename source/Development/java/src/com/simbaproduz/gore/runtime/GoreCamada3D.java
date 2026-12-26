package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL43;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.objects.IsoDeadBody;

public final class GoreCamada3D {
    static final Map<String, String> TEXTOS = Map.of(
            "model.vert", "00b45fed577a76c8631b0cd744b7d59e2dd1fcf459d2daf2cdd414c63ab1b30e",
            "model_gbuffer.frag", "a6856ca03394ee8bb5e24861693189fcbff53971859f1f5e1deb10708d08ea52",
            "model_shadow.frag", "986b23c8bccedcd871040305f2e37c66372ef97fb9584d91548efed9e82fbaad",
            "model_outline.frag", "fd5e4ab0c02e0d2eb20abe1c2bad062c59dcce5931ace1cfca07241d5caaa753",
            "floor_bake.frag", "446944a13401ad4d5df4327f0b4b6f0264539e3949ec5491a9f8ae8d34f88151");
    static final String BLOCOS_DO_MODELO = "layout(std430) readonly buffer ModelPalettes { vec4 uPalettes[]; };\n"
            + "layout(std430) readonly buffer ModelDraws { vec4 uDraws[]; };\n";
    static final int VERTICE_DO_PROGRAMA = 0;
    static final int FRAGMENTO_DO_PROGRAMA = 4;
    static final int[] ESTAGIOS = {GL20.GL_VERTEX_SHADER, 36488, 36487, 36313, GL20.GL_FRAGMENT_SHADER, 37305};
    static final String RELIGAR = "relink";
    static final int SSBO_PALETAS = 8;
    static final int SSBO_DESENHOS = 9;
    static final int SSBO_SEGURO_BYTES = 65536;
    static final String MARCA = "#define SMBGORE_3D 1\n";
    static final int UNIDADE = 41;
    static final int REGISTRO_DO_VIEWPOINT = 17;
    static final int ESTADO = 0;
    static final int CORTE = 1;
    static final int CENTRO = CORTE + GoreCorteLivre.CORTES_MAX;
    static final int OSSO_A = CENTRO + GoreCorteLivre.CORTES_MAX;
    static final int OSSO_B = OSSO_A + GoreCorteLivre.CORTES_MAX;
    static final int PERFIL = OSSO_B + GoreCorteLivre.CORTES_MAX;
    static final int OSSOS = PERFIL + GoreCorteLivre.CORTES_MAX * GoreMalha.PERFIL / 4;
    static final int BIND = OSSOS + 15;
    static final int FERIDAS = BIND + GoreCorteLivre.VAGAS * 4;
    static final int FERIDA = FERIDAS + 1;
    static final int FERIDA_DIR = FERIDA + 12;
    static final int FERIDA_INFO = FERIDA_DIR + 12;
    static final int FERIDA_EIXO = FERIDA_INFO + 12;
    static final int FERIDA_FORMA = FERIDA_EIXO + 12;
    static final int CELULA = FERIDA_FORMA + 12;
    static final int RAIO = CELULA + GorePreFratura.TEXELS;
    static final int RASGO = RAIO + (GoreCorteLivre.CORTES_MAX + 3) / 4;
    static final int TEXELS = RASGO + GoreCorteLivre.RASGO / 4;
    static final String ACESSO_VERTICE = "uniform samplerBuffer uGoreFicha;\nuniform int uGoreLigado;\n"
            + GoreCorteLivre.VARIAVEIS.replace("float smb", "out float smb").replace("vec2 smb", "out vec2 smb").replace("vec3 smb", "out vec3 smb")
                    .replace("vec4 smb", "out vec4 smb")
            + GoreCorteLivre.SOLTAS + GoreCorteLivre.EMPACOTAR + "flat out int smbFicha;\nflat out int smbDesenho;\nflat out int smbPaleta;\nint smbBase = 0;\n\n"
            + "float smbRaio(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + RAIO + " + c / 4)[c - (c / 4) * 4];\n}\n\n"
            + "vec4 smbEstado()\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + ESTADO + ");\n}\n\n"
            + "vec4 smbFeridas()\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDAS + ");\n}\n\n"
            + "vec4 smbCorte(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CORTE + " + c);\n}\n\n"
            + "vec4 smbCentro(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CENTRO + " + c);\n}\n\n"
            + "mat4 smbBind(int v)\n{\n\tint a = smbBase + " + BIND + " + v * 4;\n"
            + "\treturn transpose(mat4(texelFetch(uGoreFicha, a), texelFetch(uGoreFicha, a + 1), texelFetch(uGoreFicha, a + 2), "
            + "texelFetch(uGoreFicha, a + 3)));\n}\n\n"
            + "float smbOsso(float indice)\n{\n\tint o = int(indice);\n"
            + "\treturn texelFetch(uGoreFicha, smbBase + " + OSSOS + " + o / 4)[o - (o / 4) * 4];\n}\n\n"
            + "float smbOssoDoVertice(int i)\n{\n\treturn aBones[i];\n}\n\n"
            + "float smbPesoDoVertice(int i)\n{\n\treturn aWeights[i];\n}\n\n"
            + "vec3 smbVertice()\n{\n\treturn aPos;\n}\n\n"
            + "vec4 smbCelula(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CELULA + " + i);\n}\n\n" + GoreCorteLivre.CELULA_FUNCOES;
    static final String VERTICE = MARCA + ACESSO_VERTICE
            + "vec4 smbGoreVertice(int desenho, int paleta, mat4 modelo, vec4 smbP)\n{\n"
            + "\tsmbDesenho = desenho;\n\tsmbPaleta = paleta;\n"
            + "\tsmbLado = 0.0;\n\tsmbMembro = 0.0;\n\tsmbAtivo = 0.0;\n\tsmbCorpo = 0.0;\n\tsmbCorteN = 0.0;\n\tsmbPos = aPos;\n" + GoreCorteLivre.LADOS_ZERADOS
            + "\tsmbOlho = vec4(0.0, 0.0, 1.0, 0.0);\n\tsmbNormal = vec3(0.0, 1.0, 0.0);\n\tsmbFicha = -1;\n"
            + "\tsmbTangente = vec3(1.0, 0.0, 0.0);\n\tsmbBitangente = vec3(0.0, 0.0, 1.0);\n\tsmbVista = vec4(0.0, 0.0, 1.0, -1.0);\n"
            + "\tsmbEixoX = vec3(1.0, 0.0, 0.0);\n\tsmbEixoY = vec3(0.0, 1.0, 0.0);\n\tsmbEixoZ = vec3(0.0, 0.0, 1.0);\n"
            + "\tsmbCelVert = -1.0;\n\tsmbCelRegiao = 0.0;\n\tsmbCelPos = aPos;\n"
            + "\tif (uGoreLigado == 0)\n\t\treturn smbP;\n"
            + "\tint smbCabeca = int(texelFetch(uGoreFicha, desenho).x) - 1;\n"
            + "\tif (smbCabeca < 0)\n\t\treturn smbP;\n"
            + "\tsmbBase = smbCabeca;\n\tsmbFicha = smbCabeca;\n"
            + GoreCorteLivre.VERTICE_MEMBRO + GoreCorteLivre.CELULA_VERTICE
            + "\tif (smbCorpo > 0.5)\n\t{\n"
            + "\t\tint smbAt = (paleta + int(smbCentro(smbMelhor).w + 0.5)) * 3;\n"
            + "\t\tmat4 smbM = modelo * transpose(mat4(uPalettes[smbAt], uPalettes[smbAt + 1], "
            + "uPalettes[smbAt + 2], vec4(0.0, 0.0, 0.0, 1.0)));\n"
            + "\t\tsmbOlho = vec4((inverse(smbM) * vec4(uEye, 1.0)).xyz, 1.0);\n"
            + "\t\tsmbNormal = normalize(mat3(smbM) * smbPlano.xyz) * (abs(smbEstado().y - 1.0 - smbCorteN) < 0.5 ? -1.0 : 1.0);\n"
            + "\t\tvec3 smbU = normalize(cross(smbPlano.xyz, abs(smbPlano.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));\n"
            + "\t\tsmbTangente = normalize(mat3(smbM) * smbU);\n\t\tsmbBitangente = normalize(mat3(smbM) * cross(smbPlano.xyz, smbU));\n"
            + "\t\tsmbEixoX = normalize(mat3(smbM)[0]);\n\t\tsmbEixoY = normalize(mat3(smbM)[1]);\n\t\tsmbEixoZ = normalize(mat3(smbM)[2]);\n"
            + "\t\tfloat smbVT = smbOsso(smbCentro(smbMelhor).w);\n"
            + "\t\tfor (int smbJ = 0; smbJ < 4; smbJ++)\n\t\t{\n"
            + "\t\t\tfloat smbVJ = smbOsso(smbOssoDoVertice(smbJ));\n"
            + "\t\t\tif (smbVT < 0.5 && smbVJ > 0.5 && smbPesoDoVertice(smbJ) > 0.0)\n\t\t\t\tsmbVT = smbVJ;\n\t\t}\n"
            + "\t\tif (smbLado > 0.0 && (smbMembro >= 0.5 || smbEstado().z < 0.5) && (smbVT > 0.5 || smbEstado().z < 0.5))\n\t\t{\n"
            + "\t\t\tint smbVagaT = smbVT > 0.5 ? int(smbVT + 0.5) - int((smbVT - 0.5) / 32.0) * 32 - 1 : -1;\n"
            + "\t\t\tsmbPos = smbPos - smbPlano.xyz * (dot(smbPos, smbPlano.xyz) - smbPlano.w);\n"
            + "\t\t\tvec4 smbQ = smbVagaT < 0 ? vec4(smbPos, 1.0) : inverse(smbBind(smbVagaT)) * vec4(smbPos, 1.0);\n"
            + "\t\t\tsmbP = vec4(dot(uPalettes[smbAt], smbQ), dot(uPalettes[smbAt + 1], smbQ), "
            + "dot(uPalettes[smbAt + 2], smbQ), 1.0);\n\t\t}\n\t}\n"
            + "\telse if (smbFeridas().x > 0.5)\n\t{\n"
            + "\t\tint smbForte = 0;\n\t\tfloat smbPesoForte = -1.0;\n"
            + "\t\tfor (int smbJ = 0; smbJ < 4; smbJ++)\n\t\t{\n"
            + "\t\t\tif (aWeights[smbJ] > smbPesoForte)\n\t\t\t{\n"
            + "\t\t\t\tsmbPesoForte = aWeights[smbJ];\n\t\t\t\tsmbForte = int(aBones[smbJ] + 0.5);\n\t\t\t}\n\t\t}\n"
            + "\t\tint smbAtF = (paleta + smbForte) * 3;\n"
            + "\t\tmat4 smbMF = modelo * transpose(mat4(uPalettes[smbAtF], uPalettes[smbAtF + 1], "
            + "uPalettes[smbAtF + 2], vec4(0.0, 0.0, 0.0, 1.0)));\n"
            + "\t\tsmbOlho = vec4((inverse(smbMF) * vec4(uEye, 1.0)).xyz, 1.0);\n"
            + "\t\tsmbEixoX = normalize(mat3(smbMF)[0]);\n\t\tsmbEixoY = normalize(mat3(smbMF)[1]);\n\t\tsmbEixoZ = normalize(mat3(smbMF)[2]);\n\t}\n\treturn smbP;\n}\n\n";
    static final String ACESSO_FRAGMENTO = "uniform samplerBuffer uGoreFicha;\n"
            + GoreCorteLivre.VARIAVEIS.replace("float smb", "in float smb").replace("vec2 smb", "in vec2 smb").replace("vec3 smb", "in vec3 smb")
            .replace("vec4 smb", "in vec4 smb")
            + GoreCorteLivre.SOLTAS + GoreCorteLivre.DESEMPACOTAR + "flat in int smbFicha;\nflat in int smbDesenho;\nflat in int smbPaleta;\nint smbBase = 0;\n\n"
            + BLOCOS_DO_MODELO + "\n"
            + "vec4 smbEstado()\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + ESTADO + ");\n}\n\n"
            + "vec4 smbCorte(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CORTE + " + c);\n}\n\n"
            + "vec4 smbCentro(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CENTRO + " + c);\n}\n\n"
            + "mat4 smbMatrizDoCorte(int c)\n{\n\tint r = smbDesenho * " + REGISTRO_DO_VIEWPOINT + ";\n"
            + "\tint at = (smbPaleta + int(smbCentro(c).w + 0.5)) * 3;\n"
            + "\tmat4 modelo = mat4(uDraws[r], uDraws[r + 1], uDraws[r + 2], uDraws[r + 3]);\n"
            + "\treturn modelo * transpose(mat4(uPalettes[at], uPalettes[at + 1], uPalettes[at + 2], "
            + "vec4(0.0, 0.0, 0.0, 1.0)));\n}\n\n"
            + "vec4 smbOssoA(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + OSSO_A + " + c);\n}\n\n"
            + "vec4 smbOssoB(int c)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + OSSO_B + " + c);\n}\n\n"
            + "float smbPerfil(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + PERFIL + " + i / 4)[i - (i / 4) * 4];\n}\n\n"
            + "float smbRasgo(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + RASGO + " + i / 4)[i - (i / 4) * 4];\n}\n\n"
            + "vec4 smbFeridas()\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDAS + ");\n}\n\n"
            + "vec4 smbFerida(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDA + " + i);\n}\n\n"
            + "vec4 smbFeridaDir(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDA_DIR + " + i);\n}\n\n"
            + "vec4 smbFeridaInfo(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDA_INFO + " + i);\n}\n\n"
            + "vec4 smbFeridaEixo(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDA_EIXO + " + i);\n}\n\n"
            + "vec4 smbFeridaForma(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + FERIDA_FORMA + " + i);\n}\n\n"
            + "vec4 smbCelula(int i)\n{\n\treturn texelFetch(uGoreFicha, smbBase + " + CELULA + " + i);\n}\n\n" + GoreCorteLivre.CELULA_FUNCOES;
    static final String FRAGMENTO = MARCA + ACESSO_FRAGMENTO + GoreCorteLivre.SUMIR + GoreCorteLivre.MARCAS + GoreCorteLivre.COMUM_FRAGMENTO
            + "bool smbGoreTampaSolida()\n{\n\tif (smbFicha < 0 || !smbSumir())\n\t\treturn false;\n\tsmbBase = smbFicha;\n\tsmbDesempacotar();\n"
            + "\tvec4 smbPl = smbCorte(int(smbCorteN + 0.5));\n\treturn abs(dot(smbPos, smbPl.xyz) - smbPl.w) <= 1.0e-4;\n}\n\n"
            + "void smbGoreFragmento(vec3 face, inout vec4 albedo, inout vec3 normal)\n{\n"
            + "\tif (smbFicha < 0)\n\t\treturn;\n"
            + "\tsmbBase = smbFicha;\n\tsmbDesempacotar();\n"
            + "\tbool smbFora = !seenFromBehind(normalize(vNormal), face, vPos, uEye);\n"
            + GoreCorteLivre.PEDACO_COMECO
            + "\t\tif (!smbFora)\n\t\t{\n\t\t\talbedo.rgb = smbCarneDoPedaco(smbCelPos);\n\t\t\talbedo.a = roughnessMaterial(smbAspero);\n\t\t\treturn;\n\t\t}\n"
            + GoreCorteLivre.PEDACO_FRENTE
            + "\tsmbModo = smbFeridas().z > 0.5 ? 1.0 : 0.0;\n"
            + "\tif (smbSumir())\n\t{\n"
            + "\t\tif (smbAtivo < 0.5 || smbCorpo < 0.5 || smbFora && abs(dot(smbPos, smbCorte(int(smbCorteN + 0.5)).xyz) - smbCorte(int(smbCorteN + 0.5)).w) > 1.0e-4)\n\t\t\tdiscard;\n"
            + "\t\tint smbR = smbRolha();\n\t\tif (smbR < 0)\n\t\t\tdiscard;\n"
            + "\t\talbedo.rgb = smbTampaDaMalha(smbR, albedo.rgb);\n\t\tnormal.xyz = smbNormalDaTampa();\n\t\talbedo.a = roughnessMaterial(smbAspero);\n"
            + "\t\treturn;\n\t}\n"
            + "\tif (smbAtivo > 0.5)\n\t{\n"
            + "\t\tint smbC = int(smbCorteN + 0.5);\n"
            + "\t\tif (!smbFora && smbCorpo > 0.5)\n\t\t{\n"
            + "\t\t\tsmbC = smbEscolherTampa(smbC);\n"
            + "\t\t\talbedo.rgb = smbTampaDaMalha(smbC, albedo.rgb);\n\t\t\tnormal.xyz = smbNormalDaTampa();\n\t\t\talbedo.a = roughnessMaterial(smbAspero);\n"
            + "\t\t\treturn;\n\t\t}\n"
            + "\t\tif (!smbFora)\n\t\t\tdiscard;\n"
            + GoreCorteLivre.RASGO_NA_FRENTE
            + "\t\telse if (smbMembro > 0.5 && smbFeridas().z < 0.5)\n\t\t\tsmbSangue = smbBorda(smbC);\n\t}\n"
            + "\tif (smbFeridas().x > 0.5 && smbFeridas().y > 0.5 && !smbCelAtiva() && (smbAtivo < 0.5 || smbFora))\n\t{\n"
            + "\t\tsmbFerir();\n\t\tif (smbBuraco > 0.5)\n\t\t\tdiscard;\n\t}\n"
            + "\talbedo.rgb = mix(albedo.rgb, albedo.rgb * vec3(0.45, 0.10, 0.09), smbSangue);\n"
            + "\talbedo.rgb *= mix(1.0, " + GoreCorteLivre.DENTRO_DA_ROUPA + ", smbDentro);\n"
            + "\tif (smbMarca.a > 0.0)\n\t\talbedo.rgb = mix(albedo.rgb, smbMarca.rgb, smbMarca.a);\n"
            + "\tif (smbEnsopado > 0.0)\n\t\talbedo.rgb = mix(albedo.rgb, albedo.rgb * vec3(0.30, 0.08, 0.07), smbEnsopado);\n"
            + "\tif (smbSangue > 0.05)\n\t\talbedo.a = roughnessMaterial(mix(0.9, 0.22, smbSangue));\n"
            + "\tif (smbMarca.a > 0.05)\n\t\tnormal.xyz = smbNormalDaMarca(normal.xyz);\n"
            + "\tif (smbMarca.a > 0.05 && smbAspero >= 0.0)\n\t\talbedo.a = roughnessMaterial(mix(0.9, smbAspero, smbMarca.a));\n}\n\n";
    static final String SO_O_CORTE = MARCA + GoreCorteLivre.LADOS.replace("float smb", "in float smb").replace("vec2 smb", "in vec2 smb")
            .replace("vec3 smb", "in vec3 smb").replace("vec4 smb", "in vec4 smb") + "in vec4 smbPacoteB;\nflat in int smbFicha;\n"
            + GoreCorteLivre.SUMIR;
    static final String DESCARTE = "  if (smbFicha >= 0 && (smbSumir() || smbPacoteB.y > 0.0)) discard;\n";
    static final String CHAO = MARCA + "float smbGoreMolhado() {\n"
            + "  return vFamily == FAMILY_DECAL && vTint.g <= 0.0 && vTint.b > 0.0 ? mix(1.0, " + GoreCorChao.RUGOSO_MOLHADO
            + ", clamp(vTint.b / " + GoreCorChao.AZUL_DO_MOLHADO + ", 0.0, 1.0)) : 1.0;\n}\n";
    static final String[][] ANCORAS = {
        {"model.vert", "out vec2 vUv;\n", VERTICE + "out vec2 vUv;\n"},
        {"model.vert", "  vec4 stand = uDraws[record + STAND];\n",
            "  p = smbGoreVertice(record / RECORD, palette, model, p);\n  smbEmpacotar();\n  vec4 stand = uDraws[record + STAND];\n"},
        {"model_gbuffer.frag", "#include \"lib/face_side.glsl\"\n", "#include \"lib/face_side.glsl\"\n" + FRAGMENTO},
        {"model_gbuffer.frag", "  if (uWireframe == 0 && cut) discard;\n", "  if (uWireframe == 0 && cut && !smbGoreTampaSolida()) discard;\n"},
        {"model_gbuffer.frag", "  gNormal = gNormalPack(n, vLight.a >= 1.0 ? 1.0 : 0.0);\n",
            "  smbGoreFragmento(face, gAlbedo, n);\n  gNormal = gNormalPack(n, vLight.a >= 1.0 ? 1.0 : 0.0);\n"},
        {"model_shadow.frag", "#include \"lib/fade.glsl\"\n", "#include \"lib/fade.glsl\"\n" + SO_O_CORTE},
        {"model_shadow.frag", "  fadeDither();\n", "  fadeDither();\n" + DESCARTE},
        {"model_outline.frag", "out vec4 fragColor;\n", "out vec4 fragColor;\n" + SO_O_CORTE},
        {"model_outline.frag", "void main() {\n", "void main() {\n" + DESCARTE},
        {"floor_bake.frag", "#include \"lib/floor_materials.glsl\"\n", "#include \"lib/floor_materials.glsl\"\n" + CHAO},
        {"floor_bake.frag", "    fragMaterial = vec4(kinds.rgb, sum.a);\n",
            "    fragMaterial = vec4(kinds.rgb * vec3(smbGoreMolhado(), 1.0, 1.0), sum.a);\n"}};
    static final String[][] PROGRAMAS = {{"model.vert", null, null, null, "model_gbuffer.frag", null},
        {"model.vert", null, null, null, "model_shadow.frag", null}, {"model.vert", null, null, null, "model_outline.frag", null},
        {"model.vert", null, null, null, "model_glass.frag", null}, {"model.vert", null, null, "glass_flow.geom", "glass_flow.frag", null},
        {"model.vert", null, null, null, "vehicle_gbuffer.frag", null}, {"model.vert", null, null, null, "vehicle_shadow.frag", null},
        {"model.vert", null, null, null, "vehicle_glass.frag", null}, {"floor_bake.vert", null, null, null, "floor_bake.frag", null}};
    static final Set<String> COM_A_FICHA = Set.of("model_gbuffer.frag", "model_shadow.frag", "model_outline.frag");
    static final int CABECALHO_INICIAL = 1024;
    static final int BLOCOS_INICIAIS = 32;
    static final int QUADROS_SEM_USO = 120;
    static final int VARRER_A_CADA = 64;
    static final int FAIXAS_MAXIMAS = 48;
    private static final ThreadLocal<Boolean> CONFERINDO = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<int[]> INICIO = ThreadLocal.withInitial(() -> new int[] {-1});
    private static final Map<Object, Object[]> DONOS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Map<Object, List<Bloco>> BLOCOS = new IdentityHashMap<>();
    private static final Set<Integer> LIGADOS = ConcurrentHashMap.newKeySet();
    private static final FloatBuffer POSICAO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer DIRECAO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer INFO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer EIXO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FORMA = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final float[] ZEROS_DO_BLOCO = new float[TEXELS * 4];
    private static volatile int estado;
    private static volatile boolean provado;
    private static volatile String motivo = "";
    private static volatile String tipo = "";
    private static volatile Field cena;
    private static volatile Field modelos;
    private static volatile Field malhas;
    private static volatile Field instancias;
    private static volatile Field paletas;
    private static volatile Field faces;
    private static volatile Field texturas;
    private static volatile Field conta;
    private static volatile Field valores;
    private static volatile Field paletasDosDesenhos;
    private static volatile Field camX;
    private static volatile Field camY;
    private static volatile Field camZ;
    private static volatile long pedacosGirados;
    static final int VALORES_POR_DESENHO = 68;
    private static FloatBuffer ficha = BufferUtils.createFloatBuffer((CABECALHO_INICIAL + BLOCOS_INICIAIS * TEXELS) * 4);
    private static int cabecalho = CABECALHO_INICIAL;
    private static int vagas = BLOCOS_INICIAIS;
    private static int proximaVaga;
    private static int[] livres = new int[BLOCOS_INICIAIS];
    private static int nLivres;
    private static float[] cabecas = new float[CABECALHO_INICIAL];
    private static int[] faixas = new int[FAIXAS_MAXIMAS * 2];
    private static int nFaixas;
    private static boolean tudo = true;
    private static long quadroAtual;
    private static int naGpu;
    private static int buffer;
    private static int textura;
    private static int vazio;
    private static volatile boolean aquecido;
    private static volatile boolean aquecidoNaCarga;
    private static volatile long aquecidosNaCarga;
    private static volatile long aquecidosNo3d;
    private static volatile long quadrosDeAquecer;
    private static volatile long maiorQuadroDeAquecerNs;
    private static volatile long aquecerNaCargaNs;
    private static volatile long aquecerNo3dNs;
    private static volatile long maiorProgramaNo3dNs;
    private static volatile long injetados;
    private static volatile long quadros;
    private static volatile long desenhosComGore;
    private static volatile long blocosEscritos;
    private static volatile long idadesEscritas;
    private static volatile long blocosVivos;
    private static volatile long blocosSoltos;
    private static volatile long texelsSubidos;
    private static volatile long subidas;
    private static volatile long realocacoes;
    private static volatile long quadrosSemSubida;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static volatile boolean chave = true;
    private static boolean chaveAplicada = true;
    private static volatile int[] releituraModelo = {0, 0, 0, 0};
    private static volatile int[] releituraChao = {0, 0, 0, 0};
    private static volatile Field programas;
    private static volatile Field caminhosDoPrograma;
    private static volatile Field nomeDoPrograma;
    private static volatile Field fonteDoPrograma;
    private static volatile Method idDoPrograma;
    private static volatile Method religarPrograma;
    private static volatile Method idDoLigado;
    private static int seguro;
    private static volatile Object desenhosDaCena;

    static final class Bloco {
        final ModelMesh malha;
        int vaga;
        int cabeca;
        long usado;
        boolean escrito;
        boolean jovem;
        boolean semFaces;
        Object conjunto;
        Object feridas;
        Object base;
        Object vb;
        Object celulas;
        boolean naTextura;
        int tipo;
        float corpo;

        Bloco(ModelMesh malha) {
            this.malha = malha;
        }
    }

    private GoreCamada3D() {
    }

    static String releitura() {
        int[] m = releituraModelo;
        int[] f = releituraChao;
        return "camada3d_programas_de_modelo=" + m[0] + " camada3d_com_a_ficha=" + m[1] + " camada3d_religados=" + m[2]
                + " camada3d_sem_a_ficha_depois=" + m[3] + " camada3d_chao=" + f[0] + " camada3d_chao_com_a_camada=" + f[1]
                + " camada3d_chao_religado=" + f[2] + " camada3d_chao_sem_a_camada_depois=" + f[3];
    }

    static final int[][] LIMITES = {{0x8B4B, 0}, {0x9122, 0}, {0x9123, 0}, {0x9124, 0}, {0x9125, 0}, {0x8B4A, 0}, {0x8B49, 0}, {0x8DDF, 0},
        {0x8872, 0}, {0x8B4C, 0}, {0x8B4D, 0}, {0x8C29, 0}, {0x8869, 0}, {0x8A30, 0}};
    static final String[] NOMES_DOS_LIMITES = {"varying_componentes", "vertice_saida_componentes", "geometria_entrada_componentes",
        "geometria_saida_componentes", "fragmento_entrada_componentes", "vertice_uniformes_componentes", "fragmento_uniformes_componentes",
        "geometria_uniformes_componentes", "fragmento_texturas", "vertice_texturas", "texturas_no_total", "geometria_texturas", "atributos",
        "bloco_uniforme_bytes"};
    private static volatile String limites = "";

    static String limitesDaPlaca() {
        StringBuilder s = new StringBuilder();
        s.append("placa=").append(String.valueOf(GL11.glGetString(GL11.GL_RENDERER)).replace(' ', '_'))
                .append(" glsl=").append(String.valueOf(GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION)).replace(' ', '_'));
        for (int i = 0; i < LIMITES.length; i++) {
            int valor = GL11.glGetInteger(LIMITES[i][0]);
            s.append(' ').append(NOMES_DOS_LIMITES[i]).append('=').append(GL11.glGetError() == GL11.GL_NO_ERROR ? Integer.toString(valor) : "sem_leitura");
        }
        return s.toString();
    }

    static String contagem() {
        return "camada3d=" + (estado == 1 ? "ligada" : estado < 0 ? "desligada" : "sem_viewpoint")
                + (motivo.isEmpty() ? "" : " camada3d_motivo=" + motivo) + (limites.isEmpty() ? "" : " camada3d_limites=" + limites.replace(' ', ',')) + " camada3d_chave=" + (chave ? "ligada" : "desligada")
                + " " + releitura() + " camada3d_injetados=" + injetados + " camada3d_quadros=" + quadros
                + " camada3d_desenhos_com_gore=" + desenhosComGore + " camada3d_pedacos_girados=" + pedacosGirados
                + " camada3d_programas_com_a_ficha=" + LIGADOS.size() + " camada3d_blocos_vivos=" + blocosVivos + " camada3d_blocos_escritos="
                + blocosEscritos + " camada3d_idades_escritas=" + idadesEscritas + " camada3d_blocos_soltos=" + blocosSoltos
                + " camada3d_texels_subidos=" + texelsSubidos + " camada3d_subidas=" + subidas + " camada3d_realocacoes=" + realocacoes
                + " camada3d_quadros_sem_subida=" + quadrosSemSubida + " " + aquecimentoDosProgramas() + " camada3d_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " camada3d_ultima_falha=" + ultimaFalha) + " " + GoreAquecimento.contagem();
    }

    static String aquecimentoDosProgramas() {
        return "camada3d_aquecidos_na_carga=" + aquecidosNaCarga + " camada3d_aquecidos_no_3d=" + aquecidosNo3d + " camada3d_aquecer_quadros="
                + quadrosDeAquecer + " camada3d_aquecer_maior_quadro_ms=" + emMs(maiorQuadroDeAquecerNs) + " camada3d_aquecer_carga_ms="
                + emMs(aquecerNaCargaNs) + " camada3d_aquecer_3d_ms=" + emMs(aquecerNo3dNs) + " camada3d_aquecer_maior_programa_3d_ms="
                + emMs(maiorProgramaNo3dNs);
    }

    static String emMs(long ns) {
        return GoreRegistro.num(ns / 1_000_000.0f);
    }

    static boolean ligada() {
        return estado == 1;
    }

    static boolean semCamada() {
        return estado == 0;
    }

    static boolean desligadaNaSessao() {
        return estado == -1;
    }

    static boolean ativa() {
        return chave && estado == 1 && GoreChave.ligado();
    }

    static boolean chave(boolean ligar) {
        if (chave != ligar) {
            chave = ligar;
            System.out.println("[SMB GORE] camada 3D " + (ligar ? "ligada" : "desligada") + " pela chave");
        }
        return ativa();
    }

    static boolean aplicarChave(boolean desejada, boolean aplicada, Iterable<Integer> ligados, java.util.function.ObjIntConsumer<Integer> escrever) {
        if (desejada == aplicada) {
            return aplicada;
        }
        for (Integer programa : ligados) {
            escrever.accept(programa, desejada ? 1 : 0);
        }
        return desejada;
    }

    private static void escreverLigado(Integer programa, int valor) {
        if (!GL20.glIsProgram(programa)) {
            return;
        }
        GL20.glUseProgram(programa);
        int lugar = GL20.glGetUniformLocation(programa, "uGoreLigado");
        if (lugar >= 0) {
            GL20.glUniform1i(lugar, valor);
        }
    }

    private static void aplicarChaveNoRender() {
        if (chave == chaveAplicada || LIGADOS.isEmpty()) {
            chaveAplicada = chave;
            return;
        }
        int antes = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        chaveAplicada = aplicarChave(chave, chaveAplicada, List.of(LIGADOS.toArray(new Integer[0])), GoreCamada3D::escreverLigado);
        GL20.glUseProgram(antes);
    }

    static void desligar(String porque) {
        if (estado != -1) {
            estado = -1;
            motivo = porque.replace(' ', '_');
            tipo = tipoDoMotivo(porque);
            if (GoreCorteVisivel.CHAVE_VIEWPOINT_NAO_CONFERIDO && "versao".equals(tipo)) {
                GoreCorteVisivel.podeDesenhar();
            } else {
                GoreRegistro.janela(janelaDoTipo(tipo));
            }
            System.out.println("[SMB GORE] camada 3D desligada: " + porque);
        }
    }

    static String janelaDoTipo(String tipoDoMotivo) {
        return switch (tipoDoMotivo) {
            case "versao" -> "UI_SMB_GORE_VigiaCorteCamadaVersao";
            case "outro_mod" -> "UI_SMB_GORE_VigiaCorteCamadaOutroMod";
            default -> "UI_SMB_GORE_VigiaCorteCamadaFalha";
        };
    }

    static String tipoDoMotivo(String porque) {
        if (porque.startsWith("Viewpoint ") && porque.contains("nao conferido")) {
            return "versao";
        }
        if (porque.contains("outro mod")) {
            return "outro_mod";
        }
        return "geral";
    }

    static String paraOAviso() {
        return paraOAviso(estado, tipo, GorePorte.comPorte(), zombieBuddy());
    }

    static String paraOAviso(int estadoAgora, String tipoAgora, boolean comViewpoint, boolean comZombieBuddy) {
        String rota = comZombieBuddy ? "zombiebuddy" : "runtime";
        if (estadoAgora == 1) {
            return "ligada||" + rota;
        }
        if (estadoAgora == -1) {
            return "desligada|" + (tipoAgora.isEmpty() ? "geral" : tipoAgora) + "|" + rota;
        }
        if (estadoAgora == -2 || !comViewpoint) {
            return "sem_viewpoint||" + rota;
        }
        return "nao_ligou||" + rota;
    }

    static boolean zombieBuddy() {
        try {
            Class.forName("me.zed_0xff.zombie_buddy.Agent", false, ClassLoader.getSystemClassLoader());
            return true;
        } catch (Throwable ausente) {
            return false;
        }
    }

    static String shaderDiferente(String nome, String lido, String esperado) {
        return "shader do Viewpoint ja alterado por outro mod (" + nome + ": lido " + GoreViewpointConferido.curto(lido) + ", esperado "
                + GoreViewpointConferido.curto(esperado) + ")";
    }

    public static boolean conferir() {
        if (estado != 0) {
            return estado == 1;
        }
        if (GoreOpenGL.abaixoDa33()) {
            estado = -1;
            motivo = GoreOpenGL.AVISO;
            tipo = GoreOpenGL.AVISO;
            return false;
        }
        try {
            Class.forName(GoreViewpointConferido.CLASSE_DA_VERSAO);
            String lida = GoreViewpointConferido.versaoParaORegistro();
            String diferente = GoreViewpointConferido.diferente();
            if (diferente != null) {
                desligar("Viewpoint " + lida + " nao conferido: " + diferente);
                return false;
            }
            Method ler = Class.forName("viewpoint.platform.Shaders").getDeclaredMethod("read", String.class);
            ler.setAccessible(true);
            CONFERINDO.set(Boolean.TRUE);
            try {
                for (Map.Entry<String, String> e : TEXTOS.entrySet()) {
                    String lido = hash((String) ler.invoke(null, e.getKey()));
                    if (!e.getValue().equals(lido)) {
                        desligar(shaderDiferente(e.getKey(), lido, e.getValue()));
                        return false;
                    }
                }
            } finally {
                CONFERINDO.set(Boolean.FALSE);
            }
            estado = 1;
            System.out.println("[SMB GORE] camada 3D conferida por conteudo: Viewpoint " + lida + " (versao so para o registro), "
                    + GoreViewpointConferido.CLASSES.size() + " classes e " + TEXTOS.size() + " shaders de modelo iguais aos conferidos");
            return true;
        } catch (ClassNotFoundException erro) {
            estado = -2;
            motivo = "sem_viewpoint";
            return false;
        } catch (Throwable erro) {
            falhar(erro);
            desligar("conferencia falhou: " + erro.getClass().getSimpleName());
            return false;
        }
    }

    static String hash(String texto) throws java.security.NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8)));
    }

    public static String injetar(String nome, String texto) {
        if (texto == null || nome == null || CONFERINDO.get() || !TEXTOS.containsKey(nome) || texto.contains(MARCA)) {
            return texto;
        }
        if (estado == 0) {
            conferir();
        }
        if (estado != 1) {
            return texto;
        }
        try {
            String lido = hash(texto);
            if (!TEXTOS.get(nome).equals(lido)) {
                desligar(shaderDiferente(nome, lido, TEXTOS.get(nome)));
                return texto;
            }
            String novo = editar(nome, texto);
            if (novo == null) {
                desligar("ancora ausente ou repetida em " + nome);
                return texto;
            }
            injetados++;
            return novo;
        } catch (Throwable erro) {
            falhar(erro);
            desligar("injecao falhou em " + nome);
            return texto;
        }
    }

    static String editar(String nome, String texto) {
        String novo = texto;
        for (String[] a : ANCORAS) {
            if (!a[0].equals(nome)) {
                continue;
            }
            int i = novo.indexOf(a[1]);
            if (i < 0 || novo.indexOf(a[1], i + 1) >= 0) {
                return null;
            }
            novo = novo.substring(0, i) + a[2] + novo.substring(i + a[1].length());
        }
        return novo;
    }

    public static void antesDeLigar(Object programa, Object pacote) {
        if (estado != 1 || provado || CONFERINDO.get()) {
            return;
        }
        try {
            if (!"model.vert".equals(caminhos(programa)[VERTICE_DO_PROGRAMA])) {
                return;
            }
            provado = true;
            long inicio = System.nanoTime();
            limites = limitesDaPlaca();
            System.out.println("[SMB GORE] limites da placa na camada 3D: " + limites);
            Class<?> shaders = Class.forName("viewpoint.platform.Shaders", false, programa.getClass().getClassLoader());
            Method carregar = shaders.getDeclaredMethod("load", String.class, pacote.getClass());
            carregar.setAccessible(true);
            Field texto = Class.forName("viewpoint.platform.Shaders$Source", false, shaders.getClassLoader()).getDeclaredField("text");
            texto.setAccessible(true);
            for (String[] p : PROGRAMAS) {
                String[] textos = new String[p.length];
                for (int e = 0; e < p.length; e++) {
                    textos[e] = p[e] == null ? null : (String) texto.get(carregar.invoke(null, p[e], pacote));
                }
                String erro = ligarTeste(textos);
                if (erro != null) {
                    desligar("o driver recusou a camada em " + p[FRAGMENTO_DO_PROGRAMA] + ": " + erro);
                    return;
                }
            }
            GoreAquecimento.parte("prova_de_ligacao", inicio, PROGRAMAS.length);
            System.out.println("[SMB GORE] camada 3D ligou nos " + PROGRAMAS.length + " programas do Viewpoint que leem os shaders da camada");
        } catch (Throwable erro) {
            falhar(erro);
            desligar("prova de ligacao falhou: " + erro.getClass().getSimpleName());
        }
    }

    public static String ligarTeste(String vertice, String fragmento) {
        return ligarTeste(new String[] {vertice, null, null, null, fragmento, null});
    }

    static String ligarTeste(String[] textos) {
        int[] s = new int[textos.length];
        try {
            for (int e = 0; e < textos.length; e++) {
                if (textos[e] == null) {
                    continue;
                }
                s[e] = compilar(ESTAGIOS[e], textos[e]);
                if (s[e] <= 0) {
                    return GL20.glGetShaderInfoLog(-s[e]).strip();
                }
            }
            int p = GL20.glCreateProgram();
            for (int sombreador : s) {
                if (sombreador > 0) {
                    GL20.glAttachShader(p, sombreador);
                }
            }
            GL20.glLinkProgram(p);
            String erro = GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0 ? GL20.glGetProgramInfoLog(p).strip() : null;
            GL20.glDeleteProgram(p);
            return erro;
        } finally {
            for (int sombreador : s) {
                if (sombreador != 0) {
                    GL20.glDeleteShader(Math.abs(sombreador));
                }
            }
        }
    }

    private static int compilar(int tipo, String texto) {
        int s = GL20.glCreateShader(tipo);
        GL20.glShaderSource(s, texto);
        GL20.glCompileShader(s);
        return GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0 ? -s : s;
    }

    static boolean comAFicha(String vertice, String fragmento) {
        return "model.vert".equals(vertice) && COM_A_FICHA.contains(fragmento);
    }

    private static void refletirPrograma(Class<?> classe) throws ReflectiveOperationException {
        Field todos = classe.getDeclaredField("all");
        Field caminhos = classe.getDeclaredField("paths");
        Field nome = classe.getDeclaredField("name");
        Field fonte = classe.getDeclaredField("source");
        Method id = classe.getMethod("id");
        Method religar = classe.getDeclaredMethod(RELIGAR);
        for (java.lang.reflect.AccessibleObject a : new java.lang.reflect.AccessibleObject[] {todos, caminhos, nome, fonte, id, religar}) {
            a.setAccessible(true);
        }
        nomeDoPrograma = nome;
        fonteDoPrograma = fonte;
        idDoPrograma = id;
        religarPrograma = religar;
        caminhosDoPrograma = caminhos;
        programas = todos;
    }

    static String[] caminhos(Object programa) throws ReflectiveOperationException {
        if (caminhosDoPrograma == null) {
            refletirPrograma(programa.getClass());
        }
        return (String[]) caminhosDoPrograma.get(programa);
    }

    private static String[] caminhosOuNada(Object programa) {
        try {
            String[] c = caminhos(programa);
            return c == null || c.length <= FRAGMENTO_DO_PROGRAMA ? new String[FRAGMENTO_DO_PROGRAMA + 1] : c;
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException(erro);
        }
    }

    private static int idDe(Object programa) {
        try {
            return (Integer) idDoPrograma.invoke(programa);
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException(erro);
        }
    }

    private static String fonteDe(Object programa) {
        try {
            return String.valueOf(fonteDoPrograma.get(programa));
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException(erro);
        }
    }

    public static void ligou(Object programa, Object ligado) {
        if (estado != 1) {
            return;
        }
        try {
            String[] p = caminhos(programa);
            if (!"model.vert".equals(p[VERTICE_DO_PROGRAMA])) {
                return;
            }
            if (ligado == null) {
                desligar("o Viewpoint nao ligou um programa de modelo com a camada");
                return;
            }
            if (!comAFicha(p[VERTICE_DO_PROGRAMA], p[FRAGMENTO_DO_PROGRAMA])) {
                return;
            }
            if (idDoLigado == null) {
                Method id = ligado.getClass().getDeclaredMethod("id");
                id.setAccessible(true);
                idDoLigado = id;
            }
            ligarUniformes((Integer) idDoLigado.invoke(ligado));
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean alvoDoModelo(String[] caminhos) {
        return comAFicha(caminhos[VERTICE_DO_PROGRAMA], caminhos[FRAGMENTO_DO_PROGRAMA]);
    }

    static boolean alvoDoChao(String[] caminhos) {
        return "floor_bake.frag".equals(caminhos[FRAGMENTO_DO_PROGRAMA]);
    }

    static int[] reler(List<?> lista, java.util.function.Predicate<Object> alvo, java.util.function.Predicate<Object> temACamada,
                       java.util.function.Predicate<Object> religar) {
        int[] r = new int[4];
        for (Object p : lista) {
            if (!alvo.test(p)) {
                continue;
            }
            r[0]++;
            if (temACamada.test(p)) {
                r[1]++;
                continue;
            }
            if (religar.test(p)) {
                r[2]++;
            }
            if (!temACamada.test(p)) {
                r[3]++;
            }
        }
        return r;
    }

    static String motivoDaReleitura(int[] modelo, int[] chao) {
        if (modelo[3] == 0 && chao[3] == 0) {
            return null;
        }
        return "releitura: " + modelo[3] + " programa(s) de modelo sem a ficha e " + chao[3] + " do chao sem a camada depois de religar";
    }

    private static boolean fichaNoPrograma(Object programa) {
        int id = idDe(programa);
        if (id <= 0) {
            return false;
        }
        ligarUniformes(id);
        return LIGADOS.contains(id);
    }

    private static boolean religarNoViewpoint(Object programa) {
        try {
            return religarPrograma.invoke(programa) != null;
        } catch (ReflectiveOperationException erro) {
            falhar(erro);
            return false;
        }
    }

    private static void releituraNoRender(List<?> lista) {
        long inicio = System.nanoTime();
        int[] modelo = reler(lista, p -> alvoDoModelo(caminhosOuNada(p)), GoreCamada3D::fichaNoPrograma, GoreCamada3D::religarNoViewpoint);
        int[] chao = reler(lista, p -> alvoDoChao(caminhosOuNada(p)), p -> fonteDe(p).contains(MARCA), GoreCamada3D::religarNoViewpoint);
        releituraModelo = modelo;
        releituraChao = chao;
        GoreAquecimento.parte("releitura", inicio, (long) modelo[2] + chao[2]);
        LIGADOS.removeIf(programa -> !GL20.glIsProgram(programa));
        System.out.println("[SMB GORE] camada 3D releitura: " + releitura());
        String porque = motivoDaReleitura(modelo, chao);
        if (porque != null) {
            desligar(porque);
        }
    }

    static void ligarUniformes(int programa) {
        if (programa <= 0) {
            return;
        }
        criarFicha();
        int antes = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(programa);
        int lugarDaFicha = GL20.glGetUniformLocation(programa, "uGoreFicha");
        int lugarDoLigado = GL20.glGetUniformLocation(programa, "uGoreLigado");
        if (lugarDaFicha >= 0) {
            GL20.glUniform1i(lugarDaFicha, UNIDADE);
        }
        if (lugarDoLigado >= 0) {
            GL20.glUniform1i(lugarDoLigado, chaveAplicada ? 1 : 0);
            LIGADOS.add(programa);
        }
        GL20.glUseProgram(antes);
    }

    private static void desligarProgramas() {
        if (LIGADOS.isEmpty()) {
            return;
        }
        int antes = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        for (Integer programa : LIGADOS.toArray(new Integer[0])) {
            if (GL20.glIsProgram(programa)) {
                GL20.glUseProgram(programa);
                int lugar = GL20.glGetUniformLocation(programa, "uGoreLigado");
                if (lugar >= 0) {
                    GL20.glUniform1i(lugar, 0);
                }
            }
            LIGADOS.remove(programa);
        }
        GL20.glUseProgram(antes);
    }

    private static void criarFicha() {
        if (buffer != 0) {
            return;
        }
        buffer = GL15.glGenBuffers();
        textura = GL11.glGenTextures();
        ficha.clear();
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffer);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, ficha, GL15.GL_DYNAMIC_DRAW);
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
        naGpu = ficha.capacity();
        tudo = false;
        nFaixas = 0;
        int unidade = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textura);
        GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, buffer);
        GL13.glActiveTexture(unidade);
    }

    public static void aquecer(Object passe) {
        if (estado == 0 && passe != null) {
            conferir();
        }
        if (aquecido || estado != 1 || !GoreChave.ligado() || passe == null) {
            return;
        }
        aquecido = true;
        try {
            if (programas == null) {
                refletirPrograma(Class.forName("viewpoint.platform.GlProgram", false, passe.getClass().getClassLoader()));
            }
        } catch (Throwable erro) {
            falhar(erro);
            GoreAquecimento.falhou("programas", erro);
            return;
        }
        aquecerProgramas("programa_", true);
    }

    public static void aquecerNaCarga() {
        if (aquecidoNaCarga || aquecido || estado != 1 || programas == null) {
            return;
        }
        aquecidoNaCarga = true;
        aquecerProgramas("carga_", false);
    }

    private static void aquecerProgramas(String prefixo, boolean noTres) {
        long comeco = System.nanoTime();
        long feitos = 0L;
        long maiorPrograma = 0L;
        try {
            criarFicha();
            int antesDoPrograma = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            int antesDaUnidade = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            int antesDoArranjo = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            int antesDoGeral = GL11.glGetInteger(GL43.GL_SHADER_STORAGE_BUFFER_BINDING);
            int[] antesDoBloco = new int[2];
            long[] comecoDoBloco = new long[2];
            long[] tamanhoDoBloco = new long[2];
            int[] blocos = {SSBO_PALETAS, SSBO_DESENHOS};
            int[] trocados = {0, 0};
            try {
                if (noTres) {
                    releituraNoRender(new ArrayList<>((List<?>) programas.get(null)));
                    if (estado != 1) {
                        return;
                    }
                }
                List<?> lista = new ArrayList<>((List<?>) programas.get(null));
                if (vazio == 0) {
                    vazio = GL30.glGenVertexArrays();
                }
                trocados[1] = 1;
                if (seguro == 0) {
                    seguro = GL15.glGenBuffers();
                    GL15.glBindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, seguro);
                    GL15.glBufferData(GL43.GL_SHADER_STORAGE_BUFFER, BufferUtils.createByteBuffer(SSBO_SEGURO_BYTES), GL15.GL_STATIC_DRAW);
                }
                for (int b = 0; b < blocos.length; b++) {
                    antesDoBloco[b] = GL30.glGetIntegeri(GL43.GL_SHADER_STORAGE_BUFFER_BINDING, blocos[b]);
                    comecoDoBloco[b] = GL32.glGetInteger64i(GL43.GL_SHADER_STORAGE_BUFFER_START, blocos[b]);
                    tamanhoDoBloco[b] = GL32.glGetInteger64i(GL43.GL_SHADER_STORAGE_BUFFER_SIZE, blocos[b]);
                    GL30.glBindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, blocos[b], seguro);
                    trocados[0] = b + 1;
                }
                GL30.glBindVertexArray(vazio);
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE);
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textura);
                for (Object p : lista) {
                    String[] c = caminhos(p);
                    if (!"model.vert".equals(c[VERTICE_DO_PROGRAMA])) {
                        continue;
                    }
                    int programa = idDe(p);
                    if (programa <= 0) {
                        continue;
                    }
                    if (comAFicha(c[VERTICE_DO_PROGRAMA], c[FRAGMENTO_DO_PROGRAMA]) && !LIGADOS.contains(programa)) {
                        ligarUniformes(programa);
                    }
                    long inicio = System.nanoTime();
                    GL20.glUseProgram(programa);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                    GL11.glFinish();
                    maiorPrograma = Math.max(maiorPrograma, System.nanoTime() - inicio);
                    feitos++;
                    GoreAquecimento.parte(prefixo + String.valueOf(nomeDoPrograma.get(p)).replace(' ', '_'), inicio, 1L);
                }
            } finally {
                if (trocados[1] == 1) {
                    for (int b = 0; b < trocados[0]; b++) {
                        if (antesDoBloco[b] != 0 && tamanhoDoBloco[b] > 0L) {
                            GL30.glBindBufferRange(GL43.GL_SHADER_STORAGE_BUFFER, blocos[b], antesDoBloco[b], comecoDoBloco[b], tamanhoDoBloco[b]);
                        } else {
                            GL30.glBindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, blocos[b], antesDoBloco[b]);
                        }
                    }
                    GL15.glBindBuffer(GL43.GL_SHADER_STORAGE_BUFFER, antesDoGeral);
                }
                GL13.glActiveTexture(antesDaUnidade);
                GL30.glBindVertexArray(antesDoArranjo);
                GL20.glUseProgram(antesDoPrograma);
            }
        } catch (Throwable erro) {
            falhar(erro);
            GoreAquecimento.falhou(noTres ? "programas" : "carga", erro);
        } finally {
            contarAquecimento(noTres, feitos, maiorPrograma, System.nanoTime() - comeco);
        }
    }

    static void contarAquecimento(boolean noTres, long feitos, long maiorPrograma, long gasto) {
        if (feitos == 0L) {
            return;
        }
        quadrosDeAquecer++;
        maiorQuadroDeAquecerNs = Math.max(maiorQuadroDeAquecerNs, gasto);
        if (noTres) {
            aquecidosNo3d += feitos;
            aquecerNo3dNs += gasto;
            maiorProgramaNo3dNs = Math.max(maiorProgramaNo3dNs, maiorPrograma);
        } else {
            aquecidosNaCarga += feitos;
            aquecerNaCargaNs += gasto;
        }
        System.out.println("[SMB GORE] camada 3D aquecida " + (noTres ? "no 3D" : "na carga") + ": " + feitos + " programas em " + emMs(gasto)
                + " ms, o maior " + emMs(maiorPrograma) + " ms");
    }

    public static void capturaComeca(Object quadro) {
        if (estado != 1 || !GoreChave.ligado()) {
            return;
        }
        try {
            INICIO.get()[0] = conta.getInt(modelos.get(cena.get(quadro)));
        } catch (Throwable erro) {
            if (!refletir(quadro)) {
                falhar(erro);
            }
        }
    }

    static Object desenhosDaCena() {
        return desenhosDaCena;
    }

    static Object capturadosDe(Object desenhos) {
        if (desenhos == null || DONOS.containsKey(desenhos)) {
            return desenhos;
        }
        Object cena = desenhosDaCena;
        return cena != null && contaDe(cena) == contaDe(desenhos) ? cena : null;
    }

    static Object[] donosDe(Object desenhos) {
        return desenhos == null ? null : DONOS.get(desenhos);
    }

    static ModelInstance[] instanciasDe(Object desenhos) {
        try {
            return instancias == null || desenhos == null ? null : (ModelInstance[]) instancias.get(desenhos);
        } catch (Throwable erro) {
            return null;
        }
    }

    static float[] valoresDe(Object desenhos) {
        try {
            return valores == null || desenhos == null ? null : (float[]) valores.get(desenhos);
        } catch (Throwable erro) {
            return null;
        }
    }

    static int contaDe(Object desenhos) {
        try {
            return conta == null || desenhos == null ? 0 : conta.getInt(desenhos);
        } catch (Throwable erro) {
            return 0;
        }
    }

    public static void capturaTermina(Object quadro, Object dono) {
        capturaTermina(quadro, null, dono, null);
    }

    public static void capturaTermina(Object quadro, Object dados, Object dono, Object pose) {
        int[] inicio = INICIO.get();
        if (estado != 1 || inicio[0] < 0 || dono == null) {
            inicio[0] = -1;
            return;
        }
        try {
            Object desenhos = modelos.get(cena.get(quadro));
            int fim = conta.getInt(desenhos);
            Object[] donos;
            synchronized (DONOS) {
                donos = DONOS.get(desenhos);
                if (donos == null || donos.length < fim) {
                    donos = donos == null ? new Object[Math.max(256, fim)] : Arrays.copyOf(donos, Math.max(donos.length * 2, fim));
                    DONOS.put(desenhos, donos);
                }
            }
            Arrays.fill(donos, inicio[0], fim, dono);
            if (fim > inicio[0]) {
                GoreVigia.desenhado(dono);
            }
            if (valores != null) {
                GoreConserto3D.capturou(desenhos, (float[]) valores.get(desenhos), (ModelInstance[]) instancias.get(desenhos), inicio[0], fim);
            }
            GoreVisual.noQuadro3D(dono, fim > inicio[0], dados);
            if (dono instanceof IsoZombie zumbi && fim > inicio[0]) {
                guardarLugar(quadro, desenhos, inicio[0], fim, zumbi);
            }
            if (dono instanceof IsoDeadBody corpo) {
                if (fim > inicio[0]) {
                    GoreCadaver3D.desenhado(corpo);
                }
                GoreCorte.visto(corpo);
                girarPedaco(quadro, desenhos, inicio[0], fim, corpo);
                animarMetade(desenhos, inicio[0], fim, corpo);
            }
            if (GoreRegistro.ligado() && fim > inicio[0] && valores != null && paletasDosDesenhos != null) {
                GoreReguas.capturado(dados, dono, pose, (float[]) valores.get(desenhos), (ModelMesh[]) malhas.get(desenhos),
                        (ModelInstance[]) instancias.get(desenhos), (int[]) paletas.get(desenhos), (float[]) paletasDosDesenhos.get(desenhos),
                        inicio[0], fim, camX.getFloat(quadro), camY.getFloat(quadro), camZ.getFloat(quadro), VALORES_POR_DESENHO);
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            inicio[0] = -1;
        }
    }

    static org.joml.Matrix4f giroNoMundo(float[] tombo, float cx, float cy, float cz) {
        return new org.joml.Matrix4f().translation(cx, cy, cz).rotate(tombo[0], tombo[1], tombo[2], tombo[3]).rotateY(tombo[4])
                .translate(-cx, -cy, -cz);
    }

    static void guardarLugar(Object quadro, Object desenhos, int de, int ate, IsoZombie zumbi) throws ReflectiveOperationException {
        if (valores == null) {
            return;
        }
        ModelMesh[] malha = (ModelMesh[]) malhas.get(desenhos);
        int[] paleta = (int[]) paletas.get(desenhos);
        for (int d = de; d < ate; d++) {
            if (paleta[d] >= 0 && malha[d] != null && malha[d].skinningData != null) {
                GoreVoo3D.lugar(zumbi, (float[]) valores.get(desenhos), d * VALORES_POR_DESENHO, camX.getFloat(quadro), camY.getFloat(quadro),
                        camZ.getFloat(quadro));
                return;
            }
        }
    }

    static void girarPedaco(Object quadro, Object desenhos, int de, int ate, IsoDeadBody corpo) throws ReflectiveOperationException {
        if (valores == null || ate <= de) {
            return;
        }
        if (GoreVoo3D.de(corpo) == null) {
            GoreCorte.comecarJa(corpo);
        }
        if (GoreVoo3D.de(corpo) == null) {
            return;
        }
        float[] v = (float[]) valores.get(desenhos);
        ModelMesh[] malha = (ModelMesh[]) malhas.get(desenhos);
        int[] paleta = (int[]) paletas.get(desenhos);
        int doCorpo = -1;
        for (int d = de; d < ate && doCorpo < 0; d++) {
            if (paleta[d] >= 0 && malha[d] != null && malha[d].skinningData != null) {
                doCorpo = d;
            }
        }
        if (doCorpo < 0) {
            return;
        }
        org.joml.Matrix4f giro = new org.joml.Matrix4f();
        if (!GoreVoo3D.mover(corpo, malha[doCorpo].skinningData, new org.joml.Matrix4f().set(v, doCorpo * VALORES_POR_DESENHO),
                camX.getFloat(quadro), camY.getFloat(quadro), camZ.getFloat(quadro), System.currentTimeMillis(), giro)) {
            return;
        }
        org.joml.Matrix4f m = new org.joml.Matrix4f();
        for (int d = de; d < ate; d++) {
            m.set(v, d * VALORES_POR_DESENHO);
            giro.mul(m, m);
            m.get(v, d * VALORES_POR_DESENHO);
        }
        pedacosGirados++;
    }

    static void animarMetade(Object desenhos, int de, int ate, IsoDeadBody corpo) throws ReflectiveOperationException {
        if (valores == null || paletasDosDesenhos == null || ate <= de || GoreMetadeBaixo.visto(corpo) == null) {
            return;
        }
        GoreMetadeBaixo.noQuadro3D(corpo, (float[]) valores.get(desenhos), (ModelMesh[]) malhas.get(desenhos),
                (ModelInstance[]) instancias.get(desenhos), (int[]) paletas.get(desenhos), (float[]) paletasDosDesenhos.get(desenhos), de, ate,
                VALORES_POR_DESENHO);
    }

    public static void zerar(Object desenhos) {
        Object[] donos = DONOS.get(desenhos);
        if (donos != null) {
            Arrays.fill(donos, null);
        }
    }

    private static boolean refletir(Object quadro) {
        if (cena != null) {
            return false;
        }
        try {
            Field c = quadro.getClass().getField("scene");
            Field m = c.getType().getField("models");
            Class<?> tipo = m.getType();
            Field me = tipo.getDeclaredField("meshes");
            Field in = tipo.getDeclaredField("instances");
            Field pa = tipo.getDeclaredField("palette");
            Field cu = tipo.getDeclaredField("cull");
            Field tx = tipo.getDeclaredField("textures");
            tx.setAccessible(true);
            texturas = tx;
            Field va = tipo.getDeclaredField("values");
            Field pd = tipo.getDeclaredField("palettes");
            pd.setAccessible(true);
            paletasDosDesenhos = pd;
            Field cx = quadro.getClass().getField("camX");
            Field cy = quadro.getClass().getField("camY");
            Field cz = quadro.getClass().getField("camZ");
            for (Field f : new Field[] {me, in, pa, cu, va, cx, cy, cz}) {
                f.setAccessible(true);
            }
            valores = va;
            camX = cx;
            camY = cy;
            camZ = cz;
            Field co = tipo.getDeclaredField("count");
            co.setAccessible(true);
            conta = co;
            malhas = me;
            instancias = in;
            paletas = pa;
            faces = cu;
            modelos = m;
            cena = c;
            capturaComeca(quadro);
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            desligar("o Viewpoint mudou os desenhos de modelo: " + erro.getClass().getSimpleName());
            return true;
        }
    }

    public static void preparar(Object dados) {
        if (estado != 1) {
            desligarProgramas();
            return;
        }
        aplicarChaveNoRender();
        if (modelos == null || buffer == 0) {
            return;
        }
        try {
            quadroAtual++;
            boolean ligado = GoreChave.ligado();
            Object desenhos = modelos.get(dados);
            desenhosDaCena = desenhos;
            Object[] donos = ligado ? DONOS.get(desenhos) : null;
            int n = conta.getInt(desenhos);
            ModelMesh[] malha = (ModelMesh[]) malhas.get(desenhos);
            ModelInstance[] instancia = (ModelInstance[]) instancias.get(desenhos);
            int[] paleta = (int[]) paletas.get(desenhos);
            int[] face = (int[]) faces.get(desenhos);
            zombie.core.textures.Texture[] textura = texturas == null ? null : (zombie.core.textures.Texture[]) texturas.get(desenhos);
            int comDono = donos == null ? 0 : Math.min(n, donos.length);
            Object ultimoDescartado = null;
            for (int i = 0; i < comDono; i++) {
                if (donos[i] != null && donos[i] != ultimoDescartado && GoreVisual.descartadoPorTextura(donos[i],
                        instancia[i] == null ? null : instancia[i].tex, textura == null || i >= textura.length ? null : textura[i],
                        instancia[i] == null || instancia[i].model == null ? null : instancia[i].model.name)) {
                    ultimoDescartado = donos[i];
                }
            }
            garantirCabecalho(n);
            int comGore = 0;
            Object donoAtual = null;
            SkinningData base = null;
            List<GoreCorteLivre.Pedido> pedidos = List.of();
            boolean naTextura = false;
            List<Bloco> doDono = null;
            for (int i = 0; i < n; i++) {
                Object dono = i < comDono ? donos[i] : null;
                float valor = 0.0f;
                if (dono != null) {
                    if (dono != donoAtual) {
                        donoAtual = dono;
                        base = dono instanceof IsoGameCharacter p && p.getAnimationPlayer() != null ? p.getAnimationPlayer().getSkinningData()
                                : paleta[i] >= 0 && malha[i] != null ? malha[i].skinningData : null;
                        HumanVisual visual = GoreCorteLivre.visualDe(dono);
                        pedidos = visual == null ? List.of()
                                : GoreCorteLivre.pedidosDe(visual, dono instanceof IsoGameCharacter p ? p : null, dono instanceof IsoDeadBody);
                        naTextura = GoreTextura.naTextura(dono, pedidos);
                        doDono = BLOCOS.get(dono);
                    }
                    boolean doGore = GorePeca.doGore(instancia[i]);
                    boolean superada = doGore && GorePeca.tocoEscondido(instancia[i], pedidos, dono);
                    if (doGore) {
                        GoreTocosDesenhados.anotar(dono, instancia[i], !superada);
                    }
                    if (base != null && paleta[i] >= 0 && malha[i] != null && malha[i].skinningData != null && (!doGore || superada)) {
                        Bloco b = bloco(dono, doDono, malha[i], superada ? GoreCorteLivre.FORA_DO_PEDACO
                                : pedidos.isEmpty() ? null : GoreCorteLivre.conjuntoGuardado(pedidos, malha[i].skinningData, base, malha[i].vb), base,
                                pintadaNoDesenho(dono, naTextura, instancia[i]));
                        if (b != null) {
                            if (doDono == null) {
                                doDono = BLOCOS.get(dono);
                            }
                            valor = b.cabeca + 1.0f;
                            comGore++;
                            if (b.semFaces) {
                                face[i] = 0;
                            }
                        }
                    }
                }
                if (cabecas[i] != valor) {
                    cabecas[i] = valor;
                    ficha.put(i * 4, valor);
                    sujar(i, i + 1);
                }
            }
            if (quadroAtual % VARRER_A_CADA == 0L) {
                varrer();
            }
            desenhosComGore = comGore;
            if (comGore > 0) {
                quadros++;
            }
            subir();
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean pintadaNoDesenho(Object dono, boolean naTextura, ModelInstance peca) {
        return naTextura && !(dono instanceof IsoZombie || dono instanceof IsoDeadBody && peca == null);
    }

    static Bloco bloco(Object dono, List<Bloco> doDono, ModelMesh malha, GoreCorteLivre.Conjunto conjunto, SkinningData base, boolean naTextura) {
        List<GoreFeridaVisivel.Ferida> feridas = GoreFeridaVisivel.de(dono);
        int tipo = feridas.isEmpty() ? 0 : GoreCorteLivre.tipoDaMalha(malha.skinningData, base);
        FloatBuffer celulas = GorePreFratura.ficha(GorePreFratura.doCorpo(dono), malha.skinningData);
        if (conjunto == null && tipo == 0 && celulas == null) {
            return null;
        }
        Bloco b = achar(dono, doDono, malha);
        b.usado = quadroAtual;
        float corpo = GoreCorteLivre.corpoDaFerida(dono);
        VertexBufferObject vb = malha.vb;
        boolean igual = b.escrito && b.conjunto == conjunto && b.feridas == feridas && b.base == base && b.vb == vb && b.celulas == celulas
                && b.naTextura == naTextura && b.tipo == tipo && b.corpo == corpo;
        if (igual && !b.jovem) {
            return b;
        }
        long agora = System.currentTimeMillis();
        int n = tipo == 0 ? 0 : GoreCorteLivre.dadosDasFeridas(dono, malha.skinningData, base, GoreMalha.lida(vb), POSICAO, DIRECAO, INFO, EIXO,
                FORMA);
        if (igual) {
            if (n > 0) {
                ficha.put((b.cabeca + FERIDA_INFO) * 4, INFO, 0, n * 4);
                sujar(b.cabeca + FERIDA_INFO, b.cabeca + FERIDA_INFO + n);
                idadesEscritas++;
            }
        } else {
            escrever(b.cabeca, conjunto, n, n > 0 ? tipo : 0, naTextura, corpo, celulas);
            ficha.put((b.cabeca + ESTADO) * 4 + 2, conjunto != null && malha.skinningData != base ? 1.0f : 0.0f);
            ficha.put((b.cabeca + ESTADO) * 4 + 3, conjunto != null && malha.skinningData != base
                    && GoreCorteLivre.tipoDaMalha(malha.skinningData, base) == 2 ? 1.0f : 0.0f);
            b.semFaces = ficha.get((b.cabeca + ESTADO) * 4) > 0.5f || ficha.get((b.cabeca + CELULA) * 4) > 0.5f;
            b.conjunto = conjunto;
            b.feridas = feridas;
            b.base = base;
            b.vb = vb;
            b.celulas = celulas;
            b.naTextura = naTextura;
            b.tipo = tipo;
            b.corpo = corpo;
            b.escrito = true;
            blocosEscritos++;
        }
        b.jovem = n > 0 && GoreCorteLivre.feridaJovem(feridas, agora);
        return b;
    }

    private static Bloco achar(Object dono, List<Bloco> doDono, ModelMesh malha) {
        List<Bloco> lista = doDono;
        if (lista != null) {
            for (int k = 0; k < lista.size(); k++) {
                Bloco b = lista.get(k);
                if (b.malha == malha) {
                    return b;
                }
            }
        } else {
            lista = new ArrayList<>(4);
            BLOCOS.put(dono, lista);
        }
        Bloco b = new Bloco(malha);
        b.vaga = nLivres > 0 ? livres[--nLivres] : proximaVaga++;
        if (b.vaga >= vagas) {
            crescer(cabecalho, Math.max(vagas * 2, b.vaga + 1));
        }
        b.cabeca = cabecalho + b.vaga * TEXELS;
        lista.add(b);
        blocosVivos++;
        return b;
    }

    private static void varrer() {
        long limite = quadroAtual - QUADROS_SEM_USO;
        Iterator<Map.Entry<Object, List<Bloco>>> it = BLOCOS.entrySet().iterator();
        while (it.hasNext()) {
            List<Bloco> lista = it.next().getValue();
            for (int k = lista.size() - 1; k >= 0; k--) {
                Bloco b = lista.get(k);
                if (b.usado < limite) {
                    lista.remove(k);
                    soltarVaga(b.vaga);
                    blocosVivos--;
                    blocosSoltos++;
                }
            }
            if (lista.isEmpty()) {
                it.remove();
            }
        }
    }

    private static void soltarVaga(int vaga) {
        if (nLivres == livres.length) {
            livres = Arrays.copyOf(livres, livres.length * 2);
        }
        livres[nLivres++] = vaga;
    }

    private static void garantirCabecalho(int n) {
        if (n <= cabecalho) {
            return;
        }
        crescer(Math.max(n, cabecalho * 2), vagas);
    }

    private static void crescer(int novoCabecalho, int novasVagas) {
        FloatBuffer maior = BufferUtils.createFloatBuffer((novoCabecalho + novasVagas * TEXELS) * 4);
        ficha.clear();
        ficha.limit(cabecalho * 4);
        maior.put(0, ficha, 0, cabecalho * 4);
        ficha.clear();
        maior.put(novoCabecalho * 4, ficha, cabecalho * 4, vagas * TEXELS * 4);
        int desvio = novoCabecalho - cabecalho;
        if (desvio != 0) {
            for (List<Bloco> lista : BLOCOS.values()) {
                for (Bloco b : lista) {
                    b.cabeca += desvio;
                }
            }
        }
        if (novoCabecalho != cabecalho) {
            cabecas = Arrays.copyOf(cabecas, novoCabecalho);
        }
        ficha = maior;
        cabecalho = novoCabecalho;
        vagas = novasVagas;
        tudo = true;
        nFaixas = 0;
        realocacoes++;
    }

    static void escrever(int cabeca, GoreCorteLivre.Conjunto conjunto, int feridas, int tipo, boolean naTextura, float corpo, FloatBuffer celulas) {
        int at = cabeca * 4;
        ficha.put(at, ZEROS_DO_BLOCO, 0, TEXELS * 4);
        if (conjunto != null) {
            ficha.put(at, conjunto.planos().size()).put(at + 1, conjunto.parte() ? 1.0f : 0.0f);
            ficha.put(at + CORTE * 4, conjunto.corte(), 0, GoreCorteLivre.CORTES_MAX * 4);
            ficha.put(at + CENTRO * 4, conjunto.centro(), 0, GoreCorteLivre.CORTES_MAX * 4);
            for (int c = 0; c < GoreCorteLivre.CORTES_MAX; c++) {
                ficha.put(at + RAIO * 4 + c, GoreCorteLivre.raio(conjunto, c));
            }
            ficha.put(at + OSSO_A * 4, conjunto.ossoA(), 0, GoreCorteLivre.CORTES_MAX * 4);
            ficha.put(at + OSSO_B * 4, conjunto.ossoB(), 0, GoreCorteLivre.CORTES_MAX * 4);
            ficha.put(at + PERFIL * 4, conjunto.perfil(), 0, GoreCorteLivre.CORTES_MAX * GoreMalha.PERFIL);
            ficha.put(at + RASGO * 4, conjunto.rasgo(), 0, GoreCorteLivre.RASGO);
            ficha.put(at + OSSOS * 4, conjunto.ossos(), 0, 60);
            ficha.put(at + BIND * 4, conjunto.bind(), 0, GoreCorteLivre.VAGAS * 16);
        }
        ficha.put(at + FERIDAS * 4, feridas).put(at + FERIDAS * 4 + 1, tipo).put(at + FERIDAS * 4 + 2, naTextura ? 1.0f : 0.0f)
                .put(at + FERIDAS * 4 + 3, corpo);
        if (feridas > 0) {
            ficha.put(at + FERIDA * 4, POSICAO, 0, feridas * 4);
            ficha.put(at + FERIDA_DIR * 4, DIRECAO, 0, feridas * 4);
            ficha.put(at + FERIDA_INFO * 4, INFO, 0, feridas * 4);
            ficha.put(at + FERIDA_EIXO * 4, EIXO, 0, feridas * 4);
            ficha.put(at + FERIDA_FORMA * 4, FORMA, 0, feridas * 4);
        }
        if (celulas != null) {
            ficha.put(at + CELULA * 4, celulas, 0, GorePreFratura.TEXELS * 4);
        }
        sujar(cabeca, cabeca + TEXELS);
    }

    static FloatBuffer ficha() {
        return ficha;
    }

    private static void sujar(int de, int ate) {
        if (!tudo) {
            nFaixas = juntarFaixa(faixas, nFaixas, de, ate, FAIXAS_MAXIMAS);
        }
    }

    static int juntarFaixa(int[] lista, int n, int de, int ate, int maximo) {
        if (n > 0 && lista[n * 2 - 1] == de) {
            lista[n * 2 - 1] = ate;
            return n;
        }
        if (n == maximo) {
            int menor = de;
            int maior = ate;
            for (int k = 0; k < n; k++) {
                menor = Math.min(menor, lista[k * 2]);
                maior = Math.max(maior, lista[k * 2 + 1]);
            }
            lista[0] = menor;
            lista[1] = maior;
            return 1;
        }
        lista[n * 2] = de;
        lista[n * 2 + 1] = ate;
        return n + 1;
    }

    private static void subir() {
        if (!tudo && nFaixas == 0) {
            quadrosSemSubida++;
            return;
        }
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffer);
        if (tudo || naGpu != ficha.capacity()) {
            ficha.clear();
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, ficha, GL15.GL_DYNAMIC_DRAW);
            naGpu = ficha.capacity();
            texelsSubidos += ficha.capacity() / 4;
            subidas++;
        } else {
            for (int k = 0; k < nFaixas; k++) {
                int de = faixas[k * 2];
                int ate = faixas[k * 2 + 1];
                ficha.limit(ate * 4).position(de * 4);
                GL15.glBufferSubData(GL31.GL_TEXTURE_BUFFER, de * 16L, ficha);
                texelsSubidos += ate - de;
                subidas++;
            }
            ficha.clear();
        }
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
        tudo = false;
        nFaixas = 0;
    }

    public static void comecar() {
        if (estado != 1 || textura == 0) {
            return;
        }
        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textura);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void programaRefeito() {
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
        GoreRegistro.avisarUmaVez("camada3d:" + ultimaFalha, "falha na camada 3D: " + GoreRegistro.motivo(erro));
    }
}
