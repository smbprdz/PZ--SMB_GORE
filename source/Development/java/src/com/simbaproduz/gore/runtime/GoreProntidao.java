package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.characterTextures.CharacterSmartTexture;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.CharacterMask;
import zombie.core.skinnedmodel.population.ClothingDecal;
import zombie.core.skinnedmodel.population.ClothingDecals;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.core.textures.Texture;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;

public final class GoreProntidao {
    static final String[] GLOBAIS = {"media/textures/BloodTextures/BloodOverlay.png", "media/textures/BloodTextures/GrimeOverlay.png",
        "media/textures/patches/patchesmask.png"};
    static final String MASCARAS_DO_CORPO = "media/textures/Body/Masks";
    static final String SEM_MASCARA = "none";
    private static final Object AUSENTE = new Object();
    private static final Map<String, Object> TEXTURAS = new ConcurrentHashMap<>();
    private static volatile long consultadas;
    private static volatile long ausentes;
    private static volatile long naoProntas;
    private static volatile String ultimaNaoPronta = "";
    private static volatile int texturasDasFeridas;

    private GoreProntidao() {
    }

    static String contagem() {
        return "prontidao_texturas=" + TEXTURAS.size() + " prontidao_consultas=" + consultadas + " prontidao_ausentes=" + ausentes
                + " prontidao_nao_prontas=" + naoProntas + " prontidao_texturas_das_feridas=" + texturasDasFeridas + (ultimaNaoPronta.isEmpty() ? "" : " prontidao_ultima=" + ultimaNaoPronta);
    }

    static void globais(List<String> saida) {
        for (String g : GLOBAIS) {
            saida.add(g);
        }
        for (int i = 0; i < CharacterSmartTexture.MaskFiles.length; i++) {
            saida.add("media/textures/BloodTextures/" + CharacterSmartTexture.MaskFiles[i] + ".png");
            saida.add("media/textures/HoleTextures/" + CharacterSmartTexture.MaskFiles[i] + ".png");
        }
        for (String[] remendos : new String[][] {CharacterSmartTexture.BasicPatchesMaskFiles, CharacterSmartTexture.DenimPatchesMaskFiles,
            CharacterSmartTexture.LeatherPatchesMaskFiles}) {
            for (String r : remendos) {
                saida.add("media/textures/patches/" + r + ".png");
            }
        }
    }

    static void mascaras(List<String> saida, String pasta) {
        if (pasta == null || pasta.isBlank() || SEM_MASCARA.equalsIgnoreCase(pasta)) {
            return;
        }
        for (CharacterMask.Part parte : CharacterMask.Part.values()) {
            saida.add(pasta + "/" + parte + ".png");
        }
    }

    static String nomeDaTextura(boolean semModelo, String base, String escolha) {
        String nome = semModelo ? base : escolha;
        return nome == null || nome.isBlank() ? null : "media/textures/" + nome + ".png";
    }

    static void daRoupa(List<String> saida, ItemVisual item, boolean feminino) {
        ClothingItem roupa = item == null ? null : item.getClothingItem();
        if (roupa == null) {
            return;
        }
        String malha = roupa.getModel(feminino);
        String textura = nomeDaTextura(malha == null || malha.isBlank(), item.getBaseTexture(roupa), item.getTextureChoice(roupa));
        if (textura != null) {
            saida.add(textura);
        }
        mascaras(saida, roupa.masksFolder);
        mascaras(saida, roupa.underlayMasksFolder);
        String decal = item.getDecal(roupa);
        ClothingDecal d = decal == null || decal.isBlank() || ClothingDecals.instance == null ? null : ClothingDecals.instance.getDecal(decal);
        if (d != null && d.isValid()) {
            saida.add("media/textures/" + d.texture + ".png");
        }
    }

    static List<String> feridasDoGolpe(Object definicoes) {
        List<String> tipos = new ArrayList<>();
        Object lista = definicoes instanceof KahluaTable t ? t.rawget("list") : null;
        if (!(lista instanceof KahluaTable l)) {
            return tipos;
        }
        for (int i = 1; i <= l.len(); i++) {
            Object nome = l.rawget(i) instanceof KahluaTable d ? d.rawget("texture") : null;
            if (nome instanceof String s && !s.isBlank() && !tipos.contains(s)) {
                tipos.add(s);
            }
        }
        return tipos;
    }

    static void texturasDaRoupa(List<String> saida, List<String> escolhas, List<String> bases) {
        List<String> nomes = escolhas != null && !escolhas.isEmpty() ? escolhas : bases;
        for (int i = 0; nomes != null && i < nomes.size(); i++) {
            String nome = nomeDaTextura(false, null, nomes.get(i));
            if (nome != null && !saida.contains(nome)) {
                saida.add(nome);
            }
        }
    }

    static List<String> dasFeridasDoGolpe(Object definicoes) {
        List<String> saida = new ArrayList<>();
        for (String tipo : feridasDoGolpe(definicoes)) {
            Item item = ScriptManager.instance == null ? null : ScriptManager.instance.getItem("Base." + tipo);
            ClothingItem roupa = item == null ? null : item.getClothingItemAsset();
            if (roupa != null) {
                texturasDaRoupa(saida, roupa.textureChoices, roupa.getBaseTextures());
                mascaras(saida, roupa.masksFolder);
                mascaras(saida, roupa.underlayMasksFolder);
            }
        }
        texturasDasFeridas = saida.size();
        return saida;
    }

    static List<String> doPersonagem(HumanVisual visual, ItemVisuals itens, boolean feminino) {
        List<String> saida = new ArrayList<>();
        globais(saida);
        if (visual != null) {
            saida.add("media/textures/Body/" + visual.getSkinTexture() + ".png");
            ItemVisuals corpo = visual.getBodyVisuals();
            for (int i = 0; corpo != null && i < corpo.size(); i++) {
                daRoupa(saida, corpo.get(i), feminino);
            }
        }
        mascaras(saida, MASCARAS_DO_CORPO);
        for (int i = 0; itens != null && i < itens.size(); i++) {
            daRoupa(saida, itens.get(i), feminino);
        }
        return saida;
    }

    static Texture textura(String caminho) {
        Object achada = TEXTURAS.get(caminho);
        if (achada == null) {
            Texture t = ModelManager.instance == null ? null : Texture.getSharedTexture(caminho, ModelManager.instance.getTextureFlags());
            achada = t == null ? AUSENTE : t;
            TEXTURAS.put(caminho, achada);
            if (t == null) {
                ausentes++;
            }
        }
        return achada instanceof Texture t ? t : null;
    }

    static String primeiraNaoPronta(List<String> caminhos) {
        consultadas++;
        for (String c : caminhos) {
            Texture t = textura(c);
            if (t != null && !t.isReady()) {
                naoProntas++;
                ultimaNaoPronta = c.replace(' ', '_');
                return c;
            }
        }
        return null;
    }

    static int carregar(List<String> caminhos) {
        int n = 0;
        for (String c : caminhos) {
            if (textura(c) != null) {
                n++;
            }
        }
        return n;
    }
}
