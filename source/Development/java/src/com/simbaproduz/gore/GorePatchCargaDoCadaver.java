package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "load", strictMatch = true)
public final class GorePatchCargaDoCadaver {
    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) Object entrada, @Patch.Argument(1) int versao, @Patch.Argument(2) boolean depurar) {
        GoreEncaixe.carregou(corpo);
    }
}
