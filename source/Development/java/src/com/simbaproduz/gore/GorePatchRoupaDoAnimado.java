package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "addClothingItem", strictMatch = true)
public final class GorePatchRoupaDoAnimado {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.Argument(0) Object visual, @Patch.Argument(1) Object roupa) {
        return GoreEncaixe.roupaDoAnimado(visual);
    }
}
