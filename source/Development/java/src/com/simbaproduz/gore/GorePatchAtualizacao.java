package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.characters.IsoZombie;

@Patch(className = "zombie.characters.IsoZombie", methodName = "updateInternal", strictMatch = true)
public final class GorePatchAtualizacao {
    @Patch.OnEnter
    public static void entrar(@Patch.This IsoZombie zumbi) {
        GoreEncaixe.atualizacaoEntra(zumbi, zumbi.lastRemoteUpdate);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This IsoZombie zumbi) {
        GoreEncaixe.atualizacaoSai();
    }
}
