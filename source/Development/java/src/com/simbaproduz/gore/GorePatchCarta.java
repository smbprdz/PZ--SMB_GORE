package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$BodyTexture", methodName = "render", strictMatch = true)
public final class GorePatchCarta {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object carta, @Patch.Argument(0) float ox, @Patch.Argument(1) float oy, @Patch.Argument(2) float oz, @Patch.Argument(3) float x, @Patch.Argument(4) float y, @Patch.Argument(5) float r, @Patch.Argument(6) float g, @Patch.Argument(7) float b, @Patch.Argument(8) float a) {
        return GoreEncaixe.carta(carta, ox, oy, oz, x, y, r, g, b, a);
    }
}
