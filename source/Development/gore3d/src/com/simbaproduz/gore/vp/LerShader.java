package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.platform.Shaders", methodName = "read")
public final class LerShader {
    private LerShader() {
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) String nome, @Patch.Return(readOnly = false) String texto) {
        texto = Ponte.ler(nome, texto);
    }
}
