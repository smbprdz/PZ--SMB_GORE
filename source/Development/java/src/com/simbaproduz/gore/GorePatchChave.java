package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas", methodName = "getBodyKey", strictMatch = true)
public final class GorePatchChave {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object atlas, @Patch.Argument(0) Object parametros) {
        GoreEncaixe.chaveEntra(parametros);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object atlas, @Patch.Argument(0) Object parametros) {
        GoreEncaixe.chaveSai();
    }
}
