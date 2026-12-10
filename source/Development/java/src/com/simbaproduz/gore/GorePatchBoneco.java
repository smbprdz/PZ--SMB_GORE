package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "canRagdoll", strictMatch = true)
public final class GorePatchBoneco {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object personagem) {
        return GoreEncaixe.semFisica(24);
    }
}
