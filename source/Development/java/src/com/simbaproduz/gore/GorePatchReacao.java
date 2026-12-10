package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.ai.states.ZombieHitReactionState", methodName = "animEvent", strictMatch = true)
public final class GorePatchReacao {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object estado, @Patch.Argument(0) Object personagem, @Patch.Argument(1) Object camada, @Patch.Argument(2) Object faixa, @Patch.Argument(3) Object evento) {
        GoreEncaixe.sangueEntra(GoreEncaixe.SANGUE_DA_REACAO, personagem, 26);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object estado, @Patch.Argument(0) Object personagem, @Patch.Argument(1) Object camada, @Patch.Argument(2) Object faixa, @Patch.Argument(3) Object evento) {
        GoreEncaixe.sangueSai();
    }
}
