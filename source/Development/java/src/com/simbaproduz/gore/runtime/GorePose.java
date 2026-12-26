package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.objects.IsoDeadBody;
import zombie.util.Pool;

public final class GorePose {
    static final String OSSO_DEFERIDO = "Bip01";
    static final String CHAVE_DO_CLIPE = "SMBGORE_clipe";
    private static volatile Field malhaDasAnimacoes;
    private static volatile Field ossosDoCorpo;
    private static volatile long posadas;
    private static volatile long posadasNoCliente;
    private static volatile long semClipe;
    private static volatile long conferidas;
    static final float DESVIO_DO_P95 = 0.004f;
    private static volatile float desvioMaximo;
    private static volatile long acimaDoP95;
    static final float METROS_POR_UNIDADE = 1.5f;
    static final float DESVIO_ACEITO_CM = 1.0f;
    private static volatile float desvioMaximoCm;
    private static volatile long acimaDe1Cm;
    private static volatile float anguloMaximo;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static final java.util.Map<IsoZombie, Object[]> CLIPES_DA_MORTE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Set<IsoDeadBody> REGISTRADOS = java.util.Collections.newSetFromMap(
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));
    private static volatile long posadasServidor;
    private static volatile long posadasCliente;
    private static volatile long semMarca;
    private static volatile long semTabela;
    private static volatile long opcaoDesligada;
    private static volatile long daMorte;
    private static volatile long fracaoInvalida;
    private static volatile long reservasVivas;
    private static final java.util.Set<IsoDeadBody> PELA_VIDA = java.util.Collections.newSetFromMap(
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));
    static final long VALIDADE_DA_MORTE_MS = 5000L;
    static final String OSSOS_DIFERENTES = "ossos_diferentes";
    private static volatile long ossosDiferentes;
    private static volatile long posesNoCorpo;
    private static volatile long posesDoProprioCorpo;
    private static volatile long posesSemEsqueleto;
    static final String CLIPE_SOLTO = "clipe_solto";
    static final float PESO_INTEIRO = 0.999f;
    private static volatile long soltas;
    private static volatile float desvioSoltoMaximoCm;

    private GorePose() {
    }

    static boolean soltou(boolean servidor, float peso) {
        return !servidor && !(peso >= PESO_INTEIRO);
    }

    static float pesoNasFaixas(java.util.List<zombie.core.skinnedmodel.animation.AnimationTrack> faixas, String nome) {
        for (int i = 0; faixas != null && nome != null && i < faixas.size(); i++) {
            zombie.core.skinnedmodel.animation.AnimationTrack faixa = faixas.get(i);
            AnimationClip clipe = faixa == null ? null : faixa.getClip();
            if (clipe != null && nome.equals(clipe.name) && clipe.getDuration() > 0.0f) {
                return faixa.getBlendWeight();
            }
        }
        return -1.0f;
    }

    static float pesoDoClipe(IsoZombie zumbi, String nome) {
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = nome == null || !zumbi.hasAnimationPlayer() ? null : zumbi.getAnimationPlayer();
        return jogador == null || jogador.getMultiTrack() == null ? -1.0f : pesoNasFaixas(jogador.getMultiTrack().getTracks(), nome);
    }

    static void esquecer(IsoZombie zumbi) {
        CLIPES_DA_MORTE.remove(zumbi);
    }

    static void guardarClipeDaMorte(IsoZombie zumbi) {
        if (zumbi != null) {
            CLIPES_DA_MORTE.put(zumbi, new Object[] {clipeMarcado(zumbi), (int) zumbi.getOnlineID(), System.currentTimeMillis()});
        }
    }

    static Object[] daMorte(IsoZombie zumbi) {
        Object[] c = zumbi == null ? null : CLIPES_DA_MORTE.get(zumbi);
        return c == null || System.currentTimeMillis() - (Long) c[2] > VALIDADE_DA_MORTE_MS ? null : c;
    }

    static String clipeDaMorte(IsoZombie zumbi) {
        Object[] c = daMorte(zumbi);
        return c == null ? null : (String) c[0];
    }

    static int idDaMorte(IsoZombie zumbi) {
        Object[] c = daMorte(zumbi);
        return c != null ? (Integer) c[1] : zumbi == null ? -1 : zumbi.getOnlineID();
    }

    static boolean fracaoValida(boolean servidor, float fracao) {
        return servidor || fracao >= GoreTroca.FIM_DO_CLIPE;
    }

    static boolean reservaViva(boolean servidor, boolean opcao, String resultado) {
        return !servidor && opcao && ("sem_marca".equals(resultado) || "fracao_invalida".equals(resultado) || OSSOS_DIFERENTES.equals(resultado));
    }

    static boolean ossosIncompativeis(int ossosVivos, int ossosDaTabela) {
        return ossosVivos > 0 && ossosVivos != ossosDaTabela;
    }

    static int ossosVivos(IsoZombie zumbi, IsoDeadBody cadaver) {
        TwistableBoneTransform[] antes = cadaver.getDiedBoneTransforms();
        if (antes != null && antes.length > 0) {
            return antes.length;
        }
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        return jogador == null || !jogador.isReady() ? -1 : jogador.getNumBones();
    }

    static String clipeDaPose(IsoZombie zumbi) {
        String marcado = clipeMarcado(zumbi);
        return marcado != null ? marcado : clipeDaMorte(zumbi);
    }

    static String resultado(boolean opcao, String clipe, boolean tabela) {
        if (!opcao) {
            return "opcao_desligada";
        }
        if (clipe == null) {
            return "sem_marca";
        }
        return tabela ? "posada" : "sem_tabela";
    }

    static boolean registrarUmaVez(IsoDeadBody cadaver) {
        return cadaver != null && REGISTRADOS.add(cadaver);
    }

    static String contagem() {
        return "poses_da_tabela=" + posadas + " poses_da_tabela_no_cliente=" + posadasNoCliente + " poses_sem_clipe=" + semClipe + " poses_conferidas=" + conferidas
                + " pose_no_corpo=" + posesNoCorpo + " pose_do_proprio_corpo=" + posesDoProprioCorpo + " pose_sem_esqueleto=" + posesSemEsqueleto + " pose_ossos_diferentes=" + ossosDiferentes + " pose_desvio_max=" + Math.round(desvioMaximo * 10000.0f) / 10000.0f + " pose_desvio_acima_0004=" + acimaDoP95
                + " pose_desvio_cm_max=" + Math.round(desvioMaximoCm * 100.0f) / 100.0f + " pose_acima_de_1cm=" + acimaDe1Cm
                + " pose_angulo_final_max_graus=" + Math.round(anguloMaximo * 100.0f) / 100.0f + " pose_falhas=" + falhas
                + " pose_posadas_servidor=" + posadasServidor + " pose_posadas_cliente=" + posadasCliente + " pose_sem_marca=" + semMarca
                + " pose_sem_tabela=" + semTabela + " pose_opcao_desligada=" + opcaoDesligada + " pose_clipe_da_morte=" + daMorte
                + " pose_fracao_invalida=" + fracaoInvalida + " pose_reservas_vivas=" + reservasVivas + " pose_clipe_solto=" + soltas
                + " pose_clipe_solto_desvio_cm_max=" + Math.round(desvioSoltoMaximoCm * 100.0f) / 100.0f + " " + GorePoseViva.contagem()
                + (ultimaFalha.isEmpty() ? "" : " pose_ultima_falha=" + ultimaFalha);
    }

    static TwistableBoneTransform[] remapear(TwistableBoneTransform[] doJogo, java.util.Map<String, Integer> indicesDoJogo,
                                             java.util.Map<String, Integer> indicesDoCorpo, int ossosDoCorpo, TwistableBoneTransform[] reserva,
                                             java.util.List<org.lwjgl.util.vector.Matrix4f> bind) {
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(ossosDoCorpo);
        for (TwistableBoneTransform osso : pose) {
            osso.setIdentity();
        }
        for (java.util.Map.Entry<String, Integer> e : indicesDoCorpo.entrySet()) {
            int i = e.getValue();
            if (i < 0 || i >= ossosDoCorpo) {
                continue;
            }
            Integer g = indicesDoJogo.get(e.getKey());
            if (g != null && g >= 0 && g < doJogo.length) {
                pose[i].set(doJogo[g]);
            } else if (reserva != null && i < reserva.length) {
                pose[i].set(reserva[i]);
            } else if (bind != null && i < bind.size() && bind.get(i) != null) {
                pose[i].set(bind.get(i));
            }
        }
        return pose;
    }

    static boolean mesmaOrdem(java.util.Map<String, Integer> indicesDoJogo, java.util.Map<String, Integer> indicesDoCorpo, int ossosDoJogo, int ossosDoCorpo) {
        if (ossosDoJogo != ossosDoCorpo || indicesDoJogo.size() != indicesDoCorpo.size()) {
            return false;
        }
        for (java.util.Map.Entry<String, Integer> e : indicesDoCorpo.entrySet()) {
            if (!e.getValue().equals(indicesDoJogo.get(e.getKey()))) {
                return false;
            }
        }
        return true;
    }

    static SkinningData esqueletoDoCorpo(IsoZombie zumbi) {
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = zumbi != null && zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        return jogador == null ? null : jogador.getSkinningData();
    }

    static TwistableBoneTransform[] noCorpoDoZumbi(TwistableBoneTransform[] doJogo, IsoZombie zumbi) throws ReflectiveOperationException {
        SkinningData corpo = esqueletoDoCorpo(zumbi);
        SkinningData jogo = esqueleto();
        if (doJogo == null || corpo == null || jogo == null || corpo == jogo || corpo.boneIndices == null || jogo.boneIndices == null
                || mesmaOrdem(jogo.boneIndices, corpo.boneIndices, doJogo.length, corpo.numBones())) {
            return doJogo;
        }
        TwistableBoneTransform[] viva = poseDoQuadro(zumbi);
        TwistableBoneTransform[] pose = remapear(doJogo, jogo.boneIndices, corpo.boneIndices, corpo.numBones(), viva, corpo.bindPose);
        Pool.tryRelease(viva);
        Pool.tryRelease(doJogo);
        return pose;
    }

    static TwistableBoneTransform[] noCorpo(TwistableBoneTransform[] doJogo, IsoZombie zumbi, IsoDeadBody cadaver, boolean servidor)
            throws ReflectiveOperationException {
        SkinningData corpo = esqueletoDoCorpo(zumbi);
        SkinningData jogo = esqueleto();
        if (doJogo == null || corpo == null || jogo == null || corpo == jogo || corpo.boneIndices == null || jogo.boneIndices == null
                || mesmaOrdem(jogo.boneIndices, corpo.boneIndices, doJogo.length, corpo.numBones())) {
            return doJogo;
        }
        TwistableBoneTransform[] antes = cadaver.getDiedBoneTransforms();
        TwistableBoneTransform[] viva = antes != null && antes.length == corpo.numBones() ? antes : servidor ? null : poseDoQuadro(zumbi);
        TwistableBoneTransform[] pose = remapear(doJogo, jogo.boneIndices, corpo.boneIndices, corpo.numBones(), viva, corpo.bindPose);
        if (viva != null && viva != antes) {
            Pool.tryRelease(viva);
        }
        Pool.tryRelease(doJogo);
        posesNoCorpo++;
        return pose;
    }

    static Integer indiceDoOsso(String osso) {
        try {
            SkinningData esqueleto = esqueleto();
            return esqueleto == null || esqueleto.boneIndices == null ? null : esqueleto.boneIndices.get(osso);
        } catch (ReflectiveOperationException erro) {
            falhar(erro);
            return null;
        }
    }

    static String clipeMarcado(IsoZombie zumbi) {
        GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
        return clipe == null ? null : clipe.nome();
    }

    static TwistableBoneTransform[] poseFinal(String clipe) throws ReflectiveOperationException {
        AnimationClip animacao = clipe == null ? null : ModelManager.instance.getAnimationClip(clipe);
        SkinningData esqueleto = esqueleto();
        if (animacao == null || esqueleto == null) {
            return null;
        }
        Integer deferido = esqueleto.boneIndices == null ? null : esqueleto.boneIndices.get(OSSO_DEFERIDO);
        float[][] ossos = ossosFinais(animacao, esqueleto.numBones(), deferido == null ? -1 : deferido);
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(ossos.length);
        for (int i = 0; i < ossos.length; i++) {
            float[] o = ossos[i];
            pose[i].set(new Vector3f(o[0], o[1], o[2]), new Quaternion(o[3], o[4], o[5], o[6]), new Vector3f(o[7], o[8], o[9]));
        }
        return pose;
    }

    static float[][] ossosFinais(AnimationClip animacao, int ossos, int deferido) {
        return ossosFinais(animacao, GoreEspelho.tabelaDoClipe(animacao), GoreCompacto.de(animacao), ossos, deferido);
    }

    static float[][] ossosIniciais(AnimationClip animacao, int ossos, int deferido) {
        return ossosNoQuadro(animacao, GoreEspelho.tabelaDoClipe(animacao), GoreCompacto.de(animacao), ossos, deferido, false);
    }

    static float[][] ossosNoTempo(AnimationClip animacao, int ossos, int deferido, float tempo) {
        int[] espelho = GoreEspelho.tabelaDoClipe(animacao);
        GoreCompacto compacto = GoreCompacto.de(animacao);
        float t = Math.max(0.0f, Math.min(tempo, animacao.getDuration()));
        float[][] saida = new float[ossos][];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int i = 0; i < ossos; i++) {
            if (i >= GoreCompacto.OSSOS) {
                Keyframe.setIdentity(p, q, s);
            } else if (compacto != null) {
                compacto.amostrar(GoreEspelho.par(i, espelho), t, true, p, q, s);
                GoreEspelho.refletir(espelho, i, p, q, s);
            } else {
                Keyframe[] quadros = animacao.getBoneFramesAt(GoreEspelho.par(i, espelho));
                if (quadros == null || quadros.length == 0) {
                    Keyframe.setIdentity(p, q, s);
                } else {
                    int k = quadroAntes(quadros, t);
                    if (k + 1 < quadros.length && quadros[k].time < t) {
                        Keyframe.lerp(quadros[k], quadros[k + 1], t, p, q, s);
                    } else {
                        quadros[k].get(p, q, s);
                    }
                    GoreEspelho.refletir(espelho, i, p, q, s);
                }
            }
            if (i == deferido) {
                p.x = 0.0f;
                p.y = 0.0f;
            }
            saida[i] = new float[] {p.x, p.y, p.z, q.x, q.y, q.z, q.w, s.x, s.y, s.z};
        }
        return saida;
    }

    static int quadroAntes(Keyframe[] quadros, float t) {
        int k = 0;
        while (k + 1 < quadros.length && quadros[k + 1].time <= t) {
            k++;
        }
        return k;
    }

    static float[][] ossosFinais(AnimationClip animacao, int[] espelho, GoreCompacto compacto, int ossos, int deferido) {
        return ossosNoQuadro(animacao, espelho, compacto, ossos, deferido, true);
    }

    static float[][] ossosNoQuadro(AnimationClip animacao, int[] espelho, GoreCompacto compacto, int ossos, int deferido, boolean noFim) {
        float fim = noFim ? animacao.getDuration() : 0.0f;
        float[][] saida = new float[ossos][];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int i = 0; i < ossos; i++) {
            if (i >= GoreCompacto.OSSOS) {
                Keyframe.setIdentity(p, q, s);
            } else if (compacto != null) {
                compacto.amostrar(GoreEspelho.par(i, espelho), fim, true, p, q, s);
                GoreEspelho.refletir(espelho, i, p, q, s);
            } else {
                Keyframe[] quadros = animacao.getBoneFramesAt(GoreEspelho.par(i, espelho));
                if (quadros == null || quadros.length == 0) {
                    Keyframe.setIdentity(p, q, s);
                } else {
                    quadros[noFim ? quadros.length - 1 : 0].get(p, q, s);
                    GoreEspelho.refletir(espelho, i, p, q, s);
                }
            }
            if (i == deferido) {
                p.x = 0.0f;
                p.y = 0.0f;
            }
            saida[i] = new float[] {p.x, p.y, p.z, q.x, q.y, q.z, q.w, s.x, s.y, s.z};
        }
        return saida;
    }

    interface Fonte {
        void ler(int osso, TwistableBoneTransform saida);
    }

    static TwistableBoneTransform[] copiarPose(int ossos, Fonte fonte) {
        if (ossos <= 0) {
            return null;
        }
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(ossos);
        for (int i = 0; i < ossos; i++) {
            fonte.ler(i, pose[i]);
        }
        return pose;
    }

    static TwistableBoneTransform[] poseDoQuadro(IsoZombie zumbi) {
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        if (jogador == null || !jogador.isReady() || jogador.isBoneTransformsNeedFirstFrame()) {
            return null;
        }
        return copiarPose(jogador.getNumBones(), (i, saida) -> jogador.getBoneTransformAt(i, saida));
    }

    static float anguloDesenhado(IsoZombie zumbi) {
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = zumbi.hasAnimationPlayer() ? zumbi.getAnimationPlayer() : null;
        if (jogador == null || !jogador.isReady()) {
            return Float.NaN;
        }
        return jogador.getRenderedAngle() - (float) (Math.PI / 2.0);
    }

    static float diferencaEmGraus(float a, float b) {
        double d = Math.IEEEremainder(a - b, 2.0 * Math.PI);
        return (float) Math.abs(Math.toDegrees(d));
    }

    static float[][] posicoesNoModelo(TwistableBoneTransform[] pose, java.util.List<Integer> pais) {
        int n = pose.length;
        float[][] posicao = new float[n][];
        float[][] giro = new float[n][];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        for (int feitos = 0, volta = 0; feitos < n && volta <= n; volta++) {
            for (int i = 0; i < n; i++) {
                if (posicao[i] != null) {
                    continue;
                }
                int pai = pais == null || i >= pais.size() || pais.get(i) == null ? -1 : pais.get(i);
                if (pai >= 0 && pai < n && posicao[pai] == null) {
                    continue;
                }
                pose[i].getPRS(p, q, s);
                float[] local = {q.x, q.y, q.z, q.w};
                if (pai < 0 || pai >= n) {
                    posicao[i] = new float[] {p.x, p.y, p.z};
                    giro[i] = local;
                } else {
                    float[] r = girar(giro[pai], new float[] {p.x, p.y, p.z});
                    posicao[i] = new float[] {posicao[pai][0] + r[0], posicao[pai][1] + r[1], posicao[pai][2] + r[2]};
                    giro[i] = compor(giro[pai], local);
                }
                feitos++;
            }
        }
        return posicao;
    }

    static float[] compor(float[] a, float[] b) {
        return new float[] {a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1], a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
            a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3], a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]};
    }

    static float[] girar(float[] q, float[] v) {
        float[] r = compor(compor(q, new float[] {v[0], v[1], v[2], 0.0f}), new float[] {-q[0], -q[1], -q[2], q[3]});
        return new float[] {r[0], r[1], r[2]};
    }

    static float desvioEmCm(TwistableBoneTransform[] a, TwistableBoneTransform[] b, java.util.List<Integer> pais) {
        if (a == null || b == null || a.length != b.length) {
            return -1.0f;
        }
        float[][] pa = posicoesNoModelo(a, pais);
        float[][] pb = posicoesNoModelo(b, pais);
        float maior = 0.0f;
        for (int i = 0; i < pa.length; i++) {
            if (pa[i] == null || pb[i] == null) {
                continue;
            }
            float dx = pa[i][0] - pb[i][0];
            float dy = pa[i][1] - pb[i][1];
            float dz = pa[i][2] - pb[i][2];
            maior = Math.max(maior, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * METROS_POR_UNIDADE * 100.0f);
        }
        return maior;
    }

    static boolean posar(IsoZombie zumbi, IsoDeadBody cadaver) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                boolean servidor = zombie.network.GameServer.server;
                if (zumbi == null || cadaver == null || cadaver.hasModData() && cadaver.getModData().rawget(CHAVE_DO_CLIPE) != null) {
                    return false;
                }
                boolean opcao = GoreOpcoes.cadaverNaPose();
                String clipe = clipeDaPose(zumbi);
                boolean marcadaAgora = clipeMarcado(zumbi) != null;
                boolean noFim = !servidor && clipe != null && GoreQuedaLimite.noFim(zumbi);
                float fracaoAgora = servidor || clipe == null ? -1.0f : noFim ? 1.0f : GoreTrajeto.tempoDoClipe(zumbi, clipe);
                float pesoAgora = servidor || clipe == null ? -1.0f : noFim ? 1.0f : pesoDoClipe(zumbi, clipe);
                TwistableBoneTransform[] pose = opcao && clipe != null && fracaoValida(servidor, fracaoAgora) ? poseFinal(clipe) : null;
                String r = opcao && clipe != null && !fracaoValida(servidor, fracaoAgora) ? "fracao_invalida" : resultado(opcao, clipe, pose != null);
                pose = noCorpo(pose, zumbi, cadaver, servidor);
                if (pose != null && ossosIncompativeis(servidor ? -1 : ossosVivos(zumbi, cadaver), pose.length)) {
                    Pool.tryRelease(pose);
                    pose = null;
                    r = OSSOS_DIFERENTES;
                    ossosDiferentes++;
                }
                if (pose == null) {
                    if (reservaViva(servidor, opcao, r) && posarPelaVida(zumbi, cadaver, r, clipe, marcadaAgora, fracaoAgora)) {
                        return true;
                    }
                    if (registrarUmaVez(cadaver)) {
                        semClipe += "sem_tabela".equals(r) ? 1 : 0;
                        semTabela += "sem_tabela".equals(r) ? 1 : 0;
                        semMarca += "sem_marca".equals(r) ? 1 : 0;
                        opcaoDesligada += "opcao_desligada".equals(r) ? 1 : 0;
                        fracaoInvalida += "fracao_invalida".equals(r) ? 1 : 0;
                        GoreRegistro.anotar(servidor ? "srv_pose_do_cadaver" : "cli_pose_do_cadaver", "z=" + idDaMorte(zumbi) + "|resultado=" + r
                                + "|clipe=" + (clipe == null ? "-" : clipe) + "|marcada=" + marcadaAgora + "|em="
                                + GoreRegistro.pos(cadaver.getX(), cadaver.getY()) + "|fracao=" + (servidor || clipe == null ? "-" : GoreRegistro.num(fracaoAgora))
                                + "|desvio_cm=-|angulo_corrigido_graus=-|angulo_final_graus=-");
                    }
                    return false;
                }
                if (!marcadaAgora) {
                    daMorte++;
                }
                TwistableBoneTransform[] antes = cadaver.getDiedBoneTransforms();
                TwistableBoneTransform[] vivo = antes != null && antes.length == pose.length ? antes : servidor ? null : poseDoQuadro(zumbi);
                SkinningData pele = esqueleto();
                float cm = vivo == null || vivo.length != pose.length ? -1.0f : desvioEmCm(vivo, pose, pele == null ? null : pele.skeletonHierarchy);
                if (vivo != null && vivo.length == pose.length) {
                    conferidas++;
                    float d = desvio(vivo, pose);
                    desvioMaximo = Math.max(desvioMaximo, d);
                    if (acimaDoP95(d)) {
                        acimaDoP95++;
                    }
                }
                if (cm >= 0.0f) {
                    desvioMaximoCm = Math.max(desvioMaximoCm, cm);
                    acimaDe1Cm += cm > DESVIO_ACEITO_CM ? 1 : 0;
                }
                if (soltou(servidor, pesoAgora) && posarPelaVida(zumbi, cadaver, CLIPE_SOLTO, clipe, marcadaAgora, fracaoAgora)) {
                    if (vivo != antes) {
                        Pool.tryRelease(vivo);
                    }
                    Pool.tryRelease(pose);
                    soltas++;
                    desvioSoltoMaximoCm = Math.max(desvioSoltoMaximoCm, cm);
                    GorePoseViva.enviar(cadaver, clipe);
                    GoreRegistro.anotar("cli_pose_solta", "z=" + idDaMorte(zumbi) + "|clipe=" + clipe + "|peso_do_clipe=" + GoreRegistro.num(pesoAgora)
                            + "|fracao=" + GoreRegistro.num(fracaoAgora) + "|desvio_da_tabela_cm=" + (cm < 0.0f ? "-" : GoreRegistro.num(cm))
                            + "|em=" + GoreRegistro.pos(cadaver.getX(), cadaver.getY()));
                    return true;
                }
                float anguloAntes = cadaver.getAngle();
                float desenhado = servidor ? Float.NaN : anguloDesenhado(zumbi);
                if (!Float.isNaN(desenhado)) {
                    cadaver.setForwardDirectionAngle(desenhado);
                }
                float corrigido = Float.isNaN(desenhado) ? -1.0f : diferencaEmGraus(desenhado, anguloAntes);
                float finalEmGraus = Float.isNaN(desenhado) ? -1.0f : diferencaEmGraus(desenhado, cadaver.getAngle());
                anguloMaximo = Math.max(anguloMaximo, finalEmGraus);
                if (vivo != antes) {
                    Pool.tryRelease(vivo);
                }
                campoDosOssos().set(cadaver, pose);
                Pool.tryRelease(antes);
                cadaver.ragdollFall = true;
                cadaver.getModData().rawset(CHAVE_DO_CLIPE, clipe);
                if (servidor) {
                    posadas++;
                    posadasServidor++;
                    GorePoseViva.esperar(cadaver, GoreEvento.matadorDoAberto(zumbi));
                } else {
                    posadasNoCliente++;
                    posadasCliente++;
                }
                registrarUmaVez(cadaver);
                GoreRegistro.anotar(servidor ? "srv_pose_do_cadaver" : "cli_pose_do_cadaver", "z=" + idDaMorte(zumbi) + "|resultado=posada|clipe=" + clipe
                        + "|marcada=" + marcadaAgora + "|em=" + GoreRegistro.pos(cadaver.getX(), cadaver.getY())
                        + "|fracao=" + (servidor ? "-" : GoreRegistro.num(fracaoAgora)) + "|desvio_cm=" + (cm < 0.0f ? "-" : GoreRegistro.num(cm))
                        + "|angulo_corrigido_graus=" + (corrigido < 0.0f ? "-" : GoreRegistro.num(corrigido)) + "|angulo_final_graus="
                        + (finalEmGraus < 0.0f ? "-" : GoreRegistro.num(finalEmGraus)));
                return true;
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        } finally {
            GoreTempo.terminar("morte_pose", relogioDoGore);
        }
    }

    static boolean posarPelaVida(IsoZombie zumbi, IsoDeadBody cadaver, String motivo, String clipe, boolean marcada, float fracao)
            throws ReflectiveOperationException {
        if (PELA_VIDA.contains(cadaver)) {
            return true;
        }
        TwistableBoneTransform[] viva = poseDoQuadro(zumbi);
        if (viva == null) {
            return false;
        }
        TwistableBoneTransform[] antes = cadaver.getDiedBoneTransforms();
        float anguloAntes = cadaver.getAngle();
        float desenhado = anguloDesenhado(zumbi);
        if (!Float.isNaN(desenhado)) {
            cadaver.setForwardDirectionAngle(desenhado);
        }
        campoDosOssos().set(cadaver, viva);
        if (antes != null && antes != viva) {
            Pool.tryRelease(antes);
        }
        cadaver.ragdollFall = true;
        PELA_VIDA.add(cadaver);
        reservasVivas++;
        registrarUmaVez(cadaver);
        float corrigido = Float.isNaN(desenhado) ? -1.0f : diferencaEmGraus(desenhado, anguloAntes);
        float finalEmGraus = Float.isNaN(desenhado) ? -1.0f : diferencaEmGraus(desenhado, cadaver.getAngle());
        GoreRegistro.anotar("cli_pose_do_cadaver", "z=" + idDaMorte(zumbi) + "|resultado=reserva_viva|motivo=" + motivo + "|clipe=" + (clipe == null ? "-" : clipe)
                + "|marcada=" + marcada + "|em=" + GoreRegistro.pos(cadaver.getX(), cadaver.getY()) + "|fracao=" + (clipe == null ? "-" : GoreRegistro.num(fracao))
                + "|desvio_cm=0.00|angulo_corrigido_graus=" + (corrigido < 0.0f ? "-" : GoreRegistro.num(corrigido)) + "|angulo_final_graus="
                + (finalEmGraus < 0.0f ? "-" : GoreRegistro.num(finalEmGraus)));
        return true;
    }

    static boolean acimaDoP95(float desvio) {
        return desvio > DESVIO_DO_P95;
    }

    static float desvio(TwistableBoneTransform[] local, TwistableBoneTransform[] tabela) {
        Vector3f p = new Vector3f();
        Quaternion a = new Quaternion();
        Quaternion b = new Quaternion();
        Vector3f s = new Vector3f();
        float maior = 0.0f;
        for (int i = 0; i < local.length; i++) {
            local[i].getPRS(p, a, s);
            tabela[i].getPRS(p, b, s);
            float ponto = Math.abs(a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w);
            maior = Math.max(maior, 1.0f - Math.min(1.0f, ponto));
        }
        return maior;
    }

    private static SkinningData esqueletoDoVisual(IsoDeadBody corpo) {
        HumanVisual visual = corpo.getHumanVisual();
        Model modelo = visual == null ? null : visual.getModel();
        return modelo == null || modelo.mesh == null ? null : modelo.mesh.skinningData;
    }

    private static java.util.List<org.lwjgl.util.vector.Matrix4f> emRepouso(SkinningData pele) {
        java.util.List<org.lwjgl.util.vector.Matrix4f> locais = new java.util.ArrayList<>();
        for (int i = 0; i < pele.boneOffset.size() && i < pele.skeletonHierarchy.size(); i++) {
            int pai = pele.skeletonHierarchy.get(i);
            org.lwjgl.util.vector.Matrix4f noModelo = org.lwjgl.util.vector.Matrix4f.invert(pele.boneOffset.get(i), new org.lwjgl.util.vector.Matrix4f());
            locais.add(noModelo == null || pai < 0 ? noModelo : org.lwjgl.util.vector.Matrix4f.mul(noModelo, pele.boneOffset.get(pai), new org.lwjgl.util.vector.Matrix4f()));
        }
        return locais;
    }

    static TwistableBoneTransform[] noVisual(TwistableBoneTransform[] doJogo, IsoDeadBody corpo) throws ReflectiveOperationException {
        SkinningData proprio = esqueletoDoVisual(corpo);
        SkinningData jogo = esqueleto();
        if (doJogo == null || proprio == null || jogo == null || proprio == jogo || proprio.boneIndices == null || jogo.boneIndices == null
                || proprio.boneOffset == null || proprio.skeletonHierarchy == null
                || mesmaOrdem(jogo.boneIndices, proprio.boneIndices, doJogo.length, proprio.numBones())) {
            return doJogo;
        }
        TwistableBoneTransform[] pose = remapear(doJogo, jogo.boneIndices, proprio.boneIndices, proprio.numBones(), null, emRepouso(proprio));
        Pool.tryRelease(doJogo);
        posesNoCorpo++;
        return pose;
    }

    static SkinningData esqueletoDaPose(IsoDeadBody corpo) throws ReflectiveOperationException {
        TwistableBoneTransform[] pose = corpo == null ? null : corpo.getDiedBoneTransforms();
        if (pose == null) {
            return null;
        }
        SkinningData jogo = esqueleto();
        if (temOssos(jogo, pose.length)) {
            return jogo;
        }
        SkinningData proprio = esqueletoDoVisual(corpo);
        if (temOssos(proprio, pose.length)) {
            posesDoProprioCorpo++;
            return proprio;
        }
        posesSemEsqueleto++;
        return null;
    }

    private static boolean temOssos(SkinningData esqueleto, int ossos) {
        return esqueleto != null && esqueleto.skeletonHierarchy != null && esqueleto.skeletonHierarchy.size() == ossos;
    }

    static SkinningData esqueletoDoJogo() throws ReflectiveOperationException {
        return esqueleto();
    }

    private static SkinningData esqueleto() throws ReflectiveOperationException {
        Field campo = malhaDasAnimacoes;
        if (campo == null) {
            campo = ModelManager.class.getDeclaredField("animModel");
            campo.setAccessible(true);
            malhaDasAnimacoes = campo;
        }
        Object malha = campo.get(ModelManager.instance);
        return malha instanceof ModelMesh m ? m.skinningData : null;
    }

    static void gravarOssos(IsoDeadBody cadaver, TwistableBoneTransform[] pose) throws ReflectiveOperationException {
        TwistableBoneTransform[] antes = cadaver.getDiedBoneTransforms();
        campoDosOssos().set(cadaver, pose);
        if (antes != null && antes != pose) {
            Pool.tryRelease(antes);
        }
    }

    private static Field campoDosOssos() throws NoSuchFieldException {
        Field campo = ossosDoCorpo;
        if (campo == null) {
            campo = IsoDeadBody.class.getDeclaredField("diedBoneTransforms");
            campo.setAccessible(true);
            ossosDoCorpo = campo;
        }
        return campo;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
