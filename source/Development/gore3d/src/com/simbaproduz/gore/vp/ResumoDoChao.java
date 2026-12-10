package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.IsoChunk;

@Patch(className = "viewpoint.world.FloorGather", methodName = "bloodPrint")
public final class ResumoDoChao {
    private ResumoDoChao() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) IsoChunk pedaco, @Patch.Argument(1) int nivel, @Patch.Return(readOnly = false) long resumo) {
        resumo = Ponte.resumoDoChao(pedaco, nivel, resumo);
    }
}
