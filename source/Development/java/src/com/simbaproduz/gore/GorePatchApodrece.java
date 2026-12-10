package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "updateRotting", strictMatch = true)
public final class GorePatchApodrece {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo, @Patch.Argument(0) float agora, @Patch.Argument(1) float passo) {
        GoreEncaixe.apodreceEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) float agora, @Patch.Argument(1) float passo) {
        GoreEncaixe.apodreceSai();
    }
}
