package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "dieNetwork", strictMatch = true)
public final class GorePatchMorteNaRede {
    @Patch.OnExit
    public static void sair(@Patch.This Object personagem, @Patch.Argument(0) Object assassino, @Patch.Argument(1) Object arma, @Patch.Argument(2) boolean forcado, @Patch.Argument(3) Object ouvinte, @Patch.Return Object corpo) {
        GoreEncaixe.morteNaRede(personagem, corpo);
    }
}
