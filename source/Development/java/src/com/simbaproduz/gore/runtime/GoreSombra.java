package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.IntFunction;
import org.lwjgl.util.vector.Matrix4f;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;

public final class GoreSombra {
    record Forma(float[] tamanho, String... ossos) {
    }

    static final Forma CABECA = new Forma(new float[] {0.12f, 0.12f, 0.12f}, "Bip01_Head", "Bip01_HeadNub");
    static final Forma PESCOCO = new Forma(new float[] {0.13f, 0.15f, 0.15f}, "Bip01_Head", "Bip01_HeadNub");
    static final Forma CINTURA = new Forma(new float[] {0.22f, 0.45f, 0.30f}, "Bip01_Pelvis", "Bip01_L_Calf", "Bip01_R_Calf");
    static final Forma MAO = new Forma(new float[] {0.07f, 0.08f, 0.08f}, "Hand", "Finger0");
    static final Forma PE = new Forma(new float[] {0.07f, 0.105f, 0.105f}, "Foot", "Toe0");
    static final Map<String, Forma> MEMBROS = Map.of("Forearm", new Forma(new float[] {0.08f, 0.16f, 0.16f}, "Forearm", "Hand", "Finger0"),
            "UpperArm", new Forma(new float[] {0.09f, 0.235f, 0.235f}, "UpperArm", "Forearm", "Hand", "Finger0"),
            "Calf", new Forma(new float[] {0.09f, 0.21f, 0.21f}, "Calf", "Foot", "Toe0"),
            "Thigh", new Forma(new float[] {0.10f, 0.295f, 0.295f}, "Thigh", "Calf", "Foot", "Toe0"));
    static final float SO_A_PONTA = 0.85f;
    static final float[] PADRAO = {0.10f, 0.20f, 0.12f};
    static final float[] SEM_SOMBRA = {0.0f, 0.0f, 0.0f};
    static final int ESPERA_MAXIMA = 120;
    static final int MARCAS_GUARDADAS = 256;
    private static final Map<IsoDeadBody, ShadowParams> FEITAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, float[]> NO_OSSO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, float[]> NA_FIGURA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, float[]> NA_MARCA = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, float[]> antiga) {
            return size() > MARCAS_GUARDADAS;
        }
    });
    private static final Map<IsoDeadBody, Integer> ESPERA = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean sombraDoPedaco = true;
    private static volatile long ajustadas;
    private static volatile long noOsso;
    private static volatile long semPose;
    private static volatile long esperas;
    private static volatile long daFigura;
    private static volatile long desistencias;
    private static volatile long falhas;

    private GoreSombra() {
    }

    static void sombraDoPedaco(boolean valor) {
        if (sombraDoPedaco != valor) {
            sombraDoPedaco = valor;
            FEITAS.clear();
        }
    }

    static boolean sombraDoPedaco() {
        return sombraDoPedaco;
    }

    static String contagem() {
        return "sombras_de_pedaco=" + ajustadas + " sombras_no_osso=" + noOsso + " sombras_sem_pose=" + semPose + " sombras_esperando=" + esperas
                + " sombras_da_figura=" + daFigura + " sombras_sem_desenho=" + desistencias + " sombra_falhas=" + falhas;
    }

    public static ShadowParams doCadaver(Object corpo, ShadowParams doJogo) {
        try {
            if (!GoreChave.ligado() || !(corpo instanceof IsoDeadBody cadaver)) {
                return doJogo;
            }
            ShadowParams feita = FEITAS.get(cadaver);
            if (feita != null) {
                return feita;
            }
            if (!GoreParte.ehParte(cadaver)) {
                return doJogo;
            }
            String marcas = GoreRegistro.marcas(cadaver);
            float[] t = sombraDoPedaco ? tamanho(marcas) : SEM_SOMBRA;
            feita = new ShadowParams(t[0], t[1], t[2]);
            FEITAS.put(cadaver, feita);
            ajustadas++;
            procurarOsso(cadaver);
            return feita;
        } catch (Throwable erro) {
            falhas++;
            return doJogo;
        }
    }

    static void procurarOsso(IsoDeadBody cadaver) {
        NO_OSSO.remove(cadaver);
        if (GorePreFratura.doCorpo(cadaver) != null) {
            NO_OSSO.put(cadaver, new float[2]);
            return;
        }
        try {
            if (cadaver.ragdollFall) {
                GoreCorteLivre.Pedido peca = daPeca(GoreRegistro.marcas(cadaver));
                TwistableBoneTransform[] pose = cadaver.getDiedBoneTransforms();
                SkinningData esqueleto = GorePose.esqueletoDaPose(cadaver);
                Function<String, float[]> posicao = naPose(pose, esqueleto);
                Matrix4f[] ossos = posicao == null || !daCabeca(peca) ? null : GoreVoo3D.ossos(pose, esqueleto);
                float[] cabeca = ossos == null ? null : meioDaCabeca(peca, cadaver.isFemale(), esqueleto, i -> i < ossos.length ? ossos[i] : null);
                guardar(cadaver, cabeca != null ? cabeca : lugar(peca, posicao, GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual())));
            }
        } catch (ReflectiveOperationException erro) {
            falhas++;
        }
        semPose += NO_OSSO.containsKey(cadaver) ? 0 : 1;
    }

    static Function<String, float[]> naPose(TwistableBoneTransform[] pose, SkinningData esqueleto) {
        if (pose == null || esqueleto == null || esqueleto.boneIndices == null || esqueleto.skeletonHierarchy == null
                || pose.length != esqueleto.skeletonHierarchy.size()) {
            return null;
        }
        float[][] pos = GorePose.posicoesNoModelo(pose, esqueleto.skeletonHierarchy);
        return osso -> {
            Integer i = esqueleto.boneIndices.get(osso);
            return i == null || i >= pos.length ? null : pos[i];
        };
    }

    static void desenhado(AnimationPlayer jogador, Object dono, GoreCorteLivre.Pedido peca) {
        desenhado(jogador, dono, peca, List.of());
    }

    static void desenhado(AnimationPlayer jogador, Object dono, GoreCorteLivre.Pedido peca, List<GoreCorteLivre.Pedido> cortes) {
        if (!(dono instanceof IsoDeadBody cadaver) || peca == null || !peca.parte() || jogador.getSkinningData() == null
                || GorePreFratura.doCorpo(cadaver) != null) {
            return;
        }
        Map<String, Integer> indices = jogador.getSkinningData().boneIndices;
        float[] cabeca = !daCabeca(peca) ? null : meioDaCabeca(peca, cadaver.isFemale(), jogador.getSkinningData(),
                i -> i < jogador.getModelTransformsCount() ? jogador.getModelTransformAt(i) : null);
        float[] achado = cabeca != null ? cabeca : lugar(peca, osso -> {
            Integer i = indices.get(osso);
            return i == null || i >= jogador.getModelTransformsCount() ? null
                    : new float[] {jogador.getModelTransformAt(i).m03, 0.0f, jogador.getModelTransformAt(i).m23};
        }, cortes);
        guardar(cadaver, achado);
        guardarNaFigura(cadaver, achado);
    }

    private static void guardarNaFigura(IsoDeadBody cadaver, float[] noModelo) {
        if (noModelo == null || cadaver.ragdollFall) {
            return;
        }
        Object figura = cadaver.getAtlasTexture();
        if (figura != null) {
            NA_FIGURA.put(figura, noModelo);
        }
        NA_MARCA.put(aparencia(cadaver), noModelo);
    }

    private static String aparencia(IsoDeadBody cadaver) {
        return GoreRegistro.marcas(cadaver) + (cadaver.isFemale() ? "|F" : "|M") + (cadaver.isFallOnFront() ? "|brucos" : "|costas");
    }

    private static void procurarNaFigura(IsoDeadBody cadaver) {
        Object figura = cadaver.getAtlasTexture();
        if (figura == null) {
            return;
        }
        float[] lugar = NA_FIGURA.get(figura);
        if (lugar != null) {
            daFigura++;
        } else if (ESPERA.merge(cadaver, 1, Integer::sum) >= ESPERA_MAXIMA) {
            desistencias++;
            lugar = NA_MARCA.getOrDefault(aparencia(cadaver), new float[2]);
        }
        guardar(cadaver, lugar);
    }

    static boolean daCabeca(GoreCorteLivre.Pedido peca) {
        return peca != null && (peca.plano() != null || GoreCorte.naCabeca(peca.osso()));
    }

    static float[] meioDaCabeca(GoreCorteLivre.Pedido peca, boolean feminino, SkinningData esqueleto, IntFunction<Matrix4f> desenho) {
        Integer i = esqueleto.boneIndices.get(GoreCabeca.OSSO);
        float[][] sitios = i == null || esqueleto.boneOffset == null || esqueleto.boneOffset.size() <= i ? null
                : GorePreFratura.sitios(feminino, GoreCabeca.NA_MARCA);
        float[] plano = sitios == null || peca.plano() == null ? null : GoreVoo3D.planoNoBind(esqueleto, peca.plano(), feminino);
        float[] meio = sitios == null || peca.plano() != null && plano == null ? null : GoreVoo3D.media(sitios, k -> plano == null
                || sitios[k][0] * plano[0] + sitios[k][1] * plano[1] + sitios[k][2] * plano[2] - plano[3] > 0.0f);
        Matrix4f osso = meio == null ? null : desenho.apply(i);
        if (osso == null) {
            return null;
        }
        float[] p = GoreCorte.centroNoModelo(esqueleto.boneOffset.get(i), osso, meio);
        return new float[] {p[0], p[2]};
    }

    private static void guardar(IsoDeadBody cadaver, float[] noModelo) {
        if (noModelo != null && NO_OSSO.put(cadaver, noModelo) == null) {
            noOsso++;
        }
    }

    static float[] lugar(GoreCorteLivre.Pedido peca, Function<String, float[]> posicao) {
        return lugar(peca, posicao, List.of());
    }

    static float[] lugar(GoreCorteLivre.Pedido peca, Function<String, float[]> posicao, List<GoreCorteLivre.Pedido> cortes) {
        if (peca == null || posicao == null) {
            return null;
        }
        float[] soma = new float[3];
        boolean membro = peca.plano() == null && GoreCorteLivre.OSSOS_DOS_MEMBROS.contains(peca.osso());
        for (String osso : ossos(peca)) {
            somar(soma, membro && osso.equals(peca.osso()) ? null : posicao.apply(osso));
            GoreCorteLivre.Pedido fim = membro ? corteNoOsso(osso, cortes) : null;
            if (fim != null) {
                somar(soma, noCorte(fim, posicao));
                break;
            }
        }
        somar(soma, membro ? noCorte(peca, posicao) : null);
        return soma[2] == 0.0f ? null : new float[] {soma[0] / soma[2], soma[1] / soma[2]};
    }

    private static GoreCorteLivre.Pedido corteNoOsso(String osso, List<GoreCorteLivre.Pedido> cortes) {
        for (GoreCorteLivre.Pedido p : cortes) {
            if (!p.parte() && p.plano() == null && osso.equals(p.osso())) {
                return p;
            }
        }
        return null;
    }

    private static float[] noCorte(GoreCorteLivre.Pedido corte, Function<String, float[]> posicao) {
        float[] raiz = posicao.apply(corte.osso());
        if (!corte.parte() && GoreCorte.endireita(corte)) {
            return raiz;
        }
        float[] filho = posicao.apply(GoreCorteLivre.FILHO.get(corte.osso()));
        return raiz == null || filho == null ? null
                : new float[] {raiz[0] + (filho[0] - raiz[0]) * corte.fracao(), 0.0f, raiz[2] + (filho[2] - raiz[2]) * corte.fracao()};
    }

    private static void somar(float[] soma, float[] ponto) {
        if (ponto != null) {
            soma[0] += ponto[0];
            soma[1] += ponto[2];
            soma[2]++;
        }
    }

    public static boolean esperando(Object corpo) {
        if (!sombraDoPedaco || !(corpo instanceof IsoDeadBody cadaver) || !FEITAS.containsKey(cadaver)) {
            return false;
        }
        float[] noOssoDele = NO_OSSO.get(cadaver);
        if (noOssoDele != null) {
            Object figura = cadaver.ragdollFall ? null : cadaver.getAtlasTexture();
            if (figura != null) {
                NA_FIGURA.putIfAbsent(figura, noOssoDele);
            }
            return false;
        }
        esperas++;
        procurarNaFigura(cadaver);
        return true;
    }

    public static boolean semMinimo(Object corpo, boolean doJogo) {
        return doJogo || corpo instanceof IsoDeadBody cadaver && FEITAS.containsKey(cadaver);
    }

    public static float x(Object corpo, float doJogo) {
        float[] d = corpo instanceof IsoDeadBody cadaver ? NO_OSSO.get(cadaver) : null;
        return d == null ? doJogo : doJogo + GoreEmpurrao.aoMundo(d[0], d[1], ((IsoDeadBody) corpo).getAngle())[0];
    }

    public static float y(Object corpo, float doJogo) {
        float[] d = corpo instanceof IsoDeadBody cadaver ? NO_OSSO.get(cadaver) : null;
        return d == null ? doJogo : doJogo + GoreEmpurrao.aoMundo(d[0], d[1], ((IsoDeadBody) corpo).getAngle())[1];
    }

    static GoreCorteLivre.Pedido daPeca(String marcas) {
        GoreCorteLivre.Pedido antiga = null;
        for (String marca : marcas == null ? new String[0] : marcas.split("\\+")) {
            GoreCorteLivre.Pedido p = GoreCorte.pedidoDaMarca(GorePeca.PREFIXO + marca);
            if (p != null && p.parte()) {
                return p;
            }
            antiga = marca.startsWith("Coto_") ? GoreCorte.pedidoDaMarca(GorePeca.PREFIXO + marca + "_parte_") : antiga;
        }
        return antiga;
    }

    static Forma forma(GoreCorteLivre.Pedido peca) {
        if (peca == null || peca.plano() != null) {
            return peca == null ? null : CABECA;
        }
        String osso = peca.osso().substring(peca.osso().lastIndexOf('_') + 1);
        Forma membro = MEMBROS.get(osso);
        if (membro == null) {
            return "Neck".equals(osso) ? PESCOCO : GoreCorteLivre.OSSO_DA_CINTURA.equals(peca.osso()) ? CINTURA : null;
        }
        return peca.fracao() < SO_A_PONTA ? membro : "Forearm".equals(osso) ? MAO : "Calf".equals(osso) ? PE : membro;
    }

    static float[] tamanho(String marcas) {
        Forma f = forma(daPeca(marcas));
        return f == null ? PADRAO : f.tamanho();
    }

    static String[] ossos(String marcas) {
        GoreCorteLivre.Pedido peca = daPeca(marcas);
        return peca == null ? null : ossos(peca);
    }

    static String[] ossos(GoreCorteLivre.Pedido peca) {
        Forma f = forma(peca);
        String[] nomes = f == null ? new String[0] : f.ossos().clone();
        for (int k = 0; k < nomes.length; k++) {
            nomes[k] = nomes[k].startsWith("Bip01") ? nomes[k] : peca.osso().substring(0, "Bip01_L_".length()) + nomes[k];
        }
        return nomes;
    }
}
