package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "createFullItemTexture", strictMatch = true)
public final class GorePatchTexturaDaRoupa {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Argument(0) Object item) {
        GoreEncaixe.texturaEntra(criador, false);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object criador, @Patch.Argument(0) Object item) {
        GoreEncaixe.texturaSai();
    }
}
