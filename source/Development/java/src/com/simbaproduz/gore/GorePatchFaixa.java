package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationTrack", methodName = "startClip", strictMatch = true)
public final class GorePatchFaixa {
    @Patch.OnExit
    public static void sair(@Patch.This Object faixa, @Patch.Argument(0) Object clipe, @Patch.Argument(1) boolean laco, @Patch.Argument(2) float tempo) {
        GoreEncaixe.faixa(faixa);
    }
}
