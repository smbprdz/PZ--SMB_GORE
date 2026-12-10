package com.simbaproduz.gore.runtime;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.core.PerformanceSettings;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;

public final class GoreEspelho {
    public static final String SUFIXO = "_SMBespelho";
    public static final String CAMPO = "smbEspelho";
    static final int OSSOS = 60;
    static final int COMUM = 1;
    static final int RAIZ = 2;
    static final int BIP01 = 3;
    static final int PELVE = 4;
    static final int PONTA = 5;
    static final int PROP1 = 6;
    static final int PROP2 = 7;
    static final float R = 0.70710678f;
    static final float[] PROP1_Q = {-0.86814634f, 3.9202e-8f, -0.34703515f, 0.35480774f, -3.9202e-8f, -0.86814634f, 0.35480774f,
        0.34703515f, -0.34703515f, 0.35480774f, 0.86814634f, -3.9202e-8f, 0.35480774f, 0.34703515f, 3.9202e-8f, 0.86814634f};
    private static volatile long registrados;
    private static volatile long recusados;

    private GoreEspelho() {
    }

    static String contagem() {
        return "espelhos_registrados=" + registrados + " espelhos_recusados=" + recusados;
    }

    public static int par(int osso, int[] tabela) {
        return tabela == null ? osso : tabela[osso] & 0xFF;
    }

    public static void amostrar(int[] tabela, Object chaves, int osso, float tempo, Vector3f p, Quaternion q, Vector3f s) {
        if (chaves instanceof GoreCompacto c) {
            c.amostrar(par(osso, tabela), tempo, PerformanceSettings.interpolateAnims, p, q, s);
        }
        refletir(tabela, osso, p, q, s);
    }

    public static Keyframe raiz(Keyframe chave, int[] tabela, Object chaves, int osso, float tempo) {
        if (chave != null && chaves instanceof GoreCompacto c) {
            c.amostrar(par(osso, tabela), tempo, true, chave.position, chave.rotation, chave.scale);
            chave.time = tempo;
            chave.bone = osso;
        }
        return refletir(chave, tabela, osso);
    }

    public static Keyframe refletir(Keyframe chave, int[] tabela, int osso) {
        if (tabela != null && chave != null) {
            refletir(tabela, osso, chave.position, chave.rotation, chave.scale);
        }
        return chave;
    }

    public static void refletir(int[] tabela, int osso, Vector3f p, Quaternion q, Vector3f s) {
        if (tabela == null) {
            return;
        }
        int regra = tabela[osso] >> 8;
        if (regra == 0) {
            return;
        }
        if (p != null) {
            switch (regra) {
                case COMUM, PONTA -> p.y = -p.y;
                case RAIZ, BIP01 -> p.x = -p.x;
                default -> p.z = -p.z;
            }
        }
        if (q != null) {
            float x = q.x;
            float y = q.y;
            float z = q.z;
            float w = q.w;
            switch (regra) {
                case COMUM -> q.set(-x, y, -z, w);
                case RAIZ -> q.set(x, -y, -z, w);
                case BIP01 -> q.set(z, w, x, y);
                case PELVE -> q.set(-w, -z, -y, -x);
                case PONTA -> q.set(-z, -w, x, y);
                case PROP2 -> q.set(R * (x + z), R * (y - w), R * (x - z), R * (-y - w));
                default -> q.set(PROP1_Q[0] * x + PROP1_Q[1] * y + PROP1_Q[2] * z + PROP1_Q[3] * w,
                        PROP1_Q[4] * x + PROP1_Q[5] * y + PROP1_Q[6] * z + PROP1_Q[7] * w,
                        PROP1_Q[8] * x + PROP1_Q[9] * y + PROP1_Q[10] * z + PROP1_Q[11] * w,
                        PROP1_Q[12] * x + PROP1_Q[13] * y + PROP1_Q[14] * z + PROP1_Q[15] * w);
            }
        }
        if (s != null && regra == PROP2) {
            float sx = s.x;
            s.x = s.z;
            s.z = sx;
        }
    }

    static int regra(String nome) {
        if (nome == null) {
            return 0;
        }
        return switch (nome) {
            case "Dummy01", "Translation_Data", "Body" -> RAIZ;
            case "Bip01" -> BIP01;
            case "Bip01_Pelvis" -> PELVE;
            case "Bip01_Prop1" -> PROP1;
            case "Bip01_Prop2" -> PROP2;
            default -> nome.endsWith("Finger0Nub") || nome.endsWith("Finger1Nub") || nome.endsWith("Toe0Nub") ? PONTA : COMUM;
        };
    }

    static String trocarLado(String nome) {
        if (nome.contains("_L_")) {
            return nome.replace("_L_", "_R_");
        }
        return nome.contains("_R_") ? nome.replace("_R_", "_L_") : nome;
    }

    static int[] tabela(Keyframe[] chaves) {
        String[] nomes = new String[OSSOS];
        for (Keyframe chave : chaves) {
            if (chave.bone >= 0 && chave.bone < OSSOS && chave.boneName != null) {
                nomes[chave.bone] = chave.boneName;
            }
        }
        return tabela(nomes);
    }

    static int[] tabela(String[] nomes) {
        int[] tabela = new int[OSSOS];
        for (int i = 0; i < OSSOS; i++) {
            int par = i;
            if (nomes[i] != null) {
                String outro = trocarLado(nomes[i]);
                for (int j = 0; j < OSSOS; j++) {
                    if (outro.equals(nomes[j])) {
                        par = j;
                        break;
                    }
                }
            }
            tabela[i] = par | regra(nomes[i]) << 8;
        }
        return tabela;
    }

    static AnimationClip espelhado(AnimationClip original) {
        Keyframe[] chaves = original.getKeyframes();
        GoreCompacto compacto = GoreCompacto.de(original);
        int[] tabela = compacto == null ? tabela(chaves) : tabela(compacto.nomes);
        List<Keyframe> lista = Arrays.asList(chaves);
        if (compacto != null) {
            Keyframe[] proprias = new Keyframe[chaves.length];
            for (int i = 0; i < chaves.length; i++) {
                Keyframe k = new Keyframe(chaves[i].position, chaves[i].rotation, chaves[i].scale);
                k.bone = chaves[i].bone;
                k.boneName = chaves[i].boneName;
                k.time = chaves[i].time;
                proprias[i] = refletir(k, tabela, k.bone);
            }
            lista = Arrays.asList(proprias);
        }
        AnimationClip copia = new AnimationClip(original.getDuration(), lista, original.name + SUFIXO, original.keepLastFrame, original.isRagdoll);
        GoreNatural.guardarEspelho(copia, tabela);
        if (compacto != null) {
            GoreNatural.guardarCompacto(copia, compacto);
        }
        return copia;
    }

    static int[] tabelaDoClipe(AnimationClip clipe) {
        return clipe == null ? null : GoreNatural.espelho(clipe);
    }

    static int registrarNoJogo(Collection<String> nomes) {
        ModelManager gerente = ModelManager.instance;
        if (gerente == null) {
            return 0;
        }
        int novos = 0;
        for (String nome : nomes) {
            if (nome == null || nome.endsWith(SUFIXO) || gerente.getAnimationClip(nome + SUFIXO) != null) {
                continue;
            }
            AnimationClip original = gerente.getAnimationClip(nome);
            AnimationClip copia = original == null ? null : espelhado(original);
            if (copia == null) {
                recusados++;
                continue;
            }
            gerente.addAnimationClip(copia.name, copia);
            novos++;
        }
        registrados += novos;
        return novos;
    }

    static int registrar(Map<String, AnimationClip> clipes, Collection<String> nomes) {
        int novos = 0;
        for (String nome : nomes) {
            if (nome == null || nome.endsWith(SUFIXO) || clipes.get(nome + SUFIXO) != null) {
                continue;
            }
            AnimationClip original = clipes.get(nome);
            AnimationClip copia = original == null ? null : espelhado(original);
            if (copia == null) {
                recusados++;
                continue;
            }
            clipes.put(copia.name, copia);
            novos++;
        }
        registrados += novos;
        return novos;
    }
}
