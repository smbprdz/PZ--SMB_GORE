package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "render", strictMatch = true)
public final class GorePatchPintura {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Local("smbGoreAntes") boolean antes) {
        antes = GoreEncaixe.pinturaEntra(criador);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object criador, @Patch.Local("smbGoreAntes") boolean antes) {
        GoreEncaixe.pinturaSai(criador, antes);
    }
}
