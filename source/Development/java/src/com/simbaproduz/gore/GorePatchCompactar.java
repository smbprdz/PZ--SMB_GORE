package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.jassimp.ImportedSkeleton", methodName = "processAnimation", strictMatch = true)
public final class GorePatchCompactar {
    @Patch.OnExit
    public static void sair(@Patch.This Object esqueleto, @Patch.Argument(0) Object animacao, @Patch.Argument(1) boolean veiculo, @Patch.Argument(2) float escala, @Patch.Argument(3) Object giro) {
        GoreEncaixe.compactar(esqueleto, animacao);
    }
}
