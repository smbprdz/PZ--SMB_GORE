package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.inventory.ItemContainer;

@Patch(className = "zombie.iso.IsoObject", methodName = "getContainer", strictMatch = true)
public final class GorePatchRecipiente {
    @Patch.OnExit
    public static void sair(@Patch.This Object objeto, @Patch.Return(readOnly = false) ItemContainer recipiente) {
        recipiente = GoreEncaixe.recipiente(objeto, recipiente);
    }
}
