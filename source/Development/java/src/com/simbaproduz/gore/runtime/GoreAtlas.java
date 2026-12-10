package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.objects.IsoDeadBody;

public final class GoreAtlas {
    static final String PREFIXO = "SMBGORE_";
    static final String CABECALHO = "SMBGORE|";
    private static volatile long assinadas;
    private static volatile long falhas;

    private GoreAtlas() {
    }

    static String contagem() {
        return "atlas_assinadas=" + assinadas + " atlas_falhas=" + falhas;
    }

    public static String assinatura(Object visual, Object dono) {
        try {
            if (!GoreChave.ligado()) {
                return null;
            }
            String pose = GoreEmpurrao.assinatura(dono);
            String pronta = assinatura(marcas(visual instanceof HumanVisual humano ? humano : null), feridas(dono), pedaco(dono),
                    pose != null ? pose : clipeDoCadaver(dono));
            if (pronta != null) {
                assinadas++;
            }
            return pronta;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static String assinatura(List<String> marcas, String feridas) {
        return assinatura(marcas, feridas, null);
    }

    static String assinatura(List<String> marcas, String feridas, String pedaco) {
        return assinatura(marcas, feridas, pedaco, null);
    }

    static String assinatura(List<String> marcas, String feridas, String pedaco, String pose) {
        boolean semFerida = feridas == null || feridas.isEmpty();
        if (marcas.isEmpty() && semFerida && pedaco == null && pose == null) {
            return null;
        }
        StringBuilder texto = new StringBuilder(CABECALHO);
        for (String marca : marcas) {
            texto.append(marca).append('+');
        }
        texto.append('|');
        if (!semFerida) {
            texto.append(feridas);
        }
        if (pedaco != null) {
            texto.append('|').append(pedaco);
        }
        if (pose != null) {
            texto.append("|e").append(pose);
        }
        return texto.toString();
    }

    static String clipeDoCadaver(Object dono) {
        if (!(dono instanceof IsoDeadBody cadaver) || !cadaver.hasModData()) {
            return null;
        }
        Object valor = cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE);
        return valor instanceof String texto ? "c" + texto : null;
    }

    static String pedaco(Object dono) {
        if (!(dono instanceof IsoDeadBody cadaver) || !cadaver.hasModData()) {
            return null;
        }
        Object valor = cadaver.getModData().rawget(GorePreFratura.CHAVE_DO_PEDACO);
        return valor instanceof String texto ? texto : null;
    }

    static List<String> marcas(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        int tamanho = corpo == null ? 0 : corpo.size();
        if (tamanho == 0) {
            return List.of();
        }
        List<String> lista = new ArrayList<>();
        for (int i = 0; i < tamanho; i++) {
            ItemVisual item = corpo.get(i);
            String nome = item == null ? null : item.getClothingItemName();
            if (nome != null && nome.startsWith(PREFIXO)) {
                lista.add(nome);
            }
        }
        Collections.sort(lista);
        return lista;
    }

    static String feridas(Object dono) {
        if (dono instanceof IsoDeadBody cadaver) {
            Object valor = cadaver.hasModData() ? cadaver.getModData().rawget(GoreFeridaVisivel.CHAVE_DO_CADAVER) : null;
            return valor instanceof String texto ? texto : null;
        }
        List<GoreFeridaVisivel.Ferida> lista = GoreFeridaVisivel.de(dono);
        return lista.isEmpty() ? null : GoreFeridaVisivel.serializar(lista);
    }
}
