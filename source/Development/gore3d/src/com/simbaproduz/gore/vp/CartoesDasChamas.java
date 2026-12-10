package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import zombie.iso.IsoCell;

@Patch(className = "viewpoint.world.Flames", methodName = "snapshot")
public final class CartoesDasChamas {
    private CartoesDasChamas() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Frame quadro, @Patch.Argument(1) IsoCell celula) {
        Ponte.cartoes(quadro);
    }
}
