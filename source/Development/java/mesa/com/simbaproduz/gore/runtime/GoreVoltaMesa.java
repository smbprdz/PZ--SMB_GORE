package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.jassimp.JAssImpImporter;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;
import zombie.network.id.ObjectID;
import zombie.network.id.ObjectIDManager;
import zombie.network.id.ObjectIDType;

public final class GoreVoltaMesa {
    private static final String LIVRE = "SMBGORE_Livre_";
    private static final String[] PEDACOS = {"antebracoE_parte_90", "canelaE_parte_90", "antebracoD_parte_10", "canelaD_parte_10", "pescoco_parte_50",
        "bracoD_parte_50", "coxaE_parte_50", "cabeca_parte_meiaE"};
    private static final float X = 10688.31f;
    private static final float Y = 9788.12f;
    private static final float ANGULO = 2.3561945f;
    private static final float DOIS_CM = 2.0f / 150.0f;
    private static SkinningData pele;
    private static int falhas;

    private GoreVoltaMesa() {
    }

    public static void main(String[] args) throws Exception {
        for (java.lang.reflect.Method m : zombie.core.random.RandStandard.class.getMethods()) {
            if ("init".equals(m.getName()) && m.getParameterCount() == 0) {
                m.invoke(zombie.core.random.RandStandard.INSTANCE);
            }
        }
        Path media = GoreFixoNaPecaMesa.pastaDasRoupas().getParent().getParent();
        JAssImpImporter.Init();
        GorePoseDoCorpoMesa.campo(GorePoseDoCorpoMesa.class, "media").set(null, media);
        pele = GorePoseDoCorpoMesa.esqueletoHumano();
        GorePoseDoCorpoMesa.ligarNoGerente(pele);
        if (pele.animationClips == null) {
            pele.animationClips = new HashMap<>();
        }
        for (String nome : new String[] {GorePedaco.CLIPE_DE_COSTAS, GorePedaco.CLIPE_DE_BRUCOS}) {
            pele.animationClips.put(nome, GorePoseDoCorpoMesa.clipe(media.resolve("anims_X/Zombie/" + nome + ".x"), pele));
        }
        GoreChave.ligar(true);
        List<float[][]> mortes = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(media.resolve("anims_X/Zombie"))) {
            for (Path p : s.filter(f -> f.getFileName().toString().matches("Zombie_(Death|DeathBehind|FallLanding_Death|HitDeath_.*)\\.x")).sorted().toList()) {
                AnimationClip clipe = GorePoseDoCorpoMesa.clipe(p, pele);
                mortes.add(GorePose.ossosFinais(clipe, null, null, pele.numBones(), pele.boneIndices.get(GorePose.OSSO_DEFERIDO)));
            }
        }
        conferir("mortes_do_jogo", mortes.size() >= 15, "mortes=" + mortes.size());
        corpoInteiroFicaComoOJogoFaz(mortes.get(0));
        volta(mortes);
        corpoCortado(mortes);
        duasVoltas(mortes.get(1));
        saveAntigo(mortes);
        reserva(mortes.get(0));
        System.out.println(GorePedaco.contagem());
        System.out.println(falhas == 0 ? "MESA_VOLTA_PASS build=" + args[0] : "MESA_VOLTA_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void corpoInteiroFicaComoOJogoFaz(float[][] morte) throws Exception {
        IsoDeadBody c = corpo(morte, false);
        sair(c, true);
        IsoDeadBody v = carregar(gravar(c));
        conferir("o_jogo_perde_a_pose_do_corpo_inteiro_ao_sair_do_trecho", v.ragdollFall && ossos(v) == 0, "queda=" + v.ragdollFall + " ossos=" + ossos(v));
    }

    private static void volta(List<float[][]> mortes) throws Exception {
        double piorPose = 0.0;
        double piorSombra = 0.0;
        double piorDesenho = 0.0;
        double andouACabeca = 0.0;
        double andouAMao = 0.0;
        int semOssos = 0;
        int esperando = 0;
        int n = 0;
        for (float[][] morte : mortes) {
            for (String marca : PEDACOS) {
                IsoDeadBody c = corpo(morte, false, LIVRE + marca);
                GorePedaco.assentar(c, pele);
                float[][] antes = posicoes(c);
                float[] sombra = sombra(c);
                sair(c, true);
                IsoDeadBody v = carregar(gravar(c));
                GoreSemSaque.carregou(v);
                n++;
                if (ossos(v) != pele.numBones()) {
                    semOssos++;
                    float[][] padrao = padrao(false);
                    int cabeca = pele.boneIndices.get("Bip01_Head");
                    int mao = pele.boneIndices.get("Bip01_L_Hand");
                    andouACabeca = Math.max(andouACabeca, longe(antes[cabeca], padrao[cabeca]));
                    andouAMao = Math.max(andouAMao, longe(antes[mao], padrao[mao]));
                    float[] parada = sombra(v);
                    esperando += parada == null ? 1 : 0;
                    continue;
                }
                float[][] depois = posicoes(v);
                for (int i = 0; i < antes.length; i++) {
                    piorPose = Math.max(piorPose, longe(antes[i], depois[i]));
                }
                float[] agora = sombra(v);
                if (agora == null || sombra == null) {
                    esperando++;
                    continue;
                }
                piorSombra = Math.max(piorSombra, Math.hypot(sombra[0] - agora[0], sombra[1] - agora[1]));
                piorDesenho = Math.max(piorDesenho, longeDoDesenho(v, marca, agora));
            }
        }
        conferir("pedaco_volta_com_a_pose_em_que_ficou", semOssos == 0 && piorPose < 1.0e-3, String.format(Locale.ROOT,
                "casos=%d sem_ossos=%d pior_casas=%.5f; pela pose padrao a cabeca andaria ate %.2f casas e a mao ate %.2f", n, semOssos, piorPose, andouACabeca, andouAMao));
        conferir("sombra_do_pedaco_aparece_no_primeiro_quadro_da_volta", esperando == 0, "esperando=" + esperando + " de " + n);
        conferir("sombra_do_pedaco_no_mesmo_lugar_da_ida", esperando == 0 && piorSombra < 1.0e-3, String.format(Locale.ROOT, "pior_casas=%.5f", piorSombra));
        conferir("sombra_do_pedaco_debaixo_do_desenho", esperando == 0 && piorDesenho < DOIS_CM, String.format(Locale.ROOT, "pior_casas=%.5f", piorDesenho));
    }

    private static void corpoCortado(List<float[][]> mortes) throws Exception {
        double pior = 0.0;
        int semOssos = 0;
        for (float[][] morte : mortes) {
            IsoDeadBody c = corpo(morte, false, LIVRE + "pescoco_corpo_50", LIVRE + "antebracoE_corpo_90");
            float[][] antes = posicoes(c);
            sair(c, true);
            IsoDeadBody v = carregar(gravar(c));
            GoreSemSaque.carregou(v);
            if (ossos(v) != pele.numBones()) {
                semOssos++;
                continue;
            }
            float[][] depois = posicoes(v);
            for (int i = 0; i < antes.length; i++) {
                pior = Math.max(pior, longe(antes[i], depois[i]));
            }
        }
        conferir("corpo_cortado_volta_com_a_pose_em_que_ficou", semOssos == 0 && pior < 1.0e-3, "sem_ossos=" + semOssos + " de " + mortes.size() + " pior_casas=" + pior);
    }

    private static void duasVoltas(float[][] morte) throws Exception {
        IsoDeadBody c = corpo(morte, false, LIVRE + "antebracoE_parte_90");
        TwistableBoneTransform[] doJogo = c.getDiedBoneTransforms();
        float[][] antes = posicoes(c);
        sair(c, true);
        boolean soltos = true;
        for (TwistableBoneTransform osso : doJogo) {
            soltos &= osso.isFree();
        }
        conferir("os_ossos_do_jogo_sao_devolvidos_como_sempre", soltos, "ossos=" + doJogo.length);
        TwistableBoneTransform[] guardados = c.getDiedBoneTransforms();
        boolean proprios = guardados != null && guardados != doJogo;
        for (int i = 0; proprios && i < guardados.length; i++) {
            proprios = guardados[i] != doJogo[i] && guardados[i].getPoolReference() == null;
        }
        conferir("os_ossos_guardados_nao_sao_do_estoque_do_jogo", proprios, "guardados=" + (guardados == null ? 0 : guardados.length));
        String erro = "";
        IsoDeadBody v = c;
        try {
            sair(c, true);
            v = carregar(gravar(c));
            GoreSemSaque.carregou(v);
            sair(v, true);
            v = carregar(gravar(v));
            GoreSemSaque.carregou(v);
        } catch (Throwable t) {
            erro = String.valueOf(t);
        }
        double pior = ossos(v) == antes.length ? 0.0 : 9.0;
        float[][] depois = pior == 0.0 ? posicoes(v) : antes;
        for (int i = 0; i < antes.length; i++) {
            pior = Math.max(pior, longe(antes[i], depois[i]));
        }
        conferir("sair_e_voltar_de_novo_nao_quebra_nem_muda", erro.isEmpty() && pior < 1.0e-3, "erro=" + erro + " pior_casas=" + pior);
    }

    private static void saveAntigo(List<float[][]> mortes) throws Exception {
        for (boolean brucos : new boolean[] {false, true}) {
            int esperando = 0;
            int semOssos = 0;
            double pior = 0.0;
            double chao = 0.0;
            for (String marca : PEDACOS) {
                IsoDeadBody c = corpo(mortes.get(2), brucos, LIVRE + marca);
                sair(c, false);
                IsoDeadBody v = carregar(gravar(c));
                GoreSemSaque.carregou(v);
                semOssos += ossos(v) == pele.numBones() ? 0 : 1;
                float[] lugar = sombra(v);
                if (lugar == null) {
                    esperando++;
                    continue;
                }
                pior = Math.max(pior, longeDoDesenho(v, marca, lugar));
                chao = Math.max(chao, Math.abs(GorePedaco.maisBaixo(GorePedaco.pontos(v, GoreVoo3D.ossos(v.getDiedBoneTransforms(), pele), pele))));
            }
            conferir("pedaco_de_save_que_ja_perdeu_a_pose_ganha_uma_" + (brucos ? "de_brucos" : "de_costas"), semOssos == 0 && esperando == 0 && pior < DOIS_CM && chao < 1.0e-3,
                    String.format(Locale.ROOT, "sem_ossos=%d esperando=%d sombra_pior_casas=%.5f altura_do_chao=%.5f", semOssos, esperando, pior, chao));
        }
        IsoDeadBody cortado = corpo(mortes.get(2), false, LIVRE + "pescoco_corpo_50");
        sair(cortado, false);
        IsoDeadBody v = carregar(gravar(cortado));
        GoreSemSaque.carregou(v);
        conferir("corpo_cortado_de_save_antigo_fica_como_o_jogo_desenha", ossos(v) == 0, "ossos=" + ossos(v));
    }

    private static void reserva(float[][] morte) throws Exception {
        GoreChave.ligar(false);
        IsoDeadBody c = corpo(morte, false, LIVRE + "antebracoE_parte_90");
        sair(c, true);
        conferir("com_o_mod_desligado_o_corpo_fica_como_o_jogo_faz", ossos(c) == 0, "ossos=" + ossos(c));
        GoreChave.ligar(true);
        IsoDeadBody semQueda = corpo(morte, false, LIVRE + "antebracoE_parte_90");
        semQueda.ragdollFall = false;
        sair(semQueda, true);
        conferir("corpo_que_o_jogo_nao_grava_com_pose_nao_ganha_ossos", ossos(semQueda) == 0, "ossos=" + ossos(semQueda));
    }

    private static float[][] padrao(boolean brucos) throws Exception {
        TwistableBoneTransform[] pose = GorePose.poseFinal(brucos ? GorePedaco.CLIPE_DE_BRUCOS : GorePedaco.CLIPE_DE_COSTAS);
        return GorePose.posicoesNoModelo(pose, pele.skeletonHierarchy);
    }

    private static double longeDoDesenho(IsoDeadBody v, String marca, float[] lugar) throws Exception {
        AnimationPlayer jogador = GorePoseDoCorpoMesa.jogadorNaPose(v.getDiedBoneTransforms(), pele);
        IsoDeadBody solto = corpo(null, v.isFallOnFront(), LIVRE + marca);
        GoreSombra.desenhado(jogador, solto, GoreCorteLivre.daMarca(LIVRE + marca));
        return Math.hypot(GoreSombra.x(solto, X) - lugar[0], GoreSombra.y(solto, Y) - lugar[1]);
    }

    private static float[] sombra(IsoDeadBody c) {
        GoreSombra.doCadaver(c, null);
        return GoreSombra.esperando(c) ? null : new float[] {GoreSombra.x(c, X), GoreSombra.y(c, Y)};
    }

    private static float[][] posicoes(IsoDeadBody c) {
        return GorePose.posicoesNoModelo(c.getDiedBoneTransforms(), pele.skeletonHierarchy);
    }

    private static double longe(float[] a, float[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    private static int ossos(IsoDeadBody c) {
        return c.getDiedBoneTransforms() == null ? 0 : c.getDiedBoneTransforms().length;
    }

    private static void sair(IsoDeadBody c, boolean comOMod) throws Exception {
        IsoDeadBody.class.getMethod(comOMod ? GoreCarregadorComSaida.SAIDA + "$comEncaixe" : GoreCarregadorComSaida.SAIDA).invoke(c);
    }

    private static ByteBuffer gravar(IsoDeadBody c) throws Exception {
        ByteBuffer dados = ByteBuffer.allocate(1 << 20);
        c.save(dados, false);
        dados.flip();
        dados.get();
        dados.get();
        return dados;
    }

    private static IsoDeadBody carregar(ByteBuffer dados) throws Exception {
        IsoDeadBody c = vazio();
        c.load(dados, zombie.iso.IsoWorld.getWorldVersion(), false);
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
        return c;
    }

    private static IsoDeadBody corpo(float[][] o, boolean brucos, String... marcas) throws Exception {
        IsoDeadBody c = vazio();
        if (o != null) {
            TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(o.length);
            for (int i = 0; i < o.length; i++) {
                pose[i].set(new Vector3f(o[i][0], o[i][1], o[i][2]), new Quaternion(o[i][3], o[i][4], o[i][5], o[i][6]), new Vector3f(o[i][7], o[i][8], o[i][9]));
            }
            por(c, "diedBoneTransforms", pose);
            c.ragdollFall = true;
        }
        c.setFallOnFront(brucos);
        HumanVisual visual = new HumanVisual(c);
        por(c, "baseVisual", visual);
        for (String marca : marcas) {
            ItemVisual v = new ItemVisual();
            v.setClothingItemName(marca);
            visual.getBodyVisuals().add(v);
        }
        return c;
    }

    private static void por(Object dono, String nome, Object valor) throws Exception {
        Field f = GorePoseDoCorpoMesa.campo(dono.getClass(), nome);
        f.set(dono, valor);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println(nome + (ok ? "|ok|" : "|FALHOU|") + detalhe);
    }
}
