package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.CorpseCount", methodName = "corpseRemoved", strictMatch = true)
public final class GorePatchCorpoTirado {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object quem, @Patch.Argument(0) int x, @Patch.Argument(1) int y, @Patch.Argument(2) int z) {
        return GoreEncaixe.cheiro(quem, x, y, z, false);
    }
}
