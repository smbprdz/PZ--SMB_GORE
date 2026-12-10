package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.GameClient", methodName = "receiveBloodSplatter", strictMatch = true)
public final class GorePatchSangueDaRede {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) Object leitor, @Patch.Argument(1) short id) {
        GoreEncaixe.sangueEntra(GoreEncaixe.SANGUE_SEM_DONO, null, 28);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.Argument(0) Object leitor, @Patch.Argument(1) short id) {
        GoreEncaixe.sangueSai();
    }
}
