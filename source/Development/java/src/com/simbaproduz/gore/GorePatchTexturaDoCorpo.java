package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "createFullCharacterTexture", strictMatch = true)
public final class GorePatchTexturaDoCorpo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador) {
        GoreEncaixe.texturaEntra(criador, true);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object criador) {
        GoreEncaixe.texturaSai();
    }
}
