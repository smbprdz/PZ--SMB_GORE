package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.world.Blood", methodName = "walls")
public final class SangueDosObjetos {
    private SangueDosObjetos() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Object nivel, @Patch.Argument(1) Object quadrado, @Patch.Argument(2) int x, @Patch.Argument(3) int y) {
        Ponte.sangueDosObjetos(nivel, quadrado, x, y);
    }
}
