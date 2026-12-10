package com.simbaproduz.gore.runtime;

import java.util.HashMap;
import java.util.Map;

final class GoreCorteTabela {
    record Ponto(String ramo, String referencia, float x, float y, float z) {
    }

    private static final Map<String, Ponto> PONTOS = new HashMap<>();

    static {
        p("ped_masc", "pescoco", "corpo", "Bip01_Head", "Bip01_Neck", -0.040961f, -0.000000f, -0.011370f);
        p("ped_masc", "pescoco", "parte", "Bip01_Head", "Bip01_Head", 0.069514f, 0.000000f, 0.003445f);
        p("ped_masc", "cotovelo_E", "corpo", "Bip01_L_Forearm", "Bip01_L_UpperArm", -0.009013f, 0.000923f, 0.005531f);
        p("ped_masc", "cotovelo_E", "parte", "Bip01_L_Forearm", "Bip01_L_Forearm", 0.109365f, -0.000615f, 0.014979f);
        p("ped_masc", "cotovelo_D", "corpo", "Bip01_R_Forearm", "Bip01_R_UpperArm", -0.009013f, -0.000922f, 0.005531f);
        p("ped_masc", "cotovelo_D", "parte", "Bip01_R_Forearm", "Bip01_R_Forearm", 0.109365f, 0.000615f, 0.014980f);
        p("ped_masc", "joelho_E", "corpo", "Bip01_L_Calf", "Bip01_L_Thigh", 0.007211f, -0.034084f, -0.004124f);
        p("ped_masc", "joelho_E", "parte", "Bip01_L_Calf", "Bip01_L_Calf", 0.183115f, -0.027902f, -0.059659f);
        p("ped_masc", "joelho_D", "corpo", "Bip01_R_Calf", "Bip01_R_Thigh", 0.007211f, 0.034084f, -0.004124f);
        p("ped_masc", "joelho_D", "parte", "Bip01_R_Calf", "Bip01_R_Calf", 0.183109f, 0.027766f, -0.059885f);
        p("ped_masc", "punho_E", "corpo", "Bip01_L_Hand", "Bip01_L_Forearm", 0.137061f, 0.000000f, 0.000001f);
        p("ped_masc", "punho_E", "parte", "Bip01_L_Hand", "Bip01_L_Hand", 0.068483f, -0.020811f, -0.022616f);
        p("ped_masc", "punho_D", "corpo", "Bip01_R_Hand", "Bip01_R_Forearm", 0.137062f, -0.000000f, 0.000000f);
        p("ped_masc", "punho_D", "parte", "Bip01_R_Hand", "Bip01_R_Hand", 0.068483f, 0.020809f, -0.022616f);
        p("ped_masc", "tornozelo_E", "corpo", "Bip01_L_Foot", "Bip01_L_Calf", 0.049189f, 0.005852f, 0.036950f);
        p("ped_masc", "tornozelo_E", "parte", "Bip01_L_Foot", "Bip01_L_Foot", 0.073316f, 0.001155f, 0.004893f);
        p("ped_masc", "tornozelo_D", "corpo", "Bip01_R_Foot", "Bip01_R_Calf", 0.049188f, -0.005854f, 0.036951f);
        p("ped_masc", "tornozelo_D", "parte", "Bip01_R_Foot", "Bip01_R_Foot", 0.073315f, -0.001155f, 0.004893f);
        p("ped_fem", "pescoco", "corpo", "Bip01_Head", "Bip01_Neck", -0.045047f, 0.000001f, -0.001731f);
        p("ped_fem", "pescoco", "parte", "Bip01_Head", "Bip01_Head", 0.073391f, -0.000001f, 0.001594f);
        p("ped_fem", "cotovelo_E", "corpo", "Bip01_L_Forearm", "Bip01_L_UpperArm", -0.013110f, 0.000593f, 0.017077f);
        p("ped_fem", "cotovelo_E", "parte", "Bip01_L_Forearm", "Bip01_L_Forearm", 0.101832f, 0.002447f, 0.004493f);
        p("ped_fem", "cotovelo_D", "corpo", "Bip01_R_Forearm", "Bip01_R_UpperArm", -0.013111f, -0.000592f, 0.017077f);
        p("ped_fem", "cotovelo_D", "parte", "Bip01_R_Forearm", "Bip01_R_Forearm", 0.101832f, -0.002447f, 0.004493f);
        p("ped_fem", "joelho_E", "corpo", "Bip01_L_Calf", "Bip01_L_Thigh", 0.039877f, 0.004299f, 0.011841f);
        p("ped_fem", "joelho_E", "parte", "Bip01_L_Calf", "Bip01_L_Calf", 0.173764f, -0.034630f, -0.030518f);
        p("ped_fem", "joelho_D", "corpo", "Bip01_R_Calf", "Bip01_R_Thigh", 0.039876f, -0.004299f, 0.011838f);
        p("ped_fem", "joelho_D", "parte", "Bip01_R_Calf", "Bip01_R_Calf", 0.173796f, 0.034468f, -0.030666f);
        p("ped_fem", "punho_E", "corpo", "Bip01_L_Hand", "Bip01_L_Forearm", 0.131859f, -0.000000f, -0.000001f);
        p("ped_fem", "punho_E", "parte", "Bip01_L_Hand", "Bip01_L_Hand", 0.081269f, -0.004498f, -0.019026f);
        p("ped_fem", "punho_D", "corpo", "Bip01_R_Hand", "Bip01_R_Forearm", 0.131859f, 0.000000f, -0.000001f);
        p("ped_fem", "punho_D", "parte", "Bip01_R_Hand", "Bip01_R_Hand", 0.081269f, 0.004498f, -0.019028f);
        p("ped_fem", "tornozelo_E", "corpo", "Bip01_L_Foot", "Bip01_L_Calf", 0.130576f, 0.018210f, 0.011966f);
        p("ped_fem", "tornozelo_E", "parte", "Bip01_L_Foot", "Bip01_L_Foot", 0.084530f, -0.000342f, 0.004765f);
        p("ped_fem", "tornozelo_D", "corpo", "Bip01_R_Foot", "Bip01_R_Calf", 0.130589f, -0.018430f, 0.011899f);
        p("ped_fem", "tornozelo_D", "parte", "Bip01_R_Foot", "Bip01_R_Foot", 0.083987f, -0.001434f, 0.003885f);
        p("masc", "pescoco", "corpo", "Bip01_Head", "Bip01_Neck", -0.039324f, -0.000000f, -0.012392f);
        p("masc", "pescoco", "parte", "Bip01_Head", "Bip01_Head", 0.066589f, 0.000000f, 0.000099f);
        p("masc", "cotovelo_E", "corpo", "Bip01_L_Forearm", "Bip01_L_UpperArm", -0.002453f, -0.010276f, -0.003459f);
        p("masc", "cotovelo_E", "parte", "Bip01_L_Forearm", "Bip01_L_Forearm", 0.118925f, -0.021008f, -0.058121f);
        p("masc", "cotovelo_D", "corpo", "Bip01_R_Forearm", "Bip01_R_UpperArm", -0.002453f, 0.010276f, -0.003459f);
        p("masc", "cotovelo_D", "parte", "Bip01_R_Forearm", "Bip01_R_Forearm", 0.118924f, 0.021007f, -0.058121f);
        p("masc", "joelho_E", "corpo", "Bip01_L_Calf", "Bip01_L_Thigh", 0.010241f, -0.001049f, -0.011005f);
        p("masc", "joelho_E", "parte", "Bip01_L_Calf", "Bip01_L_Calf", 0.104215f, -0.001936f, -0.023686f);
        p("masc", "joelho_D", "corpo", "Bip01_R_Calf", "Bip01_R_Thigh", 0.010314f, 0.000717f, -0.011671f);
        p("masc", "joelho_D", "parte", "Bip01_R_Calf", "Bip01_R_Calf", 0.104411f, 0.002884f, -0.023009f);
        p("masc", "punho_E", "corpo", "Bip01_L_Hand", "Bip01_L_Forearm", 0.137061f, 0.000000f, 0.000001f);
        p("masc", "punho_E", "parte", "Bip01_L_Hand", "Bip01_L_Hand", 0.045473f, -0.005666f, 0.007664f);
        p("masc", "punho_D", "corpo", "Bip01_R_Hand", "Bip01_R_Forearm", 0.137062f, -0.000000f, 0.000000f);
        p("masc", "punho_D", "parte", "Bip01_R_Hand", "Bip01_R_Hand", 0.045473f, 0.005665f, 0.007664f);
        p("masc", "tornozelo_E", "corpo", "Bip01_L_Foot", "Bip01_L_Calf", -0.000448f, 0.000772f, -0.007917f);
        p("masc", "tornozelo_E", "parte", "Bip01_L_Foot", "Bip01_L_Foot", 0.042426f, 0.014684f, 0.005945f);
        p("masc", "tornozelo_D", "corpo", "Bip01_R_Foot", "Bip01_R_Calf", -0.000448f, -0.000772f, -0.007918f);
        p("masc", "tornozelo_D", "parte", "Bip01_R_Foot", "Bip01_R_Foot", 0.042426f, -0.014684f, 0.005945f);
        p("fem", "pescoco", "corpo", "Bip01_Head", "Bip01_Neck", -0.039353f, -0.000000f, -0.008001f);
        p("fem", "pescoco", "parte", "Bip01_Head", "Bip01_Head", 0.068179f, 0.000000f, 0.004778f);
        p("fem", "cotovelo_E", "corpo", "Bip01_L_Forearm", "Bip01_L_UpperArm", 0.019209f, 0.006879f, -0.005876f);
        p("fem", "cotovelo_E", "parte", "Bip01_L_Forearm", "Bip01_L_Forearm", 0.084590f, -0.001516f, 0.006811f);
        p("fem", "cotovelo_D", "corpo", "Bip01_R_Forearm", "Bip01_R_UpperArm", 0.019210f, -0.006879f, -0.005876f);
        p("fem", "cotovelo_D", "parte", "Bip01_R_Forearm", "Bip01_R_Forearm", 0.084590f, 0.001516f, 0.006812f);
        p("fem", "joelho_E", "corpo", "Bip01_L_Calf", "Bip01_L_Thigh", 0.039522f, 0.001567f, -0.014647f);
        p("fem", "joelho_E", "parte", "Bip01_L_Calf", "Bip01_L_Calf", 0.091417f, -0.004045f, -0.026351f);
        p("fem", "joelho_D", "corpo", "Bip01_R_Calf", "Bip01_R_Thigh", 0.039581f, -0.001891f, -0.015219f);
        p("fem", "joelho_D", "parte", "Bip01_R_Calf", "Bip01_R_Calf", 0.091504f, 0.005422f, -0.025626f);
        p("fem", "punho_E", "corpo", "Bip01_L_Hand", "Bip01_L_Forearm", 0.131859f, -0.000000f, -0.000001f);
        p("fem", "punho_E", "parte", "Bip01_L_Hand", "Bip01_L_Hand", 0.050091f, -0.002281f, 0.007174f);
        p("fem", "punho_D", "corpo", "Bip01_R_Hand", "Bip01_R_Forearm", 0.131859f, 0.000000f, -0.000001f);
        p("fem", "punho_D", "parte", "Bip01_R_Hand", "Bip01_R_Hand", 0.050091f, 0.002280f, 0.007174f);
        p("fem", "tornozelo_E", "corpo", "Bip01_L_Foot", "Bip01_L_Calf", 0.203945f, 0.003288f, -0.009326f);
        p("fem", "tornozelo_E", "parte", "Bip01_L_Foot", "Bip01_L_Foot", 0.040724f, 0.003016f, 0.013394f);
        p("fem", "tornozelo_D", "corpo", "Bip01_R_Foot", "Bip01_R_Calf", 0.203945f, -0.003289f, -0.009326f);
        p("fem", "tornozelo_D", "parte", "Bip01_R_Foot", "Bip01_R_Foot", 0.040724f, -0.003016f, 0.013394f);
    }

    private GoreCorteTabela() {
    }

    private static void p(String corpo, String corte, String lado, String ramo, String referencia, float x, float y, float z) {
        PONTOS.put(corpo + "/" + corte + "/" + lado, new Ponto(ramo, referencia, x, y, z));
    }

    static Ponto ponto(String corpo, String corte, String lado) {
        return PONTOS.get(corpo + "/" + corte + "/" + lado);
    }

    static int tamanho() {
        return PONTOS.size();
    }
}
