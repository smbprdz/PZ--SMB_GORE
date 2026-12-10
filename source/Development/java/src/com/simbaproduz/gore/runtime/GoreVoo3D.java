package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;
import zombie.core.skinnedmodel.HelperFunctions;
import zombie.core.skinnedmodel.animation.BoneTransform;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;

final class GoreVoo3D {
    static final float GRAVIDADE = GoreCorte.GRAVIDADE;
    static final float ANDAR = GoreGotas.ALTURA_DO_ANDAR;
    static final float AMORTECIMENTO = 0.5f;
    static final float PARADA_DO_GIRO = 0.1f;
    static final float RESTITUICAO = 0.05f;
    static final float ATRITO = 0.7f;
    static final float DESLIZE_MINIMO = 0.1f;
    static final float DESLIZE_MAXIMO = 0.3f;
    static final float OSCILACAO_DO_EIXO = (float) Math.toRadians(15.0);
    static final float CENTRO_DO_BRACO = 0.45f;
    static final float CENTRO_DA_PERNA = 0.42f;
    static final float INERCIA_DO_BRACO = 0.14f;
    static final float INERCIA_DA_PERNA = 0.8f;
    static final float INERCIA_DA_CABECA = 0.02f;
    static final float[] GIRO_DO_MEMBRO = {5.0f, 12.0f};
    static final float[] GIRO_DA_CABECA = {8.0f, 15.0f};
    static final float[] SUBIDA = {1.0f, 2.0f};
    static final float[] SAIDA_DA_LAMINA = {0.5f, 1.5f};
    static final float[] SAIDA_DO_TIRO = {2.0f, 4.0f};
    static final float[] SAIDA_DA_EXPLOSAO = {4.0f, 8.0f};
    static final int BRACO = 0;
    static final int PERNA = 1;
    static final int CABECA = 2;
    static final float SINAL_DO_ANGULO = -1.0f;
    static final long VALIDADE_DA_ANCORA_MS = 3000L;
    private static final Map<IsoDeadBody, Voo> VOOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Object[]> ANCORAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, float[]> LUGARES = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long alinhados;
    private static volatile long semAncora;
    private static volatile long comecados;
    private static volatile long planejados;
    private static volatile long semCentro;
    private static volatile long desenhados;
    private static volatile float largadaMaximaCm;
    private static volatile float chegadaMaximaCm;
    private static volatile long largadasAcimaDe5Cm;

    record Plano(float[] saida, float[] centro, float[] rumo, float subida, float horizontal, float noAr, float deslize, float velocidadeDoDeslize,
                 float tempoDoDeslize, float quique, float tempoDoQuique, float giroInicial, float giroNoPouso, float giroTotal, float[] eixo,
                 float total) {
    }

    static final class Voo {
        final float sx;
        final float sy;
        final float sz;
        final float fx;
        final float fy;
        final float fz;
        final float altura;
        final float anguloFinal;
        final boolean deCelula;
        volatile long inicio;
        final long semente;
        final float fimDoIso;
        Plano plano;
        int tipo = -1;
        float[] centroNoModelo;
        Object[] ancora;
        org.joml.Quaternionf giroInicial;
        GoreBalistica.Plano balistica;
        float[] repousoCentro;
        float[] erroInicio;
        float[] erroFim;

        Voo(float sx, float sy, float sz, float fx, float fy, float fz, float altura, float anguloFinal, boolean deCelula, long inicio, long semente,
            float fimDoIso) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
            this.fx = fx;
            this.fy = fy;
            this.fz = fz;
            this.altura = altura;
            this.anguloFinal = anguloFinal;
            this.deCelula = deCelula;
            this.inicio = inicio;
            this.semente = semente;
            this.fimDoIso = fimDoIso;
        }
    }

    private GoreVoo3D() {
    }

    static String contagem() {
        return "voo3d_comecados=" + comecados + " voo3d_planejados=" + planejados + " voo3d_sem_centro=" + semCentro + " voo3d_desenhados="
                + desenhados + " voo3d_ativos=" + VOOS.size() + " voo3d_alinhados=" + alinhados + " voo3d_sem_ancora=" + semAncora
                + " voo3d_largada_max_cm=" + Math.round(largadaMaximaCm * 10.0f) / 10.0f + " voo3d_chegada_max_cm=" + Math.round(chegadaMaximaCm * 10.0f) / 10.0f
                + " voo3d_largadas_acima_5cm=" + largadasAcimaDe5Cm;
    }

    static void comecar(IsoDeadBody corpo, float sx, float sy, float sz, float fx, float fy, float fz, float altura, float anguloFinal,
                        boolean deCelula, long inicio, long semente, float fimDoIso) {
        comecar(corpo, sx, sy, sz, fx, fy, fz, altura, anguloFinal, deCelula, inicio, semente, fimDoIso, null);
    }

    static void comecar(IsoDeadBody corpo, float sx, float sy, float sz, float fx, float fy, float fz, float altura, float anguloFinal,
                        boolean deCelula, long inicio, long semente, float fimDoIso, IsoZombie dono) {
        Voo v = new Voo(sx, sy, sz, fx, fy, fz, altura, anguloFinal, deCelula, inicio, semente, fimDoIso);
        Object[] ancora = dono == null ? null : ANCORAS.get(dono);
        v.ancora = ancora != null && System.currentTimeMillis() - (Long) ancora[0] <= VALIDADE_DA_ANCORA_MS ? ancora : null;
        VOOS.put(corpo, v);
        comecados++;
    }

    static void comecar(IsoDeadBody corpo, GoreBalistica.Plano plano, long inicio, long semente, IsoZombie dono) {
        GoreLancamento.medirLargada(dono, corpo, plano);
        Voo v = new Voo(plano.sx(), plano.sy(), plano.sz() / ANDAR, corpo.getX(), corpo.getY(), corpo.getZ(), 0.0f, corpo.getAngle(),
                GorePreFratura.doCorpo(corpo) != null, inicio, semente, plano.total());
        v.balistica = plano;
        Object[] ancora = dono == null ? null : ANCORAS.get(dono);
        v.ancora = ancora != null && System.currentTimeMillis() - (Long) ancora[0] <= VALIDADE_DA_ANCORA_MS ? ancora : null;
        VOOS.put(corpo, v);
        comecados++;
    }

    static float[] metrosNaCamera(float[] p, float camX, float camY, float camZ) {
        return new float[] {-(p[0] - camX), p[2] - camZ * ANDAR, -(p[1] - camY)};
    }

    static float[] eixoNaCamera(GoreBalistica.Plano b) {
        float[] e = {b.wx(), -b.wz(), b.wy()};
        float n = (float) Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]);
        if (n > 1.0e-4f) {
            return new float[] {e[0] / n, e[1] / n, e[2] / n};
        }
        float[] v = {-b.vx(), 0.0f, -b.vy()};
        float h = (float) Math.hypot(v[0], v[2]);
        return h > 1.0e-4f ? new float[] {v[2] / h, 0.0f, -v[0] / h} : new float[] {1.0f, 0.0f, 0.0f};
    }

    static org.joml.Quaternionf giroBalistico(GoreBalistica.Plano b, org.joml.Quaternionf inicial, float t) {
        float[] e = eixoNaCamera(b);
        float total = GoreBalistica.angulo(b, b.total());
        float theta = t >= b.total() ? total : GoreBalistica.angulo(b, t);
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotationAxis(theta - total, e[0], e[1], e[2]);
        if (inicial != null && t < b.total()) {
            float s = suave(t / Math.max(1.0e-3f, b.total()));
            org.joml.Quaternionf partida = new org.joml.Quaternionf().rotationAxis(total, e[0], e[1], e[2]).mul(inicial);
            q.mul(partida.slerp(new org.joml.Quaternionf(), s));
        }
        return q;
    }

    static float[] centroComEmenda(float[] doPlano, float[] erroInicio, float[] erroFim, float t, float total) {
        float[] e = GoreBalistica.emenda(erroInicio, t);
        float kf = Math.min(1.0f, Math.max(0.0f, t) / Math.max(1.0e-3f, total));
        return new float[] {doPlano[0] + e[0] + erroFim[0] * kf, doPlano[1] + e[1] + erroFim[1] * kf, doPlano[2] + e[2] + erroFim[2] * kf};
    }

    static boolean moverBalistico(Voo v, IsoDeadBody corpo, SkinningData pele, org.joml.Matrix4f modelo, float camX, float camY, float camZ, float t,
                                  float[] fim, org.joml.Matrix4f repouso, org.joml.Matrix4f saida) {
        GoreBalistica.Plano b = v.balistica;
        if (t >= b.total()) {
            VOOS.remove(corpo);
            return false;
        }
        if (v.repousoCentro == null) {
            float[] centro = new float[3];
            int[] tipo = tipoECentro(corpo, pele, centro);
            if (tipo == null) {
                semCentro++;
                VOOS.remove(corpo);
                return false;
            }
            float dx = 0.0f;
            float dz = 0.0f;
            if (GorePreFratura.doCorpo(corpo) != null) {
                dx = centro[0];
                dz = centro[2];
                centro[0] = 0.0f;
                centro[2] = 0.0f;
            }
            org.joml.Vector3f c = modelo.transformPosition(new org.joml.Vector3f(centro[0], centro[1], centro[2]));
            repouso.transformPosition(c);
            float[] doServidor = metrosNaCamera(GoreBalistica.centro(b, t), camX, camY, camZ);
            float[] fimDoServidor = metrosNaCamera(GoreBalistica.centro(b, b.total()), camX, camY, camZ);
            float[] c0 = doServidor;
            org.joml.Matrix4f partida = alinhar(v.ancora, ancoraDoPedaco(corpo), corpo, pele, modelo, camX, camY, camZ, dx, dz);
            if (partida != null) {
                org.joml.Matrix4f relativa = partida.mul(new org.joml.Matrix4f(repouso).invert());
                org.joml.Vector3f c0v = relativa.transformPosition(new org.joml.Vector3f(c));
                v.giroInicial = relativa.getNormalizedRotation(new org.joml.Quaternionf());
                c0 = new float[] {c0v.x, c0v.y, c0v.z};
                alinhados++;
            } else {
                semAncora++;
            }
            v.repousoCentro = new float[] {c.x - fim[0], c.y - fim[1], c.z - fim[2]};
            v.erroInicio = new float[] {c0[0] - doServidor[0], c0[1] - doServidor[1], c0[2] - doServidor[2]};
            v.erroFim = new float[] {c.x - fimDoServidor[0], c.y - fimDoServidor[1], c.z - fimDoServidor[2]};
            float largada = (float) Math.sqrt(v.erroInicio[0] * v.erroInicio[0] + v.erroInicio[1] * v.erroInicio[1] + v.erroInicio[2] * v.erroInicio[2]);
            float chegada = (float) Math.sqrt(v.erroFim[0] * v.erroFim[0] + v.erroFim[1] * v.erroFim[1] + v.erroFim[2] * v.erroFim[2]);
            largadaMaximaCm = Math.max(largadaMaximaCm, largada * 100.0f);
            chegadaMaximaCm = Math.max(chegadaMaximaCm, chegada * 100.0f);
            largadasAcimaDe5Cm += largada > GoreBalistica.EMENDA_MAXIMA_M ? 1 : 0;
            GoreRegistro.anotar("cli_voo_3d", "p=" + System.identityHashCode(corpo) + "|largada_cm=" + GoreRegistro.num(largada * 100.0f)
                    + "|chegada_cm=" + GoreRegistro.num(chegada * 100.0f) + "|ancora=" + (partida != null) + "|flags=" + b.flags());
            planejados++;
        }
        float[] c = centroComEmenda(metrosNaCamera(GoreBalistica.centro(b, t), camX, camY, camZ), v.erroInicio, v.erroFim, t, b.total());
        float[] rc = {fim[0] + v.repousoCentro[0], fim[1] + v.repousoCentro[1], fim[2] + v.repousoCentro[2]};
        saida.translation(c[0], c[1], c[2]).rotate(giroBalistico(b, v.giroInicial, t)).translate(-rc[0], -rc[1], -rc[2]).mul(repouso);
        desenhados++;
        return true;
    }

    static void reiniciar(IsoDeadBody corpo, long agora) {
        Voo v = VOOS.get(corpo);
        if (v != null) {
            v.inicio = agora;
        }
    }

    static void renovarAncora(IsoZombie zumbi) {
        Object[] antes = ANCORAS.remove(zumbi);
        guardarAncora(zumbi);
        Object[] nova = ANCORAS.get(zumbi);
        if (antes == null || nova == null) {
            if (nova == null && antes != null) {
                ANCORAS.put(zumbi, antes);
            }
            return;
        }
        synchronized (VOOS) {
            for (Voo v : VOOS.values()) {
                if (v != null && v.ancora == antes && v.plano == null) {
                    v.ancora = nova;
                }
            }
        }
    }

    static void guardarAncora(IsoZombie zumbi) {
        Object[] antes = ANCORAS.get(zumbi);
        long agora = System.currentTimeMillis();
        if (antes != null && agora - (Long) antes[0] <= VALIDADE_DA_ANCORA_MS) {
            return;
        }
        AnimationPlayer esqueleto = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        if (esqueleto == null || !esqueleto.isReady()) {
            return;
        }
        int n = esqueleto.getModelTransformsCount();
        Matrix4f[] ossos = new Matrix4f[n];
        for (int i = 0; i < n; i++) {
            ossos[i] = new Matrix4f(esqueleto.getModelTransformAt(i));
        }
        float[] lugar = LUGARES.get(zumbi);
        ANCORAS.put(zumbi, new Object[] {agora, ossos, lugar == null ? null : lugar.clone()});
    }

    static void lugar(IsoZombie zumbi, float[] valores, int de, float camX, float camY, float camZ) {
        float[] l = LUGARES.computeIfAbsent(zumbi, z -> new float[19]);
        System.arraycopy(valores, de, l, 0, 16);
        l[16] = camX;
        l[17] = camY;
        l[18] = camZ;
    }

    static org.joml.Matrix4f paraJoml(Matrix4f m) {
        return new org.joml.Matrix4f(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11, m.m21, m.m31, m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23,
                m.m33);
    }

    static org.joml.Matrix4f lugarNaCamera(float[] lugar, float camX, float camY, float camZ) {
        org.joml.Matrix4f z = new org.joml.Matrix4f().set(lugar, 0);
        z.m30(z.m30() + camX - lugar[16]);
        z.m31(z.m31() - (camZ - lugar[18]) * ANDAR);
        z.m32(z.m32() + camY - lugar[17]);
        return z;
    }

    static org.joml.Matrix4f alinhar(Object[] ancora, String osso, IsoDeadBody corpo, SkinningData pele, org.joml.Matrix4f modelo, float camX,
                                     float camY, float camZ, float dx, float dz) {
        if (ancora == null || osso == null || ancora[2] == null) {
            return null;
        }
        Matrix4f[] doZumbi = (Matrix4f[]) ancora[1];
        Integer i = pele.boneIndices.get(osso);
        TwistableBoneTransform[] pose = corpo.getDiedBoneTransforms();
        if (i == null || i >= doZumbi.length || pose == null) {
            return null;
        }
        Matrix4f[] m = ossos(pose, pele);
        if (i >= m.length) {
            return null;
        }
        org.joml.Matrix4f doPedaco = paraJoml(m[i]);
        doPedaco.m30(doPedaco.m30() - dx);
        doPedaco.m32(doPedaco.m32() - dz);
        return lugarNaCamera((float[]) ancora[2], camX, camY, camZ).mul(paraJoml(doZumbi[i])).mul(doPedaco.invert())
                .mul(new org.joml.Matrix4f(modelo).invert());
    }

    static String ancoraDoPedaco(IsoDeadBody corpo) {
        GorePreFratura.Pedaco pedaco = GorePreFratura.doCorpo(corpo);
        if (pedaco != null) {
            String[] ossos = GorePreFratura.OSSOS.get(pedaco.regiao());
            return ossos == null ? GoreCabeca.OSSO : ossos[0];
        }
        for (GoreCorteLivre.Pedido p : GoreCorteLivre.pedidosDoVisual(corpo.getHumanVisual())) {
            if (p.parte()) {
                return p.plano() != null || GoreCorte.naCabeca(p.osso()) ? GoreCabeca.OSSO : p.osso();
            }
        }
        GoreCorte.Lido lido = GoreCorte.ler(corpo, corpo.getHumanVisual());
        return lido == null || lido.parte() == null ? null : GoreCorte.RAMO.get(lido.parte());
    }

    static float suave(float x) {
        float t = Math.max(0.0f, Math.min(1.0f, x));
        return t * t * (3.0f - 2.0f * t);
    }

    static Voo de(IsoDeadBody corpo) {
        return VOOS.get(corpo);
    }

    static void terminar(IsoDeadBody corpo) {
        VOOS.remove(corpo);
    }

    static float[] faixaDaSaida(float altura) {
        return altura <= GoreCorte.ALTURA_DO_VOO + 0.01f ? SAIDA_DA_LAMINA : altura < 0.5f ? SAIDA_DO_TIRO : SAIDA_DA_EXPLOSAO;
    }

    static float noAr(float subida, float queda) {
        return (subida + (float) Math.sqrt(Math.max(0.0f, subida * subida + 2.0f * GRAVIDADE * queda))) / GRAVIDADE;
    }

    static float giroInicial(int tipo, float u) {
        if (tipo == CABECA) {
            return GIRO_DA_CABECA[0] + (GIRO_DA_CABECA[1] - GIRO_DA_CABECA[0]) * u;
        }
        float inercia = tipo == PERNA ? INERCIA_DA_PERNA : INERCIA_DO_BRACO;
        float faixa = (GIRO_DO_MEMBRO[1] - GIRO_DO_MEMBRO[0]) * (float) Math.sqrt(INERCIA_DO_BRACO / inercia);
        return GIRO_DO_MEMBRO[0] + faixa * u;
    }

    static Plano planejar(float[] saida, float[] centro, float altura, boolean deCelula, int tipo, long semente) {
        float dx = centro[0] - saida[0];
        float dz = centro[2] - saida[2];
        float d = (float) Math.hypot(dx, dz);
        float[] rumo = d > 1.0e-4f ? new float[] {dx / d, dz / d} : new float[] {1.0f, 0.0f};
        float queda = saida[1] - centro[1];
        float deslize = Math.min(Math.min(DESLIZE_MAXIMO, DESLIZE_MINIMO + 0.2f * GoreSemente.uniforme(semente, 2401)), 0.5f * d);
        float noChao = d - deslize;
        float subida;
        if (deCelula) {
            subida = (float) Math.sqrt(2.0f * GRAVIDADE * Math.max(0.05f, altura));
        } else {
            float[] faixa = faixaDaSaida(altura);
            float preferida = GoreSemente.uniforme(semente, 2402);
            subida = SUBIDA[0];
            float melhor = Float.MAX_VALUE;
            for (int k = 0; k <= 8; k++) {
                float v = SUBIDA[0] + (SUBIDA[1] - SUBIDA[0]) * k / 8.0f;
                float h = noChao / noAr(v, queda);
                float fora = h < faixa[0] ? faixa[0] - h : h > faixa[1] ? h - faixa[1] : 0.0f;
                float custo = fora + 0.01f * Math.abs(preferida - k / 8.0f);
                if (custo < melhor) {
                    melhor = custo;
                    subida = v;
                }
            }
        }
        float tempo = Math.max(0.05f, noAr(subida, queda));
        float horizontal = noChao / tempo;
        float impacto = Math.abs(subida - GRAVIDADE * tempo);
        float quique = RESTITUICAO * impacto;
        float tempoDoQuique = 2.0f * quique / GRAVIDADE;
        float velocidadeDoDeslize = (float) Math.sqrt(2.0f * ATRITO * GRAVIDADE * deslize);
        float tempoDoDeslize = velocidadeDoDeslize / (ATRITO * GRAVIDADE);
        float giro = giroInicial(tipo, GoreSemente.uniforme(semente, 2403)) * (GoreSemente.uniforme(semente, 2404) < 0.5f ? -1.0f : 1.0f);
        float giroNoPouso = giro * (float) Math.exp(-AMORTECIMENTO * tempo);
        float giroTotal = giro * (1.0f - (float) Math.exp(-AMORTECIMENTO * tempo)) / AMORTECIMENTO + giroNoPouso * PARADA_DO_GIRO * 0.5f;
        float[] v = {rumo[0] * horizontal, subida, rumo[1] * horizontal};
        float[] eixo = eixo(v, GoreSemente.uniforme(semente, 2405));
        float total = tempo + Math.max(Math.max(tempoDoDeslize, tempoDoQuique), PARADA_DO_GIRO);
        planejados++;
        return new Plano(saida.clone(), centro.clone(), rumo, subida, horizontal, tempo, deslize, velocidadeDoDeslize, tempoDoDeslize, quique,
                tempoDoQuique, giro, giroNoPouso, giroTotal, eixo, total);
    }

    static float[] eixo(float[] v, float u) {
        float nv = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        float[] n = nv > 1.0e-5f ? new float[] {v[0] / nv, v[1] / nv, v[2] / nv} : new float[] {1.0f, 0.0f, 0.0f};
        float[] a = {v[2], 0.0f, -v[0]};
        float na = (float) Math.sqrt(a[0] * a[0] + a[2] * a[2]);
        if (na < 1.0e-5f) {
            a = new float[] {1.0f, 0.0f, 0.0f};
        } else {
            a = new float[] {a[0] / na, 0.0f, a[2] / na};
        }
        float alfa = (u - 0.5f) * 2.0f * OSCILACAO_DO_EIXO;
        float c = (float) Math.cos(alfa);
        float s = (float) Math.sin(alfa);
        float[] cruz = {n[1] * a[2] - n[2] * a[1], n[2] * a[0] - n[0] * a[2], n[0] * a[1] - n[1] * a[0]};
        float[] r = {a[0] * c + cruz[0] * s, a[1] * c + cruz[1] * s, a[2] * c + cruz[2] * s};
        float nr = (float) Math.sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2]);
        return new float[] {r[0] / nr, r[1] / nr, r[2] / nr};
    }

    static float[] centroNoTempo(Plano p, float t) {
        float[] s = p.saida();
        if (t <= p.noAr()) {
            float h = p.horizontal() * Math.max(0.0f, t);
            return new float[] {s[0] + p.rumo()[0] * h, s[1] + p.subida() * t - 0.5f * GRAVIDADE * t * t, s[2] + p.rumo()[1] * h};
        }
        float noChao = (float) Math.hypot(p.centro()[0] - s[0], p.centro()[2] - s[2]) - p.deslize();
        float tau = t - p.noAr();
        float andou = tau >= p.tempoDoDeslize() ? p.deslize()
                : p.velocidadeDoDeslize() * tau - 0.5f * ATRITO * GRAVIDADE * tau * tau;
        float quique = tau < p.tempoDoQuique() ? p.quique() * tau - 0.5f * GRAVIDADE * tau * tau : 0.0f;
        return new float[] {s[0] + p.rumo()[0] * (noChao + andou), p.centro()[1] + Math.max(0.0f, quique), s[2] + p.rumo()[1] * (noChao + andou)};
    }

    static float anguloNoTempo(Plano p, float t) {
        float tempo = p.noAr();
        if (t <= tempo) {
            return p.giroInicial() * (1.0f - (float) Math.exp(-AMORTECIMENTO * Math.max(0.0f, t))) / AMORTECIMENTO;
        }
        float noAr = p.giroInicial() * (1.0f - (float) Math.exp(-AMORTECIMENTO * tempo)) / AMORTECIMENTO;
        float tau = Math.min(PARADA_DO_GIRO, t - tempo);
        return noAr + p.giroNoPouso() * (tau - tau * tau / (2.0f * PARADA_DO_GIRO));
    }

    static float giroNoTempo(Plano p, float t) {
        if (t <= p.noAr()) {
            return p.giroInicial() * (float) Math.exp(-AMORTECIMENTO * Math.max(0.0f, t));
        }
        float tau = t - p.noAr();
        return tau >= PARADA_DO_GIRO ? 0.0f : p.giroNoPouso() * (1.0f - tau / PARADA_DO_GIRO);
    }

    static org.joml.Matrix4f movimento(Plano p, float t, float[] origem) {
        return movimento(p, null, t, origem);
    }

    static org.joml.Quaternionf giroNoInstante(Plano p, org.joml.Quaternionf inicial, float t) {
        float[] e = p.eixo();
        float beta = t >= p.total() ? 0.0f : anguloNoTempo(p, t) - p.giroTotal();
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotationAxis(beta, e[0], e[1], e[2]);
        if (inicial != null && t < p.total()) {
            float s = suave(t / Math.max(1.0e-3f, p.noAr()));
            org.joml.Quaternionf partida = new org.joml.Quaternionf().rotationAxis(p.giroTotal(), e[0], e[1], e[2]).mul(inicial);
            q.mul(partida.slerp(new org.joml.Quaternionf(), s));
        }
        return q;
    }

    static org.joml.Matrix4f movimento(Plano p, org.joml.Quaternionf inicial, float t, float[] origem) {
        float[] c = centroNoTempo(p, Math.min(t, p.total()));
        return new org.joml.Matrix4f().translation(origem[0] + c[0], origem[1] + c[1], origem[2] + c[2]).rotate(giroNoInstante(p, inicial, t))
                .translate(-(origem[0] + p.centro()[0]), -(origem[1] + p.centro()[1]), -(origem[2] + p.centro()[2]));
    }

    static org.joml.Matrix4f paraORepouso(float[] agora, float[] fim, float angulo, float anguloFinal) {
        return new org.joml.Matrix4f().translation(fim[0], fim[1], fim[2]).rotateY(SINAL_DO_ANGULO * (anguloFinal - angulo))
                .translate(-agora[0], -agora[1], -agora[2]);
    }

    static float[] noMundo(float x, float y, float z, float camX, float camY, float camZ) {
        return new float[] {-(x - camX), (z - camZ) * ANDAR, -(y - camY)};
    }

    static Matrix4f[] ossos(TwistableBoneTransform[] pose, SkinningData pele) {
        int n = Math.min(pose.length, pele.numBones());
        Matrix4f[] m = new Matrix4f[n];
        for (int i = 0; i < n; i++) {
            m[i] = new Matrix4f();
            int pai = i == 0 ? -1 : pele.getParentBoneIdx(i);
            if (pai < 0 || pai >= i) {
                pose[i].getMatrix(m[i]);
            } else {
                BoneTransform.mul(pose[i], m[pai], m[i]);
            }
        }
        return m;
    }

    static float[] posicao(Matrix4f[] m, SkinningData pele, String nome) {
        Integer i = pele.boneIndices.get(nome);
        if (i == null || i >= m.length) {
            return null;
        }
        Vector3f p = HelperFunctions.getPosition(m[i], new Vector3f());
        return new float[] {p.x, p.y, p.z};
    }

    static float[] daCabeca(Matrix4f[] m, SkinningData pele, float[] noBind) {
        Integer i = pele.boneIndices.get(GoreCabeca.OSSO);
        if (i == null || i >= m.length || pele.boneOffset == null || pele.boneOffset.size() <= i) {
            return null;
        }
        Matrix4f pele2 = Matrix4f.mul(pele.boneOffset.get(i), m[i], new Matrix4f());
        Vector4f p = HelperFunctions.transform(pele2, new Vector4f(noBind[0], noBind[1], noBind[2], 1.0f), new Vector4f());
        return new float[] {p.x, p.y, p.z};
    }

    static float[] media(float[][] sitios, java.util.function.IntPredicate fica) {
        float[] c = new float[3];
        int n = 0;
        for (int i = 0; i < sitios.length; i++) {
            if (fica.test(i)) {
                for (int k = 0; k < 3; k++) {
                    c[k] += sitios[i][k];
                }
                n++;
            }
        }
        if (n == 0) {
            return null;
        }
        for (int k = 0; k < 3; k++) {
            c[k] /= n;
        }
        return c;
    }

    static int[] tipoECentro(IsoDeadBody corpo, SkinningData pele, float[] saida) {
        TwistableBoneTransform[] pose = corpo.getDiedBoneTransforms();
        if (pose == null || pele == null || pele.boneIndices == null) {
            return null;
        }
        Matrix4f[] m = ossos(pose, pele);
        boolean feminino = corpo.isFemale();
        GorePreFratura.Pedaco pedaco = GorePreFratura.doCorpo(corpo);
        if (pedaco != null) {
            float[] c = GorePreFratura.centro(pedaco);
            float[] r = c == null ? null : daCabeca(m, pele, c);
            if (r == null) {
                return null;
            }
            System.arraycopy(r, 0, saida, 0, 3);
            return new int[] {CABECA};
        }
        List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDoVisual(corpo.getHumanVisual());
        for (GoreCorteLivre.Pedido p : pedidos) {
            if (!p.parte()) {
                continue;
            }
            float[][] sitios = GorePreFratura.sitios(feminino, GoreCabeca.NA_MARCA);
            if (p.plano() != null || GoreCorte.naCabeca(p.osso())) {
                float[] plano = p.plano() == null ? null : planoNoBind(pele, p.plano(), feminino);
                float[] c = sitios == null ? null : media(sitios, i -> plano == null
                        || sitios[i][0] * plano[0] + sitios[i][1] * plano[1] + sitios[i][2] * plano[2] - plano[3] > 0.0f);
                float[] r = c == null ? null : daCabeca(m, pele, c);
                if (r == null) {
                    return null;
                }
                System.arraycopy(r, 0, saida, 0, 3);
                return new int[] {CABECA};
            }
            String filho = GoreCorteLivre.FILHO.get(p.osso());
            boolean perna = p.osso().endsWith("_Thigh") || p.osso().endsWith("_Calf");
            String lado = p.osso().contains("_L_") ? "_L_" : "_R_";
            float[] a = posicao(m, pele, p.osso());
            float[] b = filho == null ? null : posicao(m, pele, filho);
            float[] fim = posicao(m, pele, "Bip01" + lado + (perna ? "Foot" : "Hand"));
            if (a == null || b == null || fim == null) {
                return null;
            }
            float k = perna ? CENTRO_DA_PERNA : CENTRO_DO_BRACO;
            for (int j = 0; j < 3; j++) {
                float corte = a[j] + (b[j] - a[j]) * p.fracao();
                saida[j] = corte + (fim[j] - corte) * k;
            }
            return new int[] {perna ? PERNA : BRACO};
        }
        GoreCorte.Lido lido = GoreCorte.ler(corpo, corpo.getHumanVisual());
        String raiz = lido == null || lido.parte() == null ? null : GoreCorte.RAMO.get(lido.parte());
        if (raiz == null) {
            return null;
        }
        if (GoreCabeca.OSSO.equals(raiz)) {
            float[][] sitios = GorePreFratura.sitios(feminino, GoreCabeca.NA_MARCA);
            float[] c = sitios == null ? null : media(sitios, i -> true);
            float[] r = c == null ? null : daCabeca(m, pele, c);
            if (r == null) {
                return null;
            }
            System.arraycopy(r, 0, saida, 0, 3);
            return new int[] {CABECA};
        }
        List<float[]> pontos = new java.util.ArrayList<>();
        GorePedaco.cadeia(pontos, m, pele, raiz, 0.0f);
        if (pontos.isEmpty()) {
            return null;
        }
        float[] c = media(pontos.toArray(new float[0][]), i -> true);
        System.arraycopy(c, 0, saida, 0, 3);
        boolean perna = raiz.endsWith("_Thigh") || raiz.endsWith("_Calf") || raiz.endsWith("_Foot");
        return new int[] {perna ? PERNA : BRACO};
    }

    static float[] planoNoBind(SkinningData pele, String plano, boolean feminino) {
        Integer i = pele.boneIndices.get(GoreCabeca.OSSO);
        float[] local = GoreCabeca.local(plano, feminino);
        if (i == null || local == null || pele.boneOffset == null || pele.boneOffset.size() <= i) {
            return null;
        }
        float[] p = GoreCabeca.noBind(Matrix4f.invert(pele.boneOffset.get(i), new Matrix4f()), local);
        return p == null ? null : new float[] {p[0], p[1], p[2], p[3]};
    }

    static boolean mover(IsoDeadBody corpo, SkinningData pele, org.joml.Matrix4f modelo, float camX, float camY, float camZ, long agora,
                         org.joml.Matrix4f saida) {
        Voo v = VOOS.get(corpo);
        if (v == null) {
            return false;
        }
        float t = Math.max(0.0f, (agora - v.inicio) / 1000.0f);
        if (v.plano != null && t >= v.plano.total() && t >= v.fimDoIso) {
            VOOS.remove(corpo);
            return false;
        }
        float[] agoraNoMundo = noMundo(corpo.getX(), corpo.getY(), corpo.getZ(), camX, camY, camZ);
        float[] fim = noMundo(v.fx, v.fy, v.fz, camX, camY, camZ);
        org.joml.Matrix4f repouso = paraORepouso(agoraNoMundo, fim, corpo.getAngle(), v.anguloFinal);
        if (v.balistica != null) {
            return moverBalistico(v, corpo, pele, modelo, camX, camY, camZ, t, fim, repouso, saida);
        }
        if (v.plano == null) {
            float[] centro = new float[3];
            int[] tipo = tipoECentro(corpo, pele, centro);
            if (tipo == null) {
                semCentro++;
                VOOS.remove(corpo);
                return false;
            }
            float dx = 0.0f;
            float dz = 0.0f;
            if (GorePreFratura.doCorpo(corpo) != null) {
                dx = centro[0];
                dz = centro[2];
                centro[0] = 0.0f;
                centro[2] = 0.0f;
            }
            org.joml.Vector3f c = modelo.transformPosition(new org.joml.Vector3f(centro[0], centro[1], centro[2]));
            repouso.transformPosition(c);
            float[] noFim = {c.x - fim[0], c.y - fim[1], c.z - fim[2]};
            float[] deOnde;
            org.joml.Matrix4f partida = alinhar(v.ancora, ancoraDoPedaco(corpo), corpo, pele, modelo, camX, camY, camZ, dx, dz);
            if (partida != null) {
                org.joml.Matrix4f relativa = partida.mul(new org.joml.Matrix4f(repouso).invert());
                org.joml.Vector3f c0 = relativa.transformPosition(new org.joml.Vector3f(c));
                deOnde = new float[] {c0.x - fim[0], c0.y - fim[1], c0.z - fim[2]};
                v.giroInicial = relativa.getNormalizedRotation(new org.joml.Quaternionf());
                alinhados++;
            } else {
                float[] saidaNoMundo = noMundo(v.sx, v.sy, v.sz, camX, camY, camZ);
                deOnde = new float[] {saidaNoMundo[0] - fim[0], saidaNoMundo[1] - fim[1], saidaNoMundo[2] - fim[2]};
                semAncora++;
            }
            v.tipo = tipo[0];
            v.plano = planejar(deOnde, noFim, v.altura, v.deCelula, v.tipo, v.semente);
        }
        saida.set(movimento(v.plano, v.giroInicial, t, fim)).mul(repouso);
        desenhados++;
        return true;
    }
}
