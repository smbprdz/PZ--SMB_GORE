package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import viewpoint.models.Corpses;

@Patch(className = "viewpoint.models.Corpses", methodName = "begin")
public final class CadaveresNovos {
    private CadaveresNovos() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Frame quadro) {
        Ponte.cadaveresNovos(quadro, Corpses.class);
    }
}
