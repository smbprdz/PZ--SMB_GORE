package com.simbaproduz.gore.runtime;

import se.krka.kahlua.vm.KahluaTable;

public final class GorePegadaSola {
    static final float FIM = 0.16f;
    static final float LIMIAR_DE_PEGA = 0.12f;
    static final float SECA_MAIS_RAPIDO = 4.0f;
    static final float CHUVA_GASTA = 3.0f;
    static final float VISIVEL_MINIMO = 0.05f;
    static final float LAVOU_ABAIXO_DE = 0.5f;
    static final String[] MATERIAIS = {"Ceramic", "Wood", "Metal", "Concrete", "Carpet", "BrokenGlass", "Dirt", "Grass", "Gravel", "Sand", "Snow",
        "Puddle"};
    static final float[] GASTO = {0.22f, 0.25f, 0.22f, 0.28f, 0.34f, 0.30f, 0.38f, 0.42f, 0.45f, 0.45f, 0.30f, 0.70f};
    static final float[] VISIVEL = {1.0f, 1.0f, 1.0f, 0.85f, 0.9f, 0.7f, 0.6f, 0.55f, 0.4f, 0.45f, 1.0f, 0.0f};
    static final int CONCRETO = 3;
    static final int AGUA = 11;
    static final float[] LIMITES = {0.80f, 0.64f, 0.50f, 0.38f, 0.27f, FIM};
    static final int[] ESPESSURA_DO_NIVEL = {3, 2, 2, 1, 1, 0};
    static final float CHANCE_DE_AFINAR = 0.25f;
    static final String CHAVE_ESQUERDA = "smbgore_sola_e";
    static final String CHAVE_DIREITA = "smbgore_sola_d";
    static final String CHAVE_HORA = "smbgore_sola_h";
    static final String CHAVE_VISTO = "smbgore_sola_v";
    private static volatile long pisadas;
    private static volatile long lavagens;

    private GorePegadaSola() {
    }

    static String contagem() {
        return "pegada_sola_pisadas=" + pisadas + " pegada_sola_lavagens=" + lavagens;
    }

    static final class Estado {
        final float[] sola = new float[2];
        final float[] visto = new float[2];
        double hora;
        int restantes;
        int passos;
        boolean descalco;
    }

    static int material(String nome) {
        if (nome != null) {
            for (int i = 0; i < MATERIAIS.length; i++) {
                if (MATERIAIS[i].equals(nome)) {
                    return i;
                }
            }
        }
        return CONCRETO;
    }

    static float pesoDoTipo(int tipo) {
        if (tipo < 0 || tipo >= GorePegadaTipos.DO_JOGO) {
            return 0.0f;
        }
        return tipo < GoreManchas.PEQUENAS ? 0.25f : tipo < GoreManchas.PEQUENAS + GoreManchas.MEDIAS ? 0.5f : 1.0f;
    }

    static boolean pisou(Estado e, int lado, float molhadoSob, double agoraHoras) {
        if (molhadoSob < LIMIAR_DE_PEGA) {
            return false;
        }
        e.sola[lado] = Math.max(e.sola[lado], Math.min(1.0f, molhadoSob));
        e.hora = agoraHoras;
        pisadas++;
        return true;
    }

    static float intensidade(Estado e, int lado, int material, double agoraHoras) {
        float horas = (float) Math.max(0.0, agoraHoras - e.hora);
        return e.sola[lado] * VISIVEL[material] * GoreCorChao.molhado(horas * SECA_MAIS_RAPIDO);
    }

    static void gastar(Estado e, int lado, int material, boolean chuva) {
        float k = Math.min(1.0f, GASTO[material] * (chuva ? CHUVA_GASTA : 1.0f));
        e.sola[lado] = Math.max(0.0f, e.sola[lado] * (1.0f - k));
        if (e.sola[lado] < 0.01f) {
            e.sola[lado] = 0.0f;
        }
    }

    static boolean suja(Estado e) {
        return e.sola[0] > 0.0f || e.sola[1] > 0.0f;
    }

    static boolean lavou(Estado e, int lado, float visivelAgora) {
        if (e.visto[lado] < VISIVEL_MINIMO || e.sola[lado] <= 0.0f || visivelAgora >= e.visto[lado] * LAVOU_ABAIXO_DE) {
            return false;
        }
        e.sola[lado] = 0.0f;
        e.visto[lado] = visivelAgora;
        lavagens++;
        return true;
    }

    static int nivel(float intensidade) {
        for (int i = 0; i < LIMITES.length; i++) {
            if (intensidade >= LIMITES[i]) {
                return i;
            }
        }
        return -1;
    }

    static int variante(int nivel, float sorte) {
        if (nivel <= 1) {
            return sorte < 0.12f ? GorePegadaTipos.ESCORREGADA : GorePegadaTipos.CHEIA;
        }
        if (nivel <= 3) {
            return sorte < 0.08f ? GorePegadaTipos.ESCORREGADA : sorte < 0.54f ? GorePegadaTipos.PARCIAL : sorte < 0.77f ? GorePegadaTipos.PONTA
                    : GorePegadaTipos.CALCANHAR;
        }
        return sorte < 0.6f ? GorePegadaTipos.FALHADA : sorte < 0.8f ? GorePegadaTipos.PONTA : GorePegadaTipos.CALCANHAR;
    }

    static int espessura(int nivel, float sorte) {
        int e = ESPESSURA_DO_NIVEL[nivel];
        return sorte < CHANCE_DE_AFINAR && e > 0 ? e - 1 : e;
    }

    static float numero(KahluaTable t, String chave) {
        Object v = t == null ? null : t.rawget(chave);
        return v instanceof Double d && !d.isNaN() && !d.isInfinite() ? d.floatValue() : 0.0f;
    }

    static void ler(KahluaTable t, Estado e) {
        if (t == null) {
            return;
        }
        e.sola[0] = Math.max(0.0f, Math.min(1.0f, numero(t, CHAVE_ESQUERDA)));
        e.sola[1] = Math.max(0.0f, Math.min(1.0f, numero(t, CHAVE_DIREITA)));
        Object h = t.rawget(CHAVE_HORA);
        e.hora = h instanceof Double d && !d.isNaN() ? d : 0.0;
        Object v = t.rawget(CHAVE_VISTO);
        float visto = v instanceof Double d && !d.isNaN() ? d.floatValue() : 0.0f;
        e.visto[0] = visto;
        e.visto[1] = visto;
    }

    static void gravar(KahluaTable t, Estado e) {
        if (t == null) {
            return;
        }
        t.rawset(CHAVE_ESQUERDA, (double) e.sola[0]);
        t.rawset(CHAVE_DIREITA, (double) e.sola[1]);
        t.rawset(CHAVE_HORA, e.hora);
        t.rawset(CHAVE_VISTO, (double) Math.max(e.visto[0], e.visto[1]));
    }
}
