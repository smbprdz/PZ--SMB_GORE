package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.VirtualZombieManager", methodName = "createRealZombieAlways", strictMatch = true)
public final class GorePatchZumbiCriado {
    @Patch.OnExit
    public static void sair(@Patch.This Object gerente, @Patch.Argument(0) int roupa, @Patch.Argument(1) Object direcao, @Patch.Argument(2) boolean morto, @Patch.Argument(3) int tipo, @Patch.Return Object zumbi) {
        GoreEncaixe.zumbiCriado(zumbi);
    }
}
