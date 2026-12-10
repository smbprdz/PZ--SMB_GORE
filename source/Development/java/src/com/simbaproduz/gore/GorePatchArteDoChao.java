package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.sprite.IsoSprite", methodName = "renderBloodSplat", strictMatch = true)
public final class GorePatchArteDoChao {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object sprite, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object tinta) {
        return GoreEncaixe.arteDoChao(sprite, x, y, z, tinta);
    }
}
