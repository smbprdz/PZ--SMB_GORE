package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.core.Frame;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;

@Patch(className = "viewpoint.models.ModelCapture", methodName = "capture")
public final class CapturarPersonagem {
    private CapturarPersonagem() {
    }

    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) Frame quadro) {
        Ponte.capturaComeca(quadro);
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) Frame quadro, @Patch.Argument(1) ModelSlotRenderData dados,
            @Patch.Argument(2) IsoGameCharacter personagem, @Patch.Argument(5) Object pose) {
        Ponte.capturaTermina(quadro, dados, personagem, pose);
    }
}
