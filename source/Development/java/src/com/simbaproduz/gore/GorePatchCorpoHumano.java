package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.inventory.InventoryItem", methodName = "isHumanCorpse", strictMatch = true)
public final class GorePatchCorpoHumano {
    @Patch.OnExit
    public static void sair(@Patch.This Object item, @Patch.Return(readOnly = false) boolean humano) {
        humano = GoreEncaixe.corpoHumano(item, humano);
    }
}
