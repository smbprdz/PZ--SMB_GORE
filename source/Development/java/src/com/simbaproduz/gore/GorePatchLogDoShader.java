package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.opengl.ShaderProgram", methodName = "getLogInfo", strictMatch = true)
public final class GorePatchLogDoShader {
    @Patch.OnExit
    public static void sair(@Patch.Argument(0) int programa, @Patch.Return String log) {
        GoreEncaixe.logDoShader(log);
    }
}
