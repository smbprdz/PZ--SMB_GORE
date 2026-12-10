package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "checkUpdateModelTextures", strictMatch = true)
public final class GorePatchTexturas {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem) {
        GoreEncaixe.texturas(personagem);
    }
}
