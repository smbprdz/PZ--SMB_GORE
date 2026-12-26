package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "removeFromWorld", strictMatch = true)
public final class GorePatchForaDoMundo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo) {
        GoreEncaixe.foraDoMundoEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo) {
        GoreEncaixe.foraDoMundoSai(corpo);
    }
}
