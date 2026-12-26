package com.simbaproduz.gore.runtime;

import java.util.Map;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.BaseGrappleable;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;
import zombie.iso.objects.IsoDeadBody;

public final class GoreParte {
    static final String MODULO_DO_ITEM = "SMB_GORE.";
    static final String PREFIXO_DO_ITEM = "SMB_GORE.Parte";
    static final String DA_PARTE = "_parte_";
    static final String ITEM_DO_PEDACO = "PartePedaco";
    static final String ITEM_DO_CRANIO = "ParteCranio";
    static final String CHAVE_DO_ITEM = "SMBGORE_item";
    static final Map<String, String> ITEM_DO_COTO = Map.of("pescoco", "ParteCabeca", "cotovelo_E", "ParteAntebraco", "cotovelo_D",
            "ParteAntebraco", "punho_E", "ParteMao", "punho_D", "ParteMao", "joelho_E", "ParteCanela", "joelho_D", "ParteCanela",
            "tornozelo_E", "PartePe", "tornozelo_D", "PartePe");
    static final Map<String, String> ITEM_DO_OSSO = Map.of("Bip01_Neck", "ParteCabeca", "Bip01_L_UpperArm", "ParteBraco",
            "Bip01_R_UpperArm", "ParteBraco", "Bip01_L_Forearm", "ParteAntebraco", "Bip01_R_Forearm", "ParteAntebraco",
            "Bip01_L_Thigh", "PartePerna", "Bip01_R_Thigh", "PartePerna", "Bip01_L_Calf", "ParteCanela", "Bip01_R_Calf",
            "ParteCanela", GoreCorteLivre.OSSO_DA_CINTURA, "ParteCintura");
    static final float OMBROS_DE_COSTAS = 180.0f;
    static final float OMBROS_DE_BRUCOS = 0.0f;
    static final float PERNAS_DE_COSTAS = 0.0f;
    static final float PERNAS_DE_BRUCOS = 180.0f;
    static final String VARIAVEL_DO_ARRASTO = "smbGoreArrasto";
    static final String PEGADA_DO_JOGO = "";
    static final String PEGADA_PERNAS = "pernas";
    static final String PEGADA_PERNA_L = "pernaL";
    static final String PEGADA_PERNA_R = "pernaR";
    static final String PEGADA_BRACOS = "bracos";
    static final String PEGADA_AXILAS = "axilas";
    private static volatile long pontasPelasPernas;
    private static volatile long arrastosMarcados;
    private static volatile long itens;
    private static volatile long pontasTrocadas;
    private static volatile long pontasDeBrucos;
    private static volatile long arrastosRecusados;
    private static volatile long falhas;

    private GoreParte() {
    }

    static String contagem() {
        return "partes_itens=" + itens + " partes_arrasto_recusado=" + arrastosRecusados + " arrasto_pela_cabeca=" + pontasTrocadas
                + " arrasto_pela_cabeca_de_brucos=" + pontasDeBrucos + " arrasto_pelas_pernas=" + pontasPelasPernas
                + " arrasto_marcado=" + arrastosMarcados
                + " partes_falhas=" + falhas;
    }

    static String itemDaParte(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual peca = corpo.get(i);
            String item = itemDoNome(peca == null ? null : peca.getClothingItemName());
            if (item != null) {
                return item;
            }
        }
        return null;
    }

    static String itemDoNome(String nome) {
        if (nome == null || !nome.contains(DA_PARTE)) {
            return null;
        }
        if (nome.startsWith(GoreCorte.PREFIXO)) {
            return ITEM_DO_COTO.get(nome.substring(GoreCorte.PREFIXO.length(), nome.indexOf(DA_PARTE)));
        }
        if (nome.startsWith(GoreCorteLivre.MARCA)) {
            GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(nome);
            return pedido == null || !pedido.parte() ? null
                    : pedido.plano() != null ? GoreCabeca.ITEM.get(pedido.plano()) : ITEM_DO_OSSO.get(pedido.osso());
        }
        return null;
    }

    static boolean cortaPerna(String nome, String lado) {
        if (nome == null || nome.contains(DA_PARTE)) {
            return false;
        }
        if (nome.startsWith(GoreCorte.PREFIXO)) {
            return nome.startsWith(GoreCorte.PREFIXO + "joelho_" + lado + "_corpo_");
        }
        if (nome.startsWith(GoreCorteLivre.MARCA)) {
            GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(nome);
            String osso = pedido == null ? "" : pedido.osso();
            String ladoDoOsso = "E".equals(lado) ? "Bip01_L_" : "Bip01_R_";
            return osso.equals(ladoDoOsso + "Thigh") || osso.equals(ladoDoOsso + "Calf") || GoreCorteLivre.OSSO_DA_CINTURA.equals(osso);
        }
        return false;
    }

    static boolean faltaPerna(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            if (cortaPerna(nome, "E") || cortaPerna(nome, "D")) {
                return true;
            }
        }
        return false;
    }

    static float pontaDosOmbros(boolean deBrucos) {
        return deBrucos ? OMBROS_DE_BRUCOS : OMBROS_DE_COSTAS;
    }

    static float pontaDasPernas(boolean deBrucos) {
        return deBrucos ? PERNAS_DE_BRUCOS : PERNAS_DE_COSTAS;
    }

    static boolean cortaBraco(String nome, String lado) {
        if (nome == null || nome.contains(DA_PARTE) || !nome.startsWith(GoreCorteLivre.MARCA)) {
            return false;
        }
        GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(nome);
        return pedido != null && (("E".equals(lado) ? "Bip01_L_" : "Bip01_R_") + "UpperArm").equals(pedido.osso());
    }

    static String pegada(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        boolean semE = false;
        boolean semD = false;
        boolean braco = false;
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            semE |= cortaPerna(nome, "E");
            semD |= cortaPerna(nome, "D");
            braco |= cortaBraco(nome, "E") || cortaBraco(nome, "D");
        }
        if (!semE && !semD) {
            return braco ? PEGADA_PERNAS : PEGADA_DO_JOGO;
        }
        if (semE != semD) {
            return semE ? PEGADA_PERNA_R : PEGADA_PERNA_L;
        }
        return braco ? PEGADA_AXILAS : PEGADA_BRACOS;
    }

    static String variavelDaPegada(String pegada) {
        return PEGADA_PERNA_L.equals(pegada) || PEGADA_PERNA_R.equals(pegada) || PEGADA_AXILAS.equals(pegada) ? pegada : PEGADA_DO_JOGO;
    }

    public static void marcarArrasto(Object reanimado, Object corpo) {
        try {
            if (reanimado instanceof IsoZombie zumbi && corpo instanceof IsoDeadBody cadaver) {
                zumbi.setVariable(VARIAVEL_DO_ARRASTO, variavelDaPegada(pegada(cadaver.getHumanVisual())));
                arrastosMarcados++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    public static float pontaDoArrasto(float doJogo, Object quemAgarra) {
        try {
            Object alvo = quemAgarra instanceof BaseGrappleable agarrar ? agarrar.getGrapplingTarget() : null;
            HumanVisual visual = alvo instanceof IsoZombie corpo ? corpo.getHumanVisual()
                    : alvo instanceof IsoDeadBody cadaver ? cadaver.getHumanVisual() : null;
            String pegada = pegada(visual);
            if (PEGADA_DO_JOGO.equals(pegada)) {
                return doJogo;
            }
            boolean deBrucos = alvo instanceof IsoZombie zumbi ? zumbi.isFallOnFront() : alvo instanceof IsoDeadBody morto && morto.isFallOnFront();
            if (!PEGADA_BRACOS.equals(pegada) && !PEGADA_AXILAS.equals(pegada)) {
                pontasPelasPernas++;
                return pontaDasPernas(deBrucos);
            }
            pontasTrocadas++;
            if (deBrucos) {
                pontasDeBrucos++;
            }
            return pontaDosOmbros(deBrucos);
        } catch (Throwable erro) {
            falhas++;
            return doJogo;
        }
    }

    static String itemDoPedaco(Object corpo) {
        GorePreFratura.Pedaco pedaco = GorePreFratura.doCorpo(corpo);
        return pedaco == null ? null : "cabeca".equals(pedaco.regiao()) ? ITEM_DO_CRANIO : ITEM_DO_PEDACO;
    }

    static boolean ehParte(Object corpo) {
        return corpo instanceof IsoDeadBody cadaver && (itemDoPedaco(cadaver) != null || itemDaParte(cadaver.getHumanVisual()) != null);
    }

    static String tipoDaParte(Object corpo) {
        String item = itemDoPedaco(corpo);
        if (item == null && corpo instanceof IsoDeadBody cadaver) {
            item = itemDaParte(cadaver.getHumanVisual());
            String doCorte = item == null ? null : itemDoCorte(cadaver);
            if (doCorte != null) {
                item = doCorte;
            }
        }
        return item == null ? null : MODULO_DO_ITEM + item;
    }

    static String itemDoCorte(IsoDeadBody cadaver) {
        Object valor = cadaver.hasModData() ? cadaver.getModData().rawget(CHAVE_DO_ITEM) : null;
        return valor instanceof String item && ITEM_DO_COTO.containsValue(item) ? item : null;
    }

    public static String tipoDoItem(String doJogo, Object corpo) {
        try {
            String tipo = tipoDaParte(corpo);
            if (tipo == null) {
                return doJogo;
            }
            itens++;
            return tipo;
        } catch (Throwable erro) {
            falhas++;
            return doJogo;
        }
    }

    public static boolean humana(boolean doJogo, Object item) {
        if (doJogo) {
            return true;
        }
        try {
            return item instanceof InventoryItem coisa && coisa.getFullType() != null && coisa.getFullType().startsWith(PREFIXO_DO_ITEM);
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    public static boolean podeArrastar(boolean doJogo, Object corpo) {
        if (!doJogo) {
            return false;
        }
        try {
            if (ehParte(corpo)) {
                arrastosRecusados++;
                return false;
            }
            return true;
        } catch (Throwable erro) {
            falhas++;
            return true;
        }
    }
}
