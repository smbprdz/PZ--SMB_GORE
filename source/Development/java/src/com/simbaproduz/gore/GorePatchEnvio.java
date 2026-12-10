package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.PacketTypes$PacketType", methodName = "send", strictMatch = true)
public final class GorePatchEnvio {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object tipo, @Patch.Argument(0) Object conexao) {
        return GoreEncaixe.envio(tipo, conexao);
    }
}
