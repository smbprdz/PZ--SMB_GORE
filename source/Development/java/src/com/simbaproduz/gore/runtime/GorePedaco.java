package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.HelperFunctions;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;

public final class GorePedaco {
    static final String CLIPE_DE_COSTAS = "Zombie_Idle_FloorOnBack";
    static final String CLIPE_DE_BRUCOS = "Zombie_Idle_FloorOnFront";
    static final float CM_POR_UNIDADE = 150.0f;
    static final float CM_POR_ANDAR = 244.94897f;
    static final float RAIO_DO_BRACO = 0.035f;
    static final float RAIO_DA_MAO = 0.03f;
    static final float RAIO_DA_COXA = 0.055f;
    static final float RAIO_DA_CANELA = 0.045f;
    static final float RAIO_DO_CALCANHAR = 0.06f;
    static final float RAIO_DO_PE = 0.03f;
    static final float RAIO_DO_CORTE_DA_CINTURA = 0.08f;
    static final float RAIO_DA_PELVE = 0.075f;
    static final Map<String, String[]> CADEIA = Map.ofEntries(
            Map.entry("Bip01_L_UpperArm", new String[] {"Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_L_Finger0"}),
            Map.entry("Bip01_R_UpperArm", new String[] {"Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_R_Finger0"}),
            Map.entry("Bip01_L_Forearm", new String[] {"Bip01_L_Hand", "Bip01_L_Finger0"}),
            Map.entry("Bip01_R_Forearm", new String[] {"Bip01_R_Hand", "Bip01_R_Finger0"}),
            Map.entry("Bip01_L_Hand", new String[] {"Bip01_L_Finger0"}),
            Map.entry("Bip01_R_Hand", new String[] {"Bip01_R_Finger0"}),
            Map.entry("Bip01_L_Thigh", new String[] {"Bip01_L_Calf", "Bip01_L_Foot", "Bip01_L_Toe0"}),
            Map.entry("Bip01_R_Thigh", new String[] {"Bip01_R_Calf", "Bip01_R_Foot", "Bip01_R_Toe0"}),
            Map.entry("Bip01_L_Calf", new String[] {"Bip01_L_Foot", "Bip01_L_Toe0"}),
            Map.entry("Bip01_R_Calf", new String[] {"Bip01_R_Foot", "Bip01_R_Toe0"}),
            Map.entry("Bip01_L_Foot", new String[] {"Bip01_L_Toe0"}),
            Map.entry("Bip01_R_Foot", new String[] {"Bip01_R_Toe0"}));
    static final String SEM_MARCAS = "-";
    static final String CHAVE_DO_DONO = "SMBGORE_voo_dono";
    private static final Map<IsoDeadBody, IsoZombie> DONOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long pousados;
    private static volatile long posados;
    private static volatile long assentados;
    private static volatile long semPose;
    private static volatile long posesGuardadas;
    private static volatile long posesRefeitas;
    private static volatile float alturaMaximaCm = Float.NaN;
    private static volatile float alturaMinimaCm = Float.NaN;
    private static volatile long falhas;

    private GorePedaco() {
    }

    static String contagem() {
        return "pedacos_posados=" + posados + " pedacos_assentados=" + assentados + " pedacos_sem_pose=" + semPose + " poses_guardadas=" + posesGuardadas + " poses_refeitas=" + posesRefeitas + " pedacos_pousados=" + pousados + " pedaco_altura_max_cm="
                + (Float.isNaN(alturaMaximaCm) ? "-" : String.valueOf(Math.round(alturaMaximaCm * 10.0f) / 10.0f)) + " pedaco_altura_min_cm="
                + (Float.isNaN(alturaMinimaCm) ? "-" : String.valueOf(Math.round(alturaMinimaCm * 10.0f) / 10.0f)) + " pedaco_falhas=" + falhas;
    }

    static void dono(IsoDeadBody parte, IsoZombie zumbi) {
        DONOS.put(parte, zumbi);
    }

    static IsoZombie donoDe(IsoDeadBody parte) {
        IsoZombie proprio = DONOS.get(parte);
        if (proprio != null) {
            return proprio;
        }
        Object id = parte.hasModData() ? parte.getModData().rawget(CHAVE_DO_DONO) : null;
        return id instanceof Double d ? GoreRede.zumbi(d.intValue()) : null;
    }

    static boolean posar(IsoDeadBody parte) {
        try {
            SkinningData pele = GorePose.esqueletoDoJogo();
            TwistableBoneTransform[] pose = GorePose.poseFinal(parte.isFallOnFront() ? CLIPE_DE_BRUCOS : CLIPE_DE_COSTAS);
            if (pele == null || pose == null) {
                semPose++;
                return false;
            }
            float menor = maisBaixo(pontos(parte, GoreVoo3D.ossos(pose, pele), pele));
            if (Float.isNaN(menor)) {
                semPose++;
                return false;
            }
            baixar(pose, menor);
            GorePose.gravarOssos(parte, GorePose.noVisual(pose, parte));
            parte.ragdollFall = true;
            posados++;
            return true;
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    static final class OssoSolto extends TwistableBoneTransform {
        OssoSolto(TwistableBoneTransform doJogo) {
            set(doJogo);
        }
    }

    public static Object copiarPose(Object corpo) {
        try {
            if (!GoreChave.ligado() || !(corpo instanceof IsoDeadBody c) || !c.ragdollFall
                    || !GoreParte.ehParte(c) && GoreRegistro.marcas(c).equals(SEM_MARCAS)) {
                return null;
            }
            TwistableBoneTransform[] ossos = c.getDiedBoneTransforms();
            if (ossos == null || ossos.length == 0) {
                return null;
            }
            TwistableBoneTransform[] copia = new TwistableBoneTransform[ossos.length];
            for (int i = 0; i < copia.length; i++) {
                copia[i] = new OssoSolto(ossos[i]);
            }
            return copia;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    public static void devolverPose(Object corpo, Object pose) {
        try {
            if (pose instanceof TwistableBoneTransform[] ossos && corpo instanceof IsoDeadBody c && c.getDiedBoneTransforms() == null) {
                GorePose.gravarOssos(c, ossos);
                posesGuardadas++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void posarSePerdeu(IsoDeadBody parte) {
        TwistableBoneTransform[] ossos = parte.getDiedBoneTransforms();
        if (parte.ragdollFall && (ossos == null || ossos.length == 0) && posar(parte)) {
            posesRefeitas++;
        }
    }

    static boolean assentar(IsoDeadBody parte) {
        try {
            return assentar(parte, GorePose.esqueletoDaPose(parte));
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    static boolean assentar(IsoDeadBody parte, SkinningData pele) {
        TwistableBoneTransform[] pose = parte.getDiedBoneTransforms();
        float menor = pose == null || pele == null || pose.length != pele.numBones() ? Float.NaN
                : maisBaixo(pontos(parte, GoreVoo3D.ossos(pose, pele), pele));
        if (Float.isNaN(menor)) {
            semPose++;
            return false;
        }
        baixar(pose, menor);
        assentados++;
        return true;
    }

    static void baixar(TwistableBoneTransform[] pose, float altura) {
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        pose[0].getPRS(p, q, s);
        p.y -= altura;
        pose[0].set(p, q, s);
    }

    static float maisBaixo(List<float[]> pontos) {
        float menor = Float.NaN;
        for (float[] p : pontos) {
            float y = p[1] - p[3];
            menor = Float.isNaN(menor) ? y : Math.min(menor, y);
        }
        return menor;
    }

    static float alturaNoPouso(IsoDeadBody parte) {
        TwistableBoneTransform[] pose = parte.getDiedBoneTransforms();
        SkinningData pele;
        try {
            pele = GorePose.esqueletoDaPose(parte);
        } catch (ReflectiveOperationException erro) {
            return Float.NaN;
        }
        if (pose == null || pele == null) {
            return Float.NaN;
        }
        float menor = maisBaixo(pontos(parte, GoreVoo3D.ossos(pose, pele), pele));
        float andar = parte.getZ() - (float) Math.floor(parte.getZ() + 1.0e-4f);
        return Float.isNaN(menor) ? Float.NaN : andar * CM_POR_ANDAR + menor * CM_POR_UNIDADE;
    }

    static void pousou(IsoDeadBody parte) {
        try {
            float cm = alturaNoPouso(parte);
            if (Float.isNaN(cm)) {
                return;
            }
            pousados++;
            alturaMaximaCm = Float.isNaN(alturaMaximaCm) ? cm : Math.max(alturaMaximaCm, cm);
            alturaMinimaCm = Float.isNaN(alturaMinimaCm) ? cm : Math.min(alturaMinimaCm, cm);
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static float[] noOsso(Matrix4f[] m, SkinningData pele, String osso, float[] noBind) {
        Integer i = pele.boneIndices.get(osso);
        if (i == null || i >= m.length || pele.boneOffset == null || pele.boneOffset.size() <= i) {
            return null;
        }
        Matrix4f pelado = Matrix4f.mul(pele.boneOffset.get(i), m[i], new Matrix4f());
        Vector4f p = HelperFunctions.transform(pelado, new Vector4f(noBind[0], noBind[1], noBind[2], 1.0f), new Vector4f());
        return new float[] {p.x, p.y, p.z};
    }

    static List<float[]> pontos(IsoDeadBody parte, Matrix4f[] m, SkinningData pele) {
        List<float[]> saida = new ArrayList<>();
        GorePreFratura.Pedaco pedaco = GorePreFratura.doCorpo(parte);
        if (pedaco != null) {
            float[][] s = GorePreFratura.sitios(pedaco.feminino(), pedaco.regiao());
            String[] ossos = GorePreFratura.OSSOS.get(pedaco.regiao());
            String osso = ossos == null ? GoreCabeca.OSSO : ossos[0];
            for (int i = 0; s != null && i < s.length; i++) {
                boolean meu = pedaco.inteira() ? GorePreFratura.maisPerto(s, s[i], pedaco.celulas()) < pedaco.dentro() : pedaco.celulas().contains(i);
                float[] p = meu ? noOsso(m, pele, osso, s[i]) : null;
                if (p != null) {
                    saida.add(new float[] {p[0], p[1], p[2], 0.0f});
                }
            }
            return saida;
        }
        boolean feminino = parte.isFemale();
        for (GoreCorteLivre.Pedido p : GoreCorteLivre.pedidosDoVisual(parte.getHumanVisual())) {
            if (!p.parte()) {
                continue;
            }
            if (p.plano() != null || GoreCorte.naCabeca(p.osso())) {
                float[] plano = p.plano() == null ? null : GoreVoo3D.planoNoBind(pele, p.plano(), feminino);
                float[][] s = GorePreFratura.sitios(feminino, GoreCabeca.NA_MARCA);
                for (int i = 0; s != null && i < s.length; i++) {
                    if (plano == null || s[i][0] * plano[0] + s[i][1] * plano[1] + s[i][2] * plano[2] - plano[3] > 0.0f) {
                        float[] q = noOsso(m, pele, GoreCabeca.OSSO, s[i]);
                        if (q != null) {
                            saida.add(new float[] {q[0], q[1], q[2], 0.0f});
                        }
                    }
                }
                return saida;
            }
            if (GoreCorteLivre.OSSO_DA_CINTURA.equals(p.osso())) {
                cintura(saida, m, pele, p.fracao());
                return saida;
            }
            cadeia(saida, m, pele, p.osso(), p.fracao());
            return saida;
        }
        GoreCorte.Lido lido = GoreCorte.ler(parte, parte.getHumanVisual());
        String raiz = lido == null || lido.parte() == null ? null : GoreCorte.RAMO.get(lido.parte());
        if (raiz == null) {
            return saida;
        }
        if (GoreCabeca.OSSO.equals(raiz)) {
            float[][] s = GorePreFratura.sitios(feminino, GoreCabeca.NA_MARCA);
            for (int i = 0; s != null && i < s.length; i++) {
                float[] q = noOsso(m, pele, GoreCabeca.OSSO, s[i]);
                if (q != null) {
                    saida.add(new float[] {q[0], q[1], q[2], 0.0f});
                }
            }
            return saida;
        }
        cadeia(saida, m, pele, raiz, 0.0f);
        return saida;
    }

    static float raio(String osso) {
        if (osso.endsWith("_Thigh")) {
            return RAIO_DA_COXA;
        }
        if (osso.endsWith("_Calf")) {
            return RAIO_DA_CANELA;
        }
        if (osso.endsWith("_Foot")) {
            return RAIO_DO_CALCANHAR;
        }
        if (osso.endsWith("_Toe0")) {
            return RAIO_DO_PE;
        }
        if (osso.endsWith("_Hand") || osso.endsWith("_Finger0")) {
            return RAIO_DA_MAO;
        }
        return RAIO_DO_BRACO;
    }

    static void cintura(List<float[]> saida, Matrix4f[] m, SkinningData pele, float fracao) {
        float[] a = GoreVoo3D.posicao(m, pele, GoreCorteLivre.OSSO_DA_CINTURA);
        float[] b = GoreVoo3D.posicao(m, pele, "Bip01_Spine1");
        if (a != null && b != null) {
            saida.add(new float[] {a[0] + (b[0] - a[0]) * fracao, a[1] + (b[1] - a[1]) * fracao, a[2] + (b[2] - a[2]) * fracao,
                RAIO_DO_CORTE_DA_CINTURA});
        }
        float[] pelve = GoreVoo3D.posicao(m, pele, "Bip01_Pelvis");
        if (pelve != null) {
            saida.add(new float[] {pelve[0], pelve[1], pelve[2], RAIO_DA_PELVE});
        }
        cadeia(saida, m, pele, "Bip01_L_Thigh", 0.0f);
        cadeia(saida, m, pele, "Bip01_R_Thigh", 0.0f);
    }

    static void cadeia(List<float[]> saida, Matrix4f[] m, SkinningData pele, String raiz, float fracao) {
        float[] a = GoreVoo3D.posicao(m, pele, raiz);
        String[] resto = CADEIA.get(raiz);
        if (a == null || resto == null) {
            return;
        }
        float[] b = GoreVoo3D.posicao(m, pele, resto[0]);
        if (b != null) {
            float[] corte = {a[0] + (b[0] - a[0]) * fracao, a[1] + (b[1] - a[1]) * fracao, a[2] + (b[2] - a[2]) * fracao};
            saida.add(new float[] {corte[0], corte[1], corte[2], raio(raiz)});
        }
        for (String osso : resto) {
            float[] q = GoreVoo3D.posicao(m, pele, osso);
            if (q != null) {
                saida.add(new float[] {q[0], q[1], q[2], raio(osso)});
            }
        }
    }
}
