package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.opengl.ShaderProgram", methodName = "compile", strictMatch = true)
public final class GorePatchProgramaDoShader {
    @Patch.OnExit
    public static void sair(@Patch.This Object programa) {
        GoreEncaixe.programaDoShader(programa);
    }
}
