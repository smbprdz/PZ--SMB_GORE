package com.simbaproduz.gore.vp;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.textures.Texture;
import zombie.iso.IsoFloorBloodSplat;

@Patch(className = "viewpoint.world.FloorBlood", methodName = "texture")
public final class ArteDoChao {
    private ArteDoChao() {
    }

    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.Argument(0) IsoFloorBloodSplat mancha) {
        return Ponte.pegada(mancha);
    }

    @Patch.OnExit(suppress = Throwable.class)
    public static void sair(@Patch.Argument(0) IsoFloorBloodSplat mancha, @Patch.Return(readOnly = false) Texture textura) {
        if (Ponte.pegada(mancha)) {
            textura = Ponte.texturaDaPegada(mancha);
        }
        textura = Ponte.arteDoChao(mancha, textura);
    }
}
