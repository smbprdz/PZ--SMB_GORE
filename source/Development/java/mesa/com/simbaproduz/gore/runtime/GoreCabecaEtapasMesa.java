package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.iso.objects.IsoDeadBody;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ItemBodyLocation;

public final class GoreCabecaEtapasMesa {
    private static final String LIVRE = "SMBGORE_Livre_";
    private static final String CAMINHO = "media/models_x/skinned/smbgore/";
    private static final int FORMAS = 9;
    private static final Map<String, ModelInstance> PECAS = new HashMap<>();
    private static final String[] SITUACOES = {"homem", "homem_com_body", "mulher_body_em_teste", "mulher_body_em_teste_registro",
        "mulher_body_publicado", "mulher_body_esperando", "mulher_sem_body"};
    private static final String[][] RODADA_HOMEM = {
        {"bracoE_corpo_40", "livre_bracoe_corpo_40"},
        {"bracoD_corpo_60", "livre_bracod_corpo_60+livre_bracoe_corpo_40"},
        {"coxaD_corpo_60", "livre_bracod_corpo_60+livre_bracoe_corpo_40+livre_coxad_corpo_60"},
        {"coxaE_corpo_40", "livre_bracod_corpo_60+livre_bracoe_corpo_40+livre_coxad_corpo_60+livre_coxae_corpo_40"}};
    private static final String[][] RODADA_MULHER = {
        {"antebracoE_corpo_60", "livre_antebracoe_corpo_60"},
        {"bracoD_corpo_50", "livre_antebracoe_corpo_60+livre_bracod_corpo_50"},
        {"bracoE_corpo_70", "livre_bracod_corpo_50+livre_bracoe_corpo_70"},
        {"canelaD_corpo_60", "livre_bracod_corpo_50+livre_bracoe_corpo_70+livre_canelad_corpo_60"},
        {"canelaE_corpo_60", "livre_bracod_corpo_50+livre_bracoe_corpo_70+livre_canelad_corpo_60+livre_canelae_corpo_60"},
        {"coxaE_corpo_70", "livre_bracod_corpo_50+livre_bracoe_corpo_70+livre_canelad_corpo_60+livre_coxae_corpo_70"},
        {"canelaD_corpo_40", "livre_bracod_corpo_50+livre_bracoe_corpo_70+livre_canelad_corpo_40+livre_coxae_corpo_70"},
        {"coxaE_corpo_40", "livre_bracod_corpo_50+livre_bracoe_corpo_70+livre_canelad_corpo_40+livre_coxae_corpo_40"}};
    private static final String[][] SUPERADOS = {
        {"cabeca_corpo_calota+pescoco_corpo_50", "livre_pescoco_corpo_50", "livre_cabeca_corpo_calota"},
        {"cabeca_corpo_meiaE+pescoco_corpo_50", "livre_pescoco_corpo_50", "livre_cabeca_corpo_meiae"},
        {"cabeca_corpo_calota", "livre_cabeca_corpo_calota", ""},
        {"antebracoE_corpo_90+antebracoE_corpo_10", "livre_antebracoe_corpo_10", "livre_antebracoe_corpo_90"},
        {"canelaD_corpo_90+coxaD_corpo_50", "livre_coxad_corpo_50", "livre_canelad_corpo_90"},
        {"canelaE_corpo_60+coxaE_corpo_70", "livre_coxae_corpo_70", "livre_canelae_corpo_60"},
        {"bracoE_corpo_70+antebracoE_corpo_60", "livre_bracoe_corpo_70", "livre_antebracoe_corpo_60"}};
    private static final Map<String, String> TEXTURA_DA_RODADA = Map.ofEntries(Map.entry("bracoE_corpo_40", "SMBGORE\\Coto_cotovelo_corpo_limpo"),
        Map.entry("bracoD_corpo_60", "SMBGORE\\Coto_cotovelo_corpo_limpo"), Map.entry("coxaD_corpo_60", "SMBGORE\\Livre_coxa_limpo"),
        Map.entry("coxaE_corpo_40", "SMBGORE\\Livre_coxa_limpo"), Map.entry("antebracoE_corpo_60", "SMBGORE\\Coto_cotovelo_parte_limpo"),
        Map.entry("bracoD_corpo_50", "SMBGORE\\Coto_cotovelo_corpo_limpo"), Map.entry("bracoE_corpo_70", "SMBGORE\\Coto_cotovelo_corpo_limpo"),
        Map.entry("canelaD_corpo_60", "SMBGORE\\Coto_joelho_parte_limpo"), Map.entry("canelaE_corpo_60", "SMBGORE\\Coto_joelho_parte_limpo"),
        Map.entry("coxaE_corpo_70", "SMBGORE\\Livre_coxa_limpo"), Map.entry("canelaD_corpo_40", "SMBGORE\\Coto_joelho_parte_limpo"),
        Map.entry("cabeca_corpo_calota", "SMBGORE\\Livre_cabeca_corpo_calota"),
        Map.entry("cabeca_corpo_meiaE", "SMBGORE\\Livre_cabeca_corpo_meiaE"), Map.entry("pescoco_corpo_50", "SMBGORE\\Coto_pescoco_limpo"));
    private static final String[][] MEMBROS = {{"punho_E", "cotovelo_E"}, {"punho_D", "cotovelo_D"}, {"tornozelo_E", "joelho_E"}, {"tornozelo_D", "joelho_D"}};
    private static final String[] QUATRO_MEMBROS = {"cotovelo_E", "cotovelo_D", "joelho_E", "joelho_D"};
    private static final int SEMENTES = 256;
    private static final float P_CABECA_POR_PLANO = 0.6f;
    private static final List<String> P_PLANOS = List.copyOf(new TreeSet<>(GoreCabeca.PLANOS.keySet()));
    private static int falhas;
    private static int proximoId = 930000;
    private static long estados;
    private static long passos;
    private static long passosDaCabeca;
    private static String primeiraFalha = "";

    private GoreCabecaEtapasMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        tabela();
        igualAoP();
        decisao();
        pescocoLivre();
        todasAsOrdens();
        c7NaOrdemDaRodada();
        vivoEOutroJogador();
        tocoPeloNomeDoJogo();
        proximoCorteFixo();
        tocosDesenhados();
        quatroNomesReais();
        ligacoesDoPontoUnico();
        quatroMembrosEPlano();
        pedacoDeCadaEtapa();
        mandibulaEmVida();
        roupaDeCadaPlano();
        ligacoes();
        System.out.println(falhas == 0 ? "MESA_CABECA_ETAPAS_PASS build=" + rotulo : "MESA_CABECA_ETAPAS_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static String pPlanoNoCadaver(String corte, long semente) {
        if (!"pescoco".equals(corte) || GoreSemente.uniforme(semente, 702) >= P_CABECA_POR_PLANO) {
            return null;
        }
        return P_PLANOS.get(Math.min(P_PLANOS.size() - 1, (int) (GoreSemente.uniforme(semente, 703) * P_PLANOS.size())));
    }

    private static String pEscolher(List<String> livres, long semente) {
        if (livres.isEmpty()) {
            return null;
        }
        int i = Math.min(livres.size() - 1, (int) (GoreSemente.uniforme(semente, 701) * livres.size()));
        return livres.get(i);
    }

    private static List<String> pLivres(List<String> feitos) {
        List<String> livres = new ArrayList<>();
        for (String corte : GoreCorte.CORTES) {
            if (!GoreCorte.bloqueado(corte, feitos)) {
                livres.add(corte);
            }
        }
        return livres;
    }

    private static boolean pCortadoEmLivre(String corte, Map<String, Float> pontos) {
        GoreCorteLivre.Pedido livre = corte == null ? null : GoreCorte.LIVRE_NO_CADAVER.get(corte);
        if (livre == null) {
            return false;
        }
        if (GoreCorte.naCabeca(livre.osso())) {
            for (String osso : pontos.keySet()) {
                if (GoreCorte.naCabeca(osso)) {
                    return true;
                }
            }
            return false;
        }
        Float feito = pontos.get(livre.osso());
        return feito != null && feito <= livre.fracao() || GoreCorteLivre.cortadoAcima(livre.osso(), pontos.keySet());
    }

    private static List<String> pCortesFeitos(IsoDeadBody cadaver) {
        List<String> feitos = new ArrayList<>(GoreCorte.cortesDoCadaver(cadaver));
        Map<String, Float> ossos = GoreCorte.pontosCortadosEmLivre(cadaver.getHumanVisual());
        for (String corte : GoreCorte.CORTES) {
            if (!feitos.contains(corte) && pCortadoEmLivre(corte, ossos)) {
                feitos.add(corte);
            }
        }
        return feitos;
    }

    private static boolean pCabecaCortada(IsoDeadBody cadaver) {
        if (GoreCorte.cortesDoCadaver(cadaver).contains("pescoco")) {
            return true;
        }
        for (GoreCorteLivre.Pedido feito : GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual())) {
            if (GoreCorte.naCabeca(feito.osso())) {
                return true;
            }
        }
        return false;
    }

    private static String doP(IsoDeadBody cadaver, long semente) {
        List<String> livres = pLivres(pCortesFeitos(cadaver));
        if (pCabecaCortada(cadaver)) {
            livres.remove("pescoco");
        }
        String corte = pEscolher(livres, semente);
        if (corte == null) {
            return null;
        }
        String plano = pPlanoNoCadaver(corte, semente);
        return plano != null ? GoreCabeca.NA_MARCA + "_" + plano : corte;
    }

    private static GoreCabecaEtapas.Etapa etapa(String nome) {
        for (GoreCabecaEtapas.Etapa e : GoreCabecaEtapas.NO_CADAVER) {
            if (e.nome().equals(nome)) {
                return e;
            }
        }
        return null;
    }

    private static String marcaDoPlano(String plano, boolean parte) {
        return GoreCorteLivre.marcaDaCabeca(plano, parte);
    }

    private static void tabela() {
        List<GoreCabecaEtapas.Etapa> t = GoreCabecaEtapas.NO_CADAVER;
        GoreCabecaEtapas.Etapa plano = etapa("plano");
        GoreCabecaEtapas.Etapa pescoco = etapa("pescoco");
        conferir("tabela_do_cadaver_tem_duas_etapas_um_dos_oito_e_depois_pescoco", t.size() == 2 && t.get(0) == plano && t.get(1) == pescoco, "tabela=" + t);
        boolean itens = true;
        for (String p : P_PLANOS) {
            itens &= GoreCabeca.ITEM.get(p) != null && GoreCabeca.ITEM.get(p).equals(plano.item(p)) && marcaDoPlano(p, false).equals(plano.marca(p, false))
                    && marcaDoPlano(p, true).equals(plano.marca(p, true));
        }
        conferir("primeira_etapa_e_os_oito_planos_na_ordem_do_p_com_60_por_cento", plano != null && plano.planos().equals(P_PLANOS) && plano.planos().size() == 8
                && plano.chance() == P_CABECA_POR_PLANO && GoreCabeca.OSSO.equals(plano.osso()) && itens && plano.levaNoPedaco().isEmpty(), String.valueOf(plano));
        conferir("pescoco_e_o_corte_de_pescoco_de_hoje_e_da_a_cabeca", pescoco != null && !pescoco.dePlano()
                && pescoco.marca(null, false).equals(GoreCorte.marcaNoCadaver("pescoco", false)) && pescoco.marca(null, true).equals(GoreCorte.marcaNoCadaver("pescoco", true))
                && "ParteCabeca".equals(pescoco.item(null)) && pescoco.item(null).equals(GoreParte.ITEM_DO_COTO.get("pescoco"))
                && pescoco.levaNoPedaco().contains(GoreCabecaEtapas.TODOS_OS_PLANOS), String.valueOf(pescoco));
        conferir("teto_de_vagas_continua_5", GoreCorteLivre.CORTES_MAX == 5, "CORTES_MAX=" + GoreCorteLivre.CORTES_MAX);
    }

    private static List<List<String>> estadosDosMembros() {
        List<List<String>> lista = new ArrayList<>();
        lista.add(new ArrayList<>());
        for (String[] membro : MEMBROS) {
            List<List<String>> novos = new ArrayList<>();
            String baixo = GoreCorte.marcaNoCadaver(membro[0], false);
            String cima = GoreCorte.marcaNoCadaver(membro[1], false);
            for (List<String> antes : lista) {
                for (String[] opcao : new String[][] {{}, {baixo}, {cima}, {baixo, cima}}) {
                    List<String> m = new ArrayList<>(antes);
                    m.addAll(List.of(opcao));
                    novos.add(m);
                }
            }
            lista = novos;
        }
        return lista;
    }

    private static void igualAoP() throws Exception {
        String[][] daVida = {{}, {LIVRE + "bracoE_corpo_50"}, {LIVRE + "coxaD_corpo_40"}, {LIVRE + "cintura_corpo_30_limpa_1a"}};
        long total = 0;
        long iguais = 0;
        long cabecas = 0;
        long pescocos = 0;
        Map<String, Integer> planos = new TreeMap<>();
        String primeiraDiferenca = "";
        for (String[] vida : daVida) {
            for (List<String> membros : estadosDosMembros()) {
                List<String> marcas = new ArrayList<>(List.of(vida));
                marcas.addAll(membros);
                IsoDeadBody c = corpo(marcas.toArray(new String[0]));
                for (long s = 1; s <= 64; s++) {
                    long semente = s * 7919L + marcas.size();
                    String novo = GoreCorteCadaver.decidirCorte(c, semente);
                    String velho = doP(c, semente);
                    total++;
                    if (java.util.Objects.equals(novo, velho)) {
                        iguais++;
                    } else if (primeiraDiferenca.isEmpty()) {
                        primeiraDiferenca = "marcas=" + marcas + " semente=" + semente + " agora=" + novo + " p=" + velho;
                    }
                    String plano = novo == null ? null : GoreCorteLivre.planoDoNome(novo);
                    if (plano != null) {
                        cabecas++;
                        planos.merge(plano, 1, Integer::sum);
                    } else if ("pescoco".equals(novo)) {
                        cabecas++;
                        pescocos++;
                    }
                }
            }
        }
        conferir("primeiro_golpe_de_cabeca_igual_ao_do_p_com_a_mesma_semente", iguais == total && cabecas > 0 && planos.keySet().equals(new TreeSet<>(P_PLANOS)) && pescocos > 0,
                "comparacoes=" + total + " iguais=" + iguais + " golpes_na_cabeca=" + cabecas + " pescoco_direto=" + pescocos + " planos=" + planos + " " + primeiraDiferenca);
        IsoDeadBody inteiro = corpo();
        long plano = 0;
        long pescoco = 0;
        for (long s = 1; s <= 20000; s++) {
            GoreCabecaEtapas.Golpe g = GoreCorteCadaver.golpeNaCabeca(inteiro, List.of(), s);
            if (g != null && g.plano() != null) {
                plano++;
            } else if (g != null) {
                pescoco++;
            }
        }
        double fracao = plano / (double) (plano + pescoco);
        conferir("cadaver_inteiro_60_por_cento_plano_40_pescoco_direto", fracao > 0.57 && fracao < 0.63 && plano + pescoco == 20000,
                String.format(Locale.ROOT, "plano=%d pescoco=%d fracao=%.4f", plano, pescoco, fracao));
    }

    private static Set<String> saidas(IsoDeadBody c) {
        List<String> feitos = GoreCorte.cortesFeitosNoCadaver(c);
        Set<String> marcas = new TreeSet<>();
        for (long s = 1; s <= SEMENTES; s++) {
            GoreCabecaEtapas.Golpe g = GoreCorteCadaver.golpeNaCabeca(c, feitos, s * 104729L);
            marcas.add(g == null ? "nada" : g.marca(false));
        }
        return marcas;
    }

    private static Set<String> todasAsSaidas() {
        Set<String> todas = new TreeSet<>();
        for (String p : P_PLANOS) {
            todas.add(marcaDoPlano(p, false));
        }
        todas.add(GoreCorte.marcaNoCadaver("pescoco", false));
        return todas;
    }

    private static void decisao() throws Exception {
        Set<String> doInteiro = saidas(corpo());
        conferir("cadaver_sem_corte_de_cabeca_pode_dar_os_oito_planos_ou_o_pescoco", doInteiro.equals(todasAsSaidas()), "saidas=" + doInteiro);
        StringBuilder errados = new StringBuilder();
        for (String plano : P_PLANOS) {
            Set<String> depois = saidas(corpo(marcaDoPlano(plano, false)));
            if (!depois.equals(Set.of(GoreCorte.marcaNoCadaver("pescoco", false)))) {
                errados.append(plano).append("->").append(depois).append(' ');
            }
        }
        conferir("depois_de_qualquer_plano_o_proximo_e_o_pescoco", errados.length() == 0, "errados=" + errados);
        String[][] fechados = {{LIVRE + "cabeca_corpo_calota", LIVRE + "pescoco_corpo_50"}, {LIVRE + "pescoco_corpo_50"}, {LIVRE + "pescoco_corpo_70"},
            {LIVRE + "cabeca_corpo_mandibula", LIVRE + "pescoco_corpo_50"}, {LIVRE + "cabeca_corpo_rosto", LIVRE + "pescoco_corpo_50"}, {"SMBGORE_Coto_pescoco_corpo_limpo"}};
        StringBuilder abertos = new StringBuilder();
        for (String[] caso : fechados) {
            Set<String> depois = saidas(corpo(caso));
            if (!depois.equals(Set.of("nada"))) {
                abertos.append(List.of(caso)).append("->").append(depois).append(' ');
            }
        }
        conferir("depois_do_pescoco_a_cabeca_fica_bloqueada", abertos.length() == 0, "abertos=" + abertos);
    }

    private static void pescocoLivre() throws Exception {
        List<String[]> livres = new ArrayList<>();
        livres.add(new String[] {});
        for (String plano : P_PLANOS) {
            livres.add(new String[] {marcaDoPlano(plano, false)});
        }
        String[][] fechados = {{LIVRE + "pescoco_corpo_50"}, {LIVRE + "pescoco_corpo_60"}, {LIVRE + "cabeca_corpo_calota", LIVRE + "pescoco_corpo_50"},
            {"SMBGORE_Coto_pescoco_corpo_limpo"}};
        StringBuilder errado = new StringBuilder();
        for (String[] caso : livres) {
            if (!GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(corpo(caso))).contains("pescoco")) {
                errado.append("fechado_").append(List.of(caso)).append(' ');
            }
        }
        for (String[] caso : fechados) {
            if (GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(corpo(caso))).contains("pescoco")) {
                errado.append("aberto_").append(List.of(caso)).append(' ');
            }
        }
        conferir("plano_de_cabeca_nao_fecha_o_pescoco_e_o_pescoco_em_qualquer_ponto_fecha", errado.length() == 0, errado.toString());
    }

    private static void todasAsOrdens() throws Exception {
        Set<String> vistos = new HashSet<>();
        List<String> comecos = new ArrayList<>();
        comecos.add("");
        for (String plano : P_PLANOS) {
            comecos.add(marcaDoPlano(plano, false));
        }
        for (String c : comecos) {
            TreeSet<String> inicio = new TreeSet<>();
            if (!c.isEmpty()) {
                inicio.add(c);
            }
            visitar(inicio, c.isEmpty(), vistos);
        }
        conferir("toda_ordem_de_golpes_cabe_em_5_vagas_com_um_plano_de_cabeca_no_maximo", primeiraFalha.isEmpty() && passosDaCabeca > 0,
                "estados=" + estados + " passos=" + passos + " passos_da_cabeca=" + passosDaCabeca + " " + primeiraFalha);
    }

    private static void visitar(TreeSet<String> marcas, boolean inteiro, Set<String> vistos) throws Exception {
        if (!vistos.add(inteiro + "|" + marcas) || !primeiraFalha.isEmpty()) {
            return;
        }
        estados++;
        IsoDeadBody c = corpo(marcas.toArray(new String[0]));
        checar(c, marcas);
        List<String> feitos = GoreCorte.cortesFeitosNoCadaver(c);
        for (String corte : GoreCorteCadaver.livres(feitos)) {
            Set<String> proximas = new TreeSet<>();
            if ("pescoco".equals(corte)) {
                proximas = saidas(c);
                boolean comPlano = false;
                for (String m : marcas) {
                    comPlano |= m.startsWith(LIVRE + "cabeca_corpo_");
                }
                Set<String> esperadas = comPlano ? Set.of(GoreCorte.marcaNoCadaver("pescoco", false)) : todasAsSaidas();
                if (!proximas.equals(esperadas)) {
                    primeiraFalha = "saidas_da_cabeca_erradas:" + proximas + ":" + marcas;
                    return;
                }
                passosDaCabeca += proximas.size();
            } else {
                proximas.add(GoreCorte.marcaNoCadaver(corte, false));
            }
            for (String marca : proximas) {
                if (marcas.contains(marca)) {
                    primeiraFalha = "golpe_repete_a_marca:" + marca + ":" + marcas;
                    return;
                }
                passos++;
                TreeSet<String> depois = new TreeSet<>(marcas);
                depois.add(marca);
                visitar(depois, inteiro, vistos);
            }
        }
    }

    private static void checar(IsoDeadBody c, Set<String> marcas) {
        if (!primeiraFalha.isEmpty()) {
            return;
        }
        List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(c.getHumanVisual());
        if (desenho.size() > GoreCorteLivre.CORTES_MAX) {
            primeiraFalha = "desenho_" + desenho.size() + ":" + marcas;
            return;
        }
        int planos = 0;
        int planosDesenhados = 0;
        Set<String> ossos = new HashSet<>();
        for (GoreCorteLivre.Pedido p : desenho) {
            ossos.add(p.osso());
            planosDesenhados += p.plano() != null ? 1 : 0;
        }
        for (String m : marcas) {
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
            if (p == null) {
                continue;
            }
            planos += p.plano() != null ? 1 : 0;
            boolean desenhado = desenho.stream().anyMatch(d -> d.osso().equals(p.osso())
                    && (p.plano() == null ? d.plano() == null && d.fracao() == p.fracao() : p.plano().equals(d.plano())));
            boolean trocado = GoreCorteLivre.cortadoAcima(p.osso(), ossos) || desenho.stream().anyMatch(d -> GoreCorteLivre.maisPertoDoTronco(d, p));
            if (!desenhado && !trocado) {
                primeiraFalha = "aceito_e_sumido_" + m + ":" + marcas;
                return;
            }
        }
        if (planos > 1 || planosDesenhados > 1) {
            primeiraFalha = "dois_planos_de_cabeca:" + marcas;
            return;
        }
        String conjunto = conferirConjunto(new ArrayList<>(marcas));
        if (!conjunto.isEmpty()) {
            primeiraFalha = conjunto + ":" + marcas;
        }
    }

    private static String parteDoCorpo(String osso) {
        if (GoreCorteLivre.OSSO_DA_CINTURA.equals(osso)) {
            return "cintura";
        }
        if (GoreCabeca.OSSO.equals(osso) || "Bip01_Neck".equals(osso)) {
            return "cabeca";
        }
        boolean esquerda = osso.startsWith("Bip01_L_");
        boolean braco = osso.endsWith("UpperArm") || osso.endsWith("Forearm");
        return (braco ? "braco" : "perna") + (esquerda ? "E" : "D");
    }

    private static float altura(GoreCorteLivre.Pedido p) {
        String osso = p.osso();
        float base = GoreCorteLivre.OSSO_DA_CINTURA.equals(osso) ? 10.0f
                : osso.endsWith("UpperArm") || osso.endsWith("Thigh") || "Bip01_Neck".equals(osso) ? 2.0f : GoreCabeca.OSSO.equals(osso) ? -1.0f : 0.0f;
        return base + (p.plano() != null ? 0.0f : 1.0f - p.fracao());
    }

    private static String chaveDoDesenho(GoreCorteLivre.Pedido p) {
        return p.osso() + "|" + (p.plano() != null ? p.plano() : String.format(Locale.ROOT, "%.2f", p.fracao()));
    }

    private static Set<String> esperado(List<String> marcas) {
        Map<String, GoreCorteLivre.Pedido> vence = new TreeMap<>();
        for (String m : marcas) {
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
            if (p == null || p.parte()) {
                continue;
            }
            GoreCorteLivre.Pedido antes = vence.get(parteDoCorpo(p.osso()));
            if (antes == null || altura(p) > altura(antes)) {
                vence.put(parteDoCorpo(p.osso()), p);
            }
        }
        if (vence.containsKey("cintura")) {
            vence.remove("pernaE");
            vence.remove("pernaD");
        }
        Set<String> saida = new TreeSet<>();
        for (GoreCorteLivre.Pedido p : vence.values()) {
            saida.add(chaveDoDesenho(p));
        }
        return saida;
    }

    private static Set<String> doDesenho(List<GoreCorteLivre.Pedido> desenho) {
        Set<String> saida = new TreeSet<>();
        for (GoreCorteLivre.Pedido p : desenho) {
            saida.add(chaveDoDesenho(p));
        }
        return saida;
    }

    private static String nomeNoJogo(String marca, int forma) {
        String base = marca.substring("SMBGORE_".length()).toLowerCase(Locale.ROOT);
        String chave = "&shader=basiceffect;tex=smbgore\\coto_cotovelo_corpo_limpo";
        return switch (forma) {
            case 0 -> "skinned/smbgore/" + base + "_m&shader=basiceffect";
            case 1 -> "skinned/smbgore/" + base + "_f&shader=basiceffect;tex=smbgore/" + base;
            case 2 -> CAMINHO + base + "_m&shader=basiceffect";
            case 3 -> CAMINHO + base + "_m.x" + chave;
            case 4 -> CAMINHO + base + "_f.x|smbped.kate.g1m3" + chave;
            case 5 -> CAMINHO + base + "_f.x|smbped.kate.g3m2.r1" + chave.replace('\\', '/');
            case 6 -> CAMINHO + base + "_f.x" + chave;
            case 7 -> base + "_f.x/smbped.kate.g1m3";
            default -> CAMINHO + base + "_m.x|smbped.bob.g3m1" + chave;
        };
    }

    private static String nomeReal(String base, String situacao) {
        String b = "livre_" + base.toLowerCase(Locale.ROOT);
        String chave = "&shader=basiceffect;tex=" + TEXTURA_DA_RODADA.getOrDefault(base, "SMBGORE\\Coto_cotovelo_corpo_limpo").toLowerCase(Locale.ROOT);
        return switch (situacao) {
            case "homem" -> CAMINHO + b + "_m.x" + chave;
            case "homem_com_body" -> CAMINHO + b + "_m.x|smbped.bob.g3m1" + chave;
            case "mulher_body_em_teste" -> CAMINHO + b + "_f.x|smbped.kate.g1m3" + chave;
            case "mulher_body_em_teste_registro" -> b + "_f.x/smbped.kate.g1m3";
            case "mulher_body_publicado" -> CAMINHO + b + "_f.x|smbped.kate.g3m2.r1" + chave.replace('\\', '/');
            default -> CAMINHO + b + "_f.x" + chave;
        };
    }

    private static ModelInstance peca(String marca, int forma) {
        return PECAS.computeIfAbsent(marca + "#" + forma, k -> pecaComNome(marca, nomeNoJogo(marca, forma)));
    }

    private static ModelInstance pecaComNome(String item, String nomeDoModelo) {
        try {
            ModelInstance p = new ModelInstance();
            Model m = (Model) semConstrutor(Model.class);
            m.name = nomeDoModelo;
            p.model = m;
            if (item != null) {
                ItemVisual v = new ItemVisual();
                v.setClothingItemName(item);
                p.setItemVisual(v);
            }
            return p;
        } catch (Exception erro) {
            throw new IllegalStateException(erro);
        }
    }

    private static boolean temToco(GoreCorteLivre.Pedido p) {
        return p != null && !p.parte() && (p.plano() != null || GoreCorteLivre.OSSOS_DOS_MEMBROS.contains(p.osso()));
    }

    private static List<GoreCorteLivre.Pedido> arrumado(List<String> marcas) {
        List<GoreCorteLivre.Pedido> lista = new ArrayList<>();
        for (String m : marcas) {
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
            if (p != null) {
                lista.add(p.doSexo(false));
            }
        }
        return GoreCorteLivre.arrumar(lista);
    }

    private static String conferirConjunto(List<String> marcas) {
        Set<String> quer = esperado(marcas);
        List<List<String>> ordens = new ArrayList<>();
        ordens.add(marcas);
        List<String> invertida = new ArrayList<>(marcas);
        java.util.Collections.reverse(invertida);
        ordens.add(invertida);
        if (marcas.size() > 1) {
            List<String> girada = new ArrayList<>(marcas.subList(1, marcas.size()));
            girada.add(marcas.get(0));
            ordens.add(girada);
        }
        for (List<String> ordem : ordens) {
            List<GoreCorteLivre.Pedido> desenho = arrumado(ordem);
            Set<String> tem = doDesenho(desenho);
            if (desenho.size() > GoreCorteLivre.CORTES_MAX || !tem.equals(quer)) {
                return "conjunto_desenhado_" + tem + "_em_vez_de_" + quer + "_na_ordem_" + ordem;
            }
            for (int forma = 0; forma < FORMAS; forma++) {
                for (String m : ordem) {
                    GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
                    if (!temToco(p)) {
                        continue;
                    }
                    boolean desenhado = !GorePeca.tocoSuperado(peca(m, forma), desenho);
                    if (desenhado != quer.contains(chaveDoDesenho(p))) {
                        return "toco_" + m + "_desenhado_" + desenhado + "_forma_" + forma;
                    }
                }
            }
        }
        return "";
    }

    private static void c7NaOrdemDaRodada() throws Exception {
        String[] ordem = {"cabeca_corpo_meiaE", "antebracoE_corpo_90", "canelaD_corpo_10", "antebracoD_corpo_10", "antebracoE_corpo_10",
            "canelaE_corpo_90", "canelaE_corpo_10", "pescoco_corpo_50"};
        List<String> marcas = new ArrayList<>();
        StringBuilder entrega = new StringBuilder();
        String falha = "";
        for (String m : ordem) {
            marcas.add(LIVRE + m);
            List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(corpo(marcas.toArray(new String[0])).getHumanVisual());
            StringBuilder tocos = new StringBuilder();
            for (String t : marcas) {
                if (temToco(GoreCorteLivre.daMarca(t)) && !GorePeca.tocoSuperado(peca(t, 4), desenho)) {
                    tocos.append(t.substring(LIVRE.length())).append(',');
                }
            }
            entrega.append(marcas.size()).append(':').append(m).append("->").append(doDesenho(desenho)).append(" tocos=").append(tocos).append(' ');
            String c = conferirConjunto(marcas);
            if (falha.isEmpty() && !c.isEmpty()) {
                falha = c;
            }
        }
        List<GoreCorteLivre.Pedido> fim = arrumado(marcas);
        boolean pescoco = fim.stream().anyMatch(p -> "Bip01_Neck".equals(p.osso())) && fim.stream().noneMatch(p -> p.plano() != null);
        int[] permutacoes = {0};
        String permutada = permutar(new ArrayList<>(marcas), 0, doDesenho(fim), permutacoes);
        conferir("c7_oito_marcas_na_ordem_da_rodada_desenha_uma_por_parte_e_o_pescoco_sem_plano", falha.isEmpty() && pescoco && fim.size() == 5
                && permutada.isEmpty() && permutacoes[0] == 40320, entrega + " permutacoes=" + permutacoes[0] + " " + falha + permutada);
    }

    private static String permutar(List<String> marcas, int k, Set<String> quer, int[] contador) {
        if (k == marcas.size()) {
            contador[0]++;
            List<GoreCorteLivre.Pedido> desenho = arrumado(marcas);
            if (!doDesenho(desenho).equals(quer)) {
                return "ordem_" + marcas + "_desenha_" + doDesenho(desenho);
            }
            for (String m : marcas) {
                GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
                if (temToco(p) && !GorePeca.tocoSuperado(peca(m, 4), desenho) != quer.contains(chaveDoDesenho(p))) {
                    return "ordem_" + marcas + "_toco_" + m;
                }
            }
            return "";
        }
        for (int i = k; i < marcas.size(); i++) {
            java.util.Collections.swap(marcas, k, i);
            String r = permutar(marcas, k + 1, quer, contador);
            java.util.Collections.swap(marcas, k, i);
            if (!r.isEmpty()) {
                return r;
            }
        }
        return "";
    }

    private static void vivoEOutroJogador() throws Exception {
        String[][] membros = {{"bracoE", "antebracoE"}, {"bracoD", "antebracoD"}, {"coxaE", "canelaE"}, {"coxaD", "canelaD"}};
        List<List<String>> porMembro = new ArrayList<>();
        for (String[] m : membros) {
            String cima = LIVRE + m[0] + "_corpo_50";
            String baixo10 = LIVRE + m[1] + "_corpo_10";
            String baixo90 = LIVRE + m[1] + "_corpo_90";
            porMembro.add(List.of("", baixo90, baixo10, cima, baixo90 + "+" + baixo10, baixo90 + "+" + cima, baixo10 + "+" + cima));
        }
        List<String> cabecas = new ArrayList<>();
        cabecas.add("");
        cabecas.add(LIVRE + "pescoco_corpo_50");
        for (String plano : P_PLANOS) {
            cabecas.add(marcaDoPlano(plano, false));
            cabecas.add(marcaDoPlano(plano, false) + "+" + LIVRE + "pescoco_corpo_50");
        }
        long vistos = 0;
        String falha = "";
        int[] i = new int[4];
        for (i[0] = 0; i[0] < 7 && falha.isEmpty(); i[0]++) {
            for (i[1] = 0; i[1] < 7 && falha.isEmpty(); i[1]++) {
                for (i[2] = 0; i[2] < 7 && falha.isEmpty(); i[2]++) {
                    for (i[3] = 0; i[3] < 7 && falha.isEmpty(); i[3]++) {
                        for (String cabeca : cabecas) {
                            List<String> marcas = new ArrayList<>();
                            for (int k = 0; k < 4; k++) {
                                juntar(marcas, porMembro.get(k).get(i[k]));
                            }
                            juntar(marcas, cabeca);
                            vistos++;
                            String c = conferirConjunto(marcas);
                            if (!c.isEmpty()) {
                                falha = c;
                                break;
                            }
                        }
                    }
                }
            }
        }
        String[] noVivo = {LIVRE + "antebracoE_corpo_90", LIVRE + "bracoE_corpo_50", LIVRE + "canelaD_corpo_90", LIVRE + "canelaD_corpo_10",
            LIVRE + "coxaE_corpo_50", LIVRE + "antebracoD_corpo_30"};
        String[] noCliente = {noVivo[5], noVivo[3], noVivo[1], noVivo[4], noVivo[2], noVivo[0]};
        List<GoreCorteLivre.Pedido> vivo = GoreCorteLivre.pedidosDoVisual(zumbiCom(noVivo).getHumanVisual());
        List<GoreCorteLivre.Pedido> cliente = GoreCorteLivre.pedidosDoVisual(zumbiCom(noCliente).getHumanVisual());
        boolean mesmoConjunto = doDesenho(vivo).equals(doDesenho(cliente)) && doDesenho(vivo).equals(esperado(List.of(noVivo)));
        conferir("vivo_e_outro_jogador_toda_combinacao_de_ate_dois_cortes_por_membro_e_cabeca_desenha_o_corte_mais_alto_de_cada_parte",
                falha.isEmpty() && vistos == 7L * 7 * 7 * 7 * cabecas.size() && mesmoConjunto,
                "estados=" + vistos + " vivo=" + doDesenho(vivo) + " cliente=" + doDesenho(cliente) + " " + falha);
    }

    private static void juntar(List<String> marcas, String texto) {
        if (!texto.isEmpty()) {
            marcas.addAll(List.of(texto.split("\\+")));
        }
    }

    private static void tocoPeloNomeDoJogo() {
        StringBuilder errado = new StringBuilder();
        List<String> marcas = new ArrayList<>();
        for (String membro : new String[] {"bracoE", "antebracoE", "bracoD", "antebracoD", "coxaE", "canelaE", "coxaD", "canelaD"}) {
            for (int ponto = 10; ponto <= 90; ponto += 10) {
                marcas.add(LIVRE + membro + "_corpo_" + ponto);
            }
        }
        for (String plano : P_PLANOS) {
            marcas.add(marcaDoPlano(plano, false));
        }
        for (String m : marcas) {
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
            for (int forma = 0; forma < FORMAS; forma++) {
                GoreCorteLivre.Pedido lido = GorePeca.toco(peca(m, forma));
                if (lido == null || !lido.equals(p) || !GorePeca.doGore(peca(m, forma))) {
                    errado.append(nomeNoJogo(m, forma)).append(' ');
                }
            }
        }
        String doGore = CAMINHO + "livre_antebracoe_corpo_60_f.x|smbped.kate.g1m3&shader=basiceffect";
        boolean fora = GorePeca.toco(pecaComNome(LIVRE + "antebracoE_parte_10", CAMINHO + "livre_antebracoe_parte_10_m.x")) == null
                && GorePeca.toco(pecaComNome(LIVRE + "cabeca_parte_calota", CAMINHO + "livre_cabeca_parte_calota_m.x")) == null
                && GorePeca.toco(pecaComNome(LIVRE + "pescoco_corpo_50", CAMINHO + "livre_pescoco_corpo_50_m.x")) == null
                && GorePeca.doGore(pecaComNome(LIVRE + "pescoco_corpo_50", CAMINHO + "livre_pescoco_corpo_50_m.x"))
                && GorePeca.toco(pecaComNome(null, doGore)) == null && !GorePeca.doGore(pecaComNome(null, doGore))
                && GorePeca.toco(pecaComNome("Base.Tshirt_DefaultTEXTURE", doGore)) == null && !GorePeca.doGore(pecaComNome("Base.Tshirt_DefaultTEXTURE", doGore))
                && GorePeca.toco((ModelInstance) null) == null && !GorePeca.doGore(null)
                && GorePeca.toco(pecaComNome(LIVRE + "antebracoE_corpo_60", "skinned/zombie/zedbody_m&shader=basiceffect")).equals(GoreCorteLivre.daMarca(LIVRE + "antebracoE_corpo_60"));
        conferir("toco_reconhecido_pelo_item_do_gore_com_qualquer_nome_de_modelo", errado.length() == 0 && fora,
                "nomes=" + marcas.size() * FORMAS + " fora=" + fora + " nao_lidos=" + errado);
    }

    private static void tocosDesenhados() throws Exception {
        String deInicio = GoreTocosDesenhados.estado();
        conferir("leitura_dos_tocos_nasce_desligada", deInicio.startsWith("tocos_desenhados=desligado "), deInicio);
        GoreTocosDesenhados.ligar(false);
        IsoDeadBody c = corpo();
        long t0 = 1_000_000_000L;
        GoreTocosDesenhados.anotar(c, peca(LIVRE + "pescoco_corpo_50", 0), true, t0);
        boolean desligada = GoreTocosDesenhados.estado().startsWith("tocos_desenhados=desligado") && "sem_desenho".equals(GoreTocosDesenhados.ler(c, t0));
        GoreTocosDesenhados.ligar(true);
        String[] ordem = {"cabeca_corpo_meiaE", "antebracoE_corpo_90", "canelaD_corpo_10", "antebracoD_corpo_10", "antebracoE_corpo_10", "canelaE_corpo_90",
            "canelaE_corpo_10", "pescoco_corpo_50"};
        List<String> marcas = new ArrayList<>();
        StringBuilder errado = new StringBuilder();
        long t = t0;
        for (String m : ordem) {
            marcas.add(LIVRE + m);
            IsoDeadBody cad = corpo(marcas.toArray(new String[0]));
            List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(cad.getHumanVisual());
            t += 50_000_000L;
            GoreTocosDesenhados.anotar(cad, pecaComNome(null, "skinned/zombie/zedbody_m&shader=basiceffect"), true, t);
            for (String marca : marcas) {
                GoreTocosDesenhados.anotar(cad, peca(marca, 4), !GorePeca.tocoSuperado(peca(marca, 4), desenho), t + 1000);
            }
            Set<String> quer = esperado(marcas);
            List<String> desenhados = new ArrayList<>();
            List<String> escondidos = new ArrayList<>();
            TreeMap<String, String> crus = new TreeMap<>();
            for (String marca : new TreeSet<>(marcas)) {
                String nome = marca.substring("SMBGORE_".length()).toLowerCase(Locale.ROOT);
                (quer.contains(chaveDoDesenho(GoreCorteLivre.daMarca(marca))) ? desenhados : escondidos).add(nome);
                crus.put(nome, GoreTocosDesenhados.cru(nomeNoJogo(marca, 4)));
            }
            java.util.Collections.sort(desenhados);
            java.util.Collections.sort(escondidos);
            String lido = GoreTocosDesenhados.ler(cad, t + 3_000_000L);
            String deve = "desenhados=" + String.join("+", desenhados) + "|escondidos=" + String.join("+", escondidos) + "|idade_ms=2|crus="
                    + String.join("+", crus.values());
            if (!lido.equals(deve)) {
                errado.append(m).append(':').append(lido).append(" em_vez_de ").append(deve).append(' ');
            }
        }
        GoreTocosDesenhados.anotar(c, peca(LIVRE + "canelaD_corpo_10", 0), true, t0);
        GoreTocosDesenhados.anotar(c, peca(LIVRE + "pescoco_corpo_50", 1), true, t0 + 20_000_000L);
        boolean passadaNova = ("desenhados=livre_pescoco_corpo_50|escondidos=|idade_ms=0|crus=" + GoreTocosDesenhados.cru(nomeNoJogo(LIVRE + "pescoco_corpo_50", 1)))
                .equals(GoreTocosDesenhados.ler(c, t0 + 20_000_000L));
        GoreTocosDesenhados.ligar(false);
        boolean limpa = "sem_desenho".equals(GoreTocosDesenhados.ler(c, t0)) && GoreTocosDesenhados.estado().startsWith("tocos_desenhados=desligado");
        String livre = "com/simbaproduz/gore/runtime/GoreCorteLivre.class";
        boolean ligado = chama(livre, "desenhar", "anotar") == 1 && chama("com/simbaproduz/gore/runtime/GoreCamada3D.class", "preparar", "anotar") == 1
                && chama("com/simbaproduz/gore/runtime/GoreLua.class", "tocosDesenhados", "ler") == 1
                && chama("com/simbaproduz/gore/runtime/GoreLua.class", "tocosDesenhados", "ligar") == 1;
        conferir("leitura_de_teste_dos_tocos_desenhados_um_por_parte_desligada_de_inicio", desligada && errado.length() == 0 && passadaNova && limpa && ligado,
                "desligada=" + desligada + " passada_nova=" + passadaNova + " limpa=" + limpa + " ligado=" + ligado + " " + errado);
    }

    private static String rodarSequencia(String situacao, String[][] rodada, boolean vivo, long[] contas) throws Exception {
        List<String> marcas = new ArrayList<>();
        Map<String, String> nomes = new TreeMap<>();
        long t = 5_000_000_000L + contas[0] * 100_000_000L;
        for (String[] passo : rodada) {
            marcas.add(LIVRE + passo[0]);
            Object dono = vivo ? zumbiCom(marcas.toArray(new String[0])) : corpo(marcas.toArray(new String[0]));
            HumanVisual visual = vivo ? ((IsoZombie) dono).getHumanVisual() : ((IsoDeadBody) dono).getHumanVisual();
            List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(visual);
            t += 50_000_000L;
            List<String> quer = new ArrayList<>(List.of(passo[1].split("\\+")));
            List<String> sobra = new ArrayList<>();
            StringBuilder crus = new StringBuilder();
            for (String marca : marcas) {
                String base = marca.substring(LIVRE.length());
                ModelInstance p = pecaComNome(marca, nomeReal(base, situacao));
                nomes.put("livre_" + base.toLowerCase(Locale.ROOT), GoreTocosDesenhados.cru(p.model.name));
                GoreTocosDesenhados.anotar(dono, p, !GorePeca.tocoSuperado(p, desenho), t + 1000);
                contas[1]++;
            }
            for (String marca : marcas) {
                String nome = "livre_" + marca.substring(LIVRE.length()).toLowerCase(Locale.ROOT);
                if (!quer.contains(nome)) {
                    sobra.add(nome);
                }
            }
            java.util.Collections.sort(quer);
            java.util.Collections.sort(sobra);
            TreeMap<String, String> emOrdem = new TreeMap<>();
            for (String m : marcas) {
                String nome = "livre_" + m.substring(LIVRE.length()).toLowerCase(Locale.ROOT);
                emOrdem.put(nome, nomes.get(nome));
            }
            crus.append(String.join("+", emOrdem.values()));
            String deve = "desenhados=" + String.join("+", quer) + "|escondidos=" + String.join("+", sobra) + "|idade_ms=2|crus=" + crus;
            String lido = GoreTocosDesenhados.ler(dono, t + 3_000_000L);
            contas[0]++;
            if (!lido.equals(deve)) {
                return situacao + (vivo ? "_vivo_" : "_cadaver_") + passo[0] + ":" + lido + "_em_vez_de_" + deve;
            }
        }
        return "";
    }

    private static void quatroNomesReais() throws Exception {
        GoreTocosDesenhados.ligar(true);
        long[] contas = new long[2];
        StringBuilder errado = new StringBuilder();
        for (String situacao : SITUACOES) {
            for (boolean vivo : new boolean[] {true, false}) {
                String h = rodarSequencia(situacao, RODADA_HOMEM, vivo, contas);
                String m = rodarSequencia(situacao, RODADA_MULHER, vivo, contas);
                if (!h.isEmpty() || !m.isEmpty()) {
                    errado.append(h).append(' ').append(m).append(' ');
                }
            }
        }
        conferir("quatro_nomes_reais_a_sequencia_da_rodada_gore_vida_035t_esconde_o_toco_certo_com_qualquer_body_e_sem_ele_vivo_e_cadaver",
                errado.length() == 0 && contas[0] == (long) SITUACOES.length * 2 * (RODADA_HOMEM.length + RODADA_MULHER.length),
                "leituras=" + contas[0] + " pecas=" + contas[1] + " " + errado);
        errado.setLength(0);
        contas[0] = 0;
        for (String situacao : SITUACOES) {
            for (boolean vivo : new boolean[] {true, false}) {
                for (String[] caso : SUPERADOS) {
                    List<String> marcas = new ArrayList<>();
                    for (String b : caso[0].split("\\+")) {
                        marcas.add(LIVRE + b);
                    }
                    Object dono = vivo ? zumbiCom(marcas.toArray(new String[0])) : corpo(marcas.toArray(new String[0]));
                    HumanVisual visual = vivo ? ((IsoZombie) dono).getHumanVisual() : ((IsoDeadBody) dono).getHumanVisual();
                    List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(visual);
                    long t = 9_000_000_000L + contas[0] * 100_000_000L;
                    TreeMap<String, String> crus = new TreeMap<>();
                    for (String marca : marcas) {
                        String base = marca.substring(LIVRE.length());
                        ModelInstance p = pecaComNome(marca, nomeReal(base, situacao));
                        crus.put("livre_" + base.toLowerCase(Locale.ROOT), GoreTocosDesenhados.cru(p.model.name));
                        GoreTocosDesenhados.anotar(dono, p, !GorePeca.tocoSuperado(p, desenho), t);
                    }
                    String deve = "desenhados=" + caso[1] + "|escondidos=" + caso[2] + "|idade_ms=2|crus=" + String.join("+", crus.values());
                    String lido = GoreTocosDesenhados.ler(dono, t + 2_000_000L);
                    contas[0]++;
                    if (!lido.equals(deve)) {
                        errado.append(situacao).append(vivo ? "_vivo_" : "_cadaver_").append(caso[0]).append(':').append(lido).append(" em_vez_de ").append(deve).append(' ');
                    }
                }
            }
        }
        GoreTocosDesenhados.ligar(false);
        conferir("quatro_nomes_reais_toco_superado_de_membro_e_de_cabeca_some_com_qualquer_body_e_sem_ele_vivo_e_cadaver",
                errado.length() == 0 && contas[0] == (long) SITUACOES.length * 2 * SUPERADOS.length, "casos=" + contas[0] + " " + errado);
    }

    private static void ligacoesDoPontoUnico() throws Exception {
        String livre = "com/simbaproduz/gore/runtime/GoreCorteLivre.class";
        String camada = "com/simbaproduz/gore/runtime/GoreCamada3D.class";
        String peca = "com/simbaproduz/gore/runtime/GorePeca.class";
        boolean desenhar = chama(livre, "desenhar", "tocoEscondido") == 1 && chama(livre, "desenhar", "doGore") == 1
                && chama(livre, "desenhar", "marcaSuperada") == 0 && chama(livre, "desenhar", "anotar") == 1;
        boolean preparar = chama(camada, "preparar", "tocoEscondido") == 1 && chama(peca, "tocoEscondido", "tocoSuperado") == 1 && chama(camada, "preparar", "doGore") == 1
                && chama(camada, "preparar", "marcaSuperada") == 0;
        boolean textura = chama("com/simbaproduz/gore/runtime/GoreTextura.class", "ehDoGore", "doGore") == 1;
        boolean leitura = chama("com/simbaproduz/gore/runtime/GoreTocosDesenhados.class", "anotar", "nomeDaPeca") == 1;
        boolean doItem = chama(peca, "marca", "getItemVisual") == 1 && chama(peca, "marca", "getClothingItemName") == 1
                && chama(peca, "lerToco", "pedidoDaMarca") == 1 && chama(peca, "tocoSuperado", "marcaSuperada") == 1;
        conferir("ligacoes_do_ponto_unico_desenho_camada_3d_textura_e_leitura_perguntam_ao_gore_peca_e_ele_le_o_item",
                desenhar && preparar && textura && leitura && doItem,
                "desenhar=" + desenhar + " preparar=" + preparar + " textura=" + textura + " leitura=" + leitura + " do_item=" + doItem);
    }

    private static void proximoCorteFixo() throws Exception {
        String deInicio = GoreCorteCadaver.estadoDoFixo();
        conferir("chave_do_proximo_corte_nasce_sem_corte_fixo", deInicio.startsWith("fixo=- "), deInicio);
        GoreCorteCadaver.fixarProximo("padrao");
        boolean padrao = GoreCorteCadaver.estadoDoFixo().startsWith("fixo=- ");
        String desconhecido = GoreCorteCadaver.fixarProximo("joelho");
        padrao &= desconhecido.startsWith("desconhecido=joelho fixo=- ") && GoreCorteCadaver.fixarProximo("cabeca_testa").startsWith("desconhecido=");
        GoreCorteCadaver.fixarProximo("cabeca_calota");
        IsoDeadBody novo = corpo();
        boolean umaVez = "cabeca_calota".equals(GoreCorteCadaver.usarFixo(novo)) && GoreCorteCadaver.usarFixo(novo) == null;
        String plano = marcaDoPlano("meiaE", false);
        String pescoco = GoreCorte.marcaNoCadaver("pescoco", false);
        Object[][] recusas = {{"cabeca_calota", new String[] {plano}}, {"pescoco", new String[] {plano, pescoco}}, {"cabeca_rosto", new String[] {pescoco}},
            {"punho_E", new String[] {GoreCorte.marcaNoCadaver("cotovelo_E", false)}}, {"joelho_D", new String[] {GoreCorte.marcaNoCadaver("joelho_D", false)}}};
        StringBuilder aceitas = new StringBuilder();
        for (Object[] r : recusas) {
            GoreCorteCadaver.fixarProximo((String) r[0]);
            String usado = GoreCorteCadaver.usarFixo(corpo((String[]) r[1]));
            if (usado != null) {
                aceitas.append(r[0]).append(' ');
            }
        }
        boolean recusou = aceitas.length() == 0 && GoreCorteCadaver.estadoDoFixo().contains("ultimo=recusado:joelho_D");
        String[] ordemC7 = {"cabeca_meiaE", "punho_E", "joelho_D", "cotovelo_D", "cotovelo_E", "tornozelo_E", "joelho_E", "pescoco"};
        List<String> marcas = new ArrayList<>();
        StringBuilder c7 = new StringBuilder();
        for (String corte : ordemC7) {
            GoreCorteCadaver.fixarProximo(corte);
            IsoDeadBody c = corpo(marcas.toArray(new String[0]));
            String usado = GoreCorteCadaver.usarFixo(c);
            c7.append(corte).append('=').append(usado).append(' ');
            if (!corte.equals(usado)) {
                break;
            }
            String plano7 = GoreCorteLivre.planoDoNome(corte);
            marcas.add(plano7 != null ? marcaDoPlano(plano7, false) : GoreCorte.marcaNoCadaver(corte, false));
        }
        boolean repete = marcas.size() == ordemC7.length;
        GoreCorteCadaver.fixarProximo("padrao");
        String cadaver = "com/simbaproduz/gore/runtime/GoreCorteCadaver.class";
        boolean ligado = chama(cadaver, "cortar", "usarFixo") == 1 && chama(cadaver, "cortar", "decidirCorte") == 1
                && chama(cadaver, "usarFixo", "fixoValido") == 1 && chama("com/simbaproduz/gore/runtime/GoreLua.class", "proximoCorteDoCadaver", "fixarProximo") == 1
                && chama(cadaver, "decidirCorte", "usarFixo") == 0;
        conferir("chave_de_teste_fixa_o_proximo_corte_do_cadaver_uma_vez_desligada_de_inicio_e_so_se_for_legal",
                padrao && umaVez && recusou && repete && ligado && GoreCorteCadaver.estadoDoFixo().startsWith("fixo=- "),
                "padrao=" + padrao + " uma_vez=" + umaVez + " aceitas_ilegais=" + aceitas + " c7=" + c7 + " ligado=" + ligado);
    }

    private static String[] membros(String... mais) {
        List<String> m = new ArrayList<>();
        for (String corte : QUATRO_MEMBROS) {
            m.add(GoreCorte.marcaNoCadaver(corte, false));
        }
        m.addAll(List.of(mais));
        return m.toArray(new String[0]);
    }

    private static ModelInstance toco(String plano) {
        return peca(marcaDoPlano(plano, false), 4);
    }

    private static void quatroMembrosEPlano() throws Exception {
        String pescoco = GoreCorte.marcaNoCadaver("pescoco", false);
        StringBuilder errado = new StringBuilder();
        for (String plano : P_PLANOS) {
            String marca = marcaDoPlano(plano, false);
            List<GoreCorteLivre.Pedido> comPlano = GoreCorteLivre.pedidosDoVisual(corpo(membros(marca)).getHumanVisual());
            List<GoreCorteLivre.Pedido> comPescoco = GoreCorteLivre.pedidosDoVisual(corpo(membros(marca, pescoco)).getHumanVisual());
            boolean planoNoCorpo = comPlano.size() == 5 && comPlano.contains(GoreCorteLivre.daMarca(marca));
            boolean pescocoNoCorpo = comPescoco.size() == 5 && comPescoco.contains(GoreCorteLivre.daMarca(pescoco)) && comPescoco.stream().noneMatch(p -> p.plano() != null);
            boolean tocoSome = GorePeca.tocoSuperado(toco(plano), comPescoco) && !GorePeca.tocoSuperado(toco(plano), comPlano);
            if (!planoNoCorpo || !pescocoNoCorpo || !tocoSome) {
                errado.append(plano).append(":plano=").append(planoNoCorpo).append(",pescoco=").append(pescocoNoCorpo).append(",toco=").append(tocoSome).append(' ');
            }
        }
        conferir("quatro_membros_e_qualquer_plano_cabem_e_depois_o_pescoco_troca_o_plano", errado.length() == 0, errado.toString());
    }

    private static List<String> pedaco(String marcaDaParte, String item, String... doCorpo) throws Exception {
        IsoDeadBody p = corpo(doCorpo);
        GoreCorte.tirarMarcasDoCadaver(p.getHumanVisual(), marcaDaParte);
        adicionar(p.getHumanVisual(), marcaDaParte);
        GoreCorteLivre.esquecer(p.getHumanVisual());
        if (item != null) {
            modData(p).rawset(GoreParte.CHAVE_DO_ITEM, item);
        }
        List<String> saida = new ArrayList<>(marcasDoGore(p.getHumanVisual()));
        saida.add("item=" + GoreParte.tipoDaParte(p));
        saida.add("pedidos=" + GoreCorteLivre.pedidosDoVisual(p.getHumanVisual()).size());
        return saida;
    }

    private static void pedacoDeCadaEtapa() throws Exception {
        String pescocoParte = GoreCorte.marcaNoCadaver("pescoco", true);
        String itemCabeca = GoreParte.ITEM_DO_COTO.get("pescoco");
        StringBuilder errado = new StringBuilder();
        for (String plano : P_PLANOS) {
            String corpoDoPlano = marcaDoPlano(plano, false);
            List<String> doPlano = pedaco(marcaDoPlano(plano, true), null, membros());
            if (!doPlano.equals(List.of(marcaDoPlano(plano, true), "item=SMB_GORE." + GoreCabeca.ITEM.get(plano), "pedidos=1"))) {
                errado.append(plano).append("_pedaco_do_plano=").append(doPlano).append(' ');
            }
            List<String> daCabeca = pedaco(pescocoParte, itemCabeca, membros(corpoDoPlano));
            if (!new HashSet<>(daCabeca).equals(Set.of(corpoDoPlano, pescocoParte, "item=SMB_GORE.ParteCabeca", "pedidos=2"))) {
                errado.append(plano).append("_cabeca=").append(daCabeca).append(' ');
            }
            IsoDeadBody cabeca = corpo(corpoDoPlano, pescocoParte);
            List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(cabeca.getHumanVisual());
            if (GorePeca.tocoSuperado(toco(plano), desenho) || !desenho.contains(GoreCorteLivre.daMarca(corpoDoPlano))) {
                errado.append(plano).append("_topo_volta ");
            }
        }
        conferir("pedaco_de_cada_plano_so_com_o_plano_e_cabeca_que_sai_no_pescoco_leva_o_plano", errado.length() == 0, errado.toString());
        List<String> direto = pedaco(pescocoParte, itemCabeca, membros());
        conferir("pescoco_direto_cabeca_inteira_so_com_o_toco", direto.equals(List.of(pescocoParte, "item=SMB_GORE.ParteCabeca", "pedidos=1")), "pedaco=" + direto);
    }

    private static IsoZombie zumbiCom(String... marcas) throws Exception {
        IsoZombie zumbi = (IsoZombie) semConstrutor(IsoZombie.class);
        HumanVisual visual = new HumanVisual(zumbi);
        campo(zumbi, "humanVisual", visual);
        for (String m : marcas) {
            adicionar(visual, m);
        }
        GoreCorteLivre.esquecer(visual);
        return zumbi;
    }

    private static void mandibulaEmVida() throws Exception {
        String mandibula = LIVRE + "cabeca_corpo_mandibula";
        IsoZombie vivo = zumbiCom(mandibula);
        boolean vidaIgual = GoreCorte.jaCortado(vivo, "Bip01_Neck", 0.5f) && GoreCorte.jaCortado(vivo, GoreCabeca.OSSO, 0.5f)
                && GoreCorte.jaCortado(zumbiCom(LIVRE + "cabeca_corpo_calota"), "Bip01_Neck") && !GoreCorte.jaCortado(zumbiCom(), "Bip01_Neck", 0.5f);
        conferir("zumbi_vivo_igual_quem_tem_plano_de_cabeca_nao_perde_o_pescoco_em_vida", vidaIgual, "");
        Set<String> depois = saidas(corpo(mandibula));
        List<String> p = pedaco(GoreCorte.marcaNoCadaver("pescoco", true), GoreParte.ITEM_DO_COTO.get("pescoco"), mandibula);
        StringBuilder outros = new StringBuilder();
        for (String ponto : new String[] {"50", "60", "70"}) {
            if (!GoreCorteLivre.abaixoDaParte(GoreCorteLivre.daMarca(mandibula), GoreCorteLivre.daMarca(LIVRE + "pescoco_parte_" + ponto))) {
                outros.append(ponto).append(' ');
            }
        }
        conferir("sem_mandibula_em_vida_a_cabeca_do_cadaver_voa_sem_a_mandibula", depois.equals(Set.of(GoreCorte.marcaNoCadaver("pescoco", false)))
                && new HashSet<>(p).equals(Set.of(mandibula, LIVRE + "pescoco_parte_50", "item=SMB_GORE.ParteCabeca", "pedidos=2")) && outros.length() == 0,
                "saidas=" + depois + " pedaco=" + p + " sem_levar_em=" + outros);
    }

    private static void roupaDeCadaPlano() throws Exception {
        Set<String> doPescoco = GoreCorte.ROUPAS.get("pescoco");
        StringBuilder fora = new StringBuilder();
        for (String plano : P_PLANOS) {
            for (String local : GoreCabeca.ROUPAS.getOrDefault(plano, Set.of())) {
                if (!doPescoco.contains(local)) {
                    fora.append(plano).append(':').append(local).append(' ');
                }
            }
        }
        conferir("roupa_de_cada_plano_esta_dentro_da_roupa_do_pescoco", fora.length() == 0, "fora=" + fora);
        ItemBodyLocation[] lugares = {ItemBodyLocation.HAT, ItemBodyLocation.EYES, ItemBodyLocation.MASK, ItemBodyLocation.TSHIRT};
        Object[][] roupas = {{"Hat_BaseballCap", true, "Group01"}, {"Glasses_Normal", true, null}, {"Hat_SurgicalMask_Blue", true, "nobeard"},
            {"Tshirt_Sport", false, null}};
        StringBuilder errado = new StringBuilder();
        for (String plano : P_PLANOS) {
            BodyLocationGroup grupo = new BodyLocationGroup("SMBMesaCabecaEtapas_" + plano);
            IsoDeadBody cadaver = corpo();
            WornItems vestidos = new WornItems(grupo);
            campo(cadaver, "wornItems", vestidos);
            List<InventoryItem> todas = new ArrayList<>();
            for (int i = 0; i < lugares.length; i++) {
                grupo.getOrCreateLocation(lugares[i]);
                InventoryItem roupa = item((String) roupas[i][0], (Boolean) roupas[i][1], (String) roupas[i][2]);
                vestidos.setItem(lugares[i], roupa);
                todas.add(roupa);
            }
            Set<String> locaisDoPlano = GoreCabeca.ROUPAS.getOrDefault(plano, Set.of());
            GoreCorte.Roupas primeira = GoreCorte.levarRoupasDoCadaver(cadaver, locaisDoPlano, true);
            List<Object> sairam = new ArrayList<>();
            for (Object[] par : primeira.itens()) {
                sairam.add(par[1]);
            }
            boolean certoNoPlano = primeira.copias().isEmpty();
            for (int i = 0; i < lugares.length; i++) {
                boolean devia = locaisDoPlano.contains(lugares[i].toString());
                certoNoPlano &= sairam.contains(todas.get(i)) == devia && vestidos.contains(todas.get(i)) != devia;
            }
            GoreCorte.Roupas segunda = GoreCorte.levarRoupasDoCadaver(cadaver, doPescoco, true, true);
            List<Object> depois = new ArrayList<>();
            for (Object[] par : segunda.itens()) {
                depois.add(par[1]);
            }
            boolean certoNoPescoco = vestidos.contains(todas.get(3)) && sairam.size() + depois.size() == 3 && new HashSet<>(sairam).stream().noneMatch(depois::contains);
            for (int i = 0; i < 3; i++) {
                certoNoPescoco &= !vestidos.contains(todas.get(i));
            }
            if (!certoNoPlano || !certoNoPescoco) {
                errado.append(plano).append(":plano=").append(certoNoPlano).append(",pescoco=").append(certoNoPescoco).append(' ');
            }
        }
        conferir("cadaver_vestido_cada_plano_tira_a_roupa_dele_e_o_pescoco_o_resto", errado.length() == 0, errado.toString());
    }

    private static void ligacoes() throws Exception {
        String cadaver = "com/simbaproduz/gore/runtime/GoreCorteCadaver.class";
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        conferir("decisao_lida_das_marcas_do_visual", chama(cadaver, "golpeNaCabeca", "pedidosDoVisual") == 1 && chama(cadaver, "golpeNaCabeca", "golpe") == 1
                && chama(cadaver, "decidirCorte", "golpeNaCabeca") == 1 && chama(cadaver, "decidirCorte", "cortesFeitosNoCadaver") == 1, "");
        conferir("cortar_aplica_a_decisao", chama(cadaver, "cortar", "decidirCorte") == 1 && chama(cadaver, "cortar", "cortarCabecaDoCadaver") == 1
                && chama(cadaver, "cortar", "cortarCadaver") == 1, "");
        conferir("plano_no_servidor_leva_a_roupa_pelo_caminho_do_cadaver", chama(corte, "cortarCabecaDoCadaver", "levarRoupasDoCadaver") == 1
                && chama(corte, "cortarCabecaDoCadaver", "soltarDoCadaver") == 1, "");
        conferir("plano_no_cliente_poe_a_marca_e_tira_a_roupa", chama(corte, "cabecaNoCadaverCliente", "colocar") == 1
                && chama(corte, "cabecaNoCadaverCliente", "levarRoupasDoCadaver") == 1 && chama(cadaver, "noCliente", "cabecaNoCadaverCliente") == 1, "");
        StringBuilder avisos = new StringBuilder();
        for (String plano : P_PLANOS) {
            String aviso = GoreCabeca.NA_MARCA + "_" + plano;
            if (!plano.equals(GoreCorteLivre.planoDoNome(aviso)) || !GoreCabeca.PLANOS.containsKey(GoreCorteLivre.planoDoNome(aviso))) {
                avisos.append(aviso).append(' ');
            }
        }
        conferir("aviso_da_rede_de_cada_plano_e_lido_pelo_cliente", avisos.length() == 0, "recusados=" + avisos);
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreCabecaEtapasMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return -1;
            }
            bytes = in.readAllBytes();
        }
        int chamadas = 0;
        boolean achou = false;
        for (MethodModel m : ClassFile.of().parse(bytes).methods()) {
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

    private static void adicionar(HumanVisual visual, String nome) {
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(nome);
        visual.getBodyVisuals().add(v);
    }

    private static List<String> marcasDoGore(HumanVisual visual) {
        List<String> saida = new ArrayList<>();
        for (ItemVisual v : visual.getBodyVisuals()) {
            String nome = v.getClothingItemName();
            if (nome != null && nome.startsWith("SMBGORE_")) {
                saida.add(nome);
            }
        }
        return saida;
    }

    private static IsoDeadBody corpo(String... marcas) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", true);
        campo(c, "animalType", null);
        HumanVisual visual = new HumanVisual(c);
        campo(c, "baseVisual", visual);
        for (String marca : marcas) {
            adicionar(visual, marca);
        }
        return c;
    }

    private static KahluaTableImpl modData(IsoDeadBody c) throws Exception {
        KahluaTableImpl tabela = new KahluaTableImpl(new HashMap<>());
        campo(c, "table", tabela);
        return tabela;
    }

    private static InventoryItem item(String tipo, boolean estatica, String chapeu) throws Exception {
        RoupaDeMesa item = (RoupaDeMesa) semConstrutor(RoupaDeMesa.class);
        campo(item, "module", "Base");
        campo(item, "name", tipo);
        campo(item, "type", tipo);
        campo(item, "fullType", "Base." + tipo);
        item.id = proximoId++;
        item.daMesa = new ItemVisual();
        item.daMesa.setItemType("Base." + tipo);
        registrar("Base." + tipo, estatica, chapeu);
        return item;
    }

    @SuppressWarnings("unchecked")
    private static void registrar(String tipo, boolean estatica, String chapeu) throws Exception {
        ClothingItem roupa = (ClothingItem) semConstrutor(ClothingItem.class);
        roupa.isStatic = estatica;
        roupa.hatCategory = chapeu;
        Object estado = semConstrutor(Class.forName("zombie.asset.Asset$PRIVATE"));
        campo(estado, "currentState", zombie.asset.Asset.State.EMPTY);
        campo(roupa, "priv", estado);
        Item script = (Item) semConstrutor(Item.class);
        campo(script, "clothingItemAsset", roupa);
        Object itens = ler(ScriptManager.instance, "items");
        ((Map<String, Object>) ler(itens, "fullTypeToScriptMap")).put(tipo, script);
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

    private static final class RoupaDeMesa extends InventoryItem {
        private ItemVisual daMesa;

        private RoupaDeMesa() {
            super("Base", "Mesa", "Mesa", "Mesa");
        }

        @Override
        public ItemVisual getVisual() {
            return daMesa;
        }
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
