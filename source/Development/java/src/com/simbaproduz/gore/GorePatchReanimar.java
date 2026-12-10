package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "setReanimateTime", strictMatch = true)
public final class GorePatchReanimar {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo, @Patch.Argument(value = 0, readOnly = false) float horas) {
        horas = GoreEncaixe.reanimar(corpo, horas);
    }
}
