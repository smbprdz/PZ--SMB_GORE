package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.shader.Shader", methodName = "setMatrixBlood1", strictMatch = true)
public final class GorePatchTeto {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object efeito, @Patch.Argument(0) Object zonas, @Patch.Argument(1) Object extras) {
        return GoreEncaixe.teto(efeito, zonas, extras);
    }
}
