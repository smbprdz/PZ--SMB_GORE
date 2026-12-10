package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.CombatManager", methodName = "applyBlood", strictMatch = true)
public final class GorePatchSangueDoGolpe {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object combate, @Patch.Argument(0) Object arma, @Patch.Argument(1) Object alvo, @Patch.Argument(2) Object reacao, @Patch.Argument(3) Object direcao) {
        return GoreEncaixe.sangueDoGolpe(alvo);
    }
}
