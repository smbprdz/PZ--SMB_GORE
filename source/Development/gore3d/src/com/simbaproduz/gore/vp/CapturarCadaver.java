package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import zombie.iso.objects.IsoDeadBody;

@Patch(className = "viewpoint.models.CorpseCapture", methodName = "draw")
public final class CapturarCadaver {
    private CapturarCadaver() {
    }

    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) Frame quadro) {
        Ponte.capturaComeca(quadro);
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Frame quadro, @Patch.Argument(1) IsoDeadBody cadaver) {
        Ponte.capturaTermina(quadro, cadaver);
    }
}
