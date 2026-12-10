package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDoor", methodName = "ToggleDoorActual", strictMatch = true)
public final class GorePatchPorta {
    @Patch.OnExit
    public static void sair(@Patch.This Object porta, @Patch.Argument(0) Object quem) {
        GoreEncaixe.porta(porta, quem);
    }
}
