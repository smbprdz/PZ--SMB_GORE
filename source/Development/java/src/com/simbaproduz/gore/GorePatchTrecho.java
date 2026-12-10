package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationTrack", methodName = "getKeyframeSpan", strictMatch = true)
public final class GorePatchTrecho {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object faixa, @Patch.Argument(value = 0, readOnly = false) int osso, @Patch.Argument(1) float tempo, @Patch.Argument(2) Object trecho) {
        osso = GoreEncaixe.trecho(faixa, osso);
    }
}
