package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.network.GameServer;

public final class GoreDerruba {
    static final long FOLGA_MS = 2000L;
    static final long MARCA_MINIMA_MS = 300L;
    static final String ESTADO_DO_CHAO = "onground";
    static final String ESTADO_DO_LEVANTAR = "getup";
    static final String ESTADO_DO_GOLPE_NO_CHAO = "hitreaction-onfloor";
    static final Set<String> REACOES_NO_CHAO = Set.of("Floor", "GettingUpFront");
    static final Set<String> ESTADOS_DE_PE = Set.of("idle", "walktoward", "walktoward-network", "pathfind", "lunge", "lunge-network", "attack",
            "attack-network", "turnalerted", "thump", "climbfence", "climbwindow", "bumped", "face-target", "staggerback", "hitreaction",
            "hitreaction-hit", "attackvehicle", "attackvehicle-network");
    static final long DEITADO_TETO_MS = 30000L;
    static final Set<String> ESTADOS_SEM_QUEDA = Set.of("falling", "getdown", "sitting", "grappled");
    static final List<String> PREFIXOS_SEM_QUEDA = List.of("falldown", "knockeddown", "staggerback-knockeddown", "onground", "hitreaction-gettingup",
            "hitreaction-whilesitting", "fakedead", "corpsedragged");
    private static final Map<IsoZombie, Long> DEITADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Marca> MARCAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> VIRARAM_MORTE = Collections.synchronizedMap(new WeakHashMap<>());
    static final long MORTE_NA_DERRUBADA_MS = 10000L;
    private static final Map<IsoZombie, Long> LEVANTANDO = Collections.synchronizedMap(new WeakHashMap<>());
    static final long MEDIR_O_LEVANTAR_MS = 600L;
    static final long FOLGA_DA_TELA_MS = 700L;
    static final float RAIO_DA_VALIDACAO = 6.0f;
    static final long VALIDAR_A_TELA_MS = 40000L;
    static final String CAMPO_DA_TELA = "tela_ms";
    static final long TELA_MAXIMA_MS = 120000L;
    static final int FAIXAS_POR_LINHA = 3;
    private static final Map<IsoZombie, Long> NA_TELA = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long validarAte;
    private static volatile long faixasAte;
    private static volatile long telasAbertas;
    private static volatile long doGolpe;
    private static volatile long doEmpurrao;
    private static volatile long semQueda;
    private static volatile long marcadas;
    private static volatile long recebidas;
    private static volatile long encerradas;
    private static volatile long noChao;
    private static volatile long falhas;
    private static volatile long eventoTarde;
    private static volatile boolean aquecido;
    private static volatile long aquecerMs = -1L;
    static final float EVENTO_TARDE_S = 0.15f;
    static final float TIMER_MINIMO_S = 1.0f;
    static final float QUADROS_POR_S = 30.0f;
    static final float LATENCIA_DO_GANCHO_S = 0.1f;
    static final No HEAD_LEFT = new No("Zombie_HitDeath_HeadLeft", 0.5251f, 45.0f / QUADROS_POR_S, "hl");
    static final No HEAD_LEFT_BEHIND = new No("Zombie_HitDeath_HeadLBehind", 0.7984f, 29.0f / QUADROS_POR_S, "hlb");
    static final No HEAD_RIGHT = new No("Zombie_HitDeath_Spear02", 0.0589f, 56.0f / QUADROS_POR_S, "hr");
    static final No HEAD_RIGHT_BEHIND = new No("Zombie_HitDeath_HeadRBehind", 0.9616f, 40.0f / QUADROS_POR_S, "hrb");
    static final No STAGGER_BACK_FALL = new No("Zombie_StaggerBackFall", 1.6588f, 50.0f / QUADROS_POR_S / 0.8f, null);
    static final Set<String> NOS = Set.of("hl", "hlb", "hr", "hrb");
    private static final Map<IsoZombie, Visto> VISTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long timersAjustados;
    private static volatile long timerSemNo;
    static final Set<String> QUEDAS_DO_JOGO = Set.of("Zombie_StaggerBackFall", "Zombie_PushedFwdOver_FromBehind", "Zombie_HitDeath_HeadLeft",
            "Zombie_HitDeath_HeadLBehind", "Zombie_HitDeath_Spear02", "Zombie_HitDeath_HeadRBehind");

    private GoreDerruba() {
    }

    record Marca(String casa, long inicio, long fim, boolean fisicaAntes, float nosso) {
        Marca(String casa, long inicio, long fim, boolean fisicaAntes) {
            this(casa, inicio, fim, fisicaAntes, Float.NaN);
        }
    }

    record No(String clipe, float raiz, float duracao, String no) {
    }

    record Visto(String estado, boolean deTras) {
    }

    static No noDoEstado(String estado, boolean deTras) {
        String e = estado == null ? "" : estado.toLowerCase(Locale.ROOT);
        if ("knockeddown-headleft".equals(e)) {
            return deTras ? HEAD_LEFT_BEHIND : HEAD_LEFT;
        }
        if ("knockeddown-headright".equals(e)) {
            return deTras ? HEAD_RIGHT_BEHIND : HEAD_RIGHT;
        }
        return "staggerback-knockeddown".equals(e) ? STAGGER_BACK_FALL : null;
    }

    static No noDoJogo(String reacao, boolean deTras) {
        return noDoEstado("HeadLeft".equals(reacao) ? "knockeddown-headLeft" : "HeadRight".equals(reacao) ? "knockeddown-headRight" : null, deTras);
    }

    static char ladoDoNo(String no) {
        return "hl".equals(no) || "hlb".equals(no) ? 'e' : 'd';
    }

    static boolean cabe(GoreQuedas.Clipe clipe, No no) {
        GoreSequencia.Linha l = clipe == null ? null : clipe.seq();
        return l != null && no != null && (no.no() == null || no.no().equals(l.no())) && l.raiz() <= no.raiz()
                && clipe.duracao() <= no.duracao() + TIMER_MINIMO_S - LATENCIA_DO_GANCHO_S;
    }

    static float timerAjustado(float timer, float vanilla, float nosso) {
        if (!(nosso > 0.0f) || !(vanilla > 0.0f)) {
            return timer;
        }
        float diferenca = Math.max(-TIMER_MINIMO_S, Math.min(vanilla, vanilla - nosso));
        return Math.max(0.0f, timer + diferenca * QUADROS_POR_S);
    }

    static boolean timerCorrendo(String estado) {
        String e = estado == null ? "" : estado.toLowerCase(Locale.ROOT);
        return ESTADO_DO_CHAO.equals(e) || ESTADO_DO_GOLPE_NO_CHAO.equals(e);
    }

    static String contagem() {
        return "derruba_do_golpe=" + doGolpe + " derruba_do_empurrao=" + doEmpurrao + " derruba_sem_queda=" + semQueda
                + " derruba_marcadas=" + marcadas + " derruba_recebidas=" + recebidas + " derruba_encerradas=" + encerradas
                + " derruba_encerradas_no_chao=" + noChao + " derruba_falhas=" + falhas
                + " derruba_evento_tarde=" + eventoTarde + " derruba_timer_ajustado=" + timersAjustados + " derruba_timer_sem_no=" + timerSemNo
                + " derruba_aquecido=" + aquecido + " derruba_aquecer_ms=" + aquecerMs + " derruba_telas_abertas=" + telasAbertas + " "
                + GoreQuedaMeio.contagem();
    }

    static long abrirTela(double telaMs, long agora) {
        if (!(telaMs > 0.0)) {
            return -1L;
        }
        long ate = agora + (long) Math.min(telaMs, (double) TELA_MAXIMA_MS);
        validarAte = ate;
        faixasAte = ate;
        telasAbertas++;
        return ate;
    }

    static long telaAte() {
        return validarAte;
    }

    static long faixasAte() {
        return faixasAte;
    }

    static String linhaDasFaixas(int id, String estado, String acao, boolean chao, boolean ragdoll, List<zombie.core.skinnedmodel.animation.AnimationTrack> faixas,
                                 String casa, String clipe, long quedaHaMs) {
        zombie.core.skinnedmodel.animation.AnimationTrack[] maiores = new zombie.core.skinnedmodel.animation.AnimationTrack[FAIXAS_POR_LINHA];
        int n = 0;
        int total = 0;
        for (int i = 0; faixas != null && i < faixas.size(); i++) {
            zombie.core.skinnedmodel.animation.AnimationTrack f = faixas.get(i);
            if (f == null) {
                continue;
            }
            total++;
            int k = Math.min(n, FAIXAS_POR_LINHA - 1);
            if (n == FAIXAS_POR_LINHA && !(f.getBlendWeight() > maiores[k].getBlendWeight())) {
                continue;
            }
            while (k > 0 && maiores[k - 1] != null && f.getBlendWeight() > maiores[k - 1].getBlendWeight()) {
                maiores[k] = maiores[k - 1];
                k--;
            }
            maiores[k] = f;
            n = Math.min(n + 1, FAIXAS_POR_LINHA);
        }
        StringBuilder s = new StringBuilder(200);
        s.append("z=").append(id).append("|estado=").append(estado).append("|acao=").append(acao).append("|chao=").append(chao).append("|ragdoll=")
                .append(ragdoll).append("|faixas=");
        for (int k = 0; k < n; k++) {
            zombie.core.skinnedmodel.animation.AnimationTrack f = maiores[k];
            String nome = f.currentClip == null || f.currentClip.name == null ? "-" : f.currentClip.name;
            float duracao = f.currentClip == null ? -1.0f : f.currentClip.getDuration();
            s.append(k == 0 ? "" : ";").append(nome).append(String.format(Locale.ROOT, ",p=%.3f,t=%.3f,d=%.3f", f.getBlendWeight(),
                    f.getCurrentTimeValue(), duracao));
        }
        if (n == 0) {
            s.append('-');
        }
        s.append("|n_faixas=").append(total).append("|queda=").append(casa == null || casa.isEmpty() ? "-" : casa).append('#')
                .append(clipe == null || clipe.isEmpty() ? "-" : clipe).append("|queda_ms=").append(quedaHaMs);
        return s.toString();
    }

    static GoreSequencia.Decisao decidir(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, String classe, GoreSequencia.Passo passo,
                                         long semente) {
        return decidir(zumbi, golpe, faixa, classe, passo, false, semente);
    }

    static GoreSequencia.Decisao decidir(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, String classe, GoreSequencia.Passo passo,
                                         boolean passoDoDono, long semente) {
        return decidir(zumbi, golpe, faixa, classe, passo, passoDoDono, null, false, null, semente);
    }

    static GoreSequencia.Decisao decidir(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, String classe, GoreSequencia.Passo passo,
                                         boolean passoDoDono, GoreSequencia.Quadro quadroDoCliente, boolean quadroDoDono,
                                         GoreSequencia.Quadro quadroDoServidor, long semente) {
        try {
            GoreSequencia.Decisao meio = GoreQuedaMeio.tirar(zumbi);
            if (meio != null) {
                return meio;
            }
            if (!GoreOpcoes.derrubadas()) {
                return null;
            }
            boolean empurrao = GoreSequencia.MAO_VAZIA.equals(classe);
            if (zumbi == null || golpe == null || zumbi.isDead() || zumbi.getHealth() <= 0.0f
                    || !(zumbi.isKnockedDown() || empurrao && zumbi.isStaggerBack())) {
                return null;
            }
            GoreSequencia.Decisao d = empurrao ? GoreSequencia.escolherEmpurrao(zumbi, golpe, passo, passoDoDono, quadroDoCliente, quadroDoDono,
                    quadroDoServidor, semente)
                    : faixa == null || faixa.isEmpty() ? null : GoreSequencia.escolherDerrubada(zumbi, golpe, faixa, passo, semente);
            if (d == null) {
                semQueda++;
            } else if (GoreSequencia.MAO_VAZIA.equals(classe)) {
                doEmpurrao++;
            } else {
                doGolpe++;
            }
            return d;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static float tempoDaQuedaDoJogo(IsoZombie zumbi) {
        AnimationPlayer jogador = zumbi == null || !zumbi.hasAnimationPlayer() ? null : zumbi.getAnimationPlayer();
        if (jogador == null || jogador.getMultiTrack() == null) {
            return 0.0f;
        }
        float maior = 0.0f;
        for (zombie.core.skinnedmodel.animation.AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
            zombie.core.skinnedmodel.animation.AnimationClip clipe = faixa == null ? null : faixa.getClip();
            if (clipe != null && QUEDAS_DO_JOGO.contains(clipe.name)) {
                maior = Math.max(maior, faixa.getCurrentTimeValue());
            }
        }
        return maior;
    }

    static boolean tarde(IsoZombie zumbi) {
        if (tempoDaQuedaDoJogo(zumbi) > EVENTO_TARDE_S) {
            eventoTarde++;
            return true;
        }
        return false;
    }

    static void aquecer() {
        if (aquecido) {
            return;
        }
        try {
            long inicio = System.nanoTime();
            boolean prontos = true;
            for (List<GoreQuedas.Clipe> lista : GoreQuedas.casas().values()) {
                for (GoreQuedas.Clipe c : lista) {
                    GoreCaminho.chaoDo(c);
                    if (c.seq() != null && c.batida() > 0.0f) {
                        prontos &= GoreTrajeto.perfilPronto(c.nome());
                    }
                }
            }
            aquecerMs = (System.nanoTime() - inicio) / 1000000L;
            aquecido = prontos;
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void marcar(IsoZombie zumbi, String casa, int indice) {
        GoreQuedas.Clipe clipe = GoreQuedas.clipe(casa, indice);
        if (clipe == null) {
            return;
        }
        Marca antes = MARCAS.get(zumbi);
        boolean fisica = antes != null ? antes.fisicaAntes() : zumbi.usePhysicHitReaction();
        long agora = System.currentTimeMillis();
        MARCAS.put(zumbi, new Marca(casa, agora, agora + (long) (clipe.duracao() * 1000.0f) + FOLGA_MS, fisica, clipe.duracao()));
        VISTOS.remove(zumbi);
        GoreGolpe.marcarQueda(zumbi, casa, indice);
        if (GoreQuedaMeio.ehDaFamilia(casa)) {
            GoreQuedaMeio.cair(zumbi);
        }
        marcadas++;
    }

    static void recebida(IsoZombie zumbi, String casa, int indice) {
        if (zumbi.isDead()) {
            return;
        }
        marcar(zumbi, casa, indice);
        recebidas++;
    }

    static String corpoNoMundo(IsoZombie zumbi) {
        float[] cabeca = GoreGotas.ossoNoMundo(zumbi, "Bip01_Head");
        float[] bacia = GoreGotas.ossoNoMundo(zumbi, "Bip01_Pelvis");
        return (cabeca == null ? "-" : String.format(Locale.ROOT, "%.3f,%.3f,%.3f", cabeca[0], cabeca[1], cabeca[2])) + "|bacia="
                + (bacia == null ? "-" : String.format(Locale.ROOT, "%.3f,%.3f,%.3f", bacia[0], bacia[1], bacia[2]));
    }

    public static void medirNoChao(IsoZombie zumbi, AnimationPlayer jogador) {
        try {
            if (!MARCAS.containsKey(zumbi) || !GoreRegistro.ligado() || GameServer.server) {
                return;
            }
            long agora = System.currentTimeMillis();
            String estado = zumbi.getCurrentActionContextStateName();
            if (estado != null && estado.toLowerCase(Locale.ROOT).startsWith(ESTADO_DO_LEVANTAR)) {
                LEVANTANDO.putIfAbsent(zumbi, agora);
            }
            Long levantou = LEVANTANDO.get(zumbi);
            if (levantou == null || agora - levantou <= MEDIR_O_LEVANTAR_MS) {
                NA_TELA.put(zumbi, agora + FOLGA_DA_TELA_MS);
            }
            if (medindo(zumbi)) {
                GoreFaixas.noUpdate(zumbi, jogador);
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static boolean derrubando(IsoZombie zumbi) {
        return casaEmCurso(zumbi) != null;
    }

    static String casaEmCurso(IsoZombie zumbi) {
        Marca m = zumbi == null || MARCAS.isEmpty() ? null : MARCAS.get(zumbi);
        return m != null && System.currentTimeMillis() <= m.fim() ? m.casa() : null;
    }

    static float segundosEmCurso(IsoZombie zumbi, long agora) {
        Marca m = zumbi == null || MARCAS.isEmpty() ? null : MARCAS.get(zumbi);
        return m == null ? -1.0f : Math.max(0.0f, (agora - m.inicio()) / 1000.0f);
    }

    static void virouMorte(IsoZombie zumbi) {
        if (zumbi != null) {
            VIRARAM_MORTE.put(zumbi, System.currentTimeMillis());
        }
    }

    static boolean ehMorte(IsoZombie zumbi, long agora) {
        Long desde = zumbi == null || VIRARAM_MORTE.isEmpty() ? null : VIRARAM_MORTE.get(zumbi);
        return desde != null && agora - desde <= MORTE_NA_DERRUBADA_MS;
    }

    static boolean medindo(IsoZombie zumbi) {
        Long ate = NA_TELA.get(zumbi);
        return ate != null && System.currentTimeMillis() <= ate;
    }

    public static void naTela(Object dono) {
        try {
            if (!GoreRegistro.ligado() || GameServer.server || !(dono instanceof IsoZombie zumbi) || zumbi.getAnimationPlayer() == null) {
                return;
            }
            long agora = System.currentTimeMillis();
            if (validarAte == 0L) {
                validarAte = agora + VALIDAR_A_TELA_MS;
            }
            Long ate = NA_TELA.get(zumbi);
            boolean derruba = ate != null && agora <= ate;
            zombie.characters.IsoPlayer jogador = zombie.characters.IsoPlayer.getInstance();
            boolean validar = !derruba && agora < validarAte && jogador != null
                    && Math.hypot(jogador.getX() - zumbi.getX(), jogador.getY() - zumbi.getY()) <= RAIO_DA_VALIDACAO;
            if (!derruba && !validar) {
                return;
            }
            GoreRegistro.anotar("cli_tela", "z=" + zumbi.getOnlineID() + "|tipo=" + (derruba ? "derruba" : "validacao") + "|estado="
                    + zumbi.getCurrentActionContextStateName() + "|no_chao=" + zumbi.isOnFloor() + "|desenhado="
                    + String.format(Locale.ROOT, "%.4f", zumbi.getAnimationPlayer().getRenderedAngle()) + "|em="
                    + String.format(Locale.ROOT, "%.3f,%.3f", zumbi.getX(), zumbi.getY()) + "|cabeca=" + corpoNoMundo(zumbi));
            if (agora < faixasAte) {
                AnimationPlayer jogadorDoZumbi = zumbi.getAnimationPlayer();
                GoreRegistro.anotar("cli_faixas", linhaDasFaixas(zumbi.getOnlineID(), zumbi.getCurrentStateName(), zumbi.getCurrentActionContextStateName(),
                        zumbi.isOnFloor(), jogadorDoZumbi.isRagdolling(), jogadorDoZumbi.getMultiTrack() == null ? null : jogadorDoZumbi.getMultiTrack().getTracks(),
                        GoreGolpe.casaDaQueda(zumbi), GoreGolpe.clipeDaQueda(zumbi), GoreGolpe.quedaHaMs(zumbi, agora)));
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static boolean noChaoOuLevantando(String estadoDeAcao) {
        if (estadoDeAcao == null) {
            return false;
        }
        String e = estadoDeAcao.toLowerCase(Locale.ROOT);
        return ESTADO_DO_CHAO.equals(e) || ESTADO_DO_GOLPE_NO_CHAO.equals(e) || e.startsWith(ESTADO_DO_LEVANTAR);
    }

    static boolean dePe(String estado, boolean daRede) {
        if (estado == null) {
            return false;
        }
        String e = estado.toLowerCase(Locale.ROOT);
        return ESTADOS_DE_PE.contains(e) && !(daRede && "idle".equals(e));
    }

    static String sinalDeDeitado(boolean noChao, String estado, String estadoReal, String reacao, long derrubadaHaMs) {
        if (noChao) {
            return "no_chao";
        }
        if (noChaoOuLevantando(estado)) {
            return "estado";
        }
        if (noChaoOuLevantando(estadoReal)) {
            return "estado_real";
        }
        if (reacao != null && REACOES_NO_CHAO.contains(reacao)) {
            return "reacao";
        }
        if (derrubadaHaMs >= 0L && derrubadaHaMs <= DEITADO_TETO_MS && !dePe(estado, false) && !dePe(estadoReal, true)) {
            return "derrubada";
        }
        return "";
    }

    static String sinalDeDeitado(IsoZombie zumbi, String reacao) {
        if (zumbi == null) {
            return "";
        }
        Long desde = DEITADOS.get(zumbi);
        return sinalDeDeitado(zumbi.isOnFloor(), zumbi.getCurrentActionContextStateName(), zumbi.realState == null ? null : zumbi.realState.toString(),
                reacao, desde == null ? -1L : System.currentTimeMillis() - desde);
    }

    static String sinalSemQueda(IsoZombie zumbi, String reacao) {
        if (zumbi == null) {
            return "";
        }
        return sinalSemQueda(sinalDeDeitado(zumbi, reacao), zumbi.getCurrentActionContextStateName(),
                zumbi.realState == null ? null : zumbi.realState.toString(), zumbi.isGrappling() || zumbi.isBeingGrappled());
    }

    static String sinalSemQueda(String deitado, String estado, String estadoReal, boolean agarrado) {
        if (deitado != null && !deitado.isEmpty()) {
            return deitado;
        }
        if (semQueda(estado)) {
            return "acao_sem_queda";
        }
        if (semQueda(estadoReal)) {
            return "real_sem_queda";
        }
        return agarrado ? "agarrado" : "";
    }

    static boolean semQueda(String estado) {
        if (estado == null) {
            return false;
        }
        String e = estado.toLowerCase(Locale.ROOT);
        if (ESTADOS_SEM_QUEDA.contains(e)) {
            return true;
        }
        for (String prefixo : PREFIXOS_SEM_QUEDA) {
            if (e.startsWith(prefixo)) {
                return true;
            }
        }
        return false;
    }

    static boolean deitado(IsoZombie zumbi, String reacao) {
        return !sinalDeDeitado(zumbi, reacao).isEmpty();
    }

    static void esquecerDeitado(IsoZombie zumbi) {
        DEITADOS.remove(zumbi);
        VIRARAM_MORTE.remove(zumbi);
    }

    static boolean encerrar(long agora, long inicio, long fim, String estadoDeAcao, boolean morto) {
        return morto || agora > fim || agora - inicio >= MARCA_MINIMA_MS && noChaoOuLevantando(estadoDeAcao);
    }

    public static void quadro() {
        long agora = System.currentTimeMillis();
        if (!DEITADOS.isEmpty()) {
            synchronized (DEITADOS) {
                DEITADOS.entrySet().removeIf(e -> e.getKey() == null || agora - e.getValue() > DEITADO_TETO_MS
                        || dePe(e.getKey().getCurrentActionContextStateName(), false)
                        || dePe(e.getKey().realState == null ? null : e.getKey().realState.toString(), true));
            }
        }
        List<Map.Entry<IsoZombie, Marca>> vencidas = new ArrayList<>();
        synchronized (MARCAS) {
            for (Map.Entry<IsoZombie, Marca> par : MARCAS.entrySet()) {
                IsoZombie zumbi = par.getKey();
                String estado = zumbi == null ? null : zumbi.getCurrentActionContextStateName();
                if (zumbi != null && noDoEstado(estado, false) != null) {
                    VISTOS.put(zumbi, new Visto(estado, zumbi.isHitFromBehind()));
                }
                if (zumbi == null || encerrar(agora, par.getValue().inicio(), par.getValue().fim(), estado, zumbi.isDead())) {
                    vencidas.add(Map.entry(zumbi, par.getValue()));
                }
            }
        }
        for (Map.Entry<IsoZombie, Marca> par : vencidas) {
            IsoZombie zumbi = par.getKey();
            Marca m = par.getValue();
            MARCAS.remove(zumbi);
            Visto visto = VISTOS.remove(zumbi);
            LEVANTANDO.remove(zumbi);
            NA_TELA.remove(zumbi);
            try {
                if (zumbi == null || zumbi.isDead() || zumbi.getHealth() <= 0.0f || ehMorte(zumbi, agora) || !m.casa().equals(GoreGolpe.casaDaQueda(zumbi))) {
                    continue;
                }
                if (agora <= m.fim()) {
                    noChao++;
                    DEITADOS.put(zumbi, agora);
                }
                No no = visto == null ? null : noDoEstado(visto.estado(), visto.deTras());
                String timer = "-";
                if (no != null && agora <= m.fim() && timerCorrendo(zumbi.getCurrentActionContextStateName())) {
                    float antes = zumbi.getReanimateTimer();
                    float depois = timerAjustado(antes, no.duracao(), m.nosso());
                    zumbi.setReanimateTimer(depois);
                    timersAjustados++;
                    timer = no.clipe() + ":" + GoreRegistro.num(antes) + ">" + GoreRegistro.num(depois);
                } else {
                    timerSemNo++;
                }
                GoreGolpe.esquecerQueda(zumbi);
                GoreTrajeto.esquecer(zumbi);
                zumbi.setUsePhysicHitReaction(m.fisicaAntes());
                GoreQueda.esquecer(zumbi);
                encerradas++;
                GoreRegistro.anotar("cli_derruba_fim", "z=" + zumbi.getOnlineID() + "|casa=" + m.casa() + "|estado=" + zumbi.getCurrentActionContextStateName()
                        + "|em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY()) + "|servidor=" + GoreRegistro.pos(zumbi.realx, zumbi.realy) + "|desvio="
                        + GoreRegistro.num((float) Math.hypot(zumbi.getX() - zumbi.realx, zumbi.getY() - zumbi.realy)) + "|timer=" + timer);
            } catch (Throwable erro) {
                falhas++;
            }
        }
    }
}
