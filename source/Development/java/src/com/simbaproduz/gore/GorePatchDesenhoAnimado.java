package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "DrawCharSingular", strictMatch = true)
public final class GorePatchDesenhoAnimado {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object modelo, @Patch.Argument(0) Object dados) {
        GoreEncaixe.desenhoAnimadoEntra(modelo, dados);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object modelo, @Patch.Argument(0) Object dados) {
        GoreEncaixe.desenhoAnimadoSai();
    }
}
