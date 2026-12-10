package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.character.DeadCharacterPacket", methodName = "processClient", strictMatch = true)
public final class GorePatchCadaverDoCliente {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object pacote, @Patch.Argument(0) Object conexao) {
        GoreEncaixe.clienteEntra();
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object pacote, @Patch.Argument(0) Object conexao) {
        GoreEncaixe.clienteSai();
    }
}
