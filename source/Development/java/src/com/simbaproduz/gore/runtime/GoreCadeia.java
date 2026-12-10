package com.simbaproduz.gore.runtime;

import org.lwjgl.util.vector.Matrix4f;

final class GoreCadeia {
    static final int LADOS = 2;
    static final int ELOS = 4;
    static final int NOS = ELOS + 1;
    static final String[][] OSSOS = {{"Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_L_Toe0"},
        {"Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot", "Bip01_R_Toe0"}};
    static final String RAIZ = "Bip01_Spine";
    static final String ACIMA_DA_RAIZ = "Bip01_Spine1";
    static final float FRACAO_DO_CORTE = 0.3f;
    static final float PASSO = 1.0f / 60.0f;
    static final int SUBPASSOS = 2;
    static final float SUBPASSO = PASSO / SUBPASSOS;
    static final int ITERACOES = 4;
    static final int PASSOS_POR_CHAMADA = 6;
    static final float GRAVIDADE = 9.8f / GorePose.METROS_POR_UNIDADE;
    static final float AMORTECIMENTO = 1.2f;
    static final float ATRITO = 0.6f;
    static final float CONTATO = 1.0e-4f;
    static final float SOLTO_MINIMO = 0.7f;
    static final float SOLTO_MAXIMO = 1.0f;
    static final float RIGIDEZ_MINIMA = 2.0f;
    static final float RIGIDEZ_MAXIMA = 6.0f;
    static final float PESO_MINIMO = 0.8f;
    static final float PESO_MAXIMO = 1.25f;
    static final float FRACAO_DA_PONTA = 0.5f;
    static final float RAIO = 0.008f;
    static final float CONE_DO_CORTE = -0.17364818f;
    static final float DOBRA_MAXIMA = -0.5f;
    static final float SEM_LIMITE = -2.0f;
    static final float SALTO = 0.5f;
    static final float NO_CHAO = 1.5f;
    static final float NA_ALTURA = 0.61237234f;
    static final int CANAL = 7300;
    static final float[] ABAIXO_DO_TRONCO = {-1.0f, 0.0f, 0.0f};
    static final double VOLTA = 2.0 * Math.PI;

    private GoreCadeia() {
    }

    static final class Forma {
        final float[] comprimentos = new float[LADOS * ELOS];
        final float[] ancoras = new float[LADOS * 3];
        final float[] cordas = new float[LADOS * ELOS * 3];
        final float[] normais = new float[LADOS * ELOS * 3];
        final float[] repouso = new float[LADOS * ELOS * 4];
        final float[] transporte = new float[LADOS * ELOS * 4];
        final float[] apoios = new float[LADOS * ELOS * 3];
        final float raio;
        final boolean reta;

        Forma(float raio, boolean reta) {
            this.raio = raio;
            this.reta = reta;
        }

        float total(int lado) {
            float soma = 0.0f;
            for (int k = 0; k < ELOS; k++) {
                soma += comprimentos[lado * ELOS + k];
            }
            return soma;
        }
    }

    static final class Estado {
        final Forma forma;
        final float solto;
        final float rigidez;
        final float peso;
        final float[] pos = new float[LADOS * NOS * 3];
        final float[] antes = new float[LADOS * NOS * 3];
        final float[] saida = new float[LADOS * NOS * 3];
        final float[] giros = new float[LADOS * ELOS * 4];
        final float[] raiz = new float[7];
        final float[] entrada = new float[7];
        final float[] alvo = new float[7];
        final float[] meio = new float[7];
        final float[] q = new float[24];
        float acumulado;
        boolean iniciado;
        long passos;

        Estado(Forma forma, float solto, float rigidez, float peso) {
            this.forma = forma;
            this.solto = solto;
            this.rigidez = rigidez;
            this.peso = peso;
        }
    }

    static Estado novo(Forma forma, long semente) {
        return new Estado(forma, faixa(SOLTO_MINIMO, SOLTO_MAXIMO, GoreSemente.uniforme(semente, CANAL)),
                faixa(RIGIDEZ_MINIMA, RIGIDEZ_MAXIMA, GoreSemente.uniforme(semente, CANAL + 1)),
                faixa(PESO_MINIMO, PESO_MAXIMO, GoreSemente.uniforme(semente, CANAL + 2)));
    }

    static float faixa(float minimo, float maximo, float t) {
        return minimo + (maximo - minimo) * t;
    }

    static Forma reta(float[] ancoras, float[] comprimentos, float[] abaixo, float raio) {
        Forma f = new Forma(raio, true);
        float n = norma(abaixo[0], abaixo[1], abaixo[2]);
        System.arraycopy(ancoras, 0, f.ancoras, 0, LADOS * 3);
        for (int i = 0; i < LADOS * ELOS; i++) {
            f.comprimentos[i] = comprimentos[i];
            f.cordas[i * 3] = abaixo[0] / n;
            f.cordas[i * 3 + 1] = abaixo[1] / n;
            f.cordas[i * 3 + 2] = abaixo[2] / n;
            System.arraycopy(f.cordas, i * 3, f.apoios, i * 3, 3);
            perpendicular(f.apoios, i * 3, f.normais, i * 3);
            f.repouso[i * 4 + 3] = 1.0f;
            f.transporte[i * 4 + 3] = 1.0f;
        }
        return f;
    }

    static Forma deRepouso(float[] raiz, float[] nos, float[] quadros, float[] abaixo, float raio) {
        Forma f = new Forma(raio, false);
        float[] t = new float[12];
        for (int lado = 0; lado < LADOS; lado++) {
            int n0 = lado * NOS * 3;
            conjugar(raiz, 3, t, 0);
            girar(t, 0, nos[n0] - raiz[0], nos[n0 + 1] - raiz[1], nos[n0 + 2] - raiz[2], f.ancoras, lado * 3);
            for (int k = 0; k < ELOS; k++) {
                int a = n0 + k * 3;
                int i = lado * ELOS + k;
                float dx = nos[a + 3] - nos[a];
                float dy = nos[a + 4] - nos[a + 1];
                float dz = nos[a + 5] - nos[a + 2];
                float l = norma(dx, dy, dz);
                f.comprimentos[i] = l;
                conjugar(quadros, i * 4, t, 0);
                girar(t, 0, dx / l, dy / l, dz / l, f.cordas, i * 3);
                normalizar3(f.cordas, i * 3);
                if (k == 0) {
                    conjugar(raiz, 3, t, 0);
                    System.arraycopy(abaixo, 0, f.apoios, i * 3, 3);
                } else {
                    conjugar(quadros, i * 4 - 4, t, 0);
                    System.arraycopy(f.cordas, i * 3 - 3, f.apoios, i * 3, 3);
                }
                normalizar3(f.apoios, i * 3);
                perpendicular(f.apoios, i * 3, f.normais, i * 3);
                compor(t, 0, quadros, i * 4, f.repouso, i * 4);
                normalizar4(f.repouso, i * 4);
                girar(f.repouso, i * 4, f.cordas[i * 3], f.cordas[i * 3 + 1], f.cordas[i * 3 + 2], t, 4);
                perpendicular(t, 4, t, 8);
                arco(t[4], t[5], t[6], f.apoios[i * 3], f.apoios[i * 3 + 1], f.apoios[i * 3 + 2], t[8], t[9], t[10], t, 0);
                compor(t, 0, f.repouso, i * 4, f.transporte, i * 4);
                normalizar4(f.transporte, i * 4);
            }
        }
        return f;
    }

    static void comprimentosDasJuntas(float[] juntas, float[] saida, int inicio) {
        for (int k = 0; k < ELOS - 1; k++) {
            int a = k * 3;
            saida[inicio + k] = norma(juntas[a + 3] - juntas[a], juntas[a + 4] - juntas[a + 1], juntas[a + 5] - juntas[a + 2]);
        }
        saida[inicio + ELOS - 1] = saida[inicio + ELOS - 2] * FRACAO_DA_PONTA;
    }

    static void aplicar(Estado e, Matrix4f espinha, Matrix4f acima, float chao, float[] movimento, float dt) {
        aplicar(e, espinha, acima, FRACAO_DO_CORTE, chao, movimento, dt);
    }

    static void aplicar(Estado e, Matrix4f espinha, Matrix4f acima, float fracao, float chao, float[] movimento, float dt) {
        raizDoEsqueleto(espinha, acima, fracao, e.entrada);
        passo(e, e.entrada, chao, movimento, dt);
    }

    static void passo(Estado e, float[] raiz, float chao, float[] movimento, float dt) {
        float base = chao + e.forma.raio;
        System.arraycopy(raiz, 0, e.alvo, 0, 7);
        normalizar4(e.alvo, 3);
        if (e.iniciado && movimento != null) {
            mover(e, movimento);
        }
        if (!e.iniciado || distancia(e.raiz, e.alvo) > SALTO) {
            iniciar(e, base);
        } else {
            e.acumulado += dt > 0.0f ? Math.min(dt, PASSO * PASSOS_POR_CHAMADA) : 0.0f;
            int passos = Math.min(PASSOS_POR_CHAMADA, (int) (e.acumulado / PASSO));
            e.acumulado -= passos * PASSO;
            int total = passos * SUBPASSOS;
            for (int s = 1; s <= total; s++) {
                interpolar(e.raiz, e.alvo, s / (float) total, e.meio);
                subpasso(e, e.meio, base);
            }
            e.passos += passos;
        }
        System.arraycopy(e.alvo, 0, e.raiz, 0, 7);
        saida(e, base);
    }

    static void iniciar(Estado e, float base) {
        Forma f = e.forma;
        float[] p = e.pos;
        float[] q = e.q;
        for (int lado = 0; lado < LADOS; lado++) {
            int n0 = lado * NOS * 3;
            ancora(f, e.alvo, lado, p, n0);
            System.arraycopy(e.alvo, 3, q, 0, 4);
            for (int k = 0; k < ELOS; k++) {
                int i = lado * ELOS + k;
                int a = n0 + k * 3;
                previsto(f, q, i);
                float l = f.comprimentos[i] * e.solto;
                p[a + 3] = p[a] + q[8] * l;
                p[a + 4] = p[a + 1] + q[9] * l;
                p[a + 5] = p[a + 2] + q[10] * l;
                colocar(p, a, l, base, q[8], q[10], 0.0f, 0.0f, 0.0f, SEM_LIMITE);
                System.arraycopy(q, 4, q, 0, 4);
            }
        }
        System.arraycopy(p, 0, e.antes, 0, p.length);
        e.acumulado = 0.0f;
        e.iniciado = true;
    }

    static void subpasso(Estado e, float[] r, float base) {
        Forma f = e.forma;
        float[] p = e.pos;
        float[] v = e.antes;
        float[] q = e.q;
        float guarda = 1.0f - AMORTECIMENTO / e.peso * SUBPASSO;
        float queda = GRAVIDADE * SUBPASSO * SUBPASSO;
        float memoria = e.rigidez * SUBPASSO * e.rigidez * SUBPASSO / e.peso;
        float limite = ATRITO * queda;
        for (int lado = 0; lado < LADOS; lado++) {
            int n0 = lado * NOS * 3;
            int fim = n0 + NOS * 3;
            v[n0] = p[n0];
            v[n0 + 1] = p[n0 + 1];
            v[n0 + 2] = p[n0 + 2];
            ancora(f, r, lado, p, n0);
            for (int i = n0 + 3; i < fim; i += 3) {
                float vx = (p[i] - v[i]) * guarda;
                float vy = (p[i + 1] - v[i + 1]) * guarda;
                float vz = (p[i + 2] - v[i + 2]) * guarda;
                v[i] = p[i];
                v[i + 1] = p[i + 1];
                v[i + 2] = p[i + 2];
                p[i] += vx;
                p[i + 1] += vy - queda;
                p[i + 2] += vz;
            }
            lembrar(e, r, lado, memoria);
            for (int it = 0; it < ITERACOES; it++) {
                for (int k = 0; k < ELOS; k++) {
                    int a = n0 + k * 3;
                    float l = f.comprimentos[lado * ELOS + k] * e.solto;
                    float dx = p[a + 3] - p[a];
                    float dy = p[a + 4] - p[a + 1];
                    float dz = p[a + 5] - p[a + 2];
                    float d = norma(dx, dy, dz);
                    if (d > 1.0e-9f) {
                        float c = (d - l) / d;
                        if (k == 0) {
                            p[a + 3] -= dx * c;
                            p[a + 4] -= dy * c;
                            p[a + 5] -= dz * c;
                        } else {
                            c *= 0.5f;
                            p[a] += dx * c;
                            p[a + 1] += dy * c;
                            p[a + 2] += dz * c;
                            p[a + 3] -= dx * c;
                            p[a + 4] -= dy * c;
                            p[a + 5] -= dz * c;
                        }
                    }
                }
                for (int i = n0 + 4; i < fim; i += 3) {
                    if (p[i] < base) {
                        p[i] = base;
                    }
                }
            }
            System.arraycopy(r, 3, q, 0, 4);
            previsto(f, q, lado * ELOS);
            girar(r, 3, f.apoios[lado * ELOS * 3], f.apoios[lado * ELOS * 3 + 1], f.apoios[lado * ELOS * 3 + 2], q, 12);
            float fx = q[8];
            float fz = q[10];
            for (int k = 0; k < ELOS; k++) {
                int a = n0 + k * 3;
                float l = f.comprimentos[lado * ELOS + k] * e.solto;
                if (k == 0) {
                    colocar(p, a, l, base, fx, fz, q[12], q[13], q[14], CONE_DO_CORTE);
                } else {
                    float antes = f.comprimentos[lado * ELOS + k - 1] * e.solto;
                    colocar(p, a, l, base, fx, fz, (p[a] - p[a - 3]) / antes, (p[a + 1] - p[a - 2]) / antes, (p[a + 2] - p[a - 1]) / antes, DOBRA_MAXIMA);
                }
            }
            for (int i = n0 + 3; i < fim; i += 3) {
                if (p[i + 1] <= base + CONTATO) {
                    v[i + 1] = p[i + 1];
                    float hx = p[i] - v[i];
                    float hz = p[i + 2] - v[i + 2];
                    float m = (float) Math.sqrt(hx * hx + hz * hz);
                    if (m <= limite) {
                        v[i] = p[i];
                        v[i + 2] = p[i + 2];
                    } else {
                        float k = limite / m;
                        v[i] += hx * k;
                        v[i + 2] += hz * k;
                    }
                }
            }
        }
    }

    static void lembrar(Estado e, float[] r, int lado, float memoria) {
        Forma f = e.forma;
        float[] p = e.pos;
        float[] q = e.q;
        int n0 = lado * NOS * 3;
        System.arraycopy(r, 3, q, 0, 4);
        if (f.reta) {
            int i = lado * ELOS;
            girar(r, 3, f.cordas[i * 3], f.cordas[i * 3 + 1], f.cordas[i * 3 + 2], q, 8);
        }
        for (int k = 0; k < ELOS; k++) {
            int i = lado * ELOS + k;
            int a = n0 + k * 3;
            if (!f.reta) {
                previsto(f, q, i);
            } else if (k > 0) {
                float dx = p[a] - p[a - 3];
                float dy = p[a + 1] - p[a - 2];
                float dz = p[a + 2] - p[a - 1];
                float d = norma(dx, dy, dz);
                if (d > 1.0e-9f) {
                    q[8] = dx / d;
                    q[9] = dy / d;
                    q[10] = dz / d;
                }
            }
            float l = f.comprimentos[i] * e.solto;
            float cx = (p[a] + q[8] * l - p[a + 3]) * memoria;
            float cy = (p[a + 1] + q[9] * l - p[a + 4]) * memoria;
            float cz = (p[a + 2] + q[10] * l - p[a + 5]) * memoria;
            if (k == 0) {
                p[a + 3] += cx;
                p[a + 4] += cy;
                p[a + 5] += cz;
            } else {
                p[a + 3] += cx * 0.5f;
                p[a + 4] += cy * 0.5f;
                p[a + 5] += cz * 0.5f;
                p[a] -= cx * 0.5f;
                p[a + 1] -= cy * 0.5f;
                p[a + 2] -= cz * 0.5f;
            }
            if (!f.reta) {
                quadro(f, q, i, p, a);
            }
        }
    }

    static void saida(Estado e, float base) {
        Forma f = e.forma;
        float[] s = e.saida;
        float[] p = e.pos;
        float[] q = e.q;
        for (int lado = 0; lado < LADOS; lado++) {
            int n0 = lado * NOS * 3;
            ancora(f, e.raiz, lado, s, n0);
            System.arraycopy(e.raiz, 3, q, 0, 4);
            for (int k = 0; k < ELOS; k++) {
                int i = lado * ELOS + k;
                int a = n0 + k * 3;
                s[a + 3] = p[a + 3];
                s[a + 4] = p[a + 4];
                s[a + 5] = p[a + 5];
                previsto(f, q, i);
                colocar(s, a, f.comprimentos[i] * e.solto, base, q[8], q[10], 0.0f, 0.0f, 0.0f, SEM_LIMITE);
                quadro(f, q, i, s, a);
                System.arraycopy(q, 0, e.giros, i * 4, 4);
            }
        }
    }

    static void previsto(Forma f, float[] q, int i) {
        compor(q, 0, f.repouso, i * 4, q, 4);
        girar(q, 4, f.cordas[i * 3], f.cordas[i * 3 + 1], f.cordas[i * 3 + 2], q, 8);
    }

    static void quadro(Forma f, float[] q, int i, float[] p, int a) {
        compor(q, 0, f.transporte, i * 4, q, 16);
        float dx = p[a + 3] - p[a];
        float dy = p[a + 4] - p[a + 1];
        float dz = p[a + 5] - p[a + 2];
        float d = norma(dx, dy, dz);
        if (d < 1.0e-9f) {
            System.arraycopy(q, 16, q, 0, 4);
            return;
        }
        girar(q, 0, f.apoios[i * 3], f.apoios[i * 3 + 1], f.apoios[i * 3 + 2], q, 12);
        girar(q, 0, f.normais[i * 3], f.normais[i * 3 + 1], f.normais[i * 3 + 2], q, 20);
        arco(q[12], q[13], q[14], dx / d, dy / d, dz / d, q[20], q[21], q[22], q, 4);
        compor(q, 4, q, 16, q, 0);
        normalizar4(q, 0);
    }

    static void colocar(float[] p, int a, float l, float base, float fx, float fz, float ux, float uy, float uz, float minimo) {
        int b = a + 3;
        float dx = p[b] - p[a];
        float dy = p[b + 1] - p[a + 1];
        float dz = p[b + 2] - p[a + 2];
        float d = norma(dx, dy, dz);
        if (d < 1.0e-9f) {
            dx = 0.0f;
            dy = -1.0f;
            dz = 0.0f;
        } else {
            dx /= d;
            dy /= d;
            dz /= d;
        }
        float c = dx * ux + dy * uy + dz * uz;
        if (c < minimo) {
            float wx = dx - c * ux;
            float wy = dy - c * uy;
            float wz = dz - c * uz;
            float w = norma(wx, wy, wz);
            if (w < 1.0e-6f) {
                if (Math.abs(ux) < 0.9f) {
                    wx = 0.0f;
                    wy = uz;
                    wz = -uy;
                } else {
                    wx = -uz;
                    wy = 0.0f;
                    wz = ux;
                }
                w = norma(wx, wy, wz);
            }
            float seno = (float) Math.sqrt(1.0f - minimo * minimo) / w;
            dx = minimo * ux + seno * wx;
            dy = minimo * uy + seno * wy;
            dz = minimo * uz + seno * wz;
        }
        float x = p[a] + dx * l;
        float y = p[a + 1] + dy * l;
        float z = p[a + 2] + dz * l;
        if (y < base) {
            float altura = base - p[a + 1];
            if (altura >= l) {
                x = p[a];
                y = p[a + 1] + l;
                z = p[a + 2];
            } else {
                float raio = (float) Math.sqrt(Math.max(0.0f, l * l - altura * altura));
                float hx = dx;
                float hz = dz;
                float h = (float) Math.sqrt(hx * hx + hz * hz);
                if (h < 1.0e-6f) {
                    hx = fx;
                    hz = fz;
                    h = (float) Math.sqrt(hx * hx + hz * hz);
                }
                if (h < 1.0e-6f) {
                    hx = 0.0f;
                    hz = 1.0f;
                    h = 1.0f;
                }
                x = p[a] + hx / h * raio;
                y = base;
                z = p[a + 2] + hz / h * raio;
            }
        }
        p[b] = x;
        p[b + 1] = y;
        p[b + 2] = z;
    }

    static void ancora(Forma f, float[] raiz, int lado, float[] destino, int inicio) {
        girar(raiz, 3, f.ancoras[lado * 3], f.ancoras[lado * 3 + 1], f.ancoras[lado * 3 + 2], destino, inicio);
        destino[inicio] += raiz[0];
        destino[inicio + 1] += raiz[1];
        destino[inicio + 2] += raiz[2];
    }

    static void mover(Estado e, float[] m) {
        double meio = reduzir(m[0]) * 0.5;
        double sm = seno(meio);
        double cm = cosseno(meio);
        float c = (float) (cm * cm - sm * sm);
        float s = (float) (2.0 * sm * cm);
        for (int i = 0; i < e.pos.length; i += 3) {
            mover(e.pos, i, c, s, m);
            mover(e.antes, i, c, s, m);
        }
        mover(e.raiz, 0, c, s, m);
        float[] q = e.q;
        q[0] = 0.0f;
        q[1] = (float) -sm;
        q[2] = 0.0f;
        q[3] = (float) cm;
        compor(q, 0, e.raiz, 3, e.raiz, 3);
        normalizar4(e.raiz, 3);
    }

    static void mover(float[] p, int i, float c, float s, float[] m) {
        float x = p[i];
        float z = p[i + 2];
        p[i] = c * x - s * z + m[1];
        p[i + 1] += m[2];
        p[i + 2] = s * x + c * z + m[3];
    }

    static void movimentoDoQuadro(float xAntes, float yAntes, float zAntes, float anguloAntes, float x, float y, float z, float angulo,
                                  float[] saida) {
        double dx = (double) xAntes - x;
        double dy = (double) yAntes - y;
        double meio = reduzir(angulo) * 0.5;
        double sm = seno(meio);
        double cm = cosseno(meio);
        double c = cm * cm - sm * sm;
        double s = 2.0 * sm * cm;
        saida[0] = (float) reduzir((double) angulo - anguloAntes);
        saida[1] = (float) ((-c * dx - s * dy) / NO_CHAO);
        saida[2] = (float) (((double) zAntes - z) / NA_ALTURA);
        saida[3] = (float) ((-s * dx + c * dy) / NO_CHAO);
    }

    static void raizDoEsqueleto(Matrix4f osso, Matrix4f acima, float fracao, float[] raiz) {
        float f = 1.0f - fracao;
        raiz[0] = osso.m03 * f + acima.m03 * fracao;
        raiz[1] = osso.m13 * f + acima.m13 * fracao;
        raiz[2] = osso.m23 * f + acima.m23 * fracao;
        float a = norma(osso.m00, osso.m10, osso.m20);
        float b = norma(osso.m01, osso.m11, osso.m21);
        float c = norma(osso.m02, osso.m12, osso.m22);
        deMatriz(osso.m00 / a, osso.m01 / b, osso.m02 / c, osso.m10 / a, osso.m11 / b, osso.m12 / c, osso.m20 / a, osso.m21 / b,
                osso.m22 / c, raiz, 3);
    }

    static void escrever(Estado e, int lado, int elo, float[] ajuste, Matrix4f destino) {
        int i = lado * ELOS + elo;
        int n = (lado * NOS + elo) * 3;
        float[] g = e.giros;
        float x = g[i * 4];
        float y = g[i * 4 + 1];
        float z = g[i * 4 + 2];
        float w = g[i * 4 + 3];
        float r00 = 1.0f - 2.0f * (y * y + z * z);
        float r01 = 2.0f * (x * y - z * w);
        float r02 = 2.0f * (x * z + y * w);
        float r10 = 2.0f * (x * y + z * w);
        float r11 = 1.0f - 2.0f * (x * x + z * z);
        float r12 = 2.0f * (y * z - x * w);
        float r20 = 2.0f * (x * z - y * w);
        float r21 = 2.0f * (y * z + x * w);
        float r22 = 1.0f - 2.0f * (x * x + y * y);
        float cx = e.forma.cordas[i * 3];
        float cy = e.forma.cordas[i * 3 + 1];
        float cz = e.forma.cordas[i * 3 + 2];
        float k = e.solto - 1.0f;
        float dx = (r00 * cx + r01 * cy + r02 * cz) * k;
        float dy = (r10 * cx + r11 * cy + r12 * cz) * k;
        float dz = (r20 * cx + r21 * cy + r22 * cz) * k;
        float[] m = e.q;
        m[0] = r00 + dx * cx;
        m[1] = r01 + dx * cy;
        m[2] = r02 + dx * cz;
        m[3] = e.saida[n];
        m[4] = r10 + dy * cx;
        m[5] = r11 + dy * cy;
        m[6] = r12 + dy * cz;
        m[7] = e.saida[n + 1];
        m[8] = r20 + dz * cx;
        m[9] = r21 + dz * cy;
        m[10] = r22 + dz * cz;
        m[11] = e.saida[n + 2];
        if (ajuste != null) {
            for (int r = 0; r < 3; r++) {
                float a0 = m[r * 4];
                float a1 = m[r * 4 + 1];
                float a2 = m[r * 4 + 2];
                float a3 = m[r * 4 + 3];
                for (int c = 0; c < 4; c++) {
                    m[12 + r * 4 + c] = a0 * ajuste[c] + a1 * ajuste[4 + c] + a2 * ajuste[8 + c] + a3 * ajuste[12 + c];
                }
            }
            System.arraycopy(m, 12, m, 0, 12);
        }
        destino.m00 = m[0];
        destino.m01 = m[1];
        destino.m02 = m[2];
        destino.m03 = m[3];
        destino.m10 = m[4];
        destino.m11 = m[5];
        destino.m12 = m[6];
        destino.m13 = m[7];
        destino.m20 = m[8];
        destino.m21 = m[9];
        destino.m22 = m[10];
        destino.m23 = m[11];
        destino.m30 = 0.0f;
        destino.m31 = 0.0f;
        destino.m32 = 0.0f;
        destino.m33 = 1.0f;
    }

    static void local(Estado e, int lado, int elo, float[] giro, float[] posicao) {
        int i = lado * ELOS + elo;
        int n = (lado * NOS + elo) * 3;
        float[] t = e.q;
        if (elo == 0) {
            conjugar(e.raiz, 3, t, 0);
            girar(t, 0, e.saida[n] - e.raiz[0], e.saida[n + 1] - e.raiz[1], e.saida[n + 2] - e.raiz[2], posicao, 0);
        } else {
            conjugar(e.giros, i * 4 - 4, t, 0);
            girar(t, 0, e.saida[n] - e.saida[n - 3], e.saida[n + 1] - e.saida[n - 2], e.saida[n + 2] - e.saida[n - 1], posicao, 0);
        }
        compor(t, 0, e.giros, i * 4, giro, 0);
    }

    static void interpolar(float[] a, float[] b, float t, float[] s) {
        float u = 1.0f - t;
        s[0] = a[0] * u + b[0] * t;
        s[1] = a[1] * u + b[1] * t;
        s[2] = a[2] * u + b[2] * t;
        float tb = a[3] * b[3] + a[4] * b[4] + a[5] * b[5] + a[6] * b[6] < 0.0f ? -t : t;
        s[3] = a[3] * u + b[3] * tb;
        s[4] = a[4] * u + b[4] * tb;
        s[5] = a[5] * u + b[5] * tb;
        s[6] = a[6] * u + b[6] * tb;
        normalizar4(s, 3);
    }

    static double reduzir(double angulo) {
        return angulo - VOLTA * Math.rint(angulo / VOLTA);
    }

    static double seno(double x) {
        double x2 = x * x;
        return x * (1.0 - x2 / 6.0 * (1.0 - x2 / 20.0 * (1.0 - x2 / 42.0 * (1.0 - x2 / 72.0 * (1.0 - x2 / 110.0 * (1.0 - x2 / 156.0 * (1.0
                - x2 / 210.0)))))));
    }

    static double cosseno(double x) {
        double x2 = x * x;
        return 1.0 - x2 / 2.0 * (1.0 - x2 / 12.0 * (1.0 - x2 / 30.0 * (1.0 - x2 / 56.0 * (1.0 - x2 / 90.0 * (1.0 - x2 / 132.0 * (1.0
                - x2 / 182.0 * (1.0 - x2 / 240.0)))))));
    }

    static float distancia(float[] a, float[] b) {
        return norma(a[0] - b[0], a[1] - b[1], a[2] - b[2]);
    }

    static float norma(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    static void normalizar3(float[] v, int i) {
        float n = norma(v[i], v[i + 1], v[i + 2]);
        if (n > 1.0e-12f) {
            v[i] /= n;
            v[i + 1] /= n;
            v[i + 2] /= n;
        }
    }

    static void normalizar4(float[] q, int i) {
        float n = (float) Math.sqrt(q[i] * q[i] + q[i + 1] * q[i + 1] + q[i + 2] * q[i + 2] + q[i + 3] * q[i + 3]);
        if (n < 1.0e-12f) {
            q[i] = 0.0f;
            q[i + 1] = 0.0f;
            q[i + 2] = 0.0f;
            q[i + 3] = 1.0f;
            return;
        }
        q[i] /= n;
        q[i + 1] /= n;
        q[i + 2] /= n;
        q[i + 3] /= n;
    }

    static void conjugar(float[] q, int i, float[] s, int j) {
        float x = q[i];
        float y = q[i + 1];
        float z = q[i + 2];
        float w = q[i + 3];
        s[j] = -x;
        s[j + 1] = -y;
        s[j + 2] = -z;
        s[j + 3] = w;
    }

    static void compor(float[] a, int i, float[] b, int j, float[] s, int k) {
        float ax = a[i];
        float ay = a[i + 1];
        float az = a[i + 2];
        float aw = a[i + 3];
        float bx = b[j];
        float by = b[j + 1];
        float bz = b[j + 2];
        float bw = b[j + 3];
        s[k] = aw * bx + ax * bw + ay * bz - az * by;
        s[k + 1] = aw * by - ax * bz + ay * bw + az * bx;
        s[k + 2] = aw * bz + ax * by - ay * bx + az * bw;
        s[k + 3] = aw * bw - ax * bx - ay * by - az * bz;
    }

    static void girar(float[] q, int i, float x, float y, float z, float[] s, int j) {
        float qx = q[i];
        float qy = q[i + 1];
        float qz = q[i + 2];
        float qw = q[i + 3];
        float tx = 2.0f * (qy * z - qz * y);
        float ty = 2.0f * (qz * x - qx * z);
        float tz = 2.0f * (qx * y - qy * x);
        s[j] = x + qw * tx + qy * tz - qz * ty;
        s[j + 1] = y + qw * ty + qz * tx - qx * tz;
        s[j + 2] = z + qw * tz + qx * ty - qy * tx;
    }

    static void arco(float ux, float uy, float uz, float vx, float vy, float vz, float wx, float wy, float wz, float[] s, int i) {
        float d = ux * vx + uy * vy + uz * vz;
        if (d < -0.99999f) {
            s[i] = wx;
            s[i + 1] = wy;
            s[i + 2] = wz;
            s[i + 3] = 0.0f;
        } else {
            s[i] = uy * vz - uz * vy;
            s[i + 1] = uz * vx - ux * vz;
            s[i + 2] = ux * vy - uy * vx;
            s[i + 3] = 1.0f + d;
        }
        normalizar4(s, i);
    }

    static void perpendicular(float[] c, int i, float[] s, int j) {
        float x = c[i];
        float y = c[i + 1];
        float z = c[i + 2];
        if (Math.abs(x) < 0.9f) {
            s[j] = 0.0f;
            s[j + 1] = z;
            s[j + 2] = -y;
        } else {
            s[j] = -z;
            s[j + 1] = 0.0f;
            s[j + 2] = x;
        }
        normalizar3(s, j);
    }

    static void deMatriz(float m00, float m01, float m02, float m10, float m11, float m12, float m20, float m21, float m22, float[] s, int i) {
        float traco = m00 + m11 + m22;
        if (traco > 0.0f) {
            float k = (float) Math.sqrt(traco + 1.0f) * 2.0f;
            s[i] = (m21 - m12) / k;
            s[i + 1] = (m02 - m20) / k;
            s[i + 2] = (m10 - m01) / k;
            s[i + 3] = 0.25f * k;
        } else if (m00 > m11 && m00 > m22) {
            float k = (float) Math.sqrt(1.0f + m00 - m11 - m22) * 2.0f;
            s[i] = 0.25f * k;
            s[i + 1] = (m01 + m10) / k;
            s[i + 2] = (m02 + m20) / k;
            s[i + 3] = (m21 - m12) / k;
        } else if (m11 > m22) {
            float k = (float) Math.sqrt(1.0f + m11 - m00 - m22) * 2.0f;
            s[i] = (m01 + m10) / k;
            s[i + 1] = 0.25f * k;
            s[i + 2] = (m12 + m21) / k;
            s[i + 3] = (m02 - m20) / k;
        } else {
            float k = (float) Math.sqrt(1.0f + m22 - m00 - m11) * 2.0f;
            s[i] = (m02 + m20) / k;
            s[i + 1] = (m12 + m21) / k;
            s[i + 2] = 0.25f * k;
            s[i + 3] = (m10 - m01) / k;
        }
        normalizar4(s, i);
    }
}
