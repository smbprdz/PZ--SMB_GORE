package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "renderMain", strictMatch = true)
public final class GorePatchModelo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object modelo) {
        GoreEncaixe.modeloEntra(modelo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object modelo) {
        GoreEncaixe.modeloSai(modelo);
    }
}
