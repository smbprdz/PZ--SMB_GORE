package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.objects.IsoDeadBody", methodName = "setFakeDead", strictMatch = true)
public final class GorePatchFalsoMorto {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object corpo, @Patch.Argument(value = 0, readOnly = false) boolean pedido) {
        pedido = GoreEncaixe.falsoMorto(corpo, pedido);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object corpo, @Patch.Argument(0) boolean pedido) {
        GoreEncaixe.rastejo(corpo);
    }
}
