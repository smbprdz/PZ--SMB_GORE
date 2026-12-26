package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.iso.IsoCamera;

public final class GorePreparo {
    private static final Map<Object, Passada> PASSADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean parada;
    private static volatile String motivo = "";
    private static volatile MethodHandle modeloDoTrabalho;
    private static volatile long evitados;
    private static volatile long presas;
    private static volatile long falhas;

    private GorePreparo() {
    }

    static final class Passada {
        int quadro;
        ModelInstance corpo;
        AnimationPlayer jogador;
    }

    static String contagem() {
        return "preparo=" + estado() + " preparo_repetidos_evitados=" + evitados + " preparo_pecas_presas=" + presas + " preparo_falhas=" + falhas;
    }

    static String estado() {
        return parada ? "parada:" + motivo : "ligada";
    }

    static boolean parada() {
        return parada;
    }

    public static boolean repetido(Object trabalho) {
        if (parada || !GoreChave.ligado()) {
            return false;
        }
        try {
            Passada p = PASSADAS.get(trabalho);
            if (p == null || p.quadro != IsoCamera.frameState.frameCount || GoreCorpo.dadosDoQuadro(modelo(trabalho)).isEmpty()) {
                return false;
            }
            evitados++;
            return true;
        } catch (Throwable erro) {
            falhar("entrada", erro);
            return false;
        }
    }

    public static void preparou(Object trabalho) {
        if (parada || !GoreChave.ligado()) {
            return;
        }
        try {
            ModelInstance corpo = modelo(trabalho).getModelInstance();
            Passada p = PASSADAS.computeIfAbsent(trabalho, novo -> new Passada());
            if (p.corpo != corpo) {
                presas += esperando(p.corpo, p.jogador);
                p.corpo = corpo;
                p.jogador = corpo.animPlayer;
            }
            p.quadro = IsoCamera.frameState.frameCount;
        } catch (Throwable erro) {
            falhar("saida", erro);
        }
    }

    static int esperando(ModelInstance peca, AnimationPlayer jogador) {
        if (peca == null || peca.animPlayer != jogador) {
            return 0;
        }
        int total = peca.resetAfterRender && peca.renderRefCount > 0 ? 1 : 0;
        List<ModelInstance> filhas = peca.sub;
        for (int i = 0; i < filhas.size(); i++) {
            total += esperando(filhas.get(i), jogador);
        }
        return total;
    }

    private static AnimatedModel modelo(Object trabalho) throws Throwable {
        if (modeloDoTrabalho == null) {
            Class<?> classe = trabalho.getClass();
            modeloDoTrabalho = MethodHandles.privateLookupIn(classe, MethodHandles.lookup()).findGetter(classe, "animatedModel", AnimatedModel.class);
        }
        return (AnimatedModel) modeloDoTrabalho.invoke(trabalho);
    }

    public static void semPonto(String qual) {
        parar("sem_ponto_" + qual);
    }

    private static void falhar(String onde, Throwable erro) {
        falhas++;
        parar(onde + "_" + erro.getClass().getSimpleName());
    }

    static void parar(String porque) {
        if (parada) {
            return;
        }
        motivo = porque;
        parada = true;
        System.out.println("[SMB GORE] guarda do preparo repetido desligada (" + porque + "); o jogo segue como antes");
    }

    static void zerar() {
        PASSADAS.clear();
        parada = false;
        motivo = "";
        evitados = 0L;
        presas = 0L;
        falhas = 0L;
    }

    static long evitados() {
        return evitados;
    }

    static long presas() {
        return presas;
    }
}
