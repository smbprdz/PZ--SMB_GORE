package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import zombie.IndieGL;
import zombie.Lua.LuaManager;
import zombie.characters.IsoZombie;
import zombie.core.SpriteRenderer;
import zombie.core.math.PZMath;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.SkeletonBone;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.core.skinnedmodel.model.SkinningBoneHierarchy;
import zombie.core.textures.ColorInfo;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureDraw;
import zombie.iso.IsoCamera;
import zombie.iso.IsoCell;
import zombie.iso.IsoDepthHelper;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoUtils;
import zombie.iso.IsoWorld;
import zombie.iso.Vector3;
import zombie.network.GameServer;

public final class GoreGotas {
    static final int MAXIMO = 6000;
    static final byte POUSA = 0;
    static final byte PEDACO = 1;
    static final byte NEVOA = 2;
    static final byte FARELO = 3;
    static final byte RASTRO = 4;
    static final int PRIORIDADES = 5;
    private static final int[] ORDEM = new int[MAXIMO * 2];
    static final int FARELO_DO_ESTOURO = 16;
    static final long FARELO_NO_CHAO_MS = 1500L;
    static final int GOTAS_DO_RASTRO = 5;
    static final int PASSOS_POR_SEGUNDO = 30;
    static final float ANDA = 0.3f;
    static final int PINGO_A_CADA = 12;
    static final int PASSOS_MAXIMOS = 150;
    static final float PEDACO_EM_VOLTA_MINIMO = 0.25f;
    static final float PEDACO_EM_VOLTA_MAXIMO = 0.5f;
    static final float PEDACO_A_FRENTE = 0.8f;
    static final float DESVIO_DO_JOGO = 0.2f;
    static final float TAMANHO_PEQUENA = 0.034f;
    static final float TAMANHO_MEDIA = 0.052f;
    static final float TAMANHO_GRANDE = 0.07f;
    static final int PEDACOS_NA_SAIDA = 6;
    static final int BORRIFO_MINIMO = 6;
    static final int BORRIFO_MAXIMO = 28;
    static final float BORRIFO_POR_GOTA = 1.2f;
    static final float BORRIFO_PARA_TRAS = 0.2f;
    static final float NEVOA_VIDA_MINIMA = 0.3f;
    static final float NEVOA_VIDA_MAXIMA = 0.55f;
    static final float GRAVIDADE_REAL = 9.8f / 2.4494896f;
    static final float GRAVIDADE_POR_PASSO = GRAVIDADE_REAL / (PASSOS_POR_SEGUNDO * PASSOS_POR_SEGUNDO);
    static final float ARRASTO_DO_AR = 0.03f;
    static final long PEDACO_NO_CHAO_MS = 25000L;
    static final int CAPACIDADE = MAXIMO * 2;
    private static volatile int limite = MAXIMO;
    private static volatile long pedacoNoChaoMs = PEDACO_NO_CHAO_MS;
    static final float[] COR = {0.3f, 0.012f, 0.02f};
    static final float LADO_MINIMO_ISO = 2.4f;
    static final float SATELITE_DESDE = TAMANHO_MEDIA;
    static final int SATELITES = 2;
    static final long RASTRO_MS = 40L;
    static final float TRACO_NO_ISO = 4.0f;
    static final float TRACO_NO_3D = 5.0f;
    static final float NEVOA_DESCE = 0.35f;
    static final float[] COR_PEDACO = {0.5f, 0.12f, 0.1f};
    static final float[] COR_NEVOA = {0.42f, 0.0f, 0.05f};
    static final String DONO = "com/simbaproduz/gore/runtime/GoreGotas";
    static final String NO_MUNDO = "noMundo";
    static final int TESTE_DE_PROFUNDIDADE = 515;
    static final float FRENTE_DO_CHAO = 0.05f;
    static final long MUNDO_VALE_MS = 250L;
    static final String[] PEDACOS_DO_JOGO = {"Giblet_00_0", "Giblet_00_1", "Giblet_00_2", "Giblet_01_0", "Giblet_01_1", "Giblet_01_2"};
    static final int QUADROS_DO_PEDACO = 3;
    static final long QUADRO_DO_PEDACO_MS = 90L;
    static final float PEDACO_GRANDE_DESDE = 0.05f;
    static final float FARELO_DO_JOGO = 0.6f;
    static final float[] TINTA_DO_PEDACO_DO_JOGO = {0.42f, 0.42f, 0.42f};
    private static final float[] SX = new float[CAPACIDADE];
    private static final float[] SY = new float[CAPACIDADE];
    private static final float[] SZ = new float[CAPACIDADE];
    private static final float[] VX = new float[CAPACIDADE];
    private static final float[] VY = new float[CAPACIDADE];
    private static final float[] VZ = new float[CAPACIDADE];
    private static final float[] EX = new float[CAPACIDADE];
    private static final float[] EY = new float[CAPACIDADE];
    private static final float[] EZ = new float[CAPACIDADE];
    private static final int[] PASSOS = new int[CAPACIDADE];
    private static final float[] TAMANHO = new float[CAPACIDADE];
    private static final float[] GIRO = new float[CAPACIDADE];
    private static final long[] T0 = new long[CAPACIDADE];
    private static final byte[] TIPO = new byte[CAPACIDADE];
    private static final Vector3 PONTO = new Vector3();
    private static final float[] TELA = new float[2];
    private static final float[] TELA_ATRAS = new float[2];
    private static final float[] TELA_CIMA = new float[2];
    private static int quantas;
    private static volatile boolean ligado = true;
    private static volatile long lancadas;
    private static volatile long descartadas;
    private static volatile long gotasNoCoto;
    private static volatile long cartoes;
    private static volatile long cartoesSemVaga;
    private static volatile long quadroDosCartoes;
    private static final boolean[] NO_CARTAO = new boolean[CAPACIDADE];
    private static Field cenaDoQuadro;
    private static Field chamasDaCena;
    private static Field camXDoQuadro;
    private static Field camYDoQuadro;
    private static Field camZDoQuadro;
    private static Method cheia;
    private static Method acrescentar;
    private static final float[] PE = new float[3];
    private static final float[] RETANGULO = new float[4];
    private static final float[] UV = new float[4];
    private static final float[] TINTA = new float[4];
    static final float ALTURA_DO_ANDAR = 2.4494896f;
    static final long CARTOES_VALEM_MS = 250L;
    private static volatile long quadros;
    private static volatile long desenhadas3d;
    private static volatile long desenhadasIso;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static Texture gota;
    private static Texture rastro;
    private static Texture pedaco;
    private static Texture nevoa;
    private static Texture rastroEmPe;
    private static final Texture[] PEDACOS = new Texture[PEDACOS_DO_JOGO.length];
    private static boolean pedacosDoJogo;
    private static volatile long mundoMs;
    private static volatile long noMundo;
    private static volatile long quadrosNoMundo;
    private static final float[] MUNDO = new float[2];
    private static final float[] MUNDO_ATRAS = new float[2];
    private static final float[] COR_DO_PEDACO = new float[3];
    private static volatile long satelites;
    private static volatile long esticadas;
    private static volatile long borrifos;
    private static volatile long nevoas;
    private static volatile long farelos;
    private static volatile long rastros;
    private static Field vistaLigada;
    private static Object telaDoViewpoint;
    private static MethodHandle pixel;
    private static boolean procurouViewpoint;

    private GoreGotas() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static void fatorDeGotas(float fator) {
        limite = Math.max(0, Math.min(CAPACIDADE, Math.round(MAXIMO * fator)));
    }

    static void pedacoNoChaoSegundos(int segundos) {
        pedacoNoChaoMs = Math.max(1, segundos) * 1000L;
    }

    static int limite() {
        return limite;
    }

    static long pedacoNoChaoMs() {
        return pedacoNoChaoMs;
    }

    static String contagem() {
        return "gotas_vivas=" + quantas + " gotas_lancadas=" + lancadas + " gotas_descartadas=" + descartadas + " gotas_quadros=" + quadros
                + " gotas_3d=" + desenhadas3d + " gotas_iso=" + desenhadasIso + " gotas_no_mundo=" + noMundo + " gotas_quadros_no_mundo=" + quadrosNoMundo
                + " gotas_pedaco_do_jogo=" + pedacosDoJogo + " gotas_viewpoint=" + (pixel == null ? "nao" : "sim")
                + " gotas_no_coto=" + gotasNoCoto + " gotas_borrifo=" + borrifos + " gotas_nevoa=" + nevoas + " gotas_farelo=" + farelos + " gotas_rastro_do_pedaco=" + rastros + " gotas_satelites=" + satelites + " gotas_esticadas=" + esticadas + " gotas_cartoes=" + cartoes + " gotas_cartoes_sem_vaga=" + cartoesSemVaga + " gotas_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " gotas_ultima_falha=" + ultimaFalha);
    }

    static int vivas() {
        return quantas;
    }

    static byte tipo(int i) {
        return TIPO[i];
    }

    static boolean satelite(int i) {
        return TIPO[i] == POUSA && PASSOS[i] == 5 && TAMANHO[i] == 0.012f;
    }

    static float tamanho(int i) {
        return TAMANHO[i];
    }

    static long msDosPassos(int passos) {
        return (passos * 1000L + PASSOS_POR_SEGUNDO - 1) / PASSOS_POR_SEGUNDO;
    }

    static long comeco(int i) {
        return T0[i];
    }

    static long fim(int i) {
        return T0[i] + msDosPassos(PASSOS[i]);
    }

    static void limpar() {
        quantas = 0;
    }

    static int passosDaQueda(float altura, float subida) {
        if (altura <= 0.0f) {
            return 1;
        }
        double n = (subida + Math.sqrt(subida * subida + 2.0 * GRAVIDADE_POR_PASSO * altura)) / GRAVIDADE_POR_PASSO;
        return Math.max(1, Math.min(PASSOS_MAXIMOS, (int) Math.ceil(n)));
    }

    static float segundosDaQueda(float altura) {
        return passosDaQueda(altura, 0.0f) / (float) PASSOS_POR_SEGUNDO;
    }

    static float andado(float passos) {
        float r = 1.0f - ARRASTO_DO_AR;
        return ANDA * r * (1.0f - (float) Math.pow(r, passos)) / ARRASTO_DO_AR;
    }

    static float alturaApos(float z0, float vz0, float passos) {
        return z0 + vz0 * passos - 0.5f * GRAVIDADE_POR_PASSO * passos * passos;
    }

    static float subidaPara(float z0, float zFim, int passos) {
        int n = Math.max(1, passos);
        return (zFim - z0 + 0.5f * GRAVIDADE_POR_PASSO * n * n) / n;
    }

    static float subidaDaMancha(float frente, float lado, float aberturaVertical) {
        int h = Float.floatToIntBits(frente) * 73856093 ^ Float.floatToIntBits(lado) * 19349663;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        float u = (h & 0xFFFF) / 65535.0f;
        return aberturaVertical * (u * 1.3f - 0.35f) / PASSOS_POR_SEGUNDO;
    }

    static float tamanhoDoTipo(int tipo) {
        if (tipo >= GoreManchas.PEQUENAS + GoreManchas.MEDIAS) {
            return TAMANHO_GRANDE;
        }
        return tipo >= GoreManchas.PEQUENAS ? TAMANHO_MEDIA : TAMANHO_PEQUENA;
    }

    static float[] inicio(IsoZombie zumbi, String osso, float x, float y, float z, float altura) {
        if (zumbi != null && osso != null) {
            GoreCorteLivre.Pedido corte = GoreCorte.corteAcima(zumbi, osso);
            float[] p = corte == null ? ossoNoMundo(zumbi, osso) : noCoto(zumbi, corte);
            if (p != null) {
                return p;
            }
        }
        return new float[] {x, y, z + altura};
    }

    static float[] noCoto(IsoZombie zumbi, GoreCorteLivre.Pedido corte) {
        float[] origem = ossoNoMundo(zumbi, corte.osso());
        if (origem == null) {
            return null;
        }
        String filho = GoreCorte.FILHO_DO_OSSO.get(corte.osso());
        gotasNoCoto++;
        return GoreCorte.pontoNoOsso(origem, filho == null ? null : ossoNoMundo(zumbi, filho), corte.fracao());
    }

    static float[] ossoNoMundo(IsoZombie zumbi, String nome) {
        try {
            AnimationPlayer animador = zumbi.getAnimationPlayer();
            SkinningBoneHierarchy hierarquia = animador == null ? null : animador.getSkeletonBoneHierarchy();
            SkinningBone osso = hierarquia == null ? null : hierarquia.getBone(SkeletonBone.valueOf(nome));
            if (osso == null) {
                return null;
            }
            Model.boneToWorldCoords(zumbi, osso, PONTO);
            return new float[] {PONTO.x, PONTO.y, PONTO.z};
        } catch (RuntimeException erro) {
            return null;
        }
    }

    static String ossoDaParte(String parte) {
        if (parte == null || parte.isEmpty()) {
            return null;
        }
        try {
            return GoreSangue.ossoDaParte(RagdollBodyPart.valueOf(parte)).name();
        } catch (IllegalArgumentException erro) {
            return null;
        }
    }

    static String ossoDoCoto(String junta) {
        String ramo = junta == null ? null : GoreCorte.RAMO.get(junta);
        String base = GoreSangue.referencia(ramo);
        return base != null ? base : "pescoco".equals(junta) ? "Bip01_Neck" : ramo;
    }

    public static void doEvento(String tipo, IsoZombie zumbi, String osso, float x, float y, float z, float dx, float dy,
                                List<GoreManchas.Mancha> lista, long semente, boolean pedacos, float altura) {
        doEvento(tipo, zumbi, osso, x, y, z, dx, dy, lista, semente, pedacos, altura, null);
    }

    public static void doEvento(String tipo, IsoZombie zumbi, String osso, float x, float y, float z, float dx, float dy,
                                List<GoreManchas.Mancha> lista, long semente, boolean pedacos, float altura, GoreAssinatura.Assinatura assinatura) {
        if (assinatura == null) {
            assinatura = GoreAssinatura.de(GoreCorte.Classe.CORPO, "Axe", "", 0.0f, false);
        }
        if (!ligado || GameServer.server || GoreManchas.MORTE.equals(tipo)) {
            return;
        }
        try {
            long agora = System.currentTimeMillis();
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            int andar = PZMath.fastfloor(z);
            float[] s = inicio(zumbi, osso, x, y, z, altura);
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_gotas", "tipo=" + tipo + "|z=" + (zumbi == null ? -1 : zumbi.getOnlineID()) + "|osso=" + osso + "|evento="
                        + GoreRegistro.pos(x, y) + "|inicio=" + GoreRegistro.pos(s[0], s[1]) + "|alt=" + GoreRegistro.num(s[2]) + "|zumbi_em="
                        + (zumbi == null ? "-" : GoreRegistro.pos(zumbi.getX(), zumbi.getY())) + "|evento_ate_zumbi="
                        + (zumbi == null ? "-" : GoreRegistro.num((float) Math.hypot(x - zumbi.getX(), y - zumbi.getY()))) + "|pedacos=" + pedacos);
            }
            int voam = 0;
            for (GoreManchas.Mancha m : lista) {
                if (!m.voa()) {
                    continue;
                }
                voam++;
                float[] alvo = GoreManchas.ateAParede(celula, x, y, GoreManchas.noMundo(x, y, dx, dy, m), andar);
                int passos = passosDaQueda(altura, subidaDaMancha(m.frente(), m.lado(), assinatura.aberturaVertical()));
                long chega = agora + (long) (m.atraso() * 1000.0f);
                lancar(POUSA, s, alvo[0], alvo[1], z, passos, chega - msDosPassos(passos), tamanhoDoTipo(m.tipo()), 0.0f);
            }
            if (!GoreManchas.RASTRO.equals(tipo) && voam > 0) {
                for (float[] b : planoDoBorrifo(assinatura, voam, semente, dx, dy)) {
                    float[] alvo = GoreManchas.ateAParede(celula, s[0], s[1], new float[] {s[0] + b[0], s[1] + b[1]}, andar);
                    lancar(POUSA, s, alvo[0], alvo[1], z, passosDaQueda(s[2] - z, b[5]), agora + (long) b[3], b[2], 0.0f);
                    borrifos++;
                }
                for (float[] n : planoDaNevoa(assinatura, voam, semente, dx, dy)) {
                    lancarNevoa(s, n, agora);
                    nevoas++;
                }
            }
            if (pedacos) {
                pedacos(s, x, y, z, dx, dy, semente, celula, andar, agora);
                if (GoreManchas.ESTOURO.equals(tipo)) {
                    farelo(s, z, dx, dy, semente, celula, andar, agora);
                }
            } else if (assinatura.pedacos()) {
                pedacosNaSaida(s, z, dx, dy, semente, celula, andar, agora);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static List<float[]> planoDoBorrifo(GoreAssinatura.Assinatura a, int voam, long semente, float dx, float dy) {
        int teto = Math.round(a.borrifoMaximo() * (a.grande() ? GoreAssinatura.GRANDE : 1.0f));
        int n = Math.max(a.borrifoMinimo(), Math.min(teto, Math.round(voam * a.porGota() * a.escala())));
        float rumo = (float) Math.atan2(dy, dx);
        List<float[]> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            boolean atras = GoreSemente.uniforme(semente, 1800 + i) < a.paraTras();
            float abre = GoreSemente.uniforme(semente, 1840 + i) - 0.5f;
            float u = GoreSemente.uniforme(semente, 1880 + i);
            float angulo = atras ? rumo + (float) Math.PI + abre * Math.min(1.6f, a.abertura() * 1.5f) : rumo + abre * a.abertura() * 2.0f;
            float alcance = atras ? a.alcanceMinimo() * 0.6f + 0.25f * u * a.alcanceMinimo()
                    : a.alcanceMinimo() + (a.alcanceMaximo() - a.alcanceMinimo()) * (float) Math.pow(u, 0.7);
            float t = GoreSemente.uniforme(semente, 1920 + i);
            float tamanho = 0.01f + 0.018f * t * t;
            float atraso = 80.0f * GoreSemente.uniforme(semente, 1960 + i);
            float subida = a.aberturaVertical() * (GoreSemente.uniforme(semente, 1990 + i) * 1.3f - 0.35f) / PASSOS_POR_SEGUNDO;
            lista.add(new float[] {alcance * (float) Math.cos(angulo), alcance * (float) Math.sin(angulo), tamanho, atraso, atras ? 1.0f : 0.0f,
                subida});
        }
        return lista;
    }

    static List<float[]> planoDosPedacosNaSaida(long semente, float dx, float dy) {
        float rumo = (float) Math.atan2(dy, dx);
        List<float[]> lista = new ArrayList<>(PEDACOS_NA_SAIDA);
        for (int i = 0; i < PEDACOS_NA_SAIDA; i++) {
            float angulo = rumo + (GoreSemente.uniforme(semente, 2100 + i) - 0.5f) * 1.0f;
            float alcance = 0.5f + 0.9f * GoreSemente.uniforme(semente, 2110 + i);
            float subida = (0.4f + 0.6f * GoreSemente.uniforme(semente, 2120 + i)) / PASSOS_POR_SEGUNDO;
            float tamanho = 0.035f + 0.035f * GoreSemente.uniforme(semente, 2130 + i);
            float giro = (GoreSemente.uniforme(semente, 2140 + i) * 2.0f - 1.0f) * 12.0f;
            lista.add(new float[] {alcance * (float) Math.cos(angulo), alcance * (float) Math.sin(angulo), subida, tamanho, giro});
        }
        return lista;
    }

    static void pedacosNaSaida(float[] s, float z, float dx, float dy, long semente, IsoCell celula, int andar, long agora) {
        for (float[] p : planoDosPedacosNaSaida(semente, dx, dy)) {
            float[] chao = GoreManchas.ateAParede(celula, s[0], s[1], new float[] {s[0] + p[0], s[1] + p[1]}, andar);
            lancar(PEDACO, s, chao[0], chao[1], z, passosDaQueda(s[2] - z, p[2]), agora, p[3], p[4]);
        }
    }

    static List<float[]> planoDoFarelo(long semente, float dx, float dy) {
        float rumo = (float) Math.atan2(dy, dx);
        List<float[]> lista = new ArrayList<>(FARELO_DO_ESTOURO);
        for (int i = 0; i < FARELO_DO_ESTOURO; i++) {
            float a = (i + GoreSemente.uniforme(semente, 2300 + i)) / FARELO_DO_ESTOURO;
            float desvio = (GoreSemente.uniforme(semente, 2320 + i) < 0.5f ? -1.0f : 1.0f) * (float) Math.PI * a * a;
            float alcance = (0.25f + 0.75f * GoreSemente.uniforme(semente, 2340 + i)) * (0.6f + 0.4f * (float) Math.cos(desvio));
            float subida = (0.3f + 0.7f * GoreSemente.uniforme(semente, 2360 + i)) / PASSOS_POR_SEGUNDO;
            float tamanho = 0.010f + 0.012f * GoreSemente.uniforme(semente, 2380 + i);
            float giro = (GoreSemente.uniforme(semente, 2400 + i) * 2.0f - 1.0f) * 16.0f;
            lista.add(new float[] {alcance * (float) Math.cos(rumo + desvio), alcance * (float) Math.sin(rumo + desvio), subida, tamanho, giro});
        }
        return lista;
    }

    static void farelo(float[] s, float z, float dx, float dy, long semente, IsoCell celula, int andar, long agora) {
        for (float[] p : planoDoFarelo(semente, dx, dy)) {
            float[] chao = GoreManchas.ateAParede(celula, s[0], s[1], new float[] {s[0] + p[0], s[1] + p[1]}, andar);
            lancar(FARELO, s, chao[0], chao[1], z, passosDaQueda(s[2] - z, p[2]), agora, p[3], p[4]);
            farelos++;
        }
    }

    static List<float[]> planoDoRastroDoPedaco(float sx, float sy, float sz, float fx, float fy, float fz, float altura, long semente) {
        return planoDoRastroDoPedaco(sx, sy, sz, fx, fy, fz, altura, GoreCorte.DURACAO_DO_VOO, semente);
    }

    static List<float[]> planoDoRastroDoPedaco(float sx, float sy, float sz, float fx, float fy, float fz, float altura, float duracao,
                                               long semente) {
        float n = Math.max(1.0e-4f, (float) Math.hypot(fx - sx, fy - sy));
        float ux = (fx - sx) / n;
        float uy = (fy - sy) / n;
        List<float[]> lista = new ArrayList<>(GOTAS_DO_RASTRO);
        for (int j = 0; j < GOTAS_DO_RASTRO; j++) {
            float t = duracao * (0.05f + 0.75f * (j + GoreSemente.uniforme(semente, 2200 + j)) / GOTAS_DO_RASTRO);
            float[] p = GoreCorte.posicaoNoVoo(t, sx, sy, sz, fx, fy, fz, altura, duracao);
            float lado = (GoreSemente.uniforme(semente, 2210 + j) - 0.5f) * 0.12f;
            float atras = 0.05f + 0.1f * GoreSemente.uniforme(semente, 2220 + j);
            float tamanho = 0.012f + 0.02f * GoreSemente.uniforme(semente, 2230 + j);
            lista.add(new float[] {p[0], p[1], p[2], p[0] - ux * atras - uy * lado, p[1] - uy * atras + ux * lado, t, tamanho});
        }
        return lista;
    }

    static List<float[]> planoDoRastroBalistico(GoreBalistica.Plano b, long semente) {
        float vh = (float) Math.hypot(b.vx(), b.vy());
        float ux = vh > 1.0e-4f ? b.vx() / vh : 1.0f;
        float uy = vh > 1.0e-4f ? b.vy() / vh : 0.0f;
        List<float[]> lista = new ArrayList<>(GOTAS_DO_RASTRO);
        for (int j = 0; j < GOTAS_DO_RASTRO; j++) {
            float t = b.tempo() * (0.05f + 0.75f * (j + GoreSemente.uniforme(semente, 2200 + j)) / GOTAS_DO_RASTRO);
            float[] c = GoreBalistica.centro(b, t);
            float lado = (GoreSemente.uniforme(semente, 2210 + j) - 0.5f) * 0.12f;
            float atras = 0.05f + 0.1f * GoreSemente.uniforme(semente, 2220 + j);
            float tamanho = 0.012f + 0.02f * GoreSemente.uniforme(semente, 2230 + j);
            lista.add(new float[] {c[0], c[1], c[2] / GoreBalistica.ANDAR, c[0] - ux * atras - uy * lado, c[1] - uy * atras + ux * lado, t, tamanho});
        }
        return lista;
    }

    static void rastroBalistico(GoreBalistica.Plano b, float fz, long inicio, long semente) {
        if (!ligado || GameServer.server) {
            return;
        }
        try {
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            int andar = PZMath.fastfloor(fz);
            for (float[] g : planoDoRastroBalistico(b, semente)) {
                float[] s = {g[0], g[1], g[2]};
                float[] chao = GoreManchas.ateAParede(celula, g[0], g[1], new float[] {g[3], g[4]}, andar);
                lancar(RASTRO, s, chao[0], chao[1], fz, passosDaQueda(g[2] - fz, 0.0f), inicio + (long) (g[5] * 1000.0f), g[6], 0.0f);
                rastros++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void rastroDoPedaco(float sx, float sy, float sz, float fx, float fy, float fz, float altura, long inicio, long semente) {
        rastroDoPedaco(sx, sy, sz, fx, fy, fz, altura, GoreCorte.DURACAO_DO_VOO, inicio, semente);
    }

    static void rastroDoPedaco(float sx, float sy, float sz, float fx, float fy, float fz, float altura, float duracao, long inicio, long semente) {
        if (!ligado || GameServer.server) {
            return;
        }
        try {
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            int andar = PZMath.fastfloor(fz);
            for (float[] g : planoDoRastroDoPedaco(sx, sy, sz, fx, fy, fz, altura, duracao, semente)) {
                float[] s = {g[0], g[1], g[2]};
                float[] chao = GoreManchas.ateAParede(celula, g[0], g[1], new float[] {g[3], g[4]}, andar);
                lancar(RASTRO, s, chao[0], chao[1], fz, passosDaQueda(g[2] - fz, 0.0f), inicio + (long) (g[5] * 1000.0f), g[6], 0.0f);
                rastros++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static long vida(int i) {
        return TIPO[i] == PEDACO ? fim(i) + pedacoNoChaoMs : TIPO[i] == FARELO ? fim(i) + FARELO_NO_CHAO_MS : fim(i);
    }

    static int prioridade(byte tipo, float tamanho) {
        if (tipo == PEDACO || tipo == POUSA && tamanho >= SATELITE_DESDE) {
            return 0;
        }
        if (tipo == NEVOA) {
            return 1;
        }
        if (tipo == RASTRO) {
            return 2;
        }
        return tipo == POUSA ? 3 : 4;
    }

    static void ordenarPorPrioridade() {
        int n = 0;
        for (int nivel = 0; nivel < PRIORIDADES; nivel++) {
            for (int i = 0; i < quantas; i++) {
                if (prioridade(TIPO[i], TAMANHO[i]) == nivel) {
                    ORDEM[n++] = i;
                }
            }
        }
    }

    static int[] cortePorPrioridade(long agora, int vagas) {
        int[] conta = new int[PRIORIDADES * 2];
        int livres = vagas;
        ordenarPorPrioridade();
        for (int k = 0; k < quantas; k++) {
            int i = ORDEM[k];
            if (agora < T0[i] || agora > vida(i)) {
                continue;
            }
            int nivel = prioridade(TIPO[i], TAMANHO[i]);
            if (livres > 0) {
                livres--;
                conta[nivel]++;
            } else {
                conta[PRIORIDADES + nivel]++;
            }
        }
        return conta;
    }

    static int vivasEm(long agora) {
        int n = 0;
        for (int i = 0; i < quantas; i++) {
            n += agora >= T0[i] && agora <= vida(i) ? 1 : 0;
        }
        return n;
    }

    static List<float[]> planoDaNevoa(GoreAssinatura.Assinatura a, int voam, long semente, float dx, float dy) {
        int n = a.nevoas();
        List<float[]> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            float deriva = 0.08f + 0.1f * GoreSemente.uniforme(semente, 2000 + i);
            float lado = (GoreSemente.uniforme(semente, 2010 + i) - 0.5f) * 0.12f;
            float vida = NEVOA_VIDA_MINIMA + (NEVOA_VIDA_MAXIMA - NEVOA_VIDA_MINIMA) * GoreSemente.uniforme(semente, 2020 + i);
            float tamanho = (0.16f + 0.12f * GoreSemente.uniforme(semente, 2030 + i)) * a.tamanhoDaNevoa();
            lista.add(new float[] {dx * deriva - dy * lado, dy * deriva + dx * lado, -NEVOA_DESCE, vida, tamanho, 30.0f * i});
        }
        return lista;
    }

    static float[] satelite(float ex, float ey, float vx, float vy, int i) {
        int h = Float.floatToIntBits(ex) * 73856093 ^ Float.floatToIntBits(ey) * 19349663 ^ (i + 1) * 83492791;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        h ^= h >>> 15;
        float u = (h & 0xFFFF) / 65535.0f;
        float w = ((h >>> 16) & 0xFFFF) / 65535.0f;
        float n = Math.max(1.0e-4f, (float) Math.hypot(vx, vy));
        float angulo = (float) Math.atan2(vy / n, vx / n) + (u - 0.5f) * 1.4f;
        float salto = 0.05f + 0.1f * w;
        return new float[] {ex + salto * (float) Math.cos(angulo), ey + salto * (float) Math.sin(angulo)};
    }

    static void lancarNevoa(float[] s, float[] n, long agora) {
        if (quantas >= limite) {
            descartadas++;
            return;
        }
        int i = quantas++;
        TIPO[i] = NEVOA;
        SX[i] = s[0];
        SY[i] = s[1];
        SZ[i] = s[2];
        EX[i] = s[0] + n[0];
        EY[i] = s[1] + n[1];
        EZ[i] = s[2] + n[2];
        VX[i] = 0.0f;
        VY[i] = 0.0f;
        VZ[i] = 0.0f;
        PASSOS[i] = Math.max(1, Math.round(n[3] * PASSOS_POR_SEGUNDO));
        TAMANHO[i] = n[4];
        T0[i] = agora + (long) n[5];
        GIRO[i] = 0.0f;
        lancadas++;
    }

    static float vidaDaNevoa(int i, long agora) {
        return Math.max(0.0f, Math.min(1.0f, (agora - T0[i]) / (PASSOS[i] * 1000.0f / PASSOS_POR_SEGUNDO)));
    }

    static float tamanhoDaNevoa(float vida) {
        return 0.4f + 0.6f * (float) Math.sqrt(vida);
    }

    static float alfaDaNevoa(float vida) {
        return 0.32f * (float) Math.pow(1.0f - vida, 1.4);
    }

    static void pedacos(float[] s, float x, float y, float z, float dx, float dy, long semente, IsoCell celula, int andar, long agora) {
        int passos = passosDaQueda(s[2] - z, 0.0f);
        float ate = andado(passos);
        int n = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0) {
                    continue;
                }
                float vx = i * (PEDACO_EM_VOLTA_MINIMO + (PEDACO_EM_VOLTA_MAXIMO - PEDACO_EM_VOLTA_MINIMO) * GoreSemente.uniforme(semente, 1610 + n))
                        + (GoreSemente.uniforme(semente, 1630 + n) - 0.5f) * DESVIO_DO_JOGO;
                float vy = j * (PEDACO_EM_VOLTA_MINIMO + (PEDACO_EM_VOLTA_MAXIMO - PEDACO_EM_VOLTA_MINIMO) * GoreSemente.uniforme(semente, 1650 + n))
                        + (GoreSemente.uniforme(semente, 1670 + n) - 0.5f) * DESVIO_DO_JOGO;
                pedaco(s, x, y, z, vx * ate, vy * ate, passos, semente, n, celula, andar, agora);
                n++;
            }
        }
        float vx = dx * PEDACO_A_FRENTE + (GoreSemente.uniforme(semente, 1690) - 0.5f) * DESVIO_DO_JOGO;
        float vy = dy * PEDACO_A_FRENTE + (GoreSemente.uniforme(semente, 1691) - 0.5f) * DESVIO_DO_JOGO;
        pedaco(s, x, y, z, vx * ate, vy * ate, passos, semente, n, celula, andar, agora);
    }

    static void pedaco(float[] s, float x, float y, float z, float ax, float ay, int passos, long semente, int n, IsoCell celula, int andar,
                       long agora) {
        float[] chao = GoreManchas.ateAParede(celula, x, y, new float[] {s[0] + ax, s[1] + ay}, andar);
        lancar(PEDACO, s, chao[0], chao[1], z, passos, agora, 0.035f + 0.035f * GoreSemente.uniforme(semente, 1700 + n),
                (GoreSemente.uniforme(semente, 1720 + n) * 2.0f - 1.0f) * 12.0f);
    }

    static void lancar(byte tipo, float[] s, float ex, float ey, float ez, int passos, long t0, float tamanho, float giro) {
        if (quantas >= (tipo == PEDACO ? MAXIMO : limite)) {
            descartadas++;
            return;
        }
        float ate = Math.max(1.0e-4f, andado(passos));
        int i = quantas++;
        TIPO[i] = tipo;
        SX[i] = s[0];
        SY[i] = s[1];
        SZ[i] = s[2];
        VX[i] = (ex - s[0]) / ate;
        VY[i] = (ey - s[1]) / ate;
        VZ[i] = subidaPara(s[2], ez, passos);
        EX[i] = ex;
        EY[i] = ey;
        EZ[i] = ez;
        PASSOS[i] = passos;
        TAMANHO[i] = tamanho;
        T0[i] = t0;
        GIRO[i] = giro;
        lancadas++;
        if (tipo == POUSA && tamanho >= SATELITE_DESDE && passos > 1) {
            float[] chao = {ex, ey, ez + 0.02f};
            long pousa = t0 + msDosPassos(passos);
            for (int k = 0; k < SATELITES; k++) {
                float[] alvo = satelite(ex, ey, VX[i], VY[i], k);
                lancar(POUSA, chao, alvo[0], alvo[1], ez, 5, pousa, 0.012f, 0.0f);
                satelites++;
            }
        }
    }

    static float[] posicao(int i, long agora, float[] saida) {
        float passos = Math.max(0.0f, (agora - T0[i]) * PASSOS_POR_SEGUNDO / 1000.0f);
        if (TIPO[i] == NEVOA) {
            float f = Math.min(1.0f, passos / PASSOS[i]);
            saida[0] = SX[i] + (EX[i] - SX[i]) * f;
            saida[1] = SY[i] + (EY[i] - SY[i]) * f;
            saida[2] = SZ[i] + (EZ[i] - SZ[i]) * f;
            return saida;
        }
        if (passos >= PASSOS[i]) {
            saida[0] = EX[i];
            saida[1] = EY[i];
            saida[2] = EZ[i];
            return saida;
        }
        float a = andado(passos);
        saida[0] = SX[i] + VX[i] * a;
        saida[1] = SY[i] + VY[i] * a;
        saida[2] = Math.max(EZ[i], alturaApos(SZ[i], VZ[i], passos));
        return saida;
    }

    static void esquecer(long agora) {
        int i = 0;
        while (i < quantas) {
            long vida = TIPO[i] == PEDACO ? fim(i) + pedacoNoChaoMs : TIPO[i] == FARELO ? fim(i) + FARELO_NO_CHAO_MS : fim(i);
            if (agora > vida) {
                int ultimo = --quantas;
                TIPO[i] = TIPO[ultimo];
                SX[i] = SX[ultimo];
                SY[i] = SY[ultimo];
                SZ[i] = SZ[ultimo];
                VX[i] = VX[ultimo];
                VY[i] = VY[ultimo];
                VZ[i] = VZ[ultimo];
                EX[i] = EX[ultimo];
                EY[i] = EY[ultimo];
                EZ[i] = EZ[ultimo];
                PASSOS[i] = PASSOS[ultimo];
                TAMANHO[i] = TAMANHO[ultimo];
                T0[i] = T0[ultimo];
                GIRO[i] = GIRO[ultimo];
            } else {
                i++;
            }
        }
    }

    public static void desenhar() {
        if (!ligado || GameServer.server) {
            return;
        }
        long agora = System.currentTimeMillis();
        esquecer(agora);
        if (quantas == 0) {
            return;
        }
        try {
            if (!texturas()) {
                return;
            }
            boolean tresD = vistaEm3d();
            if (!tresD && agora - mundoMs <= MUNDO_VALE_MS) {
                return;
            }
            quadros++;
            float[] p = new float[3];
            float[] atras = new float[3];
            for (int i = 0; i < quantas; i++) {
                if (agora < T0[i]) {
                    continue;
                }
                if (tresD && noCartao(i, agora)) {
                    continue;
                }
                posicao(i, agora, p);
                if (!projetar(tresD, p[0], p[1], p[2], 0.0f, TELA)) {
                    continue;
                }
                float lado = tamanhoNaTela(tresD, p, TAMANHO[i]);
                if (lado < 0.6f && tresD) {
                    continue;
                }
                if (!tresD) {
                    lado = Math.max(lado, LADO_MINIMO_ISO);
                }
                float luz = luz(p[0], p[1], p[2]);
                if (luz < 0.0f) {
                    continue;
                }
                if (TIPO[i] == NEVOA) {
                    float vida = vidaDaNevoa(i, agora);
                    float largo = lado * tamanhoDaNevoa(vida);
                    SpriteRenderer.instance.render(nevoa, TELA[0] - largo * 0.5f, TELA[1] - largo * 0.5f, largo, largo, COR_NEVOA[0] * luz,
                            COR_NEVOA[1] * luz, COR_NEVOA[2] * luz, alfaDaNevoa(vida), null);
                } else if (TIPO[i] == PEDACO || TIPO[i] == FARELO) {
                    float ang = GIRO[i] * (Math.min(agora, fim(i)) - T0[i]) / 1000.0f;
                    float[] cor = corDoPedaco(luz);
                    quadrado(pedacoDe(i, agora), TELA[0], TELA[1], lado * 1.4f, lado * 1.4f, pedacosDoJogo ? 0.0f : ang, cor[0], cor[1], cor[2], 1.0f);
                } else {
                    posicao(i, Math.max(T0[i], agora - 40L), atras);
                    boolean temAtras = projetar(tresD, atras[0], atras[1], atras[2], 0.0f, TELA_ATRAS);
                    float vx = temAtras ? TELA[0] - TELA_ATRAS[0] : 0.0f;
                    float vy = temAtras ? TELA[1] - TELA_ATRAS[1] : 0.0f;
                    float comprimento = (float) Math.sqrt(vx * vx + vy * vy);
                    if (comprimento > lado * 1.2f) {
                        float ang = (float) Math.atan2(vy, vx);
                        quadrado(rastro, TELA[0] - vx * 0.5f, TELA[1] - vy * 0.5f, Math.min(comprimento * 1.3f, lado * TRACO_NO_ISO), lado,
                                ang, COR[0] * luz, COR[1] * luz, COR[2] * luz, 0.92f);
                    } else {
                        SpriteRenderer.instance.render(gota, TELA[0] - lado * 0.5f, TELA[1] - lado * 0.5f, lado, lado, COR[0] * luz,
                                COR[1] * luz, COR[2] * luz, 0.92f, null);
                    }
                }
                if (tresD) {
                    desenhadas3d++;
                } else {
                    desenhadasIso++;
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static int desenhoDoPedaco(float tamanho, float ex, float ey, long voando) {
        int familia = tamanho >= PEDACO_GRANDE_DESDE ? QUADROS_DO_PEDACO : 0;
        if (voando >= 0L) {
            return familia + (int) (voando / QUADRO_DO_PEDACO_MS % QUADROS_DO_PEDACO);
        }
        int h = Float.floatToIntBits(ex) * 73856093 ^ Float.floatToIntBits(ey) * 19349663;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        h ^= h >>> 15;
        return familia + (h & 0x7FFFFFFF) % QUADROS_DO_PEDACO;
    }

    static Texture pedacoDe(int i, long agora) {
        if (!pedacosDoJogo) {
            return pedaco;
        }
        long voando = agora < fim(i) ? Math.max(0L, agora - T0[i]) : -1L;
        Texture t = PEDACOS[desenhoDoPedaco(TIPO[i] == FARELO ? 0.0f : TAMANHO[i], EX[i], EY[i], voando)];
        return t != null ? t : pedaco;
    }

    static float[] tintaDoPedaco() {
        return pedacosDoJogo ? TINTA_DO_PEDACO_DO_JOGO : COR_PEDACO;
    }

    static float[] corDoPedaco(float luz) {
        float[] tinta = tintaDoPedaco();
        float l = pedacosDoJogo ? Math.min(1.25f, luz) : luz;
        COR_DO_PEDACO[0] = tinta[0] * l;
        COR_DO_PEDACO[1] = tinta[1] * l;
        COR_DO_PEDACO[2] = tinta[2] * l;
        return COR_DO_PEDACO;
    }

    static float profundidadeNoMundo(int camX, int camY, float x, float y, float z) {
        return IsoDepthHelper.getSquareDepthData(camX, camY, x + FRENTE_DO_CHAO, y + FRENTE_DO_CHAO, z).depthStart * 2.0f - 1.0f;
    }

    static void naTelaDoMundo(float x, float y, float z, float offX, float offY, float[] saida) {
        saida[0] = IsoUtils.XToScreen(x, y, z, 0) - offX;
        saida[1] = IsoUtils.YToScreen(x, y, z, 0) - offY;
    }

    public static void noMundo() {
        if (!ligado || GameServer.server) {
            return;
        }
        long agora = System.currentTimeMillis();
        try {
            if (vistaEm3d()) {
                return;
            }
            mundoMs = agora;
            esquecer(agora);
            if (quantas == 0 || !texturas()) {
                return;
            }
            int jogador = IsoCamera.frameState.playerIndex;
            float offX = IsoCamera.frameState.offX;
            float offY = IsoCamera.frameState.offY;
            float zoom = Math.max(0.1f, IsoCamera.frameState.zoom);
            int camX = PZMath.fastfloor(IsoCamera.frameState.camCharacterX);
            int camY = PZMath.fastfloor(IsoCamera.frameState.camCharacterY);
            float[] p = new float[3];
            float[] atras = new float[3];
            boolean preparado = false;
            quadrosNoMundo++;
            long relogioDoGore = GoreTempo.comecar();
            for (int i = 0; i < quantas; i++) {
                if (agora < T0[i]) {
                    continue;
                }
                posicao(i, agora, p);
                float luz = luz(p[0], p[1], p[2], jogador);
                if (luz < 0.0f) {
                    continue;
                }
                naTelaDoMundo(p[0], p[1], p[2], offX, offY, MUNDO);
                naTelaDoMundo(p[0] + TAMANHO[i], p[1] - TAMANHO[i], p[2], offX, offY, MUNDO_ATRAS);
                float lado = Math.max((float) Math.hypot(MUNDO_ATRAS[0] - MUNDO[0], MUNDO_ATRAS[1] - MUNDO[1]) * 0.75f, LADO_MINIMO_ISO * zoom);
                if (!preparado) {
                    preparado = true;
                    SpriteRenderer.instance.StartShader(0, jogador);
                    IndieGL.enableDepthTest();
                    IndieGL.glDepthFunc(TESTE_DE_PROFUNDIDADE);
                    IndieGL.glDepthMask(false);
                    IndieGL.glBlendFunc(770, 771);
                }
                float fundo = profundidadeNoMundo(camX, camY, p[0], p[1], p[2]);
                if (TIPO[i] == NEVOA) {
                    float vida = vidaDaNevoa(i, agora);
                    float largo = lado * tamanhoDaNevoa(vida);
                    TextureDraw.nextZ = fundo;
                    SpriteRenderer.instance.render(nevoa, MUNDO[0] - largo * 0.5f, MUNDO[1] - largo * 0.5f, largo, largo, COR_NEVOA[0] * luz,
                            COR_NEVOA[1] * luz, COR_NEVOA[2] * luz, alfaDaNevoa(vida), null);
                } else if (TIPO[i] == PEDACO || TIPO[i] == FARELO) {
                    float[] cor = corDoPedaco(luz);
                    Texture arte = pedacoDe(i, agora);
                    TextureDraw.nextZ = fundo;
                    if (pedacosDoJogo) {
                        float escala = (TIPO[i] == FARELO ? FARELO_DO_JOGO : 1.0f) * Math.max(1.0f, LADO_MINIMO_ISO * zoom / Math.max(1.0f, arte.getWidth()));
                        float largo = arte.getWidth() * escala;
                        float alto = arte.getHeight() * escala;
                        SpriteRenderer.instance.render(arte, MUNDO[0] - largo * 0.5f, MUNDO[1] - alto * 0.5f, largo, alto, cor[0], cor[1], cor[2], 1.0f, null);
                    } else {
                        float ang = GIRO[i] * (Math.min(agora, fim(i)) - T0[i]) / 1000.0f;
                        quadrado(arte, MUNDO[0], MUNDO[1], lado * 1.4f, lado * 1.4f, ang, cor[0], cor[1], cor[2], 1.0f);
                    }
                } else {
                    posicao(i, Math.max(T0[i], agora - RASTRO_MS), atras);
                    naTelaDoMundo(atras[0], atras[1], atras[2], offX, offY, MUNDO_ATRAS);
                    float vx = MUNDO[0] - MUNDO_ATRAS[0];
                    float vy = MUNDO[1] - MUNDO_ATRAS[1];
                    float comprimento = (float) Math.sqrt(vx * vx + vy * vy);
                    TextureDraw.nextZ = fundo;
                    if (comprimento > lado * 1.2f) {
                        float ang = (float) Math.atan2(vy, vx);
                        quadrado(rastro, MUNDO[0] - vx * 0.5f, MUNDO[1] - vy * 0.5f, Math.min(comprimento * 1.3f, lado * TRACO_NO_ISO), lado, ang,
                                COR[0] * luz, COR[1] * luz, COR[2] * luz, 0.92f);
                    } else {
                        SpriteRenderer.instance.render(gota, MUNDO[0] - lado * 0.5f, MUNDO[1] - lado * 0.5f, lado, lado, COR[0] * luz, COR[1] * luz,
                                COR[2] * luz, 0.92f, null);
                    }
                }
                noMundo++;
                desenhadasIso++;
            }
            GoreTempo.terminar("gotas_no_mundo", relogioDoGore);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float[] peNoViewpoint(float x, float y, float z, float camX, float camY, float camZ, float[] saida) {
        saida[0] = -(x - camX);
        saida[1] = (z - camZ) * ALTURA_DO_ANDAR;
        saida[2] = -(y - camY);
        return saida;
    }

    public static void cartoes(Object quadro) {
        if (!ligado || GameServer.server || quadro == null) {
            return;
        }
        long agora = System.currentTimeMillis();
        java.util.Arrays.fill(NO_CARTAO, false);
        if (quantas == 0 || !texturas()) {
            return;
        }
        try {
            if (cenaDoQuadro == null) {
                Class<?> classeDoQuadro = quadro.getClass();
                cenaDoQuadro = classeDoQuadro.getField("scene");
                camXDoQuadro = classeDoQuadro.getField("camX");
                camYDoQuadro = classeDoQuadro.getField("camY");
                camZDoQuadro = classeDoQuadro.getField("camZ");
                chamasDaCena = cenaDoQuadro.getType().getField("flames");
                cheia = chamasDaCena.getType().getMethod("full");
                acrescentar = chamasDaCena.getType().getMethod("add", Texture.class, float[].class, float[].class, float[].class, float.class,
                        float[].class, boolean.class);
                for (java.lang.reflect.AccessibleObject o : new java.lang.reflect.AccessibleObject[] {cenaDoQuadro, camXDoQuadro, camYDoQuadro,
                    camZDoQuadro, chamasDaCena, cheia, acrescentar}) {
                    o.setAccessible(true);
                }
            }
            Object chamas = chamasDaCena.get(cenaDoQuadro.get(quadro));
            float camX = camXDoQuadro.getFloat(quadro);
            float camY = camYDoQuadro.getFloat(quadro);
            float camZ = camZDoQuadro.getFloat(quadro);
            float[] p = new float[3];
            ordenarPorPrioridade();
            for (int k = 0; k < quantas; k++) {
                int i = ORDEM[k];
                if (agora < T0[i]) {
                    continue;
                }
                if ((boolean) cheia.invoke(chamas)) {
                    cartoesSemVaga++;
                    continue;
                }
                posicao(i, agora, p);
                boolean pedacinho = TIPO[i] == PEDACO || TIPO[i] == FARELO;
                boolean nuvem = TIPO[i] == NEVOA;
                float vida = nuvem ? vidaDaNevoa(i, agora) : 0.0f;
                Texture arte = nuvem ? nevoa : pedacinho ? pedacoDe(i, agora) : gota;
                float meio = nuvem ? TAMANHO[i] * 0.5f * tamanhoDaNevoa(vida) : TAMANHO[i] * (pedacinho ? 0.7f : 0.5f);
                RETANGULO[0] = -meio;
                RETANGULO[1] = -meio;
                RETANGULO[2] = meio;
                RETANGULO[3] = meio;
                if (!nuvem && !pedacinho && agora < fim(i)) {
                    posicao(i, Math.max(T0[i], agora - RASTRO_MS), ATRAS3D);
                    Texture esticada = esticar(p, ATRAS3D, camX, camY, meio);
                    if (esticada != null) {
                        arte = esticada;
                        p[0] = (p[0] + ATRAS3D[0]) * 0.5f;
                        p[1] = (p[1] + ATRAS3D[1]) * 0.5f;
                        p[2] = (p[2] + ATRAS3D[2]) * 0.5f;
                        esticadas++;
                    }
                }
                peNoViewpoint(p[0], p[1], p[2], camX, camY, camZ, PE);
                UV[0] = arte.getXStart();
                UV[1] = arte.getYStart();
                UV[2] = arte.getXEnd();
                UV[3] = arte.getYEnd();
                float[] cor = nuvem ? COR_NEVOA : pedacinho ? tintaDoPedaco() : COR;
                float claro = luz(p[0], p[1], p[2]);
                claro = claro < 0.0f ? 0.35f : claro;
                TINTA[0] = Math.min(1.0f, cor[0] * claro);
                TINTA[1] = Math.min(1.0f, cor[1] * claro);
                TINTA[2] = Math.min(1.0f, cor[2] * claro);
                TINTA[3] = nuvem ? alfaDaNevoa(vida) : 0.92f;
                acrescentar.invoke(chamas, arte, UV, PE, RETANGULO, 0.0f, TINTA, false);
                NO_CARTAO[i] = true;
                cartoes++;
            }
            quadroDosCartoes = agora;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    private static final float[] ATRAS3D = new float[3];

    static Texture esticar(float[] agora, float[] antes, float camX, float camY, float meio) {
        float vx = agora[0] - antes[0];
        float vy = agora[1] - antes[1];
        float vz = (agora[2] - antes[2]) * ALTURA_DO_ANDAR;
        float ox = camX - agora[0];
        float oy = camY - agora[1];
        float n = Math.max(1.0e-4f, (float) Math.hypot(ox, oy));
        float deLado = Math.abs(vx * (-oy / n) + vy * (ox / n));
        float emPe = Math.abs(vz);
        float maior = Math.max(deLado, emPe);
        if (maior < meio * 1.2f) {
            return null;
        }
        float comprido = Math.min(maior, meio * TRACO_NO_3D) * 0.5f;
        if (emPe >= deLado) {
            RETANGULO[1] = -comprido - meio;
            RETANGULO[3] = comprido + meio;
            return rastroEmPe;
        }
        RETANGULO[0] = -comprido - meio;
        RETANGULO[2] = comprido + meio;
        return rastro;
    }

    static boolean noCartao(int i, long agora) {
        return agora - quadroDosCartoes <= CARTOES_VALEM_MS && i < NO_CARTAO.length && NO_CARTAO[i];
    }

    static void quadrado(Texture textura, float cx, float cy, float largura, float altura, float ang, float r, float g, float b, float a) {
        float c = (float) Math.cos(ang);
        float s = (float) Math.sin(ang);
        float hx = largura * 0.5f;
        float hy = altura * 0.5f;
        SpriteRenderer.instance.render(textura, cx - c * hx + s * hy, cy - s * hx - c * hy, cx + c * hx + s * hy, cy + s * hx - c * hy,
                cx + c * hx - s * hy, cy + s * hx + c * hy, cx - c * hx - s * hy, cy - s * hx + c * hy, r, g, b, a, null);
    }

    static float tamanhoNaTela(boolean tresD, float[] p, float tamanho) {
        if (tresD) {
            if (!projetar(true, p[0], p[1], p[2], tamanho, TELA_CIMA)) {
                return 0.0f;
            }
            return (float) Math.hypot(TELA_CIMA[0] - TELA[0], TELA_CIMA[1] - TELA[1]);
        }
        if (!projetar(false, p[0] + tamanho, p[1] - tamanho, p[2], 0.0f, TELA_CIMA)) {
            return 0.0f;
        }
        return (float) Math.hypot(TELA_CIMA[0] - TELA[0], TELA_CIMA[1] - TELA[1]) * 0.75f;
    }

    static boolean projetar(boolean tresD, float x, float y, float z, float altura, float[] saida) {
        if (tresD) {
            try {
                return (boolean) pixel.invoke(telaDoViewpoint, x, y, z, altura, saida);
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        }
        saida[0] = LuaManager.GlobalObject.isoToScreenX(0, x, y, z);
        saida[1] = LuaManager.GlobalObject.isoToScreenY(0, x, y, z);
        return true;
    }

    static float luz(float x, float y, float z) {
        return luz(x, y, z, 0);
    }

    static float luz(float x, float y, float z, int jogador) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        IsoGridSquare quadrado = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(x), PZMath.fastfloor(y), PZMath.fastfloor(z));
        if (quadrado == null) {
            return 0.7f;
        }
        if (!quadrado.isCanSee(jogador)) {
            return -1.0f;
        }
        ColorInfo info = quadrado.getLightInfo(jogador);
        if (info == null) {
            return 0.7f;
        }
        float l = 0.299f * info.r + 0.587f * info.g + 0.114f * info.b;
        return Math.max(0.18f, Math.min(1.25f, 0.25f + l));
    }

    static boolean vistaEm3d() {
        if (!procurouViewpoint) {
            procurouViewpoint = true;
            try {
                ClassLoader sistema = ClassLoader.getSystemClassLoader();
                Class<?> vista = Class.forName("viewpoint.core.View", false, sistema);
                vistaLigada = vista.getDeclaredField("enabled");
                vistaLigada.setAccessible(true);
                Class<?> texto = Class.forName("viewpoint.game.WorldText", false, sistema);
                Field tela = texto.getDeclaredField("screen");
                tela.setAccessible(true);
                telaDoViewpoint = tela.get(null);
                Method metodo = telaDoViewpoint.getClass().getDeclaredMethod("pixel", float.class, float.class, float.class, float.class,
                        float[].class);
                metodo.setAccessible(true);
                pixel = MethodHandles.lookup().unreflect(metodo);
            } catch (ReflectiveOperationException | RuntimeException erro) {
                vistaLigada = null;
                pixel = null;
            }
        }
        if (vistaLigada == null || pixel == null) {
            return false;
        }
        try {
            return vistaLigada.getBoolean(null);
        } catch (IllegalAccessException erro) {
            return false;
        }
    }

    static boolean texturas() {
        if (gota == null) {
            gota = Texture.getSharedTexture("media/textures/SMBGORE/Sangue_Gota.png");
            rastro = Texture.getSharedTexture("media/textures/SMBGORE/Sangue_Rastro.png");
            pedaco = Texture.getSharedTexture("media/textures/SMBGORE/Sangue_Pedaco.png");
            nevoa = Texture.getSharedTexture("media/textures/SMBGORE/Sangue_Nevoa.png");
            rastroEmPe = Texture.getSharedTexture("media/textures/SMBGORE/Sangue_RastroEmPe.png");
            boolean todos = true;
            for (int k = 0; k < PEDACOS_DO_JOGO.length; k++) {
                PEDACOS[k] = Texture.getSharedTexture(PEDACOS_DO_JOGO[k]);
                todos &= PEDACOS[k] != null;
            }
            pedacosDoJogo = todos;
        }
        return gota != null && rastro != null && pedaco != null && nevoa != null && rastroEmPe != null;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
