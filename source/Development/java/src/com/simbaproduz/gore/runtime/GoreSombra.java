package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;

public final class GoreSombra {
    static final String[] TIPOS = {"Livre_cabeca", "Livre_pescoco", "Livre_antebraco", "Livre_braco", "Coto_punho", "Coto_cotovelo",
        "Coto_tornozelo", "Coto_joelho", "Livre_cintura"};
    static final float[][] TAMANHOS = {{0.12f, 0.12f, 0.12f}, {0.13f, 0.15f, 0.15f}, {0.08f, 0.22f, 0.10f}, {0.09f, 0.35f, 0.12f},
        {0.07f, 0.10f, 0.06f}, {0.08f, 0.25f, 0.10f}, {0.07f, 0.13f, 0.08f}, {0.09f, 0.30f, 0.12f}, {0.22f, 0.45f, 0.30f}};
    static final String[][] OSSOS = {{"Bip01_Head", "Bip01_HeadNub"}, {"Bip01_Head", "Bip01_HeadNub"}, {"Bip01_#_Forearm", "Bip01_#_Hand"},
        {"Bip01_#_UpperArm", "Bip01_#_Forearm", "Bip01_#_Hand"}, {"Bip01_#_Hand"}, {"Bip01_#_Forearm", "Bip01_#_Hand"}, {"Bip01_#_Foot"},
        {"Bip01_#_Calf", "Bip01_#_Foot"}, {"Bip01_Pelvis", "Bip01_L_Calf", "Bip01_R_Calf"}};
    static final float[] PADRAO = {0.10f, 0.20f, 0.12f};
    static final float[] SEM_SOMBRA = {0.0f, 0.0f, 0.0f};
    private static final Map<IsoDeadBody, ShadowParams> FEITAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, float[]> NO_OSSO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, int[]> TENTATIVAS = Collections.synchronizedMap(new WeakHashMap<>());
    static final int TENTATIVAS_NO_OSSO = 600;
    private static volatile boolean sombraDoPedaco = true;
    private static volatile long ajustadas;
    private static volatile long noOsso;
    private static volatile long semPose;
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
        return "sombras_de_pedaco=" + ajustadas + " sombras_no_osso=" + noOsso + " sombras_sem_pose=" + semPose + " sombra_falhas=" + falhas;
    }

    public static ShadowParams doCadaver(Object corpo, ShadowParams doJogo) {
        try {
            if (!GoreChave.ligado() || !(corpo instanceof IsoDeadBody cadaver)) {
                return doJogo;
            }
            ShadowParams feita = FEITAS.get(cadaver);
            if (feita != null) {
                if (!NO_OSSO.containsKey(cadaver)) {
                    procurarOsso(cadaver);
                }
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

    private static void procurarOsso(IsoDeadBody cadaver) {
        int[] feitas = TENTATIVAS.computeIfAbsent(cadaver, c -> new int[1]);
        if (feitas[0] >= TENTATIVAS_NO_OSSO) {
            return;
        }
        feitas[0]++;
        String[] nomes = ossos(GoreRegistro.marcas(cadaver));
        float[] deslocamento = nomes == null ? null : GoreEmpurrao.deslocamentoDosOssos(cadaver, nomes);
        if (deslocamento != null) {
            NO_OSSO.put(cadaver, deslocamento);
            TENTATIVAS.remove(cadaver);
            noOsso++;
        } else if (feitas[0] == TENTATIVAS_NO_OSSO) {
            semPose++;
        }
    }

    public static boolean semMinimo(Object corpo, boolean doJogo) {
        return doJogo || corpo instanceof IsoDeadBody cadaver && FEITAS.containsKey(cadaver);
    }

    public static float x(Object corpo, float doJogo) {
        float[] d = corpo instanceof IsoDeadBody cadaver ? NO_OSSO.get(cadaver) : null;
        return d == null ? doJogo : doJogo + d[0];
    }

    public static float y(Object corpo, float doJogo) {
        float[] d = corpo instanceof IsoDeadBody cadaver ? NO_OSSO.get(cadaver) : null;
        return d == null ? doJogo : doJogo + d[1];
    }

    static int tipo(String marcas) {
        if (marcas != null) {
            for (String marca : marcas.split("\\+")) {
                if (!marca.contains("_parte") && !marca.startsWith("Coto_")) {
                    continue;
                }
                for (int i = 0; i < TIPOS.length; i++) {
                    if (marca.startsWith(TIPOS[i])) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    static float[] tamanho(String marcas) {
        int i = tipo(marcas);
        return i < 0 ? PADRAO : TAMANHOS[i];
    }

    static String[] ossos(String marcas) {
        int i = tipo(marcas);
        if (i < 0) {
            return null;
        }
        String marca = null;
        for (String m : marcas.split("\\+")) {
            if (m.startsWith(TIPOS[i]) && (m.contains("_parte") || m.startsWith("Coto_"))) {
                marca = m;
                break;
            }
        }
        String resto = marca.substring(TIPOS[i].length());
        String lado = resto.startsWith("D") || resto.startsWith("_D") ? "R" : "L";
        String[] nomes = new String[OSSOS[i].length];
        for (int k = 0; k < nomes.length; k++) {
            nomes[k] = OSSOS[i][k].replace("#", lado);
        }
        return nomes;
    }
}
