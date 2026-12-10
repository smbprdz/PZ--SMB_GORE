package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AdvancedAnimator;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.core.skinnedmodel.animation.Keyframe;

final class GoreTrajeto {
    static final int AMOSTRAS = 24;
    static final float LONGE = GoreQuedas.DESTINO_MAXIMO;
    private static final Map<IsoZombie, Caminho> CAMINHOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, float[]> PERFIS = new ConcurrentHashMap<>();
    private static final Map<String, Float> COMPRIMENTOS = new ConcurrentHashMap<>();
    private static volatile long semContato;
    private static volatile float maiorAperto;
    private static volatile long peloClipe;
    private static volatile long limitados;
    private static volatile float maiorSobra;
    static final float LIMITE_DO_DERRUBA = 1.6f;
    static final float LIMITE_PADRAO = 1.35f;
    static final float SOBRA_MAXIMA = 0.05f;
    private static volatile long destinosAjustados;
    private static volatile long acimaDoPadrao;
    private static volatile long peloRelogio;
    private static final Map<IsoZombie, Boolean> COM_FAIXA = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long comecados;
    private static volatile long terminados;
    private static volatile long longe;
    private static volatile long semPerfil;
    private static volatile long falhas;

    private GoreTrajeto() {
    }

    record Caminho(float x0, float y0, float x1, float y1, long t0, long duracaoMs, float[] perfil, float contato, float escala, String nome) {
    }

    static String contagem() {
        return "trajeto_comecados=" + comecados + " trajeto_terminados=" + terminados + " trajeto_longe=" + longe + " trajeto_sem_perfil="
                + semPerfil + " trajeto_ativos=" + CAMINHOS.size() + " trajeto_falhas=" + falhas
                + " trajeto_sem_contato=" + semContato + " trajeto_maior_aperto=" + maiorAperto + " trajeto_pelo_clipe=" + peloClipe
                + " trajeto_pelo_relogio=" + peloRelogio
                + " trajeto_sobra_no_chao=" + limitados + " trajeto_maior_sobra=" + maiorSobra
                + " trajeto_acima_de_135=" + acimaDoPadrao + " trajeto_destinos_ajustados=" + destinosAjustados;
    }

    static void comecar(IsoZombie zumbi, String casa, int indice, float destinoX, float destinoY) {
        comecar(zumbi, casa, indice, destinoX, destinoY, Float.POSITIVE_INFINITY);
    }

    static void comecar(IsoZombie zumbi, String casa, int indice, float destinoX, float destinoY, float limite) {
        GoreQuedas.Clipe clipe = GoreQuedas.clipe(casa, indice);
        if (zumbi == null || clipe == null || !(clipe.duracao() > 0.0f)) {
            return;
        }
        float dx = destinoX - zumbi.getX();
        float dy = destinoY - zumbi.getY();
        if (dx * dx + dy * dy > LONGE * LONGE) {
            longe++;
            return;
        }
        float[] perfil = perfil(clipe.nome());
        float comprimento = COMPRIMENTOS.getOrDefault(clipe.nome(), -1.0f) * AdvancedAnimator.motionScale;
        COM_FAIXA.remove(zumbi);
        Caminho caminho = antesDoContato(zumbi.getX(), zumbi.getY(), destinoX, destinoY, System.currentTimeMillis(), clipe.duracao(), perfil,
                clipe.batida() / clipe.duracao(), comprimento, clipe.nome(), limite);
        float sobra = (float) Math.hypot(destinoX - caminho.x1(), destinoY - caminho.y1());
        if (sobra > 0.01f && GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_trajeto_sobra", "z=" + zumbi.getOnlineID() + "|clipe=" + clipe.nome() + "|sobra=" + GoreRegistro.num(sobra)
                    + "|distancia=" + GoreRegistro.num((float) Math.hypot(dx, dy)));
        }
        CAMINHOS.put(zumbi, caminho);
        comecados++;
    }

    static float[] destinoPeloClipe(float x0, float y0, float x1, float y1, float duracao, float[] perfil, float contato, float comprimento,
                                    float limite) {
        Caminho c = antesDoContato(x0, y0, x1, y1, 0L, duracao, perfil, contato, comprimento, null, limite);
        return Math.hypot(x1 - c.x1(), y1 - c.y1()) > SOBRA_MAXIMA ? new float[] {c.x1(), c.y1()} : new float[] {x1, y1};
    }

    static float[] destinoPeloClipe(IsoZombie zumbi, String casa, int indice, float x, float y) {
        GoreQuedas.Clipe clipe = GoreQuedas.clipe(casa, indice);
        if (zumbi == null || clipe == null || !(clipe.duracao() > 0.0f)) {
            return new float[] {x, y};
        }
        float[] perfil = perfil(clipe.nome());
        float comprimento = COMPRIMENTOS.getOrDefault(clipe.nome(), -1.0f) * AdvancedAnimator.motionScale;
        float[] fim = destinoPeloClipe(zumbi.getX(), zumbi.getY(), x, y, clipe.duracao(), perfil, clipe.batida() / clipe.duracao(), comprimento,
                LIMITE_DO_DERRUBA);
        if (fim[0] != x || fim[1] != y) {
            destinosAjustados++;
        }
        return fim;
    }

    static Caminho caminho(float x0, float y0, float x1, float y1, long t0, float duracao, float[] perfil) {
        return new Caminho(x0, y0, x1, y1, t0, Math.max(1L, (long) (duracao * 1000.0f)), perfil, -1.0f, 1.0f, null);
    }

    static float[] perfil(String nome) {
        float[] pronto = PERFIS.get(nome);
        if (pronto != null) {
            return pronto;
        }
        float[] perfil = perfilDoClipe(nome);
        if (perfil.length > 0) {
            PERFIS.put(nome, perfil);
        }
        return perfil;
    }

    static boolean perfilPronto(String nome) {
        return perfil(nome).length > 0;
    }

    static Caminho antesDoContato(float x0, float y0, float x1, float y1, long t0, float duracao, float[] perfil, float contato,
                                  float comprimento) {
        return antesDoContato(x0, y0, x1, y1, t0, duracao, perfil, contato, comprimento, null, Float.POSITIVE_INFINITY);
    }

    static Caminho antesDoContato(float x0, float y0, float x1, float y1, long t0, float duracao, float[] perfil, float contato,
                                  float comprimento, String nome) {
        return antesDoContato(x0, y0, x1, y1, t0, duracao, perfil, contato, comprimento, nome, Float.POSITIVE_INFINITY);
    }

    static Caminho antesDoContato(float x0, float y0, float x1, float y1, long t0, float duracao, float[] perfil, float contato,
                                  float comprimento, String nome, float limite) {
        float distancia = (float) Math.hypot(x1 - x0, y1 - y0);
        float noContato = fracao(perfil, contato);
        if (!(contato > 0.0f && contato < 1.0f) || !(comprimento > 0.0f) || !(distancia > 1.0e-4f) || !(noContato > 1.0e-4f)
                || noContato > 0.9999f) {
            semContato++;
            return new Caminho(x0, y0, x1, y1, t0, Math.max(1L, (long) (duracao * 1000.0f)), perfil, -1.0f, 1.0f, nome);
        }
        float depois = Math.min(distancia, (1.0f - noContato) * comprimento);
        float antes = noContato * comprimento * limite;
        if (Float.isFinite(limite) && distancia - depois > noContato * comprimento * LIMITE_PADRAO) {
            acimaDoPadrao++;
        }
        if (distancia - depois > antes) {
            float total = antes + depois;
            maiorSobra = Math.max(maiorSobra, distancia - total);
            limitados++;
            x1 = x0 + (x1 - x0) * total / distancia;
            y1 = y0 + (y1 - y0) * total / distancia;
            distancia = total;
        }
        float escala = (1.0f - depois / distancia) / noContato;
        maiorAperto = Math.max(maiorAperto, escala);
        return new Caminho(x0, y0, x1, y1, t0, Math.max(1L, (long) (duracao * 1000.0f)), perfil, contato, escala, nome);
    }

    static float guiado(Caminho c, float u) {
        float f = fracao(c.perfil(), u);
        if (!(c.contato() > 0.0f)) {
            return f;
        }
        float noContato = fracao(c.perfil(), c.contato());
        if (u < c.contato()) {
            return f * c.escala();
        }
        return 1.0f - (1.0f - f) * (1.0f - noContato * c.escala()) / (1.0f - noContato);
    }

    static boolean conduzindo(IsoZombie zumbi) {
        return CAMINHOS.containsKey(zumbi);
    }

    static float[] destino(IsoZombie zumbi) {
        Caminho c = zumbi == null ? null : CAMINHOS.get(zumbi);
        return c == null ? null : new float[] {c.x1(), c.y1()};
    }

    static void esquecer(IsoZombie zumbi) {
        if (zumbi != null) {
            CAMINHOS.remove(zumbi);
        }
    }

    static float fracao(float[] perfil, float u) {
        float v = Math.max(0.0f, Math.min(1.0f, u));
        if (perfil == null || perfil.length < 2) {
            return v;
        }
        float posicao = v * (perfil.length - 1);
        int i = Math.min(perfil.length - 2, (int) Math.floor(posicao));
        float resto = posicao - i;
        return perfil[i] + (perfil[i + 1] - perfil[i]) * resto;
    }

    static float[] ponto(Caminho c, long agora) {
        return pontoEm(c, (agora - c.t0()) / (float) c.duracaoMs());
    }

    static float tempoDoClipe(IsoZombie zumbi, String nome) {
        AnimationPlayer jogador = nome == null || !zumbi.hasAnimationPlayer() ? null : zumbi.getAnimationPlayer();
        if (jogador == null || jogador.getMultiTrack() == null) {
            return -1.0f;
        }
        for (AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
            AnimationClip clipe = faixa == null ? null : faixa.getClip();
            if (clipe != null && nome.equals(clipe.name) && clipe.getDuration() > 0.0f) {
                return Math.min(1.0f, Math.max(0.0f, faixa.getCurrentTimeValue() / clipe.getDuration()));
            }
        }
        return -1.0f;
    }

    static float fracaoDoTique(Caminho c, float pelaFaixa, boolean jaTeveFaixa, long agora) {
        if (pelaFaixa >= 0.0f) {
            return pelaFaixa;
        }
        if (jaTeveFaixa) {
            return 1.0f;
        }
        return (agora - c.t0()) / (float) c.duracaoMs();
    }

    static float[] pontoEm(Caminho c, float u) {
        if (u >= 1.0f) {
            return new float[] {c.x1(), c.y1(), u};
        }
        float f = guiado(c, u);
        return new float[] {c.x0() + (c.x1() - c.x0()) * f, c.y0() + (c.y1() - c.y0()) * f, u};
    }

    static void tique() {
        long agora = System.currentTimeMillis();
        List<Map.Entry<IsoZombie, Caminho>> vivos;
        synchronized (CAMINHOS) {
            vivos = new ArrayList<>(CAMINHOS.entrySet());
        }
        for (Map.Entry<IsoZombie, Caminho> e : vivos) {
            IsoZombie zumbi = e.getKey();
            try {
                if (zumbi == null || zumbi.getCurrentSquare() == null) {
                    CAMINHOS.remove(zumbi);
                    continue;
                }
                Caminho c = e.getValue();
                float pelaFaixa = tempoDoClipe(zumbi, c.nome());
                if (pelaFaixa >= 0.0f) {
                    COM_FAIXA.put(zumbi, Boolean.TRUE);
                    peloClipe++;
                } else {
                    peloRelogio++;
                }
                float[] p = pontoEm(c, fracaoDoTique(c, pelaFaixa, COM_FAIXA.containsKey(zumbi), agora));
                zumbi.setX(zumbi.setLastX(zumbi.setNextX(p[0])));
                zumbi.setY(zumbi.setLastY(zumbi.setNextY(p[1])));
                if (p[2] >= 1.0f) {
                    CAMINHOS.remove(zumbi);
                    terminados++;
                }
            } catch (Throwable erro) {
                falhas++;
                CAMINHOS.remove(zumbi);
            }
        }
    }

    static float[] perfilDoClipe(String nome) {
        try {
            AnimationClip clipe = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(nome);
            float[] perfil = clipe == null ? null : perfilDoClipe(clipe);
            if (clipe != null) {
                COMPRIMENTOS.put(nome, ultimoComprimento.get());
            }
            if (perfil == null || perfil.length == 0) {
                semPerfil++;
                return new float[0];
            }
            return perfil;
        } catch (Throwable erro) {
            falhas++;
            return new float[0];
        }
    }

    static float[] perfilDoClipe(AnimationClip clipe) {
        float duracao = clipe.getDuration();
        if (!(duracao > 0.0f)) {
            return new float[0];
        }
        float[] xs = new float[AMOSTRAS + 1];
        float[] ys = new float[AMOSTRAS + 1];
        GoreCompacto compacto = GoreCompacto.de(clipe);
        if (compacto != null) {
            int raiz = -1;
            for (int i = 0; i < GoreCompacto.OSSOS; i++) {
                if (GorePose.OSSO_DEFERIDO.equals(compacto.nomes[i])) {
                    raiz = i;
                    break;
                }
            }
            if (raiz < 0 || compacto.quantos[raiz] == 0) {
                return new float[0];
            }
            Vector3f p = new Vector3f();
            Quaternion q = new Quaternion();
            Vector3f s = new Vector3f();
            for (int i = 0; i <= AMOSTRAS; i++) {
                compacto.amostrar(raiz, duracao * i / AMOSTRAS, true, p, q, s);
                xs[i] = p.x;
                ys[i] = p.y;
            }
            return acumulado(xs, ys);
        }
        Integer raiz = GorePose.indiceDoOsso(GorePose.OSSO_DEFERIDO);
        if (raiz == null) {
            raiz = GoreQuedas.indiceNoClipe(clipe);
        }
        Keyframe[] quadros = raiz == null || raiz >= 60 ? null : clipe.getBoneFramesAt(raiz);
        if (quadros == null || quadros.length == 0) {
            return new float[0];
        }
        for (int i = 0; i <= AMOSTRAS; i++) {
            float[] p = noTempo(quadros, duracao * i / AMOSTRAS);
            xs[i] = p[0];
            ys[i] = p[1];
        }
        return acumulado(xs, ys);
    }

    static float[] noTempo(Keyframe[] quadros, float t) {
        if (t <= quadros[0].time || quadros.length == 1) {
            return new float[] {quadros[0].position.x, quadros[0].position.y};
        }
        for (int k = 1; k < quadros.length; k++) {
            if (t <= quadros[k].time) {
                Keyframe a = quadros[k - 1];
                Keyframe b = quadros[k];
                float d = b.time - a.time;
                float f = d > 0.0f ? (t - a.time) / d : 1.0f;
                return new float[] {a.position.x + (b.position.x - a.position.x) * f, a.position.y + (b.position.y - a.position.y) * f};
            }
        }
        Keyframe ultimo = quadros[quadros.length - 1];
        return new float[] {ultimo.position.x, ultimo.position.y};
    }

    private static final ThreadLocal<Float> ultimoComprimento = ThreadLocal.withInitial(() -> -1.0f);

    static float[] acumulado(float[] xs, float[] ys) {
        float[] perfil = new float[xs.length];
        float total = 0.0f;
        for (int i = 1; i < xs.length; i++) {
            total += (float) Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
            perfil[i] = total;
        }
        ultimoComprimento.set(total);
        if (!(total > 1.0e-4f)) {
            for (int i = 0; i < perfil.length; i++) {
                perfil[i] = i / (float) (perfil.length - 1);
            }
            return perfil;
        }
        for (int i = 0; i < perfil.length; i++) {
            perfil[i] /= total;
        }
        return perfil;
    }

    static void zerar() {
        CAMINHOS.clear();
        PERFIS.clear();
        COMPRIMENTOS.clear();
        COM_FAIXA.clear();
        acimaDoPadrao = 0;
        peloClipe = 0;
        peloRelogio = 0;
        semContato = 0;
        maiorAperto = 0.0f;
        comecados = 0;
        terminados = 0;
        longe = 0;
        semPerfil = 0;
        falhas = 0;
    }
}
