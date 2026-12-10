package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;

public final class GorePendurado {
    static final float RIGIDEZ = 28.0f;
    static final float AMORTECIMENTO = 3.2f;
    static final float EMPURRAO = 0.9f;
    static final float DESVIO_MAXIMO = 0.9f;
    static final float ACELERACAO_MAXIMA = 60.0f;
    static final float LADO_DA_CABECA = 0.85f;
    static final float PASSO_MAXIMO = 0.05f;
    static final float ENTRADA = 0.25f;
    private static final Map<IsoZombie, Map<String, Estado>> ESTADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean ligado = true;
    private static long quadros;
    private static long falhas;
    private static String ultimaFalha = "";

    static final class Estado {
        float dx;
        float dz;
        float vx;
        float vz;
        float[] pivo1;
        float[] pivo2;
        long antesNs;
        long inicioNs;
        float lado;
    }

    private GorePendurado() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static String contagem() {
        return "pendurado=" + ligado + " pendurado_quadros=" + quadros + " pendurado_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " pendurado_ultima_falha=" + ultimaFalha);
    }

    static Estado novoEstado(long semente, long agora) {
        Estado e = new Estado();
        e.lado = (semente & 1L) == 0L ? 1.0f : -1.0f;
        e.inicioNs = agora;
        return e;
    }

    static void passo(Estado e, float ax, float az, float dt) {
        float a = (float) Math.sqrt(ax * ax + az * az);
        if (a > ACELERACAO_MAXIMA) {
            ax *= ACELERACAO_MAXIMA / a;
            az *= ACELERACAO_MAXIMA / a;
        }
        e.vx += (-RIGIDEZ * e.dx - AMORTECIMENTO * e.vx - EMPURRAO * ax) * dt;
        e.vz += (-RIGIDEZ * e.dz - AMORTECIMENTO * e.vz - EMPURRAO * az) * dt;
        e.dx += e.vx * dt;
        e.dz += e.vz * dt;
        float d = (float) Math.sqrt(e.dx * e.dx + e.dz * e.dz);
        if (d > DESVIO_MAXIMO) {
            e.dx *= DESVIO_MAXIMO / d;
            e.dz *= DESVIO_MAXIMO / d;
        }
    }

    static float[] alvo(String corte, Estado e) {
        if ("pescoco".equals(corte)) {
            return GoreImpacto.normalizar(new float[] {LADO_DA_CABECA * e.lado + e.dx, -0.7f, 0.25f + e.dz});
        }
        return GoreImpacto.normalizar(new float[] {e.dx, -1.0f, e.dz});
    }

    public static void somar(AnimationPlayer jogador) {
        if (!ligado || jogador == null || !GoreChave.ligado()) {
            return;
        }
        try {
            if (!(GoreCorpo.dono(jogador) instanceof IsoZombie zumbi) || zumbi.isDead() || jogador.isRagdolling()) {
                return;
            }
            List<String> presos = GoreCorte.penduradosDe(zumbi);
            if (presos.isEmpty()) {
                return;
            }
            SkinningData dados = jogador.getSkinningData();
            if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
                return;
            }
            GoreImpacto.Esqueleto esqueleto = GoreImpacto.esqueleto(dados);
            int total = jogador.getModelTransformsCount();
            Map<String, Estado> estados = ESTADOS.computeIfAbsent(zumbi, z -> new HashMap<>());
            long agora = System.nanoTime();
            for (String corte : presos) {
                String raiz = GoreCorte.RAMO.get(corte);
                Integer i = esqueleto.indice(raiz);
                if (i == null || i >= total) {
                    continue;
                }
                Matrix4f osso = jogador.getModelTransformAt(i);
                float px = osso.m03;
                float py = osso.m13;
                float pz = osso.m23;
                float[] segmento = GoreImpacto.segmento(jogador, esqueleto, raiz, px, py, pz, total);
                if (segmento == null) {
                    continue;
                }
                Estado e;
                synchronized (estados) {
                    e = estados.computeIfAbsent(corte, c -> novoEstado(GoreSemente.doZumbi(zumbi) ^ c.hashCode(), agora));
                }
                float dt = e.antesNs == 0L ? 0.0f : Math.min(PASSO_MAXIMO, (agora - e.antesNs) / 1.0e9f);
                e.antesNs = agora;
                if (dt > 1.0e-4f && e.pivo1 != null && e.pivo2 != null) {
                    float ax = (px - 2.0f * e.pivo1[0] + e.pivo2[0]) / (dt * dt);
                    float az = (pz - 2.0f * e.pivo1[2] + e.pivo2[2]) / (dt * dt);
                    passo(e, ax, az, dt);
                }
                e.pivo2 = e.pivo1;
                e.pivo1 = new float[] {px, py, pz};
                float[] alvo = alvo(corte, e);
                float[] eixo = GoreImpacto.normalizar(GoreImpacto.cruz(segmento, alvo));
                if (eixo == null) {
                    continue;
                }
                float cosseno = Math.max(-1.0f, Math.min(1.0f,
                        segmento[0] * alvo[0] + segmento[1] * alvo[1] + segmento[2] * alvo[2]));
                float entrada = GoreImpacto.suave((agora - e.inicioNs) / 1.0e9f / ENTRADA);
                float angulo = (float) Math.acos(cosseno) * entrada;
                if (angulo < 1.0e-3f) {
                    continue;
                }
                float[] r = GoreImpacto.rotacao(eixo, angulo);
                for (int d : esqueleto.ramo(raiz, false)) {
                    if (d < total) {
                        GoreImpacto.girar(jogador.getModelTransformAt(d), r, px, py, pz);
                    }
                }
            }
            quadros++;
        } catch (Throwable erro) {
            falhas++;
            ultimaFalha = erro.getClass().getSimpleName();
        }
    }
}
