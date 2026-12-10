package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.models.Corpses;

@Patch(className = "viewpoint.models.Corpses", methodName = "poses", strictMatch = true)
public final class PosesFeitas {
    private PosesFeitas() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair() {
        Ponte.posesFeitas(Corpses.class);
    }
}
