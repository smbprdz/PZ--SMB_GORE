package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "Update", strictMatch = true)
public final class GorePatchAtualizar {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador, @Patch.Argument(0) float passo) {
        GoreEncaixe.atualizar(jogador);
    }
}
