package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "OnAnimEvent_Footstep", strictMatch = true)
public final class GorePatchPasso {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem, @Patch.Argument(0) Object quem, @Patch.Argument(1) String evento) {
        GoreEncaixe.passo(personagem);
    }
}
