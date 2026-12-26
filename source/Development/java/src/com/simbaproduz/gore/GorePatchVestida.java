package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "dressInPersistentOutfitID", strictMatch = true)
public final class GorePatchVestida {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object zumbi) {
        GoreEncaixe.vestindo(zumbi);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object zumbi, @Patch.Argument(0) int roupa) {
        GoreEncaixe.vestida(zumbi);
    }
}
