package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.hit.PlayerHitZombiePacket", methodName = "process", strictMatch = true)
public final class GorePatchGolpeDaRede {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object pacote) {
        GoreEncaixe.golpeDaRedeEntra(pacote);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object pacote) {
        GoreEncaixe.golpeDaRedeSai(pacote);
    }
}
