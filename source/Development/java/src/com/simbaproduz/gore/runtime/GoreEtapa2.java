package com.simbaproduz.gore.runtime;

public final class GoreEtapa2 {
    private static volatile long chaves;

    private GoreEtapa2() {
    }

    static String chave(Object modo) {
        if (!(modo instanceof String k)) {
            return null;
        }
        String r = GoreSangueArte.chaveDeTeste(k);
        if (r == null) {
            r = GoreObjetos.chaveDeTeste(k);
        }
        if (r == null) {
            r = GorePegada.chaveDeTeste(k);
        }
        if (r == null) {
            r = GorePneu.chaveDeTeste(k);
        }
        if (r != null) {
            chaves++;
        }
        return r;
    }

    static void quadro() {
        GoreLimite.quadro();
        GorePneu.quadro();
    }

    static void quadroServidor() {
        GorePneu.quadroServidor();
    }

    static String contagem() {
        return "etapa2_chaves=" + chaves;
    }
}
