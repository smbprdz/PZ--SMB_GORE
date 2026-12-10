package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.render.ModelDraws;

@Patch(className = "viewpoint.render.CharacterTextures", methodName = "ready")
public final class TexturasProntas {
    private TexturasProntas() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) ModelDraws desenhos) {
        Ponte.texturasProntas(desenhos);
    }
}
