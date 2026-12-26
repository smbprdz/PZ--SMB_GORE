package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.GameTime;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreMetadeBaixo {
    static final String TABELA = "media/SMBGORE/metade_baixo.txt";
    static final String PREFIXO_DA_CASA = "metade_baixo_";
    static final List<String> ESTADOS = List.of("parado", "andando", "avanco", "correndo");
    static final List<String> POSES = List.of("brucos", "lado", "costas");
    static final String PARADO = "parado";
    static final String CHAVE_DO_INSTANTE = "SMBGORE_metade_ms";
    static final String CHAVE_DA_QUEDA = "SMBGORE_metade";
    static final float QUADROS_POR_SEGUNDO = 30.0f;
    static final float METROS_POR_NATIVO = 1.82f;
    static final int QUADROS_NO_ISO = 8;
    static final float CURVA_DOS_QUADROS = 2.0f;
    static final float FOLGA_DO_ALCANCE = 1.5f;
    static final float TRAJETO_MAXIMO = 50.0f;
    static final float DURACAO_MAXIMA = 60.0f;
    static final String SORTEADA = "sorteada";
    static final String CURTA = "curta";
    static final String NO_LUGAR = "parado_no_lugar";
    static final int CANAL_DO_LADO = 3101;
    static final int CANAL_DO_CLIPE = 3102;
    static final String[] OSSOS_DO_ENVELOPE = {"Bip01_Pelvis", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_L_Toe0", "Bip01_R_Thigh",
        "Bip01_R_Calf", "Bip01_R_Foot", "Bip01_R_Toe0"};
    static final String OSSO_DA_PELVE = "Bip01_Pelvis";
    private static volatile Map<String, List<Linha>> casas;
    private static final Map<String, float[]> CENTROS = new ConcurrentHashMap<>();
    private static final Map<IsoDeadBody, Queda> QUEDAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<IsoDeadBody> VISTOS = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Map<String, Long> RECUSAS = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<SkinningData, Object[]> MAPAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Object[] alcanceDaTabela;
    private static volatile Field campoDosOssos;
    private static volatile String recusaDaTabela = "";
    private static volatile long nascidas;
    private static volatile long sorteadas;
    private static volatile long curtas;
    private static volatile long noLugar;
    private static volatile long quedasVistas;
    private static volatile long quedasTarde;
    private static volatile long quedasTerminadas;
    private static volatile long cartasPreparadas;
    private static volatile long quadros3D;
    private static volatile long nanos3D;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreMetadeBaixo() {
    }

    record Linha(String casa, int indice, String clipe, float duracao, String pose, boolean curta, float comprimento, float largura, float giro,
                 float[] trajeto, String entrada, float instante) {
        static Linha ler(String texto) {
            String[] c = texto.split("\\|", -1);
            if (c.length != 9 || !c[0].matches("metade_baixo_(parado|andando|avanco|correndo)_[ed]") || !c[2].matches("[A-Za-z0-9_]{1,96}")
                    || !POSES.contains(c[4]) || !("true".equals(c[5]) || "false".equals(c[5]))) {
                return null;
            }
            try {
                int indice = Integer.parseInt(c[1]);
                float duracao = Float.parseFloat(c[3]);
                String[] env = c[6].split(",", -1);
                if (indice < 0 || !(duracao > 0.0f) || duracao > DURACAO_MAXIMA || env.length != 3) {
                    return null;
                }
                float comprimento = Float.parseFloat(env[0]);
                float largura = Float.parseFloat(env[1]);
                float giro = Float.parseFloat(env[2]);
                if (!(comprimento >= 0.0f && comprimento <= 10.0f) || !(largura >= 0.0f && largura <= 10.0f) || !(Math.abs(giro) <= 360.0f)) {
                    return null;
                }
                String[] pontos = c[7].split(";", -1);
                if (pontos.length < 2) {
                    return null;
                }
                float[] trajeto = new float[pontos.length * 2];
                for (int k = 0; k < pontos.length; k++) {
                    String[] fe = pontos[k].split(",", -1);
                    if (fe.length != 2) {
                        return null;
                    }
                    float f = Float.parseFloat(fe[0]);
                    float e = Float.parseFloat(fe[1]);
                    if (!(Math.abs(f) <= TRAJETO_MAXIMO) || !(Math.abs(e) <= TRAJETO_MAXIMO)) {
                        return null;
                    }
                    trajeto[k * 2] = f;
                    trajeto[k * 2 + 1] = e;
                }
                if (Math.abs(trajeto[0]) > 1.0e-3f || Math.abs(trajeto[1]) > 1.0e-3f) {
                    return null;
                }
                int arroba = c[8].lastIndexOf('@');
                String entrada = arroba <= 0 ? "" : c[8].substring(0, arroba);
                if (!entrada.matches("[A-Za-z0-9_]{1,64}(\\.x)?")) {
                    return null;
                }
                float instante = Float.parseFloat(c[8].substring(arroba + 1));
                if (!(instante >= 0.0f) || instante > DURACAO_MAXIMA) {
                    return null;
                }
                return new Linha(c[0], indice, c[2], duracao, c[4], "true".equals(c[5]), comprimento, largura, giro, trajeto,
                        entrada.endsWith(".x") ? entrada.substring(0, entrada.length() - 2) : entrada, instante);
            } catch (NumberFormatException erro) {
                return null;
            }
        }

        String estado() {
            return casa.substring(PREFIXO_DA_CASA.length(), casa.length() - 2);
        }

        char lado() {
            return casa.charAt(casa.length() - 1);
        }

        int pontos() {
            return trajeto.length / 2;
        }

        float giroEmRadianos() {
            return (float) Math.toRadians(giro);
        }
    }

    record Escolha(Linha linha, String motivo, boolean noLugar, float x, float y) {
    }

    record Nascimento(Linha linha, String marca, float x0, float y0, int z, float frente, boolean noLugar, float x, float y, String motivo,
                      String estado, char lado) {
        float giro() {
            return linha.giroEmRadianos();
        }

        float angulo() {
            return (float) Math.IEEEremainder(frente - giro(), 2.0 * Math.PI);
        }
    }

    static final class Queda {
        final IsoDeadBody corpo;
        final Linha linha;
        final float x0;
        final float y0;
        final float frente;
        final boolean noLugar;
        final double instante;
        final float fx;
        final float fy;
        DeadBodyAtlas.BodyTexture[] cartas;
        float[] tempos;
        int carta = -1;
        boolean semCartas;
        Matrix4f[] modeloFinal;

        Queda(IsoDeadBody corpo, Linha linha, float x0, float y0, float frente, boolean noLugar, double instante) {
            this.corpo = corpo;
            this.linha = linha;
            this.x0 = x0;
            this.y0 = y0;
            this.frente = frente;
            this.noLugar = noLugar;
            this.instante = instante;
            this.fx = corpo.getX();
            this.fy = corpo.getY();
        }
    }

    static String contagem() {
        Map<String, List<Linha>> tabela = casas;
        return "metade_baixo_casas=" + (tabela == null ? -1 : tabela.size()) + (recusaDaTabela.isEmpty() ? "" : " metade_baixo_tabela_recusada="
                + recusaDaTabela) + " metade_baixo_nascidas=" + nascidas + " metade_baixo_sorteadas=" + sorteadas + " metade_baixo_curtas=" + curtas
                + " metade_baixo_no_lugar=" + noLugar + " metade_baixo_recusas=" + RECUSAS.toString().replace(" ", "") + " cli_metade_quedas="
                + quedasVistas + " cli_metade_tarde=" + quedasTarde + " cli_metade_terminadas=" + quedasTerminadas + " cli_metade_ativas=" + QUEDAS.size()
                + " cli_metade_cartas=" + cartasPreparadas + " cli_metade_quadros_3d=" + quadros3D + " cli_metade_us_3d="
                + (quadros3D == 0 ? 0 : Math.round(nanos3D / 1000.0 / quadros3D)) + " metade_baixo_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " metade_baixo_ultima_falha=" + ultimaFalha);
    }

    static Map<String, List<Linha>> lerTabela(List<String> linhas, Predicate<String> carregado) {
        Map<String, List<Linha>> lidas = new LinkedHashMap<>();
        for (String bruta : linhas) {
            if (bruta == null || bruta.isBlank()) {
                continue;
            }
            Linha l = Linha.ler(bruta.trim());
            if (l == null) {
                recusaDaTabela = "campo";
                return Map.of();
            }
            List<Linha> lista = lidas.computeIfAbsent(l.casa(), k -> new ArrayList<>());
            if (l.indice() != lista.size()) {
                recusaDaTabela = "indice";
                return Map.of();
            }
            if (!carregado.test(l.clipe())) {
                recusaDaTabela = "clipe:" + l.clipe();
                return Map.of();
            }
            lista.add(l);
        }
        for (Map.Entry<String, List<Linha>> e : lidas.entrySet()) {
            if (e.getValue().stream().filter(Linha::curta).count() != 1) {
                recusaDaTabela = "curta:" + e.getKey();
                return Map.of();
            }
            e.setValue(List.copyOf(e.getValue()));
        }
        recusaDaTabela = "";
        return Collections.unmodifiableMap(lidas);
    }

    static Map<String, List<Linha>> casas() {
        Map<String, List<Linha>> prontas = casas;
        if (prontas != null) {
            return prontas;
        }
        if (ModelManager.instance == null) {
            return Map.of();
        }
        synchronized (GoreMetadeBaixo.class) {
            if (casas == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(TABELA);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhar(erro);
                }
                casas = lerTabela(linhas, nome -> ModelManager.instance.getAnimationClip(nome) != null);
            }
            return casas;
        }
    }

    static void usarTabela(Map<String, List<Linha>> tabela) {
        casas = tabela;
        CENTROS.clear();
    }

    static Linha linha(String casa, int indice) {
        List<Linha> lista = casa == null ? null : casas().get(casa);
        return lista == null || indice < 0 || indice >= lista.size() ? null : lista.get(indice);
    }

    static Linha curtaDe(List<Linha> lista) {
        if (lista != null) {
            for (Linha l : lista) {
                if (l.curta()) {
                    return l;
                }
            }
        }
        return null;
    }

    static String estadoDoCorte(String situacao) {
        return situacao != null && ESTADOS.contains(situacao) ? situacao : PARADO;
    }

    static char ladoPelaSemente(long semente) {
        return GoreSemente.uniforme(semente, CANAL_DO_LADO) < 0.5f ? 'e' : 'd';
    }

    static char ladoDoCorte(char doGolpe, long semente) {
        return doGolpe == 'e' || doGolpe == 'd' ? doGolpe : ladoPelaSemente(semente);
    }

    static float[] noTrajeto(Linha l, float t) {
        int n = l.pontos();
        float q = Math.max(0.0f, t) * QUADROS_POR_SEGUNDO;
        int k = (int) Math.floor(q);
        if (k >= n - 1) {
            return new float[] {l.trajeto()[(n - 1) * 2], l.trajeto()[(n - 1) * 2 + 1]};
        }
        float a = q - k;
        float[] p = l.trajeto();
        return new float[] {p[k * 2] + (p[k * 2 + 2] - p[k * 2]) * a, p[k * 2 + 1] + (p[k * 2 + 3] - p[k * 2 + 1]) * a};
    }

    static float[] noMundo(float x0, float y0, float frente, float f, float e) {
        float fx = (float) Math.cos(frente);
        float fy = (float) Math.sin(frente);
        return new float[] {x0 + f * fx + e * fy, y0 + f * fy - e * fx};
    }

    static GoreCaminho.Chao chao(Linha l, float[] centro) {
        int n = l.pontos();
        float[] q = new float[n * GoreCaminho.QUADRO];
        float alcance = 0.0f;
        for (int k = 0; k < n; k++) {
            int b = k * GoreCaminho.QUADRO;
            float f = l.trajeto()[k * 2];
            float e = l.trajeto()[k * 2 + 1];
            q[b] = k / QUADROS_POR_SEGUNDO;
            q[b + 1] = f;
            q[b + 2] = e;
            q[b + 3] = f;
            q[b + 4] = e;
            q[b + 10] = GoreCaminho.CHAO;
            alcance = Math.max(alcance, (float) Math.hypot(f, e));
        }
        int b = (n - 1) * GoreCaminho.QUADRO;
        q[b + 3] += centro == null ? 0.0f : centro[0];
        q[b + 4] += centro == null ? 0.0f : centro[1];
        q[b + 5] = l.comprimento();
        q[b + 6] = l.largura();
        q[b + 7] = l.giroEmRadianos();
        return new GoreCaminho.Chao(l.clipe(), q, new float[0], alcance + l.comprimento());
    }

    static Linha semTrajeto(Linha l) {
        return new Linha(l.casa(), l.indice(), l.clipe(), l.duracao(), l.pose(), l.curta(), l.comprimento(), l.largura(), l.giro(), new float[4],
                l.entrada(), l.instante());
    }

    static boolean cabe(GoreCaminho.Mundo m, Linha l, float[] centro, float x, float y, int z, float angulo, GoreCaminho.Resultado r) {
        return GoreCaminho.conferir(m, chao(l, centro), false, x, y, z, angulo, 0.0f, r) && !r.caiu && r.z == z;
    }

    static Escolha escolher(Map<String, List<Linha>> tabela, String estado, char lado, long semente, GoreCaminho.Mundo m, float x, float y, int z,
                            float angulo, Function<Linha, float[]> centro) {
        List<Linha> lista = tabela.get(PREFIXO_DA_CASA + estado + "_" + lado);
        Linha parada = curtaDe(tabela.get(PREFIXO_DA_CASA + PARADO + "_" + lado));
        if (lista == null || lista.isEmpty()) {
            return parada == null ? null : new Escolha(parada, NO_LUGAR, true, x, y);
        }
        GoreCaminho.Resultado r = new GoreCaminho.Resultado();
        Linha sorteada = lista.get(Math.min(lista.size() - 1, (int) (GoreSemente.uniforme(semente, CANAL_DO_CLIPE) * lista.size())));
        if (cabe(m, semTrajeto(sorteada), centro.apply(sorteada), x, y, z, angulo, r)) {
            return new Escolha(sorteada, SORTEADA, true, x, y);
        }
        Linha curta = curtaDe(lista);
        if (curta != null && curta != sorteada && cabe(m, semTrajeto(curta), centro.apply(curta), x, y, z, angulo, r)) {
            return new Escolha(curta, CURTA, true, x, y);
        }
        Linha reserva = parada != null ? parada : curta;
        return reserva == null ? null : new Escolha(reserva, NO_LUGAR, true, x, y);
    }

    static String parteDa(String marcaDoCorpo) {
        String[] p = GoreCorteLivre.daCintura(marcaDoCorpo);
        if (p == null || !"corpo".equals(p[1])) {
            return null;
        }
        try {
            return GoreCorteLivre.marcaDaCintura(Integer.parseInt(p[2]) / 100.0f, true, p[3], Long.parseUnsignedLong(p[4], 16));
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static String marcaDaCinturaNoVivo(IsoZombie zumbi) {
        List<String> nomes = new ArrayList<>();
        HumanVisual visual = zumbi.getHumanVisual();
        for (int i = 0; visual != null && i < visual.getBodyVisuals().size(); i++) {
            zombie.core.skinnedmodel.visual.ItemVisual v = visual.getBodyVisuals().get(i);
            nomes.add(v == null ? null : v.getClothingItemName());
        }
        nomes.addAll(GoreVisual.marcasPendentes(zumbi));
        return marcaDaCintura(nomes);
    }

    static String marcaDaCintura(List<String> nomes) {
        for (String nome : nomes) {
            String[] p = GoreCorteLivre.daCintura(nome);
            if (p != null && "corpo".equals(p[1])) {
                return nome;
            }
        }
        return null;
    }

    static void recusar(String motivo) {
        RECUSAS.merge(motivo, 1L, Long::sum);
    }

    static Nascimento planejar(IsoZombie zumbi, GoreFerida.Corte corte, long semente) {
        Map<String, List<Linha>> tabela = casas();
        if (tabela.isEmpty()) {
            recusar("sem_indice");
            return null;
        }
        String marca = parteDa(marcaDaCinturaNoVivo(zumbi));
        if (marca == null) {
            recusar("sem_marca");
            return null;
        }
        if (!GoreCorteLivre.existe(GoreCorteLivre.itemDaMarca(marca))) {
            recusar("sem_item");
            return null;
        }
        GoreEvento.Aberto aberto = GoreEvento.aberto(zumbi);
        String estado = estadoDoCorte(GoreQuedaMeio.estadoDoCorte(zumbi, aberto));
        char lado = ladoDoCorte(GoreQuedaMeio.ladoDaPerna(aberto == null ? null : aberto.golpe), semente);
        float x = zumbi.getX();
        float y = zumbi.getY();
        int z = (int) Math.floor(zumbi.getZ());
        float frente = zumbi.getAnimAngleRadians();
        Escolha e = escolher(tabela, estado, lado, semente, GoreCaminho.mundo(null, x, y, alcance(tabela) + FOLGA_DO_ALCANCE), x, y, z, frente,
                GoreMetadeBaixo::centroDoEnvelope);
        if (e == null) {
            recusar("sem_casa");
            return null;
        }
        return new Nascimento(e.linha(), marca, x, y, z, frente, e.noLugar(), e.x(), e.y(), e.motivo(), estado, lado);
    }

    static float alcance(Map<String, List<Linha>> tabela) {
        Object[] pronto = alcanceDaTabela;
        if (pronto != null && pronto[0] == tabela) {
            return (Float) pronto[1];
        }
        float alcance = 0.0f;
        for (List<Linha> lista : tabela.values()) {
            for (Linha l : lista) {
                for (int k = 0; k < l.pontos(); k++) {
                    alcance = Math.max(alcance, (float) Math.hypot(l.trajeto()[k * 2], l.trajeto()[k * 2 + 1]) + l.comprimento());
                }
            }
        }
        alcanceDaTabela = new Object[] {tabela, alcance};
        return alcance;
    }

    static float[] centroDoEnvelope(Linha l) {
        return CENTROS.computeIfAbsent(l.clipe(), GoreMetadeBaixo::centroDoClipe);
    }

    private static float[] centroDoClipe(String clipe) {
        try {
            SkinningData pele = GorePose.esqueletoDoJogo();
            AnimationClip animacao = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(clipe);
            if (pele == null || animacao == null) {
                return new float[2];
            }
            TwistableBoneTransform[] pose = poseNoTempo(animacao, pele, animacao.getDuration(), 0.0f);
            float[] c = centroNoModelo(GoreVoo3D.ossos(pose, pele), pele);
            zombie.util.Pool.tryRelease(pose);
            return c == null ? new float[2] : c;
        } catch (Throwable erro) {
            falhar(erro);
            return new float[2];
        }
    }

    static float[] centroNoModelo(Matrix4f[] m, SkinningData pele) {
        float[] pelve = GoreVoo3D.posicao(m, pele, OSSO_DA_PELVE);
        if (pelve == null) {
            return null;
        }
        float sx = 0.0f;
        float sz = 0.0f;
        int n = 0;
        for (String osso : OSSOS_DO_ENVELOPE) {
            float[] p = GoreVoo3D.posicao(m, pele, osso);
            if (p != null) {
                sx += p[0];
                sz += p[2];
                n++;
            }
        }
        if (n == 0) {
            return null;
        }
        return new float[] {-(sz / n - pelve[2]) * METROS_POR_NATIVO, (sx / n - pelve[0]) * METROS_POR_NATIVO};
    }

    static float[][] ossosDaQueda(AnimationClip animacao, SkinningData pele, float t, float giro) {
        Integer deferido = pele.boneIndices == null ? null : pele.boneIndices.get(GorePose.OSSO_DEFERIDO);
        float[][] o = GorePose.ossosNoTempo(animacao, pele.numBones(), deferido == null ? -1 : deferido, t);
        girarRaizes(o, pele.skeletonHierarchy, giro);
        return o;
    }

    static void girarRaizes(float[][] o, List<Integer> pais, float giro) {
        if (giro == 0.0f) {
            return;
        }
        float[] r = {0.0f, (float) Math.sin(giro * 0.5f), 0.0f, (float) Math.cos(giro * 0.5f)};
        for (int i = 0; i < o.length; i++) {
            Integer pai = pais == null || i >= pais.size() ? null : pais.get(i);
            if (pai != null && pai >= 0 && pai < o.length && pai != i) {
                continue;
            }
            float[] p = GorePose.girar(r, new float[] {o[i][0], o[i][1], o[i][2]});
            float[] q = GorePose.compor(r, new float[] {o[i][3], o[i][4], o[i][5], o[i][6]});
            o[i][0] = p[0];
            o[i][1] = p[1];
            o[i][2] = p[2];
            o[i][3] = q[0];
            o[i][4] = q[1];
            o[i][5] = q[2];
            o[i][6] = q[3];
        }
    }

    static TwistableBoneTransform[] poseNoTempo(AnimationClip animacao, SkinningData pele, float t, float giro) {
        float[][] o = ossosDaQueda(animacao, pele, t, giro);
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(o.length);
        for (int i = 0; i < o.length; i++) {
            pose[i].set(new Vector3f(o[i][0], o[i][1], o[i][2]), new Quaternion(o[i][3], o[i][4], o[i][5], o[i][6]), new Vector3f(o[i][7], o[i][8],
                    o[i][9]));
        }
        return pose;
    }

    private static Matrix4f[] modeloNoTempo(AnimationClip animacao, SkinningData pele, float t, float giro) {
        TwistableBoneTransform[] pose = poseNoTempo(animacao, pele, t, giro);
        Matrix4f[] m = GoreVoo3D.ossos(pose, pele);
        zombie.util.Pool.tryRelease(pose);
        return m;
    }

    static boolean posar(IsoDeadBody parte, Nascimento n) {
        try {
            SkinningData pele = GorePose.esqueletoDoJogo();
            AnimationClip animacao = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(n.linha().clipe());
            if (pele == null || animacao == null) {
                recusar("sem_pose");
                return false;
            }
            GorePose.gravarOssos(parte, GorePose.noVisual(poseNoTempo(animacao, pele, animacao.getDuration(), n.giro()), parte));
            parte.ragdollFall = true;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            recusar("sem_pose");
            return false;
        }
    }

    static long relogio() {
        return GameServer.server || GameClient.client ? GameTime.getServerTimeMills() : System.currentTimeMillis();
    }

    static String textoDaQueda(Nascimento n) {
        return n.linha().casa() + "|" + n.linha().indice() + "|" + n.x0() + "|" + n.y0() + "|" + n.frente() + "|" + (n.noLugar() ? 1 : 0);
    }

    static void marcar(IsoDeadBody parte, Nascimento n) {
        parte.getModData().rawset(GorePose.CHAVE_DO_CLIPE, n.linha().clipe());
        parte.getModData().rawset(CHAVE_DO_INSTANTE, (double) relogio());
        parte.getModData().rawset(CHAVE_DA_QUEDA, textoDaQueda(n));
    }

    static void nasceu(IsoZombie zumbi, IsoDeadBody parte, Nascimento n) {
        nascidas++;
        if (NO_LUGAR.equals(n.motivo())) {
            noLugar++;
        } else if (CURTA.equals(n.motivo())) {
            curtas++;
        } else {
            sorteadas++;
        }
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_metade_baixo", "z=" + zumbi.getOnlineID() + "|casa=" + n.linha().casa() + "|clipe=" + n.linha().clipe() + "|motivo="
                    + n.motivo() + "|corte=" + GoreRegistro.pos(n.x0(), n.y0()) + "|em=" + GoreRegistro.pos(parte.getX(), parte.getY()) + "|frente="
                    + GoreRegistro.num(n.frente()) + "|giro=" + GoreRegistro.num(n.giro()) + "|marca=" + n.marca());
        }
    }

    static float tempoDaQueda(double instante, long agora) {
        return (float) ((agora - instante) / 1000.0);
    }

    static boolean emQueda(float t, float duracao) {
        return t >= 0.0f && t < duracao;
    }

    static float[] temposDoIso(float duracao, int quantos) {
        float[] t = new float[quantos];
        for (int k = 0; k < quantos; k++) {
            t[k] = duracao * (float) Math.pow(k / (double) quantos, CURVA_DOS_QUADROS);
        }
        return t;
    }

    static int cartaNoTempo(float[] tempos, float t, float duracao) {
        if (t >= duracao || tempos.length == 0) {
            return 0;
        }
        int k = 0;
        while (k + 1 < tempos.length && tempos[k + 1] <= t) {
            k++;
        }
        return k + 1;
    }

    static Object[] daQueda(Object texto) {
        if (!(texto instanceof String s)) {
            return null;
        }
        String[] c = s.split("\\|", -1);
        if (c.length != 6) {
            return null;
        }
        try {
            return new Object[] {c[0], Integer.parseInt(c[1]), Float.parseFloat(c[2]), Float.parseFloat(c[3]), Float.parseFloat(c[4]), "1".equals(c[5])};
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static Queda visto(IsoDeadBody corpo) {
        if (corpo == null || !corpo.hasModData() || !(corpo.getModData().rawget(CHAVE_DA_QUEDA) instanceof String)) {
            return null;
        }
        Queda pronta = QUEDAS.get(corpo);
        if (pronta != null || !VISTOS.add(corpo)) {
            return pronta;
        }
        Object[] q = daQueda(corpo.getModData().rawget(CHAVE_DA_QUEDA));
        Object clipe = corpo.getModData().rawget(GorePose.CHAVE_DO_CLIPE);
        Object instante = corpo.getModData().rawget(CHAVE_DO_INSTANTE);
        if (q == null || !(instante instanceof Double ms)) {
            return null;
        }
        Linha l = linha((String) q[0], (Integer) q[1]);
        if (l == null || !l.clipe().equals(clipe)) {
            return null;
        }
        if (GameClient.client && !GameTime.getServerTimeShiftIsSet() || !emQueda(tempoDaQueda(ms, relogio()), l.duracao())) {
            quedasTarde++;
            return null;
        }
        Queda nova = new Queda(corpo, l, (Float) q[2], (Float) q[3], (Float) q[4], (Boolean) q[5], ms);
        QUEDAS.put(corpo, nova);
        quedasVistas++;
        mover(nova, tempoDaQueda(ms, relogio()));
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_metade_baixo", "p=" + System.identityHashCode(corpo) + "|clipe=" + l.clipe() + "|t="
                    + GoreRegistro.num(tempoDaQueda(ms, relogio())) + "|corte=" + GoreRegistro.pos(nova.x0, nova.y0) + "|fim=" + GoreRegistro.pos(nova.fx, nova.fy));
        }
        return nova;
    }

    static void mover(Queda q, float t) {
        if (q.noLugar) {
            return;
        }
        float[] fe = noTrajeto(q.linha, t);
        float[] p = noMundo(q.x0, q.y0, q.frente, fe[0], fe[1]);
        q.corpo.setX(p[0]);
        q.corpo.setY(p[1]);
    }

    static boolean emQueda(IsoDeadBody corpo) {
        Queda q = corpo == null ? null : QUEDAS.get(corpo);
        return q != null && emQueda(tempoDaQueda(q.instante, relogio()), q.linha.duracao());
    }

    public static void quadro() {
        if (QUEDAS.isEmpty()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        try {
            List<Queda> lista;
            synchronized (QUEDAS) {
                lista = new ArrayList<>(QUEDAS.values());
            }
            long agora = relogio();
            for (Queda q : lista) {
                float t = tempoDaQueda(q.instante, agora);
                if (emQueda(t, q.linha.duracao())) {
                    mover(q, t);
                    continue;
                }
                terminar(q);
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("metade_quadro", relogioDoGore);
        }
    }

    static void terminar(Queda q) {
        QUEDAS.remove(q.corpo);
        q.corpo.setX(q.fx);
        q.corpo.setY(q.fy);
        if (q.cartas != null) {
            GoreCorte.terminarCartasDaQueda(q.corpo, q.cartas);
            q.cartas = null;
        }
        quedasTerminadas++;
    }

    public static void desenhoDoIso(Object dono) {
        if (!GoreChave.ligado() || !(dono instanceof IsoDeadBody corpo) || GameServer.server) {
            return;
        }
        try {
            Queda q = visto(corpo);
            if (q == null) {
                return;
            }
            float t = tempoDaQueda(q.instante, relogio());
            if (!emQueda(t, q.linha.duracao())) {
                return;
            }
            if (q.cartas == null && !q.semCartas) {
                prepararCartas(q);
            }
            int k = q.cartas == null ? -1 : cartaNoTempo(q.tempos, t, q.linha.duracao());
            if (k >= 0 && k != q.carta) {
                GoreCorte.usarCartaDaQueda(corpo, q.cartas[k]);
                q.carta = k;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void prepararCartas(Queda q) throws ReflectiveOperationException {
        SkinningData pele = GorePose.esqueletoDoJogo();
        AnimationClip animacao = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(q.linha.clipe());
        if (pele == null || animacao == null) {
            q.semCartas = true;
            return;
        }
        float[] tempos = temposDoIso(q.linha.duracao(), QUADROS_NO_ISO);
        TwistableBoneTransform[][] poses = new TwistableBoneTransform[tempos.length][];
        for (int k = 0; k < tempos.length; k++) {
            poses[k] = GorePose.noVisual(poseNoTempo(animacao, pele, tempos[k], q.linha.giroEmRadianos()), q.corpo);
        }
        q.tempos = tempos;
        q.cartas = GoreCorte.prepararCartasDaQueda(q.corpo, poses);
        q.semCartas = q.cartas == null;
        for (TwistableBoneTransform[] pose : poses) {
            zombie.util.Pool.tryRelease(pose);
        }
        cartasPreparadas += q.cartas == null ? 0 : q.cartas.length - 1;
    }

    static Field campoDosOssos() throws NoSuchFieldException {
        Field campo = campoDosOssos;
        if (campo == null) {
            campo = IsoDeadBody.class.getDeclaredField("diedBoneTransforms");
            campo.setAccessible(true);
            campoDosOssos = campo;
        }
        return campo;
    }

    static int paraPose(SkinningData daPose, SkinningData daMalha, int osso) {
        if (daMalha == daPose) {
            return osso;
        }
        Object[] pronto = MAPAS.get(daMalha);
        if (pronto == null || pronto[0] != daPose) {
            int n = daMalha.boneOffset == null ? 0 : daMalha.boneOffset.size();
            int[] mapa = new int[n];
            java.util.Arrays.fill(mapa, -1);
            for (Map.Entry<String, Integer> e : daMalha.boneIndices.entrySet()) {
                Integer i = daPose.boneIndices.get(GoreTripa.ossoNaQueda(e.getKey()));
                if (e.getValue() != null && e.getValue() >= 0 && e.getValue() < n && i != null) {
                    mapa[e.getValue()] = i;
                }
            }
            pronto = new Object[] {daPose, mapa};
            MAPAS.put(daMalha, pronto);
        }
        int[] mapa = (int[]) pronto[1];
        return osso >= 0 && osso < mapa.length ? mapa[osso] : -1;
    }

    static org.joml.Matrix4f pele(Matrix4f deslocamento, Matrix4f modelo) {
        return GoreVoo3D.paraJoml(Matrix4f.mul(deslocamento, modelo, new Matrix4f()));
    }

    static void escreverLinhas(org.joml.Matrix4f m, float[] p, int osso) {
        int o = osso * 12;
        p[o] = m.m00();
        p[o + 1] = m.m10();
        p[o + 2] = m.m20();
        p[o + 3] = m.m30();
        p[o + 4] = m.m01();
        p[o + 5] = m.m11();
        p[o + 6] = m.m21();
        p[o + 7] = m.m31();
        p[o + 8] = m.m02();
        p[o + 9] = m.m12();
        p[o + 10] = m.m22();
        p[o + 11] = m.m32();
    }

    static org.joml.Matrix4f naQueda(org.joml.Matrix4f doQuadro, org.joml.Matrix4f final_, org.joml.Matrix4f agora) {
        return new org.joml.Matrix4f(doQuadro).mul(new org.joml.Matrix4f(final_).invert()).mul(agora);
    }

    static int paletaNaQueda(float[] paletas, int primeiro, SkinningData daMalha, SkinningData daPose, Matrix4f[] mFinal, Matrix4f[] mAgora) {
        int escritos = 0;
        int n = daMalha.boneOffset == null ? 0 : daMalha.boneOffset.size();
        for (int k = 0; k < n; k++) {
            int j = paraPose(daPose, daMalha, k);
            Matrix4f deslocamento = daMalha.boneOffset.get(k);
            if (j < 0 || j >= mFinal.length || j >= mAgora.length || deslocamento == null || (primeiro + k) * 12 + 11 >= paletas.length) {
                continue;
            }
            org.joml.Matrix4f doQuadro = GoreReguas.deLinhas(paletas, primeiro + k, new org.joml.Matrix4f());
            escreverLinhas(naQueda(doQuadro, pele(deslocamento, mFinal[j]), pele(deslocamento, mAgora[j])), paletas, primeiro + k);
            escritos++;
        }
        return escritos;
    }

    public static boolean noQuadro3D(IsoDeadBody corpo, float[] valores, ModelMesh[] malha, ModelInstance[] instancia, int[] paleta, float[] paletas,
                                     int de, int ate, int porDesenho) {
        Queda q = corpo == null ? null : QUEDAS.get(corpo);
        if (q == null || valores == null || paletas == null) {
            return false;
        }
        float t = tempoDaQueda(q.instante, relogio());
        if (!emQueda(t, q.linha.duracao())) {
            return false;
        }
        long comeco = System.nanoTime();
        try {
            SkinningData daPose = GorePose.esqueletoDoJogo();
            AnimationClip animacao = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(q.linha.clipe());
            TwistableBoneTransform[] fim = corpo.getDiedBoneTransforms();
            int doCorpo = GoreReguas.corpoDoDono(malha, paleta, de, ate);
            if (daPose == null || animacao == null || fim == null || doCorpo < 0) {
                return false;
            }
            if (q.modeloFinal == null) {
                q.modeloFinal = modeloNoTempo(animacao, daPose, animacao.getDuration(), q.linha.giroEmRadianos());
            }
            Matrix4f[] agora = modeloNoTempo(animacao, daPose, t, q.linha.giroEmRadianos());
            SkinningData doCorpoPele = malha[doCorpo].skinningData;
            org.joml.Matrix4f lugar = new org.joml.Matrix4f().set(valores, doCorpo * porDesenho);
            org.joml.Matrix4f inverso = new org.joml.Matrix4f(lugar).invert();
            for (int d = de; d < ate; d++) {
                ModelInstance inst = instancia == null ? null : instancia[d];
                if (paleta[d] >= 0 || inst == null || inst.model == null || !inst.model.isStatic || inst.parent == null) {
                    continue;
                }
                String osso = GoreReguas.ossoPai(inst);
                Integer k = osso == null ? null : doCorpoPele.boneIndices.get(osso);
                int j = k == null ? -1 : paraPose(daPose, doCorpoPele, k);
                if (k == null || j < 0 || j >= agora.length || doCorpoPele.boneOffset.get(k) == null) {
                    continue;
                }
                org.joml.Matrix4f doQuadro = GoreReguas.deLinhas(paletas, paleta[doCorpo] + k, new org.joml.Matrix4f());
                org.joml.Matrix4f delta = naQueda(doQuadro, pele(doCorpoPele.boneOffset.get(k), q.modeloFinal[j]),
                        pele(doCorpoPele.boneOffset.get(k), agora[j])).mul(new org.joml.Matrix4f(doQuadro).invert());
                org.joml.Matrix4f m = new org.joml.Matrix4f().set(valores, d * porDesenho);
                new org.joml.Matrix4f(lugar).mul(delta).mul(inverso).mul(m).get(valores, d * porDesenho);
            }
            Set<Integer> feitas = new HashSet<>();
            for (int d = de; d < ate; d++) {
                if (paleta[d] < 0 || malha[d] == null || malha[d].skinningData == null || !feitas.add(paleta[d])) {
                    continue;
                }
                paletaNaQueda(paletas, paleta[d], malha[d].skinningData, daPose, q.modeloFinal, agora);
            }
            quadros3D++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        } finally {
            nanos3D += System.nanoTime() - comeco;
        }
    }

    static void esquecer() {
        QUEDAS.clear();
        VISTOS.clear();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
