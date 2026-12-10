package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "updateModelTransformsInternal", strictMatch = true)
public final class GorePatchEsqueleto {
    @Patch.OnExit
    public static void sair(@Patch.This Object jogador) {
        GoreEncaixe.esqueleto(jogador);
    }
}
