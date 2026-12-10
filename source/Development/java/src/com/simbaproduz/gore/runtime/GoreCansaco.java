package com.simbaproduz.gore.runtime;

import zombie.CombatManager;
import zombie.characters.CharacterStat;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.combat.CombatConfig;
import zombie.combat.CombatConfigKey;
import zombie.inventory.types.HandWeapon;

public final class GoreCansaco {
    static final float PADRAO = 2.0f;
    static final float MAXIMO = 5.0f;
    static final float PESO_DO_BALANCO = 0.18f;
    static final float MODIFICADOR_DO_BALANCO = 0.3f;
    static final float FIM_DO_BALANCO = 0.04f;
    static final float PISAO_DO_JOGO = 2.0f;
    private static volatile float vezes = PADRAO;
    private static volatile long noCadaver;
    private static volatile double gasto;
    private static volatile long falhas;

    private GoreCansaco() {
    }

    static String contagem() {
        return "cansaco_vezes=" + vezes + " cansaco_cadaver=" + noCadaver + " cansaco_gasto="
                + Math.round(gasto * 10000.0) / 10000.0 + " cansaco_falhas=" + falhas;
    }

    static void vezes(float valor) {
        vezes = Float.isFinite(valor) ? Math.max(0.0f, Math.min(MAXIMO, valor)) : PADRAO;
    }

    static float vezes() {
        return vezes;
    }

    static float balanco(float pesoEfetivo, float fadigaDaArma, float fadigaDoCorpo, float daArma) {
        return pesoEfetivo * PESO_DO_BALANCO * fadigaDaArma * fadigaDoCorpo * daArma * MODIFICADOR_DO_BALANCO * FIM_DO_BALANCO;
    }

    static float golpe(float peso, float fadigaDaArma, float fadigaDoCorpo, float daArma, float base, float modificador, float fim) {
        return peso * base * fadigaDaArma * fadigaDoCorpo * daArma * modificador * fim;
    }

    static float extra(float vezes, float balanco, float golpe, boolean cadaver, boolean pisao) {
        float cobrado = balanco + (cadaver ? 0.0f : golpe * (pisao ? PISAO_DO_JOGO : 1.0f));
        return Math.max(0.0f, vezes * (balanco + golpe) - cobrado);
    }

    static float custoNoChao(IsoGameCharacter quem, HandWeapon arma, boolean cadaver, boolean pisao, float vezes) {
        CombatConfig c = CombatManager.getInstance().getCombatConfig();
        float fadigaDaArma = arma.getFatigueMod(quem);
        float fadigaDoCorpo = quem.getFatigueMod();
        float b = balanco(arma.getEffectiveWeight(), fadigaDaArma, fadigaDoCorpo, arma.getEnduranceMod());
        float g = golpe(arma.getWeight(), fadigaDaArma, fadigaDoCorpo, arma.getEnduranceMod(), c.get(CombatConfigKey.ENDURANCE_LOSS_BASE_SCALE),
                c.get(CombatConfigKey.ENDURANCE_LOSS_WEIGHT_MODIFIER), c.get(CombatConfigKey.ENDURANCE_LOSS_FINAL_MULTIPLIER));
        return extra(vezes, b, g, cadaver, pisao) * quem.getCharacterTraits().getTraitEnduranceLossModifier();
    }

    static boolean pisao(IsoGameCharacter quem) {
        return quem instanceof IsoPlayer jogador && jogador.isDoShove() && quem.isAimAtFloor();
    }

    static void noCadaver(IsoGameCharacter quem, HandWeapon arma) {
        try {
            if (!GoreRede.autoridade() || quem == null || arma == null || !arma.isUseEndurance() || vezes <= 0.0f) {
                return;
            }
            float x = custoNoChao(quem, arma, true, pisao(quem), vezes);
            if (x <= 0.0f) {
                return;
            }
            quem.getStats().remove(CharacterStat.ENDURANCE, x);
            gasto += x;
            noCadaver++;
        } catch (Throwable erro) {
            falhas++;
        }
    }
}
