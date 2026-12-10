package com.simbaproduz.gore.runtime;

import zombie.GameTime;
import zombie.core.math.PZMath;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;

public final class GoreGuarda {
    static final int INDICES_DO_JOGO = 10;
    static final int PEQUENAS_DO_JOGO = 8;
    private static volatile long guardadas;
    private static volatile long locais;
    private static volatile long recusadas;
    private static volatile long falhas;

    private GoreGuarda() {
    }

    static boolean dentro(int wx, int wy, float x, float y) {
        return !(x < wx * 8) && !(x >= (wx + 1) * 8) && !(y < wy * 8) && !(y >= (wy + 1) * 8);
    }

    static int indice(int tipo, int naLista) {
        return tipo >= 0 && tipo < PEQUENAS_DO_JOGO ? Math.floorMod(naLista, INDICES_DO_JOGO) + 1 : 0;
    }

    static void marcarIndice(IsoChunk chunk, int tipo, int indice) {
        int n = chunk.floorBloodSplats.size();
        if (indice > 0 && n > 0) {
            IsoFloorBloodSplat ultima = chunk.floorBloodSplats.get(n - 1);
            if (ultima != null && ultima.type == tipo) {
                ultima.index = indice;
            }
        }
    }

    static boolean guardar(IsoChunk chunk, float x, float y, float z, int tipo) {
        return guardar(chunk, x, y, z, tipo, 0);
    }

    static boolean guardar(IsoChunk chunk, float x, float y, float z, int tipo, int indice) {
        try {
            if (chunk == null || !dentro(chunk.wx, chunk.wy, x, y)) {
                recusadas++;
                return false;
            }
            IsoGridSquare chao = chunk.getGridSquare(PZMath.fastfloor(x - chunk.wx * 8), PZMath.fastfloor(y - chunk.wy * 8), PZMath.fastfloor(z));
            if (chao == null || !chao.isSolidFloor()) {
                recusadas++;
                return false;
            }
            IsoFloorBloodSplat m = new IsoFloorBloodSplat(x - chunk.wx * 8, y - chunk.wy * 8, z, tipo, (float) GameTime.getInstance().getWorldAgeHours());
            m.index = indice > 0 ? indice : indice(tipo, chunk.floorBloodSplats.size());
            GoreCorChao.abrirVaga(chunk, x, y, z);
            if (chunk.floorBloodSplats.isFull()) {
                chunk.floorBloodSplats.removeFirst();
            }
            chunk.floorBloodSplats.add(m);
            guardadas++;
            return true;
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    static boolean plantar(IsoChunk chunk, float x, float y, float z, int tipo, int indice) {
        if (zombie.network.GameServer.server) {
            return guardar(chunk, x, y, z, tipo, indice);
        }
        boolean feito = plantar(chunk, x, y, z, tipo);
        if (feito) {
            marcarIndice(chunk, tipo, indice);
        }
        return feito;
    }

    static boolean plantar(IsoChunk chunk, float x, float y, float z, int tipo) {
        if (zombie.network.GameServer.server) {
            return guardar(chunk, x, y, z, tipo);
        }
        try {
            if (chunk == null || !dentro(chunk.wx, chunk.wy, x, y)) {
                recusadas++;
                return false;
            }
            IsoGridSquare chao = chunk.getGridSquare(PZMath.fastfloor(x - chunk.wx * 8), PZMath.fastfloor(y - chunk.wy * 8), PZMath.fastfloor(z));
            if (chao == null || !chao.isSolidFloor()) {
                recusadas++;
                return false;
            }
            GoreCorChao.abrirVaga(chunk, x, y, z);
            chunk.addBloodSplat(x, y, z, tipo);
            locais++;
            return true;
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    static String contagem() {
        return "guarda_sem_pacote=" + guardadas + " guarda_na_tela=" + locais + " guarda_recusadas=" + recusadas + " guarda_falhas=" + falhas;
    }
}
