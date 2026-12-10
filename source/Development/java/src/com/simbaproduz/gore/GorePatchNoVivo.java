package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.LiveAnimNode", methodName = "selectRandomAnim", strictMatch = true)
public final class GorePatchNoVivo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object no) {
        GoreEncaixe.noVivoEntra(no);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object no) {
        GoreEncaixe.noVivoSai();
    }
}
