package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderShadows", methodName = "endRender", strictMatch = true)
public final class GorePatchSombrasDoMundo {
    @Patch.OnExit
    public static void sair(@Patch.This Object sombras) {
        GoreEncaixe.sombrasDoMundo();
    }
}
