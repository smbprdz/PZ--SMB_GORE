package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDoor", methodName = "syncIsoObject", strictMatch = true)
public final class GorePatchPortaSincronizada {
    @Patch.OnExit
    public static void sair(@Patch.This Object porta, @Patch.Argument(0) boolean remoto, @Patch.Argument(1) byte valor, @Patch.Argument(2) Object conexao, @Patch.Argument(3) Object leitor) {
        GoreEncaixe.portaSincronizada(porta);
    }
}
