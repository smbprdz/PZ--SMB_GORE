package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntSupplier;
import zombie.SandboxOptions;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characterTextures.BloodClothingType;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.IHumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.scripting.objects.Item;

public final class GoreSangueNaRoupa {
    static final Function<ItemVisual, ArrayList<BloodClothingType>> TIPOS_DO_JOGO = GoreSangueNaRoupa::tiposDoJogo;
    static final IntSupplier DEGRADACAO_DO_JOGO = () -> SandboxOptions.instance.clothingDegradation.getValue();
    private static final ThreadLocal<ItemVisuals> ROUPAS = ThreadLocal.withInitial(ItemVisuals::new);
    private static final ThreadLocal<ArrayList<BloodBodyPartType>> PARTES = ThreadLocal.withInitial(ArrayList::new);
    private static volatile long perguntas;
    private static volatile long noMaximo;
    private static volatile long falhasDaPrevisao;

    private GoreSangueNaRoupa() {
    }

    static String contagem() {
        return "sangue_na_roupa_perguntas=" + perguntas + " sangue_na_roupa_no_maximo=" + noMaximo + " sangue_na_roupa_falhas=" + falhasDaPrevisao;
    }

    static boolean muda(IsoGameCharacter quem, BloodBodyPartType parte) {
        return muda(quem, parte, TIPOS_DO_JOGO, DEGRADACAO_DO_JOGO);
    }

    static boolean muda(IsoGameCharacter quem, BloodBodyPartType parte, Function<ItemVisual, ArrayList<BloodClothingType>> tipos,
                        IntSupplier degradacao) {
        if (!(quem instanceof IHumanVisual humano) || parte == null) {
            return true;
        }
        ItemVisuals roupas = ROUPAS.get();
        try {
            HumanVisual pele = humano.getHumanVisual();
            if (pele == null) {
                return true;
            }
            roupas.clear();
            quem.getItemVisuals(roupas);
            boolean muda = muda(pele, roupas, parte, degradacao.getAsInt(), tipos);
            perguntas++;
            if (!muda) {
                noMaximo++;
            }
            return muda;
        } catch (Throwable erro) {
            falhasDaPrevisao++;
            return true;
        } finally {
            roupas.clear();
        }
    }

    static boolean muda(HumanVisual pele, List<ItemVisual> roupas, BloodBodyPartType parte, int degradacao,
                        Function<ItemVisual, ArrayList<BloodClothingType>> tipos) {
        ItemVisual alvo = alvo(roupas, parte, tipos);
        if (alvo != null) {
            return roupaRecebe(degradacao) && alvo.getBlood(parte) < 1.0f;
        }
        return pele.getBlood(parte) < 1.0f;
    }

    static ItemVisual alvo(List<ItemVisual> roupas, BloodBodyPartType parte, Function<ItemVisual, ArrayList<BloodClothingType>> tipos) {
        for (int i = roupas.size() - 1; i >= 0; i--) {
            ItemVisual roupa = roupas.get(i);
            ArrayList<BloodClothingType> daRoupa = tipos.apply(roupa);
            if (daRoupa != null && cobre(daRoupa, parte) && roupa.getHole(parte) == 0.0f) {
                return roupa;
            }
        }
        return null;
    }

    static boolean cobre(ArrayList<BloodClothingType> daRoupa, BloodBodyPartType parte) {
        ArrayList<BloodBodyPartType> partes = PARTES.get();
        partes.clear();
        try {
            BloodClothingType.getCoveredParts(daRoupa, partes);
            return partes.contains(parte);
        } finally {
            partes.clear();
        }
    }

    static boolean roupaRecebe(int degradacao) {
        return degradacao == 2 || degradacao == 3 || degradacao == 4;
    }

    static ArrayList<BloodClothingType> tiposDoJogo(ItemVisual roupa) {
        Item script = roupa.getScriptItem();
        return script == null ? null : script.getBloodClothingType();
    }
}
