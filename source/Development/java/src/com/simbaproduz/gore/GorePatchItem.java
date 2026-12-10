package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "getCorpseItemType", strictMatch = true)
public final class GorePatchItem {
    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Return(readOnly = false) String tipo) {
        tipo = GoreEncaixe.item(corpo, tipo);
    }
}
