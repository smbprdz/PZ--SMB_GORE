package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.popman.NetworkZombieSimulator", methodName = "receivePacket", strictMatch = true)
public final class GorePatchChegada {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object simulador, @Patch.Argument(0) Object leitor, @Patch.Argument(1) Object conexao) {
        GoreEncaixe.chegada(leitor);
    }
}
