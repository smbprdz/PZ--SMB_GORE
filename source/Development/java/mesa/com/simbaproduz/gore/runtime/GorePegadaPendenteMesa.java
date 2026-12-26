package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.Map;
import zombie.characters.IsoPlayer;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.inventory.types.Clothing;
import zombie.scripting.objects.ItemBodyLocation;

public final class GorePegadaPendenteMesa {
    private static int falhas;

    private GorePegadaPendenteMesa() {
    }

    public static void main(String[] args) throws Exception {
        GorePegadaSola.Estado e = new GorePegadaSola.Estado();
        IsoPlayer j = jogador();
        sujo(j, e, 0, 0.4f);
        pendente(j, 1L);
        j.getHumanVisual().setBlood(GorePegada.PARTE[0], 0.0f);
        conferir("pendente_repoe_o_que_o_pacote_do_cliente_apagou", GorePegada.reporPendente(j, e) && perto(j, 0, 0.4f) && e.sola[0] > 0.0f, "ve=" + ve(j, 0));
        conferir("pe_reposto_nao_conta_como_lavado", !GorePegadaSola.lavou(e, 0, GorePegada.visivelDoPe(j, 0)) && e.sola[0] > 0.0f, "sola=" + e.sola[0]);

        GorePegadaSola.Estado dois = new GorePegadaSola.Estado();
        IsoPlayer k = jogador();
        sujo(k, dois, 0, 0.4f);
        sujo(k, dois, 1, 0.4f);
        pendente(k, 2L);
        k.getHumanVisual().setBlood(GorePegada.PARTE[0], 0.0f);
        k.getHumanVisual().setBlood(GorePegada.PARTE[1], 0.0f);
        GorePegada.reporPendente(k, dois);
        conferir("so_o_pe_pendente_e_reposto", perto(k, 0, 0.0f) && perto(k, 1, 0.4f), "e=" + ve(k, 0) + " d=" + ve(k, 1));

        GorePegadaSola.Estado limpo = new GorePegadaSola.Estado();
        IsoPlayer l = jogador();
        sujo(l, limpo, 0, 0.4f);
        pendente(l, 0L);
        l.getHumanVisual().setBlood(GorePegada.PARTE[0], 0.0f);
        conferir("sem_pendencia_lavar_continua_lavando", !GorePegada.reporPendente(l, limpo) && GorePegadaSola.lavou(limpo, 0, GorePegada.visivelDoPe(l, 0))
                && limpo.sola[0] == 0.0f, "sola=" + limpo.sola[0]);

        GorePegadaSola.Estado mais = new GorePegadaSola.Estado();
        IsoPlayer m = jogador();
        sujo(m, mais, 0, 0.4f);
        pendente(m, 1L);
        m.getHumanVisual().setBlood(GorePegada.PARTE[0], 0.8f);
        GorePegada.reporPendente(m, mais);
        conferir("sangue_a_mais_nao_e_tirado", perto(m, 0, 0.8f), "ve=" + ve(m, 0));

        IsoPlayer troca = jogador();
        InventoryItem velho = sapato(11);
        InventoryItem outro = sapato(22);
        calcar(troca, velho);
        GorePegadaSola.Estado doVelho = new GorePegadaSola.Estado();
        doVelho.visto[0] = 0.4f;
        velho.getVisual().setBlood(GorePegada.PARTE[0], 0.4f);
        pendente(troca, 1L);
        velho.getVisual().setBlood(GorePegada.PARTE[0], 0.0f);
        conferir("mesmo_sapato_e_reposto", GorePegada.reporPendente(troca, doVelho) && perto(troca, 0, 0.4f), "ve=" + ve(troca, 0));
        calcar(troca, outro);
        GorePegadaSola.Estado doOutro = new GorePegadaSola.Estado();
        doOutro.visto[0] = 0.4f;
        doOutro.sola[0] = 0.9f;
        conferir("sapato_trocado_fica_limpo", !GorePegada.reporPendente(troca, doOutro) && perto(troca, 0, 0.0f) && GorePegadaSola.lavou(doOutro, 0, ve(troca, 0)), "ve=" + ve(troca, 0));
        calcar(troca, null);
        conferir("sapato_tirado_deixa_o_pe_limpo", !GorePegada.reporPendente(troca, doVelho) && perto(troca, 0, 0.0f), "ve=" + ve(troca, 0));

        System.out.println(falhas == 0 ? "MESA_PEGADA_PENDENTE_PASS build=" + args[0] : "MESA_PEGADA_PENDENTE_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static float ve(IsoPlayer j, int lado) {
        return GorePegada.visivelDoPe(j, lado);
    }

    private static boolean perto(IsoPlayer j, int lado, float quer) {
        return Math.abs(ve(j, lado) - quer) < 0.02f;
    }

    private static void sujo(IsoPlayer j, GorePegadaSola.Estado e, int lado, float quanto) {
        j.getHumanVisual().setBlood(GorePegada.PARTE[lado], quanto);
        e.sola[lado] = 0.9f;
        e.visto[lado] = GorePegada.visivelDoPe(j, lado);
    }

    @SuppressWarnings("unchecked")
    private static void pendente(IsoPlayer j, long lados) throws Exception {
        Field f = GorePegada.class.getDeclaredField("SINCRONIA");
        f.setAccessible(true);
        ((Map<IsoPlayer, long[]>) f.get(null)).put(j, new long[] {0L, lados, GorePegada.idDoSapato(j)});
    }

    private static InventoryItem sapato(int id) throws Exception {
        String tipo = "Base.MesaSapato" + id;
        GoreFixoNaPecaMesa.registrar(tipo, "");
        ItemVisual vista = GoreFixoNaPecaMesa.visual(tipo);
        ClothingItem roupa = vista.getClothingItem();
        for (Field f : ClothingItem.class.getDeclaredFields()) {
            f.setAccessible(true);
            if (java.util.ArrayList.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                f.set(roupa, new java.util.ArrayList<>());
            }
        }
        Field pronto = zombie.asset.Asset.class.getDeclaredField("priv");
        pronto.setAccessible(true);
        campo(pronto.get(roupa), "currentState", zombie.asset.Asset.State.READY);
        campo(vista.getScriptItem(), "itemTags", new java.util.HashSet<>());
        InventoryItem item = (InventoryItem) novo(Clothing.class);
        campo(item, "visual", vista);
        campo(item, "scriptItem", vista.getScriptItem());
        campo(item, "id", id);
        return item;
    }

    private static void calcar(IsoPlayer j, InventoryItem sapato) throws Exception {
        BodyLocationGroup grupo = new BodyLocationGroup("SMBMesaPegada");
        grupo.getOrCreateLocation(ItemBodyLocation.SHOES);
        WornItems vestidos = new WornItems(grupo);
        if (sapato != null) {
            vestidos.setItem(ItemBodyLocation.SHOES, sapato);
        }
        campo(j, "wornItems", vestidos);
    }

    private static Object novo(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field u = classe.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        return classe.getMethod("allocateInstance", Class.class).invoke(u.get(null), tipo);
    }

    private static IsoPlayer jogador() throws Exception {
        IsoPlayer j = (IsoPlayer) novo(IsoPlayer.class);
        campo(j, "baseVisual", new HumanVisual(j));
        campo(j, "wornItems", new WornItems(new BodyLocationGroup("SMBMesaPegada")));
        return j;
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
        throw new NoSuchFieldException(nome);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
