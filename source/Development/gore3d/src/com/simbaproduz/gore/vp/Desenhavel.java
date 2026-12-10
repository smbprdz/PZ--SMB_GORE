package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.models.CorpsePose", methodName = "drawable", strictMatch = true)
public final class Desenhavel {
    private Desenhavel() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.This Object pose, @Patch.Return(readOnly = false) boolean desenhavel) {
        desenhavel = Ponte.desenhavel(desenhavel, pose);
    }
}
