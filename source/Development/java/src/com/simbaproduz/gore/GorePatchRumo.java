package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.BaseGrappleable", methodName = "getBearingFromGrappledTarget", strictMatch = true)
public final class GorePatchRumo {
    @Patch.OnExit
    public static void sair(@Patch.This Object quem, @Patch.Return(readOnly = false) float rumo) {
        rumo = GoreEncaixe.rumo(quem, rumo);
    }
}
