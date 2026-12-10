package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationTrack", methodName = "get", strictMatch = true)
public final class GorePatchPoseDaFaixa {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object faixa, @Patch.Argument(0) int osso, @Patch.Argument(1) Object p, @Patch.Argument(2) Object q, @Patch.Argument(3) Object s) {
        GoreEncaixe.poseEntra(faixa, osso);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object faixa, @Patch.Argument(0) int osso, @Patch.Argument(1) Object p, @Patch.Argument(2) Object q, @Patch.Argument(3) Object s) {
        GoreEncaixe.poseSai(faixa);
    }
}
