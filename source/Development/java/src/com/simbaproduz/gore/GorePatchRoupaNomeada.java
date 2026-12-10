package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "dressInNamedOutfit", strictMatch = true)
public final class GorePatchRoupaNomeada {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object zumbi, @Patch.Argument(0) String nome) {
        return GoreEncaixe.roupaNomeada(zumbi, nome);
    }
}
