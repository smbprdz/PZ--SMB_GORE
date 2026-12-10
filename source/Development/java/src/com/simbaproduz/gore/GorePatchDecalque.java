package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoWallBloodSplat", methodName = "render", strictMatch = true)
public final class GorePatchDecalque {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object mancha, @Patch.Argument(0) Object objeto, @Patch.Argument(1) Object direcao, @Patch.Argument(2) float x, @Patch.Argument(3) float y, @Patch.Argument(4) float z, @Patch.Argument(5) Object luz, @Patch.Argument(6) Object modificador, @Patch.Local("smbGorePulado") boolean pulado) {
        pulado = GoreEncaixe.decalqueEntra(mancha, objeto, luz);
        return pulado;
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object mancha, @Patch.Argument(0) Object objeto, @Patch.Argument(1) Object direcao, @Patch.Argument(2) float x, @Patch.Argument(3) float y, @Patch.Argument(4) float z, @Patch.Argument(5) Object luz, @Patch.Argument(6) Object modificador, @Patch.Local("smbGorePulado") boolean pulado) {
        if (!pulado) {
            GoreEncaixe.decalqueSai();
        }
    }
}
