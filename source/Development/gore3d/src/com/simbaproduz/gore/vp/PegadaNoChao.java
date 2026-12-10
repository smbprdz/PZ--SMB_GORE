package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoFloorBloodSplat;

@Patch(className = "viewpoint.world.FloorBlood", methodName = "shown")
public final class PegadaNoChao {
    private PegadaNoChao() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) IsoFloorBloodSplat mancha, @Patch.Argument(1) int nivel, @Patch.Return(readOnly = false) boolean mostrar) {
        if (!mostrar) {
            mostrar = Ponte.pegadaVisivel(mancha, nivel);
        }
    }
}
