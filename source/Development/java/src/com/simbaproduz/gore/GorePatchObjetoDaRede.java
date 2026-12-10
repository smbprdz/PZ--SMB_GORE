package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.id.ObjectID", methodName = "getObject", strictMatch = true)
public final class GorePatchObjetoDaRede {
    @Patch.OnExit
    public static void sair(@Patch.This Object id, @Patch.Return Object objeto) {
        GoreEncaixe.objetoDaRede(id, objeto);
    }
}
