package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoGridSquare", methodName = "removeBlood", strictMatch = true)
public final class GorePatchLimpeza {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object quadrado, @Patch.Argument(0) boolean tudo, @Patch.Argument(1) boolean soParede) {
        GoreEncaixe.limpeza(quadrado, soParede);
    }
}
