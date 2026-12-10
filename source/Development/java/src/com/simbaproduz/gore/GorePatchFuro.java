package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "addHole", strictMatch = true)
public final class GorePatchFuro {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object personagem, @Patch.Argument(0) Object parte, @Patch.Argument(1) boolean todas) {
        return GoreEncaixe.furo(personagem);
    }
}
