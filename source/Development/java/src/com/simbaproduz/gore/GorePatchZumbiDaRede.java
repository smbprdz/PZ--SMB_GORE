package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.popman.NetworkZombieSimulator", methodName = "parseZombie", strictMatch = true)
public final class GorePatchZumbiDaRede {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object simulador, @Patch.Argument(0) Object leitor, @Patch.Argument(1) Object conexao) {
        GoreEncaixe.parseEntra();
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object simulador, @Patch.Argument(0) Object leitor, @Patch.Argument(1) Object conexao) {
        GoreEncaixe.parseSai();
    }
}
