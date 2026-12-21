package com.simbaproduz.gore.runtime;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.lwjgl.util.vector.Matrix4f;
import zombie.core.skinnedmodel.model.SkinningData;

public final class GorePedacoRoupaMesa {
    private static final String[] NOMES = {"Bip01", "Bip01_Pelvis", "Bip01_Spine", "Bip01_Spine1", "Bip01_Neck", "Bip01_Head", "Bip01_L_UpperArm",
        "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_UpperArm", "Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot",
        "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot"};
    private static final int[] PAIS = {-1, 0, 1, 2, 3, 4, 3, 6, 7, 3, 9, 10, 1, 12, 13, 1, 15, 16};
    private static final float[][] LUGAR = {{0, 1.0f, 0}, {0, 1.0f, 0}, {0, 1.1f, 0}, {0, 1.3f, 0}, {0, 1.5f, 0}, {0, 1.62f, 0},
        {0.2f, 1.45f, 0}, {0.45f, 1.45f, 0}, {0.7f, 1.45f, 0}, {-0.2f, 1.45f, 0}, {-0.45f, 1.45f, 0}, {-0.7f, 1.45f, 0},
        {0.1f, 0.95f, 0}, {0.1f, 0.5f, 0}, {0.1f, 0.06f, 0.05f}, {-0.1f, 0.95f, 0}, {-0.1f, 0.5f, 0}, {-0.1f, 0.06f, 0.05f}};
    private static int falhas;
    private static final Set<GoreCorteLivre.Conjunto> FORA = Collections.newSetFromMap(new IdentityHashMap<>());
    private static int foraConferidos;

    private GorePedacoRoupaMesa() {
    }

    public static void main(String[] argumentos) {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        SkinningData pele = esqueleto();
        boolean[] corpo = peso(NOMES);
        boolean[] cabelo = peso("Bip01_Head");
        boolean[] jaqueta = peso("Bip01_Spine1", "Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_R_UpperArm", "Bip01_R_Forearm");
        boolean[] calca = peso("Bip01_Pelvis", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_R_Thigh", "Bip01_R_Calf");
        boolean[] sapato = peso("Bip01_L_Foot", "Bip01_R_Foot");
        boolean[] luva = peso("Bip01_L_Hand", "Bip01_R_Hand");
        boolean[] barraDaJaqueta = peso("Bip01_Spine", "Bip01_Spine1", "Bip01_R_UpperArm");

        caso("cabeca", "Bip01_Neck", 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"cabelo", cabelo, true}, {"jaqueta", jaqueta, false},
            {"calca", calca, false}, {"sapato", sapato, false}});
        caso("braco", "Bip01_R_UpperArm", 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"manga_da_jaqueta", jaqueta, true}, {"luva", luva, true},
            {"calca", calca, false}, {"cabelo", cabelo, false}});
        caso("antebraco", "Bip01_R_Forearm", 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"manga_da_jaqueta", jaqueta, true}, {"luva", luva, true},
            {"calca", calca, false}, {"sapato", sapato, false}});
        caso("mao", "Bip01_R_Forearm", 0.9f, pele, new Object[][] {{"corpo", corpo, true}, {"luva", luva, true}, {"calca", calca, false},
            {"cabelo", cabelo, false}});
        caso("cintura", GoreCorteLivre.OSSO_DA_CINTURA, 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"calca", calca, true}, {"sapato", sapato, true},
            {"jaqueta", jaqueta, false}, {"cabelo", cabelo, false}, {"jaqueta_com_barra_no_quadril", barraDaJaqueta, true}});
        caso("coxa", "Bip01_R_Thigh", 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"calca", calca, true}, {"sapato", sapato, true},
            {"jaqueta", jaqueta, false}, {"cabelo", cabelo, false}});
        caso("canela", "Bip01_R_Calf", 0.5f, pele, new Object[][] {{"corpo", corpo, true}, {"calca", calca, true}, {"sapato", sapato, true},
            {"jaqueta", jaqueta, false}, {"cabelo", cabelo, false}, {"luva", luva, false}});
        caso("pe", "Bip01_R_Calf", 0.95f, pele, new Object[][] {{"corpo", corpo, true}, {"sapato", sapato, true}, {"jaqueta", jaqueta, false},
            {"cabelo", cabelo, false}});

        boolean[] barba = peso("Bip01_Head", "Bip01_Neck");
        for (String plano : new String[] {"calota", "diagonalE", "diagonalD", "rosto", "meiaE", "meiaD", "mandibula", "nuca"}) {
            caso("cabeca_plano_" + plano, new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, true, plano, false),
                new GoreCorteLivre.Pedido(GoreCabeca.OSSO, 0.5f, false, plano, false), pele, new Object[][] {{"corpo", corpo, true},
                    {"cabelo", cabelo, true}, {"barba", barba, true}, {"jaqueta", jaqueta, false}, {"calca", calca, false}, {"sapato", sapato, false}});
        }

        estouro(pele, jaqueta, calca);

        conferir("fora_do_pedaco_uma_so_instancia_nos_casos", FORA.size() == 1, "malhas_escondidas=" + foraConferidos + " instancias=" + FORA.size());
        contagem(pele, new boolean[][] {corpo, cabelo, jaqueta, calca, sapato, luva, barraDaJaqueta, barba});

        System.out.println(falhas == 0 ? "MESA_PEDACO_ROUPA_PASS build=" + rotulo : "MESA_PEDACO_ROUPA_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void caso(String corte, String osso, float fracao, SkinningData pele, Object[][] malhas) {
        caso(corte, new GoreCorteLivre.Pedido(osso, fracao, true, null, false, null, 0), new GoreCorteLivre.Pedido(osso, fracao, false, null, false, null, 0),
            pele, malhas);
    }

    private static void caso(String corte, GoreCorteLivre.Pedido pedidoDoPedaco, GoreCorteLivre.Pedido pedidoDoZumbi, SkinningData pele, Object[][] malhas) {
        List<GoreCorteLivre.Pedido> doPedaco = List.of(pedidoDoPedaco);
        List<GoreCorteLivre.Pedido> doZumbi = List.of(pedidoDoZumbi);
        for (Object[] m : malhas) {
            String nome = (String) m[0];
            boolean[] comPeso = (boolean[]) m[1];
            boolean noPedaco = (Boolean) m[2];
            GoreCorteLivre.Conjunto pedaco = GoreCorteLivre.conjunto(doPedaco, pele, pele, null, comPeso);
            GoreCorteLivre.Conjunto zumbi = GoreCorteLivre.conjunto(doZumbi, pele, pele, null, comPeso);
            if (noPedaco) {
                conferir(corte + "_pedaco_mostra_" + nome, pedaco != null && pedaco.parte() && temMembro(pedaco), descrever(pedaco));
                conferir(corte + "_zumbi_corta_" + nome, zumbi != null && !zumbi.parte() && temMembro(zumbi), descrever(zumbi));
            } else {
                conferir(corte + "_pedaco_esconde_" + nome, pedaco != null && pedaco.parte() && !temMembro(pedaco) && semTampa(pedaco), descrever(pedaco));
                if (pedaco != null) {
                    FORA.add(pedaco);
                    foraConferidos++;
                }
                conferir(corte + "_zumbi_desenha_inteira_" + nome, zumbi == null, descrever(zumbi));
            }
        }
    }

    private static void estouro(SkinningData pele, boolean[] jaqueta, boolean[] calca) {
        GorePreFratura.Pedaco pedaco = GorePreFratura.ler(GorePreFratura.texto("coxaD", 0, 1), false);
        FloatBuffer f = GorePreFratura.ficha(pedaco, pele);
        int coxa = pele.boneIndices.get("Bip01_R_Thigh");
        conferir("estouro_tem_celula_da_coxa", f != null && f.get(0) > 0.5f && Math.round(f.get(4)) == coxa, f == null ? "sem ficha" : "osso=" + f.get(4));
        conferir("estouro_sem_pedido_de_pedaco", GoreCorteLivre.arrumar(List.of()).isEmpty(), "o estouro nao leva marca de pedaco");
        conferir("estouro_jaqueta_fora_da_celula", !jaqueta[coxa], "jaqueta sem osso dominante na coxa: o shader descarta (smbCelDentro)");
        conferir("estouro_calca_na_celula", calca[coxa], "calca com peso na coxa: fica recortada pela celula");
    }

    private static void contagem(SkinningData pele, boolean[][] perfis) {
        String[] ossos = {"Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_R_UpperArm", "Bip01_R_Forearm", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_R_Thigh",
            "Bip01_R_Calf", "Bip01_Neck"};
        Random sorte = new Random(20261221L);
        Map<String, GoreCorteLivre.Conjunto> cache = new HashMap<>();
        Set<GoreCorteLivre.Conjunto> instancias = Collections.newSetFromMap(new IdentityHashMap<>());
        int entradas = 0;
        for (int i = 0; i < 1000; i++) {
            String osso = ossos[sorte.nextInt(ossos.length)];
            int ponto = 1 + sorte.nextInt(9);
            GoreCorteLivre.Pedido pedido = new GoreCorteLivre.Pedido(osso, ponto / 10.0f, true);
            for (int k = 0; k < 10; k++) {
                int malha = sorte.nextInt(200);
                String chave = malha + "|" + osso + "|" + ponto;
                if (cache.containsKey(chave)) {
                    continue;
                }
                GoreCorteLivre.Conjunto c = GoreCorteLivre.conjunto(List.of(pedido), pele, pele, null, perfis[malha % perfis.length]);
                cache.put(chave, c);
                if (c != null && c.parte() && !temMembro(c)) {
                    entradas++;
                    instancias.add(c);
                }
            }
        }
        long bytes = 0;
        for (GoreCorteLivre.Conjunto c : instancias) {
            bytes += 4L * (c.ossos().capacity() + c.bind().capacity() + c.corte().capacity() + c.centro().capacity() + c.ossoA().capacity()
                    + c.ossoB().capacity() + c.perfil().capacity() + c.rasgo().capacity());
        }
        System.out.println("CONTAGEM|mil_pedacos|entradas_no_cache=" + cache.size() + "|entradas_fora_do_pedaco=" + entradas + "|instancias=" + instancias.size()
                + "|bytes_fora_do_heap=" + bytes);
        conferir("mil_pedacos_fora_do_pedaco_uma_so_instancia", entradas > 0 && instancias.size() == 1,
            "entradas=" + entradas + " instancias=" + instancias.size() + " bytes_fora_do_heap=" + bytes);
    }

    private static boolean temMembro(GoreCorteLivre.Conjunto c) {
        FloatBuffer ossos = c.ossos();
        for (int i = 0; i < ossos.capacity(); i++) {
            if (ossos.get(i) > 0.5f) {
                return true;
            }
        }
        return false;
    }

    private static boolean semTampa(GoreCorteLivre.Conjunto c) {
        for (int k = 0; k < c.planos().size(); k++) {
            if (c.centro().get(k * 4 + 3) > -0.5f) {
                return false;
            }
        }
        return !c.planos().isEmpty();
    }

    private static String descrever(GoreCorteLivre.Conjunto c) {
        return c == null ? "conjunto=null (desenha a malha inteira)" : "planos=" + c.planos().size() + " parte=" + c.parte() + " membro=" + temMembro(c)
                + " sem_tampa=" + semTampa(c);
    }

    private static boolean[] peso(String... nomes) {
        boolean[] p = new boolean[NOMES.length];
        for (String n : nomes) {
            for (int i = 0; i < NOMES.length; i++) {
                if (NOMES[i].equals(n)) {
                    p[i] = true;
                }
            }
        }
        return p;
    }

    private static SkinningData esqueleto() {
        HashMap<String, Integer> indices = new HashMap<>();
        List<Integer> pais = new ArrayList<>();
        List<Matrix4f> inversas = new ArrayList<>();
        for (int i = 0; i < NOMES.length; i++) {
            indices.put(NOMES[i], i);
            pais.add(PAIS[i]);
            Matrix4f m = new Matrix4f();
            m.m03 = -LUGAR[i][0];
            m.m13 = -LUGAR[i][1];
            m.m23 = -LUGAR[i][2];
            inversas.add(m);
        }
        return new SkinningData(new HashMap<>(), new ArrayList<>(inversas), new ArrayList<>(inversas), inversas, pais, indices);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
