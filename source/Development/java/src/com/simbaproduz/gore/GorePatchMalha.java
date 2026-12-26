package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelMesh", methodName = "Draw", strictMatch = true)
public final class GorePatchMalha {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object malha, @Patch.Argument(0) Object shader) {
        GoreEncaixe.malha(malha, shader);
    }
}
