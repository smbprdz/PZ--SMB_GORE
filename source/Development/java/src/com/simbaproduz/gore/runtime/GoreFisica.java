package com.simbaproduz.gore.runtime;

import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreFisica {
    private GoreFisica() {
    }

    public static boolean desligaAFisicaDoJogo() {
        return GoreChave.ligado() && !GameClient.client && !GameServer.server;
    }
}
