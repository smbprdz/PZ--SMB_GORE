package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "usePhysicHitReaction", strictMatch = true)
public final class GorePatchReacaoFisica {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object personagem) {
        return GoreEncaixe.semFisica(25);
    }
}
