package com.simbaproduz.gore.runtime;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.BoneTransform;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.network.GameServer;
import zombie.util.Pool;

final class GoreSoltura {
    static final int VIVO = 0;
    static final int CLIPE = 1;
    static final int DEITADO = 2;
    static final String[] FONTES = {"vivo", "clipe", "deitado"};
    static final float ESCALA_DO_MODELO = 1.5f;
    static final float ALTURA_DO_MODELO = 0.61237234f;
    static final float DEITADO_ACIMA_DO_CHAO = 0.1f;
    static final String CLIPE_DE_COSTAS = "Zombie_Idle_FloorOnBack";
    static final String CLIPE_DE_BRUCOS = "Zombie_Idle_FloorOnFront";
    static final String TOPO_DA_CABECA = "Bip01_HeadNub";
    static final float TEMPO_DA_SOLTURA = 0.05f;
    static final int POSE_DA_MARCA = 0;
    static final int POSE_DO_PASSO = 1;
    static final int POSE_DA_REFERENCIA = 2;
    static final String[] POSES = {"marca", "passo", "referencia"};
    static final int LUGAR_DO_SERVIDOR = 0;
    static final int LUGAR_DO_CLIENTE = 1;
    static final String[] LUGARES = {"servidor", "cliente"};
    static final float LUGAR_MAXIMO = 3.0f;
    static final float QUADROS_DO_PASSO = 30.0f;
    private static volatile long deitadosSemClipe;
    private static final Map<String, float[][]> POSICOES = new ConcurrentHashMap<>();
    private static volatile String referencia;
    private static volatile long vivos;
    private static volatile long doClipe;
    private static volatile long deitados;
    private static volatile long semPose;
    private static volatile long falhas;
    private static volatile String ultimoClipe = "";
    private static volatile long passos;
    private static volatile long passoSemClipe;
    private static volatile long lugaresDoCliente;
    private static volatile float lugarDiferencaMaxima;
    private static volatile String ultimaSoltura = "";

    private GoreSoltura() {
    }

    static String contagem() {
        return "lancamento_soltura_vivo=" + vivos + " lancamento_soltura_clipe=" + doClipe + " lancamento_soltura_deitado=" + deitados
                + " lancamento_soltura_deitado_sem_clipe=" + deitadosSemClipe + " lancamento_soltura_sem_pose=" + semPose + " lancamento_soltura_falhas=" + falhas + " lancamento_soltura_clipes=" + POSICOES.size()
                + " lancamento_soltura_passo=" + passos + " lancamento_soltura_passo_sem_clipe=" + passoSemClipe + " lancamento_soltura_lugar_cliente="
                + lugaresDoCliente + " lancamento_soltura_lugar_diferenca_max=" + Math.round(lugarDiferencaMaxima * 100.0f) / 100.0f
                + (ultimoClipe.isEmpty() ? "" : " lancamento_soltura_ultimo_clipe=" + ultimoClipe);
    }

    static float[] noMundo(float[] m, float x, float y, float z, float anguloDesenhado) {
        double c = Math.cos(anguloDesenhado);
        double s = Math.sin(anguloDesenhado);
        double vx = -m[0];
        double vz = m[2];
        float rx = (float) (vx * c - vz * s);
        float rz = (float) (vx * s + vz * c);
        return new float[] {x + ESCALA_DO_MODELO * rx, y + ESCALA_DO_MODELO * rz, z + ALTURA_DO_MODELO * m[1]};
    }

    static float[][] posicoesNoModelo(float[][] locais, int[] pais) {
        int n = locais.length;
        TwistableBoneTransform[] ossos = TwistableBoneTransform.allocArray(n);
        try {
            Matrix4f[] modelo = new Matrix4f[n];
            float[][] saida = new float[n][];
            for (int i = 0; i < n; i++) {
                float[] o = locais[i];
                ossos[i].set(new Vector3f(o[0], o[1], o[2]), new Quaternion(o[3], o[4], o[5], o[6]), new Vector3f(o[7], o[8], o[9]));
                modelo[i] = new Matrix4f();
                int pai = pais[i];
                if (pai < 0 || pai >= i) {
                    ossos[i].getMatrix(modelo[i]);
                } else {
                    BoneTransform.mul(ossos[i], modelo[pai], modelo[i]);
                }
                saida[i] = new float[] {modelo[i].m03, modelo[i].m13, modelo[i].m23};
            }
            return saida;
        } finally {
            Pool.tryRelease(ossos);
        }
    }

    static int[] pais(SkinningData pele) {
        int n = pele.numBones();
        int[] p = new int[n];
        for (int i = 0; i < n; i++) {
            SkinningBone osso = pele.getBoneAt(i);
            p[i] = osso == null || osso.parent == null ? -1 : osso.parent.index;
        }
        return p;
    }

    static float[][] doClipe(String nome) {
        return doClipe(nome, 0.0f);
    }

    static float[][] doClipe(String nome, float tempo) {
        if (nome == null) {
            return null;
        }
        String chave = tempo > 0.0f ? nome + "@" + tempo : nome;
        float[][] prontas = POSICOES.get(chave);
        if (prontas != null) {
            return prontas;
        }
        try {
            SkinningData pele = GorePose.esqueletoDoJogo();
            AnimationClip clipe = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(nome);
            if (pele == null || clipe == null) {
                return null;
            }
            Integer deferido = pele.boneIndices == null ? null : pele.boneIndices.get(GorePose.OSSO_DEFERIDO);
            int d = deferido == null ? -1 : deferido;
            float[][] posicoes = posicoesNoModelo(tempo > 0.0f ? GorePose.ossosNoTempo(clipe, pele.numBones(), d, tempo)
                    : GorePose.ossosIniciais(clipe, pele.numBones(), d), pais(pele));
            POSICOES.put(chave, posicoes);
            return posicoes;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static String referencia() {
        String pronta = referencia;
        if (pronta != null) {
            return pronta;
        }
        Map<String, List<GoreQuedas.Clipe>> casas = GoreQuedas.casas();
        for (List<GoreQuedas.Clipe> lista : new TreeMap<>(casas).values()) {
            if (lista != null && !lista.isEmpty()) {
                referencia = lista.get(0).nome();
                return referencia;
            }
        }
        return null;
    }

    static String clipeDaSoltura(IsoZombie zumbi) {
        String clipe = GorePose.clipeDaPose(zumbi);
        return clipe != null ? clipe : referencia();
    }

    record Pose(String clipe, float tempo, int origem) {
    }

    static float tempoDoPasso(GoreSequencia.Passo passo, float duracao) {
        if (passo == null || !GoreSequencia.entradaValida(passo.entrada()) || !(duracao > 0.0f)) {
            return Float.NaN;
        }
        float fase = passo.fracao() >= 0.0f && passo.fracao() < 1.0f ? passo.fracao() : 0.0f;
        float tempo = Math.round(fase * duracao * QUADROS_DO_PASSO) / QUADROS_DO_PASSO;
        return tempo < duracao ? tempo : 0.0f;
    }

    static Pose pose(String marcado, float tempoDoClipe, GoreSequencia.Passo passo, float duracaoDoPasso, String referencia) {
        if (marcado != null) {
            return new Pose(marcado, tempoDoClipe, POSE_DA_MARCA);
        }
        float tempo = tempoDoPasso(passo, duracaoDoPasso);
        if (!Float.isNaN(tempo)) {
            return new Pose(passo.entrada(), tempo, POSE_DO_PASSO);
        }
        return new Pose(referencia, tempoDoClipe, POSE_DA_REFERENCIA);
    }

    static boolean quadroDaSoltura(GoreSequencia.Quadro cliente, boolean doDono, GoreSequencia.Quadro servidor) {
        return cliente != null && servidor != null && doDono && GoreSequencia.quadroValido(cliente)
                && GoreSequencia.distanciaNoChao(cliente.zx(), cliente.zy(), servidor.zx(), servidor.zy()) <= LUGAR_MAXIMO
                && GoreSequencia.distanciaNoChao(cliente.ax(), cliente.ay(), servidor.ax(), servidor.ay()) <= GoreSequencia.ATACANTE_FORA_DO_LUGAR;
    }

    static float anguloDaFrente(float fx, float fy) {
        return (float) Math.atan2(fy, fx) + (float) (Math.PI / 2.0);
    }

    static float[] lugar(GoreSequencia.Quadro cliente, boolean doDono, GoreSequencia.Quadro servidor, float x, float y, float angulo) {
        if (quadroDaSoltura(cliente, doDono, servidor)) {
            return new float[] {cliente.zx(), cliente.zy(), anguloDaFrente(cliente.fx(), cliente.fy()), LUGAR_DO_CLIENTE};
        }
        return new float[] {x, y, angulo, LUGAR_DO_SERVIDOR};
    }

    static float[] lugarDoGolpe(GoreEvento.Aberto golpe, IsoZombie zumbi) {
        float angulo = anguloDoCorpo(zumbi);
        float[] onde = golpe == null ? new float[] {zumbi.getX(), zumbi.getY(), angulo, LUGAR_DO_SERVIDOR}
                : lugar(golpe.quadroDoCliente, golpe.quadroDoDono, golpe.quadroDoServidor, zumbi.getX(), zumbi.getY(), angulo);
        float diferenca = golpe == null || golpe.quadroDoCliente == null ? Float.NaN
                : GoreSequencia.distanciaNoChao(golpe.quadroDoCliente.zx(), golpe.quadroDoCliente.zy(), zumbi.getX(), zumbi.getY());
        if (onde[3] == LUGAR_DO_CLIENTE) {
            lugaresDoCliente++;
            lugarDiferencaMaxima = Math.max(lugarDiferencaMaxima, diferenca);
        }
        return new float[] {onde[0], onde[1], onde[2], onde[3], diferenca, golpe == null ? -1.0f : golpe.quadroDoDono ? 1.0f : 0.0f};
    }

    static float[] doPasso(IsoZombie zumbi, int indice, GoreEvento.Aberto golpe) {
        if (golpe == null || golpe.passo == null) {
            return null;
        }
        String marcado = GorePose.clipeDaPose(zumbi);
        Pose pose = pose(marcado, 0.0f, golpe.passo, marcado != null ? -1.0f : GoreSequencia.duracaoDoAndar(golpe.passo.entrada()), null);
        if (pose.origem() != POSE_DO_PASSO) {
            if (marcado == null) {
                passoSemClipe++;
            }
            return null;
        }
        float[][] posicoes = doClipe(pose.clipe(), pose.tempo());
        if (posicoes == null || indice < 0 || indice >= posicoes.length) {
            passoSemClipe++;
            return null;
        }
        ultimoClipe = pose.clipe();
        float[] onde = lugarDoGolpe(golpe, zumbi);
        anotarSoltura(POSE_DO_PASSO, pose.tempo(), onde);
        float[] w = noMundo(posicoes[indice], onde[0], onde[1], zumbi.getZ(), onde[2]);
        passos++;
        return new float[] {w[0], w[1], w[2], CLIPE};
    }

    static void anotarSoltura(int pose, float tempo, float[] onde) {
        if (GoreRegistro.ligado()) {
            ultimaSoltura = "|pose=" + POSES[pose] + "|pose_tempo=" + GoreRegistro.num(tempo) + "|lugar=" + LUGARES[(int) onde[3]] + "|lugar_dif="
                    + (Float.isNaN(onde[4]) ? "-" : GoreRegistro.num(onde[4])) + "|lugar_dono=" + (onde[5] < 0.0f ? "-" : Boolean.toString(onde[5] > 0.0f));
        }
    }

    static String soltura() {
        return ultimaSoltura;
    }

    static void esquecerSoltura() {
        ultimaSoltura = "";
    }

    static boolean vivoValido(IsoZombie zumbi) {
        if (GameServer.server || !zumbi.hasAnimationPlayer()) {
            return false;
        }
        AnimationPlayer jogador = zumbi.getAnimationPlayer();
        return jogador != null && jogador.isReady() && !jogador.isBoneTransformsNeedFirstFrame();
    }

    static float anguloDoCorpo(IsoZombie zumbi) {
        return zumbi.getDirectionAngleRadians() + (float) (Math.PI / 2.0);
    }

    static float[] osso(IsoZombie zumbi, String nome) {
        return osso(zumbi, nome, 0.0f);
    }

    static float[] osso(IsoZombie zumbi, String nome, float tempoDoClipe) {
        try {
            if (vivoValido(zumbi)) {
                float[] p = GoreGotas.ossoNoMundo(zumbi, nome);
                if (p != null) {
                    vivos++;
                    return new float[] {p[0], p[1], p[2], VIVO};
                }
            }
            Integer indice = GorePose.indiceDoOsso(nome);
            if (GoreDerruba.deitado(zumbi, null)) {
                String noChao = clipeDoChao(zumbi.isFallOnFront());
                float[][] doChao = indice == null ? null : doClipe(noChao);
                if (doChao != null && indice >= 0 && indice < doChao.length) {
                    deitados++;
                    ultimoClipe = noChao;
                    float[] w = noMundo(doChao[indice], zumbi.getX(), zumbi.getY(), zumbi.getZ(), anguloDoCorpo(zumbi));
                    return new float[] {w[0], w[1], w[2], DEITADO};
                }
                deitadosSemClipe++;
                return new float[] {zumbi.getX(), zumbi.getY(), zumbi.getZ() + DEITADO_ACIMA_DO_CHAO / GoreBalistica.ANDAR, DEITADO};
            }
            GoreEvento.Aberto golpe = GoreEvento.aberto(zumbi);
            float[] peloPasso = indice == null ? null : doPasso(zumbi, indice, golpe);
            if (peloPasso != null) {
                return peloPasso;
            }
            String clipe = clipeDaSoltura(zumbi);
            float[][] posicoes = indice == null ? null : doClipe(clipe, tempoDoClipe);
            if (posicoes == null || indice < 0 || indice >= posicoes.length) {
                semPose++;
                return null;
            }
            ultimoClipe = clipe;
            float[] onde = lugarDoGolpe(golpe, zumbi);
            anotarSoltura(GorePose.clipeDaPose(zumbi) != null ? POSE_DA_MARCA : POSE_DA_REFERENCIA, tempoDoClipe, onde);
            float[] w = noMundo(posicoes[indice], onde[0], onde[1], zumbi.getZ(), onde[2]);
            doClipe++;
            return new float[] {w[0], w[1], w[2], CLIPE};
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static String clipeDoChao(boolean deBrucos) {
        return deBrucos ? CLIPE_DE_BRUCOS : CLIPE_DE_COSTAS;
    }

    static String ultimo() {
        return ultimoClipe.isEmpty() ? "-" : ultimoClipe;
    }

    static float[] centroDaCabeca(float[] osso, float[] topo, float acimaSemTopo) {
        if (osso == null) {
            return null;
        }
        if (topo == null) {
            return new float[] {osso[0], osso[1], osso[2] + acimaSemTopo};
        }
        return new float[] {(osso[0] + topo[0]) * 0.5f, (osso[1] + topo[1]) * 0.5f, (osso[2] + topo[2]) * 0.5f};
    }

    static String fonte(float[] p) {
        return p == null || p.length < 4 ? "sem_pose" : FONTES[(int) p[3]];
    }
}
