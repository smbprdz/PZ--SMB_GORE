package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreQueda {
    private static final int CAMINHOS_GUARDADOS = 12;
    private static final int ESTADOS_POR_CAMINHO = 10;
    private static final Map<IsoZombie, StringBuilder> CAMINHOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, float[]> AMOSTRAS = Collections.synchronizedMap(new WeakHashMap<>());
    static final long AMOSTRA_A_CADA_MS = 250L;
    static final long AMOSTRA_ATE_MS = 6000L;
    private static final Map<String, Integer> CONTADOS = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<IsoZombie, Tocando> TOCANDO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, Integer> TOCADOS = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final String PREFIXO_DO_CLIPE = "SMBGore_";
    private static volatile long tocouOutro;
    private static volatile long baques;
    private static volatile long pelaRede;
    private static final Map<IsoZombie, Boolean> PELO_CLIPE = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long cadaveresComPose;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreQueda() {
    }

    static final class Tocando {
        AnimationTrack faixa;
        final String clipe;
        final float batida;
        boolean bateu;
        int trocas;

        Tocando(AnimationTrack faixa, String clipe, float batida) {
            this.faixa = faixa;
            this.clipe = clipe;
            this.batida = batida;
        }
    }

    static String contagem() {
        StringBuilder s = new StringBuilder("quedas_com_pose=").append(cadaveresComPose).append(" queda_falhas=").append(falhas)
                .append(" quedas_tocadas=").append(TOCADOS).append(" queda_clipe_trocado=").append(tocouOutro)
                .append(" queda_baques=").append(baques)
                .append(" quedas_pelo_clipe_na_rede=").append(pelaRede);
        synchronized (CONTADOS) {
            if (!CONTADOS.isEmpty()) {
                s.append(" queda_caminhos=");
                boolean primeiro = true;
                for (Map.Entry<String, Integer> e : CONTADOS.entrySet()) {
                    s.append(primeiro ? "" : ";").append(e.getKey()).append(':').append(e.getValue());
                    primeiro = false;
                }
            }
        }
        return s.append(ultimaFalha.isEmpty() ? "" : " queda_ultima_falha=" + ultimaFalha).append(' ').append(GoreQuedaLimite.contagem()).toString();
    }

    static boolean marcada(IsoZombie zumbi) {
        return !GoreGolpe.casaDaQueda(zumbi).isEmpty();
    }

    static void comecar(IsoZombie zumbi) {
        CAMINHOS.put(zumbi, new StringBuilder(String.valueOf(zumbi.getCurrentActionContextStateName())));
        largar(zumbi, "nova_queda");
        AMOSTRAS.put(zumbi, new float[] {zumbi.getX(), zumbi.getY(), System.currentTimeMillis() % 100000000L, 0.0f});
    }

    static void amostrar() {
        if (!GoreRegistro.ligado() || !GameClient.client || AMOSTRAS.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        List<Map.Entry<IsoZombie, float[]>> lista;
        synchronized (AMOSTRAS) {
            lista = new java.util.ArrayList<>(AMOSTRAS.entrySet());
        }
        for (Map.Entry<IsoZombie, float[]> e : lista) {
            IsoZombie zumbi = e.getKey();
            float[] a = e.getValue();
            long desde = agora % 100000000L - (long) a[2];
            if (zumbi == null || desde > AMOSTRA_ATE_MS) {
                AMOSTRAS.remove(zumbi);
                continue;
            }
            if (desde < a[3]) {
                continue;
            }
            a[3] = desde + AMOSTRA_A_CADA_MS;
            try {
                int jogador = 0;
                zombie.iso.IsoGridSquare q = zumbi.getCurrentSquare();
                int[] ossos = GoreRegistro.ossosDe(zumbi);
                GoreRegistro.anotar("cli_queda_q", "z=" + zumbi.getOnlineID() + "|desde_ms=" + desde + "|alfa=" + GoreRegistro.num(zumbi.getAlpha(jogador))
                        + "|alvo=" + GoreRegistro.num(zumbi.getTargetAlpha(jogador)) + "|visto=" + (q != null && q.isCanSee(jogador)) + "|podia_ver="
                        + (q != null && q.isCouldSee(jogador)) + "|modelo=" + zumbi.hasActiveModel() + "|instancia=" + (zumbi.getModelInstance() != null)
                        + "|ossos_fechados=" + (ossos == null ? "-" : ossos[0] + "/" + ossos[1]) + "|andou=" + GoreRegistro.num((float) Math.hypot(
                        zumbi.getX() - a[0], zumbi.getY() - a[1])) + "|morto=" + zumbi.isDead() + "|no_mundo=" + (q != null) + "|estado="
                        + zumbi.getCurrentStateName());
            } catch (Throwable erro) {
                AMOSTRAS.remove(zumbi);
            }
        }
    }

    static void esquecer(IsoZombie zumbi) {
        CAMINHOS.remove(zumbi);
        largar(zumbi, "esquecido");
        PELO_CLIPE.remove(zumbi);
        GoreQuedaLimite.esquecer(zumbi);
    }

    public static void observar(AnimationPlayer jogador) {
        if (!GoreChave.ligado()) {
            return;
        }
        try {
            if (!(GoreCorpo.dono(jogador) instanceof IsoZombie zumbi)) {
                return;
            }
            GoreDerruba.medirNoChao(zumbi, jogador);
            StringBuilder caminho = CAMINHOS.get(zumbi);
            if (caminho == null || !marcada(zumbi)) {
                return;
            }
            if (!TOCANDO.containsKey(zumbi) && jogador.getMultiTrack() != null) {
                GoreQuedas.Clipe esperado = GoreQuedas.clipeMarcado(zumbi);
                for (AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
                    String clipe = faixa.currentClip == null ? null : faixa.currentClip.name;
                    if (clipe != null && clipe.startsWith(PREFIXO_DO_CLIPE)) {
                        boolean certo = esperado != null && esperado.nome().equals(clipe);
                        if (!certo && esperado != null && esperado.carro() != null) {
                            continue;
                        }
                        if (certo && esperado.carro() != null) {
                            float entrada = GoreAtropelo.entrada(esperado, zumbi);
                            faixa.setCurrentTimeValue(entrada);
                            faixa.setPreviousTimeValue(entrada);
                        }
                        TOCANDO.put(zumbi, new Tocando(faixa, clipe, certo ? esperado.batida() : -1.0f));
                        TOCADOS.merge(clipe.substring(PREFIXO_DO_CLIPE.length()), 1, Integer::sum);
                        if (!certo) {
                            tocouOutro++;
                        }
                        break;
                    }
                }
            }
            Tocando t = TOCANDO.get(zumbi);
            if (t != null && !GameServer.server && jogador.getMultiTrack() != null && bateAgora(t, jogador.getMultiTrack().getTracks())) {
                long som = tocarBaque(zumbi);
                baques++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_baque", linhaDoBaque(zumbi.getOnlineID(), t.clipe, t.faixa.getCurrentTrackTime(), t.batida, som,
                            zumbi.isRemoteZombie(), GoreOpcoes.volumeDoBaque(), GameClient.client) + "|faixas_trocadas=" + t.trocas);
                }
            }
            String estado = String.valueOf(zumbi.getCurrentActionContextStateName());
            int fim = caminho.lastIndexOf(">");
            String ultimo = fim < 0 ? caminho.toString() : caminho.substring(fim + 1);
            if (!estado.equals(ultimo) && caminho.chars().filter(c -> c == '>').count() < ESTADOS_POR_CAMINHO) {
                caminho.append('>').append(estado);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static AnimationTrack faixaDoClipe(List<AnimationTrack> faixas, Tocando t) {
        AnimationTrack melhor = null;
        for (int i = 0; i < faixas.size(); i++) {
            AnimationTrack f = faixas.get(i);
            if (f == null || f.currentClip == null || !t.clipe.equals(f.currentClip.name)) {
                continue;
            }
            if (melhor == null || f.getBlendWeight() > melhor.getBlendWeight() || f == t.faixa && f.getBlendWeight() == melhor.getBlendWeight()) {
                melhor = f;
            }
        }
        if (melhor != null && melhor != t.faixa) {
            t.faixa = melhor;
            t.trocas++;
        }
        return melhor;
    }

    static boolean bateAgora(Tocando t, List<AnimationTrack> faixas) {
        if (t.bateu || t.batida < 0.0f || faixas == null) {
            return false;
        }
        AnimationTrack faixa = faixaDoClipe(faixas, t);
        if (faixa == null || faixa.getCurrentTrackTime() < t.batida) {
            return false;
        }
        t.bateu = true;
        return true;
    }

    static void largar(IsoZombie zumbi, String onde) {
        Tocando t = TOCANDO.remove(zumbi);
        if (t != null && !t.bateu && t.batida >= 0.0f && !GameServer.server && GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_baque_perdido", linhaDoBaquePerdido(zumbi.getOnlineID(), t, onde));
        }
    }

    static String linhaDoBaquePerdido(int z, Tocando t, String onde) {
        AnimationTrack f = t.faixa;
        boolean viva = f != null && f.currentClip != null && t.clipe.equals(f.currentClip.name);
        return String.format(Locale.ROOT, "z=%d|clipe=%s|batida=%.3f|tempo_da_faixa=%s|faixas_trocadas=%d|onde=%s", z, t.clipe, t.batida,
                viva ? String.format(Locale.ROOT, "%.3f", f.getCurrentTrackTime()) : "-", t.trocas, onde);
    }

    static long tocarBaque(IsoZombie zumbi) {
        float volume = GoreOpcoes.volumeDoBaque();
        if (volume <= 0.0f) {
            return 0L;
        }
        long som = zumbi.playSoundLocal(GoreQuedas.SOM_DO_BAQUE);
        if (som != 0L) {
            zumbi.getEmitter().setVolume(som, volume);
        }
        return som;
    }

    static String linhaDoBaque(int z, String clipe, float tempo, float batida, long som, boolean remoto, float volume, boolean clienteMp) {
        return String.format(Locale.ROOT, "z=%d|clipe=%s|tempo_da_faixa=%.3f|batida=%.3f|som=%d|remoto=%s|volume=%.2f|cliente_mp=%s", z, clipe,
                tempo, batida, som, remoto, volume, clienteMp);
    }

    static boolean eBaque(String nome, Object objeto) {
        return GoreQuedas.SOM_DO_BAQUE.equals(nome) && objeto instanceof IsoZombie;
    }

    static String linhaDoBaqueDaRede(int z, String som, String clipe, boolean localJaTocou, boolean remoto) {
        return String.format(Locale.ROOT, "z=%d|som=%s|queda_do_gore=%s|local_ja_tocou=%s|remoto=%s", z, som, clipe == null ? "-" : clipe,
                localJaTocou, remoto);
    }

    static void baqueDaRede(String nome, Object objeto) {
        if (!GoreRegistro.ligado() || !eBaque(nome, objeto)) {
            return;
        }
        IsoZombie zumbi = (IsoZombie) objeto;
        Tocando t = TOCANDO.get(zumbi);
        GoreRegistro.anotar("cli_baque_da_rede", linhaDoBaqueDaRede(zumbi.getOnlineID(), nome, t == null ? null : t.clipe, t != null && t.bateu,
                zumbi.isRemoteZombie()));
    }

    public static boolean deslizaNaRede(boolean desliza, Object personagem) {
        if (!desliza || !GoreChave.ligado() || !(personagem instanceof IsoZombie zumbi)) {
            return desliza;
        }
        GoreQuedas.Clipe marcado = GoreQuedas.clipeMarcado(zumbi);
        if (marcado == null || !zumbi.isDead() && marcado.carro() == null) {
            return desliza;
        }
        if (PELO_CLIPE.put(zumbi, Boolean.TRUE) == null) {
            pelaRede++;
        }
        return false;
    }

    public static boolean bloqueiaPose(Object personagem) {
        return GameClient.client && !(GoreChave.ligado() && personagem instanceof IsoZombie zumbi && marcada(zumbi));
    }

    public static void antesDoCadaver(Object personagem) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreChave.ligado() || !(personagem instanceof IsoZombie zumbi)) {
                    return;
                }
                GoreQuedaLimite.resolvida(zumbi);
                GoreVisual.antesDoCadaver(zumbi);
                GoreTrajeto.esquecer(zumbi);
                if (GameServer.server) {
                    GoreEvento.morte(zumbi);
                }
                GorePose.guardarClipeDaMorte(zumbi);
                if (!marcada(zumbi)) {
                    if (GameServer.server && GoreRegistro.ligado()) {
                        GoreRegistro.anotar("srv_corpo", "z=" + zumbi.getOnlineID() + "|em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY())
                                + "|resultado=sem_marca");
                    }
                    return;
                }
                GoreQuedas.levar(zumbi);
                largar(zumbi, "cadaver");
                PELO_CLIPE.remove(zumbi);
                zumbi.setRagdollFall(true);
                cadaveresComPose++;
                StringBuilder caminho = CAMINHOS.remove(zumbi);
                if (caminho != null) {
                    contar(caminho.toString());
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreChapeu.soltarAntesDoCadaver(personagem);
            GoreSemSaque.fecharTronco(personagem);
            GoreSemSaque.fecharOQueCaiu(personagem);
            GoreTempo.terminar("morte_queda_antes", relogioDoGore);
        }
    }

    private static void contar(String caminho) {
        synchronized (CONTADOS) {
            if (CONTADOS.containsKey(caminho) || CONTADOS.size() < CAMINHOS_GUARDADOS) {
                CONTADOS.merge(caminho, 1, Integer::sum);
            } else {
                CONTADOS.merge("outros", 1, Integer::sum);
            }
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
