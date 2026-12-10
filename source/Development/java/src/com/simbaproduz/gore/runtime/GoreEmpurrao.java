package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;

public final class GoreEmpurrao {
    static final float TETO_POR_GOLPE = 22.0f;
    static final float ENERGIA_MINIMA = 0.15f;
    static final float FORCA_DE_REFERENCIA = 1.6f;
    static final float PESO_DO_VIZINHO = 0.45f;
    static final float PESO_DO_TRONCO = 0.6f;
    static final float DESCE_DE_CIMA = 0.7f;
    static final float DESCE_DE_LADO = 0.2f;
    static final float CHAO = 0.02f;
    static final float APOIADO = 0.05f;
    static final float HORIZONTAL_DE_CIMA = 0.65f;
    static final float FOLGA_DO_ENVELOPE = 0.25f;
    static final float FOLGA_DO_CHAO = 0.002f;
    static final float TILE_POR_MODELO = 1.5f;
    static final long SUBIDA_MS = 70L;
    static final long ASSENTA_MS = 380L;
    static final float AMORTECE = 5.0f;
    static final float FATOR_PERSISTENTE = 1.6f;
    static final float TRONCO_PERSISTENTE = 0.35f;
    static final float PICO_DO_TRANCO = 3.5f;
    static final float TRONCO_NO_TRANCO = 0.7f;
    static final String TRONCO = "Bip01_Spine1";
    static final String CHAVE_EMPURRADO = "SMBGORE_empurrado";
    static final float QUANTO_DA_POSE = 200.0f;
    static final Set<String> DOBRADICAS = Set.of("Bip01_L_Forearm", "Bip01_R_Forearm", "Bip01_L_Calf", "Bip01_R_Calf");
    static final String[][] MIRA_NO_CHAO = {{"Bip01_Head", "Bip01_HeadNub"}, {"Bip01_Pelvis"}, {"Bip01_DressFrontNub"}};
    static final List<String> CANDIDATOS = List.of("Bip01_Head", "Bip01_Neck", "Bip01_Spine1", "Bip01_Spine", "Bip01_Pelvis",
            "Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_UpperArm", "Bip01_R_Forearm", "Bip01_R_Hand",
            "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot");
    static final Map<String, String[]> MOVE = Map.ofEntries(Map.entry("Bip01_Head", new String[] {"Bip01_Head"}),
            Map.entry("Bip01_Neck", new String[] {"Bip01_Head"}), Map.entry("Bip01_Spine1", new String[] {"Bip01_Head"}),
            Map.entry("Bip01_Spine", new String[] {"Bip01_Head"}), Map.entry("Bip01_Pelvis", new String[] {"Bip01_Head"}),
            Map.entry("Bip01_L_UpperArm", new String[] {"Bip01_L_UpperArm", "Bip01_L_Forearm"}),
            Map.entry("Bip01_L_Forearm", new String[] {"Bip01_L_Forearm", "Bip01_L_UpperArm"}),
            Map.entry("Bip01_L_Hand", new String[] {"Bip01_L_Hand", "Bip01_L_Forearm"}),
            Map.entry("Bip01_R_UpperArm", new String[] {"Bip01_R_UpperArm", "Bip01_R_Forearm"}),
            Map.entry("Bip01_R_Forearm", new String[] {"Bip01_R_Forearm", "Bip01_R_UpperArm"}),
            Map.entry("Bip01_R_Hand", new String[] {"Bip01_R_Hand", "Bip01_R_Forearm"}),
            Map.entry("Bip01_L_Thigh", new String[] {"Bip01_L_Thigh", "Bip01_L_Calf"}), Map.entry("Bip01_L_Calf", new String[] {"Bip01_L_Calf", "Bip01_L_Thigh"}),
            Map.entry("Bip01_L_Foot", new String[] {"Bip01_L_Foot", "Bip01_L_Calf"}),
            Map.entry("Bip01_R_Thigh", new String[] {"Bip01_R_Thigh", "Bip01_R_Calf"}), Map.entry("Bip01_R_Calf", new String[] {"Bip01_R_Calf", "Bip01_R_Thigh"}),
            Map.entry("Bip01_R_Foot", new String[] {"Bip01_R_Foot", "Bip01_R_Calf"}));
    static final Map<String, Float> PONTA = Map.of("Bip01_Head", 0.11f, "Bip01_L_Hand", 0.07f, "Bip01_R_Hand", 0.07f, "Bip01_L_Foot", 0.06f,
            "Bip01_R_Foot", 0.06f);
    private static final Map<IsoDeadBody, Object[]> EM_TRANSICAO = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long empurrados;
    private static volatile long semPose;
    private static volatile long seguradosPeloChao;
    private static volatile long seguradosPeloEnvelope;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    record Golpe(String osso, float dx, float dz, boolean deCima, float energia, long semente) {
    }

    record Esqueleto(int[] pais, Map<String, Integer> indice, String[] nomes) {
    }

    private GoreEmpurrao() {
    }

    static String contagem() {
        return "empurrao_cadaveres=" + empurrados + " empurrao_sem_pose=" + semPose + " empurrao_chao=" + seguradosPeloChao
                + " empurrao_envelope=" + seguradosPeloEnvelope + " empurrao_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " empurrao_ultima_falha=" + ultimaFalha);
    }

    static float energia(float dano, String categoria, boolean pisao) {
        float forca = pisao ? FORCA_DE_REFERENCIA : GoreImpacto.forcaDaArma(categoria);
        return Math.max(0.0f, dano) * forca / FORCA_DE_REFERENCIA;
    }

    static float[] mat(float[] q) {
        float x = q[0];
        float y = q[1];
        float z = q[2];
        float w = q[3];
        float n = (float) Math.sqrt(x * x + y * y + z * z + w * w);
        x /= n;
        y /= n;
        z /= n;
        w /= n;
        return new float[] {1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w), 2 * (x * y + z * w), 1 - 2 * (x * x + z * z),
            2 * (y * z - x * w), 2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)};
    }

    static float[] transposta(float[] m) {
        return new float[] {m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
    }

    static float[] vezes(float[] a, float[] b) {
        float[] r = new float[9];
        for (int l = 0; l < 3; l++) {
            for (int c = 0; c < 3; c++) {
                r[l * 3 + c] = a[l * 3] * b[c] + a[l * 3 + 1] * b[3 + c] + a[l * 3 + 2] * b[6 + c];
            }
        }
        return r;
    }

    static float[] aplicar(float[] m, float[] v) {
        return new float[] {m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2], m[6] * v[0] + m[7] * v[1] + m[8] * v[2]};
    }

    static float[] local(float[] q) {
        return transposta(mat(q));
    }

    static float[] quaternion(float[] m) {
        float traco = m[0] + m[4] + m[8];
        float x;
        float y;
        float z;
        float w;
        if (traco > 0) {
            float s = (float) Math.sqrt(traco + 1.0) * 2;
            w = 0.25f * s;
            x = (m[7] - m[5]) / s;
            y = (m[2] - m[6]) / s;
            z = (m[3] - m[1]) / s;
        } else if (m[0] > m[4] && m[0] > m[8]) {
            float s = (float) Math.sqrt(1.0 + m[0] - m[4] - m[8]) * 2;
            w = (m[7] - m[5]) / s;
            x = 0.25f * s;
            y = (m[1] + m[3]) / s;
            z = (m[2] + m[6]) / s;
        } else if (m[4] > m[8]) {
            float s = (float) Math.sqrt(1.0 + m[4] - m[0] - m[8]) * 2;
            w = (m[2] - m[6]) / s;
            x = (m[1] + m[3]) / s;
            y = 0.25f * s;
            z = (m[5] + m[7]) / s;
        } else {
            float s = (float) Math.sqrt(1.0 + m[8] - m[0] - m[4]) * 2;
            w = (m[3] - m[1]) / s;
            x = (m[2] + m[6]) / s;
            y = (m[5] + m[7]) / s;
            z = 0.25f * s;
        }
        return new float[] {x, y, z, w};
    }

    static float[] doLocal(float[] r, float[] antigo) {
        float[] c = quaternion(r);
        float[] q = {-c[0], -c[1], -c[2], c[3]};
        if (q[0] * antigo[0] + q[1] * antigo[1] + q[2] * antigo[2] + q[3] * antigo[3] < 0) {
            q = new float[] {-q[0], -q[1], -q[2], -q[3]};
        }
        return q;
    }

    static float[] rotacao(float[] eixo, float graus) {
        float a = (float) Math.toRadians(graus);
        float c = (float) Math.cos(a);
        float s = (float) Math.sin(a);
        float t = 1 - c;
        float x = eixo[0];
        float y = eixo[1];
        float z = eixo[2];
        return new float[] {t * x * x + c, t * x * y - s * z, t * x * z + s * y, t * x * y + s * z, t * y * y + c, t * y * z - s * x,
            t * x * z - s * y, t * y * z + s * x, t * z * z + c};
    }

    static float[] normal(float[] v) {
        float n = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return n < 1.0e-6f ? null : new float[] {v[0] / n, v[1] / n, v[2] / n};
    }

    static float[] cruz(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static float ponto(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static float[] entre(float[] b) {
        float[] v = cruz(new float[] {1, 0, 0}, b);
        float c = b[0];
        if (Math.sqrt(ponto(v, v)) < 1.0e-6) {
            return c > 0 ? new float[] {1, 0, 0, 0, 1, 0, 0, 0, 1} : rotacao(normal(Math.abs(b[0]) < 0.9f ? cruz(b, new float[] {1, 0, 0})
                    : cruz(b, new float[] {0, 1, 0})), 180.0f);
        }
        float[] k = {0, -v[2], v[1], v[2], 0, -v[0], -v[1], v[0], 0};
        float[] kk = vezes(k, k);
        float f = 1.0f / (1.0f + c);
        float[] r = new float[9];
        for (int i = 0; i < 9; i++) {
            r[i] = (i % 4 == 0 ? 1.0f : 0.0f) + k[i] + kk[i] * f;
        }
        return r;
    }

    static float[] caracteristicas(float[] r) {
        float[] x = normal(new float[] {r[0], r[3], r[6]});
        float dy = (float) Math.toDegrees(Math.atan2(x[1], x[0]));
        float dz = (float) Math.toDegrees(Math.atan2(x[2], x[0]));
        float[] t = vezes(transposta(entre(x)), r);
        float giro = (float) Math.toDegrees(Math.atan2(t[7], t[4]));
        return new float[] {giro, dy, dz};
    }

    static float excesso(String osso, float[] r) {
        float[] e = GoreEnvelopeDados.JUNTAS.get(osso);
        if (e == null) {
            return 0.0f;
        }
        float[] f = caracteristicas(r);
        float soma = 0.0f;
        for (int k = 0; k < 3; k++) {
            soma += Math.max(0.0f, Math.max(e[k] - f[k], f[k] - e[3 + k]));
        }
        return soma;
    }

    static float[][] globais(float[][] rot, int[] pais) {
        float[][] g = new float[rot.length][];
        for (int i = 0; i < rot.length; i++) {
            global(i, rot, pais, g);
        }
        return g;
    }

    private static float[] global(int i, float[][] rot, int[] pais, float[][] g) {
        if (g[i] == null) {
            g[i] = pais[i] < 0 ? local(rot[i]) : vezes(global(pais[i], rot, pais, g), local(rot[i]));
        }
        return g[i];
    }

    static float[][] posicoes(float[][] rot, float[][] pos, int[] pais) {
        float[][] g = globais(rot, pais);
        float[][] p = new float[rot.length][];
        for (int i = 0; i < rot.length; i++) {
            posicao(i, pos, pais, g, p);
        }
        return p;
    }

    private static float[] posicao(int i, float[][] pos, int[] pais, float[][] g, float[][] p) {
        if (p[i] == null) {
            if (pais[i] < 0) {
                p[i] = pos[i].clone();
            } else {
                float[] pai = posicao(pais[i], pos, pais, g, p);
                float[] d = aplicar(g[pais[i]], pos[i]);
                p[i] = new float[] {pai[0] + d[0], pai[1] + d[1], pai[2] + d[2]};
            }
        }
        return p[i];
    }

    static float pontaMaisBaixa(float[][] rot, float[][] pos, Esqueleto e, String osso) {
        float[][] p = posicoes(rot, pos, e.pais());
        float[][] g = globais(rot, e.pais());
        int i = e.indice().get(osso);
        float menor = p[i][1];
        for (int j = 0; j < rot.length; j++) {
            boolean dele = j == i || descende(j, i, e.pais());
            if (dele && j != i) {
                menor = Math.min(menor, p[j][1]);
            }
            Float ponta = dele && e.nomes()[j] != null ? PONTA.get(e.nomes()[j]) : null;
            if (ponta != null) {
                menor = Math.min(menor, p[j][1] + g[j][3] * ponta);
            }
        }
        return menor;
    }

    static boolean descende(int j, int i, int[] pais) {
        for (int k = pais[j]; k >= 0; k = pais[k]) {
            if (k == i) {
                return true;
            }
        }
        return false;
    }

    static float[][] empurrar(float[][] rot, float[][] pos, Esqueleto e, Golpe golpe) {
        return mover(rot, pos, e, golpe, FATOR_PERSISTENTE, TRONCO_PERSISTENTE);
    }

    static float[][] pico(float[][] rot, float[][] pos, Esqueleto e, Golpe golpe) {
        return mover(rot, pos, e, golpe, PICO_DO_TRANCO, TRONCO_NO_TRANCO);
    }

    static float[][] mover(float[][] rot, float[][] pos, Esqueleto e, Golpe golpe, float fator, float tronco) {
        float[][] saida = new float[rot.length][];
        for (int i = 0; i < rot.length; i++) {
            saida[i] = rot[i].clone();
        }
        String[] mover = golpe == null ? null : MOVE.get(golpe.osso());
        if (mover == null || golpe.energia() < ENERGIA_MINIMA) {
            return saida;
        }
        float variacao = 0.85f + 0.3f * GoreSemente.uniforme(golpe.semente(), 900);
        float base = fator * Math.min(TETO_POR_GOLPE, TETO_POR_GOLPE * GoreDano.satura(golpe.energia()) * variacao);
        boolean doTronco = !golpe.osso().equals(mover[0]);
        float desce = golpe.deCima() ? DESCE_DE_CIMA : DESCE_DE_LADO;
        float[] h = normal(new float[] {golpe.dx(), 0.0f, golpe.dz()});
        if (h == null) {
            return saida;
        }
        for (int k = 0; k < mover.length; k++) {
            Integer i = e.indice().get(mover[k]);
            if (i == null) {
                continue;
            }
            float graus = base * (k == 0 ? (doTronco ? PESO_DO_TRONCO : 1.0f) : PESO_DO_VIZINHO);
            girar(saida, pos, e, mover[k], i, h, desce, graus);
        }
        Integer t = e.indice().get(TRONCO);
        if (tronco > 0.0f && t != null && !golpe.osso().contains("Thigh") && !golpe.osso().contains("Calf") && !golpe.osso().contains("Foot")) {
            girar(saida, pos, e, TRONCO, t, h, desce, base * tronco);
        }
        return saida;
    }

    private static void girar(float[][] rot, float[][] pos, Esqueleto e, String osso, int i, float[] h, float desce, float graus) {
        float[][] g = globais(rot, e.pais());
        float[] gi = g[i];
        float[] x = {gi[0], gi[3], gi[6]};
        float chaoAntes = pontaMaisBaixa(rot, pos, e, osso);
        boolean apoiado = chaoAntes < APOIADO;
        float[] p = apoiado ? h : normal(new float[] {h[0] * (1.0f - desce), -desce, h[2] * (1.0f - desce)});
        if (apoiado && desce > DESCE_DE_LADO) {
            graus *= HORIZONTAL_DE_CIMA;
        }
        float[] ap = normal(cruz(x, p));
        if (ap == null) {
            return;
        }
        float alcance = (float) Math.sqrt(Math.max(0.0f, 1.0f - ponto(x, p) * ponto(x, p)));
        float[] eixo = ap;
        float angulo = graus * alcance;
        if (DOBRADICAS.contains(osso)) {
            float[] dobra = {gi[1], gi[4], gi[7]};
            float d = ponto(ap, dobra);
            eixo = d >= 0 ? dobra : new float[] {-dobra[0], -dobra[1], -dobra[2]};
            angulo *= Math.abs(d);
        }
        if (angulo < 0.05f) {
            return;
        }
        float[] gp = e.pais()[i] < 0 ? new float[] {1, 0, 0, 0, 1, 0, 0, 0, 1} : g[e.pais()[i]];
        float[] r = local(rot[i]);
        float[] antigo = rot[i];
        float excessoAntes = excesso(osso, r);
        float s = 1.0f;
        float[] novo = null;
        for (int tentativa = 0; tentativa < 12; tentativa++) {
            float[] d = rotacao(eixo, angulo * s);
            float[] rn = vezes(transposta(gp), vezes(d, vezes(gp, r)));
            float[] q = doLocal(rn, antigo);
            boolean dentro = excesso(osso, rn) <= Math.max(excessoAntes, FOLGA_DO_ENVELOPE);
            boolean noChao = true;
            if (dentro) {
                rot[i] = q;
                noChao = pontaMaisBaixa(rot, pos, e, osso) >= Math.min(chaoAntes, CHAO) - FOLGA_DO_CHAO;
                rot[i] = antigo;
            }
            if (dentro && noChao) {
                novo = q;
                break;
            }
            if (!dentro) {
                seguradosPeloEnvelope++;
            } else {
                seguradosPeloChao++;
            }
            s *= 0.5f;
        }
        if (novo != null) {
            rot[i] = novo;
        }
    }

    static String ossoMaisPerto(float[][] pos, Esqueleto e, float mx, float mz) {
        String melhor = null;
        float menor = Float.MAX_VALUE;
        for (String osso : CANDIDATOS) {
            Integer i = e.indice().get(osso);
            if (i == null || i >= pos.length) {
                continue;
            }
            float dx = pos[i][0] - mx;
            float dz = pos[i][2] - mz;
            float d = dx * dx + dz * dz;
            if (d < menor) {
                menor = d;
                melhor = osso;
            }
        }
        return melhor;
    }

    static Esqueleto esqueleto(SkinningData dados) {
        if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
            return null;
        }
        int[] pais = new int[dados.skeletonHierarchy.size()];
        for (int i = 0; i < pais.length; i++) {
            pais[i] = dados.skeletonHierarchy.get(i);
        }
        return new Esqueleto(pais, dados.boneIndices, nomes(dados.boneIndices, pais.length));
    }

    static String[] nomes(Map<String, Integer> indice, int total) {
        String[] nomes = new String[total];
        for (Map.Entry<String, Integer> x : indice.entrySet()) {
            if (x.getValue() >= 0 && x.getValue() < total) {
                nomes[x.getValue()] = x.getKey();
            }
        }
        return nomes;
    }

    static float[][][] lerPose(TwistableBoneTransform[] ossos) {
        float[][] rot = new float[ossos.length][];
        float[][] pos = new float[ossos.length][];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int i = 0; i < ossos.length; i++) {
            ossos[i].getPRS(p, q, s);
            rot[i] = new float[] {q.x, q.y, q.z, q.w};
            pos[i] = new float[] {p.x, p.y, p.z};
        }
        return new float[][][] {rot, pos};
    }

    static void escrever(TwistableBoneTransform[] ossos, float[][] rot) {
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int i = 0; i < ossos.length; i++) {
            ossos[i].getPRS(p, q, s);
            q.set(rot[i][0], rot[i][1], rot[i][2], rot[i][3]);
            ossos[i].set(p, q, s);
        }
    }

    static float[] doMundo(float wx, float wy, float angulo) {
        float[] m = GoreImpacto.paraOModelo(wx, wy, angulo);
        return new float[] {m[0], m[2]};
    }

    static String ossoAtingido(IsoDeadBody cadaver, float px, float py) {
        try {
            TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
            Esqueleto e = esqueleto(GorePose.esqueletoDoJogo());
            if (ossos == null || e == null || ossos.length != e.pais().length) {
                return null;
            }
            float[][][] pose = lerPose(ossos);
            float[] m = doMundo((px - cadaver.getX()) / TILE_POR_MODELO, (py - cadaver.getY()) / TILE_POR_MODELO, cadaver.getAngle());
            return ossoMaisPerto(posicoes(pose[0], pose[1], e.pais()), e, m[0], m[1]);
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    static float[][] pontosDeMira(IsoDeadBody cadaver) {
        List<float[]> pontos = new ArrayList<>();
        try {
            TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
            Esqueleto e = esqueleto(GorePose.esqueletoDoJogo());
            if (ossos != null && e != null && ossos.length == e.pais().length) {
                float[][][] pose = lerPose(ossos);
                float[][] pos = posicoes(pose[0], pose[1], e.pais());
                for (String[] nomes : MIRA_NO_CHAO) {
                    float[] m = media(pos, e, nomes);
                    if (m != null) {
                        float[] w = aoMundo(m[0], m[2], cadaver.getAngle());
                        pontos.add(new float[] {cadaver.getX() + w[0], cadaver.getY() + w[1]});
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
            pontos.clear();
        }
        if (pontos.isEmpty()) {
            pontos.add(new float[] {cadaver.getX(), cadaver.getY()});
        }
        return pontos.toArray(new float[0][]);
    }

    static float[] deslocamentoDosOssos(IsoDeadBody cadaver, String[] nomes) {
        try {
            TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
            Esqueleto e = esqueleto(GorePose.esqueletoDoJogo());
            if (ossos == null || e == null || ossos.length != e.pais().length) {
                return null;
            }
            float[][][] pose = lerPose(ossos);
            float[] m = media(posicoes(pose[0], pose[1], e.pais()), e, nomes);
            return m == null ? null : aoMundo(m[0], m[2], cadaver.getAngle());
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    private static float[] media(float[][] pos, Esqueleto e, String[] nomes) {
        float[] soma = new float[3];
        int n = 0;
        for (String nome : nomes) {
            Integer i = e.indice().get(nome);
            if (i == null || i >= pos.length || pos[i] == null) {
                continue;
            }
            soma[0] += pos[i][0];
            soma[1] += pos[i][1];
            soma[2] += pos[i][2];
            n++;
        }
        return n == 0 ? null : new float[] {soma[0] / n, soma[1] / n, soma[2] / n};
    }

    static float[] aoMundo(float mx, float mz, float angulo) {
        float c = (float) Math.cos(angulo);
        float s = (float) Math.sin(angulo);
        float x = -mx;
        return new float[] {(x * c - mz * s) * TILE_POR_MODELO, (x * s + mz * c) * TILE_POR_MODELO};
    }

    static boolean empurrarCadaver(IsoDeadBody cadaver, String osso, float wx, float wy, boolean deCima, float energia, long semente,
                                   boolean transicao) {
        try {
            TwistableBoneTransform[] ossos = cadaver == null ? null : cadaver.getDiedBoneTransforms();
            Esqueleto e = esqueleto(GorePose.esqueletoDoJogo());
            if (ossos == null || e == null || ossos.length != e.pais().length) {
                semPose++;
                return false;
            }
            float[][][] pose = lerPose(ossos);
            float[] m = doMundo(wx, wy, cadaver.getAngle());
            Golpe golpe = new Golpe(osso, m[0], m[1], deCima, energia, semente);
            float[][] novo = empurrar(pose[0], pose[1], e, golpe);
            escrever(ossos, novo);
            assentar(cadaver);
            empurrados++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static float[] meio(float[] a, float[] b, float t) {
        float d = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
        float sinal = d < 0 ? -1.0f : 1.0f;
        float[] q = new float[4];
        for (int k = 0; k < 4; k++) {
            q[k] = a[k] * (1.0f - t) + b[k] * sinal * t;
        }
        float n = (float) Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);
        for (int k = 0; k < 4; k++) {
            q[k] /= n;
        }
        return q;
    }

    static void assentar(IsoDeadBody cadaver) {
        cadaver.getModData().rawset(CHAVE_EMPURRADO, Boolean.TRUE);
        GoreCadaver.redesenhar(cadaver);
    }

    static float subida(float t) {
        float x = Math.max(0.0f, Math.min(1.0f, t));
        return 1.0f - (1.0f - x) * (1.0f - x);
    }

    static float assenta(float t) {
        float x = Math.max(0.0f, Math.min(1.0f, t));
        float fim = 1.0f - (1.0f + AMORTECE) * (float) Math.exp(-AMORTECE);
        return (1.0f - (1.0f + AMORTECE * x) * (float) Math.exp(-AMORTECE * x)) / fim;
    }

    static float[][] noTranco(float[][] de, float[][] pico, float[][] para, long passado) {
        float[][] saida = new float[para.length][];
        if (passado < SUBIDA_MS) {
            float s = subida(passado / (float) SUBIDA_MS);
            for (int i = 0; i < para.length; i++) {
                saida[i] = meio(de[i], pico[i], s);
            }
        } else {
            float s = assenta((passado - SUBIDA_MS) / (float) ASSENTA_MS);
            for (int i = 0; i < para.length; i++) {
                saida[i] = meio(pico[i], para[i], s);
            }
        }
        return saida;
    }

    static String assinatura(Object dono) {
        if (!(dono instanceof IsoDeadBody cadaver)) {
            return null;
        }
        Object[] tranco = EM_TRANSICAO.get(cadaver);
        if (tranco != null) {
            return "t" + Long.toHexString((Long) tranco[4]);
        }
        if (!cadaver.hasModData() || !Boolean.TRUE.equals(cadaver.getModData().rawget(CHAVE_EMPURRADO))) {
            return null;
        }
        TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
        if (ossos == null) {
            return null;
        }
        float[][] rot = lerPose(ossos)[0];
        long h = 1125899906842597L;
        for (float[] q : rot) {
            float sinal = q[3] < 0.0f ? -1.0f : 1.0f;
            for (float v : q) {
                h = 31 * h + Math.round(v * sinal * QUANTO_DA_POSE);
            }
        }
        return "p" + Long.toHexString(h);
    }

    static void tique() {
        if (EM_TRANSICAO.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        List<Map.Entry<IsoDeadBody, Object[]>> lista;
        synchronized (EM_TRANSICAO) {
            lista = new ArrayList<>(EM_TRANSICAO.entrySet());
        }
        for (Map.Entry<IsoDeadBody, Object[]> x : lista) {
            try {
                IsoDeadBody cadaver = x.getKey();
                Object[] v = x.getValue();
                TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
                float[][] de = (float[][]) v[0];
                float[][] pico = (float[][]) v[1];
                float[][] para = (float[][]) v[2];
                if (ossos == null || ossos.length != para.length) {
                    EM_TRANSICAO.remove(cadaver);
                    continue;
                }
                long passado = agora - (Long) v[3];
                if (passado >= SUBIDA_MS + ASSENTA_MS) {
                    escrever(ossos, para);
                    EM_TRANSICAO.remove(cadaver);
                    assentar(cadaver);
                    continue;
                }
                escrever(ossos, noTranco(de, pico, para, passado));
            } catch (Throwable erro) {
                EM_TRANSICAO.remove(x.getKey());
                falhar(erro);
            }
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
