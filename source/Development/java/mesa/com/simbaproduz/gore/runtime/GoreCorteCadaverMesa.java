package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.iso.objects.IsoDeadBody;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ItemBodyLocation;

public final class GoreCorteCadaverMesa {
    private static final String[][] ESPERADO = {
        {"pescoco", "pescoco", "50", "Bip01_Neck", "ParteCabeca", "ParteCabeca"},
        {"cotovelo_E", "antebracoE", "10", "Bip01_L_Forearm", "ParteAntebraco", "ParteAntebraco"},
        {"cotovelo_D", "antebracoD", "10", "Bip01_R_Forearm", "ParteAntebraco", "ParteAntebraco"},
        {"punho_E", "antebracoE", "90", "Bip01_L_Forearm", "ParteMao", "ParteAntebraco"},
        {"punho_D", "antebracoD", "90", "Bip01_R_Forearm", "ParteMao", "ParteAntebraco"},
        {"joelho_E", "canelaE", "10", "Bip01_L_Calf", "ParteCanela", "ParteCanela"},
        {"joelho_D", "canelaD", "10", "Bip01_R_Calf", "ParteCanela", "ParteCanela"},
        {"tornozelo_E", "canelaE", "90", "Bip01_L_Calf", "PartePe", "ParteCanela"},
        {"tornozelo_D", "canelaD", "90", "Bip01_R_Calf", "PartePe", "ParteCanela"}};
    private static final String LIVRE = "SMBGORE_Livre_";
    private static int falhas;
    private static int proximoId = 910000;

    private GoreCorteCadaverMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        String roteiro = argumentos.length > 1 ? Files.readString(Path.of(argumentos[1])) : null;
        System.out.println("MESA|roteiro_dos_itens|" + (roteiro == null ? "sem_arquivo" : argumentos[1]) + "|build=" + rotulo);
        conferir("os_9_cortes_do_jogo_tem_marca_livre", ESPERADO.length == GoreCorte.CORTES.length && GoreCorte.LIVRE_NO_CADAVER.size() == GoreCorte.CORTES.length
                && GoreCorte.LIVRE_NO_CADAVER.keySet().containsAll(List.of(GoreCorte.CORTES)), "mapa=" + GoreCorte.LIVRE_NO_CADAVER.keySet());
        for (String[] e : ESPERADO) {
            marcas(e, roteiro);
        }
        filtro();
        cortesEmVida();
        roupaDoMembro();
        cortesSeguidosNaRoupa();
        marcasHerdadas();
        todasAsOrdens();
        segundoCorteNoMesmoOsso();
        mesmoOssoEmVida();
        penduradoSolto();
        metadeDeBaixo();
        bracoSemMaoNoGolpe();
        pedacoDoSegundoCorte();
        textoDoShader();
        variosPlanos();
        varyingsPorPrograma();
        conferir("limites_da_placa_tem_um_nome_por_leitura", GoreCamada3D.LIMITES.length == GoreCamada3D.NOMES_DOS_LIMITES.length, "");
        matrizDoCorte();
        ligacoes();
        System.out.println(falhas == 0 ? "MESA_CORTE_CADAVER_PASS build=" + rotulo : "MESA_CORTE_CADAVER_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void marcas(String[] e, String roteiro) throws Exception {
        String corte = e[0];
        String corpo = GoreCorte.marcaNoCadaver(corte, false);
        String parte = GoreCorte.marcaNoCadaver(corte, true);
        String corpoEsperado = LIVRE + e[1] + "_corpo_" + e[2];
        String parteEsperada = LIVRE + e[1] + "_parte_" + e[2];
        conferir(corte + "_marca_do_cadaver", corpoEsperado.equals(corpo), corpo);
        conferir(corte + "_marca_do_pedaco", parteEsperada.equals(parte), parte);
        GoreCorteLivre.Pedido doPedaco = GoreCorteLivre.daMarca(parte);
        GoreCorteLivre.Pedido doCadaver = GoreCorteLivre.daMarca(corpo);
        conferir(corte + "_pedaco_lido_pelo_recorte", doPedaco != null && doPedaco.parte() && e[3].equals(doPedaco.osso())
                && Math.round(doPedaco.fracao() * 100.0f) == Integer.parseInt(e[2]), String.valueOf(doPedaco));
        conferir(corte + "_cadaver_lido_pelo_recorte", doCadaver != null && !doCadaver.parte() && e[3].equals(doCadaver.osso()), String.valueOf(doCadaver));
        IsoDeadBody pedaco = corpo(true, null, corpo, parte);
        List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual());
        conferir(corte + "_pedaco_tem_um_so_pedido_de_parte", pedidos.size() == 1 && pedidos.get(0).parte() && e[3].equals(pedidos.get(0).osso()),
                String.valueOf(pedidos));
        conferir(corte + "_pedaco_e_parte", GoreParte.ehParte(pedaco), "marcas=" + corpo + "+" + parte);
        conferir(corte + "_pedaco_sem_chave_usa_o_osso", ("SMB_GORE." + e[5]).equals(GoreParte.tipoDaParte(pedaco)), GoreParte.tipoDaParte(pedaco));
        modData(pedaco).rawset(GoreParte.CHAVE_DO_ITEM, GoreParte.ITEM_DO_COTO.get(corte));
        conferir(corte + "_item_igual_ao_de_antes", ("SMB_GORE." + e[4]).equals(GoreParte.tipoDaParte(pedaco)), GoreParte.tipoDaParte(pedaco));
        IsoDeadBody cadaver = corpo(true, null, corpo);
        conferir(corte + "_cadaver_nao_e_parte", !GoreParte.ehParte(cadaver) && GoreParte.tipoDaParte(cadaver) == null, "marcas=" + corpo);
        modData(cadaver).rawset(GoreParte.CHAVE_DO_ITEM, "ParteMao");
        conferir(corte + "_chave_nao_faz_item_de_cadaver", GoreParte.tipoDaParte(cadaver) == null, String.valueOf(GoreParte.tipoDaParte(cadaver)));
        if (roteiro != null) {
            conferir(corte + "_itens_de_script_existem", roteiro.contains("ClothingItem = " + corpo + ",") && roteiro.contains("ClothingItem = " + parte + ","),
                    corpo + " " + parte);
        }
    }

    private static void filtro() throws Exception {
        conferir("filtro_aceita_cadaver_inteiro", GoreCorteCadaver.alvoAceito(corpo(true, null)), "");
        conferir("filtro_aceita_cadaver_com_cortes", GoreCorteCadaver.alvoAceito(corpo(true, null, LIVRE + "bracoE_corpo_50", "SMBGORE_Coto_joelho_D_corpo_limpo",
                GoreCorte.marcaNoCadaver("punho_D", false))), "");
        conferir("filtro_recusa_pedaco_novo", !GoreCorteCadaver.alvoAceito(corpo(true, null, GoreCorte.marcaNoCadaver("punho_D", false),
                GoreCorte.marcaNoCadaver("punho_D", true))), "");
        conferir("filtro_recusa_pedaco_antigo_coto", !GoreCorteCadaver.alvoAceito(corpo(true, null, "SMBGORE_Coto_punho_D_corpo_limpo",
                "SMBGORE_Coto_punho_D_parte_limpo")), "");
        conferir("filtro_recusa_pedaco_de_corte_em_vida", !GoreCorteCadaver.alvoAceito(corpo(true, null, LIVRE + "bracoE_corpo_50", LIVRE + "bracoE_parte_50")), "");
        conferir("filtro_recusa_cabeca_por_plano", !GoreCorteCadaver.alvoAceito(corpo(true, null, LIVRE + "cabeca_parte_calota")), "");
        conferir("filtro_recusa_metade_de_baixo", !GoreCorteCadaver.alvoAceito(corpo(true, null, LIVRE + "cintura_parte_30_limpa_1a")), "");
        conferir("filtro_recusa_nao_zumbi", !GoreCorteCadaver.alvoAceito(corpo(false, null)), "");
        conferir("filtro_recusa_animal", !GoreCorteCadaver.alvoAceito(corpo(true, "cow")), "");
        conferir("filtro_recusa_nada", !GoreCorteCadaver.alvoAceito(null), "");
    }

    private static void cortesEmVida() throws Exception {
        livres("sem_corte", Set.of(), corpo(true, null));
        livres("braco_esquerdo_em_vida", Set.of("cotovelo_E", "punho_E"), corpo(true, null, LIVRE + "bracoE_corpo_50"));
        livres("antebraco_direito_em_vida", Set.of("punho_D"), corpo(true, null, LIVRE + "antebracoD_corpo_50"));
        livres("coxa_esquerda_em_vida", Set.of("joelho_E", "tornozelo_E"), corpo(true, null, LIVRE + "coxaE_corpo_50"));
        livres("canela_direita_em_vida", Set.of("tornozelo_D"), corpo(true, null, LIVRE + "canelaD_corpo_30"));
        livres("cintura_em_vida", Set.of("joelho_E", "tornozelo_E", "joelho_D", "tornozelo_D"), corpo(true, null, LIVRE + "cintura_corpo_30_limpa_1a"));
        livres("pescoco_em_vida", Set.of("pescoco"), corpo(true, null, LIVRE + "pescoco_corpo_50"));
        livres("cabeca_por_plano_em_vida_deixa_o_pescoco_livre", Set.of(), corpo(true, null, LIVRE + "cabeca_corpo_calota"));
        livres("pescoco_em_vida_a_70_fecha_o_pescoco", Set.of("pescoco"), corpo(true, null, LIVRE + "pescoco_corpo_70"));
        livres("cotovelo_antigo_coto", Set.of("cotovelo_E", "punho_E"), corpo(true, null, "SMBGORE_Coto_cotovelo_E_corpo_limpo"));
        livres("punho_ja_cortado_no_cadaver", Set.of("punho_E"), corpo(true, null, GoreCorte.marcaNoCadaver("punho_E", false)));
        livres("dois_cortes_em_vida", Set.of("cotovelo_E", "punho_E", "joelho_D", "tornozelo_D"),
                corpo(true, null, LIVRE + "bracoE_corpo_90", LIVRE + "coxaD_corpo_40"));
    }

    private static void livres(String nome, Set<String> bloqueados, IsoDeadBody cadaver) {
        List<String> feitos = GoreCorte.cortesFeitosNoCadaver(cadaver);
        List<String> livres = GoreCorteCadaver.livres(feitos);
        boolean certo = livres.size() == GoreCorte.CORTES.length - bloqueados.size();
        for (String corte : GoreCorte.CORTES) {
            certo &= livres.contains(corte) != bloqueados.contains(corte);
        }
        conferir("vida_" + nome, certo, "livres=" + livres + " bloqueados_esperados=" + bloqueados);
    }

    private static void roupaDoMembro() throws Exception {
        BodyLocationGroup grupo = new BodyLocationGroup("SMBMesaCorteCadaver");
        grupo.getOrCreateLocation(ItemBodyLocation.TSHIRT);
        grupo.getOrCreateLocation(ItemBodyLocation.EYES);
        grupo.getOrCreateLocation(ItemBodyLocation.JACKET);
        IsoDeadBody cadaver = corpo(true, null);
        WornItems vestidos = new WornItems(grupo);
        campo(cadaver, "wornItems", vestidos);
        InventoryItem camiseta = item("Tshirt_Sport", false, null);
        InventoryItem oculos = item("Glasses_Normal", true, null);
        InventoryItem jaqueta = item("Jacket_WhiteTINT", false, null);
        vestidos.setItem(ItemBodyLocation.TSHIRT, camiseta);
        vestidos.setItem(ItemBodyLocation.EYES, oculos);
        vestidos.setItem(ItemBodyLocation.JACKET, jaqueta);
        GoreCorte.Roupas comCopia = GoreCorte.levarRoupasDoCadaver(cadaver, Set.of(ItemBodyLocation.TSHIRT.toString()), true, true);
        boolean saiu = comCopia.itens().size() == 1 && comCopia.itens().get(0)[1] == camiseta && !vestidos.contains(camiseta);
        boolean copiou = comCopia.copias().size() == 1 && comCopia.copias().get(0) != jaqueta.getVisual()
                && "Base.Jacket_WhiteTINT".equals(comCopia.copias().get(0).getItemType());
        conferir("roupa_do_lugar_do_corte_sai_do_cadaver", saiu, "itens=" + comCopia.itens().size());
        conferir("pedaco_leva_copia_da_roupa_que_ficou", copiou, "copias=" + tipos(comCopia.copias()));
        conferir("oculos_fica_no_cadaver_e_nao_vai_ao_pedaco", vestidos.contains(oculos) && !tipos(comCopia.copias()).contains("Base.Glasses_Normal"),
                "copias=" + tipos(comCopia.copias()));
        IsoDeadBody outro = corpo(true, null);
        WornItems outrosVestidos = new WornItems(grupo);
        campo(outro, "wornItems", outrosVestidos);
        outrosVestidos.setItem(ItemBodyLocation.EYES, item("Glasses_Normal", true, null));
        GoreCorte.Roupas semCopia = GoreCorte.levarRoupasDoCadaver(outro, Set.of(ItemBodyLocation.TSHIRT.toString()), true);
        conferir("cliente_e_cabeca_continuam_sem_copia", semCopia.copias().isEmpty() && semCopia.itens().isEmpty(), "copias=" + semCopia.copias().size());
    }

    private static void cortesSeguidosNaRoupa() throws Exception {
        BodyLocationGroup grupo = new BodyLocationGroup("SMBMesaCortesSeguidos");
        ItemBodyLocation[] lugares = {ItemBodyLocation.HAT, ItemBodyLocation.EYES, ItemBodyLocation.MASK, ItemBodyLocation.BACK, ItemBodyLocation.NECKLACE,
            ItemBodyLocation.TSHIRT, ItemBodyLocation.SHOES};
        Object[][] roupas = {{"Hat_BaseballCap", true, "Group01"}, {"Glasses_Normal", true, null}, {"Hat_SurgicalMask_Blue", true, "nobeard"},
            {"Bag_Schoolbag", false, null}, {"Necklace_Gold", false, null}, {"Tshirt_Sport", false, null}, {"Shoes_Black", false, null}};
        Set<String> estaticas = Set.of("Base.Hat_BaseballCap", "Base.Glasses_Normal", "Base.Hat_SurgicalMask_Blue");
        IsoDeadBody cadaver = corpo(true, null);
        WornItems vestidos = new WornItems(grupo);
        campo(cadaver, "wornItems", vestidos);
        List<InventoryItem> todas = new ArrayList<>();
        for (int i = 0; i < lugares.length; i++) {
            grupo.getOrCreateLocation(lugares[i]);
            InventoryItem roupa = item((String) roupas[i][0], (Boolean) roupas[i][1], (String) roupas[i][2]);
            vestidos.setItem(lugares[i], roupa);
            todas.add(roupa);
        }
        InventoryItem chapeu = todas.get(0);
        conferir("mesa_le_a_roupa_como_o_jogo", GoreCorte.estatico(chapeu.getVisual()) && GoreCorte.estatico(todas.get(1).getVisual())
                && GoreCorte.estatico(todas.get(2).getVisual()) && !GoreCorte.estatico(todas.get(3).getVisual())
                && !GoreCorte.estatico(todas.get(5).getVisual()), "");
        String[] seguidos = {"punho_D", "cotovelo_E", "joelho_D", "tornozelo_E", "pescoco"};
        List<InventoryItem> sairam = new ArrayList<>();
        boolean chapeuAteACabeca = true;
        boolean semEstatica = true;
        boolean soDesenho = true;
        StringBuilder rastro = new StringBuilder();
        for (String corte : seguidos) {
            GoreCorte.Roupas r = GoreCorte.levarRoupasDoCadaver(cadaver, GoreCorte.ROUPAS.getOrDefault(corte, Set.of()), true, true);
            for (Object[] par : r.itens()) {
                sairam.add((InventoryItem) par[1]);
            }
            List<String> copiadas = tipos(r.copias());
            for (String tipo : copiadas) {
                semEstatica &= !estaticas.contains(tipo);
            }
            for (ItemVisual copia : r.copias()) {
                for (InventoryItem roupa : todas) {
                    soDesenho &= copia != roupa.getVisual();
                }
            }
            if (!"pescoco".equals(corte)) {
                chapeuAteACabeca &= vestidos.contains(chapeu);
            }
            rastro.append(corte).append(":copias=").append(copiadas).append(";");
        }
        boolean chapeuSaiNaCabeca = !vestidos.contains(chapeu) && sairam.stream().filter(x -> x == chapeu).count() == 1;
        boolean umLugarSo = true;
        for (InventoryItem roupa : todas) {
            long fora = sairam.stream().filter(x -> x == roupa).count();
            umLugarSo &= fora <= 1 && (vestidos.contains(roupa) ? 1 : 0) + fora == 1;
        }
        conferir("cortes_seguidos_chapeu_fica_no_cadaver_ate_o_corte_da_cabeca", chapeuAteACabeca && chapeuSaiNaCabeca, rastro.toString());
        conferir("cortes_seguidos_chapeu_oculos_e_mascara_nunca_vao_ao_pedaco", semEstatica, rastro.toString());
        conferir("cortes_seguidos_nenhuma_roupa_em_dois_lugares", umLugarSo && sairam.size() == new HashSet<>(sairam).size(),
                "sairam=" + sairam.size() + " vestidas=" + vestidos.size());
        conferir("cortes_seguidos_copia_e_so_desenho", soDesenho, "");
    }

    private static void marcasHerdadas() throws Exception {
        String desenhoDoJogo = "ZedDmg_BELLY_Bullet";
        String[] daVida = {LIVRE + "cabeca_corpo_mandibula", "SMBGORE_Coto_cotovelo_D_corpo_pendurado", LIVRE + "borda_derramada1_corpo_10",
            LIVRE + "tripa_derramada1_corpo_10"};
        String[] seguidos = {"pescoco", "punho_D", "cotovelo_E", "joelho_D", "tornozelo_E"};
        IsoDeadBody cadaver = corpo(true, null, daVida);
        adicionar(cadaver.getHumanVisual(), desenhoDoJogo);
        boolean soAPropria = true;
        boolean contaCerta = true;
        boolean guardaODoJogo = true;
        boolean umPedido = true;
        Set<String> nosPedacos = new HashSet<>();
        Set<String> levadas = new HashSet<>();
        StringBuilder rastro = new StringBuilder();
        for (int i = 0; i < seguidos.length; i++) {
            String doCadaver = GoreCorte.marcaNoCadaver(seguidos[i], false);
            String daParte = GoreCorte.marcaNoCadaver(seguidos[i], true);
            adicionar(cadaver.getHumanVisual(), doCadaver);
            IsoDeadBody pedaco = corpo(true, null);
            for (ItemVisual v : cadaver.getHumanVisual().getBodyVisuals()) {
                adicionar(pedaco.getHumanVisual(), v.getClothingItemName());
            }
            int tiradas = GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), daParte);
            adicionar(pedaco.getHumanVisual(), daParte);
            List<String> marcas = marcasDoGore(pedaco.getHumanVisual());
            List<String> esperadas = new ArrayList<>();
            for (String m : daVida) {
                if (GoreCorteLivre.abaixoDaParte(GoreCorteLivre.daMarca(m), GoreCorteLivre.daMarca(daParte))) {
                    esperadas.add(m);
                }
            }
            levadas.addAll(esperadas);
            esperadas.add(daParte);
            soAPropria &= marcas.equals(esperadas);
            contaCerta &= tiradas == daVida.length + i + 1 - (esperadas.size() - 1);
            guardaODoJogo &= nomes(pedaco.getHumanVisual()).contains(desenhoDoJogo);
            List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual());
            umPedido &= pedidos.size() == esperadas.size() && pedidos.get(0).parte() && GoreParte.ehParte(pedaco);
            for (String m : marcas) {
                if (!esperadas.contains(m) || m.equals(daParte)) {
                    nosPedacos.add(m);
                }
            }
            rastro.append(seguidos[i]).append(":tiradas=").append(tiradas).append(":marcas=").append(marcas).append(";");
        }
        List<String> doCadaver = marcasDoGore(cadaver.getHumanVisual());
        Set<String> repetidas = new HashSet<>(doCadaver);
        repetidas.retainAll(nosPedacos);
        conferir("cortes_seguidos_pedaco_so_tem_a_propria_marca_de_parte", soAPropria && contaCerta, rastro.toString());
        conferir("cortes_seguidos_nenhuma_marca_do_cadaver_repetida_no_pedaco", repetidas.isEmpty(), "repetidas=" + repetidas);
        conferir("cortes_seguidos_cadaver_guarda_todas_as_suas_marcas", doCadaver.size() == daVida.length + seguidos.length
                && !GoreParte.ehParte(cadaver), "cadaver=" + doCadaver);
        conferir("cortes_seguidos_pedaco_guarda_o_desenho_do_jogo", guardaODoJogo, "");
        conferir("cortes_seguidos_pedaco_continua_pedaco_com_um_pedido", umPedido, "");
        boolean levadaSoNoPedaco = levadas.equals(Set.of(LIVRE + "cabeca_corpo_mandibula"));
        for (String m : levadas) {
            levadaSoNoPedaco &= GoreCorteLivre.marcaSuperada(GorePeca.toco(m), GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual()));
        }
        conferir("cortes_seguidos_plano_da_cabeca_vai_com_a_cabeca_e_some_do_cadaver", levadaSoNoPedaco, "levadas=" + levadas);
    }

    private static final String[][] EM_VIDA = {
        {"Bip01_L_UpperArm", "0.5"}, {"Bip01_L_Forearm", "0.5"}, {"Bip01_R_UpperArm", "0.5"}, {"Bip01_R_Forearm", "0.5"},
        {"Bip01_L_Thigh", "0.5"}, {"Bip01_L_Calf", "0.5"}, {"Bip01_R_Thigh", "0.5"}, {"Bip01_R_Calf", "0.5"},
        {"Bip01_Neck", "0.5"}, {GoreCabeca.OSSO, "calota"}, {GoreCabeca.OSSO, "mandibula"}, {GoreCorteLivre.OSSO_DA_CINTURA, "0.3"},
        {"Bip01_L_Forearm", "0.9"}, {"Bip01_R_Calf", "0.9"}};
    private static long estadosVistos;
    private static long ordensDoCadaver;
    private static String primeiraFalha = "";
    private static final java.util.TreeSet<Integer> DESENHOS = new java.util.TreeSet<>();

    private static void todasAsOrdens() throws Exception {
        java.util.Set<String> vistos = new HashSet<>();
        visitarVida(new java.util.TreeSet<>(), vistos);
        conferir("ordens_em_vida_e_no_cadaver_nunca_passam_do_desenho", primeiraFalha.isEmpty(),
                "estados=" + estadosVistos + " teto=" + GoreCorteLivre.CORTES_MAX + " " + primeiraFalha);
        ordensDoCadaver = 0;
        primeiraFalha = "";
        permutar(new ArrayList<>(List.of(GoreCorte.CORTES)), new ArrayList<>());
        conferir("as_9_fatorial_ordens_do_cadaver_inteiro_cabem_no_desenho", primeiraFalha.isEmpty() && ordensDoCadaver == 362880L,
                "ordens=" + ordensDoCadaver + " " + primeiraFalha);
    }

    private static final String[][] BAIXO_E_CIMA = {{"punho_E", "cotovelo_E"}, {"punho_D", "cotovelo_D"}, {"tornozelo_E", "joelho_E"},
        {"tornozelo_D", "joelho_D"}};

    private static void segundoCorteNoMesmoOsso() throws Exception {
        StringBuilder errado = new StringBuilder();
        for (String[] par : BAIXO_E_CIMA) {
            String baixo = GoreCorte.marcaNoCadaver(par[0], false);
            String cima = GoreCorte.marcaNoCadaver(par[1], false);
            List<String> depoisDoBaixo = GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(corpo(true, null, baixo)));
            List<String> depoisDoCima = GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(corpo(true, null, cima)));
            if (!depoisDoBaixo.contains(par[1]) || depoisDoBaixo.contains(par[0])) {
                errado.append(par[0]).append("_depois_").append(par[1]).append("_nao_entra ");
            }
            if (depoisDoCima.contains(par[0]) || depoisDoCima.contains(par[1])) {
                errado.append(par[1]).append("_depois_").append(par[0]).append("_entra ");
            }
            for (String[] ordem : new String[][] {{baixo, cima}, {cima, baixo}}) {
                List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(corpo(true, null, ordem).getHumanVisual());
                GoreCorteLivre.Pedido esperado = GoreCorteLivre.daMarca(cima);
                if (desenho.size() != 1 || !desenho.get(0).equals(esperado)) {
                    errado.append(par[0]).append('+').append(par[1]).append("_desenha_").append(desenho).append(' ');
                }
            }
            List<String> depoisDosDois = GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(corpo(true, null, baixo, cima)));
            if (depoisDosDois.contains(par[0]) || depoisDosDois.contains(par[1])) {
                errado.append(par[0]).append('+').append(par[1]).append("_ainda_livre ");
            }
        }
        conferir("de_baixo_para_cima_no_mesmo_osso_e_o_corpo_desenha_o_mais_perto_do_tronco", errado.length() == 0, errado.toString());
    }

    private static final String[] DE_FORA = {LIVRE + "pescoco_corpo_50", LIVRE + "cabeca_corpo_mandibula", "SMBGORE_Coto_cotovelo_D_corpo_pendurado",
        LIVRE + "borda_derramada1_corpo_10", LIVRE + "tripa_derramada1_corpo_10", "SMBGORE_Coto_cotovelo_E_corpo_pendurado"};

    private static void pedacoDoSegundoCorte() throws Exception {
        StringBuilder errado = new StringBuilder();
        String[][] casos = {{"punho_E", "cotovelo_E", "punho_D"}, {"punho_D", "cotovelo_D", "tornozelo_E"}, {"tornozelo_E", "joelho_E", "joelho_D"},
            {"tornozelo_D", "joelho_D", "punho_E"}};
        for (String[] caso : casos) {
            String baixo = GoreCorte.marcaNoCadaver(caso[0], false);
            String cimaNoCorpo = GoreCorte.marcaNoCadaver(caso[1], false);
            String daParte = GoreCorte.marcaNoCadaver(caso[1], true);
            String outroMembro = GoreCorte.marcaNoCadaver(caso[2], false);
            List<String> doCadaver = new ArrayList<>(List.of(DE_FORA));
            doCadaver.add(baixo);
            doCadaver.add(outroMembro);
            doCadaver.add(cimaNoCorpo);
            IsoDeadBody pedaco = corpo(true, null, doCadaver.toArray(new String[0]));
            GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), daParte);
            adicionar(pedaco.getHumanVisual(), daParte);
            Set<String> marcas = new HashSet<>(marcasDoGore(pedaco.getHumanVisual()));
            if (!marcas.equals(Set.of(baixo, daParte))) {
                errado.append(caso[1]).append("_marcas=").append(marcas).append(' ');
            }
            List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual());
            if (pedidos.size() != 2 || !pedidos.get(0).equals(GoreCorteLivre.daMarca(daParte)) || !pedidos.get(1).equals(GoreCorteLivre.daMarca(baixo))
                    || !GoreParte.ehParte(pedaco)) {
                errado.append(caso[1]).append("_pedidos=").append(pedidos).append(' ');
            }
            IsoDeadBody soAParte = corpo(true, null, cimaNoCorpo, outroMembro);
            GoreCorte.tirarMarcasDoCadaver(soAParte.getHumanVisual(), daParte);
            adicionar(soAParte.getHumanVisual(), daParte);
            if (GoreCorteLivre.pedidosDoVisual(soAParte.getHumanVisual()).size() != 1) {
                errado.append(caso[1]).append("_sem_o_de_baixo_tem_mais_de_um_pedido ");
            }
        }
        String[][] emVida = {{"coxaE", "50", "canelaE", "30"}, {"bracoD", "50", "antebracoD", "90"}, {"antebracoE", "40", "antebracoE", "90"}};
        for (String[] caso : emVida) {
            String daParte = LIVRE + caso[0] + "_parte_" + caso[1];
            String deBaixo = LIVRE + caso[2] + "_corpo_" + caso[3];
            IsoDeadBody pedaco = corpo(true, null, LIVRE + caso[0] + "_corpo_" + caso[1], deBaixo, LIVRE + "pescoco_corpo_50",
                    "SMBGORE_Coto_cotovelo_D_corpo_pendurado");
            GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), daParte);
            adicionar(pedaco.getHumanVisual(), daParte);
            if (!new HashSet<>(marcasDoGore(pedaco.getHumanVisual())).equals(Set.of(deBaixo, daParte))
                    || GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual()).size() != 2) {
                errado.append(caso[0]).append('+').append(caso[2]).append("_marcas=").append(marcasDoGore(pedaco.getHumanVisual())).append(' ');
            }
        }
        String[][] nunca = {{"antebracoE_parte_90", "antebracoE_corpo_10"}, {"canelaD_parte_10", "coxaD_corpo_50"}, {"antebracoE_parte_10", "antebracoD_corpo_90"},
            {"cabeca_parte_calota", "cabeca_corpo_mandibula"}, {"cabeca_parte_mandibula", "cabeca_corpo_calota"},
            {"antebracoE_parte_10", "cabeca_corpo_calota"}, {"pescoco_corpo_50", "cabeca_corpo_calota"}};
        for (String[] caso : nunca) {
            if (GoreCorteLivre.abaixoDaParte(GoreCorteLivre.daMarca(LIVRE + caso[1]), GoreCorteLivre.daMarca(LIVRE + caso[0]))) {
                errado.append(caso[0]).append("_herda_").append(caso[1]).append(' ');
            }
        }
        String[][] etapas = {{"pescoco_parte_50", "cabeca_corpo_calota"}, {"pescoco_parte_50", "cabeca_corpo_mandibula"},
            {"pescoco_parte_50", "cabeca_corpo_nuca"}};
        for (String[] caso : etapas) {
            if (!GoreCorteLivre.abaixoDaParte(GoreCorteLivre.daMarca(LIVRE + caso[1]), GoreCorteLivre.daMarca(LIVRE + caso[0]))) {
                errado.append(caso[0]).append("_sem_").append(caso[1]).append(' ');
            }
        }
        conferir("pedaco_do_segundo_corte_tem_a_parte_e_so_o_corte_de_baixo_do_proprio_membro", errado.length() == 0, errado.toString());
    }

    private static float pontoEmVida(String[] corte) {
        return corte[1].matches("[0-9.]+") ? Float.parseFloat(corte[1]) : 0.5f;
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

    private static void mesmoOssoEmVida() throws Exception {
        StringBuilder errado = new StringBuilder();
        String[][] casos = {{"antebracoE", "Bip01_L_Forearm"}, {"antebracoD", "Bip01_R_Forearm"}, {"canelaE", "Bip01_L_Calf"}, {"canelaD", "Bip01_R_Calf"}};
        for (String[] caso : casos) {
            IsoZombie semAPonta = zumbiCom(LIVRE + caso[0] + "_corpo_90");
            IsoZombie semOMeio = zumbiCom(LIVRE + caso[0] + "_corpo_50");
            boolean certo = !GoreCorte.jaCortado(semAPonta, caso[1], 0.5f) && !GoreCorte.jaCortado(semAPonta, caso[1], 0.1f)
                    && GoreCorte.jaCortado(semAPonta, caso[1], 0.9f) && GoreCorte.jaCortado(semAPonta, caso[1], 0.95f)
                    && GoreCorte.jaCortado(semOMeio, caso[1], 0.9f) && GoreCorte.jaCortado(semOMeio, caso[1], 0.5f)
                    && !GoreCorte.jaCortado(semOMeio, caso[1], 0.2f);
            if (!certo) {
                errado.append(caso[0]).append(' ');
            }
        }
        IsoZombie calota = zumbiCom(LIVRE + "cabeca_corpo_calota");
        IsoZombie cintura = zumbiCom(LIVRE + "cintura_corpo_30_limpa_1a");
        IsoZombie braco = zumbiCom(LIVRE + "bracoE_corpo_50");
        boolean resto = GoreCorte.jaCortado(calota, GoreCabeca.OSSO, 0.5f) && GoreCorte.jaCortado(calota, "Bip01_Neck", 0.5f) == GoreCorte.jaCortado(calota, "Bip01_Neck")
                && GoreCorte.jaCortado(cintura, GoreCorteLivre.OSSO_DA_CINTURA, 0.1f) && GoreCorte.jaCortado(braco, "Bip01_L_Forearm", 0.1f)
                && !GoreCorte.jaCortado(braco, "Bip01_R_Forearm", 0.9f);
        conferir("em_vida_de_baixo_para_cima_no_mesmo_osso_e_o_resto_como_antes", errado.length() == 0 && resto, "errados=" + errado + " resto=" + resto);
    }

    private static void penduradoSolto() throws Exception {
        String pendE = "SMBGORE_Coto_cotovelo_E_corpo_pendurado";
        String pendD = "SMBGORE_Coto_cotovelo_D_corpo_pendurado";
        IsoZombie zumbi = zumbiCom(pendE, pendD);
        HumanVisual v = zumbi.getHumanVisual();
        boolean maoFica = !GoreCorte.PENDURAVEIS.contains(GoreFerida.JUNTA.get("Bip01_L_Forearm"))
                && !GoreCorte.PENDURAVEIS.contains(GoreFerida.JUNTA.get("Bip01_L_Calf"));
        boolean bracoSolta = "cotovelo_E".equals(GoreFerida.JUNTA.get("Bip01_L_UpperArm")) && "cotovelo_D".equals(GoreFerida.JUNTA.get("Bip01_R_UpperArm"));
        adicionar(v, LIVRE + "bracoE_corpo_90");
        GoreCorte.tirarPendurado(v, GoreFerida.JUNTA.get("Bip01_L_UpperArm"));
        GoreCorteLivre.esquecer(v);
        boolean solto = bracoSolta && !nomes(v).contains(pendE) && nomes(v).contains(pendD);
        List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(v);
        boolean noventa = desenho.size() == 1 && desenho.get(0).equals(GoreCorteLivre.daMarca(LIVRE + "bracoE_corpo_90"));
        boolean vidaLibera = !GoreCorte.jaCortado(zumbiCom(pendE, LIVRE + "antebracoE_corpo_90"), "Bip01_L_Forearm", 0.5f);
        IsoDeadBody pedaco = corpo(true, null, pendE, LIVRE + "antebracoE_corpo_90", LIVRE + "bracoE_corpo_90");
        GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), LIVRE + "bracoE_parte_90");
        adicionar(pedaco.getHumanVisual(), LIVRE + "bracoE_parte_90");
        boolean pedacoCerto = new HashSet<>(marcasDoGore(pedaco.getHumanVisual())).equals(Set.of(LIVRE + "bracoE_parte_90", LIVRE + "antebracoE_corpo_90"));
        conferir("pendurado_solto_sai_do_corpo_e_nao_vai_ao_pedaco", maoFica && solto && noventa && vidaLibera && pedacoCerto,
                "mao_fica=" + maoFica + " solto=" + solto + " noventa=" + noventa + " vida_libera=" + vidaLibera + " pedaco=" + pedacoCerto);
        String livre = "com/simbaproduz/gore/runtime/GoreCorteLivre.class";
        conferir("marca_no_braco_tira_o_pendurado_no_servidor_e_no_cliente", chama(livre, "colocar", "tirarPendurado") == 1, "");
    }

    private static void metadeDeBaixo() throws Exception {
        String daParte = LIVRE + "cintura_parte_30_limpa_1a";
        IsoDeadBody pedaco = corpo(true, null, LIVRE + "cintura_corpo_30_limpa_1a", LIVRE + "canelaE_corpo_30", LIVRE + "coxaD_corpo_50",
                LIVRE + "antebracoE_corpo_50", LIVRE + "pescoco_corpo_50", "SMBGORE_Coto_cotovelo_E_corpo_pendurado", LIVRE + "tripa_derramada1_corpo_10");
        GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), daParte);
        adicionar(pedaco.getHumanVisual(), daParte);
        Set<String> marcas = new HashSet<>(marcasDoGore(pedaco.getHumanVisual()));
        marcas.removeIf(GoreCorteLivre::companheiro);
        List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual());
        boolean certo = marcas.equals(Set.of(daParte, LIVRE + "canelaE_corpo_30", LIVRE + "coxaD_corpo_50")) && pedidos.size() == 3 && pedidos.get(0).parte();
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        boolean ligado = chama(corte, "nascerMetadeDeBaixo", "tirarMarcasDoCadaver") == 1
                && ordem(corte, "nascerMetadeDeBaixo", "duble", "tirarMarcasDoCadaver", "colocar");
        conferir("metade_de_baixo_leva_as_pernas_ja_cortadas_e_nada_de_fora", certo && ligado, "marcas=" + marcas + " pedidos=" + pedidos.size() + " ligado=" + ligado);
    }

    private static void bracoSemMaoNoGolpe() throws Exception {
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        String comPonto = "(Lzombie/characters/IsoZombie;Ljava/lang/String;F)Z";
        conferir("golpe_no_braco_sem_mao_usa_o_ponto_do_acerto", chamaComTipo(corte, "ferirBraco", "jaCortado", comPonto) == 1
                && chamaComTipo(corte, "aplicarLivre", "jaCortado", comPonto) == 1, "ferirBraco=" + chamaComTipo(corte, "ferirBraco", "jaCortado", comPonto));
    }

    private static int chamaComTipo(String recurso, String metodo, String alvo, String tipo) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreCorteCadaverMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return -1;
            }
            bytes = in.readAllBytes();
        }
        int n = 0;
        for (MethodModel m : ClassFile.of().parse(bytes).methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            for (CodeElement elemento : m.code().get()) {
                if (elemento instanceof InvokeInstruction chamada && chamada.name().equalsString(alvo) && chamada.type().stringValue().equals(tipo)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static String marcaEmVida(String[] corte) {
        if (GoreCabeca.OSSO.equals(corte[0])) {
            return GoreCorteLivre.marcaDaCabeca(corte[1], false);
        }
        if (GoreCorteLivre.OSSO_DA_CINTURA.equals(corte[0])) {
            return GoreCorteLivre.marcaDaCintura(Float.parseFloat(corte[1]), false, GoreCorteLivre.BORDA_LIMPA, 1L);
        }
        return GoreCorteLivre.marca(corte[0], Float.parseFloat(corte[1]), false);
    }

    private static void visitarVida(java.util.TreeSet<String> feitas, java.util.Set<String> vistos) throws Exception {
        if (!vistos.add("v" + feitas)) {
            return;
        }
        estadosVistos++;
        checar(feitas, "vida");
        visitarCadaver(feitas, new java.util.TreeSet<>(), vistos);
        IsoZombie zumbi = (IsoZombie) semConstrutor(IsoZombie.class);
        HumanVisual visual = new HumanVisual(zumbi);
        campo(zumbi, "humanVisual", visual);
        for (String m : feitas) {
            adicionar(visual, m);
        }
        GoreCorteLivre.esquecer(visual);
        for (String[] corte : EM_VIDA) {
            String marca = marcaEmVida(corte);
            if (marca != null && !feitas.contains(marca) && !GoreCorte.jaCortado(zumbi, corte[0], pontoEmVida(corte))) {
                java.util.TreeSet<String> depois = new java.util.TreeSet<>(feitas);
                depois.add(marca);
                visitarVida(depois, vistos);
            }
        }
    }

    private static void visitarCadaver(java.util.TreeSet<String> daVida, java.util.TreeSet<String> noChao, java.util.Set<String> vistos)
            throws Exception {
        if (!vistos.add("c" + daVida + noChao)) {
            return;
        }
        estadosVistos++;
        java.util.TreeSet<String> todas = new java.util.TreeSet<>(daVida);
        todas.addAll(noChao);
        checar(todas, "cadaver");
        IsoDeadBody cadaver = corpo(true, null, todas.toArray(new String[0]));
        List<String> feitos = GoreCorte.cortesFeitosNoCadaver(cadaver);
        for (String corte : GoreCorteCadaver.livres(feitos)) {
            List<String> marcas = new ArrayList<>();
            if ("pescoco".equals(corte)) {
                GoreCabecaEtapas.Etapa etapa = GoreCabecaEtapas.proxima(GoreCabecaEtapas.NO_CADAVER, GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual()),
                        feitos.contains("pescoco"));
                if (etapa == null) {
                    continue;
                }
                for (String plano : etapa.planos()) {
                    marcas.add(etapa.marca(plano, false));
                }
                marcas.add(GoreCorte.marcaNoCadaver("pescoco", false));
            } else {
                marcas.add(GoreCorte.marcaNoCadaver(corte, false));
            }
            for (String marca : marcas) {
                java.util.TreeSet<String> depois = new java.util.TreeSet<>(noChao);
                depois.add(marca);
                visitarCadaver(daVida, depois, vistos);
            }
        }
    }

    private static void permutar(List<String> resto, List<String> feitos) throws Exception {
        if (resto.isEmpty()) {
            ordensDoCadaver++;
            return;
        }
        IsoDeadBody cadaver = corpo(true, null, feitos.toArray(new String[0]));
        List<String> livres = GoreCorteCadaver.livres(GoreCorte.cortesFeitosNoCadaver(cadaver));
        for (int i = 0; i < resto.size(); i++) {
            String corte = resto.get(i);
            List<String> depois = new ArrayList<>(feitos);
            if (livres.contains(corte)) {
                depois.add(GoreCorte.marcaNoCadaver(corte, false));
                if (primeiraFalha.isEmpty()) {
                    checarEmOrdem(depois, "ordem_do_cadaver");
                }
            }
            List<String> outros = new ArrayList<>(resto);
            outros.remove(i);
            permutar(outros, depois);
        }
    }

    private static void checar(java.util.Collection<String> marcas, String onde) throws Exception {
        if (primeiraFalha.isEmpty()) {
            checarEmOrdem(new ArrayList<>(marcas), onde);
        }
    }

    private static void checarEmOrdem(List<String> marcas, String onde) throws Exception {
        IsoDeadBody c = corpo(true, null, marcas.toArray(new String[0]));
        List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(c.getHumanVisual());
        if (desenho.size() > GoreCorteLivre.CORTES_MAX) {
            primeiraFalha = onde + ":desenho_" + desenho.size() + ":" + marcas;
            return;
        }
        Set<String> ossos = new HashSet<>();
        for (GoreCorteLivre.Pedido p : desenho) {
            ossos.add(p.osso());
        }
        DESENHOS.add(desenho.size());
        for (String m : marcas) {
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(m);
            if (p == null) {
                continue;
            }
            boolean desenhado = desenho.stream().anyMatch(d -> d.osso().equals(p.osso())
                    && (p.plano() == null ? d.plano() == null && d.fracao() == p.fracao() : p.plano().equals(d.plano())));
            boolean trocado = GoreCorteLivre.cortadoAcima(p.osso(), ossos) || desenho.stream().anyMatch(d -> GoreCorteLivre.maisPertoDoTronco(d, p));
            if (!desenhado && !trocado) {
                primeiraFalha = onde + ":aceito_e_sumido_" + m + ":" + marcas;
                return;
            }
        }
    }

    private static void textoDoShader() {
        int n = GoreCorteLivre.CORTES_MAX;
        String[] textos = {GoreCorteLivre.ACESSO_VERTICE, GoreCorteLivre.VERTICE_MEMBRO, GoreCorteLivre.ACESSO_FRAGMENTO, GoreCorteLivre.COMUM_FRAGMENTO,
            GoreCamada3D.VERTICE, GoreCamada3D.FRAGMENTO};
        java.util.regex.Pattern vetor = java.util.regex.Pattern.compile("(SmbCorte|SmbCentro|SmbOssoA|SmbOssoB|SmbRaio|SmbMatrizCorte|smbSoma|smbPesos)\\[(\\d+)\\]");
        java.util.regex.Pattern laco = java.util.regex.Pattern.compile("for \\(int (c|smbC) = 0; (c|smbC) < (\\d+);");
        java.util.regex.Pattern perfil = java.util.regex.Pattern.compile("SmbPerfil\\[(\\d+)\\]");
        StringBuilder errados = new StringBuilder();
        int achados = 0;
        for (String texto : textos) {
            java.util.regex.Matcher m = vetor.matcher(texto);
            while (m.find()) {
                achados++;
                if (Integer.parseInt(m.group(2)) != n) {
                    errados.append(m.group()).append(' ');
                }
            }
            m = laco.matcher(texto);
            while (m.find()) {
                achados++;
                if (Integer.parseInt(m.group(3)) != n) {
                    errados.append(m.group()).append(' ');
                }
            }
            m = perfil.matcher(texto);
            while (m.find()) {
                achados++;
                if (Integer.parseInt(m.group(1)) != n * 16) {
                    errados.append(m.group()).append(' ');
                }
            }
        }
        conferir("shader_gerado_tem_o_tamanho_da_constante", achados >= 12 && errados.length() == 0 && !String.join("", textos).contains("@CORTES@"),
                "constante=" + n + " achados=" + achados + " errados=" + errados);
        int ultimo = GoreCamada3D.RASGO + GoreCorteLivre.RASGO / 4;
        conferir("ficha_3d_cabe_os_cortes", GoreCamada3D.CENTRO - GoreCamada3D.CORTE == n && GoreCamada3D.OSSOS - GoreCamada3D.PERFIL == n * 4
                && GoreCamada3D.RASGO - GoreCamada3D.RAIO == (n + 3) / 4 && GoreCamada3D.TEXELS == ultimo, "texels=" + GoreCamada3D.TEXELS);
    }

    private static final int UNIFORMES_DO_FRAGMENTO_DO_JOGO = 15;
    private static final int TETO_DO_FRAGMENTO = 300;

    private static void matrizDoCorte() {
        String f = GoreCorteLivre.FRAGMENTO_DECLARA + GoreCorteLivre.FRAGMENTO_COMECO + GoreCorteLivre.FRAGMENTO_FIM;
        boolean texto = !f.contains("MatrixPalette") && f.contains("uniform mat4 SmbMatrizCorte[" + N + "];")
                && f.contains("mat4 smbMatrizDoCorte(int c)\n{\n\treturn SmbMatrizCorte[c];\n}");
        conferir("fragmento_sem_a_paleta_de_60_ossos", texto, "MatrixPalette=" + f.contains("MatrixPalette"));
        int gore = vetores(GoreCorteLivre.FRAGMENTO_DECLARA);
        int total = gore + UNIFORMES_DO_FRAGMENTO_DO_JOGO;
        conferir("fragmento_cabe_no_teto_de_vetores", total <= TETO_DO_FRAGMENTO && gore > 100,
                "gore=" + gore + " jogo=" + UNIFORMES_DO_FRAGMENTO_DO_JOGO + " total=" + total + " teto=" + TETO_DO_FRAGMENTO);
        java.util.Random sorte = new java.util.Random(4223L);
        boolean igual = true;
        String primeira = "";
        int casos = 0;
        for (int inicio : new int[] {0, 16}) {
            java.nio.FloatBuffer paleta = org.lwjgl.BufferUtils.createFloatBuffer(inicio + 60 * 16);
            for (int i = 0; i < paleta.capacity(); i++) {
                paleta.put(i, sorte.nextFloat() * 4.0f - 2.0f);
            }
            paleta.position(inicio);
            float[][] tampas = {{3, 17, 34, 52, -1}, {0, 59, 7, -1, -1}, {12, 12, 41, 30, 6}, {-1, -1, -1, -1, -1}};
            for (float[] tampa : tampas) {
                java.nio.FloatBuffer centro = org.lwjgl.BufferUtils.createFloatBuffer(N * 4);
                for (int c = 0; c < N; c++) {
                    centro.put(c * 4 + 3, c < tampa.length ? tampa[c] : -1.0f);
                }
                java.nio.FloatBuffer saida = GoreCorteLivre.matrizesDoCorte(paleta, centro, org.lwjgl.BufferUtils.createFloatBuffer(N * 16));
                for (int c = 0; c < N; c++) {
                    int osso = (int) (centro.get(c * 4 + 3) + 0.5f);
                    for (int k = 0; k < 16; k++) {
                        casos++;
                        if (Float.floatToIntBits(saida.get(c * 16 + k)) != Float.floatToIntBits(paleta.get(inicio + osso * 16 + k)) && igual) {
                            igual = false;
                            primeira = "inicio=" + inicio + " corte=" + c + " osso=" + osso + " k=" + k;
                        }
                    }
                }
                igual &= saida.position() == 0 && saida.limit() == N * 16 && paleta.position() == inicio;
            }
        }
        conferir("matriz_do_corte_e_a_da_paleta_no_osso_da_tampa", igual, "numeros=" + casos + " " + primeira);
    }

    private static int vetores(String texto) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^uniform (float|int|vec2|vec3|vec4|mat3|mat4) (\\w+)(?:\\[(\\d+)\\])?;").matcher(texto);
        int soma = 0;
        while (m.find()) {
            int n = m.group(3) == null ? 1 : Integer.parseInt(m.group(3));
            soma += n * (m.group(1).equals("mat4") ? 4 : m.group(1).equals("mat3") ? 3 : 1);
        }
        return soma;
    }

    private static final String[][] VARYINGS_DO_HOSPEDEIRO = {{"basicEffect.vert", "3", "20"}, {"basicEffect.frag", "3", "20"},
        {"model.vert", "18", "38"}, {"model_gbuffer.frag", "14", "34"}, {"model_shadow.frag", "6", "9"}, {"model_outline.frag", "6", "9"}};

    private static int varyings(String texto, String qualificador) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^(?:flat )?" + qualificador + " (?:float|int|vec2|vec3|vec4) \\w+;").matcher(texto);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }

    private static void varyingsPorPrograma() {
        int[] doGore = {varyings(GoreCorteLivre.VERTICE_DECLARA, "out"), varyings(GoreCorteLivre.FRAGMENTO_DECLARA, "varying"),
            varyings(GoreCamada3D.ACESSO_VERTICE, "out"), varyings(GoreCamada3D.ACESSO_FRAGMENTO, "in"), varyings(GoreCamada3D.SO_O_CORTE, "in"),
            varyings(GoreCamada3D.SO_O_CORTE, "in")};
        StringBuilder conta = new StringBuilder();
        boolean cabe = true;
        for (int i = 0; i < doGore.length; i++) {
            int total = doGore[i] + Integer.parseInt(VARYINGS_DO_HOSPEDEIRO[i][1]);
            int teto = Integer.parseInt(VARYINGS_DO_HOSPEDEIRO[i][2]);
            cabe &= total <= teto;
            conta.append(VARYINGS_DO_HOSPEDEIRO[i][0]).append('=').append(total).append('/').append(teto).append(' ');
        }
        boolean empacotado = !GoreCorteLivre.VARIAVEIS.contains("float ") && GoreCorteLivre.FRAGMENTO_COMECO.startsWith("\n\tsmbDesempacotar();\n")
                && GoreCorteLivre.VERTICE_CORPO.endsWith("\tsmbEmpacotar();\n") && GoreCorteLivre.ESTATICO_CORPO.endsWith("\tsmbEmpacotar();\n")
                && GoreTextura.VERTICE.contains("\tsmbEmpacotar();\n") && GoreTextura.FRAGMENTO.contains("void main()\n{\n\tsmbDesempacotar();\n")
                && GoreCamada3D.FRAGMENTO.split("smbDesempacotar\\(\\);", -1).length - 1 == 2
                && java.util.Arrays.stream(GoreCamada3D.ANCORAS).anyMatch(a -> a[2].contains("smbGoreVertice(record / RECORD, palette, model, p);\n  smbEmpacotar();\n"));
        conferir("varyings_por_programa_nao_passam_do_0_3_4", cabe && empacotado, "vetores(programa=agora/teto_0.3.4) " + conta + "empacotado=" + empacotado);
    }

    private static final int N = GoreCorteLivre.CORTES_MAX;
    private static final int OSSOS_POR_CORTE = 3;

    private record Vertice(float[] p, int[] osso, float[] peso) {
    }

    private record Antigo(float lado, int melhor) {
    }

    private static void variosPlanos() throws Exception {
        String vm = GoreCorteLivre.VERTICE_MEMBRO;
        String[] ancoras = {"float smbMascara = floor((smbV - 0.5) / 32.0);", "int smbVaga = int(smbV + 0.5) - int(smbMascara) * 32 - 1;",
            "if (mod(smbMascara, 2.0) > 0.5)", "smbMascara = floor(smbMascara / 2.0);",
            "float smbAquiC = dot(smbPesoC > 0.0 ? smbSoma[smbC].xyz / smbPesoC : smbVertice(), smbPlanoC.xyz) - smbPlanoC.w;",
            "if (abs(smbEstado().y - 1.0 - float(smbC)) < 0.5)\n\t\t\tsmbL[smbC] = smbPesoC >= 0.5 ? -smbAquiC : 1.0;",
            "else\n\t\t\tsmbL[smbC] = smbPesoC >= 0.5 ? smbAquiC : 0.0;",
            "smbL[smbC] = smbAtivo > 0.5 && float(smbC) < smbEstado().x ? smbL[smbC] : 0.0;"};
        StringBuilder faltam = new StringBuilder();
        for (String a : ancoras) {
            if (!vm.contains(a)) {
                faltam.append('[').append(a, 0, Math.min(40, a.length())).append("] ");
            }
        }
        for (int c = 0; c < N; c++) {
            if (!vm.contains("smbL[" + c + "]") || !GoreCorteLivre.SUMIR.contains(GoreCorteLivre.lado(c))) {
                faltam.append("[vaga ").append(c).append("] ");
            }
        }
        conferir("vertice_le_a_mascara_e_escreve_uma_distancia_por_vaga", faltam.length() == 0, "faltam=" + faltam);
        String[] fragmentos = {GoreCorteLivre.FRAGMENTO_COMECO, GoreCamada3D.FRAGMENTO, GoreCamada3D.DESCARTE, GoreTextura.FRAGMENTO};
        boolean semLadoNoDescarte = true;
        int sumir = 0;
        for (String f : fragmentos) {
            semLadoNoDescarte &= !f.contains("smbLado > 0.0") && !f.contains("smbLado <= 0.0");
            sumir += f.split("smbSumir\\(\\)", -1).length - 1;
        }
        semLadoPerguntadoAPlaca();
        boolean declarado = GoreCorteLivre.FRAGMENTO_DECLARA.contains(GoreCorteLivre.SUMIR) && GoreCamada3D.FRAGMENTO.contains(GoreCorteLivre.SUMIR)
                && GoreCamada3D.SO_O_CORTE.contains(GoreCorteLivre.SUMIR);
        conferir("fragmento_some_pelo_smbSumir_em_todo_programa", semLadoNoDescarte && sumir >= 6 && declarado, "usos=" + sumir + " declarado=" + declarado);
        int componentes = 0;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(float|vec2|vec3|vec4) smbLados\\d+;").matcher(GoreCorteLivre.LADOS);
        while (m.find()) {
            componentes += m.group(1).equals("float") ? 1 : m.group(1).charAt(3) - '0';
        }
        componentes += GoreCorteLivre.lado(N - 1).equals("smbPacoteB.w") ? 1 : 0;
        conferir("distancias_por_vaga_tem_o_tamanho_da_constante", componentes == N && GoreCorteLivre.VARIAVEIS.endsWith(GoreCorteLivre.LADOS),
                "componentes=" + componentes + " constante=" + N);
        boolean etiquetas = true;
        for (int c = 0; c < N; c++) {
            for (int v = 0; v < GoreCorteLivre.VAGAS; v++) {
                float nova = GoreCorteLivre.etiqueta(1 << c, v);
                float antiga = c * GoreCorteLivre.FAIXA + v + 1;
                etiquetas &= mascaraGlsl(nova) == (1 << c) && (int) ((antiga - 0.5f) / 32.0f) == c && vagaGlsl(nova) == v
                        && GoreCorteLivre.vagaDa(nova) == v && GoreCorteLivre.mascaraDa(nova) == (1 << c);
            }
        }
        float doisNoMesmo = GoreCorteLivre.etiqueta(0b11, 7);
        etiquetas &= mascaraGlsl(doisNoMesmo) == 3 && vagaGlsl(doisNoMesmo) == 7 && GoreCorteLivre.etiqueta((1 << N) - 1, GoreCorteLivre.VAGAS - 1) < 8192.0f;
        conferir("etiqueta_de_um_corte_da_o_mesmo_corte_e_a_mesma_vaga_de_hoje", etiquetas, "faixa=" + GoreCorteLivre.FAIXA + " vagas=" + GoreCorteLivre.VAGAS);
        java.util.Random sorte = new java.util.Random(20261223L);
        long vertices = 0;
        long pontos = 0;
        long diferentes = 0;
        String primeira = "";
        java.util.TreeSet<Integer> desenhos = new java.util.TreeSet<>(DESENHOS);
        desenhos.add(1);
        desenhos.remove(0);
        for (int k : desenhos) {
            for (int pedaco = 0; pedaco < (k == 1 ? 2 : 1); pedaco++) {
                for (int rodada = 0; rodada < 60; rodada++) {
                    float[][] planos = new float[N][];
                    float[][] centros = new float[N][];
                    for (int c = 0; c < N; c++) {
                        float[] n = unitario(sorte);
                        planos[c] = new float[] {n[0], n[1], n[2], (sorte.nextFloat() - 0.5f) * 0.6f};
                        centros[c] = new float[] {sorte.nextFloat(), sorte.nextFloat(), sorte.nextFloat(), 1.0f};
                    }
                    float[] raios = new float[N];
                    java.util.Arrays.fill(raios, 0.3f);
                    float[] estado = {k, pedaco, 0.0f, 0.0f};
                    float[][] bind = new float[GoreCorteLivre.VAGAS][];
                    for (int v = 0; v < bind.length; v++) {
                        bind[v] = afim(sorte);
                    }
                    float[] antigas = new float[GoreCorteLivre.OSSOS];
                    float[] novas = new float[GoreCorteLivre.OSSOS];
                    for (int c = 0; c < k; c++) {
                        for (int j = 0; j < OSSOS_POR_CORTE; j++) {
                            int osso = 1 + c * OSSOS_POR_CORTE + j;
                            int vaga = c * OSSOS_POR_CORTE + j;
                            antigas[osso] = c * GoreCorteLivre.FAIXA + vaga + 1;
                            novas[osso] = GoreCorteLivre.etiqueta(1 << c, vaga);
                        }
                    }
                    for (int tri = 0; tri < 40; tri++) {
                        int membro = sorte.nextInt(k);
                        Vertice[] t = new Vertice[3];
                        for (int i = 0; i < 3; i++) {
                            t[i] = vertice(sorte, membro, sorte.nextInt(8) == 0);
                        }
                        float[] la = new float[3];
                        float[][] ln = new float[3][];
                        for (int i = 0; i < 3; i++) {
                            Antigo a = antigo(t[i], antigas, bind, planos, centros, raios, estado);
                            ln[i] = novo(t[i], novas, bind, planos, estado);
                            la[i] = a.lado();
                            vertices++;
                            int sumiu = melhorDaPonta(ln[i]);
                            if (sumiu >= 0 && sumiu != a.melhor()) {
                                diferentes++;
                                if (primeira.isEmpty()) {
                                    primeira = "melhor k=" + k + " pedaco=" + pedaco + " novo=" + sumiu + " hoje=" + a.melhor();
                                }
                            }
                            for (int c = 0; c < N; c++) {
                                float esperado = c == a.melhor() ? a.lado() : 0.0f;
                                if (Float.floatToIntBits(ln[i][c]) != Float.floatToIntBits(esperado) && !(ln[i][c] == 0.0f && esperado == 0.0f)) {
                                    diferentes++;
                                    if (primeira.isEmpty()) {
                                        primeira = "vertice k=" + k + " pedaco=" + pedaco + " vaga=" + c + " novo=" + ln[i][c] + " hoje=" + esperado;
                                    }
                                }
                            }
                        }
                        for (int a = 0; a <= 10; a++) {
                            for (int b = 0; a + b <= 10; b++) {
                                float[] w = {a / 10.0f, b / 10.0f, (10 - a - b) / 10.0f};
                                boolean hoje = w[0] * la[0] + w[1] * la[1] + w[2] * la[2] > 0.0f;
                                boolean agora = sumir(interpolar(ln, w));
                                pontos++;
                                if (hoje != agora) {
                                    diferentes++;
                                    if (primeira.isEmpty()) {
                                        primeira = "fragmento k=" + k + " pedaco=" + pedaco + " hoje=" + hoje;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        conferir("um_plano_por_osso_da_o_mesmo_lado_por_vertice_e_por_fragmento", diferentes == 0 && vertices > 0 && desenhos.size() >= 2,
                "desenhos_das_ordens=" + desenhos + " vertices=" + vertices + " pontos=" + pontos + " diferentes=" + diferentes + " " + primeira);
        doisPlanosNoMesmoOsso();
        pontaDeBaixo();
        tampaDoTamanhoDoMembro();
        malhasDeMarcaSuperada();
    }

    private static void doisPlanosNoMesmoOsso() {
        float[][] bind = new float[GoreCorteLivre.VAGAS][];
        for (int v = 0; v < bind.length; v++) {
            bind[v] = new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
        }
        float[] etiquetas = new float[GoreCorteLivre.OSSOS];
        etiquetas[1] = GoreCorteLivre.etiqueta(0b11, 0);
        etiquetas[2] = GoreCorteLivre.etiqueta(0b11, 1);
        float[] cotovelo = {1.0f, 0.0f, 0.0f, 0.1f};
        float[] punho = {1.0f, 0.0f, 0.0f, 0.9f};
        float[] menosCotovelo = {-1.0f, 0.0f, 0.0f, -0.1f};
        String[] nomes = {"parte_no_cotovelo_vaga0_corpo_no_punho_vaga1", "corpo_no_punho_vaga0_parte_no_cotovelo_vaga1",
            "corpo_dois_planos_vaga0_vaga1"};
        float[][][] planos = {{cotovelo, punho}, {punho, cotovelo}, {menosCotovelo, punho}};
        float[] parte = {1.0f, 2.0f, 0.0f};
        StringBuilder falhou = new StringBuilder();
        int pontos = 0;
        for (int caso = 0; caso < nomes.length; caso++) {
            float[][] pl = new float[N][];
            for (int c = 0; c < N; c++) {
                pl[c] = c < 2 ? planos[caso][c] : new float[] {0, 0, 0, 0};
            }
            float[] estado = {2.0f, parte[caso], 0.0f, 0.0f};
            for (int i = 0; i <= 140; i++) {
                float x = -0.2f + i * 0.01f;
                for (int jeito = 0; jeito < 2; jeito++) {
                    Vertice v = new Vertice(new float[] {x, 0.03f, -0.02f}, jeito == 0 ? new int[] {1, 0, 0, 0} : new int[] {1, 2, 0, 0},
                            jeito == 0 ? new float[] {1.0f, 0.0f, 0.0f, 0.0f} : new float[] {0.6f, 0.4f, 0.0f, 0.0f});
                    boolean some = sumir(novo(v, etiquetas, bind, pl, estado));
                    boolean esperado = caso == 2 ? x > 0.9f + 1.0e-4f || x < 0.1f - 1.0e-4f : x > 0.9f + 1.0e-4f || x < 0.1f - 1.0e-4f;
                    boolean longe = Math.abs(x - 0.1f) > 2.0e-3f && Math.abs(x - 0.9f) > 2.0e-3f;
                    pontos++;
                    if (longe && some != esperado && falhou.length() < 200) {
                        falhou.append(nomes[caso]).append(" x=").append(x).append(" some=").append(some).append(' ');
                    }
                }
                Vertice fora = new Vertice(new float[] {x, 0.0f, 0.0f}, new int[] {9, 0, 0, 0}, new float[] {1.0f, 0.0f, 0.0f, 0.0f});
                if (sumir(novo(fora, etiquetas, bind, pl, estado)) != (caso != 2) && falhou.length() < 200) {
                    falhou.append(nomes[caso]).append(" fora_do_membro x=").append(x).append(' ');
                }
            }
        }
        conferir("dois_planos_no_mesmo_osso_deixam_so_o_que_esta_entre_eles", falhou.length() == 0, "pontos=" + pontos + " " + falhou);
        float[][] tri = new float[3][];
        float[][] pl = new float[N][];
        for (int c = 0; c < N; c++) {
            pl[c] = c < 2 ? planos[0][c] : new float[] {0, 0, 0, 0};
        }
        float[] estado = {2.0f, 1.0f, 0.0f, 0.0f};
        float[] xs = {0.05f, 0.5f, 0.95f};
        for (int i = 0; i < 3; i++) {
            tri[i] = novo(new Vertice(new float[] {xs[i], 0.0f, 0.0f}, new int[] {1, 0, 0, 0}, new float[] {1.0f, 0.0f, 0.0f, 0.0f}), etiquetas, bind, pl, estado);
        }
        boolean certo = true;
        for (int a = 0; a <= 20; a++) {
            float s = a / 20.0f;
            float[] w = s <= 0.5f ? new float[] {1.0f - 2.0f * s, 2.0f * s, 0.0f} : new float[] {0.0f, 2.0f - 2.0f * s, 2.0f * s - 1.0f};
            float x = w[0] * xs[0] + w[1] * xs[1] + w[2] * xs[2];
            if (Math.abs(x - 0.1f) > 1.0e-3f && Math.abs(x - 0.9f) > 1.0e-3f) {
                certo &= sumir(interpolar(tri, w)) == (x < 0.1f || x > 0.9f);
            }
        }
        conferir("dois_planos_no_mesmo_osso_cortam_o_triangulo_nas_duas_pontas", certo, "x=" + java.util.Arrays.toString(xs));
    }

    private static int melhorDaPonta(float[] lados) {
        int sumiu = -1;
        float maior = 0.0f;
        for (int c = 0; c < N; c++) {
            if (lados[c] > maior) {
                maior = lados[c];
                sumiu = c;
            }
        }
        return sumiu;
    }

    private static void pontaDeBaixo() throws Exception {
        String vm = GoreCorteLivre.VERTICE_MEMBRO;
        int distancias = vm.indexOf("float smbL[");
        int laco = vm.indexOf("int smbMelhor = 0;");
        boolean texto = distancias >= 0 && laco > distancias && vm.contains("\tif (smbL[smbC] > smbMaior)\n")
                && vm.contains("\tsmbMelhor = smbSumiu >= 0 ? smbSumiu : smbMelhor;\n") && vm.contains("\tsmbLado = smbL[smbMelhor];\n")
                && !vm.contains("smbLado = smbPeso >= 0.5")
                && GoreCorteLivre.VERTICE_CORPO.contains("(abs(smbEstado().y - 1.0 - smbCorteN) < 0.5 ? -1.0 : 1.0)")
                && GoreCamada3D.VERTICE.contains("(abs(smbEstado().y - 1.0 - smbCorteN) < 0.5 ? -1.0 : 1.0)")
                && GoreCorteLivre.COMUM_FRAGMENTO.split("abs\\(smbEstado\\(\\)\\.y - 1\\.0 - float\\(melhor\\)\\) < 0\\.5 \\? -1\\.0 : 1\\.0", -1).length - 1 == 2;
        float[][] bind = new float[GoreCorteLivre.VAGAS][];
        for (int v = 0; v < bind.length; v++) {
            bind[v] = new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
        }
        float[] etiquetas = new float[GoreCorteLivre.OSSOS];
        etiquetas[1] = GoreCorteLivre.etiqueta(0b11, 0);
        float[][] pl = new float[N][];
        for (int c = 0; c < N; c++) {
            pl[c] = c == 0 ? new float[] {1.0f, 0.0f, 0.0f, 0.1f} : c == 1 ? new float[] {1.0f, 0.0f, 0.0f, 0.9f} : new float[] {0, 0, 0, 0};
        }
        float[] estado = {2.0f, 1.0f, 0.0f, 0.0f};
        StringBuilder errado = new StringBuilder();
        for (int i = 0; i <= 140; i++) {
            float x = -0.2f + i * 0.01f;
            if (Math.abs(x - 0.1f) < 2.0e-3f || Math.abs(x - 0.9f) < 2.0e-3f) {
                continue;
            }
            float[] l = novo(new Vertice(new float[] {x, 0.0f, 0.0f}, new int[] {1, 0, 0, 0}, new float[] {1.0f, 0.0f, 0.0f, 0.0f}), etiquetas, bind, pl, estado);
            int melhor = melhorDaPonta(l);
            float lado = melhor < 0 ? l[0] : l[melhor];
            boolean certo = x > 0.9f ? melhor == 1 && lado > 0.0f : x < 0.1f ? melhor == 0 && lado > 0.0f : melhor < 0 && lado <= 0.0f;
            if (!certo && errado.length() < 200) {
                errado.append("x=").append(x).append(" melhor=").append(melhor).append(' ');
            }
        }
        conferir("ponta_de_baixo_o_que_passa_do_corte_de_baixo_vai_para_o_plano_dele", texto && errado.length() == 0, "texto=" + texto + " " + errado);
    }

    private static void malhasDeMarcaSuperada() throws Exception {
        GoreCorteLivre.Pedido punho = GorePeca.toco(LIVRE + "antebracoE_corpo_90");
        GoreCorteLivre.Pedido calota = GorePeca.toco(LIVRE + "cabeca_corpo_calota");
        GoreCorteLivre.Pedido cotovelo = GoreCorteLivre.daMarca(LIVRE + "antebracoE_corpo_10");
        GoreCorteLivre.Pedido punhoCorpo = GoreCorteLivre.daMarca(LIVRE + "antebracoE_corpo_90");
        GoreCorteLivre.Pedido cotoveloParte = GoreCorteLivre.daMarca(LIVRE + "antebracoE_parte_10");
        boolean leu = punhoCorpo.equals(punho)
                && GorePeca.toco(LIVRE + "antebracoE_parte_10") == null
                && GorePeca.toco(LIVRE + "cintura_corpo_30_limpa_1a") == null
                && GoreCorteLivre.daMarca(LIVRE + "cabeca_corpo_calota").equals(calota)
                && GoreCorteLivre.daMarca(LIVRE + "cabeca_corpo_diagonalE").equals(GorePeca.toco(LIVRE + "cabeca_corpo_diagonalE"))
                && GorePeca.toco(LIVRE + "cabeca_parte_calota") == null
                && GoreCorte.LIVRE_NO_CADAVER.get("cotovelo_E").equals(GorePeca.toco("SMBGORE_Coto_cotovelo_E_corpo_destruido"))
                && GorePeca.toco("SMBGORE_Coto_cotovelo_E_corpo_pendurado") == null && GorePeca.toco("SMBGORE_Coto_cotovelo_E_parte_limpo") == null
                && GorePeca.toco("Base.Tshirt_DefaultTEXTURE") == null && GorePeca.toco((String) null) == null;
        boolean superada = GoreCorteLivre.marcaSuperada(punho, List.of(cotovelo))
                && GoreCorteLivre.marcaSuperada(GorePeca.toco(LIVRE + "canelaD_corpo_90"), List.of(GoreCorteLivre.daMarca(LIVRE + "coxaD_corpo_50")))
                && GoreCorteLivre.marcaSuperada(GorePeca.toco(LIVRE + "canelaD_corpo_30"), List.of(GoreCorteLivre.daMarca(LIVRE + "canelaD_corpo_10")))
                && GoreCorteLivre.marcaSuperada(calota, List.of(GoreCorteLivre.daMarca(LIVRE + "pescoco_corpo_50")))
                && !GoreCorteLivre.marcaSuperada(calota, List.of(GoreCorteLivre.daMarca(LIVRE + "pescoco_parte_50"),
                        GoreCorteLivre.daMarca(LIVRE + "cabeca_corpo_calota")))
                && !GoreCorteLivre.marcaSuperada(calota, List.of(GoreCorteLivre.daMarca(LIVRE + "cabeca_corpo_mandibula")));
        boolean fica = !GoreCorteLivre.marcaSuperada(punho, List.of(punhoCorpo)) && !GoreCorteLivre.marcaSuperada(punho, List.of(cotoveloParte, punhoCorpo))
                && !GoreCorteLivre.marcaSuperada(punho, List.of(GoreCorteLivre.daMarca(LIVRE + "antebracoD_corpo_10")))
                && !GoreCorteLivre.marcaSuperada(punho, List.of()) && !GoreCorteLivre.marcaSuperada(GorePeca.toco(LIVRE + "antebracoE_corpo_10"), List.of(cotovelo))
                && !GoreCorteLivre.marcaSuperada(null, List.of(cotovelo));
        String livre = "com/simbaproduz/gore/runtime/GoreCorteLivre.class";
        boolean ligado = chama(livre, "desenhar", "tocoEscondido") == 1 && chamaEmAlgum("com/simbaproduz/gore/runtime/GoreCamada3D.class", "tocoEscondido") == 1
                && chama("com/simbaproduz/gore/runtime/GorePeca.class", "tocoEscondido", "tocoSuperado") == 1;
        conferir("malha_da_marca_superada_some_no_corpo_e_fica_no_pedaco", leu && superada && fica && ligado,
                "leu=" + leu + " superada=" + superada + " fica=" + fica + " ligado=" + ligado);
    }

    private static int chamaEmAlgum(String recurso, String alvo) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreCorteCadaverMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return -1;
            }
            bytes = in.readAllBytes();
        }
        int n = 0;
        for (MethodModel m : ClassFile.of().parse(bytes).methods()) {
            if (m.code().isEmpty()) {
                continue;
            }
            for (CodeElement elemento : m.code().get()) {
                if (elemento instanceof InvokeInstruction chamada && chamada.name().equalsString(alvo)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static GoreMalha.Lida tubo(float pesoPerto, boolean aba, boolean longe) {
        int lados = 16;
        float[] alturas = {0.0f, 0.45f, 0.55f, 1.0f};
        List<float[]> v = new ArrayList<>();
        List<float[]> w = new ArrayList<>();
        for (float y : alturas) {
            for (int k = 0; k < lados; k++) {
                double a = 2 * Math.PI * (k + 0.5) / lados;
                v.add(new float[] {(float) (0.03 * Math.cos(a)), y, (float) (0.03 * Math.sin(a))});
                w.add(new float[] {y == 0.45f || y == 0.55f ? pesoPerto : 1.0f, 0});
            }
        }
        List<int[]> f = new ArrayList<>();
        for (int r = 0; r + 1 < alturas.length; r++) {
            for (int k = 0; k < lados; k++) {
                int a = r * lados + k;
                int b = r * lados + (k + 1) % lados;
                f.add(new int[] {a, b, a + lados});
                f.add(new int[] {b, b + lados, a + lados});
            }
        }
        if (aba) {
            v.add(new float[] {0.12f, 0.55f, 0.0f});
            w.add(new float[] {1.0f, 0});
            f.add(new int[] {lados, v.size() - 1, 2 * lados});
        }
        if (longe) {
            v.add(new float[] {-0.15f, 0.52f, 0.0f});
            w.add(new float[] {0.0f, 1});
            f.add(new int[] {3 * lados + lados / 2, 3 * lados + lados / 2 + 1, v.size() - 1});
        }
        float[] pos = new float[v.size() * 3];
        float[] pesos = new float[v.size() * 4];
        float[] ossos = new float[v.size() * 4];
        for (int i = 0; i < v.size(); i++) {
            System.arraycopy(v.get(i), 0, pos, i * 3, 3);
            pesos[i * 4] = w.get(i)[0];
            pesos[i * 4 + 1] = 1.0f - w.get(i)[0];
            ossos[i * 4] = w.get(i)[1];
            ossos[i * 4 + 1] = 1;
        }
        int[] tri = new int[f.size() * 3];
        for (int i = 0; i < f.size(); i++) {
            System.arraycopy(f.get(i), 0, tri, i * 3, 3);
        }
        return new GoreMalha.Lida(pos, pesos, ossos, tri);
    }

    private static String medirTampa(GoreMalha.Lida malha, float teto) {
        java.nio.FloatBuffer membro = org.lwjgl.BufferUtils.createFloatBuffer(4);
        membro.put(0, 1.0f);
        float[] r = GoreMalha.perfil(malha, membro, 0.0f, 1.0f, 0.0f, 0.5f, 0.0f, 0.5f, 0.0f);
        if (r == null) {
            return "sem_contorno";
        }
        float maior = 0.0f;
        float menor = Float.MAX_VALUE;
        for (float x : r) {
            maior = Math.max(maior, x);
            menor = Math.min(menor, x);
        }
        return maior <= teto && menor >= 0.025f ? "ok" : String.format(java.util.Locale.ROOT, "maior=%.3f menor=%.3f", maior, menor);
    }

    private static void tampaDoTamanhoDoMembro() {
        String tuboLimpo = medirTampa(tubo(1.0f, false, false), 0.035f);
        String comAba = medirTampa(tubo(1.0f, true, false), 0.035f);
        String pertoDaJunta = medirTampa(tubo(0.4f, false, true), 0.035f);
        String rolha = GoreCorteLivre.COMUM_FRAGMENTO;
        boolean soOProprioPlano = rolha.contains("bool noPlano = abs(dot(smbPos, smbCorte(atual).xyz) - smbCorte(atual).w) <= 1.0e-4;")
                && rolha.contains("if (float(c) < smbEstado().x && smbCentro(c).w > -0.5 && (!noPlano || c == atual))");
        String f = GoreCorteLivre.FRAGMENTO_COMECO;
        boolean frentePeloDesenho = GoreCorteLivre.VERTICE_CORPO.contains("determinant(mat3(ModelViewProjection)) > 0.0 ? 1.0 : -1.0")
                && !GoreCorteLivre.VERTICE_CORPO.contains("ModelViewProjection * boneEffect")
                && !f.contains("SmbFrente") && f.split("\\(smbVista\\.w < 0\\.0\\)", -1).length - 1 == 4
                && GoreCorteLivre.ESTATICO_CORPO.contains("smbVista = vec4(0.0, 0.0, 1.0, -1.0);") && GoreCamada3D.VERTICE.contains("smbVista = vec4(0.0, 0.0, 1.0, -1.0);")
                && GoreTextura.VERTICE.contains("smbVista = vec4(0.0, 0.0, 1.0, -1.0);");
        conferir("lado_de_fora_pelo_desenho_e_nao_pelo_estado_do_gl", frentePeloDesenho, "");
        String classeF = GoreCorteLivre.FRAGMENTO_DECLARA + GoreCorteLivre.FRAGMENTO_COMECO + GoreCorteLivre.FRAGMENTO_FIM;
        boolean desligadaDeInicio = !GoreCorteLivre.corDaClasseLigada();
        boolean ligou = "cor_da_classe=true".equals(GoreCorteLivre.corDaClasse(true)) && GoreCorteLivre.corDaClasseLigada();
        boolean desligou = "cor_da_classe=false".equals(GoreCorteLivre.corDaClasse(false)) && !GoreCorteLivre.corDaClasseLigada();
        boolean chamadas = GoreCorteLivre.FRAGMENTO_COMECO.contains("smbClasse(2.0);\n\t\treturn;") && GoreCorteLivre.FRAGMENTO_COMECO.contains("smbClasse(1.0);\n\t\t\treturn;")
                && GoreCorteLivre.FRAGMENTO_FIM.endsWith("\tsmbClasse(0.0);\n") && classeF.split("smbClasse\\(", -1).length - 1 == 4
                && GoreCorteLivre.COR_DA_CLASSE.contains("abs(SmbFrente) < 2.0 || smbAtivo < 0.5") && GoreCorteLivre.CHAVE_DA_CLASSE > 2.0f
                && !GoreCorteLivre.FRAGMENTO_COMECO.contains("SmbFrente");
        conferir("cor_da_classe_so_de_teste_desligada_de_inicio", desligadaDeInicio && ligou && desligou && chamadas,
                "inicio=" + desligadaDeInicio + " ligou=" + ligou + " desligou=" + desligou + " chamadas=" + chamadas);
        conferir("tampa_do_tamanho_do_membro", "ok".equals(tuboLimpo) && "ok".equals(comAba) && "ok".equals(pertoDaJunta) && soOProprioPlano,
                "tubo=" + tuboLimpo + " aba=" + comAba + " junta=" + pertoDaJunta + " rolha_no_proprio_plano=" + soOProprioPlano);
    }

    private static void semLadoPerguntadoAPlaca() throws Exception {
        java.util.TreeSet<String> ruins = new java.util.TreeSet<>();
        int textos = 0;
        for (Class<?> dono : new Class<?>[] {GoreCorteLivre.class, GoreCamada3D.class, GoreTextura.class, GorePreFratura.class}) {
            for (Field campo : dono.getDeclaredFields()) {
                int m = campo.getModifiers();
                if (campo.getType() != String.class || !java.lang.reflect.Modifier.isStatic(m) || !java.lang.reflect.Modifier.isFinal(m)) {
                    continue;
                }
                campo.setAccessible(true);
                String texto = (String) campo.get(null);
                textos++;
                if (texto != null && texto.contains("gl_FrontFacing")) {
                    ruins.add(dono.getSimpleName() + "." + campo.getName());
                }
            }
        }
        String jogo = "#version 110\nvarying vec3 vertNormal;\nvoid main()\n{\n\tgl_FragColor = vec4(1.0);\n}\n";
        String montado = GoreCorteLivre.injetar(jogo, GoreCorteLivre.FRAGMENTO_DECLARA, GoreCorteLivre.FRAGMENTO_COMECO, GoreCorteLivre.FRAGMENTO_FIM);
        boolean inteiro = montado.contains("smbTampaDaMalha") && montado.contains("smbSumir()") && !montado.contains("gl_FrontFacing");
        int pelaFace = montado.split("\\(SmbFace >= 0\\.0\\)", -1).length - 1;
        boolean umaSo = montado.split("uniform float SmbFace;", -1).length == 2;
        conferir("nenhum_shader_pergunta_a_placa_o_lado_da_face", ruins.isEmpty() && textos > 20 && inteiro && pelaFace == 5 && umaSo,
                "textos=" + textos + " montado=" + inteiro + " pela_face=" + pelaFace + " ruins=" + ruins);
    }

    private static Vertice vertice(java.util.Random sorte, int membro, boolean semPeso) {
        float[] p = {sorte.nextFloat() - 0.5f, sorte.nextFloat() - 0.5f, sorte.nextFloat() - 0.5f};
        int[] osso = new int[4];
        float[] peso = new float[4];
        if (semPeso) {
            return new Vertice(p, new int[] {0, 0, 0, 0}, new float[] {1.0f, 0.0f, 0.0f, 0.0f});
        }
        float soma = 0.0f;
        for (int i = 0; i < 4; i++) {
            osso[i] = sorte.nextInt(3) == 0 ? 0 : 1 + membro * OSSOS_POR_CORTE + sorte.nextInt(OSSOS_POR_CORTE);
            peso[i] = sorte.nextInt(4) == 0 ? 0.0f : sorte.nextFloat();
            soma += peso[i];
        }
        if (soma <= 0.0f) {
            peso[0] = 1.0f;
            soma = 1.0f;
        }
        for (int i = 0; i < 4; i++) {
            peso[i] /= soma;
        }
        return new Vertice(p, osso, peso);
    }

    private static float[] unitario(java.util.Random sorte) {
        float x = sorte.nextFloat() - 0.5f;
        float y = sorte.nextFloat() - 0.5f;
        float z = sorte.nextFloat() - 0.5f;
        float l = (float) Math.sqrt(x * x + y * y + z * z) + 1.0e-6f;
        return new float[] {x / l, y / l, z / l};
    }

    private static float[] afim(java.util.Random sorte) {
        float[] m = new float[12];
        for (int i = 0; i < 12; i++) {
            m[i] = (i % 5 == 0 ? 1.0f : 0.0f) + (sorte.nextFloat() - 0.5f) * 0.3f;
        }
        return m;
    }

    private static float[] aplicar(float[] m, float[] p, float w) {
        return new float[] {(m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + m[3]) * w, (m[4] * p[0] + m[5] * p[1] + m[6] * p[2] + m[7]) * w,
            (m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]) * w};
    }

    private static float dot(float[] p, float[] plano) {
        return p[0] * plano[0] + p[1] * plano[1] + p[2] * plano[2] - plano[3];
    }

    private static Antigo antigo(Vertice v, float[] etiquetas, float[][] bind, float[][] planos, float[][] centros, float[] raios, float[] estado) {
        float[][] soma = new float[N][3];
        float[] pesos = new float[N];
        for (int i = 0; i < 4; i++) {
            float e = etiquetas[v.osso()[i]];
            if (v.peso()[i] > 0.0f && e > 0.5f) {
                int c = (int) ((e - 0.5f) / 32.0f);
                int vaga = (int) (e + 0.5f) - c * 32 - 1;
                float[] q = aplicar(bind[vaga], v.p(), v.peso()[i]);
                for (int j = 0; j < 3; j++) {
                    soma[c][j] += q[j];
                }
                pesos[c] += v.peso()[i];
            }
        }
        int melhor = 0;
        float perto = 1.0e9f;
        for (int c = 0; c < N; c++) {
            if (c < estado[0]) {
                float d = pesos[c] > 0.0f ? -pesos[c]
                        : (float) Math.sqrt(Math.pow(v.p()[0] - centros[c][0], 2) + Math.pow(v.p()[1] - centros[c][1], 2) + Math.pow(v.p()[2] - centros[c][2], 2))
                                / Math.max(raios[c], 1.0e-4f);
                if (d < perto) {
                    perto = d;
                    melhor = c;
                }
            }
        }
        float peso = pesos[melhor];
        float[] pos = peso > 0.0f ? new float[] {soma[melhor][0] / peso, soma[melhor][1] / peso, soma[melhor][2] / peso} : v.p();
        float aqui = dot(pos, planos[melhor]);
        float lado = estado[1] > 0.5f ? (peso >= 0.5f ? -aqui : 1.0f) : (peso >= 0.5f ? aqui : 0.0f);
        return new Antigo(estado[0] > 0.5f ? lado : 0.0f, melhor);
    }

    private static float[] novo(Vertice v, float[] etiquetas, float[][] bind, float[][] planos, float[] estado) {
        float[][] soma = new float[N][3];
        float[] pesos = new float[N];
        for (int i = 0; i < 4; i++) {
            float e = etiquetas[v.osso()[i]];
            if (v.peso()[i] > 0.0f && e > 0.5f) {
                float mascara = (float) Math.floor((e - 0.5f) / 32.0f);
                int vaga = (int) (e + 0.5f) - (int) mascara * 32 - 1;
                for (int c = 0; c < N; c++) {
                    if (mascara % 2.0f > 0.5f) {
                        float[] q = aplicar(bind[vaga], v.p(), v.peso()[i]);
                        for (int j = 0; j < 3; j++) {
                            soma[c][j] += q[j];
                        }
                        pesos[c] += v.peso()[i];
                    }
                    mascara = (float) Math.floor(mascara / 2.0f);
                }
            }
        }
        float[] l = new float[N];
        for (int c = 0; c < N; c++) {
            float pc = pesos[c];
            float aqui = dot(pc > 0.0f ? new float[] {soma[c][0] / pc, soma[c][1] / pc, soma[c][2] / pc} : v.p(), planos[c]);
            l[c] = Math.abs(estado[1] - 1.0f - c) < 0.5f ? (pc >= 0.5f ? -aqui : 1.0f) : (pc >= 0.5f ? aqui : 0.0f);
            l[c] = estado[0] > 0.5f && c < estado[0] ? l[c] : 0.0f;
        }
        return l;
    }

    private static float[] interpolar(float[][] l, float[] w) {
        float[] s = new float[N];
        for (int c = 0; c < N; c++) {
            s[c] = w[0] * l[0][c] + w[1] * l[1][c] + w[2] * l[2][c];
        }
        return s;
    }

    private static int mascaraGlsl(float e) {
        return (int) Math.floor((e - 0.5f) / 32.0f);
    }

    private static int vagaGlsl(float e) {
        return (int) (e + 0.5f) - mascaraGlsl(e) * 32 - 1;
    }

    private static boolean sumir(float[] lados) {
        String s = GoreCorteLivre.SUMIR;
        int a = s.indexOf("return ") + 7;
        int b = s.indexOf(" > 0.0;", a);
        if (a < 7 || b < 0) {
            throw new IllegalStateException("smbSumir sem a forma return ... > 0.0");
        }
        int[] at = {a};
        float v = avaliar(s.substring(0, b), at, lados);
        if (at[0] != b) {
            throw new IllegalStateException("smbSumir com sobra: " + s.substring(at[0], b));
        }
        return v > 0.0f;
    }

    private static float avaliar(String s, int[] at, float[] lados) {
        for (String f : new String[] {"max(", "min("}) {
            if (s.startsWith(f, at[0])) {
                at[0] += 4;
                float x = avaliar(s, at, lados);
                if (!s.startsWith(", ", at[0])) {
                    throw new IllegalStateException("esperava virgula em " + at[0]);
                }
                at[0] += 2;
                float y = avaliar(s, at, lados);
                if (s.charAt(at[0]) != ')') {
                    throw new IllegalStateException("esperava ) em " + at[0]);
                }
                at[0]++;
                return f.equals("max(") ? Math.max(x, y) : Math.min(x, y);
            }
        }
        for (int c = N - 1; c >= 0; c--) {
            String nome = GoreCorteLivre.lado(c);
            if (s.startsWith(nome, at[0]) && (at[0] + nome.length() >= s.length() || !Character.isLetterOrDigit(s.charAt(at[0] + nome.length()))
                    && s.charAt(at[0] + nome.length()) != '.')) {
                at[0] += nome.length();
                return lados[c];
            }
        }
        throw new IllegalStateException("termo desconhecido em " + s.substring(at[0]));
    }

    private static void adicionar(HumanVisual visual, String nome) {
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(nome);
        visual.getBodyVisuals().add(v);
    }

    private static List<String> nomes(HumanVisual visual) {
        List<String> saida = new ArrayList<>();
        for (ItemVisual v : visual.getBodyVisuals()) {
            saida.add(v.getClothingItemName());
        }
        return saida;
    }

    private static List<String> marcasDoGore(HumanVisual visual) {
        List<String> saida = new ArrayList<>();
        for (String nome : nomes(visual)) {
            if (nome != null && nome.startsWith("SMBGORE_")) {
                saida.add(nome);
            }
        }
        return saida;
    }

    private static List<String> tipos(List<ItemVisual> visuais) {
        List<String> saida = new ArrayList<>();
        for (ItemVisual v : visuais) {
            saida.add(v.getItemType());
        }
        return saida;
    }

    private static boolean ordem(String recurso, String metodo, String... alvos) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreCorteCadaverMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return false;
            }
            bytes = in.readAllBytes();
        }
        ClassModel classe = ClassFile.of().parse(bytes);
        for (MethodModel m : classe.methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            int proximo = 0;
            for (CodeElement elemento : m.code().get()) {
                if (proximo < alvos.length && elemento instanceof InvokeInstruction chamada && chamada.name().equalsString(alvos[proximo])) {
                    proximo++;
                } else if (elemento instanceof InvokeInstruction chamada && proximo < alvos.length) {
                    for (int k = proximo + 1; k < alvos.length; k++) {
                        if (chamada.name().equalsString(alvos[k])) {
                            return false;
                        }
                    }
                }
            }
            return proximo == alvos.length;
        }
        return false;
    }

    private static void ligacoes() throws Exception {
        String cadaver = "com/simbaproduz/gore/runtime/GoreCorteCadaver.class";
        String corte = "com/simbaproduz/gore/runtime/GoreCorte.class";
        conferir("alvo_no_chao_usa_o_filtro_novo", chama(cadaver, "alvoNoChao", "alvoAceito") == 1 && chama(cadaver, "alvoNoChao", "ehParte") == 0, "");
        conferir("servidor_usa_o_filtro_novo", chama(cadaver, "noServidor", "alvoAceito") == 1 && chama(cadaver, "noServidor", "ehParte") == 0, "");
        conferir("cortar_enxerga_cortes_em_vida", chama(cadaver, "cortar", "decidirCorte") == 1 && chama(cadaver, "decidirCorte", "cortesFeitosNoCadaver") == 1
                && chama(cadaver, "decidirCorte", "cortesDoCadaver") == 0, "");
        conferir("cliente_poe_a_marca_livre", chama(cadaver, "noCliente", "corteDoCadaverNoCliente") == 1
                && chama(cadaver, "noCliente", "aplicarNoCadaverCliente") == 0, "");
        conferir("cortar_cadaver_usa_marca_livre", chama(corte, "cortarCadaver", "marcaNoCadaver") == 2 && chama(corte, "cortarCadaver", "colocar") == 1
                && chama(corte, "cortarCadaver", "nomeDoCoto") == 0, "");
        conferir("pedaco_poe_marca_pelo_caminho_livre", chama(corte, "soltarDoCadaver", "colocar") == 1
                && chama(corte, "soltarDoCadaver", "addBodyVisualFromClothingItemName") == 0, "");
        conferir("pedaco_em_vida_tira_as_marcas_de_fora_antes_da_propria", chama(corte, "soltarParteLivre", "tirarMarcasDoCadaver") == 1
                && chama(corte, "soltarParteCabeca", "tirarMarcasDoCadaver") == 1 && chama(corte, "duble", "tirarMarcasDoCadaver") == 0
                && ordem(corte, "soltarParteLivre", "duble", "tirarMarcasDoCadaver", "addBodyVisualFromClothingItemName"),
                "livre=" + chama(corte, "soltarParteLivre", "tirarMarcasDoCadaver") + " cabeca=" + chama(corte, "soltarParteCabeca", "tirarMarcasDoCadaver")
                + " ordem_livre=" + ordem(corte, "soltarParteLivre", "duble", "tirarMarcasDoCadaver", "addBodyVisualFromClothingItemName"));
        conferir("pedaco_tira_as_marcas_do_cadaver_antes_da_propria", chama(corte, "soltarDoCadaver", "tirarMarcasDoCadaver") == 1
                && ordem(corte, "soltarDoCadaver", "load", "tirarMarcasDoCadaver", "colocar"), "");
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreCorteCadaverMesa.class.getClassLoader().getResourceAsStream(recurso)) {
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

    private static IsoDeadBody corpo(boolean zumbi, String animal, String... marcas) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", zumbi);
        campo(c, "animalType", animal);
        HumanVisual visual = new HumanVisual(c);
        campo(c, "baseVisual", visual);
        for (String marca : marcas) {
            ItemVisual v = new ItemVisual();
            v.setClothingItemName(marca);
            visual.getBodyVisuals().add(v);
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
        ((java.util.Map<String, Object>) ler(itens, "fullTypeToScriptMap")).put(tipo, script);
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
