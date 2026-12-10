package com.simbaproduz.gore.runtime;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.advancedanimation.AnimLayer;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreEsperaMorte {
    static final String DONO = "com/simbaproduz/gore/runtime/GoreEsperaMorte";
    static final String CLIPE = "Zombie_HitDeath_HeadLeft";
    static final long ESPERA_NS = 160_000_000L;
    private static final long BLEND_NS = 100_000_000L;
    private static final long SAIDA_NS = 250_000_000L;
    private static final Object TRAVA = new Object();
    private static final Map<AnimationPlayer, Faixa> ATIVAS = new WeakHashMap<>();
    private static final Map<IsoZombie, Boolean> EXPIRADAS = new WeakHashMap<>();
    private static volatile boolean existeAtiva;

    private static final class Faixa {
        final WeakReference<IsoZombie> zumbi;
        final WeakReference<AnimLayer> camada;
        final WeakReference<AnimationTrack> faixa;
        final AnimationClip clipe;
        final float velocidade;
        final long inicio;
        boolean confirmada;
        long confirmacao;

        Faixa(IsoZombie zumbi, AnimLayer camada, AnimationTrack faixa, long inicio) {
            this.zumbi = new WeakReference<>(zumbi);
            this.camada = new WeakReference<>(camada);
            this.faixa = new WeakReference<>(faixa);
            this.clipe = faixa.getClip();
            this.velocidade = faixa.getSpeedDelta();
            this.inicio = inicio;
        }

        AnimationTrack aindaDoDono(AnimationPlayer jogador) {
            IsoZombie personagem = zumbi.get();
            AnimLayer origem = camada.get();
            AnimationTrack atual = faixa.get();
            return personagem != null && personagem.hasAnimationPlayer() && personagem.getAnimationPlayer() == jogador
                    && origem != null && origem.getVariableSource() == personagem && atual != null && atual.getClip() == clipe
                    && jogador.getMultiTrack().getTracks().contains(atual) && atual.getSpeedDelta() == 0.0f ? atual : null;
        }
    }

    private GoreEsperaMorte() {
    }

    static boolean noPrazo(long inicio, long agora) {
        long decorrido = agora - inicio;
        return decorrido >= 0L && decorrido < ESPERA_NS;
    }

    static boolean elegivel(boolean cliente, boolean servidor, boolean ligado, boolean queda, boolean camadaPrincipal,
            String estado, String nome, boolean primaria, float tempo, boolean morto, boolean acabou,
            boolean deitado, boolean derrubando, boolean agarrado, boolean temEscolha) {
        return cliente && !servidor && ligado && queda && camadaPrincipal && "falldown-headleft".equalsIgnoreCase(estado)
                && CLIPE.equals(nome) && primaria && tempo == 0.0f && morto && !acabou && !deitado && !derrubando && !agarrado && !temEscolha;
    }

    private static boolean ligada() {
        return GameClient.client && !GameServer.server && GoreChave.ligado() && GoreGolpe.quedaAnimadaLigada();
    }

    public static void iniciar(Object faixa, Object player, Object camada) {
        if (!ligada() || !(faixa instanceof AnimationTrack t) || !CLIPE.equals(t.getName()) || !t.isPlaying
                || !(player instanceof AnimationPlayer j) || !(camada instanceof AnimLayer l)
                || !(l.getVariableSource() instanceof IsoZombie z) || !(t.getSpeedDelta() > 0.0f)
                || !j.getMultiTrack().getTracks().contains(t)) {
            return;
        }
        boolean pode = elegivel(GameClient.client, GameServer.server, GoreChave.ligado(), GoreGolpe.quedaAnimadaLigada(), !l.isSubLayer(),
                l.getCurrentStateName(), t.getName(), t.isPrimary, t.getCurrentTimeValue(), z.isDead(), z.isOnDeathDone(),
                !GoreDerruba.sinalDeDeitado(z, null).isEmpty(), GoreDerruba.derrubando(z), z.isGrappling() || z.isBeingGrappled(),
                !GoreGolpe.casaDaQueda(z).isEmpty());
        if (!pode) {
            return;
        }
        synchronized (TRAVA) {
            if (ATIVAS.containsKey(j) || EXPIRADAS.containsKey(z)) {
                return;
            }
            long agora = System.nanoTime();
            ATIVAS.put(j, new Faixa(z, l, t, agora));
            existeAtiva = true;
            t.setSpeedDelta(0.0f);
            anotar(z, "iniciou", 0L);
            if (GoreMedirPose.ativo()) {
                GoreMedirPose.golpeNa(z, z.getOnlineID(), "|inicio_espera=" + CLIPE, agora, System.currentTimeMillis());
            }
        }
    }

    public static void antesDeAtualizar(Object player) {
        if (!existeAtiva || !(player instanceof AnimationPlayer jogador)) {
            return;
        }
        synchronized (TRAVA) {
            Faixa f = ATIVAS.get(jogador);
            if (f == null) {
                existeAtiva = !ATIVAS.isEmpty();
                return;
            }
            AnimationTrack t = f.aindaDoDono(jogador);
            long agora = System.nanoTime();
            if (t == null || !ligada() || (!f.confirmada && !noPrazo(f.inicio, agora))
                    || (f.confirmada && fimDaSaida(f.confirmacao, agora, t.getBlendWeight()))) {
                liberar(jogador, f, t, !f.confirmada);
            }
        }
    }

    static boolean fimDaSaida(long inicio, long agora, float peso) {
        long decorrido = agora - inicio;
        return decorrido >= SAIDA_NS || (decorrido >= BLEND_NS && peso <= 0.001f);
    }

    static boolean podeApresentar(IsoZombie zumbi, long agora) {
        if (!GameClient.client || GameServer.server || zumbi == null) {
            return true;
        }
        synchronized (TRAVA) {
            if (EXPIRADAS.containsKey(zumbi)) {
                return false;
            }
            AnimationPlayer jogador = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
            Faixa f = jogador == null ? null : ATIVAS.get(jogador);
            if (f != null && f.zumbi.get() == zumbi && !f.confirmada) {
                AnimationTrack t = f.aindaDoDono(jogador);
                if (t == null || !noPrazo(f.inicio, agora) || !ligada() || zumbi.isOnDeathDone()) {
                    liberar(jogador, f, t, true);
                    return false;
                }
            }
            return true;
        }
    }

    static void confirmou(IsoZombie zumbi, long agora) {
        if (!existeAtiva || zumbi == null || !zumbi.hasAnimationPlayer()) {
            return;
        }
        synchronized (TRAVA) {
            Faixa f = ATIVAS.get(zumbi.getAnimationPlayer());
            if (f != null && f.zumbi.get() == zumbi && !f.confirmada) {
                f.confirmada = true;
                f.confirmacao = agora;
                anotar(zumbi, "confirmada", agora - f.inicio);
            }
        }
    }

    static void esquecer(IsoZombie zumbi) {
        synchronized (TRAVA) {
            EXPIRADAS.remove(zumbi);
            AnimationPlayer jogador = zumbi != null && zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
            Faixa f = jogador == null ? null : ATIVAS.get(jogador);
            if (f != null && f.zumbi.get() == zumbi) {
                liberar(jogador, f, f.aindaDoDono(jogador), false);
            }
        }
    }

    private static void liberar(AnimationPlayer jogador, Faixa f, AnimationTrack t, boolean expirou) {
        ATIVAS.remove(jogador);
        existeAtiva = !ATIVAS.isEmpty();
        if (t != null) {
            t.setSpeedDelta(f.velocidade);
        }
        IsoZombie zumbi = f.zumbi.get();
        if (expirou && zumbi != null) {
            EXPIRADAS.put(zumbi, true);
            anotar(zumbi, "soltou_sem_escolha", System.nanoTime() - f.inicio);
        }
    }

    private static void anotar(IsoZombie zumbi, String fase, long decorrido) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_espera_morte", "z=" + zumbi.getOnlineID() + "|fase=" + fase + "|faixa=" + CLIPE
                    + "|espera_ms=" + decorrido / 1_000_000L);
        }
    }
}
