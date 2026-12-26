package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimatorsBoneTransform;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.inventory.InventoryItem;
import zombie.inventory.types.Clothing;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.id.ObjectIDManager;
import zombie.network.id.ObjectIDType;
import zombie.scripting.objects.ItemBodyLocation;

public final class GoreRevisaoMesa {
    private static final String MARCA = "SMBGORE_";
    private static final String COTO = "SMBGORE_Coto_";
    private static final String CURATIVO = "Base.Bandage_Head_Blood";
    private static final String[] MEMBROS = {"bracoE", "antebracoE", "bracoD", "antebracoD", "coxaE", "canelaE", "coxaD", "canelaD"};
    private static int falhas;

    private GoreRevisaoMesa() {
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args[0];
        for (java.lang.reflect.Method m : zombie.core.random.RandStandard.class.getMethods()) {
            if ("init".equals(m.getName()) && m.getParameterCount() == 0) {
                m.invoke(zombie.core.random.RandStandard.INSTANCE);
            }
        }
        GoreChave.ligar(true);
        List<String> itens = new ArrayList<>();
        if (args.length > 1) {
            try (java.util.stream.Stream<Path> s = Files.list(Path.of(args[1]))) {
                s.map(p -> p.getFileName().toString()).filter(n -> n.startsWith(MARCA) && n.endsWith(".xml")).sorted()
                        .forEach(n -> itens.add(n.substring(0, n.length() - 4)));
            }
        } else {
            for (String chave : new TreeSet<>(GoreCorteLivre.OSSO_DA_MARCA.keySet())) {
                for (int ponto = 10; ponto <= (GorePartes.CINTURA.equals(chave) ? 40 : 90); ponto += 10) {
                    itens.add("SMBGORE_Livre_" + chave + "_parte_" + ponto);
                }
            }
            for (String plano : new TreeSet<>(GoreCabeca.PLANOS.keySet())) {
                itens.add(GoreCorteLivre.marcaDaCabeca(plano, true));
            }
            for (String corte : GoreCorte.CORTES) {
                itens.add(COTO + corte + "_parte_limpo");
                itens.add(COTO + corte + "_parte_destruido");
            }
        }
        sombra(itens);
        sombraNoDesenho();
        sombraQueVolta();
        registrarMarcas();
        mundoAntigo();
        pedacoSalvo();
        vagas();
        curativo();
        numero();
        opcoes();
        proporcao();
        roupaPresa();
        ladoDeFora();
        energia();
        celulas();
        fingindo();
        reciclado();
        revestido();
        pedacoDeCorpoAntigo();
        corpoSalvoSemCabeca();
        presaEmVida();
        avisoSemCorpo();
        System.out.println(falhas == 0 ? "MESA_REVISAO_PASS build=" + rotulo : "MESA_REVISAO_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void sombra(List<String> itens) {
        TreeSet<String> semTipo = new TreeSet<>();
        TreeSet<String> semOsso = new TreeSet<>();
        TreeSet<String> ossoErrado = new TreeSet<>();
        int vistos = 0;
        for (String item : itens) {
            if (GoreParte.itemDoNome(item.contains("_cintura_") ? item + "_limpa_1" : item) == null) {
                continue;
            }
            vistos++;
            String marca = item.substring(MARCA.length()) + (item.contains("_cintura_") ? "_limpa_1" : "");
            String curta = marca.startsWith("Livre_cintura") ? "Livre_cintura_parte" : marca;
            if (Arrays.equals(GoreSombra.tamanho(marca), GoreSombra.PADRAO)) {
                semTipo.add(curta);
            }
            String[] ossos = GoreSombra.ossos(marca);
            if (ossos == null || ossos.length == 0) {
                semOsso.add(curta);
                continue;
            }
            GoreCorteLivre.Pedido p = GoreCorteLivre.daMarca(item);
            if (p != null && p.plano() == null && p.fracao() > 0.85f && (p.osso().endsWith("Forearm") || p.osso().endsWith("Calf"))
                    && !ossos[0].equals(GoreCorteLivre.FILHO.get(p.osso()))) {
                ossoErrado.add(curta + "=" + ossos[0]);
            }
        }
        conferir("sombra_todo_item_de_pedaco_do_mod_tem_tipo_e_tamanho", vistos > 0 && semTipo.isEmpty(), "vistos=" + vistos + " faltam=" + semTipo);
        conferir("sombra_todo_item_de_pedaco_do_mod_tem_osso", vistos > 0 && semOsso.isEmpty(), "faltam=" + semOsso);
        conferir("sombra_mao_e_pe_livres_usam_o_osso_da_ponta", ossoErrado.isEmpty(), "errados=" + ossoErrado);
    }

    private static final String[] ESQUELETO = {"Bip01", "Bip01_Pelvis", "Bip01_Spine", "Bip01_Spine1", "Bip01_Neck", "Bip01_Head", "Bip01_HeadNub",
        "Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_UpperArm", "Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_L_Thigh", "Bip01_L_Calf",
        "Bip01_L_Foot", "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot"};
    private static final int[] PAIS = {-1, 0, 1, 2, 3, 4, 5, 3, 7, 8, 3, 10, 11, 1, 13, 14, 1, 16, 17};

    private static SkinningData pele() {
        HashMap<String, Integer> indices = new HashMap<>();
        List<Integer> pais = new ArrayList<>();
        List<Matrix4f> bind = new ArrayList<>();
        for (int i = 0; i < ESQUELETO.length; i++) {
            indices.put(ESQUELETO[i], i);
            pais.add(PAIS[i]);
            bind.add(new Matrix4f());
        }
        return new SkinningData(new HashMap<>(), new ArrayList<>(bind), new ArrayList<>(bind), bind, pais, indices);
    }

    private static AnimatorsBoneTransform[] sorteada(Random r) {
        AnimatorsBoneTransform[] pose = new AnimatorsBoneTransform[ESQUELETO.length];
        for (int i = 0; i < pose.length; i++) {
            pose[i] = new AnimatorsBoneTransform();
            Quaternion q = new Quaternion(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, 0.6f);
            q.normalise();
            pose[i].set(new Vector3f(0.1f + 0.3f * r.nextFloat(), 0.2f * r.nextFloat(), 0.2f * r.nextFloat()), q, new Vector3f(1.0f, 1.0f, 1.0f));
        }
        return pose;
    }

    private static Matrix4f[] matrizes(AnimatorsBoneTransform[] pose, SkinningData pele) throws Exception {
        AnimationPlayer jogador = jogador(pose, pele);
        Matrix4f[] ms = new Matrix4f[pose.length];
        for (int i = 0; i < ms.length; i++) {
            ms[i] = jogador.getModelTransformAt(i);
        }
        return ms;
    }

    private static AnimationPlayer jogador(AnimatorsBoneTransform[] pose, SkinningData pele) throws Exception {
        AnimationPlayer jogador = (AnimationPlayer) semConstrutor(AnimationPlayer.class);
        Matrix4f[] ms = new Matrix4f[pose.length];
        for (int i = 0; i < ms.length; i++) {
            ms[i] = new Matrix4f();
        }
        campo(jogador, "skinningData", pele);
        campo(jogador, "boneTransforms", pose);
        campo(jogador, "modelTransforms", ms);
        Method doJogo = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        doJogo.setAccessible(true);
        doJogo.invoke(jogador);
        return jogador;
    }

    private static void desenhar(IsoDeadBody c, AnimatorsBoneTransform[] pose, SkinningData pele) throws Exception {
        AnimationPlayer jogador = jogador(pose, pele);
        Field f = GoreCorpo.class.getDeclaredField("DONO_ANIMADO");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        ThreadLocal<Object> dono = (ThreadLocal<Object>) f.get(null);
        dono.set(c);
        try {
            GoreCorte.esconder(jogador);
        } finally {
            dono.remove();
        }
    }

    private static final String SITIOS = "sitios";

    private static float[] esperado(IsoDeadBody c, AnimatorsBoneTransform[] pose, String... pontos) throws Exception {
        if (SITIOS.equals(pontos[0])) {
            Matrix4f cabeca = matrizes(pose, pele())[Arrays.asList(ESQUELETO).indexOf("Bip01_Head")];
            float[] plano = pontos[1].isEmpty() ? null : GoreVoo3D.planoNoBind(pele(), pontos[1], false);
            float[] soma = new float[3];
            for (float[] s : GorePreFratura.sitios(false, GoreCabeca.NA_MARCA)) {
                if (plano == null || s[0] * plano[0] + s[1] * plano[1] + s[2] * plano[2] > plano[3]) {
                    org.lwjgl.util.vector.Vector4f p = zombie.core.skinnedmodel.HelperFunctions.transform(cabeca,
                            new org.lwjgl.util.vector.Vector4f(s[0], s[1], s[2], 1.0f), new org.lwjgl.util.vector.Vector4f());
                    soma[0] += p.x;
                    soma[1] += p.z;
                    soma[2]++;
                }
            }
            return GoreEmpurrao.aoMundo(soma[0] / soma[2], soma[1] / soma[2], c.getAngle());
        }
        float[][] pos = GorePose.posicoesNoModelo(pose, pele().skeletonHierarchy);
        List<String> nomes = Arrays.asList(ESQUELETO);
        float x = 0.0f;
        float z = 0.0f;
        for (String ponto : pontos) {
            String[] p = ponto.split(">");
            float[] a = pos[nomes.indexOf(p[0])];
            float[] b = p.length == 1 ? a : pos[nomes.indexOf(p[1])];
            float f = p.length == 1 ? 0.0f : Float.parseFloat(p[2]);
            x += (a[0] + (b[0] - a[0]) * f) / pontos.length;
            z += (a[2] + (b[2] - a[2]) * f) / pontos.length;
        }
        return GoreEmpurrao.aoMundo(x, z, c.getAngle());
    }

    private static void sombraNoDesenho() throws Exception {
        SkinningData pele = pele();
        Random r = new Random(5);
        String[][] casos = {{"Livre_cabeca_parte_meiaE", SITIOS, "meiaE"},
            {"Livre_antebracoE_parte_90", "Bip01_L_Hand", "Bip01_L_Forearm>Bip01_L_Hand>0.9"},
            {"Livre_canelaD_parte_90", "Bip01_R_Foot", "Bip01_R_Calf>Bip01_R_Foot>0.9"},
            {"Livre_canelaD_parte_10", "Bip01_R_Foot", "Bip01_R_Calf>Bip01_R_Foot>0.1"},
            {"Livre_coxaE_parte_50", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_L_Thigh>Bip01_L_Calf>0.5"},
            {"Livre_pescoco_parte_50", SITIOS, ""}};
        TreeMap<String, String> antes = new TreeMap<>();
        TreeMap<String, String> longe = new TreeMap<>();
        TreeMap<String, String> velha = new TreeMap<>();
        for (String[] caso : casos) {
            IsoDeadBody c = corpo(MARCA + caso[0]);
            campo(c, "table", new KahluaTableImpl(new HashMap<>()));
            campo(c, "angle", 0.7f);
            GoreSombra.doCadaver(c, null);
            if (!GoreSombra.esperando(c)) {
                antes.put(caso[0], "sem_espera");
            }
            for (int vez = 0; vez < 2; vez++) {
                AnimatorsBoneTransform[] pose = sorteada(r);
                float[] quer = esperado(c, pose, Arrays.copyOfRange(caso, 1, caso.length));
                desenhar(c, pose, pele);
                float dx = GoreSombra.x(c, 0.0f) - quer[0];
                float dy = GoreSombra.y(c, 0.0f) - quer[1];
                if (GoreSombra.esperando(c) || Math.hypot(dx, dy) > 1.0e-3 || Math.hypot(quer[0], quer[1]) < 1.0e-2) {
                    (vez == 0 ? longe : velha).put(caso[0], "erro_em_casas=" + Math.hypot(dx, dy));
                }
            }
        }
        conferir("sombra_espera_o_primeiro_desenho", antes.isEmpty(), antes.toString());
        conferir("sombra_cai_onde_o_pedaco_e_desenhado", longe.isEmpty(), longe + " " + GoreSombra.contagem());
        conferir("sombra_acompanha_a_pose_nova", velha.isEmpty(), velha.toString());
        conferir("sombra_o_encaixe_pula_quem_espera", chama("com/simbaproduz/gore/GoreEncaixe.class", "sombraEntra", "esperando") == 1, "");
        AnimatorsBoneTransform[] gravada = sorteada(r);
        IsoDeadBody comPose = corpo("SMBGORE_Livre_antebracoE_parte_90");
        campo(comPose, "table", new KahluaTableImpl(new HashMap<>()));
        campo(comPose, "angle", 0.7f);
        float[] querPose = esperado(comPose, gravada, "Bip01_L_Hand", "Bip01_L_Forearm>Bip01_L_Hand>0.9");
        float[] lugar = GoreSombra.lugar(GoreSombra.daPeca("Livre_antebracoE_parte_90"), GoreSombra.naPose(gravada, pele));
        Matrix4f[] doJogo = matrizes(gravada, pele);
        float[][] doGore = GorePose.posicoesNoModelo(gravada, pele.skeletonHierarchy);
        float erro = 0.0f;
        for (int i = 0; i < doGore.length; i++) {
            erro = Math.max(erro, Math.max(Math.abs(doGore[i][0] - doJogo[i].m03), Math.abs(doGore[i][2] - doJogo[i].m23)));
        }
        conferir("pose_gravada_lida_com_a_conta_do_proprio_jogo", erro < 1.0e-4f, "erro=" + erro);
        float[] noMundo = GoreEmpurrao.aoMundo(lugar[0], lugar[1], comPose.getAngle());
        conferir("sombra_da_pose_gravada_e_a_mesma_do_desenho", Math.hypot(noMundo[0] - querPose[0], noMundo[1] - querPose[1]) < 1.0e-4, "");
        IsoDeadBody inteiro = corpo("SMBGORE_Livre_antebracoE_corpo_90");
        campo(inteiro, "table", new KahluaTableImpl(new HashMap<>()));
        conferir("sombra_do_cadaver_nao_muda", GoreSombra.doCadaver(inteiro, null) == null && !GoreSombra.esperando(inteiro) && GoreSombra.x(inteiro, 3.0f) == 3.0f, "");
        IsoDeadBody celula = corpo();
        KahluaTableImpl dados = new KahluaTableImpl(new HashMap<>());
        dados.rawset(GorePreFratura.CHAVE_DO_PEDACO, GorePreFratura.texto("coxaD", 0, 1));
        campo(celula, "table", dados);
        conferir("sombra_do_pedaco_de_celulas_fica_como_hoje", GoreSombra.doCadaver(celula, null) != null && !GoreSombra.esperando(celula)
                && GoreSombra.x(celula, 3.0f) == 3.0f, "");
    }

    private static IsoDeadBody pedacoNoChao(String marca, Object figura) throws Exception {
        IsoDeadBody c = corpo(MARCA + marca);
        campo(c, "table", new KahluaTableImpl(new HashMap<>()));
        campo(c, "angle", 0.7f);
        campo(c, "atlasTex", figura);
        GoreSombra.doCadaver(c, null);
        return c;
    }

    private static int quadrosAteASombra(IsoDeadBody c, int teto) {
        int n = 0;
        while (n < teto && GoreSombra.esperando(c)) {
            n++;
        }
        return n;
    }

    private static double longeDe(IsoDeadBody a, IsoDeadBody b) {
        return Math.hypot(GoreSombra.x(a, 0.0f) - GoreSombra.x(b, 0.0f), GoreSombra.y(a, 0.0f) - GoreSombra.y(b, 0.0f));
    }

    private static void sombraQueVolta() throws Exception {
        SkinningData pele = pele();
        Random r = new Random(9);
        String canela = "Livre_canelaD_parte_10";
        String braco = "Livre_bracoE_parte_70";
        DeadBodyAtlas.BodyTexture figura = new DeadBodyAtlas.BodyTexture();
        IsoDeadBody primeiro = pedacoNoChao(canela, figura);
        int antes = quadrosAteASombra(primeiro, 10);
        desenhar(primeiro, sorteada(r), pele);
        IsoDeadBody origem = corpo();
        conferir("sombra_volta_o_primeiro_espera_o_desenho", antes == 10 && !GoreSombra.esperando(primeiro) && longeDe(primeiro, origem) > 1.0e-2, "quadros=" + antes);
        IsoDeadBody voltou = pedacoNoChao(canela, figura);
        int n = quadrosAteASombra(voltou, 300);
        conferir("sombra_volta_quando_a_figura_e_reaproveitada", n == 1 && longeDe(primeiro, voltou) < 1.0e-6, "quadros=" + n + " longe=" + longeDe(primeiro, voltou));
        GoreSombra.sombraDoPedaco(false);
        GoreSombra.sombraDoPedaco(true);
        double lugar = GoreSombra.x(voltou, 0.0f);
        GoreSombra.doCadaver(voltou, null);
        n = quadrosAteASombra(voltou, 300);
        conferir("sombra_volta_ao_ligar_a_opcao_de_novo", n == 1 && Math.abs(GoreSombra.x(voltou, 0.0f) - lugar) < 1.0e-6, "quadros=" + n);
        IsoDeadBody largado = pedacoNoChao(canela, new DeadBodyAtlas.BodyTexture());
        desenhar(largado, sorteada(r), pele);
        conferir("sombra_do_pedaco_com_figura_nova_vem_do_desenho", !GoreSombra.esperando(largado) && longeDe(primeiro, largado) > 1.0e-3, "longe=" + longeDe(primeiro, largado));
        IsoDeadBody tardio = pedacoNoChao(canela, figura);
        quadrosAteASombra(tardio, 300);
        conferir("sombra_de_cada_figura_fica_com_ela", longeDe(primeiro, tardio) < 1.0e-6, "longe=" + longeDe(primeiro, tardio));
        IsoDeadBody orfao = pedacoNoChao(canela, new DeadBodyAtlas.BodyTexture());
        n = quadrosAteASombra(orfao, 1000);
        conferir("sombra_a_espera_tem_fim_e_usa_a_mesma_aparencia", n == GoreSombra.ESPERA_MAXIMA && longeDe(largado, orfao) < 1.0e-6, "quadros=" + n + " longe=" + longeDe(largado, orfao));
        IsoDeadBody inedito = pedacoNoChao(braco, new DeadBodyAtlas.BodyTexture());
        n = quadrosAteASombra(inedito, 1000);
        conferir("sombra_a_espera_tem_fim_sem_aparencia_conhecida", n == GoreSombra.ESPERA_MAXIMA && longeDe(inedito, origem) == 0.0, "quadros=" + n);
        IsoDeadBody semFigura = pedacoNoChao(canela, null);
        conferir("sombra_sem_figura_segue_esperando_sem_gastar_a_conta", quadrosAteASombra(semFigura, 500) == 500, "");
        campo(semFigura, "atlasTex", figura);
        n = quadrosAteASombra(semFigura, 300);
        conferir("sombra_aparece_assim_que_a_figura_chega", n == 1 && longeDe(primeiro, semFigura) < 1.0e-6, "quadros=" + n);
        IsoDeadBody preparado = pedacoNoChao(canela, null);
        desenhar(preparado, sorteada(r), pele);
        DeadBodyAtlas.BodyTexture adiantada = new DeadBodyAtlas.BodyTexture();
        campo(preparado, "atlasTex", adiantada);
        boolean esperou = GoreSombra.esperando(preparado);
        IsoDeadBody voltouDoPreparo = pedacoNoChao(canela, adiantada);
        n = quadrosAteASombra(voltouDoPreparo, 300);
        conferir("sombra_volta_quando_a_figura_foi_feita_antes_do_corpo", !esperou && n == 1 && longeDe(preparado, voltouDoPreparo) < 1.0e-6, "quadros=" + n);
        desenhar(primeiro, sorteada(r), pele);
        IsoDeadBody depois = pedacoNoChao(canela, figura);
        quadrosAteASombra(depois, 300);
        conferir("sombra_da_figura_refeita_vale_para_quem_volta", longeDe(primeiro, depois) < 1.0e-6 && longeDe(depois, voltou) > 1.0e-3, "longe=" + longeDe(primeiro, depois));
        IsoDeadBody comPose = corpo(MARCA + canela);
        campo(comPose, "table", new KahluaTableImpl(new HashMap<>()));
        campo(comPose, "ragdollFall", true);
        DeadBodyAtlas.BodyTexture daQueda = new DeadBodyAtlas.BodyTexture();
        campo(comPose, "atlasTex", daQueda);
        GoreSombra.doCadaver(comPose, null);
        desenhar(comPose, sorteada(r), pele);
        IsoDeadBody semQueda = pedacoNoChao(canela, daQueda);
        conferir("sombra_de_quem_caiu_solto_nao_vai_para_a_figura", GoreSombra.esperando(semQueda) && GoreSombra.esperando(semQueda), "");
    }

    private static void pedacoSalvo() throws Exception {
        GoreFixoNaPecaMesa.registrar(CURATIVO, "Bip01_Head");
        TreeMap<String, String> erros = new TreeMap<>();
        String livre = GoreCorte.marcaNoCadaver("cotovelo_E", true);
        registrarMarcas();
        for (String deBaixo : new String[] {COTO + "punho_E_corpo_limpo", "SMBGORE_Livre_antebracoE_corpo_90"}) {
            IsoDeadBody c = corpo(deBaixo, COTO + "cotovelo_E_corpo_limpo", COTO + "cotovelo_E_parte_limpo", COTO + "joelho_E_corpo_limpo", livre);
            c.getHumanVisual().getBodyVisuals().add(GoreFixoNaPecaMesa.visual(CURATIVO));
            GoreCorte.tirarHerdadasDoPedacoAntigo(c.getHumanVisual());
            GoreCorte.fixosDoPedacoSalvo(c);
            List<String> ficou = marcas(c.getHumanVisual());
            if (ficou.size() != 3 || !ficou.containsAll(List.of("SMBGORE_Livre_antebracoE_corpo_90", COTO + "cotovelo_E_parte_limpo", livre))
                    || GoreCorteLivre.pedidosDoVisual(c.getHumanVisual()).size() != 2) {
                erros.put(deBaixo, marcas(c.getHumanVisual()).toString());
            }
        }
        IsoDeadBody cabeca = corpo("SMBGORE_Livre_pescoco_parte_50");
        cabeca.getHumanVisual().getBodyVisuals().add(GoreFixoNaPecaMesa.visual(CURATIVO));
        GoreCorte.fixosDoPedacoSalvo(cabeca);
        conferir("pedaco_salvo_guarda_o_corte_de_baixo_e_perde_o_arco", erros.isEmpty(), erros.toString());
        conferir("cabeca_salva_fica_com_o_curativo_dela", GoreFixoNaPecaMesa.tipos(cabeca.getHumanVisual()).contains(CURATIVO), "");
        conferir("carga_do_pedaco_passa_pela_regra", chama("com/simbaproduz/gore/runtime/GoreSemSaque.class", "carregou", "fixosDoPedacoSalvo") == 1, "");
    }

    @SuppressWarnings("unchecked")
    private static void registrarMarcas() throws Exception {
        if (zombie.core.skinnedmodel.population.OutfitManager.instance != null) {
            return;
        }
        java.util.Hashtable<String, Object> entradas = new java.util.Hashtable<>();
        zombie.core.skinnedmodel.population.OutfitManager.instance = (zombie.core.skinnedmodel.population.OutfitManager) semConstrutor(
                zombie.core.skinnedmodel.population.OutfitManager.class);
        campo(zombie.core.skinnedmodel.population.OutfitManager.instance, "cachedClothingItems", entradas);
        zombie.FileGuidTable guias = new zombie.FileGuidTable();
        for (String corte : GoreCorte.CORTES) {
            zombie.FileGuidPair par = new zombie.FileGuidPair();
            par.guid = GoreCorte.marcaNoCadaver(corte, false);
            par.path = "mesa/" + par.guid + ".xml";
            guias.files.add(par);
        }
        guias.loaded();
        campo(zombie.ZomboidFileSystem.instance, "fileGuidTable", guias);
        for (String corte : GoreCorte.CORTES) {
            String nome = GoreCorte.marcaNoCadaver(corte, false);
            GoreFixoNaPecaMesa.registrar("SMBGORE." + nome, "");
            zombie.scripting.objects.Item script = zombie.scripting.ScriptManager.instance.getItem("SMBGORE." + nome);
            campo(script, "clothingItem", nome);
            campo(script, "moduleDotType", "SMBGORE." + nome);
            zombie.core.skinnedmodel.population.ClothingItem roupa = script.getClothingItemAsset();
            roupa.mame = nome;
            roupa.guid = nome;
            encher(roupa);
            Object entrada = semConstrutor(Class.forName("zombie.core.skinnedmodel.population.OutfitManager$ClothingItemEntry"));
            campo(entrada, "item", roupa);
            entradas.put(nome, entrada);
            Field f = zombie.scripting.ScriptManager.class.getDeclaredField("clothingToItemMap");
            f.setAccessible(true);
            ((Map<String, String>) f.get(zombie.scripting.ScriptManager.instance)).put(nome, "SMBGORE." + nome);
        }
    }

    private static void encher(zombie.core.skinnedmodel.population.ClothingItem roupa) throws Exception {
        for (Field f : zombie.core.skinnedmodel.population.ClothingItem.class.getDeclaredFields()) {
            f.setAccessible(true);
            if (ArrayList.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.get(roupa) == null) {
                f.set(roupa, new ArrayList<>());
            }
        }
        campo(prontidao(roupa), "currentState", zombie.asset.Asset.State.READY);
    }

    private static void revestido() throws Exception {
        TreeMap<String, String> erros = new TreeMap<>();
        for (String corte : new String[] {"SMBGORE_Livre_bracoE_corpo_50", "SMBGORE_Livre_antebracoD_corpo_90", "SMBGORE_Livre_cabeca_corpo_mandibula",
            GoreCorteLivre.marcaDaCabeca("calota", false), COTO + "joelho_E_corpo_limpo"}) {
            IsoZombie z = vestivel(corte);
            GoreVivo.vestindo(z);
            z.dressInPersistentOutfitID(0);
            boolean limpou = z.getHumanVisual().getBodyVisuals().isEmpty();
            ItemVisual chapeu = GoreFixoNaPecaMesa.visual("Base.MesaChapeu");
            z.getItemVisuals().add(chapeu);
            GoreVivo.vestido(z);
            boolean tiraChapeu = GoreCorteLivre.marcaDaCabeca("calota", false).equals(corte);
            if (!limpou || !marcas(z.getHumanVisual()).equals(List.of(corte)) || z.getItemVisuals().contains(chapeu) == tiraChapeu || !GoreVivo.estado(z).startsWith(corte)) {
                erros.put(corte, "limpou=" + limpou + " marcas=" + marcas(z.getHumanVisual()) + " roupas=" + z.getItemVisuals().size() + " estado=" + GoreVivo.estado(z));
            }
        }
        conferir("o_metodo_do_jogo_veste_e_a_marca_fica", erros.isEmpty(), erros.toString());
        IsoZombie semCorte = vestivel();
        GoreVivo.vestindo(semCorte);
        semCorte.dressInPersistentOutfitID(0);
        GoreVivo.vestido(semCorte);
        conferir("zumbi_sem_corte_veste_como_hoje", marcas(semCorte.getHumanVisual()).isEmpty(), "");
        IsoZombie velho = vestivel("SMBGORE_Livre_bracoE_corpo_50");
        GoreVivo.vestindo(velho);
        GoreIdentidade.esquecerTudo(velho);
        velho.getHumanVisual().clear();
        GoreVivo.vestindo(velho);
        velho.dressInPersistentOutfitID(0);
        GoreVivo.vestido(velho);
        conferir("zumbi_reciclado_nao_recebe_a_marca_do_anterior", marcas(velho.getHumanVisual()).isEmpty(), marcas(velho.getHumanVisual()).toString());
        GameClient.client = true;
        IsoZombie doCliente = vestivel("SMBGORE_Livre_bracoE_corpo_50");
        GoreVivo.vestindo(doCliente);
        doCliente.dressInPersistentOutfitID(0);
        GoreVivo.vestido(doCliente);
        GameClient.client = false;
        conferir("no_cliente_o_caminho_continua_o_de_hoje", marcas(doCliente.getHumanVisual()).isEmpty(), "");
        GameServer.server = true;
        IsoZombie morrendo = vestivel("SMBGORE_Livre_bracoE_corpo_50", GoreCorteLivre.marcaDaCabeca("calota", false));
        GoreVivo.vestindo(morrendo);
        morrendo.dressInPersistentOutfitID(0);
        GoreVivo.vestido(morrendo);
        GameServer.server = false;
        conferir("no_servidor_o_corte_que_mata_atravessa_a_roupa_da_morte", marcas(morrendo.getHumanVisual()).size() == 2, marcas(morrendo.getHumanVisual()).toString());
        conferir("o_encaixe_guarda_antes_e_repoe_depois", chama("com/simbaproduz/gore/GorePatchVestida.class", "entrar", "vestindo") == 1
                && chama("com/simbaproduz/gore/GoreEncaixe.class", "vestida", "vestido") == 2, "");
    }

    private static IsoZombie vestivel(String... marcas) throws Exception {
        GoreFixoNaPecaMesa.registrar("Base.MesaChapeu", "");
        campo(GoreFixoNaPecaMesa.visual("Base.MesaChapeu").getScriptItem(), "bodyLocation", lugarDaRoupa("base:hat"));
        IsoZombie z = zumbi(marcas);
        campo(z, "itemVisuals", new zombie.core.skinnedmodel.visual.ItemVisuals());
        campo(z, "canWalk", true);
        return z;
    }

    private static void pedacoDeCorpoAntigo() throws Exception {
        TreeMap<String, String> erros = new TreeMap<>();
        for (String[] par : new String[][] {{"punho_E", "cotovelo_E"}, {"punho_D", "cotovelo_D"}, {"tornozelo_E", "joelho_E"}, {"tornozelo_D", "joelho_D"}}) {
            for (String estado : new String[] {"limpo", "destruido"}) {
                String coto = COTO + par[0] + "_corpo_" + estado;
                String parte = GoreCorte.marcaNoCadaver(par[1], true);
                IsoDeadBody corpo = corpo(coto, GoreCorte.marcaNoCadaver(par[1], false));
                IsoDeadBody pedaco = corpo(coto, GoreCorte.marcaNoCadaver(par[1], false));
                GoreCorte.tirarMarcasDoCadaver(pedaco.getHumanVisual(), parte);
                adicionar(pedaco, parte);
                List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(pedaco.getHumanVisual());
                if (!marcas(pedaco.getHumanVisual()).equals(List.of(GoreCorte.marcaNoCadaver(par[0], false), parte)) || desenho.size() != 2
                        || !desenho.contains(GoreCorte.LIVRE_NO_CADAVER.get(par[0])) || !marcas(corpo.getHumanVisual()).contains(coto)) {
                    erros.put(coto, marcas(pedaco.getHumanVisual()) + " desenho=" + desenho);
                }
            }
        }
        conferir("pedaco_de_corpo_antigo_desenha_o_corte_de_baixo_sem_toco_velho", erros.isEmpty(), erros.toString());
    }

    private static void adicionar(IsoDeadBody c, String nome) {
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(nome);
        c.getHumanVisual().getBodyVisuals().add(v);
        GoreCorteLivre.esquecer(c.getHumanVisual());
    }

    private static void corpoSalvoSemCabeca() throws Exception {
        GoreFixoNaPecaMesa.registrar(CURATIVO, "Bip01_Head");
        TreeMap<String, String> erros = new TreeMap<>();
        String[] matam = {GoreCorte.marcaNoCadaver("pescoco", false), COTO + "pescoco_corpo_limpo", GoreCorteLivre.marcaDaCabeca("calota", false)};
        for (String marca : matam) {
            IsoDeadBody c = salvo(marca);
            GoreSemSaque.carregou(c);
            if (GoreSemSaque.falsoMorto(true, c) || GoreSemSaque.reanimar(5.0f, c) >= 0.0f || campoLogico(c, "fakeDead") || c.getReanimateTime() > 0.0f
                    || GoreFixoNaPecaMesa.tipos(c.getHumanVisual()).contains(CURATIVO)) {
                erros.put(marca, "finge=" + campoLogico(c, "fakeDead") + " hora=" + c.getReanimateTime() + " visuais=" + GoreFixoNaPecaMesa.tipos(c.getHumanVisual()));
            }
        }
        conferir("corpo_sem_cabeca_nao_finge_nao_levanta_e_perde_o_arco", erros.isEmpty(), erros.toString());
        IsoDeadBody comCabeca = salvo("SMBGORE_Livre_canelaE_corpo_10");
        GoreSemSaque.carregou(comCabeca);
        conferir("corpo_com_cabeca_continua_podendo_fingir", GoreSemSaque.falsoMorto(true, comCabeca) && GoreSemSaque.reanimar(5.0f, comCabeca) == 5.0f
                && campoLogico(comCabeca, "fakeDead") && GoreFixoNaPecaMesa.tipos(comCabeca.getHumanVisual()).contains(CURATIVO), "");
        IsoDeadBody copia = salvo(matam[0]);
        GoreSemSaque.COPIANDO.set(Boolean.TRUE);
        GoreSemSaque.carregou(copia);
        GoreSemSaque.COPIANDO.remove();
        conferir("a_copia_que_vira_pedaco_nao_e_limpa", GoreFixoNaPecaMesa.tipos(copia.getHumanVisual()).contains(CURATIVO)
                && ordem("com/simbaproduz/gore/runtime/GoreCorte.class", "soltarDoCadaver", "set", "load", "remove", "tirarMarcasDoCadaver"), "");
    }

    private static IsoDeadBody salvo(String marca) throws Exception {
        IsoDeadBody c = corpo(marca);
        campo(c, "table", new KahluaTableImpl(new HashMap<>()));
        campo(c, "fakeDead", true);
        campo(c, "reanimateTime", 5.0f);
        c.getHumanVisual().getBodyVisuals().add(GoreFixoNaPecaMesa.visual(CURATIVO));
        return c;
    }

    private static boolean campoLogico(IsoDeadBody c, String nome) throws Exception {
        Field f = IsoDeadBody.class.getDeclaredField(nome);
        f.setAccessible(true);
        return f.getBoolean(c);
    }

    private static boolean ordem(String recurso, String metodo, String... alvos) throws Exception {
        int i = 0;
        try (InputStream in = GoreRevisaoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            for (MethodModel m : ClassFile.of().parse(in.readAllBytes()).methods()) {
                if (m.methodName().equalsString(metodo) && m.code().isPresent()) {
                    for (CodeElement e : m.code().get()) {
                        i += e instanceof InvokeInstruction c && i < alvos.length && c.name().equalsString(alvos[i]) ? 1 : 0;
                    }
                }
            }
        }
        return i == alvos.length;
    }

    private static void presaEmVida() throws Exception {
        String tipo = "Base.Vambrace_BodyArmour_Right";
        GoreFixoNaPecaMesa.registrar(tipo, "Bip01_R_Forearm");
        encher(GoreFixoNaPecaMesa.visual(tipo).getClothingItem());
        campo(GoreFixoNaPecaMesa.visual(tipo).getScriptItem(), "bodyLocation", lugarDaRoupa("base:forearm_right"));
        TreeMap<String, String> erros = new TreeMap<>();
        Object[][] casos = {{"Bip01_R_Forearm", 0.9f, "punho_D", false}, {"Bip01_R_Forearm", 0.1f, "punho_D", true}, {"Bip01_R_UpperArm", 0.5f, "cotovelo_D", true},
            {"Bip01_L_Forearm", 0.1f, "punho_E", false}, {"Bip01_R_Calf", 0.5f, "tornozelo_D", false}};
        GameServer.server = true;
        try {
            for (Object[] caso : casos) {
                IsoZombie z = vestivel();
                ItemVisual v = GoreFixoNaPecaMesa.visual(tipo);
                z.getItemVisuals().add(v);
                GoreCorteLivre.Pedido corte = new GoreCorteLivre.Pedido((String) caso[0], (Float) caso[1], true);
                GoreCorte.Roupas roupas = GoreCorte.levarRoupas(z, GoreCorte.ROUPAS.get((String) caso[2]), true, false);
                GoreCorte.tirarRoupasPresas(z, roupas, corte);
                IsoDeadBody parte = corpo();
                campo(parte, "table", new KahluaTableImpl(new HashMap<>()));
                campo(parte, "wornItems", new WornItems(new BodyLocationGroup("SMBMesaRevisao")));
                campo(parte, "attachedItems", new zombie.characters.AttachedItems.AttachedItems(new zombie.characters.AttachedItems.AttachedLocationGroup("SMBMesaRevisao")));
                GoreCorte.vestirParte(parte, roupas, corte);
                boolean vai = (Boolean) caso[3];
                long naPeca = GoreFixoNaPecaMesa.tipos(parte.getHumanVisual()).stream().filter(tipo::equals).count();
                if (naPeca != (vai ? 1 : 0) || z.getItemVisuals().contains(v) == vai || roupas.visuais().size() != (vai ? 1 : 0)) {
                    erros.put(caso[0] + "@" + caso[1], "na_peca=" + naPeca + " no_zumbi=" + z.getItemVisuals().contains(v) + " no_tronco=" + roupas.visuais().size());
                }
            }
        } finally {
            GameServer.server = false;
        }
        conferir("em_vida_a_presa_ao_osso_vai_com_a_peca_ou_fica_nunca_as_duas", erros.isEmpty(), erros.toString());
        conferir("em_vida_o_corte_chama_a_regra", ordem("com/simbaproduz/gore/runtime/GoreCorte.class", "soltarParteLivre", "levarRoupas", "entregarAoTronco", "levarRoupas",
                "tirarRoupasPresas", "vestirParte", "entregarAoTronco"), "");
    }

    private static void proporcao() throws Exception {
        int[] cabeca = new int[2];
        int[] nada = new int[2];
        for (int desligado = 0; desligado < 2; desligado++) {
            opcao("membros", desligado == 0);
            for (long s = 1; s <= 9000; s++) {
                String corte = GoreCorteCadaver.decidirCorte(corpo(), s);
                nada[desligado] += corte == null ? 1 : 0;
                cabeca[desligado] += corte != null && (corte.startsWith("cabeca") || corte.equals("pescoco")) ? 1 : 0;
            }
        }
        opcao("membros", true);
        conferir("com_membros_desligados_a_cabeca_sai_na_mesma_proporcao", cabeca[0] == cabeca[1] && nada[0] == 0 && nada[1] == 9000 - cabeca[1] && Math.abs(cabeca[0] - 1000) < 150,
                "cabecas_em_9000=" + cabeca[0] + "/" + cabeca[1] + " sem_corte=" + nada[0] + "/" + nada[1]);
    }

    private static void avisoSemCorpo() throws Exception {
        long antes = avisos();
        GameClient.client = true;
        try {
            for (String corte : new String[] {"", "cotovelo_E"}) {
                KahluaTableImpl t = new KahluaTableImpl(new HashMap<>());
                t.rawset("id", 12345.0);
                t.rawset("corte", corte);
                t.rawset("s", "7");
                GoreCorteCadaver.noCliente(t);
            }
        } finally {
            GameClient.client = false;
        }
        conferir("aviso_sem_corpo_conta_so_o_que_traz_corte", avisos() - antes == 1, "contou=" + (avisos() - antes));
    }

    private static long avisos() {
        String s = GoreCorteCadaver.contagem();
        String chave = "cadaver_aviso_sem_corpo=";
        return Long.parseLong(s.substring(s.indexOf(chave) + chave.length()).split(" ")[0]);
    }

    private static void numero() throws Exception {
        TreeMap<Integer, String> erros = new TreeMap<>();
        for (int id : new int[] {0, 1, 32767, -2, -5, -32768}) {
            KahluaTableImpl t = new KahluaTableImpl(new HashMap<>());
            t.rawset("id", (double) id);
            if (!Integer.valueOf(id).equals(GoreCadaver.numero(t))) {
                erros.put(id, "recusado");
            }
        }
        for (int id : new int[] {-1, 32768, -32769}) {
            KahluaTableImpl t = new KahluaTableImpl(new HashMap<>());
            t.rawset("id", (double) id);
            if (GoreCadaver.numero(t) != null) {
                erros.put(id, "aceito");
            }
        }
        conferir("numero_do_cadaver_aceita_a_faixa_do_jogo_menos_um_negativo", erros.isEmpty() && GoreCadaver.numero(new KahluaTableImpl(new HashMap<>())) == null, erros.toString());
        String achado = "";
        for (long contador : new long[] {32766L, 40000L, 65000L}) {
            Field ultimo = ObjectIDType.class.getDeclaredField("lastId");
            ultimo.setAccessible(true);
            ultimo.setLong(ObjectIDType.DeadBody, contador);
            IsoDeadBody c = corpo();
            campo(c, "id", ObjectIDManager.createObjectID(ObjectIDType.DeadBody));
            ObjectIDManager.getInstance().addObject(c);
            long id = c.getObjectID().getObjectID();
            achado += GoreCadaver.achar(id) == c && id == (short) (contador + 1) ? "" : contador + "=" + id + " ";
        }
        conferir("cadaver_e_achado_pelo_numero_depois_da_volta", achado.isEmpty() && GoreCadaver.achar(-1L) == null, "nao_achados=" + achado);
        String base = "com/simbaproduz/gore/runtime/";
        conferir("numero_lido_pela_mesma_funcao_nos_quatro_lugares", chama(base + "GoreCorteCadaver.class", "noServidor", "numero") >= 1
                && chama(base + "GoreCorteCadaver.class", "noCliente", "numero") >= 1 && chama(base + "GoreManchas.class", "pocasDoCliente", "numero") >= 1
                && chama(base + "GorePoseViva.class", "doCliente", "numero") >= 1, "");
    }

    private static void opcao(String nome, boolean valor) throws Exception {
        Field f = GoreOpcoes.class.getDeclaredField(nome);
        f.setAccessible(true);
        f.setBoolean(null, valor);
    }

    private static void opcoes() throws Exception {
        TreeMap<String, TreeSet<String>> saiu = new TreeMap<>();
        for (String desligada : new String[] {"-", "decapitacao", "membros"}) {
            if (!"-".equals(desligada)) {
                opcao(desligada, false);
            }
            TreeSet<String> cortes = new TreeSet<>();
            for (long s = 1; s < 4000; s++) {
                String corte = GoreCorteCadaver.decidirCorte(corpo(), s);
                if (corte != null) {
                    cortes.add(corte.startsWith("cabeca") || "pescoco".equals(corte) ? "cabeca" : corte);
                }
            }
            saiu.put(desligada, cortes);
            if (!"-".equals(desligada)) {
                opcao(desligada, true);
            }
        }
        conferir("opcao_ligada_corta_os_nove", saiu.get("-").size() == 9, saiu.get("-").toString());
        conferir("opcao_decapitacao_desligada_guarda_a_cabeca", !saiu.get("decapitacao").contains("cabeca") && saiu.get("decapitacao").size() == 8, saiu.get("decapitacao").toString());
        conferir("opcao_membros_desligada_guarda_os_membros", saiu.get("membros").equals(new TreeSet<>(List.of("cabeca"))), saiu.get("membros").toString());
    }

    private static ItemBodyLocation lugarDaRoupa(String nome) throws Exception {
        for (Field f : ItemBodyLocation.class.getFields()) {
            if (f.getType() == ItemBodyLocation.class && f.get(null) != null && nome.equals(f.get(null).toString())) {
                return (ItemBodyLocation) f.get(null);
            }
        }
        throw new IllegalStateException(nome);
    }

    private static Object prontidao(Object roupa) throws Exception {
        Field f = zombie.asset.Asset.class.getDeclaredField("priv");
        f.setAccessible(true);
        return f.get(roupa);
    }

    private static void roupaPresa() throws Exception {
        TreeMap<String, String> doJogo = new TreeMap<>();
        try (java.util.stream.Stream<Path> s = Files.list(GoreFixoNaPecaMesa.pastaDasRoupas())) {
            for (Path xml : s.filter(p -> p.toString().endsWith(".xml")).toList()) {
                String osso = GoreFixoNaPecaMesa.osso(xml);
                String texto = Files.readString(xml, java.nio.charset.StandardCharsets.ISO_8859_1);
                if (!osso.isEmpty() && !texto.matches("(?s).*<m_Static>\\s*true.*") && !texto.contains("<m_HatCategory>")) {
                    doJogo.put(xml.getFileName().toString().replace(".xml", ""), osso);
                }
            }
        }
        conferir("roupa_do_jogo_presa_a_osso_sem_ser_estatica", doJogo.containsKey("Vambrace_BodyArmour_Right") && "null".equals(doJogo.get("Gaiter_Left")), doJogo.toString());
        TreeMap<String, String> erros = new TreeMap<>();
        ItemBodyLocation doBraco = lugarDaRoupa("base:forearm_right");
        ItemBodyLocation daCanela = lugarDaRoupa("base:gaiter_left");
        for (Map.Entry<String, String> e : doJogo.entrySet()) {
            String tipo = "Base." + e.getKey();
            GoreFixoNaPecaMesa.registrar(tipo, e.getValue());
            boolean caneleira = "null".equals(e.getValue());
            for (String corte : GoreCorte.CORTES) {
                IsoDeadBody c = corpo();
                BodyLocationGroup grupo = new BodyLocationGroup("SMBMesaRevisao");
                grupo.getOrCreateLocation(doBraco);
                grupo.getOrCreateLocation(daCanela);
                WornItems vestidos = new WornItems(grupo);
                InventoryItem item = (InventoryItem) semConstrutor(Clothing.class);
                ItemVisual vista = GoreFixoNaPecaMesa.visual(tipo);
                campo(item, "visual", vista);
                campo(item, "scriptItem", vista.getScriptItem());
                campo(vista.getScriptItem(), "itemTags", new java.util.HashSet<>());
                for (Field f : zombie.core.skinnedmodel.population.ClothingItem.class.getDeclaredFields()) {
                    f.setAccessible(true);
                    if (ArrayList.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.get(vista.getClothingItem()) == null) {
                        f.set(vista.getClothingItem(), new ArrayList<>());
                    }
                }
                campo(prontidao(vista.getClothingItem()), "currentState", zombie.asset.Asset.State.READY);
                vestidos.setItem(caneleira ? daCanela : doBraco, item);
                campo(c, "wornItems", vestidos);
                IsoDeadBody parte = corpo();
                campo(parte, "wornItems", new WornItems(grupo));
                campo(parte, "attachedItems", new zombie.characters.AttachedItems.AttachedItems(new zombie.characters.AttachedItems.AttachedLocationGroup("SMBMesaRevisao")));
                campo(parte, "table", new KahluaTableImpl(new HashMap<>()));
                GoreCorte.Roupas roupas = GoreCorte.levarRoupasDoCadaver(c, GoreCorte.ROUPAS.getOrDefault(corte, java.util.Set.of()), true, true);
                GoreCorte.vestirParte(parte, roupas, new GoreCorteLivre.Pedido(GoreCorte.RAMO.get(corte), 0.5f, true));
                boolean naPeca = GoreFixoNaPecaMesa.tipos(parte.getHumanVisual()).contains(tipo);
                boolean noCorpo = !vestidos.isEmpty();
                boolean leva = caneleira ? corte.equals("tornozelo_E") || corte.equals("joelho_E") : corte.equals("cotovelo_D");
                boolean querNaPeca = caneleira ? !leva : leva;
                if (naPeca != querNaPeca || noCorpo == leva) {
                    erros.put(e.getKey() + "@" + corte, "na_peca=" + naPeca + " no_corpo=" + noCorpo + " copias=" + roupas.copias().stream().map(v -> v.getItemType() + "/" + v.getClothingItemName()).toList());
                }
            }
        }
        conferir("roupa_presa_a_osso_vai_so_com_o_osso_e_a_caneleira_fica_como_hoje", erros.isEmpty(), "erros=" + erros);
        GoreCorteLivre.Pedido mao = new GoreCorteLivre.Pedido("Bip01_R_Forearm", 0.9f, true);
        GoreCorteLivre.Pedido antebraco = new GoreCorteLivre.Pedido("Bip01_R_Forearm", 0.1f, true);
        conferir("em_vida_a_mao_nao_leva_a_do_antebraco", !GoreCorte.fixoVaiComAPeca("Bip01_R_Forearm", mao) && GoreCorte.fixoVaiComAPeca("Bip01_R_Hand", mao)
                && GoreCorte.fixoVaiComAPeca("Bip01_R_Forearm", antebraco), "");
    }

    private static void ladoDeFora() {
        int i = GoreCorteLivre.VERTICE_CORPO.indexOf("smbVista = ");
        String linha = GoreCorteLivre.VERTICE_CORPO.substring(i, GoreCorteLivre.VERTICE_CORPO.indexOf(";", i));
        conferir("lado_de_fora_sai_so_da_camera", linha.contains("determinant(mat3(ModelViewProjection))") && !linha.contains("boneEffect"), linha);
    }

    private static void energia() {
        float forte = GoreEmpurrao.energia(20.0f, "Axe", false);
        float comum = GoreEmpurrao.energia(2.0f, "Axe", false);
        KahluaTableImpl t = new KahluaTableImpl(new HashMap<>());
        t.rawset("o", GoreEmpurrao.CANDIDATOS.iterator().next());
        t.rawset("dx", 1.0);
        t.rawset("dy", 0.0);
        t.rawset("e", 12.0);
        GoreCorteCadaver.Empurrao lido = GoreCorteCadaver.lerEmpurrao(t);
        conferir("arma_forte_tem_teto_no_envio_e_na_leitura", forte == 10.0f && Math.abs(comum - 2.25f) < 1.0e-4f && lido != null && lido.energia() == 10.0f,
                "envio=" + forte + " comum=" + comum + " leitura=" + lido);
    }

    private static void celulas() throws Exception {
        IsoDeadBody celula = corpo();
        KahluaTableImpl dados = new KahluaTableImpl(new HashMap<>());
        dados.rawset(GorePreFratura.CHAVE_DO_PEDACO, GorePreFratura.texto("coxaD", 0, 1));
        campo(celula, "table", dados);
        IsoDeadBody cadaver = corpo();
        List<GoreCorteLivre.Pedido> doCorpo = List.of(new GoreCorteLivre.Pedido("Bip01_L_UpperArm", 0.5f));
        ModelInstance toco = peca("SMBGORE_Livre_bracoE_corpo_50");
        conferir("fragmento_de_carne_nao_desenha_toco", GorePeca.tocoEscondido(toco, doCorpo, celula) && GorePeca.tocoEscondido(peca(COTO + "punho_E_corpo_limpo"), doCorpo, celula)
                && !GorePeca.tocoEscondido(toco, doCorpo, cadaver) && !GorePeca.tocoEscondido(null, doCorpo, celula), "");
        TreeSet<String> sobram = new TreeSet<>();
        for (String nome : new String[] {"SMBGORE_Livre_tampa_da_cintura", "SMBGORE_Livre_tripa_novelo_curta_1f_1", COTO + "cotovelo_E_corpo_pendurado", "SMBGORE_Livre_cintura_corpo_30_limpa_1"}) {
            if (!GorePeca.tocoEscondido(peca(nome), doCorpo, celula) || GorePeca.tocoEscondido(peca(nome), doCorpo, cadaver)) {
                sobram.add(nome);
            }
        }
        conferir("fragmento_de_carne_nao_leva_tampa_tripa_nem_anel", sobram.isEmpty() && !GorePeca.tocoEscondido(peca("Shirt_Denim"), doCorpo, celula), sobram.toString());
        conferir("fragmento_nao_cria_peca_com_marca", chama("com/simbaproduz/gore/runtime/GoreCorte.class", "soltarPedaco", "addBodyVisualFromClothingItemName") == 0
                && chama("com/simbaproduz/gore/runtime/GoreCorte.class", "soltarPedaco", "colocar") == 0, "");
        String base = "com/simbaproduz/gore/runtime/";
        conferir("os_dois_desenhos_usam_a_regra_do_toco", chama(base + "GoreCorteLivre.class", "desenhar", "tocoEscondido") == 1
                && conta(base + "GoreCamada3D.class", "tocoEscondido") == 1, "");
    }

    private static void fingindo() throws Exception {
        String base = "com/simbaproduz/gore/runtime/GoreCorteCadaver.class";
        conferir("sem_cabeca_nao_finge_nem_levanta", chama(base, "semFingir", "isFakeDead") == 1 && chama(base, "semFingir", "setFakeDead") == 1
                && chama(base, "semFingir", "setReanimateTime") == 1 && chama(base, "semFingir", "ficaComoEsta") == 1, "");
        conferir("corte_chama_a_regra_do_fingimento", chama(base, "cortar", "semFingir") == 2 && chama(base, "cortar", "setCrawling") == 1, "");
    }

    @SuppressWarnings("unchecked")
    private static Map<IsoZombie, Object> memoria(String nome) throws Exception {
        Field f = GoreVivo.class.getDeclaredField(nome);
        f.setAccessible(true);
        return (Map<IsoZombie, Object>) f.get(null);
    }

    private static void reciclado() throws Exception {
        IsoZombie a = zumbi();
        IsoZombie b = zumbi();
        for (IsoZombie z : List.of(a, b)) {
            memoria("PEDIDOS").put(z, new long[] {1L, 2L});
            memoria("ULTIMO").put(z, "");
        }
        GoreIdentidade.esquecerTudo(a);
        conferir("zumbi_reciclado_pede_de_novo_e_o_outro_nao", !memoria("PEDIDOS").containsKey(a) && !memoria("ULTIMO").containsKey(a)
                && memoria("PEDIDOS").containsKey(b) && memoria("ULTIMO").containsKey(b), GoreIdentidade.contagem());
    }

    private static void mundoAntigo() throws Exception {
        List<String> cortes = new ArrayList<>();
        for (String m : MEMBROS) {
            for (int ponto : new int[] {10, 50, 90}) {
                cortes.add("SMBGORE_Livre_" + m + "_corpo_" + ponto);
            }
        }
        cortes.add(GoreCorteLivre.marcaDaCintura(0.3f, false, GoreCorteLivre.BORDA_LIMPA, 1L));
        cortes.add(GoreCorte.marcaNoCadaver("pescoco", false));
        int casos = 0;
        for (boolean vivo : new boolean[] {false, true}) {
            TreeSet<String> soltos = new TreeSet<>();
            TreeSet<String> voltam = new TreeSet<>();
            for (String antigo : GoreCorte.CORTES) {
                GoreCorteLivre.Pedido igual = GoreCorte.LIVRE_NO_CADAVER.get(antigo);
                for (String estado : new String[] {"limpo", "destruido"}) {
                    String coto = COTO + antigo + "_corpo_" + estado;
                    for (String novo : cortes) {
                        String daParte = novo.replace("_corpo_", "_parte_");
                        if (!GoreCorteLivre.abaixoDaParte(igual, GoreCorteLivre.daMarca(daParte))) {
                            continue;
                        }
                        casos++;
                        HumanVisual visual = vivo ? zumbi(coto, novo).getHumanVisual() : corpo(coto, novo).getHumanVisual();
                        String caso = antigo + "<" + novo.substring("SMBGORE_Livre_".length()).replace("_corpo_", "");
                        if (!GorePeca.tocoSuperado(peca(coto), GoreCorteLivre.pedidosDoVisual(visual))) {
                            soltos.add(caso);
                        }
                        GoreCorte.tirarMarcasDoCadaver(visual, daParte);
                        List<String> ficam = marcas(visual);
                        if (!ficam.contains(coto) && !ficam.contains(GoreCorte.marcaNoCadaver(antigo, false))) {
                            voltam.add(caso);
                        }
                    }
                }
            }
            String onde = vivo ? "zumbi_vivo" : "cadaver";
            conferir("mundo_antigo_toco_velho_some_do_corpo_" + onde, soltos.isEmpty(), "soltos=" + soltos.size() + " " + soltos);
            conferir("mundo_antigo_pedaco_leva_o_corte_de_baixo_" + onde, voltam.isEmpty(), "ponta_volta=" + voltam.size() + " " + voltam);
        }
        conferir("mundo_antigo_matriz_nao_vazia", casos > 0, "casos=" + casos);
        TreeMap<String, String> mudou = new TreeMap<>();
        for (String[] par : new String[][] {{"punho_E", "cotovelo_E"}, {"punho_D", "cotovelo_D"}, {"tornozelo_E", "joelho_E"}, {"tornozelo_D", "joelho_D"}}) {
            String baixo = COTO + par[0] + "_corpo_limpo";
            String cima = COTO + par[1] + "_corpo_destruido";
            IsoDeadBody c = corpo(baixo, cima);
            campo(c, "table", new KahluaTableImpl(new HashMap<>()));
            GoreSemSaque.carregou(c);
            List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(c.getHumanVisual());
            GoreCorte.Lido lido = GoreCorte.ler(c, c.getHumanVisual());
            if (!marcas(c.getHumanVisual()).equals(List.of(baixo, cima)) || !desenho.isEmpty() || !lido.cortes().equals(List.of(par[0], par[1]))
                    || GorePeca.tocoEscondido(peca(baixo), desenho, c) || GorePeca.tocoEscondido(peca(cima), desenho, c)) {
                mudou.put(par[1], marcas(c.getHumanVisual()) + " desenho=" + desenho + " ossos=" + lido.cortes());
            }
        }
        conferir("mundo_antigo_dois_cotos_sem_corte_novo_ficam_como_estavam", mudou.isEmpty(), mudou.toString());
        TreeSet<String> deNovo = new TreeSet<>();
        for (String antigo : GoreCorte.CORTES) {
            GoreCorteLivre.Pedido igual = GoreCorte.LIVRE_NO_CADAVER.get(antigo);
            if (!GoreCorte.jaCortado(zumbi(COTO + antigo + "_corpo_limpo"), igual.osso(), Math.min(0.95f, igual.fracao() + 0.05f))) {
                deNovo.add(antigo);
            }
        }
        conferir("mundo_antigo_zumbi_vivo_nao_perde_de_novo_o_que_ja_falta", deNovo.isEmpty(), "cortaveis_de_novo=" + deNovo);
    }

    private static void vagas() throws Exception {
        List<List<String>> cabecas = new ArrayList<>();
        cabecas.add(List.of());
        cabecas.add(List.of(GoreCorte.marcaNoCadaver("pescoco", false)));
        for (String a : new TreeSet<>(GoreCabeca.PLANOS.keySet())) {
            String primeira = GoreCorteLivre.marcaDaCabeca(a, false);
            cabecas.add(List.of(primeira));
            IsoZombie z = zumbi(primeira);
            for (String b : new String[] {"calota", "meiaE", "meiaD", "mandibula"}) {
                if (GoreCorte.cabecaParaEstourar(z) && !GoreCorte.temPlano(z, b)) {
                    cabecas.add(List.of(primeira, GoreCorteLivre.marcaDaCabeca(b, false)));
                }
            }
        }
        int estados = 0;
        int maior = 0;
        TreeMap<Integer, Integer> porTamanho = new TreeMap<>();
        TreeMap<String, Integer> perdidas = new TreeMap<>();
        TreeSet<String> soltos = new TreeSet<>();
        for (List<String> cabeca : cabecas) {
            for (int combinacao = 0; combinacao < 512; combinacao++) {
                List<String> membros = new ArrayList<>();
                int resto = combinacao;
                for (int k = 0; k < 4; k++) {
                    int qual = resto & 3;
                    resto >>= 2;
                    if ((qual & 1) != 0) {
                        membros.add("SMBGORE_Livre_" + MEMBROS[k * 2 + 1] + "_corpo_90");
                    }
                    if ((qual & 2) != 0) {
                        membros.add("SMBGORE_Livre_" + MEMBROS[k * 2] + "_corpo_50");
                    }
                }
                if (resto != 0) {
                    membros.add(GoreCorteLivre.marcaDaCintura(0.3f, false, GoreCorteLivre.BORDA_LIMPA, 1L));
                }
                for (boolean cabecaAntes : new boolean[] {true, false}) {
                    List<String> todas = new ArrayList<>(cabecaAntes ? cabeca : membros);
                    todas.addAll(cabecaAntes ? membros : cabeca);
                    estados++;
                    List<GoreCorteLivre.Pedido> pedidos = todas.stream().map(GoreCorteLivre::daMarca).toList();
                    List<GoreCorteLivre.Pedido> desenho = GoreCorteLivre.pedidosDoVisual(corpo(todas.toArray(new String[0])).getHumanVisual());
                    int precisa = 0;
                    for (int i = 0; i < pedidos.size(); i++) {
                        if (GoreCorteLivre.marcaSuperada(pedidos.get(i), pedidos)) {
                            continue;
                        }
                        precisa++;
                        if (desenho.contains(pedidos.get(i)) == GorePeca.tocoSuperado(peca(todas.get(i)), desenho)) {
                            soltos.add(todas.get(i));
                        }
                        if (!desenho.contains(pedidos.get(i))) {
                            perdidas.merge((cabecaAntes ? "cabeca_antes:" : "cabeca_depois:") + todas.get(i).substring("SMBGORE_Livre_".length()), 1, Integer::sum);
                        }
                    }
                    maior = Math.max(maior, precisa);
                    porTamanho.merge(precisa, 1, Integer::sum);
                }
            }
        }
        conferir("vagas_quando_falta_lugar_so_a_mandibula_cede", maior == 6 && !perdidas.isEmpty()
                && perdidas.keySet().stream().allMatch(k -> k.endsWith("cabeca_corpo_mandibula")) && soltos.isEmpty(), "estados=" + estados + " precisa_no_maximo=" + maior
                + " teto=" + GoreCorteLivre.CORTES_MAX + " por_tamanho=" + porTamanho + " perdidas=" + perdidas + " tocos_soltos=" + soltos);
    }

    private static void curativo() throws Exception {
        GoreFixoNaPecaMesa.registrar(CURATIVO, "Bip01_Head");
        TreeMap<String, String> ficam = new TreeMap<>();
        for (String marca : new String[] {GoreCorteLivre.marcaDaCabeca("calota", false), GoreCorte.marcaNoCadaver("pescoco", false)}) {
            GoreCorteLivre.Pedido cortado = GoreCorteLivre.daMarca(marca);
            for (String lado : new String[] {"servidor", "cliente_que_bateu", "outro_cliente"}) {
                IsoZombie z = zumbi();
                z.getHumanVisual().getBodyVisuals().add(GoreFixoNaPecaMesa.visual(CURATIVO));
                GameServer.server = "servidor".equals(lado);
                GameClient.client = !GameServer.server;
                try {
                    if (GameServer.server) {
                        GoreCorte.tirarFixosQueForam(z, new GoreCorteLivre.Pedido(cortado.osso(), cortado.fracao(), true, cortado.plano(), false));
                    } else {
                        GoreCorteLivre.tirarDoRamo(z, cortado, "pescoco", false);
                        GoreVisual.aplicarMudancas(z);
                    }
                } finally {
                    GameServer.server = false;
                    GameClient.client = false;
                }
                if (GoreFixoNaPecaMesa.tipos(z.getHumanVisual()).contains(CURATIVO)) {
                    ficam.put(marca + "@" + lado, "ficou");
                }
            }
        }
        conferir("curativo_em_vida_sai_do_dono_no_servidor_e_nos_dois_clientes", ficam.isEmpty(), "ficou_em=" + ficam.keySet());
        TreeMap<String, String> naMorte = new TreeMap<>();
        for (String marca : new String[] {GoreCorteLivre.marcaDaCabeca("calota", false), GoreCorte.marcaNoCadaver("pescoco", false)}) {
            IsoZombie z = zumbi();
            z.getHumanVisual().getBodyVisuals().add(GoreFixoNaPecaMesa.visual(CURATIVO));
            GameClient.client = true;
            try {
                GoreVisual.mudar(z, GoreVisual.EVENTO_CORTE, marca, () -> {
                    GoreCorteLivre.colocar(z.getHumanVisual(), marca);
                    GoreCorteLivre.tirarDoRamo(z, GoreCorteLivre.daMarca(marca), "pescoco", false);
                });
                GoreVisual.trocar(z, GoreVisual.EVENTO_CORTE);
                boolean guardada = GoreVisual.marcasPendentes(z).contains(marca) && GoreFixoNaPecaMesa.tipos(z.getHumanVisual()).contains(CURATIVO);
                GoreQueda.antesDoCadaver(z);
                if (!guardada || GoreFixoNaPecaMesa.tipos(z.getHumanVisual()).contains(CURATIVO) || !GoreVisual.marcasPendentes(z).isEmpty()) {
                    naMorte.put(marca, "guardada=" + guardada + " visuais=" + GoreFixoNaPecaMesa.tipos(z.getHumanVisual()));
                }
            } finally {
                GameClient.client = false;
            }
        }
        conferir("curativo_sai_na_morte_com_a_acao_guardada", naMorte.isEmpty(), naMorte.toString());
        conferir("curativo_sai_do_corpo_que_nasceu_antes_do_aviso", chama("com/simbaproduz/gore/runtime/GoreCorteLivre.class", "avisoDoServidor", "tirarFixosQueForam") == 1, "");
        conferir("curativo_sai_do_dono_quando_a_cabeca_estoura_inteira", chama("com/simbaproduz/gore/runtime/GoreCorte.class", "estourarInteiro", "tirarFixosQueForam") == 1, "chamadas="
                + chama("com/simbaproduz/gore/runtime/GoreCorte.class", "estourarInteiro", "tirarFixosQueForam"));
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        int chamadas = 0;
        try (InputStream in = GoreRevisaoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            for (MethodModel m : ClassFile.of().parse(in.readAllBytes()).methods()) {
                if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                    continue;
                }
                for (CodeElement e : m.code().get()) {
                    if (e instanceof InvokeInstruction c && c.name().equalsString(alvo)) {
                        chamadas++;
                    }
                }
            }
        }
        return chamadas;
    }

    private static int conta(String recurso, String alvo) throws Exception {
        int chamadas = 0;
        try (InputStream in = GoreRevisaoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            for (MethodModel m : ClassFile.of().parse(in.readAllBytes()).methods()) {
                if (m.code().isPresent()) {
                    for (CodeElement e : m.code().get()) {
                        chamadas += e instanceof InvokeInstruction c && c.name().equalsString(alvo) ? 1 : 0;
                    }
                }
            }
        }
        return chamadas;
    }

    private static ModelInstance peca(String item) {
        ModelInstance p = new ModelInstance();
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(item);
        p.setItemVisual(v);
        return p;
    }

    private static List<String> marcas(HumanVisual visual) {
        List<String> saida = new ArrayList<>();
        for (ItemVisual v : visual.getBodyVisuals()) {
            saida.add(v.getClothingItemName());
        }
        return saida;
    }

    private static HumanVisual vestir(HumanVisual visual, String... marcas) {
        for (String m : marcas) {
            ItemVisual v = new ItemVisual();
            v.setClothingItemName(m);
            visual.getBodyVisuals().add(v);
        }
        return visual;
    }

    private static IsoDeadBody corpo(String... marcas) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", true);
        campo(c, "baseVisual", vestir(new HumanVisual(c), marcas));
        return c;
    }

    private static IsoZombie zumbi(String... marcas) throws Exception {
        IsoZombie z = (IsoZombie) semConstrutor(IsoZombie.class);
        campo(z, "humanVisual", vestir(new HumanVisual(z), marcas));
        return z;
    }

    private static Object semConstrutor(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field campo = classe.getDeclaredField("theUnsafe");
        campo.setAccessible(true);
        return classe.getMethod("allocateInstance", Class.class).invoke(campo.get(null), tipo);
    }

    private static void campo(Object dono, String nome, Object valor) throws Exception {
        for (Class<?> c = dono.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(nome)) {
                    f.setAccessible(true);
                    f.set(dono, valor);
                    return;
                }
            }
        }
        throw new NoSuchFieldException(nome);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
