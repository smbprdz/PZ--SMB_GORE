package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "addBlood", strictMatch = true)
public final class GorePatchSangueDoCorpo {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object personagem, @Patch.Argument(0) Object parte, @Patch.Argument(1) boolean arranhao, @Patch.Argument(2) boolean mordida, @Patch.Argument(3) boolean todas) {
        return GoreEncaixe.sangueNoCorpo(personagem, parte, arranhao, mordida, todas);
    }
}
