package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombiner;

public final class GoreDevolucaoMesa {
    static final String SMART = "zombie/core/textures/SmartTexture";
    static final String COMBINADOR = "zombie/core/textures/TextureCombiner";
    static final String CORPO = "zombie/characterTextures/CharacterSmartTexture";
    static final String ROUPA = "zombie/characterTextures/ItemSmartTexture";
    private static int falhas;

    private GoreDevolucaoMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        boolean comCamera = argumentos.length > 1 && argumentos[1].equals("com_camera");
        formaDoJogo();
        formaDoGore();
        regra();
        guardas(comCamera);
        if (falhas == 0) {
            System.out.println("MESA_DEVOLUCAO_PASS " + rotulo + (comCamera ? " com_camera" : " sem_camera"));
        } else {
            System.out.println("MESA_DEVOLUCAO_FALHOU " + rotulo + " falhas=" + falhas);
            System.exit(1);
        }
    }

    static void formaDoJogo() throws Exception {
        List<CodeElement> calculo = codigo(SMART, "calculate");
        conferir("jogo_calculate_compoe_uma_vez", chamadas(calculo, COMBINADOR, "combine") == 1, "");
        conferir("jogo_calculate_nao_devolve_a_antiga", chamadas(calculo, COMBINADOR, "releaseTexture") == 0, "");
        conferir("jogo_calculate_troca_o_result_pelo_combine", escritas(calculo, SMART, "result") == 1 && resultDoCombine(calculo), "");
        List<CodeElement> destruir = codigo(SMART, "destroy");
        conferir("jogo_destroy_devolve_o_result", chamadas(destruir, COMBINADOR, "releaseTexture") == 1, "");
        conferir("jogo_destroy_nao_zera_o_result", escritas(destruir, SMART, "result") == 0, "");
        List<CodeElement> render = codigo("zombie/core/skinnedmodel/model/ModelInstanceTextureCreator", "render");
        conferir("jogo_render_recompoe_o_corpo_do_modelo", chamadas(render, CORPO, "calculate") == 1, "");
        conferir("jogo_render_recompoe_a_roupa_do_modelo", chamadas(render, ROUPA, "calculate") == 1, "");
        conferir("jogo_render_so_devolve_as_temporarias", chamadas(render, COMBINADOR, "releaseTexture") == 1, "");
        conferir("jogo_render_zera_so_o_rascunho", escritasNulas(render, CORPO, "result") == 1 && escritasNulas(render, ROUPA, "result") == 1
                && escritas(render, CORPO, "result") == 1 && escritas(render, ROUPA, "result") == 1, "");
        List<CodeElement> arma = codigo("zombie/characters/EquippedTextureCreator", "updateTexture");
        conferir("jogo_arma_recompoe_sem_devolver", chamadas(arma, ROUPA, "calculate") == 1 && chamadas(arma, COMBINADOR, "releaseTexture") == 0, "");
        for (String[] certo : new String[][] {{"zombie/core/skinnedmodel/model/ItemModelRenderer", "renderModel"},
                {"zombie/core/skinnedmodel/model/WorldItemAtlas$RenderJob", "renderModel"}}) {
            List<CodeElement> c = codigo(certo[0], certo[1]);
            conferir("jogo_devolve_e_zera_em_" + certo[0].substring(certo[0].lastIndexOf('/') + 1),
                    chamadas(c, COMBINADOR, "releaseTexture") == 1 && escritasNulas(c, ROUPA, "result") == 1, "");
        }
        List<CodeElement> devolver = codigo(COMBINADOR, "releaseTexture");
        conferir("jogo_devolver_empilha_ou_destroi", chamadas(devolver, "java/util/ArrayDeque", "push") == 1
                && chamadas(devolver, "zombie/core/textures/Texture", "destroy") == 1, "");
        conferir("jogo_estoque_por_tamanho", campo(COMBINADOR, "fboPool", "Ljava/util/ArrayList;")
                && campo(COMBINADOR + "$CombinerFBO", "textures", "Ljava/util/ArrayDeque;"), "");
    }

    static void formaDoGore() throws Exception {
        Class<?> remendo = Class.forName("com.simbaproduz.gore.GorePatchCalculo");
        Patch alvo = remendo.getAnnotation(Patch.class);
        conferir("gore_remendo_no_calculate", alvo != null && alvo.className().equals("zombie.core.textures.SmartTexture")
                && alvo.methodName().equals("calculate"), "");
        String entrada = null;
        String saida = null;
        for (Method m : remendo.getDeclaredMethods()) {
            String local = local(m);
            if (m.isAnnotationPresent(Patch.OnEnter.class)) {
                entrada = local;
            }
            if (m.isAnnotationPresent(Patch.OnExit.class)) {
                saida = local;
            }
        }
        conferir("gore_entrada_e_saida_dividem_a_antiga", entrada != null && entrada.equals(saida), "entrada=" + entrada + " saida=" + saida);
        List<CodeElement> entra = codigo("com/simbaproduz/gore/GoreEncaixe", "calculoEntra");
        List<CodeElement> sai = codigo("com/simbaproduz/gore/GoreEncaixe", "calculoSai");
        conferir("gore_entrada_guarda_a_antiga", chamadas(entra, "com/simbaproduz/gore/runtime/GoreDevolucao", "antes") == 1, "");
        conferir("gore_saida_devolve_pela_regra", chamadas(sai, "com/simbaproduz/gore/runtime/GoreDevolucao", "depois") == 1, "");
        List<CodeElement> depois = codigo("com/simbaproduz/gore/runtime/GoreDevolucao", "depois");
        int regra = indice(depois, "com/simbaproduz/gore/runtime/GoreDevolucao", "decidir");
        int devolve = indice(depois, COMBINADOR, "releaseTexture");
        conferir("gore_devolve_uma_vez_e_so_depois_da_regra", chamadas(depois, COMBINADOR, "releaseTexture") == 1 && regra >= 0 && devolve > regra,
                "regra=" + regra + " devolve=" + devolve);
        conferir("gore_nao_devolve_em_outro_lugar", devolucoesNoJar() == 1, "chamadas=" + devolucoesNoJar());
    }

    static void regra() {
        Object a = new Object();
        Object b = new Object();
        conferir("regra_sem_antiga", GoreDevolucao.decidir(null, b, false, false) == GoreDevolucao.NADA, "");
        conferir("regra_composicao_falhou", GoreDevolucao.decidir(a, null, false, false) == GoreDevolucao.NADA, "");
        conferir("regra_mesma_textura", GoreDevolucao.decidir(a, a, false, false) == GoreDevolucao.NADA, "");
        conferir("regra_parada", GoreDevolucao.decidir(a, b, true, false) == GoreDevolucao.NADA, "");
        conferir("regra_ja_devolvida_para", GoreDevolucao.decidir(a, b, false, true) == GoreDevolucao.PARAR, "");
        conferir("regra_troca_devolve", GoreDevolucao.decidir(a, b, false, false) == GoreDevolucao.DEVOLVER, "");
    }

    static void guardas(boolean comCamera) throws Exception {
        GoreDevolucao.zerar();
        SmartTexture composta = new SmartTexture();
        SmartTexture velha = new SmartTexture();
        GoreChave.ligar(false);
        composta.result = velha;
        conferir("guarda_gore_desligado", GoreDevolucao.antes(composta) == null, "");
        GoreChave.ligar(true);
        composta.result = null;
        conferir("guarda_sem_antiga", GoreDevolucao.antes(composta) == null, "");
        composta.result = velha;
        Object antiga = GoreDevolucao.antes(composta);
        conferir("guarda_camera", comCamera ? antiga == null && GoreDevolucao.estado().equals("camera3d") : antiga == velha
                && GoreDevolucao.estado().equals("ligada"), "estado=" + GoreDevolucao.estado());
        conferir("guarda_camera_pelo_carregador", GoreDevolucao.camera(ClassLoader.getSystemClassLoader()) == comCamera, "");
        GoreDevolucao.depois(composta, velha);
        conferir("guarda_composicao_falhou_nao_devolve", GoreDevolucao.devolvidas() == 0 && !GoreDevolucao.parada(), "");
        SmartTexture nova = new SmartTexture();
        Object estoque = colocarNoEstoque(velha);
        try {
            composta.result = nova;
            GoreDevolucao.depois(composta, velha);
            conferir("guarda_ja_no_estoque_para", GoreDevolucao.parada() && GoreDevolucao.jaDevolvidas() == 1 && GoreDevolucao.devolvidas() == 0
                    && vezesNoEstoque(estoque, velha) == 1, "estado=" + GoreDevolucao.estado());
        } finally {
            tirarDoEstoque(estoque);
        }
        composta.result = velha;
        conferir("guarda_parada_fica_parada", GoreDevolucao.antes(composta) == null, "");
        GoreDevolucao.zerar();
        Field destruida = Texture.class.getDeclaredField("destroyed");
        destruida.setAccessible(true);
        destruida.setBoolean(velha, true);
        composta.result = nova;
        GoreDevolucao.depois(composta, velha);
        conferir("guarda_ja_destruida_para", GoreDevolucao.parada() && GoreDevolucao.jaDevolvidas() == 1 && GoreDevolucao.devolvidas() == 0,
                "estado=" + GoreDevolucao.estado());
        conferir("guarda_conta_no_diagnostico", GoreDevolucao.contagem().startsWith("devolucao=parada:textura_antiga_ja_devolvida "),
                GoreDevolucao.contagem());
        GoreDevolucao.zerar();
        GoreChave.ligar(false);
    }

    static Object colocarNoEstoque(Texture textura) throws Exception {
        Class<?> classe = Class.forName("zombie.core.textures.TextureCombiner$CombinerFBO");
        Constructor<?> fazer = classe.getDeclaredConstructor();
        fazer.setAccessible(true);
        Object estoque = fazer.newInstance();
        Field texturas = classe.getDeclaredField("textures");
        texturas.setAccessible(true);
        @SuppressWarnings("unchecked")
        ArrayDeque<Texture> pilha = (ArrayDeque<Texture>) texturas.get(estoque);
        pilha.push(textura);
        lista().add(estoque);
        return estoque;
    }

    static int vezesNoEstoque(Object estoque, Texture textura) throws Exception {
        Field texturas = estoque.getClass().getDeclaredField("textures");
        texturas.setAccessible(true);
        int vezes = 0;
        for (Object t : (ArrayDeque<?>) texturas.get(estoque)) {
            if (t == textura) {
                vezes++;
            }
        }
        return vezes;
    }

    static void tirarDoEstoque(Object estoque) throws Exception {
        lista().remove(estoque);
    }

    @SuppressWarnings("unchecked")
    static List<Object> lista() throws Exception {
        Field f = TextureCombiner.class.getDeclaredField("fboPool");
        f.setAccessible(true);
        return (List<Object>) f.get(TextureCombiner.instance);
    }

    static String local(Method m) {
        for (Annotation[] anotacoes : m.getParameterAnnotations()) {
            for (Annotation a : anotacoes) {
                if (a instanceof Patch.Local l) {
                    return l.value();
                }
            }
        }
        return null;
    }

    static int devolucoesNoJar() throws Exception {
        int total = 0;
        java.net.URL onde = GoreDevolucao.class.getProtectionDomain().getCodeSource().getLocation();
        try (java.util.jar.JarFile jar = new java.util.jar.JarFile(new java.io.File(onde.toURI()))) {
            for (java.util.Enumeration<java.util.jar.JarEntry> e = jar.entries(); e.hasMoreElements();) {
                java.util.jar.JarEntry entrada = e.nextElement();
                if (!entrada.getName().endsWith(".class")) {
                    continue;
                }
                byte[] bytes;
                try (InputStream in = jar.getInputStream(entrada)) {
                    bytes = in.readAllBytes();
                }
                for (MethodModel m : ClassFile.of().parse(bytes).methods()) {
                    if (m.code().isPresent()) {
                        List<CodeElement> c = new ArrayList<>();
                        m.code().get().forEach(c::add);
                        total += chamadas(c, COMBINADOR, "releaseTexture");
                    }
                }
            }
        }
        return total;
    }

    static ClassModel classe(String nome) throws Exception {
        try (InputStream in = ClassLoader.getSystemResourceAsStream(nome + ".class")) {
            if (in == null) {
                throw new IllegalStateException("classe ausente " + nome);
            }
            return ClassFile.of().parse(in.readAllBytes());
        }
    }

    static List<CodeElement> codigo(String dono, String metodo) throws Exception {
        List<CodeElement> c = new ArrayList<>();
        int achados = 0;
        for (MethodModel m : classe(dono).methods()) {
            if (m.methodName().equalsString(metodo) && m.code().isPresent()) {
                achados++;
                m.code().get().forEach(c::add);
            }
        }
        conferir("metodo_" + dono.substring(dono.lastIndexOf('/') + 1) + "." + metodo, achados == 1, "achados=" + achados);
        return c;
    }

    static boolean campo(String dono, String nome, String tipo) throws Exception {
        for (FieldModel f : classe(dono).fields()) {
            if (f.fieldName().equalsString(nome) && f.fieldType().equalsString(tipo)) {
                return true;
            }
        }
        return false;
    }

    static int chamadas(List<CodeElement> c, String dono, String nome) {
        int n = 0;
        for (CodeElement e : c) {
            if (e instanceof InvokeInstruction i && i.owner().asInternalName().equals(dono) && i.name().equalsString(nome)) {
                n++;
            }
        }
        return n;
    }

    static int indice(List<CodeElement> c, String dono, String nome) {
        for (int k = 0; k < c.size(); k++) {
            if (c.get(k) instanceof InvokeInstruction i && i.owner().asInternalName().equals(dono) && i.name().equalsString(nome)) {
                return k;
            }
        }
        return -1;
    }

    static int escritas(List<CodeElement> c, String dono, String nome) {
        int n = 0;
        for (CodeElement e : c) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD && f.owner().asInternalName().equals(dono) && f.name().equalsString(nome)) {
                n++;
            }
        }
        return n;
    }

    static int escritasNulas(List<CodeElement> c, String dono, String nome) {
        int n = 0;
        CodeElement anterior = null;
        for (CodeElement e : c) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD && f.owner().asInternalName().equals(dono) && f.name().equalsString(nome)
                    && anterior instanceof java.lang.classfile.Instruction a && a.opcode() == Opcode.ACONST_NULL) {
                n++;
            }
            if (e instanceof java.lang.classfile.Instruction) {
                anterior = e;
            }
        }
        return n;
    }

    static boolean resultDoCombine(List<CodeElement> c) {
        CodeElement anterior = null;
        for (CodeElement e : c) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD && f.name().equalsString("result")) {
                return anterior instanceof InvokeInstruction i && i.name().equalsString("combine");
            }
            if (e instanceof java.lang.classfile.Instruction) {
                anterior = e;
            }
        }
        return false;
    }

    static void conferir(String nome, boolean passou, String detalhe) {
        System.out.println((passou ? "PASS " : "FALHA ") + nome + (detalhe.isEmpty() ? "" : " " + detalhe));
        if (!passou) {
            falhas++;
        }
    }
}
