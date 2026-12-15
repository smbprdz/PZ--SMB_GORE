package com.simbaproduz.gore;

import com.simbaproduz.gore.hospedar.Hospedar;
import zombie.network.GameServer;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (!GameServer.server) {
            Hospedar.candidatar();
        }
        GoreEntrada.iniciar();
    }
}
