package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.render.RendererStart", methodName = "run")
public final class RendererPronto {
    private RendererPronto() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Return boolean pronto) {
        if (pronto) {
            Ponte.rendererPronto();
        }
    }
}
