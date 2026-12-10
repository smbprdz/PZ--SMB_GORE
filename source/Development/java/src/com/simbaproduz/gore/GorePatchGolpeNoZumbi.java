package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoZombie", methodName = "Hit", strictMatch = true)
public final class GorePatchGolpeNoZumbi {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object zumbi, @Patch.Argument(0) Object arma, @Patch.Argument(1) Object atacante, @Patch.Argument(2) float dano, @Patch.Argument(3) boolean ignorado, @Patch.Argument(4) float delta, @Patch.Argument(5) boolean remoto) {
        GoreEncaixe.golpeNoZumbiEntra(zumbi);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object zumbi, @Patch.Argument(0) Object arma, @Patch.Argument(1) Object atacante, @Patch.Argument(2) float dano, @Patch.Argument(3) boolean ignorado, @Patch.Argument(4) float delta, @Patch.Argument(5) boolean remoto) {
        GoreEncaixe.golpeNoZumbiSai();
    }
}
