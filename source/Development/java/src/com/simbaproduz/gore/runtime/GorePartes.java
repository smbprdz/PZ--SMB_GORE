package com.simbaproduz.gore.runtime;

import zombie.core.physics.RagdollBodyPart;

final class GorePartes {
    static final String[] ESTADOS = {"parado", "andando", "avanco", "atacando"};
    static final float[] PERNA_PESADA = {0.25f, 0.22f, 0.16f, 0.13f};
    static final float[] PERNA_FINA = {0.18f, 0.15f, 0.10f, 0.07f};
    static final float CANELA_PESADA = 0.55f;
    static final float CANELA_FINA = 0.40f;
    static final float FERIDA_PESADA = 0.45f;
    static final float FERIDA_FINA = 0.50f;
    static final float ANTEBRACO_NO_BRACO = 0.62f;
    static final float LADO_DA_LAMINA = 0.70f;
    static final float[] VERTICAL = {0.60f, 0.28f, 0.12f};
    static final float[] CAIDO = {0.35f, 0.25f, 0.15f, 0.10f, 0.15f};
    static final float[] FINAL_HORIZONTAL = {0.60f, 0.15f, 0.10f, 0.15f};
    static final float[] FINAL_HORIZONTAL_COM_CINTURA = {0.52f, 0.15f, 0.10f, 0.13f, 0.10f};
    static final String CINTURA = "cintura";
    static final String FERIDA = "ferida";
    static final float[] FINAL_VERTICAL = {0.75f, 0.05f, 0.05f, 0.15f};
    static final float[] FINAL_CAIDO = {0.40f, 0.30f, 0.10f, 0.20f};
    static final float ESTOURO_PESADO = 0.70f;
    static final float ESTOURO_LEVE = 0.45f;
    static final int CANAL_PARTE = 363;
    static final int CANAL_LADO = 364;
    static final int CANAL_FINAL = 365;
    static final int CANAL_ESTOURO = 366;

    record Escolha(RagdollBodyPart parte, RagdollBodyPart membro, boolean cabeca, String nome) {
    }

    private GorePartes() {
    }

    static boolean temTabela(String categoria) {
        return "Axe".equals(categoria) || "LongBlade".equals(categoria);
    }

    static final float[] PANCADA_LATERAL = {0.45f, 0.30f, 0.15f, 0.10f};
    static final float[] PANCADA_VERTICAL = {0.55f, 0.25f, 0.15f, 0.05f};
    static final int CANAL_MEMBRO_DA_PANCADA = 367;

    static final float PESO_PANCADA_PEQUENA = 0.6f;

    static boolean pancada(String categoria) {
        return "Blunt".equals(categoria) || "SmallBlunt".equals(categoria);
    }

    static float pesoDaPancada(String categoria) {
        return "SmallBlunt".equals(categoria) ? PESO_PANCADA_PEQUENA : 1.0f;
    }

    static Escolha escolherPancada(String reacao, boolean direitaNaLamina, long semente) {
        float u = GoreSemente.uniforme(semente, CANAL_PARTE);
        boolean direita = (GoreSemente.uniforme(semente, CANAL_LADO) < LADO_DA_LAMINA) == direitaNaLamina;
        float membro = GoreSemente.uniforme(semente, CANAL_MEMBRO_DA_PANCADA);
        String nome = switch (indice(vertical(reacao) ? PANCADA_VERTICAL : PANCADA_LATERAL, u)) {
            case 0 -> "cabeca";
            case 1 -> membro < ANTEBRACO_NO_BRACO ? "antebraco" : "braco";
            case 2 -> FERIDA;
            default -> membro < CANELA_PESADA ? "canela" : "coxa";
        };
        return "cabeca".equals(nome) ? new Escolha(RagdollBodyPart.BODYPART_HEAD, null, true, nome) : new Escolha(parte(nome, direita), null, false, nome);
    }

    static boolean fina(String categoria, boolean duasMaos) {
        return "LongBlade".equals(categoria) && duasMaos;
    }

    static int estado(String situacao) {
        if ("correndo".equals(situacao)) {
            return 2;
        }
        for (int i = 0; i < ESTADOS.length; i++) {
            if (ESTADOS[i].equals(situacao)) {
                return i;
            }
        }
        return 0;
    }

    static boolean vertical(String reacao) {
        return "HeadTop".equals(reacao) || "Uppercut".equals(reacao);
    }

    static boolean deitado(String reacao, boolean noChao) {
        return "Floor".equals(reacao) || noChao;
    }

    static boolean ladoDaLamina(String reacao, float[] frente, float ax, float ay) {
        if ("HeadLeft".equals(reacao)) {
            return false;
        }
        if ("HeadRight".equals(reacao)) {
            return true;
        }
        return frente[0] * ay - frente[1] * ax > 0.0f;
    }

    static boolean estouro(String categoria, long semente) {
        float chance = "Blunt".equals(categoria) ? ESTOURO_PESADO : "SmallBlunt".equals(categoria) ? ESTOURO_LEVE : 0.0f;
        return GoreSemente.uniforme(semente, CANAL_ESTOURO) < chance;
    }

    static Escolha escolher(boolean fina, int estado, String reacao, boolean deitado, boolean letal, boolean direitaNaLamina, long semente) {
        return escolher(fina, estado, reacao, deitado, letal, direitaNaLamina, semente, false);
    }

    static Escolha escolher(boolean fina, int estado, String reacao, boolean deitado, boolean letal, boolean direitaNaLamina, long semente,
                            boolean podeCintura) {
        float u = GoreSemente.uniforme(semente, CANAL_PARTE);
        boolean direita = (GoreSemente.uniforme(semente, CANAL_LADO) < LADO_DA_LAMINA) == direitaNaLamina;
        boolean vertical = vertical(reacao);
        if (!letal) {
            String nome = semMorte(u, fina, estado, vertical, deitado);
            return new Escolha(parte(nome, direita), null, false, nome);
        }
        float[] fim = deitado ? FINAL_CAIDO : vertical ? FINAL_VERTICAL : podeCintura ? FINAL_HORIZONTAL_COM_CINTURA : FINAL_HORIZONTAL;
        int tipo = indice(fim, GoreSemente.uniforme(semente, CANAL_FINAL));
        String membro = tipo == 1 || tipo == 2 ? membro(u, fina, estado, vertical, deitado) : null;
        return switch (tipo) {
            case 0 -> new Escolha(RagdollBodyPart.BODYPART_HEAD, null, true, "cabeca");
            case 1 -> new Escolha(parte(membro, direita), null, false, "membro:" + membro);
            case 2 -> new Escolha(RagdollBodyPart.BODYPART_HEAD, parte(membro, direita), true, "cabeca+membro:" + membro);
            case 4 -> new Escolha(RagdollBodyPart.BODYPART_SPINE, null, false, CINTURA);
            default -> new Escolha(RagdollBodyPart.BODYPART_SPINE, null, false, "so_morte");
        };
    }

    static String semMorte(float u, boolean fina, int estado, boolean vertical, boolean deitado) {
        if (deitado) {
            return new String[] {"antebraco", "braco", "canela", "coxa", "ferida"}[indice(CAIDO, u)];
        }
        if (vertical) {
            return new String[] {"ferida", "antebraco", "braco"}[indice(VERTICAL, u)];
        }
        float ferida = fina ? FERIDA_FINA : FERIDA_PESADA;
        if (u < ferida) {
            return "ferida";
        }
        return membro((u - ferida) / (1.0f - ferida), fina, estado, false, false);
    }

    static String membro(float u, boolean fina, int estado, boolean vertical, boolean deitado) {
        if (deitado) {
            float[] membros = {CAIDO[0], CAIDO[1], CAIDO[2], CAIDO[3]};
            return new String[] {"antebraco", "braco", "canela", "coxa"}[indice(membros, u * soma(membros))];
        }
        if (vertical) {
            return u * (VERTICAL[1] + VERTICAL[2]) < VERTICAL[1] ? "antebraco" : "braco";
        }
        float ferida = fina ? FERIDA_FINA : FERIDA_PESADA;
        float perna = (fina ? PERNA_FINA : PERNA_PESADA)[estado] / (1.0f - ferida);
        if (u < perna) {
            return u / perna < (fina ? CANELA_FINA : CANELA_PESADA) ? "canela" : "coxa";
        }
        return (u - perna) / (1.0f - perna) < ANTEBRACO_NO_BRACO ? "antebraco" : "braco";
    }

    static RagdollBodyPart parte(String nome, boolean direita) {
        return switch (nome) {
            case "antebraco" -> direita ? RagdollBodyPart.BODYPART_RIGHT_LOWER_ARM : RagdollBodyPart.BODYPART_LEFT_LOWER_ARM;
            case "braco" -> direita ? RagdollBodyPart.BODYPART_RIGHT_UPPER_ARM : RagdollBodyPart.BODYPART_LEFT_UPPER_ARM;
            case "coxa" -> direita ? RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG : RagdollBodyPart.BODYPART_LEFT_UPPER_LEG;
            case "canela" -> direita ? RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG : RagdollBodyPart.BODYPART_LEFT_LOWER_LEG;
            default -> RagdollBodyPart.BODYPART_SPINE;
        };
    }

    static int indice(float[] chances, float u) {
        float acumulado = 0.0f;
        for (int i = 0; i < chances.length; i++) {
            acumulado += chances[i];
            if (u < acumulado) {
                return i;
            }
        }
        return chances.length - 1;
    }

    static float soma(float[] valores) {
        float s = 0.0f;
        for (float v : valores) {
            s += v;
        }
        return s;
    }
}
