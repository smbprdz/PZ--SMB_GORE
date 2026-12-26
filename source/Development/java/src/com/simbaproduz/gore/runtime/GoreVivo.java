package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import se.krka.kahlua.vm.KahluaTable;
import se.krka.kahlua.vm.KahluaTableIterator;
import zombie.Lua.LuaManager;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.raknet.UdpConnection;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.IsoWorld;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.ServerMap;
import zombie.world.moddata.GlobalModData;

public final class GoreVivo {
    static final String TABELA = "SMBGORE_vivos";
    static final String MODULO = "SMBGORE";
    static final String PEDIDO = "estado";
    static final String PREFIXO = "SMBGORE_";
    static final int POR_PEDIDO = 48;
    static final int ESTADO_MAXIMO = 8192;
    static final int MAXIMO_NA_TABELA = 20000;
    static final long SEGUNDO_PEDIDO_MS = 5000L;
    private static final Map<IsoZombie, String> ULTIMO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, int[]> ROUPAS = new WeakHashMap<>();
    private static final Map<IsoZombie, long[]> PEDIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Short, Conhecido> CONHECIDOS = new ConcurrentHashMap<>();
    private static final Map<IsoZombie, List<ItemVisual>> VESTINDO = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long revestidas;
    private static volatile long guardados;
    private static volatile long esquecidos;
    private static volatile long reaplicados;
    private static volatile long pedidosEnviados;
    private static volatile long pedidosRecebidos;
    private static volatile long respondidos;
    private static volatile long aplicadosNoCliente;
    private static volatile long restaurados;
    private static volatile long pernasNoCliente;
    private static volatile long descartados;
    private static volatile long esquecidosNaMorte;
    private static volatile long trocados;
    private static volatile long cheia;
    private static volatile long semReset;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreVivo() {
    }

    record Conhecido(String estado, String primeira, int roupa) {
    }

    static String contagem() {
        return "vivos_conhecidos=" + CONHECIDOS.size() + " vivos_restaurados=" + restaurados + " vivos_trocados=" + trocados
                + " vivos_descartados=" + descartados + " vivos_esquecidos_na_morte=" + esquecidosNaMorte
                + " vivos_guardados=" + guardados + " vivos_esquecidos=" + esquecidos + " vivos_reaplicados=" + reaplicados + " vivos_marcas_revestidas=" + revestidas
                + " vivos_pedidos=" + pedidosEnviados + "/" + pedidosRecebidos + " vivos_respondidos=" + respondidos
                + " vivos_aplicados_no_cliente=" + aplicadosNoCliente + " cli_vivo_pernas_no_cliente=" + pernasNoCliente + " vivos_tabela_cheia=" + cheia + " vivos_sem_reset=" + semReset
                + " vivos_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " vivos_ultima_falha=" + ultimaFalha);
    }

    static String estado(IsoZombie zumbi) {
        StringBuilder marcas = new StringBuilder();
        HumanVisual visual = zumbi.getHumanVisual();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i).getClothingItemName();
            if (nome != null && nome.startsWith(PREFIXO) && !GoreCorteLivre.companheiro(nome) && !GoreCorte.penduradoSuperado(zumbi, nome)) {
                if (!marcas.isEmpty()) {
                    marcas.append(',');
                }
                marcas.append(nome);
            }
        }
        for (String nome : GoreVisual.marcasPendentes(zumbi)) {
            if (nome != null && nome.startsWith(PREFIXO) && !GoreCorte.penduradoSuperado(zumbi, nome)
                    && !("," + marcas + ",").contains("," + nome + ",")) {
                if (!marcas.isEmpty()) {
                    marcas.append(',');
                }
                marcas.append(nome);
            }
        }
        String feridas = GoreFeridaVisivel.serializar(GoreFeridaVisivel.de(zumbi));
        boolean semPerna = !zumbi.isCanWalk();
        if (marcas.isEmpty() && feridas.isEmpty() && !semPerna) {
            return "";
        }
        return marcas + "#" + feridas + "#" + (semPerna ? "1" : "0");
    }

    static boolean letal(String marca) {
        GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(marca);
        if (pedido != null) {
            return "Bip01_Neck".equals(pedido.osso()) || pedido.plano() != null && GoreCabeca.mata(pedido.plano());
        }
        return marca.startsWith(GoreCorte.PREFIXO + "pescoco_");
    }

    static boolean temLetal(String estado) {
        int fim = estado.indexOf('#');
        for (String marca : (fim < 0 ? estado : estado.substring(0, fim)).split(",")) {
            if (marca.startsWith(PREFIXO) && letal(marca)) {
                return true;
            }
        }
        return false;
    }

    static boolean aplicar(IsoZombie zumbi, String estado) {
        String[] partes = estado.split("#", -1);
        if (partes.length != 3 || temLetal(estado)) {
            descartados++;
            return false;
        }
        HumanVisual visual = zumbi.getHumanVisual();
        boolean marcou = false;
        for (String marca : partes[0].split(",")) {
            if (marca.startsWith(PREFIXO) && !temMarca(zumbi, marca) && !GoreCorte.penduradoSuperado(zumbi, marca)) {
                marcou = true;
                GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(marca);
                GoreVisual.mudar(zumbi, GoreVisual.EVENTO_VIVO, marca, () -> {
                    GoreCorteLivre.colocar(visual, marca);
                    tirarRoupa(zumbi, pedido);
                });
            }
        }
        List<GoreFeridaVisivel.Ferida> feridas = GoreFeridaVisivel.ler(partes[1]);
        if (!feridas.isEmpty()) {
            GoreFeridaVisivel.substituir(zumbi, feridas);
        }
        if ("1".equals(partes[2])) {
            GoreCorte.semPerna(zumbi);
        }
        if (marcou) {
            GoreVisual.trocar(zumbi, GoreVisual.EVENTO_VIVO);
        } else {
            semReset++;
        }
        return true;
    }

    static void reciclado(IsoZombie zumbi) {
        PEDIDOS.remove(zumbi);
        ULTIMO.remove(zumbi);
        VESTINDO.remove(zumbi);
    }

    private static void tirarRoupa(IsoZombie zumbi, GoreCorteLivre.Pedido pedido) {
        if (pedido != null && pedido.plano() != null) {
            GoreCorte.tirarDaCabeca(zumbi, pedido.plano());
        } else if (pedido != null && !pedido.parte() && GoreCorteLivre.OSSO_DA_CINTURA.equals(pedido.osso())) {
            GoreCorte.tirarDoMembro(zumbi, GoreCorte.roupasDaCintura(pedido.fracao()));
        }
    }

    public static void vestindo(Object objeto) {
        if (!(objeto instanceof IsoZombie zumbi) || !GoreChave.ligado() || !GoreRede.autoridade() || zumbi.getHumanVisual() == null) {
            return;
        }
        List<ItemVisual> marcas = new ArrayList<>();
        for (ItemVisual v : zumbi.getHumanVisual().getBodyVisuals()) {
            if (GorePeca.marca(v) != null) {
                marcas.add(v);
            }
        }
        if (!marcas.isEmpty()) {
            VESTINDO.put(zumbi, marcas);
        }
    }

    public static void vestido(Object objeto) {
        List<ItemVisual> marcas = VESTINDO.isEmpty() || !(objeto instanceof IsoZombie) ? null : VESTINDO.remove(objeto);
        if (marcas == null) {
            return;
        }
        IsoZombie zumbi = (IsoZombie) objeto;
        HumanVisual visual = zumbi.getHumanVisual();
        for (ItemVisual v : marcas) {
            if (!GoreCorteLivre.temMarca(visual, v.getClothingItemName())) {
                visual.getBodyVisuals().add(v);
                tirarRoupa(zumbi, GoreCorteLivre.daMarca(v.getClothingItemName()));
                revestidas++;
            }
        }
        GoreCorteLivre.esquecer(visual);
    }

    public static void esquecer(Object morto) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreRede.autoridade() || !(morto instanceof IsoZombie zumbi)) {
                    return;
                }
                ULTIMO.remove(zumbi);
                if (zumbi.persistentId == 0) {
                    return;
                }
                KahluaTable tabela = GlobalModData.instance.getOrCreate(TABELA);
                String chave = Integer.toString(zumbi.persistentId);
                if (tabela.rawget(chave) != null) {
                    tabela.rawset(chave, null);
                    esquecidosNaMorte++;
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("vivo_esquecer", relogioDoGore);
        }
    }

    public static void tiqueServidor() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRede.autoridade()) {
                return;
            }
            try {
                KahluaTable tabela = GlobalModData.instance.getOrCreate(TABELA);
                List<IsoZombie> zumbis = new ArrayList<>(IsoWorld.instance.currentCell.getZombieList());
                for (IsoZombie zumbi : zumbis) {
                    if (zumbi == null || zumbi.persistentId == 0) {
                        continue;
                    }
                    String chave = Integer.toString(zumbi.persistentId);
                    if (zumbi.isDead()) {
                        if (ULTIMO.remove(zumbi) != null && tabela.rawget(chave) != null) {
                            tabela.rawset(chave, null);
                            esquecidos++;
                        }
                        continue;
                    }
                    String anterior = ULTIMO.get(zumbi);
                    if (anterior == null && tabela.rawget(chave) instanceof String guardado && !guardado.isEmpty()) {
                        if (aplicar(zumbi, guardado)) {
                            reaplicados++;
                        } else {
                            tabela.rawset(chave, null);
                        }
                    }
                    GoreRastejo.noTique(zumbi, anterior, tabela);
                    String agora = estado(zumbi);
                    if (!agora.equals(anterior)) {
                        ULTIMO.put(zumbi, agora);
                        GoreTrilha.conhecer(zumbi, agora);
                        if (agora.isEmpty()) {
                            if (tabela.rawget(chave) != null) {
                                tabela.rawset(chave, null);
                                esquecidos++;
                            }
                        } else if (tabela.rawget(chave) != null || contar(tabela) < MAXIMO_NA_TABELA) {
                            tabela.rawset(chave, agora);
                            guardados++;
                        } else {
                            cheia++;
                        }
                    }
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("vivo_tique", relogioDoGore);
        }
    }

    static void lembrar(IsoZombie zumbi) {
        if (!GameClient.client || zumbi == null) {
            return;
        }
        String agora = estado(zumbi);
        if (agora.isEmpty()) {
            CONHECIDOS.remove(zumbi.getOnlineID());
            return;
        }
        String marcas = agora.substring(0, agora.indexOf('#'));
        int virgula = marcas.indexOf(',');
        CONHECIDOS.put(zumbi.getOnlineID(), new Conhecido(agora, virgula < 0 ? marcas : marcas.substring(0, virgula),
                zumbi.getPersistentOutfitID()));
    }

    static boolean conhecido(IsoZombie zumbi) {
        return ULTIMO.containsKey(zumbi);
    }

    static boolean temMarca(IsoZombie zumbi, String marca) {
        if (marca.isEmpty()) {
            return true;
        }
        ItemVisuals corpo = zumbi.getHumanVisual() == null ? null : zumbi.getHumanVisual().getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            if (marca.equals(corpo.get(i).getClothingItemName())) {
                return true;
            }
        }
        return GoreVisual.marcasPendentes(zumbi).contains(marca);
    }

    static boolean pernaNoCliente(IsoZombie zumbi) {
        if (GameServer.server || zumbi == null || zumbi.isDead()) {
            return false;
        }
        GoreCorte.meioCorpo(zumbi);
        if (!zumbi.isCanWalk() || !pernaDoCorpo(zumbi) && !cinturaDoCorpo(zumbi)) {
            return false;
        }
        GoreCorte.semPerna(zumbi);
        pernasNoCliente++;
        return true;
    }

    static boolean pernaDoCorpo(IsoZombie zumbi) {
        HumanVisual visual = zumbi.getHumanVisual();
        if (visual != null) {
            for (int i = 0; i < visual.getBodyVisuals().size(); i++) {
                zombie.core.skinnedmodel.visual.ItemVisual v = visual.getBodyVisuals().get(i);
                if (v != null && marcaDePernaDoCorpo(v.getClothingItemName())) {
                    return true;
                }
            }
        }
        for (String marca : GoreVisual.marcasPendentes(zumbi)) {
            if (marcaDePernaDoCorpo(marca)) {
                return true;
            }
        }
        return false;
    }

    static boolean cinturaDoCorpo(IsoZombie zumbi) {
        return marcaDaCintura(zumbi) != null;
    }

    static String marcaDaCintura(IsoZombie zumbi) {
        HumanVisual visual = zumbi.getHumanVisual();
        if (visual != null) {
            for (int i = 0; i < visual.getBodyVisuals().size(); i++) {
                zombie.core.skinnedmodel.visual.ItemVisual v = visual.getBodyVisuals().get(i);
                if (v != null && marcaDeCinturaDoCorpo(v.getClothingItemName())) {
                    return v.getClothingItemName();
                }
            }
        }
        for (String marca : GoreVisual.marcasPendentes(zumbi)) {
            if (marcaDeCinturaDoCorpo(marca)) {
                return marca;
            }
        }
        return null;
    }

    static boolean marcaDeCinturaDoCorpo(String marca) {
        GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(marca);
        return pedido != null && !pedido.parte() && GoreCorteLivre.OSSO_DA_CINTURA.equals(pedido.osso());
    }

    static String ossoDaPerna(IsoZombie zumbi) {
        HumanVisual visual = zumbi.getHumanVisual();
        for (int i = 0; visual != null && i < visual.getBodyVisuals().size(); i++) {
            zombie.core.skinnedmodel.visual.ItemVisual v = visual.getBodyVisuals().get(i);
            if (v != null && marcaDePernaDoCorpo(v.getClothingItemName())) {
                return ossoDaMarca(v.getClothingItemName());
            }
        }
        for (String marca : GoreVisual.marcasPendentes(zumbi)) {
            if (marcaDePernaDoCorpo(marca)) {
                return ossoDaMarca(marca);
            }
        }
        return null;
    }

    static String ossoDaMarca(String marca) {
        return GoreCorteLivre.OSSO_DA_MARCA.get(marca.substring(GoreCorteLivre.MARCA.length(), marca.indexOf("_corpo_")));
    }

    static boolean marcaDePernaDoCorpo(String marca) {
        if (marca == null || !marca.startsWith(GoreCorteLivre.MARCA) || !marca.contains("_corpo_")) {
            return false;
        }
        String chave = marca.substring(GoreCorteLivre.MARCA.length(), marca.indexOf("_corpo_"));
        String osso = GoreCorteLivre.OSSO_DA_MARCA.get(chave);
        return osso != null && (osso.endsWith("_Thigh") || osso.endsWith("_Calf"));
    }

    static void conferirConhecidos() {
        for (Map.Entry<Short, Conhecido> e : CONHECIDOS.entrySet()) {
            IsoZombie zumbi = GameClient.IDToZombieMap.get(e.getKey());
            if (zumbi == null) {
                continue;
            }
            Conhecido conhecido = e.getValue();
            if (zumbi.isDead() || zumbi.getPersistentOutfitID() != conhecido.roupa()) {
                CONHECIDOS.remove(e.getKey());
                trocados++;
                continue;
            }
            pernaNoCliente(zumbi);
            if (!temMarca(zumbi, conhecido.primeira())) {
                if (aplicar(zumbi, conhecido.estado())) {
                    restaurados++;
                } else {
                    CONHECIDOS.remove(e.getKey());
                }
            }
        }
    }

    public static void tiqueCliente() {
        if (!GameClient.client) {
            return;
        }
        try {
            conferirConhecidos();
            vigiarRoupas();
            GoreRastejo.deBrucosNoCliente();
            IsoPlayer jogador = IsoPlayer.getInstance();
            if (jogador == null) {
                return;
            }
            List<String> ids = new ArrayList<>();
            long agora = System.currentTimeMillis();
            GameClient.IDToZombieMap.forEachValue(zumbi -> {
                if (ids.size() >= POR_PEDIDO) {
                    return false;
                }
                if (zumbi == null || zumbi.isDead()) {
                    return true;
                }
                long[] pedido = PEDIDOS.get(zumbi);
                if (pedido == null) {
                    PEDIDOS.put(zumbi, new long[] {agora, 1L});
                    ids.add(Short.toString(zumbi.getOnlineID()));
                } else if (pedido[1] == 1L && agora - pedido[0] > SEGUNDO_PEDIDO_MS) {
                    pedido[1] = 2L;
                    ids.add(Short.toString(zumbi.getOnlineID()));
                }
                return ids.size() < POR_PEDIDO;
            });
            if (ids.isEmpty()) {
                return;
            }
            KahluaTable pedido = LuaManager.platform.newTable();
            pedido.rawset("ids", String.join(",", ids));
            GameClient.instance.sendClientCommand(jogador, MODULO, PEDIDO, pedido);
            pedidosEnviados++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void vigiarRoupas() {
        if (!GoreRegistro.ligado()) {
            return;
        }
        GameClient.IDToZombieMap.forEachValue(zumbi -> {
            if (zumbi == null) {
                return true;
            }
            int agora = zumbi.getItemVisuals() == null ? -1 : zumbi.getItemVisuals().size();
            int roupa = zumbi.getPersistentOutfitID();
            int[] antes = ROUPAS.get(zumbi);
            if (antes != null && antes[0] > 0 && agora == 0) {
                GoreRegistro.anotar("cli_roupa_sumiu", "z=" + zumbi.getOnlineID() + "|z_antes=" + antes[2] + "|antes=" + antes[0] + "|outfit_antes=" + antes[1]
                        + "|outfit=" + roupa + "|nome=" + zumbi.getOutfitName() + "|compartilhado=" + (zumbi.getSharedDescriptor() != null)
                        + "|morto=" + zumbi.isDead() + "|estado=" + zumbi.getCurrentStateName() + "|em="
                        + GoreRegistro.pos(zumbi.getX(), zumbi.getY()));
            }
            if (antes == null) {
                ROUPAS.put(zumbi, new int[] {agora, roupa, zumbi.getOnlineID()});
            } else {
                antes[0] = agora;
                antes[1] = roupa;
                antes[2] = zumbi.getOnlineID();
            }
            return true;
        });
    }

    public static boolean pedidoDoCliente(Object jogador, Object args) {
        try {
            if (!GameServer.server || !(jogador instanceof IsoPlayer remetente) || !(args instanceof KahluaTable pedido)
                    || !(pedido.rawget("ids") instanceof String ids)) {
                return false;
            }
            if (ids.length() > POR_PEDIDO * 7) {
                return GoreRede.invalido("estado_pedido_grande");
            }
            pedidosRecebidos++;
            KahluaTable resposta = LuaManager.platform.newTable();
            int n = 0;
            for (String texto : ids.split(",")) {
                if (n >= POR_PEDIDO) {
                    break;
                }
                short id;
                try {
                    id = Short.parseShort(texto.trim());
                } catch (NumberFormatException erro) {
                    continue;
                }
                IsoZombie zumbi = ServerMap.instance.zombieMap.get(id);
                if (zumbi == null || zumbi.isDead()) {
                    continue;
                }
                String agora = estado(zumbi);
                if (!agora.isEmpty()) {
                    resposta.rawset(Short.toString(id), agora);
                    n++;
                }
            }
            if (n == 0) {
                return true;
            }
            UdpConnection conexao = GameServer.getConnectionFromPlayer(remetente);
            if (conexao != null) {
                GameServer.sendServerCommand(MODULO, PEDIDO, resposta, conexao);
                GoreRede.contarBytes(PEDIDO, resposta);
                respondidos += n;
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    public static boolean respostaDoServidor(Object args) {
        try {
            if (!GameClient.client || !(args instanceof KahluaTable resposta)) {
                return false;
            }
            KahluaTableIterator it = resposta.iterator();
            while (it.advance()) {
                if (!(it.getKey() instanceof String chave) || !(it.getValue() instanceof String estado) || chave.length() > 6
                        || estado.length() > ESTADO_MAXIMO) {
                    GoreRede.invalido("estado_resposta");
                    continue;
                }
                short id;
                try {
                    id = Short.parseShort(chave);
                } catch (NumberFormatException erro) {
                    continue;
                }
                IsoZombie zumbi = GameClient.IDToZombieMap.get(id);
                if (zumbi != null && !zumbi.isDead() && aplicar(zumbi, estado)) {
                    lembrar(zumbi);
                    aplicadosNoCliente++;
                }
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    private static int contar(KahluaTable tabela) {
        int n = 0;
        KahluaTableIterator it = tabela.iterator();
        while (it.advance()) {
            n++;
        }
        return n;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
