package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;

public final class GoreApoiado {
    static final String COMANDO = "apoiado";
    static final String VARIAVEL = "smbGoreApoiado";
    static final String VARIAVEL_DA_FASE = "smbGoreApoiadoFase";
    static final String SOBE = "sobe";
    static final String LACO = "laco";
    static final String DESCE = "desce";
    static final long SUBIDA_MS = 800L;
    static final long DESCIDA_MS = 800L;
    static final float PERTO = 1.6f;
    static final float LONGE = 8.0f;
    static final float PARADO = 0.25f;
    static final long PARADO_MS = 800L;
    static final float ANDOU = 1.5f;
    static final long ESPERA_MS = 3000L;
    static final long PASSO_MS = 100L;
    static final long REFRESCO_MS = 2000L;
    static final long VALIDADE_MS = 5000L;
    static final long FAIXA_MS = 500L;
    static final int SEQ_MAXIMA = 16000000;
    static final Set<String> ESTADOS = Set.of("idle", "walktoward", "walktoward-network", "pathfind", "turn");
    static final String ENTRA = "entra";
    static final String SEGUE = "segue";
    static final String SAI = "sai:";
    static final String FORA = "fora:";
    static final Map<IsoZombie, Episodio> EPISODIOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoPlayer, Amostra> ALVOS = Collections.synchronizedMap(new WeakHashMap<>());
    static final Map<IsoZombie, NoCliente> NO_CLIENTE = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long proximaDecisao;
    private static volatile long entradas;
    private static volatile long saidas;
    private static volatile long refrescos;
    private static volatile long enviados;
    private static volatile long recebidos;
    private static volatile long velhos;
    private static volatile long semZumbi;
    private static volatile long validades;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreApoiado() {
    }

    static final class Episodio {
        boolean apoiado;
        int seq;
        int alvo = -1;
        float refX;
        float refY;
        long desde;
        long enviado;
        long saiu = Long.MIN_VALUE / 4;
    }

    static final class Amostra {
        float x;
        float y;
        long desde;
    }

    static final class NoCliente {
        int seq = -1;
        boolean apoiado;
        String fase;
        long faseDesde;
        long visto;
        String aplicada;
        long faixa;
    }

    static String regra(boolean apoiado, boolean elegivel, boolean temAlvo, float distancia, long paradoHa, float andou, long desdeASaida) {
        if (apoiado) {
            if (!elegivel) {
                return SAI + "estado";
            }
            if (!temAlvo) {
                return SAI + "sem_alvo";
            }
            if (distancia < PERTO) {
                return SAI + "perto";
            }
            if (distancia > LONGE) {
                return SAI + "longe";
            }
            if (andou > ANDOU) {
                return SAI + "andou";
            }
            return SEGUE;
        }
        if (!elegivel) {
            return FORA + "estado";
        }
        if (!temAlvo) {
            return FORA + "sem_alvo";
        }
        if (desdeASaida < ESPERA_MS) {
            return FORA + "espera";
        }
        if (distancia < PERTO) {
            return FORA + "perto";
        }
        if (distancia > LONGE) {
            return FORA + "longe";
        }
        if (paradoHa < PARADO_MS) {
            return FORA + "alvo_andando";
        }
        return ENTRA;
    }

    static boolean aceitaEstado(String estado) {
        return estado != null && ESTADOS.contains(estado);
    }

    static String fase(String fase, long desde, long agora) {
        if (SOBE.equals(fase) && agora - desde >= SUBIDA_MS) {
            return LACO;
        }
        if (DESCE.equals(fase) && agora - desde >= DESCIDA_MS) {
            return null;
        }
        return fase;
    }

    static Amostra amostrar(Amostra a, float x, float y, long agora) {
        if (a == null) {
            a = new Amostra();
            a.x = x;
            a.y = y;
            a.desde = agora;
            return a;
        }
        if (Math.hypot(x - a.x, y - a.y) > PARADO) {
            a.x = x;
            a.y = y;
            a.desde = agora;
        }
        return a;
    }

    static boolean comando(NoCliente n, int e, int seq, long agora) {
        if (seq < n.seq) {
            return false;
        }
        n.seq = seq;
        n.visto = agora;
        if (e == 1) {
            if (n.fase == null || DESCE.equals(n.fase)) {
                n.fase = SOBE;
                n.faseDesde = agora;
            }
            n.apoiado = true;
        } else {
            if (SOBE.equals(n.fase) || LACO.equals(n.fase)) {
                n.fase = DESCE;
                n.faseDesde = agora;
            }
            n.apoiado = false;
        }
        return true;
    }

    static String avancar(NoCliente n, long agora) {
        if (n.apoiado && n.fase != null && !DESCE.equals(n.fase) && agora - n.visto > VALIDADE_MS) {
            n.apoiado = false;
            n.fase = DESCE;
            n.faseDesde = agora;
            validades++;
        }
        String f = fase(n.fase, n.faseDesde, agora);
        if (LACO.equals(f) && SOBE.equals(n.fase)) {
            n.fase = LACO;
            n.faseDesde += SUBIDA_MS;
        } else if (f == null) {
            n.fase = null;
        }
        return n.fase;
    }

    static boolean elegivel(boolean morto, boolean rastejando, boolean fingindo, boolean agarrado, String estado, boolean meioCorpo) {
        return !morto && rastejando && !fingindo && !agarrado && aceitaEstado(estado) && meioCorpo;
    }

    static String estado(IsoZombie z) {
        if (GameServer.server) {
            return z.realState == null ? null : z.realState.toString();
        }
        return z.getCurrentActionContextStateName();
    }

    static boolean elegivel(IsoZombie z) {
        return elegivel(z.isDead(), z.isCrawling(), z.isFakeDead(), z.isBeingGrappled() || z.isReanimatedForGrappleOnly(), estado(z),
                !z.isDead() && z.isCrawling() && GoreVivo.cinturaDoCorpo(z));
    }

    public static void quadro() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            long agora = System.currentTimeMillis();
            if (GoreRede.solo()) {
                decidir(agora);
            }
            quadroDoCliente(agora);
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("apoiado_quadro", relogioDoGore);
        }
    }

    public static void quadroServidor() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            decidir(System.currentTimeMillis());
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("apoiado_servidor", relogioDoGore);
        }
    }

    static void decidir(long agora) {
        if (!GoreRede.autoridade() || agora < proximaDecisao || IsoWorld.instance == null || IsoWorld.instance.getCell() == null) {
            return;
        }
        proximaDecisao = agora + PASSO_MS;
        List<IsoZombie> zumbis = new ArrayList<>(IsoWorld.instance.getCell().getZombieList());
        Map<IsoZombie, Boolean> vistos = new IdentityHashMap<>();
        for (IsoZombie z : zumbis) {
            if (z == null) {
                continue;
            }
            Episodio ep = EPISODIOS.get(z);
            if (ep == null && !(z.isCrawling() && !z.isDead() && z.getTarget() instanceof IsoPlayer)) {
                continue;
            }
            vistos.put(z, Boolean.TRUE);
            avaliar(z, ep, agora);
        }
        List<Map.Entry<IsoZombie, Episodio>> lembrados;
        synchronized (EPISODIOS) {
            lembrados = new ArrayList<>(EPISODIOS.entrySet());
        }
        for (Map.Entry<IsoZombie, Episodio> e : lembrados) {
            IsoZombie z = e.getKey();
            Episodio ep = e.getValue();
            if (z == null || vistos.containsKey(z)) {
                if (z != null && !ep.apoiado && agora - ep.saiu >= ESPERA_MS) {
                    EPISODIOS.remove(z);
                }
                continue;
            }
            if (ep.apoiado) {
                sair(z, ep, agora, "sumiu", Float.NaN);
            }
            EPISODIOS.remove(z);
        }
    }

    static void avaliar(IsoZombie z, Episodio ep, long agora) {
        boolean apoiado = ep != null && ep.apoiado;
        IsoPlayer alvo = z.getTarget() instanceof IsoPlayer p && !p.isDead() ? p : null;
        boolean temAlvo = alvo != null && Math.abs(alvo.getZ() - z.getZ()) < 0.5f && alvo.getVehicle() == null
                && (!apoiado || GoreRede.chave(alvo) == ep.alvo);
        float distancia = temAlvo ? (float) Math.hypot(alvo.getX() - z.getX(), alvo.getY() - z.getY()) : Float.NaN;
        long paradoHa = 0L;
        float andou = 0.0f;
        if (temAlvo) {
            Amostra a;
            synchronized (ALVOS) {
                a = amostrar(ALVOS.get(alvo), alvo.getX(), alvo.getY(), agora);
                ALVOS.put(alvo, a);
            }
            paradoHa = agora - a.desde;
            if (apoiado) {
                andou = (float) Math.hypot(alvo.getX() - ep.refX, alvo.getY() - ep.refY);
            }
        }
        long desdeASaida = ep == null ? Long.MAX_VALUE : agora - ep.saiu;
        String r = regra(apoiado, elegivel(z), temAlvo, distancia, paradoHa, andou, desdeASaida);
        if (ENTRA.equals(r)) {
            Episodio novo = ep == null ? new Episodio() : ep;
            novo.apoiado = true;
            novo.seq = proximaSeq(novo.seq);
            novo.alvo = GoreRede.chave(alvo);
            novo.refX = alvo.getX();
            novo.refY = alvo.getY();
            novo.desde = agora;
            EPISODIOS.put(z, novo);
            entradas++;
            enviar(z, novo, agora);
            if (GoreRegistro.ligado()) {
                anotar("srv_apoiado", z, "evento=entra|dist=" + GoreRegistro.num(distancia) + "|alvo=" + novo.alvo + "|parado_ms=" + paradoHa
                        + "|seq=" + novo.seq + "|estado=" + estado(z) + "|entradas=" + entradas);
            }
        } else if (r.startsWith(SAI)) {
            sair(z, ep, agora, r.substring(SAI.length()), distancia);
        } else if (SEGUE.equals(r) && agora - ep.enviado >= REFRESCO_MS) {
            refrescos++;
            enviar(z, ep, agora);
        }
    }

    static int proximaSeq(int seq) {
        return seq >= SEQ_MAXIMA ? 1 : seq + 1;
    }

    static void sair(IsoZombie z, Episodio ep, long agora, String motivo, float distancia) {
        ep.apoiado = false;
        ep.seq = proximaSeq(ep.seq);
        ep.saiu = agora;
        saidas++;
        enviar(z, ep, agora);
        if (GoreRegistro.ligado()) {
            anotar("srv_apoiado", z, "evento=sai|motivo=" + motivo + "|dist=" + (Float.isNaN(distancia) ? "-" : GoreRegistro.num(distancia))
                    + "|alvo=" + ep.alvo + "|seq=" + ep.seq + "|durou_ms=" + (agora - ep.desde) + "|estado=" + estado(z) + "|saidas=" + saidas);
        }
    }

    static void enviar(IsoZombie z, Episodio ep, long agora) {
        KahluaTable aviso = GoreRede.tabela(z);
        aviso.rawset("e", ep.apoiado ? 1.0 : 0.0);
        aviso.rawset("s", (double) ep.seq);
        aviso.rawset("a", (double) ep.alvo);
        ep.enviado = agora;
        enviados++;
        GoreRede.entregar(z.getX(), z.getY(), COMANDO, aviso);
    }

    static boolean noCliente(KahluaTable aviso) {
        Integer e = GoreRede.inteiro(aviso, "e", 0, 1);
        Integer seq = GoreRede.inteiro(aviso, "s", 0, SEQ_MAXIMA);
        Integer alvo = GoreRede.inteiro(aviso, "a", -1, 1000000, -1);
        if (e == null || seq == null || alvo == null) {
            return GoreRede.invalido(COMANDO);
        }
        IsoZombie z = GoreRede.zumbi(aviso);
        if (z == null) {
            semZumbi++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_apoiado_sem_zumbi", "id=" + aviso.rawget("id") + "|e=" + e + "|seq=" + seq + "|sem_zumbi=" + semZumbi);
            }
            return false;
        }
        long agora = System.currentTimeMillis();
        NoCliente n;
        synchronized (NO_CLIENTE) {
            n = NO_CLIENTE.computeIfAbsent(z, k -> new NoCliente());
        }
        String antes = n.fase;
        if (!comando(n, e, seq, agora)) {
            velhos++;
            return true;
        }
        recebidos++;
        if (!Objects.equals(antes, n.fase) && GoreRegistro.ligado()) {
            anotar("cli_apoiado", z,"fase=" + (n.fase == null ? "fora" : n.fase) + "|origem=comando|e=" + e + "|seq=" + seq + "|alvo=" + alvo
                    + "|local=" + !z.isRemoteZombie() + "|estado=" + z.getCurrentActionContextStateName() + "|recebidos=" + recebidos);
        }
        if (n.fase == null) {
            NO_CLIENTE.remove(z);
        }
        return true;
    }

    static void quadroDoCliente(long agora) {
        if (NO_CLIENTE.isEmpty()) {
            return;
        }
        List<Map.Entry<IsoZombie, NoCliente>> copia;
        synchronized (NO_CLIENTE) {
            copia = new ArrayList<>(NO_CLIENTE.entrySet());
        }
        for (Map.Entry<IsoZombie, NoCliente> e : copia) {
            IsoZombie z = e.getKey();
            NoCliente n = e.getValue();
            if (z == null) {
                continue;
            }
            String motivo = z.isDead() ? "morto" : !z.isCrawling() ? "de_pe" : z.getCurrentSquare() == null ? "fora_do_mundo" : null;
            String antes = n.fase;
            long validadesAntes = validades;
            String agoraFase;
            if (motivo == null) {
                agoraFase = avancar(n, agora);
            } else {
                n.fase = null;
                agoraFase = null;
            }
            if (!Objects.equals(antes, agoraFase) && GoreRegistro.ligado()) {
                String origem = motivo != null ? motivo : validades != validadesAntes ? "validade" : "tempo";
                anotar("cli_apoiado", z, "fase=" + (agoraFase == null ? "fora" : agoraFase) + "|origem=" + origem + "|seq=" + n.seq + "|local="
                        + !z.isRemoteZombie() + "|estado=" + z.getCurrentActionContextStateName());
            }
            aplicar(z, n, agoraFase);
            if (agoraFase != null && GoreRegistro.ligado() && agora - n.faixa >= FAIXA_MS) {
                n.faixa = agora;
                GoreRegistro.anotar("cli_apoiado_faixa", "z=" + GoreRede.chave(z) + "|fase=" + agoraFase + "|local=" + !z.isRemoteZombie() + "|estado="
                        + z.getCurrentActionContextStateName() + "|faixas=" + faixas(z.getAnimationPlayer()) + "|pos=" + GoreRegistro.pos(z.getX(), z.getY())
                        + "|ang=" + GoreRegistro.num(z.getAnimAngleRadians()));
            }
            if (agoraFase == null) {
                NO_CLIENTE.remove(z);
            }
        }
    }

    static void aplicar(IsoZombie z, NoCliente n, String fase) {
        if (z.getGameVariablesInternal() == null) {
            return;
        }
        if (fase == null) {
            if (n.aplicada != null) {
                z.clearVariable(VARIAVEL);
                z.clearVariable(VARIAVEL_DA_FASE);
                n.aplicada = null;
            }
            return;
        }
        if (!fase.equals(n.aplicada)) {
            z.setVariable(VARIAVEL, true);
            z.setVariable(VARIAVEL_DA_FASE, fase);
            n.aplicada = fase;
        }
    }

    static String faixas(AnimationPlayer jogador) {
        if (jogador == null || jogador.getMultiTrack() == null) {
            return "-";
        }
        StringBuilder s = new StringBuilder();
        for (AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
            if (faixa == null || faixa.getBlendWeight() < 0.05f) {
                continue;
            }
            s.append(s.length() == 0 ? "" : ";").append(faixa.currentClip == null ? "-" : faixa.currentClip.name)
                    .append(String.format(Locale.ROOT, ":%.2f", faixa.getBlendWeight()));
        }
        return s.length() == 0 ? "-" : s.toString();
    }

    static void anotar(String tipo, IsoZombie z, String resto) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar(tipo, "z=" + GoreRede.chave(z) + "|" + resto + "|pos=" + GoreRegistro.pos(z.getX(), z.getY()));
        }
    }

    static String contagem() {
        return "apoiado_entradas=" + entradas + " apoiado_saidas=" + saidas + " apoiado_refrescos=" + refrescos + " apoiado_enviados=" + enviados
                + " cli_apoiado_recebidos=" + recebidos + " cli_apoiado_velhos=" + velhos + " cli_apoiado_sem_zumbi=" + semZumbi
                + " cli_apoiado_validades=" + validades + " apoiado_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " apoiado_ultima_falha=" + ultimaFalha);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("apoiado_falha", "erro=" + ultimaFalha + "|falhas=" + falhas);
        }
    }
}
