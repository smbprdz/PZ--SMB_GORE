package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "renderShadow", strictMatch = true)
public final class GorePatchSombraDoCadaver {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo) {
        GoreEncaixe.sombraEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo) {
        GoreEncaixe.sombraSai();
    }
}
