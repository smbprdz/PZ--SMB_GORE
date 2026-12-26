package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.objects.IsoDeadBody;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;

public final class GoreFixoNaPecaMesa {
    static final String CABECA = "Base.Bandage_Head_Blood";
    static final String ANTEBRACO_E = "Base.MesaFixoAntebracoE";
    static final String COXA_D = "Base.MesaFixoCoxaD";
    static final String TEXTURA_DO_ANTEBRACO = "Base.Bandage_LeftLowerArm";
    static final String MARCA_DO_CORPO = "SMBGORE_Livre_canelaE_corpo_10";
    static final String[] TODOS = {CABECA, ANTEBRACO_E, COXA_D, TEXTURA_DO_ANTEBRACO};
    private static int falhas;

    private GoreFixoNaPecaMesa() {
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args.length > 0 ? args[0] : "?";
        Path roupas = pastaDasRoupas();
        Map<String, String> ossos = dadosDoJogo(roupas);
        registrar(CABECA, ossos.getOrDefault("Bandage_Head_Blood", ""));
        registrar(TEXTURA_DO_ANTEBRACO, osso(roupas.resolve("Bandage_LeftLowerArm.xml")));
        registrar(ANTEBRACO_E, "Bip01_L_Forearm");
        registrar(COXA_D, "Bip01_R_Thigh");
        canela();
        antebraco();
        pescoco();
        planos();
        celulas();
        cintura();
        emVida();
        textura();
        ligacoes();
        System.out.println(falhas == 0 ? "MESA_FIXO_NA_PECA_PASS build=" + rotulo : "MESA_FIXO_NA_PECA_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    static Path pastaDasRoupas() {
        for (String parte : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            Path p = Path.of(parte);
            if (p.getFileName() != null && p.getFileName().toString().equals("projectzomboid.jar")) {
                return p.getParent().resolve("media").resolve("clothing").resolve("clothingItems");
            }
        }
        throw new IllegalStateException("projectzomboid.jar fora do classpath");
    }

    static String osso(Path xml) throws Exception {
        Matcher m = Pattern.compile("<m_AttachBone>([^<]*)</m_AttachBone>").matcher(Files.readString(xml, StandardCharsets.UTF_8));
        return m.find() ? m.group(1).trim() : "";
    }

    static Map<String, String> dadosDoJogo(Path roupas) throws Exception {
        Map<String, String> comOsso = new TreeMap<>();
        int lidos = 0;
        try (java.util.stream.Stream<Path> s = Files.list(roupas)) {
            for (Path xml : s.filter(f -> f.getFileName().toString().matches("(Bandage|Wound|ZedDmg)_.*\\.xml")).toList()) {
                lidos++;
                String o = osso(xml);
                if (!o.isEmpty()) {
                    comOsso.put(xml.getFileName().toString().replace(".xml", ""), o);
                }
            }
        }
        conferir("dados_do_jogo_so_o_curativo_de_cabeca_tem_osso",
                lidos > 100 && comOsso.equals(Map.of("Bandage_Head", "Bip01_Head", "Bandage_Head_Blood", "Bip01_Head")),
                "lidos=" + lidos + " com_osso=" + comOsso);
        return comOsso;
    }

    static void canela() throws Exception {
        IsoDeadBody cadaver = cadaver();
        HumanVisual peca = copia(cadaver.getHumanVisual());
        GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido("Bip01_L_Calf", 0.5f, true);
        GoreCorte.fixosSoDaPeca(peca, corte);
        int foram = GoreCorte.tirarFixosQueForam(cadaver, corte);
        conferir("canela_nasce_sem_nenhum_fixo", tipos(peca).equals(List.of(TEXTURA_DO_ANTEBRACO, "SMBGORE_Livre_canelaE_corpo_10")), "peca=" + tipos(peca));
        conferir("canela_cadaver_fica_com_os_tres_fixos", foram == 0 && tipos(cadaver.getHumanVisual()).equals(List.of(TODOS[0], TODOS[1], TODOS[2],
                TODOS[3], MARCA_DO_CORPO)), "cadaver=" + tipos(cadaver.getHumanVisual()));
    }

    static void antebraco() throws Exception {
        IsoDeadBody cadaver = cadaver();
        HumanVisual peca = copia(cadaver.getHumanVisual());
        GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido(GoreCorte.RAMO.get("cotovelo_E"), 0.5f, true);
        GoreCorte.fixosSoDaPeca(peca, corte);
        int foram = GoreCorte.tirarFixosQueForam(cadaver, corte);
        conferir("antebraco_leva_o_dele", tipos(peca).equals(List.of(ANTEBRACO_E, TEXTURA_DO_ANTEBRACO, MARCA_DO_CORPO)), "peca=" + tipos(peca));
        conferir("antebraco_cadaver_perde_o_que_foi", foram == 1 && tipos(cadaver.getHumanVisual()).equals(List.of(CABECA, COXA_D, TEXTURA_DO_ANTEBRACO,
                MARCA_DO_CORPO)), "cadaver=" + tipos(cadaver.getHumanVisual()));
        IsoDeadBody outro = cadaver();
        GoreCorteLivre.Pedido mao = new GoreCorteLivre.Pedido(GoreCorte.RAMO.get("punho_E"), 0.5f, true);
        HumanVisual daMao = copia(outro.getHumanVisual());
        GoreCorte.fixosSoDaPeca(daMao, mao);
        conferir("mao_nao_leva_o_do_antebraco", GoreCorte.tirarFixosQueForam(outro, mao) == 0 && !tipos(daMao).contains(ANTEBRACO_E)
                && tipos(outro.getHumanVisual()).contains(ANTEBRACO_E), "peca=" + tipos(daMao));
    }

    static void pescoco() throws Exception {
        for (GoreCorteLivre.Pedido corte : List.of(new GoreCorteLivre.Pedido(GoreCorte.RAMO.get("pescoco"), 0.5f, true),
                new GoreCorteLivre.Pedido("Bip01_Neck", 0.5f, true))) {
            IsoDeadBody cadaver = cadaver();
            HumanVisual peca = copia(cadaver.getHumanVisual());
            GoreCorte.fixosSoDaPeca(peca, corte);
            int foram = GoreCorte.tirarFixosQueForam(cadaver, corte);
            conferir("cabeca_cortada_leva_o_curativo_" + corte.osso(), tipos(peca).equals(List.of(CABECA, TEXTURA_DO_ANTEBRACO, MARCA_DO_CORPO)),
                    "peca=" + tipos(peca));
            conferir("cadaver_sem_cabeca_perde_o_curativo_" + corte.osso(), foram == 1 && !tipos(cadaver.getHumanVisual()).contains(CABECA)
                    && tipos(cadaver.getHumanVisual()).contains(ANTEBRACO_E), "cadaver=" + tipos(cadaver.getHumanVisual()));
        }
    }

    static void planos() throws Exception {
        for (String plano : new TreeMap<>(GoreCabeca.ROUPAS).keySet()) {
            boolean chapeuVai = GoreCabeca.ROUPAS.get(plano).contains("base:hat");
            IsoDeadBody cadaver = cadaver();
            HumanVisual peca = copia(cadaver.getHumanVisual());
            GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, true, plano, false);
            GoreCorte.fixosSoDaPeca(peca, corte);
            int foram = GoreCorte.tirarFixosQueForam(cadaver, corte);
            boolean naPeca = tipos(peca).contains(CABECA);
            boolean noCadaver = tipos(cadaver.getHumanVisual()).contains(CABECA);
            conferir("plano_" + plano + "_curativo_vai_como_o_chapeu", naPeca == chapeuVai && noCadaver != chapeuVai && foram == (chapeuVai ? 1 : 0)
                    && !tipos(peca).contains(ANTEBRACO_E) && !tipos(peca).contains(COXA_D), "chapeu_vai=" + chapeuVai + " peca=" + tipos(peca)
                    + " cadaver=" + tipos(cadaver.getHumanVisual()));
        }
        conferir("planos_conferidos_sao_os_oito", GoreCabeca.ROUPAS.size() == 8 && GoreCabeca.ROUPAS.keySet().equals(GoreCabeca.PLANOS.keySet()),
                "planos=" + new TreeMap<>(GoreCabeca.ROUPAS).keySet());
    }

    static void celulas() throws Exception {
        IsoDeadBody cadaver = cadaver();
        HumanVisual peca = copia(cadaver.getHumanVisual());
        GoreCorte.fixosSoDaPeca(peca, null);
        conferir("pedaco_de_celulas_nao_leva_fixo_e_o_dono_fica", tipos(peca).equals(List.of(TEXTURA_DO_ANTEBRACO, MARCA_DO_CORPO))
                && GoreCorte.tirarFixosQueForam(cadaver, null) == 0 && tipos(cadaver.getHumanVisual()).size() == 5, "peca=" + tipos(peca));
    }

    static void cintura() throws Exception {
        IsoDeadBody cadaver = cadaver();
        HumanVisual peca = copia(cadaver.getHumanVisual());
        GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido(GoreCorteLivre.OSSO_DA_CINTURA, 0.4f, true);
        GoreCorte.fixosSoDaPeca(peca, corte);
        int foram = GoreCorte.tirarFixosQueForam(cadaver, corte);
        conferir("metade_de_baixo_leva_so_o_da_coxa", tipos(peca).equals(List.of(COXA_D, TEXTURA_DO_ANTEBRACO, MARCA_DO_CORPO)) && foram == 1
                && tipos(cadaver.getHumanVisual()).equals(List.of(CABECA, ANTEBRACO_E, TEXTURA_DO_ANTEBRACO, MARCA_DO_CORPO)),
                "peca=" + tipos(peca) + " cadaver=" + tipos(cadaver.getHumanVisual()));
    }

    static void emVida() throws Exception {
        IsoZombie zumbi = (IsoZombie) semConstrutor(IsoZombie.class);
        HumanVisual visual = new HumanVisual(zumbi);
        campo(zumbi, "humanVisual", visual);
        for (String tipo : TODOS) {
            visual.getBodyVisuals().add(visual(tipo));
        }
        GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido("Bip01_Neck", 0.5f, true);
        int foram = GoreCorte.tirarFixosQueForam(zumbi, corte);
        boolean esperaMudanca = tipos(visual).contains(CABECA);
        GoreVisual.aplicarMudancas(zumbi);
        conferir("zumbi_vivo_perde_o_curativo_da_cabeca_que_voou", foram == 1 && esperaMudanca && tipos(visual).equals(List.of(ANTEBRACO_E, COXA_D,
                TEXTURA_DO_ANTEBRACO)), "zumbi=" + tipos(visual));
    }

    static void textura() throws Exception {
        ItemVisual v = visual(TEXTURA_DO_ANTEBRACO);
        ItemVisual marca = new ItemVisual();
        marca.setClothingItemName(MARCA_DO_CORPO);
        conferir("decalque_e_marca_do_gore_nao_sao_fixos", GoreCorte.ossoDoFixo(v) == null && GoreCorte.ossoDoFixo(marca) == null
                && "Bip01_Head".equals(GoreCorte.ossoDoFixo(visual(CABECA))), "");
    }

    static void ligacoes() throws Exception {
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        conferir("pedaco_filtra_os_fixos_no_nascimento", chama(corte, "vestirParte", "fixosSoDaPeca") == 1, "");
        for (String metodo : List.of("soltarDoCadaver", "soltarParteLivre", "soltarParteCabeca", "soltarParte", "nascerMetadeDeBaixo")) {
            conferir("dono_perde_os_que_foram_" + metodo, chama(corte, metodo, "tirarFixosQueForam") == 1
                    && ordem(corte, metodo, "vestirParte", "tirarFixosQueForam"), "chamadas=" + chama(corte, metodo, "tirarFixosQueForam"));
        }
        conferir("pedaco_do_cadaver_copia_antes_e_filtra_depois", ordem(corte, "soltarDoCadaver", "load", "tirarMarcasDoCadaver", "colocar", "vestirParte",
                "tirarFixosQueForam"), "");
        conferir("pedaco_de_celulas_nao_tira_do_dono", chama(corte, "soltarPedaco", "tirarFixosQueForam") == 0 && chama(corte, "soltarPedaco", "vestirParte") == 1, "");
        conferir("cliente_tira_do_cadaver_no_corte", chama(corte, "depoisDoCorteNoCadaverCliente", "tirarFixosQueForam") == 1
                && chama(corte, "cabecaNoCadaverCliente", "tirarFixosQueForam") == 1, "");
    }

    static IsoDeadBody cadaver() throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", true);
        HumanVisual visual = new HumanVisual(c);
        campo(c, "baseVisual", visual);
        for (String tipo : TODOS) {
            visual.getBodyVisuals().add(visual(tipo));
        }
        ItemVisual marca = new ItemVisual();
        marca.setClothingItemName(MARCA_DO_CORPO);
        visual.getBodyVisuals().add(marca);
        return c;
    }

    static HumanVisual copia(HumanVisual de) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        HumanVisual nova = new HumanVisual(c);
        for (ItemVisual v : de.getBodyVisuals()) {
            ItemVisual n = new ItemVisual();
            n.copyFrom(v);
            nova.getBodyVisuals().add(n);
        }
        return nova;
    }

    static ItemVisual visual(String tipo) {
        ItemVisual v = new ItemVisual();
        v.setItemType(tipo);
        v.setClothingItemName(tipo.substring("Base.".length()));
        return v;
    }

    static List<String> tipos(HumanVisual visual) {
        List<String> saida = new ArrayList<>();
        for (ItemVisual v : visual.getBodyVisuals()) {
            saida.add(v.getItemType() != null ? v.getItemType() : v.getClothingItemName());
        }
        return saida;
    }

    @SuppressWarnings("unchecked")
    static void registrar(String tipo, String osso) throws Exception {
        ClothingItem roupa = (ClothingItem) semConstrutor(ClothingItem.class);
        roupa.attachBone = osso;
        Object estado = semConstrutor(Class.forName("zombie.asset.Asset$PRIVATE"));
        campo(estado, "currentState", zombie.asset.Asset.State.EMPTY);
        campo(roupa, "priv", estado);
        Item script = (Item) semConstrutor(Item.class);
        campo(script, "clothingItemAsset", roupa);
        Object itens = ler(ScriptManager.instance, "items");
        ((Map<String, Object>) ler(itens, "fullTypeToScriptMap")).put(tipo, script);
    }

    private static boolean ordem(String recurso, String metodo, String... alvos) throws Exception {
        for (MethodModel m : classe(recurso).methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            int proximo = 0;
            for (CodeElement elemento : m.code().get()) {
                if (proximo < alvos.length && elemento instanceof InvokeInstruction chamada && chamada.name().equalsString(alvos[proximo])) {
                    proximo++;
                }
            }
            if (proximo == alvos.length) {
                return true;
            }
        }
        return false;
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        int chamadas = 0;
        boolean achou = false;
        for (MethodModel m : classe(recurso).methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            achou = true;
            for (CodeElement elemento : m.code().get()) {
                if (elemento instanceof InvokeInstruction chamada && chamada.name().equalsString(alvo)) {
                    chamadas++;
                }
            }
        }
        return achou ? chamadas : -1;
    }

    private static ClassModel classe(String recurso) throws Exception {
        try (InputStream in = GoreFixoNaPecaMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                throw new IllegalStateException("sem " + recurso);
            }
            return ClassFile.of().parse(in.readAllBytes());
        }
    }

    private static Object ler(Object dono, String nome) throws Exception {
        for (Class<?> c = dono.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(nome)) {
                    f.setAccessible(true);
                    return f.get(dono);
                }
            }
        }
        throw new NoSuchFieldException(nome + " em " + dono.getClass().getName());
    }

    private static Object semConstrutor(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field campo = classe.getDeclaredField("theUnsafe");
        campo.setAccessible(true);
        Object unsafe = campo.get(null);
        return classe.getMethod("allocateInstance", Class.class).invoke(unsafe, tipo);
    }

    private static void campo(Object dono, String nome, Object valor) throws Exception {
        for (Class<?> c = dono.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(nome)) {
                    f.setAccessible(true);
                    f.set(dono, valor);
                    return;
                }
            }
        }
        throw new NoSuchFieldException(nome + " em " + dono.getClass().getName());
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
