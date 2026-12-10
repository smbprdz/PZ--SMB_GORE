package com.simbaproduz.gore.runtime;

import java.util.Map;
import java.util.TreeMap;

public final class GoreTempo {
    static final long DESLIGADO = Long.MIN_VALUE;
    static final int PROFUNDIDADE = 32;
    static final int N = 0;
    static final int SOMA = 1;
    static final int MAXIMO = 2;
    static final int PRIMEIRO = 3;
    static final int PRIMEIRO_TOTAL = 4;
    static final int PRIMEIRO_MS = 5;
    static final int REGIME_N = 6;
    static final int REGIME_SOMA = 7;
    static final int REGIME_MAXIMO = 8;
    static final int LENTOS = 9;
    static final int MAXIMO_TOTAL = 10;
    static final int BALDE_ZERO = 11;
    static final int BALDES = 160;
    static final long LIMIAR_PADRAO_NS = 2_000_000L;
    static final long LIMIAR_QUADRO_PADRAO_NS = 50_000_000L;
    static final long[] QUADRO_ACIMA_NS = {16_700_000L, 33_400_000L, 50_000_000L, 100_000_000L};
    static volatile boolean medir;
    static volatile long limiarNs = LIMIAR_PADRAO_NS;
    static volatile long limiarQuadroNs = LIMIAR_QUADRO_PADRAO_NS;
    private static final Map<String, long[]> GANCHOS = new TreeMap<>();
    private static final ThreadLocal<long[]> PILHA = ThreadLocal.withInitial(() -> new long[PROFUNDIDADE + 1]);
    private static final long[] QUADROS = new long[6 + QUADRO_ACIMA_NS.length + BALDES];
    private static long ultimoQuadro;
    private static volatile long falhas;

    private GoreTempo() {
    }

    static long comecar() {
        if (!medir) {
            return DESLIGADO;
        }
        long[] pilha = PILHA.get();
        int nivel = (int) pilha[PROFUNDIDADE];
        if (nivel < PROFUNDIDADE) {
            pilha[nivel] = 0L;
        }
        pilha[PROFUNDIDADE] = nivel + 1;
        return System.nanoTime();
    }

    static void terminar(String gancho, long inicio) {
        if (inicio == DESLIGADO) {
            return;
        }
        try {
            long total = System.nanoTime() - inicio;
            long[] pilha = PILHA.get();
            int nivel = (int) pilha[PROFUNDIDADE] - 1;
            pilha[PROFUNDIDADE] = Math.max(0, nivel);
            long filhos = nivel >= 0 && nivel < PROFUNDIDADE ? pilha[nivel] : 0L;
            if (nivel > 0 && nivel <= PROFUNDIDADE) {
                pilha[nivel - 1] += total;
            }
            somar(gancho, Math.max(0L, total - filhos), total, Math.max(0, nivel), inicio, Thread.currentThread().getName());
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void somar(String gancho, long proprio, long total, int nivel, long inicio, String linha) {
        boolean primeiro;
        long lentos;
        synchronized (GANCHOS) {
            long[] g = GANCHOS.computeIfAbsent(gancho, k -> new long[BALDE_ZERO + BALDES]);
            primeiro = g[N] == 0L;
            g[N]++;
            g[SOMA] += proprio;
            g[MAXIMO] = Math.max(g[MAXIMO], proprio);
            g[MAXIMO_TOTAL] = Math.max(g[MAXIMO_TOTAL], total);
            if (primeiro) {
                g[PRIMEIRO] = proprio;
                g[PRIMEIRO_TOTAL] = total;
                g[PRIMEIRO_MS] = System.currentTimeMillis() - total / 1_000_000L;
            } else {
                g[REGIME_N]++;
                g[REGIME_SOMA] += proprio;
                g[REGIME_MAXIMO] = Math.max(g[REGIME_MAXIMO], proprio);
                g[BALDE_ZERO + balde(proprio / 1000L)]++;
            }
            if (total >= limiarNs) {
                g[LENTOS]++;
            }
            lentos = g[LENTOS];
        }
        if (total >= limiarNs && GoreRegistro.ligado()) {
            GoreRegistro.anotar("tempo_lento", "g=" + gancho + "|us=" + total / 1000L + "|proprio_us=" + proprio / 1000L + "|nivel=" + nivel
                    + "|linha=" + String.valueOf(linha).replace('|', '/') + "|inicio_ms=" + (System.currentTimeMillis() - total / 1_000_000L)
                    + "|inicio_ns=" + inicio + "|primeiro=" + primeiro + "|lento_n=" + lentos);
        }
    }

    static void quadro() {
        if (medir) {
            quadroEm(System.nanoTime());
        }
    }

    static void quadroEm(long agora) {
        try {
            long dt;
            long n;
            synchronized (QUADROS) {
                long antes = ultimoQuadro;
                ultimoQuadro = agora;
                if (antes == 0L || agora <= antes) {
                    return;
                }
                dt = agora - antes;
                n = ++QUADROS[0];
                QUADROS[1] += dt;
                QUADROS[2] = Math.max(QUADROS[2], dt);
                for (int k = 0; k < QUADRO_ACIMA_NS.length; k++) {
                    if (dt > QUADRO_ACIMA_NS[k]) {
                        QUADROS[6 + k]++;
                    }
                }
                QUADROS[6 + QUADRO_ACIMA_NS.length + balde(dt / 1000L)]++;
            }
            if (dt >= limiarQuadroNs && GoreRegistro.ligado()) {
                GoreRegistro.anotar("quadro_lento", "us=" + dt / 1000L + "|inicio_ms=" + (System.currentTimeMillis() - dt / 1_000_000L) + "|inicio_ns="
                        + (agora - dt) + "|q=" + n);
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static int balde(long us) {
        if (us < 16L) {
            return (int) Math.max(0L, us);
        }
        int oitava = 63 - Long.numberOfLeadingZeros(us);
        int sub = (int) ((us >>> (oitava - 2)) & 3L);
        return Math.min(BALDES - 1, 16 + (oitava - 4) * 4 + sub);
    }

    static long topoDoBalde(int b) {
        if (b < 16) {
            return b;
        }
        int oitava = (b - 16) / 4 + 4;
        int sub = (b - 16) % 4;
        return ((5L + sub) << (oitava - 2)) - 1L;
    }

    static long quantil(long[] dados, int desde, long n, double q, long maximo) {
        if (n <= 0L) {
            return 0L;
        }
        long alvo = Math.max(1L, (long) Math.ceil(q * n));
        long acumulado = 0L;
        for (int b = 0; b < BALDES; b++) {
            acumulado += dados[desde + b];
            if (acumulado >= alvo) {
                return Math.min(topoDoBalde(b), maximo);
            }
        }
        return maximo;
    }

    static void zerar() {
        synchronized (GANCHOS) {
            GANCHOS.clear();
        }
        synchronized (QUADROS) {
            java.util.Arrays.fill(QUADROS, 0L);
            ultimoQuadro = 0L;
        }
    }

    static long[] ler(String gancho) {
        synchronized (GANCHOS) {
            long[] g = GANCHOS.get(gancho);
            return g == null ? null : g.clone();
        }
    }

    static long[] quadros() {
        synchronized (QUADROS) {
            return QUADROS.clone();
        }
    }

    static String contagem() {
        StringBuilder s = new StringBuilder("tempo_medindo=").append(medir);
        synchronized (GANCHOS) {
            for (Map.Entry<String, long[]> e : GANCHOS.entrySet()) {
                long[] g = e.getValue();
                s.append(" tempo_").append(e.getKey()).append('=').append(g[N]).append('/').append(g[SOMA] / 1000L).append('/').append(g[MAXIMO] / 1000L);
            }
        }
        return s.toString();
    }

    static void anotarResumo() {
        if (!GoreRegistro.ligado()) {
            return;
        }
        try {
            for (String linha : resumo().split("\n")) {
                GoreRegistro.anotar("tempo_resumo", linha);
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String resumo() {
        StringBuilder s = new StringBuilder("MEDIDA|medindo=").append(medir).append("|limiar_us=").append(limiarNs / 1000L).append("|limiar_quadro_us=")
                .append(limiarQuadroNs / 1000L).append("|agora_ms=").append(System.currentTimeMillis()).append("|agora_ns=").append(System.nanoTime())
                .append("|falhas=").append(falhas);
        long[] q = quadros();
        int desde = 6 + QUADRO_ACIMA_NS.length;
        s.append("\nQUADROS|n=").append(q[0]).append("|media_us=").append(q[0] == 0L ? 0L : q[1] / q[0] / 1000L).append("|p50_us=")
                .append(quantil(q, desde, q[0], 0.50, q[2] / 1000L)).append("|p95_us=").append(quantil(q, desde, q[0], 0.95, q[2] / 1000L)).append("|p99_us=")
                .append(quantil(q, desde, q[0], 0.99, q[2] / 1000L)).append("|max_us=").append(q[2] / 1000L);
        for (int k = 0; k < QUADRO_ACIMA_NS.length; k++) {
            s.append("|acima_").append(QUADRO_ACIMA_NS[k] / 100_000L).append("=").append(q[6 + k]);
        }
        synchronized (GANCHOS) {
            for (Map.Entry<String, long[]> e : GANCHOS.entrySet()) {
                long[] g = e.getValue();
                s.append("\nTEMPO|g=").append(e.getKey()).append("|n=").append(g[N]).append("|primeiro_us=").append(g[PRIMEIRO] / 1000L)
                        .append("|primeiro_total_us=").append(g[PRIMEIRO_TOTAL] / 1000L).append("|primeiro_ms=").append(g[PRIMEIRO_MS]).append("|regime_n=")
                        .append(g[REGIME_N]).append("|media_us=").append(g[REGIME_N] == 0L ? 0L : g[REGIME_SOMA] / g[REGIME_N] / 1000L).append("|p95_us=")
                        .append(quantil(g, BALDE_ZERO, g[REGIME_N], 0.95, g[REGIME_MAXIMO] / 1000L)).append("|max_us=").append(g[REGIME_MAXIMO] / 1000L)
                        .append("|max_total_us=").append(g[MAXIMO_TOTAL] / 1000L).append("|soma_us=").append(g[SOMA] / 1000L).append("|lentos=").append(g[LENTOS]);
            }
        }
        return s.toString();
    }
}
