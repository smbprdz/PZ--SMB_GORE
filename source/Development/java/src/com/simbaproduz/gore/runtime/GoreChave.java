package com.simbaproduz.gore.runtime;

public final class GoreChave {
    private static volatile boolean ligado;

    private GoreChave() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    public static boolean ligado() {
        return ligado;
    }
}
