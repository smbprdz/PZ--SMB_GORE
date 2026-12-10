package com.simbaproduz.gore.runtime;

import java.util.Locale;
import java.util.Map;

final class GoreBalistica {
    static final float G = 9.8f;
    static final float ANDAR = 2.4494896f;
    static final float METROS_POR_UNIDADE = 1.5f;
    static final float AMORTECIMENTO_NO_AR = 0.15f;
    static final float RESTITUICAO = 0.15f;
    static final float ATRITO = 0.6f;
    static final float PARADA_MAXIMA = 0.8f;
    static final float TETO_DO_FRAGMENTO = 15.0f;
    static final float EMENDA_MAXIMA_M = 0.05f;
    static final float EMENDA_S = 0.05f;
    static final String MARCA = "b";
    static final int CAMPOS = 21;
    static final float INCLINACAO_DA_NUVEM = 0.5f;
    static final float INCLINACAO_RENTE = 0.25f;
    private static volatile long planejados;
    private static volatile long contraParede;
    private static volatile long semPele;
    private static volatile float picoMaximo;
    private static volatile float velocidadeMaxima;

    private GoreBalistica() {
    }

    record Peca(String nome, float massa, float inercia, float meiaAltura, float alavanca, float teto) {
    }

    static final Peca CABECA = new Peca("cabeca", 4.75f, 0.0225f, 0.09f, 0.05f, 2.7f);
    static final Peca BRACO = new Peca("braco", 3.75f, 0.15f, 0.045f, 0.35f, 3.4f);
    static final Peca ANTEBRACO = new Peca("antebraco", 1.8f, 0.03f, 0.04f, 0.22f, 6.3f);
    static final Peca MAO = new Peca("mao", 0.45f, 0.0015f, 0.03f, 0.08f, 6.3f);
    static final Peca PERNA = new Peca("perna", 11.5f, 0.8f, 0.06f, 0.45f, 1.1f);
    static final Peca CANELA = new Peca("canela", 4.5f, 0.12f, 0.05f, 0.25f, 1.1f);
    static final Peca PE = new Peca("pe", 1.2f, 0.006f, 0.04f, 0.08f, 1.1f);
    static final Peca CELULA = new Peca("celula", 0.6f, 0.0015f, 0.03f, 0.03f, TETO_DO_FRAGMENTO);
    static final Map<String, Peca> DO_CORTE = Map.of("pescoco", CABECA, "punho_E", MAO, "punho_D", MAO, "cotovelo_E", ANTEBRACO,
            "cotovelo_D", ANTEBRACO, "tornozelo_E", PE, "tornozelo_D", PE, "joelho_E", CANELA, "joelho_D", CANELA);
    static final Map<String, Float> FRACAO_DA_CABECA = Map.of("calota", 0.35f, "nuca", 0.3f, "rosto", 0.3f, "mandibula", 0.2f, "diagonalE", 0.4f,
            "diagonalD", 0.4f, "meiaE", 0.5f, "meiaD", 0.5f);
    static final Map<String, Float> MOMENTO_DA_ARMA = Map.ofEntries(Map.entry("escopeta", 12.6f), Map.entry("tiro", 2.9f), Map.entry("fuzil", 7.6f),
            Map.entry("Axe", 12.0f), Map.entry("LongBlade", 9.0f), Map.entry("SmallBlade", 5.7f), Map.entry("Spear", 8.0f),
            Map.entry("Blunt", 14.0f), Map.entry("SmallBlunt", 11.0f), Map.entry("Pisao", 15.0f), Map.entry("PisaoFundo", 15.0f),
            Map.entry("Unarmed", 4.0f));
    static final Map<String, Float> MOMENTO_DA_MUNICAO = Map.of("Base.ShotgunShells", 12.6f, "Base.Bullets9mm", 2.9f, "Base.Bullets38", 2.9f,
            "Base.Bullets45", 4.2f, "Base.Bullets44", 6.4f, "Base.556Bullets", 3.8f, "Base.308Bullets", 8.2f, "Base.223Bullets", 3.8f,
            "Base.Bullets357", 3.9f, "Base.3030Bullets", 7.1f);

    record Plano(float sx, float sy, float sz, float vx, float vy, float vz, float wx, float wy, float wz, float tempo, float pouso, float deslize,
                 float tempoDoDeslize, float quique, float tempoDoQuique, float total, float ox, float oy, float oz, float arrasto, int flags) {
    }

    static final int FLAG_PAREDE = 1;
    static final int FLAG_SEM_PELE = 2;
    static final int FLAG_NUVEM = 4;
    static final int FLAG_CHAPEU = 8;
    static final int FLAG_DO_MATADOR = 16;

    static String contagem() {
        return "balistica_planos=" + planejados + " balistica_parede=" + contraParede + " balistica_sem_pele=" + semPele
                + " balistica_pico_max_m=" + Math.round(picoMaximo * 1000.0f) / 1000.0f + " balistica_v0_max=" + Math.round(velocidadeMaxima * 100.0f) / 100.0f;
    }

    static float momento(String categoria, String municao, boolean escopeta) {
        if (escopeta) {
            return MOMENTO_DA_ARMA.get("escopeta");
        }
        Float m = municao == null ? null : MOMENTO_DA_MUNICAO.get(municao);
        if (m != null) {
            return m;
        }
        Float a = categoria == null ? null : MOMENTO_DA_ARMA.get(categoria);
        return a == null ? 8.0f : a;
    }

    static float fracao(boolean tiro, boolean lamina, float u) {
        if (tiro) {
            return 0.3f + 0.6f * u;
        }
        return lamina ? 0.1f + 0.2f * u : 0.2f + 0.3f * u;
    }

    static Peca daParte(String corte, String plano, String osso, float fracaoNoOsso) {
        if (plano != null) {
            Float f = FRACAO_DA_CABECA.get(plano);
            float k = f == null ? 0.4f : f;
            return new Peca("cabeca_" + plano, CABECA.massa() * k, CABECA.inercia() * k, CABECA.meiaAltura() * 0.8f, CABECA.alavanca(), CABECA.teto());
        }
        if (osso != null) {
            float resto = Math.max(0.05f, 1.0f - fracaoNoOsso);
            if (osso.endsWith("_UpperArm")) {
                float m = ANTEBRACO.massa() + 1.95f * resto;
                return new Peca("braco", m, ANTEBRACO.inercia() + (BRACO.inercia() - ANTEBRACO.inercia()) * resto, BRACO.meiaAltura(),
                        ANTEBRACO.alavanca() + 0.13f * resto, BRACO.teto());
            }
            if (osso.endsWith("_Forearm")) {
                float m = MAO.massa() + 1.35f * resto;
                return new Peca("antebraco", m, MAO.inercia() + (ANTEBRACO.inercia() - MAO.inercia()) * resto, ANTEBRACO.meiaAltura(),
                        MAO.alavanca() + 0.14f * resto, ANTEBRACO.teto());
            }
            if (osso.endsWith("_Thigh")) {
                float m = CANELA.massa() + 7.0f * resto;
                return new Peca("perna", m, CANELA.inercia() + (PERNA.inercia() - CANELA.inercia()) * resto, PERNA.meiaAltura(),
                        CANELA.alavanca() + 0.2f * resto, PERNA.teto());
            }
            if (osso.endsWith("_Calf")) {
                float m = PE.massa() + 3.3f * resto;
                return new Peca("canela", m, PE.inercia() + (CANELA.inercia() - PE.inercia()) * resto, CANELA.meiaAltura(),
                        PE.alavanca() + 0.17f * resto, CANELA.teto());
            }
            if (osso.contains("Neck") || osso.contains("Head")) {
                return CABECA;
            }
        }
        Peca p = corte == null ? null : DO_CORTE.get(corte);
        return p == null ? ANTEBRACO : p;
    }

    static float tempoNoAr(float vz, float altura) {
        float h = Math.max(0.0f, altura);
        return (float) ((vz + Math.sqrt(vz * vz + 2.0 * G * h)) / G);
    }

    static float[] velocidade(float[] vCorpo, float[] direcao, float impulso, float massa, float teto) {
        float k = impulso / Math.max(1.0e-3f, massa);
        float[] dv = {direcao[0] * k, direcao[1] * k, direcao[2] * k};
        float n = (float) Math.sqrt(dv[0] * dv[0] + dv[1] * dv[1] + dv[2] * dv[2]);
        if (n > teto && n > 1.0e-6f) {
            float s = teto / n;
            dv[0] *= s;
            dv[1] *= s;
            dv[2] *= s;
        }
        return new float[] {vCorpo[0] + dv[0], vCorpo[1] + dv[1], vCorpo[2] + dv[2]};
    }

    static float[] giro(float[] alavanca, float[] impulso, float inercia) {
        float[] c = {alavanca[1] * impulso[2] - alavanca[2] * impulso[1], alavanca[2] * impulso[0] - alavanca[0] * impulso[2],
            alavanca[0] * impulso[1] - alavanca[1] * impulso[0]};
        float i = Math.max(1.0e-5f, inercia);
        return new float[] {c[0] / i, c[1] / i, c[2] / i};
    }

    static float[] alavanca(Peca p, float[] direcaoHorizontal, float u) {
        float lado = (u - 0.5f) * 2.0f;
        if (p == CABECA || p.nome().startsWith("cabeca") || p == CELULA) {
            return new float[] {0.0f, 0.0f, p.alavanca() * lado};
        }
        return new float[] {0.0f, 0.0f, -p.alavanca()};
    }

    interface Parede {
        float livre(float x0, float y0, float x1, float y1);
    }

    static Plano planejar(Peca p, float[] saida, float[] v0, float[] w0, float chao, float alturaDoCentro, float[] origem, Parede parede, int flags) {
        float pouso = chao + Math.max(alturaDoCentro, 0.0f);
        float vx = v0[0];
        float vy = v0[1];
        float vz = v0[2];
        float tempo = tempoNoAr(vz, saida[2] - pouso);
        int f = flags;
        if (parede != null && tempo > 0.0f) {
            float livre = parede.livre(saida[0], saida[1], saida[0] + vx * tempo, saida[1] + vy * tempo);
            if (livre < 1.0f) {
                float k = Math.max(0.0f, livre * 0.9f);
                vx *= k;
                vy *= k;
                f |= FLAG_PAREDE;
                contraParede++;
            }
        }
        float vh = (float) Math.hypot(vx, vy);
        float impacto = Math.abs(vz - G * tempo);
        float quique = RESTITUICAO * impacto;
        float tempoDoQuique = 2.0f * quique / G;
        float atrito = ATRITO;
        float tempoDoDeslize = vh / (atrito * G);
        if (tempoDoDeslize > PARADA_MAXIMA) {
            atrito = vh / (G * PARADA_MAXIMA);
            tempoDoDeslize = PARADA_MAXIMA;
        }
        float deslize = vh * tempoDoDeslize * 0.5f;
        if (parede != null && deslize > 1.0e-3f && vh > 1.0e-4f) {
            float lx = saida[0] + vx * tempo;
            float ly = saida[1] + vy * tempo;
            float livre = parede.livre(lx, ly, lx + vx / vh * deslize, ly + vy / vh * deslize);
            if (livre < 1.0f) {
                deslize *= Math.max(0.0f, livre * 0.9f);
                f |= FLAG_PAREDE;
            }
        }
        float total = tempo + Math.max(Math.max(tempoDoQuique, tempoDoDeslize), 0.05f);
        float pico = vz > 0.0f ? vz * vz / (2.0f * G) : 0.0f;
        picoMaximo = Math.max(picoMaximo, pico);
        velocidadeMaxima = Math.max(velocidadeMaxima, (float) Math.sqrt(vx * vx + vy * vy + vz * vz));
        planejados++;
        if ((f & FLAG_SEM_PELE) != 0) {
            semPele++;
        }
        return new Plano(saida[0], saida[1], saida[2], vx, vy, vz, w0[0], w0[1], w0[2], tempo, pouso, deslize, tempoDoDeslize, quique, tempoDoQuique,
                total, origem[0], origem[1], origem[2], 0.0f, f);
    }

    static float tempoComArrasto(float vz, float altura, float tau) {
        double h = Math.max(0.0f, altura);
        if (tau <= 0.0f) {
            return tempoNoAr(vz, (float) h);
        }
        double vt = G * tau;
        double t = Math.max(1.0e-4, tempoNoAr(vz, (float) h));
        for (int i = 0; i < 40; i++) {
            double e = Math.exp(-t / tau);
            double z = h - vt * t + tau * (vz + vt) * (1.0 - e);
            double dz = -vt + (vz + vt) * e;
            if (Math.abs(dz) < 1.0e-9) {
                break;
            }
            double novo = t - z / dz;
            if (novo <= 0.0) {
                novo = t * 0.5;
            }
            if (Math.abs(novo - t) < 1.0e-7) {
                t = novo;
                break;
            }
            t = novo;
        }
        return h <= 0.0 && vz <= 0.0f ? 0.0f : (float) t;
    }

    static Plano planejarChapeu(float[] saida, float[] v0, float[] w0, float chao, float terminal, Parede parede) {
        float tau = Math.max(0.05f, terminal) / G;
        float vx = v0[0];
        float vy = v0[1];
        float vz = v0[2];
        float tempo = tempoComArrasto(vz, saida[2] - chao, tau);
        int f = FLAG_CHAPEU;
        float alcance = tau * (1.0f - (float) Math.exp(-tempo / tau));
        if (parede != null && tempo > 0.0f) {
            float livre = parede.livre(saida[0], saida[1], saida[0] + vx * alcance, saida[1] + vy * alcance);
            if (livre < 1.0f) {
                float k = Math.max(0.0f, livre * 0.9f);
                vx *= k;
                vy *= k;
                f |= FLAG_PAREDE;
                contraParede++;
            }
        }
        float pico = vz > 0.0f ? (float) (vz * tau - G * tau * tau * Math.log(1.0 + vz / (G * tau))) : 0.0f;
        picoMaximo = Math.max(picoMaximo, pico);
        velocidadeMaxima = Math.max(velocidadeMaxima, (float) Math.sqrt(vx * vx + vy * vy + vz * vz));
        planejados++;
        return new Plano(saida[0], saida[1], saida[2], vx, vy, vz, w0[0], w0[1], w0[2], tempo, chao, 0.0f, 0.0f, 0.0f, 0.0f, tempo, 0.0f, 0.0f, 0.0f,
                tau, f);
    }

    static Plano reorigem(Plano p, float[] saida) {
        return reorigem(p, saida, null, null);
    }

    static Plano reorigem(Plano p, float[] saida, float[] velocidade, Parede parede) {
        float tau = p.arrasto();
        float vx = velocidade == null ? p.vx() : velocidade[0];
        float vy = velocidade == null ? p.vy() : velocidade[1];
        float vz = p.vz();
        float tempo = tempoComArrasto(vz, saida[2] - p.pouso(), tau);
        int f = velocidade == null ? p.flags() : p.flags() & ~FLAG_PAREDE;
        if (velocidade != null && parede != null && tempo > 0.0f) {
            float alcance = tau * (1.0f - (float) Math.exp(-tempo / tau));
            float livre = parede.livre(saida[0], saida[1], saida[0] + vx * alcance, saida[1] + vy * alcance);
            if (livre < 1.0f) {
                float k = Math.max(0.0f, livre * 0.9f);
                vx *= k;
                vy *= k;
                f |= FLAG_PAREDE;
                contraParede++;
            }
        }
        return new Plano(saida[0], saida[1], saida[2], vx, vy, vz, p.wx(), p.wy(), p.wz(), tempo, p.pouso(), 0.0f, 0.0f, 0.0f, 0.0f,
                tempo, 0.0f, 0.0f, 0.0f, tau, f | FLAG_DO_MATADOR);
    }

    static float picoDoPlano(Plano p) {
        if (p.vz() <= 0.0f) {
            return 0.0f;
        }
        if (p.arrasto() <= 0.0f) {
            return p.vz() * p.vz() / (2.0f * G);
        }
        float tau = p.arrasto();
        return (float) (p.vz() * tau - G * tau * tau * Math.log(1.0 + p.vz() / (G * tau)));
    }

    static float[] rajada(int k, int n, float rapidez, float fase, float inclinacao, float psi) {
        if (n < 2 || k < 0 || k >= n) {
            return new float[] {0.0f, 0.0f, 0.0f};
        }
        double th = fase + 2.0 * Math.PI * k / n;
        return new float[] {rapidez * (float) Math.cos(th), rapidez * (float) Math.sin(th), rapidez * inclinacao * (float) Math.cos(th - psi)};
    }

    static float[] centro(Plano p, float t) {
        float tt = Math.max(0.0f, t);
        if (p.arrasto() > 0.0f) {
            float tau = p.arrasto();
            float noAr = Math.min(tt, p.tempo());
            float e = 1.0f - (float) Math.exp(-noAr / tau);
            float vt = G * tau;
            return new float[] {p.sx() + tau * p.vx() * e, p.sy() + tau * p.vy() * e,
                tt >= p.tempo() ? p.pouso() : p.sz() - vt * noAr + tau * (p.vz() + vt) * e};
        }
        if (tt <= p.tempo()) {
            return new float[] {p.sx() + p.vx() * tt, p.sy() + p.vy() * tt, p.sz() + p.vz() * tt - 0.5f * G * tt * tt};
        }
        float tau = Math.min(tt, p.total()) - p.tempo();
        float vh = (float) Math.hypot(p.vx(), p.vy());
        float ux = vh > 1.0e-5f ? p.vx() / vh : 0.0f;
        float uy = vh > 1.0e-5f ? p.vy() / vh : 0.0f;
        float andou = p.tempoDoDeslize() <= 0.0f || tau >= p.tempoDoDeslize() ? p.deslize()
                : p.deslize() * (2.0f * tau / p.tempoDoDeslize() - tau * tau / (p.tempoDoDeslize() * p.tempoDoDeslize()));
        float quique = tau < p.tempoDoQuique() ? Math.max(0.0f, p.quique() * tau - 0.5f * G * tau * tau) : 0.0f;
        float lx = p.sx() + p.vx() * p.tempo();
        float ly = p.sy() + p.vy() * p.tempo();
        return new float[] {lx + ux * andou, ly + uy * andou, p.pouso() + quique};
    }

    static float giroNoAr(Plano p) {
        return (float) Math.sqrt(p.wx() * p.wx() + p.wy() * p.wy() + p.wz() * p.wz());
    }

    static float angulo(Plano p, float t) {
        float w0 = giroNoAr(p);
        float tt = Math.max(0.0f, t);
        float k = AMORTECIMENTO_NO_AR;
        if (tt <= p.tempo()) {
            return w0 * (1.0f - (float) Math.exp(-k * tt)) / k;
        }
        float noAr = w0 * (1.0f - (float) Math.exp(-k * p.tempo())) / k;
        float wPouso = w0 * (float) Math.exp(-k * p.tempo());
        float parada = Math.max(0.05f, p.total() - p.tempo());
        float tau = Math.min(parada, tt - p.tempo());
        return noAr + wPouso * (tau - tau * tau / (2.0f * parada));
    }

    static float giroNoPouso(Plano p) {
        return giroNoAr(p) * (float) Math.exp(-AMORTECIMENTO_NO_AR * p.tempo());
    }

    static float[] origemNoTempo(Plano p, float t) {
        float[] c = centro(p, t);
        return new float[] {c[0] - p.ox(), c[1] - p.oy(), c[2] - p.oz()};
    }

    static float[] emenda(float[] diferenca, float t) {
        float k = Math.max(0.0f, 1.0f - Math.max(0.0f, t) / EMENDA_S);
        return new float[] {diferenca[0] * k, diferenca[1] * k, diferenca[2] * k};
    }

    static float[] deslocamentoNoMundo(float[] centroNoModelo, float anguloDoCorpo) {
        double fi = anguloDoCorpo + Math.PI / 2.0 + Math.PI;
        float c = (float) Math.cos(fi);
        float s = (float) Math.sin(fi);
        float xr = c * centroNoModelo[0] + s * centroNoModelo[2];
        float zr = -s * centroNoModelo[0] + c * centroNoModelo[2];
        return new float[] {METROS_POR_UNIDADE * xr, -METROS_POR_UNIDADE * zr, METROS_POR_UNIDADE * centroNoModelo[1]};
    }

    static String texto(Plano p) {
        StringBuilder s = new StringBuilder(MARCA);
        float[] v = {p.sx(), p.sy(), p.sz(), p.vx(), p.vy(), p.vz(), p.wx(), p.wy(), p.wz(), p.tempo(), p.pouso(), p.deslize(), p.tempoDoDeslize(),
            p.quique(), p.tempoDoQuique(), p.total(), p.ox(), p.oy(), p.oz(), p.arrasto()};
        for (float x : v) {
            s.append(',').append(String.format(Locale.ROOT, "%.4f", x));
        }
        return s.append(',').append(p.flags()).toString();
    }

    static Plano ler(String texto) {
        if (texto == null || !texto.startsWith(MARCA + ",")) {
            return null;
        }
        String[] c = texto.split(",");
        if (c.length != CAMPOS + 1) {
            return null;
        }
        try {
            float[] v = new float[CAMPOS - 1];
            for (int i = 0; i < v.length; i++) {
                v[i] = Float.parseFloat(c[i + 1]);
            }
            return new Plano(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], v[13], v[14], v[15], v[16], v[17],
                    v[18], v[19], Integer.parseInt(c[CAMPOS]));
        } catch (NumberFormatException erro) {
            return null;
        }
    }
}
