package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.VirtualZombieManager", methodName = "removeZombieFromWorld", strictMatch = true)
public final class GorePatchRemocao {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object gerente, @Patch.Argument(0) Object zumbi) {
        return GoreEncaixe.remocao(zumbi);
    }
}
