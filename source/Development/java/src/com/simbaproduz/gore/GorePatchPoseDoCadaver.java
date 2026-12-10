package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "canUseCurrentPoseForCorpse", strictMatch = true)
public final class GorePatchPoseDoCadaver {
    @Patch.OnExit
    public static void sair(@Patch.This Object personagem, @Patch.Return(readOnly = false) boolean pode) {
        pode = GoreEncaixe.poseDoCadaver(personagem, pode);
    }
}
