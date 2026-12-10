package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "loadChange", strictMatch = true)
public final class GorePatchMudanca {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo, @Patch.Argument(0) Object mudanca, @Patch.Argument(1) Object leitor) {
        GoreEncaixe.apodreceEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) Object mudanca, @Patch.Argument(1) Object leitor) {
        GoreEncaixe.apodreceSai();
    }
}
