package com.simbaproduz.gore.runtime;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;

public final class GoreMedirPose {
    static final long JANELA_NS = 1_000_000_000L;
    static final int JANELAS = 8;
    static final int AMOSTRAS = 400;
    static final int LINHAS_POR_CHAMADA = 4000;
    static final int LINHAS_GUARDADAS = 200_000;
    static final String[] OSSOS = {"Bip01", "Bip01_Pelvis", "Bip01_Spine", "Bip01_Spine1", "Bip01_Neck", "Bip01_Head", "Bip01_L_Clavicle",
        "Bip01_R_Clavicle", "Bip01_L_UpperArm", "Bip01_R_UpperArm", "Bip01_L_Forearm", "Bip01_R_Forearm"};
    static volatile boolean medir;
    private static final Map<Object, Janela> ABERTAS = new LinkedHashMap<>();
    private static final Map<Object, Integer> GOLPES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ArrayDeque<String> LINHAS = new ArrayDeque<>();
    private static final Map<SkinningData, int[][]> INDICES = Collections.synchronizedMap(new IdentityHashMap<>());
    private static volatile long descartadas;

    static final class Janela {
        final long t0;
        final int z;
        final int g;
        int amostras;

        Janela(long t0, int z, int g) {
            this.t0 = t0;
            this.z = z;
            this.g = g;
        }
    }

    private GoreMedirPose() {
    }

    static boolean ativo() {
        return medir && GoreChave.ligado();
    }

    static String ligar(boolean ligar) {
        if (ligar && !medir) {
            zerar();
        }
        medir = ligar;
        return ligar ? "ligado" : "desligado";
    }

    static void zerar() {
        synchronized (ABERTAS) {
            ABERTAS.clear();
        }
        synchronized (LINHAS) {
            LINHAS.clear();
        }
        GOLPES.clear();
        descartadas = 0L;
    }

    static String esvaziar() {
        StringBuilder s = new StringBuilder();
        synchronized (LINHAS) {
            for (int i = 0; i < LINHAS_POR_CHAMADA && !LINHAS.isEmpty(); i++) {
                s.append(LINHAS.pollFirst()).append('\n');
            }
        }
        return s.toString();
    }

    static int pendentes() {
        synchronized (LINHAS) {
            return LINHAS.size();
        }
    }

    static int abertas() {
        synchronized (ABERTAS) {
            return ABERTAS.size();
        }
    }

    static String contagem() {
        return "pose_medindo=" + medir + " pose_janelas=" + abertas() + " pose_pendentes=" + pendentes() + " pose_descartadas=" + descartadas;
    }

    private static void linha(String texto) {
        synchronized (LINHAS) {
            if (LINHAS.size() >= LINHAS_GUARDADAS) {
                LINHAS.pollFirst();
                descartadas++;
            }
            LINHAS.addLast(texto);
        }
    }

    static void golpe(IsoZombie zumbi, GoreGolpe.Golpe golpe) {
        if (!medir || zumbi == null || golpe == null || !GoreChave.ligado()) {
            return;
        }
        golpeNa(zumbi, zumbi.getOnlineID(), "|tipo=" + golpe.tipo() + "|arma=" + golpe.categoria() + "|parte=" + golpe.parte() + "|reacao="
                + golpe.reacao(), System.nanoTime(), System.currentTimeMillis());
    }

    static void golpeNa(Object chave, int id, String descricao, long agora, long epoch) {
        if (!medir) {
            return;
        }
        int g = GOLPES.merge(chave, 1, Integer::sum);
        synchronized (ABERTAS) {
            ABERTAS.remove(chave);
            Iterator<Janela> i = ABERTAS.values().iterator();
            while (i.hasNext()) {
                if (agora - i.next().t0 > JANELA_NS) {
                    i.remove();
                }
            }
            while (ABERTAS.size() >= JANELAS) {
                Iterator<Object> velha = ABERTAS.keySet().iterator();
                velha.next();
                velha.remove();
            }
            ABERTAS.put(chave, new Janela(agora, id, g));
        }
        linha("POSE_GOLPE|z=" + id + "|g=" + g + "|epoch=" + epoch + descricao);
    }

    public static void amostrar(Object jogador) {
        if (!medir || !ativo() || !(jogador instanceof AnimationPlayer esqueleto)) {
            return;
        }
        try {
            Object dono = GoreCorpo.dono(esqueleto);
            if (!(dono instanceof IsoZombie)) {
                return;
            }
            synchronized (ABERTAS) {
                if (!ABERTAS.containsKey(dono)) {
                    return;
                }
            }
            SkinningData dados = esqueleto.getSkinningData();
            if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
                return;
            }
            int[][] indices = INDICES.computeIfAbsent(dados, GoreMedirPose::indices);
            int total = esqueleto.getModelTransformsCount();
            float[][] pais = new float[OSSOS.length][];
            float[][] filhos = new float[OSSOS.length][];
            for (int k = 0; k < OSSOS.length; k++) {
                int i = indices[k][0];
                int p = indices[k][1];
                if (i >= 0 && i < total) {
                    filhos[k] = rotacao(esqueleto.getModelTransformAt(i));
                    pais[k] = p >= 0 && p < total ? rotacao(esqueleto.getModelTransformAt(p)) : null;
                }
            }
            int raiz = indices[0][0];
            Matrix4f r = raiz >= 0 && raiz < total ? esqueleto.getModelTransformAt(raiz) : null;
            amostrarNa(dono, System.nanoTime(), pais, filhos, r == null ? null
                    : new float[] {r.m03 * GorePose.METROS_POR_UNIDADE, r.m13 * GorePose.METROS_POR_UNIDADE, r.m23 * GorePose.METROS_POR_UNIDADE});
        } catch (Throwable erro) {
            descartadas++;
        }
    }

    private static int[][] indices(SkinningData dados) {
        int[][] r = new int[OSSOS.length][2];
        List<Integer> hierarquia = dados.skeletonHierarchy;
        for (int k = 0; k < OSSOS.length; k++) {
            Integer i = dados.boneIndices.get(OSSOS[k]);
            r[k][0] = i == null ? -1 : i;
            Integer p = i == null || i >= hierarquia.size() ? null : hierarquia.get(i);
            r[k][1] = p == null ? -1 : p;
        }
        return r;
    }

    static float[] rotacao(Matrix4f m) {
        return new float[] {m.m00, m.m01, m.m02, m.m10, m.m11, m.m12, m.m20, m.m21, m.m22};
    }

    static boolean amostrarNa(Object chave, long agora, float[][] pais, float[][] filhos) {
        return amostrarNa(chave, agora, pais, filhos, null);
    }

    static boolean amostrarNa(Object chave, long agora, float[][] pais, float[][] filhos, float[] raiz) {
        if (!medir) {
            return false;
        }
        Janela j;
        synchronized (ABERTAS) {
            j = ABERTAS.get(chave);
            if (j == null) {
                return false;
            }
            if (agora - j.t0 > JANELA_NS) {
                ABERTAS.remove(chave);
                return false;
            }
            if (j.amostras >= AMOSTRAS) {
                return false;
            }
            j.amostras++;
        }
        StringBuilder s = new StringBuilder("POSE|z=").append(j.z).append("|g=").append(j.g).append("|t=")
                .append(String.format(Locale.ROOT, "%.3f", (agora - j.t0) / 1.0e6));
        for (int k = 0; k < OSSOS.length; k++) {
            if (filhos[k] == null) {
                continue;
            }
            float[] q = quaternioLocal(pais[k], filhos[k]);
            s.append('|').append(OSSOS[k]).append('=').append(q[0]).append(',').append(q[1]).append(',').append(q[2]).append(',').append(q[3]);
        }
        if (raiz != null) {
            s.append("|Bip01_m=").append(String.format(Locale.ROOT, "%.4f,%.4f,%.4f", raiz[0], raiz[1], raiz[2]));
        }
        linha(s.toString());
        return true;
    }

    static float[] quaternioLocal(float[] pai, float[] filho) {
        float[] l = pai == null ? filho.clone() : multiplicar(inversa(pai), filho);
        for (int c = 0; c < 3; c++) {
            float n = (float) Math.sqrt(l[c] * l[c] + l[3 + c] * l[3 + c] + l[6 + c] * l[6 + c]);
            if (n > 1.0e-8f) {
                l[c] /= n;
                l[3 + c] /= n;
                l[6 + c] /= n;
            }
        }
        return quaternio(l);
    }

    static float[] inversa(float[] a) {
        float c00 = a[4] * a[8] - a[5] * a[7];
        float c01 = a[5] * a[6] - a[3] * a[8];
        float c02 = a[3] * a[7] - a[4] * a[6];
        float det = a[0] * c00 + a[1] * c01 + a[2] * c02;
        if (Math.abs(det) < 1.0e-12f) {
            return new float[] {1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
        }
        float d = 1.0f / det;
        return new float[] {c00 * d, (a[2] * a[7] - a[1] * a[8]) * d, (a[1] * a[5] - a[2] * a[4]) * d,
            c01 * d, (a[0] * a[8] - a[2] * a[6]) * d, (a[2] * a[3] - a[0] * a[5]) * d,
            c02 * d, (a[1] * a[6] - a[0] * a[7]) * d, (a[0] * a[4] - a[1] * a[3]) * d};
    }

    static float[] multiplicar(float[] a, float[] b) {
        float[] r = new float[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
            }
        }
        return r;
    }

    static float[] quaternio(float[] r) {
        float x;
        float y;
        float z;
        float w;
        float traco = r[0] + r[4] + r[8];
        if (traco > 0.0f) {
            float s = (float) Math.sqrt(traco + 1.0f) * 2.0f;
            w = 0.25f * s;
            x = (r[7] - r[5]) / s;
            y = (r[2] - r[6]) / s;
            z = (r[3] - r[1]) / s;
        } else if (r[0] > r[4] && r[0] > r[8]) {
            float s = (float) Math.sqrt(1.0f + r[0] - r[4] - r[8]) * 2.0f;
            w = (r[7] - r[5]) / s;
            x = 0.25f * s;
            y = (r[1] + r[3]) / s;
            z = (r[2] + r[6]) / s;
        } else if (r[4] > r[8]) {
            float s = (float) Math.sqrt(1.0f + r[4] - r[0] - r[8]) * 2.0f;
            w = (r[2] - r[6]) / s;
            x = (r[1] + r[3]) / s;
            y = 0.25f * s;
            z = (r[5] + r[7]) / s;
        } else {
            float s = (float) Math.sqrt(1.0f + r[8] - r[0] - r[4]) * 2.0f;
            w = (r[3] - r[1]) / s;
            x = (r[2] + r[6]) / s;
            y = (r[5] + r[7]) / s;
            z = 0.25f * s;
        }
        float n = (float) Math.sqrt(x * x + y * y + z * z + w * w);
        return n < 1.0e-8f ? new float[] {0.0f, 0.0f, 0.0f, 1.0f} : new float[] {x / n, y / n, z / n, w / n};
    }
}
