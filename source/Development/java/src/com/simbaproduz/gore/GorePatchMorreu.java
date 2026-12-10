package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.NetworkCharacterAI", methodName = "onDied", strictMatch = true)
public final class GorePatchMorreu {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(@Patch.This Object rede, @Patch.Local("smbGoreMarcou") boolean marcou) {
        if (GoreEncaixe.morreuSegura(rede)) {
            marcou = false;
            return true;
        }
        GoreEncaixe.morreuEntra(rede);
        marcou = true;
        return false;
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object rede, @Patch.Local("smbGoreMarcou") boolean marcou) {
        if (marcou) {
            GoreEncaixe.morreuSai();
        }
    }
}
