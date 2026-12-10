package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.CombatManager", methodName = "attackCollisionCheck", strictMatch = true)
public final class GorePatchFimDoAtaque {
    @Patch.OnExit
    public static void sair(@Patch.This Object combate, @Patch.Argument(0) Object atacante, @Patch.Argument(1) Object arma, @Patch.Argument(2) Object estado, @Patch.Argument(3) Object tipo) {
        GoreEncaixe.fimDoAtaque(atacante);
    }
}
