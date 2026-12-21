package com.simbaproduz.gore.runtime;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;

public final class GoreVigia {
    static final String DONO = "com/simbaproduz/gore/runtime/GoreVigia";
    static final String SAIDA_DO_SANGUE = "sangueSaiu";
    static final String DESCRITOR_DA_SAIDA = "(Ljava/lang/Object;IIIII)V";
    static final int QUADROS_SEM_CORTE = 180;
    static final int CONFERENCIAS_SEM_SANGUE = 3;
    static final long INTERVALO_DO_SANGUE_NS = 1_000_000_000L;
    static final String CORTE = "corte";
    static final String SANGUE = "sangue";
    static final String PZOPT = "pzopt";
    static final String OUTRO = "outro";
    static final String VIEWPOINT = "viewpoint";
    static final String CAMADA = "camada";
    static final String QUEM_DESENHA_NO_3D = "viewpoint.models.";
    private static final Map<Object, Corte> CORTADOS = new ConcurrentHashMap<>();
    private static final ThreadLocal<int[]> PINTADAS = ThreadLocal.withInitial(() -> new int[1]);
    private static volatile String aviso = "";
    private static volatile boolean sangueConfirmado;
    private static volatile long proximaConferencia;
    private static volatile int sangueSemDesenho;
    private static volatile long contaNaTela;
    private static volatile long contaDesenhos;
    private static volatile long contaSaidas;
    private static volatile long contaConferencias;
    private static volatile long contaEsquecidos;
    private static volatile long desenhosDeCortados;
    private static long desenhosVistos;
    private static int quadroVisto = Integer.MIN_VALUE;
    private static int quadrosSemDesenho;

    static final class Corte {
        volatile int ossos;
        int ossosVistos;
        int ossosNoTique;
    }

    private GoreVigia() {
    }

    static String contagem() {
        return "vigia_aviso=" + (aviso.isEmpty() ? "-" : aviso) + " vigia_cortados=" + CORTADOS.size() + " vigia_na_tela=" + contaNaTela
                + " vigia_desenhos=" + contaDesenhos + " vigia_quadros_sem_desenho=" + quadrosSemDesenho + " vigia_saidas_do_sangue=" + contaSaidas + " vigia_conferencias_do_sangue=" + contaConferencias
                + " vigia_sangue_confirmado=" + sangueConfirmado + " vigia_sangue_sem_desenho=" + sangueSemDesenho + " vigia_esquecidos=" + contaEsquecidos
                + " " + GoreDesenho.contagemDoModelo();
    }

    static String paraOAviso() {
        String atual = aviso;
        return atual.startsWith(CORTE + "|") ? paraOAviso(atual, GoreCorteVisivel.podeDesenhar()) : atual;
    }

    static String paraOAviso(String atual, boolean podeDesenhar) {
        return podeDesenhar || !atual.startsWith(CORTE + "|") ? atual : "";
    }

    static boolean disparado() {
        return !aviso.isEmpty();
    }

    public static void ossosComCorte(Object dono) {
        if (!(dono instanceof IsoZombie) || !aviso.isEmpty() || zombie.network.GameServer.server) {
            return;
        }
        Corte c = CORTADOS.get(dono);
        if (c == null) {
            Corte novo = new Corte();
            c = CORTADOS.putIfAbsent(dono, novo);
            if (c == null) {
                c = novo;
            }
        }
        c.ossos++;
    }

    public static void naTela(Object dono) {
        if (CORTADOS.isEmpty() || !aviso.isEmpty()) {
            return;
        }
        Corte c = CORTADOS.get(dono);
        if (c == null || !(dono instanceof IsoZombie z) || z.legsSprite == null || !z.legsSprite.hasActiveModel()) {
            return;
        }
        contaNaTela++;
        int o = c.ossos;
        if (o == c.ossosVistos) {
            return;
        }
        c.ossosVistos = o;
        if (quadroComCorte(zombie.iso.IsoCamera.frameState.frameCount, desenhosDeCortados) >= QUADROS_SEM_CORTE) {
            disparar(CORTE);
        }
    }

    static synchronized int quadroComCorte(int quadro, long desenhosAgora) {
        if (desenhosAgora != desenhosVistos) {
            desenhosVistos = desenhosAgora;
            quadroVisto = quadro;
            quadrosSemDesenho = 0;
            return 0;
        }
        if (quadro == quadroVisto) {
            return quadrosSemDesenho;
        }
        quadroVisto = quadro;
        return ++quadrosSemDesenho;
    }

    public static void desenhado(Object dono) {
        if (CORTADOS.isEmpty() || dono == null || !CORTADOS.containsKey(dono)) {
            return;
        }
        desenhosDeCortados++;
        contaDesenhos++;
    }

    public static void esquecer(Object dono) {
        if (dono != null && CORTADOS.remove(dono) != null) {
            contaEsquecidos++;
        }
    }

    static void tique() {
        if (CORTADOS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<Object, Corte>> i = CORTADOS.entrySet().iterator();
        while (i.hasNext()) {
            Corte c = i.next().getValue();
            int o = c.ossos;
            if (o == c.ossosNoTique) {
                i.remove();
                contaEsquecidos++;
            } else {
                c.ossosNoTique = o;
            }
        }
    }

    static void pintou() {
        if (!sangueConfirmado) {
            PINTADAS.get()[0]++;
        }
    }

    public static void sangueSaiu(Object chunk, int nivel, int minX, int minY, int maxX, int maxY) {
        if (sangueConfirmado || !aviso.isEmpty()) {
            return;
        }
        contaSaidas++;
        int[] pintadas = PINTADAS.get();
        if (pintadas[0] > 0) {
            pintadas[0] = 0;
            sangueConfirmado = true;
            return;
        }
        long agora = System.nanoTime();
        if (agora - proximaConferencia < 0L || !(chunk instanceof IsoChunk c) || !GoreChave.ligado() || !GoreCorChao.ligado()) {
            return;
        }
        proximaConferencia = agora + INTERVALO_DO_SANGUE_NS;
        int opcao = zombie.core.Core.getInstance().getOptionBloodDecals();
        if (opcao <= 0 || opcao > IsoChunk.renderByIndex.length || !zombie.debug.DebugOptions.instance.terrain.renderTiles.bloodDecals.getValue()) {
            return;
        }
        contaConferencias++;
        if (temManchaDoGore(c, nivel, minX, minY, maxX, maxY, IsoChunk.renderByIndex[opcao - 1])) {
            faltouSangue();
        }
    }

    static void faltouSangue() {
        sangueSemDesenho++;
        if (sangueSemDesenho >= CONFERENCIAS_SEM_SANGUE) {
            disparar(SANGUE);
        }
    }

    static boolean temManchaDoGore(IsoChunk c, int nivel, int minX, int minY, int maxX, int maxY, byte[] densidade) {
        int cx = c.wx * 8;
        int cy = c.wy * 8;
        for (int i = 0; i < c.floorBloodSplatsFade.size(); i++) {
            if (conta(c.floorBloodSplatsFade.get(i), cx, cy, nivel, minX, minY, maxX, maxY, densidade)) {
                return true;
            }
        }
        for (int i = 0; i < c.floorBloodSplats.size(); i++) {
            if (conta(c.floorBloodSplats.get(i), cx, cy, nivel, minX, minY, maxX, maxY, densidade)) {
                return true;
            }
        }
        return false;
    }

    static boolean conta(IsoFloorBloodSplat b, int cx, int cy, int nivel, int minX, int minY, int maxX, int maxY, byte[] densidade) {
        return b != null && conta(b.x, b.y, b.z, b.type, b.index, cx, cy, nivel, minX, minY, maxX, maxY, densidade, IsoFloorBloodSplat.FLOOR_BLOOD_TYPES.length);
    }

    static boolean conta(float x, float y, float z, int tipo, int indice, int cx, int cy, int nivel, int minX, int minY, int maxX, int maxY, byte[] densidade,
            int tipos) {
        if (indice >= 1 && indice <= densidade.length && densidade[indice - 1] == 0) {
            return false;
        }
        if (cx + x < minX || cx + x > maxX || cy + y < minY || cy + y > maxY || PZMath.fastfloor(z) != nivel || tipo < 0 || tipo >= tipos) {
            return false;
        }
        return GoreCorChao.marca(z) != GoreCorChao.MARCA_SEM && GoreCorChao.paleta(z) != GoreCorChao.MARCA_SEM;
    }

    static synchronized void disparar(String efeito) {
        if (!aviso.isEmpty()) {
            return;
        }
        boolean viewpoint = chamadorViewpoint();
        String origem = viewpoint && CORTE.equals(efeito) && GoreCamada3D.desligadaNaSessao() ? CAMADA
                : origem(efeito, chamadorPzopt(), viewpoint, GoreCamada3D.semCamada());
        aviso = efeito + "|" + origem;
        CORTADOS.clear();
        System.out.println("[SMB GORE] vigia: " + efeito + " do GORE nao esta passando pelo desenho do jogo; quem desenha no lugar: " + origem
                + " (" + contagem() + ")");
    }

    static String origem(String efeito, boolean pzopt, boolean viewpoint, boolean semCamada) {
        if (pzopt) {
            return PZOPT;
        }
        return CORTE.equals(efeito) && viewpoint && semCamada ? VIEWPOINT : OUTRO;
    }

    static boolean chamadorViewpoint() {
        try {
            return StackWalker.getInstance().walk(s -> s.anyMatch(f -> f.getClassName().startsWith(QUEM_DESENHA_NO_3D)));
        } catch (Throwable erro) {
            return false;
        }
    }

    static boolean chamadorPzopt() {
        try {
            return StackWalker.getInstance().walk(s -> s.anyMatch(f -> f.getClassName().startsWith(PZOPT + ".")
                    || f.getMethodName().startsWith(PZOPT)));
        } catch (Throwable erro) {
            return false;
        }
    }

    static void zerarParaProva() {
        CORTADOS.clear();
        aviso = "";
        sangueConfirmado = false;
        proximaConferencia = 0L;
        sangueSemDesenho = 0;
        contaNaTela = 0L;
        contaDesenhos = 0L;
        contaSaidas = 0L;
        contaConferencias = 0L;
        contaEsquecidos = 0L;
        desenhosDeCortados = 0L;
        desenhosVistos = 0L;
        quadroVisto = Integer.MIN_VALUE;
        quadrosSemDesenho = 0;
    }
}
