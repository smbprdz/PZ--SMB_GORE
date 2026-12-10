package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.animation.StartAnimTrackParameters;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "play", strictMatch = true)
public final class GorePatchTocar {
    @Patch.OnExit
    public static void sair(@Patch.This Object jogador, @Patch.Argument(0) StartAnimTrackParameters parametros, @Patch.Argument(1) Object camada, @Patch.Return Object faixa) {
        GoreEncaixe.tocou(faixa, jogador, camada);
    }
}
