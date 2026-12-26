package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.objects.IsoDeadBody;

public final class GorePedacoLimpo {
    static final String SANGUE_DA_PELE = "sangue_da_pele";
    static final String FERIDAS = "feridas";
    static final String SUJEIRA = "sujeira";
    static final String SANGUE_DA_ROUPA = "sangue_da_roupa";
    static final Map<String, Boolean> PADRAO = Map.of(SANGUE_DA_PELE, true, FERIDAS, true, SUJEIRA, false, SANGUE_DA_ROUPA, false);
    private static final Map<String, Boolean> CHAVES = new ConcurrentHashMap<>(PADRAO);
    private static Field buracos;
    private static volatile long nascidos;
    private static volatile long falhas;

    private GorePedacoLimpo() {
    }

    static String chave(String nome, boolean limpar) {
        if (!PADRAO.containsKey(nome)) {
            return "chave_desconhecida=" + nome;
        }
        CHAVES.put(nome, limpar);
        return estado();
    }

    static String padrao() {
        CHAVES.putAll(PADRAO);
        return estado();
    }

    static String estado() {
        return "pedaco_limpo=" + new TreeMap<>(CHAVES).toString().replace(" ", "");
    }

    static String contagem() {
        return "pedacos_nascidos_limpos=" + nascidos + " pedacos_limpeza_falhas=" + falhas;
    }

    static boolean limpa(String nome) {
        return Boolean.TRUE.equals(CHAVES.get(nome));
    }

    static void nascer(IsoDeadBody parte) {
        HumanVisual pele = parte == null ? null : parte.getHumanVisual();
        if (pele == null) {
            return;
        }
        limpar(pele, parte.hasModData() ? parte.getModData() : null);
        nascidos++;
    }

    static void limpar(HumanVisual pele, KahluaTable dados) {
        if (limpa(SANGUE_DA_PELE)) {
            pele.removeBlood();
        }
        if (limpa(SUJEIRA)) {
            pele.removeDirt();
        }
        if (limpa(FERIDAS)) {
            tirarBuracos(pele);
            if (dados != null) {
                dados.rawset(GoreFeridaVisivel.CHAVE_DO_CADAVER, null);
            }
        }
        if (limpa(SANGUE_DA_ROUPA)) {
            ItemVisuals corpo = pele.getBodyVisuals();
            for (int i = 0; corpo != null && i < corpo.size(); i++) {
                ItemVisual roupa = corpo.get(i);
                if (roupa != null && roupa.getItemType() != null) {
                    roupa.removeBlood();
                }
            }
        }
    }

    static void tirarBuracos(HumanVisual pele) {
        try {
            if (buracos == null) {
                Field f = HumanVisual.class.getDeclaredField("holes");
                f.setAccessible(true);
                buracos = f;
            }
            Arrays.fill((byte[]) buracos.get(pele), (byte) 0);
        } catch (ReflectiveOperationException erro) {
            falhas++;
        }
    }
}
