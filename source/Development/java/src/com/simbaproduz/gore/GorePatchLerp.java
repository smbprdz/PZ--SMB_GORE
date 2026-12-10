package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationTrack$KeyframeSpan", methodName = "lerp", strictMatch = true)
public final class GorePatchLerp {
    @Patch.OnExit
    public static void sair(@Patch.This Object trecho, @Patch.Argument(0) float tempo, @Patch.Argument(1) Object p, @Patch.Argument(2) Object q, @Patch.Argument(3) Object s) {
        GoreEncaixe.lerp(p, q, s);
    }
}
