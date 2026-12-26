package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import zombie.FliesSound;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.inventory.InventoryItemFactory;
import zombie.inventory.ItemContainer;
import zombie.iso.CorpseCount;
import zombie.iso.IsoGridSquare;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ItemBodyLocation;

public final class GoreSemSaque {
    static final String CHAVE_DO_CHEIRO = "SMBGORE_cheiro";
    static final String ITEM_DO_CORPO = "Base.CorpseMale";
    static final float PESO_DO_CORPO = 20.0f;
    static final long PASSO_DA_MIGRACAO_MS = 1000L;
    static final int CANAL_DO_CHEIRO = 0xC4E1;
    private static final Map<IsoZombie, List<Object[]>> DO_TRONCO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, Boolean> ANTIGAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Boolean> FECHADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, List<Object[]>> AO_CHAO = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field campoDaReanimacao;
    private static volatile Field campoDoFalsoMorto;
    private static volatile long ultimaMigracaoMs;
    private static volatile long ultimaVarreduraMs;
    private static volatile long entreguesNoFim;
    private static volatile long troncoOrfaos;
    private static volatile long pecasSemSaque;
    private static volatile long cheirosDecididos;
    private static volatile long cheirosQueContam;
    private static volatile long cheirosPoupados;
    private static volatile long guardadosParaOTronco;
    private static volatile long entreguesAoTronco;
    private static volatile long vestidosTiradosDoTronco;
    private static volatile long caidosTiradosDoTronco;
    private static volatile long caidosPerdidos;
    private static volatile long puladosPeloChao;
    private static volatile long troncoNoChao;
    private static volatile long antigasSemSaque;
    private static volatile long antigasComItem;
    private static volatile long antigasItensNoChao;
    private static volatile long esqueletosSemSaque;
    private static volatile long falsosMortosRecusados;
    private static volatile long reanimacoesRecusadas;
    private static volatile long falhas;

    private GoreSemSaque() {
    }

    static String contagem() {
        return "pecas_sem_saque=" + pecasSemSaque + " cheiros_decididos=" + cheirosDecididos + " cheiros_que_contam=" + cheirosQueContam
                + " cheiros_poupados=" + cheirosPoupados + " tronco_guardados=" + guardadosParaOTronco + " tronco_entregues=" + entreguesAoTronco
                + " tronco_vestidos_tirados=" + vestidosTiradosDoTronco + " tronco_caidos_tirados=" + caidosTiradosDoTronco + " tronco_caidos_perdidos=" + caidosPerdidos
                + " tronco_pulados_pelo_chao=" + puladosPeloChao + " tronco_no_chao=" + troncoNoChao + " tronco_entregues_no_fim=" + entreguesNoFim
                + " tronco_orfaos=" + troncoOrfaos + " antigas_sem_saque=" + antigasSemSaque
                + " antigas_com_item=" + antigasComItem + " antigas_itens_no_chao=" + antigasItensNoChao + " esqueletos_sem_saque=" + esqueletosSemSaque
                + " falsos_mortos_recusados=" + falsosMortosRecusados + " reanimacoes_recusadas=" + reanimacoesRecusadas + " sem_saque_falhas=" + falhas;
    }

    static void semSaque(IsoDeadBody parte) {
        parte.container = null;
        parte.getWornItems().clear();
        parte.getAttachedItems().clear();
        pecasSemSaque++;
    }

    static float peso(String tipo) {
        ScriptManager scripts = ScriptManager.instance;
        Item item = scripts == null || tipo == null ? null : scripts.FindItem(tipo);
        return item == null ? Float.NaN : item.getActualWeight();
    }

    static float fracao(String tipo) {
        float daParte = peso(tipo);
        float doCorpo = peso(ITEM_DO_CORPO);
        if (Float.isNaN(doCorpo) || doCorpo <= 0.0f) {
            doCorpo = PESO_DO_CORPO;
        }
        if (Float.isNaN(daParte)) {
            return 1.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, daParte / doCorpo));
    }

    static boolean decisao(float fracao, float x, float y, float z, String tipo) {
        if (fracao >= 1.0f) {
            return true;
        }
        long semente = GoreSemente.misturar(Float.floatToIntBits(x), Float.floatToIntBits(y), Float.floatToIntBits(z),
                tipo == null ? 0 : tipo.hashCode(), CANAL_DO_CHEIRO);
        return GoreSemente.uniforme(semente, 1) < fracao;
    }

    static void decidir(IsoDeadBody parte) {
        if (parte.hasModData() && parte.getModData().rawget(CHAVE_DO_CHEIRO) != null) {
            return;
        }
        String tipo = GoreParte.tipoDaParte(parte);
        boolean conta = decisao(fracao(tipo), parte.getX(), parte.getY(), parte.getZ(), tipo);
        parte.getModData().rawset(CHAVE_DO_CHEIRO, conta ? 1.0 : 0.0);
        cheirosDecididos++;
        if (conta) {
            cheirosQueContam++;
        }
    }

    static boolean conta(Object corpo) {
        if (!(corpo instanceof IsoDeadBody c) || !c.hasModData()) {
            return true;
        }
        Object valor = c.getModData().rawget(CHAVE_DO_CHEIRO);
        return !(valor instanceof Double d) || d >= 0.5;
    }

    static boolean contaSemFalhar(Object corpo) {
        try {
            return conta(corpo);
        } catch (Throwable erro) {
            falhas++;
            return true;
        }
    }

    public static void somarCorpo(CorpseCount contagem, int x, int y, int z, Object corpo) {
        if (contaSemFalhar(corpo)) {
            contagem.corpseAdded(x, y, z);
        } else {
            cheirosPoupados++;
        }
    }

    public static void tirarCorpo(CorpseCount contagem, int x, int y, int z, Object corpo) {
        if (contaSemFalhar(corpo)) {
            contagem.corpseRemoved(x, y, z);
        }
    }

    public static void somarMoscas(FliesSound moscas, int x, int y, int z, Object corpo) {
        if (contaSemFalhar(corpo)) {
            moscas.corpseAdded(x, y, z);
        }
    }

    public static void tirarMoscas(FliesSound moscas, int x, int y, int z, Object corpo) {
        if (contaSemFalhar(corpo)) {
            moscas.corpseRemoved(x, y, z);
        }
    }

    public static void esvaziar(ItemContainer conteiner) {
        if (conteiner != null) {
            conteiner.clear();
        } else {
            esqueletosSemSaque++;
        }
    }

    static final ThreadLocal<Boolean> COPIANDO = new ThreadLocal<>();

    static boolean semCabeca(Object corpo) {
        HumanVisual visual = corpo instanceof IsoDeadBody c ? c.getHumanVisual() : null;
        for (int i = 0; visual != null && i < visual.getBodyVisuals().size(); i++) {
            String marca = GorePeca.marca(visual.getBodyVisuals().get(i));
            if (marca != null && GoreVivo.letal(marca)) {
                return true;
            }
        }
        return false;
    }

    public static boolean falsoMorto(boolean pedido, Object corpo) {
        if (!pedido) {
            return false;
        }
        try {
            if (GoreParte.ehParte(corpo) || semCabeca(corpo)) {
                falsosMortosRecusados++;
                return false;
            }
        } catch (Throwable erro) {
            falhas++;
        }
        return true;
    }

    public static float reanimar(float horas, Object corpo) {
        if (!(horas > 0.0f)) {
            return horas;
        }
        try {
            if (GoreParte.ehParte(corpo) || semCabeca(corpo)) {
                reanimacoesRecusadas++;
                return -1.0f;
            }
        } catch (Throwable erro) {
            falhas++;
        }
        return horas;
    }

    public static void carregou(Object corpo) {
        try {
            boolean parte = GoreParte.ehParte(corpo);
            if (!(corpo instanceof IsoDeadBody c) || !parte && !semCabeca(c)) {
                return;
            }
            if (parte) {
                GoreCorte.converterPedacoAntigo(c);
                GoreCorte.herdadasDoPedacoSalvo(c);
                GoreCorte.fixosDoPedacoSalvo(c);
                GorePedaco.posarSePerdeu(c);
            } else if (COPIANDO.get() == null) {
                GoreCorte.fixosDoCorpoSalvo(c);
            }
            Field falso = campo("fakeDead");
            if (falso.getBoolean(c)) {
                falso.setBoolean(c, false);
                falsosMortosRecusados++;
            }
            Field reanimacao = campo("reanimateTime");
            if (reanimacao.getFloat(c) > 0.0f) {
                reanimacao.setFloat(c, -1.0f);
                reanimacoesRecusadas++;
            }
            if (!parte) {
                return;
            }
            decidir(c);
            ItemContainer conteiner = c.getContainer();
            if (conteiner == null) {
                return;
            }
            if (conteiner.getItems().isEmpty() || GameClient.client) {
                c.container = null;
                c.getWornItems().clear();
                c.getAttachedItems().clear();
                antigasSemSaque++;
                return;
            }
            ANTIGAS.put(c, Boolean.TRUE);
            antigasComItem++;
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static Field campo(String nome) throws NoSuchFieldException {
        boolean falso = "fakeDead".equals(nome);
        Field campo = falso ? campoDoFalsoMorto : campoDaReanimacao;
        if (campo == null) {
            campo = IsoDeadBody.class.getDeclaredField(nome);
            campo.setAccessible(true);
            if (falso) {
                campoDoFalsoMorto = campo;
            } else {
                campoDaReanimacao = campo;
            }
        }
        return campo;
    }

    public static void tique() {
        if (GameClient.client) {
            return;
        }
        long agora = System.currentTimeMillis();
        varrerOrfaos(agora);
        if (ANTIGAS.isEmpty()) {
            return;
        }
        if (agora - ultimaMigracaoMs < PASSO_DA_MIGRACAO_MS && agora >= ultimaMigracaoMs) {
            return;
        }
        ultimaMigracaoMs = agora;
        List<IsoDeadBody> lista;
        synchronized (ANTIGAS) {
            lista = new ArrayList<>(ANTIGAS.keySet());
        }
        for (IsoDeadBody c : lista) {
            try {
                IsoGridSquare casa = c.getSquare();
                if (casa == null || !casa.getStaticMovingObjects().contains(c)) {
                    continue;
                }
                ANTIGAS.remove(c);
                antigaParaOChao(c, casa);
            } catch (Throwable erro) {
                falhas++;
            }
        }
    }

    static void antigaParaOChao(IsoDeadBody c, IsoGridSquare casa) {
        ItemContainer conteiner = c.getContainer();
        if (conteiner != null) {
            for (InventoryItem item : new ArrayList<>(conteiner.getItems())) {
                conteiner.Remove(item);
                float dx = Math.max(0.05f, Math.min(0.95f, c.getX() - casa.getX()));
                float dy = Math.max(0.05f, Math.min(0.95f, c.getY() - casa.getY()));
                casa.AddWorldInventoryItem(item, dx, dy, 0.0f, GameServer.server);
                antigasItensNoChao++;
            }
        }
        c.container = null;
        c.getWornItems().clear();
        c.getAttachedItems().clear();
        GoreCadaver.redesenhar(c);
        antigasSemSaque++;
    }

    static InventoryItem itemDoVisual(ItemVisual visual) {
        if (visual == null || visual.getItemType() == null) {
            return null;
        }
        InventoryItem item = InventoryItemFactory.CreateItem(visual.getItemType());
        if (item != null && item.getVisual() != null) {
            item.getVisual().copyFrom(visual);
            item.synchWithVisual();
        }
        return item;
    }

    static void varrerOrfaos(long agora) {
        if (DO_TRONCO.isEmpty() || agora - ultimaVarreduraMs < PASSO_DA_MIGRACAO_MS && agora >= ultimaVarreduraMs) {
            return;
        }
        ultimaVarreduraMs = agora;
        List<IsoZombie> mortos = new ArrayList<>();
        synchronized (DO_TRONCO) {
            for (IsoZombie z : DO_TRONCO.keySet()) {
                if (z != null && z.isOnDeathDone()) {
                    mortos.add(z);
                }
            }
        }
        for (IsoZombie z : mortos) {
            List<Object[]> lista = DO_TRONCO.remove(z);
            if (lista == null) {
                continue;
            }
            synchronized (lista) {
                for (Object[] e : lista) {
                    troncoOrfaos++;
                    aoChao(z, e[0] instanceof InventoryItem i ? i : null, e[1] instanceof ItemVisual v ? v : null);
                }
            }
        }
    }

    static void aoChao(IsoZombie zumbi, InventoryItem item, ItemVisual visual) {
        InventoryItem doChao = item != null ? item : itemDoVisual(visual);
        IsoGridSquare casa = zumbi.getCurrentSquare();
        if (doChao != null && casa != null) {
            casa.AddWorldInventoryItem(doChao, GoreSemente.uniforme(doChao.getID(), 1), GoreSemente.uniforme(doChao.getID(), 2), 0.0f, GameServer.server);
            troncoNoChao++;
        }
    }

    public static void fecharTronco(Object personagem) {
        try {
            if (GameClient.client || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            entreguesNoFim += guardados(zumbi);
            antesDoCadaver(zumbi);
            FECHADOS.put(zumbi, Boolean.TRUE);
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void paraOTronco(IsoZombie zumbi, InventoryItem item, ItemVisual visual, String local) {
        if (zumbi == null || item == null && visual == null) {
            return;
        }
        boolean fechado = FECHADOS.containsKey(zumbi);
        if (zumbi.isOnDeathDone() || fechado) {
            if (fechado && !GameClient.client) {
                troncoOrfaos++;
            }
            aoChao(zumbi, item, visual);
            return;
        }
        DO_TRONCO.computeIfAbsent(zumbi, k -> Collections.synchronizedList(new ArrayList<>())).add(new Object[] {item, visual, local});
        guardadosParaOTronco++;
    }

    static int guardados(IsoZombie zumbi) {
        List<Object[]> lista = DO_TRONCO.get(zumbi);
        return lista == null ? 0 : lista.size();
    }

    public static void antesDoCadaver(Object personagem) {
        try {
            if (GameClient.client || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            List<Object[]> lista = DO_TRONCO.remove(zumbi);
            if (lista == null || zumbi.getInventory() == null) {
                return;
            }
            ItemContainer inventario = zumbi.getInventory();
            Set<String> feitos = new HashSet<>();
            Set<String> tiposReais = new HashSet<>();
            int doChao = marcarOQueCaiu(zumbi, feitos, tiposReais);
            synchronized (lista) {
                for (Object[] e : lista) {
                    if (e[0] instanceof InventoryItem item) {
                        if (!inventario.contains(item)) {
                            inventario.AddItem(item);
                        }
                        zumbi.getWornItems().remove(item);
                        zumbi.getAttachedItems().remove(item);
                        if (e[2] instanceof String local) {
                            feitos.add(local);
                        }
                        tiposReais.add(item.getFullType());
                        entreguesAoTronco++;
                    }
                }
                for (Object[] e : lista) {
                    if (e[0] != null || !(e[1] instanceof ItemVisual visual)) {
                        continue;
                    }
                    String local = e[2] instanceof String l ? l : null;
                    if (local != null ? !feitos.add(local) : tiposReais.contains(visual.getItemType())) {
                        if (doChao > 0) {
                            puladosPeloChao++;
                        }
                        continue;
                    }
                    InventoryItem vestido = vestidoIgual(zumbi, visual, local);
                    if (vestido != null) {
                        zumbi.getWornItems().remove(vestido);
                        if (!inventario.contains(vestido)) {
                            inventario.AddItem(vestido);
                        }
                        vestidosTiradosDoTronco++;
                        continue;
                    }
                    InventoryItem novo = itemDoVisual(visual);
                    if (novo != null) {
                        inventario.AddItem(novo);
                        entreguesAoTronco++;
                    }
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static int marcarOQueCaiu(IsoZombie zumbi, Set<String> feitos, Set<String> tiposReais) {
        List<Object[]> caidos = AO_CHAO.get(zumbi);
        if (caidos == null) {
            return 0;
        }
        int n = 0;
        synchronized (caidos) {
            for (Object[] e : caidos) {
                if (!(e[0] instanceof InventoryItem existente) || !GoreChapeu.existe(existente)) {
                    continue;
                }
                if (e[2] instanceof String local) {
                    feitos.add(local);
                } else if (e[1] instanceof ItemVisual v && v.getItemType() != null) {
                    tiposReais.add(v.getItemType());
                } else if (e[0] instanceof InventoryItem i) {
                    tiposReais.add(i.getFullType());
                }
                n++;
            }
        }
        return n;
    }

    public static void fecharOQueCaiu(Object personagem) {
        try {
            if (GameClient.client || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            List<Object[]> caidos = AO_CHAO.remove(zumbi);
            if (caidos != null) {
                tirarOQueCaiu(zumbi, caidos);
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void paraOChao(IsoZombie zumbi, InventoryItem item) {
        ItemVisual visual = null;
        String local = null;
        try {
            visual = item == null ? null : item.getVisual();
            local = visual == null ? null : GoreCorte.local(visual);
        } catch (Throwable erro) {
            falhas++;
        }
        paraOChao(zumbi, item, visual, local);
    }

    static void paraOChao(IsoZombie zumbi, InventoryItem item, ItemVisual visual, String local) {
        if (zumbi == null || GameClient.client || item == null && visual == null) {
            return;
        }
        AO_CHAO.computeIfAbsent(zumbi, k -> Collections.synchronizedList(new ArrayList<>())).add(new Object[] {item, visual, local});
    }

    static int tirarOQueCaiu(IsoZombie zumbi, List<Object[]> lista) {
        WornItems vestidos = zumbi.getWornItems();
        ItemContainer inventario = zumbi.getInventory();
        if (vestidos == null || lista == null) {
            return 0;
        }
        int tirados = 0;
        synchronized (lista) {
            for (Object[] e : lista) {
                InventoryItem item = e[0] instanceof InventoryItem i ? i : null;
                ItemVisual visual = e[1] instanceof ItemVisual v ? v : null;
                String local = e[2] instanceof String l ? l : null;
                if (!GoreChapeu.existe(item)) {
                    caidosPerdidos++;
                    continue;
                }
                InventoryItem vestido = item != null && vestidos.contains(item) ? item : vestidoIgual(zumbi, visual, local);
                if (vestido == null) {
                    continue;
                }
                vestidos.remove(vestido);
                if (inventario != null && inventario.contains(vestido)) {
                    inventario.Remove(vestido);
                }
                tirados++;
            }
        }
        caidosTiradosDoTronco += tirados;
        return tirados;
    }

    static InventoryItem vestidoIgual(IsoZombie zumbi, ItemVisual visual, String local) {
        if (zumbi.getWornItems() == null || visual == null) {
            return null;
        }
        for (int i = 0; i < zumbi.getWornItems().size(); i++) {
            InventoryItem vestido = zumbi.getWornItems().getItemByIndex(i);
            if (vestido == null || !Objects.equals(vestido.getFullType(), visual.getItemType())) {
                continue;
            }
            ItemBodyLocation onde = zumbi.getWornItems().getLocation(vestido);
            if (local == null || onde != null && local.equals(onde.toString())) {
                return vestido;
            }
        }
        return null;
    }

    static void esquecer(IsoZombie zumbi) {
        List<Object[]> lista = DO_TRONCO.remove(zumbi);
        if (lista != null && !GameClient.client) {
            troncoOrfaos += lista.size();
        }
        FECHADOS.remove(zumbi);
        AO_CHAO.remove(zumbi);
    }

    static long orfaos() {
        return troncoOrfaos;
    }
}
