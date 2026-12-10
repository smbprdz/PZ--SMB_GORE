package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import zombie.core.PerformanceSettings;
import zombie.core.math.PZMath;
import zombie.core.utils.BoundedQueue;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoChunkMap;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoWorld;
import zombie.characters.IsoPlayer;
import zombie.network.GameClient;

public final class GoreLimite {
    static final long A_CADA_MS = 100L;
    static final int SEGUNDOS_DE_DESBOTE = 5;
    private static long ultimoMs;
    private static volatile long varreduras;
    private static volatile long resgatadas;
    private static volatile long semTroca;
    private static volatile long falhas;

    private GoreLimite() {
    }

    static int resgatar(BoundedQueue<IsoFloorBloodSplat> lista, ArrayList<IsoFloorBloodSplat> desbotando, int quadrosDeDesbote) {
        int feitas = 0;
        for (int i = desbotando.size() - 1; i >= 0; i--) {
            IsoFloorBloodSplat s = desbotando.get(i);
            if (s == null || s.fade <= 0) {
                continue;
            }
            boolean poca = GoreCorChao.protegida(s);
            if (!poca && !GoreCorChao.trocaPorGota(s)) {
                continue;
            }
            IsoFloorBloodSplat sai = GoreCorChao.gotaQueSai(lista, !poca);
            if (sai == null) {
                if (poca) {
                    semTroca++;
                }
                continue;
            }
            desbotando.remove(i);
            s.fade = 0;
            lista.add(s);
            sai.fade = quadrosDeDesbote;
            desbotando.add(sai);
            feitas++;
        }
        return feitas;
    }

    static void quadro() {
        if (!GameClient.client || !GoreChave.ligado() || !GoreSangueArte.chaoDoJogo()) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (agora - ultimoMs < A_CADA_MS && agora >= ultimoMs) {
            return;
        }
        ultimoMs = agora;
        try {
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
            if (celula == null) {
                return;
            }
            varreduras++;
            for (int j = 0; j < IsoPlayer.numPlayers && j < celula.chunkMap.length; j++) {
                IsoChunkMap mapa = celula.getChunkMap(j);
                if (mapa == null || mapa.ignore || IsoPlayer.players[j] == null) {
                    continue;
                }
                for (int x = 0; x < IsoChunkMap.chunkGridWidth; x++) {
                    for (int y = 0; y < IsoChunkMap.chunkGridWidth; y++) {
                        IsoChunk chunk = mapa.getChunk(x, y);
                        if (chunk == null || chunk.floorBloodSplatsFade.isEmpty()) {
                            continue;
                        }
                        int antes = chunk.floorBloodSplatsFade.size();
                        int feitas = resgatar(chunk.floorBloodSplats, chunk.floorBloodSplatsFade, PerformanceSettings.getLockFPS() * SEGUNDOS_DE_DESBOTE);
                        if (feitas > 0) {
                            resgatadas += feitas;
                            for (int i = Math.max(0, antes - feitas); i < chunk.floorBloodSplatsFade.size(); i++) {
                                chunk.invalidateRenderChunkLevel(PZMath.fastfloor(chunk.floorBloodSplatsFade.get(i).z), 1L);
                            }
                        }
                    }
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String contagem() {
        return "limite_varreduras=" + varreduras + " limite_resgatadas=" + resgatadas + " limite_sem_troca=" + semTroca + " limite_falhas=" + falhas;
    }
}
