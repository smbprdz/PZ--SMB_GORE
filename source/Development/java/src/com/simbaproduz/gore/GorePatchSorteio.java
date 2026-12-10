package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimNode", methodName = "getRandomAnim", strictMatch = true)
public final class GorePatchSorteio {
    @Patch.OnExit
    public static void sair(@Patch.This Object no, @Patch.Return(readOnly = false) String clipe) {
        clipe = GoreEncaixe.sorteio(no, clipe);
    }
}
