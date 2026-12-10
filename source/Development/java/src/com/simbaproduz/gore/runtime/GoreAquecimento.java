package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.BufferUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoZombie;
import zombie.characters.SurvivorDesc;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.HelperFunctions;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.inventory.InventoryItem;
import zombie.inventory.InventoryItemFactory;
import zombie.inventory.types.HandWeapon;
import zombie.iso.IsoDirections;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;
import zombie.util.Pool;

public final class GoreAquecimento {
    static final String PACOTE = "com.simbaproduz.gore.runtime.";
    static final String[] CLASSES = {"GoreBalistica", "GoreCadeia", "GoreCorteTabela", "GoreEspelho", "GoreFaixas", "GoreFerida", "GorePar", "GorePartes",
        "GorePreFraturaDados", "GoreCorObjeto", "GoreObjetos3D", "GoreObjetosTabela", "GoreQuedaMeio", "GoreSemente", "GoreSoltura", "GoreTripa", "GorePoseViva",
        "GorePegadaMedida", "GorePegadaPe", "GoreEsperaMorte", "GoreFisica"};
    static final String[] ARMAS = {"Base.Axe", "Base.BaseballBat", "Base.KitchenKnife", "Base.Pistol", "Base.Shotgun"};
    static final String[] OSSOS = {"Bip01_L_Forearm", "Bip01_R_Calf", "Bip01_Head", "Bip01_Spine"};
    static final RagdollBodyPart[] PARTES_DO_GOLPE = {RagdollBodyPart.BODYPART_LEFT_LOWER_ARM, RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG,
        RagdollBodyPart.BODYPART_HEAD, RagdollBodyPart.BODYPART_SPINE};
    private static final Map<String, long[]> PARTES = new LinkedHashMap<>();
    private static volatile boolean pendentes;
    private static volatile boolean daClasses;
    private static volatile boolean doServidor;
    private static volatile boolean daPeca;
    private static volatile boolean doCliente;
    private static volatile boolean daMorte;
    private static volatile boolean indiceDaMorte;
    private static int cursorDaMorte;
    private static long morteNs;
    private static long morteFatiaNs;
    static final long ORCAMENTO_DA_FATIA_NS = 2_000_000L;
    static final int CONFERENCIAS_DO_AQUECIMENTO = 64;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    static final long ORCAMENTO_DO_ENSAIO_NS = 2_000_000L;
    static final int VOLTAS_DO_ENSAIO = 240;
    static final int PASSOS_DO_ENSAIO = 13;
    static final String[] FAIXAS_DO_ENSAIO = {"faca", "lanca", "machado", "espada", "contundente_leve", "contundente_pesado", "corte_leve", "tiro"};
    static final String[] REACOES_DO_ENSAIO = {"HeadLeft", "ShotChest", "HeadRight", "ShotBelly"};
    static final String[] CATEGORIAS_DO_ENSAIO = {"Axe", "LongBlade", "Blunt", "SmallBlade"};
    static final String[] OSSOS_DO_ENSAIO = {"Bip01_L_Forearm", "Bip01_R_Calf", "Bip01_Head", "Bip01_Spine", "Bip01_L_UpperArm", "Bip01_R_Thigh"};
    private static final boolean[] PASSO_QUEBRADO = new boolean[PASSOS_DO_ENSAIO];
    private static volatile boolean ensaiado;
    private static int cursorDoEnsaio;
    private static long ensaioNs;
    private static long ensaioFatiaNs;
    private static long ensaioFatiaQuenteNs;
    private static long ensaioFatias;
    private static Ensaio ensaio;

    private GoreAquecimento() {
    }

    static void parte(String nome, long inicioNs, long n) {
        long us = Math.max(0L, (System.nanoTime() - inicioNs) / 1000L);
        synchronized (PARTES) {
            PARTES.put(nome, new long[] {us, n, 0L});
            pendentes = true;
        }
    }

    static void falhou(String parte, Throwable erro) {
        falhas++;
        ultimaFalha = parte + ":" + erro.getClass().getSimpleName();
    }

    static String contagem() {
        StringBuilder s = new StringBuilder("aquecimento_partes=");
        synchronized (PARTES) {
            s.append(PARTES.size());
            for (Map.Entry<String, long[]> e : PARTES.entrySet()) {
                s.append(" aquecimento_").append(e.getKey()).append("_ms=").append(GoreRegistro.num(e.getValue()[0] / 1000.0f));
            }
        }
        s.append(" aquecimento_falhas=").append(falhas);
        if (!ultimaFalha.isEmpty()) {
            s.append(" aquecimento_ultima_falha=").append(ultimaFalha);
        }
        return s.toString();
    }

    static long[] lida(String nome) {
        synchronized (PARTES) {
            long[] v = PARTES.get(nome);
            return v == null ? null : v.clone();
        }
    }

    static void anotar() {
        if (!pendentes || !GoreRegistro.ligado()) {
            return;
        }
        try {
            synchronized (PARTES) {
                pendentes = false;
                for (Map.Entry<String, long[]> e : PARTES.entrySet()) {
                    long[] v = e.getValue();
                    if (v[2] == 0L) {
                        v[2] = 1L;
                        GoreRegistro.anotar(GameServer.server ? "srv_aquecimento" : "cli_aquecimento", "parte=" + e.getKey() + "|ms="
                                + GoreRegistro.num(v[0] / 1000.0f) + "|n=" + v[1]);
                    }
                }
            }
        } catch (Throwable erro) {
            falhou("anotar", erro);
        }
    }

    static void classes() {
        if (daClasses) {
            return;
        }
        daClasses = true;
        long inicio = System.nanoTime();
        long n = 0L;
        try {
            GoreDiagnostico.contagem();
            n++;
        } catch (Throwable erro) {
            falhou("classes", erro);
        }
        ClassLoader carregador = GoreAquecimento.class.getClassLoader();
        for (String nome : CLASSES) {
            try {
                Class.forName(PACOTE + nome, true, carregador);
                n++;
            } catch (Throwable erro) {
                falhou("classes", erro);
            }
        }
        parte("classes", inicio, n);
    }

    static void servidor() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!doServidor) {
                    doServidor = true;
                    classes();
                    golpe();
                }
                if (!daPeca) {
                    peca();
                }
                if (!daMorte) {
                    morte();
                }
            } catch (Throwable erro) {
                daPeca = true;
                falhou("servidor", erro);
            }
        } finally {
            GoreTempo.terminar("aquecimento_servidor", relogioDoGore);
        }
    }

    static void cliente() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (doCliente) {
                return;
            }
            doCliente = true;
            try {
                classes();
                tabelas();
                atlas();
                caches();
            } catch (Throwable erro) {
                falhou("cliente", erro);
            }
        } finally {
            GoreTempo.terminar("aquecimento_cliente", relogioDoGore);
        }
    }

    static void tabelas() {
        long inicio = System.nanoTime();
        long n = 0L;
        try {
            n += GoreQuedas.casas().size();
            n += GoreCaminho.chaos().size();
        } catch (Throwable erro) {
            falhou("tabelas", erro);
        }
        parte("tabelas", inicio, n);
    }

    static void golpe() {
        long inicio = System.nanoTime();
        long n = 0L;
        for (String tipo : ARMAS) {
            try {
                InventoryItem item = InventoryItemFactory.CreateItem(tipo);
                if (!(item instanceof HandWeapon arma)) {
                    continue;
                }
                GoreCorte.Classe classe = GoreCorte.classe(arma);
                String categoria = classe == GoreCorte.Classe.CORPO ? GoreGolpe.categoria(arma) : "tiro";
                GoreDano.Arma dados = GoreDano.daArma(arma);
                for (int k = 0; k < OSSOS.length; k++) {
                    long semente = GoreSemente.misturar(k, tipo.hashCode(), 124, 0x60E, 1);
                    if (dados != null) {
                        GoreDano.ferimento(dados, GoreDano.danoDoGolpe(dados, semente), 1.0f, OSSOS[k], GoreDano.critico(dados, semente));
                    }
                    GoreFerida.forca(classe, categoria, 1.0f, 0.0f);
                    GoreCorte.decidir(classe, categoria, PARTES_DO_GOLPE[k], 1.0f, 0.0f, semente, List.of());
                }
                n++;
            } catch (Throwable erro) {
                falhou("golpe", erro);
            }
        }
        try {
            GoreQuedas.casas();
        } catch (Throwable erro) {
            falhou("golpe", erro);
        }
        parte("golpe", inicio, n);
    }

    static void peca() {
        if (IsoWorld.instance == null || IsoWorld.instance.currentCell == null) {
            return;
        }
        daPeca = true;
        long inicio = System.nanoTime();
        try {
            IsoZombie duble = new IsoZombie(IsoWorld.instance.currentCell, new SurvivorDesc(), 1);
            duble.setHealth(0.0f);
            IsoDeadBody parte = new IsoDeadBody(duble, true, false);
            Pool.tryRelease(parte.animationPlayer);
            parte.animationPlayer = null;
            parte("peca", inicio, 1L);
        } catch (Throwable erro) {
            falhou("peca", erro);
        }
    }

    static void morte() {
        long inicio = System.nanoTime();
        try {
            GoreQuedas.Indice indice = GoreQuedas.indice();
            if (!indiceDaMorte) {
                indiceDaMorte = true;
                parte("morte_indice", inicio, indice.todas().size());
                return;
            }
            java.util.List<GoreQuedas.Clipe> todas = indice.todas();
            int passo = Math.max(1, todas.size() / CONFERENCIAS_DO_AQUECIMENTO);
            do {
                if (cursorDaMorte < todas.size()) {
                    GoreCaminho.chaoDo(todas.get(cursorDaMorte));
                } else {
                    int k = (cursorDaMorte - todas.size()) * passo;
                    if (k >= todas.size()) {
                        daMorte = true;
                        break;
                    }
                    conferirNoAberto(todas.get(k));
                }
                cursorDaMorte++;
            } while (System.nanoTime() - inicio < ORCAMENTO_DA_FATIA_NS);
        } catch (Throwable erro) {
            daMorte = true;
            falhou("morte", erro);
        } finally {
            long gasto = System.nanoTime() - inicio;
            morteNs += gasto;
            if (indiceDaMorte && cursorDaMorte > 0) {
                morteFatiaNs = Math.max(morteFatiaNs, gasto);
            }
            if (daMorte) {
                parte("morte", System.nanoTime() - morteNs, cursorDaMorte);
                parte("morte_fatia_maior", System.nanoTime() - morteFatiaNs, 1L);
            }
        }
    }

    static boolean morteAquecida() {
        return daMorte;
    }

    static void conferirNoAberto(GoreQuedas.Clipe clipe) {
        GoreCaminho.conferir(new MundoAberto(), clipe, 100.5f, 100.5f, 0, 0.0f, 0.0f, new GoreCaminho.Resultado());
    }

    static final class MundoAberto implements GoreCaminho.Mundo {
        @Override
        public int quadrado(int x, int y, int z) {
            return z == 0 ? 0 : GoreCaminho.SEM_CHAO;
        }

        @Override
        public int borda(int x0, int y0, int x1, int y1, int z) {
            return GoreCaminho.LIVRE;
        }

        @Override
        public boolean veiculo(float x, float y, int z) {
            return false;
        }

        @Override
        public float alturaDaBorda(int x0, int y0, int x1, int y1, int z) {
            return Float.NaN;
        }

        @Override
        public float alturaDoMovel(int x, int y, int z) {
            return Float.NaN;
        }
    }

    static void atlas() {
        if (DeadBodyAtlas.instance == null) {
            return;
        }
        long inicio = System.nanoTime();
        try {
            DeadBodyAtlas.instance.getBodyTexture(false, "zombie", "idle", IsoDirections.N, 0, 0.0f);
            DeadBodyAtlas.instance.getBodyTexture(true, "zombie", "idle", IsoDirections.N, 0, 0.0f);
            parte("atlas", inicio, 2L);
        } catch (Throwable erro) {
            falhou("atlas", erro);
        }
    }

    static void caches() {
        long inicio = System.nanoTime();
        long n = 0L;
        try {
            n += GoreQuedas.indice().todas().size();
        } catch (Throwable erro) {
            falhou("caches", erro);
        }
        try {
            GoreHits.campos();
            n++;
        } catch (Throwable erro) {
            falhou("caches", erro);
        }
        parte("caches", inicio, n);
    }

    static boolean ensaiado() {
        return ensaiado;
    }

    static void ensaiar() {
        if (ensaiado || !doCliente || GameServer.server || IsoWorld.instance == null || IsoWorld.instance.currentCell == null) {
            return;
        }
        fatiaDoEnsaio();
    }

    static void fatiaDoEnsaio() {
        if (ensaiado) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        long inicio = System.nanoTime();
        boolean quente = cursorDoEnsaio >= PASSOS_DO_ENSAIO;
        try {
            if (ensaio == null) {
                ensaio = new Ensaio();
            }
            do {
                if (cursorDoEnsaio >= PASSOS_DO_ENSAIO * VOLTAS_DO_ENSAIO) {
                    ensaiado = true;
                    break;
                }
                int passo = cursorDoEnsaio % PASSOS_DO_ENSAIO;
                if (!PASSO_QUEBRADO[passo]) {
                    try {
                        ensaio.passo(passo, cursorDoEnsaio / PASSOS_DO_ENSAIO);
                    } catch (Throwable erro) {
                        PASSO_QUEBRADO[passo] = true;
                        falhou("ensaio_" + passo, erro);
                    }
                }
                cursorDoEnsaio++;
            } while (System.nanoTime() - inicio < ORCAMENTO_DO_ENSAIO_NS);
        } catch (Throwable erro) {
            ensaiado = true;
            falhou("ensaio", erro);
        } finally {
            long gasto = System.nanoTime() - inicio;
            ensaioNs += gasto;
            ensaioFatiaNs = Math.max(ensaioFatiaNs, gasto);
            if (quente) {
                ensaioFatiaQuenteNs = Math.max(ensaioFatiaQuenteNs, gasto);
            }
            ensaioFatias++;
            if (ensaiado) {
                parte("ensaio", System.nanoTime() - ensaioNs, cursorDoEnsaio);
                parte("ensaio_fatia_maior", System.nanoTime() - ensaioFatiaNs, ensaioFatias);
                parte("ensaio_fatia_quente", System.nanoTime() - ensaioFatiaQuenteNs, ensaioFatias);
                ensaio = null;
            }
            GoreTempo.terminar("aquecimento_ensaio", relogioDoGore);
        }
    }

    static final class Ensaio {
        final GoreGolpe.Golpe tiro = new GoreGolpe.Golpe(GoreGolpe.Tipo.TIRO, "tiro", "ShotChest", RagdollBodyPart.BODYPART_SPINE, 1.0f, 0.0f, 20.0f, 2.0f,
                0.0f, 1234L, false, 0L, -1.0f, 0.0f, 0.0f, false);
        final GoreGolpe.Golpe corpo = new GoreGolpe.Golpe(GoreGolpe.Tipo.CORPO, "Axe", "HeadLeft", RagdollBodyPart.BODYPART_HEAD, 1.0f, 0.0f, 0.0f, 0.0f,
                0.0f, 1234L, true, 0L, -1.0f, 0.0f, 0.0f, false);
        final GoreQuedas.Indice indice = GoreQuedas.indice();
        final float[] frente = {0.0f, 0.0f, -1.0f};
        final float[] cima = {0.0f, 1.0f, 0.0f};
        final float[] eixo = GoreAcerto.normal(0.25f, -0.2f, 0.0f);
        final float[] saida = new float[4];
        final SkinningData pele;
        final GoreMalha.Lida tubo;
        final boolean[] comPeso;
        final FloatBuffer membro = BufferUtils.createFloatBuffer(GoreCorteLivre.OSSOS);
        final List<List<GoreCorteLivre.Pedido>> pedidos = new ArrayList<>();
        final Field perfis = campo(GoreMalha.class, "perfis");
        final Field ultimoPlano = campo(GoreCorteLivre.class, "ultimoPlano");
        final Field vagasCheias = campo(GoreCorteLivre.class, "vagasCheias");
        final Field condensados = campo(GoreSangueArte.class, "condensados");
        final Field manchasNovas = campo(GoreSangueArte.class, "manchasNovas");
        final Field soVoo = campo(GoreSangueArte.class, "soVoo");
        final Field pecasPlantadas = campo(GoreSangueArte.class, "pecasPlantadas");
        final Field gotasSoltas = campo(GoreSangueArte.class, "gotasSoltas");
        final Method esqueletoDaPose = GorePose.class.getDeclaredMethod("esqueleto");
        SkinningData esqueletoDoJogo;
        int deferido = -1;

        Ensaio() throws ReflectiveOperationException {
            String[] nomes = {"Dummy01", "Bip01", "Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_L_Finger0", "Bip01_R_UpperArm",
                "Bip01_R_Forearm", "Bip01_R_Hand"};
            int[] pais = {-1, 0, 1, 2, 3, 4, 1, 6, 7};
            float[][] posicoes = {{0.0f, 0.0f, 0.0f}, {0.0f, 1.0f, 0.0f}, {0.2f, 1.4f, 0.0f}, {0.5f, 1.4f, 0.1f}, {0.75f, 1.2f, 0.1f},
                {0.85f, 1.15f, 0.1f}, {-0.2f, 1.4f, 0.0f}, {-0.5f, 1.4f, 0.1f}, {-0.75f, 1.2f, 0.1f}};
            HashMap<String, Integer> indices = new HashMap<>();
            List<Integer> hierarquia = new ArrayList<>();
            List<Matrix4f> inversas = new ArrayList<>();
            List<Matrix4f> pose = new ArrayList<>();
            for (int i = 0; i < nomes.length; i++) {
                indices.put(nomes[i], i);
                hierarquia.add(pais[i]);
                Matrix4f mundo = new Matrix4f();
                mundo.rotate((float) (0.3 * i), new Vector3f(0.0f, 0.0f, 1.0f));
                HelperFunctions.setPosition(mundo, posicoes[i][0], posicoes[i][1], posicoes[i][2]);
                inversas.add(Matrix4f.invert(mundo, new Matrix4f()));
                pose.add(new Matrix4f());
            }
            pele = new SkinningData(new HashMap<>(), pose, pose, inversas, hierarquia, indices);
            int lados = 24;
            int aneis = 8;
            float raio = 0.05f;
            float[] pos = new float[lados * aneis * 3];
            float[] pesos = new float[lados * aneis * 4];
            float[] ossos = new float[lados * aneis * 4];
            for (int a = 0; a < aneis; a++) {
                float t = a / (float) (aneis - 1);
                for (int l = 0; l < lados; l++) {
                    int v = a * lados + l;
                    double angulo = 2.0 * Math.PI * l / lados;
                    pos[v * 3] = 0.5f + 0.25f * t + (float) (raio * 0.62 * Math.cos(angulo));
                    pos[v * 3 + 1] = 1.4f - 0.2f * t + (float) (raio * 0.78 * Math.cos(angulo));
                    pos[v * 3 + 2] = 0.1f + (float) (raio * Math.sin(angulo));
                    pesos[v * 4] = 1.0f;
                    ossos[v * 4] = 3.0f;
                }
            }
            int[] triangulos = new int[(aneis - 1) * lados * 6];
            int k = 0;
            for (int a = 0; a + 1 < aneis; a++) {
                for (int l = 0; l < lados; l++) {
                    int v0 = a * lados + l;
                    int v1 = a * lados + (l + 1) % lados;
                    int v2 = (a + 1) * lados + l;
                    int v3 = (a + 1) * lados + (l + 1) % lados;
                    triangulos[k++] = v0;
                    triangulos[k++] = v2;
                    triangulos[k++] = v1;
                    triangulos[k++] = v1;
                    triangulos[k++] = v2;
                    triangulos[k++] = v3;
                }
            }
            tubo = new GoreMalha.Lida(pos, pesos, ossos, triangulos);
            comPeso = GoreCorteLivre.ossosComPeso(tubo);
            membro.put(3, 1.0f);
            esqueletoDaPose.setAccessible(true);
            pedidos.add(List.of(new GoreCorteLivre.Pedido("Bip01_L_Forearm", 0.5f)));
            pedidos.add(List.of(new GoreCorteLivre.Pedido("Bip01_L_Forearm", 0.5f, true)));
            pedidos.add(List.of(new GoreCorteLivre.Pedido("Bip01_L_Forearm", 0.3f), new GoreCorteLivre.Pedido("Bip01_R_Forearm", 0.6f)));
            pedidos.add(List.of(new GoreCorteLivre.Pedido("Bip01_L_UpperArm", 0.5f).doSexo(true)));
        }

        static Field campo(Class<?> classe, String nome) throws ReflectiveOperationException {
            Field f = classe.getDeclaredField(nome);
            f.setAccessible(true);
            return f;
        }

        void passo(int passo, int volta) throws ReflectiveOperationException {
            switch (passo) {
                case 0 -> semente(volta);
                case 1 -> sequencia(volta);
                case 2 -> golpes(volta);
                case 3 -> acerto(volta);
                case 4 -> decisao(volta);
                case 5 -> meioVivo(volta);
                case 6 -> sangue(volta);
                case 7 -> manchas(volta);
                case 8 -> arte(volta);
                case 9 -> feridas(volta);
                case 10 -> geometria(volta);
                case 11 -> conjuntos(volta);
                default -> pose(volta);
            }
        }

        void semente(int volta) {
            long s = GoreSemente.misturar(volta, 7L, 124L, 0x60EL, 1L);
            GoreSemente.uniforme(s, volta & 63);
            GoreSemente.noCone(volta & 7, 8, s, 3);
            GoreHits.senha(new float[] {1.0f, 0.5f, 0.2f, 3.0f + volta});
            GoreHits.morteInstantanea(REACOES_DO_ENSAIO[volta & 3]);
            GorePar.anguloEntre(1.0f, 0.0f, 0.6f, 0.8f);
            GorePar.angulo180(200.0f + volta);
            GorePar.tipo(FAIXAS_DO_ENSAIO[volta & 7], REACOES_DO_ENSAIO[volta & 3], GoreGolpe.lado(corpo));
            boolean faca = (volta & 1) == 0;
            int tipo = GorePar.tipo(faca ? GoreSequencia.FACA : GoreSequencia.LANCA, faca ? "KnifeDeath" : (volta & 2) == 0 ? "HitSpearDeath1"
                    : "HitSpearDeath2", GoreGolpe.lado(corpo));
            if (tipo >= 0) {
                GorePar.maisProxima(tipo, 0.9f);
                GorePar.identificar(GorePar.golpe(tipo, 0));
                GorePar.recusa(tipo, 0.9f, 10.0f, 1.0f, 12.0f);
            }
            GorePar.critico(FAIXAS_DO_ENSAIO[volta & 7], REACOES_DO_ENSAIO[volta & 3]);
        }

        void sequencia(int volta) {
            String classe = GoreSequencia.classe(false, 0, "Heavy", "", false, false, (volta & 1) == 0, (volta & 2) == 0, (volta & 4) == 0);
            GoreSequencia.faixa(classe, (volta & 1) == 0);
            String faixa = FAIXAS_DO_ENSAIO[volta & 7];
            Set<String> entradas = GoreSequencia.entradasDaFaixa(faixa, indice);
            for (String andar : GoreSequencia.doAndar(entradas)) {
                GoreSequencia.duracaoDoAndar(andar);
            }
            GoreSequencia.fracaoDoClipe(0.37f + volta * 0.01f, 1.2f, (volta & 1) == 0);
            GoreSequencia.celula(0.01f * (volta % 100));
            GoreSequencia.estoca(faixa);
        }

        void golpes(int volta) {
            GoreGolpe.Golpe g = (volta & 1) == 0 ? corpo : tiro;
            String faixa = FAIXAS_DO_ENSAIO[volta & 7];
            GoreGolpe.lado(g);
            GoreGolpe.reserva(g);
            GoreGolpe.ePisao(g.categoria());
            GoreGolpe.categoriaDoEstouro(0.5f + (volta & 7));
            GoreGolpe.parteDoTiro(REACOES_DO_ENSAIO[volta & 3]);
            GoreGolpe.parteDoCorpoACorpo(REACOES_DO_ENSAIO[volta & 3]);
            GoreSequencia.ladoDoGolpe(faixa, g);
            GoreSequencia.andando(g);
            GoreSequencia.estadoDoGolpe("", g, (volta & 2) == 0);
            GoreSequencia.tipoDaExplosao(g);
        }

        void acerto(int volta) {
            float t = 0.1f + 0.01f * (volta % 80);
            GoreAcerto.noSegmento(0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, t, 0.1f, 0.0f);
            float[] radial = GoreAcerto.normal(0.2f, 0.25f, t);
            float[] lado = GoreAcerto.cruz(eixo, radial);
            GoreAcerto.ponto(lado, radial);
            float angulo = GoreAcerto.anguloNoQuadro(eixo, radial, frente, cima);
            GoreAcerto.direcaoNoQuadro(eixo, angulo, frente, cima);
            GoreAcerto.angulo(0.5f, 1.4f, 0.1f, 0.75f, 1.2f, 0.1f, t, 0.6f, 1.35f, 0.15f, frente, cima);
            String osso = OSSOS_DO_ENSAIO[volta % OSSOS_DO_ENSAIO.length];
            GoreAcerto.filhoDoSegmento(osso);
            GoreAcerto.parteDoOsso(osso);
        }

        void decisao(int volta) {
            GoreCorte.Classe classe = GoreCorte.Classe.values()[volta % GoreCorte.Classe.values().length];
            String categoria = classe == GoreCorte.Classe.CORPO ? CATEGORIAS_DO_ENSAIO[volta & 3] : "tiro";
            long s = GoreSemente.misturar(volta, 11L, 124L, 0x60EL, 2L);
            GoreFerida.forca(classe, categoria, 1.0f, 0.0f);
            GoreCorte.decidir(classe, categoria, PARTES_DO_GOLPE[volta & 3], 1.0f, 0.0f, s, List.of());
            GoreCorte.classeDoTiro("Base.ShotgunShells", (volta & 1) == 0);
            GoreCorte.letalPelaConta(1.0f, 0.5f + (volta & 3));
            GoreCorte.fatorDoLimite(1.0f, 0.4f);
        }

        void meioVivo(int volta) {
            GoreMeioVivo.prever(GoreMeioVivo.CHANCE_PADRAO, null, CATEGORIAS_DO_ENSAIO[volta & 3], true, false, false, GoreDano.Mecanismo.CORTE, 1.0f,
                    REACOES_DO_ENSAIO[volta & 3], false, false, false, false, true, 10.0f, 1.0f, 12345 + volta);
            GoreMeioVivo.chance("Base.Katana");
            GoreMeioVivo.sobraNoFio(0.2f);
        }

        void sangue(int volta) {
            long s = GoreSemente.misturar(volta, 13L, 124L, 0x60EL, 3L);
            GoreSangue.Jato jato = GoreSangue.daArma((volta & 1) == 0 ? GoreGolpe.Tipo.CORPO : GoreGolpe.Tipo.TIRO, CATEGORIAS_DO_ENSAIO[volta & 3],
                    PARTES_DO_GOLPE[volta & 3], (volta & 4) == 0);
            if (jato != null) {
                for (int i = 0; i < 6; i++) {
                    GoreSangue.velocidade(1.0f, 0.0f, jato, s, i, saida);
                }
            }
            int pulsos = GoreSangue.pulsosDoJorro(s, (volta & 1) == 0);
            GoreSangue.forcaDoPulso(0, Math.max(1, pulsos), 1.0f);
            GoreSangue.referencia("pescoco");
            GoreSangue.ossoDaParte(PARTES_DO_GOLPE[volta & 3]);
        }

        void manchas(int volta) {
            long s = GoreSemente.misturar(volta, 17L, 124L, 0x60EL, 4L);
            GoreCorte.Classe classe = (volta & 1) == 0 ? GoreCorte.Classe.CORPO : GoreCorte.Classe.ESCOPETA;
            String categoria = classe == GoreCorte.Classe.CORPO ? CATEGORIAS_DO_ENSAIO[volta & 3] : "tiro";
            GoreManchas.Respingo r = GoreManchas.doGolpe(classe, categoria);
            if (r != null) {
                GoreManchas.planejar(GoreManchas.naEscala(GoreManchas.noNivel(r, 1 + (volta & 3)), 1.0f), s);
            }
            GoreManchas.planoDoGolpe(classe, categoria, 1 + (volta & 7), s, GoreManchas.ALTURA_EM_PE);
            GoreManchas.planoDoCorte(new GoreCorte.Decisao("pescoco", (volta & 1) == 0), s, GoreManchas.ALTURA_EM_PE);
            GoreManchas.daMorte(s);
            GoreManchas.doEstouro(s);
            GoreManchas.doPedaco(s);
            GoreAssinatura.de(classe, categoria, "Bip01_Head", 1.0f, false);
        }

        void arte(int volta) throws ReflectiveOperationException {
            long s = GoreSemente.misturar(volta, 19L, 124L, 0x60EL, 5L);
            List<GoreManchas.Mancha> plano = GoreManchas.planoDoGolpe(GoreCorte.Classe.CORPO, CATEGORIAS_DO_ENSAIO[volta & 3], 5, s, GoreManchas.ALTURA_EM_PE);
            long c = condensados.getLong(null);
            long m = manchasNovas.getLong(null);
            long v = soVoo.getLong(null);
            long p = pecasPlantadas.getLong(null);
            long g = gotasSoltas.getLong(null);
            try {
                GoreSangueArte.condensar(GoreSangueArte.eventoDoGolpe(GoreCorte.Classe.CORPO), plano, 1.0f, 0.0f, false);
            } finally {
                condensados.setLong(null, c);
                manchasNovas.setLong(null, m);
                soVoo.setLong(null, v);
                pecasPlantadas.setLong(null, p);
                gotasSoltas.setLong(null, g);
            }
        }

        void feridas(int volta) {
            List<GoreFeridaVisivel.Ferida> lista = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                GoreFeridaVisivel.Ferida f = new GoreFeridaVisivel.Ferida(OSSOS_DO_ENSAIO[(volta + i) % OSSOS_DO_ENSAIO.length], 0.2f + 0.2f * i,
                        0.5f * i + volta * 0.01f, i, 1.0f + i, 0.3f, 0.5f, 1000L + volta);
                f.alongamento();
                f.nivel();
                f.raio();
                f.membro();
                GoreFeridaVisivel.sangueDaFerida(f);
                GoreFeridaVisivel.furosDaFerida(f);
                lista.add(f);
            }
            GoreFeridaVisivel.distanciaAngular(0.3f, 5.9f);
            GoreFeridaVisivel.ler(GoreFeridaVisivel.serializar(lista));
        }

        void geometria(int volta) {
            GoreFeridaVisivel.Ferida f = new GoreFeridaVisivel.Ferida("Bip01_Spine", 0.4f, 0.3f + volta * 0.01f, volta & 3, 2.0f, 0.3f, 0.5f, 1000L);
            float[] a = GorePreFratura.posicao((volta & 1) == 0, "Bip01_Spine");
            float[] b = GorePreFratura.posicao((volta & 1) == 0, GoreAcerto.filhoDoSegmento("Bip01_Spine"));
            float[] pescoco = GorePreFratura.posicao((volta & 1) == 0, "Bip01_Neck");
            float[] geo = GoreCorteLivre.geometria(a, b, pescoco, f);
            if (geo != null) {
                GoreCorteLivre.entradaNaPele(tubo, geo);
            }
            GoreCorteLivre.regiao(OSSOS_DO_ENSAIO[volta % OSSOS_DO_ENSAIO.length], 0.5f);
            GoreCorteLivre.rasgo((volta & 1) == 0 ? "rasgada" : "derramada", 1 + volta % 7, (volta & 1) != 0, 0.5f);
            GoreCorteLivre.idadeDaFerida(1000L, 3000L + volta);
        }

        void conjuntos(int volta) throws ReflectiveOperationException {
            long p = perfis.getLong(null);
            long v = vagasCheias.getLong(null);
            Object u = ultimoPlano.get(null);
            try {
                GoreMalha.perfil(tubo, membro, eixo[0], eixo[1], eixo[2], eixo[0] * 0.625f + eixo[1] * 1.3f + eixo[2] * 0.1f, 0.625f, 1.3f, 0.1f);
                List<GoreCorteLivre.Pedido> lista = pedidos.get(volta % pedidos.size());
                GoreCorteLivre.conjunto(lista, pele, pele, tubo, comPeso);
                GoreCorteLivre.conjunto(lista, pele, pele, null, null);
            } finally {
                perfis.setLong(null, p);
                vagasCheias.setLong(null, v);
                ultimoPlano.set(null, u);
            }
        }

        void pose(int volta) throws ReflectiveOperationException {
            List<GoreQuedas.Clipe> todas = indice.todas();
            if (ModelManager.instance == null || todas.isEmpty()) {
                return;
            }
            if (esqueletoDoJogo == null) {
                esqueletoDoJogo = (SkinningData) esqueletoDaPose.invoke(null);
                if (esqueletoDoJogo == null) {
                    return;
                }
                Integer raiz = esqueletoDoJogo.boneIndices == null ? null : esqueletoDoJogo.boneIndices.get(GorePose.OSSO_DEFERIDO);
                deferido = raiz == null ? -1 : raiz;
            }
            AnimationClip animacao = ModelManager.instance.getAnimationClip(todas.get(volta % todas.size()).nome());
            if (animacao == null) {
                return;
            }
            GorePose.ossosFinais(animacao, esqueletoDoJogo.numBones(), deferido);
            GorePose.ossosIniciais(animacao, esqueletoDoJogo.numBones(), deferido);
        }
    }
}
