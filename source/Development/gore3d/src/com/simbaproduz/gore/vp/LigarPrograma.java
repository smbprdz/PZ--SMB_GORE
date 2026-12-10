package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.platform.ShaderPacks;

@Patch(className = "viewpoint.platform.GlProgram", methodName = "link")
public final class LigarPrograma {
    private LigarPrograma() {
    }

    @Patch.OnEnter
    public static void entrar(@Patch.This Object programa, @Patch.Argument(0) ShaderPacks.Active pacote) {
        Ponte.antesDeLigar(programa, pacote);
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.This Object programa, @Patch.Argument(0) ShaderPacks.Active pacote, @Patch.Argument(1) Object anterior,
            @Patch.Return Object ligado) {
        Ponte.ligou(programa, ligado);
    }
}
