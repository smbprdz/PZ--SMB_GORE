package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.HitReactionNetworkAI", methodName = "isEnabled", strictMatch = true)
public final class GorePatchRedeLigada {
    @Patch.OnExit
    public static void sair(@Patch.Argument(0) Object personagem, @Patch.Return(readOnly = false) boolean ligada) {
        ligada = GoreEncaixe.redeLigada(personagem, ligada);
    }
}
