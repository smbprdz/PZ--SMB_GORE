package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.popman.NetworkZombiePacker", methodName = "send", strictMatch = true)
public final class GorePatchPacote {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object empacotador, @Patch.Argument(0) Object conexao) {
        GoreEncaixe.pacoteEntra(conexao);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object empacotador, @Patch.Argument(0) Object conexao) {
        GoreEncaixe.pacoteSai();
    }
}
