package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "<init>", strictMatch = true)
public final class GorePatchCadaverNovo {
    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) Object personagem, @Patch.Argument(1) boolean falso, @Patch.Argument(2) boolean rastejo) {
        GoreEncaixe.rastejo(corpo);
    }
}
