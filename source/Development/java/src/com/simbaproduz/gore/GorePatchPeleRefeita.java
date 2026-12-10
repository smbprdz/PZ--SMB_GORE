package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "UpdateSkinTransforms", strictMatch = true)
public final class GorePatchPeleRefeita {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador) {
        GoreEncaixe.peleRefeita(jogador);
    }
}
