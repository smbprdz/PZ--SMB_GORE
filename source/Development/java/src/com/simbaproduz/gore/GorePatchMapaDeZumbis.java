package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "gnu.trove.map.hash.TShortObjectHashMap", methodName = "put", strictMatch = true)
public final class GorePatchMapaDeZumbis {
    @Patch.OnExit
    public static void sair(@Patch.This Object mapa, @Patch.Argument(0) short chave, @Patch.Argument(1) Object valor) {
        GoreEncaixe.mapaDeZumbis(valor);
    }
}
