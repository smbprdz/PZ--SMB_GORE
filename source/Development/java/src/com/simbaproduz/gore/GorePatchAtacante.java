package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.hit.PlayerHitZombiePacket", methodName = "set", strictMatch = true)
public final class GorePatchAtacante {
    @Patch.OnExit
    public static void sair(@Patch.This Object pacote, @Patch.Argument(0) Object jogador, @Patch.Argument(1) Object arma, @Patch.Argument(2) Object alvos, @Patch.Argument(3) Object lista) {
        GoreEncaixe.atacante(pacote);
    }
}
