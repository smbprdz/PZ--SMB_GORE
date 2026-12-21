package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.population.PopTemplateManager", methodName = "addClothingItem", strictMatch = true)
public final class GorePatchRoupaDoPersonagem {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.Argument(2) Object visual, @Patch.Argument(4) boolean alternativa) {
        return GoreEncaixe.roupaDoPersonagem(visual);
    }
}
