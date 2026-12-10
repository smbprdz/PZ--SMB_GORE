package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "becomeCorpse", strictMatch = true)
public final class GorePatchCadaver {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem) {
        GoreEncaixe.cadaverEntra(personagem);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object personagem, @Patch.Return Object corpo) {
        GoreEncaixe.cadaverSai(personagem, corpo);
    }
}
