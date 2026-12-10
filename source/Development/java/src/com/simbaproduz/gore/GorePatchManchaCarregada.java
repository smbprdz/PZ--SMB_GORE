package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoFloorBloodSplat;

@Patch(className = "zombie.iso.IsoFloorBloodSplat", methodName = "load", strictMatch = true)
public final class GorePatchManchaCarregada {
    @Patch.OnExit
    public static void sair(@Patch.This IsoFloorBloodSplat mancha, @Patch.Argument(0) Object entrada, @Patch.Argument(1) int versao) {
        mancha.type = mancha.type & 255;
        GoreEncaixe.manchaCarregada();
    }
}
