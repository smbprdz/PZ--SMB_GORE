package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.opengl.ShaderUnit", methodName = "compile", strictMatch = true)
public final class GorePatchUnidadeDoShader {
    @Patch.OnExit
    public static void sair(@Patch.This Object unidade) {
        GoreEncaixe.unidadeDoShader(unidade);
    }
}
