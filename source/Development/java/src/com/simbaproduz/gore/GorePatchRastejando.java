package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "setCrawling", strictMatch = true)
public final class GorePatchRastejando {
    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) boolean rastejo) {
        GoreEncaixe.rastejo(corpo);
    }
}
