package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import viewpoint.render.SceneData;

@Patch(className = "viewpoint.render.ModelPass", methodName = "prepare")
public final class PrepararModelos {
    private PrepararModelos() {
    }

    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) SceneData cena) {
        Ponte.preparar(cena);
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.This Object passe, @Patch.Argument(0) SceneData cena) {
        Ponte.preparado(passe, cena);
    }
}
