package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.Label;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.LabelTarget;
import java.lang.classfile.instruction.LookupSwitchInstruction;
import java.lang.classfile.instruction.SwitchCase;
import java.lang.classfile.instruction.TableSwitchInstruction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characterTextures.BloodClothingType;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.scripting.ScriptBucketCollection;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;

public final class GoreSangueNaRoupaMesa {
    private static int falhas;
    private static int confrontos;
    private static Map<Integer, float[]> intensidades;

    private GoreSangueNaRoupaMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        intensidades = tabelaDoJogo();
        conferir("tabela_da_degradacao_lida_do_jogo", intensidades.keySet().equals(java.util.Set.of(2, 3, 4)), "casos=" + intensidades.keySet());
        for (int d = 0; d <= 6; d++) {
            conferir("degradacao_" + d + "_igual_ao_jogo", GoreSangueNaRoupa.roupaRecebe(d) == intensidades.containsKey(d), "");
        }
        BloodBodyPartType pe = BloodBodyPartType.Foot_L;
        BloodBodyPartType mao = BloodBodyPartType.Hand_L;
        HumanVisual pele = new HumanVisual(null);
        ItemVisual sapato = roupa("SmbMesaSapato", BloodClothingType.Shoes);
        ItemVisual meia = roupa("SmbMesaMeia", BloodClothingType.Shoes);
        ItemVisual luva = roupa("SmbMesaLuva", BloodClothingType.Hands);
        ItemVisual novo = roupa("SmbMesaSapatoNovo", BloodClothingType.Shoes);
        ItemVisual furado = roupa("SmbMesaSapatoFurado", BloodClothingType.Shoes);
        ItemVisual semScript = new ItemVisual();
        semScript.setItemType("Base.SmbMesaNaoExiste");
        conferir("script_da_roupa_pelo_jogo", sapato.getScriptItem() != null && semScript.getScriptItem() == null, "");

        confrontar("descalco_pele_limpa", pele, List.of(), pe, true);
        pele.setBlood(pe, 1.0f);
        confrontar("descalco_pele_no_maximo", pele, List.of(), pe, false);
        pele.setBlood(pe, 0.97f);
        confrontar("descalco_quase_no_maximo", pele, List.of(), pe, true);
        pele.setBlood(pe, 0.0f);
        confrontar("sapato_limpo", pele, List.of(sapato), pe, true);
        sapato.setBlood(pe, 1.0f);
        confrontar("sapato_no_maximo_pele_limpa", pele, List.of(sapato), pe, false);
        confrontar("trocou_de_sapato", pele, List.of(novo), pe, true);
        confrontar("meia_por_baixo_sapato_no_maximo", pele, List.of(meia, sapato), pe, false);
        confrontar("meia_limpa_por_cima", pele, List.of(sapato, meia), pe, true);
        furado.setBlood(pe, 1.0f);
        furado.setHole(pe);
        confrontar("sapato_furado_meia_limpa", pele, List.of(meia, furado), pe, true);
        meia.setBlood(pe, 1.0f);
        confrontar("sapato_furado_meia_no_maximo", pele, List.of(meia, furado), pe, false);
        confrontar("sapato_furado_sem_meia_pele_limpa", pele, List.of(furado), pe, true);
        sapato.setBlood(pe, 0.0f);
        confrontar("lavou_o_sapato", pele, List.of(sapato), pe, true);
        confrontar("roupa_sem_script", pele, List.of(semScript), pe, true);
        confrontar("sapato_nao_cobre_a_mao", pele, List.of(sapato), mao, true);
        luva.setBlood(mao, 1.0f);
        confrontar("luva_no_maximo", pele, List.of(sapato, luva), mao, false);
        pele.setBlood(mao, 1.0f);
        confrontar("mao_nua_no_maximo", pele, List.of(sapato), mao, false);

        conferir("confrontos_com_o_jogo", confrontos > 0, "confrontos=" + confrontos);
        falhaDaPrevisao(sapato, pe);
        if (falhas == 0) {
            System.out.println("MESA_SANGUE_NA_ROUPA_PASS " + rotulo + " confrontos=" + confrontos);
        } else {
            System.out.println("MESA_SANGUE_NA_ROUPA_FALHOU " + rotulo + " falhas=" + falhas);
            System.exit(1);
        }
    }

    static void confrontar(String nome, HumanVisual pele, List<ItemVisual> roupas, BloodBodyPartType parte, boolean esperado) {
        for (int degradacao = 1; degradacao <= 4; degradacao++) {
            boolean previsto = GoreSangueNaRoupa.muda(pele, roupas, parte, degradacao, GoreSangueNaRoupa.TIPOS_DO_JOGO);
            ItemVisual alvo = GoreSangueNaRoupa.alvo(roupas, parte, GoreSangueNaRoupa.TIPOS_DO_JOGO);
            boolean esperadoAqui = esperado && (alvo == null || GoreSangueNaRoupa.roupaRecebe(degradacao));
            conferir(nome + "_degradacao_" + degradacao + "_previsto", previsto == esperadoAqui, "previsto=" + previsto + " esperado=" + esperadoAqui);
            float[] faixa = intensidades.getOrDefault(degradacao, new float[] {0.0f});
            for (float intensidade : faixa) {
                float[] antes = ler(pele, roupas, parte);
                BloodClothingType.addBlood(parte, intensidade, pele, new ArrayList<>(roupas), false);
                float[] depois = ler(pele, roupas, parte);
                boolean mudou = !java.util.Arrays.equals(antes, depois);
                voltar(pele, roupas, parte, antes);
                confrontos++;
                boolean abaixoDoByte = alvo != null && intensidade > 0.0f && intensidade < 1.0f / 255.0f;
                boolean ok = previsto ? mudou || abaixoDoByte : !mudou;
                conferir(nome + "_degradacao_" + degradacao + "_jogo_" + intensidade, ok,
                        "previsto=" + previsto + " jogo_mudou=" + mudou + (abaixoDoByte ? " incremento_abaixo_do_byte" : ""));
            }
        }
    }

    static float[] ler(HumanVisual pele, List<ItemVisual> roupas, BloodBodyPartType parte) {
        float[] v = new float[roupas.size() + 1];
        v[0] = pele.getBlood(parte);
        for (int i = 0; i < roupas.size(); i++) {
            v[i + 1] = roupas.get(i).getBlood(parte);
        }
        return v;
    }

    static void voltar(HumanVisual pele, List<ItemVisual> roupas, BloodBodyPartType parte, float[] v) {
        pele.setBlood(parte, v[0]);
        for (int i = 0; i < roupas.size(); i++) {
            roupas.get(i).setBlood(parte, v[i + 1]);
        }
    }

    @SuppressWarnings("unchecked")
    static ItemVisual roupa(String nome, BloodClothingType tipo) throws Exception {
        Field campo = ScriptManager.class.getDeclaredField("items");
        campo.setAccessible(true);
        ScriptBucketCollection<Item> itens = (ScriptBucketCollection<Item>) campo.get(ScriptManager.instance);
        Item script = new Item();
        Field tipos = Item.class.getDeclaredField("bloodClothingType");
        tipos.setAccessible(true);
        ArrayList<BloodClothingType> lista = new ArrayList<>();
        lista.add(tipo);
        tipos.set(script, lista);
        itens.getFullTypeToScriptMap().put("Base." + nome, script);
        ItemVisual v = new ItemVisual();
        v.setItemType("Base." + nome);
        return v;
    }

    static Map<Integer, float[]> tabelaDoJogo() throws Exception {
        byte[] bytes;
        try (InputStream in = BloodClothingType.class.getClassLoader().getResourceAsStream("zombie/characterTextures/BloodClothingType.class")) {
            bytes = in.readAllBytes();
        }
        ClassModel classe = ClassFile.of().parse(bytes);
        String descritor = "(Lzombie/characterTextures/BloodBodyPartType;Lzombie/core/skinnedmodel/visual/HumanVisual;Ljava/util/ArrayList;Z)V";
        Map<Integer, float[]> tabela = new TreeMap<>();
        for (MethodModel m : classe.methods()) {
            if (!m.methodName().equalsString("addBlood") || !m.methodType().equalsString(descritor) || m.code().isEmpty()) {
                continue;
            }
            List<CodeElement> elementos = new ArrayList<>();
            m.code().get().forEach(elementos::add);
            Map<Label, Integer> posicao = new HashMap<>();
            for (int i = 0; i < elementos.size(); i++) {
                if (elementos.get(i) instanceof LabelTarget alvo) {
                    posicao.put(alvo.label(), i);
                }
            }
            for (CodeElement e : elementos) {
                List<SwitchCase> casos = e instanceof TableSwitchInstruction t ? t.cases() : e instanceof LookupSwitchInstruction l ? l.cases() : null;
                if (casos == null) {
                    continue;
                }
                for (SwitchCase caso : casos) {
                    List<Float> lidos = new ArrayList<>();
                    for (int i = posicao.get(caso.target()); i < elementos.size() && lidos.size() < 2; i++) {
                        if (elementos.get(i) instanceof ConstantInstruction c && c.constantValue() instanceof Float f) {
                            lidos.add(f);
                        }
                    }
                    if (lidos.size() == 2) {
                        tabela.put(caso.caseValue(), new float[] {lidos.get(0), lidos.get(1)});
                    }
                }
                return tabela;
            }
        }
        return tabela;
    }

    static void falhaDaPrevisao(ItemVisual sapato, BloodBodyPartType pe) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field campo = classe.getDeclaredField("theUnsafe");
        campo.setAccessible(true);
        Object unsafe = campo.get(null);
        zombie.characters.IsoZombie z = (zombie.characters.IsoZombie) classe.getMethod("allocateInstance", Class.class)
                .invoke(unsafe, zombie.characters.IsoZombie.class);
        Field visual = zombie.characters.IsoZombie.class.getDeclaredField("humanVisual");
        visual.setAccessible(true);
        visual.set(z, new HumanVisual(null));
        Field roupas = zombie.characters.IsoZombie.class.getDeclaredField("itemVisuals");
        roupas.setAccessible(true);
        zombie.core.skinnedmodel.visual.ItemVisuals lista = new zombie.core.skinnedmodel.visual.ItemVisuals();
        lista.add(sapato);
        roupas.set(z, lista);
        java.util.function.Function<ItemVisual, ArrayList<BloodClothingType>> quebra = v -> {
            throw new NullPointerException("BloodLocation invalido (mesa)");
        };
        long antes = numero(GoreSangueNaRoupa.contagem(), "sangue_na_roupa_falhas");
        boolean chama = GoreSangueNaRoupa.muda(z, pe, quebra, () -> 3);
        long depois = numero(GoreSangueNaRoupa.contagem(), "sangue_na_roupa_falhas");
        conferir("previsao_que_lanca_chama_o_addBlood_do_jogo", chama && depois == antes + 1, "muda=" + chama + " falhas " + antes + " -> " + depois);
        Field guardadas = GoreSangueNaRoupa.class.getDeclaredField("ROUPAS");
        guardadas.setAccessible(true);
        ThreadLocal<?> local = (ThreadLocal<?>) guardadas.get(null);
        conferir("previsao_que_lanca_nao_guarda_roupa", ((List<?>) local.get()).isEmpty(), "roupas_guardadas=" + ((List<?>) local.get()).size());
        long falhasAntes = numero(GoreSangueNaRoupa.contagem(), "sangue_na_roupa_falhas");
        boolean normal = GoreSangueNaRoupa.muda(z, pe, GoreSangueNaRoupa.TIPOS_DO_JOGO, () -> 3);
        boolean direto = GoreSangueNaRoupa.muda(new HumanVisual(null), List.of(sapato), pe, 3, GoreSangueNaRoupa.TIPOS_DO_JOGO);
        conferir("previsao_normal_pelo_personagem_igual_a_direta", normal == direto && ((List<?>) local.get()).isEmpty()
                && numero(GoreSangueNaRoupa.contagem(), "sangue_na_roupa_falhas") == falhasAntes, "muda=" + normal + " direta=" + direto);
    }

    static long numero(String contagem, String chave) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(^| )" + chave + "=(-?\\d+)").matcher(contagem);
        return m.find() ? Long.parseLong(m.group(2)) : -1L;
    }

    static void conferir(String nome, boolean passou, String detalhe) {
        System.out.println((passou ? "PASS " : "FALHA ") + nome + (detalhe.isEmpty() ? "" : " " + detalhe));
        if (!passou) {
            falhas++;
        }
    }
}
