package com.simbaproduz.gore.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.GameTime;
import zombie.GameWindow;
import zombie.Lua.LuaManager;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.PerformanceSettings;
import zombie.core.math.PZMath;
import zombie.core.properties.IsoPropertyType;
import zombie.core.properties.PropertyContainer;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.SkeletonBone;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWorld;
import zombie.iso.Vector3;
import zombie.iso.objects.IsoWorldInventoryObject;
import zombie.iso.weather.ClimateManager;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.ServerMap;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ItemBodyLocation;

public final class GorePegada {
    public static final String DONO = "com/simbaproduz/gore/runtime/GorePegada";
    public static final String PEDIDO = "pegadas";
    static final String NO_PASSO = "passo";
    static final String METODO_DO_PASSO = "OnAnimEvent_Footstep";
    static final String DESCRITOR_DO_PASSO = "(Lzombie/characters/IsoGameCharacter;Ljava/lang/String;)V";
    static final long JANELA_MS = 150L;
    static final int PASSOS_DO_JOGADOR = 20;
    static final int PASSOS_DO_ZUMBI = 8;
    static final int PEGADAS_POR_ZUMBI = 6;
    static final int PEGADAS_POR_ZUMBI_NO_JOGO = 3;
    static final boolean PEGADA_DE_ZUMBI_NO_JOGO = true;
    static final int TETO_DE_ZUMBI_POR_SEGUNDO = 12;
    static final int TETO_DE_ZUMBI_NO_SERVIDOR = 30;
    static final int NA_TELA = 1;
    static final int RELATA = 2;
    static final int GUARDA = 4;
    static final long ACOMPANHA_A_CADA_QUADROS = 30L;
    private static volatile boolean pegadaDeZumbiNoJogo = PEGADA_DE_ZUMBI_NO_JOGO;
    static final float MOLHADO_DO_ZUMBI_NO_JOGO = 0.5f;
    static final int ORCAMENTO = 120;
    static final int ORCAMENTO_DE_ZUMBI = 60;
    static final int METADE = 60;
    static final int TETO_POR_SEGUNDO = 30;
    static final float ALCANCE = 2.0f;
    static final float ALCANCE_POR_VELOCIDADE = 0.5f;
    static final float BORDA_DO_PEDACO = 0.6f;
    static final float ALCANCE_MAXIMO = 4.0f;
    static final float MESMO_ANDAR = 0.6f;
    static final float PE_NO_AR = 0.12f;
    static final float ZUMBI_LONGE = 40.0f;
    static final int BALDE = 6;
    static final float RECARGA_POR_SEGUNDO = 4.0f;
    static final long MESMO_PE_MS = 0L;
    static final float VELOCIDADE_MAXIMA = 10.0f;
    static final int LOTE_MAXIMO = 12;
    static final float MESMA_ALTURA = 0.01f;
    static final float CENTRO_DO_PE = 0.5f;
    static final float TELA_POR_ANDAR = 3.0f;
    static final long SINCRONIZAR_A_CADA_MS = 3000L;
    static final float CHUVA_MINIMA = 0.05f;
    static final float POCA_MINIMA = 0.3f;
    static final int CANAL = 5800;
    static final int NADA = -1;
    static final int PEGOU = -2;
    static final int LIMITE = -3;
    static final long CONFIRMA_EM_MS = 2500L;
    static final float MESMA_PEGADA = 0.35f;
    static final int VARREDURA = 96;
    static final int PREVISTAS_MAXIMAS = 24;
    static final long SEGURA_MS = 250L;
    static final int SEGURADAS_MAXIMAS = 256;
    static final SkeletonBone[] OSSOS = {SkeletonBone.Bip01_L_Foot, SkeletonBone.Bip01_L_Toe0, SkeletonBone.Bip01_R_Foot, SkeletonBone.Bip01_R_Toe0};
    static final BloodBodyPartType[] PARTE = {BloodBodyPartType.Foot_L, BloodBodyPartType.Foot_R};
    private static volatile boolean ligado = true;
    private static final Map<IsoGameCharacter, Relato> RELATOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoPlayer, Lote> LOTES = new LinkedHashMap<>();
    private static final Map<IsoGameCharacter, Ritmo> RITMOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, GorePegadaSola.Estado> ESTADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoPlayer, long[]> SINCRONIA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, int[]> INDICES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final GoreManchas.Janela<IsoChunk, GoreManchas.Camada> GRAVACAO = new GoreManchas.Janela<>();
    private static final ThreadLocal<Vector3> VETOR = ThreadLocal.withInitial(Vector3::new);
    private static final ArrayDeque<Segurada> SEGURADAS = new ArrayDeque<>();
    private static volatile boolean temSeguradas;
    private static volatile boolean descalcoDeZumbi = true;
    private static volatile long seguradas;
    private static volatile long soltas;
    private static volatile long seguraSomaMs;
    private static volatile long seguraMaximoMs;
    private static volatile long solasConsultadas;
    private static volatile long solasLidas;
    private static volatile long solasNs;
    private static volatile long descalcas;
    private static volatile long deZumbiDescalco;
    private static volatile boolean temTrabalho;
    private static volatile long imediatas;
    private static volatile long previstas;
    private static volatile long confirmadas;
    private static volatile long desfeitas;
    private static volatile long voltaSomaMs;
    private static volatile long voltaMaximaMs;
    private static volatile long envioSomaMs;
    private static volatile long envioMaximoMs;
    private static volatile long envios;
    private static volatile long recusadasPorAlcance;
    private static volatile long recusadasPorRitmo;
    private static final Object TETO = new Object();
    private static long tetoDesdeMs;
    private static int noTeto;
    private static volatile long ultimoTiqueMs;
    private static volatile long eventos;
    private static volatile long eventosNoServidor;
    private static volatile long semTrabalho;
    private static volatile long semOsso;
    private static volatile long relatadas;
    private static volatile long enviadas;
    private static volatile long mensagens;
    private static volatile long recebidas;
    private static volatile long recusadas;
    private static volatile long semChao;
    private static volatile long pegas;
    private static volatile long plantadas;
    private static volatile long deZumbi;
    private static volatile long limiteDoZumbi;
    private static volatile long orcamento;
    private static volatile long teto;
    private static volatile long lavadas;
    private static volatile long gravadas;
    private static volatile long sincronizadas;
    private static volatile long repostas;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static final Teto TETO_DE_ZUMBI = new Teto();
    private static final Teto TETO_DO_SERVIDOR = new Teto();
    private static volatile int tetoDeZumbi = TETO_DE_ZUMBI_POR_SEGUNDO;
    private static volatile long quadroDaTela;
    private static volatile long zumbiEventos;
    private static volatile long zumbiRemotos;
    private static volatile long zumbiDesligada;
    private static volatile long zumbiSemTrabalho;
    private static volatile long zumbiPegas;
    private static volatile long zumbiNaTela;
    private static volatile long zumbiNaTelaRemotos;
    private static volatile long zumbiTeto;
    private static volatile long zumbiOrcamento;
    private static volatile long zumbiForaDoFio;
    private static volatile long zumbiRecusadas;
    private static volatile long zumbiGuardadas;
    private static volatile long zumbiTetoNoServidor;
    private static volatile long zumbiEsperaMaximaNs;
    private static volatile long zumbiQuadrosDeEspera;
    private static volatile long jogadorRemotos;
    private static volatile long jogadorNaTela;
    private static volatile long jogadorNaTelaRemotos;
    private static volatile long jogadorTeto;
    private static volatile long jogadorRecusadas;
    private static volatile long jogadorGuardadas;
    private static volatile long jogadorEsperaMaximaNs;
    private static volatile long jogadorQuadrosDeEspera;

    private GorePegada() {
    }

    static final class Teto {
        private long desdeMs;
        private int n;

        synchronized boolean admitir(long agoraMs, int limite) {
            if (agoraMs - desdeMs >= 1000L || agoraMs < desdeMs) {
                desdeMs = agoraMs;
                n = 0;
            }
            if (n >= limite) {
                return false;
            }
            n++;
            return true;
        }

        synchronized void zerar() {
            desdeMs = 0L;
            n = 0;
        }
    }

    static final class Relato {
        int restantes;
        int ultimoPe = GorePegadaTipos.DIREITO;
        boolean conferido;
        int sola = -1;
        int roupa;
    }

    record Segurada(IsoChunk chunk, float x, float y, float z, int tipo, long desdeMs) {
    }

    static final class Lote {
        final long desdeMs;
        final List<float[]> passos = new ArrayList<>();

        Lote(long desdeMs) {
            this.desdeMs = desdeMs;
        }
    }

    static final class Ritmo {
        float fichas = BALDE;
        long ultimoMs;
        final long[] ultimoPeMs = new long[2];
        float x;
        float y;
        long posicaoMs;
        float velocidade;

        void posicao(float px, float py, long agoraMs) {
            if (posicaoMs > 0L && agoraMs > posicaoMs) {
                float v = (float) Math.hypot(px - x, py - y) / ((agoraMs - posicaoMs) / 1000.0f);
                velocidade = Math.min(VELOCIDADE_MAXIMA, Math.max(0.0f, v));
            }
            x = px;
            y = py;
            posicaoMs = agoraMs;
        }

        boolean admitir(int lado, long agoraMs) {
            if (ultimoMs > 0L && agoraMs > ultimoMs) {
                fichas = Math.min(BALDE, fichas + (agoraMs - ultimoMs) / 1000.0f * RECARGA_POR_SEGUNDO);
            }
            ultimoMs = agoraMs;
            if (fichas < 1.0f || (ultimoPeMs[lado] > 0L && agoraMs >= ultimoPeMs[lado] && agoraMs - ultimoPeMs[lado] < MESMO_PE_MS)) {
                return false;
            }
            fichas -= 1.0f;
            ultimoPeMs[lado] = agoraMs;
            return true;
        }
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static boolean ligado() {
        return ligado;
    }

    static String chaveDeTeste(String chave) {
        if (chave == null) {
            return null;
        }
        if ("pegada_ultimas".equals(chave)) {
            return GorePegadaPe.ultimas(false);
        }
        if ("pegada_ultimas_zerar".equals(chave)) {
            return GorePegadaPe.zerarUltimas(false);
        }
        if ("pegada_de_zumbi_ultimas".equals(chave)) {
            return GorePegadaPe.ultimas(true);
        }
        if ("pegada_de_zumbi_ultimas_zerar".equals(chave)) {
            return GorePegadaPe.zerarUltimas(true);
        }
        if (chave.startsWith("pegada_pouso_velocidade_")) {
            return GorePegadaPe.velocidadeDoPouso(chave.substring("pegada_pouso_velocidade_".length()));
        }
        if (chave.startsWith("pegada_pouso_chao_")) {
            return GorePegadaPe.chao(chave.substring("pegada_pouso_chao_".length()));
        }
        if ("pegada_pe_trilha".equals(chave)) {
            return GorePegadaPe.trilha();
        }
        if ("pegada_pe_trilha_zerar".equals(chave)) {
            return GorePegadaPe.zerarTrilha();
        }
        if (!chave.startsWith("pegada_de_zumbi")) {
            return null;
        }
        if ("pegada_de_zumbi".equals(chave)) {
            return resumoDeZumbi();
        }
        if ("pegada_de_zumbi_zerar".equals(chave)) {
            zerarZumbi();
            return "pegada_de_zumbi_zerada";
        }
        if ("pegada_de_zumbi_teto_padrao".equals(chave)) {
            tetoDeZumbi = TETO_DE_ZUMBI_POR_SEGUNDO;
            return "pegada_de_zumbi_teto=" + tetoDeZumbi;
        }
        if (chave.startsWith("pegada_de_zumbi_teto_")) {
            try {
                tetoDeZumbi = Math.max(0, Math.min(TETO_DE_ZUMBI_POR_SEGUNDO, Integer.parseInt(chave.substring("pegada_de_zumbi_teto_".length()))));
            } catch (NumberFormatException erro) {
                return "pegada_de_zumbi_teto=invalido";
            }
            return "pegada_de_zumbi_teto=" + tetoDeZumbi;
        }
        return null;
    }

    static String resumoDeZumbi() {
        return "zumbi_eventos=" + zumbiEventos + " zumbi_eventos_remotos=" + zumbiRemotos + " zumbi_desligada=" + zumbiDesligada + " zumbi_sem_trabalho="
                + zumbiSemTrabalho + " zumbi_pegas=" + zumbiPegas + " zumbi_na_tela=" + zumbiNaTela + " zumbi_na_tela_remotos=" + zumbiNaTelaRemotos
                + " zumbi_barradas_teto=" + zumbiTeto + " zumbi_barradas_orcamento=" + zumbiOrcamento + " zumbi_fora_do_fio=" + zumbiForaDoFio
                + " zumbi_recusadas=" + zumbiRecusadas + " zumbi_guardadas=" + zumbiGuardadas + " zumbi_teto_servidor=" + zumbiTetoNoServidor
                + " zumbi_espera_us_maxima=" + zumbiEsperaMaximaNs / 1000L + " zumbi_quadros_de_espera_maximo=" + zumbiQuadrosDeEspera
                + " zumbi_teto_por_segundo=" + tetoDeZumbi;
    }

    static void zerarZumbi() {
        zumbiEventos = 0L;
        zumbiRemotos = 0L;
        zumbiDesligada = 0L;
        zumbiSemTrabalho = 0L;
        zumbiPegas = 0L;
        zumbiNaTela = 0L;
        zumbiNaTelaRemotos = 0L;
        zumbiTeto = 0L;
        zumbiOrcamento = 0L;
        zumbiForaDoFio = 0L;
        zumbiRecusadas = 0L;
        zumbiGuardadas = 0L;
        zumbiTetoNoServidor = 0L;
        zumbiEsperaMaximaNs = 0L;
        zumbiQuadrosDeEspera = 0L;
        TETO_DE_ZUMBI.zerar();
        TETO_DO_SERVIDOR.zerar();
    }

    static int tetoDeZumbi() {
        return tetoDeZumbi;
    }

    static boolean admitirZumbi(long agoraMs) {
        return TETO_DE_ZUMBI.admitir(agoraMs, tetoDeZumbi);
    }

    static String contagem() {
        return "pegada_eventos=" + eventos + " pegada_eventos_servidor=" + eventosNoServidor + " pegada_sem_trabalho=" + semTrabalho
                + " pegada_sem_osso=" + semOsso + " pegada_relatadas=" + relatadas + " pegada_enviadas=" + enviadas + " pegada_mensagens=" + mensagens
                + " pegada_recebidas=" + recebidas + " pegada_recusadas=" + recusadas + " pegada_sem_chao=" + semChao + " pegada_pegas=" + pegas
                + " pegada_plantadas=" + plantadas + " pegada_de_zumbi=" + deZumbi + " pegada_limite_do_zumbi=" + limiteDoZumbi
                + " pegada_orcamento=" + orcamento + " pegada_teto=" + teto + " pegada_lavadas=" + lavadas + " pegada_gravadas=" + gravadas
                + " pegada_sincronizadas=" + sincronizadas + " pegada_repostas=" + repostas + " pegada_imediatas=" + imediatas + " pegada_previstas=" + previstas
                + " pegada_confirmadas=" + confirmadas + " pegada_desfeitas=" + desfeitas + " pegada_volta_ms_media="
                + (confirmadas > 0 ? voltaSomaMs / confirmadas : 0L) + " pegada_volta_ms_maxima=" + voltaMaximaMs + " pegada_envio_ms_media="
                + (envios > 0 ? envioSomaMs / envios : 0L) + " pegada_envio_ms_maximo=" + envioMaximoMs + " pegada_recusadas_alcance=" + recusadasPorAlcance
                + " pegada_recusadas_ritmo=" + recusadasPorRitmo + " pegada_seguradas=" + seguradas + " pegada_soltas=" + soltas
                + " pegada_segura_ms_media=" + (soltas > 0 ? seguraSomaMs / soltas : 0L) + " pegada_segura_ms_maxima=" + seguraMaximoMs
                + " pegada_descalcas=" + descalcas + " pegada_de_zumbi_descalco=" + deZumbiDescalco + " pegada_solas_consultadas=" + solasConsultadas
                + " pegada_solas_lidas=" + solasLidas + " pegada_solas_us=" + solasNs / 1000L + " pegada_" + resumoDeZumbi().replace(" zumbi_", " pegada_zumbi_")
                + " " + resumoDoJogador() + " " + GorePegadaPe.contagem()
                + " pegada_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " pegada_ultima_falha=" + ultimaFalha);
    }

    static String resumoDoJogador() {
        return "pegada_jogador_remotos=" + jogadorRemotos + " pegada_jogador_na_tela=" + jogadorNaTela + " pegada_jogador_na_tela_remotos="
                + jogadorNaTelaRemotos + " pegada_jogador_barradas_teto=" + jogadorTeto + " pegada_jogador_recusadas=" + jogadorRecusadas
                + " pegada_jogador_guardadas=" + jogadorGuardadas + " pegada_jogador_espera_us_maxima=" + jogadorEsperaMaximaNs / 1000L
                + " pegada_jogador_quadros_de_espera_maximo=" + jogadorQuadrosDeEspera;
    }

    static int qualPe(float alturaEsquerda, float alturaDireita, int ultimo) {
        if (Math.abs(alturaEsquerda - alturaDireita) < MESMA_ALTURA) {
            return 1 - ultimo;
        }
        return alturaEsquerda < alturaDireita ? GorePegadaTipos.ESQUERDO : GorePegadaTipos.DIREITO;
    }

    static float[] doPe(float tornozeloX, float tornozeloY, float dedosX, float dedosY, float z, int lado) {
        float vx = dedosX - tornozeloX;
        float vy = dedosY - tornozeloY;
        float n = (float) Math.hypot(vx, vy);
        if (n < 1.0e-4f) {
            return null;
        }
        return new float[] {tornozeloX + vx * CENTRO_DO_PE, tornozeloY + vy * CENTRO_DO_PE, z, vx / n, vy / n, lado};
    }

    static float compensacao(float zMarcada) {
        return (zMarcada - PZMath.fastfloor(zMarcada)) * TELA_POR_ANDAR;
    }

    static boolean dentroDoAlcance(float x, float y, float z, float qx, float qy, float qz, float velocidade) {
        float limite = Math.min(ALCANCE_MAXIMO, ALCANCE + ALCANCE_POR_VELOCIDADE * velocidade);
        return Math.hypot(x - qx, y - qy) <= limite && Math.abs(z - qz) < MESMO_ANDAR;
    }

    static boolean cabe(GorePegadaFresco.Mapa mapa, boolean zumbi, int passos) {
        if (mapa.pegadas >= ORCAMENTO || (zumbi && mapa.deZumbi >= ORCAMENTO_DE_ZUMBI)) {
            return false;
        }
        return mapa.pegadas < METADE || (passos & 1) == 0;
    }

    static void pegadaDeZumbiNoJogo(boolean valor) {
        pegadaDeZumbiNoJogo = valor;
    }

    static boolean pegadaDeZumbiNoJogo() {
        return pegadaDeZumbiNoJogo;
    }

    static int passoDaSola(GorePegadaSola.Estado e, int lado, float molhado, int material, boolean chuva, double agoraHoras, boolean zumbi) {
        if (zumbi && !pegadaDeZumbiNoJogo && GoreSangueArte.chaoDoJogo()) {
            return NADA;
        }
        boolean doJogo = zumbi && GoreSangueArte.chaoDoJogo();
        if ((!doJogo || molhado >= MOLHADO_DO_ZUMBI_NO_JOGO) && GorePegadaSola.pisou(e, lado, molhado, agoraHoras)) {
            if (zumbi) {
                e.restantes = doJogo ? PEGADAS_POR_ZUMBI_NO_JOGO : PEGADAS_POR_ZUMBI;
            }
            return PEGOU;
        }
        if (e.sola[lado] <= 0.0f) {
            return NADA;
        }
        float intensidade = GorePegadaSola.intensidade(e, lado, material, agoraHoras);
        GorePegadaSola.gastar(e, lado, material, chuva);
        int nivel = GorePegadaSola.nivel(intensidade);
        if (nivel < 0) {
            return NADA;
        }
        if (zumbi) {
            if (e.restantes <= 0) {
                return LIMITE;
            }
            e.restantes--;
        }
        e.passos++;
        return nivel;
    }

    static boolean admitir(long agoraMs) {
        synchronized (TETO) {
            if (agoraMs - tetoDesdeMs >= 1000L || agoraMs < tetoDesdeMs) {
                tetoDesdeMs = agoraMs;
                noTeto = 0;
            }
            if (noTeto >= TETO_POR_SEGUNDO) {
                return false;
            }
            noTeto++;
            return true;
        }
    }

    static long chaveDe(IsoGameCharacter quem) {
        return quem instanceof IsoZombie z ? GoreRede.chave(z) : quem instanceof IsoPlayer j ? GoreRede.chave(j) : 0L;
    }

    static boolean controla(IsoGameCharacter p) {
        if (p instanceof IsoPlayer j) {
            return j.isLocalPlayer() && !j.isDead();
        }
        return p instanceof IsoZombie z && !z.isRemoteZombie() && !z.isDead() && !z.isCrawling() && !z.isReanimatedForGrappleOnly();
    }

    public static void passo(Object o) {
        if (!ligado || !(o instanceof IsoGameCharacter p) || !GoreChave.ligado()) {
            return;
        }
        try {
            if (GameServer.server) {
                eventosNoServidor++;
                return;
            }
            if (p instanceof IsoZombie zumbiDaTela) {
                passoDoZumbi(zumbiDaTela);
                return;
            }
            if (p instanceof IsoPlayer jogadorDaTela) {
                passoDoJogador(jogadorDaTela);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean jogadorNaTela(IsoPlayer j) {
        return GameClient.client && !j.isLocalPlayer() && !j.isDead();
    }

    static void passoDoJogador(IsoPlayer j) {
        boolean manda = controla(j);
        if (!manda && !jogadorNaTela(j)) {
            return;
        }
        long t0 = System.nanoTime();
        long quadroDoEvento = quadroDaTela;
        eventos++;
        if (!manda) {
            jogadorRemotos++;
        }
        IsoGridSquare q = j.getCurrentSquare();
        if (q == null || q.getChunk() == null) {
            return;
        }
        double agoraHoras = GameTime.getInstance().getWorldAgeHours();
        boolean fresco = GorePegadaFresco.podeTerFresco(q.getChunk().floorBloodSplats, agoraHoras);
        Relato r = relato(j);
        GorePegadaSola.Estado e = estado(j);
        if (!fresco && !GorePegadaSola.suja(e) && r.restantes <= 0) {
            semTrabalho++;
            return;
        }
        passoNaTela(j, r, quadroDoEvento, t0);
    }

    static void passoNaTela(IsoGameCharacter p, Relato r, long quadroDoEvento, long t0) {
        GorePegadaPe.evento(p, quadroDoEvento, System.currentTimeMillis());
    }

    static void pisar(IsoGameCharacter p, float[] pe, long quadroDoEvento, long t0, char modo) {
        boolean zumbi = p instanceof IsoZombie;
        boolean manda = controla(p);
        boolean relata = manda && GameClient.client;
        Relato r = relato(p);
        GorePegadaSola.Estado e = estado(p);
        long agoraMs = System.currentTimeMillis();
        double agoraHoras = GameTime.getInstance().getWorldAgeHours();
        int lado = (int) pe[5];
        int direcao = GorePegadaTipos.direcao(pe[3], pe[4]);
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        IsoGridSquare sob = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(pe[0]), PZMath.fastfloor(pe[1]), PZMath.fastfloor(pe[2]));
        if (sob == null || sob.getChunk() == null) {
            semChao++;
            return;
        }
        IsoChunk c = sob.getChunk();
        boolean fresco = GorePegadaFresco.podeTerFresco(c.floorBloodSplats, agoraHoras);
        float molhado = fresco ? molhadoNoPe(celula, c, pe[0], pe[1], PZMath.fastfloor(pe[2]), agoraHoras) : 0.0f;
        int nivel = NADA;
        if (sob.isSolidFloor() && !sob.HasStairs()) {
            if (p instanceof IsoPlayer j && GorePegadaSola.lavou(e, lado, visivelDoPe(j, lado))) {
                lavadas++;
            }
            boolean usaPiso = e.sola[lado] > 0.0f;
            nivel = passoDaSola(e, lado, molhado, usaPiso ? material(sob) : GorePegadaSola.CONCRETO, usaPiso && molhaASola(sob), agoraHoras, zumbi);
        } else {
            semChao++;
        }
        if (nivel == PEGOU) {
            if (zumbi) {
                zumbiPegas++;
            } else {
                pegas++;
                if (GoreRede.autoridade() && p instanceof IsoPlayer j) {
                    sujarPe(j, e, lado, agoraMs);
                }
            }
        } else if (nivel == LIMITE) {
            limiteDoZumbi++;
        } else if (nivel >= 0) {
            plantarNaTela(p, r, e, c, nivel, lado, direcao, pe, agoraMs, agoraHoras, t0, quadroDoEvento, !manda, modo);
        }
        if (!zumbi && GoreRede.autoridade()) {
            gravarEstado(p, e);
        }
        if (relata) {
            if (fresco && molhado >= GorePegadaSola.LIMIAR_DE_PEGA) {
                r.restantes = zumbi ? PASSOS_DO_ZUMBI : PASSOS_DO_JOGADOR;
            }
            if (r.restantes > 0) {
                r.restantes--;
                relatadas++;
                enfileirar(p, lado, pe[0], pe[1], pe[2], direcao, agoraMs, p instanceof IsoZombie z && solaDoZumbi(z, r) == GorePegadaTipos.DESCALCO);
            }
        }
    }

    static boolean zumbiNaTela(IsoZombie z) {
        return GameClient.client && z.isRemoteZombie() && !z.isDead() && !z.isCrawling() && !z.isReanimatedForGrappleOnly();
    }

    static boolean semTrabalhoNaTela(boolean fresco, GorePegadaSola.Estado e) {
        return !fresco && (e.restantes <= 0 || !GorePegadaSola.suja(e));
    }

    static int papelDoZumbi(boolean servidor, boolean cliente, boolean controlado, boolean remotoNaTela) {
        if (servidor) {
            return GUARDA;
        }
        if (controlado) {
            return cliente ? NA_TELA | RELATA : NA_TELA;
        }
        return cliente && remotoNaTela ? NA_TELA : 0;
    }

    static void passoDoZumbi(IsoZombie z) {
        boolean manda = controla(z);
        int papel = papelDoZumbi(false, GameClient.client, manda, !manda && zumbiNaTela(z));
        if ((papel & NA_TELA) == 0) {
            return;
        }
        long t0 = System.nanoTime();
        long quadroDoEvento = quadroDaTela;
        zumbiEventos++;
        if (!manda) {
            zumbiRemotos++;
        }
        if (!pegadaDeZumbiNoJogo && GoreSangueArte.chaoDoJogo()) {
            zumbiDesligada++;
            return;
        }
        IsoGridSquare q = z.getCurrentSquare();
        if (q == null || q.getChunk() == null) {
            return;
        }
        double agoraHoras = GameTime.getInstance().getWorldAgeHours();
        boolean fresco = GorePegadaFresco.podeTerFresco(q.getChunk().floorBloodSplats, agoraHoras);
        GorePegadaSola.Estado e = estado(z);
        boolean relata = (papel & RELATA) != 0;
        boolean semLocal = semTrabalhoNaTela(fresco, e);
        if (semLocal && !relata) {
            zumbiSemTrabalho++;
            return;
        }
        Relato r = relato(z);
        if (semLocal && r.restantes <= 0) {
            zumbiSemTrabalho++;
            return;
        }
        passoNaTela(z, r, quadroDoEvento, t0);
    }

    static void plantarNaTela(IsoGameCharacter p, Relato r, GorePegadaSola.Estado e, IsoChunk c, int nivel, int lado, int direcao, float[] pe,
                              long agoraMs, double agoraHoras, long t0, long quadroDoEvento, boolean remoto, char modo) {
        boolean zumbi = p instanceof IsoZombie;
        GorePegadaFresco.Mapa mapa = GorePegadaFresco.mapa(c, c.floorBloodSplats, agoraHoras, agoraMs);
        if (!cabe(mapa, zumbi, e.passos)) {
            if (zumbi) {
                zumbiOrcamento++;
            }
            orcamento++;
            return;
        }
        if (Thread.currentThread() != GameWindow.gameThread) {
            if (zumbi) {
                zumbiForaDoFio++;
            }
            return;
        }
        if (zumbi ? !admitirZumbi(agoraMs) : !admitir(agoraMs)) {
            if (zumbi) {
                zumbiTeto++;
            } else {
                jogadorTeto++;
            }
            teto++;
            return;
        }
        if (p instanceof IsoZombie z) {
            e.descalco = solaDoZumbi(z, r) == GorePegadaTipos.DESCALCO;
        }
        IsoChunk alvo = pedacoDaMarca(c, pe[0], pe[1], pe[2]);
        float[] lugar = lugarDaPegada(p, e, alvo.wx, alvo.wy, nivel, lado, direcao, pe[0], pe[1], pe[2], zumbi);
        if (lugar == null) {
            semChao++;
            return;
        }
        int tipo = (int) lugar[3];
        if (!GoreGuarda.plantar(alvo, lugar[0], lugar[1], lugar[2], tipo) || !entrouNaLista(alvo, tipo, lugar[0], lugar[1])) {
            if (zumbi) {
                zumbiRecusadas++;
            } else {
                jogadorRecusadas++;
            }
            return;
        }
        long esperaNs = System.nanoTime() - t0;
        long quadros = quadroDaTela - quadroDoEvento;
        GorePegadaPe.registrar(p, zumbi, quadroDoEvento, quadroDaTela, lado, pe, lugar, modo);
        GorePegadaFresco.plantou(alvo, zumbi, false);
        if (zumbi) {
            zumbiEsperaMaximaNs = Math.max(zumbiEsperaMaximaNs, esperaNs);
            zumbiQuadrosDeEspera = Math.max(zumbiQuadrosDeEspera, quadros);
            zumbiNaTela++;
            if (remoto) {
                zumbiNaTelaRemotos++;
            }
        } else {
            jogadorEsperaMaximaNs = Math.max(jogadorEsperaMaximaNs, esperaNs);
            jogadorQuadrosDeEspera = Math.max(jogadorQuadrosDeEspera, quadros);
            jogadorNaTela++;
            if (remoto) {
                jogadorNaTelaRemotos++;
            }
        }
        if (!GameClient.client) {
            plantadas++;
            if (zumbi) {
                deZumbi++;
            }
        }
        if (GorePegadaTipos.sola(tipo) == GorePegadaTipos.DESCALCO) {
            descalcas++;
            if (zumbi) {
                deZumbiDescalco++;
            }
        }
    }

    static boolean entrouNaLista(IsoChunk c, int tipo, float x, float y) {
        int n = c.floorBloodSplats.size();
        IsoFloorBloodSplat m = n > 0 ? c.floorBloodSplats.get(n - 1) : null;
        return m != null && m.type == tipo && Math.abs(m.x - (x - c.wx * 8)) < 1.0e-3f && Math.abs(m.y - (y - c.wy * 8)) < 1.0e-3f;
    }

    static Relato relato(IsoGameCharacter p) {
        synchronized (RELATOS) {
            Relato r = RELATOS.get(p);
            if (r == null) {
                r = new Relato();
                RELATOS.put(p, r);
            }
            if (!r.conferido && p instanceof IsoPlayer j) {
                r.conferido = true;
                if (Math.max(visivelDoPe(j, 0), visivelDoPe(j, 1)) >= GorePegadaSola.VISIVEL_MINIMO) {
                    r.restantes = PASSOS_DO_JOGADOR;
                }
            }
            return r;
        }
    }

    static int[] indices(SkinningData dados) {
        if (dados == null) {
            return null;
        }
        synchronized (INDICES) {
            int[] i = INDICES.get(dados);
            if (i == null) {
                i = new int[OSSOS.length];
                for (int k = 0; k < OSSOS.length; k++) {
                    SkinningBone osso = dados.getBone(OSSOS[k]);
                    i[k] = osso == null ? -1 : osso.index;
                }
                INDICES.put(dados, i);
            }
            for (int k : i) {
                if (k < 0) {
                    return null;
                }
            }
            return i;
        }
    }

    static void acompanharJogadores(long agoraMs) {
        if (GameClient.client) {
            List<?> todos = GoreJogo.jogadoresDoCliente(GameClient.instance);
            for (int k = 0; todos != null && k < todos.size(); k++) {
                acompanharSeSujo(todos.get(k) instanceof IsoPlayer jogador ? jogador : null, agoraMs);
            }
        } else {
            acompanharSeSujo(IsoPlayer.getInstance(), agoraMs);
        }
    }

    static void acompanharSeSujo(IsoPlayer j, long agoraMs) {
        if (j == null || j.isDead() || !j.hasActiveModel()) {
            return;
        }
        IsoGridSquare q = j.getCurrentSquare();
        if (q == null || q.getChunk() == null) {
            return;
        }
        boolean fresco = GorePegadaFresco.podeTerFresco(q.getChunk().floorBloodSplats, GameTime.getInstance().getWorldAgeHours());
        if (!fresco && !GorePegadaSola.suja(estado(j)) && relato(j).restantes <= 0) {
            return;
        }
        GorePegadaPe.acompanhar(j, agoraMs);
    }

    static boolean aindaSuja(IsoGameCharacter p) {
        GorePegadaSola.Estado e = estado(p);
        return GorePegadaSola.suja(e) && (!(p instanceof IsoZombie) || e.restantes > 0);
    }

    static float[] ossos(IsoGameCharacter p) {
        float[] m = new float[12];
        return ossos(p, m) ? m : null;
    }

    static boolean ossos(IsoGameCharacter p, float[] m) {
        AnimationPlayer ap = p.getAnimationPlayer();
        if (ap == null || !ap.isReady() || !p.hasActiveModel()) {
            return false;
        }
        int[] i = indices(ap.getSkinningData());
        if (i == null || i[3] >= ap.getModelTransformsCount()) {
            return false;
        }
        Vector3 v = VETOR.get();
        for (int k = 0; k < 4; k++) {
            Model.boneToWorldCoords(p, i[k], v);
            m[k * 3] = v.x;
            m[k * 3 + 1] = v.y;
            m[k * 3 + 2] = v.z;
        }
        return true;
    }

    static float[] lerPe(IsoGameCharacter p, Relato r) {
        float[] m = ossos(p);
        if (m == null) {
            return null;
        }
        int lado = qualPe(Math.min(m[2], m[5]), Math.min(m[8], m[11]), r.ultimoPe);
        r.ultimoPe = lado;
        int b = lado * 6;
        float chao = PZMath.fastfloor(p.getZ());
        if (Math.min(m[b + 2], m[b + 5]) - chao > PE_NO_AR) {
            return null;
        }
        return doPe(m[b], m[b + 1], m[b + 3], m[b + 4], chao, lado);
    }

    static float molhadoNoPonto(float x, float y, float z, double agoraHoras, long agoraMs) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        IsoGridSquare sob = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(x), PZMath.fastfloor(y), PZMath.fastfloor(z));
        if (sob == null || sob.getChunk() == null) {
            return 0.0f;
        }
        return molhadoNoPe(celula, sob.getChunk(), x, y, PZMath.fastfloor(z), agoraHoras);
    }

    static float molhadoNoPe(IsoCell celula, IsoChunk c, float x, float y, int nivel, double agoraHoras) {
        float lx = x - c.wx * 8;
        float ly = y - c.wy * 8;
        float soma = GorePegadaFresco.molhadoEm(c.floorBloodSplats, lx, ly, nivel, agoraHoras);
        if (celula == null || (lx >= BORDA_DO_PEDACO && ly >= BORDA_DO_PEDACO && lx <= 8.0f - BORDA_DO_PEDACO && ly <= 8.0f - BORDA_DO_PEDACO)) {
            return soma;
        }
        IsoChunk v1 = null;
        IsoChunk v2 = null;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                IsoGridSquare q = celula.getGridSquare(PZMath.fastfloor(x + dx * BORDA_DO_PEDACO), PZMath.fastfloor(y + dy * BORDA_DO_PEDACO), nivel);
                IsoChunk v = q == null ? null : q.getChunk();
                if (v == null || v == c || v == v1 || v == v2) {
                    continue;
                }
                soma += GorePegadaFresco.molhadoEm(v.floorBloodSplats, x - v.wx * 8, y - v.wy * 8, nivel, agoraHoras);
                if (v1 == null) {
                    v1 = v;
                } else if (v2 == null) {
                    v2 = v;
                }
            }
        }
        return soma;
    }

    static void enfileirar(IsoGameCharacter p, int lado, float x, float y, float z, int direcao, long agoraMs, boolean descalco) {
        IsoPlayer remetente = p instanceof IsoPlayer j ? j : IsoPlayer.getInstance();
        if (remetente == null) {
            return;
        }
        boolean zumbi = p instanceof IsoZombie;
        float id = p instanceof IsoZombie zz ? zz.getOnlineID() : 0.0f;
        synchronized (LOTES) {
            Lote l = LOTES.get(remetente);
            if (l == null) {
                l = new Lote(agoraMs);
                LOTES.put(remetente, l);
            }
            l.passos.add(new float[] {zumbi ? 1.0f : 0.0f, id, lado, x, y, z, direcao, zumbi && descalco ? 1.0f : 0.0f});
            temTrabalho = true;
            if (l.passos.size() >= LOTE_MAXIMO) {
                LOTES.remove(remetente);
                enviar(remetente, l);
            }
        }
    }

    static void enviarProntos(long agoraMs) {
        enviarProntos(agoraMs, JANELA_MS);
    }

    static void enviarProntos(long agoraMs, long janelaMs) {
        List<IsoPlayer> quem = null;
        List<Lote> prontos = null;
        synchronized (LOTES) {
            Iterator<Map.Entry<IsoPlayer, Lote>> it = LOTES.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<IsoPlayer, Lote> e = it.next();
                if (agoraMs - e.getValue().desdeMs >= janelaMs || agoraMs < e.getValue().desdeMs) {
                    if (prontos == null) {
                        prontos = new ArrayList<>();
                        quem = new ArrayList<>();
                    }
                    quem.add(e.getKey());
                    prontos.add(e.getValue());
                    it.remove();
                }
            }
        }
        for (int i = 0; prontos != null && i < prontos.size(); i++) {
            long espera = Math.max(0L, agoraMs - prontos.get(i).desdeMs);
            envios++;
            envioSomaMs += espera;
            envioMaximoMs = Math.max(envioMaximoMs, espera);
            enviar(quem.get(i), prontos.get(i));
        }
    }

    static void enviar(IsoPlayer remetente, Lote l) {
        KahluaTable t = LuaManager.platform.newTable();
        int n = Math.min(LOTE_MAXIMO, l.passos.size());
        t.rawset("n", (double) n);
        for (int i = 0; i < n; i++) {
            float[] p = l.passos.get(i);
            t.rawset("k" + i, (double) p[0]);
            t.rawset("i" + i, (double) p[1]);
            t.rawset("p" + i, (double) p[2]);
            t.rawset("x" + i, (double) p[3]);
            t.rawset("y" + i, (double) p[4]);
            t.rawset("z" + i, (double) p[5]);
            t.rawset("d" + i, (double) p[6]);
            if (p[7] != 0.0f) {
                t.rawset("s" + i, (double) p[7]);
            }
        }
        GoreRede.pedirAoServidor(remetente, PEDIDO, t);
        enviadas += n;
        mensagens++;
    }

    public static boolean doCliente(Object jogador, Object pedido) {
        try {
            if (!GameServer.server || !ligado || !(pedido instanceof KahluaTable a) || !(jogador instanceof IsoPlayer remetente)) {
                return false;
            }
            Integer n = GoreRede.inteiro(a, "n", 1, LOTE_MAXIMO);
            if (n == null) {
                recusadas++;
                return GoreRede.invalido("pegada_campo");
            }
            long agoraMs = System.currentTimeMillis();
            int aceitas = 0;
            for (int i = 0; i < n; i++) {
                IsoGameCharacter quem = quemDoPasso(a, i, remetente);
                Integer lado = GoreRede.inteiro(a, "p" + i, 0, 1);
                Integer direcao = GoreRede.inteiro(a, "d" + i, 0, GorePegadaTipos.DIRECOES - 1);
                if (quem == null || lado == null || direcao == null) {
                    recusadas++;
                    continue;
                }
                Float x = GoreRede.numero(a, "x" + i, quem.getX() - ALCANCE_MAXIMO, quem.getX() + ALCANCE_MAXIMO);
                Float y = GoreRede.numero(a, "y" + i, quem.getY() - ALCANCE_MAXIMO, quem.getY() + ALCANCE_MAXIMO);
                Float z = GoreRede.numero(a, "z" + i, quem.getZ() - MESMO_ANDAR - 1.0f, quem.getZ() + MESMO_ANDAR);
                if (x == null || y == null || z == null) {
                    recusadas++;
                    continue;
                }
                Ritmo r = ritmo(quem, agoraMs);
                if (!dentroDoAlcance(x, y, z, quem.getX(), quem.getY(), quem.getZ(), r.velocidade)) {
                    recusadas++;
                    recusadasPorAlcance++;
                    continue;
                }
                if (!r.admitir(lado, agoraMs)) {
                    recusadas++;
                    recusadasPorRitmo++;
                    continue;
                }
                recebidas++;
                if (quem instanceof IsoZombie) {
                    Integer sola = GoreRede.inteiro(a, "s" + i, 0, 1, 0);
                    estado(quem).descalco = sola != null && sola == 1;
                }
                if (noServidor(quem, lado, x, y, z, direcao, agoraMs, quem instanceof IsoZombie)) {
                    aceitas++;
                }
            }
            return aceitas > 0;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static IsoGameCharacter quemDoPasso(KahluaTable a, int i, IsoPlayer remetente) {
        Integer k = GoreRede.inteiro(a, "k" + i, 0, 1);
        if (k == null) {
            return null;
        }
        if (k == 0) {
            return remetente;
        }
        Integer id = GoreRede.inteiro(a, "i" + i, 0, Short.MAX_VALUE);
        IsoZombie z = id == null ? null : ServerMap.instance.zombieMap.get((short) (int) id);
        if (z == null || z.isDead() || Math.hypot(z.getX() - remetente.getX(), z.getY() - remetente.getY()) > ZUMBI_LONGE) {
            return null;
        }
        return z;
    }

    static Ritmo ritmo(IsoGameCharacter quem, long agoraMs) {
        synchronized (RITMOS) {
            Ritmo r = RITMOS.get(quem);
            if (r == null) {
                r = new Ritmo();
                RITMOS.put(quem, r);
            }
            r.posicao(quem.getX(), quem.getY(), agoraMs);
            return r;
        }
    }

    static boolean noServidor(IsoGameCharacter quem, int lado, float x, float y, float z, int direcao, long agoraMs, boolean zumbi) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        IsoGridSquare sob = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(x), PZMath.fastfloor(y), PZMath.fastfloor(z));
        if (sob == null || sob.getChunk() == null || !sob.isSolidFloor() || sob.HasStairs()) {
            semChao++;
            return false;
        }
        GorePegadaSola.Estado e = estado(quem);
        double agoraHoras = GameTime.getInstance().getWorldAgeHours();
        if (quem instanceof IsoPlayer j && !reporPendente(j, e) && GorePegadaSola.lavou(e, lado, visivelDoPe(j, lado))) {
            lavadas++;
            gravarEstado(quem, e);
        }
        IsoChunk c = sob.getChunk();
        GorePegadaFresco.Mapa mapa = GorePegadaFresco.mapa(c, c.floorBloodSplats, agoraHoras, agoraMs);
        float molhado = molhadoNoPe(celula, c, x, y, PZMath.fastfloor(z), agoraHoras);
        int material = material(sob);
        int nivel = passoDaSola(e, lado, molhado, material, molhaASola(sob), agoraHoras, zumbi);
        if (nivel == PEGOU) {
            pegas++;
            if (quem instanceof IsoPlayer j) {
                sujarPe(j, e, lado, agoraMs);
            }
            gravarEstado(quem, e);
            return true;
        }
        gravarEstado(quem, e);
        if (nivel == LIMITE) {
            limiteDoZumbi++;
            return false;
        }
        if (nivel < 0) {
            return false;
        }
        if (!cabe(mapa, zumbi, e.passos)) {
            orcamento++;
            return false;
        }
        if (zumbi ? !TETO_DO_SERVIDOR.admitir(agoraMs, TETO_DE_ZUMBI_NO_SERVIDOR) : !admitir(agoraMs)) {
            teto++;
            if (zumbi) {
                zumbiTetoNoServidor++;
            }
            return false;
        }
        IsoChunk alvo = pedacoDaMarca(c, x, y, z);
        float[] lugar = lugarDaPegada(quem, e, alvo.wx, alvo.wy, nivel, lado, direcao, x, y, z, zumbi);
        if (lugar == null) {
            semChao++;
            return false;
        }
        if (zumbi || GameServer.server) {
            if (!GoreGuarda.plantar(alvo, lugar[0], lugar[1], lugar[2], (int) lugar[3])) {
                semChao++;
                return false;
            }
            if (zumbi) {
                zumbiGuardadas++;
            } else {
                jogadorGuardadas++;
            }
        } else if (naHora(zumbi)) {
            if (segura()) {
                segurar(alvo, lugar, agoraMs);
            } else {
                GoreCorChao.abrirVaga(alvo, lugar[0], lugar[1], lugar[2]);
                alvo.addBloodSplat(lugar[0], lugar[1], lugar[2], (int) lugar[3]);
                gravadas++;
            }
            imediatas++;
        } else {
            GRAVACAO.somar(alvo, new GoreManchas.Camada(lugar[0], lugar[1], lugar[2], (int) lugar[3]), agoraMs);
            temTrabalho = true;
        }
        GorePegadaFresco.plantou(alvo, zumbi, false);
        plantadas++;
        if (zumbi) {
            deZumbi++;
        }
        if (GorePegadaTipos.sola((int) lugar[3]) == GorePegadaTipos.DESCALCO) {
            descalcas++;
            if (zumbi) {
                deZumbiDescalco++;
            }
        }
        return true;
    }

    static boolean segura() {
        return GameServer.server && SEGURA_MS > 0L;
    }

    static boolean venceu(long desdeMs, long agoraMs, long esperaMs) {
        return agoraMs - desdeMs >= esperaMs || agoraMs < desdeMs;
    }

    static void segurar(IsoChunk c, float[] lugar, long agoraMs) {
        synchronized (SEGURADAS) {
            if (SEGURADAS.size() >= SEGURADAS_MAXIMAS) {
                gravarSegurada(SEGURADAS.pollFirst(), agoraMs);
            }
            SEGURADAS.addLast(new Segurada(c, lugar[0], lugar[1], lugar[2], (int) lugar[3], agoraMs));
            temSeguradas = true;
        }
        seguradas++;
    }

    static void soltar(long agoraMs) {
        synchronized (SEGURADAS) {
            while (!SEGURADAS.isEmpty() && venceu(SEGURADAS.peekFirst().desdeMs(), agoraMs, SEGURA_MS)) {
                gravarSegurada(SEGURADAS.pollFirst(), agoraMs);
            }
            temSeguradas = !SEGURADAS.isEmpty();
        }
    }

    static void gravarSegurada(Segurada s, long agoraMs) {
        GoreCorChao.abrirVaga(s.chunk(), s.x(), s.y(), s.z());
        s.chunk().addBloodSplat(s.x(), s.y(), s.z(), s.tipo());
        gravadas++;
        soltas++;
        long espera = Math.max(0L, agoraMs - s.desdeMs());
        seguraSomaMs += espera;
        seguraMaximoMs = Math.max(seguraMaximoMs, espera);
    }

    static boolean temSapato(List<ItemVisual> roupas) {
        for (int i = 0; roupas != null && i < roupas.size(); i++) {
            ItemVisual v = roupas.get(i);
            Item item = v == null ? null : v.getScriptItem();
            if (item != null && item.isBodyLocation(ItemBodyLocation.SHOES)) {
                return true;
            }
        }
        return false;
    }

    static int assinaturaDaRoupa(int traje, int pecas) {
        return traje * 31 + pecas;
    }

    static boolean refazerSola(Relato r, int assinatura) {
        return r.sola < 0 || r.roupa != assinatura;
    }

    static int solaDoZumbi(IsoZombie z, Relato r) {
        if (!descalcoDeZumbi) {
            return GorePegadaTipos.SAPATO;
        }
        boolean medindo = GoreTempo.medir;
        long t0 = medindo ? System.nanoTime() : 0L;
        solasConsultadas++;
        int sola;
        if (z.isUsingWornItems()) {
            sola = z.getWornItem(ItemBodyLocation.SHOES) != null ? GorePegadaTipos.SAPATO : GorePegadaTipos.DESCALCO;
        } else {
            ItemVisuals roupas = z.getItemVisuals();
            int assinatura = assinaturaDaRoupa(z.getPersistentOutfitID(), roupas == null ? -1 : roupas.size());
            if (refazerSola(r, assinatura)) {
                r.sola = temSapato(roupas) ? GorePegadaTipos.SAPATO : GorePegadaTipos.DESCALCO;
                r.roupa = assinatura;
                solasLidas++;
            }
            sola = r.sola;
        }
        if (medindo) {
            solasNs += System.nanoTime() - t0;
        }
        return sola;
    }

    public static String zumbiDescalco(boolean valor) {
        descalcoDeZumbi = valor;
        return valor ? "zumbi_pela_roupa" : "zumbi_sempre_calcado";
    }

    static boolean naHora(boolean zumbi) {
        return !zumbi && (GameServer.server || Thread.currentThread() == GameWindow.gameThread);
    }

    static float[] lugarDaPegada(IsoGameCharacter quem, GorePegadaSola.Estado e, int wx, int wy, int nivel, int lado, int direcao, float x,
                                 float y, float z, boolean zumbi) {
        long semente = GoreSemente.misturar(chaveDe(quem), CANAL, e.passos, lado, direcao);
        int variante = GorePegadaSola.variante(nivel, GoreSemente.uniforme(semente, CANAL));
        int espessura = GorePegadaSola.espessura(nivel, GoreSemente.uniforme(semente, CANAL + 1));
        int sola = zumbi ? (e.descalco ? GorePegadaTipos.DESCALCO : GorePegadaTipos.SAPATO)
                : !(quem instanceof IsoPlayer j2) || j2.getWornItem(ItemBodyLocation.SHOES) != null ? GorePegadaTipos.SAPATO : GorePegadaTipos.DESCALCO;
        int tipo = GorePegadaTipos.tipo(sola, lado, variante, direcao);
        float zMarcada = GoreCorChao.marcarNova(PZMath.fastfloor(z));
        float desloca = compensacao(zMarcada);
        return new float[] {celulaMaisPerto(wx, x + desloca), celulaMaisPerto(wy, y + desloca), zMarcada, tipo};
    }

    static int pedacoDoEixo(float v, float z) {
        return Math.floorDiv(PZMath.fastfloor(v + compensacao(GoreCorChao.zDaMarcaNovaSeLigada(PZMath.fastfloor(z)))), 8);
    }

    static IsoChunk pedacoDaMarca(IsoChunk c, float x, float y, float z) {
        int wx = pedacoDoEixo(x, z);
        int wy = pedacoDoEixo(y, z);
        if (c == null || wx == c.wx && wy == c.wy) {
            return c;
        }
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        IsoChunk outro = celula == null ? null : celula.getChunkForGridSquare(wx * 8, wy * 8, PZMath.fastfloor(z));
        return outro != null ? outro : c;
    }

    static float celulaMaisPerto(int w, float v) {
        int c = Math.max(1, Math.min(254, PZMath.fastfloor((v - w * 8) / GoreManchas.PASSO_GRAVADO)));
        return w * 8 + (c + 0.5f) * GoreManchas.PASSO_GRAVADO;
    }

    static boolean mesmaPegada(IsoFloorBloodSplat prevista, IsoFloorBloodSplat outra, int lado) {
        return outra != null && outra != prevista && GorePegadaTipos.ehPegada(outra.type) && GorePegadaTipos.pe(outra.type) == lado
                && PZMath.fastfloor(outra.z) == PZMath.fastfloor(prevista.z) && Math.abs(outra.x - prevista.x) <= MESMA_PEGADA
                && Math.abs(outra.y - prevista.y) <= MESMA_PEGADA;
    }

    static int[] acharPrevista(java.util.function.IntFunction<IsoFloorBloodSplat> lista, int tamanho, IsoFloorBloodSplat prevista, int lado,
                               java.util.function.Predicate<IsoFloorBloodSplat> outraPrevista) {
        int confirmada = -1;
        for (int i = tamanho - 1, vistos = 0; i >= 0 && vistos < VARREDURA; i--, vistos++) {
            IsoFloorBloodSplat m = lista.apply(i);
            if (m == prevista) {
                return new int[] {i, confirmada};
            }
            if (confirmada < 0 && mesmaPegada(prevista, m, lado) && !outraPrevista.test(m)) {
                confirmada = i;
            }
        }
        return new int[] {-1, confirmada};
    }

    public static void quadro() {
        quadroDaTela++;
        if (!ligado || !GoreChave.ligado()) {
            return;
        }
        try {
            if (quadroDaTela % ACOMPANHA_A_CADA_QUADROS == 0L) {
                acompanharJogadores(System.currentTimeMillis());
            }
            GorePegadaPe.quadro(quadroDaTela);
        } catch (Throwable erro) {
            falhar(erro);
        }
        if (!temTrabalho) {
            return;
        }
        long agora = System.currentTimeMillis();
        try {
            boolean resta = false;
            if (GameClient.client) {
                enviarProntos(agora, 0L);
            } else if (GoreRede.autoridade()) {
                GRAVACAO.gravar(agora, JANELA_MS, false, GorePegada::gravar);
                resta = GRAVACAO.pendentes() > 0;
            }
            temTrabalho = resta;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static GorePegadaSola.Estado estado(IsoGameCharacter quem) {
        Object dono = quem;
        KahluaTable dados = null;
        if (quem instanceof IsoPlayer j) {
            InventoryItem sapato = j.getWornItem(ItemBodyLocation.SHOES);
            dono = sapato != null ? sapato : j;
            dados = sapato != null ? sapato.getModData() : j.getModData();
        }
        synchronized (ESTADOS) {
            GorePegadaSola.Estado e = ESTADOS.get(dono);
            if (e == null) {
                e = new GorePegadaSola.Estado();
                GorePegadaSola.ler(dados, e);
                ESTADOS.put(dono, e);
            }
            return e;
        }
    }

    static void gravarEstado(IsoGameCharacter quem, GorePegadaSola.Estado e) {
        if (!(quem instanceof IsoPlayer j)) {
            return;
        }
        InventoryItem sapato = j.getWornItem(ItemBodyLocation.SHOES);
        GorePegadaSola.gravar(sapato != null ? sapato.getModData() : j.getModData(), e);
    }

    static float visivelDoPe(IsoPlayer j, int lado) {
        InventoryItem sapato = j.getWornItem(ItemBodyLocation.SHOES);
        if (sapato != null) {
            ItemVisual v = sapato.getVisual();
            return v == null ? 0.0f : v.getBlood(PARTE[lado]);
        }
        HumanVisual h = j.getHumanVisual();
        return h == null ? 0.0f : h.getBlood(PARTE[lado]);
    }

    static void sujarPe(IsoPlayer j, GorePegadaSola.Estado e, int lado, long agoraMs) {
        if (!GoreSangue.sangueLigado()) {
            return;
        }
        boolean muda = GoreSangueNaRoupa.muda(j, PARTE[lado]);
        if (muda) {
            j.addBlood(PARTE[lado], false, false, false);
        }
        e.visto[lado] = visivelDoPe(j, lado);
        if (muda && GameServer.server) {
            synchronized (SINCRONIA) {
                long[] s = SINCRONIA.get(j);
                if (s == null) {
                    s = new long[3];
                    SINCRONIA.put(j, s);
                }
                s[1] = s[2] == idDoSapato(j) ? s[1] : 0L;
                s[2] = idDoSapato(j);
                s[1] |= 1L << lado;
            }
        }
    }

    static long idDoSapato(IsoPlayer j) {
        InventoryItem sapato = j.getWornItem(ItemBodyLocation.SHOES);
        return sapato == null ? 0L : sapato.getID();
    }

    static boolean reporPendente(IsoPlayer j, GorePegadaSola.Estado e) {
        long[] s = SINCRONIA.get(j);
        if (s == null || s[1] == 0L || s[2] != idDoSapato(j)) {
            return false;
        }
        for (int lado = 0; lado < 2; lado++) {
            if ((s[1] & 1L << lado) != 0L && visivelDoPe(j, lado) < e.visto[lado]) {
                InventoryItem sapato = j.getWornItem(ItemBodyLocation.SHOES);
                if (sapato != null && sapato.getVisual() != null) {
                    sapato.getVisual().setBlood(PARTE[lado], e.visto[lado]);
                } else if (sapato == null && j.getHumanVisual() != null) {
                    j.getHumanVisual().setBlood(PARTE[lado], e.visto[lado]);
                }
                repostas++;
            }
        }
        return true;
    }

    static void sincronizar(long agoraMs) {
        synchronized (SINCRONIA) {
            Iterator<Map.Entry<IsoPlayer, long[]>> it = SINCRONIA.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<IsoPlayer, long[]> e = it.next();
                long[] s = e.getValue();
                if (s[1] != 0L && (agoraMs - s[0] >= SINCRONIZAR_A_CADA_MS || agoraMs < s[0])) {
                    reporPendente(e.getKey(), estado(e.getKey()));
                    e.getKey().syncVisuals();
                    s[0] = agoraMs;
                    s[1] = 0L;
                    sincronizadas++;
                } else if (s[1] == 0L && agoraMs - s[0] > 4L * SINCRONIZAR_A_CADA_MS) {
                    it.remove();
                }
            }
        }
    }

    static int material(IsoGridSquare sob) {
        if (sob.getPuddlesInGround() > POCA_MINIMA) {
            return GorePegadaSola.AGUA;
        }
        String nome = null;
        for (int i = 0; i < sob.getObjects().size(); i++) {
            IsoObject o = sob.getObjects().get(i);
            if (o == null || o instanceof IsoWorldInventoryObject) {
                continue;
            }
            PropertyContainer pc = o.getProperties();
            if (pc != null && pc.has(IsoPropertyType.FOOTSTEP_MATERIAL)) {
                nome = pc.get(IsoPropertyType.FOOTSTEP_MATERIAL);
            }
        }
        return GorePegadaSola.material(nome);
    }

    static boolean molhaASola(IsoGridSquare sob) {
        if (!sob.isOutside()) {
            return false;
        }
        ClimateManager clima = ClimateManager.getInstance();
        return clima != null && clima.getRainIntensity() > CHUVA_MINIMA;
    }

    static void gravar(IsoChunk chunk, List<GoreManchas.Camada> camadas, long janelaMs) {
        for (GoreManchas.Camada c : camadas) {
            GoreCorChao.abrirVaga(chunk, c.x(), c.y(), c.z());
            chunk.addBloodSplat(c.x(), c.y(), c.z(), c.tipo());
            gravadas++;
        }
    }

    public static void tique() {
        if (!ligado || !GoreChave.ligado()) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (temSeguradas) {
            try {
                soltar(agora);
            } catch (Throwable erro) {
                falhar(erro);
            }
        }
        if (agora - ultimoTiqueMs < JANELA_MS / 3L && agora >= ultimoTiqueMs) {
            return;
        }
        ultimoTiqueMs = agora;
        try {
            if (GameClient.client) {
                enviarProntos(agora);
            }
            if (GoreRede.autoridade()) {
                GRAVACAO.gravar(agora, JANELA_MS, false, GorePegada::gravar);
            }
            if (GameServer.server) {
                sincronizar(agora);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void esquecerTudo() {
        RELATOS.clear();
        RITMOS.clear();
        ESTADOS.clear();
        GorePegadaPe.esquecerTudo();
        synchronized (SEGURADAS) {
            SEGURADAS.clear();
            temSeguradas = false;
        }
        temTrabalho = false;
        synchronized (LOTES) {
            LOTES.clear();
        }
        GorePegadaFresco.esquecerTudo();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
