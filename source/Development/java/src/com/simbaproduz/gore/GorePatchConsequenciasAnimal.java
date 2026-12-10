package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.animals.IsoAnimal", methodName = "hitConsequences", strictMatch = true)
public final class GorePatchConsequenciasAnimal {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object alvo, @Patch.Argument(0) Object arma, @Patch.Argument(1) Object atacante, @Patch.Argument(2) boolean ignorado, @Patch.Argument(value = 3, readOnly = false) float dano, @Patch.Argument(4) boolean remoto) {
        dano = GoreEncaixe.consequenciasEntra(alvo, arma, atacante, ignorado, dano, remoto);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object alvo, @Patch.Argument(0) Object arma, @Patch.Argument(1) Object atacante, @Patch.Argument(2) boolean ignorado, @Patch.Argument(3) float dano, @Patch.Argument(4) boolean remoto) {
        GoreEncaixe.consequenciasSai(alvo);
    }
}
