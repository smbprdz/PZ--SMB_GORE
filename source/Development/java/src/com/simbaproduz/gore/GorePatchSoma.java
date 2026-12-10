package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$Checksummer", methodName = "checksumToString", strictMatch = true)
public final class GorePatchSoma {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object somador) {
        GoreEncaixe.soma(somador);
    }
}
