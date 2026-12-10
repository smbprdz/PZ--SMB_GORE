package com.simbaproduz.gore.runtime;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class GoreAtraso {
    static final int GUARDADOS = 256;
    static final long LEMBRAR_GOLPE_MS = 5000L;
    private static final Map<Long, long[]> GOLPES_SEM_ACERTO = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, long[]> maisVelho) {
            return size() > GUARDADOS;
        }
    });
    private static final Medida CORPO = new Medida();
    private static final Medida TIRO = new Medida();

    private GoreAtraso() {
    }

    static final class Medida {
        private final long[] atrasos = new long[GUARDADOS];
        private int guardados;
        private int proximo;
        private long naHora;
        private long tarde;

        synchronized void naHora() {
            naHora++;
        }

        synchronized void tarde(long atraso) {
            tarde++;
            atrasos[proximo] = atraso;
            proximo = (proximo + 1) % GUARDADOS;
            guardados = Math.min(guardados + 1, GUARDADOS);
        }

        synchronized String texto() {
            long[] ordenados = Arrays.copyOf(atrasos, guardados);
            Arrays.sort(ordenados);
            return naHora + "/" + tarde + "/" + percentil(ordenados, 50) + "/" + percentil(ordenados, 95) + "/"
                    + (ordenados.length == 0 ? 0L : ordenados[ordenados.length - 1]);
        }

        synchronized long tarde() {
            return tarde;
        }

        synchronized void zerar() {
            guardados = 0;
            proximo = 0;
            naHora = 0;
            tarde = 0;
        }
    }

    static long percentil(long[] ordenados, int p) {
        if (ordenados.length == 0) {
            return 0L;
        }
        int i = (int) Math.ceil(p / 100.0 * ordenados.length) - 1;
        return ordenados[Math.max(0, Math.min(ordenados.length - 1, i))];
    }

    static void golpeSemAcerto(long chave, long quando, boolean tiro) {
        GOLPES_SEM_ACERTO.put(chave, new long[] {quando, tiro ? 1L : 0L});
    }

    static void golpeComAcerto(boolean tiro) {
        (tiro ? TIRO : CORPO).naHora();
    }

    static boolean acertoChegou(long chave, long quando) {
        long[] golpe = GOLPES_SEM_ACERTO.remove(chave);
        if (golpe == null || quando - golpe[0] > LEMBRAR_GOLPE_MS) {
            return false;
        }
        (golpe[1] == 1L ? TIRO : CORPO).tarde(Math.max(0L, quando - golpe[0]));
        return true;
    }

    static void zerar() {
        GOLPES_SEM_ACERTO.clear();
        CORPO.zerar();
        TIRO.zerar();
    }

    static long chegaramTarde() {
        return CORPO.tarde() + TIRO.tarde();
    }

    static String contagem() {
        return "acerto_atraso_corpo=" + CORPO.texto() + " acerto_atraso_tiro=" + TIRO.texto() + " fase_chegou_tarde=" + chegaramTarde();
    }
}
