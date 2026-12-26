package com.simbaproduz.gore.runtime;

import jassimp.AiBone;
import jassimp.AiBoneWeight;
import jassimp.AiMesh;
import jassimp.AiPostProcessSteps;
import jassimp.AiScene;
import jassimp.Jassimp;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.core.network.ByteBufferReader;
import zombie.core.network.ByteBufferWriter;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.jassimp.JAssImpImporter;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;
import zombie.network.id.ObjectIDManager;
import zombie.network.id.ObjectIDType;
import zombie.util.Pool;

public final class GorePedacoNoCorpoMesa {
    private static final String LIVRE = "SMBGORE_Livre_";
    private static final String[] BRACOS = {"antebracoE_parte_90", "antebracoE_parte_10", "antebracoE_parte_40", "antebracoE_parte_70", "antebracoD_parte_90", "antebracoD_parte_10",
        "antebracoD_parte_40", "antebracoD_parte_70"};
    private static final String[] OUTROS = {"bracoE_parte_50", "canelaD_parte_90", "canelaE_parte_10", "coxaD_parte_50", "pescoco_parte_50", "cabeca_parte_meiaE"};
    private static final List<String> DA_METADE = List.of("Bip01_Pelvis", "Bip01_L_Calf", "Bip01_R_Calf", "Bip01_L_Foot", "Bip01_R_Foot");
    private static final float X = 10688.31f;
    private static final float Y = 9788.12f;
    private static final float ANGULO = 2.3561945f;
    private static final float CM = 150.0f;
    private static final float FOLGA_MENOR = -2.4f;
    private static final float FOLGA_MAIOR = 3.65f;
    private static final float FOLGA_MAIOR_SEM_TAMPA = 4.05f;
    private static SkinningData[] doJogo;
    private static SkinningData[] doMod;
    private static SkinningData[] outro;
    private static final Map<String, AnimationClip> CLIPES = new HashMap<>();
    private static Path tocos;
    private static int falhas;

    private record Pele(float[][] pontos, List<Map<String, Float>> pesos, List<int[]> arestas) {
    }

    private GorePedacoNoCorpoMesa() {
    }

    public static void main(String[] args) throws Exception {
        for (Method m : zombie.core.random.RandStandard.class.getMethods()) {
            if ("init".equals(m.getName()) && m.getParameterCount() == 0) {
                m.invoke(zombie.core.random.RandStandard.INSTANCE);
            }
        }
        Path media = GoreFixoNaPecaMesa.pastaDasRoupas().getParent().getParent();
        Path homemDoMod = Path.of(System.getProperty("smb.corpo"));
        String mod = System.getProperty("smb.mod");
        tocos = mod == null ? null : Path.of(mod, "media/models_X/Skinned/SMBGORE");
        JAssImpImporter.Init();
        GorePoseDoCorpoMesa.campo(GorePoseDoCorpoMesa.class, "media").set(null, media);
        Path peles = media.resolve("models_X/Skinned");
        doJogo = new SkinningData[] {GorePoseDoCorpoMesa.esqueletoHumano(), GorePoseDoCorpoMesa.esqueletoDe(peles.resolve("FemaleBody.x"))};
        doMod = new SkinningData[] {GorePoseDoCorpoMesa.esqueletoDe(homemDoMod), GorePoseDoCorpoMesa.esqueletoDe(homemDoMod.resolveSibling("FemaleBody.x"))};
        Method aMais = GorePoseDoCorpoMesa.class.getDeclaredMethod("comOssosAMais", SkinningData.class);
        aMais.setAccessible(true);
        outro = new SkinningData[] {(SkinningData) aMais.invoke(null, doJogo[0]), (SkinningData) aMais.invoke(null, doJogo[1])};
        SkinningData animacoes = GorePoseDoCorpoMesa.esqueletoHumano();
        GorePoseDoCorpoMesa.ligarNoGerente(animacoes);
        animacoes.animationClips = new HashMap<>(CLIPES);
        for (String nome : new String[] {GorePedaco.CLIPE_DE_COSTAS, GorePedaco.CLIPE_DE_BRUCOS}) {
            animacoes.animationClips.put(nome, GorePoseDoCorpoMesa.clipe(media.resolve("anims_X/Zombie/" + nome + ".x"), animacoes));
        }
        GoreChave.ligar(true);
        System.out.println("CORPOS do_jogo=" + doJogo[0].numBones() + " do_mod=" + doMod[0].numBones() + " outro=" + outro[0].numBones() + " tampas=" + (tocos != null));
        conferir("os_ossos_do_mod_tem_outra_contagem_e_outra_ordem", doMod[0].numBones() != doJogo[0].numBones()
                && !doMod[0].boneIndices.get("Bip01_L_Hand").equals(doJogo[0].boneIndices.get("Bip01_L_Hand")), "");
        semMod(animacoes);
        aceita("do_mod", doMod);
        aceita("de_outro_corpo", outro);
        folga(peles, homemDoMod);
        leitores();
        semEsqueleto();
        saveERede();
        semVazar();
        if (mod != null) {
            metadeDeBaixo(Path.of(mod), animacoes);
        }
        System.out.println(GorePedaco.contagem());
        System.out.println(falhas == 0 ? "MESA_PEDACO_NO_CORPO_PASS build=" + args[0] : "MESA_PEDACO_NO_CORPO_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static List<String> marcas() {
        List<String> todas = new ArrayList<>(List.of(BRACOS));
        todas.addAll(List.of(OUTROS));
        return todas;
    }

    private static void semMod(SkinningData animacoes) throws Exception {
        vestir(doJogo);
        MessageDigest soma = MessageDigest.getInstance("SHA-256");
        int diferentes = 0;
        int casos = 0;
        for (String marca : marcas()) {
            for (int k = 0; k < 4; k++) {
                IsoDeadBody c = pedaco(marca, k % 2 == 1, k > 1);
                GorePedaco.posar(c);
                TwistableBoneTransform[] quer = GorePose.poseFinal(k > 1 ? GorePedaco.CLIPE_DE_BRUCOS : GorePedaco.CLIPE_DE_COSTAS);
                GorePedaco.baixar(quer, GorePedaco.maisBaixo(GorePedaco.pontos(c, GoreVoo3D.ossos(quer, animacoes), animacoes)));
                diferentes += igual(quer, c.getDiedBoneTransforms()) ? 0 : 1;
                somar(soma, c.getDiedBoneTransforms());
                float[] centro = GoreLancamento.centroDeRepouso(c);
                for (int i = 0; centro != null && i < 3; i++) {
                    soma.update(ByteBuffer.allocate(4).putFloat(centro[i]).array());
                }
                casos++;
            }
        }
        System.out.println("SOMA_SEM_O_MOD_DE_CORPO " + HexFormat.of().formatHex(soma.digest()));
        conferir("sem_mod_de_corpo_a_pose_gravada_e_a_mesma_bit_a_bit", diferentes == 0, "casos=" + casos + " diferentes=" + diferentes);
    }

    private static void aceita(String qual, SkinningData[] peles) throws Exception {
        int recusadas = 0;
        int casos = 0;
        double pior = 0.0;
        double solto = 0.0;
        for (String marca : marcas()) {
            for (int k = 0; k < 4; k++) {
                vestir(doJogo);
                IsoDeadBody base = pedaco(marca, k % 2 == 1, k > 1);
                GorePedaco.posar(base);
                Matrix4f[] quer = GoreVoo3D.ossos(base.getDiedBoneTransforms(), doJogo[0]);
                vestir(peles);
                IsoDeadBody c = pedaco(marca, k % 2 == 1, k > 1);
                GorePedaco.posar(c);
                casos++;
                SkinningData pele = peles[k % 2];
                if (!aceitaria(c.getDiedBoneTransforms(), pele)) {
                    recusadas++;
                    continue;
                }
                Matrix4f[] tem = GoreVoo3D.ossos(c.getDiedBoneTransforms(), pele);
                for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
                    Integer j = doJogo[0].boneIndices.get(e.getKey());
                    if (j != null) {
                        pior = Math.max(pior, longe(quer[j], tem[e.getValue()]));
                        continue;
                    }
                    int pai = pele.skeletonHierarchy.get(e.getValue());
                    Matrix4f doPai = Matrix4f.mul(pele.boneOffset.get(pai), tem[pai], new Matrix4f());
                    Matrix4f dele = Matrix4f.mul(pele.boneOffset.get(e.getValue()), tem[e.getValue()], new Matrix4f());
                    if (peles != outro) {
                        solto = Math.max(solto, longe(doPai, dele));
                    }
                }
            }
        }
        conferir("com_o_corpo_" + qual + "_o_jogo_aceita_a_pose_do_pedaco", recusadas == 0, "casos=" + casos + " recusadas=" + recusadas);
        conferir("com_o_corpo_" + qual + "_cada_osso_fica_onde_ficava", recusadas == 0 && pior < 1.0e-5 && solto < 1.0e-4,
                String.format(Locale.ROOT, "pior=%.7f ossos_a_mais_fora_do_repouso=%.6f", pior, solto));
    }

    private static void folga(Path peles, Path homemDoMod) throws Exception {
        vestir(doMod);
        Pele[] malhas = {pele(homemDoMod), pele(homemDoMod.resolveSibling("FemaleBody.x"))};
        float menor = Float.MAX_VALUE;
        float maior = -Float.MAX_VALUE;
        String qualMenor = "";
        String qualMaior = "";
        int recusadas = 0;
        for (String marca : BRACOS) {
            StringBuilder linha = new StringBuilder("FOLGA_CM " + marca);
            for (int k = 0; k < 4; k++) {
                IsoDeadBody c = pedaco(marca, k % 2 == 1, k > 1);
                GorePedaco.posar(c);
                SkinningData pele = doMod[k % 2];
                boolean aceita = aceitaria(c.getDiedBoneTransforms(), pele);
                recusadas += aceita ? 0 : 1;
                float y = maisBaixoDaMalha(c, aceita ? c.getDiedBoneTransforms() : padrao(k > 1, pele), pele, malhas[k % 2], k % 2 == 1) * CM;
                String caso = (k % 2 == 1 ? "mulher" : "homem") + (k > 1 ? "_brucos" : "_costas");
                linha.append(String.format(Locale.ROOT, " %s=%+.1f%s", caso, y, aceita ? "" : "(recusada)"));
                if (y < menor) {
                    menor = y;
                    qualMenor = marca + "_" + caso;
                }
                if (y > maior) {
                    maior = y;
                    qualMaior = marca + "_" + caso;
                }
            }
            System.out.println(linha);
        }
        conferir("com_o_corpo_do_mod_o_braco_cortado_fica_perto_do_chao", recusadas == 0 && menor >= FOLGA_MENOR && maior <= (tocos == null ? FOLGA_MAIOR_SEM_TAMPA : FOLGA_MAIOR),
                String.format(Locale.ROOT, "recusadas=%d menor=%.1f (%s) maior=%.1f (%s)", recusadas, menor, qualMenor, maior, qualMaior));
    }

    private static void leitores() throws Exception {
        double centro = 0.0;
        double sombra = 0.0;
        double altura = 0.0;
        double mira = 0.0;
        int esperando = 0;
        for (String marca : marcas()) {
            for (int k = 0; k < 4; k++) {
                float[][] lido = new float[2][];
                float[][] lugar = new float[2][];
                float[][] alvo = new float[2][];
                for (int q = 0; q < 2; q++) {
                    vestir(q == 0 ? doJogo : doMod);
                    IsoDeadBody c = pedaco(marca, k % 2 == 1, k > 1);
                    GorePedaco.posar(c);
                    lido[q] = GoreLancamento.centroDeRepouso(c);
                    GoreSombra.doCadaver(c, null);
                    esperando += GoreSombra.esperando(c) ? 1 : 0;
                    lugar[q] = new float[] {GoreSombra.x(c, X), GoreSombra.y(c, Y)};
                    alvo[q] = GoreEmpurrao.pontosDeMira(c)[0];
                    if (!marca.startsWith("pescoco") && !marca.startsWith("cabeca")) {
                        altura = Math.max(altura, Math.abs(GorePedaco.alturaNoPouso(c)));
                    }
                }
                centro = Math.max(centro, lido[0] == null || lido[1] == null ? 9.0 : Math.sqrt(Math.pow(lido[0][0] - lido[1][0], 2) + Math.pow(lido[0][1] - lido[1][1], 2)
                        + Math.pow(lido[0][2] - lido[1][2], 2)));
                sombra = Math.max(sombra, Math.hypot(lugar[0][0] - lugar[1][0], lugar[0][1] - lugar[1][1]));
                mira = Math.max(mira, Math.hypot(alvo[0][0] - alvo[1][0], alvo[0][1] - alvo[1][1]));
            }
        }
        conferir("o_centro_do_pedaco_lancado_e_o_mesmo_nos_dois_corpos", centro < 0.02, String.format(Locale.ROOT, "pior=%.4f", centro));
        conferir("a_sombra_do_pedaco_e_a_mesma_nos_dois_corpos", esperando == 0 && sombra < 0.02, String.format(Locale.ROOT, "esperando=%d pior_casas=%.4f", esperando, sombra));
        conferir("a_mira_no_pedaco_e_a_mesma_nos_dois_corpos", mira < 0.02, String.format(Locale.ROOT, "pior_casas=%.4f", mira));
        conferir("a_altura_no_pouso_segue_zero_nos_dois_corpos", altura < 1.0e-3, String.format(Locale.ROOT, "pior_cm=%.6f", altura));
    }

    private static void semEsqueleto() throws Exception {
        Object antes = ModelManager.instance.maleModel;
        int iguais = 0;
        for (int k = 0; k < 3; k++) {
            Model m = k == 0 ? null : (Model) semConstrutor(Model.class);
            if (k == 2) {
                por(m, "mesh", semConstrutor(ModelMesh.class));
            }
            ModelManager.instance.maleModel = m;
            IsoDeadBody c = pedaco(BRACOS[0], false, false);
            boolean posou = GorePedaco.posar(c);
            iguais += posou && c.ragdollFall && c.getDiedBoneTransforms() != null && c.getDiedBoneTransforms().length == doJogo[0].numBones() ? 1 : 0;
        }
        ModelManager.instance.maleModel = (Model) antes;
        conferir("sem_esqueleto_pronto_o_pedaco_nasce_como_hoje", iguais == 3 && GorePedaco.contagem().contains("pedaco_falhas=0"), "iguais=" + iguais);
    }

    private static void saveERede() throws Exception {
        int erros = 0;
        int trocadas = 0;
        int sobras = 0;
        TreeMap<String, String> tabela = new TreeMap<>();
        int jogadores = zombie.characters.IsoPlayer.numPlayers;
        zombie.characters.IsoPlayer.numPlayers = 0;
        IsoWorld.instance.currentCell = (zombie.iso.IsoCell) semConstrutor(zombie.iso.IsoCell.class);
        for (boolean rede : new boolean[] {false, true}) {
            for (int g = 0; g < 2; g++) {
                for (int l = 0; l < 2; l++) {
                    int aceitas = 0;
                    int n = 0;
                    int ossos = 0;
                    for (String marca : marcas()) {
                        for (int k = 0; k < 4; k++) {
                            vestir(g == 0 ? doJogo : doMod);
                            IsoDeadBody c = pedaco(marca, k % 2 == 1, k > 1);
                            GorePedaco.posar(c);
                            if (g == 1 && c.getDiedBoneTransforms().length != doMod[0].numBones()) {
                                por(c, "diedBoneTransforms", padrao(k > 1, doMod[k % 2]));
                            }
                            ByteBuffer dados = ByteBuffer.allocate(1 << 20);
                            if (rede) {
                                c.writeToRemoteBuffer(new ByteBufferWriter(dados));
                            } else {
                                c.save(dados, false);
                            }
                            dados.flip();
                            dados.get();
                            dados.get();
                            vestir(l == 0 ? doJogo : doMod);
                            IsoDeadBody v = vazio();
                            try {
                                if (rede) {
                                    v.loadFromRemoteBuffer(new ByteBufferReader(dados), false);
                                } else {
                                    v.load(dados, IsoWorld.getWorldVersion(), false);
                                }
                                GoreSemSaque.carregou(v);
                                GorePedaco.alturaNoPouso(v);
                                GoreSombra.doCadaver(v, null);
                                GoreLancamento.centroDeRepouso(v);
                            } catch (Throwable erro) {
                                erros++;
                                System.out.println("ERRO " + erro);
                            }
                            sobras += dados.remaining() == 0 ? 0 : 1;
                            trocadas += igual(c.getDiedBoneTransforms(), v.getDiedBoneTransforms()) && v.ragdollFall && v.isFallOnFront() == k > 1 ? 0 : 1;
                            ossos = v.getDiedBoneTransforms().length;
                            aceitas += aceitaria(v.getDiedBoneTransforms(), (l == 0 ? doJogo : doMod)[k % 2]) ? 1 : 0;
                            n++;
                        }
                    }
                    tabela.put((rede ? "rede" : "save") + " gravado=" + ossos + " corpo=" + (l == 0 ? doJogo : doMod)[0].numBones(), aceitas == n ? "pose_aceita " + n + "/" + n
                            : aceitas == 0 ? "pose_padrao " + n + "/" + n : "misto " + aceitas + "/" + n);
                }
            }
        }
        zombie.characters.IsoPlayer.numPlayers = jogadores;
        IsoWorld.instance.currentCell = null;
        tabela.forEach((a, b) -> System.out.println("COMBINACAO " + a + " " + b));
        conferir("save_e_rede_levam_a_contagem_de_ossos_junto", erros == 0 && trocadas == 0 && sobras == 0, "erros=" + erros + " trocadas=" + trocadas + " sobras=" + sobras);
        conferir("save_e_rede_no_mesmo_corpo_a_pose_e_aceita", tabela.entrySet().stream().filter(e -> e.getKey().matches(".*gravado=(\\d+) corpo=\\1")).allMatch(e -> e.getValue()
                .startsWith("pose_aceita")) && tabela.size() == 8, "");
    }

    private static void semVazar() throws Exception {
        vestir(doMod);
        posarESoltar(1);
        int antes = emUso();
        posarESoltar(50);
        int depois = emUso();
        conferir("posar_nao_deixa_osso_preso_no_estoque_do_jogo", antes == depois, "em_uso=" + antes + ">" + depois);
        IsoDeadBody c = pedaco(BRACOS[0], false, false);
        GorePedaco.posar(c);
        TwistableBoneTransform[] original = c.getDiedBoneTransforms();
        Object copia = GorePedaco.copiarPose(c);
        float[][] numeros = numeros(original);
        por(c, "diedBoneTransforms", Pool.tryRelease(original));
        GorePedaco.devolverPose(c, copia);
        TwistableBoneTransform[] volta = c.getDiedBoneTransforms();
        boolean livre = volta != null && volta.length == doMod[0].numBones();
        for (int i = 0; livre && i < volta.length; i++) {
            livre = volta[i].getPoolReference() == null && java.util.Arrays.equals(numeros[i], numeros(volta)[i]);
        }
        conferir("a_copia_da_volta_vale_com_a_pose_do_corpo_do_mod", livre && aceitaria(volta, doMod[0]), "ossos=" + (volta == null ? 0 : volta.length));
    }

    private static void posarESoltar(int vezes) throws Exception {
        for (int i = 0; i < vezes; i++) {
            IsoDeadBody c = pedaco(BRACOS[i % BRACOS.length], i % 2 == 1, i % 3 == 0);
            GorePedaco.posar(c);
            GorePedaco.posar(c);
            por(c, "diedBoneTransforms", Pool.tryRelease(c.getDiedBoneTransforms()));
        }
    }

    private static int emUso() throws Exception {
        Object estoque = GorePoseDoCorpoMesa.campo(TwistableBoneTransform.class, "s_pool").get(null);
        Object pilhas = ((ThreadLocal<?>) GorePoseDoCorpoMesa.campo(Pool.class, "stacks").get(estoque)).get();
        return ((Set<?>) GorePoseDoCorpoMesa.campo(pilhas.getClass(), "inUse").get(pilhas)).size();
    }

    private static void metadeDeBaixo(Path mod, SkinningData animacoes) throws Exception {
        List<GoreMetadeBaixo.Linha> linhas = new ArrayList<>();
        Map<String, Path> arquivos = new HashMap<>();
        try (java.util.stream.Stream<Path> s = Files.walk(mod.resolve("media/anims_X"))) {
            s.filter(p -> p.getFileName().toString().startsWith("SMBGore_MetadeBaixo")).forEach(p -> arquivos.put(p.getFileName().toString().replace(".x", ""), p));
        }
        for (String bruta : Files.readAllLines(mod.resolve("media/SMBGORE/metade_baixo.txt"))) {
            GoreMetadeBaixo.Linha l = GoreMetadeBaixo.Linha.ler(bruta.trim());
            if (l != null && arquivos.containsKey(l.clipe())) {
                animacoes.animationClips.put(l.clipe(), GorePoseDoCorpoMesa.clipe(arquivos.get(l.clipe()), animacoes));
                linhas.add(l);
            }
        }
        MessageDigest soma = MessageDigest.getInstance("SHA-256");
        int recusadas = 0;
        int casos = 0;
        List<Double> desvios = new ArrayList<>();
        double foraDoJogo = 0.0;
        int trocadas = 0;
        for (GoreMetadeBaixo.Linha l : linhas) {
            GoreMetadeBaixo.Nascimento n = new GoreMetadeBaixo.Nascimento(l, LIVRE + "cintura_parte_30_limpa_1", X, Y, 0, 0.0f, true, X, Y, "mesa", l.estado(), l.lado());
            for (int k = 0; k < 2; k++) {
                boolean brucos = "brucos".equals(l.pose());
                vestir(doJogo);
                IsoDeadBody base = pedaco("cintura_parte_30_limpa_1", k == 1, brucos);
                GoreMetadeBaixo.posar(base, n);
                somar(soma, base.getDiedBoneTransforms());
                TwistableBoneTransform[] noFim = GoreMetadeBaixo.poseNoTempo(animacoes.animationClips.get(l.clipe()), animacoes, animacoes.animationClips.get(l.clipe()).getDuration(),
                        l.giroEmRadianos());
                trocadas += igual(noFim, base.getDiedBoneTransforms()) ? 0 : 1;
                Matrix4f[] quer = GoreVoo3D.ossos(base.getDiedBoneTransforms(), doJogo[0]);
                vestir(doMod);
                IsoDeadBody c = pedaco("cintura_parte_30_limpa_1", k == 1, brucos);
                GoreMetadeBaixo.posar(c, n);
                boolean aceita = aceitaria(c.getDiedBoneTransforms(), doMod[k]);
                recusadas += aceita ? 0 : 1;
                casos++;
                Matrix4f[] tem = GoreVoo3D.ossos(aceita ? c.getDiedBoneTransforms() : padrao(brucos, doMod[k]), doMod[k]);
                double pior = 0.0;
                for (String osso : DA_METADE) {
                    Matrix4f a = quer[doJogo[0].boneIndices.get(osso)];
                    Matrix4f b = tem[doMod[k].boneIndices.get(osso)];
                    pior = Math.max(pior, Math.sqrt(Math.pow(a.m03 - b.m03, 2) + Math.pow(a.m13 - b.m13, 2) + Math.pow(a.m23 - b.m23, 2)) * CM);
                }
                desvios.add(pior);
            }
        }
        java.util.Collections.sort(desvios);
        System.out.println("SOMA_DA_METADE_SEM_O_MOD_DE_CORPO " + HexFormat.of().formatHex(soma.digest()));
        conferir("metade_de_baixo_sem_mod_de_corpo_a_pose_e_a_do_fim_da_queda", trocadas == 0, "casos=" + casos + " trocadas=" + trocadas);
        conferir("metade_de_baixo_com_o_corpo_do_mod_o_jogo_aceita_a_pose", linhas.size() > 0 && recusadas == 0 && desvios.get(desvios.size() - 1) < 0.01,
                String.format(Locale.ROOT, "linhas=%d casos=%d recusadas=%d fora_do_lugar_cm: menor=%.1f mediana=%.1f maior=%.1f", linhas.size(), casos, recusadas,
                        desvios.get(0), desvios.get(desvios.size() / 2), desvios.get(desvios.size() - 1)));
    }

    private static float maisBaixoDaMalha(IsoDeadBody c, TwistableBoneTransform[] pose, SkinningData esqueleto, Pele malha, boolean mulher) throws Exception {
        AnimationPlayer jogador = GorePoseDoCorpoMesa.jogadorNaPose(pose, esqueleto);
        GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "motivoGuardado").set(null, "");
        GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "quadroGuardado").setInt(null, zombie.iso.IsoCamera.frameState.frameCount);
        @SuppressWarnings("unchecked") ThreadLocal<Object> dono = (ThreadLocal<Object>) GorePoseDoCorpoMesa.campo(GoreCorpo.class, "DONO_ANIMADO").get(null);
        dono.set(c);
        try {
            GoreCorte.esconder(jogador);
        } finally {
            dono.remove();
        }
        String nome = GoreRegistro.marcas(c);
        GoreCorteLivre.Pedido corte = GoreCorteLivre.daMarca("SMBGORE_" + nome);
        Set<String> membro = new HashSet<>();
        int raiz = esqueleto.boneIndices.get(corte.osso());
        for (Map.Entry<String, Integer> e : esqueleto.boneIndices.entrySet()) {
            for (int i = e.getValue(); i >= 0; i = esqueleto.skeletonHierarchy.get(i)) {
                if (i == raiz) {
                    membro.add(e.getKey());
                }
            }
        }
        if (GoreCorteLivre.pertoDaJunta(corte)) {
            membro.add(GoreCorteLivre.ACIMA.get(corte.osso()));
        }
        Matrix4f a = Matrix4f.invert(esqueleto.boneOffset.get(raiz), new Matrix4f());
        Matrix4f b = Matrix4f.invert(esqueleto.boneOffset.get(esqueleto.boneIndices.get(GoreCorteLivre.FILHO.get(corte.osso()))), new Matrix4f());
        float[] d = {b.m03 - a.m03, b.m13 - a.m13, b.m23 - a.m23};
        float n = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
        float[] p = {a.m03 + d[0] * corte.fracao(), a.m13 + d[1] * corte.fracao(), a.m23 + d[2] * corte.fracao()};
        float[] lado = new float[malha.pontos.length];
        float[] y = new float[malha.pontos.length];
        float menor = Float.MAX_VALUE;
        for (int i = 0; i < lado.length; i++) {
            float[] v = malha.pontos[i];
            float peso = 0.0f;
            for (Map.Entry<String, Float> e : malha.pesos.get(i).entrySet()) {
                peso += membro.contains(e.getKey()) ? e.getValue() : 0.0f;
            }
            float aqui = ((v[0] - p[0]) * d[0] + (v[1] - p[1]) * d[1] + (v[2] - p[2]) * d[2]) / n;
            lado[i] = peso >= 0.5f ? -aqui : 1.0f;
            if (lado[i] <= 0.0f) {
                y[i] = desenhado(malha.pontos[i], malha.pesos.get(i), esqueleto, jogador);
                menor = Math.min(menor, y[i]);
            } else {
                float[] noPlano = {v[0] - d[0] / n * aqui, v[1] - d[1] / n * aqui, v[2] - d[2] / n * aqui};
                y[i] = desenhado(noPlano, Map.of(corte.osso(), 1.0f), esqueleto, jogador);
            }
        }
        for (int[] e : malha.arestas) {
            if (lado[e[0]] > 0.0f != lado[e[1]] > 0.0f) {
                float u = lado[e[0]] / (lado[e[0]] - lado[e[1]]);
                menor = Math.min(menor, y[e[0]] + (y[e[1]] - y[e[0]]) * u);
            }
        }
        if (tocos != null) {
            String arquivo = nome + (mulher ? "_F.x" : "_M.x");
            Path toco = Files.exists(tocos.resolve("BODY").resolve(arquivo)) ? tocos.resolve("BODY").resolve(arquivo) : tocos.resolve(arquivo);
            Pele tampa = pele(toco);
            SkinningData dele = GorePoseDoCorpoMesa.esqueletoDe(toco);
            for (int i = 0; i < tampa.pontos.length; i++) {
                float soma = 0.0f;
                float alto = 0.0f;
                for (Map.Entry<String, Float> e : tampa.pesos.get(i).entrySet()) {
                    Integer k = dele.boneIndices.get(e.getKey());
                    Matrix4f m = Matrix4f.mul(dele.boneOffset.get(k), jogador.getModelTransformAt(esqueleto.boneIndices.get(e.getKey())), new Matrix4f());
                    alto += e.getValue() * altura(m, tampa.pontos[i]);
                    soma += e.getValue();
                }
                menor = Math.min(menor, alto / soma);
            }
        }
        return menor;
    }

    private static float desenhado(float[] v, Map<String, Float> pesos, SkinningData esqueleto, AnimationPlayer jogador) {
        float soma = 0.0f;
        float alto = 0.0f;
        for (Map.Entry<String, Float> e : pesos.entrySet()) {
            Integer k = esqueleto.boneIndices.get(e.getKey());
            Matrix4f m = Matrix4f.mul(esqueleto.boneOffset.get(k), jogador.getModelTransformAt(k), new Matrix4f());
            alto += e.getValue() * altura(m, v);
            soma += e.getValue();
        }
        return alto / soma;
    }

    private static float altura(Matrix4f m, float[] v) {
        return m.m10 * v[0] + m.m11 * v[1] + m.m12 * v[2] + m.m13;
    }

    private static Pele pele(Path arquivo) throws Exception {
        AiScene cena = Jassimp.importFile(arquivo.toString(), EnumSet.of(AiPostProcessSteps.MAKE_LEFT_HANDED, AiPostProcessSteps.TRIANGULATE,
                AiPostProcessSteps.JOIN_IDENTICAL_VERTICES));
        AiMesh malha = cena.getMeshes().get(0);
        float[][] pontos = new float[malha.getNumVertices()][];
        List<Map<String, Float>> pesos = new ArrayList<>();
        for (int i = 0; i < pontos.length; i++) {
            pontos[i] = new float[] {malha.getPositionX(i), malha.getPositionY(i), malha.getPositionZ(i)};
            pesos.add(new HashMap<>());
        }
        for (AiBone osso : malha.getBones()) {
            for (AiBoneWeight peso : osso.getBoneWeights()) {
                pesos.get(peso.getVertexId()).merge(osso.getName(), peso.getWeight(), Float::sum);
            }
        }
        List<int[]> arestas = new ArrayList<>();
        for (int f = 0; f < malha.getNumFaces(); f++) {
            for (int k = 0; k < 3; k++) {
                arestas.add(new int[] {malha.getFaceVertex(f, k), malha.getFaceVertex(f, (k + 1) % 3)});
            }
        }
        return new Pele(pontos, pesos, arestas);
    }

    private static boolean aceitaria(TwistableBoneTransform[] pose, SkinningData pele) throws Exception {
        java.lang.reflect.Constructor<AnimationPlayer> c = AnimationPlayer.class.getDeclaredConstructor();
        c.setAccessible(true);
        AnimationPlayer jogador = c.newInstance();
        por(jogador, "skinningData", pele);
        por(jogador, "boneTransforms", new zombie.core.skinnedmodel.animation.AnimatorsBoneTransform[pele.numBones()]);
        return pose != null && pose.length > 0 && !jogador.isBoneCountMismatched(pose);
    }

    private static TwistableBoneTransform[] padrao(boolean brucos, SkinningData pele) throws Exception {
        SkinningData jogo = GorePose.esqueletoDoJogo();
        AnimationClip clipe = jogo.animationClips.get(brucos ? GorePedaco.CLIPE_DE_BRUCOS : GorePedaco.CLIPE_DE_COSTAS);
        float[][] o = GorePose.ossosIniciais(clipe, jogo.numBones(), jogo.boneIndices.get(GorePose.OSSO_DEFERIDO));
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(o.length);
        for (int i = 0; i < o.length; i++) {
            pose[i].set(new Vector3f(o[i][0], o[i][1], o[i][2]), new Quaternion(o[i][3], o[i][4], o[i][5], o[i][6]), new Vector3f(o[i][7], o[i][8], o[i][9]));
        }
        return GorePose.remapear(pose, jogo.boneIndices, pele.boneIndices, pele.numBones(), null, null);
    }

    private static void vestir(SkinningData[] peles) throws Exception {
        for (int k = 0; k < 2; k++) {
            ModelMesh malha = (ModelMesh) semConstrutor(ModelMesh.class);
            malha.skinningData = peles[k];
            Model m = (Model) semConstrutor(Model.class);
            por(m, "mesh", malha);
            if (k == 0) {
                ModelManager.instance.maleModel = m;
            } else {
                ModelManager.instance.femaleModel = m;
            }
        }
    }

    private static IsoDeadBody pedaco(String marca, boolean mulher, boolean brucos) throws Exception {
        IsoDeadBody c = vazio();
        por(c, "female", mulher);
        c.setFallOnFront(brucos);
        HumanVisual visual = new HumanVisual(c);
        por(c, "baseVisual", visual);
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(LIVRE + marca);
        visual.getBodyVisuals().add(v);
        return c;
    }

    private static IsoDeadBody vazio() throws Exception {
        IsoDeadBody c = GorePoseDoCorpoMesa.cadaver(null, X, Y, ANGULO);
        por(c, "id", ObjectIDManager.createObjectID(ObjectIDType.DeadBody));
        por(c, "shadowParams", new ShadowParams(0.0f, 0.0f, 0.0f));
        por(c, "forwardDirection", new zombie.iso.Vector2());
        por(c, "animalSize", 1.0f);
        por(c, "table", new KahluaTableImpl(new HashMap<>()));
        por(c, "wasZombie", true);
        c.setForwardIsoDirection(zombie.iso.IsoDirections.SW);
        zombie.iso.IsoGridSquare quadrado = (zombie.iso.IsoGridSquare) semConstrutor(zombie.iso.IsoGridSquare.class);
        quadrado.x = (int) X;
        quadrado.y = (int) Y;
        for (Field f : zombie.iso.IsoGridSquare.class.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType().isAssignableFrom(ArrayList.class) && List.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                f.set(quadrado, new ArrayList<>());
            }
        }
        por(c, "square", quadrado);
        return c;
    }

    private static float[][] numeros(TwistableBoneTransform[] pose) {
        float[][] o = new float[pose.length][];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int i = 0; i < o.length; i++) {
            pose[i].getPRS(p, q, s);
            o[i] = new float[] {p.x, p.y, p.z, q.x, q.y, q.z, q.w, s.x, s.y, s.z};
        }
        return o;
    }

    private static boolean igual(TwistableBoneTransform[] a, TwistableBoneTransform[] b) {
        return a != null && b != null && java.util.Arrays.deepEquals(numeros(a), numeros(b));
    }

    private static void somar(MessageDigest soma, TwistableBoneTransform[] pose) {
        for (float[] osso : numeros(pose)) {
            for (float v : osso) {
                soma.update(ByteBuffer.allocate(4).putInt(Float.floatToRawIntBits(v)).array());
            }
        }
    }

    private static double longe(Matrix4f a, Matrix4f b) {
        float[] d = {a.m00 - b.m00, a.m01 - b.m01, a.m02 - b.m02, a.m03 - b.m03, a.m10 - b.m10, a.m11 - b.m11, a.m12 - b.m12, a.m13 - b.m13, a.m20 - b.m20, a.m21 - b.m21,
            a.m22 - b.m22, a.m23 - b.m23};
        double pior = 0.0;
        for (float v : d) {
            pior = Math.max(pior, Math.abs(v));
        }
        return pior;
    }

    private static void por(Object dono, String nome, Object valor) throws Exception {
        Field f = GorePoseDoCorpoMesa.campo(dono.getClass(), nome);
        f.set(dono, valor);
    }

    private static Object semConstrutor(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field u = classe.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        return classe.getMethod("allocateInstance", Class.class).invoke(u.get(null), tipo);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println(nome + (ok ? "|ok|" : "|FALHOU|") + detalhe);
    }
}
