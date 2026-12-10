package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.character.ZombieSynchronizationPacket", methodName = "write", strictMatch = true)
public final class GorePatchSincronia {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object pacote, @Patch.Argument(0) Object escritor) {
        return GoreEncaixe.sincronia(pacote, escritor);
    }
}
