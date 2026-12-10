package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "doDeferredMovement", strictMatch = true)
public final class GorePatchMovimento {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem) {
        GoreEncaixe.movimentoEntra(personagem);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object personagem) {
        GoreEncaixe.movimentoSai();
    }
}
