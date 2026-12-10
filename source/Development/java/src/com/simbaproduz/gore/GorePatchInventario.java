package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.character.DeadCharacterPacket", methodName = "parseCharacterInventory", strictMatch = true)
public final class GorePatchInventario {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object pacote, @Patch.Argument(0) Object leitor) {
        GoreEncaixe.inventarioEntra(pacote);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object pacote, @Patch.Argument(0) Object leitor, @Patch.Thrown Throwable erro) {
        GoreEncaixe.inventarioSai(pacote, erro);
    }
}
