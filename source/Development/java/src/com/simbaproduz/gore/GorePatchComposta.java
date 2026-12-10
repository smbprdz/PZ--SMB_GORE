package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "isSimpleTexture", strictMatch = true)
public final class GorePatchComposta {
    @Patch.OnExit
    public static void sair(@Patch.This Object criador, @Patch.Argument(0) Object item, @Patch.Return(readOnly = false) boolean simples) {
        simples = GoreEncaixe.composta(criador, item, simples);
    }
}
