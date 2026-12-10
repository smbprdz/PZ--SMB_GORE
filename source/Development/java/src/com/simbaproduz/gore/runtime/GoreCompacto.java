package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;

public final class GoreCompacto {
    public static final String PREFIXO = "SMBGore_";
    public static final String CAMPO = "smbChaves";
    static final int OSSOS = 60;
    static final Set<String> OSSOS_DE_DESLOCAMENTO = Set.of(GorePose.OSSO_DEFERIDO, "Translation_Data", "Dummy01");
    static final long MAX21 = (1L << 21) - 1L;
    static final float CURTO = 32767.0f;
    static final float DO_CURTO = 1.0f / 32767.0f;
    private static volatile long compactados;
    private static volatile long recusados;
    private static volatile long chavesCompactas;
    private static volatile long bytesCompactos;

    final String[] nomes = new String[OSSOS];
    final int[] quantos = new int[OSSOS];
    final float[][] tempos = new float[OSSOS][];
    final long[][] giros = new long[OSSOS][];
    final long[][] posicoes = new long[OSSOS][];
    final float[] base = new float[OSSOS * 3];
    final float[] degrau = new float[OSSOS * 3];
    final float[] escala = new float[OSSOS * 3];
    long chaves;
    long bytes;

    private GoreCompacto() {
    }

    static String contagem() {
        return "clipes_compactos=" + compactados + " clipes_sem_compactar=" + recusados + " chaves_compactas=" + chavesCompactas
                + " bytes_compactos=" + bytesCompactos;
    }

    static GoreCompacto de(AnimationClip clipe) {
        return clipe == null ? null : GoreNatural.compacto(clipe);
    }

    public static AnimationClip compactar(AnimationClip clipe) {
        try {
            if (clipe == null || clipe.name == null || !clipe.name.startsWith(PREFIXO) || clipe.isRagdoll) {
                return clipe;
            }
            GoreCompacto c = medir(clipe);
            if (c == null) {
                recusados++;
                return clipe;
            }
            AnimationClip novo = new AnimationClip(clipe.getDuration(), pontasDaRaiz(clipe, c), clipe.name, clipe.keepLastFrame, clipe.isRagdoll);
            GoreNatural.guardarCompacto(novo, c);
            compactados++;
            chavesCompactas += c.chaves;
            bytesCompactos += c.bytes;
            return novo;
        } catch (Throwable erro) {
            recusados++;
            return clipe;
        }
    }

    static List<Keyframe> pontasDaRaiz(AnimationClip clipe, GoreCompacto c) {
        List<Keyframe> pontas = new ArrayList<>();
        for (int i = 0; i < OSSOS; i++) {
            if (c.nomes[i] != null && OSSOS_DE_DESLOCAMENTO.contains(c.nomes[i])) {
                Keyframe[] chaves = clipe.getBoneFramesAt(i);
                pontas.addAll(chaves.length > 1 ? List.of(chaves[0], chaves[chaves.length - 1]) : List.of(chaves));
            }
        }
        return pontas;
    }

    static GoreCompacto medir(AnimationClip clipe) {
        GoreCompacto c = new GoreCompacto();
        long bytes = 16L + 8L * 11 + 5L * (16L + 4L * OSSOS) + 3L * (16L + 8L * OSSOS);
        for (int i = 0; i < OSSOS; i++) {
            Keyframe[] chaves = clipe.getBoneFramesAt(i);
            int n = chaves.length;
            c.quantos[i] = n;
            c.escala[i * 3] = 1.0f;
            c.escala[i * 3 + 1] = 1.0f;
            c.escala[i * 3 + 2] = 1.0f;
            if (n == 0) {
                continue;
            }
            Keyframe primeira = chaves[0];
            if (primeira.rotation == null || primeira.position == null) {
                return null;
            }
            c.nomes[i] = primeira.boneName;
            float[] menor = {primeira.position.x, primeira.position.y, primeira.position.z};
            float[] maior = {primeira.position.x, primeira.position.y, primeira.position.z};
            boolean parada = true;
            for (int k = 0; k < n; k++) {
                Keyframe chave = chaves[k];
                if (chave.rotation == null || chave.position == null || k > 0 && !(chave.time > chaves[k - 1].time)
                        || !mesmaEscala(chave.scale, primeira.scale)) {
                    return null;
                }
                float[] v = {chave.position.x, chave.position.y, chave.position.z};
                for (int e = 0; e < 3; e++) {
                    menor[e] = Math.min(menor[e], v[e]);
                    maior[e] = Math.max(maior[e], v[e]);
                    parada &= v[e] == menor[e] && v[e] == maior[e];
                }
            }
            float[] tempos = new float[n];
            for (int k = 0; k < n; k++) {
                tempos[k] = chaves[k].time;
            }
            for (int j = 0; j < i && c.tempos[i] == null; j++) {
                if (java.util.Arrays.equals(c.tempos[j], tempos)) {
                    c.tempos[i] = c.tempos[j];
                }
            }
            if (c.tempos[i] == null) {
                c.tempos[i] = tempos;
                bytes += 16L + 4L * n;
            }
            if (primeira.scale != null) {
                c.escala[i * 3] = primeira.scale.x;
                c.escala[i * 3 + 1] = primeira.scale.y;
                c.escala[i * 3 + 2] = primeira.scale.z;
            }
            long[] giros = new long[n];
            for (int k = 0; k < n; k++) {
                giros[k] = empacotar(chaves[k].rotation);
            }
            c.giros[i] = giros;
            bytes += 16L + 8L * n;
            for (int e = 0; e < 3; e++) {
                c.base[i * 3 + e] = menor[e];
                c.degrau[i * 3 + e] = parada || maior[e] == menor[e] ? 0.0f : (maior[e] - menor[e]) / MAX21;
            }
            if (!parada) {
                long[] posicoes = new long[n];
                for (int k = 0; k < n; k++) {
                    posicoes[k] = empacotar(c, i, chaves[k].position);
                }
                c.posicoes[i] = posicoes;
                bytes += 16L + 8L * n;
            }
            c.chaves += n;
        }
        c.bytes = bytes;
        return c;
    }

    static boolean mesmaEscala(Vector3f a, Vector3f b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.x == b.x && a.y == b.y && a.z == b.z;
    }

    static long empacotar(Quaternion q) {
        float tamanho = (float) Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w);
        float k = tamanho > 0.0f ? 1.0f / tamanho : 1.0f;
        return curto(q.x * k) | curto(q.y * k) << 16 | curto(q.z * k) << 32 | curto(q.w * k) << 48;
    }

    static long curto(float v) {
        return (long) Math.round(Math.max(-1.0f, Math.min(1.0f, v)) * CURTO) & 0xFFFFL;
    }

    static long empacotar(GoreCompacto c, int osso, Vector3f p) {
        float[] v = {p.x, p.y, p.z};
        long r = 0L;
        for (int e = 0; e < 3; e++) {
            float d = c.degrau[osso * 3 + e];
            long q = d > 0.0f ? Math.round((v[e] - c.base[osso * 3 + e]) / d) : 0L;
            r |= Math.max(0L, Math.min(MAX21, q)) << (21 * e);
        }
        return r;
    }

    static void abrir(long c, Quaternion q) {
        q.set((short) c * DO_CURTO, (short) (c >>> 16) * DO_CURTO, (short) (c >>> 32) * DO_CURTO, (short) (c >>> 48) * DO_CURTO);
    }

    void posicao(int osso, int k, Vector3f p) {
        int i = osso * 3;
        long[] posicoes = this.posicoes[osso];
        if (posicoes == null) {
            p.set(base[i], base[i + 1], base[i + 2]);
            return;
        }
        long r = posicoes[k];
        p.set(base[i] + (r & MAX21) * degrau[i], base[i + 1] + ((r >>> 21) & MAX21) * degrau[i + 1],
                base[i + 2] + ((r >>> 42) & MAX21) * degrau[i + 2]);
    }

    void amostrar(int osso, float tempo, boolean interpolar, Vector3f p, Quaternion q, Vector3f s) {
        int n = quantos[osso];
        if (n == 0) {
            if (p != null) {
                p.set(0.0f, 0.0f, 0.0f);
            }
            if (q != null) {
                q.setIdentity();
            }
            if (s != null) {
                s.set(1.0f, 1.0f, 1.0f);
            }
            return;
        }
        int de = 0;
        int para = 0;
        float del = 0.0f;
        float[] ts = tempos[osso];
        if (n > 1 && tempo > ts[0]) {
            if (tempo >= ts[n - 1]) {
                de = n - 2;
            } else {
                int achado = java.util.Arrays.binarySearch(ts, 0, n, tempo);
                de = Math.max(0, Math.min(n - 2, (achado >= 0 ? achado : -achado - 1) - 1));
            }
            para = de + 1;
            del = (tempo - ts[de]) / (ts[para] - ts[de]);
            if (!interpolar) {
                de = para;
            }
        }
        long[] giros = this.giros[osso];
        if (q != null) {
            if (de == para) {
                abrir(giros[para], q);
            } else {
                abrir(giros[de], q);
                float ax = q.x;
                float ay = q.y;
                float az = q.z;
                float aw = q.w;
                abrir(giros[para], q);
                float bx = q.x;
                float by = q.y;
                float bz = q.z;
                float bw = q.w;
                double dot = ax * bx + ay * by + az * bz + aw * bw;
                double absDot = dot < 0.0 ? -dot : dot;
                double s0 = 1.0f - del;
                double s1 = del;
                if (1.0 - absDot > 0.1) {
                    double angulo = Math.acos(absDot);
                    double inverso = 1.0 / Math.sin(angulo);
                    s0 = Math.sin(angulo * (1.0 - del)) * inverso;
                    s1 = Math.sin(angulo * del) * inverso;
                }
                if (dot < 0.0) {
                    s1 = -s1;
                }
                q.set((float) (s0 * ax + s1 * bx), (float) (s0 * ay + s1 * by), (float) (s0 * az + s1 * bz), (float) (s0 * aw + s1 * bw));
            }
        }
        if (p != null) {
            if (de == para || posicoes[osso] == null) {
                posicao(osso, para, p);
            } else {
                posicao(osso, de, p);
                float ax = p.x;
                float ay = p.y;
                float az = p.z;
                posicao(osso, para, p);
                p.set(ax + (p.x - ax) * del, ay + (p.y - ay) * del, az + (p.z - az) * del);
            }
        }
        if (s != null) {
            int i = osso * 3;
            s.set(escala[i], escala[i + 1], escala[i + 2]);
        }
    }
}
