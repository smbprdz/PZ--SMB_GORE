package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoWallBloodSplat", methodName = "save", strictMatch = true)
public final class GorePatchDecalqueSalvo {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object decalque, @Patch.Argument(0) Object saida) {
        return GoreEncaixe.decalqueSalvo(decalque, saida);
    }
}
