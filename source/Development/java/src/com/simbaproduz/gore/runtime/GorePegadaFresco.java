package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.math.PZMath;
import zombie.core.utils.BoundedQueue;
import zombie.iso.IsoFloorBloodSplat;

public final class GorePegadaFresco {
    static final float SECO_DEPOIS_DE_HORAS = 20.0f;
    static final long VALE_MS = 1000L;
    static final float RAIO_DO_PE = 0.1f;
    private static final Map<Object, Mapa> MAPAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long consultas;
    private static volatile long semFresco;
    private static volatile long montagens;
    private static volatile long varridas;

    private GorePegadaFresco() {
    }

    static final class Mapa {
        long feitoMs;
        int pegadas;
        int deZumbi;
        int pneus;
        final Map<Integer, float[]> niveis = new HashMap<>();

        float molhado(int nivel, int lx, int ly) {
            float[] q = niveis.get(nivel);
            return q == null || lx < 0 || ly < 0 || lx > 7 || ly > 7 ? 0.0f : q[ly * 8 + lx];
        }
    }

    static String contagem() {
        return "pegada_fresco_consultas=" + consultas + " pegada_fresco_sem=" + semFresco + " pegada_mapas=" + montagens + " pegada_manchas_varridas="
                + varridas + " pegada_mapas_vivos=" + MAPAS.size();
    }

    static boolean podeTerFresco(BoundedQueue<IsoFloorBloodSplat> lista, double agoraHoras) {
        consultas++;
        int n = lista == null ? 0 : lista.size();
        if (n == 0 || agoraHoras - lista.get(n - 1).worldAge >= SECO_DEPOIS_DE_HORAS) {
            semFresco++;
            return false;
        }
        return true;
    }

    static float pesoDaMancha(IsoFloorBloodSplat s) {
        if (GoreCorChao.marca(s.z) != GoreCorChao.MARCA_COMPOSTA) {
            return GorePegadaSola.pesoDoTipo(s.type);
        }
        return s.type == GoreSangueArte.MIOLO ? 1.0f : s.type == GoreSangueArte.LOBULO ? 0.7f : s.type == GoreSangueArte.FRANJA ? 0.3f
                : s.type >= GoreSangueArte.RESPINGO && s.type < GoreSangueArte.MIOLO ? 0.3f : 0.0f;
    }

    static float raioDaMancha(IsoFloorBloodSplat s) {
        int marca = GoreCorChao.marca(s.z);
        if (marca == GoreCorChao.MARCA_COMPOSTA) {
            boolean grande = GoreSangueArte.codigo(s.x, s.y) >= GoreSangueArte.PEQUENOS;
            return s.type == GoreSangueArte.MIOLO ? 0.42f : s.type == GoreSangueArte.LOBULO ? (grande ? 0.24f : 0.15f)
                    : s.type == GoreSangueArte.FRANJA ? 0.25f : 0.2f;
        }
        if (marca != GoreCorChao.MARCA_NOVA) {
            return 0.2f;
        }
        if (s.type == GoreSangueArte.POCA) {
            int qual = GoreSangueArte.codigo(s.x, s.y) & 3;
            return qual == GoreSangueArte.POCA_PESCOCO ? 0.56f : qual == GoreSangueArte.POCA_CORPO ? 0.5f : qual == GoreSangueArte.POCA_MEDIA ? 0.34f : 0.3f;
        }
        if (s.type == GoreSangueArte.ARRASTO) {
            return 0.33f;
        }
        return s.type < GoreSangueArte.PRIMEIRA_PEQUENA ? 0.12f : s.type < GoreSangueArte.GOLPE ? 0.22f : 0.2f;
    }

    static float molhadoEm(BoundedQueue<IsoFloorBloodSplat> lista, float lx, float ly, int nivel, double agoraHoras) {
        float soma = 0.0f;
        int n = lista == null ? 0 : lista.size();
        for (int i = 0; i < n; i++) {
            IsoFloorBloodSplat s = lista.get(i);
            if (s == null || PZMath.fastfloor(s.z) != nivel) {
                continue;
            }
            float peso = pesoDaMancha(s);
            if (peso <= 0.0f) {
                continue;
            }
            float dx = s.x - lx;
            float dy = s.y - ly;
            float r = raioDaMancha(s) + RAIO_DO_PE;
            if (dx * dx + dy * dy > r * r) {
                continue;
            }
            float w = peso * GoreCorChao.molhado((float) (agoraHoras - s.worldAge));
            if (w > 0.001f) {
                soma += w;
            }
        }
        return soma;
    }

    static Mapa montar(BoundedQueue<IsoFloorBloodSplat> lista, double agoraHoras, long agoraMs) {
        Mapa m = new Mapa();
        m.feitoMs = agoraMs;
        int n = lista == null ? 0 : lista.size();
        for (int i = 0; i < n; i++) {
            IsoFloorBloodSplat s = lista.get(i);
            if (s == null) {
                continue;
            }
            if (GorePegadaTipos.ehPegada(s.type)) {
                m.pegadas++;
                continue;
            }
            if (GorePegadaTipos.ehPneu(s.type)) {
                m.pneus++;
                continue;
            }
            float peso = pesoDaMancha(s);
            if (peso <= 0.0f) {
                continue;
            }
            float w = peso * GoreCorChao.molhado((float) (agoraHoras - s.worldAge));
            if (w <= 0.001f) {
                continue;
            }
            int lx = PZMath.fastfloor(s.x);
            int ly = PZMath.fastfloor(s.y);
            if (lx < 0 || ly < 0 || lx > 7 || ly > 7) {
                continue;
            }
            m.niveis.computeIfAbsent(PZMath.fastfloor(s.z), k -> new float[64])[ly * 8 + lx] += w;
        }
        montagens++;
        varridas += n;
        return m;
    }

    static Mapa mapa(Object chave, BoundedQueue<IsoFloorBloodSplat> lista, double agoraHoras, long agoraMs) {
        synchronized (MAPAS) {
            Mapa m = MAPAS.get(chave);
            if (m != null && agoraMs >= m.feitoMs && agoraMs - m.feitoMs < VALE_MS) {
                return m;
            }
            Mapa novo = montar(lista, agoraHoras, agoraMs);
            if (m != null) {
                novo.deZumbi = Math.min(m.deZumbi, novo.pegadas);
            }
            MAPAS.put(chave, novo);
            return novo;
        }
    }

    static void plantou(Object chave, boolean zumbi, boolean pneu) {
        synchronized (MAPAS) {
            Mapa m = MAPAS.get(chave);
            if (m == null) {
                return;
            }
            if (pneu) {
                m.pneus++;
            } else {
                m.pegadas++;
                if (zumbi) {
                    m.deZumbi++;
                }
            }
        }
    }

    static void esquecerTudo() {
        MAPAS.clear();
    }
}
