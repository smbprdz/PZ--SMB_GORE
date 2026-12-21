package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "render", strictMatch = true)
public final class GorePatchDesenhoDoCadaver {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object corpo, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object cor, @Patch.Argument(4) boolean anexos, @Patch.Argument(5) boolean luz, @Patch.Argument(6) Object shader) {
        return GoreEncaixe.cadaverDesenhoEntra(corpo);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) float x, @Patch.Argument(1) float y, @Patch.Argument(2) float z, @Patch.Argument(3) Object cor, @Patch.Argument(4) boolean anexos, @Patch.Argument(5) boolean luz, @Patch.Argument(6) Object shader) {
        GoreEncaixe.cadaverDesenhoSai();
    }
}
