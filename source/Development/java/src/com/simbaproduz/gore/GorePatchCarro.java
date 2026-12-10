package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "onHitByVehicle", strictMatch = true)
public final class GorePatchCarro {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem, @Patch.Argument(0) Object veiculo, @Patch.Argument(1) float velocidade, @Patch.Argument(2) Object direcao, @Patch.Argument(3) Object ponto) {
        GoreEncaixe.carroEntra(personagem, veiculo, velocidade);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object personagem, @Patch.Argument(0) Object veiculo, @Patch.Argument(1) float velocidade, @Patch.Argument(2) Object direcao, @Patch.Argument(3) Object ponto) {
        GoreEncaixe.carroSai();
    }
}
