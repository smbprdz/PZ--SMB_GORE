package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoObject", methodName = "load", strictMatch = true)
public final class GorePatchCarregar {
    @Patch.OnExit
    public static void sair(@Patch.This Object objeto, @Patch.Argument(0) Object entrada, @Patch.Argument(1) int versao, @Patch.Argument(2) boolean depurar) {
        GoreEncaixe.carregar(objeto);
    }
}
