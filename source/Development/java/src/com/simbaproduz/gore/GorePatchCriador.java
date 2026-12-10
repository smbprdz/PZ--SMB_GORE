package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.visual.HumanVisual;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "init", strictMatch = true)
public final class GorePatchCriador {
    @Patch.OnExit
    public static void sair(@Patch.This Object criador, @Patch.Argument(0) HumanVisual visual, @Patch.Argument(1) Object itens, @Patch.Argument(2) Object instancia) {
        GoreEncaixe.criador(criador, visual, instancia);
    }
}
