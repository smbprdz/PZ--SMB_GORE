package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.animation.Keyframe;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationTrack", methodName = "getDeferredMovementFrameAt", strictMatch = true)
public final class GorePatchRaiz {
    @Patch.OnExit
    public static void sair(@Patch.This Object faixa, @Patch.Argument(0) int osso, @Patch.Argument(1) float tempo, @Patch.Argument(2) Object resultado, @Patch.Return(readOnly = false) Keyframe chave) {
        chave = GoreEncaixe.raiz(faixa, chave, osso, tempo);
    }
}
