package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderOneLevel_Blood", strictMatch = true)
public final class GorePatchChao {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object celula, @Patch.Argument(0) Object pedaco, @Patch.Argument(1) int andar, @Patch.Argument(2) int x0, @Patch.Argument(3) int y0, @Patch.Argument(4) int x1, @Patch.Argument(5) int y1) {
        GoreEncaixe.chaoEntra(celula, pedaco, andar, x0, y0, x1, y1);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object celula, @Patch.Argument(0) Object pedaco, @Patch.Argument(1) int andar, @Patch.Argument(2) int x0, @Patch.Argument(3) int y0, @Patch.Argument(4) int x1, @Patch.Argument(5) int y1, @Patch.Thrown Throwable erro) {
        GoreEncaixe.chaoSai(pedaco, andar, x0, y0, x1, y1, erro);
    }
}
