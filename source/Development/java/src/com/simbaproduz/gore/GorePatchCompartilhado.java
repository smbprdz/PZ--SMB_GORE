package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "updateAnimation_SharedSkeleTrack", strictMatch = true)
public final class GorePatchCompartilhado {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador, @Patch.Argument(0) Object faixa, @Patch.Argument(1) float passo, @Patch.Argument(2) float tempo) {
        GoreEncaixe.compartilhadoEntra(jogador);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object jogador, @Patch.Argument(0) Object faixa, @Patch.Argument(1) float passo, @Patch.Argument(2) float tempo) {
        GoreEncaixe.compartilhadoSai();
    }
}
