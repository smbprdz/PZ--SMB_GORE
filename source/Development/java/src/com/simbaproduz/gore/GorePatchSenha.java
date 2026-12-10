package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.hit.PlayerHitZombiePacket", methodName = "parse", strictMatch = true)
public final class GorePatchSenha {
    @Patch.OnExit
    public static void sair(@Patch.This Object pacote, @Patch.Argument(0) Object leitor, @Patch.Argument(1) Object conexao) {
        GoreEncaixe.senha(pacote);
    }
}
