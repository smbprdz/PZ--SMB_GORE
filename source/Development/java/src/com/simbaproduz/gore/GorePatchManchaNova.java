package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoChunk", methodName = "addBloodSplat", strictMatch = true)
public final class GorePatchManchaNova {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object pedaco, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) int tipo) {
        return GoreEncaixe.manchaNova(pedaco, x, y, z, tipo);
    }
}
