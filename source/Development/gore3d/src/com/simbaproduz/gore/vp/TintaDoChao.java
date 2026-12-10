package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoFloorBloodSplat;

@Patch(className = "viewpoint.world.FloorBlood", methodName = "tint")
public final class TintaDoChao {
    private TintaDoChao() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) IsoFloorBloodSplat mancha, @Patch.Argument(1) float agora, @Patch.Argument(2) Object rgba) {
        Ponte.tintaDoChao(mancha, agora, (float[]) rgba);
    }
}
