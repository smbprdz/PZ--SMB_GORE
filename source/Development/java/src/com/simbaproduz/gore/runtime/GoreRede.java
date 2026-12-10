package com.simbaproduz.gore.runtime;

import java.util.function.BooleanSupplier;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.network.ByteBufferWriter;
import zombie.core.raknet.UdpConnection;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.PacketTypes;
import zombie.network.TableNetworkUtils;

public final class GoreRede {
    static final String MODULO = "SMBGORE";
    static final String ZUMBI = "zumbi";
    static final int[] FILA_DO_GOLPE = {0, 3, 0};
    private static volatile long naFilaDoGolpe;
    private static volatile long entreguesNoSolo;
    private static volatile long enviados;
    static volatile boolean medirBytes;
    private static volatile long bytesEnviados;
    private static final ThreadLocal<java.nio.ByteBuffer> RASCUNHO = ThreadLocal.withInitial(() -> java.nio.ByteBuffer.allocate(65536));
    private static volatile long recebidos;
    private static volatile long recusados;
    static final int PARTES_MAXIMAS = 32;
    static final int TEXTO_MAXIMO = 96;
    static final float COORDENADA_MAXIMA = 1.0e6f;
    private static volatile long invalidos;
    private static volatile String ultimoInvalido = "";

    private GoreRede() {
    }

    static String contagem() {
        return "rede_enviados=" + enviados + " rede_na_fila_do_golpe=" + naFilaDoGolpe + " rede_recebidos=" + recebidos + " rede_solo=" + entreguesNoSolo
                + " rede_recusados=" + recusados + " rede_invalidos=" + invalidos + " rede_bytes=" + bytesEnviados + " rede_medindo=" + medirBytes
                + (ultimoInvalido.isEmpty() ? "" : " rede_ultimo_invalido=" + ultimoInvalido) + " modo=" + (solo() ? "solo" : GameServer.server ? "servidor" : "cliente");
    }

    static boolean invalido(String motivo) {
        invalidos++;
        ultimoInvalido = motivo;
        return false;
    }

    static String ultimoInvalido() {
        return ultimoInvalido;
    }

    static Float numero(KahluaTable t, String chave, float minimo, float maximo) {
        if (!(t.rawget(chave) instanceof Double d) || d.isNaN() || d.isInfinite() || d < minimo || d > maximo) {
            return null;
        }
        return d.floatValue();
    }

    static Float numero(KahluaTable t, String chave, float minimo, float maximo, float padrao) {
        return t.rawget(chave) == null ? Float.valueOf(padrao) : numero(t, chave, minimo, maximo);
    }

    static Integer inteiro(KahluaTable t, String chave, int minimo, int maximo) {
        Float n = numero(t, chave, minimo, maximo);
        return n == null || n != Math.rint(n) ? null : Integer.valueOf(n.intValue());
    }

    static Integer inteiro(KahluaTable t, String chave, int minimo, int maximo, int padrao) {
        return t.rawget(chave) == null ? Integer.valueOf(padrao) : inteiro(t, chave, minimo, maximo);
    }

    static Long semente(KahluaTable t, String chave) {
        if (!(t.rawget(chave) instanceof String s) || s.isEmpty() || s.length() > 20) {
            return null;
        }
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static Long semente(KahluaTable t, String chave, long padrao) {
        return t.rawget(chave) == null ? Long.valueOf(padrao) : semente(t, chave);
    }

    static String texto(KahluaTable t, String chave, int maximo) {
        if (!(t.rawget(chave) instanceof String s) || s.isEmpty() || s.length() > maximo) {
            return null;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == ':' || c == '.' || c == '-'
                    || c == '+' || c == '@' || c == '%' || c == '|' || c == ',')) {
                return null;
            }
        }
        return s;
    }

    static boolean bandeira(KahluaTable t, String chave) {
        Object v = t.rawget(chave);
        return v == null || v instanceof Boolean;
    }

    static boolean solo() {
        return !GameServer.server && !GameClient.client;
    }

    static boolean autoridade() {
        return GameServer.server || !GameClient.client;
    }

    static boolean remoto(IsoZombie zumbi) {
        return !solo() && zumbi != null && zumbi.isRemoteZombie();
    }

    static boolean apresentacao() {
        return GameClient.client || !GameServer.server;
    }

    static boolean espelhar(BooleanSupplier mudanca) {
        return !GameClient.client || mudanca.getAsBoolean();
    }

    static int chave(IsoZombie zumbi) {
        return solo() ? zumbi.getID() : zumbi.getOnlineID();
    }

    static int chave(IsoPlayer jogador) {
        return jogador == null ? 0 : solo() ? jogador.getID() : jogador.getOnlineID();
    }

    static IsoZombie zumbi(KahluaTable tabela) {
        if (tabela == null) {
            return null;
        }
        if (tabela.rawget(ZUMBI) instanceof IsoZombie proprio) {
            return proprio;
        }
        return tabela.rawget("id") instanceof Double id ? zumbi(id.intValue()) : null;
    }

    static IsoZombie zumbi(int chave) {
        return GameClient.client ? GameClient.IDToZombieMap.get((short) chave) : null;
    }

    static KahluaTable tabela(IsoZombie zumbi) {
        KahluaTable tabela = LuaManager.platform.newTable();
        if (zumbi != null) {
            tabela.rawset("id", (double) chave(zumbi));
            if (solo()) {
                tabela.rawset(ZUMBI, zumbi);
            }
        }
        return tabela;
    }

    static void avisarPerto(float x, float y, String comando, KahluaTable aviso) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (GoreEvento.anotar(comando, aviso)) {
                return;
            }
            entregar(x, y, comando, aviso);
        } finally {
            GoreTempo.terminar("rede_aviso", relogioDoGore);
        }
    }

    static void entregar(float x, float y, String comando, KahluaTable aviso) {
        if (GameServer.server) {
            GameServer.sendServerCommandToRelevant(x, y, MODULO, comando, aviso);
            enviados++;
            contarBytes(comando, aviso);
        } else if (solo()) {
            entreguesNoSolo++;
            doServidor(comando, aviso);
        }
    }

    static int tamanho(String comando, KahluaTable aviso) {
        try {
            java.nio.ByteBuffer b = RASCUNHO.get();
            b.clear();
            ByteBufferWriter escritor = new ByteBufferWriter(b);
            escritor.putUTF(MODULO);
            escritor.putUTF(comando);
            if (escritor.putBoolean(aviso != null && !aviso.isEmpty())) {
                TableNetworkUtils.save(aviso, escritor);
            }
            return b.position();
        } catch (Exception erro) {
            return -1;
        }
    }

    static void contarBytes(String comando, KahluaTable aviso) {
        if (!medirBytes) {
            return;
        }
        int n = tamanho(comando, aviso);
        if (n > 0) {
            bytesEnviados += n;
        }
    }

    public static boolean doServidor(Object comando, Object args) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreChave.ligado() || !apresentacao() || !(comando instanceof String nome) || !(args instanceof KahluaTable aviso)) {
                recusados++;
                return false;
            }
            recebidos++;
            return switch (nome) {
                case GoreEvento.COMANDO -> GoreEvento.doServidor(aviso);
                case GoreAtropelo.COMANDO -> GoreAtropelo.noCliente(aviso);
                case GoreApoiado.COMANDO -> GoreApoiado.noCliente(aviso);
                case GoreCorte.AVISO -> GoreCorte.avisoDoServidor(aviso);
                case GoreCorteLivre.AVISO -> GoreCorteLivre.avisoDoServidor(aviso);
                case GoreFeridaVisivel.AVISO -> GoreFeridaVisivel.doServidor(aviso);
                case GoreManchas.AVISO -> GoreManchas.doServidor(aviso);
                case GoreCorteCadaver.AVISO -> GoreCorteCadaver.noCliente(aviso);
                case GoreVivo.PEDIDO -> GoreVivo.respostaDoServidor(aviso);
                case GoreChapeu.AVISO -> GoreChapeu.doServidor(aviso);
                case GoreObjetos.AVISO -> GoreObjetos.doServidor(aviso);
                case GoreVerdade.COMANDO -> GoreVerdade.inteiraDoServidor(aviso);
                default -> false;
            };
        } finally {
            GoreTempo.terminar("rede_do_servidor", relogioDoGore);
        }
    }

    public static boolean doCliente(Object jogador, Object comando, Object args) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreChave.ligado() || !GameServer.server || !(comando instanceof String nome) || !(args instanceof KahluaTable pedido)) {
                recusados++;
                return false;
            }
            recebidos++;
            return switch (nome) {
                case GoreCorte.ACERTO -> GoreCorte.acertoDoCliente(jogador, pedido);
                case GoreAtropelo.COMANDO -> GoreAtropelo.doDono(jogador, pedido);
                case GoreCorteCadaver.PEDIDO -> GoreCorteCadaver.noServidor(jogador, pedido);
                case GoreVerdade.COMANDO -> GoreVerdade.pedidoDoCliente(jogador, pedido);
                case GoreVivo.PEDIDO -> GoreVivo.pedidoDoCliente(jogador, pedido);
                case GoreManchas.POCAS -> GoreManchas.pocasDoCliente(jogador, pedido);
                case GoreChapeu.ORIGEM -> GoreChapeu.origemDoMatador(jogador, pedido);
                case GorePoseViva.PEDIDO -> GorePoseViva.doCliente(jogador, pedido);
                case GorePegada.PEDIDO -> GorePegada.doCliente(jogador, pedido);
                default -> false;
            };
        } finally {
            GoreTempo.terminar("rede_do_cliente", relogioDoGore);
        }
    }

    static void pedirNaFilaDoGolpe(IsoPlayer jogador, String comando, KahluaTable pedido) {
        UdpConnection conexao = GameClient.connection;
        if (!GameClient.client || conexao == null) {
            pedirAoServidor(jogador, comando, pedido);
            return;
        }
        ByteBufferWriter b = conexao.startPacket();
        try {
            PacketTypes.PacketType.ClientCommand.doPacket(b);
            b.putByte(jogador != null ? jogador.playerIndex : -1);
            b.putUTF(MODULO);
            b.putUTF(comando);
            if (b.putBoolean(pedido != null && !pedido.isEmpty())) {
                TableNetworkUtils.save(pedido, b);
            }
            conexao.endPacket(FILA_DO_GOLPE[0], FILA_DO_GOLPE[1], (byte) FILA_DO_GOLPE[2]);
            enviados++;
            naFilaDoGolpe++;
        } catch (Exception erro) {
            conexao.cancelPacket();
            invalido("fila_do_golpe");
        }
    }

    static void pedirAoServidor(IsoPlayer jogador, String comando, KahluaTable pedido) {
        if (GameClient.client) {
            GameClient.instance.sendClientCommand(jogador, MODULO, comando, pedido);
            enviados++;
        } else if (solo()) {
            entreguesNoSolo++;
            if (GoreCorteCadaver.PEDIDO.equals(comando)) {
                GoreCorteCadaver.noServidor(jogador, pedido);
            }
        }
    }
}
