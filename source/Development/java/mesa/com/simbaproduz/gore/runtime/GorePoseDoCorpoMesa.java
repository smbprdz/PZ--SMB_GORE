package com.simbaproduz.gore.runtime;

import jassimp.AiPostProcessSteps;
import jassimp.AiScene;
import jassimp.Jassimp;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.asset.AssetPath;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimatorsBoneTransform;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.AnimationAsset;
import zombie.core.skinnedmodel.model.AnimationAssetManager;
import zombie.core.skinnedmodel.model.MeshAssetManager;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.jassimp.JAssImpImporter;
import zombie.core.skinnedmodel.model.jassimp.ProcessedAiScene;
import zombie.core.skinnedmodel.model.jassimp.ProcessedAiSceneParams;
import zombie.iso.objects.IsoDeadBody;

public final class GorePoseDoCorpoMesa {
    private static final float X = 10600.5f;
    private static final float Y = 9500.5f;
    private static final float DOIS_CM = 2.0f / 150.0f;
    private static final float[] ANGULOS = {0.0f, 0.7f, 2.4f};
    private static final String[] PONTAS = {"Bip01_Head", "Bip01_L_Hand", "Bip01_R_Hand", "Bip01_L_Foot", "Bip01_R_Foot"};
    private static Path media;
    private static int falhas;
    private static String nome = "";

    private GorePoseDoCorpoMesa() {
    }

    public static void main(String[] args) throws Exception {
        media = GoreFixoNaPecaMesa.pastaDasRoupas().getParent().getParent();
        JAssImpImporter.Init();
        SkinningData pele = esqueletoHumano();
        ligarNoGerente(pele);
        List<float[][]> poses = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(media.resolve("anims_X/Zombie"))) {
            for (Path p : s.filter(f -> f.getFileName().toString().matches("Zombie_(Death|DeathBehind|FallLanding_Death|HitDeath_.*)\\.x")).sorted().toList()) {
                AnimationClip clipe = clipe(p, pele);
                poses.add(GorePose.ossosFinais(clipe, null, null, pele.numBones(), pele.boneIndices.get(GorePose.OSSO_DEFERIDO)));
            }
        }
        conferir("poses_reais_de_morte_do_jogo", poses.size() >= 15, "poses=" + poses.size());
        envelope(poses);
        conferirCorpo("", pele, poses);
        SkinningData outro = comOssosAMais(pele);
        List<float[][]> noOutro = new ArrayList<>();
        for (float[][] o : poses) {
            noOutro.add(noCorpo(o, pele, outro));
        }
        conferir("corpo_com_ossos_a_mais_e_em_outra_ordem", outro.numBones() > pele.numBones() && !outro.boneIndices.get("Bip01_L_Hand").equals(pele.boneIndices.get("Bip01_L_Hand")),
                "ossos=" + pele.numBones() + "/" + outro.numBones());
        conferirCorpo("corpo_proprio_", outro, noOutro);
        String real = System.getProperty("smb.corpo");
        if (real != null) {
            SkinningData doMod = esqueletoDe(Path.of(real));
            List<float[][]> noMod = new ArrayList<>();
            for (float[][] o : poses) {
                noMod.add(noCorpo(o, pele, doMod));
            }
            System.out.println("CORPO " + real + " ossos=" + doMod.numBones() + " do_jogo=" + pele.numBones());
            conferirCorpo("corpo_do_arquivo_", doMod, noMod);
        }
        semEsqueleto(poses.get(0), pele);
        System.out.println(falhas == 0 ? "MESA_POSE_DO_CORPO_PASS build=" + args[0] : "MESA_POSE_DO_CORPO_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void conferirCorpo(String qual, SkinningData pele, List<float[][]> poses) throws Exception {
        nome = qual;
        golpe(pele, poses);
        mira(pele, poses);
        empurrao(pele, poses);
        sombra(pele, poses);
        chao(pele, poses);
        nome = "";
    }

    private static SkinningData comOssosAMais(SkinningData pele) {
        String[] nomes = GoreEmpurrao.nomes(pele.boneIndices, pele.numBones());
        List<String> ordem = new ArrayList<>();
        List<Integer> pais = new ArrayList<>();
        List<Matrix4f> bind = new ArrayList<>();
        List<Matrix4f> inversa = new ArrayList<>();
        java.util.ArrayDeque<int[]> fila = new java.util.ArrayDeque<>();
        fila.push(new int[] {0, -1});
        while (!fila.isEmpty()) {
            int[] f = fila.pop();
            int eu = ordem.size();
            ordem.add(nomes[f[0]]);
            pais.add(f[1]);
            bind.add(pele.bindPose.get(f[0]));
            inversa.add(pele.boneOffset.get(f[0]));
            if (eu % 3 == 1) {
                ordem.add("SMB_Extra" + eu);
                pais.add(eu);
                bind.add(new Matrix4f());
                inversa.add(new Matrix4f());
            }
            for (int i = 1; i < nomes.length; i++) {
                if (pele.skeletonHierarchy.get(i) == f[0]) {
                    fila.push(new int[] {i, eu});
                }
            }
        }
        java.util.HashMap<String, Integer> indices = new java.util.HashMap<>();
        for (int i = 0; i < ordem.size(); i++) {
            indices.put(ordem.get(i), i);
        }
        return new SkinningData(new java.util.HashMap<>(), bind, new ArrayList<>(inversa), inversa, pais, indices);
    }

    private static float[][] noCorpo(float[][] o, SkinningData de, SkinningData para) {
        String[] nomes = GoreEmpurrao.nomes(para.boneIndices, para.numBones());
        float[][] s = new float[nomes.length][];
        for (int i = 0; i < s.length; i++) {
            Integer g = de.boneIndices.get(nomes[i]);
            s[i] = g != null ? o[g] : new float[] {0.05f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, 1.0f};
        }
        return s;
    }

    private static IsoDeadBody corpo(float[][] o, SkinningData pele, float angulo, String marca) throws Exception {
        IsoDeadBody c = cadaver(ossos(o), X, Y, angulo);
        campo(IsoDeadBody.class, "table").set(c, new se.krka.kahlua.j2se.KahluaTableImpl(new java.util.HashMap<>()));
        campo(IsoDeadBody.class, "wasZombie").setBoolean(c, true);
        c.ragdollFall = true;
        zombie.core.skinnedmodel.visual.HumanVisual visual = new zombie.core.skinnedmodel.visual.HumanVisual(c);
        campo(IsoDeadBody.class, "baseVisual").set(c, visual);
        Model modelo = semConstrutor(Model.class);
        ModelMesh malha = semConstrutor(ModelMesh.class);
        malha.skinningData = pele;
        campo(Model.class, "mesh").set(modelo, malha);
        campo(visual.getClass(), "forceModel").set(visual, modelo);
        if (marca != null) {
            zombie.core.skinnedmodel.visual.ItemVisual v = new zombie.core.skinnedmodel.visual.ItemVisual();
            v.setClothingItemName(marca);
            visual.getBodyVisuals().add(v);
        }
        return c;
    }

    private static void mira(SkinningData pele, List<float[][]> poses) throws Exception {
        double pior = 0.0;
        int menos = Integer.MAX_VALUE;
        for (float[][] o : poses) {
            AnimationPlayer jogador = jogadorNaPose(ossos(o), pele);
            float[][] pontos = GoreEmpurrao.pontosDeMira(corpo(o, pele, 0.7f, null));
            menos = Math.min(menos, pontos.length);
            for (String osso : new String[] {"Bip01_Head", "Bip01_Pelvis"}) {
                float[] w = noMundo(jogador, pele, osso, 0.0f, 0.7f);
                double perto = Double.MAX_VALUE;
                for (float[] p : pontos) {
                    perto = Math.min(perto, Math.hypot(p[0] - w[0], p[1] - w[1]));
                }
                pior = Math.max(pior, perto);
            }
        }
        conferir("mira_na_cabeca_e_na_bacia_desenhadas", menos >= 2 && pior < 0.01, String.format(Locale.ROOT, "pontos=%d pior_casas=%.4f", menos, pior));
    }

    private static void chao(SkinningData pele, List<float[][]> poses) throws Exception {
        double pior = 0.0;
        double doLado = 0.0;
        double antes = 0.0;
        int n = 0;
        int recusados = 0;
        for (float[][] o : poses) {
            AnimationPlayer parado = jogadorNaPose(ossos(o), pele);
            for (String marca : new String[] {"antebracoE_parte_50", "antebracoD_parte_90", "canelaE_parte_10", "canelaD_parte_90", "coxaE_parte_50", "bracoD_parte_50"}) {
                IsoDeadBody c = corpo(o, pele, 0.7f, "SMBGORE_Livre_" + marca);
                GoreCorteLivre.Pedido corte = GoreCorteLivre.daMarca("SMBGORE_Livre_" + marca);
                String osso = corte.osso();
                antes = Math.max(antes, maisBaixo(parado, pele, corte));
                recusados += GorePedaco.assentar(c) ? 0 : 1;
                AnimationPlayer depois = jogadorNaPose(c.getDiedBoneTransforms(), pele);
                pior = Math.max(pior, Math.abs(maisBaixo(depois, pele, corte)));
                for (String nome : GorePedaco.CADEIA.get(osso)) {
                    float[] a = noMundo(parado, pele, nome, 0.0f, 0.7f);
                    float[] b = noMundo(depois, pele, nome, 0.0f, 0.7f);
                    doLado = Math.max(doLado, Math.hypot(a[0] - b[0], a[1] - b[1]));
                }
                n++;
            }
        }
        conferir("pedaco_no_chao_sem_sair_do_lugar", recusados == 0 && pior * 150.0 < 1.0 && doLado < 1.0e-3, String.format(Locale.ROOT, "casos=%d recusados=%d cm_do_chao=%.2f antes_cm=%.1f de_lado=%.5f",
                n, recusados, pior * 150.0, antes * 150.0, doLado));
    }

    private static double maisBaixo(AnimationPlayer jogador, SkinningData pele, GoreCorteLivre.Pedido corte) {
        String[] resto = GorePedaco.CADEIA.get(corte.osso());
        double a = noMundo(jogador, pele, corte.osso(), 0.0f, 0.0f)[2];
        double b = noMundo(jogador, pele, resto[0], 0.0f, 0.0f)[2];
        double menor = a + (b - a) * corte.fracao() - GorePedaco.raio(corte.osso());
        for (String osso : resto) {
            menor = Math.min(menor, noMundo(jogador, pele, osso, 0.0f, 0.0f)[2] - GorePedaco.raio(osso));
        }
        return menor;
    }

    private static void semEsqueleto(float[][] o, SkinningData pele) throws Exception {
        float[][] curta = java.util.Arrays.copyOf(o, o.length - 3);
        IsoDeadBody c = corpo(curta, pele, 0.0f, "SMBGORE_Livre_antebracoE_parte_50");
        GoreSombra.procurarOsso(c);
        conferir("pose_que_nao_bate_com_nenhum_esqueleto_fica_como_hoje", GorePose.esqueletoDaPose(c) == null && GoreEmpurrao.ossoAtingido(c, X, Y) == null
                && GoreEmpurrao.pontosDeMira(c).length == 1 && GoreSombra.x(c, 3.0f) == 3.0f, "");
    }

    private static TwistableBoneTransform[] ossos(float[][] o) {
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(o.length);
        for (int i = 0; i < o.length; i++) {
            pose[i].set(new Vector3f(o[i][0], o[i][1], o[i][2]), new Quaternion(o[i][3], o[i][4], o[i][5], o[i][6]), new Vector3f(o[i][7], o[i][8], o[i][9]));
        }
        return pose;
    }

    private static float[] noMundo(AnimationPlayer jogador, SkinningData pele, String osso, float ponta, float angulo) {
        Matrix4f m = jogador.getModelTransformAt(pele.boneIndices.get(osso));
        return peloJogo(m.m03 + m.m00 * ponta, m.m13 + m.m10 * ponta, m.m23 + m.m20 * ponta, angulo);
    }

    private static float[] peloJogo(float x, float y, float z, float angulo) {
        zombie.iso.Vector3 v = new zombie.iso.Vector3(x, y, z);
        Model.vectorToWorldCoords(X, Y, 0.0f, angulo + (float) (Math.PI / 2.0), v);
        return new float[] {v.x, v.y, y};
    }

    private static void golpe(SkinningData pele, List<float[][]> poses) throws Exception {
        int n = 0;
        int mesmo = 0;
        int trocaLado = 0;
        for (float[][] o : poses) {
            for (float angulo : ANGULOS) {
                IsoDeadBody c = corpo(o, pele, angulo, null);
                AnimationPlayer jogador = jogadorNaPose(ossos(o), pele);
                for (String mirado : GoreEmpurrao.CANDIDATOS) {
                    float[] w = noMundo(jogador, pele, mirado, 0.0f, angulo);
                    for (int d = 0; d < 9; d++) {
                        float raio = d == 0 ? 0.0f : 0.08f;
                        float px = w[0] + raio * (float) Math.cos(d * Math.PI / 4.0);
                        float py = w[1] + raio * (float) Math.sin(d * Math.PI / 4.0);
                        String certo = null;
                        double menor = Double.MAX_VALUE;
                        for (String osso : GoreEmpurrao.CANDIDATOS) {
                            float[] q = noMundo(jogador, pele, osso, 0.0f, angulo);
                            double dist = Math.hypot(q[0] - px, q[1] - py);
                            if (dist < menor) {
                                menor = dist;
                                certo = osso;
                            }
                        }
                        String feito = GoreEmpurrao.ossoAtingido(c, px, py);
                        n++;
                        mesmo += certo.equals(feito) ? 1 : 0;
                        trocaLado += feito != null && (certo.contains("_L_") && feito.contains("_R_") || certo.contains("_R_") && feito.contains("_L_")) ? 1 : 0;
                    }
                }
            }
        }
        conferir("golpe_acerta_o_osso_que_o_jogo_desenha", mesmo >= 0.995 * n && trocaLado <= 0.002 * n, "golpes=" + n + " mesmo=" + pct(mesmo, n) + " esquerdo_por_direito=" + pct(trocaLado, n));
    }

    private static void empurrao(SkinningData pele, List<float[][]> poses) throws Exception {
        int n = 0;
        int contra = 0;
        int fura = 0;
        int parados = 0;
        double quanto = 0.0;
        java.util.TreeMap<String, Integer> porOsso = new java.util.TreeMap<>();
        for (float[][] o : poses) {
            float[][] antes = null;
            TwistableBoneTransform[] parada = ossos(o);
            AnimationPlayer desenho = jogadorNaPose(parada, pele);
            AnimationPlayer empurrado = jogadorNaPose(parada, pele);
            IsoDeadBody c = corpo(o, pele, 0.7f, null);
            antes = pontas(desenho, pele, 0.7f);
            for (String mirado : GoreEmpurrao.CANDIDATOS) {
                float[] alvo = noMundo(desenho, pele, mirado, 0.0f, 0.7f);
                for (int d = 0; d < 48; d++) {
                    float distancia = 0.6f + 0.4f * (d / 16);
                    float jx = X + distancia * (float) Math.cos(d * Math.PI / 8.0);
                    float jy = Y + distancia * (float) Math.sin(d * Math.PI / 8.0);
                    float olhar = (float) Math.hypot(alvo[0] - jx, alvo[1] - jy);
                    float wx = (X - jx) / distancia;
                    float wy = (Y - jy) / distancia;
                    for (int i = 0; i < parada.length; i++) {
                        c.getDiedBoneTransforms()[i].set(parada[i]);
                    }
                    String osso = GoreEmpurrao.ossoAtingido(c, jx + (alvo[0] - jx) / olhar * distancia, jy + (alvo[1] - jy) / olhar * distancia);
                    if (osso == null) {
                        parados++;
                        n++;
                        continue;
                    }
                    GoreEmpurrao.empurrarCadaver(c, osso, wx, wy, true, n % 2 == 0 ? 1.0f : 3.0f, 101L * (1 + n % 3), false);
                    atualizar(empurrado, c.getDiedBoneTransforms());
                    float[][] depois = pontas(empurrado, pele, 0.7f);
                    int k = !osso.contains("_L_") && !osso.contains("_R_") ? 0 : (osso.contains("_L_") ? 1 : 2) + (osso.matches(".*(Thigh|Calf|Foot)") ? 2 : 0);
                    float dx = depois[k][0] - antes[k][0];
                    float dy = depois[k][1] - antes[k][1];
                    n++;
                    parados += Math.hypot(dx, dy) < 1.0e-4 ? 1 : 0;
                    contra += dx * wx + dy * wy < -1.0e-4f ? 1 : 0;
                    if (dx * wx + dy * wy < -1.0e-4f) {
                        porOsso.merge(osso, 1, Integer::sum);
                        quanto = Math.max(quanto, -(dx * wx + dy * wy) * 100.0);
                    }
                    boolean furou = false;
                    for (int i = 0; i < PONTAS.length; i++) {
                        furou |= depois[i][2] < -DOIS_CM && antes[i][2] >= -DOIS_CM;
                    }
                    fura += furou ? 1 : 0;
                }
            }
        }
        conferir("empurrao_segue_o_golpe_no_corpo_desenhado", contra <= 0.03 * n && parados < 0.2 * n, "golpes=" + n + " contra=" + pct(contra, n) + " parados=" + pct(parados, n) + " de_casa_no_pior=" + String.format(Locale.ROOT, "%.1f", quanto) + " por_osso=" + porOsso);
        conferir("empurrao_nao_fura_o_chao", fura <= 0.005 * n, "fura=" + pct(fura, n));
    }

    private static void atualizar(AnimationPlayer jogador, TwistableBoneTransform[] pose) throws Exception {
        for (int i = 0; i < pose.length; i++) {
            jogador.boneTransforms[i].set(pose[i]);
        }
        Method m = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        m.setAccessible(true);
        m.invoke(jogador);
    }

    private static float[][] pontas(AnimationPlayer jogador, SkinningData pele, float angulo) {
        float[][] p = new float[PONTAS.length][];
        for (int i = 0; i < p.length; i++) {
            p[i] = noMundo(jogador, pele, PONTAS[i], GoreEmpurrao.PONTA.get(PONTAS[i]), angulo);
        }
        return p;
    }

    private static void envelope(List<float[][]> poses) throws Exception {
        String[] nomes = GoreEmpurrao.nomes(GorePose.esqueletoDoJogo().boneIndices, poses.get(0).length);
        double soma = 0.0;
        int n = 0;
        double volta = 0.0;
        for (float[][] o : poses) {
            TwistableBoneTransform[] pose = ossos(o);
            float[][] rot = GoreEmpurrao.lerPose(pose)[0];
            for (int i = 0; i < rot.length; i++) {
                if (GoreEnvelopeDados.JUNTAS.containsKey(nomes[i])) {
                    soma += GoreEmpurrao.excesso(nomes[i], GoreEmpurrao.local(rot[i]));
                    n++;
                }
            }
            GoreEmpurrao.escrever(pose, rot);
            float[][] antes = GorePose.posicoesNoModelo(ossos(o), GorePose.esqueletoDoJogo().skeletonHierarchy);
            float[][] depois = GorePose.posicoesNoModelo(pose, GorePose.esqueletoDoJogo().skeletonHierarchy);
            for (int i = 0; i < antes.length; i++) {
                for (int k = 0; k < 3; k++) {
                    volta = Math.max(volta, Math.abs(antes[i][k] - depois[i][k]));
                }
            }
        }
        conferir("juntas_da_pose_do_jogo_cabem_no_envelope", n > 0 && soma / n < 2.0, String.format(Locale.ROOT, "excesso_medio_graus=%.2f juntas=%d", soma / n, n));
        conferir("ler_e_gravar_nao_muda_a_pose", volta < 1.0e-5, "erro=" + volta);
    }

    private static void sombra(SkinningData pele, List<float[][]> poses) throws Exception {
        double pior = 0.0;
        double piorGravada = 0.0;
        int n = 0;
        int cabecas = 0;
        for (float[][] o : poses) {
            for (float angulo : ANGULOS) {
                AnimationPlayer jogador = jogadorNaPose(ossos(o), pele);
                List<String> marcas = new ArrayList<>(List.of("pescoco_parte_50", "antebracoE_parte_50", "antebracoD_parte_90", "canelaE_parte_10", "canelaD_parte_90", "coxaE_parte_50", "bracoD_parte_50"));
                GoreCabeca.PLANOS.keySet().forEach(plano -> marcas.add("cabeca_parte_" + plano));
                for (String marca : marcas) {
                    GoreCorteLivre.Pedido peca = GoreCorteLivre.daMarca("SMBGORE_Livre_" + marca);
                    IsoDeadBody gravado = corpo(o, pele, angulo, "SMBGORE_Livre_" + marca);
                    GoreSombra.procurarOsso(gravado);
                    boolean cabeca = marca.startsWith("pescoco") || marca.startsWith("cabeca");
                    float[] m = cabeca ? meioDaCabeca(peca, jogador, pele) : GoreSombra.lugar(peca, osso -> {
                        Integer i = pele.boneIndices.get(osso);
                        return i == null ? null : new float[] {jogador.getModelTransformAt(i).m03, 0.0f, jogador.getModelTransformAt(i).m23};
                    });
                    cabecas += cabeca ? 1 : 0;
                    float[] certo = peloJogo(m[0], 0.0f, m[1], angulo);
                    IsoDeadBody c = cadaver(ossos(o), X, Y, angulo);
                    GoreSombra.desenhado(jogador, c, peca);
                    pior = Math.max(pior, Math.hypot(GoreSombra.x(c, X) - certo[0], GoreSombra.y(c, Y) - certo[1]));
                    piorGravada = Math.max(piorGravada, Math.hypot(GoreSombra.x(gravado, X) - GoreSombra.x(c, X), GoreSombra.y(gravado, Y) - GoreSombra.y(c, Y)));
                    n++;
                }
            }
        }
        conferir("sombra_debaixo_do_pedaco_que_o_jogo_desenha", pior <= 0.035 && cabecas == 9 * ANGULOS.length * poses.size(), String.format(Locale.ROOT, "casos=%d da_cabeca=%d pior_casas=%.4f", n, cabecas, pior));
        conferir("sombra_da_pose_gravada_no_mesmo_lugar", piorGravada <= 0.01, String.format(Locale.ROOT, "pior=%.5f", piorGravada));
    }

    private static float[] meioDaCabeca(GoreCorteLivre.Pedido peca, AnimationPlayer jogador, SkinningData pele) {
        int osso = pele.boneIndices.get("Bip01_Head");
        Matrix4f desenho = Matrix4f.mul(pele.boneOffset.get(osso), jogador.getModelTransformAt(osso), new Matrix4f());
        float[] plano = peca.plano() == null ? null : GoreVoo3D.planoNoBind(pele, peca.plano(), false);
        float[] menor = {Float.MAX_VALUE, Float.MAX_VALUE};
        float[] maior = {-Float.MAX_VALUE, -Float.MAX_VALUE};
        for (float[] s : GorePreFratura.sitios(false, GoreCabeca.NA_MARCA)) {
            if (plano != null && s[0] * plano[0] + s[1] * plano[1] + s[2] * plano[2] <= plano[3]) {
                continue;
            }
            org.lwjgl.util.vector.Vector4f p = zombie.core.skinnedmodel.HelperFunctions.transform(desenho, new org.lwjgl.util.vector.Vector4f(s[0], s[1], s[2], 1.0f),
                    new org.lwjgl.util.vector.Vector4f());
            menor = new float[] {Math.min(menor[0], p.x), Math.min(menor[1], p.z)};
            maior = new float[] {Math.max(maior[0], p.x), Math.max(maior[1], p.z)};
        }
        return new float[] {(menor[0] + maior[0]) / 2.0f, (menor[1] + maior[1]) / 2.0f};
    }

    private static String pct(int a, int n) {
        return String.format(Locale.ROOT, "%.2f%%", 100.0 * a / n);
    }

    private static <T> T semConstrutor(Class<T> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field u = classe.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        return tipo.cast(classe.getMethod("allocateInstance", Class.class).invoke(u.get(null), tipo));
    }

    static AiScene cenaDeAnimacao(Path arquivo) throws Exception {
        return Jassimp.importFile(arquivo.toString(), EnumSet.of(AiPostProcessSteps.MAKE_LEFT_HANDED, AiPostProcessSteps.REMOVE_REDUNDANT_MATERIALS));
    }

    static SkinningData esqueletoHumano() throws Exception {
        return esqueletoDe(media.resolve("models_X/Skinned/MaleBody.x"));
    }

    static SkinningData esqueletoDe(Path arquivo) throws Exception {
        AiScene cena = Jassimp.importFile(arquivo.toString(), EnumSet.of(AiPostProcessSteps.FIND_INSTANCES, AiPostProcessSteps.MAKE_LEFT_HANDED,
                AiPostProcessSteps.LIMIT_BONE_WEIGHTS, AiPostProcessSteps.TRIANGULATE, AiPostProcessSteps.OPTIMIZE_MESHES,
                AiPostProcessSteps.REMOVE_REDUNDANT_MATERIALS, AiPostProcessSteps.JOIN_IDENTICAL_VERTICES));
        ProcessedAiSceneParams p = ProcessedAiSceneParams.create();
        p.scene = cena;
        p.mode = JAssImpImporter.LoadMode.AnimationOnly;
        ProcessedAiScene processada = ProcessedAiScene.process(p);
        ModelMesh malha = new ModelMesh(new AssetPath("skinned/malebody"), MeshAssetManager.instance, paramsDaMalha());
        processada.applyToMesh(malha, JAssImpImporter.LoadMode.AnimationOnly, false, null);
        return malha.skinningData;
    }

    static AnimationClip clipe(Path arquivo, SkinningData esqueleto) throws Exception {
        ProcessedAiSceneParams p = ProcessedAiSceneParams.create();
        p.scene = cenaDeAnimacao(arquivo);
        p.mode = JAssImpImporter.LoadMode.AnimationOnly;
        p.skinnedTo = esqueleto;
        ProcessedAiScene processada = ProcessedAiScene.process(p);
        AnimationAsset bem = new AnimationAsset(new AssetPath(arquivo.getFileName().toString()), AnimationAssetManager.instance, null);
        processada.applyToAnimation(bem);
        if (bem.animationClips.size() != 1) {
            throw new IllegalStateException(arquivo + ": " + bem.animationClips.keySet());
        }
        return bem.animationClips.values().iterator().next();
    }

    static void ligarNoGerente(SkinningData esqueleto) throws Exception {
        ModelMesh malha = new ModelMesh(new AssetPath("skinned/malebody"), MeshAssetManager.instance, paramsDaMalha());
        malha.skinningData = esqueleto;
        Field campo = ModelManager.class.getDeclaredField("animModel");
        campo.setAccessible(true);
        campo.set(ModelManager.instance, malha);
    }

    private static ModelMesh.MeshAssetParams paramsDaMalha() {
        ModelMesh.MeshAssetParams p = new ModelMesh.MeshAssetParams();
        p.isStatic = false;
        return p;
    }

    static Field campo(Class<?> classe, String nome) throws NoSuchFieldException {
        for (Class<?> c = classe; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(nome);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException erro) {
                continue;
            }
        }
        throw new NoSuchFieldException(classe + "." + nome);
    }

    static IsoDeadBody cadaver(TwistableBoneTransform[] pose, float x, float y, float angulo) throws Exception {
        IsoDeadBody corpo = semConstrutor(IsoDeadBody.class);
        campo(IsoDeadBody.class, "diedBoneTransforms").set(corpo, pose);
        campo(IsoDeadBody.class, "angle").setFloat(corpo, angulo);
        campo(IsoDeadBody.class, "x").setFloat(corpo, x);
        campo(IsoDeadBody.class, "y").setFloat(corpo, y);
        return corpo;
    }

    static AnimationPlayer jogadorNaPose(TwistableBoneTransform[] pose, SkinningData esqueleto) throws Exception {
        Constructor<AnimationPlayer> c = AnimationPlayer.class.getDeclaredConstructor();
        c.setAccessible(true);
        AnimationPlayer jogador = c.newInstance();
        campo(AnimationPlayer.class, "skinningData").set(jogador, esqueleto);
        AnimatorsBoneTransform[] ossos = new AnimatorsBoneTransform[pose.length];
        Matrix4f[] modelo = new Matrix4f[pose.length];
        for (int i = 0; i < pose.length; i++) {
            ossos[i] = AnimatorsBoneTransform.alloc();
            ossos[i].set(pose[i]);
            modelo[i] = new Matrix4f();
        }
        campo(AnimationPlayer.class, "boneTransforms").set(jogador, ossos);
        campo(AnimationPlayer.class, "modelTransforms").set(jogador, modelo);
        Method m = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        m.setAccessible(true);
        m.invoke(jogador);
        return jogador;
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println("MESA|" + GorePoseDoCorpoMesa.nome + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
