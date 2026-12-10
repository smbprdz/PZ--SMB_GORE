package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoObject;

@Patch(className = "zombie.iso.sprite.IsoSprite", methodName = "render", strictMatch = true)
public final class GorePatchSprite {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object sprite, @Patch.Argument(0) IsoObject objeto, @Patch.Argument(1) float x, @Patch.Argument(2) float y, @Patch.Argument(3) float z, @Patch.Argument(4) Object direcao, @Patch.Argument(value = 5, readOnly = false) float ox, @Patch.Argument(value = 6, readOnly = false) float oy, @Patch.Argument(7) Object tinta, @Patch.Argument(8) boolean barra, @Patch.Argument(9) Object modificador) {
        if (GoreEncaixe.sprite()) {
            ox = GoreEncaixe.spriteX(tinta, ox);
            oy = GoreEncaixe.spriteY(oy);
        }
    }
}
