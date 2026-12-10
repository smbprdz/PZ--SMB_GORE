package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoObject", methodName = "updateRenderInfoForObjectPicker", strictMatch = true)
public final class GorePatchSobreOModelo {
    @Patch.OnExit
    public static void sair(@Patch.This Object objeto, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object luz) {
        GoreEncaixe.sobreOModelo(objeto, x, y, z, luz);
    }
}
