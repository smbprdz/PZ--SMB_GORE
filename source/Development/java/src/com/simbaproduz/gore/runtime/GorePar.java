package com.simbaproduz.gore.runtime;

final class GorePar {
    static final int TIPO_FACA_DE_FRENTE = 0;
    static final int TIPO_FACA_POR_TRAS = 1;
    static final int TIPO_LANCA_DE_CIMA = 2;
    static final int TIPO_LANCA_ESTOCADA = 3;
    static final int TIPO_LANCA_DE_CIMA_POR_TRAS = 4;
    static final int TIPO_LANCA_ESTOCADA_POR_TRAS = 5;
    static final int TIPOS = 6;
    static final String GOLPE_NAO_CRITICO = "uppercut";
    static final String GOLPE_NAO_CRITICO_COSTAS = "uppercut_costas";
    private static final String[] BASES = {"faca_critica_frente", "faca_critica_costas", "lanca_cima_frente", "lanca_estocada_frente",
        "lanca_cima_costas", "lanca_estocada_costas"};
    private static final float COLISAO_DOS_CORPOS = 0.18f;
    private static final float[] DE = {COLISAO_DOS_CORPOS, COLISAO_DOS_CORPOS, 1.15f, 0.98f, 1.15f, 0.98f};
    private static final float[] ATE = {0.61f, 0.61f, 1.48f, 1.31f, 1.48f, 1.31f};
    private static final float[] LIMITE_DO_RESIDUO = {0.05f, 0.05f, 0.085f, 0.085f, 0.085f, 0.085f};
    private static final float[][] CANONICAS = {{0.22f, 0.31f, 0.40f, 0.49f, 0.57f}, {0.22f, 0.31f, 0.40f, 0.49f, 0.57f}, {1.23f, 1.32f, 1.40f},
        {1.06f, 1.15f, 1.23f}, {1.23f, 1.32f, 1.40f}, {1.06f, 1.15f, 1.23f}};
    private static final float[] ANGULO_CANONICO = {0.0f, 180.0f, 0.0f, 0.0f, 180.0f, 180.0f};
    private static final String[][] GOLPES = nomes();
    static final float MAIOR_RESIDUO = maiorLimite();
    static final float TOLERANCIA_DA_MEDIDA_M = 0.35f;
    static final float TOLERANCIA_DA_MEDIDA_GRAUS = 25.0f;
    static final float DISTANCIA_MAXIMA_DA_MEDIDA = 100.0f;
    static final String RECUSA_AUSENTE = "ausente";
    static final String RECUSA_DISTANCIA = "distancia";
    static final String RECUSA_ANGULO = "angulo";
    static final String RECUSA_INTERVALO = "intervalo";

    private GorePar() {
    }

    static final class Medida {
        boolean ativa;
        float distancia = Float.NaN;
        float anguloDoZumbi = Float.NaN;
        float anguloDoAtacante = Float.NaN;
        float distanciaDoCliente = Float.NaN;
        float anguloDoCliente = Float.NaN;
        String recusa = RECUSA_AUSENTE;
        String arma = "";
        String reacao = "";
    }

    private static final ThreadLocal<Medida> MEDIDA = ThreadLocal.withInitial(Medida::new);

    private static String[][] nomes() {
        String[][] todos = new String[BASES.length][];
        for (int t = 0; t < BASES.length; t++) {
            todos[t] = new String[CANONICAS[t].length];
            for (int i = 0; i < CANONICAS[t].length; i++) {
                todos[t][i] = "par_" + BASES[t] + "_d" + Math.round(CANONICAS[t][i] * 100.0f);
            }
        }
        return todos;
    }

    private static float maiorLimite() {
        float maior = 0.0f;
        for (float limite : LIMITE_DO_RESIDUO) {
            maior = Math.max(maior, limite);
        }
        return maior;
    }

    static String golpe(int tipo, int indice) {
        return GOLPES[tipo][indice];
    }

    static float canonica(int tipo, int indice) {
        return CANONICAS[tipo][indice];
    }

    static int distancias(int tipo) {
        return CANONICAS[tipo].length;
    }

    static float limiteInferior(int tipo) {
        return DE[tipo];
    }

    static float limiteSuperior(int tipo) {
        return ATE[tipo];
    }

    static float limiteDoResiduo(int tipo) {
        return LIMITE_DO_RESIDUO[tipo];
    }

    static float anguloCanonico(int tipo) {
        return ANGULO_CANONICO[tipo];
    }

    static Medida medida() {
        return MEDIDA.get();
    }

    static int identificar(String golpe) {
        if (golpe == null) {
            return -1;
        }
        for (int t = 0; t < GOLPES.length; t++) {
            for (int i = 0; i < GOLPES[t].length; i++) {
                if (GOLPES[t][i].equals(golpe)) {
                    return t * 16 + i;
                }
            }
        }
        return -1;
    }

    static boolean critico(String faixa, String reacao) {
        if (GoreSequencia.FACA.equals(faixa)) {
            return "KnifeDeath".equals(reacao);
        }
        return GoreSequencia.LANCA.equals(faixa) && ("HitSpearDeath1".equals(reacao) || "HitSpearDeath2".equals(reacao));
    }

    static int tipo(String faixa, String reacao, GoreGolpe.Lado deOnde) {
        if (!critico(faixa, reacao)) {
            return -1;
        }
        if (GoreSequencia.FACA.equals(faixa)) {
            return deOnde == GoreGolpe.Lado.FRENTE ? TIPO_FACA_DE_FRENTE : deOnde == GoreGolpe.Lado.COSTAS ? TIPO_FACA_POR_TRAS : -1;
        }
        if (deOnde == GoreGolpe.Lado.FRENTE) {
            return "HitSpearDeath1".equals(reacao) ? TIPO_LANCA_DE_CIMA : TIPO_LANCA_ESTOCADA;
        }
        if (deOnde == GoreGolpe.Lado.COSTAS) {
            return "HitSpearDeath1".equals(reacao) ? TIPO_LANCA_DE_CIMA_POR_TRAS : TIPO_LANCA_ESTOCADA_POR_TRAS;
        }
        return -1;
    }

    static int maisProxima(int tipo, float distancia) {
        if (tipo < 0 || !(distancia >= DE[tipo]) || distancia > ATE[tipo]) {
            return -1;
        }
        float[] canonicas = CANONICAS[tipo];
        int melhor = 0;
        for (int i = 1; i < canonicas.length; i++) {
            if (Math.abs(distancia - canonicas[i]) < Math.abs(distancia - canonicas[melhor])) {
                melhor = i;
            }
        }
        return melhor;
    }

    static String recusa(int tipo, float distanciaDoCliente, float anguloDoCliente, float distanciaDoServidor, float anguloDoServidor) {
        if (!(distanciaDoCliente >= 0.0f) || Float.isInfinite(distanciaDoCliente) || Float.isNaN(anguloDoCliente) || Float.isNaN(distanciaDoServidor)
                || Float.isNaN(anguloDoServidor)) {
            return RECUSA_AUSENTE;
        }
        if (Math.abs(distanciaDoCliente - distanciaDoServidor) > TOLERANCIA_DA_MEDIDA_M) {
            return RECUSA_DISTANCIA;
        }
        if (Math.abs(angulo180(anguloDoCliente - anguloDoServidor)) > TOLERANCIA_DA_MEDIDA_GRAUS) {
            return RECUSA_ANGULO;
        }
        if (tipo >= 0 && (distanciaDoCliente < DE[tipo] || distanciaDoCliente > ATE[tipo])) {
            return RECUSA_INTERVALO;
        }
        return "";
    }

    static boolean medidaValida(float distancia, float angulo) {
        return distancia >= 0.0f && distancia <= DISTANCIA_MAXIMA_DA_MEDIDA && angulo >= -180.0f && angulo <= 180.0f;
    }

    static float anguloDoZumbi(GoreGolpe.Golpe golpe) {
        return angulo180(anguloEntre(golpe.fx(), golpe.fy(), -golpe.dx(), -golpe.dy()));
    }

    static float residuo(int tipo, int indice, float distancia) {
        return CANONICAS[tipo][indice] - distancia;
    }

    static float maiorResiduoDaLista(int tipo) {
        float[] c = CANONICAS[tipo];
        float maior = Math.max(c[0] - DE[tipo], ATE[tipo] - c[c.length - 1]);
        for (int i = 1; i < c.length; i++) {
            maior = Math.max(maior, 0.5f * (c[i] - c[i - 1]));
        }
        return maior;
    }

    static float anguloEntre(float fx, float fy, float vx, float vy) {
        return (float) Math.toDegrees(Math.atan2(fx * vy - fy * vx, fx * vx + fy * vy)) + 0.0f;
    }

    static float angulo180(float graus) {
        float g = graus % 360.0f;
        return g > 180.0f ? g - 360.0f : g <= -180.0f ? g + 360.0f : g;
    }

    static void medir(GoreGolpe.Golpe golpe, float distancia, String arma, zombie.characters.IsoPlayer atacante, float distanciaDoCliente,
                      float anguloDoCliente, String recusa) {
        Medida m = MEDIDA.get();
        m.ativa = true;
        m.distancia = distancia;
        m.distanciaDoCliente = distanciaDoCliente;
        m.anguloDoCliente = anguloDoCliente;
        m.recusa = recusa;
        m.anguloDoZumbi = anguloDoZumbi(golpe);
        m.anguloDoAtacante = atacante == null ? Float.NaN
                : anguloEntre(atacante.getForwardDirectionX(), atacante.getForwardDirectionY(), golpe.dx(), golpe.dy());
        m.arma = arma == null ? "" : arma;
        m.reacao = golpe.reacao() == null ? "" : golpe.reacao();
    }
}
