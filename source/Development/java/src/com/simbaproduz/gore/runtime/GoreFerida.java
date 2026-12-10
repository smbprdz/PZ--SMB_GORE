package com.simbaproduz.gore.runtime;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import zombie.core.physics.RagdollBodyPart;

public final class GoreFerida {
    static final Map<String, Float> RESISTENCIA = Map.of("Bip01_Neck", 2.4f, "Bip01_L_UpperArm", 2.6f, "Bip01_R_UpperArm", 2.6f,
            "Bip01_L_Forearm", 2.0f, "Bip01_R_Forearm", 2.0f, "Bip01_L_Thigh", 4.0f, "Bip01_R_Thigh", 4.0f, "Bip01_L_Calf", 3.0f,
            "Bip01_R_Calf", 3.0f);
    static final Map<String, String> JUNTA = Map.of("Bip01_Neck", "pescoco", "Bip01_L_UpperArm", "cotovelo_E", "Bip01_R_UpperArm",
            "cotovelo_D", "Bip01_L_Forearm", "punho_E", "Bip01_R_Forearm", "punho_D", "Bip01_L_Thigh", "joelho_E", "Bip01_R_Thigh",
            "joelho_D", "Bip01_L_Calf", "tornozelo_E", "Bip01_R_Calf", "tornozelo_D", GoreCorteLivre.OSSO_DA_CINTURA, GorePartes.CINTURA);
    static final Map<RagdollBodyPart, String> OSSO_DA_PARTE = Map.of(RagdollBodyPart.BODYPART_HEAD, "Bip01_Neck",
            RagdollBodyPart.BODYPART_LEFT_UPPER_ARM, "Bip01_L_UpperArm", RagdollBodyPart.BODYPART_RIGHT_UPPER_ARM, "Bip01_R_UpperArm",
            RagdollBodyPart.BODYPART_LEFT_LOWER_ARM, "Bip01_L_Forearm", RagdollBodyPart.BODYPART_RIGHT_LOWER_ARM, "Bip01_R_Forearm",
            RagdollBodyPart.BODYPART_LEFT_UPPER_LEG, "Bip01_L_Thigh", RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG, "Bip01_R_Thigh",
            RagdollBodyPart.BODYPART_LEFT_LOWER_LEG, "Bip01_L_Calf", RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG, "Bip01_R_Calf");
    static final float CABECA_NO_PESCOCO = 0.5f;
    static final float LAMINA_MACHADO = 1.8f;
    static final float LAMINA_CORTE = 1.0f;
    static final float MINIMO_MACHADO = 0.15f;
    static final float MINIMO_CORTE = 0.2f;
    static final float SENO_SEM_CORTE = 0.42f;
    static final float SENO_CORTE_PLENO = 0.866f;
    static final Map<String, Float> EM_PE = Map.of("Bip01_L_UpperArm", 0.7f, "Bip01_R_UpperArm", 0.7f, "Bip01_L_Forearm", 0.4f,
            "Bip01_R_Forearm", 0.4f, "Bip01_L_Thigh", 0.95f, "Bip01_R_Thigh", 0.95f, "Bip01_L_Calf", 0.95f, "Bip01_R_Calf", 0.95f);
    static final float DEITADO = 0.1f;
    static final float REGUA_DA_LAMINA = 2.0f;
    static final float GUME_SEM_AFIACAO = 0.5f;
    static final float RESISTENCIA_DA_CINTURA = 4.73f;
    static final float BARRIGA_ATE = 0.4f;
    static final String PANCADA_NO = "pancada:";
    private static final Map<Object, Map<String, float[]>> FERIDAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, Integer> CEDERAM = new ConcurrentSkipListMap<>();
    private static volatile long golpes;
    private static volatile long semOsso;
    private static volatile long semForca;
    private static volatile long abaixoDoMinimo;
    private static volatile long deRaspao;
    private static final ArrayDeque<String> ULTIMOS = new ArrayDeque<>();
    private static final int GUARDADOS = 16;

    record Corte(String osso, float fracao, float dano) {
    }

    private GoreFerida() {
    }

    static String contagem() {
        String ultimos;
        synchronized (ULTIMOS) {
            ultimos = String.join("|", ULTIMOS);
        }
        return "feridas_ultimos=" + ultimos + " feridas_golpes=" + golpes + " feridas_sem_osso=" + semOsso + " feridas_sem_forca=" + semForca + " lamina_abaixo_do_minimo=" + abaixoDoMinimo + " lamina_de_raspao=" + deRaspao + " feridas_cederam="
                + CEDERAM.toString().replace(" ", "");
    }

    static float forca(GoreCorte.Classe classe, String categoria, float distancia, float velocidade) {
        return switch (classe) {
            case PISTOLA -> 1.0f;
            case FUZIL -> 1.7f;
            case ESCOPETA -> distancia <= 3.0f ? 3.0f : distancia <= 6.0f ? 1.8f : distancia <= 10.0f ? 0.9f : 0.4f;
            case CORPO -> switch (String.valueOf(categoria)) {
                case "Axe" -> 2.5f;
                case "LongBlade" -> 2.4f;
                case "SmallBlade" -> 0.6f;
                case "Spear" -> 0.4f;
                default -> 0.0f;
            };
            case CARRO -> velocidade >= 12.0f ? 3.0f : velocidade >= 8.0f ? 1.2f : 0.0f;
        };
    }

    static String ossoDoAcerto(GoreAcerto.Acerto acerto) {
        if (acerto == null) {
            return null;
        }
        if ("Bip01_Head".equals(acerto.osso())) {
            return "Bip01_Neck";
        }
        return RESISTENCIA.containsKey(acerto.osso()) ? acerto.osso() : null;
    }

    static Corte somar(Object zumbi, String osso, float fracao, float dano) {
        return somar(zumbi, osso, fracao, dano, 1.0f);
    }

    static Corte somar(Object zumbi, String osso, float fracao, float dano, float regua) {
        Float tabela = RESISTENCIA.get(osso);
        if (tabela == null || dano <= 0.0f) {
            return null;
        }
        float resistencia = tabela * regua;
        golpes++;
        Map<String, float[]> doZumbi = FERIDAS.computeIfAbsent(zumbi, z -> Collections.synchronizedMap(new HashMap<>()));
        float[] ferida = doZumbi.computeIfAbsent(osso, o -> new float[2]);
        synchronized (ferida) {
            ferida[0] += dano;
            ferida[1] += dano * Math.max(0.05f, Math.min(0.95f, fracao));
            if (ferida[0] < resistencia) {
                return null;
            }
            Corte corte = new Corte(osso, ferida[1] / ferida[0], ferida[0]);
            ferida[0] = 0.0f;
            ferida[1] = 0.0f;
            CEDERAM.merge(osso, 1, Integer::sum);
            return corte;
        }
    }

    static Corte somarPancada(Object zumbi, String cotovelo, String osso, float fracao, float dano, float limiar) {
        if (cotovelo == null || osso == null || !(dano > 0.0f) || !(limiar > 0.0f)) {
            return null;
        }
        golpes++;
        Map<String, float[]> doZumbi = FERIDAS.computeIfAbsent(zumbi, z -> Collections.synchronizedMap(new HashMap<>()));
        float[] ferida = doZumbi.computeIfAbsent(PANCADA_NO + cotovelo, o -> new float[2]);
        synchronized (ferida) {
            ferida[0] += dano;
            ferida[1] += dano * Math.max(0.05f, Math.min(0.95f, fracao));
            if (ferida[0] < limiar) {
                return null;
            }
            Corte corte = new Corte(osso, ferida[1] / ferida[0], ferida[0]);
            ferida[0] = 0.0f;
            ferida[1] = 0.0f;
            CEDERAM.merge(PANCADA_NO + cotovelo, 1, Integer::sum);
            return corte;
        }
    }

    static float acumuladoDaPancada(Object zumbi, String cotovelo) {
        Map<String, float[]> doZumbi = FERIDAS.get(zumbi);
        float[] ferida = doZumbi == null ? null : doZumbi.get(PANCADA_NO + cotovelo);
        return ferida == null ? 0.0f : ferida[0];
    }

    static float vertical(String osso, boolean deitado) {
        if (deitado) {
            return DEITADO;
        }
        return EM_PE.getOrDefault(osso, 1.0f);
    }

    static boolean golpeVertical(String reacao) {
        return "HeadTop".equals(reacao) || "Uppercut".equals(reacao);
    }

    static float angulo(String osso, String reacao, boolean deitado) {
        return angulo(osso, reacao, deitado, SENO_SEM_CORTE);
    }

    static float angulo(String osso, String reacao, boolean deitado, float limiar) {
        if (!EM_PE.containsKey(osso)) {
            return 1.0f;
        }
        float v = vertical(osso, deitado);
        float s = golpeVertical(reacao) ? 1.0f : 0.0f;
        float cos = s * v + (1.0f - s) * (1.0f - v) * 0.6f;
        float seno = (float) Math.sqrt(Math.max(0.0f, 1.0f - cos * cos));
        return Math.max(0.0f, Math.min(1.0f, (seno - limiar) / (SENO_CORTE_PLENO - limiar)));
    }

    static float gume(boolean temAfiacao, float multiplicador) {
        return temAfiacao ? Math.max(0.0f, Math.min(1.0f, multiplicador)) : GUME_SEM_AFIACAO;
    }

    static float gume(zombie.inventory.types.HandWeapon arma) {
        return arma == null ? 1.0f : gume(arma.hasSharpness(), arma.getSharpnessMultiplier());
    }

    static float limiar(float nimble) {
        return SENO_SEM_CORTE * (2.0f - Math.max(1.0f, Math.min(1.5f, nimble)));
    }

    static float regua(String osso) {
        return "Bip01_Neck".equals(osso) ? 1.0f : REGUA_DA_LAMINA;
    }

    static boolean cortaCintura(GoreDano.Mecanismo mecanismo, float energia, float gume, boolean vertical, float sorteio) {
        float k = mecanismo == GoreDano.Mecanismo.MACHADO ? LAMINA_MACHADO : mecanismo == GoreDano.Mecanismo.CORTE ? LAMINA_CORTE : 0.0f;
        return k > 0.0f && !vertical && energia * gume * k * sorteio >= RESISTENCIA_DA_CINTURA * REGUA_DA_LAMINA;
    }

    static String cinturaRecusada(GoreDano.Mecanismo mecanismo, boolean vertical, boolean deitado, boolean letal, boolean critico, float fracao) {
        if (mecanismo != GoreDano.Mecanismo.MACHADO && mecanismo != GoreDano.Mecanismo.CORTE) {
            return "arma";
        }
        if (vertical) {
            return "vertical";
        }
        if (deitado) {
            return "deitado";
        }
        if (letal) {
            return null;
        }
        if (!critico) {
            return "sem_critico";
        }
        return fracao < BARRIGA_ATE ? null : "peito";
    }

    static float lamina(GoreDano.Mecanismo mecanismo, float energia, String osso, String reacao, boolean deitado) {
        return lamina(mecanismo, energia, osso, reacao, deitado, SENO_SEM_CORTE, 1.0f);
    }

    static float lamina(GoreDano.Mecanismo mecanismo, float energia, String osso, String reacao, boolean deitado, float limiar, float regua) {
        Float resistencia = RESISTENCIA.get(osso);
        if (resistencia == null) {
            return 0.0f;
        }
        float k;
        float minimo;
        switch (mecanismo) {
            case MACHADO -> {
                k = LAMINA_MACHADO;
                minimo = MINIMO_MACHADO;
            }
            case CORTE -> {
                k = LAMINA_CORTE;
                minimo = MINIMO_CORTE;
            }
            default -> {
                return 0.0f;
            }
        }
        if (energia < resistencia * regua * minimo) {
            return -1.0f;
        }
        return energia * k * angulo(osso, reacao, deitado, limiar);
    }

    static Corte doGolpe(Object zumbi, GoreCorte.Classe classe, String categoria, float distancia, float velocidade,
                         GoreAcerto.Acerto acerto, RagdollBodyPart parte, long semente) {
        return doGolpe(zumbi, classe, categoria, distancia, velocidade, acerto, parte, semente, null, null);
    }

    static Corte doGolpe(Object zumbi, GoreCorte.Classe classe, String categoria, float distancia, float velocidade,
                         GoreAcerto.Acerto acerto, RagdollBodyPart parte, long semente, GoreDano.Resultado golpe, String reacao) {
        return doGolpe(zumbi, classe, categoria, distancia, velocidade, acerto, parte, semente, golpe, reacao, 1.0f, 1.0f, false);
    }

    static Corte doGolpe(Object zumbi, GoreCorte.Classe classe, String categoria, float distancia, float velocidade,
                         GoreAcerto.Acerto acerto, RagdollBodyPart parte, long semente, GoreDano.Resultado golpe, String reacao,
                         float gume, float nimble, boolean comRegua) {
        String osso = ossoDoAcerto(acerto);
        float fracao;
        float peso = 1.0f;
        if (osso != null) {
            fracao = "Bip01_Head".equals(acerto.osso()) ? 0.7f : acerto.fracao();
            peso = "Bip01_Head".equals(acerto.osso()) ? CABECA_NO_PESCOCO : 1.0f;
        } else {
            osso = parte == null ? null : OSSO_DA_PARTE.get(parte);
            fracao = 0.25f + 0.5f * GoreSemente.uniforme(semente, 360);
            if (parte == RagdollBodyPart.BODYPART_HEAD) {
                peso = classe == GoreCorte.Classe.CORPO && ("Axe".equals(categoria) || "LongBlade".equals(categoria)) ? 1.0f
                        : CABECA_NO_PESCOCO;
                fracao = 0.6f;
            }
        }
        if (osso == null) {
            semOsso++;
            registrar(categoria + ":" + parte + ":sem_osso");
            return null;
        }
        boolean corpo = classe == GoreCorte.Classe.CORPO;
        float regua = corpo && comRegua ? regua(osso) : 1.0f;
        float base = forca(classe, categoria, distancia, velocidade) * (corpo ? gume : 1.0f);
        if (corpo && golpe != null) {
            boolean deitado = zumbi instanceof zombie.characters.IsoZombie z && (z.isOnFloor() || z.isCrawling() || z.isKnockedDown());
            base = lamina(golpe.mecanismo(), golpe.energia() * gume, osso, reacao, deitado, limiar(nimble), regua);
            if (base < 0.0f) {
                abaixoDoMinimo++;
                registrar(String.format(Locale.ROOT, "%s:%s:%s:e%.2f:abaixo_do_minimo", categoria, osso, golpe.mecanismo(), golpe.energia()));
                return null;
            }
            if (base == 0.0f && (golpe.mecanismo() == GoreDano.Mecanismo.MACHADO || golpe.mecanismo() == GoreDano.Mecanismo.CORTE)) {
                deRaspao++;
                registrar(String.format(Locale.ROOT, "%s:%s:%s:%s:de_raspao", categoria, osso, golpe.mecanismo(), reacao));
                return null;
            }
        }
        float dano = base * peso * GoreOpcoes.fatorDoCorte() * (0.85f + 0.3f * GoreSemente.uniforme(semente, 361));
        if (dano <= 0.0f) {
            semForca++;
            registrar(categoria + ":" + osso + ":sem_forca");
            return null;
        }
        Corte corte = somar(zumbi, osso, fracao, dano, regua);
        registrar(String.format(Locale.ROOT, "%s:%s:%.2f/%.1f%s", categoria, osso, dano, RESISTENCIA.getOrDefault(osso, 0.0f) * regua,
                corte == null ? "" : ":CORTE"));
        return corte;
    }

    static void registrar(String golpe) {
        synchronized (ULTIMOS) {
            if (ULTIMOS.size() >= GUARDADOS) {
                ULTIMOS.removeFirst();
            }
            ULTIMOS.addLast(golpe);
        }
    }

    static void esquecer(Object zumbi) {
        FERIDAS.remove(zumbi);
    }
}
