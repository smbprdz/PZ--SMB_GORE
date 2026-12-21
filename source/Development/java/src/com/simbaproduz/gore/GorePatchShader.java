package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.opengl.ShaderUnit", methodName = "loadShaderFile", strictMatch = true)
public final class GorePatchShader {
    @Patch.OnExit
    public static void sair(@Patch.This Object unidade, @Patch.Argument(0) String arquivo, @Patch.Argument(1) Object lista, @Patch.Return(readOnly = false) String codigo) {
        codigo = GoreEncaixe.shader(codigo, arquivo, unidade);
    }
}
