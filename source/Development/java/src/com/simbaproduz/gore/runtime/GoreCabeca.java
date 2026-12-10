package com.simbaproduz.gore.runtime;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoZombie;

public final class GoreCabeca {
    static final String OSSO = "Bip01_Head";
    static final String NA_MARCA = "cabeca";
    static final Map<String, float[][]> PLANOS = Map.ofEntries(
            Map.entry("calota", new float[][] {{0.100291f, 0.0f, 0.068816f, 0.984808f, 0.0f, 0.173649f, 0.112305f, 0.0f, 0.000682f},
                {0.092941f, 0.0f, 0.073194f, 0.984808f, 0.0f, 0.173649f, 0.104684f, 0.0f, 0.006595f}}),
            Map.entry("diagonalE", new float[][] {{0.092803f, 0.0f, 0.004346f, 0.766044f, 0.642788f, 0.0f, 0.0907f, 0.002506f, -0.001019f},
                {0.086035f, 0.0f, 0.012907f, 0.766044f, 0.642788f, 0.0f, 0.084664f, 0.001634f, 0.005907f}}),
            Map.entry("diagonalD", new float[][] {{0.092803f, 0.0f, 0.004346f, 0.766044f, -0.642788f, 0.000001f, 0.090702f, -0.002503f, -0.00102f},
                {0.086035f, 0.0f, 0.012907f, 0.766044f, -0.642788f, 0.000001f, 0.084663f, -0.001636f, 0.005906f}}),
            Map.entry("rosto", new float[][] {{0.073666f, 0.0f, 0.048303f, 0.139172f, 0.000001f, 0.990268f, 0.073196f, 0.0f, 0.048369f},
                {0.068387f, 0.0f, 0.054012f, 0.139172f, 0.000001f, 0.990268f, 0.069849f, 0.0f, 0.053806f}}),
            Map.entry("meiaE", new float[][] {{0.155206f, -0.008138f, 0.004346f, 0.374607f, 0.927184f, -0.000001f, 0.091238f, 0.017707f, -0.000449f},
                {0.143585f, -0.007508f, 0.012907f, 0.374607f, 0.927184f, -0.000001f, 0.085935f, 0.015784f, 0.006622f}}),
            Map.entry("meiaD", new float[][] {{0.155206f, 0.008138f, 0.004346f, 0.374607f, -0.927184f, 0.000001f, 0.091238f, -0.017707f, -0.000449f},
                {0.143585f, 0.007508f, 0.012907f, 0.374607f, -0.927184f, 0.000001f, 0.085935f, -0.015784f, 0.006622f}}),
            Map.entry("mandibula", new float[][] {{0.032063f, 0.0f, 0.064421f, -0.615662f, 0.000001f, 0.78801f, 0.013052f, 0.0f, 0.049567f},
                {0.03002f, 0.0f, 0.069083f, -0.615662f, 0.000001f, 0.78801f, 0.014273f, 0.0f, 0.05678f}}),
            Map.entry("nuca", new float[][] {{0.055361f, 0.0f, -0.057194f, 0.422619f, -0.000001f, -0.906307f, 0.105306f, 0.0f, -0.033904f},
                {0.051505f, 0.0f, -0.04464f, 0.422619f, -0.000001f, -0.906307f, 0.097091f, 0.0f, -0.023383f}}));
    static final Map<String, String> ITEM = Map.of("calota", "ParteCranio", "nuca", "ParteCranio", "rosto", "ParteRosto",
            "mandibula", "ParteMandibula", "diagonalE", "ParteMeiaCabeca", "diagonalD", "ParteMeiaCabeca", "meiaE", "ParteMeiaCabeca",
            "meiaD", "ParteMeiaCabeca");
    static final Set<String> NO_TOPO = Set.of("base:hat", "base:fullhat");
    static final Set<String> NO_ROSTO = Set.of("base:eyes", "base:maskeyes", "base:mask", "base:maskfull", "base:nose", "base:lefteye",
            "base:righteye", "base:makeup_eyes", "base:makeup_eyesshadow", "base:makeup_fullface", "base:makeup_lips");
    static final Map<String, Set<String>> ROUPAS = Map.of("calota", NO_TOPO, "nuca", NO_TOPO, "rosto", NO_ROSTO,
            "mandibula", Set.of("base:mask", "base:makeup_lips"),
            "diagonalE", Set.of("base:hat", "base:fullhat", "base:eyes", "base:maskeyes", "base:lefteye"),
            "diagonalD", Set.of("base:hat", "base:fullhat", "base:eyes", "base:maskeyes", "base:righteye"),
            "meiaE", Set.of("base:hat", "base:fullhat", "base:eyes", "base:maskeyes", "base:lefteye"),
            "meiaD", Set.of("base:hat", "base:fullhat", "base:eyes", "base:maskeyes", "base:righteye"));
    static final String[] DE_CIMA = {"calota", "calota", "calota", "meia", "nuca"};
    static final String[] DE_FRENTE = {"rosto", "rosto", "rosto", "calota", "calota", "mandibula", "mandibula", "diagonal", "diagonal"};
    static final String[] DO_LADO = {"diagonal", "diagonal", "diagonal", "diagonal", "meia", "meia", "meia", "calota", "calota",
        "mandibula"};
    static final String[] DE_COSTAS = {"nuca", "nuca", "nuca", "nuca", "calota", "calota", "diagonal"};
    static final float FRENTE_ATE = 0.64f;
    static final float COSTAS_DESDE = -0.64f;
    static final float NA_LAMINA = 0.55f;
    static final float NA_ESCOPETA = 0.7f;
    static final float NO_TIRO = 0.8f;
    static final float PISAO_DE_LADO = 0.5f;
    static final Map<String, float[]> NO_BIND = Map.of("F.mandibula", new float[] {0.0f, -0.615661f, -0.788011f, -0.495895f},
            "M.mandibula", new float[] {0.0f, -0.615661f, -0.788011f, -0.499768f});
    static final Map<String, float[]> CEREBRO = Map.of("F", new float[] {0.0f, 0.912f, 0.020f, 0.049f, 0.047f, 0.055f},
            "M", new float[] {0.0f, 0.921f, 0.022f, 0.052f, 0.050f, 0.059f});
    private static final Map<String, Integer> ESCOLHIDOS = new ConcurrentSkipListMap<>();
    private static volatile long decapitacoes;

    private GoreCabeca() {
    }

    static String contagem() {
        return "cabeca_planos=" + ESCOLHIDOS.toString().replace(" ", "") + " cabeca_decapitacoes=" + decapitacoes;
    }

    static boolean mata(String plano) {
        return !"mandibula".equals(plano);
    }

    static float chance(GoreCorte.Classe classe) {
        return switch (classe) {
            case CORPO -> NA_LAMINA;
            case ESCOPETA -> NA_ESCOPETA;
            case FUZIL, PISTOLA -> NO_TIRO;
            case CARRO -> 0.0f;
        };
    }

    static String escolher(IsoZombie zumbi, GoreCorte.Classe classe, String reacao, long semente, float deX, float deY) {
        if (GoreSemente.uniforme(semente, 420) >= chance(classe)) {
            decapitacoes++;
            return null;
        }
        float fx = zumbi.getForwardDirectionX();
        float fy = zumbi.getForwardDirectionY();
        float vx = deX - zumbi.getX();
        float vy = deY - zumbi.getY();
        float n = (float) Math.sqrt(vx * vx + vy * vy);
        float frente = n < 1.0e-3f ? 1.0f : (vx * fx + vy * fy) / n;
        float esquerda = vx * fy - vy * fx;
        boolean deCima = zumbi.isOnFloor() || zumbi.isCrawling() || zumbi.isKnockedDown() || "HeadTop".equals(reacao);
        String[] grupo = deCima ? DE_CIMA : frente >= FRENTE_ATE ? DE_FRENTE : frente <= COSTAS_DESDE ? DE_COSTAS : DO_LADO;
        String tipo = grupo[Math.min(grupo.length - 1, (int) (GoreSemente.uniforme(semente, 421) * grupo.length))];
        boolean ladoE = deCima || frente >= FRENTE_ATE || frente <= COSTAS_DESDE ? GoreSemente.uniforme(semente, 422) < 0.5f : esquerda > 0.0f;
        String plano = "diagonal".equals(tipo) || "meia".equals(tipo) ? tipo + (ladoE ? "E" : "D") : tipo;
        ESCOLHIDOS.merge(plano, 1, Integer::sum);
        return plano;
    }

    static int[] celulasDoPlano(boolean feminino, String plano) {
        float[] p = NO_BIND.get(GorePreFratura.sexo(feminino) + "." + plano);
        float[][] s = GorePreFratura.sitios(feminino, "cabeca");
        if (p == null || s == null) {
            return new int[0];
        }
        java.util.List<Integer> lado = new java.util.ArrayList<>();
        for (int i = 0; i < s.length; i++) {
            if (s[i][0] * p[0] + s[i][1] * p[1] + s[i][2] * p[2] - p[3] > 0.0f) {
                lado.add(i);
            }
        }
        return lado.stream().mapToInt(Integer::intValue).toArray();
    }

    static String doPisao(float fx, float fy, float vx, float vy) {
        float n = (float) Math.sqrt(vx * vx + vy * vy);
        float m = (float) Math.sqrt(fx * fx + fy * fy);
        if (n < 1.0e-3f || m < 1.0e-3f) {
            return "calota";
        }
        float frente = (vx * fx + vy * fy) / (n * m);
        float esquerda = vx * fy - vy * fx;
        return Math.abs(frente) >= PISAO_DE_LADO ? "calota" : esquerda > 0.0f ? "meiaE" : "meiaD";
    }

    static float[] anatomia(boolean feminino, float cx, float cy, float cz) {
        float[] c = CEREBRO.get(GorePreFratura.sexo(feminino));
        return new float[] {c[0] - cx, c[1] - cy, c[2] - cz, 0.0f, c[3], c[4], c[5], 0.0f};
    }

    static boolean noCerebro(boolean feminino, float x, float y, float z) {
        float[] c = CEREBRO.get(GorePreFratura.sexo(feminino));
        float a = (x - c[0]) / c[3];
        float b = (y - c[1]) / c[4];
        float d = (z - c[2]) / c[5];
        return a * a + b * b + d * d < 1.0f;
    }

    static float[] local(String plano, boolean feminino) {
        float[][] dados = plano == null ? null : PLANOS.get(plano);
        return dados == null ? null : dados[feminino ? 1 : 0];
    }

    static float[] noBind(Matrix4f osso, float[] local) {
        float nx = osso.m00 * local[3] + osso.m01 * local[4] + osso.m02 * local[5];
        float ny = osso.m10 * local[3] + osso.m11 * local[4] + osso.m12 * local[5];
        float nz = osso.m20 * local[3] + osso.m21 * local[4] + osso.m22 * local[5];
        float tamanho = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (tamanho < 1.0e-6f) {
            return null;
        }
        nx /= tamanho;
        ny /= tamanho;
        nz /= tamanho;
        float[] ponto = GoreCorte.transformar(osso, local[0], local[1], local[2]);
        float[] centro = GoreCorte.transformar(osso, local[6], local[7], local[8]);
        return new float[] {nx, ny, nz, nx * ponto[0] + ny * ponto[1] + nz * ponto[2], centro[0], centro[1], centro[2]};
    }
}
