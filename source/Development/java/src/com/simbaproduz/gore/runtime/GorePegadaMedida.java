package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import zombie.GameWindow;
import zombie.characters.IsoPlayer;
import zombie.core.math.PZMath;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.utils.BoundedQueue;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.Vector3;
import zombie.network.GameClient;

final class GorePegadaMedida {
    static final int HISTORIA = 512;
    static final long ESPERA_MS = 1500L;
    static final long AQUECE_MS = 700L;
    static final float PERTO = 0.45f;
    static final float FOLGA = 0.04f;
    static final float DO_JOGADOR = 3.0f;
    static final float VIZINHANCA = 1.6f;
    static final int VARREDURA = 64;
    static final int PENDENTES_MAXIMAS = 64;
    static final int RESULTADOS_MAXIMOS = 256;
    private static volatile boolean ligada;
    private static long desdeMs;
    private static long quadros;
    private static long longe;
    private static final Map<IsoPlayer, Rastro> RASTROS = new WeakHashMap<>();
    private static final Set<IsoFloorBloodSplat> VISTAS = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final List<Marca> PENDENTES = new ArrayList<>();
    private static final List<String> RESULTADOS = new ArrayList<>();
    private static final Vector3 VETOR = new Vector3();

    private GorePegadaMedida() {
    }

    static final class Rastro {
        final long[] t = new long[HISTORIA];
        final float[] x = new float[HISTORIA * 2];
        final float[] y = new float[HISTORIA * 2];
        int n;
        int proximo;

        void somar(long agoraMs, float[] pes) {
            t[proximo] = agoraMs;
            x[proximo * 2] = pes[0];
            y[proximo * 2] = pes[1];
            x[proximo * 2 + 1] = pes[2];
            y[proximo * 2 + 1] = pes[3];
            proximo = (proximo + 1) % HISTORIA;
            n = Math.min(HISTORIA, n + 1);
        }
    }

    record Marca(IsoPlayer quem, float x, float y, int lado, int sola, long viuMs) {
    }

    static String ligar(boolean valor) {
        ligada = valor;
        desdeMs = System.currentTimeMillis();
        RASTROS.clear();
        VISTAS.clear();
        PENDENTES.clear();
        if (valor) {
            RESULTADOS.clear();
            quadros = 0L;
            longe = 0L;
        }
        return valor ? "ligado" : "desligado";
    }

    static long[] pisou(long[] t, float[] x, float[] y, int n, int lado, float mx, float my, long deMs, long ateMs, float perto, float folga) {
        float menor = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (t[i] < deMs || t[i] > ateMs) {
                continue;
            }
            float d = (float) Math.hypot(x[i * 2 + lado] - mx, y[i * 2 + lado] - my);
            menor = Math.min(menor, d);
        }
        if (menor > perto) {
            return new long[] {0L, 0L, menor == Float.MAX_VALUE ? -1L : (long) (menor * 1000.0f)};
        }
        long quando = Long.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (t[i] < deMs || t[i] > ateMs) {
                continue;
            }
            float d = (float) Math.hypot(x[i * 2 + lado] - mx, y[i * 2 + lado] - my);
            if (d <= menor + folga) {
                quando = Math.min(quando, t[i]);
            }
        }
        return new long[] {1L, quando, (long) (menor * 1000.0f)};
    }

    static void quadro() {
        if (!ligada) {
            return;
        }
        try {
            if (!GameClient.client || Thread.currentThread() != GameWindow.gameThread) {
                return;
            }
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
            if (celula == null) {
                return;
            }
            long agora = System.currentTimeMillis();
            quadros++;
            List<?> todos = GoreJogo.jogadoresDoCliente(GameClient.instance);
            for (int k = 0; todos != null && k < todos.size(); k++) {
                IsoPlayer p = todos.get(k) instanceof IsoPlayer jogador ? jogador : null;
                if (p == null || p.isLocalPlayer() || p.isDead()) {
                    continue;
                }
                float[] pes = lerPes(p);
                if (pes == null) {
                    continue;
                }
                Rastro r = RASTROS.get(p);
                if (r == null) {
                    r = new Rastro();
                    RASTROS.put(p, r);
                }
                r.somar(agora, pes);
                olhar(celula, p, agora);
            }
            resolver(agora);
        } catch (Throwable erro) {
            ligada = false;
            RESULTADOS.add("falha:" + erro.getClass().getSimpleName());
        }
    }

    static float[] lerPes(IsoPlayer p) {
        AnimationPlayer ap = p.getAnimationPlayer();
        if (ap == null || !ap.isReady() || !p.hasActiveModel()) {
            return null;
        }
        int[] i = GorePegada.indices(ap.getSkinningData());
        if (i == null || i[3] >= ap.getModelTransformsCount()) {
            return null;
        }
        float[] pes = new float[4];
        for (int lado = 0; lado < 2; lado++) {
            Model.boneToWorldCoords(p, i[lado * 2], VETOR);
            float ax = VETOR.x;
            float ay = VETOR.y;
            Model.boneToWorldCoords(p, i[lado * 2 + 1], VETOR);
            pes[lado * 2] = ax + (VETOR.x - ax) * GorePegada.CENTRO_DO_PE;
            pes[lado * 2 + 1] = ay + (VETOR.y - ay) * GorePegada.CENTRO_DO_PE;
        }
        return pes;
    }

    static void olhar(IsoCell celula, IsoPlayer p, long agora) {
        int nivel = PZMath.fastfloor(p.getZ());
        IsoChunk c1 = null;
        IsoChunk c2 = null;
        IsoChunk c3 = null;
        for (int dy = -1; dy <= 1; dy += 2) {
            for (int dx = -1; dx <= 1; dx += 2) {
                IsoGridSquare q = celula.getGridSquare(PZMath.fastfloor(p.getX() + dx * VIZINHANCA), PZMath.fastfloor(p.getY() + dy * VIZINHANCA), nivel);
                IsoChunk c = q == null ? null : q.getChunk();
                if (c == null || c == c1 || c == c2 || c == c3) {
                    continue;
                }
                if (c1 == null) {
                    c1 = c;
                } else if (c2 == null) {
                    c2 = c;
                } else if (c3 == null) {
                    c3 = c;
                }
                olharPedaco(c, p, agora);
            }
        }
    }

    static void olharPedaco(IsoChunk c, IsoPlayer p, long agora) {
        BoundedQueue<IsoFloorBloodSplat> lista = c.floorBloodSplats;
        int n = lista == null ? 0 : lista.size();
        for (int i = n - 1, vistos = 0; i >= 0 && vistos < VARREDURA; i--, vistos++) {
            IsoFloorBloodSplat s = lista.get(i);
            if (s == null || !GorePegadaTipos.ehPegada(s.type) || !VISTAS.add(s)) {
                continue;
            }
            if (agora - desdeMs < AQUECE_MS) {
                continue;
            }
            float desloca = GorePegada.compensacao(s.z);
            float x = c.wx * 8 + s.x - desloca;
            float y = c.wy * 8 + s.y - desloca;
            if (Math.hypot(x - p.getX(), y - p.getY()) > DO_JOGADOR || PENDENTES.size() >= PENDENTES_MAXIMAS) {
                continue;
            }
            PENDENTES.add(new Marca(p, x, y, GorePegadaTipos.pe(s.type), GorePegadaTipos.sola(s.type), agora));
        }
    }

    static void resolver(long agora) {
        for (int k = PENDENTES.size() - 1; k >= 0; k--) {
            Marca m = PENDENTES.get(k);
            if (agora - m.viuMs() < ESPERA_MS && agora >= m.viuMs()) {
                continue;
            }
            PENDENTES.remove(k);
            Rastro r = RASTROS.get(m.quem());
            if (r == null || RESULTADOS.size() >= RESULTADOS_MAXIMOS) {
                continue;
            }
            long[] achado = pisou(r.t, r.x, r.y, r.n, m.lado(), m.x(), m.y(), m.viuMs() - ESPERA_MS, m.viuMs() + ESPERA_MS, PERTO, FOLGA);
            if (achado[0] == 0L) {
                longe++;
                continue;
            }
            RESULTADOS.add(String.format(Locale.ROOT, "%d:%d:%d:%d", achado[1] - m.viuMs(), m.lado(), m.sola(), achado[2]));
        }
    }

    static String deZumbi(String resumo) {
        return resumo.replace("zumbi_", "").replace('=', ':').replace(' ', ';');
    }

    static String esvaziar() {
        StringBuilder s = new StringBuilder("ligada=").append(ligada).append("|zumbi=").append(deZumbi(GorePegada.resumoDeZumbi())).append("|quadros=").append(quadros).append("|pendentes=").append(PENDENTES.size())
                .append("|longe=").append(longe).append("|n=").append(RESULTADOS.size()).append("|lista=");
        for (int i = 0; i < RESULTADOS.size(); i++) {
            s.append(i == 0 ? "" : ",").append(RESULTADOS.get(i));
        }
        RESULTADOS.clear();
        return s.toString();
    }
}
