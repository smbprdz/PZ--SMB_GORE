package com.simbaproduz.gore.runtime;

import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.core.textures.ColorInfo;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;

public final class GoreCorChao {
    static final float CELULAS_POR_ANDAR = 255.0f / 8.0f;
    static final float FOLGA_DA_CELULA = 1.0e-3f;
    static final float[] HORAS = {0.0f, 0.25f, 2.0f, 24.0f, 96.0f};
    static final float[] VERMELHO = {0.45f, 0.36f, 0.28f, 0.21f, 0.18f};
    static final float[] OPACIDADE = {0.72f, 0.7f, 0.66f, 0.55f, 0.3f};
    static final float[] HORAS_NO_JOGO = {0.0f, 0.25f, 2.0f, 24.0f, 72.0f, 168.0f, 360.0f, 720.0f};
    static final float[] VERMELHO_NO_JOGO = {0.45f, 0.36f, 0.28f, 0.23f, 0.20f, 0.17f, 0.14f, 0.12f};
    static final float[] OPACIDADE_NO_JOGO = {0.72f, 0.70f, 0.66f, 0.64f, 0.60f, 0.52f, 0.42f, 0.32f};
    static final float VARIACAO = 0.1f;
    static final float[] MOLHADO = {1.0f, 0.8f, 0.35f, 0.0f, 0.0f};
    static final float AZUL_DO_MOLHADO = 0.04f;
    static final float RUGOSO_MOLHADO = 0.42f;
    static final int MARCA_SEM = 0;
    static final int MARCA_ANTIGA = 1;
    static final int MARCA_NOVA = 2;
    static final int MARCA_COMPOSTA = 3;
    static final float FOLGA_DA_MARCA_NOVA = 0.02f;
    static final float[] ALFA_DA_ESPESSURA = {0.42f, 0.62f, 0.82f, 1.0f};
    static final float[] VERMELHO_DA_ESPESSURA = {1.2f, 1.07f, 0.95f, 0.85f};
    private static volatile boolean ligado = true;
    private static volatile long marcadas;
    private static volatile long deZumbi;
    private static volatile long pintadasNoJogo;
    private static volatile long pintadasNoViewpoint;
    private static volatile long barradasNoCliente;
    private static volatile long pintadasNovas;
    private static volatile float idadeDeTeste;
    private static volatile long limiteGotas;
    private static volatile long limiteVelhas;
    private static volatile long limiteTrechos;
    private static volatile long limiteFalhas;

    private GoreCorChao() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static boolean ligado() {
        return ligado;
    }

    static String contagem() {
        return "chao_marcadas=" + marcadas + " chao_de_zumbi_do_jogo=" + deZumbi + " chao_cor_no_jogo=" + pintadasNoJogo
                + " chao_cor_no_viewpoint=" + pintadasNoViewpoint + " cli_chao_de_zumbi_so_no_servidor=" + barradasNoCliente
                + " chao_cor_nova=" + pintadasNovas + " chao_limite_gotas=" + limiteGotas + " chao_limite_velhas=" + limiteVelhas + " chao_limite_trechos=" + limiteTrechos
                + " chao_limite_falhas=" + limiteFalhas;
    }

    static int celulaDaMarca(int andar) {
        return (int) Math.ceil(andar * CELULAS_POR_ANDAR) + 1;
    }

    static float zDaMarca(float z) {
        int andar = PZMath.fastfloor(z);
        if (andar < 0) {
            return z;
        }
        return (celulaDaMarca(andar) + 0.5f) / CELULAS_POR_ANDAR;
    }

    static float zDaMarcaNova(float z) {
        int andar = PZMath.fastfloor(z);
        if (andar < 0) {
            return z;
        }
        return (celulaDaMarca(andar) + 1 + FOLGA_DA_MARCA_NOVA) / CELULAS_POR_ANDAR;
    }

    static float zDaMarcaComposta(float z) {
        int andar = PZMath.fastfloor(z);
        if (andar < 0) {
            return z;
        }
        return (celulaDaMarca(andar) + 2 + FOLGA_DA_MARCA_NOVA) / CELULAS_POR_ANDAR;
    }

    static float marcarComposta(float z) {
        if (!ligado || !GoreChave.ligado()) {
            return z;
        }
        marcadas++;
        return zDaMarcaComposta(z);
    }

    static int marca(float z) {
        int andar = PZMath.fastfloor(z);
        if (andar < 0) {
            return MARCA_SEM;
        }
        int c = PZMath.fastfloor(z * CELULAS_POR_ANDAR + FOLGA_DA_CELULA);
        int m = celulaDaMarca(andar);
        return c == m ? MARCA_ANTIGA : c == m + 1 ? MARCA_NOVA : c == m + 2 ? MARCA_COMPOSTA : MARCA_SEM;
    }

    static boolean doGore(float z) {
        return marca(z) != MARCA_SEM;
    }

    static boolean marcada(float z) {
        int andar = PZMath.fastfloor(z);
        if (andar < 0) {
            return false;
        }
        return PZMath.fastfloor(z * CELULAS_POR_ANDAR + FOLGA_DA_CELULA) == celulaDaMarca(andar);
    }

    static float zDaMarcaNovaSeLigada(float z) {
        return ligado && GoreChave.ligado() ? zDaMarcaNova(z) : z;
    }

    static float marcarNova(float z) {
        if (!ligado || !GoreChave.ligado()) {
            return z;
        }
        marcadas++;
        return zDaMarcaNova(z);
    }

    static IsoFloorBloodSplat gotaQueSai(zombie.core.utils.BoundedQueue<IsoFloorBloodSplat> fila) {
        return gotaQueSai(fila, false);
    }

    static boolean trocaPorGota(IsoFloorBloodSplat s) {
        if (s == null) {
            return false;
        }
        int m = marca(s.z);
        return m == MARCA_COMPOSTA && s.type >= GoreSangueArte.RESPINGO && s.type < GoreSangueArte.MIOLO || m == MARCA_NOVA;
    }

    static IsoFloorBloodSplat gotaQueSai(zombie.core.utils.BoundedQueue<IsoFloorBloodSplat> fila, boolean soGota) {
        if (!(ligado && GoreChave.ligado() && GoreSangueArte.chaoDoJogo())) {
            return null;
        }
        int n = fila.size();
        for (int i = 0; i < n; i++) {
            IsoFloorBloodSplat s = fila.get(i);
            if (s != null && s.type >= 0 && s.type < GoreManchas.PEQUENAS && marca(s.z) == MARCA_ANTIGA) {
                limiteGotas++;
                return fila.remove(i);
            }
        }
        if (soGota) {
            return null;
        }
        for (int i = 0; i < n; i++) {
            IsoFloorBloodSplat s = fila.get(i);
            if (s != null && s.type >= GoreSangueArte.RESPINGO && s.type < GoreSangueArte.MIOLO && marca(s.z) == MARCA_COMPOSTA) {
                limiteTrechos++;
                return fila.remove(i);
            }
        }
        limiteVelhas++;
        return null;
    }

    static boolean limiteAtivo(boolean servidor, boolean cliente) {
        return true;
    }

    static boolean protegida(IsoFloorBloodSplat s) {
        if (s == null) {
            return false;
        }
        int m = marca(s.z);
        return m == MARCA_COMPOSTA && s.type >= GoreSangueArte.MIOLO && s.type <= GoreSangueArte.FRANJA
                || m == MARCA_ANTIGA && s.type >= GoreManchas.PEQUENAS;
    }

    static void abrirVaga(IsoChunk chunk, float x, float y, float z) {
        try {
            if (chunk == null || !limiteAtivo(zombie.network.GameServer.server, zombie.network.GameClient.client) || !chunk.floorBloodSplats.isFull()) {
                return;
            }
            float lx = x - chunk.wx * 8;
            float ly = y - chunk.wy * 8;
            if (lx < 0.0f || lx >= 8.0f || ly < 0.0f || ly >= 8.0f) {
                return;
            }
            zombie.iso.IsoGridSquare chao = chunk.getGridSquare(PZMath.fastfloor(lx), PZMath.fastfloor(ly), PZMath.fastfloor(z));
            if (chao == null || !chao.isSolidFloor()) {
                return;
            }
            IsoFloorBloodSplat sai = gotaQueSai(chunk.floorBloodSplats);
            if (sai != null) {
                sai.fade = zombie.core.PerformanceSettings.getLockFPS() * 5;
                chunk.floorBloodSplatsFade.add(sai);
            }
        } catch (Throwable erro) {
            limiteFalhas++;
        }
    }

    static void idadeDeTeste(float horas) {
        idadeDeTeste = Math.max(0.0f, horas);
    }

    static float idadeDeTeste() {
        return idadeDeTeste;
    }

    static float marcar(float z) {
        if (!ligado || !GoreChave.ligado()) {
            return z;
        }
        marcadas++;
        return GoreSangueArte.novo() ? zDaMarcaNova(z) : zDaMarca(z);
    }

    static boolean soNoServidor(boolean cliente, boolean goreLigado) {
        return cliente && goreLigado;
    }

    public static void sangueDeZumbi(IsoChunk chunk, float x, float y, float z, int tipo) {
        if (soNoServidor(zombie.network.GameClient.client, GoreChave.ligado())) {
            barradasNoCliente++;
            return;
        }
        abrirVaga(chunk, x, y, z);
        if (ligado && GoreChave.ligado() && GoreSangueArte.novo()) {
            chunk.addBloodSplat(x, y, zDaMarcaNova(z), tipo >= GoreSangueArte.GOLPE && tipo < GoreSangueArte.DO_JOGO ? tipo - 8 : tipo);
        } else {
            chunk.addBloodSplat(x, y, ligado && GoreChave.ligado() ? zDaMarca(z) : z, tipo);
        }
        deZumbi++;
    }

    public static void sangueDoPersonagem(IsoChunk chunk, float x, float y, float z, int tipo, Object quem) {
        if (quem instanceof IsoZombie) {
            sangueDeZumbi(chunk, x, y, z, tipo);
        } else {
            abrirVaga(chunk, x, y, z);
            chunk.addBloodSplat(x, y, z, tipo);
        }
    }

    static float curva(float[] valores, float horas) {
        if (horas <= HORAS[0]) {
            return valores[0];
        }
        for (int i = 1; i < HORAS.length; i++) {
            if (horas <= HORAS[i]) {
                float f = (horas - HORAS[i - 1]) / (HORAS[i] - HORAS[i - 1]);
                return valores[i - 1] + (valores[i] - valores[i - 1]) * f;
            }
        }
        return valores[valores.length - 1];
    }

    static float variacao(float x, float y) {
        int h = Float.floatToIntBits(x) * 73856093 ^ Float.floatToIntBits(y) * 19349663;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return ((h & 0xFFFF) / 65535.0f * 2.0f - 1.0f) * VARIACAO;
    }

    static int espessura(float x, float y) {
        int cx = PZMath.fastfloor(x * CELULAS_POR_ANDAR + FOLGA_DA_CELULA);
        int cy = PZMath.fastfloor(y * CELULAS_POR_ANDAR + FOLGA_DA_CELULA);
        return (cx & 1) | ((cy & 1) << 1);
    }

    static float curvaEm(float[] horasDaCurva, float[] valores, float horas) {
        if (horas <= horasDaCurva[0]) {
            return valores[0];
        }
        for (int i = 1; i < horasDaCurva.length; i++) {
            if (horas <= horasDaCurva[i]) {
                float f = (horas - horasDaCurva[i - 1]) / (horasDaCurva[i] - horasDaCurva[i - 1]);
                return valores[i - 1] + (valores[i] - valores[i - 1]) * f;
            }
        }
        return valores[valores.length - 1];
    }

    static void cor(float horas, float x, float y, float[] saida) {
        int e = espessura(x, y);
        float h = Math.max(0.0f, horas);
        boolean etapas = GoreSangueArte.chaoDoJogo();
        float vermelho = etapas ? curvaEm(HORAS_NO_JOGO, VERMELHO_NO_JOGO, h) : curva(VERMELHO, h);
        float opacidade = etapas ? curvaEm(HORAS_NO_JOGO, OPACIDADE_NO_JOGO, h) : curva(OPACIDADE, h);
        float r = vermelho * VERMELHO_DA_ESPESSURA[e] * (1.0f + variacao(x, y));
        saida[0] = Math.max(0.0f, Math.min(1.0f, r));
        saida[1] = 0.0f;
        saida[2] = 0.0f;
        saida[3] = Math.min(1.0f, opacidade * ALFA_DA_ESPESSURA[e]);
    }

    private static final ThreadLocal<float[]> CONTA = ThreadLocal.withInitial(() -> new float[4]);

    static int paleta(float z) {
        int m = marca(z);
        if (m == MARCA_COMPOSTA) {
            return GoreSangueArte.ativa() ? MARCA_COMPOSTA : MARCA_ANTIGA;
        }
        if (m == MARCA_ANTIGA || m == MARCA_NOVA && !GoreSangueArte.ativa()) {
            return MARCA_ANTIGA;
        }
        return m == MARCA_NOVA || GoreSangueArte.ativa() && !GoreSangueArte.chaoDoJogo() ? MARCA_NOVA : MARCA_SEM;
    }

    public static void noJogo(Object mancha, Object tinta) {
        if (!ligado || !(mancha instanceof IsoFloorBloodSplat b) || !(tinta instanceof ColorInfo c)) {
            return;
        }
        int p = paleta(b.z);
        if (p == MARCA_SEM) {
            return;
        }
        GoreVigia.pintou();
        float[] rgba = CONTA.get();
        float idade = (float) zombie.GameTime.getInstance().getWorldAgeHours() - b.worldAge + idadeDeTeste;
        if (p == MARCA_NOVA) {
            GoreSangueArte.tinta(idade, rgba);
            pintadasNovas++;
        } else {
            tintaDoJogo(b, p, idade, rgba);
            pintadasNoJogo++;
        }
        c.r = rgba[0];
        c.g = rgba[1];
        c.b = rgba[2];
        c.a = rgba[3];
    }

    static boolean tintaDoJogo(IsoFloorBloodSplat b, int paleta, float idade, float[] rgba) {
        if (paleta == MARCA_COMPOSTA) {
            int etapa = GoreSangueArte.etapaDaPeca(b, idade);
            if (etapa > GoreSangueArte.VIVA) {
                GoreSangueArte.tintaDaCrosta(idade, rgba);
                return true;
            }
            if (etapa == GoreSangueArte.VIVA) {
                GoreSangueArte.tintaViva(idade, b.x, b.y, rgba);
                return false;
            }
        } else if (GoreSangueArte.etapaDaCrosta(b, idade) > GoreSangueArte.VIVA) {
            GoreSangueArte.tintaDaCrostaAntiga(idade, b.x, b.y, rgba);
            return true;
        }
        cor(idade, b.x, b.y, rgba);
        return false;
    }

    static float molhado(float horas) {
        return curva(MOLHADO, Math.max(0.0f, horas));
    }

    static void paraViewpoint(float horas, float x, float y, float[] valores) {
        float[] rgba = CONTA.get();
        cor(horas, x, y, rgba);
        valores[10] = rgba[0];
        valores[11] = rgba[1];
        valores[12] = AZUL_DO_MOLHADO * molhado(horas);
        valores[13] = rgba[3];
    }

    static void paraViewpointTinta(float horas, float x, float y, float[] rgba) {
        cor(horas, x, y, rgba);
        rgba[2] = AZUL_DO_MOLHADO * molhado(horas);
    }

    public static void noViewpointTinta(Object mancha, float agora, float[] rgba) {
        agora += idadeDeTeste;
        if (!ligado || !(mancha instanceof IsoFloorBloodSplat b) || rgba == null || rgba.length < 4) {
            return;
        }
        int p = paleta(b.z);
        if (p == MARCA_SEM) {
            return;
        }
        if (p == MARCA_NOVA) {
            GoreSangueArte.tinta(agora - b.worldAge, rgba);
            pintadasNovas++;
            return;
        }
        if (!tintaDoJogo(b, p, agora - b.worldAge, rgba)) {
            rgba[2] = AZUL_DO_MOLHADO * molhado(agora - b.worldAge);
        }
        pintadasNoViewpoint++;
    }

    public static void noViewpoint(Object mancha, float agora, float[] valores) {
        agora += idadeDeTeste;
        if (!ligado || !(mancha instanceof IsoFloorBloodSplat b) || valores == null || valores.length < 14) {
            return;
        }
        int p = paleta(b.z);
        if (p == MARCA_SEM) {
            return;
        }
        if (p == MARCA_NOVA) {
            float[] rgba = CONTA.get();
            GoreSangueArte.tinta(agora - b.worldAge, rgba);
            valores[10] = rgba[0];
            valores[11] = rgba[1];
            valores[12] = rgba[2];
            valores[13] = rgba[3];
            pintadasNovas++;
            return;
        }
        float[] rgba = CONTA.get();
        boolean crosta = tintaDoJogo(b, p, agora - b.worldAge, rgba);
        valores[10] = rgba[0];
        valores[11] = rgba[1];
        valores[12] = crosta ? rgba[2] : AZUL_DO_MOLHADO * molhado(agora - b.worldAge);
        valores[13] = rgba[3];
        pintadasNoViewpoint++;
    }
}
