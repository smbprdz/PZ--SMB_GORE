package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "reanimateZombieForGrapple", strictMatch = true)
public final class GorePatchColo {
    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Return Object zumbi) {
        GoreEncaixe.colo(corpo, zumbi);
    }
}
