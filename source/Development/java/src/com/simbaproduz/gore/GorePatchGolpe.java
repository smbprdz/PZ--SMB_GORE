package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "Hit", strictMatch = true)
public final class GorePatchGolpe {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object alvo, @Patch.AllArguments Object[] argumentos) {
        GoreEncaixe.golpeEntra(alvo, argumentos);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object alvo, @Patch.AllArguments Object[] argumentos, @Patch.Thrown Throwable erro) {
        GoreEncaixe.golpeSai(alvo, argumentos, erro);
    }
}
