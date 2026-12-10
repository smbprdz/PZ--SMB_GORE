package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "Grappled", strictMatch = true)
public final class GorePatchArrasto {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object corpo, @Patch.Argument(0) Object quem, @Patch.Argument(1) Object arma, @Patch.Argument(2) float efeito, @Patch.Argument(3) String tipo) {
        return GoreEncaixe.arrasto(corpo, quem, efeito);
    }
}
