package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "resetModelNextFrame", strictMatch = true)
public final class GorePatchReset {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object personagem) {
        return GoreEncaixe.reset(personagem);
    }
}
