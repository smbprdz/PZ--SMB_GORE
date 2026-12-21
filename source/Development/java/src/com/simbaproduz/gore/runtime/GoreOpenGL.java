package com.simbaproduz.gore.runtime;

import org.lwjglx.opengl.Display;
import zombie.core.Core;
import zombie.network.GameServer;

public final class GoreOpenGL {
    static final String JANELA = "UI_SMB_GORE_OpenGL";
    static final String AVISO = "opengl";
    private static volatile Boolean abaixoDa33;

    private GoreOpenGL() {
    }

    static String contagem() {
        Boolean lido = abaixoDa33;
        return "opengl_abaixo_da_33=" + (lido == null ? "-" : lido);
    }

    static boolean abaixoDa33() {
        Boolean lido = abaixoDa33;
        if (lido != null) {
            return lido;
        }
        if (GameServer.server || Display.capabilities == null) {
            return false;
        }
        boolean valor = regraDoJogo();
        abaixoDa33 = valor;
        if (valor) {
            GoreRegistro.janela(JANELA);
            GoreRegistro.avisarUmaVez(AVISO, "OpenGL abaixo de 3.3 neste computador (Core.getUseOpenGL21=true, como em todo Mac): o GORE nao mexe no "
                    + "shader dos personagens e nao pinta as feridas; os cortes e as feridas do GORE nao aparecem, o resto do GORE continua");
        }
        return valor;
    }

    static boolean regraDoJogo() {
        return Core.getInstance().getUseOpenGL21();
    }
}
