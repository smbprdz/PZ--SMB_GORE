package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderShadows", methodName = "addShadow", strictMatch = true)
public final class GorePatchSombra {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object sombras, @Patch.Argument(value = 0, readOnly = false) float x, @Patch.Argument(value = 1, readOnly = false) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object frente, @Patch.Argument(value = 4, readOnly = false) float w, @Patch.Argument(value = 5, readOnly = false) float fm, @Patch.Argument(value = 6, readOnly = false) float bm, @Patch.Argument(7) float r, @Patch.Argument(8) float g, @Patch.Argument(9) float b, @Patch.Argument(10) float a, @Patch.Argument(value = 11, readOnly = false) boolean semMinimo) {
        float[] s = GoreEncaixe.sombra();
        if (s != null) {
            x = x + s[0];
            y = y + s[1];
            w = s[2];
            fm = s[3];
            bm = s[4];
            semMinimo = true;
        }
    }
}
