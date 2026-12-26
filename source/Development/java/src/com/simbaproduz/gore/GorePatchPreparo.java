package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob", methodName = "renderMain", strictMatch = true)
public final class GorePatchPreparo {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object trabalho, @Patch.Local("smbGoreJaPreparado") boolean jaPreparado) {
        jaPreparado = GoreEncaixe.preparoEntra(trabalho);
        return jaPreparado;
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object trabalho, @Patch.Local("smbGoreJaPreparado") boolean jaPreparado, @Patch.Return(readOnly = false) boolean naFila) {
        naFila = GoreEncaixe.preparoSai(trabalho, jaPreparado, naFila);
    }
}
