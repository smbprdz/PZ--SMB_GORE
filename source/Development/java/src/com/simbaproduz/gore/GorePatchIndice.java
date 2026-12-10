package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.NetworkCharacterAI$PostponedPacket", methodName = "isNextServerSquareIndex", strictMatch = true)
public final class GorePatchIndice {
    @Patch.OnExit
    public static void sair(@Patch.This Object adiado, @Patch.Return(readOnly = false) boolean bate) {
        bate = GoreEncaixe.indice(adiado, bate);
    }
}
