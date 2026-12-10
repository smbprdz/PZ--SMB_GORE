package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "resetForReuse", strictMatch = true)
public final class GorePatchReciclado {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object zumbi) {
        GoreEncaixe.reciclado(zumbi);
    }
}
