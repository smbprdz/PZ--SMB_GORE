package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.util.list.IntMap;

public final class GorePorte {
    static final int OSSO_DA_MARCA = 63;
    static final String PORTE = "viewpoint.sim.SkeletonPort";
    static final long REVER_NS = 250_000_000L;
    private static final Vector3f ZERO = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Quaternion PARADO = new Quaternion(0.0f, 0.0f, 0.0f, 1.0f);
    private static final Vector3f UM = new Vector3f(1.0f, 1.0f, 1.0f);
    private static volatile boolean presente;
    private static volatile boolean consultou;
    private static volatile long ultimaConsulta;
    private static volatile long consultas;
    private static volatile VarHandle ajustes;
    private static volatile long faixasDoGore;
    private static volatile long faixasDoCorte;
    private static volatile long falhas;

    private GorePorte() {
    }

    static String contagem() {
        return "porte_presente=" + presente + " porte_consultas=" + consultas + " porte_faixas_do_gore=" + faixasDoGore
                + " porte_faixas_do_corte=" + faixasDoCorte + " porte_falhas=" + falhas;
    }

    static boolean comPorte() {
        return comPorte(System.nanoTime(), ClassLoader.getSystemClassLoader(), GorePorte.class.getClassLoader());
    }

    static boolean comPorte(long agora, ClassLoader... carregadores) {
        if (presente) {
            return true;
        }
        if (consultou && agora - ultimaConsulta < REVER_NS) {
            return false;
        }
        consultou = true;
        ultimaConsulta = agora;
        consultas++;
        for (ClassLoader carregador : carregadores) {
            if (carregador == null) {
                continue;
            }
            try {
                Class.forName(PORTE, false, carregador);
                presente = true;
                return true;
            } catch (Throwable erro) {
                continue;
            }
        }
        return false;
    }

    public static void naFaixa(Object faixa) {
        try {
            if (faixa instanceof AnimationTrack t && GoreCompacto.de(t.getClip()) != null && comPorte() && marcar(t)) {
                faixasDoGore++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void doCorte(Object dono) {
        try {
            if (!(dono instanceof IsoZombie zumbi) || !comPorte()) {
                return;
            }
            AnimationPlayer jogador = zumbi.getAnimationPlayer();
            if (jogador == null || jogador.getMultiTrack() == null || GoreCorteLivre.pedidosDoVisual(zumbi.getHumanVisual()).isEmpty()) {
                return;
            }
            List<AnimationTrack> faixas = jogador.getMultiTrack().getTracks();
            for (int i = 0; i < faixas.size(); i++) {
                if (marcar(faixas.get(i))) {
                    faixasDoCorte++;
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static boolean marcar(AnimationTrack faixa) throws ReflectiveOperationException {
        if (faixa == null || faixa.getClip() == null || marcada(faixa)) {
            return false;
        }
        faixa.setBonePoseAdjustment(OSSO_DA_MARCA, ZERO, PARADO, UM);
        return true;
    }

    static boolean marcada(AnimationTrack faixa) throws ReflectiveOperationException {
        VarHandle h = ajustes;
        if (h == null) {
            h = MethodHandles.privateLookupIn(AnimationTrack.class, MethodHandles.lookup()).findVarHandle(AnimationTrack.class, "poseAdjustments",
                    IntMap.class);
            ajustes = h;
        }
        IntMap<?> mapa = (IntMap<?>) h.get(faixa);
        return mapa != null && mapa.get(OSSO_DA_MARCA) != null;
    }
}
