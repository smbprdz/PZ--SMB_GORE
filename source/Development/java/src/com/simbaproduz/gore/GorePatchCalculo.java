package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.textures.SmartTexture", methodName = "calculate", strictMatch = true)
public final class GorePatchCalculo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object textura, @Patch.Local("smbGoreAntiga") Object antiga) {
        antiga = GoreEncaixe.calculoEntra(textura);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object textura, @Patch.Local("smbGoreAntiga") Object antiga) {
        GoreEncaixe.calculoSai(textura, antiga);
    }
}
