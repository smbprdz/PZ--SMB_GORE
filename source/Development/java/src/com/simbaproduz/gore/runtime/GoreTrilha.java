package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;

public final class GoreTrilha {
    static final float PASSO = 0.15f;
    static final float ANDOU_MINIMO = 0.05f;
    static final float SALTO = 1.0f;
    static final float DIANTE_DO_CORTE = 0.11f;
    static final long AMOSTRA_MS = 250L;
    static final long MEIA_VIDA_MS = 60000L;
    static final float PISO = 0.2f;
    static final float INICIO_LIMPA = 0.75f;
    static final float INICIO_RASGADA = 0.9f;
    static final float INICIO_DERRAMADA = 1.0f;
    static final float CHANCE_BASE = 0.3f;
    static final float GROSSA_DESDE = 0.6f;
    static final float CHANCE_DO_RESPINGO = 0.15f;
    static final float CHANCE_DO_BORRAO = 0.06f;
    static final float LARGURA_MINIMA = 0.04f;
    static final float LARGURA_VARIA = 0.05f;
    static final float LARGURA_DERRAMADA = 0.03f;
    static final float BALANCO_MINIMO = 0.015f;
    static final float BALANCO_VARIA = 0.04f;
    static final float ONDA_MINIMA = 0.55f;
    static final float ONDA_VARIA = 0.35f;
    static final float FOLGA_NA_FRENTE = 0.02f;
    static final float RESPINGO_ALEM = 0.03f;
    static final float RESPINGO_VARIA = 0.06f;
    static final float TOLERANCIA_DO_EIXO = 0.15f;
    static final int TETO_POR_SEGUNDO = 120;
    static final int CANAL = 5200;
    static final int CANAL_DA_FORMA = 5300;
    static final String MARCA_DO_MEIO = GoreCorteLivre.MARCA + GorePartes.CINTURA + "_corpo_";
    static final float[] DESLOCAMENTO_X = {0.118f, 0.005f, 0.267f, -0.088f, 0.023f, -0.007f, 0.179f, -0.132f, 0.064f, 0.028f, -0.065f, 0.006f,
        -0.057f, 0.095f, 0.009f, 0.257f, -0.078f, 0.033f, -0.023f, -0.015f, 0.096f};
    static final float[] DESLOCAMENTO_Y = {0.115f, -0.144f, 0.097f, 0.025f, 0.096f, -0.136f, 0.248f, 0.022f, -0.005f, -0.187f, 0.245f, -0.220f,
        0.087f, -0.183f, -0.043f, -0.114f, 0.002f, -0.017f, -0.018f, 0.162f, -0.036f};
    static final float[] EIXO = {134.7f, 64.2f, 96.6f, 151.8f, 118.2f, 68.1f, 122.7f, 92.2f, 124.4f, 47.6f, 126.2f, 24.7f, 129.8f, 64.7f, 111.9f,
        122.3f, 91.7f, 55.2f, 173.0f, 129.6f, 89.6f};
    static final float[] RAZAO = {2.87f, 2.67f, 3.22f, 2.59f, 3.32f, 3.37f, 4.39f, 2.74f, 1.06f, 2.95f, 2.96f, 1.34f, 2.46f, 3.40f, 1.67f, 1.37f,
        1.16f, 1.62f, 1.35f, 1.84f, 1.27f};
    private static final Map<IsoZombie, Trilha> ATIVAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Object JANELA = new Object();
    private static long janelaDesdeMs;
    private static int naJanela;
    private static volatile long ultimaAmostraMs;
    private static volatile long registradas;
    private static volatile long renovadas;
    private static volatile long esquecidas;
    private static volatile long amostras;
    private static volatile long marcas;
    private static volatile long pintadas;
    private static volatile long semChao;
    private static volatile long saltos;
    private static volatile long teto;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreTrilha() {
    }

    record Marca(float x, float y, int tipo, int espessura, float origemX, float origemY, int andar) {
    }

    static final class Trilha {
        final long semente;
        final String borda;
        final float inicio;
        final long desdeMs;
        final float largura;
        final float balanco;
        final float onda;
        final float fase;
        boolean ancorada;
        float x;
        float y;
        int andar;
        float andado;
        int proxima = 1;

        Trilha(long semente, String borda, float inicio, long desdeMs) {
            this.semente = semente;
            this.borda = borda;
            this.inicio = inicio;
            this.desdeMs = desdeMs;
            this.largura = LARGURA_MINIMA + LARGURA_VARIA * GoreSemente.uniforme(semente, CANAL_DA_FORMA)
                    + (GoreCorteLivre.BORDA_DERRAMADA.equals(borda) ? LARGURA_DERRAMADA : 0.0f);
            this.balanco = BALANCO_MINIMO + BALANCO_VARIA * GoreSemente.uniforme(semente, CANAL_DA_FORMA + 1);
            this.onda = ONDA_MINIMA + ONDA_VARIA * GoreSemente.uniforme(semente, CANAL_DA_FORMA + 2);
            this.fase = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, CANAL_DA_FORMA + 3));
        }
    }

    static String contagem() {
        return "trilha_ativas=" + ATIVAS.size() + " trilha_registradas=" + registradas + " trilha_renovadas=" + renovadas
                + " trilha_esquecidas=" + esquecidas + " trilha_amostras=" + amostras + " trilha_marcas=" + marcas + " trilha_pintadas=" + pintadas
                + " trilha_sem_chao=" + semChao + " trilha_saltos=" + saltos + " trilha_teto=" + teto + " trilha_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " trilha_ultima_falha=" + ultimaFalha);
    }

    static int ativas() {
        return ATIVAS.size();
    }

    static boolean pinta() {
        return GoreRede.autoridade();
    }

    static boolean doMeio(String estado) {
        return estado != null && estado.contains(MARCA_DO_MEIO);
    }

    static float inicio(String borda, boolean fresco) {
        if (!fresco) {
            return PISO;
        }
        return GoreCorteLivre.BORDA_DERRAMADA.equals(borda) ? INICIO_DERRAMADA
                : GoreCorteLivre.BORDA_RASGADA.equals(borda) ? INICIO_RASGADA : INICIO_LIMPA;
    }

    static Trilha nova(String marca, boolean fresco, long agoraMs) {
        String borda = GoreCorteLivre.bordaDaMarca(marca);
        return new Trilha(GoreCorteLivre.sementeDaMarca(marca), borda, inicio(borda, fresco), agoraMs);
    }

    static float intensidade(Trilha t, long agoraMs) {
        float meias = Math.max(0L, agoraMs - t.desdeMs) / (float) MEIA_VIDA_MS;
        return PISO + Math.max(0.0f, t.inicio - PISO) * (float) Math.pow(0.5, meias);
    }

    static float fator(int nivel, float manchas) {
        return nivel <= 1 ? 0.0f : (nivel == 2 ? 0.5f : 1.0f) * manchas;
    }

    static float chance(float intensidade, float fator) {
        return Math.min(1.0f, (CHANCE_BASE + intensidade) * fator);
    }

    static float peso(int tipo, float angulo) {
        float s = (float) Math.sin(Math.toRadians(angulo - EIXO[tipo]));
        return 1.0f / (TOLERANCIA_DO_EIXO + (RAZAO[tipo] - 1.0f) * s * s);
    }

    static int escolher(int primeiro, int quantos, float angulo, float sorte) {
        float total = 0.0f;
        for (int t = primeiro; t < primeiro + quantos; t++) {
            total += peso(t, angulo);
        }
        float alvo = sorte * total;
        for (int t = primeiro; t < primeiro + quantos; t++) {
            alvo -= peso(t, angulo);
            if (alvo < 0.0f) {
                return t;
            }
        }
        return primeiro + quantos - 1;
    }

    static float centro(Trilha t, float distancia) {
        return t.balanco * (float) Math.sin(2.0 * Math.PI * distancia / t.onda + t.fase);
    }

    static Marca marca(float px, float py, float ux, float uy, float frente, float lado, int tipo, int espessura, int andar) {
        float x = px + ux * frente - uy * lado;
        float y = py + uy * frente + ux * lado;
        return new Marca(x - DESLOCAMENTO_X[tipo], y - DESLOCAMENTO_Y[tipo], tipo, espessura, px, py, andar);
    }

    static void marcar(Trilha t, int k, float px, float py, float ux, float uy, float angulo, float intensidade, float fator,
                       List<Marca> saida) {
        long sk = t.semente ^ (0x9E3779B97F4A7C15L * (k + 1));
        float meio = centro(t, k * PASSO);
        if (GoreSemente.uniforme(sk, CANAL) < chance(intensidade, fator)) {
            int tipo = escolher(GoreManchas.PEQUENAS, GoreManchas.MEDIAS, angulo, GoreSemente.uniforme(sk, CANAL + 1));
            float lado = meio + t.largura * (2.0f * GoreSemente.uniforme(sk, CANAL + 2) - 1.0f);
            float frente = (2.0f * GoreSemente.uniforme(sk, CANAL + 3) - 1.0f) * FOLGA_NA_FRENTE;
            saida.add(marca(px, py, ux, uy, frente, lado, tipo, intensidade >= GROSSA_DESDE ? 1 : 0, t.andar));
        }
        if (GoreSemente.uniforme(sk, CANAL + 4) < CHANCE_DO_RESPINGO * intensidade * fator) {
            int tipo = escolher(0, GoreManchas.PEQUENAS, angulo, GoreSemente.uniforme(sk, CANAL + 5));
            float fora = t.largura + RESPINGO_ALEM + RESPINGO_VARIA * GoreSemente.uniforme(sk, CANAL + 6);
            saida.add(marca(px, py, ux, uy, 0.0f, meio + (GoreSemente.uniforme(sk, CANAL + 7) < 0.5f ? -fora : fora), tipo, 0, t.andar));
        }
        if (GoreCorteLivre.BORDA_DERRAMADA.equals(t.borda) && GoreSemente.uniforme(sk, CANAL + 8) < CHANCE_DO_BORRAO * intensidade * fator) {
            int tipo = GoreManchas.PEQUENAS + GoreManchas.MEDIAS + (int) (GoreSemente.uniforme(sk, CANAL + 9) * GoreManchas.GRANDES * 0.999f);
            saida.add(marca(px, py, ux, uy, 0.0f, meio, tipo, 0, t.andar));
        }
    }

    static int avancar(Trilha t, float x, float y, int andar, float intensidade, float fator, List<Marca> saida) {
        if (!t.ancorada || andar != t.andar) {
            t.ancorada = true;
            t.x = x;
            t.y = y;
            t.andar = andar;
            return 0;
        }
        float dx = x - t.x;
        float dy = y - t.y;
        float andou = (float) Math.sqrt(dx * dx + dy * dy);
        if (!(andou >= ANDOU_MINIMO)) {
            return 0;
        }
        if (andou > SALTO) {
            t.x = x;
            t.y = y;
            saltos++;
            return 0;
        }
        float ux = dx / andou;
        float uy = dy / andou;
        float angulo = (float) Math.toDegrees(Math.atan2(uy, ux));
        float fim = t.andado + andou;
        int antes = saida.size();
        while (t.proxima * PASSO <= fim) {
            float f = (t.proxima * PASSO - t.andado) / andou;
            marcar(t, t.proxima, t.x + dx * f, t.y + dy * f, ux, uy, angulo, intensidade, fator, saida);
            t.proxima++;
        }
        t.andado = fim;
        t.x = x;
        t.y = y;
        return saida.size() - antes;
    }

    static int avancarNovo(Trilha t, float x, float y, int andar, float intensidade, float fator, List<Marca> saida) {
        int antes = saida.size();
        float x0 = t.x;
        float y0 = t.y;
        float andado = t.andado;
        int n = avancar(t, x, y, andar, intensidade, fator, saida);
        if (!GoreSangueArte.novo()) {
            return n;
        }
        float andou = fator > 0.0f ? t.andado - andado : 0.0f;
        float dx = x - x0;
        float dy = y - y0;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        return GoreSangueArte.arrasto(t, andou, x, y, d > 1.0e-4f ? dx / d : 1.0f, d > 1.0e-4f ? dy / d : 0.0f, andar, intensidade, saida, antes);
    }

    static String marcaDoMeio(IsoZombie zumbi) {
        HumanVisual visual = zumbi.getHumanVisual();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            if (GoreVivo.marcaDeCinturaDoCorpo(nome)) {
                return nome;
            }
        }
        for (String nome : GoreVisual.marcasPendentes(zumbi)) {
            if (GoreVivo.marcaDeCinturaDoCorpo(nome)) {
                return nome;
            }
        }
        return null;
    }

    static void cortou(IsoZombie zumbi) {
        registrar(zumbi, true);
    }

    static void conhecer(IsoZombie zumbi, String estado) {
        if (doMeio(estado) && zumbi != null && !ATIVAS.containsKey(zumbi)) {
            registrar(zumbi, false);
        }
    }

    static void registrar(IsoZombie zumbi, boolean fresco) {
        try {
            if (!pinta() || zumbi == null || zumbi.isDead()) {
                return;
            }
            String marca = marcaDoMeio(zumbi);
            if (marca == null) {
                return;
            }
            Trilha nova = nova(marca, fresco, System.currentTimeMillis());
            boolean trocou;
            synchronized (ATIVAS) {
                Trilha antes = ATIVAS.get(zumbi);
                if (antes != null && !fresco) {
                    return;
                }
                trocou = antes != null;
                ATIVAS.put(zumbi, nova);
            }
            if (trocou) {
                renovadas++;
            } else {
                registradas++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void esquecer(IsoZombie zumbi) {
        if (zumbi != null && ATIVAS.remove(zumbi) != null) {
            esquecidas++;
        }
    }

    static void tique() {
        if (!pinta() || ATIVAS.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (agora - ultimaAmostraMs < AMOSTRA_MS && agora >= ultimaAmostraMs) {
            return;
        }
        ultimaAmostraMs = agora;
        long relogioDoGore = GoreTempo.comecar();
        try {
            float fator = GoreManchas.ligado() ? fator(GoreManchas.nivel(), GoreOpcoes.fatorDasManchas()) : 0.0f;
            List<Marca> saida = new ArrayList<>();
            synchronized (ATIVAS) {
                Iterator<Map.Entry<IsoZombie, Trilha>> it = ATIVAS.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<IsoZombie, Trilha> e = it.next();
                    IsoZombie zumbi = e.getKey();
                    Trilha t = e.getValue();
                    if (zumbi == null || zumbi.isDead()) {
                        it.remove();
                        esquecidas++;
                        continue;
                    }
                    if (zumbi.getCurrentSquare() == null || !zumbi.isCrawling() || fator <= 0.0f) {
                        t.ancorada = false;
                        continue;
                    }
                    amostras++;
                    avancarNovo(t, zumbi.getX() + zumbi.getForwardDirectionX() * DIANTE_DO_CORTE,
                            zumbi.getY() + zumbi.getForwardDirectionY() * DIANTE_DO_CORTE, PZMath.fastfloor(zumbi.getZ()),
                            intensidade(t, agora), fator, saida);
                }
            }
            pintar(saida, agora);
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("trilha_tique", relogioDoGore);
        }
    }

    static void pintar(List<Marca> saida, long agoraMs) {
        for (Marca m : saida) {
            marcas++;
            if (!admitir(agoraMs)) {
                teto++;
                continue;
            }
            if (GoreManchas.pousarNaTrilha(m.origemX(), m.origemY(), m.x(), m.y(), m.andar(), m.tipo(), m.espessura())) {
                pintadas++;
            } else {
                semChao++;
            }
        }
    }

    static boolean admitir(long agoraMs) {
        synchronized (JANELA) {
            if (agoraMs - janelaDesdeMs >= 1000L || agoraMs < janelaDesdeMs) {
                janelaDesdeMs = agoraMs;
                naJanela = 0;
            }
            if (naJanela >= TETO_POR_SEGUNDO) {
                return false;
            }
            naJanela++;
            return true;
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
