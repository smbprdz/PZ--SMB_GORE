package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoFallingClothing", methodName = "update", strictMatch = true)
public final class GorePatchChapeu {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object chapeu) {
        return GoreEncaixe.chapeu(chapeu);
    }
}
