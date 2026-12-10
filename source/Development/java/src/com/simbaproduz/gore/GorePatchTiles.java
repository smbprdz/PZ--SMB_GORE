package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "performRenderTiles", strictMatch = true)
public final class GorePatchTiles {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object celula, @Patch.AllArguments Object[] argumentos) {
        GoreEncaixe.tilesEntra();
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object celula, @Patch.AllArguments Object[] argumentos) {
        GoreEncaixe.tilesSai();
    }
}
