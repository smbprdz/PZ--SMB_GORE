package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.world.Blood", methodName = "age")
public final class IdadeDoSangueDosObjetos {
    private IdadeDoSangueDosObjetos() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Object valores, @Patch.Argument(1) int base, @Patch.Argument(3) float agora) {
        Ponte.idadeDoSangueDosObjetos(valores, base, agora);
    }
}
