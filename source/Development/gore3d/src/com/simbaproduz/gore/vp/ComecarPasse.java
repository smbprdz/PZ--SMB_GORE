package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.render.ModelPass", methodName = "begin", strictMatch = true)
public final class ComecarPasse {
    private ComecarPasse() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair() {
        Ponte.comecar();
    }
}
