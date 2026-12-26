package com.simbaproduz.gore;

import com.simbaproduz.gore.runtime.GoreChave;
import com.simbaproduz.gore.runtime.GoreLataria;
import com.simbaproduz.gore.runtime.GoreLua;
import com.simbaproduz.gore.runtime.GorePreparo;
import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import me.zed_0xff.zombie_buddy.Exposer;
import me.zed_0xff.zombie_buddy.Patch;
import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.network.GameServer;

public final class GoreEntrada {
    static final String ZOMBIEBUDDY = "me.zed_0xff.zombie_buddy.ZombieBuddy";
    static final String PREFIXO = "[SMB GORE] ";
    static final String PACOTE = "com/simbaproduz/gore/";
    static final Set<String> SO_DO_CLIENTE = Set.of("zombie.core.skinnedmodel.advancedanimation.AnimatedModel",
            "zombie.core.skinnedmodel.model.ModelMesh", "zombie.core.skinnedmodel.shader.Shader", "zombie.core.opengl.ShaderUnit", "zombie.core.opengl.ShaderProgram",
            "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", "zombie.core.textures.SmartTexture", "zombie.iso.fboRenderChunk.FBORenderCell",
            "zombie.iso.fboRenderChunk.FBORenderShadows", "zombie.iso.sprite.IsoSprite", "zombie.core.skinnedmodel.DeadBodyAtlas",
            "zombie.core.skinnedmodel.DeadBodyAtlas$BodyTexture", "zombie.core.skinnedmodel.DeadBodyAtlas$Checksummer",
            "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob", "zombie.network.GameClient",
            "zombie.popman.NetworkZombieSimulator", "zombie.FliesSound", "zombie.network.packets.character.DeadCharacterPacket",
            "zombie.network.packets.character.DeadZombiePacket");
    static final Map<String, Integer> CASAM_MAIS_DE_UM = Map.of("GorePatchGolpe", 3, "GorePatchTiles", 1);
    static final Set<String> OPCIONAIS = Set.of("GorePatchPreparo");
    private static final int AVISOS_POR_NOME = 4;
    private static final Map<String, AtomicInteger> AVISOS = new ConcurrentHashMap<>();
    private static boolean iniciada;
    private static volatile boolean ativo;
    private static volatile boolean recusado;
    private static volatile boolean cliente = true;
    private static volatile String motivo = "nao_iniciada";
    private static volatile String carga = "";
    private static volatile int pontos;

    private GoreEntrada() {
    }

    static synchronized void iniciar() {
        if (iniciada) {
            return;
        }
        iniciada = true;
        try {
            iniciarAgora();
        } catch (Throwable erro) {
            parar("entrada_" + erro.getClass().getSimpleName(), String.valueOf(erro));
        }
    }

    private static void iniciarAgora() throws Exception {
        cliente = !GameServer.server;
        GoreEncaixe.lado(cliente);
        GoreChave.ligar(false);
        List<Class<?>> patches = patchesDoJar(GoreEntrada.class.getClassLoader());
        pontos = patches.size();
        Set<String> alvos = alvos(patches, cliente);
        carga = preCarregar(alvos);
        StringBuilder falta = new StringBuilder();
        conferirPatches(falta, patches, cliente, null);
        Object[] campos = conferirCampos(falta, cliente);
        if (falta.length() > 0) {
            parar("encaixe", "a game method or field the GORE @Patch points use is missing (" + falta.toString().trim() + ")");
            return;
        }
        GoreEncaixe.campos((Field) campos[0], (Field) campos[1], (Field) campos[2], (Field) campos[3], (Field) campos[4], (Field) campos[5],
                (Field) campos[6], (Field) campos[7], (Field) campos[8], (Field) campos[9], (Field) campos[10], (Field) campos[11],
                (MethodHandle) campos[12]);
        Exposer.addClassWithGlobalLuaMethod(GoreLua.class);
        GoreEncaixe.pronto();
        ativo = true;
        motivo = "pronta";
        avisar("ZombieBuddy " + versaoDoZombieBuddy() + ": ready on the " + (cliente ? "client" : "server") + "; " + pontos
                + " @Patch classes; game classes loaded before the @Patch " + carga + "; methods and fields checked");
    }

    static List<Class<?>> patchesDoJar(ClassLoader carregador) throws Exception {
        Path jar = Path.of(GoreEntrada.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> nomes = new ArrayList<>();
        try (JarFile arquivo = new JarFile(jar.toFile())) {
            Enumeration<JarEntry> entradas = arquivo.entries();
            while (entradas.hasMoreElements()) {
                String nome = entradas.nextElement().getName();
                if (nome.startsWith(PACOTE + "GorePatch") && nome.endsWith(".class") && nome.indexOf('/', PACOTE.length()) < 0 && nome.indexOf('$') < 0) {
                    nomes.add(nome.substring(0, nome.length() - 6).replace('/', '.'));
                }
            }
        }
        nomes.sort(null);
        List<Class<?>> patches = new ArrayList<>();
        for (String nome : nomes) {
            patches.add(Class.forName(nome, false, carregador));
        }
        return patches;
    }

    static Set<String> alvos(List<Class<?>> patches, boolean ladoCliente) {
        Set<String> alvos = new TreeSet<>();
        for (Class<?> p : patches) {
            Patch a = p.getAnnotation(Patch.class);
            if (a != null && (ladoCliente || !SO_DO_CLIENTE.contains(a.className()))) {
                alvos.add(a.className());
            }
        }
        return alvos;
    }

    static String preCarregar(Set<String> alvos) {
        ClassLoader carregador = ClassLoader.getSystemClassLoader();
        int ok = 0;
        StringBuilder faltou = new StringBuilder();
        for (String nome : alvos) {
            try {
                Class.forName(nome, false, carregador);
                ok++;
            } catch (ClassNotFoundException | LinkageError erro) {
                faltou.append(' ').append(curto(nome));
            }
        }
        return ok + "/" + alvos.size() + faltou;
    }

    static Map<String, List<String>> conferirPatches(StringBuilder falta, List<Class<?>> patches, boolean ladoCliente, Map<String, List<String>> detalhes) {
        Map<String, List<String>> casados = detalhes == null ? new TreeMap<>() : detalhes;
        for (Class<?> p : patches) {
            Patch a = p.getAnnotation(Patch.class);
            if (a == null) {
                falta.append("sem_patch_").append(p.getSimpleName()).append(' ');
                continue;
            }
            if (!ladoCliente && SO_DO_CLIENTE.contains(a.className())) {
                continue;
            }
            Class<?> alvo;
            try {
                alvo = Class.forName(a.className(), false, ClassLoader.getSystemClassLoader());
            } catch (ClassNotFoundException | LinkageError erro) {
                faltar(falta, p, "classe_" + curto(a.className()));
                continue;
            }
            List<String> casam = casam(p, a, alvo);
            casados.put(p.getSimpleName(), casam);
            int esperado = CASAM_MAIS_DE_UM.getOrDefault(p.getSimpleName(), 1);
            if (casam.isEmpty() || (!CASAM_MAIS_DE_UM.containsKey(p.getSimpleName()) && casam.size() != esperado)) {
                faltar(falta, p, "metodo_" + curto(a.className()) + "." + a.methodName() + ":" + casam.size());
            }
        }
        return casados;
    }

    private static void faltar(StringBuilder falta, Class<?> patch, String qual) {
        if (OPCIONAIS.contains(patch.getSimpleName())) {
            GorePreparo.semPonto(qual);
        } else {
            falta.append(qual).append(' ');
        }
    }

    static List<String> casam(Class<?> patch, Patch anotacao, Class<?> alvo) {
        List<Map<Integer, Class<?>>> mapas = new ArrayList<>();
        List<Boolean> exatos = new ArrayList<>();
        boolean semParametro = false;
        boolean todos = false;
        int minimo = 0;
        for (Method m : patch.getDeclaredMethods()) {
            if (!m.isAnnotationPresent(Patch.OnEnter.class) && !m.isAnnotationPresent(Patch.OnExit.class)) {
                continue;
            }
            Annotation[][] anot = m.getParameterAnnotations();
            Class<?>[] tipos = m.getParameterTypes();
            Map<Integer, Class<?>> mapa = new TreeMap<>();
            boolean algumArgumento = false;
            boolean especiais = tipos.length > 0;
            for (int i = 0; i < anot.length; i++) {
                boolean argumento = false;
                boolean especial = false;
                for (Annotation x : anot[i]) {
                    if (x instanceof Patch.AllArguments) {
                        todos = true;
                    }
                    if (x instanceof Patch.Argument arg) {
                        argumento = true;
                        algumArgumento = true;
                        especiais = false;
                        mapa.put(arg.value(), tipos[i].isArray() ? tipos[i].getComponentType() : tipos[i]);
                        break;
                    }
                    if (x instanceof Patch.This || x instanceof Patch.Return || x instanceof Patch.Thrown || x instanceof Patch.Local
                            || x instanceof Patch.AllArguments) {
                        especial = true;
                        break;
                    }
                }
                if (!argumento && !especial) {
                    especiais = false;
                    mapa.put(i, tipos[i]);
                }
            }
            if (tipos.length == 0 || especiais) {
                semParametro = true;
            }
            if (!mapa.isEmpty()) {
                mapas.add(mapa);
                exatos.add(!algumArgumento);
            }
            if (algumArgumento) {
                minimo = Math.max(minimo, mapa.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1);
            }
        }
        List<String> casam = new ArrayList<>();
        List<Executable> candidatos = new ArrayList<>();
        if ("<init>".equals(anotacao.methodName())) {
            candidatos.addAll(List.of(alvo.getDeclaredConstructors()));
        } else {
            for (Method m : alvo.getDeclaredMethods()) {
                if (m.getName().equals(anotacao.methodName())) {
                    candidatos.add(m);
                }
            }
        }
        for (Executable m : candidatos) {
            if (todos || casa(m.getParameterTypes(), mapas, exatos, semParametro, anotacao.strictMatch(), minimo)) {
                casam.add(m.toString());
            }
        }
        return casam;
    }

    static boolean casa(Class<?>[] parametros, List<Map<Integer, Class<?>>> mapas, List<Boolean> exatos, boolean semParametro, boolean estrito,
            int minimo) {
        int n = parametros.length;
        if (semParametro && n == 0) {
            return true;
        }
        if (estrito && semParametro && mapas.isEmpty() && n > 0) {
            return false;
        }
        for (int i = 0; i < mapas.size(); i++) {
            Map<Integer, Class<?>> mapa = mapas.get(i);
            boolean exato = exatos.get(i);
            if ((exato && n != mapa.size()) || (!exato && (n < mapa.size() || n < minimo))) {
                continue;
            }
            boolean todos = true;
            for (Map.Entry<Integer, Class<?>> e : mapa.entrySet()) {
                int k = e.getKey();
                if (k >= n) {
                    todos = false;
                    break;
                }
                Class<?> esperado = e.getValue();
                if (esperado != Object.class && !esperado.isAssignableFrom(parametros[k])) {
                    todos = false;
                    break;
                }
            }
            if (todos) {
                return true;
            }
        }
        return semParametro && !estrito;
    }

    static Object[] conferirCampos(StringBuilder falta, boolean ladoCliente) {
        Object[] campos = new Object[13];
        campos[0] = campo(falta, "zombie.characters.NetworkCharacterAI", "character");
        campos[1] = campo(falta, "zombie.characters.NetworkCharacterAI$PostponedPacket", "square");
        campos[2] = campo(falta, "zombie.network.packets.hit.VehicleHitZombiePacket", "target");
        campos[4] = campo(falta, "zombie.core.skinnedmodel.advancedanimation.LiveAnimNode", "sourceNode");
        campos[5] = campo(falta, "zombie.core.skinnedmodel.advancedanimation.LiveAnimNode", "animLayer");
        campos[10] = campo(falta, "zombie.core.skinnedmodel.model.jassimp.ImportedSkeleton", "clips");
        campo(falta, "zombie.iso.objects.IsoDeadBody", "animalSize");
        if (!ladoCliente) {
            return campos;
        }
        campos[3] = campo(falta, "zombie.network.packets.character.DeadCharacterPacket", "characterId");
        campos[6] = campo(falta, "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", "characterSmartTexture");
        campos[7] = campo(falta, "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", "itemSmartTexture");
        campos[8] = campo(falta, "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", "texturesNotReady");
        campos[9] = campo(falta, "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", "rendered");
        campos[11] = campo(falta, "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", "animPlayer");
        campo(falta, "zombie.iso.fboRenderChunk.FBORenderCell", "splatByType");
        try {
            campos[12] = GoreEncaixe.procurarSoma(Class.forName("zombie.core.skinnedmodel.DeadBodyAtlas$Checksummer", false,
                    ClassLoader.getSystemClassLoader()));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falta.append("metodo_Checksummer.update ");
        }
        return campos;
    }

    static Field campo(StringBuilder falta, String classe, String nome) {
        try {
            Field f = Class.forName(classe, false, ClassLoader.getSystemClassLoader()).getDeclaredField(nome);
            if (Modifier.isStatic(f.getModifiers())) {
                throw new NoSuchFieldException(nome);
            }
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falta.append("campo_").append(curto(classe)).append('.').append(nome).append(' ');
            return null;
        }
    }

    private static String versaoDoZombieBuddy() {
        try {
            Method versao = Class.forName(ZOMBIEBUDDY, false, ClassLoader.getSystemClassLoader()).getMethod("getVersion");
            return String.valueOf(versao.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            return "unknown";
        }
    }

    private static void parar(String razao, String texto) {
        motivo = razao;
        ativo = false;
        recusado = true;
        GoreChave.ligar(false);
        avisar("stopped: " + texto + "; SMB GORE stays off");
    }

    static void recusar(String razao) {
        if (!recusado) {
            motivo = razao;
            recusado = true;
            avisar("stopped: the game no longer runs a GORE @Patch point (" + razao + "); SMB GORE turns off");
        }
        aplicarRecusa();
    }

    private static void aplicarRecusa() {
        if (recusado && GoreChave.ligado()) {
            GoreChave.ligar(false);
            GoreLataria.devolverTudo();
        }
    }

    static void avisar(String texto) {
        System.out.println(PREFIXO + texto);
    }

    static void evento(String nome, String detalhe) {
        if (AVISOS.computeIfAbsent("evento:" + nome, ignorada -> new AtomicInteger()).incrementAndGet() <= AVISOS_POR_NOME) {
            avisar("event " + nome + " " + detalhe);
        }
    }

    private static String curto(String nome) {
        return nome.substring(Math.max(nome.lastIndexOf('.'), nome.lastIndexOf('$')) + 1);
    }

    @LuaMethod(name = "smbGoreJavaLigar", global = true)
    public static boolean smbGoreJavaLigar(boolean ligado, String origem) {
        synchronized (GoreEntrada.class) {
            aplicarRecusa();
            if (origem == null || origem.isBlank() || (ligado && (!ativo || recusado))) {
                return false;
            }
            GoreChave.ligar(ligado);
            if (!ligado) {
                GoreLataria.devolverTudo();
            }
            evento("gore.enabled", "enabled=" + ligado + " source=" + origem);
            return true;
        }
    }

    @LuaMethod(name = "smbGoreJavaEstado", global = true)
    public static String smbGoreJavaEstado() {
        aplicarRecusa();
        String situacao = recusado ? "no_go" : (ativo ? "ready" : "stopped");
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put("loader", "ZombieBuddy");
        valores.put("version", versaoDoZombieBuddy());
        valores.put("mode", cliente ? "client" : "server");
        valores.put("status", situacao);
        valores.put("enabled", Boolean.toString(GoreChave.ligado()));
        valores.put("noGo", Boolean.toString(recusado));
        valores.put("reason", motivo);
        valores.put("form", "patch");
        valores.put("patchClasses", Integer.toString(pontos));
        valores.put("preloaded", carga);
        valores.put("patches", GoreEncaixe.conferencia());
        valores.put("pieces", GoreEncaixe.contas());
        StringBuilder json = new StringBuilder("{");
        for (Map.Entry<String, String> valor : valores.entrySet()) {
            if (json.length() > 1) {
                json.append(',');
            }
            json.append('"').append(valor.getKey()).append("\":\"").append(valor.getValue().replace('"', '\'')).append('"');
        }
        return json.append('}').toString();
    }

    @LuaMethod(name = "smbGoreJavaConferir", global = true)
    public static String smbGoreJavaConferir() {
        if (!ativo || recusado) {
            return "parado:" + motivo;
        }
        String resultado = GoreEncaixe.cliente() ? GoreEncaixe.conferirAgindo() : GoreEncaixe.conferirServidor();
        aplicarRecusa();
        return resultado.startsWith("sem_efeito") ? "parado:" + motivo : resultado;
    }
}
