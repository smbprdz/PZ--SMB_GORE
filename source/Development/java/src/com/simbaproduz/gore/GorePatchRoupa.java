package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "clothingItemChanged", strictMatch = true)
public final class GorePatchRoupa {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object zumbi, @Patch.Argument(0) String peca) {
        GoreEncaixe.roupaEntra(zumbi);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object zumbi, @Patch.Argument(0) String peca) {
        GoreEncaixe.roupaSai();
    }
}
