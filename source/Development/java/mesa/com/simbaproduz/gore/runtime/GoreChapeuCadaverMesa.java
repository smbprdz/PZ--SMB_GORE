package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.inventory.ItemContainer;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.scripting.objects.ItemBodyLocation;

public final class GoreChapeuCadaverMesa {
    private static final String BONE = "Hat_BaseballCap";
    private static final String CAPACETE = "Hat_BicycleHelmet";
    private static final String OCULOS = "Glasses_Normal";
    private static final String CAMISETA = "Tshirt_Sport";
    private static int falhas;
    private static int proximoId = 900000;
    private static BodyLocationGroup grupo;

    private GoreChapeuCadaverMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        iniciarSorte();
        grupo = new BodyLocationGroup("SMBMesaChapeu");
        grupo.getOrCreateLocation(ItemBodyLocation.HAT);
        grupo.getOrCreateLocation(ItemBodyLocation.EYES);
        grupo.getOrCreateLocation(ItemBodyLocation.TSHIRT);
        Method paraOChao = metodo("paraOChao", IsoZombie.class, InventoryItem.class, ItemVisual.class, String.class);
        System.out.println("MESA|registro_do_chapeu_no_chao|" + (paraOChao != null ? "existe" : "ausente") + "|build=" + rotulo);

        casoMorteComBone(paraOChao, "a_corte_da_cabeca_mata_com_bone", BONE, false, false);
        casoBoneCaiuAntes(paraOChao);
        casoReanimadoComVestidos(paraOChao);
        casoCapacetePreso();
        casoOculos();
        casoMorteComBone(paraOChao, "f_cabeca_estourada_com_bone_e_oculos", BONE, true, false);
        casoMorteComBone(paraOChao, "f_cabeca_aberta_por_plano_com_bone", BONE, false, false);
        casoMorteComBone(paraOChao, "mp_servidor_que_recolocou_o_bone", BONE, false, true);
        casoServidorJaTirou(paraOChao);
        casoClienteMp(paraOChao);
        casoReaproveitado(paraOChao, false);
        casoReaproveitado(paraOChao, true);
        casoVooPerdido(paraOChao);
        casoVestidosVooPerdido(paraOChao);
        casoTiradoNaHora(paraOChao);
        casoResetNaoEsvaziaATroca();
        casoChaveDesligadaAntesDoCadaver(paraOChao);

        System.out.println(falhas == 0 ? "MESA_CHAPEU_CADAVER_PASS build=" + rotulo : "MESA_CHAPEU_CADAVER_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void casoMorteComBone(Method paraOChao, String nome, String chapeu, boolean comOculos, boolean servidor) throws Exception {
        boolean antes = GameServer.server;
        GameServer.server = servidor;
        try {
            IsoZombie z = zumbi();
            InventoryItem doChao = noChao(item(chapeu));
            InventoryItem vestido = item(chapeu);
            vestir(z, ItemBodyLocation.HAT, vestido);
            vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
            InventoryItem oculos = null;
            if (comOculos) {
                oculos = item(OCULOS);
                vestir(z, ItemBodyLocation.EYES, oculos);
                GoreSemSaque.paraOTronco(z, null, visual(OCULOS), ItemBodyLocation.EYES.toString());
            }
            registrar(paraOChao, z, doChao, visual(chapeu), ItemBodyLocation.HAT.toString());
            GoreQueda.antesDoCadaver(z);
            conferir(nome + "_um_bone_so", contar(chapeu, List.of(doChao), z) == 1, descrever(chapeu, List.of(doChao), z));
            conferir(nome + "_cadaver_nao_veste_nem_desenha_bone", !vestido(z, chapeu), "vestidos=" + vestidos(z));
            conferir(nome + "_bone_fora_do_saque", !noSaque(z, chapeu), "saque=" + saque(z));
            conferir(nome + "_camiseta_continua_vestida", vestido(z, CAMISETA), "vestidos=" + vestidos(z));
            if (comOculos) {
                conferir(nome + "_oculos_um_so_no_saque", contar(OCULOS, List.of(), z) == 1 && noSaque(z, OCULOS) && !vestido(z, OCULOS),
                        descrever(OCULOS, List.of(), z));
            }
        } finally {
            GameServer.server = antes;
        }
    }

    private static void casoBoneCaiuAntes(Method paraOChao) throws Exception {
        IsoZombie z = zumbi();
        InventoryItem doChao = noChao(item(BONE));
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        registrar(paraOChao, z, doChao, visual(BONE), ItemBodyLocation.HAT.toString());
        GoreQueda.antesDoCadaver(z);
        conferir("b_bone_ja_tinha_caido_um_so", contar(BONE, List.of(doChao), z) == 1, descrever(BONE, List.of(doChao), z));
        conferir("b_nada_mais_sai_do_cadaver", vestido(z, CAMISETA) && saque(z).size() == 1, "vestidos=" + vestidos(z) + " saque=" + saque(z));
    }

    private static void casoReanimadoComVestidos(Method paraOChao) throws Exception {
        IsoZombie z = zumbi();
        InventoryItem bone = item(BONE);
        vestir(z, ItemBodyLocation.HAT, bone);
        z.getInventory().Remove(bone);
        noChao(bone);
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        registrar(paraOChao, z, bone, visual(BONE), ItemBodyLocation.HAT.toString());
        GoreSemSaque.paraOTronco(z, null, visual(BONE), ItemBodyLocation.HAT.toString());
        long pulados = numero(GoreSemSaque.contagem(), "tronco_pulados_pelo_chao");
        GoreQueda.antesDoCadaver(z);
        long depois = numero(GoreSemSaque.contagem(), "tronco_pulados_pelo_chao");
        conferir("c_reanimado_o_mesmo_bone_so_no_chao", contar(BONE, List.of(bone), z) == 1 && !vestido(z, BONE), descrever(BONE, List.of(bone), z));
        conferir("c_reanimado_a_lista_do_tronco_nao_recria_o_bone", pulados >= 0 && depois == pulados + 1,
                "tronco_pulados_pelo_chao " + pulados + " -> " + depois + " (a mesa nao cria item pelo script; o pulo e o sinal)");
    }

    private static void casoCapacetePreso() throws Exception {
        int chance = chanceDoScript(CAPACETE);
        boolean preso = GoreChapeu.preso(chance);
        boolean fica = GoreChapeu.fica(preso, true);
        conferir("d_capacete_de_bicicleta_fica_pela_regra_real", chance == 0 && preso && fica, "ChanceToFall=" + chance + " preso=" + preso + " fica=" + fica);
        IsoZombie z = zumbi();
        vestir(z, ItemBodyLocation.HAT, item(CAPACETE));
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        GoreSemSaque.paraOTronco(z, null, visual(CAPACETE), ItemBodyLocation.HAT.toString());
        GoreQueda.antesDoCadaver(z);
        conferir("d_capacete_preso_continua_um_so_no_saque_do_tronco", contar(CAPACETE, List.of(), z) == 1 && noSaque(z, CAPACETE) && !vestido(z, CAPACETE),
                descrever(CAPACETE, List.of(), z));
    }

    private static void casoOculos() throws Exception {
        IsoZombie z = zumbi();
        vestir(z, ItemBodyLocation.EYES, item(OCULOS));
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        GoreSemSaque.paraOTronco(z, null, visual(OCULOS), ItemBodyLocation.EYES.toString());
        GoreQueda.antesDoCadaver(z);
        conferir("e_oculos_um_so_no_saque_e_nao_vestido", contar(OCULOS, List.of(), z) == 1 && noSaque(z, OCULOS) && !vestido(z, OCULOS),
                descrever(OCULOS, List.of(), z));
    }

    private static void casoServidorJaTirou(Method paraOChao) throws Exception {
        boolean antes = GameServer.server;
        GameServer.server = true;
        try {
            IsoZombie z = zumbi();
            InventoryItem doChao = noChao(item(BONE));
            InventoryItem camiseta = item(CAMISETA);
            vestir(z, ItemBodyLocation.TSHIRT, camiseta);
            registrar(paraOChao, z, doChao, visual(BONE), ItemBodyLocation.HAT.toString());
            GoreQueda.antesDoCadaver(z);
            conferir("mp_servidor_ja_tirou_nao_tira_de_novo", contar(BONE, List.of(doChao), z) == 1 && vestido(z, CAMISETA) && saque(z).size() == 1,
                    descrever(BONE, List.of(doChao), z) + " vestidos=" + vestidos(z));
        } finally {
            GameServer.server = antes;
        }
    }

    private static void casoClienteMp(Method paraOChao) throws Exception {
        boolean antes = GameClient.client;
        GameClient.client = true;
        try {
            IsoZombie z = zumbi();
            InventoryItem vestido = item(BONE);
            vestir(z, ItemBodyLocation.HAT, vestido);
            registrar(paraOChao, z, item(BONE), visual(BONE), ItemBodyLocation.HAT.toString());
            GoreQueda.antesDoCadaver(z);
            conferir("mp_cliente_nao_mexe_no_que_o_servidor_manda", vestido(z, BONE) && noSaque(z, BONE), "vestidos=" + vestidos(z) + " saque=" + saque(z));
        } finally {
            GameClient.client = antes;
        }
    }

    private static void casoReaproveitado(Method paraOChao, boolean chave) throws Exception {
        boolean antes = GoreChave.ligado();
        GoreChave.ligar(chave);
        try {
            IsoZombie z = zumbi();
            registrar(paraOChao, z, noChao(item(BONE)), visual(BONE), ItemBodyLocation.HAT.toString());
            GoreIdentidade.reciclado(z);
            InventoryItem doNovo = item(BONE);
            vestir(z, ItemBodyLocation.HAT, doNovo);
            vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
            GoreQueda.antesDoCadaver(z);
            String nome = "reaproveitado_chave_" + (chave ? "ligada" : "desligada") + "_bone_proprio_continua";
            conferir(nome, vestido(z, BONE) && noSaque(z, BONE) && contar(BONE, List.of(), z) == 1,
                    descrever(BONE, List.of(), z) + " " + GoreIdentidade.contagem());
            IsoZombie o = zumbi();
            GoreSemSaque.paraOTronco(o, null, visual(OCULOS), ItemBodyLocation.EYES.toString());
            GoreIdentidade.reciclado(o);
            vestir(o, ItemBodyLocation.EYES, item(OCULOS));
            GoreQueda.antesDoCadaver(o);
            conferir("reaproveitado_chave_" + (chave ? "ligada" : "desligada") + "_oculos_proprios_continuam_vestidos",
                    vestido(o, OCULOS) && contar(OCULOS, List.of(), o) == 1, descrever(OCULOS, List.of(), o));
        } finally {
            GoreChave.ligar(antes);
        }
    }

    private static int chanceDoScript(String tipo) throws Exception {
        java.nio.file.Path jogo = java.nio.file.Path.of(zombie.core.Core.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        String texto = java.nio.file.Files.readString(jogo.resolve("media/scripts/generated/items/clothing.txt"));
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("item " + tipo + "\\s*\\{(.*?)\\}", java.util.regex.Pattern.DOTALL).matcher(texto);
        if (!m.find()) {
            return -1;
        }
        java.util.regex.Matcher c = java.util.regex.Pattern.compile("ChanceToFall\\s*=\\s*(\\d+)").matcher(m.group(1));
        return c.find() ? Integer.parseInt(c.group(1)) : -1;
    }

    private static void casoTiradoNaHora(Method paraOChao) throws Exception {
        IsoZombie z = zumbi();
        InventoryItem doChao = noChao(item(BONE));
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        registrar(paraOChao, z, doChao, visual(BONE), ItemBodyLocation.HAT.toString());
        long antes = numero(GoreSemSaque.contagem(), "tronco_caidos_tirados");
        GoreQueda.antesDoCadaver(z);
        long depois = numero(GoreSemSaque.contagem(), "tronco_caidos_tirados");
        conferir("b_e_a_juntos_um_bone_so_e_nada_tirado_duas_vezes", contar(BONE, List.of(doChao), z) == 1 && vestido(z, CAMISETA) && depois == antes,
                descrever(BONE, List.of(doChao), z) + " tronco_caidos_tirados " + antes + " -> " + depois);
    }

    private static void casoResetNaoEsvaziaATroca() throws Exception {
        IsoZombie z = zumbi();
        String marca = "SMBGORE_Livre_mesa_reset";
        boolean[] aplicada = {false};
        GoreVisual.mudar(z, GoreVisual.EVENTO_CORTE, marca, null, () -> aplicada[0] = true);
        boolean antes = GoreVisual.marcasPendentes(z).contains(marca);
        String erro = "-";
        try {
            com.simbaproduz.gore.GoreEncaixe.reset(z);
        } catch (Throwable e) {
            erro = e.getClass().getSimpleName();
        }
        boolean depois = GoreVisual.marcasPendentes(z).contains(marca);
        conferir("reset_do_chapeu_nao_esvazia_a_troca_segurada", antes && depois && !aplicada[0],
                "pendente_antes=" + antes + " pendente_depois=" + depois + " aplicada=" + aplicada[0] + " erro_no_gancho=" + erro);
    }

    private static void casoVestidosVooPerdido(Method paraOChao) throws Exception {
        IsoZombie z = zumbi();
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        registrar(paraOChao, z, item(BONE), visual(BONE), ItemBodyLocation.HAT.toString());
        GoreSemSaque.paraOTronco(z, null, visual(BONE), ItemBodyLocation.HAT.toString());
        long antes = numero(GoreSemSaque.contagem(), "tronco_pulados_pelo_chao");
        GoreQueda.antesDoCadaver(z);
        long depois = numero(GoreSemSaque.contagem(), "tronco_pulados_pelo_chao");
        conferir("vestidos_voo_perdido_a_lista_do_tronco_nao_e_pulada", antes >= 0 && depois == antes,
                "tronco_pulados_pelo_chao " + antes + " -> " + depois + " (o bone que nao existe nao marca o lugar; o tronco recria pelo visual no jogo)");
    }

    private static void casoVooPerdido(Method paraOChao) throws Exception {
        IsoZombie z = zumbi();
        InventoryItem perdido = item(BONE);
        vestir(z, ItemBodyLocation.HAT, item(BONE));
        vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
        registrar(paraOChao, z, perdido, visual(BONE), ItemBodyLocation.HAT.toString());
        GoreQueda.antesDoCadaver(z);
        conferir("voo_perdido_o_bone_do_corpo_fica_e_nunca_zero", contar(BONE, List.of(), z) == 1 && vestido(z, BONE),
                descrever(BONE, List.of(), z) + " (o item do voo nunca chegou ao mundo)");
    }

    private static void casoChaveDesligadaAntesDoCadaver(Method paraOChao) throws Exception {
        boolean antes = GoreChave.ligado();
        try {
            GoreChave.ligar(true);
            IsoZombie z = zumbi();
            InventoryItem doChao = noChao(item(BONE));
            vestir(z, ItemBodyLocation.HAT, item(BONE));
            vestir(z, ItemBodyLocation.TSHIRT, item(CAMISETA));
            registrar(paraOChao, z, doChao, visual(BONE), ItemBodyLocation.HAT.toString());
            GoreChave.ligar(false);
            GoreQueda.antesDoCadaver(z);
            conferir("chave_desligada_entre_cair_e_becomeCorpse_sobra_o_do_chao", contar(BONE, List.of(doChao), z) == 1 && !vestido(z, BONE),
                    descrever(BONE, List.of(doChao), z));
        } finally {
            GoreChave.ligar(antes);
        }
    }

    private static InventoryItem noChao(InventoryItem item) throws Exception {
        item.setWorldItem((zombie.iso.objects.IsoWorldInventoryObject) semConstrutor(zombie.iso.objects.IsoWorldInventoryObject.class));
        return item;
    }

    private static long numero(String contagem, String chave) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(^| )" + chave + "=(-?\\d+)").matcher(contagem);
        return m.find() ? Long.parseLong(m.group(2)) : -1L;
    }

    private static Method metodo(String nome, Class<?>... tipos) {
        try {
            Method m = GoreSemSaque.class.getDeclaredMethod(nome, tipos);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException erro) {
            return null;
        }
    }

    private static void registrar(Method paraOChao, IsoZombie z, InventoryItem item, ItemVisual visual, String local) throws Exception {
        if (paraOChao != null) {
            paraOChao.invoke(null, z, item, visual, local);
        }
    }

    private static void iniciarSorte() {
        try {
            Class<?> sorte = Class.forName("zombie.core.random.RandStandard");
            sorte.getMethod("init").invoke(sorte.getField("INSTANCE").get(null));
            System.out.println("MESA|sorte_iniciada|RandStandard.init");
        } catch (ReflectiveOperationException erro) {
            System.out.println("MESA|sorte_iniciada|nao_precisa:" + erro.getClass().getSimpleName());
        }
    }

    private static Object semConstrutor(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field campo = classe.getDeclaredField("theUnsafe");
        campo.setAccessible(true);
        Object unsafe = campo.get(null);
        return classe.getMethod("allocateInstance", Class.class).invoke(unsafe, tipo);
    }

    private static void campo(Class<?> classe, Object dono, String nome, Object valor) throws Exception {
        Field f = classe.getDeclaredField(nome);
        f.setAccessible(true);
        f.set(dono, valor);
    }

    private static IsoZombie zumbi() throws Exception {
        IsoZombie z = (IsoZombie) semConstrutor(IsoZombie.class);
        Field inventario = IsoGameCharacter.class.getDeclaredField("inventory");
        inventario.setAccessible(true);
        inventario.set(z, new ItemContainer());
        Field vestidos = IsoGameCharacter.class.getDeclaredField("wornItems");
        vestidos.setAccessible(true);
        vestidos.set(z, new WornItems(grupo));
        return z;
    }

    private static InventoryItem item(String tipo) throws Exception {
        InventoryItem item = (InventoryItem) semConstrutor(InventoryItem.class);
        campo(InventoryItem.class, item, "module", "Base");
        campo(InventoryItem.class, item, "name", tipo);
        campo(InventoryItem.class, item, "type", tipo);
        campo(InventoryItem.class, item, "fullType", "Base." + tipo);
        item.id = proximoId++;
        return item;
    }

    private static ItemVisual visual(String tipo) {
        ItemVisual v = new ItemVisual();
        v.setItemType("Base." + tipo);
        return v;
    }

    private static void vestir(IsoZombie z, ItemBodyLocation onde, InventoryItem item) {
        z.getWornItems().setItem(onde, item);
        z.getInventory().AddItem(item);
    }

    private static boolean vestido(IsoZombie z, String tipo) {
        return vestidos(z).contains("Base." + tipo);
    }

    private static boolean noSaque(IsoZombie z, String tipo) {
        return saque(z).contains("Base." + tipo);
    }

    private static List<String> vestidos(IsoZombie z) {
        List<String> tipos = new ArrayList<>();
        for (int i = 0; i < z.getWornItems().size(); i++) {
            tipos.add(z.getWornItems().getItemByIndex(i).getFullType());
        }
        return tipos;
    }

    private static List<String> saque(IsoZombie z) {
        List<String> tipos = new ArrayList<>();
        for (int i = 0; i < z.getInventory().getItems().size(); i++) {
            tipos.add(z.getInventory().getItems().get(i).getFullType());
        }
        return tipos;
    }

    private static int contar(String tipo, List<InventoryItem> noChao, IsoZombie z) {
        Set<InventoryItem> distintos = Collections.newSetFromMap(new IdentityHashMap<>());
        for (InventoryItem i : noChao) {
            if (("Base." + tipo).equals(i.getFullType())) {
                distintos.add(i);
            }
        }
        for (int i = 0; i < z.getWornItems().size(); i++) {
            InventoryItem v = z.getWornItems().getItemByIndex(i);
            if (("Base." + tipo).equals(v.getFullType())) {
                distintos.add(v);
            }
        }
        for (int i = 0; i < z.getInventory().getItems().size(); i++) {
            InventoryItem v = z.getInventory().getItems().get(i);
            if (("Base." + tipo).equals(v.getFullType())) {
                distintos.add(v);
            }
        }
        return distintos.size();
    }

    private static String descrever(String tipo, List<InventoryItem> noChao, IsoZombie z) {
        return tipo + ": no_chao=" + noChao.size() + " vestidos=" + vestidos(z) + " saque=" + saque(z) + " distintos=" + contar(tipo, noChao, z);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
