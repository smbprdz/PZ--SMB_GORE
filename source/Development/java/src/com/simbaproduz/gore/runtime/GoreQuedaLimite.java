package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.GameTime;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.gameStates.IngameState;

public final class GoreQuedaLimite {
    static final float LIMITE_S = 8.0f;
    static final float FOLGA_DO_CLIPE_S = 3.0f;
    static final float PARADA_S = 0.5f;
    static final float TETO_ALEM_DO_LIMITE_S = 4.0f;
    static final float DEPOIS_DO_EMPURRAO_S = 0.5f;
    static final float VIVO_MAXIMO_S = 60.0f;
    static final float QUASE_NO_FIM = 0.9995f;
    static final long TIQUES_POR_CONTA = 60L;
    static final int LINHAS_NO_CONSOLE = 24;
    private static final Map<IsoZombie, Espera> ESPERAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static long ultimoTique = -1L;
    private static IsoZombie noFimForcado;
    private static volatile long tiques;
    private static volatile long tiquesContados;
    private static volatile long esperas;
    private static volatile long empurradas;
    private static volatile long empurradasParadas;
    private static volatile long empurradasNoTeto;
    private static volatile long empurradasSumidas;
    private static volatile long peloFimDaAnimacao;
    private static volatile long pelaChamadaDoJogo;
    private static volatile long adiadas;
    private static volatile long semFaixa;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static volatile float maiorEspera;
    private static volatile float maiorMorto;
    private static int linhas;

    private GoreQuedaLimite() {
    }

    static final class Espera {
        float morto;
        float vivo;
        float parado;
        float depois;
        float sumida;
        boolean viuFaixa;
        String estadoDaFaixa;
        float limite = -1.0f;
        boolean empurrada;
        boolean chamando;
        boolean comecou;
        boolean avisada;
        String estado;
        float tempo = Float.NaN;
    }

    static String contagem() {
        return "quedas_no_limite=" + empurradas + " queda_limite_paradas=" + empurradasParadas + " queda_limite_no_teto=" + empurradasNoTeto
                + " queda_limite_faixa_sumiu=" + empurradasSumidas
                + " queda_limite_pelo_fim_da_animacao=" + peloFimDaAnimacao + " queda_limite_pela_chamada_do_jogo=" + pelaChamadaDoJogo
                + " queda_limite_adiadas=" + adiadas + " queda_limite_sem_faixa=" + semFaixa + " queda_limite_maior_espera_s="
                + Math.round(maiorEspera * 10.0f) / 10.0f + " queda_limite_maior_morto_s=" + Math.round(maiorMorto * 10.0f) / 10.0f
                + " queda_limite_esperas=" + esperas + " queda_limite_ativas=" + ESPERAS.size() + " queda_limite_tiques=" + tiques
                + " queda_limite_tiques_contados=" + tiquesContados + " queda_limite_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " queda_limite_ultima_falha=" + ultimaFalha);
    }

    static float limiteDoClipe(float duracao) {
        return Math.max(LIMITE_S, duracao > 0.0f ? duracao + FOLGA_DO_CLIPE_S : 0.0f);
    }

    static int vence(float morto, float parado, float limite) {
        if (morto < limite) {
            return 0;
        }
        if (parado >= PARADA_S) {
            return 1;
        }
        return morto >= limite + TETO_ALEM_DO_LIMITE_S ? 2 : 0;
    }

    static boolean faixaSumiu(boolean viuFaixa, boolean temFaixa, boolean mesmaQueda) {
        return viuFaixa && !temFaixa && mesmaQueda;
    }

    static float passoEmSegundos(long tiquesDoJogo, float porTique) {
        if (tiquesDoJogo <= 0L || !(porTique > 0.0f)) {
            return 0.0f;
        }
        return Math.min(tiquesDoJogo, TIQUES_POR_CONTA) * porTique;
    }

    static float quaseNoFim(float duracao) {
        return duracao * QUASE_NO_FIM;
    }

    static void marcou(IsoZombie zumbi) {
        if (zumbi == null || !GoreRede.solo()) {
            return;
        }
        ESPERAS.put(zumbi, new Espera());
        esperas++;
    }

    static boolean noFim(IsoZombie zumbi) {
        return zumbi != null && zumbi == noFimForcado;
    }

    static void esquecer(IsoZombie zumbi) {
        if (zumbi != null && !ESPERAS.isEmpty()) {
            ESPERAS.remove(zumbi);
        }
    }

    static void quadro() {
        tiques++;
        IngameState jogo = IngameState.instance;
        long tique = jogo == null ? -1L : jogo.numberTicks;
        long novos = ultimoTique < 0L || tique < ultimoTique ? 0L : tique - ultimoTique;
        ultimoTique = tique;
        if (ESPERAS.isEmpty() || !GoreRede.solo() || GameTime.isGamePaused()) {
            return;
        }
        float passo = passoEmSegundos(novos, GameTime.getInstance().getTimeDelta());
        if (!(passo > 0.0f)) {
            return;
        }
        tiquesContados++;
        List<Map.Entry<IsoZombie, Espera>> lista;
        synchronized (ESPERAS) {
            lista = new ArrayList<>(ESPERAS.entrySet());
        }
        for (Map.Entry<IsoZombie, Espera> e : lista) {
            IsoZombie zumbi = e.getKey();
            try {
                if (zumbi == null || zumbi.getCurrentSquare() == null || zumbi.isOnDeathDone()) {
                    ESPERAS.remove(zumbi);
                    continue;
                }
                Espera espera = e.getValue();
                if (!zumbi.isDead()) {
                    espera.vivo += passo;
                    if (espera.comecou || espera.vivo >= VIVO_MAXIMO_S) {
                        ESPERAS.remove(zumbi);
                    }
                    continue;
                }
                espera.comecou = true;
                espera.morto += passo;
                maiorMorto = Math.max(maiorMorto, espera.morto);
                if (espera.limite < 0.0f) {
                    GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
                    espera.limite = limiteDoClipe(clipe == null ? 0.0f : clipe.duracao());
                }
                String nome = GorePose.clipeMarcado(zumbi);
                AnimationTrack faixa = faixaDoClipe(zumbi, nome);
                String estadoAgora = String.valueOf(zumbi.getCurrentActionContextStateName());
                if (faixa != null) {
                    espera.viuFaixa = true;
                    espera.sumida = 0.0f;
                    espera.estadoDaFaixa = estadoAgora;
                } else if (espera.viuFaixa) {
                    espera.sumida += passo;
                }
                if (andou(zumbi, faixa, espera)) {
                    espera.parado = 0.0f;
                } else {
                    espera.parado += passo;
                }
                if (espera.empurrada) {
                    espera.depois += passo;
                    if (espera.depois >= DEPOIS_DO_EMPURRAO_S) {
                        trocarPeloJogo(zumbi, espera, faixa, nome);
                    }
                    continue;
                }
                int motivo = vence(espera.morto, espera.parado, espera.limite);
                if (motivo == 0 && faixaSumiu(espera.viuFaixa, faixa != null, estadoAgora.equals(espera.estadoDaFaixa))) {
                    motivo = 3;
                }
                if (motivo == 0 && espera.morto >= espera.limite && !espera.avisada) {
                    espera.avisada = true;
                    anotar(zumbi, espera, faixa, nome, "passou do limite e a queda ainda anda; espera ate o teto");
                }
                if (motivo != 0) {
                    empurrar(zumbi, espera, faixa, nome, motivo);
                }
            } catch (Throwable erro) {
                falhar(erro);
                ESPERAS.remove(zumbi);
            }
        }
    }

    private static boolean andou(IsoZombie zumbi, AnimationTrack faixa, Espera espera) {
        String estado = String.valueOf(zumbi.getCurrentActionContextStateName());
        float tempo = faixa == null ? -1.0f : faixa.getCurrentTimeValue();
        boolean andou = espera.estado == null || !estado.equals(espera.estado) || Float.compare(tempo, espera.tempo) != 0;
        espera.estado = estado;
        espera.tempo = tempo;
        return andou;
    }

    static boolean eDoClipe(String nome, String clipe) {
        return nome != null && (clipe != null ? clipe.equals(nome) : nome.startsWith(GoreQuedas.PREFIXO_DO_NO));
    }

    static AnimationTrack faixaDoClipe(IsoZombie zumbi, String clipe) {
        AnimationTrack marcada = faixaComNome(zumbi, clipe);
        return marcada != null || clipe == null ? marcada : faixaComNome(zumbi, null);
    }

    private static List<AnimationTrack> faixas(IsoZombie zumbi) {
        AnimationPlayer jogador = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        return jogador == null || jogador.getMultiTrack() == null ? null : jogador.getMultiTrack().getTracks();
    }

    private static AnimationTrack faixaComNome(IsoZombie zumbi, String clipe) {
        List<AnimationTrack> lista = faixas(zumbi);
        AnimationTrack melhor = null;
        for (int i = 0; lista != null && i < lista.size(); i++) {
            AnimationTrack faixa = lista.get(i);
            if (faixa != null && faixa.getClip() != null && eDoClipe(faixa.getClip().name, clipe) && faixa.getDuration() > 0.0f && !faixa.isLooping()
                    && (melhor == null || faixa.getBlendWeight() > melhor.getBlendWeight())) {
                melhor = faixa;
            }
        }
        return melhor;
    }

    private static void empurrar(IsoZombie zumbi, Espera espera, AnimationTrack faixa, String nome, int motivo) {
        if (zumbi.isRagdollSimulationActive() || zumbi.isBeingGrappled() || zumbi.isGrappling()) {
            return;
        }
        if (faixa == null) {
            semFaixa++;
            empurradas++;
            if (motivo == 3) {
                empurradasSumidas++;
            } else if (motivo == 1) {
                empurradasParadas++;
            } else {
                empurradasNoTeto++;
            }
            maiorEspera = Math.max(maiorEspera, espera.morto);
            espera.empurrada = true;
            anotar(zumbi, espera, null, nome, motivo == 3 ? "a faixa da queda sumiu do tocador de animacao; cadaver direto na pose final da tabela"
                    : "o tocador de animacao do zumbi nao tem a faixa da queda; cadaver direto na pose final da tabela");
            trocarPeloJogo(zumbi, espera, null, nome);
            return;
        }
        anotar(zumbi, espera, faixa, nome, (motivo == 1 ? "queda parada" : "teto do limite") + "; faixa da queda levada ao fim");
        faixa.setCurrentTimeValue(quaseNoFim(faixa.getDuration()));
        espera.empurrada = true;
        espera.depois = 0.0f;
        empurradas++;
        if (motivo == 1) {
            empurradasParadas++;
        } else {
            empurradasNoTeto++;
        }
        maiorEspera = Math.max(maiorEspera, espera.morto);
    }

    private static void trocarPeloJogo(IsoZombie zumbi, Espera espera, AnimationTrack faixa, String nome) {
        if (faixa != null) {
            faixa.setCurrentTimeValue(Math.max(faixa.getCurrentTimeValue(), quaseNoFim(faixa.getDuration())));
        }
        espera.chamando = true;
        noFimForcado = zumbi;
        try {
            zumbi.die();
        } finally {
            noFimForcado = null;
            espera.chamando = false;
        }
        if (ESPERAS.get(zumbi) != espera) {
            return;
        }
        if (zumbi.isOnDeathDone()) {
            ESPERAS.remove(zumbi);
            pelaChamadaDoJogo++;
            anotar(zumbi, espera, faixa, nome, "a animacao nao terminou; cadaver pela chamada do estado onground (die)");
        } else {
            adiadas++;
            espera.depois = 0.0f;
        }
    }

    static void resolvida(IsoZombie zumbi) {
        Espera espera = zumbi == null || ESPERAS.isEmpty() ? null : ESPERAS.remove(zumbi);
        if (espera == null || !espera.empurrada) {
            return;
        }
        if (espera.chamando) {
            pelaChamadaDoJogo++;
            anotar(zumbi, espera, null, GorePose.clipeMarcado(zumbi), "a animacao nao terminou; cadaver pela chamada do estado onground (die)");
        } else {
            peloFimDaAnimacao++;
            anotar(zumbi, espera, null, GorePose.clipeMarcado(zumbi), "cadaver pelo fim da animacao, caminho do jogo");
        }
    }

    private static String faixasEmTexto(IsoZombie zumbi) {
        List<AnimationTrack> lista = faixas(zumbi);
        StringBuilder s = new StringBuilder();
        for (int i = 0; lista != null && i < lista.size(); i++) {
            AnimationTrack f = lista.get(i);
            if (f == null) {
                continue;
            }
            s.append(s.length() == 0 ? "" : ",").append(f.getClip() == null ? "-" : f.getClip().name).append(String.format(Locale.ROOT,
                    ":%.3f/%.3f:p%.2f:v%.2f:%s%s", f.getCurrentTimeValue(), f.getDuration(), f.getBlendWeight(), f.getSpeedDelta(),
                    f.isPlaying ? "tocando" : "parada", f.isLooping() ? ":laco" : ""));
        }
        return s.length() == 0 ? "-" : s.toString();
    }

    private static void anotar(IsoZombie zumbi, Espera espera, AnimationTrack faixa, String clipe, String resultado) {
        String linha = String.format(Locale.ROOT, "z=%d estado=%s morto_ha_s=%.2f limite_s=%.1f parada_s=%.2f sumida_s=%.2f clipe=%s faixa=%s "
                + "animando=%s modelo=%s alfa=%.2f faixas=[%s]: %s", zumbi.getOnlineID(), zumbi.getCurrentActionContextStateName(), espera.morto,
                espera.limite, espera.parado, espera.sumida, clipe == null ? "-" : clipe, faixa == null ? "-" : String.format(Locale.ROOT, "%.3f/%.3f",
                faixa.getCurrentTimeValue(), faixa.getDuration()), zumbi.isAnimationUpdatingThisFrame(), zumbi.hasActiveModel(), zumbi.getAlpha(0),
                faixasEmTexto(zumbi), resultado);
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_queda_limite", linha.replace(' ', '|'));
        }
        if (linhas < LINHAS_NO_CONSOLE) {
            linhas++;
            System.out.println("[SMB GORE] queda presa: " + linha);
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
