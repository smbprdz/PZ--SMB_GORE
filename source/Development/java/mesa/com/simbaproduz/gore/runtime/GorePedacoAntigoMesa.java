package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.objects.IsoDeadBody;

public final class GorePedacoAntigoMesa {
    private static final String COTO = "SMBGORE_Coto_";
    private static final String LIVRE = "SMBGORE_Livre_";
    private static int falhas;

    private GorePedacoAntigoMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        for (String corte : GoreCorte.CORTES) {
            for (String estado : new String[] {"limpo", "destruido"}) {
                IsoDeadBody pedaco = corpo(true, COTO + corte + "_corpo_" + estado, COTO + corte + "_parte_" + estado);
                String marca = GoreCorte.marcaDoPedacoAntigo(pedaco);
                conferir("antigo_" + corte + "_" + estado + "_ganha_a_marca_livre", marca != null && marca.equals(GoreCorte.marcaNoCadaver(corte, true)), marca);
            }
        }
        conferir("antigo_com_cortes_herdados_ganha_a_marca_do_pedaco", GoreCorte.marcaNoCadaver("punho_D", true).equals(GoreCorte.marcaDoPedacoAntigo(
                corpo(true, LIVRE + "bracoE_corpo_50", COTO + "joelho_D_corpo_limpo", COTO + "punho_D_corpo_limpo", COTO + "punho_D_parte_limpo"))), "");
        conferir("pedaco_novo_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true, GoreCorte.marcaNoCadaver("punho_D", false),
                GoreCorte.marcaNoCadaver("punho_D", true))) == null, "");
        conferir("pedaco_com_parte_livre_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true, LIVRE + "bracoE_parte_50", COTO + "punho_D_corpo_limpo",
                COTO + "punho_D_parte_limpo")) == null, "");
        conferir("cadaver_com_corte_coto_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true, COTO + "cotovelo_E_corpo_limpo", COTO + "pescoco_corpo_destruido")) == null, "");
        conferir("cadaver_inteiro_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true)) == null, "");
        conferir("cabeca_por_plano_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true, LIVRE + "cabeca_parte_calota")) == null, "");
        conferir("metade_de_baixo_nao_muda", GoreCorte.marcaDoPedacoAntigo(corpo(true, LIVRE + "cintura_parte_30_limpa_1a")) == null, "");
        conferir("nada_nao_muda", GoreCorte.marcaDoPedacoAntigo(null) == null, "");
        IsoDeadBody deDois = corpo(true, LIVRE + "antebracoE_parte_10", LIVRE + "antebracoE_corpo_90");
        List<String> antesDeDois = marcas(deDois);
        tabela(deDois);
        GoreSemSaque.carregou(deDois);
        conferir("pedaco_de_dois_planos_abre_igual", GoreCorte.marcaDoPedacoAntigo(deDois) == null && antesDeDois.equals(marcas(deDois))
                && GoreCorteLivre.pedidosDoVisual(deDois.getHumanVisual()).size() == 2, "marcas=" + marcas(deDois));
        IsoDeadBody soComAParte = corpo(true, LIVRE + "antebracoE_parte_10");
        List<String> antesSoParte = marcas(soComAParte);
        tabela(soComAParte);
        GoreSemSaque.carregou(soComAParte);
        conferir("pedaco_sem_a_marca_de_baixo_abre_como_hoje", antesSoParte.equals(marcas(soComAParte))
                && GoreCorteLivre.pedidosDoVisual(soComAParte.getHumanVisual()).size() == 1, "marcas=" + marcas(soComAParte));

        naCargaFicaSoOQueEDele();

        IsoDeadBody semItem = corpo(true, COTO + "joelho_E_corpo_limpo", COTO + "joelho_E_parte_limpo");
        List<String> antes = marcas(semItem);
        long convertidosAntes = numero(GoreCorte.contagem(), "pedacos_antigos_convertidos");
        boolean convertido = GoreCorte.converterPedacoAntigo(semItem);
        conferir("sem_o_item_de_script_nada_muda", !convertido && antes.equals(marcas(semItem))
                && numero(GoreCorte.contagem(), "pedacos_antigos_convertidos") == convertidosAntes, "marcas=" + marcas(semItem));

        IsoDeadBody naCarga = corpo(true, COTO + "punho_E_corpo_limpo", COTO + "punho_E_parte_limpo");
        tabela(naCarga);
        campo(naCarga, "fakeDead", true);
        campo(naCarga, "reanimateTime", 5.0f);
        List<String> antesDaCarga = marcas(naCarga);
        GoreSemSaque.carregou(naCarga);
        conferir("carga_do_pedaco_antigo_segue_inteira", !falsoMorto(naCarga) && naCarga.getReanimateTime() < 0.0f && antesDaCarga.equals(marcas(naCarga)),
                "falso_morto=" + falsoMorto(naCarga) + " reanimar=" + naCarga.getReanimateTime() + " marcas=" + marcas(naCarga));
        IsoDeadBody cadaver = corpo(true, COTO + "cotovelo_D_corpo_limpo");
        tabela(cadaver);
        campo(cadaver, "fakeDead", true);
        List<String> antesDoCadaver = marcas(cadaver);
        GoreSemSaque.carregou(cadaver);
        conferir("carga_de_cadaver_nao_e_tocada", falsoMorto(cadaver) && antesDoCadaver.equals(marcas(cadaver)), "marcas=" + marcas(cadaver));

        String semSaque = "com/simbaproduz/gore/runtime/GoreSemSaque.class";
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        conferir("carga_chama_a_conversao", chama(semSaque, "carregou", "converterPedacoAntigo") == 1, "");
        conferir("conversao_poe_a_marca_e_so_depois_tira_as_herdadas", chama(corte, "converterPedacoAntigo", "colocar") == 1
                && chama(corte, "converterPedacoAntigo", "marcaDoPedacoAntigo") == 1 && chama(corte, "converterPedacoAntigo", "tirarHerdadasDoPedacoAntigo") == 1
                && depois(corte, "converterPedacoAntigo", "colocar", "tirarHerdadasDoPedacoAntigo")
                && apaga(corte, "converterPedacoAntigo") == 0 && apaga(corte, "marcaDoPedacoAntigo") == 0, "");

        String desenhoDoJogo = "ZedDmg_BELLY_Bullet";
        IsoDeadBody salvo = corpo(true, COTO + "joelho_E_corpo_limpo", COTO + "pescoco_corpo_limpo", COTO + "punho_D_corpo_limpo", COTO + "punho_D_parte_limpo",
                COTO + "cotovelo_E_corpo_pendurado", desenhoDoJogo);
        String tipoAntes = GoreParte.tipoDaParte(salvo);
        String daParte = GoreCorte.marcaDoPedacoAntigo(salvo);
        adicionar(salvo, daParte);
        int tiradas = GoreCorte.tirarHerdadasDoPedacoAntigo(salvo.getHumanVisual());
        List<String> aberto = marcas(salvo);
        conferir("antigo_aberto_fica_so_com_as_marcas_de_parte", tiradas == 4
                && aberto.equals(List.of(COTO + "punho_D_parte_limpo", desenhoDoJogo, daParte)), "tiradas=" + tiradas + " marcas=" + aberto);
        conferir("antigo_aberto_continua_o_mesmo_item", tipoAntes != null && tipoAntes.equals(GoreParte.tipoDaParte(salvo)) && GoreParte.ehParte(salvo),
                "antes=" + tipoAntes + " depois=" + GoreParte.tipoDaParte(salvo));
        IsoDeadBody reaberto = corpo(true, aberto.toArray(new String[0]));
        conferir("antigo_fechado_e_aberto_de_novo_nao_muda_mais", GoreCorte.marcaDoPedacoAntigo(reaberto) == null
                && GoreCorte.tirarHerdadasDoPedacoAntigo(reaberto.getHumanVisual()) == 0 && aberto.equals(marcas(reaberto))
                && tipoAntes.equals(GoreParte.tipoDaParte(reaberto)), "marcas=" + marcas(reaberto));
        IsoDeadBody cadaverAntigo = corpo(true, COTO + "punho_D_corpo_limpo", COTO + "pescoco_corpo_limpo");
        conferir("cadaver_antigo_nao_e_convertido", GoreCorte.marcaDoPedacoAntigo(cadaverAntigo) == null, "");

        System.out.println(falhas == 0 ? "MESA_PEDACO_ANTIGO_PASS build=" + rotulo : "MESA_PEDACO_ANTIGO_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void naCargaFicaSoOQueEDele() throws Exception {
        String baixo = LIVRE + "cintura_parte_30_derramada_1a";
        String cima = LIVRE + "cintura_corpo_30_derramada_1a";
        List<String> dele = new ArrayList<>(List.of(baixo, LIVRE + "canelaE_corpo_50", COTO + "joelho_D_corpo_limpo"));
        dele.addAll(GoreCorteLivre.companheirosQueFicam(List.of(baixo)));
        List<String> comTripa = new ArrayList<>(List.of(LIVRE + "bracoD_parte_50", cima));
        comTripa.addAll(GoreCorteLivre.companheirosQueFicam(List.of(cima)));
        salvo("braco_direito_perde_o_coto_do_esquerdo", null, List.of(LIVRE + "bracoD_parte_50", LIVRE + "antebracoD_corpo_90"), COTO + "cotovelo_E_corpo_limpo");
        salvo("cabeca_perde_o_coto_do_braco_e_guarda_o_tampo", null, List.of(LIVRE + "pescoco_parte_50", LIVRE + "cabeca_corpo_calota"), COTO + "cotovelo_E_corpo_limpo",
                LIVRE + "antebracoD_corpo_10", COTO + "cotovelo_D_corpo_pendurado");
        salvo("metade_de_baixo_guarda_as_pernas_e_o_que_e_da_borda", null, dele, COTO + "cotovelo_D_corpo_limpo", COTO + "pescoco_corpo_limpo", LIVRE + "bracoE_corpo_50");
        salvo("braco_de_quem_perdeu_a_metade_nao_leva_tripa", null, List.of(LIVRE + "bracoD_parte_50"), comTripa.subList(1, comTripa.size()).toArray(new String[0]));
        salvo("canela_nao_leva_a_coxa_da_outra_perna", null, List.of(LIVRE + "canelaE_parte_10", LIVRE + "canelaE_corpo_90"), LIVRE + "coxaD_corpo_50");
        salvo("coxa_guarda_a_canela_cortada_e_perde_o_corpo_do_proprio_corte", null, List.of(LIVRE + "coxaD_parte_50", COTO + "joelho_D_corpo_limpo"),
                LIVRE + "coxaD_corpo_50", COTO + "punho_E_corpo_limpo");
        salvo("mao_perde_o_corpo_do_proprio_corte", null, List.of(LIVRE + "antebracoD_parte_90"), COTO + "punho_D_corpo_limpo");
        for (String borda : new String[] {"limpa", "rasgada", "derramada"}) {
            String metade = LIVRE + "cintura_parte_20_" + borda + "_2b";
            List<String> inteira = new ArrayList<>(List.of(metade));
            inteira.addAll(GoreCorteLivre.companheirosQueFicam(List.of(metade)));
            salvo("metade_" + borda + "_perde_so_o_coto_do_braco", null, inteira, COTO + "cotovelo_E_corpo_limpo");
            salvo("metade_" + borda + "_sem_companheira_nao_ganha_nenhuma", null, List.of(metade), COTO + "pescoco_corpo_limpo");
        }
        salvo("fragmento_do_estouro_intocado", GorePreFratura.texto("bracoE", 0, 1), List.of(LIVRE + "bracoE_parte_10", COTO + "pescoco_corpo_limpo", LIVRE + "coxaD_corpo_50"));
        salvo("pedaco_da_0_4_0_igual", null, List.of(LIVRE + "coxaD_parte_50", LIVRE + "canelaD_corpo_10"));
        salvo("tampo_da_0_4_0_igual", null, List.of(LIVRE + "cabeca_parte_calota"));
        salvo("metade_da_0_4_0_igual", null, dele);
        conferir("mesa_tem_borda_e_tripa_de_verdade", dele.size() > 3 && comTripa.size() > 2, "de_baixo=" + dele + " de_cima=" + comTripa);
    }

    private static void salvo(String nome, String fragmento, List<String> dele, String... herdadas) throws Exception {
        List<String> todas = new ArrayList<>(List.of(herdadas));
        todas.addAll(dele);
        IsoDeadBody c = corpo(true, todas.toArray(new String[0]));
        tabela(c);
        if (fragmento != null) {
            c.getModData().rawset(GorePreFratura.CHAVE_DO_PEDACO, fragmento);
        }
        long antes = numero(GoreCorte.contagem(), "marcas_do_cadaver_fora_do_pedaco");
        long convertidos = numero(GoreCorte.contagem(), "pedacos_antigos_convertidos");
        GoreSemSaque.carregou(c);
        List<String> primeira = marcas(c);
        long tiradas = numero(GoreCorte.contagem(), "marcas_do_cadaver_fora_do_pedaco") - antes;
        GoreSemSaque.carregou(c);
        conferir("carga_" + nome, primeira.equals(dele) && marcas(c).equals(primeira) && tiradas == herdadas.length
                && numero(GoreCorte.contagem(), "marcas_do_cadaver_fora_do_pedaco") - antes == tiradas
                && numero(GoreCorte.contagem(), "pedacos_antigos_convertidos") == convertidos, "tiradas=" + tiradas + " de " + herdadas.length + " marcas=" + primeira);
    }

    private static void adicionar(IsoDeadBody c, String nome) {
        zombie.core.skinnedmodel.visual.ItemVisual v = new zombie.core.skinnedmodel.visual.ItemVisual();
        v.setClothingItemName(nome);
        c.getHumanVisual().getBodyVisuals().add(v);
    }

    private static boolean depois(String recurso, String metodo, String primeiro, String segundo) throws Exception {
        byte[] bytes;
        try (java.io.InputStream in = GorePedacoAntigoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return false;
            }
            bytes = in.readAllBytes();
        }
        java.lang.classfile.ClassModel classe = java.lang.classfile.ClassFile.of().parse(bytes);
        for (java.lang.classfile.MethodModel m : classe.methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            boolean viuPrimeiro = false;
            for (java.lang.classfile.CodeElement elemento : m.code().get()) {
                if (elemento instanceof java.lang.classfile.instruction.InvokeInstruction chamada) {
                    if (chamada.name().equalsString(primeiro)) {
                        viuPrimeiro = true;
                    } else if (chamada.name().equalsString(segundo)) {
                        return viuPrimeiro;
                    }
                }
            }
        }
        return false;
    }

    private static int apaga(String recurso, String metodo) throws Exception {
        int total = 0;
        for (String nome : new String[] {"remove", "removeIf", "clear", "tirarMarcas", "removeBodyVisualFromItemType"}) {
            total += Math.max(0, chama(recurso, metodo, nome));
        }
        return total;
    }

    private static long numero(String texto, String chave) {
        for (String parte : texto.split(" ")) {
            if (parte.startsWith(chave + "=")) {
                return Long.parseLong(parte.substring(chave.length() + 1));
            }
        }
        return -1L;
    }

    private static List<String> marcas(IsoDeadBody c) {
        List<String> lista = new ArrayList<>();
        HumanVisual visual = c.getHumanVisual();
        for (int i = 0; i < visual.getBodyVisuals().size(); i++) {
            lista.add(visual.getBodyVisuals().get(i).getClothingItemName());
        }
        return lista;
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        byte[] bytes;
        try (InputStream in = GorePedacoAntigoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return -1;
            }
            bytes = in.readAllBytes();
        }
        ClassModel classe = ClassFile.of().parse(bytes);
        int chamadas = 0;
        boolean achou = false;
        for (MethodModel m : classe.methods()) {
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

    private static IsoDeadBody corpo(boolean zumbi, String... marcas) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", zumbi);
        HumanVisual visual = new HumanVisual(c);
        campo(c, "baseVisual", visual);
        for (String marca : marcas) {
            ItemVisual v = new ItemVisual();
            v.setClothingItemName(marca);
            visual.getBodyVisuals().add(v);
        }
        return c;
    }

    private static void tabela(IsoDeadBody c) throws Exception {
        campo(c, "table", new KahluaTableImpl(new HashMap<>()));
    }

    private static boolean falsoMorto(IsoDeadBody c) throws Exception {
        Field f = IsoDeadBody.class.getDeclaredField("fakeDead");
        f.setAccessible(true);
        return f.getBoolean(c);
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
