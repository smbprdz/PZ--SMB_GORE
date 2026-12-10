package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoZombieGiblets", methodName = "update", strictMatch = true)
public final class GorePatchPedacinhos {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object pedacinhos) {
        GoreEncaixe.sangueEntra(GoreEncaixe.SANGUE_SEM_DONO, null, 27);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object pedacinhos) {
        GoreEncaixe.sangueSai();
    }
}
