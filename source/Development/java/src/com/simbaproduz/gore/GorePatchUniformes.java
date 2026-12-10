package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.shader.Shader", methodName = "startCharacter", strictMatch = true)
public final class GorePatchUniformes {
    @Patch.OnExit
    public static void sair(@Patch.This Object efeito, @Patch.Argument(0) Object fatia, @Patch.Argument(1) Object dados) {
        GoreEncaixe.uniformes(efeito, fatia, dados);
    }
}
