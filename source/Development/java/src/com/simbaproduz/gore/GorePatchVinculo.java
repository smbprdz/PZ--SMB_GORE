package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "getAnimationPlayer", strictMatch = true)
public final class GorePatchVinculo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object modelo, @Patch.Local("smbGoreAntes") Object antes) {
        antes = GoreEncaixe.jogadorDoModelo(modelo);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object modelo, @Patch.Local("smbGoreAntes") Object antes, @Patch.Return Object agora) {
        GoreEncaixe.vinculo(modelo, antes, agora);
    }
}
