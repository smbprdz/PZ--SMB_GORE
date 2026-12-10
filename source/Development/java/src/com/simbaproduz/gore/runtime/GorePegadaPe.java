package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.math.PZMath;
import zombie.core.skinnedmodel.advancedanimation.AdvancedAnimator;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.iso.Vector2;

final class GorePegadaPe {
    static final char NASCEU_NO_POUSO = 'P';
    static final char NASCEU_NA_SAIDA = 'S';
    static final char NASCEU_NO_APOIO_CURTO = 'C';
    static final int NADA = 0;
    static final int GUARDAR = 1;
    static final int PLANTAR = 2;
    static final int PLANTAR_CURTO = 3;
    static final int ACOMPANHADOS_MAXIMOS = 32;
    static final long SOLTA_SEM_PASSO_MS = 2500L;
    static final float CM_POR_CASA = 100.0f;
    static final float CM_POR_ANDAR = 244.949f;
    static final float ESCALA_DO_DESENHO = 1.5f;
    static final float ALTURA_DO_POUSO_CM = 3.0f;
    static final float VELOCIDADE_DO_POUSO = 0.30f;
    static final float VELOCIDADE_MINIMA = 0.05f;
    static final float VELOCIDADE_MAXIMA = 2.0f;
    static final float ALTURA_DA_SOLTURA_CM = 6.0f;
    static final float VELOCIDADE_DA_SOLTURA = 0.60f;
    static final int TRILHA = 1500;
    static final float JANELA_DA_VELOCIDADE_S = 0.030f;
    static final int AMOSTRAS_DA_JANELA = 16;
    static final float PASSADA_MINIMA_CM = 10.0f;
    static final long NO_AR_MINIMO_MS = 80L;
    static final float MINIMO_SOBE_CM_POR_S = 2.0f;
    static final float QUADRO_LONGO_S = 0.25f;
    static final int ULTIMAS = 32;
    static final int EVENTO_PERTO_QUADROS = 10;
    private static final Map<IsoGameCharacter, Trilho> TRILHOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final List<Medida> ULTIMAS_DO_JOGADOR = new ArrayList<>();
    private static final List<Medida> ULTIMAS_DO_ZUMBI = new ArrayList<>();
    private static volatile long amostras;
    private static volatile long pousos;
    private static volatile long semPassada;
    private static volatile long noAr;
    private static volatile long quadrosLongos;
    private static volatile long semOssos;
    private static volatile long cheios;
    private static volatile long eventos;
    private static volatile long nsSoma;
    private static volatile long nsMaximo;
    private static volatile long semAnimacao;
    private static volatile long apoiosCurtos;
    private static volatile long plantadasAoSoltar;
    private static volatile long curtosDescendo;
    private static volatile float velocidadeDoPouso = VELOCIDADE_DO_POUSO;
    private static final ThreadLocal<Vector2> RAIZ = ThreadLocal.withInitial(Vector2::new);
    private static final long[] TRILHA_QUADRO = new long[TRILHA];
    private static final float[] TRILHA_VALORES = new float[TRILHA * 12];
    private static int trilhaProxima;
    private static int trilhaN;
    private static volatile boolean chaoDaAnimacao = true;

    private GorePegadaPe() {
    }

    static final class Pe {
        boolean apoiado = true;
        float minimo = Float.NaN;
        float x;
        float y;
        boolean temPosicao;
        float soltouX;
        float soltouY;
        long soltouNs;
        float acima;
        float velocidade;
        float mundoX;
        float mundoY;
        boolean temMundo;
        boolean mediu;
        boolean vale;
        boolean curto;
        float curtoX;
        float curtoY;
        long curtoNs;
        float vGuarda;
        float curtoMenor;
        final float[] janelaX = new float[AMOSTRAS_DA_JANELA];
        final float[] janelaY = new float[AMOSTRAS_DA_JANELA];
        final long[] janelaNs = new long[AMOSTRAS_DA_JANELA];
        int janelaN;
        int janelaProxima;
        final float[] guarda = new float[6];
        float guardaChao;
        float guardaAcima;
        float guardaVelocidade;
        long quadroGuarda;
        boolean temGuarda;
    }

    static final class Trilho {
        final Pe[] pes = {new Pe(), new Pe()};
        final float[] ossos = new float[12];
        final float[] relativo = new float[4];
        final float[] chao = new float[4];
        final float[] raiz = new float[2];
        boolean temRelativo;
        long ultimoNs;
        long ultimoPassoMs;
        long ultimoEventoQuadro = Long.MIN_VALUE;
        Medida ultimaMedida;
    }

    static final class Medida {
        final char modo;
        final long quadroDoPouso;
        final long quadroDoPlantio;
        final int lado;
        final float distanciaCm;
        final float acimaCm;
        final float velocidade;
        Long eventoMenosPouso;

        Medida(char modo, long quadroDoPouso, long quadroDoPlantio, int lado, float distanciaCm, float acimaCm, float velocidade) {
            this.modo = modo;
            this.quadroDoPouso = quadroDoPouso;
            this.quadroDoPlantio = quadroDoPlantio;
            this.lado = lado;
            this.distanciaCm = distanciaCm;
            this.acimaCm = acimaCm;
            this.velocidade = velocidade;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%c:%d:%d:%s:%.1f:%.1f:%.2f:%s", modo, quadroDoPouso, quadroDoPlantio, lado == GorePegadaTipos.ESQUERDO ? "E" : "D",
                    distanciaCm, acimaCm, velocidade, eventoMenosPouso == null ? "-" : (eventoMenosPouso > 0 ? "+" : "") + eventoMenosPouso);
        }
    }

    static boolean pousou(Pe pe, float alturaCm, float x, float y, float dt, long agoraNs) {
        if (Float.isNaN(pe.minimo) || alturaCm < pe.minimo) {
            pe.minimo = alturaCm;
        } else {
            pe.minimo = Math.min(alturaCm, pe.minimo + MINIMO_SOBE_CM_POR_S * Math.max(0.0f, dt));
        }
        boolean medeVelocidade = pe.temPosicao && dt > 0.0f && dt <= QUADRO_LONGO_S;
        if (!medeVelocidade) {
            pe.janelaN = 0;
        }
        float velocidade = medeVelocidade ? velocidadeNaJanela(pe, x, y, agoraNs) : 0.0f;
        lembrar(pe, x, y, agoraNs);
        pe.x = x;
        pe.y = y;
        pe.temPosicao = true;
        pe.acima = alturaCm - pe.minimo;
        pe.velocidade = velocidade;
        pe.mediu = medeVelocidade;
        if (!medeVelocidade) {
            return false;
        }
        if (pe.apoiado) {
            if (pe.acima > ALTURA_DA_SOLTURA_CM || velocidade > VELOCIDADE_DA_SOLTURA) {
                pe.apoiado = false;
                pe.soltouX = x;
                pe.soltouY = y;
                pe.soltouNs = agoraNs;
            }
            return false;
        }
        if (pe.acima > ALTURA_DO_POUSO_CM || velocidade >= velocidadeDoPouso) {
            return false;
        }
        pe.apoiado = true;
        boolean tempo = agoraNs - pe.soltouNs >= NO_AR_MINIMO_MS * 1_000_000L;
        boolean passada = Math.hypot(x - pe.soltouX, y - pe.soltouY) * CM_POR_CASA >= PASSADA_MINIMA_CM;
        if (!tempo || !passada) {
            semPassada++;
            return false;
        }
        return true;
    }

    static float velocidadeNaJanela(Pe pe, float x, float y, long agoraNs) {
        if (pe.janelaN == 0) {
            return 0.0f;
        }
        long limite = agoraNs - (long) (JANELA_DA_VELOCIDADE_S * 1.0e9f);
        int achado = -1;
        for (int k = 0; k < pe.janelaN; k++) {
            achado = Math.floorMod(pe.janelaProxima - 1 - k, AMOSTRAS_DA_JANELA);
            if (pe.janelaNs[achado] <= limite) {
                break;
            }
        }
        float tempo = (agoraNs - pe.janelaNs[achado]) / 1.0e9f;
        if (!(tempo > 0.0f)) {
            return 0.0f;
        }
        return (float) Math.hypot(x - pe.janelaX[achado], y - pe.janelaY[achado]) * CM_POR_CASA / 100.0f / tempo;
    }

    static void lembrar(Pe pe, float x, float y, long agoraNs) {
        int i = pe.janelaProxima;
        pe.janelaX[i] = x;
        pe.janelaY[i] = y;
        pe.janelaNs[i] = agoraNs;
        pe.janelaProxima = (i + 1) % AMOSTRAS_DA_JANELA;
        pe.janelaN = Math.min(AMOSTRAS_DA_JANELA, pe.janelaN + 1);
    }

    static float alturaDoPeCm(float[] m, int lado, float chao) {
        int b = lado * 6;
        return (Math.min(m[b + 2], m[b + 5]) - chao) * CM_POR_ANDAR;
    }

    static float centroX(float[] m, int lado) {
        int b = lado * 6;
        return m[b] + (m[b + 3] - m[b]) * GorePegada.CENTRO_DO_PE;
    }

    static float centroY(float[] m, int lado) {
        int b = lado * 6;
        return m[b + 1] + (m[b + 4] - m[b + 1]) * GorePegada.CENTRO_DO_PE;
    }

    static Trilho acompanhar(IsoGameCharacter p, long agoraMs) {
        synchronized (TRILHOS) {
            Trilho t = TRILHOS.get(p);
            if (t == null) {
                if (TRILHOS.size() >= ACOMPANHADOS_MAXIMOS) {
                    cheios++;
                    return null;
                }
                t = new Trilho();
                TRILHOS.put(p, t);
            }
            t.ultimoPassoMs = agoraMs;
            return t;
        }
    }

    static void evento(IsoGameCharacter p, long quadro, long agoraMs) {
        eventos++;
        synchronized (TRILHOS) {
            Trilho t = acompanhar(p, agoraMs);
            if (t == null) {
                return;
            }
            t.ultimoEventoQuadro = quadro;
            Medida m = t.ultimaMedida;
            if (m != null && m.eventoMenosPouso == null && quadro - m.quadroDoPouso >= 0L && quadro - m.quadroDoPouso <= EVENTO_PERTO_QUADROS) {
                m.eventoMenosPouso = quadro - m.quadroDoPouso;
            }
        }
    }

    static boolean temTrabalho() {
        return !TRILHOS.isEmpty();
    }

    static String velocidadeDoPouso(String valor) {
        if ("padrao".equals(valor)) {
            velocidadeDoPouso = VELOCIDADE_DO_POUSO;
            return "pegada_pouso_velocidade=" + velocidadeDoPouso;
        }
        try {
            float v = Float.parseFloat(valor.replace(',', '.'));
            if (Float.isNaN(v) || Float.isInfinite(v)) {
                return "pegada_pouso_velocidade=invalido";
            }
            velocidadeDoPouso = Math.max(VELOCIDADE_MINIMA, Math.min(VELOCIDADE_MAXIMA, v));
        } catch (NumberFormatException erro) {
            return "pegada_pouso_velocidade=invalido";
        }
        return "pegada_pouso_velocidade=" + velocidadeDoPouso;
    }

    static float velocidadeDoPouso() {
        return velocidadeDoPouso;
    }

    static void quadro(long quadro) {
        if (!temTrabalho()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        long inicioNs = System.nanoTime();
        long antes = amostras;
        try {
            detectar(quadro);
        } finally {
            long gasto = System.nanoTime() - inicioNs;
            long feitas = amostras - antes;
            if (feitas > 0L) {
                nsSoma += gasto;
                nsMaximo = Math.max(nsMaximo, gasto / feitas);
            }
            GoreTempo.terminar("pegada_pouso", relogioDoGore);
        }
    }

    static void detectar(long quadro) {
        long agoraMs = System.currentTimeMillis();
        long agoraNs = System.nanoTime();
        List<IsoGameCharacter> vistos;
        synchronized (TRILHOS) {
            vistos = new ArrayList<>(TRILHOS.keySet());
        }
        for (IsoGameCharacter p : vistos) {
            Trilho t = TRILHOS.get(p);
            if (t == null) {
                continue;
            }
            if (p.isDead() || agoraMs - t.ultimoPassoMs > SOLTA_SEM_PASSO_MS || agoraMs < t.ultimoPassoMs) {
                TRILHOS.remove(p);
                if (!p.isDead()) {
                    soltarPendentes(p, t, agoraNs);
                }
                continue;
            }
            if (!p.isAnimationUpdatingThisFrame()) {
                semAnimacao++;
                continue;
            }
            if (!GorePegada.ossos(p, t.ossos)) {
                semOssos++;
                t.ultimoNs = 0L;
                t.temRelativo = false;
                continue;
            }
            float dt = t.ultimoNs == 0L ? 0.0f : (agoraNs - t.ultimoNs) / 1.0e9f;
            if (dt > QUADRO_LONGO_S) {
                quadrosLongos++;
            }
            t.ultimoNs = agoraNs;
            amostras++;
            float chao = PZMath.fastfloor(p.getZ());
            noChaoDaAnimacao(t, p.getX(), p.getY(), raizDoQuadro(p, t.raiz), dt > 0.0f);
            boolean jogador = p instanceof IsoPlayer;
            float mundoE = jogador ? velocidadeNoMundo(t, 0, dt) : 0.0f;
            float mundoD = jogador ? velocidadeNoMundo(t, 1, dt) : 0.0f;
            int pousados = 0;
            for (int lado = 0; lado < 2; lado++) {
                float altura = alturaDoPeCm(t.ossos, lado, chao);
                boolean animacao = chaoDaAnimacao;
                Pe esse = t.pes[lado];
                boolean antes = esse.apoiado;
                boolean contou = pousou(esse, altura, animacao ? t.chao[lado * 2] : centroX(t.ossos, lado), animacao ? t.chao[lado * 2 + 1] : centroY(t.ossos, lado),
                        dt, agoraNs);
                int vez = saida(esse, antes, contou, agoraNs);
                if (vez == GUARDAR) {
                    guardar(esse, t.ossos, lado, chao, quadro);
                    continue;
                }
                if (vez == NADA) {
                    continue;
                }
                pousados |= 1 << lado;
                pousos++;
                if (vez == PLANTAR_CURTO) {
                    apoiosCurtos++;
                } else {
                    plantadasAoSoltar++;
                }
                float[] pe = daGuarda(esse, lado);
                if (pe == null) {
                    noAr++;
                    continue;
                }
                GorePegada.pisar(p, pe, esse.quadroGuarda, agoraNs, vez == PLANTAR_CURTO ? NASCEU_NO_APOIO_CURTO : NASCEU_NA_SAIDA);
                if (GorePegada.aindaSuja(p)) {
                    t.ultimoPassoMs = agoraMs;
                }
            }
            if (jogador) {
                anotar(quadro, ((IsoPlayer) p).isLocalPlayer(), dt, t, mundoE, mundoD, pousados, chao);
            }
        }
    }

    static int saida(Pe pe, boolean antes, boolean contou, long agoraNs) {
        if (pe.apoiado) {
            if (!antes) {
                pe.vale = contou;
                pe.curto = false;
            }
            return pe.vale && pe.acima <= ALTURA_DO_POUSO_CM ? GUARDAR : NADA;
        }
        if (antes) {
            boolean plantar = pe.vale && pe.temGuarda;
            pe.vale = false;
            pe.curto = false;
            return plantar ? PLANTAR : NADA;
        }
        if (!pe.mediu) {
            return NADA;
        }
        if (pe.acima <= ALTURA_DO_POUSO_CM && pe.velocidade < VELOCIDADE_DA_SOLTURA) {
            boolean passada = agoraNs - pe.soltouNs >= NO_AR_MINIMO_MS * 1_000_000L
                    && Math.hypot(pe.x - pe.soltouX, pe.y - pe.soltouY) * CM_POR_CASA >= PASSADA_MINIMA_CM;
            if (passada && (!pe.curto || pe.velocidade < pe.vGuarda)) {
                pe.curtoMenor = pe.curto ? Math.min(pe.curtoMenor, pe.acima) : pe.acima;
                pe.curto = true;
                pe.vGuarda = pe.velocidade;
                pe.curtoX = pe.x;
                pe.curtoY = pe.y;
                pe.curtoNs = agoraNs;
                return GUARDAR;
            }
            if (pe.curto) {
                pe.curtoMenor = Math.min(pe.curtoMenor, pe.acima);
            }
            return NADA;
        }
        if (pe.curto) {
            pe.curto = false;
            if (pe.acima < pe.curtoMenor) {
                curtosDescendo++;
                pe.temGuarda = false;
                return NADA;
            }
            pe.soltouX = pe.curtoX;
            pe.soltouY = pe.curtoY;
            pe.soltouNs = pe.curtoNs;
            return pe.temGuarda ? PLANTAR_CURTO : NADA;
        }
        return NADA;
    }

    static void guardar(Pe pe, float[] ossos, int lado, float chao, long quadro) {
        System.arraycopy(ossos, lado * 6, pe.guarda, 0, 6);
        pe.guardaChao = chao;
        pe.guardaAcima = pe.acima;
        pe.guardaVelocidade = pe.velocidade;
        pe.quadroGuarda = quadro;
        pe.temGuarda = true;
    }

    static float[] daGuarda(Pe pe, int lado) {
        if (!pe.temGuarda) {
            return null;
        }
        pe.temGuarda = false;
        float[] m = pe.guarda;
        if (Math.min(m[2], m[5]) - pe.guardaChao > GorePegada.PE_NO_AR) {
            return null;
        }
        float[] base = GorePegada.doPe(m[0], m[1], m[3], m[4], pe.guardaChao, lado);
        if (base == null) {
            return null;
        }
        float[] pe8 = java.util.Arrays.copyOf(base, 8);
        pe8[6] = pe.guardaAcima;
        pe8[7] = pe.guardaVelocidade;
        return pe8;
    }

    static void soltarPendentes(IsoGameCharacter p, Trilho t, long agoraNs) {
        for (int lado = 0; lado < 2; lado++) {
            Pe esse = t.pes[lado];
            if (!esse.vale || !esse.temGuarda) {
                continue;
            }
            esse.vale = false;
            float[] pe = daGuarda(esse, lado);
            if (pe != null) {
                plantadasAoSoltar++;
                GorePegada.pisar(p, pe, esse.quadroGuarda, agoraNs, NASCEU_NA_SAIDA);
            }
        }
    }

    static float[] raizDoQuadro(IsoGameCharacter p, float[] saida) {
        saida[0] = 0.0f;
        saida[1] = 0.0f;
        AnimationPlayer ap = p.getAnimationPlayer();
        float movimento = AdvancedAnimator.motionScale;
        if (ap == null || !(movimento > 0.0f)) {
            return saida;
        }
        Vector2 v = ap.getDeferredMovement(RAIZ.get(), false);
        saida[0] = v.x * ESCALA_DO_DESENHO / movimento;
        saida[1] = v.y * ESCALA_DO_DESENHO / movimento;
        return saida;
    }

    static void noChaoDaAnimacao(Trilho t, float corpoX, float corpoY, float[] raiz, boolean seguido) {
        for (int lado = 0; lado < 2; lado++) {
            float rx = centroX(t.ossos, lado) - corpoX;
            float ry = centroY(t.ossos, lado) - corpoY;
            if (t.temRelativo && seguido) {
                t.chao[lado * 2] += rx - t.relativo[lado * 2] + raiz[0];
                t.chao[lado * 2 + 1] += ry - t.relativo[lado * 2 + 1] + raiz[1];
            } else {
                t.chao[lado * 2] = rx;
                t.chao[lado * 2 + 1] = ry;
            }
            t.relativo[lado * 2] = rx;
            t.relativo[lado * 2 + 1] = ry;
        }
        t.temRelativo = true;
    }

    static float velocidadeNoMundo(Trilho t, int lado, float dt) {
        Pe pe = t.pes[lado];
        float x = centroX(t.ossos, lado);
        float y = centroY(t.ossos, lado);
        float v = pe.temMundo && dt > 0.0f && dt <= QUADRO_LONGO_S ? (float) Math.hypot(x - pe.mundoX, y - pe.mundoY) * CM_POR_CASA / 100.0f / dt : -1.0f;
        pe.mundoX = x;
        pe.mundoY = y;
        pe.temMundo = true;
        return v;
    }

    static void anotar(long quadro, boolean local, float dt, Trilho t, float mundoE, float mundoD, int pousados, float chao) {
        synchronized (TRILHA_QUADRO) {
            int i = trilhaProxima;
            TRILHA_QUADRO[i] = quadro;
            int b = i * 12;
            TRILHA_VALORES[b] = local ? 1.0f : 0.0f;
            TRILHA_VALORES[b + 1] = dt * 1000.0f;
            TRILHA_VALORES[b + 2] = t.pes[0].acima;
            TRILHA_VALORES[b + 3] = t.pes[0].velocidade;
            TRILHA_VALORES[b + 4] = mundoE;
            TRILHA_VALORES[b + 5] = (t.pes[0].apoiado ? 1 : 0) + ((pousados & 1) != 0 ? 2 : 0);
            TRILHA_VALORES[b + 6] = t.pes[1].acima;
            TRILHA_VALORES[b + 7] = t.pes[1].velocidade;
            TRILHA_VALORES[b + 8] = mundoD;
            TRILHA_VALORES[b + 9] = (t.pes[1].apoiado ? 1 : 0) + ((pousados & 2) != 0 ? 2 : 0);
            TRILHA_VALORES[b + 10] = alturaDoPeCm(t.ossos, 0, chao);
            TRILHA_VALORES[b + 11] = alturaDoPeCm(t.ossos, 1, chao);
            trilhaProxima = (i + 1) % TRILHA;
            trilhaN = Math.min(TRILHA, trilhaN + 1);
        }
    }

    static String trilha() {
        StringBuilder s = new StringBuilder("pegada_pe_trilha=n:");
        synchronized (TRILHA_QUADRO) {
            s.append(trilhaN).append("|quadro:local:dt_ms:E_acima_cm:E_v_chao:E_v_mundo:E_estado:D_acima_cm:D_v_chao:D_v_mundo:D_estado:E_altura_do_osso_cm:D_altura_do_osso_cm|chao=")
                    .append(chaoDaAnimacao ? "animacao" : "mundo").append('|');
            int inicio = (trilhaProxima - trilhaN + TRILHA) % TRILHA;
            for (int k = 0; k < trilhaN; k++) {
                int i = (inicio + k) % TRILHA;
                int b = i * 12;
                s.append(k == 0 ? "" : ",").append(TRILHA_QUADRO[i]).append(':').append((int) TRILHA_VALORES[b]).append(':')
                        .append(Math.round(TRILHA_VALORES[b + 1])).append(':');
                for (int lado = 0; lado < 2; lado++) {
                    int c = b + 2 + lado * 4;
                    s.append(String.format(Locale.ROOT, "%.1f:%.2f:%.2f:%d", TRILHA_VALORES[c], TRILHA_VALORES[c + 1], TRILHA_VALORES[c + 2], (int) TRILHA_VALORES[c + 3]));
                    s.append(lado == 0 ? ":" : "");
                }
                s.append(String.format(Locale.ROOT, ":%.1f:%.1f", TRILHA_VALORES[b + 10], TRILHA_VALORES[b + 11]));
            }
        }
        return s.toString();
    }

    static String zerarTrilha() {
        synchronized (TRILHA_QUADRO) {
            trilhaN = 0;
            trilhaProxima = 0;
        }
        return "pegada_pe_trilha_zerada";
    }

    static String chao(String valor) {
        if ("animacao".equals(valor) || "padrao".equals(valor)) {
            chaoDaAnimacao = true;
        } else if ("mundo".equals(valor)) {
            chaoDaAnimacao = false;
        } else {
            return "pegada_pouso_chao=invalido";
        }
        return "pegada_pouso_chao=" + (chaoDaAnimacao ? "animacao" : "mundo");
    }

    static float[] peNoChao(Trilho t, int lado, float chao) {
        float[] m = t.ossos;
        int b = lado * 6;
        if (Math.min(m[b + 2], m[b + 5]) - chao > GorePegada.PE_NO_AR) {
            return null;
        }
        float[] base = GorePegada.doPe(m[b], m[b + 1], m[b + 3], m[b + 4], chao, lado);
        if (base == null) {
            return null;
        }
        float[] pe = java.util.Arrays.copyOf(base, 8);
        pe[6] = t.pes[lado].acima;
        pe[7] = t.pes[lado].velocidade;
        return pe;
    }

    static void registrar(IsoGameCharacter p, boolean zumbi, long quadroDoPouso, long quadroDoPlantio, int lado, float[] pe, float[] lugar, char modo) {
        float desloca = GorePegada.compensacao(lugar[2]);
        float distancia = (float) Math.hypot(lugar[0] - desloca - pe[0], lugar[1] - desloca - pe[1]) * CM_POR_CASA;
        Medida m = new Medida(modo, quadroDoPouso, quadroDoPlantio, lado, distancia, pe.length > 6 ? pe[6] : -1.0f, pe.length > 7 ? pe[7] : -1.0f);
        Trilho t = p == null ? null : TRILHOS.get(p);
        if (t != null) {
            long antes = quadroDoPouso - t.ultimoEventoQuadro;
            if (t.ultimoEventoQuadro != Long.MIN_VALUE && antes >= 0L && antes <= EVENTO_PERTO_QUADROS) {
                m.eventoMenosPouso = -antes;
            }
            t.ultimaMedida = m;
        }
        List<Medida> lista = zumbi ? ULTIMAS_DO_ZUMBI : ULTIMAS_DO_JOGADOR;
        synchronized (lista) {
            if (lista.size() >= ULTIMAS) {
                lista.remove(0);
            }
            lista.add(m);
        }
    }

    static String ultimas(boolean zumbi) {
        List<Medida> lista = zumbi ? ULTIMAS_DO_ZUMBI : ULTIMAS_DO_JOGADOR;
        StringBuilder s = new StringBuilder(zumbi ? "pegada_de_zumbi_ultimas" : "pegada_ultimas").append("=n:");
        synchronized (lista) {
            s.append(lista.size()).append("|modo:quadro_pouso:quadro_plantio:pe:marca_ao_osso_cm:acima_do_chao_cm:velocidade_m_s:evento_menos_pouso_quadros|");
            for (int i = 0; i < lista.size(); i++) {
                s.append(i == 0 ? "" : ",").append(lista.get(i));
            }
        }
        return s.toString();
    }

    static String zerarUltimas(boolean zumbi) {
        List<Medida> lista = zumbi ? ULTIMAS_DO_ZUMBI : ULTIMAS_DO_JOGADOR;
        synchronized (lista) {
            lista.clear();
        }
        return zumbi ? "pegada_de_zumbi_ultimas_zeradas" : "pegada_ultimas_zeradas";
    }

    static String contagem() {
        return "pegada_pe_eventos=" + eventos + " pegada_pe_amostras=" + amostras + " pegada_pe_pousos=" + pousos + " pegada_pe_sem_passada=" + semPassada
                + " pegada_pe_no_ar=" + noAr + " pegada_pe_quadros_longos=" + quadrosLongos + " pegada_pe_sem_ossos=" + semOssos
                + " pegada_pe_sem_animacao=" + semAnimacao + " pegada_pe_plantadas_ao_soltar=" + plantadasAoSoltar + " pegada_pe_apoios_curtos=" + apoiosCurtos + " pegada_pe_curtos_descendo=" + curtosDescendo + " pegada_pe_acompanhados=" + TRILHOS.size() + " pegada_pe_cheios=" + cheios + " pegada_pe_ns_por_personagem="
                + (amostras > 0L ? nsSoma / amostras : 0L) + " pegada_pe_ns_por_personagem_maximo=" + nsMaximo + " pegada_pouso_velocidade=" + velocidadeDoPouso + " pegada_pouso_chao=" + (chaoDaAnimacao ? "animacao" : "mundo");
    }

    static void esquecerTudo() {
        TRILHOS.clear();
    }
}
