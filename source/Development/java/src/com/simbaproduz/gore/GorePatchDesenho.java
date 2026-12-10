package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "render", strictMatch = true)
public final class GorePatchDesenho {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object cor, @Patch.Argument(4) boolean anexos, @Patch.Argument(5) boolean luz, @Patch.Argument(6) Object shader) {
        GoreEncaixe.desenho(personagem);
    }
}
