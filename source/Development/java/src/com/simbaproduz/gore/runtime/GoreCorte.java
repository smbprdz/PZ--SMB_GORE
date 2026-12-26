package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.lwjgl.util.vector.Matrix4f;
import se.krka.kahlua.vm.KahluaTable;
import zombie.GameTime;
import zombie.Lua.LuaManager;
import zombie.characters.AttachedItems.AttachedItem;
import zombie.characters.AttachedItems.AttachedItems;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.characters.SurvivorDesc;
import zombie.characters.WornItems.WornItems;
import zombie.characterTextures.BloodBodyPartType;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;
import zombie.inventory.ItemContainer;
import zombie.inventory.types.HandWeapon;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.id.ObjectIDType;
import zombie.network.packets.hit.PlayerHit;
import zombie.network.packets.hit.PlayerHitZombiePacket;
import zombie.network.PacketTypes.PacketType;
import zombie.network.packets.INetworkPacket;
import zombie.network.packets.hit.VehicleHit;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ItemBodyLocation;
import zombie.vehicles.BaseVehicle;

public final class GoreCorte {
    static final String PREFIXO = "SMBGORE_Coto_";
    static final String CHAVE_VOO = "SMBGORE_voo";
    static final String MODULO = "SMBGORE";
    static final String AVISO = "corte";
    static final float CADAVER_RECENTE_HORAS = 0.1f;
    static final String[] CORTES = {"pescoco", "punho_E", "punho_D", "cotovelo_E", "cotovelo_D", "tornozelo_E",
        "tornozelo_D", "joelho_E", "joelho_D"};
    static final Map<String, String> RAMO = Map.of("pescoco", "Bip01_Head", "punho_E", "Bip01_L_Hand", "punho_D",
            "Bip01_R_Hand", "cotovelo_E", "Bip01_L_Forearm", "cotovelo_D", "Bip01_R_Forearm", "tornozelo_E", "Bip01_L_Foot",
            "tornozelo_D", "Bip01_R_Foot", "joelho_E", "Bip01_L_Calf", "joelho_D", "Bip01_R_Calf", GorePartes.CINTURA, "Bip01_Pelvis");
    static final Map<String, String> ACIMA = Map.of("punho_E", "cotovelo_E", "punho_D", "cotovelo_D", "tornozelo_E",
            "joelho_E", "tornozelo_D", "joelho_D");
    static final Map<String, Set<String>> ROUPAS = Map.of(
            "pescoco", Set.of("base:hat", "base:fullhat", "base:eyes", "base:maskeyes", "base:mask", "base:maskfull",
                    "base:ears", "base:eartop", "base:nose", "base:lefteye", "base:righteye", "base:fullsuithead",
                    "base:fullsuitheadscba", "base:makeup_eyes", "base:makeup_eyesshadow", "base:makeup_fullface", "base:makeup_lips"),
            "punho_E", Set.of("base:leftwrist", "base:left_ringfinger", "base:left_middlefinger", "base:handsleft"),
            "punho_D", Set.of("base:rightwrist", "base:right_ringfinger", "base:right_middlefinger", "base:handsright"),
            "cotovelo_E", Set.of("base:leftwrist", "base:left_ringfinger", "base:left_middlefinger", "base:handsleft",
                    "base:forearm_left", "base:elbow_left"),
            "cotovelo_D", Set.of("base:rightwrist", "base:right_ringfinger", "base:right_middlefinger", "base:handsright",
                    "base:forearm_right", "base:elbow_right"),
            "tornozelo_E", Set.of("base:gaiter_left"),
            "tornozelo_D", Set.of("base:gaiter_right"),
            "joelho_E", Set.of("base:knee_left", "base:calf_left", "base:calf_left_texture", "base:gaiter_left"),
            "joelho_D", Set.of("base:knee_right", "base:calf_right", "base:calf_right_texture", "base:gaiter_right"),
            GorePartes.CINTURA, Set.of("base:shoes", "base:socks", "base:knee_left", "base:knee_right", "base:calf_left", "base:calf_right",
                    "base:calf_left_texture", "base:calf_right_texture", "base:gaiter_left", "base:gaiter_right", "base:thigh_left",
                    "base:thigh_right", "base:ankleholster"));
    static final Map<String, Float> ALTURA = Map.of("pescoco", 0.65f, "punho_E", 0.38f, "punho_D", 0.38f, "cotovelo_E",
            0.4f, "cotovelo_D", 0.4f, "tornozelo_E", 0.04f, "tornozelo_D", 0.04f, "joelho_E", 0.15f, "joelho_D", 0.15f, GorePartes.CINTURA, 0.45f);
    static final float DURACAO_DO_VOO = 0.45f;
    static final float DURACAO_DO_QUIQUE = 0.18f;
    static final float ALTURA_DO_VOO = 0.22f;
    static final float ALTURA_DO_QUIQUE = 0.05f;
    static final float GRAVIDADE = 9.8f;
    private static final long PRAZO_DO_VOO = 3000L;
    static final Set<String> PENDURAVEIS = Set.of("cotovelo_E", "cotovelo_D");
    static final float FRACAO_DO_COTOVELO = 0.90f;
    static final Map<String, BloodBodyPartType[]> SANGUE_DO_COTO = Map.of(
            "pescoco", new BloodBodyPartType[] {BloodBodyPartType.Neck, BloodBodyPartType.Head, BloodBodyPartType.Torso_Upper},
            "cotovelo_E", new BloodBodyPartType[] {BloodBodyPartType.UpperArm_L, BloodBodyPartType.ForeArm_L, BloodBodyPartType.Torso_Upper},
            "cotovelo_D", new BloodBodyPartType[] {BloodBodyPartType.UpperArm_R, BloodBodyPartType.ForeArm_R, BloodBodyPartType.Torso_Upper},
            "punho_E", new BloodBodyPartType[] {BloodBodyPartType.ForeArm_L, BloodBodyPartType.Hand_L},
            "punho_D", new BloodBodyPartType[] {BloodBodyPartType.ForeArm_R, BloodBodyPartType.Hand_R},
            "joelho_E", new BloodBodyPartType[] {BloodBodyPartType.UpperLeg_L, BloodBodyPartType.LowerLeg_L},
            "joelho_D", new BloodBodyPartType[] {BloodBodyPartType.UpperLeg_R, BloodBodyPartType.LowerLeg_R},
            "tornozelo_E", new BloodBodyPartType[] {BloodBodyPartType.LowerLeg_L, BloodBodyPartType.Foot_L},
            "tornozelo_D", new BloodBodyPartType[] {BloodBodyPartType.LowerLeg_R, BloodBodyPartType.Foot_R},
            GorePartes.CINTURA, new BloodBodyPartType[] {BloodBodyPartType.Torso_Lower, BloodBodyPartType.Groin});
    static final float CHANCE_DE_PENDURAR = 0.55f;
    static final boolean BRACO_QUE_PENDE = true;
    static final float LIMIAR_DA_PANCADA = 1.4f;
    static final long PENDURADO_MINIMO = 5000L;
    static final long PENDURADO_MAXIMO = 12000L;
    static final float EXPLODE_ATE = 3.0f;
    static final int PEDACOS_DO_ESTOURO = 5;
    static final int PEDACOS_DO_ESTOURO_GRANDE = 7;
    static final int PEDACOS_DA_ESCOPETA = 7;
    static final float ALTURA_DA_CABECA = 0.72f;
    static final float ALTURA_DO_VOO_DO_TACO = 0.60f;
    static final float FAIXA_DO_TACO = 0.1667f;
    static final int CANAL_DA_BORDA = 471;
    static final float LIMPA_NA_LAMINA = 0.75f;
    static final float DERRAMADA_NA_ESCOPETA = 0.60f;
    static final int PONTO_DO_COS = 30;
    static final Set<String> COS_DA_CINTURA = Set.of("base:pants", "base:pants_skinny", "base:pantsextra", "base:shortpants",
            "base:shortsshort", "base:skirt", "base:longskirt", "base:legs1", "base:legs5", "base:underwearbottom", "base:underwearextra1",
            "base:underwearextra2", "base:codpiece", "base:tail", "base:belt", "base:beltextra", "base:fannypackfront", "base:fannypackback");
    static final String QUEDA_DA_PERNA_ESQUERDA = "ShotLegL";
    static final String QUEDA_DA_PERNA_DIREITA = "ShotLegR";
    static final String EVENTO_DA_QUEDA = "wasHit";
    static final String ESTADO_DA_REACAO = "hitreaction";
    static final String QUEDA_DE_PE_ESQUERDA = "HeadLeft";
    static final String QUEDA_DE_PE_DIREITA = "HeadRight";
    static final Set<String> REACOES_QUE_DERRUBAM = Set.of("HeadLeft", "HeadRight", "HeadTop", "Uppercut", "ShotHeadFwd", "ShotHeadFwd02",
            "ShotHeadBwd", "KnifeDeath", "HitSpearDeath1", "HitSpearDeath2", "OnKnees", "Eating", "GettingUpFront", "Floor");
    static final float SOBRA_DA_VIDA = 0.2f;
    static final int VIVA_DA_LETAL = 17;
    static final int SORTEIO_DA_VIVA = 18;
    static final String ESCOLHA_VIVA_DA_LETAL = "cintura_viva_da_letal";
    static final String VARIAVEL_DO_MEIO_CORPO = "smbGoreMeioCorpo";
    static final String VARIAVEL_DO_JEITO = "smbGoreJeito";
    static final int CANAL_DO_JEITO = 475;
    static final int FAIXAS_DO_JEITO = 27720;
    static final float ALTURA_DO_VOO_DA_ESCOPETA = 0.50f;
    static final float LONGE_DO_TACO = 0.7f;
    static final float LONGE_DA_ESCOPETA = 1.3f;
    static final int QUARTOS_DO_GIRO = 4;
    static final int CARTAS_DE_GIRO_MAXIMAS = 63;
    static final int PEDACOS_DO_PISAO = 7;
    static final float PELE_DO_PISAO = 2.4f;
    static final float CRESCE_NO_PISAO = 0.6f;
    static final float PERNA_DO_PISAO = 1.0f;
    static final float PELE_ABERTA = 0.3f;
    static final float ALTURA_RENTE = 0.06f;
    static final float VOO_RENTE = 0.06f;
    static final float ALARGA_NO_PISAO = 0.2f;
    static final float ESCALA_MAXIMA_DO_PISAO = 1.2f;
    static final float ESTOURO_NO_PESCOCO = 0.8f;
    static final float BRACO_NO_GOLPE_DO_TRONCO = 0.6f;
    static final float ALTURA_DO_VOO_DA_EXPLOSAO = 0.55f;
    static final float GIRO_DO_VOO = 7.0f;
    private static final Map<IsoZombie, Object[]> PENDURADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Lido> LIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, Esqueleto> ESQUELETOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Boolean> VISTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Object[]> GOLPES = Collections.synchronizedMap(new WeakHashMap<>());
    static final long GOLPE_ABERTO_MS = 2000L;
    private static final ConcurrentLinkedQueue<IsoDeadBody> NOVOS = new ConcurrentLinkedQueue<>();
    private static final List<Voo> VOOS = new ArrayList<>();
    private static final Map<IsoDeadBody, float[]> GIRAR = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, DeadBodyAtlas.BodyTexture[]> CARTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field campoDaCarta;
    static final Livres<DeadBodyAtlas.BodyTexture> CARTAS_LIVRES = new Livres<>(CARTAS_DE_GIRO_MAXIMAS);
    private static final List<Object[]> PRAZOS = new ArrayList<>();
    private static final ThreadLocal<float[]> PONTOS = ThreadLocal.withInitial(() -> new float[3 * 16]);
    private static final ThreadLocal<int[]> OSSOS_DO_PEDIDO = ThreadLocal.withInitial(() -> new int[16]);
    static final float LONGE_DO_PESCOCO = 2.0f;
    static final float NA_POSE_DE_BIND = 1.0e-3f;
    private static volatile long livresPontoLonge;
    private static final Map<Object, Object[]> CORTES_MEDIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean desligado;
    static volatile boolean livre = true;
    static final String ACERTO = "acerto";
    static final long VALIDADE_DO_ACERTO = 3000L;
    static final int ACERTOS_MAXIMOS = 1024;
    private static final Map<Long, java.util.ArrayDeque<Object[]>> ACERTOS_ESPERANDO = Collections.synchronizedMap(new HashMap<>());
    private static int acertosNaFila;
    private static final Map<IsoZombie, Object[]> CHUMBOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final java.util.ArrayDeque<IsoDeadBody> PEDACOS = new java.util.ArrayDeque<>();
    static final int TETO_DE_PEDACOS = 64;
    private static volatile int tetoDePedacos = TETO_DE_PEDACOS;
    private static final long CHUMBO_VELHO_MS = 250L;
    private static volatile Field campoRagdollFall;
    private static volatile Field campoOnline;
    private static volatile long decididos;
    private static volatile long aplicados;
    private static volatile long partes;
    private static volatile long rastejantes;
    private static volatile long meiosCorpos;
    private static volatile long toraxNosRastejantes;
    private static volatile long cinturasVivas;
    private static volatile long cinturasLetais;
    private static volatile long cinturasVivasDaLetal;
    private static volatile long danosLimitados;
    private static volatile long limitesRecusados;
    private static final Map<String, Integer> CINTURAS_RECUSADAS = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static volatile long derrubadosSemPerna;
    private static volatile long escondidos;
    private static volatile long decapitados;
    private static volatile long previsoesCertas;
    private static volatile long previsoesErradas;
    private static volatile long finalizacoesAdiadas;
    private static volatile long cabecasSemMorte;
    private static volatile long estouros;
    private static volatile long saidas;
    private static volatile long chapeusQueCaem;
    private static volatile long feridasAlemDoCorte;
    static final Map<String, String> PAI_DO_OSSO = Map.of("Bip01_L_Hand", "Bip01_L_Forearm", "Bip01_R_Hand", "Bip01_R_Forearm",
            "Bip01_L_Forearm", "Bip01_L_UpperArm", "Bip01_R_Forearm", "Bip01_R_UpperArm", "Bip01_L_Foot", "Bip01_L_Calf", "Bip01_R_Foot",
            "Bip01_R_Calf", "Bip01_L_Calf", "Bip01_L_Thigh", "Bip01_R_Calf", "Bip01_R_Thigh", "Bip01_Head", "Bip01_Neck");
    static final Map<String, String> FILHO_DO_OSSO = Map.of("Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_R_UpperArm", "Bip01_R_Forearm",
            "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_R_Thigh",
            "Bip01_R_Calf", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_R_Calf", "Bip01_R_Foot", "Bip01_Neck", "Bip01_Head",
            GoreCorteLivre.OSSO_DA_CINTURA, "Bip01_Spine1");
    static final float OBLIQUO_DA_SAIDA = 1.0f;
    static final float NIVEL_MINIMO_DA_SAIDA = 0.9f;
    static final float ESCALA_DA_SAIDA = 1.6f;
    static final float NIVEL_PARA_ATRAVESSAR = 0.6f;
    static final float NIVEL_DO_FUZIL_PARA_ATRAVESSAR = 0.9f;
    static final Set<String> OSSOS_FINOS = Set.of("Bip01_Head", "Bip01_Neck", "Bip01_L_UpperArm", "Bip01_R_UpperArm", "Bip01_L_Forearm",
            "Bip01_R_Forearm", "Bip01_L_Hand", "Bip01_R_Hand", "Bip01_L_Calf", "Bip01_R_Calf", "Bip01_L_Foot", "Bip01_R_Foot");
    private static volatile long roupasTrocadasNoColo;
    private static volatile long cadaveresSemRoupa;
    private static volatile String ultimoSemRoupa = "";
    private static volatile long voos;
    private static volatile long pendurados;
    private static volatile long penduradosSoltos;
    private static volatile long explosoes;
    private static volatile long estourosNoServidor;
    private static volatile long pedacos;
    private static volatile long dubles;
    private static volatile long colos;
    private static volatile long colosSemReset;
    private static volatile long numerosDoColo;
    private static volatile long sexosDoColo;
    private static volatile long colosVestidosDoCadaver;
    private static Field campoDoNumero;
    private static volatile long roupasLevadas;
    private static volatile long falhas;
    private static volatile long livres;
    private static volatile long livresEscondidosVivo;
    private static volatile long livresEscondidosCadaver;
    private static volatile long livresEscondidosParte;
    private static volatile long acertosRecebidos;
    private static volatile long acertosUsados;
    private static volatile long tirosSemAcerto;
    private static volatile long partesLivres;
    private static volatile long avisosEnviados;
    private static volatile long avisosNoZumbi;
    private static volatile long avisosNoCadaver;
    private static volatile long avisosSemAlvo;
    private static volatile long golpesSemDano;
    private static volatile long golpesSemCorte;
    private static volatile long cadaveresSemCorte;
    private static volatile long disparosJuntados;
    private static volatile long celulasEstouradas;
    private static volatile long cabecasEstouradas;
    private static volatile long estourosEsperando;
    private static volatile long voosVistos;
    private static volatile long pedacosCentrados;
    private static volatile long cartasGiradas;
    private static volatile long cartasDesenhadas;
    private static volatile long pisoes;
    private static volatile long pisoesNaPele;
    private static volatile long pisoesNaMandibula;
    private static volatile long pisoesNaFerida;
    private static volatile long pisoesLetais;
    private static volatile long pisoesNaPerna;
    private static volatile long pedacosRemovidosPeloTeto;
    private static volatile long chumbosJuntados;
    private static volatile long danosIlegiveis;
    private static volatile String ultimaFalha = "";

    private GoreCorte() {
    }

    enum Classe {
        CORPO, ESCOPETA, FUZIL, PISTOLA, CARRO
    }

    record Decisao(String corte, boolean destruido, boolean pendurado, boolean explodido) {
        Decisao(String corte, boolean destruido) {
            this(corte, destruido, false, false);
        }
    }

    record Peca(String parte, String pontaCortada, boolean comRoupas) {
    }

    record GolpeNaCabeca(Classe classe, String categoria, float distancia, long semente, long quando) {
    }

    record Roupas(List<Object[]> itens, List<ItemVisual> visuais, List<ItemVisual> copias) {
    }

    record Lido(List<String> marcas, boolean feminino, List<String> cortes, String parte, boolean[] destruidos, List<String> pendurados) {
    }

    static final class Livres<T> {
        private final java.util.ArrayDeque<T> fila = new java.util.ArrayDeque<>();
        private final int maximo;
        private int criadas;
        private int reusadas;

        Livres(int maximo) {
            this.maximo = maximo;
        }

        synchronized T pegar() {
            T t = fila.poll();
            if (t != null) {
                reusadas++;
            }
            return t;
        }

        synchronized boolean criar() {
            if (criadas >= maximo) {
                return false;
            }
            criadas++;
            return true;
        }

        synchronized void devolver(T t) {
            if (t != null && !fila.contains(t)) {
                fila.add(t);
            }
        }

        synchronized int livres() {
            return fila.size();
        }

        synchronized int criadas() {
            return criadas;
        }

        synchronized int reusadas() {
            return reusadas;
        }
    }

    private static final class Voo {
        IsoDeadBody corpo;
        IsoZombie dono;
        float sx;
        float sy;
        float sz;
        float fx;
        float fy;
        float fz;
        float altura = ALTURA_DO_VOO;
        float giro;
        float angulo;
        long inicio;
        int voltas;
        int voltasDeLado;
        boolean deCelula;
        int quarto;
        float duracao = DURACAO_DO_VOO;
        GoreBalistica.Plano plano;
        int amostras;
        long ultimaAmostra;
    }

    static final long AMOSTRA_DO_VOO_MS = 33L;
    static final int AMOSTRAS_POR_PEDACO = 40;
    static final int AMOSTRAS_NO_TOTAL = 3000;
    private static volatile int amostrasDoVoo;

    static float duracaoDoVoo(float altura, boolean deCelula) {
        return deCelula && altura > 0.0f ? (float) Math.sqrt(8.0 * altura / GRAVIDADE) : DURACAO_DO_VOO;
    }

    static final float CENTRO_DO_PEDACO = 0.25f;

    static float fracaoDoGiro(float s) {
        float q = Math.max(0.0f, Math.min(1.0f, s));
        return q * q * (3.0f - 2.0f * q);
    }

    static float[] tomboNoVoo(float t, int voltas, int voltasDeLado, float sx, float sy, float fx, float fy) {
        if (t < 0.0f || t >= DURACAO_DO_VOO) {
            return null;
        }
        float f = fracaoDoGiro(t / DURACAO_DO_VOO);
        float dx = -(fx - sx);
        float dz = -(fy - sy);
        float n = (float) Math.hypot(dx, dz);
        float ex = n > 1.0e-4f ? dz / n : 1.0f;
        float ez = n > 1.0e-4f ? -dx / n : 0.0f;
        return new float[] {(float) (2.0 * Math.PI) * voltas * f, ex, 0.0f, ez, (float) (2.0 * Math.PI) * voltasDeLado * f};
    }

    static float[] tomboDoCorpo(IsoDeadBody corpo, long agora) {
        synchronized (VOOS) {
            for (Voo v : VOOS) {
                if (v.corpo == corpo) {
                    return tomboNoVoo((agora - v.inicio) / 1000.0f, v.voltas, v.voltasDeLado, v.sx, v.sy, v.fx, v.fy);
                }
            }
        }
        return null;
    }

    private static final class Esqueleto {
        final String nome;
        final Map<String, Integer> indices;
        final List<Integer> pais;
        final Map<String, int[]> ramos = new HashMap<>();
        final Map<Integer, int[]> livres = new java.util.concurrent.ConcurrentHashMap<>();
        final Map<Long, int[]> foraDosLivres = new java.util.concurrent.ConcurrentHashMap<>();
        final Map<Boolean, int[]> cintura = new java.util.concurrent.ConcurrentHashMap<>();
        final Map<Integer, float[]> naPoseDeBind = new java.util.concurrent.ConcurrentHashMap<>();
        private Map<Integer, String> nomes;

        Esqueleto(String nome, Map<String, Integer> indices, List<Integer> pais) {
            this.nome = nome;
            this.indices = indices;
            this.pais = pais;
        }

        Map<Integer, String> doIndice() {
            Map<Integer, String> mapa = nomes;
            if (mapa == null) {
                mapa = new HashMap<>();
                for (Map.Entry<String, Integer> e : indices.entrySet()) {
                    mapa.put(e.getValue(), e.getKey());
                }
                nomes = mapa;
            }
            return mapa;
        }

        int[] ramoLivre(int osso) {
            return livres.computeIfAbsent(osso, o -> GoreCorteLivre.ramo(doIndice(), pais, o));
        }

        float[] naPoseDeBind(SkinningData dados, int osso) {
            float[] pronto = naPoseDeBind.get(osso);
            if (pronto == null) {
                pronto = bindDoOsso(dados, osso);
                naPoseDeBind.put(osso, pronto);
            }
            return pronto;
        }

        int[] fechadosDaCintura(boolean parte) {
            return cintura.computeIfAbsent(parte, p -> GoreCorteLivre.fechadosDaCintura(doIndice(), pais, p));
        }

        int[] foraDoRamoLivre(int osso, int total) {
            return foraDosLivres.computeIfAbsent(((long) total << 32) | osso, chave -> {
                int[] ramo = ramoLivre(osso);
                boolean[] dentro = new boolean[total];
                for (int i : ramo) {
                    if (i < total) {
                        dentro[i] = true;
                    }
                }
                int[] fora = new int[total];
                int n = 0;
                for (int i = 0; i < total; i++) {
                    if (!dentro[i]) {
                        fora[n++] = i;
                    }
                }
                return java.util.Arrays.copyOf(fora, n);
            });
        }

        int[] ramo(String raiz) {
            return ramos.computeIfAbsent(raiz, chave -> {
                Integer r = indices.get(chave);
                if (r == null) {
                    return new int[0];
                }
                List<Integer> dentro = new ArrayList<>();
                for (int i = 0; i < pais.size(); i++) {
                    int p = i;
                    while (p >= 0 && p != r) {
                        p = pais.get(p);
                    }
                    if (p == r) {
                        dentro.add(i);
                    }
                }
                return dentro.stream().mapToInt(Integer::intValue).toArray();
            });
        }
    }

    public static void desligar(boolean valor) {
        desligado = valor;
    }

    public static String contagem() {
        return contagemDosPresos() + " golpe_letal_previsoes_certas=" + previsoesCertas + " golpe_letal_previsoes_erradas=" + previsoesErradas
                + " finalizacoes_adiadas=" + finalizacoesAdiadas + " cabecas_sem_morte=" + cabecasSemMorte + " cortes_decididos=" + decididos + " cortes_aplicados=" + aplicados + " decapitados=" + decapitados
                + " partes_soltas=" + partes + " pedacos_antigos_convertidos=" + pedacosAntigosConvertidos
                + " marcas_do_cadaver_fora_do_pedaco=" + marcasDoCadaverForaDoPedaco + " marcas_da_vida_fora_do_pedaco=" + marcasDaVidaForaDoPedaco + " pendurados=" + pendurados + " pendurados_soltos=" + penduradosSoltos
                + " explosoes=" + explosoes + " estouros_no_servidor=" + estourosNoServidor + " pedacos=" + pedacos + " dubles=" + dubles + " colos=" + colos + " colos_sem_reset=" + colosSemReset + " colos_numero_do_cadaver=" + numerosDoColo + " colos_sexo_do_cadaver=" + sexosDoColo + " colos_roupa_trocada=" + roupasTrocadasNoColo + " colos_vestidos_do_cadaver=" + colosVestidosDoCadaver + " cadaveres_sem_roupa=" + cadaveresSemRoupa
                + (ultimoSemRoupa.isEmpty() ? "" : " ultimo_sem_roupa=" + ultimoSemRoupa) + " estouros=" + estouros + " saidas=" + saidas + " chapeus_que_caem=" + chapeusQueCaem + " feridas_alem_do_corte=" + feridasAlemDoCorte + " rastejantes=" + rastejantes + " meios_corpos=" + meiosCorpos + " torax_nos_rastejantes=" + toraxNosRastejantes + " cinturas_vivas=" + cinturasVivas + " cinturas_letais=" + cinturasLetais + " cinturas_vivas_da_letal=" + cinturasVivasDaLetal + " danos_limitados=" + danosLimitados + " limites_recusados=" + limitesRecusados + " cinturas_recusadas=" + CINTURAS_RECUSADAS.toString().replace(" ", "") + " derrubados_sem_perna=" + derrubadosSemPerna + " voos="
                + voos + " roupas_levadas=" + roupasLevadas + " quadros_escondidos=" + escondidos + " avisos_enviados="
                + avisosEnviados + " avisos_no_zumbi=" + avisosNoZumbi + " avisos_no_cadaver=" + avisosNoCadaver
                + " avisos_sem_alvo=" + avisosSemAlvo + " cortes_livres=" + livres + " partes_livres=" + partesLivres
                + " corte_livre_ligado=" + livre + " livres_escondidos=" + livresEscondidosVivo + "/" + livresEscondidosCadaver + "/"
                + livresEscondidosParte + " livres_p_longe=" + livresPontoLonge + " acertos_do_cliente=" + acertosRecebidos + "/" + acertosUsados + "/"
                + tirosSemAcerto + " golpes_sem_dano=" + golpesSemDano + " disparos_juntados=" + disparosJuntados + "/" + chumbosJuntados + " celulas_estouradas=" + celulasEstouradas
                + " cabecas_estouradas=" + cabecasEstouradas + " estouros_esperando_a_morte=" + estourosEsperando + " voos_vistos=" + voosVistos
                + " pedacos_centrados=" + pedacosCentrados + " cartas_giradas=" + cartasGiradas + " cartas_do_giro=" + cartasDesenhadas
                + " cartas_livres=" + CARTAS_LIVRES.livres() + "/" + CARTAS_LIVRES.criadas() + " pisoes=" + pisoes + " pisoes_estagios=" + pisoesNaPele
                + "/" + pisoesNaMandibula + "/" + pisoesNaFerida + " pisoes_letais=" + pisoesLetais + " pisoes_na_perna=" + pisoesNaPerna
                + " pedacos_no_teto=" + tetoDePedacos + " pedacos_removidos_pelo_teto=" + pedacosRemovidosPeloTeto + " danos_ilegiveis=" + danosIlegiveis + " "
                + GoreFerida.contagem() + " corte_falhas=" + falhas
                + " " + contagemDoEstrondo()
                + (ultimaFalha.isEmpty() ? "" : " corte_ultima_falha=" + ultimaFalha) + " corte_desligado=" + desligado + " golpes_sem_corte=" + golpesSemCorte + "/" + cadaveresSemCorte;
    }

    static boolean ativo() {
        return !desligado && GoreChave.ligado();
    }

    static boolean golpeAtivo() {
        return GoreChave.ligado() && golpeAberto();
    }

    static boolean golpeAberto() {
        return golpeAberto(desligado, GoreOpcoes.precisaDoEvento());
    }

    static boolean golpeAberto(boolean semCorte, boolean precisaDoEvento) {
        return !semCorte || precisaDoEvento;
    }

    static String nomeDoCoto(String corte, String lado, boolean destruido) {
        return PREFIXO + corte + "_" + lado + "_" + (destruido ? "destruido" : "limpo");
    }

    static String nomeDoPendurado(String corte) {
        return PREFIXO + corte + "_corpo_pendurado";
    }

    static Classe classe(HandWeapon arma) {
        if (arma == null || !arma.isRanged()) {
            return Classe.CORPO;
        }
        return classeDoTiro(GoreDano.municao(GoreDano.chaveDaMunicao(arma.getAmmoType())),
                zombie.inventory.types.WeaponType.getWeaponType(arma) == zombie.inventory.types.WeaponType.FIREARM);
    }

    static Classe classeDoTiro(String municao, boolean armaLonga) {
        if (municao.contains("shotgun") || municao.contains("shell")) {
            return Classe.ESCOPETA;
        }
        String calibre = GoreDano.calibre(municao);
        if (GoreDano.DE_FUZIL.contains(calibre) || armaLonga && !calibre.isEmpty()) {
            return Classe.FUZIL;
        }
        return Classe.PISTOLA;
    }

    static String inicio(Classe classe, RagdollBodyPart parte, long semente) {
        boolean baixo = GoreSemente.uniforme(semente, 320) < 0.5f;
        if (classe == Classe.CARRO) {
            return (baixo ? "tornozelo_" : "joelho_") + (GoreSemente.uniforme(semente, 321) < 0.5f ? "E" : "D");
        }
        if (parte == null) {
            return null;
        }
        if (classe == Classe.CORPO && parte == RagdollBodyPart.BODYPART_SPINE) {
            return "cotovelo_" + (GoreSemente.uniforme(semente, 322) < 0.5f ? "E" : "D");
        }
        return switch (parte) {
            case BODYPART_HEAD -> "pescoco";
            case BODYPART_LEFT_LOWER_ARM -> baixo ? "punho_E" : "cotovelo_E";
            case BODYPART_LEFT_UPPER_ARM -> "cotovelo_E";
            case BODYPART_RIGHT_LOWER_ARM -> baixo ? "punho_D" : "cotovelo_D";
            case BODYPART_RIGHT_UPPER_ARM -> "cotovelo_D";
            case BODYPART_LEFT_LOWER_LEG -> baixo ? "tornozelo_E" : "joelho_E";
            case BODYPART_LEFT_UPPER_LEG -> "joelho_E";
            case BODYPART_RIGHT_LOWER_LEG -> baixo ? "tornozelo_D" : "joelho_D";
            case BODYPART_RIGHT_UPPER_LEG -> "joelho_D";
            default -> null;
        };
    }

    static boolean ponta(String corte) {
        return corte.startsWith("punho") || corte.startsWith("tornozelo");
    }

    static float chance(Classe classe, String categoria, float distancia, float velocidade, String corte) {
        if ("pescoco".equals(corte)) {
            return chanceDaCabeca(classe, categoria, distancia);
        }
        return switch (classe) {
            case CORPO -> "Axe".equals(categoria) ? 0.30f : "LongBlade".equals(categoria) ? 0.25f : 0.0f;
            case ESCOPETA -> distancia <= 3.0f ? 0.6f : distancia <= 6.0f ? 0.25f : distancia <= 10.0f ? 0.08f : 0.02f;
            case FUZIL -> ponta(corte) ? 0.15f : 0.06f;
            case PISTOLA -> ponta(corte) ? 0.04f : 0.0f;
            case CARRO -> velocidade >= 12.0f ? 0.3f : 0.0f;
        };
    }

    static float chanceDaCabeca(Classe classe, String categoria, float distancia) {
        return switch (classe) {
            case CORPO -> "Axe".equals(categoria) ? 0.25f : "LongBlade".equals(categoria) ? 0.2f : 0.0f;
            case ESCOPETA -> distancia <= 3.0f ? 0.6f : distancia <= 6.0f ? 0.25f : distancia <= 10.0f ? 0.08f : 0.02f;
            case FUZIL -> 0.12f;
            case PISTOLA -> 0.03f;
            case CARRO -> 0.0f;
        };
    }

    static boolean bloqueado(String corte, Collection<String> feitos) {
        if (feitos.contains(corte)) {
            return true;
        }
        String acima = ACIMA.get(corte);
        return acima != null && feitos.contains(acima);
    }

    static Decisao decidir(Classe classe, String categoria, RagdollBodyPart parte, float distancia, float velocidade,
                           long semente, Collection<String> feitos) {
        String corte = inicio(classe, parte, semente);
        if (corte == null || !GoreOpcoes.corteLiberado(corte)) {
            return null;
        }
        float fator = classe == Classe.CORPO && parte == RagdollBodyPart.BODYPART_SPINE ? BRACO_NO_GOLPE_DO_TRONCO : 1.0f;
        if (GoreSemente.uniforme(semente, 300) >= chance(classe, categoria, distancia, velocidade, corte) * fator
                * GoreOpcoes.fatorDoCorte()) {
            return null;
        }
        boolean destruido = classe != Classe.CORPO;
        boolean sobe = classe == Classe.CARRO || classe == Classe.ESCOPETA && distancia <= 3.0f;
        if (destruido && sobe && ACIMA.containsKey(corte) && GoreSemente.uniforme(semente, 301) < 0.4f) {
            corte = ACIMA.get(corte);
        }
        if (bloqueado(corte, feitos)) {
            return null;
        }
        boolean pendurado = classe == Classe.CORPO && PENDURAVEIS.contains(corte)
                && GoreSemente.uniforme(semente, 302) < CHANCE_DE_PENDURAR;
        boolean explodido = classe == Classe.ESCOPETA && distancia <= EXPLODE_ATE && !"pescoco".equals(corte);
        return new Decisao(corte, destruido, pendurado, explodido);
    }

    static List<Peca> pecas(Decisao decisao, long semente) {
        String corte = decisao.corte();
        String lado = corte.endsWith("_E") ? "E" : "D";
        if (!decisao.explodido()) {
            return List.of(new Peca(corte, null, true));
        }
        if (corte.startsWith("cotovelo")) {
            return List.of(new Peca(corte, "punho_" + lado, false), new Peca("punho_" + lado, null, true));
        }
        if (corte.startsWith("joelho")) {
            return List.of(new Peca(corte, "tornozelo_" + lado, false), new Peca("tornozelo_" + lado, null, true));
        }
        return GoreSemente.uniforme(semente, 303) < 0.5f ? List.of(new Peca(corte, null, true)) : List.of();
    }

    static Decisao decidirCabeca(GolpeNaCabeca golpe, Collection<String> feitos) {
        if (golpe == null) {
            return null;
        }
        return decidir(golpe.classe(), golpe.categoria(), RagdollBodyPart.BODYPART_HEAD, golpe.distancia(), 0.0f,
                golpe.semente(), feitos);
    }

    public static void antesDoGolpe(Object pacote) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (GameClient.client) {
                    GoreVerdade.entrarNoGolpe(pacote);
                    return;
                }
                if (!GameServer.server || !GoreChave.ligado() || !golpeAberto() || !(pacote instanceof PlayerHitZombiePacket golpe)) {
                    return;
                }
                IsoGameCharacter alvo = golpe.getTargetCharacter();
                IsoPlayer atacante = golpe.getPlayer();
                HandWeapon arma = golpe.getHandWeapon();
                if (!(alvo instanceof IsoZombie zumbi) || zumbi.isDead() || atacante == null || arma == null) {
                    return;
                }
                int senha = GoreHits.senhaDoPacote(golpe);
                long chave = chaveDoGolpe(GoreRede.chave(zumbi), GoreRede.chave(atacante), senha);
                Object[] doCliente = tirarAcerto(chave);
                if (doCliente != null) {
                    acertosUsados++;
                    GoreAtraso.golpeComAcerto(arma.isRanged());
                } else {
                    if (arma.isRanged()) {
                        tirosSemAcerto++;
                    }
                    GoreAtraso.golpeSemAcerto(chave, System.currentTimeMillis(), arma.isRanged());
                }
                GoreVerdade.antesDoGolpe(zumbi);
                GoreVerdade.sangueDoGolpe(zumbi, atacante, arma, doCliente != null && doCliente.length > 4 && doCliente[4] instanceof String r
                        && !r.isEmpty() ? r : zumbi.getHitReaction());
                GoreSequencia.Quadro doAtacante = quadroDoAviso(doCliente);
                decidirGolpe(zumbi, atacante, arma, distanciaDoGolpe(golpe, doAtacante), arma.getFullType().hashCode() ^ ((long) senha << 32),
                        doCliente, danosDoPacote(golpe), false, false, alvoDoPisao(golpe), doAtacante, golpe);
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("golpe_antes", relogioDoGore);
        }
    }

    static int alvoDoPisao(PlayerHit golpe) {
        try {
            for (Object hit : GoreHits.lista(golpe)) {
                if (hit == null) {
                    continue;
                }
                if (GoreHits.cabeca(hit) > 0) {
                    return 1;
                }
                if (GoreHits.pernas(hit)) {
                    return 2;
                }
            }
        } catch (Throwable erro) {
            danosIlegiveis++;
        }
        return 0;
    }

    static int alvoDoPisao(IsoZombie zumbi) {
        return zumbi.getHitHeadWhileOnFloor() > 0 ? 1 : zumbi.isHitLegsWhileOnFloor() ? 2 : 0;
    }

    static float[] danosDoPacote(PlayerHit golpe) {
        try {
            List<?> hits = GoreHits.lista(golpe);
            boolean instantanea = GoreHits.morteInstantanea(GoreHits.reacao(golpe));
            float[] lidos = new float[hits.size()];
            int validos = 0;
            int recusados = 0;
            for (Object hit : hits) {
                if (hit == null || GoreHits.ignorado(hit)) {
                    continue;
                }
                float dano = GoreHits.dano(hit);
                if (GoreHits.danoDoFioVale(dano)) {
                    lidos[validos++] = dano;
                } else if (instantanea) {
                    lidos[validos++] = GoreHits.danoDaExecucaoNoTeto();
                } else {
                    recusados++;
                }
            }
            if (validos == 0 && recusados > 0) {
                return null;
            }
            return java.util.Arrays.copyOf(lidos, validos);
        } catch (Throwable erro) {
            danosIlegiveis++;
            return null;
        }
    }

    static final class Estouro {
        IsoZombie zumbi;
        HandWeapon arma;
        IsoGameCharacter quem;
        float dano;
    }

    private static final ThreadLocal<Estouro> ESTOURO = ThreadLocal.withInitial(Estouro::new);
    private static final ThreadLocal<Object[]> GOLPE_DO_SOLO = new ThreadLocal<>();

    static void guardarGolpeDoSolo(IsoZombie zumbi, IsoGameCharacter quem, HandWeapon h, String reacao, RagdollBodyPart parte) {
        GOLPE_DO_SOLO.set(new Object[] {zumbi, h, quem, reacao, parte});
    }

    static Object[] golpeDoSolo(IsoZombie zumbi) {
        Object[] guardado = GOLPE_DO_SOLO.get();
        GOLPE_DO_SOLO.remove();
        return guardado != null && guardado[0] == zumbi && guardado[1] instanceof HandWeapon && guardado[2] instanceof IsoGameCharacter ? guardado : null;
    }

    static float danoDaViva(PlayerHit pacote, HandWeapon arma, IsoZombie zumbi) {
        return pacote != null ? danoNoVanilla(arma, danosDoPacote(pacote)) : danoNoVanilla(arma, new float[] {GoreMeioVivo.limitadoNoSolo(zumbi)});
    }

    static boolean estouroNoServidor(int potencia, boolean servidor) {
        return servidor && potencia > 0;
    }

    public static void golpeSolo(Object alvo, Object arma, Object atacante, float dano, boolean ignorado) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                boolean estouro = arma instanceof HandWeapon bomba && estouroNoServidor(bomba.getExplosionPower(), GameServer.server);
                if (!(GoreRede.solo() || estouro) || !GoreChave.ligado() || !golpeAberto() || !(alvo instanceof IsoZombie zumbi) || !(arma instanceof HandWeapon h)
                        || !(atacante instanceof IsoGameCharacter quem)) {
                    return;
                }
                if (estouro) {
                    Estouro guardado = ESTOURO.get();
                    guardado.zumbi = zumbi;
                    guardado.arma = h;
                    guardado.quem = quem;
                    guardado.dano = dano;
                    return;
                }
                Object[] pendente = CHUMBOS.get(zumbi);
                long agora = System.currentTimeMillis();
                if (pendente != null && (pendente[0] != quem || pendente[1] != h || agora - (Long) pendente[6] > CHUMBO_VELHO_MS)) {
                    CHUMBOS.remove(zumbi);
                    fecharDisparo(zumbi, pendente);
                    pendente = null;
                }
                if (pendente == null && zumbi.isDead()) {
                    return;
                }
                boolean chumbo = pendente != null || h.isRanged() && h.getProjectileCount() > 1;
                if (chumbo && pendente == null) {
                    String reacao = zumbi.getHitReaction();
                    GoreAcerto.Acerto acerto = GoreAcerto.doTiroSolo(zumbi);
                    pendente = new Object[] {quem, h, quem.DistTo(zumbi), reacao, acerto, new float[0], agora};
                    CHUMBOS.put(zumbi, pendente);
                }
                if (chumbo) {
                    pendente[5] = maisUmChumbo((float[]) pendente[5], dano, ignorado);
                    chumbosJuntados++;
                    return;
                }
                String reacao = reacaoNoSolo(quem, zumbi, h);
                GoreAcerto.Acerto acerto = h.isRanged() ? GoreAcerto.doTiroSolo(zumbi) : null;
                GoreMeioVivo.preverNoSolo(zumbi, h, quem, ignorado, dano);
                decidirSolo(zumbi, quem, h, quem.DistTo(zumbi), reacao, acerto, maisUmChumbo(new float[0], dano, ignorado), false, false);
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("golpe_solo", relogioDoGore);
        }
    }

    static float[] maisUmChumbo(float[] lista, float dano, boolean ignorado) {
        if (ignorado) {
            return lista;
        }
        float[] maior = java.util.Arrays.copyOf(lista, lista.length + 1);
        maior[lista.length] = dano;
        return maior;
    }

    public static void fimDoAtaque(Object atacante) {
        try {
            if (!GoreRede.solo() || !GoreChave.ligado() || !golpeAberto() || CHUMBOS.isEmpty()) {
                return;
            }
            List<Map.Entry<IsoZombie, Object[]>> prontos = new ArrayList<>();
            synchronized (CHUMBOS) {
                Iterator<Map.Entry<IsoZombie, Object[]>> lista = CHUMBOS.entrySet().iterator();
                while (lista.hasNext()) {
                    Map.Entry<IsoZombie, Object[]> e = lista.next();
                    if (e.getValue()[0] == atacante) {
                        prontos.add(Map.entry(e.getKey(), e.getValue()));
                        lista.remove();
                    }
                }
            }
            for (Map.Entry<IsoZombie, Object[]> e : prontos) {
                fecharDisparo(e.getKey(), e.getValue());
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void fecharDisparo(IsoZombie zumbi, Object[] pendente) {
        disparosJuntados++;
        decidirSolo(zumbi, (IsoGameCharacter) pendente[0], (HandWeapon) pendente[1], (Float) pendente[2], (String) pendente[3],
                (GoreAcerto.Acerto) pendente[4], (float[]) pendente[5], zumbi.isDead(), true);
        fecharGolpe(zumbi);
        GoreEvento.fechar(zumbi);
    }

    static String reacaoNoSolo(IsoGameCharacter quem, IsoZombie zumbi, HandWeapon h) {
        if (h.isRanged()) {
            return zumbi.getHitReaction();
        }
        String doAtaque = quem.getVariableString(GoreMeioVivo.REACAO_DO_ATAQUE);
        boolean comendo = zumbi.getEatBodyTarget() != null;
        boolean doChao = zombie.combat.HitReaction.fromString(doAtaque) == zombie.combat.HitReaction.FLOOR;
        return GoreGolpe.reacaoDoGolpeSolo(false, zumbi.getHitReaction(), doAtaque, comendo, comendo && zumbi.getVariableBoolean("onknees"),
                doChao && zumbi.isCurrentState(zombie.ai.states.ZombieGetUpState.instance()) && zumbi.isFallOnFront());
    }

    static void decidirSolo(IsoZombie zumbi, IsoGameCharacter quem, HandWeapon h, float distancia, String reacao, GoreAcerto.Acerto acerto,
                            float[] danos, boolean morreuNoDisparo, boolean depoisDoDano) {
        Object[] doCliente = {acerto == null ? null : acerto.osso(), acerto == null ? 0.5f : acerto.fracao(),
            System.currentTimeMillis(), acerto == null ? 0.0f : acerto.angulo(), reacao};
        decidirGolpe(zumbi, quem, h, distancia, h.getFullType().hashCode(), doCliente, danos, morreuNoDisparo, depoisDoDano, alvoDoPisao(zumbi), null,
                null);
        if (depoisDoDano) {
            GoreGolpe.noSolo(zumbi, quem, h, reacao, acerto == null ? null : acerto.parte());
        } else {
            guardarGolpeDoSolo(zumbi, quem, h, reacao, acerto == null ? null : acerto.parte());
        }
    }

    public static void depoisDoGolpeSolo(Object alvo) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (GoreRede.solo() && alvo instanceof IsoZombie zumbi) {
                    Object[] golpe = golpeDoSolo(zumbi);
                    if (golpe != null) {
                        GoreGolpe.noSolo(zumbi, (IsoGameCharacter) golpe[2], (HandWeapon) golpe[1], (String) golpe[3], (RagdollBodyPart) golpe[4]);
                    }
                    fecharGolpe(zumbi);
                    GoreEvento.fechar(zumbi);
                    GoreRastejo.depoisDoGolpe(zumbi, golpe == null ? null : (HandWeapon) golpe[1]);
                } else if (GameServer.server && alvo instanceof IsoZombie alvoDoEstouro) {
                    depoisDoEstouro(alvoDoEstouro);
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("golpe_depois_solo", relogioDoGore);
        }
    }

    static void depoisDoEstouro(IsoZombie zumbi) {
        Estouro guardado = ESTOURO.get();
        if (guardado.zumbi != zumbi) {
            return;
        }
        HandWeapon bomba = guardado.arma;
        IsoGameCharacter quem = guardado.quem;
        float dano = guardado.dano;
        guardado.zumbi = null;
        guardado.arma = null;
        guardado.quem = null;
        if (!letal(zumbi)) {
            return;
        }
        if (!GoreSequencia.temExplosao(GoreQuedas.indice())) {
            return;
        }
        estourosNoServidor++;
        decidirGolpe(zumbi, quem, bomba, quem.DistTo(zumbi), bomba.getFullType().hashCode(), null, new float[] {dano}, true, true, 0, null, null);
        GoreEvento.fechar(zumbi);
    }

    static void decidirGolpe(IsoZombie zumbi, IsoGameCharacter atacante, HandWeapon arma, float distancia, long base, Object[] doCliente,
                             float[] danos, boolean morreuNoDisparo, boolean depoisDoDano, int alvoDoPisao, GoreSequencia.Quadro quadroDoCliente,
                             PlayerHit pacote) {
        String reacao = doCliente != null && doCliente.length > 4 && doCliente[4] instanceof String r && !r.isEmpty() ? r
                : zumbi.getHitReaction();
        boolean pisou = GoreGolpe.pisao(atacante, zumbi);
        Classe classe = pisou ? Classe.CORPO : classe(arma);
        String categoria = pisou ? GoreGolpe.PISAO : classe == Classe.CORPO ? GoreGolpe.categoria(arma) : "tiro";
        Object[] acerto = doCliente != null && doCliente[0] instanceof String ? doCliente : null;
        if (GoreRede.autoridade()) {
            GoreRastejo.anotarGolpe(zumbi, !pisou && GoreCorteCadaver.lamina(arma), GorePartes.fina(categoria, arma.isTwoHandWeapon()),
                    GorePartes.ladoDaLamina(reacao, GoreGolpe.frente(zumbi), atacante.getX() - zumbi.getX(), atacante.getY() - zumbi.getY()),
                    base, GoreGolpe.origemX(arma, atacante), GoreGolpe.origemY(arma, atacante));
        }
        if (!GoreEvento.admitir(System.currentTimeMillis())) {
            return;
        }
        long semente = GoreEvento.abrir(zumbi, base);
        float ox = GoreGolpe.origemX(arma, atacante);
        float oy = GoreGolpe.origemY(arma, atacante);
        GoreLancamento.impulso(zumbi, classe, categoria, arma, ox, oy, atacante.getZ());
        RagdollBodyPart parte = acerto != null ? GoreAcerto.parteDoOsso((String) acerto[0]) : null;
        float vida = zumbi.getHealth();
        float dano = danoNoVanilla(arma, danos);
        boolean letalPrevisto = letalNoVanilla(zumbi, atacante, vida, dano, morreuNoDisparo, depoisDoDano);
        String situacao = GoreSequencia.situacaoDoServidor(zumbi);
        GorePartes.Escolha naoLetal = null;
        GorePartes.Escolha comMorte = null;
        long sorteio = GoreMeioVivo.doAviso(doCliente);
        if (sorteio == 0L && GoreRede.solo()) {
            sorteio = GoreMeioVivo.tirar(zumbi);
        }
        boolean sorteada = false;
        if (pisou) {
            parte = parteDoPisao(alvoDoPisao, semente);
        } else if (parte == null) {
            if (arma.isRanged()) {
                parte = GoreGolpe.parteDoTiro(reacao);
            } else if (GorePartes.temTabela(categoria)) {
                boolean fina = GorePartes.fina(categoria, arma.isTwoHandWeapon());
                int estado = GorePartes.estado(situacao);
                boolean deitado = GorePartes.deitado(reacao, zumbi.isOnFloor() || zumbi.isKnockedDown() || zumbi.isCrawling());
                boolean direita = GorePartes.ladoDaLamina(reacao, GoreGolpe.frente(zumbi), atacante.getX() - zumbi.getX(),
                        atacante.getY() - zumbi.getY());
                boolean podeCintura = "Axe".equals(categoria) || fina;
                naoLetal = GorePartes.escolher(fina, estado, reacao, deitado, false, direita, semente, podeCintura);
                comMorte = GorePartes.escolher(fina, estado, reacao, deitado, true, direita, semente, podeCintura);
                boolean deitadoAntes = GorePartes.deitado(reacao, GoreMeioVivo.noChaoAntesDoGolpe(zumbi.isOnFloor(), zumbi.isCrawling(),
                        zumbi.isKnockedDown(), sorteio != 0L));
                sorteada = letalPrevisto && GoreMeioVivo.sorteada(GoreMeioVivo.chance(arma.getFullType()), podeCintura, reacao, deitadoAntes, sorteio);
                if (sorteada) {
                    comMorte = GoreMeioVivo.cintura();
                }
                parte = (letalPrevisto ? comMorte : naoLetal).parte();
            } else {
                parte = parteDaPancada(categoria, reacao, letalPrevisto, GorePartes.estado(situacao),
                        GorePartes.deitado(reacao, zumbi.isOnFloor() || zumbi.isKnockedDown() || zumbi.isCrawling()),
                        GorePartes.ladoDaLamina(reacao, GoreGolpe.frente(zumbi), atacante.getX() - zumbi.getX(), atacante.getY() - zumbi.getY()), semente);
            }
        }
        if (GoreRegistro.ligado() && !pisou && !arma.isRanged()) {
            GoreRegistro.anotar("srv_golpe_corpo", "z=" + zumbi.getOnlineID() + "|arma=" + arma.getFullType() + "|categoria=" + categoria + "|reacao=" + reacao
                    + "|em_pe=" + !(zumbi.isOnFloor() || zumbi.isKnockedDown() || zumbi.isCrawling()) + "|vida=" + GoreRegistro.num(vida) + "|dano="
                    + GoreRegistro.num(dano) + "|energia=" + GoreRegistro.num(maiorDano(danos)) + "|previsto_letal=" + letalPrevisto + "|parte=" + parte);
        }
        GoreSequencia.Passo passo = doCliente != null && doCliente.length > 8 && doCliente[8] instanceof GoreSequencia.Passo p ? p : null;
        GoreEvento.definirGolpe(zumbi, GoreGolpe.montar(zumbi, atacante, arma, reacao, parte, semente, false), pisou ? "" : GoreSequencia.faixa(arma),
                passo, pisou ? GoreGolpe.CLASSE_PISAO : GoreSequencia.classe(arma), passo != null && GoreSequencia.clienteEDono(zumbi, atacante));
        GoreEvento.definirDistancia(zumbi, distancia, arma.getFullType());
        if (doCliente != null && doCliente.length > 10 && doCliente[9] instanceof Float medidaDist && doCliente[10] instanceof Float medidaAng) {
            GoreEvento.definirMedidaDoCliente(zumbi, medidaDist, medidaAng);
        }
        if (GameServer.server) {
            if (quadroDoCliente != null) {
                GoreManchas.ondeDoGolpe(zumbi, quadroDoCliente.zx(), quadroDoCliente.zy());
            }
            float[] frente = GoreGolpe.frente(zumbi);
            GoreEvento.definirQuadros(zumbi, quadroDoCliente, GoreSequencia.clienteEDono(zumbi, atacante),
                    new GoreSequencia.Quadro(zumbi.getX(), zumbi.getY(), frente[0], frente[1], ox, oy, atacante.getForwardDirectionX(),
                            atacante.getForwardDirectionY()));
            GoreEvento.definirMatador(zumbi, atacante, GoreSequencia.clienteEDono(zumbi, atacante));
        }
        boolean semDano = danos != null && danos.length == 0;
        if (!semDano) {
            String doSangue = pisou && parte == RagdollBodyPart.BODYPART_HEAD && GoreOpcoes.pisaoAbreCabeca() && estagioDoPisao(zumbi) >= 3
                    ? GoreGolpe.PISAO_FUNDO : categoria;
            GoreManchas.golpe(zumbi, ox, oy, classe, doSangue, semente, parte);
        }
        if (desligado) {
            golpesSemCorte++;
            return;
        }
        if (!livre) {
            for (String preso : penduradosDe(zumbi)) {
                PENDURADOS.remove(zumbi);
                aplicar(zumbi, new Decisao(preso, false), semente ^ 0x50AL, ox, oy, atacante, arma, false);
            }
        }
        if (semDano) {
            golpesSemDano++;
            return;
        }
        if (livre) {
            Object[] tiro = {zumbi, classe, categoria, distancia, semente, ox, oy, atacante, parte,
                System.currentTimeMillis(), reacao, arma, danos, morreuNoDisparo, atacante.isCriticalHit(), depoisDoDano, letalPrevisto, Boolean.FALSE,
                sorteada ? Long.valueOf(sorteio) : null};
            boolean cabeca = parte == RagdollBodyPart.BODYPART_HEAD || acerto != null && ("Bip01_Head".equals(acerto[0]) || "Bip01_Neck".equals(acerto[0]));
            boolean cintura = letalPrevisto && comMorte != null && GorePartes.CINTURA.equals(comMorte.nome());
            boolean viva = cintura && sorteada && vivaPodeNascer(GameServer.server, pacote != null, pisou, depoisDoDano, morreuNoDisparo)
                    && cinturaVivaDaLetal(zumbi, arma, tiro, acerto) && limitarDano(pacote, arma, vida);
            if (!viva && cintura && sorteada && vivaPodeNascer(GoreRede.solo(), GoreMeioVivo.limiteNoSolo(zumbi), pisou, depoisDoDano, morreuNoDisparo)
                    && cinturaVivaDaLetal(zumbi, arma, tiro, acerto)) {
                viva = GoreMeioVivo.aceitarNoSolo(zumbi, arma, vida);
            }
            if (viva) {
                tiro[16] = Boolean.FALSE;
                tiro[VIVA_DA_LETAL] = Boolean.TRUE;
            }
            boolean previsto = letalPrevisto && !viva;
            boolean adiado = GameServer.server && !pisou && !depoisDoDano && !morreuNoDisparo && previsto && (cabeca || cintura);
            String escolha = viva ? ESCOLHA_VIVA_DA_LETAL : comMorte == null ? (cabeca ? "cabeca_do_golpe" : "-") : (previsto ? comMorte : naoLetal).nome();
            abrirGolpe(zumbi, vida, viva ? danoDaViva(pacote, arma, zumbi) : dano, previsto, escolha,
                    adiado ? new Object[] {tiro, acerto, comMorte, naoLetal} : null);
            if (adiado) {
                adiar(zumbi);
                return;
            }
            golpear(tiro, acerto, viva || previsto ? comMorte : naoLetal);
            return;
        }
        Decisao decisao = decidir(classe, categoria, parte, distancia, 0.0f, semente, cortesDe(zumbi));
        if (decisao != null) {
            decididos++;
            aplicar(zumbi, decisao, semente, ox, oy, atacante, arma, false);
        }
    }

    static final String[] CAMPOS_DO_QUADRO = {"zx", "zy", "zfx", "zfy", "ax", "ay", "afx", "afy"};
    static final int QUADRO_NO_AVISO = 11;
    static final int SORTEIO_NO_AVISO = QUADRO_NO_AVISO + CAMPOS_DO_QUADRO.length;
    static final float LONGE_DO_MUNDO = 1.0e6f;
    static final float RUMO_MAXIMO = 1.5f;

    static GoreSequencia.Quadro quadroDoAviso(Object[] doCliente) {
        if (doCliente == null || doCliente.length < QUADRO_NO_AVISO + CAMPOS_DO_QUADRO.length) {
            return null;
        }
        float[] q = new float[CAMPOS_DO_QUADRO.length];
        for (int i = 0; i < q.length; i++) {
            if (!(doCliente[QUADRO_NO_AVISO + i] instanceof Float valor)) {
                return null;
            }
            q[i] = valor;
        }
        return new GoreSequencia.Quadro(q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7]);
    }

    static float distanciaDoGolpe(PlayerHitZombiePacket golpe, GoreSequencia.Quadro doAtacante) {
        return doAtacante != null ? GoreSequencia.distanciaNoChao(doAtacante.zx(), doAtacante.zy(), doAtacante.ax(), doAtacante.ay())
                : golpe.getDistance();
    }

    static long chaveDoGolpe(int zumbi, int atacante, int senha) {
        return ((long) (zumbi & 0xFFFF) << 48) | ((long) (atacante & 0xFFFF) << 32) | (senha & 0xFFFFFFFFL);
    }

    public static void enviarAcerto(IsoPlayer atacante, IsoZombie zumbi, int senha, int vez, GoreAcerto.Acerto acerto, String reacao,
                                    GoreSequencia.Passo passo) {
        try {
            if (!GameClient.client || atacante == null || !atacante.isLocalPlayer() || zumbi == null) {
                return;
            }
            KahluaTable aviso = LuaManager.platform.newTable();
            aviso.rawset("id", (double) zumbi.getOnlineID());
            aviso.rawset("senha", (double) senha);
            aviso.rawset("vez", (double) vez);
            if (reacao != null && !reacao.isEmpty()) {
                aviso.rawset("reacao", reacao);
            }
            if (acerto != null) {
                aviso.rawset("osso", acerto.osso());
                aviso.rawset("fracao", (double) acerto.fracao());
                aviso.rawset("angulo", (double) acerto.angulo());
            }
            if (passo != null) {
                aviso.rawset("entrada", passo.entrada());
                aviso.rawset("fase", (double) passo.fracao());
            }
            int viva = GoreMeioVivo.tirar(zumbi);
            if (viva != 0) {
                aviso.rawset(GoreMeioVivo.CAMPO, (double) viva);
            }
            float dx = zumbi.getX() - atacante.getX();
            float dy = zumbi.getY() - atacante.getY();
            aviso.rawset("dist", Math.hypot(dx, dy));
            aviso.rawset("angz", (double) GorePar.angulo180(GorePar.anguloEntre(zumbi.getForwardDirectionX(), zumbi.getForwardDirectionY(), -dx, -dy)));
            float[] doZumbi = GoreGolpe.frente(zumbi);
            float[] quadro = {zumbi.getX(), zumbi.getY(), doZumbi[0], doZumbi[1], atacante.getX(), atacante.getY(),
                atacante.getForwardDirectionX(), atacante.getForwardDirectionY()};
            for (int i = 0; i < quadro.length; i++) {
                aviso.rawset(CAMPOS_DO_QUADRO[i], (double) quadro[i]);
            }
            GoreRede.pedirNaFilaDoGolpe(atacante, ACERTO, aviso);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static boolean acertoDoCliente(Object jogador, Object pedido) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GameServer.server || !(jogador instanceof IsoPlayer atacante) || !(pedido instanceof KahluaTable aviso)) {
                    return false;
                }
                Object[] lido = lerAcerto(aviso);
                if (lido == null) {
                    return false;
                }
                acertosRecebidos++;
                long chave = chaveDoGolpe((Integer) lido[5], atacante.getOnlineID(), (Integer) lido[6]);
                if (GoreAtraso.acertoChegou(chave, (Long) lido[2])) {
                    return true;
                }
                return guardarAcerto(chave, lido);
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        } finally {
            GoreTempo.terminar("acerto_do_cliente", relogioDoGore);
        }
    }

    static Object[] lerAcerto(KahluaTable aviso) {
        Integer id = GoreRede.inteiro(aviso, "id", 0, Short.MAX_VALUE);
        Integer senha = GoreRede.inteiro(aviso, "senha", 0, GoreHits.MASCARA_DA_SENHA);
        Integer vez = GoreRede.inteiro(aviso, "vez", Byte.MIN_VALUE, 255, 0);
        if (id == null || senha == null || vez == null) {
            GoreRede.invalido("acerto_identidade");
            return null;
        }
        String osso = null;
        if (aviso.rawget("osso") != null) {
            osso = GoreRede.texto(aviso, "osso", 32);
            if (osso == null || GoreAcerto.parteDoOsso(osso) == null) {
                GoreRede.invalido("acerto_osso");
                return null;
            }
        }
        Float fracao = GoreRede.numero(aviso, "fracao", 0.0f, 1.0f, 0.5f);
        Float angulo = GoreRede.numero(aviso, "angulo", (float) -Math.PI * 2.0f, (float) Math.PI * 2.0f, 0.0f);
        if (fracao == null || angulo == null) {
            GoreRede.invalido("acerto_numero");
            return null;
        }
        String reacao = null;
        if (aviso.rawget("reacao") != null && !"".equals(aviso.rawget("reacao"))) {
            reacao = GoreRede.texto(aviso, "reacao", 32);
            if (reacao == null) {
                GoreRede.invalido("acerto_reacao");
                return null;
            }
        }
        GoreSequencia.Passo passo = null;
        if (aviso.rawget("fase") != null || aviso.rawget("entrada") != null) {
            passo = GoreSequencia.passoDoAviso(GoreRede.texto(aviso, "entrada", 64), GoreRede.numero(aviso, "fase", 0.0f, 1.0f));
        }
        Float medidaDist = null;
        Float medidaAng = null;
        if (aviso.rawget("dist") != null || aviso.rawget("angz") != null) {
            Float d = GoreRede.numero(aviso, "dist", 0.0f, GorePar.DISTANCIA_MAXIMA_DA_MEDIDA);
            Float g = GoreRede.numero(aviso, "angz", -180.0f, 180.0f);
            if (d != null && g != null && GorePar.medidaValida(d, g)) {
                medidaDist = d;
                medidaAng = g;
            } else {
                GoreRede.invalido("acerto_medida");
            }
        }
        Integer viva = GoreRede.inteiro(aviso, GoreMeioVivo.CAMPO, 1, GoreMeioVivo.SORTEIO_MAXIMO, 0);
        if (viva == null) {
            GoreRede.invalido("acerto_viva");
            viva = 0;
        }
        Object[] lido = new Object[SORTEIO_NO_AVISO + 1];
        lido[SORTEIO_NO_AVISO] = viva;
        Object[] comeco = {osso, fracao, System.currentTimeMillis(), angulo, reacao, id, senha, vez, passo, medidaDist, medidaAng};
        System.arraycopy(comeco, 0, lido, 0, comeco.length);
        Float[] quadro = new Float[CAMPOS_DO_QUADRO.length];
        boolean algum = false;
        boolean inteiro = true;
        for (int i = 0; i < quadro.length; i++) {
            float teto = CAMPOS_DO_QUADRO[i].length() == 2 ? LONGE_DO_MUNDO : RUMO_MAXIMO;
            algum |= aviso.rawget(CAMPOS_DO_QUADRO[i]) != null;
            quadro[i] = GoreRede.numero(aviso, CAMPOS_DO_QUADRO[i], -teto, teto);
            inteiro &= quadro[i] != null;
        }
        if (inteiro) {
            System.arraycopy(quadro, 0, lido, QUADRO_NO_AVISO, quadro.length);
        } else if (algum) {
            GoreRede.invalido("acerto_quadro");
        }
        return lido;
    }

    static boolean guardarAcerto(long chave, Object[] acerto) {
        synchronized (ACERTOS_ESPERANDO) {
            if (acertosNaFila >= ACERTOS_MAXIMOS) {
                esquecerAcertos(System.currentTimeMillis());
                if (acertosNaFila >= ACERTOS_MAXIMOS) {
                    return GoreRede.invalido("acertos_cheios");
                }
            }
            ACERTOS_ESPERANDO.computeIfAbsent(chave, k -> new java.util.ArrayDeque<>(1)).addLast(acerto);
            acertosNaFila++;
            return true;
        }
    }

    static Object[] tirarAcerto(long chave) {
        synchronized (ACERTOS_ESPERANDO) {
            java.util.ArrayDeque<Object[]> fila = ACERTOS_ESPERANDO.get(chave);
            if (fila == null) {
                return null;
            }
            Object[] acerto = fila.pollFirst();
            if (acerto != null) {
                acertosNaFila--;
            }
            if (fila.isEmpty()) {
                ACERTOS_ESPERANDO.remove(chave);
            }
            return acerto;
        }
    }

    static int acertosEsperando() {
        synchronized (ACERTOS_ESPERANDO) {
            return acertosNaFila;
        }
    }

    static void ferir(Object[] tiro, Object[] acerto) {
        ferir(tiro, acerto, false);
    }

    static void ferir(Object[] tiro, Object[] acerto, boolean complemento) {
        IsoZombie zumbi = (IsoZombie) tiro[0];
        if (zumbi == null) {
            return;
        }
        if (GoreGolpe.ePisao((String) tiro[2])) {
            pisar(zumbi, tiro);
            return;
        }
        GoreAcerto.Acerto doCliente = null;
        if (acerto != null && acerto[0] instanceof String osso) {
            doCliente = new GoreAcerto.Acerto(osso, (Float) acerto[1], GoreAcerto.parteDoOsso(osso), 0.0f,
                    acerto.length > 3 ? (Float) acerto[3] : 0.0f);
        }
        GoreDano.Resultado golpe = marcarFerida(zumbi, tiro, doCliente);
        if (zumbi.isDead() && !(tiro.length > 13 && Boolean.TRUE.equals(tiro[13]))) {
            GoreFerida.registrar(tiro[2] + ":ja_morto");
            return;
        }
        RagdollBodyPart parte = doCliente != null && doCliente.parte() != null ? doCliente.parte() : (RagdollBodyPart) tiro[8];
        if (estourar(zumbi, tiro, parte)) {
            return;
        }
        if (!podeCabeca(tiro) && (parte == RagdollBodyPart.BODYPART_HEAD || doCliente != null && ("Bip01_Head".equals(doCliente.osso())
                || "Bip01_Neck".equals(doCliente.osso())))) {
            cabecasSemMorte++;
            GoreFerida.registrar(tiro[2] + ":cabeca_sem_morte");
            return;
        }
        HandWeapon armaDoGolpe = tiro.length > 11 && tiro[11] instanceof HandWeapon empunhada ? empunhada : null;
        float nimbleDoGolpe = tiro.length > 7 && tiro[7] instanceof IsoGameCharacter quemGolpeia ? quemGolpeia.getNimbleMod() : 1.0f;
        if (ferirBraco(zumbi, tiro, doCliente, parte, golpe, armaDoGolpe, nimbleDoGolpe, complemento)) {
            return;
        }
        GoreFerida.Corte corte = GoreFerida.doGolpe(zumbi, (Classe) tiro[1], (String) tiro[2], (Float) tiro[3], 0.0f, doCliente, parte,
                (Long) tiro[4], golpe, tiro.length > 10 ? (String) tiro[10] : null, GoreFerida.gume(armaDoGolpe), nimbleDoGolpe, true);
        if (corte == null) {
            return;
        }
        decididos++;
        String plano = "Bip01_Neck".equals(corte.osso()) && !jaCortado(zumbi, GoreCabeca.OSSO)
                ? GoreCabeca.escolher(zumbi, (Classe) tiro[1], tiro.length > 10 ? (String) tiro[10] : null, (Long) tiro[4], (Float) tiro[5],
                        (Float) tiro[6]) : null;
        if (plano != null) {
            aplicarCabeca(zumbi, plano, (Classe) tiro[1], (Long) tiro[4], (Float) tiro[5], (Float) tiro[6], (IsoGameCharacter) tiro[7]);
            return;
        }
        aplicarLivre(zumbi, corte, (Classe) tiro[1], (Float) tiro[3], (Long) tiro[4], (Float) tiro[5], (Float) tiro[6],
                (IsoGameCharacter) tiro[7]);
    }

    enum EtapaDoBraco {
        IGUAL, PENDURAR, SOLTAR
    }

    static String cotoveloDoOsso(String osso) {
        return switch (osso) {
            case "Bip01_L_UpperArm", "Bip01_L_Forearm" -> "cotovelo_E";
            case "Bip01_R_UpperArm", "Bip01_R_Forearm" -> "cotovelo_D";
            case null, default -> null;
        };
    }

    static float maiorDano(float[] danos) {
        float maior = 0.0f;
        for (int i = 0; danos != null && i < danos.length; i++) {
            maior = Math.max(maior, danos[i]);
        }
        return maior;
    }

    static RagdollBodyPart parteDaPancada(String categoria, String reacao, boolean letalPrevisto, int estado, boolean deitado, boolean direita,
                                          long semente) {
        RagdollBodyPart doMotor = GoreGolpe.parteDoCorpoACorpo(reacao);
        if (!BRACO_QUE_PENDE || letalPrevisto || deitado || !GorePartes.pancada(categoria)) {
            return doMotor;
        }
        return GorePartes.escolherPancada(reacao, direita, semente).parte();
    }

    static String ossoAcimaDoCotovelo(String cotovelo) {
        return switch (cotovelo) {
            case "cotovelo_E" -> "Bip01_L_UpperArm";
            case "cotovelo_D" -> "Bip01_R_UpperArm";
            case null, default -> null;
        };
    }

    static boolean penduradoSuperado(IsoZombie zumbi, String marca) {
        String osso = switch (marca) {
            case PREFIXO + "cotovelo_E_corpo_pendurado" -> "Bip01_L_UpperArm";
            case PREFIXO + "cotovelo_D_corpo_pendurado" -> "Bip01_R_UpperArm";
            case null, default -> null;
        };
        return osso != null && jaCortado(zumbi, osso);
    }

    static EtapaDoBraco etapaDoBraco(boolean pendurado, boolean emPe, boolean cedeu, boolean laminaElegivel) {
        if (pendurado) {
            return laminaElegivel ? EtapaDoBraco.SOLTAR : EtapaDoBraco.IGUAL;
        }
        return emPe && cedeu ? EtapaDoBraco.PENDURAR : EtapaDoBraco.IGUAL;
    }

    static boolean ferirBraco(IsoZombie zumbi, Object[] tiro, GoreAcerto.Acerto acerto, RagdollBodyPart parte,
                              GoreDano.Resultado golpe, HandWeapon arma, float nimble, boolean complemento) {
        if (!BRACO_QUE_PENDE || !livre || !GoreRede.autoridade() || tiro[1] != Classe.CORPO || golpe == null || arma == null || !(golpe.energia() > 0.0f)) {
            return false;
        }
        String osso = acerto != null ? acerto.osso() : parte == null ? null : SEGMENTO_DA_PARTE.get(parte);
        String cotovelo = cotoveloDoOsso(osso);
        if (cotovelo == null || !GoreOpcoes.corteLiberado(cotovelo)) {
            return false;
        }
        boolean machadoOuLamina = golpe.mecanismo() == GoreDano.Mecanismo.MACHADO || golpe.mecanismo() == GoreDano.Mecanismo.CORTE;
        boolean pancada = golpe.mecanismo() == GoreDano.Mecanismo.PANCADA && !"Unarmed".equals(arma.getType());
        if (!machadoOuLamina && !pancada) {
            return false;
        }
        String raiz = ossoAcimaDoCotovelo(cotovelo);
        boolean cortadoNoAcerto = acerto != null ? jaCortado(zumbi, osso, acerto.fracao()) : jaCortado(zumbi, osso);
        if (complemento || cortesDe(zumbi).contains(cotovelo) || cortadoNoAcerto || jaCortado(zumbi, raiz)) {
            return true;
        }
        String acessorio = nomeDoPendurado(cotovelo);
        if (!GoreCorteLivre.existe(acessorio)) {
            return false;
        }
        boolean preso = GoreCorteLivre.temMarcaNaDecisao(zumbi, acessorio);
        boolean previstoLetal = tiro.length > 16 && Boolean.TRUE.equals(tiro[16]);
        boolean emPe = !letal(zumbi) && !previstoLetal && !zumbi.isOnFloor() && !zumbi.isCrawling() && !zumbi.isKnockedDown();
        if (!emPe && !preso) {
            return false;
        }
        long semente = (Long) tiro[4];
        float gume = GoreFerida.gume(arma);
        String reacao = tiro.length > 10 ? (String) tiro[10] : null;
        boolean laminaElegivel = preso && machadoOuLamina && GoreFerida.lamina(golpe.mecanismo(), golpe.energia() * gume, osso,
                reacao, !emPe, GoreFerida.limiar(nimble), GoreFerida.regua(osso)) > 0.0f;
        GoreFerida.Corte cedeu = null;
        if (!preso) {
            if (pancada) {
                float fracao = acerto != null ? acerto.fracao() : 0.25f + 0.5f * GoreSemente.uniforme(semente, 360);
                cedeu = GoreFerida.somarPancada(zumbi, cotovelo, raiz, fracao,
                        golpe.energia() * GoreOpcoes.fatorDoCorte() * GorePartes.pesoDaPancada((String) tiro[2]), LIMIAR_DA_PANCADA);
            } else {
                cedeu = GoreFerida.doGolpe(zumbi, Classe.CORPO, (String) tiro[2], (Float) tiro[3], 0.0f, acerto, parte, semente, golpe, reacao,
                        gume, nimble, true);
            }
        }
        EtapaDoBraco etapa = etapaDoBraco(preso, emPe, cedeu != null, laminaElegivel);
        float x = (Float) tiro[5];
        float y = (Float) tiro[6];
        if (etapa == EtapaDoBraco.PENDURAR) {
            aplicar(zumbi, new Decisao(cotovelo, false, true, false), semente, x, y, (IsoGameCharacter) tiro[7], arma, false);
        } else if (etapa == EtapaDoBraco.SOLTAR) {
            aplicarLivre(zumbi, new GoreFerida.Corte(raiz, FRACAO_DO_COTOVELO, golpe.energia()), Classe.CORPO, (Float) tiro[3],
                    semente, x, y, (IsoGameCharacter) tiro[7]);
        }
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_progressao_braco", "z=" + zumbi.getOnlineID() + "|lado=" + cotovelo + "|mudanca=" + etapa
                    + "|mecanismo=" + golpe.mecanismo() + "|osso=" + osso + "|energia=" + GoreRegistro.num(golpe.energia())
                    + "|pendia=" + preso + "|em_pe=" + emPe + "|semente=" + semente + "|acumulado_pancada="
                    + GoreRegistro.num(GoreFerida.acumuladoDaPancada(zumbi, cotovelo)) + "|limiar_pancada=" + GoreRegistro.num(LIMIAR_DA_PANCADA));
        }
        return true;
    }

    static void aplicarCabeca(IsoZombie zumbi, String plano, Classe classe, long semente, float deX, float deY,
                              IsoGameCharacter matador) {
        if (jaCortado(zumbi, GoreCabeca.OSSO) || !GoreCorteLivre.marcarItem(zumbi, GoreCorteLivre.marcaDaCabeca(plano, false), semente,
                deX, deY)) {
            return;
        }
        livres++;
        aplicados++;
        GoreFerida.registrar("cabeca:" + plano);
        decapitados++;
        Decisao decisao = new Decisao("pescoco", classe != Classe.CORPO);
        sangrarCoto(zumbi, "pescoco");
        if (GoreRede.autoridade()) {
            GoreManchas.corte(zumbi, decisao, semente, deX, deY);
            try {
                soltarParteCabeca(zumbi, plano, decisao, semente, deX, deY);
            } catch (ReflectiveOperationException erro) {
                falhar(erro);
            }
        }
    }

    static boolean tirarDoMembro(IsoZombie zumbi, String junta) {
        Set<String> locais = ROUPAS.getOrDefault(junta, Set.of());
        ItemVisuals doZumbi = zumbi.getItemVisuals();
        return !locais.isEmpty() && doZumbi != null && doZumbi.removeIf(v -> {
            String local = local(v);
            return local != null && locais.contains(local);
        });
    }

    static boolean tirarDoMembro(IsoZombie zumbi, Set<String> locais) {
        ItemVisuals doZumbi = zumbi.getItemVisuals();
        return !locais.isEmpty() && doZumbi != null && doZumbi.removeIf(v -> {
            String local = local(v);
            return local != null && locais.contains(local);
        });
    }

    static Set<String> roupasDaCintura(float fracao) {
        Set<String> sai = new java.util.HashSet<>(ROUPAS.get(GorePartes.CINTURA));
        if (Math.round(fracao * 100.0f) >= PONTO_DO_COS) {
            sai.addAll(COS_DA_CINTURA);
        }
        return sai;
    }

    static float jeito(long semente) {
        int faixa = Math.min(FAIXAS_DO_JEITO - 1, (int) (GoreSemente.uniforme(semente, CANAL_DO_JEITO) * FAIXAS_DO_JEITO));
        return (faixa + 0.5f) / FAIXAS_DO_JEITO;
    }

    static void meioCorpo(IsoZombie zumbi) {
        if (zumbi == null || GameServer.server || zumbi.getGameVariablesInternal() == null) {
            return;
        }
        String marca = zumbi.isDead() ? null : GoreVivo.marcaDaCintura(zumbi);
        boolean meio = marca != null;
        if (meio) {
            float jeito = jeito(GoreCorteLivre.sementeDaMarca(marca));
            if (jeito != zumbi.getVariableFloat(VARIAVEL_DO_JEITO, -1.0f)) {
                zumbi.setVariable(VARIAVEL_DO_JEITO, jeito);
            }
        }
        if (meio != zumbi.getVariableBoolean(VARIAVEL_DO_MEIO_CORPO)) {
            zumbi.setVariable(VARIAVEL_DO_MEIO_CORPO, meio);
        }
    }

    static void soltarCintura(IsoZombie zumbi, GoreFerida.Corte corte, long semente) {
        if (nascerMetadeDeBaixo(zumbi, corte, semente)) {
            return;
        }
        entregarAoTronco(zumbi, levarRoupas(zumbi, roupasDaCintura(corte.fracao()), false));
        presosParaOTronco(zumbi, new GoreCorteLivre.Pedido(corte.osso(), corte.fracao(), true));
    }

    static boolean nascerMetadeDeBaixo(IsoZombie zumbi, GoreFerida.Corte corte, long semente) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GoreMetadeBaixo.Nascimento n = GoreMetadeBaixo.planejar(zumbi, corte, semente);
            if (n == null) {
                return false;
            }
            IsoGridSquare quadrado = IsoWorld.instance == null || IsoWorld.instance.currentCell == null ? null
                    : IsoWorld.instance.currentCell.getGridSquare(n.x(), n.y(), zumbi.getZ());
            if (quadrado == null) {
                GoreMetadeBaixo.recusar("sem_quadrado");
                return false;
            }
            IsoZombie dubleDaParte = duble(zumbi);
            IsoDeadBody parte = new IsoDeadBody(dubleDaParte, true, false);
            campo("characterOnlineId").setShort(parte, (short) -1);
            dubleDaParte.releaseAnimationPlayer();
            parte.animationPlayer = null;
            parte.setFakeDead(false);
            parte.setReanimateTime(-1.0f);
            parte.setFallOnFront("brucos".equals(n.linha().pose()));
            marcasDaVidaForaDoPedaco += tirarMarcasDoCadaver(parte.getHumanVisual(), n.marca());
            GoreCorteLivre.colocar(parte.getHumanVisual(), n.marca());
            if (!GoreMetadeBaixo.posar(parte, n)) {
                return false;
            }
            GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(corte.osso(), corte.fracao(), true);
            Roupas roupas = levarRoupas(zumbi, roupasDaCintura(corte.fracao()), true);
            vestirParte(parte, roupas, daParte);
            tirarFixosQueForam(zumbi, daParte);
            entregarAoTronco(zumbi, roupas);
            parte.setX(n.x());
            parte.setY(n.y());
            parte.setZ(zumbi.getZ());
            parte.setForwardDirectionAngle(n.angulo());
            GoreMetadeBaixo.marcar(parte, n);
            parte.getModData().rawset(GorePedaco.CHAVE_DO_DONO, (double) GoreRede.chave(zumbi));
            GorePedaco.dono(parte, zumbi);
            parte.setSquare(quadrado);
            parte.setCurrent(quadrado);
            GoreSemSaque.decidir(parte);
            GoreJogo.porNoChao(quadrado, parte);
            levarPresos(zumbi, parte, daParte);
            if (GameServer.server) {
                GameServer.sendCorpse(parte);
            }
            partesLivres++;
            partes++;
            GoreMetadeBaixo.nasceu(zumbi, parte, n);
            return true;
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar(erro);
            return false;
        } finally {
            GoreTempo.terminar("metade_baixo", relogioDoGore);
        }
    }

    static DeadBodyAtlas.BodyTexture[] prepararCartasDaQueda(IsoDeadBody corpo,
                                                            zombie.core.skinnedmodel.animation.TwistableBoneTransform[][] poses) {
        try {
            if (DeadBodyAtlas.instance == null || corpo == null || poses == null || poses.length == 0) {
                return null;
            }
            DeadBodyAtlas.BodyTexture[] cartas = new DeadBodyAtlas.BodyTexture[poses.length + 1];
            DeadBodyAtlas.BodyTexture repouso = corpo.getAtlasTexture();
            if (repouso == null) {
                repouso = DeadBodyAtlas.instance.getBodyTexture(corpo);
                cartasDesenhadas++;
            }
            cartas[0] = repouso;
            Field ossos = GoreMetadeBaixo.campoDosOssos();
            Object fim = ossos.get(corpo);
            Object clipe = corpo.getModData().rawget(GorePose.CHAVE_DO_CLIPE);
            try {
                for (int k = 0; k < poses.length; k++) {
                    ossos.set(corpo, poses[k]);
                    DeadBodyAtlas.BodyTexture livre = CARTAS_LIVRES.pegar();
                    if (livre != null) {
                        redesenharLivre(livre, corpo);
                        cartas[k + 1] = livre;
                    } else if (CARTAS_LIVRES.criar()) {
                        corpo.getModData().rawset(GorePose.CHAVE_DO_CLIPE, clipe + "_queda" + k);
                        cartas[k + 1] = DeadBodyAtlas.instance.getBodyTexture(corpo);
                        corpo.getModData().rawset(GorePose.CHAVE_DO_CLIPE, clipe);
                    } else {
                        cartas[k + 1] = repouso;
                    }
                    cartasDesenhadas++;
                }
            } finally {
                ossos.set(corpo, fim);
                corpo.getModData().rawset(GorePose.CHAVE_DO_CLIPE, clipe);
            }
            DeadBodyAtlas.instance.render();
            return cartas;
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    static void usarCartaDaQueda(IsoDeadBody corpo, DeadBodyAtlas.BodyTexture carta) {
        try {
            Field campo = campoDaCarta;
            if (campo == null) {
                campo = IsoDeadBody.class.getDeclaredField("atlasTex");
                campo.setAccessible(true);
                campoDaCarta = campo;
            }
            campo.set(corpo, carta);
            cartasGiradas++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void terminarCartasDaQueda(IsoDeadBody corpo, DeadBodyAtlas.BodyTexture[] cartas) {
        if (cartas == null || cartas.length == 0) {
            return;
        }
        usarCartaDaQueda(corpo, cartas[0]);
        GoreSombra.procurarOsso(corpo);
        devolverCartas(cartas, CARTAS_LIVRES);
    }

    static boolean tirarDaCabeca(IsoZombie zumbi, String plano) {
        Set<String> locais = GoreCabeca.ROUPAS.getOrDefault(plano, Set.of());
        ItemVisuals doZumbi = zumbi.getItemVisuals();
        return doZumbi != null && doZumbi.removeIf(v -> {
            String local = local(v);
            return local != null && locais.contains(local);
        });
    }

    static int pedacosDaCabeca(Classe classe, String categoria, String regiao, int pedacosParciais, boolean critico, boolean letal) {
        if (!"cabeca".equals(regiao)) {
            return 0;
        }
        if (classe == Classe.ESCOPETA) {
            return pedacosParciais > 0 ? PEDACOS_DA_ESCOPETA : 0;
        }
        if (classe != Classe.CORPO || !critico || !letal) {
            return 0;
        }
        return "Blunt".equals(categoria) ? PEDACOS_DO_ESTOURO_GRANDE : "SmallBlunt".equals(categoria) ? PEDACOS_DO_ESTOURO : 0;
    }

    static boolean critico(Object[] tiro) {
        return tiro.length > 14 && Boolean.TRUE.equals(tiro[14]);
    }

    static boolean depoisDoDano(Object[] tiro) {
        return tiro.length > 15 && Boolean.TRUE.equals(tiro[15]);
    }

    static boolean letal(IsoZombie zumbi) {
        return zumbi.isDead() || zumbi.getHealth() <= 0.0f;
    }

    static boolean estourar(IsoZombie zumbi, Object[] tiro, RagdollBodyPart parte) {
        String regiao = parte == RagdollBodyPart.BODYPART_HEAD ? "cabeca" : null;
        if (pedacosDaCabeca((Classe) tiro[1], (String) tiro[2], regiao, 0, estouroNaMorte(tiro), true) <= 0 || jaCortado(zumbi, "Bip01_Neck")) {
            return false;
        }
        if (letal(zumbi) || depoisDoDano(tiro)) {
            return estourarNaMorte(zumbi, tiro, letal(zumbi));
        }
        if (GoreEvento.guardarEstouro(zumbi, tiro)) {
            estourosEsperando++;
        }
        return false;
    }

    static boolean estourarNaMorte(IsoZombie zumbi, Object[] tiro, boolean letal) {
        if (GoreGolpe.ePisao((String) tiro[2])) {
            return pisarCabeca(zumbi, tiro, letal);
        }
        int pedacos = pedacosDaCabeca((Classe) tiro[1], (String) tiro[2], "cabeca", 0, estouroNaMorte(tiro), letal);
        return pedacos > 0 && estourarInteiro(zumbi, (Long) tiro[4], (Float) tiro[5], (Float) tiro[6], (String) tiro[2], pedacos, null, false,
                false);
    }

    static RagdollBodyPart parteDoPisao(int alvo, long semente) {
        if (alvo == 1) {
            return RagdollBodyPart.BODYPART_HEAD;
        }
        if (alvo == 2) {
            return GoreSemente.uniforme(semente, 442) < 0.5f ? RagdollBodyPart.BODYPART_LEFT_LOWER_LEG : RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG;
        }
        return RagdollBodyPart.BODYPART_SPINE;
    }

    static String ossoDoPisao(RagdollBodyPart parte) {
        return switch (parte) {
            case BODYPART_LEFT_LOWER_LEG -> "Bip01_L_Calf";
            case BODYPART_RIGHT_LOWER_LEG -> "Bip01_R_Calf";
            case BODYPART_LEFT_UPPER_LEG -> "Bip01_L_Thigh";
            case BODYPART_RIGHT_UPPER_LEG -> "Bip01_R_Thigh";
            default -> "Bip01_Spine";
        };
    }

    static int estagio(boolean mandibula, boolean pele) {
        return mandibula ? 3 : pele ? 2 : 1;
    }

    static GoreFeridaVisivel.Ferida feridaDoPisao(Object dono) {
        GoreFeridaVisivel.Ferida maior = null;
        for (GoreFeridaVisivel.Ferida f : GoreFeridaVisivel.de(dono)) {
            if (GoreCabeca.OSSO.equals(f.osso()) && f.tipo() == GoreFeridaVisivel.PANCADA && f.nivel() >= PELE_ABERTA
                    && (maior == null || f.dano() > maior.dano())) {
                maior = f;
            }
        }
        return maior;
    }

    static boolean temPlano(IsoZombie zumbi, String plano) {
        for (GoreCorteLivre.Pedido feito : GoreCorteLivre.pedidosDaDecisao(zumbi)) {
            if (plano.equals(feito.plano())) {
                return true;
            }
        }
        return false;
    }

    static int estagioDoPisao(IsoZombie zumbi) {
        return estagio(temPlano(zumbi, "mandibula"), feridaDoPisao(zumbi) != null);
    }

    static boolean cabecaParaEstourar(IsoZombie zumbi) {
        for (GoreCorteLivre.Pedido feito : feitosNoZumbi(zumbi)) {
            if (naCabeca(feito.osso()) && !"mandibula".equals(feito.plano())) {
                return false;
            }
        }
        return true;
    }

    static final String ESTOURO_DO_PISAO = "estouro";

    static String desfechoDoPisao(boolean letal, int estagio, long semente, int chance, float fx, float fy, float vx, float vy) {
        if (letal) {
            return estouraNoPisao(semente, chance) ? ESTOURO_DO_PISAO : GoreCabeca.doPisao(fx, fy, vx, vy);
        }
        return estagio == 1 ? "pele" : estagio == 2 ? "mandibula" : "ferida";
    }

    static boolean estouraNoPisao(long semente, int chance) {
        return GoreSemente.uniforme(semente, 440) * 100.0f < chance;
    }

    static float anguloNaCabecaDeitada(boolean deBrucos) {
        return deBrucos ? (float) Math.PI : 0.0f;
    }

    static float anguloDoPisao(IsoZombie zumbi, float deX, float deY) {
        float[] radial = {deX - zumbi.getX(), deY - zumbi.getY(), 0.0f};
        float[] frente = {zumbi.getForwardDirectionX(), zumbi.getForwardDirectionY(), 0.0f};
        return GoreAcerto.anguloNoQuadro(new float[] {0.0f, 0.0f, 1.0f}, radial, frente, new float[] {0.0f, 0.0f, 1.0f});
    }

    static void pisar(IsoZombie zumbi, Object[] tiro) {
        RagdollBodyPart parte = (RagdollBodyPart) tiro[8];
        long semente = (Long) tiro[4];
        pisoes++;
        if (parte == RagdollBodyPart.BODYPART_HEAD) {
            if (!GoreOpcoes.pisaoAbreCabeca()) {
                return;
            }
            if (letal(zumbi) || depoisDoDano(tiro)) {
                pisarCabeca(zumbi, tiro, letal(zumbi));
                return;
            }
            if (GoreEvento.guardarEstouro(zumbi, tiro)) {
                estourosEsperando++;
            } else {
                pisarCabeca(zumbi, tiro, letal(zumbi));
            }
            return;
        }
        GoreFeridaVisivel.ferir(zumbi, ossoDoPisao(parte), 0.35f + 0.3f * GoreSemente.uniforme(semente, 441),
                anguloDoPisao(zumbi, (Float) tiro[5], (Float) tiro[6]), GoreFeridaVisivel.PANCADA, PERNA_DO_PISAO, 0.0f, semente);
        pisoesNaPerna += parte == RagdollBodyPart.BODYPART_SPINE ? 0 : 1;
    }

    static boolean pisarCabeca(IsoZombie zumbi, Object[] tiro, boolean letal) {
        long semente = (Long) tiro[4];
        float deX = (Float) tiro[5];
        float deY = (Float) tiro[6];
        if (!GoreOpcoes.pisaoAbreCabeca()) {
            return false;
        }
        String desfecho = desfechoDoPisao(letal, estagioDoPisao(zumbi), semente, GoreOpcoes.chanceDoPisao(), zumbi.getForwardDirectionX(),
                zumbi.getForwardDirectionY(), deX - zumbi.getX(), deY - zumbi.getY());
        if (letal) {
            pisoesLetais++;
            if (ESTOURO_DO_PISAO.equals(desfecho)
                    && estourarInteiro(zumbi, semente, deX, deY, GoreGolpe.PISAO, PEDACOS_DO_PISAO, null, false, true)) {
                return true;
            }
            return cabecaDoPisao(zumbi, ESTOURO_DO_PISAO.equals(desfecho) ? GoreCabeca.doPisao(zumbi.getForwardDirectionX(),
                    zumbi.getForwardDirectionY(), deX - zumbi.getX(), deY - zumbi.getY()) : desfecho, semente, deX, deY);
        }
        if ("mandibula".equals(desfecho) && cabecaDoPisao(zumbi, "mandibula", semente, deX, deY)) {
            GorePreFratura.guardarUsadas(zumbi, "cabeca", new int[][] {GoreCabeca.celulasDoPlano(zumbi.isFemale(), "mandibula")});
            pisoesNaMandibula++;
            return true;
        }
        GoreFeridaVisivel.Ferida aberta = feridaDoPisao(zumbi);
        float fracao = aberta != null ? aberta.fracao() : 0.55f;
        float angulo = aberta != null ? aberta.angulo() : anguloNaCabecaDeitada(zumbi.isFallOnFront() || zumbi.isCrawling());
        GoreFeridaVisivel.ferir(zumbi, GoreCabeca.OSSO, fracao, angulo, GoreFeridaVisivel.PANCADA, aberta == null ? PELE_DO_PISAO : CRESCE_NO_PISAO,
                0.0f, semente, 0.0f, escalaDoPisao(aberta));
        if (aberta == null) {
            pisoesNaPele++;
        } else {
            pisoesNaFerida++;
        }
        return true;
    }

    static float escalaDoPisao(GoreFeridaVisivel.Ferida aberta) {
        return aberta == null ? 1.0f : Math.min(ESCALA_MAXIMA_DO_PISAO, aberta.escala() + ALARGA_NO_PISAO);
    }

    static boolean cabecaDoPisao(IsoZombie zumbi, String plano, long semente, float deX, float deY) {
        if (!cabecaParaEstourar(zumbi) || temPlano(zumbi, plano)
                || !GoreCorteLivre.marcarItem(zumbi, GoreCorteLivre.marcaDaCabeca(plano, false), semente, deX, deY)) {
            return false;
        }
        livres++;
        aplicados++;
        GoreFerida.registrar("pisao:" + plano);
        sangrarCoto(zumbi, "pescoco");
        if (GoreRede.autoridade()) {
            Decisao decisao = new Decisao("pescoco", false);
            GoreManchas.corte(zumbi, decisao, semente, deX, deY);
            try {
                soltarParteCabeca(zumbi, plano, decisao, semente, deX, deY, rumoRente(0, 1, semente));
            } catch (ReflectiveOperationException erro) {
                falhar(erro);
            }
        }
        return true;
    }

    static float[] rumoRente(int i, int n, long semente) {
        float[] r = rumoDoPedaco(i, n, false, semente);
        float altura = VOO_RENTE * (1.0f + 0.5f * GoreSemente.uniforme(semente, 443));
        return new float[] {r[0], r[1] * 0.9f, altura, r[3], ALTURA_RENTE};
    }

    static boolean estourarNaEscopeta(IsoZombie zumbi, Object[] tiro, String osso, float fracao, int pedacosParciais) {
        int pedacos = pedacosDaCabeca((Classe) tiro[1], (String) tiro[2], GorePreFratura.regiaoDoAcerto(osso, fracao), pedacosParciais, false,
                false);
        return pedacos > 0 && estourarInteiro(zumbi, (Long) tiro[4], (Float) tiro[5], (Float) tiro[6], "escopeta", pedacos,
                (IsoGameCharacter) tiro[7], true, false);
    }

    static float[] rumoDoPedaco(int i, int n, boolean forte, long semente) {
        float a = (i + GoreSemente.uniforme(semente, 336)) / Math.max(1, n);
        float desvio = (GoreSemente.uniforme(semente, 337) < 0.5f ? -1.0f : 1.0f) * (float) Math.PI * a * a;
        float u = GoreSemente.uniforme(semente, 338);
        float longe = (forte ? LONGE_DA_ESCOPETA + 1.3f * u : LONGE_DO_TACO + 0.8f * u) * (0.6f + 0.4f * (float) Math.cos(desvio));
        float altura = forte ? ALTURA_DO_VOO_DA_ESCOPETA * (1.0f + 0.5f * GoreSemente.uniforme(semente, 339))
                : ALTURA_DO_VOO_DO_TACO * (1.0f + FAIXA_DO_TACO * GoreSemente.uniforme(semente, 339));
        float giro = (GoreSemente.uniforme(semente, 335) < 0.5f ? -1.0f : 1.0f) * (float) (2.0 * Math.PI) / DURACAO_DO_VOO;
        return new float[] {desvio, longe, altura, giro};
    }

    static boolean estourarInteiro(IsoZombie zumbi, long semente, float deX, float deY, String rotulo, int pedacos, IsoGameCharacter matador,
                                   boolean forte, boolean rente) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!cabecaParaEstourar(zumbi) || !GoreCorteLivre.marcar(zumbi, "Bip01_Neck", ESTOURO_NO_PESCOCO, semente, deX, deY)) {
                return false;
            }
            livres++;
            aplicados++;
            estouros++;
            GoreFerida.registrar(rotulo + ":Bip01_Head:ESTOURO:" + pedacos);
            sangrarCoto(zumbi, "pescoco");
            if (GoreRede.autoridade()) {
                entregarAoTronco(zumbi, levarRoupas(zumbi, ROUPAS.getOrDefault("pescoco", Set.of()), false, false));
                presosParaOTronco(zumbi, new GoreCorteLivre.Pedido("Bip01_Neck", ESTOURO_NO_PESCOCO, true));
                tirarFixosQueForam(zumbi, new GoreCorteLivre.Pedido("Bip01_Neck", ESTOURO_NO_PESCOCO, true));
                GoreManchas.estouro(zumbi, semente, deX, deY);
                estourarCabeca(zumbi, semente, deX, deY, pedacos, forte, rente);
                GoreChapeu.soltarPendente(zumbi);
            }
            return true;
        } finally {
            GoreTempo.terminar("estouro_inteiro", relogioDoGore);
        }
    }

    static final Map<RagdollBodyPart, String> SEGMENTO_DA_PARTE = Map.ofEntries(
            Map.entry(RagdollBodyPart.BODYPART_HEAD, "Bip01_Head"), Map.entry(RagdollBodyPart.BODYPART_SPINE, "Bip01_Spine"),
            Map.entry(RagdollBodyPart.BODYPART_PELVIS, "Bip01_Pelvis"),
            Map.entry(RagdollBodyPart.BODYPART_LEFT_UPPER_ARM, "Bip01_L_UpperArm"),
            Map.entry(RagdollBodyPart.BODYPART_RIGHT_UPPER_ARM, "Bip01_R_UpperArm"),
            Map.entry(RagdollBodyPart.BODYPART_LEFT_LOWER_ARM, "Bip01_L_Forearm"),
            Map.entry(RagdollBodyPart.BODYPART_RIGHT_LOWER_ARM, "Bip01_R_Forearm"),
            Map.entry(RagdollBodyPart.BODYPART_LEFT_UPPER_LEG, "Bip01_L_Thigh"),
            Map.entry(RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG, "Bip01_R_Thigh"),
            Map.entry(RagdollBodyPart.BODYPART_LEFT_LOWER_LEG, "Bip01_L_Calf"),
            Map.entry(RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG, "Bip01_R_Calf"));

    static GoreDano.Resultado marcarFerida(IsoZombie zumbi, Object[] tiro, GoreAcerto.Acerto doCliente) {
        Classe classe = (Classe) tiro[1];
        String categoria = (String) tiro[2];
        long semente = (Long) tiro[4];
        String osso = doCliente != null ? doCliente.osso() : SEGMENTO_DA_PARTE.get((RagdollBodyPart) tiro[8]);
        if (osso == null) {
            osso = "Bip01_Spine";
        }
        if (corteAcima(GoreCorteLivre.pedidosDaDecisao(zumbi), osso) != null) {
            feridasAlemDoCorte++;
            return null;
        }
        float fracao = doCliente != null ? doCliente.fracao() : 0.3f + 0.4f * GoreSemente.uniforme(semente, 370);
        boolean membro = osso.endsWith("UpperArm") || osso.endsWith("Forearm") || osso.endsWith("Thigh") || osso.endsWith("Calf");
        float[] eixo = {0.0f, 0.0f, membro ? -1.0f : 1.0f};
        float[] radial = {(Float) tiro[5] - zumbi.getX(), (Float) tiro[6] - zumbi.getY(), 0.0f};
        float[] frente = {zumbi.getForwardDirectionX(), zumbi.getForwardDirectionY(), 0.0f};
        float doAtirador = GoreAcerto.anguloNoQuadro(eixo, radial, frente, new float[] {0.0f, 0.0f, 1.0f});
        float angulo = doCliente != null ? doCliente.angulo()
                : classe == Classe.CORPO ? doAtirador + (GoreSemente.uniforme(semente, 371) - 0.5f) * 0.6f : doAtirador;
        float obliquo = (float) Math.atan2(Math.sin(angulo - doAtirador), Math.cos(angulo - doAtirador));
        String reacao = tiro.length > 10 ? (String) tiro[10] : null;
        float giro = "HeadTop".equals(reacao) || "Uppercut".equals(reacao) ? 1.5708f : (GoreSemente.uniforme(semente, 372) - 0.5f) * 0.5f;
        GoreDano.Arma daArma = tiro.length > 11 && tiro[11] instanceof HandWeapon empunhada ? GoreDano.daArma(empunhada) : null;
        if (daArma != null && daArma.mecanismo() != GoreDano.Mecanismo.NENHUM) {
            GoreDano.Resultado r = ferirPelaArma(zumbi, daArma, osso, fracao, angulo, obliquo, giro, (Float) tiro[3], semente,
                    tiro.length > 12 ? (float[]) tiro[12] : null);
            boolean cabecaBarrada = !podeCabeca(tiro) && ("Bip01_Head".equals(osso) || "Bip01_Neck".equals(osso));
            if (r != null && r.pedacos() > 0 && !cabecaBarrada && !estourarNaEscopeta(zumbi, tiro, osso, fracao, r.pedacos())) {
                estourarCelulas(zumbi, osso, fracao, angulo, r.pedacos(), semente, (Float) tiro[5], (Float) tiro[6]);
            }
            return r;
        }
        int tipo;
        float dano;
        if (classe == Classe.CORPO) {
            tipo = "Axe".equals(categoria) ? GoreFeridaVisivel.MACHADO
                    : "LongBlade".equals(categoria) || "SmallBlade".equals(categoria) || "Spear".equals(categoria) ? GoreFeridaVisivel.CORTE
                    : GoreFeridaVisivel.PANCADA;
            dano = Math.max(0.8f, GoreFerida.forca(classe, categoria, (Float) tiro[3], 0.0f) * 1.2f);
        } else if (classe == Classe.CARRO) {
            tipo = GoreFeridaVisivel.PANCADA;
            dano = 2.0f;
        } else {
            tipo = GoreFeridaVisivel.BALA;
            dano = 1.0f;
        }
        if (classe == Classe.ESCOPETA) {
            for (int p = 0; p < 3; p++) {
                float desvio = (GoreSemente.uniforme(semente, 390 + p) - 0.5f) * 0.9f;
                GoreFeridaVisivel.ferir(zumbi, osso, fracao + (GoreSemente.uniforme(semente, 380 + p) - 0.5f) * 0.18f, angulo + desvio, tipo,
                        (Float) tiro[3] <= 3.0f ? 1.6f : 0.9f, giro, semente ^ (0x51L * (p + 1)), obliquo + desvio);
            }
        } else {
            GoreFeridaVisivel.ferir(zumbi, osso, fracao, angulo, tipo, dano, giro, semente, tipo == GoreFeridaVisivel.BALA ? obliquo : 0.0f);
        }
        if (classe == Classe.FUZIL && Math.abs(obliquo) < OBLIQUO_DA_SAIDA) {
            ferirSaida(zumbi, osso, fracao, angulo, obliquo, giro, semente, 1.0f, 1.0f);
        }
        return null;
    }

    static boolean atravessa(GoreDano.Mecanismo mecanismo, boolean fuzil, String osso, float nivel, float obliquo) {
        if (mecanismo != GoreDano.Mecanismo.BALA || Math.abs(obliquo) >= OBLIQUO_DA_SAIDA) {
            return false;
        }
        return fuzil ? nivel >= NIVEL_DO_FUZIL_PARA_ATRAVESSAR : OSSOS_FINOS.contains(osso) && nivel >= NIVEL_PARA_ATRAVESSAR;
    }

    static float anguloDaSaida(float angulo, float obliquo) {
        return angulo + (float) Math.PI - 2.0f * obliquo;
    }

    static float nivelDaSaida(float nivelDaEntrada) {
        return Math.max(NIVEL_MINIMO_DA_SAIDA, Math.min(1.0f, nivelDaEntrada));
    }

    static void ferirSaida(IsoZombie zumbi, String osso, float fracao, float angulo, float obliquo, float giro, long semente, float nivel,
                           float escala) {
        GoreFeridaVisivel.ferir(zumbi, osso, fracao, anguloDaSaida(angulo, obliquo), GoreFeridaVisivel.BALA,
                nivelDaSaida(nivel) * GoreDano.teto(GoreFeridaVisivel.BALA), giro,
                semente ^ 0xE817L, -obliquo, escala * ESCALA_DA_SAIDA);
        saidas++;
    }

    static GoreDano.Resultado ferirPelaArma(IsoZombie zumbi, GoreDano.Arma arma, String osso, float fracao, float angulo, float obliquo,
                                            float giro, float distancia, long semente, float[] danos) {
        GoreDano.Resultado r = danos != null ? GoreDano.ferimentoReal(arma, danos, distancia, osso)
                : GoreDano.ferimento(arma, GoreDano.danoDoGolpe(arma, semente), distancia, osso, GoreDano.critico(arma, semente));
        if (r == null || r.nivel() <= 0.0f) {
            return r;
        }
        boolean redonda = r.tipo() == GoreFeridaVisivel.BALA;
        GoreFeridaVisivel.ferir(zumbi, osso, fracao, angulo, r.tipo(), r.nivel() * GoreDano.teto(r.tipo()), giro, semente, redonda ? obliquo : 0.0f,
                r.escala());
        for (int p = 0; p < r.satelites(); p++) {
            float desvio = (GoreSemente.uniforme(semente, 390 + p) - 0.5f) * 1.1f;
            GoreFeridaVisivel.ferir(zumbi, osso, fracao + (GoreSemente.uniforme(semente, 380 + p) - 0.5f) * 0.3f, angulo + desvio,
                    GoreFeridaVisivel.BALA, r.nivelDosSatelites() * GoreDano.teto(GoreFeridaVisivel.BALA), giro, semente ^ (0x51L * (p + 1)),
                    obliquo + desvio, 0.5f);
        }
        if (atravessa(r.mecanismo(), arma.fuzil(), osso, r.nivel(), obliquo)) {
            ferirSaida(zumbi, osso, fracao, angulo, obliquo, giro, semente, r.nivel(), r.escala());
        }
        GoreFerida.registrar(String.format(java.util.Locale.ROOT, "%s:%s:%s:e%.2f:n%.2f:s%.2f%s%s%s", arma.nome(), osso, r.mecanismo(), r.energia(),
                r.nivel(), r.escala(), danos != null ? ":REAL" : ":SCRIPT", r.fratura() ? ":FRATURA" : "",
                r.pedacos() > 0 ? ":PEDACOS" + r.pedacos() : ""));
        return r;
    }

    static void esquecerAcertos(long agora) {
        synchronized (ACERTOS_ESPERANDO) {
            java.util.Iterator<java.util.ArrayDeque<Object[]>> filas = ACERTOS_ESPERANDO.values().iterator();
            while (filas.hasNext()) {
                java.util.ArrayDeque<Object[]> fila = filas.next();
                int antes = fila.size();
                fila.removeIf(a -> agora - (Long) a[2] >= VALIDADE_DO_ACERTO);
                acertosNaFila -= antes - fila.size();
                if (fila.isEmpty()) {
                    filas.remove();
                }
            }
        }
    }

    static String paiDoOsso(String osso) {
        if (osso == null) {
            return null;
        }
        if (osso.startsWith("Bip01_L_Finger")) {
            return "Bip01_L_Hand";
        }
        if (osso.startsWith("Bip01_R_Finger")) {
            return "Bip01_R_Hand";
        }
        if (osso.startsWith("Bip01_L_Toe")) {
            return "Bip01_L_Foot";
        }
        if (osso.startsWith("Bip01_R_Toe")) {
            return "Bip01_R_Foot";
        }
        if (osso.endsWith("_Thigh") || "Bip01_Pelvis".equals(osso)) {
            return GoreCorteLivre.OSSO_DA_CINTURA;
        }
        if (osso.startsWith("Bip01_Dress")) {
            return "Bip01_Pelvis";
        }
        return PAI_DO_OSSO.get(osso);
    }

    static GoreCorteLivre.Pedido corteAcima(List<GoreCorteLivre.Pedido> cortes, String osso) {
        if (cortes == null || cortes.isEmpty()) {
            return null;
        }
        for (String acima = paiDoOsso(osso); acima != null; acima = paiDoOsso(acima)) {
            for (GoreCorteLivre.Pedido corte : cortes) {
                if (corte.plano() == null && acima.equals(corte.osso())) {
                    return corte;
                }
            }
        }
        return null;
    }

    static GoreCorteLivre.Pedido corteAcima(IsoZombie zumbi, String osso) {
        return zumbi == null ? null : corteAcima(GoreCorteLivre.pedidosDoVisual(zumbi.getHumanVisual()), osso);
    }

    static float[] pontoNoOsso(float[] origem, float[] filho, float fracao) {
        if (filho == null) {
            return origem;
        }
        return new float[] {origem[0] + (filho[0] - origem[0]) * fracao, origem[1] + (filho[1] - origem[1]) * fracao,
            origem[2] + (filho[2] - origem[2]) * fracao};
    }

    static boolean jaCortado(IsoZombie zumbi, String osso, float ponto) {
        boolean cabeca = naCabeca(osso);
        java.util.Set<String> feitos = new java.util.HashSet<>();
        for (GoreCorteLivre.Pedido feito : feitosNoZumbi(zumbi)) {
            boolean mesmoOsso = feito.osso().equals(osso);
            if (mesmoOsso && (cabeca || feito.plano() != null || GoreCorteLivre.OSSO_DA_CINTURA.equals(osso) || feito.fracao() <= ponto)
                    || !mesmoOsso && cabeca && naCabeca(feito.osso())) {
                return true;
            }
            feitos.add(feito.osso());
        }
        return GoreCorteLivre.cortadoAcima(osso, feitos);
    }

    static boolean jaCortado(IsoZombie zumbi, String osso) {
        boolean cabeca = naCabeca(osso);
        java.util.Set<String> feitos = new java.util.HashSet<>();
        for (GoreCorteLivre.Pedido feito : feitosNoZumbi(zumbi)) {
            if (feito.osso().equals(osso) || cabeca && naCabeca(feito.osso())) {
                return true;
            }
            feitos.add(feito.osso());
        }
        return GoreCorteLivre.cortadoAcima(osso, feitos);
    }

    static String bordaDaCintura(Classe classe, boolean explosao, long semente) {
        float sorteio = GoreSemente.uniforme(semente, CANAL_DA_BORDA);
        if (explosao) {
            return GoreCorteLivre.BORDA_DERRAMADA;
        }
        return switch (classe) {
            case CORPO -> sorteio < LIMPA_NA_LAMINA ? GoreCorteLivre.BORDA_LIMPA : GoreCorteLivre.BORDA_RASGADA;
            case ESCOPETA -> sorteio < DERRAMADA_NA_ESCOPETA ? GoreCorteLivre.BORDA_DERRAMADA : GoreCorteLivre.BORDA_RASGADA;
            case CARRO -> GoreCorteLivre.BORDA_DERRAMADA;
            default -> GoreCorteLivre.BORDA_RASGADA;
        };
    }

    static boolean naCabeca(String osso) {
        return "Bip01_Neck".equals(osso) || GoreCabeca.OSSO.equals(osso);
    }

    static void aplicarLivre(IsoZombie zumbi, GoreFerida.Corte corte, Classe classe, float distancia, long semente, float deX,
                             float deY, IsoGameCharacter matador) {
        aplicarLivre(zumbi, corte, classe, false, distancia, semente, deX, deY, matador);
    }

    static void aplicarLivre(IsoZombie zumbi, GoreFerida.Corte corte, Classe classe, boolean explosao, float distancia, long semente,
                             float deX, float deY, IsoGameCharacter matador) {
        if (jaCortado(zumbi, corte.osso(), corte.fracao())) {
            return;
        }
        boolean cintura = GoreCorteLivre.OSSO_DA_CINTURA.equals(corte.osso());
        String junta = GoreFerida.JUNTA.get(corte.osso());
        if (junta == null || !(cintura ? GoreCorteLivre.marcarItem(zumbi, GoreCorteLivre.marcaDaCintura(corte.fracao(), false,
                bordaDaCintura(classe, explosao, semente), semente), semente, deX, deY)
                : GoreCorteLivre.marcar(zumbi, corte.osso(), corte.fracao(), semente, deX, deY))) {
            return;
        }
        livres++;
        aplicados++;
        boolean cabeca = "pescoco".equals(junta);
        Decisao decisao = new Decisao(junta, classe != Classe.CORPO, false,
                classe == Classe.ESCOPETA && distancia <= EXPLODE_ATE && !cabeca);
        sangrarCoto(zumbi, junta);
        if (corte.osso().endsWith("_Thigh") || corte.osso().endsWith("_Calf")) {
            semPerna(zumbi, corte.osso());
            rastejantes++;
            if (GoreRede.autoridade()) {
                ferirToraxDoRastejante(zumbi, classe, semente);
            }
        } else if (cintura) {
            GoreQuedaMeio.decidir(zumbi, semente);
            semPerna(zumbi, corte.osso());
            meiosCorpos++;
            GoreTrilha.cortou(zumbi);
        }
        if (GoreRede.autoridade()) {
            GoreManchas.corte(zumbi, decisao, semente, deX, deY);
            if (cintura) {
                soltarCintura(zumbi, corte, semente);
                return;
            }
            try {
                soltarParteLivre(zumbi, corte, decisao, semente, deX, deY);
            } catch (ReflectiveOperationException erro) {
                falhar(erro);
            }
        }
    }

    public static void depoisDoGolpe(Object pacote) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GameServer.server || !(pacote instanceof PlayerHitZombiePacket golpe)
                        || !(golpe.getTargetCharacter() instanceof IsoZombie zumbi)) {
                    return;
                }
                fecharGolpe(zumbi);
                GoreEvento.fechar(zumbi);
                GoreRastejo.depoisDoGolpe(zumbi, golpe.getHandWeapon());
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("golpe_depois", relogioDoGore);
        }
    }

    static float danoNoVanilla(HandWeapon arma, float[] danos) {
        float soma = 0.0f;
        for (int i = 0; danos != null && i < danos.length; i++) {
            soma += danos[i];
        }
        if (arma == null) {
            return soma;
        }
        try {
            return zombie.CombatManager.getInstance().applyGlobalDamageReductionMultipliers(arma, soma);
        } catch (Throwable erro) {
            return soma;
        }
    }

    static boolean letalNoVanilla(IsoZombie zumbi, IsoGameCharacter atacante, float vida, float dano, boolean morreuNoDisparo, boolean depoisDoDano) {
        if (morreuNoDisparo || letal(zumbi)) {
            return true;
        }
        if (depoisDoDano || zumbi.isInvulnerable() || atacante instanceof IsoPlayer jogador && jogador.isDoShove() && !jogador.isAimAtFloor()) {
            return false;
        }
        return letalPelaConta(vida, dano);
    }

    static boolean letalPelaConta(float vida, float dano) {
        return dano > 0.0f && vida - dano <= 0.0f;
    }

    static boolean podeCabeca(Object[] tiro) {
        return tiro.length <= 16 || Boolean.TRUE.equals(tiro[16]) || tiro[0] instanceof IsoZombie zumbi && letal(zumbi);
    }

    static boolean estouroNaMorte(Object[] tiro) {
        return tiro.length > 4 && tiro[2] instanceof String categoria && tiro[4] instanceof Long semente && GorePartes.estouro(categoria, semente);
    }

    static void golpear(Object[] tiro, Object[] acerto, GorePartes.Escolha escolha) {
        if (escolha == null) {
            ferir(tiro, acerto);
            meioNoEstrondo(tiro, acerto);
            return;
        }
        Object[] principal = tiro.clone();
        principal[8] = escolha.parte();
        ferir(principal, acerto);
        if (escolha.membro() != null) {
            Object[] membro = tiro.clone();
            membro[8] = escolha.membro();
            ferir(membro, null, true);
        }
        if (GorePartes.CINTURA.equals(escolha.nome())) {
            decidirCintura(tiro, acerto, true);
        } else if (GorePartes.FERIDA.equals(escolha.nome())) {
            decidirCintura(tiro, acerto, false);
        }
    }

    static boolean decidirCintura(Object[] tiro, Object[] acerto, boolean letal) {
        if (!(tiro[0] instanceof IsoZombie zumbi) || !(tiro.length > 11 && tiro[11] instanceof HandWeapon arma)) {
            return false;
        }
        boolean viva = letal && vivaDaLetal(tiro);
        GoreDano.Arma daArma = GoreDano.daArma(arma);
        long semente = (Long) tiro[4];
        float fracao = fracaoDaCintura(tiro, acerto);
        float energia = energiaDoGolpe(tiro);
        String motivo = motivoDaCintura(zumbi, arma, tiro, acerto, letal, viva);
        if (motivo != null) {
            CINTURAS_RECUSADAS.merge((viva ? "viva_da_letal_" : letal ? "letal_" : "viva_") + motivo, 1, Integer::sum);
            return false;
        }
        if (viva) {
            cinturasVivasDaLetal++;
        } else if (letal) {
            cinturasLetais++;
        } else {
            cinturasVivas++;
        }
        GoreFerida.registrar(String.format(java.util.Locale.ROOT, "cintura:%s:e%.2f:%s:z%d", viva ? "viva_da_letal" : letal ? "letal" : "viva",
                energia, daArma.mecanismo(), zumbi.getOnlineID()));
        if (!letal || viva) {
            GoreQuedaMeio.emPeNoGolpe(viva ? zumbi : null);
            try {
                aplicarLivre(zumbi, new GoreFerida.Corte(GoreCorteLivre.OSSO_DA_CINTURA, fracao, energia), (Classe) tiro[1],
                        arma.getExplosionPower() > 0, (Float) tiro[3], semente, (Float) tiro[5], (Float) tiro[6], (IsoGameCharacter) tiro[7]);
            } finally {
                GoreQuedaMeio.emPeNoGolpe(null);
            }
        }
        return true;
    }

    static boolean vivaDaLetal(Object[] tiro) {
        return tiro.length > VIVA_DA_LETAL && Boolean.TRUE.equals(tiro[VIVA_DA_LETAL]);
    }

    static float fracaoDaCintura(Object[] tiro, Object[] acerto) {
        return acerto != null && acerto.length > 1 && GoreCorteLivre.OSSO_DA_CINTURA.equals(acerto[0]) && acerto[1] instanceof Float doCliente
                ? doCliente
                : 0.3f + 0.4f * GoreSemente.uniforme((Long) tiro[4], 370);
    }

    static float energiaDoGolpe(Object[] tiro) {
        float energia = 0.0f;
        if (tiro.length > 12 && tiro[12] instanceof float[] danos) {
            for (float d : danos) {
                energia = Math.max(energia, d);
            }
        }
        return energia;
    }

    static float sorteioDaCintura(long semente) {
        return 0.85f + 0.3f * GoreSemente.uniforme(semente, 470);
    }

    static String motivoDaCintura(IsoZombie zumbi, HandWeapon arma, Object[] tiro, Object[] acerto, boolean letal, boolean viva) {
        GoreDano.Arma daArma = GoreDano.daArma(arma);
        return motivoDaCintura(daArma == null ? null : daArma.mecanismo(), GoreFerida.gume(arma), tiro.length > 10 ? (String) tiro[10] : null,
                GoreMeioVivo.noChaoAntesDoGolpe(zumbi.isOnFloor(), zumbi.isCrawling(), zumbi.isKnockedDown(), viva), letal, viva, critico(tiro),
                fracaoDaCintura(tiro, acerto),
                energiaDoGolpe(tiro), sementeDaCintura(tiro, viva), (!letal || viva) && GoreVivo.pernaDoCorpo(zumbi));
    }

    static String motivoDaCintura(GoreDano.Mecanismo mecanismo, float gume, String reacao, boolean deitado, boolean letal, boolean viva,
                                  boolean critico, float fracao, float energia, long semente, boolean pernaCortada) {
        if (mecanismo == null) {
            return "arma";
        }
        boolean vertical = GorePartes.vertical(reacao);
        String motivo = GoreFerida.cinturaRecusada(mecanismo, vertical, deitado, letal, critico, fracao);
        if (motivo == null && !GoreFerida.cortaCintura(mecanismo, energia, gume, vertical, sorteioDaCintura(semente))) {
            motivo = "energia";
        }
        if (motivo == null && (!letal || viva) && pernaCortada) {
            motivo = "perna_cortada";
        }
        return motivo;
    }

    static long sementeDaCintura(Object[] tiro, boolean viva) {
        return viva && tiro.length > SORTEIO_DA_VIVA && tiro[SORTEIO_DA_VIVA] instanceof Long doCliente ? doCliente : (Long) tiro[4];
    }

    static boolean vivaPodeNascer(boolean servidor, boolean comPacote, boolean pisou, boolean depoisDoDano, boolean morreuNoDisparo) {
        return servidor && comPacote && !pisou && !depoisDoDano && !morreuNoDisparo;
    }

    static boolean cinturaVivaDaLetal(IsoZombie zumbi, HandWeapon arma, Object[] tiro, Object[] acerto) {
        return !GoreVivo.cinturaDoCorpo(zumbi) && motivoDaCintura(zumbi, arma, tiro, acerto, true, true) == null;
    }

    static final float ESCOPETA_A_QUEIMA_ROUPA = 1.5f;
    static final float ESCOPETA_NO_MEIO_ATE = 2.5f;
    static final float CHANCE_DA_ESCOPETA_NO_MEIO = 0.7f;
    static final float CHANCE_DA_ESCOPETA_MAIS_LONGE = 0.3f;
    static final float ESTOURO_NO_CENTRO = 1.5f;
    static final float CHANCE_DO_ESTOURO_NO_CENTRO = 0.8f;
    static final float CHANCE_DO_ESTOURO_PERTO = 0.3f;
    static final int CANAL_DO_MEIO_NO_ESTRONDO = 486;
    static final Set<String> TRONCO_DO_TIRO = Set.of("Bip01_Spine", "Bip01_Spine1", "Bip01_Pelvis");
    private static volatile long meiosDaEscopeta;
    private static volatile long meiosDoEstouro;
    private static volatile long meiosDoEstrondoLetais;
    private static volatile long meiosDoEstrondoSemMarca;
    private static final Map<String, Integer> MEIOS_DO_ESTRONDO_RECUSADOS = new java.util.concurrent.ConcurrentSkipListMap<>();

    static String contagemDoEstrondo() {
        return "meios_da_escopeta=" + meiosDaEscopeta + " meios_do_estouro=" + meiosDoEstouro + " meios_do_estrondo_letais=" + meiosDoEstrondoLetais
                + " meios_do_estrondo_sem_marca=" + meiosDoEstrondoSemMarca + " meios_do_estrondo_recusados="
                + MEIOS_DO_ESTRONDO_RECUSADOS.toString().replace(" ", "");
    }

    static float chanceDoMeio(boolean estouro, Classe classe, float distancia) {
        if (!(distancia >= 0.0f)) {
            return 0.0f;
        }
        if (estouro) {
            return distancia <= ESTOURO_NO_CENTRO ? CHANCE_DO_ESTOURO_NO_CENTRO : distancia <= EXPLODE_ATE ? CHANCE_DO_ESTOURO_PERTO : 0.0f;
        }
        if (classe != Classe.ESCOPETA) {
            return 0.0f;
        }
        return distancia <= ESCOPETA_A_QUEIMA_ROUPA ? CHANCE_DA_ESCOPETA_NO_MEIO
                : distancia <= ESCOPETA_NO_MEIO_ATE ? CHANCE_DA_ESCOPETA_MAIS_LONGE : 0.0f;
    }

    static boolean noTronco(String osso, RagdollBodyPart daReacao) {
        return daReacao != null ? daReacao == RagdollBodyPart.BODYPART_SPINE || daReacao == RagdollBodyPart.BODYPART_PELVIS
                : osso != null && TRONCO_DO_TIRO.contains(osso);
    }

    static String motivoDoMeio(boolean estouro, Classe classe, float distancia, String osso, RagdollBodyPart parte, boolean deitado,
                               boolean pernaCortada, boolean opcao, float sorteio, float fator) {
        if (!estouro && classe != Classe.ESCOPETA) {
            return "arma";
        }
        if (!opcao) {
            return "opcao";
        }
        float chance = chanceDoMeio(estouro, classe, distancia);
        if (!(chance > 0.0f)) {
            return distancia >= 0.0f ? "longe" : "sem_centro";
        }
        if (!estouro && !noTronco(osso, parte)) {
            return "fora_do_tronco";
        }
        if (deitado) {
            return "deitado";
        }
        if (pernaCortada) {
            return "perna_cortada";
        }
        return sorteio < Math.min(1.0f, chance * fator) ? null : "sorteio";
    }

    static float distanciaAoCentro(float x, float y, float cx, float cy) {
        return (float) Math.hypot(x - cx, y - cy);
    }

    static boolean armadilhaDaArma(List<zombie.iso.IsoObject> objetos, HandWeapon arma) {
        for (int i = 0; objetos != null && i < objetos.size(); i++) {
            if (objetos.get(i) instanceof zombie.iso.objects.IsoTrap armadilha && armadilha.getHandWeapon() == arma) {
                return true;
            }
        }
        return false;
    }

    static float[] centroDoEstouro(IsoZombie zumbi, HandWeapon arma) {
        IsoGridSquare aqui = zumbi.getCurrentSquare();
        if (aqui != null && IsoWorld.instance != null && IsoWorld.instance.currentCell != null) {
            int raio = (int) Math.ceil(EXPLODE_ATE);
            for (int dx = -raio; dx <= raio; dx++) {
                for (int dy = -raio; dy <= raio; dy++) {
                    IsoGridSquare q = IsoWorld.instance.currentCell.getGridSquare(aqui.getX() + dx, aqui.getY() + dy, aqui.getZ());
                    if (q != null && (armadilhaDaArma(q.getObjects(), arma) || armadilhaDaArma(q.getSpecialObjects(), arma))) {
                        return new float[] {q.getX() + 0.5f, q.getY() + 0.5f};
                    }
                }
            }
        }
        return GoreGolpe.noEstouro(arma) ? new float[] {GoreGolpe.origemX(arma, zumbi), GoreGolpe.origemY(arma, zumbi)} : null;
    }

    static boolean meioNoEstrondo(Object[] tiro, Object[] acerto) {
        if (!(tiro[0] instanceof IsoZombie zumbi) || !(tiro.length > 16 && tiro[11] instanceof HandWeapon arma)) {
            return false;
        }
        boolean estouro = arma.getExplosionPower() > 0;
        Classe classe = (Classe) tiro[1];
        if (!estouro && classe != Classe.ESCOPETA) {
            return false;
        }
        float[] centro = estouro ? centroDoEstouro(zumbi, arma) : null;
        float distancia = !estouro ? (Float) tiro[3] : centro == null ? -1.0f : distanciaAoCentro(zumbi.getX(), zumbi.getY(), centro[0], centro[1]);
        long semente = (Long) tiro[4];
        String rotulo = estouro ? "estouro" : "escopeta";
        String motivo = motivoDoMeio(estouro, classe, distancia, acerto != null && acerto.length > 0 && acerto[0] instanceof String osso ? osso : null,
                GoreGolpe.parteDoTiro(tiro.length > 10 ? (String) tiro[10] : null), GoreMeioVivo.noChaoAntesDoGolpe(zumbi.isOnFloor(), zumbi.isCrawling(), zumbi.isKnockedDown(), depoisDoDano(tiro)),
                GoreVivo.pernaDoCorpo(zumbi), GoreOpcoes.corteLiberado(GorePartes.CINTURA), GoreSemente.uniforme(semente, CANAL_DO_MEIO_NO_ESTRONDO),
                GoreOpcoes.fatorDoCorte());
        if (motivo == null && jaCortado(zumbi, GoreCorteLivre.OSSO_DA_CINTURA)) {
            motivo = "ja_cortado";
        }
        if (motivo != null) {
            MEIOS_DO_ESTRONDO_RECUSADOS.merge(rotulo + "_" + motivo, 1, Integer::sum);
            return false;
        }
        boolean previsto = Boolean.TRUE.equals(tiro[16]) || letal(zumbi);
        GoreQuedaMeio.emPeNoGolpe(zumbi);
        try {
            aplicarLivre(zumbi, new GoreFerida.Corte(GoreCorteLivre.OSSO_DA_CINTURA, fracaoDaCintura(tiro, acerto), energiaDoGolpe(tiro)), classe,
                    estouro, (Float) tiro[3], semente, (Float) tiro[5], (Float) tiro[6], (IsoGameCharacter) tiro[7]);
        } finally {
            GoreQuedaMeio.emPeNoGolpe(null);
        }
        if (!jaCortado(zumbi, GoreCorteLivre.OSSO_DA_CINTURA)) {
            meiosDoEstrondoSemMarca++;
            return false;
        }
        if (estouro) {
            meiosDoEstouro++;
        } else {
            meiosDaEscopeta++;
        }
        if (previsto) {
            meiosDoEstrondoLetais++;
        }
        GoreFerida.registrar(String.format(java.util.Locale.ROOT, "cintura:%s:d%.2f:%s:z%d", rotulo, distancia, previsto ? "letal" : "viva",
                zumbi.getOnlineID()));
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_meio_estrondo", "z=" + zumbi.getOnlineID() + "|tipo=" + rotulo + "|arma=" + limpoDoRegistro(arma.getFullType())
                    + "|dist=" + GoreRegistro.num(distancia) + "|letal_previsto=" + previsto + "|morto=" + letal(zumbi) + "|em="
                    + GoreRegistro.pos(zumbi.getX(), zumbi.getY()));
        }
        return true;
    }

    static float fatorDoLimite(float vida, float aplicado) {
        if (!(vida > 0.0f) || !(aplicado > 0.0f)) {
            return 0.0f;
        }
        return Math.min(1.0f, vida * (1.0f - SOBRA_DA_VIDA) / aplicado);
    }

    static boolean limitarDano(PlayerHit pacote, HandWeapon arma, float vida) {
        if (pacote == null || !(vida > 0.0f)) {
            return false;
        }
        List<?> hits = null;
        float[] antes = null;
        try {
            if (GoreHits.morteInstantanea(GoreHits.reacao(pacote))) {
                limitesRecusados++;
                return false;
            }
            hits = GoreHits.lista(pacote);
            float[] lidos = new float[hits.size()];
            float soma = 0.0f;
            for (int i = 0; i < lidos.length; i++) {
                Object hit = hits.get(i);
                lidos[i] = hit == null || GoreHits.ignorado(hit) ? Float.NaN : GoreHits.dano(hit);
                if (!Float.isNaN(lidos[i]) && !(lidos[i] >= 0.0f && lidos[i] <= GoreHits.DANO_MAXIMO_DO_FIO)) {
                    limitesRecusados++;
                    return false;
                }
                soma += Float.isNaN(lidos[i]) ? 0.0f : lidos[i];
            }
            float fator = fatorDoLimite(vida, danoNoVanilla(arma, new float[] {soma}));
            if (!(fator > 0.0f)) {
                limitesRecusados++;
                return false;
            }
            antes = lidos;
            float novaSoma = 0.0f;
            for (int i = 0; i < antes.length; i++) {
                if (!Float.isNaN(antes[i])) {
                    GoreHits.definirDano(hits.get(i), antes[i] * fator);
                    novaSoma += antes[i] * fator;
                }
            }
            float aplicado = danoNoVanilla(arma, new float[] {novaSoma});
            if (!letalPelaConta(vida, aplicado) && GoreMeioVivo.sobraNoFio(vida - aplicado)) {
                danosLimitados++;
                return true;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
        restaurarDanos(hits, antes);
        limitesRecusados++;
        return false;
    }

    static void restaurarDanos(List<?> hits, float[] antes) {
        for (int i = 0; hits != null && antes != null && i < antes.length && i < hits.size(); i++) {
            if (!Float.isNaN(antes[i])) {
                try {
                    GoreHits.definirDano(hits.get(i), antes[i]);
                } catch (Throwable erro) {
                    falhar(erro);
                }
            }
        }
    }

    static void abrirGolpe(IsoZombie zumbi, float vida, float dano, boolean previsto, String escolha, Object[] adiado) {
        if (GoreRede.autoridade() && zumbi != null) {
            GOLPES.put(zumbi, new Object[] {vida, dano, previsto, escolha, adiado, System.currentTimeMillis(), zumbi.getOnlineID()});
        }
    }

    static void adiar(IsoZombie zumbi) {
        GoreFerida.registrar("finalizacao_adiada:z" + zumbi.getOnlineID());
    }

    public static void antesDaMorte(Object personagem) {
        if (!GameServer.server || !(personagem instanceof IsoZombie zumbi) || !GoreChave.ligado()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        try {
            fecharNaMorte(zumbi);
        } finally {
            GoreTempo.terminar("golpe_morte", relogioDoGore);
        }
    }

    static void fecharNaMorte(IsoZombie zumbi) {
        try {
            fecharGolpe(zumbi, "morte");
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void fecharGolpe(IsoZombie zumbi) {
        fecharGolpe(zumbi, "depois");
    }

    static void fecharGolpe(IsoZombie zumbi, String onde) {
        Object[] g = zumbi == null ? null : GOLPES.remove(zumbi);
        if (g == null) {
            return;
        }
        boolean morreu = letal(zumbi);
        boolean previsto = (Boolean) g[2];
        String aplicada = "-";
        if (g[4] instanceof Object[] adiado) {
            Object[] tiro = ((Object[]) adiado[0]).clone();
            GorePartes.Escolha escolha = (GorePartes.Escolha) (morreu ? adiado[2] : adiado[3]);
            tiro[16] = morreu;
            if (morreu) {
                tiro[13] = Boolean.TRUE;
                finalizacoesAdiadas++;
            }
            golpear(tiro, (Object[]) adiado[1], escolha);
            aplicada = escolha == null ? (morreu ? "cabeca_do_golpe" : "sem_cabeca") : escolha.nome();
        }
        if (previsto == morreu) {
            previsoesCertas++;
        } else {
            previsoesErradas++;
        }
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_golpe_letal", "z=" + g[6] + "|vida=" + GoreRegistro.num((Float) g[0]) + "|dano="
                    + GoreRegistro.num((Float) g[1]) + "|previsto=" + previsto + "|morreu=" + morreu + "|escolha=" + g[3] + "|aplicada=" + aplicada
                    + "|no=" + onde);
        }
    }

    static void vencerGolpes(long agora) {
        if (GOLPES.isEmpty()) {
            return;
        }
        synchronized (GOLPES) {
            GOLPES.values().removeIf(g -> agora - (Long) g[5] > GOLPE_ABERTO_MS);
        }
    }

    public static void carroDaRede(Object pacote, Object personagem) {
        try {
            if (!GoreRede.autoridade() || !ativo() || !(pacote instanceof VehicleHit batida) || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            boolean soSangue = !GoreOpcoes.atropelo();
            BaseVehicle carro = batida.getVehicle();
            if (carro == null) {
                return;
            }
            if (soSangue) {
                GoreManchas.batidaDoCarro(zumbi, carro.getX(), carro.getY(), carro.getId());
                return;
            }
            float dx = zumbi.getX() - carro.getX();
            float dy = zumbi.getY() - carro.getY();
            float n = (float) Math.sqrt(dx * dx + dy * dy);
            if (n < 1.0e-3f) {
                dx = 1.0f;
                dy = 0.0f;
                n = 1.0f;
            }
            doCarro(zumbi, carro.getImpactVelocity(), GoreSemente.misturar(GoreRede.chave(zumbi), carro.getId(), 0, 0, 7), dx / n,
                    dy / n);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void doCarro(Object personagem, float velocidade, long semente, float dx, float dy) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreRede.autoridade() || !ativo() || !(personagem instanceof IsoZombie zumbi)) {
                    return;
                }
                if (livre) {
                    String perna = (GoreSemente.uniforme(semente, 321) < 0.5f ? "Bip01_L_" : "Bip01_R_")
                            + (GoreSemente.uniforme(semente, 320) < 0.5f ? "Calf" : "Thigh");
                    GoreFerida.Corte corte = GoreFerida.somar(zumbi, perna, 0.3f + 0.4f * GoreSemente.uniforme(semente, 322),
                            GoreFerida.forca(Classe.CARRO, "carro", 0.0f, velocidade));
                    if (corte != null) {
                        decididos++;
                        aplicarLivre(zumbi, corte, Classe.CARRO, 0.0f, semente, zumbi.getX() - dx, zumbi.getY() - dy, null);
                    }
                    return;
                }
                Decisao decisao = decidir(Classe.CARRO, "carro", null, 0.0f, velocidade, semente, cortesDe(zumbi));
                if (decisao != null) {
                    decididos++;
                    aplicar(zumbi, decisao, semente, zumbi.getX() - dx, zumbi.getY() - dy, null, null, false);
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("carro_corte", relogioDoGore);
        }
    }

    public static void cadaverNasceu(Object personagem, Object corpo) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GoreFeridaVisivel.cadaverNasceu(personagem, corpo);
            GoreDesenho.trocou(personagem, corpo);
            try {
                if (!GoreChave.ligado() || !golpeAberto() || !(personagem instanceof IsoZombie zumbi) || !(corpo instanceof IsoDeadBody cadaver)) {
                    return;
                }
                GoreCadaver.nasceu(zumbi, cadaver);
                GoreDesenho.cartaDoZumbiNoTronco(zumbi, cadaver);
                if (desligado) {
                    cadaveresSemCorte++;
                    return;
                }
                GoreDesenho.nasceu(zumbi, cadaver);
                GoreCadaver3D.nasceu(cadaver);
                GoreManchas.pocaDoCadaver(zumbi, cadaver);
                conferirRoupa(zumbi, cadaver, "morte");
                GoreVerdade.cadaverNasceu(zumbi, cadaver);
                HumanVisual doZumbi = zumbi.getHumanVisual();
                HumanVisual doCadaver = cadaver.getHumanVisual();
                if (doZumbi == null || doCadaver == null || doZumbi == doCadaver) {
                    return;
                }
                for (ItemVisual coto : doZumbi.getBodyVisuals()) {
                    String nome = coto.getClothingItemName();
                    if (nome != null && (nome.startsWith(PREFIXO) || nome.startsWith(GoreCorteLivre.MARCA))) {
                        doCadaver.addBodyVisualFromClothingItemName(nome);
                    }
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("morte_cadaver_nasceu", relogioDoGore);
        }
    }

    static void conferirRoupa(IsoZombie zumbi, IsoDeadBody cadaver, String quando) {
        ItemVisuals doCadaver = new ItemVisuals();
        cadaver.getItemVisuals(doCadaver);
        int doZumbi = zumbi.getItemVisuals().size();
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar(GameServer.server ? "srv_nasceu" : "cli_nasceu", "z=" + GorePose.idDaMorte(zumbi) + "|quando=" + quando + "|roupas_zumbi="
                    + doZumbi + "|roupas_cadaver=" + doCadaver.size() + "|outfit=" + zumbi.getOutfitName() + "|marcas="
                    + GoreRegistro.marcas(cadaver));
        }
        if (doZumbi > 0 && doCadaver.size() < doZumbi) {
            cadaveresSemRoupa++;
            ultimoSemRoupa = quando + ":" + doZumbi + ">" + doCadaver.size() + (GameServer.server ? ":servidor" : ":cliente");
        }
    }

    static List<String> cortesDe(IsoZombie zumbi) {
        Lido lido = ler(zumbi, zumbi.getHumanVisual());
        return lido == null ? List.of() : lido.cortes();
    }

    static List<String> penduradosDe(Object dono) {
        HumanVisual visual = dono instanceof IsoZombie zumbi ? zumbi.getHumanVisual()
                : dono instanceof IsoDeadBody cadaver ? cadaver.getHumanVisual() : null;
        Lido lido = ler(dono, visual);
        return lido == null ? List.of() : lido.pendurados();
    }

    static boolean mataNaHora(Decisao decisao) {
        return decisao != null && "pescoco".equals(decisao.corte());
    }

    static final float CHANCE_DO_TORAX_NO_RASTEJANTE = 0.15f;

    static float[] toraxDoRastejante(long semente, Classe classe) {
        if (GoreSemente.uniforme(semente, 460) >= CHANCE_DO_TORAX_NO_RASTEJANTE) {
            return null;
        }
        int tipo = classe != Classe.CORPO ? GoreFeridaVisivel.BALA
                : GoreSemente.uniforme(semente, 465) < 0.5f ? GoreFeridaVisivel.CORTE : GoreFeridaVisivel.MACHADO;
        return new float[] {0.45f + 0.30f * GoreSemente.uniforme(semente, 462), (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 463)), tipo,
            0.85f + 0.15f * GoreSemente.uniforme(semente, 461), (GoreSemente.uniforme(semente, 464) - 0.5f) * 0.5f};
    }

    static void ferirToraxDoRastejante(IsoZombie zumbi, Classe classe, long semente) {
        float[] torax = toraxDoRastejante(semente, classe);
        if (torax == null) {
            return;
        }
        int tipo = (int) torax[2];
        GoreFeridaVisivel.ferir(zumbi, "Bip01_Spine", torax[0], torax[1], tipo, torax[3] * GoreDano.teto(tipo), torax[4], semente ^ 0x70A7L);
        toraxNosRastejantes++;
    }

    static void semPerna(IsoZombie zumbi) {
        semPerna(zumbi, zumbi == null ? null : GoreVivo.ossoDaPerna(zumbi));
    }

    static void semPerna(IsoZombie zumbi, String osso) {
        if (zumbi == null || zumbi.isDead()) {
            return;
        }
        zumbi.setBecomeCrawler(true);
        zumbi.setCanWalk(false);
        if (!zumbi.isCrawling() && !zumbi.isOnFloor() && !GoreRede.remoto(zumbi) && !GameServer.server && !GoreQuedaMeio.vem(zumbi)
                && !caindoPeloGore(zumbi) && !(GoreRede.solo() && GoreEvento.aberto(zumbi) != null)) {
            derrubarPelaPerna(zumbi, osso);
            derrubadosSemPerna++;
        }
        meioCorpo(zumbi);
    }

    static String quedaDaPerna(String osso) {
        return osso != null && osso.contains("_R_") ? QUEDA_DA_PERNA_DIREITA : QUEDA_DA_PERNA_ESQUERDA;
    }

    static String reacaoDaQueda(String estado, String atual, String osso) {
        if (atual != null && REACOES_QUE_DERRUBAM.contains(atual)) {
            return atual;
        }
        if (ESTADO_DA_REACAO.equalsIgnoreCase(estado)) {
            return quedaDaPerna(osso);
        }
        return osso != null && osso.contains("_R_") ? QUEDA_DE_PE_DIREITA : QUEDA_DE_PE_ESQUERDA;
    }

    static boolean caindoPeloGore(IsoZombie zumbi) {
        String casa = GoreDerruba.casaEmCurso(zumbi);
        List<GoreQuedas.Clipe> clipes = casa == null ? null : GoreQuedas.casas().get(casa);
        return casa != null && (clipes == null || clipes.isEmpty() || clipes.get(0).batida() >= 0.0f);
    }

    static void derrubarPelaPerna(IsoZombie zumbi, String osso) {
        zumbi.setStaggerBack(false);
        zumbi.setUsePhysicHitReaction(false);
        String estado = zumbi.getCurrentActionContextStateName();
        String antes = zumbi.getHitReaction();
        String reacao = reacaoDaQueda(estado, antes, osso);
        zumbi.setHitReaction(reacao);
        zumbi.setKnockedDown(true);
        zumbi.setHitForce(1.0f);
        zumbi.reportEvent(EVENTO_DA_QUEDA);
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_perna_queda", "z=" + zumbi.getOnlineID() + "|estado=" + estado + "|reacao_antes=" + antes + "|reacao=" + reacao
                    + "|osso=" + osso);
        }
    }

    static boolean tirarPendurado(HumanVisual visual, String corte) {
        String nome = nomeDoPendurado(corte);
        ItemVisuals corpo = visual.getBodyVisuals();
        boolean tirou = false;
        for (int i = corpo.size() - 1; i >= 0; i--) {
            if (nome.equals(corpo.get(i).getClothingItemName())) {
                corpo.remove(i);
                tirou = true;
            }
        }
        return tirou;
    }

    static void aplicar(IsoZombie zumbi, Decisao decisao, long semente, float deX, float deY, IsoGameCharacter matador,
                        HandWeapon arma, boolean aplicador) {
        HumanVisual visual = zumbi.getHumanVisual();
        if (visual == null) {
            return;
        }
        boolean estado = !aplicador || GameClient.client;
        boolean efeitos = aplicador && GoreRede.apresentacao();
        boolean jaPendurado = penduradosDe(zumbi).contains(decisao.corte());
        if (decisao.pendurado()) {
            String marca = nomeDoPendurado(decisao.corte());
            if (livre && (!PENDURAVEIS.contains(decisao.corte()) || !GoreOpcoes.corteLiberado(decisao.corte())
                    || jaCortado(zumbi, ossoAcimaDoCotovelo(decisao.corte())) || cortesDe(zumbi).contains(decisao.corte())
                    || GoreCorteLivre.temMarcaNaDecisao(zumbi, marca) || !GoreCorteLivre.existe(marca))) {
                return;
            }
            if (jaPendurado && estado) {
                return;
            }
            if (estado) {
                if (livre) {
                    GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CORTE, marca, () -> {
                        if (visual.addBodyVisualFromClothingItemName(marca) != null) {
                            LIDOS.remove(zumbi);
                            pendurados++;
                        }
                    });
                } else {
                    visual.addBodyVisualFromClothingItemName(marca);
                    LIDOS.remove(zumbi);
                    pendurados++;
                }
                GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CORTE);
                sangrarCoto(zumbi, decisao.corte());
            }
            if (efeitos) {
                GoreSangue.jorro(zumbi, decisao, semente, deX, deY);
            }
            if (!aplicador && GoreRede.autoridade()) {
                avisar(zumbi, decisao, semente, deX, deY);
                GoreManchas.corte(zumbi, decisao, semente, deX, deY);
                if (!livre && !mataNaHora(decisao)) {
                    long espera = PENDURADO_MINIMO + (long) ((PENDURADO_MAXIMO - PENDURADO_MINIMO) * GoreSemente.uniforme(semente, 304));
                    PENDURADOS.put(zumbi, new Object[] {decisao.corte(), System.currentTimeMillis() + espera, semente, deX, deY});
                }
            }
            return;
        }
        Roupas roupas = null;
        if (estado) {
            if (jaPendurado && tirarPendurado(visual, decisao.corte())) {
                penduradosSoltos++;
            }
            visual.addBodyVisualFromClothingItemName(nomeDoCoto(decisao.corte(), "corpo", decisao.destruido()));
            LIDOS.remove(zumbi);
            roupas = levarRoupas(zumbi, ROUPAS.getOrDefault(decisao.corte(), Set.of()), true, cabecaSaiInteira(decisao));
            boolean perna = decisao.corte().startsWith("joelho") || decisao.corte().startsWith("tornozelo");
            if (perna) {
                zumbi.setBecomeCrawler(true);
                rastejantes++;
            }
            GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CORTE);
            aplicados++;
            sangrarCoto(zumbi, decisao.corte());
        }
        boolean cabeca = "pescoco".equals(decisao.corte());
        if (efeitos) {
            GoreSangue.jorro(zumbi, decisao, semente, deX, deY);
            if (decisao.destruido()) {
                GoreSangue.explosao(zumbi.getX(), zumbi.getY(), zumbi.getZ() + ALTURA.getOrDefault(decisao.corte(), 0.3f),
                        semente, cabeca);
            }
        }
        if (!aplicador && GoreRede.autoridade()) {
            avisar(zumbi, decisao, semente, deX, deY);
            GoreManchas.corte(zumbi, decisao, semente, deX, deY);
            entregarAoTronco(zumbi, roupas);
            if (!(cabeca && decisao.destruido())) {
                try {
                    List<Peca> lista = pecas(decisao, semente);
                    if (decisao.explodido()) {
                        explosoes++;
                    }
                    for (int i = 0; i < lista.size(); i++) {
                        soltarParte(zumbi, decisao, lista.get(i), lista.get(i).comRoupas() ? roupas : null,
                                semente ^ (0x9E37L * (i + 1)), deX, deY);
                    }
                } catch (ReflectiveOperationException erro) {
                    falhar(erro);
                }
            }
            GoreChapeu.soltarPendente(zumbi);
        }
    }

    static void sangrarCoto(IsoZombie zumbi, String corte) {
        BloodBodyPartType[] partes = SANGUE_DO_COTO.get(corte);
        if (partes == null || !GoreSangue.sangueLigado() || GoreVerdade.cotoSoNoServidor()) {
            return;
        }
        for (BloodBodyPartType parte : partes) {
            zumbi.addBlood(parte, false, true, true);
        }
    }

    private static void avisar(IsoZombie zumbi, Decisao decisao, long semente, float deX, float deY) {
        KahluaTable aviso = GoreRede.tabela(zumbi);
        aviso.rawset("corte", decisao.corte());
        aviso.rawset("d", decisao.destruido() ? Boolean.TRUE : Boolean.FALSE);
        aviso.rawset("p", decisao.pendurado() ? Boolean.TRUE : Boolean.FALSE);
        aviso.rawset("e", decisao.explodido() ? Boolean.TRUE : Boolean.FALSE);
        aviso.rawset("s", Long.toString(semente));
        aviso.rawset("x", (double) deX);
        aviso.rawset("y", (double) deY);
        GoreRede.avisarPerto(zumbi.getX(), zumbi.getY(), AVISO, aviso);
        avisosEnviados++;
    }

    public static boolean avisoDoServidor(Object pedido) {
        if (!GoreRede.apresentacao() || desligado || !(pedido instanceof KahluaTable aviso)) {
            return false;
        }
        try {
            Object corte = aviso.rawget("corte");
            if (!(corte instanceof String nome) || !RAMO.containsKey(nome)) {
                return GoreRede.invalido("corte_nome");
            }
            Long sementeLida = GoreRede.semente(aviso, "s", 0L);
            Float xLido = GoreRede.numero(aviso, "x", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f);
            Float yLido = GoreRede.numero(aviso, "y", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f);
            Integer idLido = GoreRede.inteiro(aviso, "id", Short.MIN_VALUE, Short.MAX_VALUE, -1);
            if (sementeLida == null || xLido == null || yLido == null || idLido == null || !GoreRede.bandeira(aviso, "d")
                    || !GoreRede.bandeira(aviso, "p") || !GoreRede.bandeira(aviso, "e")) {
                return GoreRede.invalido("corte_campo");
            }
            Decisao decisao = new Decisao(nome, Boolean.TRUE.equals(aviso.rawget("d")), Boolean.TRUE.equals(aviso.rawget("p")),
                    Boolean.TRUE.equals(aviso.rawget("e")));
            long semente = sementeLida;
            float deX = xLido;
            float deY = yLido;
            short chave = idLido.shortValue();
            boolean feito = false;
            IsoZombie zumbi = GoreRede.zumbi(aviso);
            if (zumbi != null && GoreRede.espelhar(() -> !cortesDe(zumbi).contains(nome))) {
                aplicar(zumbi, decisao, semente, deX, deY, null, null, true);
                GoreVivo.lembrar(zumbi);
                avisosNoZumbi++;
                feito = true;
            }
            IsoDeadBody cadaver = GameClient.client ? cadaverRecente(chave) : null;
            if (cadaver != null && (!livre || !decisao.pendurado()) && !cortesDoCadaver(cadaver).contains(nome)) {
                aplicarNoCadaverCliente(cadaver, decisao, semente);
                if (zumbi == null && decisao.destruido()) {
                    GoreSangue.explosao(cadaver.getX(), cadaver.getY(), cadaver.getZ() + 0.1f, semente, "pescoco".equals(nome));
                }
                avisosNoCadaver++;
                feito = true;
            }
            if (!feito && zumbi == null && cadaver == null) {
                avisosSemAlvo++;
            }
            return feito;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static IsoDeadBody cadaverRecente(short online) {
        float agora = (float) GameTime.getInstance().getWorldAgeHours();
        IsoDeadBody achado = null;
        for (Object objeto : ObjectIDType.DeadBody.getObjects()) {
            if (objeto instanceof IsoDeadBody cadaver && cadaver.getCharacterOnlineID() == online
                    && agora - cadaver.getDeathTime() < CADAVER_RECENTE_HORAS && !ehParte(cadaver)
                    && (achado == null || cadaver.getDeathTime() > achado.getDeathTime())) {
                achado = cadaver;
            }
        }
        return achado;
    }

    static Roupas levarRoupas(IsoZombie zumbi, String corte) {
        return levarRoupas(zumbi, ROUPAS.getOrDefault(corte, Set.of()), true, "pescoco".equals(corte));
    }

    static boolean cabecaSaiInteira(Decisao decisao) {
        return decisao != null && "pescoco".equals(decisao.corte()) && !decisao.destruido();
    }

    static boolean tiraOChapeu(Set<String> locais) {
        for (String local : GoreCabeca.NO_TOPO) {
            if (locais.contains(local)) {
                return true;
            }
        }
        return false;
    }

    static int chapeuNoTopo(List<String> locais) {
        for (int i = 0; locais != null && i < locais.size(); i++) {
            if (locais.get(i) != null && GoreCabeca.NO_TOPO.contains(locais.get(i))) {
                return i;
            }
        }
        return -1;
    }

    static boolean chapeuCai(IsoZombie zumbi, boolean cabecaInteira) {
        boolean caiu = GoreChapeu.cair(zumbi, cabecaInteira);
        if (caiu) {
            chapeusQueCaem++;
        }
        return caiu;
    }

    static InventoryItem tirarChapeu(IsoZombie zumbi) {
        if (zumbi.isUsingWornItems()) {
            WornItems vestidos = zumbi.getWornItems();
            List<String> locais = new ArrayList<>();
            for (int i = 0; vestidos != null && i < vestidos.size(); i++) {
                InventoryItem v = vestidos.getItemByIndex(i);
                ItemBodyLocation onde = v == null ? null : vestidos.getLocation(v);
                locais.add(onde == null ? null : onde.toString());
            }
            int i = chapeuNoTopo(locais);
            if (i < 0) {
                return null;
            }
            InventoryItem item = vestidos.getItemByIndex(i);
            if (GoreVisual.saindo(zumbi, item)) {
                return null;
            }
            if (zumbi.getInventory() != null) {
                zumbi.getInventory().Remove(item);
            }
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CHAPEU, null, item, () -> vestidos.remove(item));
            return item;
        }
        ItemVisuals visuais = zumbi.getItemVisuals();
        List<String> locais = new ArrayList<>();
        for (int i = 0; visuais != null && i < visuais.size(); i++) {
            locais.add(visuais.get(i) == null ? null : local(visuais.get(i)));
        }
        int i = chapeuNoTopo(locais);
        if (i < 0 || GoreVisual.saindo(zumbi, visuais.get(i))) {
            return null;
        }
        ItemVisual v = visuais.get(i);
        GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CHAPEU, null, v, () -> visuais.remove(v));
        if (!GameServer.server) {
            GoreChapeu.tiradoNaHora(zumbi, v);
        }
        Item script = v.getScriptItem();
        InventoryItem item = script == null ? null : zombie.inventory.InventoryItemFactory.CreateItem(script.getFullName());
        if (item != null && item.getVisual() != null) {
            item.getVisual().copyFrom(v);
            item.synchWithVisual();
        }
        return item;
    }

    static Roupas levarRoupas(IsoZombie zumbi, Set<String> locais, boolean copiar) {
        return levarRoupas(zumbi, locais, copiar, false);
    }

    static Roupas levarRoupas(IsoZombie zumbi, Set<String> locais, boolean copiar, boolean cabecaInteira) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (tiraOChapeu(locais)) {
                chapeuCai(zumbi, cabecaInteira);
            }
            List<ItemVisual> visuais = new ArrayList<>();
            List<ItemVisual> copias = new ArrayList<>();
            List<Object[]> itens = new ArrayList<>();
            ItemVisuals doZumbi = zumbi.getItemVisuals();
            if (doZumbi != null) {
                for (ItemVisual v : new ArrayList<>(doZumbi)) {
                    if (GoreVisual.saindo(zumbi, v)) {
                        continue;
                    }
                    String local = local(v);
                    if (local != null && locais.contains(local)) {
                        visuais.add(v);
                        GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, v, () -> doZumbi.remove(v));
                        if (copiar && !estatico(v) && ossoDoFixo(v) != null) {
                            copias.add(copia(v));
                        }
                    } else if (copiar && !estatico(v)) {
                        copias.add(copia(v));
                    }
                }
            }
            WornItems vestidos = zumbi.getWornItems();
            if (vestidos != null) {
                for (int i = vestidos.size() - 1; i >= 0; i--) {
                    InventoryItem item = vestidos.getItemByIndex(i);
                    ItemBodyLocation onde = item == null ? null : vestidos.getLocation(item);
                    if (onde == null || GoreVisual.saindo(zumbi, item)) {
                        continue;
                    }
                    String local = onde.toString();
                    if (locais.contains(local)) {
                        if (zumbi.getInventory() != null) {
                            zumbi.getInventory().Remove(item);
                        }
                        GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, item, () -> vestidos.remove(item));
                        itens.add(new Object[] {onde, item});
                    }
                }
            }
            roupasLevadas += visuais.size() + itens.size() + copias.size();
            return new Roupas(itens, visuais, copias);
        } finally {
            GoreTempo.terminar("corte_roupas", relogioDoGore);
        }
    }

    static void tirarVisualNaHora(IsoZombie zumbi, ItemVisual v) {
        ItemVisuals visuais = zumbi.getItemVisuals();
        if (visuais != null && visuais.remove(v)) {
            zumbi.resetModelNextFrame();
            zumbi.onWornItemsChanged();
        }
    }

    static boolean estatico(ItemVisual visual) {
        zombie.core.skinnedmodel.population.ClothingItem item = visual.getClothingItem();
        return item != null && (item.isStatic || item.isHat());
    }

    static String local(ItemVisual visual) {
        Item item = visual.getScriptItem();
        return item == null || item.getBodyLocation() == null ? null : item.getBodyLocation().toString();
    }

    private static ItemVisual copia(ItemVisual original) {
        ItemVisual nova = new ItemVisual();
        nova.copyFrom(original);
        return nova;
    }

    static List<ItemVisual> roupasDoRamo(ItemVisuals visuais, String corte) {
        List<ItemVisual> achadas = new ArrayList<>();
        Set<String> locais = ROUPAS.getOrDefault(corte, Set.of());
        if (visuais == null || locais.isEmpty()) {
            return achadas;
        }
        for (ItemVisual visual : visuais) {
            String local = local(visual);
            if (local != null && locais.contains(local)) {
                achadas.add(visual);
            }
        }
        return achadas;
    }

    private static void soltarParte(IsoZombie zumbi, Decisao decisao, Peca peca, Roupas roupas, long semente, float deX,
                                    float deY) throws ReflectiveOperationException {
        long relogioDoGore = GoreTempo.comecar();
        try {
            IsoZombie dubleDaParte = duble(zumbi);
            IsoDeadBody parte = new IsoDeadBody(dubleDaParte, true, false);
            campo("ragdollFall").setBoolean(parte, false);
            campo("characterOnlineId").setShort(parte, (short) -1);
            dubleDaParte.releaseAnimationPlayer();
            parte.animationPlayer = null;
            parte.setFakeDead(false);
            parte.setReanimateTime(-1.0f);
            parte.setFallOnFront(GoreSemente.uniforme(semente, 330) < 0.5f);
            parte.getHumanVisual().addBodyVisualFromClothingItemName(nomeDoCoto(peca.parte(), "parte", decisao.destruido()));
            if (peca.pontaCortada() != null) {
                parte.getHumanVisual().addBodyVisualFromClothingItemName(nomeDoCoto(peca.pontaCortada(), "corpo", true));
            }
            GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(RAMO.get(peca.parte()), 0.5f, true);
            vestirParte(parte, roupas, daParte);
            tirarFixosQueForam(zumbi, daParte);
            lancarParte(zumbi, parte, decisao, semente, deX, deY, daParte);
        } finally {
            GoreTempo.terminar("parte_junta", relogioDoGore);
        }
    }

    static final String CHAVE_DA_ORIGEM = "smbgore_origem";
    static final String CHAVE_DO_RAMO = "smbgore_ramo";
    static final String CHAVE_DO_PLANO = "smbgore_plano";
    static final String CABECA_NUB = "Bip01_HeadNub";
    private static volatile long presosLevados;
    private static volatile long presosNoCorpo;
    private static volatile long presosNoTronco;
    private static volatile long roupasNoTronco;
    private static volatile long presosSaidosNoCliente;
    private static volatile long presosFicaramNoCliente;
    private static volatile long presosNaPecaNoCliente;
    private static volatile long presosSaidosDoCadaverNoCliente;
    private static final java.util.Set<IsoDeadBody> PECAS_ANOTADAS = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new WeakHashMap<>()));

    static void esquecerZumbi(IsoZombie zumbi) {
        if (!GameServer.server && zumbi.getGameVariablesInternal() != null) {
            zumbi.clearVariable(VARIAVEL_DO_MEIO_CORPO);
            zumbi.clearVariable(VARIAVEL_DO_JEITO);
        }
        PENDURADOS.remove(zumbi);
        LIDOS.remove(zumbi);
        GoreSemSaque.esquecer(zumbi);
        GoreTripa.esquecer(zumbi);
        VISTOS.remove(zumbi);
        GOLPES.remove(zumbi);
        CHUMBOS.remove(zumbi);
    }

    static String contagemDosPresos() {
        return "presos_levados=" + presosLevados + " presos_no_corpo=" + presosNoCorpo + " presos_no_tronco=" + presosNoTronco + " roupas_no_tronco=" + roupasNoTronco + " cli_presos_saidos="
                + presosSaidosNoCliente + " cli_presos_ficaram=" + presosFicaramNoCliente + " cli_presos_na_peca=" + presosNaPecaNoCliente
                + " cli_presos_saidos_do_cadaver=" + presosSaidosDoCadaverNoCliente + " fixos_fora_da_peca=" + fixosForaDaPeca + " fixos_que_foram="
                + fixosQueForam;
    }

    static boolean noRamo(String osso, String raiz) {
        if (osso == null || raiz == null) {
            return false;
        }
        String o = CABECA_NUB.equals(osso) ? GoreCabeca.OSSO : osso;
        for (int passos = 0; o != null && passos < 32; passos++) {
            if (o.equals(raiz)) {
                return true;
            }
            o = paiDoOsso(o);
        }
        return false;
    }

    static zombie.scripting.objects.ModelAttachment anexoDoLocal(AttachedItems presos, String local, boolean feminino) {
        if (presos == null || local == null || presos.getGroup() == null || presos.getGroup().getLocation(local) == null) {
            return null;
        }
        String anexo = presos.getGroup().getLocation(local).getAttachmentName();
        zombie.scripting.objects.ModelScript corpo = zombie.scripting.ScriptManager.instance == null ? null
                : zombie.scripting.ScriptManager.instance.getModelScript(feminino ? "FemaleBody" : "MaleBody");
        return corpo == null || anexo == null ? null : corpo.getAttachmentById(anexo);
    }

    static float[] pontoDoAnexo(zombie.scripting.objects.ModelAttachment anexo) {
        return anexo == null || anexo.getOffset() == null ? null : new float[] {anexo.getOffset().x, anexo.getOffset().y, anexo.getOffset().z};
    }

    static boolean vaiComAPeca(String osso, float[] ponto, GoreCorteLivre.Pedido corte, boolean feminino) {
        if (osso == null || corte == null) {
            return false;
        }
        if (corte.plano() == null) {
            return noRamo(osso, corte.osso());
        }
        float[] p = GoreCabeca.local(corte.plano(), feminino);
        return p != null && ponto != null && GoreCabeca.OSSO.equals(osso)
                && p[3] * (ponto[0] - p[0]) + p[4] * (ponto[1] - p[1]) + p[5] * (ponto[2] - p[2]) >= 0.0f;
    }

    static List<Object[]> presosDe(AttachedItems presos) {
        List<Object[]> lista = new ArrayList<>();
        for (int i = 0; presos != null && i < presos.size(); i++) {
            AttachedItem a = presos.get(i);
            if (a != null && a.getItem() != null) {
                lista.add(new Object[] {a.getLocation(), a.getItem()});
            }
        }
        return lista;
    }

    static String limpoDoRegistro(String texto) {
        return texto == null || texto.isEmpty() ? "-" : texto.replace(' ', '_').replace('|', '/').replace(',', '/');
    }

    static int levarPresos(IsoZombie zumbi, IsoDeadBody parte, GoreCorteLivre.Pedido corte) {
        if (zumbi == null || parte == null) {
            return 0;
        }
        return levarPresos(zumbi, zumbi.getAttachedItems(), zumbi.getInventory(), zumbi.isFemale(), zumbi.getOnlineID(), parte, corte);
    }

    static int levarPresosDoCadaver(IsoDeadBody cadaver, IsoDeadBody parte, GoreCorteLivre.Pedido corte) {
        if (cadaver == null || parte == null) {
            return 0;
        }
        return levarPresos(null, cadaver.getAttachedItems(), cadaver.getContainer(), cadaver.isFemale(), cadaver.getCharacterOnlineID(), parte,
                corte);
    }

    static int levarPresos(IsoZombie zumbi, AttachedItems presos, ItemContainer inventario, boolean feminino, int origem, IsoDeadBody parte,
                           GoreCorteLivre.Pedido corte) {
        parte.getModData().rawset(CHAVE_DA_ORIGEM, (double) origem);
        parte.getModData().rawset(CHAVE_DO_RAMO, corte == null ? "-" : corte.osso());
        parte.getModData().rawset(CHAVE_DO_PLANO, corte == null || corte.plano() == null ? "-" : corte.plano());
        if (corte == null) {
            return 0;
        }
        int levados = 0;
        for (Object[] p : presosDe(presos)) {
            String local = (String) p[0];
            InventoryItem item = (InventoryItem) p[1];
            if (zumbi != null && GoreVisual.saindo(zumbi, item)) {
                continue;
            }
            zombie.scripting.objects.ModelAttachment anexo = anexoDoLocal(presos, local, feminino);
            String osso = anexo == null ? null : anexo.getBone();
            boolean vai = vaiComAPeca(osso, pontoDoAnexo(anexo), corte, feminino);
            if (vai) {
                presoParaOTronco(zumbi, presos, inventario, local, item);
                levados++;
                presosLevados++;
            } else {
                presosNoCorpo++;
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar(vai ? "srv_preso_no_tronco" : "srv_preso_no_corpo", "z=" + origem + "|local=" + limpoDoRegistro(local) + "|item="
                        + limpoDoRegistro(item.getFullType()) + "|id=" + item.getID() + "|osso=" + limpoDoRegistro(osso) + "|ramo=" + limpoDoRegistro(corte.osso()) + "|plano="
                        + limpoDoRegistro(corte.plano()) + "|peca=" + parte.getObjectID().getObjectID());
            }
        }
        return levados;
    }

    static void presoParaOTronco(IsoZombie zumbi, AttachedItems presos, ItemContainer inventario, String local, InventoryItem item) {
        if (zumbi == null) {
            presos.remove(item);
            return;
        }
        if (inventario != null && inventario.contains(item)) {
            inventario.Remove(item);
        }
        GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, item, () -> presos.remove(item));
        GoreSemSaque.paraOTronco(zumbi, item, null, local);
    }

    static int presosParaOTronco(IsoZombie zumbi, GoreCorteLivre.Pedido corte) {
        if (zumbi == null || corte == null) {
            return 0;
        }
        AttachedItems presos = zumbi.getAttachedItems();
        int entregues = 0;
        for (Object[] p : presosDe(presos)) {
            String local = (String) p[0];
            InventoryItem item = (InventoryItem) p[1];
            if (GoreVisual.saindo(zumbi, item)) {
                continue;
            }
            zombie.scripting.objects.ModelAttachment anexo = anexoDoLocal(presos, local, zumbi.isFemale());
            String osso = anexo == null ? null : anexo.getBone();
            boolean sai = vaiComAPeca(osso, pontoDoAnexo(anexo), corte, zumbi.isFemale());
            if (sai) {
                presoParaOTronco(zumbi, presos, zumbi.getInventory(), local, item);
                entregues++;
                presosNoTronco++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("srv_preso_no_tronco", "z=" + zumbi.getOnlineID() + "|local=" + limpoDoRegistro(local) + "|item="
                            + limpoDoRegistro(item.getFullType()) + "|id=" + item.getID() + "|osso=" + limpoDoRegistro(osso) + "|ramo="
                            + limpoDoRegistro(corte.osso()) + "|plano=" + limpoDoRegistro(corte.plano()) + "|peca=-1");
                }
                continue;
            }
            presosNoCorpo++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_preso_no_corpo", "z=" + zumbi.getOnlineID() + "|local=" + limpoDoRegistro(local) + "|item="
                        + limpoDoRegistro(item.getFullType()) + "|id=" + item.getID() + "|osso=" + limpoDoRegistro(osso) + "|ramo="
                        + limpoDoRegistro(corte.osso()) + "|plano=" + limpoDoRegistro(corte.plano()) + "|peca=-1");
            }
        }
        return entregues;
    }

    static int tirarPresosDoRamo(IsoZombie zumbi, GoreCorteLivre.Pedido corte) {
        if (zumbi == null || corte == null) {
            return 0;
        }
        return tirarPresos(zumbi.getAttachedItems(), null, zumbi.isFemale(), zumbi.getOnlineID(), corte, false);
    }

    static int tirarPresosDoCadaver(IsoDeadBody cadaver, GoreCorteLivre.Pedido corte) {
        if (cadaver == null || corte == null) {
            return 0;
        }
        return tirarPresos(cadaver.getAttachedItems(), cadaver.getContainer(), cadaver.isFemale(), cadaver.getCharacterOnlineID(), corte, true);
    }

    static int tirarPresos(AttachedItems presos, ItemContainer conteiner, boolean feminino, int origem, GoreCorteLivre.Pedido corte,
                           boolean doCadaver) {
        int tirados = 0;
        for (Object[] p : presosDe(presos)) {
            String local = (String) p[0];
            InventoryItem item = (InventoryItem) p[1];
            zombie.scripting.objects.ModelAttachment anexo = anexoDoLocal(presos, local, feminino);
            String osso = anexo == null ? null : anexo.getBone();
            boolean sai = vaiComAPeca(osso, pontoDoAnexo(anexo), corte, feminino);
            if (sai) {
                if (!doCadaver && conteiner != null && conteiner.contains(item)) {
                    conteiner.Remove(item);
                }
                presos.remove(item);
                tirados++;
                if (doCadaver) {
                    presosSaidosDoCadaverNoCliente++;
                } else {
                    presosSaidosNoCliente++;
                }
            } else {
                presosFicaramNoCliente++;
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar(sai ? "cli_preso_saiu" : "cli_preso_ficou", "z=" + origem + "|local=" + limpoDoRegistro(local) + "|item="
                        + limpoDoRegistro(item.getFullType()) + "|id=" + item.getID() + "|osso=" + limpoDoRegistro(osso) + "|ramo=" + limpoDoRegistro(corte.osso()) + "|plano="
                        + limpoDoRegistro(corte.plano()) + "|dono=" + (doCadaver ? "cadaver" : "zumbi"));
            }
        }
        return tirados;
    }

    static void anotarPresosDaPeca(IsoDeadBody corpo) {
        if (zombie.network.GameServer.server || corpo == null || !PECAS_ANOTADAS.add(corpo) || !GoreParte.ehParte(corpo)) {
            return;
        }
        Object origem = corpo.hasModData() ? corpo.getModData().rawget(CHAVE_DA_ORIGEM) : null;
        Object ramo = corpo.hasModData() ? corpo.getModData().rawget(CHAVE_DO_RAMO) : null;
        Object plano = corpo.hasModData() ? corpo.getModData().rawget(CHAVE_DO_PLANO) : null;
        for (Object[] p : presosDe(corpo.getAttachedItems())) {
            presosNaPecaNoCliente++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_preso_na_peca", "z=" + (origem instanceof Double d ? d.intValue() : -1) + "|local=" + limpoDoRegistro((String) p[0])
                        + "|item=" + limpoDoRegistro(((InventoryItem) p[1]).getFullType()) + "|id=" + ((InventoryItem) p[1]).getID() + "|ramo="
                        + (ramo instanceof String r ? r : "-") + "|plano="
                        + (plano instanceof String q ? q : "-") + "|peca=" + corpo.getObjectID().getObjectID());
            }
        }
    }

    static String ossoDoFixo(ItemVisual visual) {
        if (visual == null || marcaDoGore(visual.getClothingItemName())) {
            return null;
        }
        zombie.core.skinnedmodel.population.ClothingItem item = visual.getClothingItem();
        return item == null || item.attachBone == null || item.attachBone.isBlank() || "null".equals(item.attachBone) ? null : item.attachBone;
    }

    static boolean fixoVaiComAPeca(String osso, GoreCorteLivre.Pedido corte) {
        if (osso == null || corte == null) {
            return false;
        }
        if (corte.plano() != null) {
            return noRamo(osso, GoreCabeca.OSSO) && GoreCabeca.ROUPAS.getOrDefault(corte.plano(), Set.of()).contains(LOCAL_DO_CHAPEU);
        }
        return noRamo(osso, corte.osso()) && !(osso.equals(corte.osso()) && corte.fracao() > 0.5f);
    }

    static int fixosSoDaPeca(HumanVisual visual, GoreCorteLivre.Pedido corte) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return 0;
        }
        int antes = corpo.size();
        corpo.removeIf(v -> {
            String osso = ossoDoFixo(v);
            return osso != null && !fixoVaiComAPeca(osso, corte);
        });
        return antes - corpo.size();
    }

    static List<ItemVisual> fixosQueVao(HumanVisual visual, GoreCorteLivre.Pedido corte) {
        List<ItemVisual> vao = new ArrayList<>();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual v = corpo.get(i);
            if (fixoVaiComAPeca(ossoDoFixo(v), corte)) {
                vao.add(v);
            }
        }
        return vao;
    }

    static int tirarFixosQueForam(IsoDeadBody cadaver, GoreCorteLivre.Pedido corte) {
        HumanVisual visual = cadaver == null ? null : cadaver.getHumanVisual();
        List<ItemVisual> vao = fixosQueVao(visual, corte);
        for (ItemVisual v : vao) {
            visual.getBodyVisuals().remove(v);
        }
        fixosQueForam += vao.size();
        return vao.size();
    }

    static int tirarFixosQueForam(IsoZombie zumbi, GoreCorteLivre.Pedido corte) {
        HumanVisual visual = zumbi == null ? null : zumbi.getHumanVisual();
        List<ItemVisual> vao = fixosQueVao(visual, corte);
        for (ItemVisual v : vao) {
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, () -> visual.getBodyVisuals().remove(v));
        }
        fixosQueForam += vao.size();
        return vao.size();
    }

    static void tirarRoupasPresas(IsoZombie zumbi, Roupas roupas, GoreCorteLivre.Pedido corte) {
        ItemVisuals doZumbi = zumbi.getItemVisuals();
        for (ItemVisual v : doZumbi == null ? List.<ItemVisual>of() : new ArrayList<>(doZumbi)) {
            if (!GoreVisual.saindo(zumbi, v) && !estatico(v) && fixoVaiComAPeca(ossoDoFixo(v), corte)) {
                roupas.visuais().add(v);
                GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, v, () -> doZumbi.remove(v));
            }
        }
    }

    static void vestirParte(IsoDeadBody parte, Roupas roupas, GoreCorteLivre.Pedido corte) {
        if (roupas != null) {
            for (ItemVisual par : roupas.copias()) {
                parte.getHumanVisual().getBodyVisuals().add(par);
            }
        }
        fixosForaDaPeca += fixosSoDaPeca(parte.getHumanVisual(), corte);
        GoreSemSaque.semSaque(parte);
        GorePedacoLimpo.nascer(parte);
    }

    static void entregarAoTronco(IsoZombie zumbi, Roupas roupas) {
        if (zumbi == null || roupas == null) {
            return;
        }
        for (Object[] par : roupas.itens()) {
            if (par[1] instanceof InventoryItem item) {
                GoreSemSaque.paraOTronco(zumbi, item, null, String.valueOf(par[0]));
                roupasNoTronco++;
                anotarRoupaNoTronco(zumbi, String.valueOf(par[0]), item.getFullType());
            }
        }
        for (ItemVisual visual : roupas.visuais()) {
            GoreSemSaque.paraOTronco(zumbi, null, visual, local(visual));
            roupasNoTronco++;
            anotarRoupaNoTronco(zumbi, local(visual), visual.getItemType());
        }
    }

    static void anotarRoupaNoTronco(IsoZombie zumbi, String local, String tipo) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_roupa_no_tronco", "z=" + zumbi.getOnlineID() + "|local=" + limpoDoRegistro(local) + "|item="
                    + limpoDoRegistro(tipo) + "|morto=" + zumbi.isOnKillDone());
        }
    }

    private static void soltarParteLivre(IsoZombie zumbi, GoreFerida.Corte corte, Decisao decisao, long semente, float deX,
                                         float deY) throws ReflectiveOperationException {
        long relogioDoGore = GoreTempo.comecar();
        try {
            String marca = GoreCorteLivre.marca(corte.osso(), corte.fracao(), true);
            if (marca == null || decisao.explodido() && GoreSemente.uniforme(semente, 303) < 0.5f) {
                entregarAoTronco(zumbi, levarRoupas(zumbi, decisao.corte()));
                presosParaOTronco(zumbi, new GoreCorteLivre.Pedido(corte.osso(), corte.fracao(), true));
                GoreChapeu.soltarPendente(zumbi);
                return;
            }
            IsoZombie dubleDaParte = duble(zumbi);
            IsoDeadBody parte = new IsoDeadBody(dubleDaParte, true, false);
            campo("ragdollFall").setBoolean(parte, false);
            campo("characterOnlineId").setShort(parte, (short) -1);
            dubleDaParte.releaseAnimationPlayer();
            parte.animationPlayer = null;
            parte.setFakeDead(false);
            parte.setReanimateTime(-1.0f);
            parte.setFallOnFront(GoreSemente.uniforme(semente, 330) < 0.5f);
            marcasDaVidaForaDoPedaco += tirarMarcasDoCadaver(parte.getHumanVisual(), marca);
            parte.getHumanVisual().addBodyVisualFromClothingItemName(marca);
            Roupas roupas = levarRoupas(zumbi, decisao.corte());
            GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(corte.osso(), corte.fracao(), true);
            tirarRoupasPresas(zumbi, roupas, daParte);
            vestirParte(parte, roupas, daParte);
            tirarFixosQueForam(zumbi, daParte);
            entregarAoTronco(zumbi, roupas);
            partesLivres++;
            lancarParte(zumbi, parte, decisao, semente, deX, deY, daParte);
            GoreChapeu.soltarPendente(zumbi);
        } finally {
            GoreTempo.terminar("parte_livre", relogioDoGore);
        }
    }

    static void estourarCelulas(IsoZombie zumbi, String osso, float fracao, float angulo, int pedacos, long semente, float deX, float deY) {
        try {
            if (!GoreRede.autoridade() || pedacos <= 0 || tetoDePedacos <= 0) {
                return;
            }
            String regiao = GorePreFratura.regiaoDoAcerto(osso, fracao);
            GoreFeridaVisivel.Ferida cratera = regiao == null ? null : GoreFeridaVisivel.maisPerto(zumbi, osso, fracao, angulo);
            if (cratera == null) {
                return;
            }
            int[][] escolha = GorePreFratura.escolher(zumbi.isFemale(), osso, fracao, angulo,
                    cratera.raio() * GorePreFratura.boca(cratera.nivel()), pedacos, semente, GorePreFratura.usadas(zumbi, regiao));
            GorePreFratura.guardarUsadas(zumbi, regiao, escolha);
            GoreLancamento.nuvem(zumbi, escolha.length, semente, false, osso, fracao);
            for (int i = 0; i < escolha.length; i++) {
                soltarPedaco(zumbi, regiao, GorePreFratura.texto(regiao, escolha[i]), cratera, semente ^ (0x6EDL * (i + 1)), deX, deY, null);
            }
            celulasEstouradas += escolha.length;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static int estourarCabeca(IsoZombie zumbi, long semente, float deX, float deY, int pedacos, boolean forte, boolean rente) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreRede.autoridade() || pedacos <= 0 || tetoDePedacos <= 0) {
                    return 0;
                }
                GorePreFratura.Divisao divisao = GorePreFratura.dividir(zumbi.isFemale(), "cabeca", pedacos, semente,
                        GorePreFratura.usadas(zumbi, "cabeca"));
                int n = divisao.sementes().length;
                GoreLancamento.nuvem(zumbi, n, semente, rente, GoreCabeca.OSSO, 0.0f);
                for (int i = 0; i < n; i++) {
                    long doPedaco = semente ^ (0x6EDL * (i + 1));
                    soltarPedaco(zumbi, "cabeca", GorePreFratura.textoInteiro("cabeca", divisao.sementes(), i), null, doPedaco, deX, deY,
                            rente ? rumoRente(i, n, doPedaco) : rumoDoPedaco(i, n, forte, doPedaco));
                }
                cabecasEstouradas++;
                celulasEstouradas += divisao.grupos().length;
                return divisao.grupos().length;
            } catch (Throwable erro) {
                falhar(erro);
                return 0;
            }
        } finally {
            GoreTempo.terminar("estouro_cabeca", relogioDoGore);
        }
    }

    static boolean marcaQueSai(String nome) {
        return nome != null && (nome.startsWith(PREFIXO) || nome.startsWith(GoreCorteLivre.MARCA))
                && !nome.equals(GoreCorteLivre.marcaDaCabeca("mandibula", false));
    }

    static int tirarMarcas(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return 0;
        }
        int antes = corpo.size();
        corpo.removeIf(item -> marcaQueSai(item == null ? null : item.getClothingItemName()));
        GoreCorteLivre.esquecer(visual);
        return antes - corpo.size();
    }

    private static void soltarPedaco(IsoZombie zumbi, String regiao, String texto, GoreFeridaVisivel.Ferida cratera, long semente, float deX,
                                     float deY, float[] rumo) throws ReflectiveOperationException {
        long relogioDoGore = GoreTempo.comecar();
        try {
            IsoZombie dubleDaParte = duble(zumbi);
            IsoDeadBody parte = new IsoDeadBody(dubleDaParte, true, false);
            campo("ragdollFall").setBoolean(parte, false);
            campo("characterOnlineId").setShort(parte, (short) -1);
            dubleDaParte.releaseAnimationPlayer();
            parte.animationPlayer = null;
            parte.setFakeDead(false);
            parte.setReanimateTime(-1.0f);
            parte.setFallOnFront(GoreSemente.uniforme(semente, 330) < 0.5f);
            parte.getModData().rawset(GorePreFratura.CHAVE_DO_PEDACO, texto);
            if (cratera == null) {
                tirarMarcas(parte.getHumanVisual());
            }
            vestirParte(parte, levarRoupas(zumbi, Set.of(), true), null);
            if (cratera != null) {
                parte.getModData().rawset(GoreFeridaVisivel.CHAVE_DO_CADAVER, GoreFeridaVisivel.serializar(List.of(cratera)));
            }
            lancarParte(zumbi, parte, new Decisao(regiao, true, false, true), semente, deX, deY, rumo, null);
            if (parte.getSquare() != null && parte.getSquare().getStaticMovingObjects().contains(parte)) {
                GoreManchas.pedaco(zumbi.getX(), zumbi.getY(), parte.getX(), parte.getY(), parte.getZ(), semente);
            }
            guardarPedaco(parte);
        } finally {
            GoreTempo.terminar("pedaco", relogioDoGore);
        }
    }

    static void guardarPedaco(IsoDeadBody pedaco) {
        IsoDeadBody velho = null;
        synchronized (PEDACOS) {
            PEDACOS.addLast(pedaco);
            PEDACOS.removeIf(p -> p.getSquare() == null || !p.getSquare().getStaticMovingObjects().contains(p));
            if (PEDACOS.size() > tetoDePedacos) {
                velho = PEDACOS.pollFirst();
            }
        }
        if (velho != null && velho.getSquare() != null) {
            if (GameServer.server) {
                INetworkPacket.sendToAll(PacketType.RemoveCorpseFromMap, new Object[] {velho});
            }
            velho.getSquare().removeCorpse(velho, true);
            pedacosRemovidosPeloTeto++;
        }
    }

    static void tetoDePedacos(int teto) {
        tetoDePedacos = Math.max(0, teto);
    }

    private static void soltarParteCabeca(IsoZombie zumbi, String plano, Decisao decisao, long semente, float deX, float deY)
            throws ReflectiveOperationException {
        soltarParteCabeca(zumbi, plano, decisao, semente, deX, deY, null);
    }

    private static void soltarParteCabeca(IsoZombie zumbi, String plano, Decisao decisao, long semente, float deX, float deY, float[] rumo)
            throws ReflectiveOperationException {
        String marca = GoreCorteLivre.marcaDaCabeca(plano, true);
        if (marca == null) {
            return;
        }
        IsoZombie dubleDaParte = duble(zumbi);
        IsoDeadBody parte = new IsoDeadBody(dubleDaParte, true, false);
        campo("ragdollFall").setBoolean(parte, false);
        campo("characterOnlineId").setShort(parte, (short) -1);
        dubleDaParte.releaseAnimationPlayer();
        parte.animationPlayer = null;
        parte.setFakeDead(false);
        parte.setReanimateTime(-1.0f);
        parte.setFallOnFront(GoreSemente.uniforme(semente, 330) < 0.5f);
        marcasDaVidaForaDoPedaco += tirarMarcasDoCadaver(parte.getHumanVisual(), marca);
        parte.getHumanVisual().addBodyVisualFromClothingItemName(marca);
        Roupas roupas = levarRoupas(zumbi, GoreCabeca.ROUPAS.getOrDefault(plano, Set.of()), false);
        GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, true, plano, zumbi.isFemale());
        vestirParte(parte, roupas, daParte);
        tirarFixosQueForam(zumbi, daParte);
        entregarAoTronco(zumbi, roupas);
        partesLivres++;
        lancarParte(zumbi, parte, decisao, semente, deX, deY, rumo, daParte);
        GoreChapeu.soltarPendente(zumbi);
    }

    private static void lancarParte(IsoZombie zumbi, IsoDeadBody parte, Decisao decisao, long semente, float deX, float deY,
                                    GoreCorteLivre.Pedido corte) {
        lancarParte(zumbi, parte, decisao, semente, deX, deY, null, corte);
    }

    private static void lancarParte(IsoZombie zumbi, IsoDeadBody parte, Decisao decisao, long semente, float deX, float deY, float[] rumo,
                                    GoreCorteLivre.Pedido corte) {
        float alturaDoCoto = rumo != null && rumo.length > 4 ? rumo[4]
                : "cabeca".equals(decisao.corte()) ? ALTURA_DA_CABECA : ALTURA.getOrDefault(decisao.corte(), 0.3f);
        parte.setX(zumbi.getX());
        parte.setY(zumbi.getY());
        parte.setZ(zumbi.getZ());
        parte.setForwardDirectionAngle((float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 333)));
        GorePedaco.posar(parte);
        int andar = (int) Math.floor(zumbi.getZ());
        GoreCaminho.Mundo mundo = GoreCaminho.mundo(null, zumbi.getX(), zumbi.getY(), ALCANCE_DO_VOO);
        float[] fim = GoreLancamento.lancar(zumbi, parte, decisao, semente, deX, deY, rumo, alturaDoCoto,
                (x0, y0, x1, y1) -> livreAte(mundo, x0, y0, x1, y1, andar));
        IsoGridSquare quadrado = IsoWorld.instance.currentCell.getGridSquare(fim[0], fim[1], zumbi.getZ());
        if (quadrado == null) {
            quadrado = zumbi.getCurrentSquare();
            fim = new float[] {zumbi.getX(), zumbi.getY(), zumbi.getZ()};
        }
        if (quadrado == null) {
            return;
        }
        IsoGridSquare doZumbi = zumbi.getCurrentSquare();
        if (doZumbi != null) {
            GoreLancamento.mesmaCasa(quadrado.getX(), quadrado.getY(), doZumbi.getX(), doZumbi.getY());
        }
        parte.setX(fim[0]);
        parte.setY(fim[1]);
        parte.setZ(zumbi.getZ());
        if (decisao.explodido()) {
            pedacos++;
        }
        parte.getModData().rawset(GorePedaco.CHAVE_DO_DONO, (double) GoreRede.chave(zumbi));
        GorePedaco.dono(parte, zumbi);
        parte.setSquare(quadrado);
        parte.setCurrent(quadrado);
        GoreSemSaque.decidir(parte);
        GoreJogo.porNoChao(quadrado, parte);
        levarPresos(zumbi, parte, corte);
        if (GameServer.server) {
            GameServer.sendCorpse(parte);
        }
        synchronized (PRAZOS) {
            PRAZOS.add(new Object[] {parte, System.currentTimeMillis()});
        }
        partes++;
        if (GoreRede.solo()) {
            visto(parte);
        }
    }

    static final float ALCANCE_DO_VOO = 6.0f;

    static float livreAte(GoreCaminho.Mundo m, float x0, float y0, float x1, float y1, int z) {
        int passos = Math.max(1, (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) / 0.1));
        for (int i = 1; i <= passos; i++) {
            float f = i / (float) passos;
            if (GoreCaminho.segmento(m, x0, y0, x0 + (x1 - x0) * f, y0 + (y1 - y0) * f, z) >= 0) {
                return (i - 1) / (float) passos;
            }
        }
        return 1.0f;
    }

    static int assinaturaDoColo(HumanVisual visual, ItemVisuals roupa) {
        int h = visual == null ? 0 : java.util.Objects.hash(visual.isFemale(), visual.getSkinTexture(), visual.getHairModel(), visual.getBeardModel(), cor(visual.getSkinColor()),
                cor(visual.getHairColor()), cor(visual.getBeardColor()));
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (ItemVisuals lista : new ItemVisuals[] {corpo, roupa}) {
            h = h * 31 + (lista == null ? -1 : lista.size());
            for (int i = 0; lista != null && i < lista.size(); i++) {
                ItemVisual v = lista.get(i);
                h = h * 31 + (v == null ? 0 : java.util.Objects.hash(v.getItemType(), v.getClothingItemName(), v.getAlternateModelName(), v.getBaseTexture(),
                        v.getTextureChoice(), cor(v.getTint()), v.getHue()));
            }
        }
        return h;
    }

    static final int SEM_ASSINATURA = Integer.MIN_VALUE;

    static int assinaturaSegura(HumanVisual visual, ItemVisuals roupa) {
        try {
            int h = assinaturaDoColo(visual, roupa);
            return h == SEM_ASSINATURA ? h + 1 : h;
        } catch (Throwable erro) {
            return SEM_ASSINATURA;
        }
    }

    static String cor(zombie.core.ImmutableColor c) {
        return c == null ? "-" : c.r + "/" + c.g + "/" + c.b;
    }

    public static void colo(Object reanimado, Object corpo) {
        try {
            if (!(reanimado instanceof IsoZombie zumbi) || !(corpo instanceof IsoDeadBody cadaver)) {
                return;
            }
            if (mesmoNumero(zumbi, cadaver, GameClient.client)) {
                numerosDoColo++;
            }
            GoreParte.marcarArrasto(zumbi, cadaver);
            GoreCadaver.esquecer(cadaver);
            GorePocaViva.arrastou(cadaver, zumbi);
            HumanVisual visual = zumbi.getHumanVisual();
            HumanVisual doCorpo = cadaver.getHumanVisual();
            int antesDoColo = GameServer.server ? SEM_ASSINATURA : assinaturaSegura(visual, zumbi.getItemVisuals());
            if (sexoDoCadaver(zumbi, cadaver, GameClient.client)) {
                sexosDoColo++;
            }
            if (visual != null && doCorpo != null && visual != doCorpo) {
                if (!GameServer.server) {
                    visual.copyFrom(doCorpo);
                }
                ItemVisuals roupa = zumbi.getItemVisuals();
                int antes = roupa.size();
                roupa.clear();
                cadaver.getItemVisuals(roupa);
                if (roupa.size() != antes) {
                    roupasTrocadasNoColo++;
                }
                if (vestirDoCadaver(zumbi, cadaver, GameClient.client)) {
                    zumbi.onWornItemsChanged();
                    colosVestidosDoCadaver++;
                }
                GoreCorteLivre.esquecer(visual);
            }
            List<GoreFeridaVisivel.Ferida> feridas = GoreFeridaVisivel.doCadaver(cadaver);
            if (!feridas.isEmpty()) {
                GoreFeridaVisivel.substituir(zumbi, feridas);
            }
            LIDOS.remove(zumbi);
            if (antesDoColo == SEM_ASSINATURA || assinaturaSegura(visual, zumbi.getItemVisuals()) != antesDoColo) {
                GoreVisual.trocar(zumbi, GoreVisual.EVENTO_COLO);
            } else {
                colosSemReset++;
            }
            GoreTextura.recompor(zumbi);
            colos++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static int numeroDoCadaver(IsoDeadBody cadaver) throws ReflectiveOperationException {
        Field campo = campoDoNumero;
        if (campo == null) {
            campo = IsoDeadBody.class.getDeclaredField("persistentOutfitId");
            campo.setAccessible(true);
            campoDoNumero = campo;
        }
        return campo.getInt(cadaver);
    }

    static boolean mesmoNumero(IsoZombie zumbi, IsoDeadBody cadaver, boolean cliente) throws ReflectiveOperationException {
        int numero = numeroDoCadaver(cadaver);
        if (numero == 0) {
            return false;
        }
        boolean trocou = zumbi.getPersistentOutfitID() != numero;
        zumbi.setPersistentOutfitID(numero, cliente || zumbi.isPersistentOutfitInit());
        return trocou;
    }

    static boolean sexoDoCadaver(IsoZombie zumbi, IsoDeadBody cadaver, boolean cliente) throws ReflectiveOperationException {
        if (!cliente || numeroDoCadaver(cadaver) == 0) {
            return false;
        }
        boolean trocou = zumbi.isFemale() != cadaver.isFemale();
        zumbi.setFemaleEtc(cadaver.isFemale());
        return trocou;
    }

    static boolean vestirDoCadaver(IsoZombie zumbi, IsoDeadBody cadaver, boolean cliente) {
        if (!cliente || !zumbi.isUsingWornItems()) {
            return false;
        }
        zumbi.getWornItems().copyFrom(cadaver.getWornItems());
        return true;
    }

    static boolean temGore(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return false;
        }
        for (ItemVisual coto : corpo) {
            String nome = coto.getClothingItemName();
            if (nome != null && (nome.startsWith(PREFIXO) || nome.startsWith(GoreCorteLivre.MARCA))) {
                return true;
            }
        }
        return false;
    }

    static IsoZombie duble(IsoZombie zumbi) {
        IsoZombie duble = new IsoZombie(IsoWorld.instance.currentCell, new SurvivorDesc(zumbi.getDescriptor()), 1);
        duble.getHumanVisual().copyFrom(zumbi.getHumanVisual());
        for (String marca : GoreVisual.marcasPendentes(zumbi)) {
            GoreCorteLivre.colocar(duble.getHumanVisual(), marca);
        }
        duble.setPersistentOutfitID(zumbi.getPersistentOutfitID());
        duble.setX(zumbi.getX());
        duble.setY(zumbi.getY());
        duble.setZ(zumbi.getZ());
        duble.setHealth(0.0f);
        dubles++;
        return duble;
    }

    static float[] distanciasDaParte(long semente) {
        return distanciasDaParte(semente, false);
    }

    static float[] distanciasDaParte(long semente, boolean explodido) {
        if (explodido) {
            float longe = 1.3f + 1.4f * GoreSemente.uniforme(semente, 331);
            return new float[] {longe, Math.max(1.05f, longe * 0.7f), 1.05f, 0.6f};
        }
        float primeira = 0.5f + 0.6f * GoreSemente.uniforme(semente, 331);
        return new float[] {primeira, Math.max(primeira, 1.05f), 1.45f, 1.9f};
    }

    static boolean ehParte(IsoDeadBody cadaver) {
        Lido lido = ler(cadaver, cadaver.getHumanVisual());
        return lido != null && lido.parte() != null;
    }

    static List<String> cortesDoCadaver(IsoDeadBody cadaver) {
        Lido lido = ler(cadaver, cadaver.getHumanVisual());
        return lido == null ? List.of() : lido.cortes();
    }

    static List<String> cortesFeitosNoCadaver(IsoDeadBody cadaver) {
        List<String> feitos = new ArrayList<>(cortesDoCadaver(cadaver));
        Map<String, Float> ossos = pontosCortadosEmLivre(cadaver.getHumanVisual());
        for (String corte : CORTES) {
            if (!feitos.contains(corte) && cortadoEmLivre(corte, ossos)) {
                feitos.add(corte);
            }
        }
        return feitos;
    }

    static Map<String, Float> pontosCortadosEmLivre(HumanVisual visual) {
        Map<String, Float> pontos = new java.util.HashMap<>();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            GoreCorteLivre.Pedido feito = GoreCorteLivre.daMarca(corpo.get(i) == null ? null : corpo.get(i).getClothingItemName());
            if (feito != null && !feito.parte()) {
                float ponto = feito.plano() == null ? feito.fracao() : 0.0f;
                pontos.merge(feito.osso(), ponto, Math::min);
            }
        }
        return pontos;
    }

    static boolean cortadoEmLivre(String corte, Map<String, Float> pontos) {
        GoreCorteLivre.Pedido livre = corte == null ? null : LIVRE_NO_CADAVER.get(corte);
        if (livre == null) {
            return false;
        }
        if (naCabeca(livre.osso())) {
            return pontos.containsKey(livre.osso());
        }
        Float feito = pontos.get(livre.osso());
        return feito != null && feito <= livre.fracao() || GoreCorteLivre.cortadoAcima(livre.osso(), pontos.keySet());
    }

    static Roupas levarRoupasDoCadaver(IsoDeadBody cadaver, String corte, boolean real) {
        return levarRoupasDoCadaver(cadaver, ROUPAS.getOrDefault(corte, Set.of()), real);
    }

    static Roupas levarRoupasDoCadaver(IsoDeadBody cadaver, Set<String> locais, boolean real) {
        return levarRoupasDoCadaver(cadaver, locais, real, false);
    }

    static Roupas levarRoupasDoCadaver(IsoDeadBody cadaver, Set<String> locais, boolean real, boolean copiar) {
        List<ItemVisual> copias = new ArrayList<>();
        List<Object[]> itens = new ArrayList<>();
        WornItems vestidos = cadaver.getWornItems();
        if (vestidos != null) {
            for (int i = vestidos.size() - 1; i >= 0; i--) {
                InventoryItem item = vestidos.getItemByIndex(i);
                ItemBodyLocation onde = item == null ? null : vestidos.getLocation(item);
                if (onde == null) {
                    continue;
                }
                String local = onde.toString();
                if (locais.contains(local)) {
                    vestidos.remove(item);
                    ItemVisual fixo = copiar ? item.getVisual() : null;
                    if (fixo != null && !estatico(fixo) && ossoDoFixo(fixo) != null) {
                        copias.add(copia(fixo));
                    }
                    if (real) {
                        itens.add(new Object[] {onde, item});
                    }
                }
            }
        }
        if (copiar) {
            ItemVisuals restantes = new ItemVisuals();
            cadaver.getItemVisuals(restantes);
            for (ItemVisual v : restantes) {
                if (v != null && !estatico(v)) {
                    copias.add(copia(v));
                }
            }
        }
        roupasLevadas += itens.size() + copias.size();
        return new Roupas(itens, List.of(), copias);
    }

    static final Map<String, GoreCorteLivre.Pedido> LIVRE_NO_CADAVER = Map.of("pescoco", new GoreCorteLivre.Pedido("Bip01_Neck", 0.5f, false),
            "cotovelo_E", new GoreCorteLivre.Pedido("Bip01_L_Forearm", 0.1f, false), "cotovelo_D", new GoreCorteLivre.Pedido("Bip01_R_Forearm", 0.1f, false),
            "punho_E", new GoreCorteLivre.Pedido("Bip01_L_Forearm", 0.9f, false), "punho_D", new GoreCorteLivre.Pedido("Bip01_R_Forearm", 0.9f, false),
            "joelho_E", new GoreCorteLivre.Pedido("Bip01_L_Calf", 0.1f, false), "joelho_D", new GoreCorteLivre.Pedido("Bip01_R_Calf", 0.1f, false),
            "tornozelo_E", new GoreCorteLivre.Pedido("Bip01_L_Calf", 0.9f, false), "tornozelo_D", new GoreCorteLivre.Pedido("Bip01_R_Calf", 0.9f, false));

    static String marcaNoCadaver(String corte, boolean parte) {
        GoreCorteLivre.Pedido livre = corte == null ? null : LIVRE_NO_CADAVER.get(corte);
        return livre == null ? null : GoreCorteLivre.marca(livre.osso(), livre.fracao(), parte);
    }

    private static volatile long pedacosAntigosConvertidos;
    private static volatile long marcasDoCadaverForaDoPedaco;
    private static volatile long marcasDaVidaForaDoPedaco;
    static final String LOCAL_DO_CHAPEU = "base:hat";
    private static volatile long fixosForaDaPeca;
    private static volatile long fixosQueForam;

    static boolean marcaDoGore(String nome) {
        return nome != null && (nome.startsWith(PREFIXO) || nome.startsWith(GoreCorteLivre.MARCA));
    }

    static GoreCorteLivre.Pedido pedidoDaMarca(String nome) {
        if (nome == null || !nome.startsWith(PREFIXO)) {
            return GoreCorteLivre.daMarca(nome);
        }
        String resto = nome.substring(PREFIXO.length());
        for (Map.Entry<String, GoreCorteLivre.Pedido> e : LIVRE_NO_CADAVER.entrySet()) {
            if (resto.startsWith(e.getKey() + "_parte_")) {
                return new GoreCorteLivre.Pedido(e.getValue().osso(), e.getValue().fracao(), true);
            }
            if (resto.startsWith(e.getKey() + "_corpo_") && !resto.endsWith("_pendurado")) {
                return e.getValue();
            }
        }
        return null;
    }

    static void trocarCotosPorLivres(HumanVisual visual) {
        for (ItemVisual v : new ArrayList<>(visual.getBodyVisuals())) {
            String nome = v == null ? null : v.getClothingItemName();
            GoreCorteLivre.Pedido p = nome == null || !nome.startsWith(PREFIXO) ? null : pedidoDaMarca(nome);
            if (p == null || p.parte()) {
                continue;
            }
            String livre = GoreCorteLivre.marca(p.osso(), p.fracao(), false);
            if (GoreCorteLivre.colocar(visual, livre) || GoreCorteLivre.temMarca(visual, livre)) {
                visual.getBodyVisuals().remove(v);
            }
        }
    }

    static List<GoreCorteLivre.Pedido> feitosNoZumbi(IsoZombie zumbi) {
        List<GoreCorteLivre.Pedido> feitos = new ArrayList<>(GoreCorteLivre.pedidosDaDecisao(zumbi));
        HumanVisual visual = zumbi == null ? null : zumbi.getHumanVisual();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            GoreCorteLivre.Pedido antigo = nome == null || !nome.startsWith(PREFIXO) ? null : pedidoDaMarca(nome);
            if (antigo != null && !antigo.parte()) {
                feitos.add(antigo);
            }
        }
        return feitos;
    }

    static int tirarMarcasDoCadaver(HumanVisual visual, String marcaDaParte) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return 0;
        }
        GoreCorteLivre.Pedido parte = GoreCorteLivre.daMarca(marcaDaParte);
        int antes = corpo.size();
        corpo.removeIf(item -> {
            String nome = item == null ? null : item.getClothingItemName();
            return marcaDoGore(nome) && !GoreCorteLivre.abaixoDaParte(pedidoDaMarca(nome), parte);
        });
        int tiradas = antes - corpo.size();
        trocarCotosPorLivres(visual);
        GoreCorteLivre.esquecer(visual);
        return tiradas;
    }

    static int tirarHerdadasDoPedacoAntigo(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return 0;
        }
        GoreCorteLivre.Pedido daPeca = null;
        for (ItemVisual item : corpo) {
            GoreCorteLivre.Pedido p = item == null ? null : pedidoDaMarca(item.getClothingItemName());
            daPeca = p != null && p.parte() ? p : daPeca;
        }
        GoreCorteLivre.Pedido parte = daPeca;
        int antes = corpo.size();
        corpo.removeIf(item -> {
            String nome = item == null ? null : item.getClothingItemName();
            return marcaDoGore(nome) && !nome.contains("_parte_") && !GoreCorteLivre.abaixoDaParte(pedidoDaMarca(nome), parte);
        });
        int tiradas = antes - corpo.size();
        trocarCotosPorLivres(visual);
        GoreCorteLivre.esquecer(visual);
        return tiradas;
    }

    static void herdadasDoPedacoSalvo(IsoDeadBody pedaco) {
        HumanVisual visual = pedaco.getHumanVisual();
        boolean fragmento = pedaco.hasModData() && pedaco.getModData().rawget(GorePreFratura.CHAVE_DO_PEDACO) != null;
        List<GoreCorteLivre.Pedido> livres = visual == null || fragmento ? List.of() : GoreCorteLivre.pedidosDoVisual(visual);
        if (!livres.isEmpty() && livres.get(0).parte()) {
            marcasDoCadaverForaDoPedaco += tirarHerdadasDoPedacoAntigo(visual);
        }
    }

    static String marcaDoPedacoAntigo(IsoDeadBody pedaco) {
        HumanVisual visual = pedaco == null ? null : pedaco.getHumanVisual();
        Lido lido = visual == null ? null : ler(pedaco, visual);
        if (lido == null || lido.parte() == null) {
            return null;
        }
        List<GoreCorteLivre.Pedido> livres = GoreCorteLivre.pedidosDoVisual(visual);
        if (!livres.isEmpty() && livres.get(0).parte()) {
            return null;
        }
        return marcaNoCadaver(lido.parte(), true);
    }

    static void fixosDoCorpoSalvo(IsoDeadBody corpo) {
        HumanVisual visual = corpo.getHumanVisual();
        for (ItemVisual v : new ArrayList<>(visual.getBodyVisuals())) {
            tirarFixosQueForam(corpo, pedidoDaMarca(v.getClothingItemName()));
        }
    }

    static void fixosDoPedacoSalvo(IsoDeadBody pedaco) {
        HumanVisual visual = pedaco.getHumanVisual();
        GoreCorteLivre.Pedido corte = null;
        for (int i = 0; visual != null && i < visual.getBodyVisuals().size(); i++) {
            GoreCorteLivre.Pedido p = pedidoDaMarca(visual.getBodyVisuals().get(i).getClothingItemName());
            corte = p != null && p.parte() ? p : corte;
        }
        fixosForaDaPeca += fixosSoDaPeca(visual, corte);
    }

    static boolean converterPedacoAntigo(IsoDeadBody pedaco) {
        try {
            String marca = marcaDoPedacoAntigo(pedaco);
            if (marca == null || !GoreCorteLivre.colocar(pedaco.getHumanVisual(), marca)) {
                return false;
            }
            marcasDoCadaverForaDoPedaco += tirarHerdadasDoPedacoAntigo(pedaco.getHumanVisual());
            pedacosAntigosConvertidos++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static boolean cortarCadaver(IsoDeadBody cadaver, Decisao decisao, long semente) throws java.io.IOException,
            ReflectiveOperationException {
        String corpo = marcaNoCadaver(decisao.corte(), false);
        String parte = marcaNoCadaver(decisao.corte(), true);
        if (corpo == null || parte == null || !GoreCorteLivre.colocar(cadaver.getHumanVisual(), corpo)) {
            return false;
        }
        soltarDoCadaver(cadaver, parte, levarRoupasDoCadaver(cadaver, ROUPAS.getOrDefault(decisao.corte(), Set.of()), true, true), semente,
                new GoreCorteLivre.Pedido(RAMO.get(decisao.corte()), 0.5f, true), GoreParte.ITEM_DO_COTO.get(decisao.corte()));
        return true;
    }

    static void cortarCabecaDoCadaver(IsoDeadBody cadaver, String plano, long semente) throws java.io.IOException,
            ReflectiveOperationException {
        cadaver.getHumanVisual().addBodyVisualFromClothingItemName(GoreCorteLivre.marcaDaCabeca(plano, false));
        GoreCorteLivre.esquecer(cadaver.getHumanVisual());
        soltarDoCadaver(cadaver, GoreCorteLivre.marcaDaCabeca(plano, true),
                levarRoupasDoCadaver(cadaver, GoreCabeca.ROUPAS.getOrDefault(plano, Set.of()), true), semente,
                new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, true, plano, cadaver.isFemale()), null);
    }

    private static void soltarDoCadaver(IsoDeadBody cadaver, String marcaDaParte, Roupas roupas, long semente, GoreCorteLivre.Pedido corte,
                                        String item) throws java.io.IOException, ReflectiveOperationException {
        java.nio.ByteBuffer dados = java.nio.ByteBuffer.allocate(1 << 20);
        cadaver.save(dados, false);
        dados.flip();
        dados.get();
        dados.get();
        IsoDeadBody parte = new IsoDeadBody(IsoWorld.instance.currentCell);
        GoreSemSaque.COPIANDO.set(Boolean.TRUE);
        try {
            parte.load(dados, IsoWorld.getWorldVersion(), false);
        } finally {
            GoreSemSaque.COPIANDO.remove();
        }
        parte.getObjectID().reset();
        campo("characterOnlineId").setShort(parte, (short) -1);
        parte.setFakeDead(false);
        parte.setReanimateTime(-1.0f);
        marcasDoCadaverForaDoPedaco += tirarMarcasDoCadaver(parte.getHumanVisual(), marcaDaParte);
        if (!GoreCorteLivre.colocar(parte.getHumanVisual(), marcaDaParte)) {
            return;
        }
        if (item != null) {
            parte.getModData().rawset(GoreParte.CHAVE_DO_ITEM, item);
        }
        vestirParte(parte, roupas, corte);
        GorePedaco.assentar(parte);
        tirarFixosQueForam(cadaver, corte);
        float ang = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 340));
        float distancia = 0.35f + 0.4f * GoreSemente.uniforme(semente, 341);
        float x = cadaver.getX() + (float) Math.cos(ang) * distancia;
        float y = cadaver.getY() + (float) Math.sin(ang) * distancia;
        IsoGridSquare quadrado = IsoWorld.instance.currentCell.getGridSquare(x, y, cadaver.getZ());
        if (quadrado == null) {
            quadrado = cadaver.getSquare();
            x = cadaver.getX();
            y = cadaver.getY();
        }
        if (quadrado == null) {
            return;
        }
        parte.setX(x);
        parte.setY(y);
        parte.setZ(cadaver.getZ());
        parte.getModData().rawset(CHAVE_VOO, cadaver.getX() + "," + cadaver.getY() + "," + (cadaver.getZ() + 0.12f));
        parte.setSquare(quadrado);
        parte.setCurrent(quadrado);
        GoreSemSaque.decidir(parte);
        GoreJogo.porNoChao(quadrado, parte);
        levarPresosDoCadaver(cadaver, parte, corte);
        if (GameServer.server) {
            GameServer.sendCorpse(parte);
        }
        synchronized (PRAZOS) {
            PRAZOS.add(new Object[] {parte, System.currentTimeMillis()});
        }
        partes++;
        aplicados++;
    }

    static void cabecaNoCadaverCliente(IsoDeadBody cadaver, String plano, long semente) {
        GoreCorteLivre.colocar(cadaver.getHumanVisual(), GoreCorteLivre.marcaDaCabeca(plano, false));
        levarRoupasDoCadaver(cadaver, GoreCabeca.ROUPAS.getOrDefault(plano, Set.of()), false);
        GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, true, plano, cadaver.isFemale());
        tirarPresosDoCadaver(cadaver, daParte);
        tirarFixosQueForam(cadaver, daParte);
        GoreCadaver.redesenhar(cadaver);
        aplicados++;
        if (GoreSangue.sangueLigado()) {
            GoreSangue.espirrar(cadaver.getX(), cadaver.getY(), cadaver.getZ() + 0.05f, 1.0f, 0.0f,
                    new GoreSangue.Jato(6, 0.6f, 3.0f, 0.02f), semente);
        }
    }

    static void aplicarNoCadaverCliente(IsoDeadBody cadaver, Decisao decisao, long semente) {
        if (!cortesDoCadaver(cadaver).contains(decisao.corte())) {
            cadaver.getHumanVisual().addBodyVisualFromClothingItemName(nomeDoCoto(decisao.corte(), "corpo", decisao.destruido()));
        }
        depoisDoCorteNoCadaverCliente(cadaver, decisao.corte(), semente);
    }

    static void corteDoCadaverNoCliente(IsoDeadBody cadaver, String corte, long semente) {
        String marca = marcaNoCadaver(corte, false);
        if (marca != null) {
            GoreCorteLivre.colocar(cadaver.getHumanVisual(), marca);
        }
        depoisDoCorteNoCadaverCliente(cadaver, corte, semente);
    }

    private static void depoisDoCorteNoCadaverCliente(IsoDeadBody cadaver, String corte, long semente) {
        levarRoupasDoCadaver(cadaver, corte, false);
        GoreCorteLivre.Pedido daParte = new GoreCorteLivre.Pedido(RAMO.get(corte), 0.5f, true);
        tirarPresosDoCadaver(cadaver, daParte);
        tirarFixosQueForam(cadaver, daParte);
        GoreCadaver.redesenhar(cadaver);
        aplicados++;
        if (GoreSangue.sangueLigado()) {
            GoreSangue.espirrar(cadaver.getX(), cadaver.getY(), cadaver.getZ() + 0.05f, 1.0f, 0.0f,
                    new GoreSangue.Jato(6, 0.6f, 3.0f, 0.02f), semente);
        }
    }

    public static void tiqueServidor() {
        GoreAquecimento.servidor();
        GoreAquecimento.anotar();
        long relogioDoGore = GoreTempo.comecar();
        try {
            GoreManchas.tique();
            long agora = System.currentTimeMillis();
            esquecerAcertos(agora);
            vencerGolpes(agora);
            List<Object[]> vencidos = new ArrayList<>();
            synchronized (PENDURADOS) {
                Iterator<Map.Entry<IsoZombie, Object[]>> presos = PENDURADOS.entrySet().iterator();
                while (presos.hasNext()) {
                    Map.Entry<IsoZombie, Object[]> e = presos.next();
                    IsoZombie zumbi = e.getKey();
                    if (zumbi == null || zumbi.isDead() || zumbi.getCurrentSquare() == null) {
                        presos.remove();
                    } else if (agora >= (Long) e.getValue()[1]) {
                        vencidos.add(new Object[] {zumbi, e.getValue()});
                        presos.remove();
                    }
                }
            }
            for (Object[] v : vencidos) {
                try {
                    Object[] dados = (Object[]) v[1];
                    aplicar((IsoZombie) v[0], new Decisao((String) dados[0], false), (Long) dados[2] ^ 0x50AL, (Float) dados[3],
                            (Float) dados[4], null, null, false);
                } catch (Throwable erro) {
                    falhar(erro);
                }
            }
            synchronized (PRAZOS) {
                Iterator<Object[]> it = PRAZOS.iterator();
                while (it.hasNext()) {
                    Object[] par = it.next();
                    if (agora - (Long) par[1] < PRAZO_DO_VOO) {
                        continue;
                    }
                    IsoDeadBody parte = (IsoDeadBody) par[0];
                    if (parte.hasModData()) {
                        parte.getModData().rawset(CHAVE_VOO, null);
                    }
                    it.remove();
                }
            }
        } finally {
            GoreTempo.terminar("corte_tique", relogioDoGore);
        }
    }

    static void comecarJa(IsoDeadBody corpo) {
        try {
            anotarPresosDaPeca(corpo);
            if (corpo.hasModData() && corpo.getModData().rawget(CHAVE_VOO) instanceof String && VISTOS.putIfAbsent(corpo, Boolean.TRUE) == null) {
                comecarVoo(corpo);
                voosVistos++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void visto(Object dono) {
        if (dono instanceof IsoDeadBody corpo) {
            comecarJa(corpo);
        }
    }

    static boolean esperandoVoo(Object corpo) {
        return NOVOS.contains(corpo);
    }

    public static void desenhoDoIso(Object dono) {
        visto(dono);
        if (GIRAR.isEmpty() || !(dono instanceof IsoDeadBody corpo)) {
            return;
        }
        float[] pedido = GIRAR.remove(corpo);
        if (pedido != null) {
            trocarCarta(corpo, (int) pedido[0], pedido[1], pedido[2]);
        }
    }

    static boolean trocarCarta(IsoDeadBody corpo, int quarto, float angulo, float giro) {
        try {
            if (DeadBodyAtlas.instance == null) {
                return false;
            }
            DeadBodyAtlas.BodyTexture[] cartas = CARTAS.get(corpo);
            if (cartas == null) {
                cartas = prepararCartas(corpo, angulo, giro);
                CARTAS.put(corpo, cartas);
            }
            Field campo = campoDaCarta;
            if (campo == null) {
                campo = IsoDeadBody.class.getDeclaredField("atlasTex");
                campo.setAccessible(true);
                campoDaCarta = campo;
            }
            campo.set(corpo, cartas[quarto % QUARTOS_DO_GIRO]);
            if (quarto >= QUARTOS_DO_GIRO) {
                CARTAS.remove(corpo);
                devolverCartas(cartas, CARTAS_LIVRES);
            }
            cartasGiradas++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static <T> void devolverCartas(T[] cartas, Livres<T> livres) {
        for (int k = 1; k < cartas.length; k++) {
            if (cartas[k] != cartas[0]) {
                livres.devolver(cartas[k]);
            }
        }
    }

    static DeadBodyAtlas.BodyTexture[] prepararCartas(IsoDeadBody corpo, float angulo, float giro) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            DeadBodyAtlas.BodyTexture[] cartas = new DeadBodyAtlas.BodyTexture[QUARTOS_DO_GIRO];
            float antes = corpo.getAngle();
            DeadBodyAtlas.BodyTexture repouso = corpo.getAtlasTexture();
            if (repouso == null) {
                corpo.setForwardDirectionAngle(anguloDoQuarto(angulo, giro, 0));
                repouso = DeadBodyAtlas.instance.getBodyTexture(corpo);
                cartasDesenhadas++;
            }
            cartas[0] = repouso;
            for (int k = 1; k < QUARTOS_DO_GIRO; k++) {
                corpo.setForwardDirectionAngle(anguloDoQuarto(angulo, giro, k));
                DeadBodyAtlas.BodyTexture livre = CARTAS_LIVRES.pegar();
                if (livre != null) {
                    redesenharLivre(livre, corpo);
                    cartas[k] = livre;
                } else if (CARTAS_LIVRES.criar()) {
                    cartas[k] = DeadBodyAtlas.instance.getBodyTexture(corpo);
                } else {
                    cartas[k] = repouso;
                }
                cartasDesenhadas++;
            }
            corpo.setForwardDirectionAngle(antes);
            DeadBodyAtlas.instance.render();
            return cartas;
        } finally {
            GoreTempo.terminar("voo_cartas", relogioDoGore);
        }
    }

    static void redesenharLivre(DeadBodyAtlas.BodyTexture livre, IsoDeadBody corpo) {
        DeadBodyAtlas.instance.invalidateBodyTexture(livre, corpo);
    }

    static int quartoNoVoo(float t, float duracao) {
        if (duracao == DURACAO_DO_VOO) {
            return quartoNoVoo(t);
        }
        if (t >= duracao) {
            return QUARTOS_DO_GIRO;
        }
        return Math.max(0, Math.min(QUARTOS_DO_GIRO - 1, (int) (QUARTOS_DO_GIRO * t / duracao)));
    }

    static int quartoNoVoo(float t) {
        if (t >= DURACAO_DO_VOO) {
            return QUARTOS_DO_GIRO;
        }
        return Math.max(0, Math.min(QUARTOS_DO_GIRO - 1, (int) (QUARTOS_DO_GIRO * t / DURACAO_DO_VOO)));
    }

    static float anguloDoQuarto(float angulo, float giro, int quarto) {
        return angulo + giro * DURACAO_DO_VOO * quarto / QUARTOS_DO_GIRO;
    }

    public static void tique() {
        GoreTempo.quadro();
        GoreAquecimento.ensaiar();
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRede.apresentacao()) {
                return;
            }
            for (IsoDeadBody corpo; (corpo = NOVOS.poll()) != null; ) {
                comecarVoo(corpo);
            }
            long agora = System.currentTimeMillis();
            synchronized (VOOS) {
            Iterator<Voo> it = VOOS.iterator();
            while (it.hasNext()) {
                Voo v = it.next();
                if (v.dono != null && GoreVisual.pendente(v.dono)) {
                    v.inicio = agora;
                    GoreVoo3D.reiniciar(v.corpo, agora);
                }
                float t = (agora - v.inicio) / 1000.0f;
                if (v.plano != null) {
                    float[] o = GoreBalistica.origemNoTempo(v.plano, Math.min(t, v.plano.total()));
                    v.corpo.setX(o[0]);
                    v.corpo.setY(o[1]);
                    v.corpo.setZ(o[2] / GoreBalistica.ANDAR);
                    amostrar(v, t);
                    if (t >= v.plano.total()) {
                        v.corpo.setX(v.fx);
                        v.corpo.setY(v.fy);
                        v.corpo.setZ(v.fz);
                        GorePedaco.pousou(v.corpo);
                        it.remove();
                    }
                    continue;
                }
                float[] p = posicaoNoVoo(t, v.sx, v.sy, v.sz, v.fx, v.fy, v.fz, v.altura, v.duracao);
                v.corpo.setX(p[0]);
                v.corpo.setY(p[1]);
                v.corpo.setZ(p[2]);
                if (v.giro != 0.0f && t < v.duracao) {
                    v.corpo.setForwardDirectionAngle(v.angulo + v.giro * (v.duracao == DURACAO_DO_VOO ? t : t * DURACAO_DO_VOO / v.duracao));
                }
                int quarto = v.deCelula ? quartoNoVoo(t, v.duracao) : 0;
                if (quarto != v.quarto) {
                    v.quarto = quarto;
                    float angulo = anguloDoQuarto(v.angulo, v.giro, quarto);
                    if (quarto == QUARTOS_DO_GIRO) {
                        v.corpo.setForwardDirectionAngle(angulo);
                    }
                    GIRAR.put(v.corpo, new float[] {quarto, v.angulo, v.giro});
                }
                if (t >= v.duracao + DURACAO_DO_QUIQUE) {
                    v.corpo.setX(v.fx);
                    v.corpo.setY(v.fy);
                    v.corpo.setZ(v.fz);
                    GorePedaco.pousou(v.corpo);
                    it.remove();
                }
            }
            }
        } finally {
            GoreTempo.terminar("corte_quadro", relogioDoGore);
        }
    }

    static boolean amostraNaHora(int feitas, long ultima, long agora, boolean pouso) {
        return feitas == 0 || pouso || agora - ultima >= AMOSTRA_DO_VOO_MS;
    }

    static boolean amostrar(Voo v, float t) {
        if (!GoreRegistro.ligado() || v.amostras >= AMOSTRAS_POR_PEDACO || amostrasDoVoo >= AMOSTRAS_NO_TOTAL) {
            return false;
        }
        long agora = System.currentTimeMillis();
        if (!amostraNaHora(v.amostras, v.ultimaAmostra, agora, t >= v.plano.total())) {
            return false;
        }
        v.ultimaAmostra = agora;
        v.amostras++;
        amostrasDoVoo++;
        float[] c = GoreBalistica.centro(v.plano, Math.min(t, v.plano.total()));
        GoreRegistro.anotar("cli_voo_amostra", "p=" + System.identityHashCode(v.corpo) + "|t=" + String.format(java.util.Locale.ROOT, "%.3f", t)
                + "|x=" + String.format(java.util.Locale.ROOT, "%.3f", c[0]) + "|y=" + String.format(java.util.Locale.ROOT, "%.3f", c[1]) + "|z="
                + String.format(java.util.Locale.ROOT, "%.3f", c[2]) + "|ang=" + String.format(java.util.Locale.ROOT, "%.3f",
                        GoreBalistica.angulo(v.plano, Math.min(t, v.plano.total()))));
        return true;
    }

    static float[] posicaoNoVoo(float t, float sx, float sy, float sz, float fx, float fy, float fz) {
        return posicaoNoVoo(t, sx, sy, sz, fx, fy, fz, ALTURA_DO_VOO);
    }

    static float[] posicaoNoVoo(float t, float sx, float sy, float sz, float fx, float fy, float fz, float altura, float duracao) {
        if (duracao == DURACAO_DO_VOO) {
            return posicaoNoVoo(t, sx, sy, sz, fx, fy, fz, altura);
        }
        if (t >= duracao) {
            float q = Math.min(1.0f, (t - duracao) / DURACAO_DO_QUIQUE);
            return new float[] {fx, fy, fz + ALTURA_DO_QUIQUE * 4.0f * q * (1.0f - q)};
        }
        float s = Math.max(0.0f, t / duracao);
        float base = sz + (fz - sz) * s;
        return new float[] {sx + (fx - sx) * s, sy + (fy - sy) * s, Math.max(fz, base + altura * 4.0f * s * (1.0f - s))};
    }

    static float[] posicaoNoVoo(float t, float sx, float sy, float sz, float fx, float fy, float fz, float altura) {
        if (t >= DURACAO_DO_VOO) {
            float q = Math.min(1.0f, (t - DURACAO_DO_VOO) / DURACAO_DO_QUIQUE);
            return new float[] {fx, fy, fz + ALTURA_DO_QUIQUE * 4.0f * q * (1.0f - q)};
        }
        float s = Math.max(0.0f, t / DURACAO_DO_VOO);
        float base = sz + (fz - sz) * s;
        return new float[] {sx + (fx - sx) * s, sy + (fy - sy) * s, Math.max(fz, base + altura * 4.0f * s * (1.0f - s))};
    }

    private static void comecarVoo(IsoDeadBody corpo) {
        if (!corpo.hasModData()) {
            return;
        }
        Object texto = corpo.getModData().rawget(CHAVE_VOO);
        if (!(texto instanceof String inicio)) {
            return;
        }
        GoreBalistica.Plano plano = GoreBalistica.ler(inicio);
        if (plano != null) {
            Voo v = new Voo();
            v.corpo = corpo;
            v.dono = GorePedaco.donoDe(corpo);
            v.plano = plano;
            v.sx = plano.sx();
            v.sy = plano.sy();
            v.sz = plano.sz() / GoreBalistica.ANDAR;
            v.fx = corpo.getX();
            v.fy = corpo.getY();
            v.fz = corpo.getZ();
            v.angulo = corpo.getAngle();
            v.inicio = System.currentTimeMillis();
            v.deCelula = GorePreFratura.doCorpo(corpo) != null;
            v.duracao = plano.total();
            synchronized (VOOS) {
                VOOS.add(v);
            }
            long semente = Double.doubleToLongBits(v.sx * 31.0 + v.sy * 17.0 + v.fx * 7.0 + v.fy);
            GoreVoo3D.comecar(corpo, plano, v.inicio, semente, v.dono);
            if (v.deCelula) {
                GoreGotas.rastroBalistico(plano, v.fz, v.inicio, semente);
            }
            voos++;
            return;
        }
        String[] partes3 = inicio.split(",");
        if (partes3.length != 3 && partes3.length != 5) {
            return;
        }
        Voo v = new Voo();
        v.corpo = corpo;
        v.dono = GorePedaco.donoDe(corpo);
        v.sx = Float.parseFloat(partes3[0]);
        v.sy = Float.parseFloat(partes3[1]);
        v.sz = Float.parseFloat(partes3[2]);
        v.fx = corpo.getX();
        v.fy = corpo.getY();
        v.fz = corpo.getZ();
        if (partes3.length == 5) {
            v.altura = Float.parseFloat(partes3[3]);
            v.giro = Float.parseFloat(partes3[4]);
            v.angulo = corpo.getAngle();
        }
        v.inicio = System.currentTimeMillis();
        long semente = Double.doubleToLongBits(v.sx * 31.0 + v.sy * 17.0 + v.fx * 7.0 + v.fy);
        v.voltas = GoreSemente.uniforme(semente, 2101) < 0.5f ? -1 : 1;
        v.voltasDeLado = GoreSemente.uniforme(semente, 2102) < 0.5f ? 0 : (GoreSemente.uniforme(semente, 2103) < 0.5f ? -1 : 1);
        v.deCelula = GorePreFratura.doCorpo(corpo) != null;
        v.duracao = duracaoDoVoo(partes3.length == 5 ? v.altura : 0.0f, v.deCelula);
        synchronized (VOOS) {
            VOOS.add(v);
        }
        GoreVoo3D.comecar(corpo, v.sx, v.sy, v.sz, v.fx, v.fy, v.fz, v.altura,
                partes3.length == 5 ? v.angulo + v.giro * DURACAO_DO_VOO : corpo.getAngle(), v.deCelula, v.inicio, semente,
                v.duracao + DURACAO_DO_QUIQUE, v.dono);
        if (v.deCelula) {
            GoreGotas.rastroDoPedaco(v.sx, v.sy, v.sz, v.fx, v.fy, v.fz, v.altura, v.duracao, v.inicio, semente);
            if (v.giro != 0.0f) {
                GIRAR.put(corpo, new float[] {0.0f, v.angulo, v.giro});
            }
        }
        voos++;
    }

    private static Field campo(String nome) throws NoSuchFieldException {
        Field f = "ragdollFall".equals(nome) ? campoRagdollFall : campoOnline;
        if (f == null) {
            f = IsoDeadBody.class.getDeclaredField(nome);
            f.setAccessible(true);
            if ("ragdollFall".equals(nome)) {
                campoRagdollFall = f;
            } else {
                campoOnline = f;
            }
        }
        return f;
    }

    static Lido ler(Object chave, HumanVisual visual) {
        if (visual == null) {
            return null;
        }
        ItemVisuals corpo = visual.getBodyVisuals();
        int tamanho = corpo == null ? 0 : corpo.size();
        if (tamanho == 0) {
            return null;
        }
        List<String> marcas = new ArrayList<>();
        for (ItemVisual item : corpo) {
            String nome = item == null ? null : item.getClothingItemName();
            if (nome != null && nome.startsWith(PREFIXO)) {
                marcas.add(nome);
            }
        }
        boolean feminino = visual.isFemale();
        Lido lido = LIDOS.get(chave);
        if (lido != null && lido.feminino() == feminino && lido.marcas().equals(marcas)) {
            return lido;
        }
        List<String> cortes = new ArrayList<>();
        List<String> presos = new ArrayList<>();
        String parte = null;
        boolean[] destruidos = new boolean[CORTES.length];
        for (ItemVisual coto : corpo) {
            String nome = coto.getClothingItemName();
            if (nome == null || !nome.startsWith(PREFIXO)) {
                continue;
            }
            String resto = nome.substring(PREFIXO.length());
            for (int i = 0; i < CORTES.length; i++) {
                String corte = CORTES[i];
                if (resto.equals(corte + "_corpo_pendurado")) {
                    presos.add(corte);
                } else if (resto.startsWith(corte + "_corpo_")) {
                    cortes.add(corte);
                    destruidos[i] = resto.endsWith("destruido");
                } else if (resto.startsWith(corte + "_parte_")) {
                    parte = corte;
                }
            }
        }
        presos.removeAll(cortes);
        lido = new Lido(List.copyOf(marcas), feminino, List.copyOf(cortes), parte, destruidos, List.copyOf(presos));
        LIDOS.put(chave, lido);
        return lido;
    }

    public static void esconder(AnimationPlayer jogador) {
        if (desligado || jogador == null || !GoreChave.ligado()) {
            return;
        }
        try {
            Object dono = GoreCorpo.dono(jogador);
            HumanVisual visual;
            boolean mulher;
            if (dono instanceof IsoZombie zumbi) {
                visual = zumbi.getHumanVisual();
                mulher = zumbi.isFemale();
            } else if (dono instanceof IsoDeadBody cadaver) {
                visual = cadaver.getHumanVisual();
                mulher = cadaver.isFemale();
                centrarPedaco(jogador, cadaver);
            } else {
                return;
            }
            List<GoreCorteLivre.Pedido> livresDoDono = GoreCorteLivre.pedidosDoVisual(visual);
            if (!livresDoDono.isEmpty()) {
                esconderLivre(jogador, livresDoDono, dono);
                GoreSombra.desenhado(jogador, dono, livresDoDono.get(0), livresDoDono);
            }
            Lido lido = ler(dono, visual);
            if (!livresDoDono.isEmpty() || lido != null && !lido.cortes().isEmpty()) {
                GoreVigia.ossosComCorte(dono);
            }
            if (lido == null || lido.cortes().isEmpty() && lido.parte() == null) {
                return;
            }
            if (lido.parte() != null && dono instanceof IsoDeadBody cadaver) {
                comecarJa(cadaver);
            }
            SkinningData dados = jogador.getSkinningData();
            if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
                return;
            }
            Esqueleto esqueleto = ESQUELETOS.computeIfAbsent(dados, d -> new Esqueleto(tabelaDoCorpo(d.boneIndices, mulher),
                    d.boneIndices, d.skeletonHierarchy));
            if (lido.parte() != null) {
                GoreCorteTabela.Ponto ponto = GoreCorteTabela.ponto(esqueleto.nome, lido.parte(), "parte");
                int[] ramo = esqueleto.ramo(RAMO.get(lido.parte()));
                if (ponto == null || ramo.length == 0) {
                    return;
                }
                float[] q = pontoNoModelo(jogador, esqueleto, ponto);
                if (q == null) {
                    return;
                }
                boolean[] fica = new boolean[jogador.getModelTransformsCount()];
                for (int i : ramo) {
                    if (i < fica.length) {
                        fica[i] = true;
                    }
                }
                for (int i = 0; i < fica.length; i++) {
                    if (!fica[i]) {
                        fechar(jogador.getModelTransformAt(i), q);
                    }
                }
                if (COTO_DO_PESCOCO.equals(lido.parte()) && GoreRegistro.ligado()) {
                    medirCoto(jogador, dono, esqueleto, lido.parte(), ponto, q, true, fica);
                }
                String raizDaParte = RAMO.get(lido.parte());
                for (String corte : lido.cortes()) {
                    String raiz = RAMO.get(corte);
                    Integer indice = raiz == null ? null : esqueleto.indices.get(raiz);
                    if (raiz == null || raiz.equals(raizDaParte) || indice == null || indice >= fica.length || !fica[indice]) {
                        continue;
                    }
                    GoreCorteTabela.Ponto ponta = GoreCorteTabela.ponto(esqueleto.nome, corte, "corpo");
                    float[] qp = ponta == null ? null : pontoNoModelo(jogador, esqueleto, ponta);
                    if (qp == null) {
                        continue;
                    }
                    for (int i : esqueleto.ramo(raiz)) {
                        if (i < fica.length) {
                            fechar(jogador.getModelTransformAt(i), qp);
                        }
                    }
                }
                GoreSombra.desenhado(jogador, dono, pedidoDaMarca(PREFIXO + lido.parte() + "_parte_"));
                escondidos++;
                return;
            }
            for (String corte : lido.cortes()) {
                GoreCorteTabela.Ponto ponto = GoreCorteTabela.ponto(esqueleto.nome, corte, "corpo");
                if (ponto == null) {
                    continue;
                }
                float[] q = pontoNoModelo(jogador, esqueleto, ponto);
                if (q == null) {
                    continue;
                }
                for (int i : esqueleto.ramo(RAMO.get(corte))) {
                    if (i < jogador.getModelTransformsCount()) {
                        fechar(jogador.getModelTransformAt(i), q);
                    }
                }
                if (COTO_DO_PESCOCO.equals(corte) && GoreRegistro.ligado()) {
                    medirCoto(jogador, dono, esqueleto, corte, ponto, q, false, null);
                }
            }
            escondidos++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean planoCorta() {
        return !GameServer.server && GoreCorteVisivel.podeDesenhar() && (!GoreCorteVisivel.viewpointPresente() || GoreCamada3D.ativa());
    }

    static final float PERTO_DA_JUNTA_NO_CORPO = 0.25f;

    static boolean endireita(GoreCorteLivre.Pedido pedido) {
        return GoreCorteLivre.pertoDaJunta(pedido) && (pedido.parte() || pedido.fracao() <= PERTO_DA_JUNTA_NO_CORPO);
    }

    static void endireitar(AnimationPlayer jogador, SkinningData dados, Map<String, Integer> indices, GoreCorteLivre.Pedido pedido, boolean[] presas) {
        if (!endireita(pedido)) {
            return;
        }
        String acima = GoreCorteLivre.ACIMA.get(pedido.osso());
        if (pedido.parte()) {
            seguir(jogador, dados, indices.get(pedido.osso()), indices.get(acima), presas);
            return;
        }
        seguir(jogador, dados, indices.get(acima), indices.get(pedido.osso()), presas);
        seguir(jogador, dados, indices.get(acima), indices.get(GoreCorteLivre.FILHO.get(pedido.osso())), presas);
    }

    private static void seguir(AnimationPlayer jogador, SkinningData dados, Integer fica, Integer segue, boolean[] presas) {
        if (fica == null || segue == null || dados.boneOffset == null || Math.max(fica, segue) >= Math.min(presas.length, dados.boneOffset.size())
                || presas[segue] || dados.boneOffset.get(fica) == null || dados.boneOffset.get(segue) == null) {
            return;
        }
        Matrix4f repouso = Matrix4f.invert(dados.boneOffset.get(segue), new Matrix4f());
        if (repouso != null) {
            Matrix4f daPele = Matrix4f.mul(dados.boneOffset.get(fica), jogador.getModelTransformAt(fica), new Matrix4f());
            Matrix4f.mul(repouso, daPele, jogador.getModelTransformAt(segue));
        }
    }

    private static int vizinhoDoCorte(Esqueleto esqueleto, int osso) {
        String nome = esqueleto.doIndice().get(osso);
        Integer filho = nome == null || !GoreCorteLivre.OSSOS_DOS_MEMBROS.contains(nome) ? null : esqueleto.indices.get(GoreCorteLivre.FILHO.get(nome));
        return filho == null ? -1 : filho;
    }

    static boolean comOutroPrograma(zombie.core.skinnedmodel.model.ModelInstance p) {
        zombie.core.skinnedmodel.shader.Shader efeito = p.model == null || p.model.isStatic || p.parentBoneName != null || p.attachmentNameParent != null ? null
                : p.model.effect;
        return efeito != null && !"basicEffect".equalsIgnoreCase(efeito.getName());
    }

    private static boolean[] ossosComPecaPresa(AnimationPlayer jogador, Esqueleto esqueleto, int total) {
        zombie.core.skinnedmodel.advancedanimation.AnimatedModel modelo = GoreCorpo.modelo(jogador);
        zombie.core.skinnedmodel.model.ModelInstance raiz = modelo == null ? null : modelo.getModelInstance();
        if (raiz == null || comOutroPrograma(raiz)) {
            return null;
        }
        boolean[] presas = new boolean[total];
        for (int k = 0; k < raiz.sub.size(); k++) {
            zombie.core.skinnedmodel.model.ModelInstance p = raiz.sub.get(k);
            if (comOutroPrograma(p)) {
                return null;
            }
            zombie.scripting.objects.ModelAttachment a = raiz.getAttachmentById(p.attachmentNameParent);
            a = a == null ? raiz.getAttachmentById(p.parentBoneName) : a;
            String nome = a == null ? p.parentBoneName : a.getBone();
            Integer i = nome == null ? null : esqueleto.indices.get(nome);
            if (i != null && i < total) {
                presas[i] = true;
            }
        }
        return presas;
    }

    static void esconderLivre(AnimationPlayer jogador, List<GoreCorteLivre.Pedido> pedidos, Object dono) {
        SkinningData dados = jogador.getSkinningData();
        if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
            return;
        }
        boolean mulher = dono instanceof IsoZombie z ? z.isFemale() : dono instanceof IsoDeadBody c && c.isFemale();
        Esqueleto esqueleto = ESQUELETOS.computeIfAbsent(dados, d -> new Esqueleto(tabelaDoCorpo(d.boneIndices, mulher),
                d.boneIndices, d.skeletonHierarchy));
        int total = jogador.getModelTransformsCount();
        boolean[] presas = dono instanceof IsoDeadBody && planoCorta() ? ossosComPecaPresa(jogador, esqueleto, total) : null;
        if (presas != null) {
            for (GoreCorteLivre.Pedido pedido : pedidos) {
                endireitar(jogador, dados, esqueleto.indices, pedido, presas);
            }
        }
        float[] pontos = PONTOS.get();
        int[] ossos = OSSOS_DO_PEDIDO.get();
        int n = 0;
        boolean medir = !GameServer.server && GoreRegistro.ligado() && medirAgora(dono, pedidos);
        for (int k = 0; k < pedidos.size() && n < ossos.length; k++) {
            GoreCorteLivre.Pedido pedido = pedidos.get(k);
            Integer osso = esqueleto.indices.get(pedido.osso());
            Integer filho = pedido.plano() != null ? osso : esqueleto.indices.get(GoreCorteLivre.FILHO.get(pedido.osso()));
            if (osso == null || filho == null || osso >= total || filho >= total || pedido.plano() != null && !pedido.parte()) {
                continue;
            }
            Matrix4f a = jogador.getModelTransformAt(osso);
            Matrix4f b = jogador.getModelTransformAt(filho);
            float f = pedido.fracao();
            float[] noBind = esqueleto.naPoseDeBind(dados, osso);
            Integer filhoDoBind = esqueleto.indices.get(GoreCorteLivre.FILHO.get(pedido.osso()));
            float[] filhoNoBind = filhoDoBind == null || filhoDoBind >= total ? SEM_BIND : esqueleto.naPoseDeBind(dados, filhoDoBind);
            float comprimento = distancia(noBind, filhoNoBind);
            float px = a.m03 + (b.m03 - a.m03) * f;
            float py = a.m13 + (b.m13 - a.m13) * f;
            float pz = a.m23 + (b.m23 - a.m23) * f;
            boolean longe = pontoLonge(px, py, pz, a.m03, a.m13, a.m23, comprimento);
            if (longe) {
                livresPontoLonge++;
            }
            if (medir) {
                medirCorte(jogador, dono, pedido, px, py, pz, a, b, comprimento, noBind, filhoNoBind, longe);
            }
            pontos[n * 3] = longe ? a.m03 : px;
            pontos[n * 3 + 1] = longe ? a.m13 : py;
            pontos[n * 3 + 2] = longe ? a.m23 : pz;
            ossos[n] = pedido.parte() ? -1 - osso : osso;
            n++;
        }
        int fechados = 0;
        boolean peca = !pedidos.isEmpty() && pedidos.get(0).parte();
        Integer daCintura = esqueleto.indices.get(GoreCorteLivre.OSSO_DA_CINTURA);
        for (int k = 0; k < n; k++) {
            boolean parte = ossos[k] < 0;
            int osso = parte ? -1 - ossos[k] : ossos[k];
            int[] lista = daCintura != null && osso == daCintura ? esqueleto.fechadosDaCintura(parte)
                    : parte ? esqueleto.foraDoRamoLivre(osso, total) : esqueleto.ramoLivre(osso);
            int vizinho = presas == null || peca ? -1 : vizinhoDoCorte(esqueleto, osso);
            for (int i : lista) {
                if (i < total && (parte || i != osso) && (presas == null || presas[i] || !peca && i != vizinho)) {
                    fechar(jogador.getModelTransformAt(i), pontos[k * 3], pontos[k * 3 + 1], pontos[k * 3 + 2]);
                    fechados++;
                }
            }
        }
        GoreTripa.mover(jogador, esqueleto.indices, dono, pedidos);
        GoreRegistro.ossos(dono, fechados, total);
        if (fechados == 0 && presas == null) {
            return;
        }
        if (!pedidos.isEmpty() && pedidos.get(0).parte()) {
            livresEscondidosParte++;
        } else if (dono instanceof IsoDeadBody) {
            livresEscondidosCadaver++;
        } else {
            livresEscondidosVivo++;
        }
    }

    static final String OSSO_DA_BOCA_DO_PED = "SMB_Mandibula";

    static String tabelaDoCorpo(Map<String, Integer> ossos, boolean mulher) {
        if (ossos != null && ossos.containsKey(OSSO_DA_BOCA_DO_PED)) {
            return mulher ? "ped_fem" : "ped_masc";
        }
        return mulher ? "fem" : "masc";
    }

    static final String COTO_DO_PESCOCO = "pescoco";
    private static final Map<Object, Map<String, GoreCorteLivre.Medida>> MEDIDAS_DO_COTO = Collections.synchronizedMap(new WeakHashMap<>());

    static String corpoDoCoto(String quem, String corte, String referencia, float[] q, float[] pescoco, float[] cabeca, float bind, String fechados,
                              long desdeReset, long desdeCorte, boolean parte) {
        float[] alvo = parte ? cabeca : pescoco;
        float distCm = alvo == null || q == null ? -1.0f : distancia(q, alvo) * 100.0f;
        float limiteCm = bind > 0.0f ? 2.0f * bind * 100.0f : GoreCorteLivre.LONGE_SEM_BIND_CM;
        boolean longe = !(distCm >= 0.0f && distCm <= limiteCm);
        return quem + "|corte=" + corte + "|ref=" + referencia + "|q=" + GoreCorteLivre.xyz(q) + "|pescoco=" + GoreCorteLivre.xyz(pescoco) + "|cabeca="
                + GoreCorteLivre.xyz(cabeca) + "|dist_cm=" + String.format(java.util.Locale.ROOT, "%.2f", distCm) + "|pescoco_cabeca_bind_cm="
                + String.format(java.util.Locale.ROOT, "%.2f", bind * 100.0f) + "|longe=" + (longe ? 1 : 0) + "|fechados=" + fechados
                + "|desde_reset_ms=" + desdeReset + "|desde_corte_ms=" + desdeCorte;
    }

    static void medirCoto(AnimationPlayer jogador, Object dono, Esqueleto esqueleto, String corte, GoreCorteTabela.Ponto ponto, float[] q, boolean parte,
                          boolean[] fica) {
        if (!GoreRegistro.ligado() || GameServer.server || dono == null) {
            return;
        }
        try {
            SkinningData base = jogador.getSkinningData();
            float[] pescoco = GoreCorteLivre.noModelo(jogador, base, "Bip01_Neck");
            float[] cabeca = GoreCorteLivre.noModelo(jogador, base, GoreCabeca.OSSO);
            Integer iPescoco = base.boneIndices.get("Bip01_Neck");
            Integer iCabeca = base.boneIndices.get(GoreCabeca.OSSO);
            float bind = iPescoco == null || iCabeca == null ? -1.0f : distancia(bindDoOsso(base, iPescoco), bindDoOsso(base, iCabeca));
            StringBuilder fechados = new StringBuilder();
            int n = 0;
            if (parte) {
                for (int i = 0; fica != null && i < fica.length; i++) {
                    n += fica[i] ? 0 : 1;
                }
                fechados.append(n).append(":fora_da_cabeca");
            } else {
                for (int i : esqueleto.ramo(RAMO.get(corte))) {
                    if (i < jogador.getModelTransformsCount()) {
                        fechados.append(n == 0 ? "" : "+").append(esqueleto.doIndice().get(i));
                        n++;
                    }
                }
                fechados.insert(0, n + ":");
            }
            String quem = dono instanceof IsoZombie z ? "z=" + z.getOnlineID() + "|dono=" + (parte ? "parte" : "vivo")
                    : dono instanceof IsoDeadBody c ? "c=" + c.getObjectID().getObjectID() + "|dono=" + (parte ? "parte" : "cadaver") : "-=-|dono=-";
            long agora = System.currentTimeMillis();
            long reset = GoreReguas.ultimoReset(dono);
            GoreCorteLivre.Medida m = GoreCorteLivre.medida(MEDIDAS_DO_COTO, dono, corte + (parte ? ":parte" : ""), corte, reset, agora);
            String corpo = corpoDoCoto(quem, corte, ponto.referencia(), q, pescoco, cabeca, bind, fechados.toString(), reset < 0L ? -1L : agora - reset,
                    agora - m.inicio, parte);
            String chave = ponto.referencia() + "/" + n + "/" + corpo.contains("|longe=1");
            if (GoreCorteLivre.anotarAgora(m, agora, chave, q[0], q[1], q[2])) {
                GoreRegistro.anotar("cli_coto", corpo);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static final float[] SEM_BIND = new float[0];

    static float[] bindDoOsso(SkinningData dados, int osso) {
        if (dados == null || dados.boneOffset == null || osso < 0 || osso >= dados.boneOffset.size() || dados.boneOffset.get(osso) == null) {
            return SEM_BIND;
        }
        Matrix4f noModelo = Matrix4f.invert(dados.boneOffset.get(osso), new Matrix4f());
        return noModelo == null ? SEM_BIND : new float[] {noModelo.m03, noModelo.m13, noModelo.m23};
    }

    static float distancia(float[] a, float[] b) {
        if (a == null || b == null || a.length < 3 || b.length < 3) {
            return -1.0f;
        }
        return (float) Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    static boolean pontoLonge(float px, float py, float pz, float nx, float ny, float nz, float comprimento) {
        if (!Float.isFinite(px) || !Float.isFinite(py) || !Float.isFinite(pz)) {
            return true;
        }
        if (!(comprimento > 0.0f)) {
            return false;
        }
        float dx = px - nx;
        float dy = py - ny;
        float dz = pz - nz;
        return dx * dx + dy * dy + dz * dz > LONGE_DO_PESCOCO * LONGE_DO_PESCOCO * comprimento * comprimento;
    }

    static boolean medirAgora(Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        if (dono == null) {
            return false;
        }
        long reset = GoreReguas.ultimoReset(dono);
        Object[] visto = CORTES_MEDIDOS.get(dono);
        if (visto != null && pedidos.equals(visto[0]) && visto[1] instanceof Long r && r == reset) {
            return false;
        }
        CORTES_MEDIDOS.put(dono, new Object[] {List.copyOf(pedidos), reset});
        return true;
    }

    static String origemDaPose(AnimationPlayer jogador, Object dono, GoreCorteLivre.Pedido pedido, Matrix4f a, Matrix4f b, float[] noBind,
                               float[] filhoNoBind) {
        String quem = pedido.parte() ? "parte" : dono instanceof IsoDeadBody ? "cadaver" : "vivo";
        boolean bind = distancia(new float[] {a.m03, a.m13, a.m23}, noBind) >= 0.0f
                && distancia(new float[] {a.m03, a.m13, a.m23}, noBind) <= NA_POSE_DE_BIND
                && distancia(new float[] {b.m03, b.m13, b.m23}, filhoNoBind) >= 0.0f
                && distancia(new float[] {b.m03, b.m13, b.m23}, filhoNoBind) <= NA_POSE_DE_BIND;
        return quem + "_" + (bind ? "bind" : jogador.isRagdolling() ? "ragdoll" : "animacao");
    }

    static void medirCorte(AnimationPlayer jogador, Object dono, GoreCorteLivre.Pedido pedido, float px, float py, float pz, Matrix4f a, Matrix4f b,
                           float comprimento, float[] noBind, float[] filhoNoBind, boolean longe) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        try {
            float[] p = {px, py, pz};
            float[] pescoco = {a.m03, a.m13, a.m23};
            float dist = distancia(p, pescoco);
            float atual = distancia(pescoco, new float[] {b.m03, b.m13, b.m23});
            String id = dono instanceof IsoZombie z ? "z=" + z.getOnlineID() : dono instanceof IsoDeadBody c ? "c=" + c.getObjectID().getObjectID() : "-";
            GoreRegistro.anotar("cli_corte_p", id + "|osso=" + pedido.osso() + "|f=" + GoreRegistro.num(pedido.fracao()) + "|p="
                    + GoreRegistro.num(p[0]) + "," + GoreRegistro.num(p[1]) + "," + GoreRegistro.num(p[2]) + "|pescoco=" + GoreRegistro.num(pescoco[0]) + ","
                    + GoreRegistro.num(pescoco[1]) + "," + GoreRegistro.num(pescoco[2]) + "|dist_cm=" + GoreRegistro.num(dist * 100.0f)
                    + "|pescoco_cabeca_cm=" + GoreRegistro.num(atual * 100.0f) + "|pescoco_cabeca_bind_cm=" + GoreRegistro.num(comprimento * 100.0f)
                    + "|origem=" + origemDaPose(jogador, dono, pedido, a, b, noBind, filhoNoBind) + "|desde_reset_ms=" + GoreReguas.desdeReset(dono)
                    + "|guarda=" + (longe ? 1 : 0));
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void centrarPedaco(AnimationPlayer jogador, IsoDeadBody cadaver) {
        GorePreFratura.Pedaco pedaco = GorePreFratura.doCorpo(cadaver);
        SkinningData dados = pedaco == null ? null : jogador.getSkinningData();
        float[] centro = dados == null || dados.boneIndices == null || dados.boneOffset == null ? null : GorePreFratura.centro(pedaco);
        if (centro == null) {
            return;
        }
        Integer osso = dados.boneIndices.get(GorePreFratura.OSSOS.get(pedaco.regiao())[0]);
        int total = jogador.getModelTransformsCount();
        if (osso == null || osso >= total || osso >= dados.boneOffset.size() || dados.boneOffset.get(osso) == null) {
            return;
        }
        float[] noModelo = centroNoModelo(dados.boneOffset.get(osso), jogador.getModelTransformAt(osso), centro);
        for (int i = 0; i < total; i++) {
            deslocar(jogador.getModelTransformAt(i), noModelo[0], noModelo[2]);
        }
        pedacosCentrados++;
    }

    static float[] centroNoModelo(Matrix4f inversaDoOsso, Matrix4f osso, float[] centro) {
        float[] local = transformar(inversaDoOsso, centro[0], centro[1], centro[2]);
        return transformar(osso, local[0], local[1], local[2]);
    }

    static void deslocar(Matrix4f m, float dx, float dz) {
        m.m03 -= dx;
        m.m23 -= dz;
    }

    private static float[] pontoNoModelo(AnimationPlayer jogador, Esqueleto esqueleto, GoreCorteTabela.Ponto ponto) {
        Integer ref = esqueleto.indices.get(ponto.referencia());
        if (ref == null || ref >= jogador.getModelTransformsCount()) {
            return null;
        }
        return transformar(jogador.getModelTransformAt(ref), ponto.x(), ponto.y(), ponto.z());
    }

    static float[] transformar(Matrix4f m, float x, float y, float z) {
        return new float[] {m.m00 * x + m.m01 * y + m.m02 * z + m.m03, m.m10 * x + m.m11 * y + m.m12 * z + m.m13,
            m.m20 * x + m.m21 * y + m.m22 * z + m.m23};
    }

    static void fechar(Matrix4f m, float[] q) {
        fechar(m, q[0], q[1], q[2]);
    }

    static void fechar(Matrix4f m, float x, float y, float z) {
        m.m00 = 0.0f;
        m.m01 = 0.0f;
        m.m02 = 0.0f;
        m.m10 = 0.0f;
        m.m11 = 0.0f;
        m.m12 = 0.0f;
        m.m20 = 0.0f;
        m.m21 = 0.0f;
        m.m22 = 0.0f;
        m.m03 = x;
        m.m13 = y;
        m.m23 = z;
        m.m30 = 0.0f;
        m.m31 = 0.0f;
        m.m32 = 0.0f;
        m.m33 = 1.0f;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }

    static Map<String, Boolean> descrever(List<String> cortes, boolean[] destruidos) {
        Map<String, Boolean> saida = new LinkedHashMap<>();
        for (int i = 0; i < CORTES.length; i++) {
            if (cortes.contains(CORTES[i])) {
                saida.put(CORTES[i], destruidos[i]);
            }
        }
        return saida;
    }
}
