package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.zip.CRC32;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.network.ByteBufferReader;
import zombie.core.network.ByteBufferWriter;
import zombie.core.raknet.UdpConnection;
import zombie.core.skinnedmodel.population.IClothingItemListener;
import zombie.core.skinnedmodel.population.Outfit;
import zombie.core.skinnedmodel.population.OutfitManager;
import zombie.iso.IsoWorld;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.IConnection;
import zombie.network.PacketTypes;
import zombie.network.ServerMap;
import zombie.network.packets.character.ZombieSynchronizationPacket;
import zombie.popman.NetworkZombiePacker;

public final class GoreChegada {
    static final int MAGICA = 0x534D4743;
    static final int VERSAO = 1;
    static final int RODAPE = 12;
    static final int CABECA_DO_BLOCO = 3;
    static final int CABECA_DA_ENTRADA = 11;
    static final int MAIOR_PECA = 4 + 3 + GoreVerdade.PARTES + 3 + GoreVerdade.PARTES + 3;
    static final int MAIOR_PELE = 1 + 3 + GoreVerdade.PARTES + 3 + GoreVerdade.PARTES;
    static final int SANGUE = 1;
    static final int SUJEIRA = 2;
    static final int FUROS = 4;
    static final int SEM_CHAPEU = 0x8000;
    static final long LACUNA_MS = 4500L;
    static final int TETO_POR_PACOTE = 16384;
    static final float PERTO = 30.0f;
    static final int FOLGA_DO_PACOTE = 4096;
    static final long ESPERA_MS = 2000L;
    static final long VALIDADE_DO_PENDENTE_MS = 15000L;
    static final long VOLTA_DO_CLIENTE_MS = 250L;
    static final long FAXINA_MS = 10000L;
    static final long ESQUECER_VISTO_MS = 60000L;
    private static final Map<Long, Conexao> CONEXOES = new ConcurrentHashMap<>();
    private static final ThreadLocal<ByteBuffer> CONFIAVEL = new ThreadLocal<>();
    private static final Map<Short, Chegada> PENDENTES = new ConcurrentHashMap<>();
    private static final Map<IsoZombie, Long> CRIADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> VESTIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> ESPERANDO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> PEDIDAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Object TIQUE = new Object();
    private static volatile Field campoDoExtra;
    private static volatile long ultimaFaxina;
    private static volatile long roupasPendentes;
    private static volatile long roupasRefeitas;
    private static final Map<IsoZombie, Long> PENDENTES_DO_SERVIDOR = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> REFEITAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<IsoZombie> REFEITAS_A_FORCAR = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final IClothingItemListener OUVINTE = GoreChegada::roupaCarregada;
    static volatile Predicate<IsoZombie> prontaDoJogo;
    static volatile Consumer<IsoZombie> vestidaDoJogo;
    private static volatile long geracaoRefeita;
    private static volatile long srvRoupasPendentes;
    private static volatile long srvChegadasSeguras;
    private static volatile long srvChegadasRefeitas;
    private static volatile long srvChegadasRefeitasEnviadas;
    private static volatile long srvChegadasRefeitasForcadas;
    private static volatile long ultimaVolta;
    private static volatile long ultimoVestirUs = -1L;
    private static long tiqueAtual = Long.MIN_VALUE;
    private static long bytesNoTique;
    private static long zumbisNoTique;
    private static volatile long enviadas;
    private static volatile long bytesEnviados;
    private static volatile long maiorEntrada;
    private static volatile long pacotes;
    private static volatile long confiaveis;
    private static volatile long porLacuna;
    private static volatile long porOutroZumbi;
    private static volatile long adiadas;
    private static volatile long maiorFila;
    private static volatile long vestidosNoServidor;
    private static volatile long vestirUs;
    private static volatile long maiorVestirUs;
    private static volatile long semRoupa;
    private static volatile long picoBytesNoTique;
    private static volatile long picoZumbisNoTique;
    private static volatile long maiorBloco;
    private static volatile long blocos;
    private static volatile long invalidos;
    private static volatile long recebidas;
    private static volatile long naVestida;
    private static volatile long naCriacao;
    private static volatile long imediatas;
    private static volatile long depoisDoDesenho;
    private static volatile long iguais;
    private static volatile long diferentes;
    private static volatile long trocadas;
    private static volatile long semEstado;
    private static volatile long pedidas;
    private static volatile long respostas;
    private static volatile long expiradas;
    private static volatile long outraRoupa;
    private static volatile long maiorAtraso;
    private static volatile long maiorDesenhoProprio;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    static final class Conexao {
        final Map<Short, long[]> vistos = new HashMap<>();
        long geracao = geracaoRefeita;
        final List<Fila> fila = new ArrayList<>();
    }

    static final class Fila {
        final IsoZombie zumbi;
        final short id;
        final String motivo;
        final long desde;
        float distancia;

        Fila(IsoZombie zumbi, short id, String motivo, long desde) {
            this.zumbi = zumbi;
            this.id = id;
            this.motivo = motivo;
            this.desde = desde;
        }
    }

    static final class Chegada {
        final short id;
        final int roupa;
        final List<int[]> ops;
        int hash;
        final int bytes;
        final long recebida;
        final String origem;
        final int pecasNoServidor;
        int eventos;

        Chegada(short id, int roupa, List<int[]> ops, int hash, int bytes, long recebida, String origem, int pecasNoServidor) {
            this.id = id;
            this.roupa = roupa;
            this.ops = new ArrayList<>(ops);
            this.hash = hash;
            this.bytes = bytes;
            this.recebida = recebida;
            this.origem = origem;
            this.pecasNoServidor = pecasNoServidor;
        }
    }

    private GoreChegada() {
    }

    static String contagem() {
        return "verdade_chegadas=" + enviadas + " verdade_chegadas_bytes=" + bytesEnviados + " verdade_chegadas_bytes_maior=" + maiorEntrada
                + " verdade_chegadas_pacotes=" + pacotes + " verdade_chegadas_confiaveis=" + confiaveis + " verdade_chegadas_lacuna=" + porLacuna
                + " verdade_chegadas_outro_zumbi=" + porOutroZumbi + " verdade_chegadas_adiadas=" + adiadas + " verdade_chegadas_fila_maior=" + maiorFila
                + " verdade_chegadas_vestidas_no_servidor=" + vestidosNoServidor + " verdade_chegadas_vestir_us=" + vestirUs
                + " verdade_chegadas_vestir_us_maior=" + maiorVestirUs + " verdade_chegadas_sem_roupa=" + semRoupa
                + " verdade_chegadas_pico_tique_bytes=" + picoBytesNoTique + " verdade_chegadas_pico_tique_zumbis=" + picoZumbisNoTique
                + " verdade_chegadas_bloco_maior=" + maiorBloco + " cli_verdade_chegadas=" + recebidas + " cli_verdade_chegadas_blocos=" + blocos
                + " cli_verdade_chegadas_invalidas=" + invalidos + " cli_verdade_chegadas_na_vestida=" + naVestida + " cli_verdade_chegadas_na_criacao="
                + naCriacao + " cli_verdade_chegadas_imediatas=" + imediatas + " cli_verdade_chegadas_depois_do_desenho=" + depoisDoDesenho
                + " cli_verdade_chegadas_iguais=" + iguais + " cli_verdade_chegadas_diferentes=" + diferentes + " cli_verdade_chegadas_pecas_trocadas="
                + trocadas + " cli_verdade_chegadas_sem_estado=" + semEstado + " cli_verdade_chegadas_pedidas=" + pedidas
                + " cli_verdade_chegadas_respostas=" + respostas + " cli_verdade_chegadas_pendentes=" + PENDENTES.size() + " cli_verdade_chegadas_expiradas="
                + expiradas + " cli_verdade_chegadas_outra_roupa=" + outraRoupa + " cli_verdade_chegadas_atraso_ms_maior=" + maiorAtraso
                + " cli_verdade_chegadas_desenho_proprio_ms_maior=" + maiorDesenhoProprio + " cli_verdade_chegadas_roupa_pendente=" + roupasPendentes
                + " verdade_chegadas_roupas_refeitas=" + roupasRefeitas + " srv_verdade_chegadas_roupa_pendente=" + srvRoupasPendentes
                + " srv_verdade_chegadas_seguras=" + srvChegadasSeguras + " srv_verdade_chegadas_refeitas=" + srvChegadasRefeitas
                + " srv_verdade_chegadas_refeitas_enviadas=" + srvChegadasRefeitasEnviadas + " srv_verdade_chegadas_refeitas_forcadas="
                + srvChegadasRefeitasForcadas + " srv_verdade_roupas_esperando="
                + PENDENTES_DO_SERVIDOR.size() + " verdade_chegadas_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " verdade_chegadas_ultima_falha=" + ultimaFalha);
    }

    public static void escrever(Object pacote, Object escritor, Object conexao) {
        ZombieSynchronizationPacket p = (ZombieSynchronizationPacket) pacote;
        ByteBufferWriter b = (ByteBufferWriter) escritor;
        List<IsoZombie> noPacote = null;
        try {
            if (GoreChave.ligado() && GameServer.server && GoreCorte.ativo() && conexao instanceof UdpConnection) {
                noPacote = new ArrayList<>(p.sendQueue);
            }
        } catch (Throwable erro) {
            noPacote = null;
            falhar(erro);
        }
        p.write(b);
        if (noPacote == null) {
            return;
        }
        int inicio = b.bb.position();
        long relogioDoGore = GoreTempo.comecar();
        try {
            anexar(b.bb, (UdpConnection) conexao, noPacote, System.currentTimeMillis(), IsoWorld.instance == null ? -1L : IsoWorld.instance.getFrameNo());
        } catch (Throwable erro) {
            b.bb.position(inicio);
            CONFIAVEL.remove();
            falhar(erro);
        } finally {
            GoreTempo.terminar("chegada_servidor", relogioDoGore);
        }
    }

    public static void enviar(Object tipo, Object conexao) {
        PacketTypes.PacketType t = (PacketTypes.PacketType) tipo;
        ByteBuffer marcado = CONFIAVEL.get();
        CONFIAVEL.remove();
        if (GoreChave.ligado() && t == PacketTypes.PacketType.ZombieSynchronizationUnreliable
                && trocarParaConfiavel(marcado, t.getId(), PacketTypes.PacketType.ZombieSynchronizationReliable.getId())) {
            PacketTypes.PacketType.ZombieSynchronizationReliable.send((IConnection) conexao);
            confiaveis++;
            return;
        }
        t.send((IConnection) conexao);
    }

    static boolean trocarParaConfiavel(ByteBuffer bb, short inseguro, short confiavel) {
        if (bb == null || bb.limit() <= 3 || bb.get(0) != (byte) 134 || bb.getShort(1) != inseguro) {
            return false;
        }
        bb.putShort(1, confiavel);
        return true;
    }

    static void anexar(ByteBuffer bb, UdpConnection conexao, List<IsoZombie> noPacote, long agora, long tique) {
        faxina(agora);
        Conexao estado = CONEXOES.computeIfAbsent(conexao.getConnectedGUID(), guid -> new Conexao());
        for (IsoZombie z : noPacote) {
            marcar(estado, z, agora, z != null && z.getOwner() == conexao);
        }
        if (estado.geracao != geracaoRefeita) {
            refeitasNaFila(estado, agora);
        }
        List<Fila> fila = estado.fila;
        fila.removeIf(f -> f.zumbi.getOnlineID() != f.id || f.zumbi.isDead() || ServerMap.instance == null
                || ServerMap.instance.zombieMap.get(f.id) != f.zumbi);
        if (fila.isEmpty()) {
            return;
        }
        for (Fila f : fila) {
            f.distancia = distancia(conexao, f.zumbi);
        }
        fila.sort((a, b) -> Float.compare(a.distancia, b.distancia));
        int vanilla = bb.position();
        List<byte[]> entradas = new ArrayList<>();
        int usados = 0;
        int cabe = bb.remaining() - FOLGA_DO_PACOTE - RODAPE - CABECA_DO_BLOCO;
        List<Fila> foram = new ArrayList<>();
        for (Fila f : fila) {
            if (!cabeMais(usados, 0, f.distancia, TETO_POR_PACOTE, PERTO, cabe)) {
                break;
            }
            ultimoVestirUs = -1L;
            byte[] e = entrada(f.zumbi);
            long vestirEmUs = ultimoVestirUs;
            if (e == null) {
                foram.add(f);
                continue;
            }
            if (!cabeMais(usados, e.length, f.distancia, TETO_POR_PACOTE, PERTO, cabe) || entradas.size() >= 65535) {
                break;
            }
            entradas.add(e);
            foram.add(f);
            usados += e.length;
            maiorEntrada = Math.max(maiorEntrada, e.length);
            if ("lacuna".equals(f.motivo)) {
                porLacuna++;
            } else if ("outro_zumbi".equals(f.motivo)) {
                porOutroZumbi++;
            } else if ("refeita".equals(f.motivo)) {
                srvChegadasRefeitasEnviadas++;
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_verdade_chegada", "z=" + f.id + "|con=" + conexao.getConnectedGUID() + "|bytes=" + e.length + "|motivo=" + f.motivo
                        + "|distancia=" + GoreRegistro.num(f.distancia) + "|adiada_ms=" + (agora - f.desde) + "|vestir_us=" + vestirEmUs + "|pecas="
                        + (e[CABECA_DA_ENTRADA - 2] & 0xFF) + "|hash=" + GoreVerdade.letras(hashDaEntrada(e), GoreVerdade.LETRAS_DO_HASH));
            }
        }
        fila.removeAll(foram);
        if (!fila.isEmpty()) {
            adiadas += fila.size();
            maiorFila = Math.max(maiorFila, fila.size());
            forcarProximoEnvio(conexao);
        }
        if (entradas.isEmpty()) {
            return;
        }
        int escritos = escreverBloco(bb, entradas);
        CONFIAVEL.set(bb);
        pacotes++;
        enviadas += entradas.size();
        bytesEnviados += escritos;
        maiorBloco = Math.max(maiorBloco, escritos);
        contarNoTique(tique, escritos, entradas.size());
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_verdade_chegada_pacote", "con=" + conexao.getConnectedGUID() + "|zumbis=" + entradas.size() + "|bytes=" + escritos
                    + "|vanilla_bytes=" + vanilla + "|no_pacote=" + noPacote.size() + "|fila=" + fila.size());
        }
    }

    static void marcar(Conexao estado, IsoZombie z, long agora, boolean simulaEle) {
        if (z == null || z.getOnlineID() == -1) {
            return;
        }
        short id = z.getOnlineID();
        long identidade = identidade(z);
        long[] visto = estado.vistos.get(id);
        String motivo = visto == null ? "primeira" : visto[1] != identidade ? "outro_zumbi" : agora - visto[0] > LACUNA_MS && !simulaEle ? "lacuna" : null;
        if (visto == null) {
            estado.vistos.put(id, new long[] {agora, identidade});
        } else {
            visto[0] = agora;
            visto[1] = identidade;
        }
        if (motivo == null || z.isDead()) {
            return;
        }
        for (Fila f : estado.fila) {
            if (f.zumbi == z) {
                return;
            }
        }
        estado.fila.add(new Fila(z, id, motivo, agora));
    }

    static long identidade(IsoZombie z) {
        return (long) System.identityHashCode(z) << 32 ^ (z.getPersistentOutfitID() & ~SEM_CHAPEU) & 0xFFFFFFFFL;
    }

    static boolean cabeMais(int usados, int tamanho, float distancia, int teto, float perto, int cabe) {
        return !(usados >= teto && distancia > perto) && usados + tamanho <= cabe;
    }

    static byte[] entrada(IsoZombie z) {
        if (!z.isPersistentOutfitInit() && z.getPersistentOutfitID() == 0) {
            semRoupa++;
            return null;
        }
        GoreVerdade.Estado e = verdadeDoServidor(z);
        if (GameServer.server && z.isPersistentOutfitInit() && !vestidoDeFato(z)) {
            srvChegadasSeguras++;
            return null;
        }
        return codificar(z.getOnlineID(), z.getPersistentOutfitID(), e);
    }

    static GoreVerdade.Estado verdadeDoServidor(IsoZombie z) {
        if (GameServer.server && !z.isPersistentOutfitInit() && z.getPersistentOutfitID() != 0 && !z.isReanimatedPlayer() && !z.wasFakeDead()) {
            long antes = System.nanoTime();
            z.dressInPersistentOutfitID(z.getPersistentOutfitID());
            long us = (System.nanoTime() - antes) / 1000L;
            ultimoVestirUs = us;
            vestidosNoServidor++;
            vestirUs += us;
            maiorVestirUs = Math.max(maiorVestirUs, us);
        }
        if (GameServer.server && z.isPersistentOutfitInit() && !vestidoDeFato(z)) {
            segurarNoServidor(z);
            if (!vestidoDeFato(z)) {
                return GoreVerdade.ler(z);
            }
        }
        GoreRastejo.naChegada(z);
        GoreVerdade.Estado e = GoreVerdade.ler(z);
        GoreVerdade.baseDaChegada(z, e);
        return e;
    }

    static float distancia(UdpConnection conexao, IsoZombie z) {
        float melhor = Float.MAX_VALUE;
        for (IsoPlayer p : conexao.players) {
            if (p != null) {
                melhor = Math.min(melhor, (float) Math.hypot(p.getX() - z.getX(), p.getY() - z.getY()));
            }
        }
        return melhor;
    }

    static void contarNoTique(long tique, int bytes, int zumbis) {
        synchronized (TIQUE) {
            if (tique != tiqueAtual) {
                tiqueAtual = tique;
                bytesNoTique = 0L;
                zumbisNoTique = 0L;
            }
            bytesNoTique += bytes;
            zumbisNoTique += zumbis;
            picoBytesNoTique = Math.max(picoBytesNoTique, bytesNoTique);
            picoZumbisNoTique = Math.max(picoZumbisNoTique, zumbisNoTique);
        }
    }

    static void forcarProximoEnvio(UdpConnection conexao) {
        try {
            Field f = campoDoExtra;
            if (f == null) {
                f = NetworkZombiePacker.class.getDeclaredField("extraUpdate");
                f.setAccessible(true);
                campoDoExtra = f;
            }
            @SuppressWarnings("unchecked")
            Set<Object> extra = (Set<Object>) f.get(NetworkZombiePacker.getInstance());
            extra.add(conexao);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void faxina(long agora) {
        if (agora - ultimaFaxina < FAXINA_MS) {
            return;
        }
        ultimaFaxina = agora;
        if (GameServer.udpEngine != null) {
            Set<Long> vivas = new HashSet<>();
            for (UdpConnection c : GameServer.udpEngine.connections) {
                if (c != null) {
                    vivas.add(c.getConnectedGUID());
                }
            }
            CONEXOES.keySet().retainAll(vivas);
        }
        for (Conexao c : CONEXOES.values()) {
            c.vistos.values().removeIf(v -> agora - v[0] > ESQUECER_VISTO_MS);
        }
    }

    static int mascara(byte[] valores) {
        int m = 0;
        for (int p = 0; p < GoreVerdade.PARTES; p++) {
            if (valores[p] != 0) {
                m |= 1 << p;
            }
        }
        return m;
    }

    static int mascara(boolean[] furos) {
        int m = 0;
        for (int p = 0; p < GoreVerdade.PARTES; p++) {
            if (furos[p]) {
                m |= 1 << p;
            }
        }
        return m;
    }

    static void tres(ByteBuffer s, int valor) {
        s.put((byte) (valor >>> 16));
        s.put((byte) (valor >>> 8));
        s.put((byte) valor);
    }

    static int tres(ByteBuffer d) {
        return (d.get() & 0xFF) << 16 | (d.get() & 0xFF) << 8 | d.get() & 0xFF;
    }

    static void valores(ByteBuffer s, int m, byte[] valores) {
        tres(s, m);
        for (int p = 0; p < GoreVerdade.PARTES; p++) {
            if ((m & 1 << p) != 0) {
                s.put(valores[p]);
            }
        }
    }

    static byte[] codificar(short id, int roupa, GoreVerdade.Estado e) {
        int pecas = Math.min(e.pecas(), 255);
        ByteBuffer s = ByteBuffer.allocate(CABECA_DA_ENTRADA + pecas * MAIOR_PECA + MAIOR_PELE).order(ByteOrder.BIG_ENDIAN);
        s.putShort(id);
        s.putInt(roupa);
        tres(s, GoreVerdade.hash(e));
        s.put((byte) pecas);
        int lugar = s.position();
        s.put((byte) 0);
        int k = 0;
        for (int i = 0; i < pecas; i++) {
            int sangue = mascara(e.sangue[i]);
            int sujeira = mascara(e.sujeira[i]);
            int furos = mascara(e.furos[i]);
            if (sangue == 0 && sujeira == 0 && furos == 0) {
                continue;
            }
            s.put((byte) i);
            s.putShort((short) GoreVerdade.conferencia(e.tipos[i]));
            s.put((byte) ((sangue != 0 ? SANGUE : 0) | (sujeira != 0 ? SUJEIRA : 0) | (furos != 0 ? FUROS : 0)));
            if (sangue != 0) {
                valores(s, sangue, e.sangue[i]);
            }
            if (sujeira != 0) {
                valores(s, sujeira, e.sujeira[i]);
            }
            if (furos != 0) {
                tres(s, furos);
            }
            k++;
        }
        s.put(lugar, (byte) k);
        int sangue = mascara(e.pele);
        int sujeira = mascara(e.peleSujeira);
        s.put((byte) ((sangue != 0 ? SANGUE : 0) | (sujeira != 0 ? SUJEIRA : 0)));
        if (sangue != 0) {
            valores(s, sangue, e.pele);
        }
        if (sujeira != 0) {
            valores(s, sujeira, e.peleSujeira);
        }
        byte[] pronta = new byte[s.position()];
        s.flip();
        s.get(pronta);
        return pronta;
    }

    static int hashDaEntrada(byte[] e) {
        return (e[6] & 0xFF) << 16 | (e[7] & 0xFF) << 8 | e[8] & 0xFF;
    }

    static boolean lerValores(ByteBuffer d, List<int[]> ops, int alvo, int conferida, int base) {
        int m = tres(d);
        if (m == 0 || m >>> GoreVerdade.PARTES != 0) {
            return false;
        }
        for (int p = 0; p < GoreVerdade.PARTES; p++) {
            if ((m & 1 << p) != 0) {
                ops.add(new int[] {alvo, conferida, p, base + (d.get() & 0xFF)});
            }
        }
        return true;
    }

    static Chegada lerEntrada(ByteBuffer d, long agora, String origem) {
        int inicio = d.position();
        short id = d.getShort();
        int roupa = d.getInt();
        int hash = tres(d);
        int pecasNoServidor = d.get() & 0xFF;
        int k = d.get() & 0xFF;
        if (k > pecasNoServidor) {
            return null;
        }
        List<int[]> ops = new ArrayList<>();
        int anterior = -1;
        for (int j = 0; j < k; j++) {
            int i = d.get() & 0xFF;
            int conferida = d.getShort() & 0xFFFF;
            int bandeiras = d.get() & 0xFF;
            if (i <= anterior || i >= pecasNoServidor || conferida > 4095 || bandeiras == 0 || (bandeiras & ~(SANGUE | SUJEIRA | FUROS)) != 0) {
                return null;
            }
            anterior = i;
            ops.add(new int[] {i, conferida, GoreVerdade.CABECALHO, GoreVerdade.CABECALHO});
            if ((bandeiras & SANGUE) != 0 && !lerValores(d, ops, i, conferida, 0)) {
                return null;
            }
            if ((bandeiras & SUJEIRA) != 0 && !lerValores(d, ops, i, conferida, GoreVerdade.SUJEIRA)) {
                return null;
            }
            if ((bandeiras & FUROS) != 0) {
                int m = tres(d);
                if (m == 0 || m >>> GoreVerdade.PARTES != 0) {
                    return null;
                }
                for (int p = 0; p < GoreVerdade.PARTES; p++) {
                    if ((m & 1 << p) != 0) {
                        ops.add(new int[] {i, conferida, p, GoreVerdade.FURO});
                    }
                }
            }
        }
        int bandeiras = d.get() & 0xFF;
        if ((bandeiras & ~(SANGUE | SUJEIRA)) != 0) {
            return null;
        }
        ops.add(new int[] {GoreVerdade.PELE, -1, GoreVerdade.CABECALHO, GoreVerdade.CABECALHO});
        if ((bandeiras & SANGUE) != 0 && !lerValores(d, ops, GoreVerdade.PELE, -1, 0)) {
            return null;
        }
        if ((bandeiras & SUJEIRA) != 0 && !lerValores(d, ops, GoreVerdade.PELE, -1, GoreVerdade.SUJEIRA)) {
            return null;
        }
        return new Chegada(id, roupa, ops, hash, d.position() - inicio, agora, origem, pecasNoServidor);
    }

    static int escreverBloco(ByteBuffer bb, List<byte[]> entradas) {
        ByteBuffer s = bb.duplicate().order(ByteOrder.BIG_ENDIAN);
        int inicio = s.position();
        s.put((byte) VERSAO);
        s.putShort((short) entradas.size());
        for (byte[] e : entradas) {
            s.put(e);
        }
        int fim = s.position();
        CRC32 crc = new CRC32();
        ByteBuffer corpo = s.duplicate();
        corpo.position(inicio);
        corpo.limit(fim);
        crc.update(corpo);
        s.putInt((int) crc.getValue());
        s.putInt(fim - inicio);
        s.putInt(MAGICA);
        bb.position(s.position());
        return s.position() - inicio;
    }

    static List<Chegada> lerBloco(ByteBuffer original, int minimo, long agora, String origem) {
        ByteBuffer bb = original.duplicate().order(ByteOrder.BIG_ENDIAN);
        int fim = bb.limit();
        if (fim - minimo < RODAPE + CABECA_DO_BLOCO || bb.getInt(fim - 4) != MAGICA) {
            return null;
        }
        int tamanho = bb.getInt(fim - 8);
        int inicio = fim - RODAPE - tamanho;
        if (tamanho < CABECA_DO_BLOCO || inicio < minimo) {
            invalidos++;
            return List.of();
        }
        ByteBuffer corpo = bb.duplicate().order(ByteOrder.BIG_ENDIAN);
        corpo.position(inicio);
        corpo.limit(inicio + tamanho);
        CRC32 crc = new CRC32();
        crc.update(corpo.duplicate());
        if ((int) crc.getValue() != bb.getInt(fim - RODAPE)) {
            invalidos++;
            return List.of();
        }
        try {
            if (corpo.get() != VERSAO) {
                invalidos++;
                return List.of();
            }
            int n = corpo.getShort() & 0xFFFF;
            List<Chegada> lidas = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                Chegada c = lerEntrada(corpo, agora, origem);
                if (c == null) {
                    invalidos++;
                    return List.of();
                }
                lidas.add(c);
            }
            if (corpo.hasRemaining()) {
                invalidos++;
                return List.of();
            }
            return lidas;
        } catch (BufferUnderflowException | IndexOutOfBoundsException erro) {
            invalidos++;
            return List.of();
        }
    }

    public static void daRede(Object leitor) {
        if (!GoreChave.ligado() || !GameClient.client || !GoreCorte.ativo() || !(leitor instanceof ByteBufferReader r)) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        try {
            List<Chegada> lidas = lerBloco(r.bb, r.bb.position(), System.currentTimeMillis(), "pacote");
            if (lidas == null) {
                return;
            }
            blocos++;
            for (Chegada c : lidas) {
                chegou(c);
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("chegada_cliente", relogioDoGore);
        }
    }

    static void chegou(Chegada c) {
        recebidas++;
        IsoZombie z = GameClient.IDToZombieMap.get(c.id);
        if (z != null && z.getOnlineID() == c.id && vestidoDeFato(z)) {
            PENDENTES.remove(c.id);
            aplicar(z, c, "imediata");
            return;
        }
        PENDENTES.put(c.id, c);
    }

    public static void criado(Object objeto) {
        if (!GoreChave.ligado() || !GameClient.client || !(objeto instanceof IsoZombie z)) {
            return;
        }
        try {
            long agora = System.currentTimeMillis();
            CRIADOS.put(z, agora);
            VESTIDOS.remove(z);
            PEDIDAS.remove(z);
            Chegada c = PENDENTES.get(z.getOnlineID());
            if (c == null) {
                ESPERANDO.put(z, agora);
                return;
            }
            ESPERANDO.remove(z);
            if (vestidoDeFato(z)) {
                PENDENTES.remove(z.getOnlineID());
                aplicar(z, c, "criacao");
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void vestido(Object objeto) {
        if (!GoreChave.ligado() || !GameClient.client || !(objeto instanceof IsoZombie z)) {
            return;
        }
        try {
            short id = z.getOnlineID();
            if (id == -1 || GameClient.IDToZombieMap.get(id) != z) {
                return;
            }
            if (!vestidoDeFato(z)) {
                roupasPendentes++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_verdade_chegada_roupa_pendente", "z=" + id + "|roupa=" + z.pendingOutfitName + "|estado="
                            + (PENDENTES.containsKey(id) ? "guardado" : "sem_estado"));
                }
                return;
            }
            long agora = System.currentTimeMillis();
            VESTIDOS.putIfAbsent(z, agora);
            Chegada c = PENDENTES.remove(id);
            if (c != null) {
                aplicar(z, c, "vestida");
                return;
            }
            if (ESPERANDO.remove(z) != null) {
                semEstado++;
                anotarSemEstado(z, "vestida", agora);
                pedirChegada(z, "chegada_vestida_sem_estado");
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void segurarNoServidor(IsoZombie z) {
        boolean nova = PENDENTES_DO_SERVIDOR.put(z, System.currentTimeMillis()) == null;
        if (nova) {
            srvRoupasPendentes++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_verdade_chegada_roupa_pendente", "z=" + z.getOnlineID() + "|roupa=" + z.pendingOutfitName + "|estado=segurada");
            }
        }
        if (OutfitManager.instance != null) {
            OutfitManager.instance.addClothingItemListener(OUVINTE);
        }
        if (nova) {
            try {
                completarRoupa(z, false);
            } catch (Throwable erro) {
                falhar(erro);
            }
        }
    }

    static void roupaCarregada(String guid) {
        if (!GameServer.server || PENDENTES_DO_SERVIDOR.isEmpty()) {
            return;
        }
        List<IsoZombie> lista;
        synchronized (PENDENTES_DO_SERVIDOR) {
            lista = new ArrayList<>(PENDENTES_DO_SERVIDOR.keySet());
        }
        for (IsoZombie z : lista) {
            try {
                completarRoupa(z, true);
            } catch (Throwable erro) {
                falhar(erro);
            }
        }
    }

    static boolean roupaPronta(IsoZombie z, String nome) {
        Predicate<IsoZombie> teste = prontaDoJogo;
        if (teste != null) {
            return teste.test(z);
        }
        Outfit fonte = z.isFemale() ? OutfitManager.instance.FindFemaleOutfit(nome) : OutfitManager.instance.FindMaleOutfit(nome);
        return fonte != null && !fonte.isEmpty();
    }

    static boolean completarRoupa(IsoZombie z, boolean reenviar) {
        if (!z.isPersistentOutfitInit() || vestidoDeFato(z)) {
            PENDENTES_DO_SERVIDOR.remove(z);
            return true;
        }
        String nome = z.pendingOutfitName;
        if (!roupaPronta(z, nome)) {
            return false;
        }
        Consumer<IsoZombie> vestida = vestidaDoJogo;
        if (vestida != null) {
            vestida.accept(z);
        } else {
            vestirPendente(z, nome);
        }
        if (nome.equals(z.pendingOutfitName)) {
            z.pendingOutfitName = null;
        }
        if (!vestidoDeFato(z)) {
            return false;
        }
        roupaRefeitaNoServidor(z, nome, reenviar);
        return true;
    }

    static void roupaRefeitaNoServidor(IsoZombie z, String nome, boolean reenviar) {
        PENDENTES_DO_SERVIDOR.remove(z);
        GoreVerdade.zerarBase(z);
        if (reenviar) {
            synchronized (REFEITAS) {
                long g = geracaoRefeita + 1L;
                REFEITAS.put(z, g);
                geracaoRefeita = g;
            }
            REFEITAS_A_FORCAR.add(z);
        }
        srvChegadasRefeitas++;
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_verdade_chegada_refeita", "z=" + z.getOnlineID() + "|roupa=" + nome + "|pecas=" + z.getItemVisuals().size()
                    + "|base=zerada|reenvio=" + reenviar + "|geracao=" + geracaoRefeita);
        }
    }

    static void refeitasNaFila(Conexao estado, long agora) {
        long ate = geracaoRefeita;
        long desde = estado.geracao;
        estado.geracao = ate;
        List<IsoZombie> lista = new ArrayList<>();
        synchronized (REFEITAS) {
            for (Map.Entry<IsoZombie, Long> r : REFEITAS.entrySet()) {
                if (r.getValue() > desde && r.getValue() <= ate) {
                    lista.add(r.getKey());
                }
            }
        }
        for (IsoZombie z : lista) {
            short id = z.getOnlineID();
            if (id == -1 || z.isDead() || !estado.vistos.containsKey(id)) {
                continue;
            }
            boolean naFila = false;
            for (Fila f : estado.fila) {
                if (f.zumbi == z) {
                    naFila = true;
                    break;
                }
            }
            if (!naFila) {
                estado.vistos.put(id, new long[] {agora, identidade(z)});
                estado.fila.add(new Fila(z, id, "refeita", agora));
            }
        }
    }

    static void tiqueServidor() {
        if (!GameServer.server || REFEITAS_A_FORCAR.isEmpty() || GameServer.udpEngine == null) {
            return;
        }
        forcarRefeitas(GameServer.udpEngine.connections);
    }

    static void forcarRefeitas(Iterable<UdpConnection> conexoes) {
        List<IsoZombie> lista;
        synchronized (REFEITAS_A_FORCAR) {
            lista = new ArrayList<>(REFEITAS_A_FORCAR);
            REFEITAS_A_FORCAR.clear();
        }
        for (UdpConnection c : conexoes) {
            Conexao estado = c == null ? null : CONEXOES.get(c.getConnectedGUID());
            for (IsoZombie z : lista) {
                if (viuOZumbi(estado, z)) {
                    forcarProximoEnvio(c);
                    srvChegadasRefeitasForcadas++;
                    break;
                }
            }
        }
    }

    static boolean viuOZumbi(Conexao estado, IsoZombie z) {
        return estado != null && z != null && z.getOnlineID() != -1 && estado.vistos.containsKey(z.getOnlineID());
    }

    static Conexao conexao(long guid) {
        return CONEXOES.computeIfAbsent(guid, g -> new Conexao());
    }

    static int refeitasAForcar() {
        return REFEITAS_A_FORCAR.size();
    }

    static boolean vestidoDeFato(IsoZombie z) {
        return z.isPersistentOutfitInit() && (z.pendingOutfitName == null || z.pendingOutfitName.isEmpty());
    }

    public static void vestirPendente(Object objeto, String nome) {
        if (!(objeto instanceof IsoZombie z)) {
            return;
        }
        if (!GoreCorte.ativo() || !z.isPersistentOutfitInit() || z.getPersistentOutfitID() == 0) {
            z.dressInNamedOutfit(nome);
            return;
        }
        roupasRefeitas++;
        z.pendingOutfitName = null;
        z.dressInPersistentOutfitID(z.getPersistentOutfitID());
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar(GameServer.server ? "srv_roupa_pendente_refeita" : "cli_roupa_pendente_refeita", "z=" + z.getOnlineID() + "|roupa=" + nome
                    + "|pecas=" + z.getItemVisuals().size() + "|chegada=" + (PENDENTES.containsKey(z.getOnlineID()) ? "guardada" : "-"));
        }
    }

    static boolean mesmaRoupa(int a, int b) {
        return (a & ~SEM_CHAPEU) == (b & ~SEM_CHAPEU);
    }

    static void aplicar(IsoZombie z, Chegada c, String quando) {
        long agora = System.currentTimeMillis();
        ESPERANDO.remove(z);
        PEDIDAS.remove(z);
        if (!mesmaRoupa(z.getPersistentOutfitID(), c.roupa)) {
            outraRoupa++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_verdade_chegada", "z=" + c.id + "|origem=" + c.origem + "|quando=" + quando + "|bytes=" + c.bytes
                        + "|resultado=outra_roupa|roupa=" + z.getPersistentOutfitID() + "|roupa_servidor=" + c.roupa);
            }
            return;
        }
        boolean desenhado = z.hasActiveModel();
        GoreVerdade.Estado antes = GoreVerdade.ler(z);
        int[] feito;
        synchronized (c) {
            feito = GoreVerdade.aplicar(c.ops, z, true);
        }
        GoreVivo.pernaNoCliente(z);
        GoreVerdade.Estado depois = GoreVerdade.ler(z);
        int local = GoreVerdade.hash(depois);
        boolean igual = local == c.hash;
        switch (quando) {
            case "vestida" -> naVestida++;
            case "criacao" -> naCriacao++;
            default -> imediatas++;
        }
        if (desenhado) {
            depoisDoDesenho++;
        }
        if (igual) {
            iguais++;
        } else {
            diferentes++;
        }
        trocadas += feito[1];
        Long criadoEm = CRIADOS.get(z);
        Long vestidoEm = VESTIDOS.get(z);
        long atraso = criadoEm == null ? -1L : agora - criadoEm;
        long proprio = !desenhado || vestidoEm == null ? 0L : agora - vestidoEm;
        maiorAtraso = Math.max(maiorAtraso, atraso);
        maiorDesenhoProprio = Math.max(maiorDesenhoProprio, proprio);
        if (GoreRegistro.ligado()) {
            Set<Integer> partes = new TreeSet<>();
            int[] campos = GoreVerdade.diferencas(antes, depois, partes);
            GoreRegistro.anotar("cli_verdade_chegada", "z=" + c.id + "|origem=" + c.origem + "|quando=" + quando + "|bytes=" + c.bytes + "|atraso_ms=" + atraso
                    + "|espera_ms=" + (agora - c.recebida) + "|desenho_proprio_ms=" + proprio + "|distancia=" + distanciaAoJogador(z) + "|desenhado_antes="
                    + (desenhado ? "sim" : "nao") + "|pecas=" + depois.pecas() + "|pecas_servidor=" + c.pecasNoServidor + "|trocadas=" + feito[1] + "|mudou="
                    + (feito[2] > 0) + "|roupa_sangue=" + campos[0] + "|furos=" + campos[1] + "|pele_sangue=" + campos[2] + "|roupa_sujeira=" + campos[3]
                    + "|pele_sujeira=" + campos[4] + "|partes=" + GoreVerdade.nomesDasPartes(partes) + "|eventos=" + c.eventos + "|hash="
                    + GoreVerdade.letras(c.hash, GoreVerdade.LETRAS_DO_HASH) + "|local=" + GoreVerdade.letras(local, GoreVerdade.LETRAS_DO_HASH) + "|resultado="
                    + (igual ? "igual" : "diferente"));
        }
        if (!igual && feito[1] == 0) {
            GoreVerdade.pedir(z, "chegada_hash");
        }
    }

    static String distanciaAoJogador(IsoZombie z) {
        IsoPlayer jogador = IsoPlayer.getInstance();
        return jogador == null ? "-1" : GoreRegistro.num((float) Math.hypot(z.getX() - jogador.getX(), z.getY() - jogador.getY()));
    }

    static void anotarSemEstado(IsoZombie z, String quando, long agora) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        Long criadoEm = CRIADOS.get(z);
        GoreRegistro.anotar("cli_verdade_chegada_sem_estado", "z=" + z.getOnlineID() + "|quando=" + quando + "|atraso_ms=" + (criadoEm == null ? -1L
                : agora - criadoEm) + "|distancia=" + distanciaAoJogador(z) + "|desenhado=" + (z.hasActiveModel() ? "sim" : "nao"));
    }

    static void pedirChegada(IsoZombie z, String motivo) {
        if (GoreVerdade.pedir(z, motivo)) {
            pedidas++;
            PEDIDAS.put(z, System.currentTimeMillis());
        }
    }

    static boolean respostaComoChegada(IsoZombie z, List<int[]> ops, int hash, int bytes) {
        if (!GameClient.client || z == null || z.isDead()) {
            return false;
        }
        Chegada c = new Chegada(z.getOnlineID(), z.getPersistentOutfitID(), ops, hash, bytes, System.currentTimeMillis(), "pedido", -1);
        if (!vestidoDeFato(z)) {
            respostas++;
            ESPERANDO.remove(z);
            PEDIDAS.remove(z);
            PENDENTES.put(c.id, c);
            return true;
        }
        if (PEDIDAS.remove(z) != null) {
            respostas++;
            aplicar(z, c, "resposta");
            return true;
        }
        return false;
    }

    static boolean eventoNoPendente(IsoZombie z, List<int[]> ops, boolean inteiro, int hash) {
        if (!GameClient.client || z == null || vestidoDeFato(z)) {
            return false;
        }
        Chegada c = PENDENTES.get(z.getOnlineID());
        if (c == null) {
            return false;
        }
        synchronized (c) {
            if (inteiro) {
                c.ops.clear();
            }
            c.ops.addAll(ops);
            c.hash = hash;
            c.eventos++;
        }
        return true;
    }

    static void quadro() {
        if (!GameClient.client || !GoreCorte.ativo()) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (agora - ultimaVolta < VOLTA_DO_CLIENTE_MS) {
            return;
        }
        ultimaVolta = agora;
        try {
            List<IsoZombie> atrasados = new ArrayList<>();
            synchronized (ESPERANDO) {
                Iterator<Map.Entry<IsoZombie, Long>> it = ESPERANDO.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<IsoZombie, Long> e = it.next();
                    if (agora - e.getValue() >= ESPERA_MS) {
                        atrasados.add(e.getKey());
                        it.remove();
                    }
                }
            }
            for (IsoZombie z : atrasados) {
                if (z == null || z.isDead() || GameClient.IDToZombieMap.get(z.getOnlineID()) != z || PENDENTES.containsKey(z.getOnlineID())) {
                    continue;
                }
                semEstado++;
                anotarSemEstado(z, "espera", agora);
                pedirChegada(z, "chegada_espera");
            }
            PENDENTES.entrySet().removeIf(e -> {
                boolean velho = agora - e.getValue().recebida > VALIDADE_DO_PENDENTE_MS && GameClient.IDToZombieMap.get(e.getKey()) == null;
                if (velho) {
                    expiradas++;
                }
                return velho;
            });
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean pendente(short id) {
        return PENDENTES.containsKey(id);
    }

    static void esquecer(IsoZombie z) {
        CRIADOS.remove(z);
        VESTIDOS.remove(z);
        ESPERANDO.remove(z);
        PEDIDAS.remove(z);
    }

    static void zerarCliente() {
        PENDENTES.clear();
        CRIADOS.clear();
        VESTIDOS.clear();
        ESPERANDO.clear();
        PEDIDAS.clear();
    }

    static void zerarServidor() {
        CONEXOES.clear();
        PENDENTES_DO_SERVIDOR.clear();
        REFEITAS.clear();
        REFEITAS_A_FORCAR.clear();
        CONFIAVEL.remove();
        synchronized (TIQUE) {
            tiqueAtual = Long.MIN_VALUE;
            bytesNoTique = 0L;
            zumbisNoTique = 0L;
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
