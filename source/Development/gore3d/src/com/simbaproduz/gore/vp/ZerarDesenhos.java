package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.render.ModelDraws", methodName = "reset", strictMatch = true)
public final class ZerarDesenhos {
    private ZerarDesenhos() {
    }

    @Patch.OnEnter
    public static void entrar(@Patch.This Object desenhos) {
        Ponte.zerar(desenhos);
    }
}
