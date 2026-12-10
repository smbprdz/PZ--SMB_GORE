package com.simbaproduz.gore.runtime;

import java.util.Arrays;

public final class GorePegadaTipos {
    public static final String MANCHA = "zombie/iso/IsoFloorBloodSplat";
    static final String DONO = "com/simbaproduz/gore/runtime/GorePegadaTipos";
    static final String LISTA = "FLOOR_BLOOD_TYPES";
    static final String DESCRITOR_DA_LISTA = "[Ljava/lang/String;";
    static final int TROCAS = 2;
    static final int DO_JOGO = 21;
    static final int DIRECOES = 8;
    static final int VARIANTES = 6;
    static final int PES = 2;
    static final int SOLAS = 2;
    static final int PRIMEIRA = 21;
    static final int PEGADAS = SOLAS * PES * VARIANTES * DIRECOES;
    static final int ULTIMA = PRIMEIRA + PEGADAS - 1;
    static final int PRIMEIRO_PNEU = ULTIMA + 1;
    static final int VARIANTES_DO_PNEU = 4;
    static final int ULTIMO_PNEU = PRIMEIRO_PNEU + VARIANTES_DO_PNEU * DIRECOES - 1;
    static final int TOTAL = ULTIMO_PNEU + 1;
    static final int SAPATO = 0;
    static final int DESCALCO = 1;
    static final int ESQUERDO = 0;
    static final int DIREITO = 1;
    static final int CHEIA = 0;
    static final int ESCORREGADA = 1;
    static final int PARCIAL = 2;
    static final int PONTA = 3;
    static final int CALCANHAR = 4;
    static final int FALHADA = 5;
    static final String[] SOLA = {"sapato", "descalco"};
    static final String[] PE = {"esq", "dir"};
    static final String[] VARIANTE = {"cheia", "escorregada", "parcial", "ponta", "calcanhar", "falhada"};
    static final String[] VARIANTE_DO_PNEU = {"cheia", "derrapada", "parcial", "falhada"};
    static final String PREFIXO = "smbgore_pegada_";
    static final String PREFIXO_DO_PNEU = "smbgore_pneu_";
    private static volatile int estendida;

    private GorePegadaTipos() {
    }

    static String contagem() {
        return "pegada_lista_estendida=" + estendida;
    }

    static int tipo(int sola, int pe, int variante, int direcao) {
        return PRIMEIRA + sola * PES * VARIANTES * DIRECOES + pe * VARIANTES * DIRECOES + variante * DIRECOES + Math.floorMod(direcao, DIRECOES);
    }

    static int tipoDoPneu(int variante, int direcao) {
        return PRIMEIRO_PNEU + variante * DIRECOES + Math.floorMod(direcao, DIRECOES);
    }

    static boolean ehPegada(int tipo) {
        return tipo >= PRIMEIRA && tipo <= ULTIMA;
    }

    static boolean ehPneu(int tipo) {
        return tipo >= PRIMEIRO_PNEU && tipo <= ULTIMO_PNEU;
    }

    static boolean ehDoJogo(int tipo) {
        return tipo >= 0 && tipo < DO_JOGO;
    }

    static int sola(int tipo) {
        return (tipo - PRIMEIRA) / (PES * VARIANTES * DIRECOES);
    }

    static int pe(int tipo) {
        return (tipo - PRIMEIRA) / (VARIANTES * DIRECOES) % PES;
    }

    static int variante(int tipo) {
        return (tipo - PRIMEIRA) / DIRECOES % VARIANTES;
    }

    static int direcaoDoTipo(int tipo) {
        return (tipo - PRIMEIRA) % DIRECOES;
    }

    static String nome(int tipo) {
        if (ehPegada(tipo)) {
            return PREFIXO + SOLA[sola(tipo)] + "_" + PE[pe(tipo)] + "_" + VARIANTE[variante(tipo)] + "_" + direcaoDoTipo(tipo);
        }
        if (ehPneu(tipo)) {
            int i = tipo - PRIMEIRO_PNEU;
            return PREFIXO_DO_PNEU + VARIANTE_DO_PNEU[i / DIRECOES] + "_" + i % DIRECOES;
        }
        return null;
    }

    static int direcao(float fx, float fy) {
        double teta = Math.toDegrees(Math.atan2(fx, -fy));
        if (teta < 0.0) {
            teta += 360.0;
        }
        return (int) Math.round(teta / 45.0) % DIRECOES;
    }

    static int direcaoDoPneu(float fx, float fy) {
        double teta = Math.toDegrees(Math.atan2(fx, -fy));
        teta = ((teta % 180.0) + 180.0) % 180.0;
        return (int) Math.round(teta / 22.5) % DIRECOES;
    }

    public static String[] estender(String[] doJogo) {
        if (doJogo == null || doJogo.length != DO_JOGO) {
            return doJogo;
        }
        String[] lista = Arrays.copyOf(doJogo, TOTAL);
        for (int t = DO_JOGO; t < TOTAL; t++) {
            String n = nome(t);
            lista[t] = n == null ? doJogo[0] : n;
        }
        estendida++;
        return lista;
    }
}
