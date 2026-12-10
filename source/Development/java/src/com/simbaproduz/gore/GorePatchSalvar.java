package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoObject", methodName = "save", strictMatch = true)
public final class GorePatchSalvar {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object objeto, @Patch.Argument(0) Object saida, @Patch.Argument(1) boolean depurar) {
        GoreEncaixe.salvarEntra(objeto);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object objeto, @Patch.Argument(0) Object saida, @Patch.Argument(1) boolean depurar, @Patch.Thrown Throwable erro) {
        GoreEncaixe.salvarSai(objeto, saida, erro);
    }
}
