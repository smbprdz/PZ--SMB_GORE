package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "renderShadow", strictMatch = true)
public final class GorePatchSombraDoCadaver {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object corpo) {
        return GoreEncaixe.sombraEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo) {
        GoreEncaixe.sombraSai();
    }
}
