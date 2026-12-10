package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoZombie;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;

public final class GoreImpacto {
    record Personalidade(float rigidez, float teimosia, float desengonco) {
    }

    static Personalidade personalidade(long semente) {
        return new Personalidade(GoreSemente.uniforme(semente, 101), GoreSemente.uniforme(semente, 102),
                GoreSemente.uniforme(semente, 103));
    }

    static final float GANHO_PADRAO = 1.0f;
    static final long RAMPA_NS = 50_000_000L;
    static final float FIM_MINIMO = 0.30f;
    static final float FIM_MAXIMO = 0.40f;
    static final float CONTRA_MAXIMO = 0.20f;
    static final String ORIGEM_DO_ENVELOPE = "percentis 0,5 e 99,5 dos 185 Zombie_*.x da 42.21 por animacao.gates.envelope_de_juntas, "
            + "sha256 da lista 11af8482054b4b588fa24b939b4afc61526c62ccb7fae196bc52be238e8966cd";
    static final float FOLGA_DA_JUNTA = 6.0f;
    static final Map<String, float[]> ENVELOPE = Map.ofEntries(
            Map.entry("Bip01_L_Clavicle", new float[] {-179.7284f, 54.5797f, -178.0399f, 179.4734f, 127.3940f, 179.2387f}),
            Map.entry("Bip01_L_UpperArm", new float[] {-88.8220f, -84.0773f, -82.6483f, 90.3986f, 50.9073f, 70.9058f}),
            Map.entry("Bip01_L_Forearm", new float[] {0.0000f, -180.0000f, -146.0481f, 0.0000f, 180.0000f, -5.7972f}),
            Map.entry("Bip01_L_Hand", new float[] {-21.6610f, -133.8580f, -108.4947f, 139.1592f, 129.9514f, 29.3002f}),
            Map.entry("Bip01_R_Clavicle", new float[] {-179.3389f, -132.2920f, -178.4882f, 179.5967f, -57.7052f, 179.5700f}),
            Map.entry("Bip01_R_UpperArm", new float[] {-92.7972f, -63.7593f, -92.8037f, 71.6890f, 93.5440f, 76.4644f}),
            Map.entry("Bip01_R_Forearm", new float[] {0.0000f, -180.0000f, -135.2580f, 0.0000f, 180.0000f, -3.1223f}),
            Map.entry("Bip01_R_Hand", new float[] {-161.4602f, -84.8945f, -81.4838f, -0.9144f, 53.0146f, 85.2652f}),
            Map.entry("Bip01_Neck", new float[] {-19.5057f, -43.4989f, -33.5528f, 40.6216f, 34.2025f, 63.1667f}),
            Map.entry("Bip01_Head", new float[] {-58.7119f, -50.9220f, -63.9131f, 56.4060f, 43.3248f, 52.6814f}));
    static final float RAIO_DO_TRONCO = 0.095f;
    static final float RAIO_DO_BRACO = 0.035f;
    static final float TERCO_DO_BRACO = 2.0f / 3.0f;
    static final String[] ARMADURA = {"Bip01_Spine", "Bip01_Spine1", "Bip01_Neck", "Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_L_Hand",
        "Bip01_R_UpperArm", "Bip01_R_Forearm", "Bip01_R_Hand"};
    static final float IMPULSO_DE_REFERENCIA = 20.0f;
    static final float ANGULO_MAXIMO = 0.45f;
    static final float DESVIO_DO_ESTALO = 0.47f;
    static final String PELVE = "Bip01_Pelvis";
    static final String TRONCO = "Bip01_Spine";
    static final String TRONCO_ALTO = "Bip01_Spine1";
    static final String PESCOCO = "Bip01_Neck";
    static final String CABECA = "Bip01_Head";
    static final String[] PERNAS = {"Bip01_L_Thigh", "Bip01_R_Thigh"};
    static final String[] OMBROS = {"Bip01_L_Clavicle", "Bip01_R_Clavicle"};
    static final float PICO_NO_CHAO = 28.0f;
    static final Map<String, String[]> NO_CHAO = Map.ofEntries(Map.entry("Bip01_Head", new String[] {"Bip01_Head", "Bip01_Neck"}),
            Map.entry("Bip01_Spine1", new String[] {"Bip01_Spine1", "Bip01_Spine"}), Map.entry("Bip01_Pelvis", new String[] {"Bip01_Spine", "Bip01_Spine1"}),
            Map.entry("Bip01_L_UpperArm", new String[] {"Bip01_L_UpperArm", "Bip01_L_Clavicle"}),
            Map.entry("Bip01_L_Forearm", new String[] {"Bip01_L_UpperArm", "Bip01_L_Hand"}),
            Map.entry("Bip01_R_UpperArm", new String[] {"Bip01_R_UpperArm", "Bip01_R_Clavicle"}),
            Map.entry("Bip01_R_Forearm", new String[] {"Bip01_R_UpperArm", "Bip01_R_Hand"}),
            Map.entry("Bip01_L_Thigh", new String[] {"Bip01_L_Thigh", "Bip01_L_Foot"}), Map.entry("Bip01_L_Calf", new String[] {"Bip01_L_Thigh", "Bip01_L_Foot"}),
            Map.entry("Bip01_R_Thigh", new String[] {"Bip01_R_Thigh", "Bip01_R_Foot"}), Map.entry("Bip01_R_Calf", new String[] {"Bip01_R_Thigh", "Bip01_R_Foot"}));
    static final Map<String, String> PROXIMO = Map.ofEntries(
            Map.entry(TRONCO, TRONCO_ALTO), Map.entry(TRONCO_ALTO, PESCOCO), Map.entry(PESCOCO, CABECA),
            Map.entry("Bip01_L_Clavicle", "Bip01_L_UpperArm"), Map.entry("Bip01_L_UpperArm", "Bip01_L_Forearm"),
            Map.entry("Bip01_L_Forearm", "Bip01_L_Hand"), Map.entry("Bip01_R_Clavicle", "Bip01_R_UpperArm"),
            Map.entry("Bip01_R_UpperArm", "Bip01_R_Forearm"), Map.entry("Bip01_R_Forearm", "Bip01_R_Hand"),
            Map.entry("Bip01_L_Thigh", "Bip01_L_Calf"), Map.entry("Bip01_L_Calf", "Bip01_L_Foot"),
            Map.entry("Bip01_L_Foot", "Bip01_L_Toe0"), Map.entry("Bip01_R_Thigh", "Bip01_R_Calf"),
            Map.entry("Bip01_R_Calf", "Bip01_R_Foot"), Map.entry("Bip01_R_Foot", "Bip01_R_Toe0"));
    private static final Map<IsoZombie, List<Tranco>> ATIVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, Esqueleto> ESQUELETOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Integer> GOLPES_RECEBIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    static final long MESMO_PACOTE_NS = 50_000_000L;
    private static volatile boolean ligado = true;
    private static volatile boolean relatar;
    private static volatile float ganho = GANHO_PADRAO;
    private static long trancos;
    private static long quadros;
    private static long repetidos;
    private static long semOsso;
    private static long descartados;
    private static long substituidos;
    private static long limitadosJunta;
    private static long limitadosBraco;
    private static float reducaoMaxima;
    private static long falhas;
    private static String ultimaFalha = "";

    enum Base {
        BALA, CORPO
    }

    record Movimento(String osso, Base base, float direcao, float subir, boolean torcer, float angulo, float atraso,
                     float subida, float segura, float descida, float contra, boolean semMembros) {
        float fim() {
            return atraso + subida + segura + descida + (contra != 0.0f ? subida + descida : 0.0f);
        }
    }

    record Tranco(long inicioNs, long origem, long semente, float hx, float hy, float fim, List<Movimento> movimentos,
                  String resumo, long saidaNs) {
    }

    static final class Esqueleto {
        final Map<String, Integer> indices;
        final int[] pais;
        final List<List<Integer>> filhos;
        final Map<String, int[]> ramos = new HashMap<>();

        Esqueleto(Map<String, Integer> indices, List<Integer> hierarquia) {
            this.indices = indices;
            pais = new int[hierarquia.size()];
            filhos = new ArrayList<>();
            for (int i = 0; i < pais.length; i++) {
                filhos.add(new ArrayList<>());
            }
            for (int i = 0; i < pais.length; i++) {
                Integer pai = hierarquia.get(i);
                pais[i] = pai == null ? -1 : pai;
                if (pais[i] >= 0 && pais[i] < pais.length) {
                    filhos.get(pais[i]).add(i);
                }
            }
        }

        Integer indice(String nome) {
            return nome == null ? null : indices.get(nome);
        }

        int[] ramo(String osso, boolean semMembros) {
            String chave = osso + (semMembros ? "|sem" : "|com");
            synchronized (ramos) {
                int[] pronto = ramos.get(chave);
                if (pronto != null) {
                    return pronto;
                }
                Integer raiz = indice(osso);
                List<Integer> lista = new ArrayList<>();
                if (raiz != null) {
                    List<Integer> fora = new ArrayList<>();
                    if (semMembros) {
                        for (String perna : PESCOCO.equals(osso) ? OMBROS : PERNAS) {
                            Integer p = indice(perna);
                            if (p != null) {
                                fora.add(p);
                            }
                        }
                    }
                    List<Integer> pilha = new ArrayList<>();
                    pilha.add(raiz);
                    while (!pilha.isEmpty()) {
                        int i = pilha.remove(pilha.size() - 1);
                        if (fora.contains(i)) {
                            continue;
                        }
                        lista.add(i);
                        pilha.addAll(filhos.get(i));
                    }
                }
                int[] feito = lista.stream().mapToInt(Integer::intValue).toArray();
                ramos.put(chave, feito);
                return feito;
            }
        }

        int profundidade(String osso) {
            Integer i = indice(osso);
            int n = 0;
            while (i != null && i >= 0 && i < pais.length && pais[i] >= 0) {
                i = pais[i];
                n++;
            }
            return n;
        }
    }

    private GoreImpacto() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
        if (!valor) {
            ATIVOS.clear();
        }
    }

    static boolean ligado() {
        return ligado;
    }

    static void ganho(float valor) {
        ganho = valor;
    }

    static void relatar(boolean valor) {
        relatar = valor;
    }

    static String contagem() {
        return "impacto=" + ligado + " impacto_ganho=" + ganho + " impacto_trancos=" + trancos + " impacto_quadros=" + quadros + " impacto_repetidos="
                + repetidos + " impacto_sem_osso=" + semOsso + " impacto_descartados_na_queda=" + descartados + " impacto_substituidos="
                + substituidos + " tranco_limitado_junta=" + limitadosJunta + " tranco_limitado_braco=" + limitadosBraco + " tranco_reducao_max="
                + reducaoMaxima + " impacto_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " impacto_ultima_falha=" + ultimaFalha);
    }

    static boolean comecar(IsoZombie zumbi, GoreGolpe.Golpe golpe) {
        if (!ligado || zumbi == null || golpe == null || golpe.tipo() == GoreGolpe.Tipo.CARRO) {
            return false;
        }
        if (!podeComecar(GoreQueda.marcada(zumbi))) {
            descartados++;
            return false;
        }
        boolean noChao = zumbi.isOnFloor() && !zumbi.isCrawling();
        if (golpe.tipo() == GoreGolpe.Tipo.CORPO && forcaNoChao(golpe.categoria(), noChao) <= 0.0f) {
            return false;
        }
        List<Tranco> lista;
        synchronized (ATIVOS) {
            lista = ATIVOS.computeIfAbsent(zumbi, z -> new ArrayList<>());
        }
        long agora = System.nanoTime();
        synchronized (lista) {
            for (Tranco t : lista) {
                if (t.origem() == golpe.semente() && agora - t.inicioNs() < MESMO_PACOTE_NS) {
                    repetidos++;
                    return false;
                }
            }
            int recebidos = GOLPES_RECEBIDOS.merge(zumbi, 1, Integer::sum);
            Personalidade p = personalidade(GoreSemente.doZumbi(zumbi));
            Tranco novo = noChao ? planejarNoChao(golpe, semente(golpe.semente(), recebidos), agora)
                    : planejar(golpe, semente(golpe.semente(), recebidos), p, agora);
            List<Tranco> nova = substituir(lista, novo, agora);
            if (nova.size() > 1) {
                substituidos++;
            }
            lista.clear();
            lista.addAll(nova);
            trancos++;
            if (relatar) {
                System.out.println("[SMB GORE lab] impacto " + novo.resumo());
            }
        }
        return true;
    }

    static float forcaDaArma(String categoria) {
        if (categoria == null) {
            return 1.0f;
        }
        return switch (categoria) {
            case "tiro" -> 1.0f;
            case "Blunt" -> 1.6f;
            case "Axe" -> 1.8f;
            case "SmallBlunt" -> 1.2f;
            case "LongBlade" -> 1.2f;
            case "SmallBlade" -> 0.7f;
            case "Spear" -> 1.0f;
            default -> 0.0f;
        };
    }

    static float forcaNoChao(String categoria, boolean noChao) {
        return noChao && ("Unarmed".equals(categoria) || GoreGolpe.ePisao(categoria)) ? GoreEmpurrao.FORCA_DE_REFERENCIA : forcaDaArma(categoria);
    }

    static String ossoNoChao(RagdollBodyPart parte) {
        return switch (parte) {
            case BODYPART_HEAD -> CABECA;
            case BODYPART_PELVIS -> PELVE;
            case BODYPART_LEFT_UPPER_ARM -> "Bip01_L_UpperArm";
            case BODYPART_LEFT_LOWER_ARM -> "Bip01_L_Forearm";
            case BODYPART_RIGHT_UPPER_ARM -> "Bip01_R_UpperArm";
            case BODYPART_RIGHT_LOWER_ARM -> "Bip01_R_Forearm";
            case BODYPART_LEFT_UPPER_LEG -> "Bip01_L_Thigh";
            case BODYPART_LEFT_LOWER_LEG -> "Bip01_L_Calf";
            case BODYPART_RIGHT_UPPER_LEG -> "Bip01_R_Thigh";
            case BODYPART_RIGHT_LOWER_LEG -> "Bip01_R_Calf";
            default -> TRONCO_ALTO;
        };
    }

    static Tranco planejarNoChao(GoreGolpe.Golpe golpe, long semente, long inicioNs) {
        SplittableRandom r = new SplittableRandom(semente ^ 0x5C4A0L);
        float forca = golpe.tipo() == GoreGolpe.Tipo.TIRO ? Math.max(0.6f, Math.min(1.8f, golpe.baseHorizontal() / IMPULSO_DE_REFERENCIA))
                : forcaNoChao(golpe.categoria(), true);
        String osso = ossoNoChao(golpe.parte() == null ? RagdollBodyPart.BODYPART_SPINE : golpe.parte());
        String[] mover = NO_CHAO.get(osso);
        float pico = (float) Math.toRadians(PICO_NO_CHAO) * GoreDano.satura(forca / GoreEmpurrao.FORCA_DE_REFERENCIA) * u(r, 0.85f, 1.15f)
                / GANHO_PADRAO;
        Ritmo ritmo = ritmo(r);
        List<Movimento> m = new ArrayList<>();
        m.add(semMembros(pulso(mover[0], 0.0f, pico, ritmo)));
        if (mover.length > 1) {
            m.add(semMembros(pulso(mover[1], 0.0f, pico * GoreEmpurrao.PESO_DO_VIZINHO, ritmo)));
        }
        float n = (float) Math.sqrt(golpe.dx() * golpe.dx() + golpe.dy() * golpe.dy());
        float jx = n < 1.0e-4f ? 1.0f : golpe.dx() / n;
        float jy = n < 1.0e-4f ? 0.0f : golpe.dy() / n;
        float fim = 0.0f;
        for (Movimento mv : m) {
            fim = Math.max(fim, mv.fim());
        }
        String resumo = String.format(Locale.ROOT, "no_chao tipo=%s arma=%s osso=%s forca=%.2f pico=%.1f graus fim=%.2f contra=%.2f semente=%d",
                golpe.tipo(), golpe.categoria(), osso, forca, Math.toDegrees(pico * GANHO_PADRAO), ritmo.atraso() + ritmo.subida() + ritmo.segura()
                        + ritmo.descida() + ritmo.subida() + ritmo.descida(), ritmo.contra(), semente);
        return new Tranco(inicioNs, golpe.semente(), semente, jx, jy, fim, List.copyOf(m), resumo, Long.MAX_VALUE);
    }

    static float u(SplittableRandom r, float min, float max) {
        return min + (float) r.nextDouble() * (max - min);
    }

    static long semente(long doPacote, int recebidos) {
        long x = doPacote ^ (0x9E3779B97F4A7C15L * (recebidos + 1L));
        x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
        x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
        return x ^ (x >>> 31);
    }

    record Ritmo(float atraso, float subida, float segura, float descida, float contra) {
    }

    static Ritmo ritmo(SplittableRandom r) {
        float total = u(r, FIM_MINIMO, FIM_MAXIMO);
        float atraso = u(r, 0.0f, 0.02f);
        float segura = u(r, 0.0f, 0.02f);
        float meio = (total - atraso - segura) / 2.0f;
        float subida = meio * u(r, 0.28f, 0.38f);
        return new Ritmo(atraso, subida, segura, meio - subida, u(r, 0.08f, CONTRA_MAXIMO));
    }

    static Tranco planejar(GoreGolpe.Golpe golpe, Personalidade p, long inicioNs) {
        return planejar(golpe, golpe.semente(), p, inicioNs);
    }

    static Tranco planejar(GoreGolpe.Golpe golpe, long semente, Personalidade p, long inicioNs) {
        SplittableRandom r = new SplittableRandom(semente ^ 0x1A9AC70L);
        float forca;
        if (golpe.tipo() == GoreGolpe.Tipo.TIRO) {
            forca = Math.max(0.6f, Math.min(1.8f, golpe.baseHorizontal() / IMPULSO_DE_REFERENCIA));
        } else {
            forca = forcaDaArma(golpe.categoria());
        }
        forca *= 1.15f - 0.3f * p.rigidez();
        float hx = golpe.dx();
        float hy = golpe.dy();
        String reacao = golpe.reacao() == null ? "" : golpe.reacao();
        if (golpe.tipo() == GoreGolpe.Tipo.CORPO && ("HeadLeft".equals(reacao) || "HeadRight".equals(reacao))) {
            float lado = "HeadLeft".equals(reacao) ? 1.0f : -1.0f;
            float sx = -golpe.fy() * lado;
            float sy = golpe.fx() * lado;
            hx = sx + 0.4f * golpe.dx();
            hy = sy + 0.4f * golpe.dy();
        }
        float giroDaBala = u(r, -DESVIO_DO_ESTALO, DESVIO_DO_ESTALO);
        float c = (float) Math.cos(giroDaBala);
        float s = (float) Math.sin(giroDaBala);
        float jx = hx * c - hy * s;
        float jy = hx * s + hy * c;
        float norma = (float) Math.sqrt(jx * jx + jy * jy);
        if (norma < 1.0e-4f) {
            jx = 1.0f;
            jy = 0.0f;
        } else {
            jx /= norma;
            jy /= norma;
        }
        float subir = "Uppercut".equals(reacao) ? 0.6f : "HeadTop".equals(reacao) ? -0.6f : u(r, -0.15f, 0.15f);
        Ritmo ritmo = ritmo(r);
        List<Movimento> m = new ArrayList<>();
        StringBuilder resumo = new StringBuilder();
        RagdollBodyPart parte = golpe.parte() == null ? RagdollBodyPart.BODYPART_SPINE : golpe.parte();
        String regiao = regiao(parte, reacao, golpe.tipo());
        resumo.append(String.format(Locale.ROOT, "tipo=%s arma=%s vanilla=%s regiao=%s forca=%.2f", golpe.tipo(),
                golpe.categoria(), reacao, regiao, forca));
        tronco(m, r, forca, subir, ritmo);
        local(m, r, forca, regiao, subir, ritmo, resumo);
        float fim = 0.0f;
        for (Movimento mv : m) {
            fim = Math.max(fim, mv.fim());
        }
        resumo.append(String.format(Locale.ROOT, " desvio=%.2f movimentos=%d fim=%.2f contra=%.2f semente=%d", giroDaBala, m.size(), fim,
                ritmo.contra(), semente));
        return new Tranco(inicioNs, golpe.semente(), semente, jx, jy, fim, List.copyOf(m), resumo.toString(), Long.MAX_VALUE);
    }

    static String regiao(RagdollBodyPart parte, String reacao, GoreGolpe.Tipo tipo) {
        return switch (parte) {
            case BODYPART_HEAD -> "cabeca";
            case BODYPART_PELVIS -> "barriga";
            case BODYPART_LEFT_UPPER_LEG, BODYPART_LEFT_LOWER_LEG -> "perna_e";
            case BODYPART_RIGHT_UPPER_LEG, BODYPART_RIGHT_LOWER_LEG -> "perna_d";
            case BODYPART_LEFT_UPPER_ARM, BODYPART_LEFT_LOWER_ARM -> "braco_e";
            case BODYPART_RIGHT_UPPER_ARM, BODYPART_RIGHT_LOWER_ARM -> "braco_d";
            default -> "peito";
        };
    }

    static Movimento pulso(String osso, Base base, float direcao, float subir, float angulo, float atraso, float subida,
                           float segura, float descida, float contra) {
        return new Movimento(osso, base, direcao, subir, false, Math.max(-ANGULO_MAXIMO, Math.min(ANGULO_MAXIMO, angulo)),
                atraso, subida, segura, descida, contra, TRONCO.equals(osso) || TRONCO_ALTO.equals(osso));
    }

    static Movimento semMembros(Movimento m) {
        return m.semMembros() || !PESCOCO.equals(m.osso()) ? m : new Movimento(m.osso(), m.base(), m.direcao(), m.subir(), m.torcer(), m.angulo(),
                m.atraso(), m.subida(), m.segura(), m.descida(), m.contra(), true);
    }

    static Movimento pulso(String osso, float subir, float angulo, Ritmo ritmo) {
        return pulso(osso, Base.BALA, 0.0f, subir, angulo, ritmo.atraso(), ritmo.subida(), ritmo.segura(), ritmo.descida(), ritmo.contra());
    }

    static void tronco(List<Movimento> m, SplittableRandom r, float forca, float subir, Ritmo ritmo) {
        m.add(pulso(TRONCO, subir, 0.05f * forca * u(r, 0.7f, 1.3f), ritmo));
        m.add(pulso(TRONCO_ALTO, subir, 0.07f * forca * u(r, 0.7f, 1.3f), ritmo));
        m.add(pulso(PESCOCO, subir, -0.06f * forca * u(r, 0.6f, 1.4f), ritmo));
    }

    static void local(List<Movimento> m, SplittableRandom r, float forca, String regiao, float subir, Ritmo ritmo, StringBuilder resumo) {
        switch (regiao) {
            case "cabeca" -> {
                float a = u(r, 0.2f, 0.4f) * forca;
                m.add(pulso(PESCOCO, subir, a * 0.6f, ritmo));
                m.add(pulso(CABECA, subir, a, ritmo));
                resumo.append(String.format(Locale.ROOT, " local=cabeca:%.2f", a));
            }
            case "barriga" -> {
                float a = u(r, 0.12f, 0.24f) * forca;
                m.add(pulso(TRONCO, 0.0f, -a * 0.6f, ritmo));
                m.add(pulso(TRONCO_ALTO, 0.0f, -a, ritmo));
                m.add(pulso(PESCOCO, 0.0f, -a * 0.4f, ritmo));
                resumo.append(String.format(Locale.ROOT, " local=dobra:%.2f", a));
            }
            case "perna_e", "perna_d" -> perna(m, r, forca, regiao.endsWith("_e") ? "L" : "R", ritmo, resumo);
            case "braco_e", "braco_d" -> braco(m, r, forca, regiao.endsWith("_e") ? "L" : "R", subir, ritmo, resumo);
            default -> {
                float a = u(r, 0.1f, 0.2f) * forca;
                m.add(pulso(TRONCO_ALTO, subir, a, ritmo));
                m.add(pulso(PESCOCO, subir, -a * 0.5f, ritmo));
                resumo.append(String.format(Locale.ROOT, " local=peito:%.2f", a));
            }
        }
    }

    static void perna(List<Movimento> m, SplittableRandom r, float forca, String lado, Ritmo ritmo, StringBuilder resumo) {
        float altura = u(r, 0.0f, 1.0f);
        String coxa = "Bip01_" + lado + "_Thigh";
        String canela = "Bip01_" + lado + "_Calf";
        String pe = "Bip01_" + lado + "_Foot";
        if (altura < 0.12f) {
            float a = u(r, 0.3f, 0.55f) * forca;
            m.add(pulso(pe, 0.0f, a, ritmo));
            m.add(pulso(canela, 0.0f, a * 0.4f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=pe:%.2f", a));
        } else if (altura < 0.55f) {
            float a = u(r, 0.25f, 0.45f) * forca;
            m.add(pulso(canela, 0.0f, a, ritmo));
            m.add(pulso(pe, 0.0f, a * 0.5f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=canela:%.2f", a));
        } else {
            float a = u(r, 0.15f, 0.3f) * forca;
            m.add(pulso(coxa, 0.0f, a, ritmo));
            m.add(pulso(canela, 0.0f, a * 0.6f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=coxa:%.2f", a));
        }
    }

    static void braco(List<Movimento> m, SplittableRandom r, float forca, String lado, float subir, Ritmo ritmo, StringBuilder resumo) {
        float altura = u(r, 0.0f, 1.0f);
        String clavicula = "Bip01_" + lado + "_Clavicle";
        String braco = "Bip01_" + lado + "_UpperArm";
        String antebraco = "Bip01_" + lado + "_Forearm";
        if (altura < 0.2f) {
            float a = u(r, 0.2f, 0.35f) * forca;
            m.add(pulso(clavicula, subir, a, ritmo));
            m.add(pulso(braco, subir, a * 0.8f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=ombro:%.2f", a));
        } else if (altura < 0.6f) {
            float a = u(r, 0.35f, 0.6f) * forca;
            m.add(pulso(braco, subir, a, ritmo));
            m.add(pulso(antebraco, subir, a * 0.5f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=braco:%.2f", a));
        } else {
            float a = u(r, 0.45f, 0.75f) * forca;
            m.add(pulso(antebraco, subir, a, ritmo));
            m.add(pulso(braco, subir, a * 0.3f, ritmo));
            resumo.append(String.format(Locale.ROOT, " local=antebraco:%.2f", a));
        }
    }

    static List<Tranco> substituir(List<Tranco> lista, Tranco novo, long agora) {
        List<Tranco> saida = new ArrayList<>();
        for (Tranco t : lista) {
            if (agora - t.inicioNs() > (long) (t.fim() * 1.0e9f) || t.saidaNs() != Long.MAX_VALUE && agora - t.saidaNs() >= RAMPA_NS) {
                continue;
            }
            saida.add(t.saidaNs() != Long.MAX_VALUE ? t
                    : new Tranco(t.inicioNs(), t.origem(), t.semente(), t.hx(), t.hy(), t.fim(), t.movimentos(), t.resumo(), agora));
        }
        saida.add(novo);
        return saida;
    }

    static boolean acabou(Tranco t, long agora) {
        return (agora - t.inicioNs()) / 1.0e9f > t.fim() || t.saidaNs() != Long.MAX_VALUE && agora - t.saidaNs() >= RAMPA_NS;
    }

    static float rampa(Tranco t, long agora) {
        if (t.saidaNs() == Long.MAX_VALUE || agora <= t.saidaNs()) {
            return 1.0f;
        }
        return 1.0f - suave((agora - t.saidaNs()) / (float) RAMPA_NS);
    }

    static boolean podeComecar(boolean quedaMarcada) {
        return !quedaMarcada;
    }

    static Esqueleto esqueleto(SkinningData dados) {
        return ESQUELETOS.computeIfAbsent(dados, d -> new Esqueleto(d.boneIndices, d.skeletonHierarchy));
    }

    static float limitar(float angulo) {
        return Math.max(-ANGULO_MAXIMO * 2.0f, Math.min(ANGULO_MAXIMO * 2.0f, angulo));
    }

    static float suave(float x) {
        float t = Math.max(0.0f, Math.min(1.0f, x));
        return t * t * (3.0f - 2.0f * t);
    }

    static float envelope(Movimento mv, float t) {
        float x = t - mv.atraso();
        if (x <= 0.0f) {
            return 0.0f;
        }
        float a = mv.subida();
        float b = a + mv.segura();
        float c = b + mv.descida();
        float valor;
        if (x < a) {
            valor = suave(x / a);
        } else if (x < b) {
            valor = 1.0f;
        } else if (x < c) {
            valor = 1.0f - suave((x - b) / mv.descida());
        } else {
            valor = 0.0f;
        }
        if (mv.contra() != 0.0f && x >= c) {
            float y = x - c;
            float d = mv.subida() + mv.descida();
            if (y < mv.subida()) {
                valor = -mv.contra() * suave(y / mv.subida());
            } else if (y < d) {
                valor = -mv.contra() * (1.0f - suave((y - mv.subida()) / mv.descida()));
            }
        }
        return valor;
    }

    static float[] paraOModelo(float wx, float wy, float angulo) {
        float c = (float) Math.cos(angulo);
        float s = (float) Math.sin(angulo);
        float x = wx * c + wy * s;
        float z = -wx * s + wy * c;
        return new float[] {-x, 0.0f, z};
    }

    static float[] normalizar(float[] v) {
        float n = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return n < 1.0e-6f ? null : new float[] {v[0] / n, v[1] / n, v[2] / n};
    }

    static float[] cruz(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static float[] rotacao(float[] eixo, float angulo) {
        float c = (float) Math.cos(angulo);
        float s = (float) Math.sin(angulo);
        float t = 1.0f - c;
        float x = eixo[0];
        float y = eixo[1];
        float z = eixo[2];
        return new float[] {t * x * x + c, t * x * y - s * z, t * x * z + s * y, t * x * y + s * z, t * y * y + c,
            t * y * z - s * x, t * x * z - s * y, t * y * z + s * x, t * z * z + c};
    }

    static void girar(Matrix4f m, float[] r, float px, float py, float pz) {
        float a00 = m.m00;
        float a01 = m.m01;
        float a02 = m.m02;
        float a10 = m.m10;
        float a11 = m.m11;
        float a12 = m.m12;
        float a20 = m.m20;
        float a21 = m.m21;
        float a22 = m.m22;
        m.m00 = r[0] * a00 + r[1] * a10 + r[2] * a20;
        m.m01 = r[0] * a01 + r[1] * a11 + r[2] * a21;
        m.m02 = r[0] * a02 + r[1] * a12 + r[2] * a22;
        m.m10 = r[3] * a00 + r[4] * a10 + r[5] * a20;
        m.m11 = r[3] * a01 + r[4] * a11 + r[5] * a21;
        m.m12 = r[3] * a02 + r[4] * a12 + r[5] * a22;
        m.m20 = r[6] * a00 + r[7] * a10 + r[8] * a20;
        m.m21 = r[6] * a01 + r[7] * a11 + r[8] * a21;
        m.m22 = r[6] * a02 + r[7] * a12 + r[8] * a22;
        float tx = m.m03 - px;
        float ty = m.m13 - py;
        float tz = m.m23 - pz;
        m.m03 = r[0] * tx + r[1] * ty + r[2] * tz + px;
        m.m13 = r[3] * tx + r[4] * ty + r[5] * tz + py;
        m.m23 = r[6] * tx + r[7] * ty + r[8] * tz + pz;
    }

    public static void somar(AnimationPlayer jogador) {
        if (!GoreChave.ligado()) {
            return;
        }
        GoreQueda.observar(jogador);
        if (!ligado || jogador == null || ATIVOS.isEmpty()) {
            return;
        }
        try {
            if (!(GoreCorpo.dono(jogador) instanceof IsoZombie zumbi)) {
                return;
            }
            List<Tranco> lista = ATIVOS.get(zumbi);
            if (lista == null) {
                return;
            }
            if (jogador.isRagdolling()) {
                ATIVOS.remove(zumbi);
                return;
            }
            if (!podeComecar(GoreQueda.marcada(zumbi))) {
                ATIVOS.remove(zumbi);
                descartados++;
                return;
            }
            long agora = System.nanoTime();
            Tranco[] copia;
            synchronized (lista) {
                lista.removeIf(t -> acabou(t, agora));
                if (lista.isEmpty()) {
                    ATIVOS.remove(zumbi);
                    return;
                }
                copia = lista.toArray(new Tranco[0]);
            }
            SkinningData dados = jogador.getSkinningData();
            if (dados == null || dados.boneIndices == null || dados.skeletonHierarchy == null) {
                return;
            }
            Esqueleto esqueleto = ESQUELETOS.computeIfAbsent(dados, d -> new Esqueleto(d.boneIndices, d.skeletonHierarchy));
            float angulo = jogador.getRenderedAngle();
            float[] frente = normalizar(paraOModelo(zumbi.getForwardDirectionX(), zumbi.getForwardDirectionY(), angulo));
            float doVanilla = invasaoDoQuadro(jogador, esqueleto);
            for (Tranco t : copia) {
                aplicar(jogador, esqueleto, t, (agora - t.inicioNs()) / 1.0e9f, angulo, frente, rampa(t, agora), doVanilla);
            }
            quadros++;
        } catch (Throwable erro) {
            falhas++;
            ultimaFalha = erro.getClass().getSimpleName();
        }
    }

    static void aplicar(AnimationPlayer jogador, Esqueleto esqueleto, Tranco t, float tempo, float angulo, float[] frente) {
        aplicar(jogador, esqueleto, t, tempo, angulo, frente, 1.0f);
    }

    static void aplicar(AnimationPlayer jogador, Esqueleto esqueleto, Tranco t, float tempo, float angulo, float[] frente, float peso) {
        aplicar(jogador, esqueleto, t, tempo, angulo, frente, peso, invasaoDoQuadro(jogador, esqueleto));
    }

    static boolean daColuna(String osso) {
        return TRONCO.equals(osso) || TRONCO_ALTO.equals(osso) || PESCOCO.equals(osso);
    }

    static float[] eixoDe(Movimento mv, float[] segmento, float[] bala, float[] lado, float[] frente, float[] ladoDoCorpo) {
        if (mv.torcer()) {
            return new float[] {0.0f, 1.0f, 0.0f};
        }
        float[] baseX = mv.base() == Base.CORPO && frente != null ? frente : bala;
        float[] baseY = mv.base() == Base.CORPO && frente != null ? ladoDoCorpo : lado;
        float c = (float) Math.cos(mv.direcao());
        float s = (float) Math.sin(mv.direcao());
        float[] alvo = normalizar(new float[] {c * baseX[0] + s * baseY[0], c * baseX[1] + s * baseY[1] + mv.subir(), c * baseX[2] + s * baseY[2]});
        if (alvo == null || segmento == null) {
            return null;
        }
        return normalizar(cruz(segmento, alvo));
    }

    static void aplicar(AnimationPlayer jogador, Esqueleto esqueleto, Tranco t, float tempo, float angulo, float[] frente, float peso,
                        float doVanilla) {
        float[] bala = normalizar(paraOModelo(t.hx(), t.hy(), angulo));
        if (bala == null) {
            return;
        }
        float[] cima = {0.0f, 1.0f, 0.0f};
        float[] lado = normalizar(cruz(cima, bala));
        float[] ladoDoCorpo = frente == null ? lado : normalizar(cruz(cima, frente));
        int total = jogador.getModelTransformsCount();
        List<Movimento> ordem = new ArrayList<>(t.movimentos());
        ordem.sort((a, b) -> Integer.compare(esqueleto.profundidade(a.osso()), esqueleto.profundidade(b.osso())));
        float[] es = new float[ordem.size()];
        boolean temColuna = false;
        for (int k = 0; k < es.length; k++) {
            es[k] = envelope(ordem.get(k), tempo) * peso;
            temColuna |= daColuna(ordem.get(k).osso()) && Math.abs(es[k]) >= 1.0e-4f;
        }
        float fator = 1.0f;
        if (temColuna && doVanilla >= 0.0f) {
            fator = fatorDaColuna(f -> simular(jogador, esqueleto, ordem, es, (float) f, bala, lado, frente, ladoDoCorpo, total), doVanilla);
            if (fator < 1.0f) {
                limitadosBraco++;
                reducaoMaxima = Math.max(reducaoMaxima, 1.0f - fator);
            }
        }
        for (int k = 0; k < es.length; k++) {
            Movimento mv = ordem.get(k);
            float e = es[k];
            if (Math.abs(e) < 1.0e-4f) {
                continue;
            }
            Integer i = esqueleto.indice(mv.osso());
            if (i == null || i >= total) {
                semOsso++;
                continue;
            }
            Matrix4f osso = jogador.getModelTransformAt(i);
            float px = osso.m03;
            float py = osso.m13;
            float pz = osso.m23;
            float[] eixo = eixoDe(mv, mv.torcer() ? null : segmento(jogador, esqueleto, mv.osso(), px, py, pz, total), bala, lado, frente, ladoDoCorpo);
            if (eixo == null) {
                continue;
            }
            float giro = limitar(mv.angulo() * ganho) * e * (daColuna(mv.osso()) ? fator : 1.0f);
            float[] limites = ENVELOPE.get(mv.osso());
            int pai = esqueleto.pais[i];
            if (limites != null && pai >= 0 && pai < total) {
                float s = escalaDaJunta(GoreMedirPose.rotacao(jogador.getModelTransformAt(pai)), GoreMedirPose.rotacao(osso), eixo, giro, limites);
                if (s < 1.0f) {
                    limitadosJunta++;
                    giro *= s;
                }
            }
            float[] r = rotacao(eixo, giro);
            for (int d : esqueleto.ramo(mv.osso(), mv.semMembros())) {
                if (d < total) {
                    girar(jogador.getModelTransformAt(d), r, px, py, pz);
                }
            }
        }
    }

    static float[][] armadura(AnimationPlayer jogador, Esqueleto esqueleto) {
        int total = jogador.getModelTransformsCount();
        float[][] p = new float[ARMADURA.length][];
        for (int k = 0; k < ARMADURA.length; k++) {
            Integer i = esqueleto.indice(ARMADURA[k]);
            if (i == null || i >= total) {
                return null;
            }
            Matrix4f m = jogador.getModelTransformAt(i);
            p[k] = new float[] {m.m03, m.m13, m.m23};
        }
        return p;
    }

    static float invasaoDoQuadro(AnimationPlayer jogador, Esqueleto esqueleto) {
        float[][] p = armadura(jogador, esqueleto);
        return p == null ? -1.0f : invasao(p);
    }

    private static void guardar(Map<Integer, float[]> p, AnimationPlayer jogador, Integer i, int total) {
        if (i != null && i >= 0 && i < total && !p.containsKey(i)) {
            Matrix4f m = jogador.getModelTransformAt(i);
            p.put(i, new float[] {m.m03, m.m13, m.m23});
        }
    }

    private static float simular(AnimationPlayer jogador, Esqueleto esqueleto, List<Movimento> ordem, float[] es, float fator, float[] bala,
                                 float[] lado, float[] frente, float[] ladoDoCorpo, int total) {
        Map<Integer, float[]> p = new HashMap<>();
        int[] arm = new int[ARMADURA.length];
        for (int k = 0; k < ARMADURA.length; k++) {
            Integer i = esqueleto.indice(ARMADURA[k]);
            if (i == null || i >= total) {
                return -1.0f;
            }
            arm[k] = i;
            guardar(p, jogador, i, total);
        }
        for (Movimento mv : ordem) {
            Integer i = esqueleto.indice(mv.osso());
            if (i != null && i < total) {
                guardar(p, jogador, i, total);
                guardar(p, jogador, esqueleto.indice(PROXIMO.get(mv.osso())), total);
                guardar(p, jogador, esqueleto.pais[i], total);
            }
        }
        for (int k = 0; k < es.length; k++) {
            Movimento mv = ordem.get(k);
            Integer i = esqueleto.indice(mv.osso());
            if (Math.abs(es[k]) < 1.0e-4f || i == null || i >= total) {
                continue;
            }
            float[] pivo = p.get(i).clone();
            float[] segmento = null;
            if (!mv.torcer()) {
                Integer filho = esqueleto.indice(PROXIMO.get(mv.osso()));
                float[] f = filho == null ? null : p.get(filho);
                float[] pai = p.get(esqueleto.pais[i]);
                segmento = f != null ? normalizar(new float[] {f[0] - pivo[0], f[1] - pivo[1], f[2] - pivo[2]})
                        : pai != null ? normalizar(new float[] {pivo[0] - pai[0], pivo[1] - pai[1], pivo[2] - pai[2]}) : null;
            }
            float[] eixo = eixoDe(mv, segmento, bala, lado, frente, ladoDoCorpo);
            if (eixo == null) {
                continue;
            }
            float[] r = rotacao(eixo, limitar(mv.angulo() * ganho) * es[k] * (daColuna(mv.osso()) ? fator : 1.0f));
            int[] ramo = esqueleto.ramo(mv.osso(), mv.semMembros());
            for (Map.Entry<Integer, float[]> e : p.entrySet()) {
                if (contem(ramo, e.getKey())) {
                    e.setValue(girarPonto(r, e.getValue(), pivo));
                }
            }
        }
        float[][] q = new float[ARMADURA.length][];
        for (int k = 0; k < ARMADURA.length; k++) {
            q[k] = p.get(arm[k]);
        }
        return invasao(q);
    }

    static boolean contem(int[] lista, int valor) {
        for (int v : lista) {
            if (v == valor) {
                return true;
            }
        }
        return false;
    }

    static float[] girarPonto(float[] r, float[] ponto, float[] pivo) {
        float x = ponto[0] - pivo[0];
        float y = ponto[1] - pivo[1];
        float z = ponto[2] - pivo[2];
        return new float[] {r[0] * x + r[1] * y + r[2] * z + pivo[0], r[3] * x + r[4] * y + r[5] * z + pivo[1], r[6] * x + r[7] * y + r[8] * z + pivo[2]};
    }

    static float fatorDaColuna(java.util.function.DoubleUnaryOperator invasaoCom, float doVanilla) {
        float limite = doVanilla + 1.0e-4f;
        if (invasaoCom.applyAsDouble(1.0) <= limite) {
            return 1.0f;
        }
        if (invasaoCom.applyAsDouble(0.5) <= limite) {
            return invasaoCom.applyAsDouble(0.75) <= limite ? 0.75f : 0.5f;
        }
        return invasaoCom.applyAsDouble(0.25) <= limite ? 0.25f : 0.0f;
    }

    static float invasao(float[][] p) {
        float pior = 0.0f;
        for (int lado = 0; lado < 2; lado++) {
            float[] ombro = p[3 + 3 * lado];
            float[] cotovelo = p[4 + 3 * lado];
            float[] pulso = p[5 + 3 * lado];
            float[] terco = {ombro[0] + (cotovelo[0] - ombro[0]) * TERCO_DO_BRACO, ombro[1] + (cotovelo[1] - ombro[1]) * TERCO_DO_BRACO,
                ombro[2] + (cotovelo[2] - ombro[2]) * TERCO_DO_BRACO};
            float[][][] braco = {{cotovelo, pulso}, {terco, cotovelo}};
            for (float[][] b : braco) {
                for (int t = 0; t < 2; t++) {
                    pior = Math.max(pior, RAIO_DO_TRONCO + RAIO_DO_BRACO - distanciaDeSegmentos(b[0], b[1], p[t], p[t + 1]));
                }
            }
        }
        return pior;
    }

    static float distanciaDeSegmentos(float[] p1, float[] q1, float[] p2, float[] q2) {
        float[] d1 = {q1[0] - p1[0], q1[1] - p1[1], q1[2] - p1[2]};
        float[] d2 = {q2[0] - p2[0], q2[1] - p2[1], q2[2] - p2[2]};
        float[] r = {p1[0] - p2[0], p1[1] - p2[1], p1[2] - p2[2]};
        float a = d1[0] * d1[0] + d1[1] * d1[1] + d1[2] * d1[2];
        float e = d2[0] * d2[0] + d2[1] * d2[1] + d2[2] * d2[2];
        float f = d2[0] * r[0] + d2[1] * r[1] + d2[2] * r[2];
        float s;
        float t;
        if (a <= 1.0e-12f && e <= 1.0e-12f) {
            s = 0.0f;
            t = 0.0f;
        } else if (a <= 1.0e-12f) {
            s = 0.0f;
            t = Math.max(0.0f, Math.min(1.0f, f / e));
        } else {
            float c = d1[0] * r[0] + d1[1] * r[1] + d1[2] * r[2];
            if (e <= 1.0e-12f) {
                t = 0.0f;
                s = Math.max(0.0f, Math.min(1.0f, -c / a));
            } else {
                float b = d1[0] * d2[0] + d1[1] * d2[1] + d1[2] * d2[2];
                float den = a * e - b * b;
                s = den > 1.0e-12f ? Math.max(0.0f, Math.min(1.0f, (b * f - c * e) / den)) : 0.0f;
                t = (b * s + f) / e;
                if (t < 0.0f) {
                    t = 0.0f;
                    s = Math.max(0.0f, Math.min(1.0f, -c / a));
                } else if (t > 1.0f) {
                    t = 1.0f;
                    s = Math.max(0.0f, Math.min(1.0f, (b - c) / a));
                }
            }
        }
        float dx = p1[0] + d1[0] * s - p2[0] - d2[0] * t;
        float dy = p1[1] + d1[1] * s - p2[1] - d2[1] * t;
        float dz = p1[2] + d1[2] * s - p2[2] - d2[2] * t;
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    static float[] normalizarColunas(float[] l) {
        float[] r = l.clone();
        for (int c = 0; c < 3; c++) {
            float n = (float) Math.sqrt(r[c] * r[c] + r[3 + c] * r[3 + c] + r[6 + c] * r[6 + c]);
            if (n > 1.0e-8f) {
                r[c] /= n;
                r[3 + c] /= n;
                r[6 + c] /= n;
            }
        }
        return r;
    }

    static float[] caracteristicas(float[] l) {
        float[] x = {l[0], l[3], l[6]};
        float dirY = (float) Math.toDegrees(Math.atan2(x[1], x[0]));
        float dirZ = (float) Math.toDegrees(Math.atan2(x[2], x[0]));
        float[] sw = deXPara(x);
        float[] t = GoreMedirPose.multiplicar(transposta(sw), l);
        float giro = (float) Math.toDegrees(Math.atan2(t[7], t[4]));
        return new float[] {giro, dirY, dirZ};
    }

    static float[] transposta(float[] m) {
        return new float[] {m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
    }

    static float[] deXPara(float[] b) {
        float n = (float) Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
        float bx = b[0] / n;
        float by = b[1] / n;
        float bz = b[2] / n;
        float vx = 0.0f;
        float vy = -bz;
        float vz = by;
        float c = bx;
        if (Math.sqrt(vy * vy + vz * vz) < 1.0e-6) {
            return c > 0.0f ? new float[] {1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f}
                    : new float[] {-1.0f, 0.0f, 0.0f, 0.0f, -1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
        }
        float[] k = {0.0f, -vz, vy, vz, 0.0f, -vx, -vy, vx, 0.0f};
        float[] kk = GoreMedirPose.multiplicar(k, k);
        float f = 1.0f / (1.0f + c);
        float[] r = new float[9];
        for (int i = 0; i < 9; i++) {
            r[i] = (i % 4 == 0 ? 1.0f : 0.0f) + k[i] + kk[i] * f;
        }
        return r;
    }

    static float foraDoEnvelope(float[] c, float[] limites) {
        float fora = 0.0f;
        for (int a = 0; a < 3; a++) {
            fora += Math.max(0.0f, Math.max(limites[a] - FOLGA_DA_JUNTA - c[a], c[a] - limites[3 + a] - FOLGA_DA_JUNTA));
        }
        return fora;
    }

    static float foraNaJunta(float[] inversaDoPai, float[] filho, float[] eixo, float giro, float[] limites) {
        float[] local = GoreMedirPose.multiplicar(inversaDoPai, GoreMedirPose.multiplicar(rotacao(eixo, giro), filho));
        return foraDoEnvelope(caracteristicas(normalizarColunas(local)), limites);
    }

    static float escalaDaJunta(float[] pai, float[] filho, float[] eixo, float giro, float[] limites) {
        float[] inversa = GoreMedirPose.inversa(pai);
        float limite = Math.max(0.0f, foraNaJunta(inversa, filho, eixo, 0.0f, limites)) + 1.0e-3f;
        if (foraNaJunta(inversa, filho, eixo, giro, limites) <= limite) {
            return 1.0f;
        }
        float baixo = 0.0f;
        float alto = 1.0f;
        for (int passo = 0; passo < 6; passo++) {
            float meio = 0.5f * (baixo + alto);
            if (foraNaJunta(inversa, filho, eixo, giro * meio, limites) <= limite) {
                baixo = meio;
            } else {
                alto = meio;
            }
        }
        return baixo;
    }

    static float[] segmento(AnimationPlayer jogador, Esqueleto esqueleto, String osso, float px, float py, float pz, int total) {
        Integer filho = esqueleto.indice(PROXIMO.get(osso));
        if (filho != null && filho < total) {
            Matrix4f f = jogador.getModelTransformAt(filho);
            float[] s = normalizar(new float[] {f.m03 - px, f.m13 - py, f.m23 - pz});
            if (s != null) {
                return s;
            }
        }
        Integer i = esqueleto.indice(osso);
        if (i == null || esqueleto.pais[i] < 0 || esqueleto.pais[i] >= total) {
            return null;
        }
        Matrix4f pai = jogador.getModelTransformAt(esqueleto.pais[i]);
        return normalizar(new float[] {px - pai.m03, py - pai.m13, pz - pai.m23});
    }
}
