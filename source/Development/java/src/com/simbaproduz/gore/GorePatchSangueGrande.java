package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "splatBloodFloorBig", strictMatch = true)
public final class GorePatchSangueGrande {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem) {
        GoreEncaixe.sangueEntra(GoreEncaixe.SANGUE_COM_DONO, personagem, 19);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object personagem) {
        GoreEncaixe.sangueSai();
    }
}
