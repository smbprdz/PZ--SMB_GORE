package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoPlayer", methodName = "postHitByVehicleUpdateStance", strictMatch = true)
public final class GorePatchPosturaJogador {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem, @Patch.Argument(0) float velocidade, @Patch.Argument(1) boolean derruba) {
        GoreEncaixe.posturaEntra(personagem);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object personagem, @Patch.Argument(0) float velocidade, @Patch.Argument(1) boolean derruba, @Patch.Thrown Throwable erro) {
        GoreEncaixe.posturaSai(personagem, erro);
    }
}
