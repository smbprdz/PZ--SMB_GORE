package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.character.DeadZombiePacket", methodName = "postpone", strictMatch = true)
public final class GorePatchMorteDaRede {
    @Patch.OnExit
    public static void sair(@Patch.This Object pacote) {
        GoreEncaixe.morteDaRede(pacote);
    }
}
