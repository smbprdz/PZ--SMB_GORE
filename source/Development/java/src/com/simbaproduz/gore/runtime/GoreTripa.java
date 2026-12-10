package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Matrix4f;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

final class GoreTripa {
    static final String TABELA = "media/SMBGORE/tripas.txt";
    static final String TRIPA = GoreCorteLivre.MARCA + "tripa_";
    static final String MONTE = GoreCorteLivre.MARCA + "monte_";
    static final List<String> FORMAS = List.of("alca_lisa", "alca_dobrada", "colon_gomos", "feixe_mesenterio", "ponta_rasgada", "novelo");
    static final List<String> FAIXAS = List.of("curta", "media", "longa");
    static final int CANAL_DA_FORMA = 7310;
    static final int CANAL_DA_FAIXA = 7311;
    static final int CANAL_DOS_FIOS = 7312;
    static final int CANAL_DO_CADAVER = 7313;
    static final int PASSOS_DO_CADAVER = 120;
    static final int ARRASTO_DO_CADAVER = 60;
    static final float ARRASTO = 0.004f;
    static final float CHAO = 0.0f;
    static final int NUMEROS_DA_RAIZ = 12;
    static final int NUMEROS_DOS_NOS = GoreCadeia.LADOS * GoreCadeia.NOS * 3;
    static final int NUMEROS_DOS_QUADROS = GoreCadeia.LADOS * GoreCadeia.ELOS * 9;
    static final String TABELA_DOS_MONTES = "media/SMBGORE/montes.txt";
    static final String OSSO_DO_MONTE = "Translation_Data";
    static final String RAIZ_DO_MONTE = "Dummy01";
    static final float MONTE_FOLGA = 0.00058f;
    static final float MONTE_ALCANCE = 0.116f;
    static final float APOIO_DE = 0.35f;
    static final float APOIO_ATE = 0.65f;
    static final float SEM_GIRO = 1.0e-4f;
    static final int MONTE_NO_CHAO = 0;
    static final int MONTE_APOIADO = 1;
    static final int MONTE_PENDURADO = 2;
    static final int PONTOS_MINIMOS_DA_CASCA = 4;
    private static final Map<Object, Estado> ESTADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Map<String, Malha> malhas;
    private static volatile Map<String, Monte[]> montes;
    private static volatile long montesQuadros;
    private static volatile long montesNoChao;
    private static volatile long montesApoiados;
    private static volatile long montesPendurados;
    private static volatile long montesSemTabela;
    private static volatile long montesLinhasRecusadas;
    private static volatile long quadros;
    private static volatile long cadaveres;
    private static volatile long semMalha;
    private static volatile long linhasRecusadas;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreTripa() {
    }

    record Malha(String nome, boolean feminino, int fios, GoreCadeia.Forma forma, float[] raiz) {
    }

    record Monte(String nome, boolean feminino, float[] centro, float[] eixo, float[] casca, float[] colo) {
    }

    static final class Estado {
        final Malha malha;
        final long semente;
        final int tamanho;
        final GoreCadeia.Estado cadeia;
        final float[] movimento = new float[4];
        float x;
        float y;
        float z;
        float angulo;
        long antesNs;
        boolean fixo;

        Estado(Malha malha, long semente, int tamanho) {
            this.malha = malha;
            this.semente = semente;
            this.tamanho = tamanho;
            this.cadeia = malha == null ? null : GoreCadeia.novo(malha.forma(), semente);
        }
    }

    static String contagem() {
        Map<String, Malha> lidas = malhas;
        return "tripa_malhas=" + (lidas == null ? -1 : lidas.size()) + " tripa_quadros=" + quadros + " tripa_cadaveres=" + cadaveres
                + " tripa_sem_malha=" + semMalha + " tripa_linhas_recusadas=" + linhasRecusadas + " tripa_falhas=" + falhas
                + " monte_tabela=" + (montes == null ? -1 : montes.size()) + " monte_quadros=" + montesQuadros + " monte_no_chao=" + montesNoChao
                + " monte_apoiado=" + montesApoiados + " monte_pendurado=" + montesPendurados + " monte_sem_tabela=" + montesSemTabela
                + " monte_linhas_recusadas=" + montesLinhasRecusadas + (ultimaFalha.isEmpty() ? "" : " tripa_ultima_falha=" + ultimaFalha);
    }

    static String tripaDaMarca(String marca) {
        String[] partes = GoreCorteLivre.daCintura(marca);
        if (partes == null || !"corpo".equals(partes[1])) {
            return null;
        }
        long semente = Long.parseUnsignedLong(partes[4], 16);
        String forma = FORMAS.get(Math.min(FORMAS.size() - 1, (int) (GoreSemente.uniforme(semente, CANAL_DA_FORMA) * FORMAS.size())));
        String faixa = FAIXAS.get(Math.min(FAIXAS.size() - 1, (int) (GoreSemente.uniforme(semente, CANAL_DA_FAIXA) * FAIXAS.size())));
        int fios = GoreSemente.uniforme(semente, CANAL_DOS_FIOS) < 0.5f ? 1 : 2;
        return TRIPA + forma + "_" + faixa + "_" + fios + "f_" + partes[2];
    }

    static String monteDaMarca(String marca) {
        String[] partes = GoreCorteLivre.daCintura(marca);
        if (partes == null || !"parte".equals(partes[1]) || GoreCorteLivre.BORDA_LIMPA.equals(partes[3])) {
            return null;
        }
        return MONTE + partes[3] + GoreCorteLivre.varianteDaBorda(Long.parseUnsignedLong(partes[4], 16)) + "_parte_" + partes[2];
    }

    static boolean companheiro(String nome) {
        return nome != null && (nome.startsWith(TRIPA) || nome.startsWith(MONTE));
    }

    static Map<String, Malha> lerTabela(List<String> linhas) {
        Map<String, Malha> lidas = new HashMap<>();
        long recusadas = 0;
        for (String linha : linhas) {
            if (linha.isBlank()) {
                continue;
            }
            Malha m = lerLinha(linha.trim());
            if (m == null) {
                recusadas++;
                continue;
            }
            lidas.put(chave(m.nome(), m.feminino()), m);
        }
        linhasRecusadas = recusadas;
        return Collections.unmodifiableMap(lidas);
    }

    static Malha lerLinha(String linha) {
        String[] c = linha.split("\\|");
        if (c.length != 7 || !c[0].startsWith(TRIPA) || !"M".equals(c[1]) && !"F".equals(c[1])) {
            return null;
        }
        try {
            int fios = Integer.parseInt(c[2]);
            float raio = Float.parseFloat(c[3]);
            float[] raiz = numeros(c[4], NUMEROS_DA_RAIZ);
            float[] nos = numeros(c[5], NUMEROS_DOS_NOS);
            float[] giros = numeros(c[6], NUMEROS_DOS_QUADROS);
            if (fios < 1 || fios > GoreCadeia.LADOS || !(raio > 0.0f) || raiz == null || nos == null || giros == null) {
                return null;
            }
            float[] raiz7 = new float[7];
            raiz7[0] = raiz[0];
            raiz7[1] = raiz[1];
            raiz7[2] = raiz[2];
            GoreCadeia.deMatriz(raiz[3], raiz[4], raiz[5], raiz[6], raiz[7], raiz[8], raiz[9], raiz[10], raiz[11], raiz7, 3);
            float[] quadros = new float[GoreCadeia.LADOS * GoreCadeia.ELOS * 4];
            for (int i = 0; i < GoreCadeia.LADOS * GoreCadeia.ELOS; i++) {
                int r = i * 9;
                GoreCadeia.deMatriz(giros[r], giros[r + 1], giros[r + 2], giros[r + 3], giros[r + 4], giros[r + 5], giros[r + 6], giros[r + 7],
                        giros[r + 8], quadros, i * 4);
            }
            GoreCadeia.Forma forma = GoreCadeia.deRepouso(raiz7, nos, quadros, GoreCadeia.ABAIXO_DO_TRONCO, raio);
            for (float l : forma.comprimentos) {
                if (!(l > 1.0e-4f)) {
                    return null;
                }
            }
            return new Malha(c[0], "F".equals(c[1]), fios, forma, raiz7);
        } catch (RuntimeException erro) {
            return null;
        }
    }

    static float[] numeros(String texto, int quantos) {
        String[] p = texto.split(",");
        if (p.length != quantos) {
            return null;
        }
        float[] saida = new float[quantos];
        for (int i = 0; i < quantos; i++) {
            saida[i] = Float.parseFloat(p[i]);
            if (!Float.isFinite(saida[i])) {
                return null;
            }
        }
        return saida;
    }

    static String chave(String nome, boolean feminino) {
        return nome + (feminino ? "|F" : "|M");
    }

    static Map<String, Malha> malhas() {
        Map<String, Malha> prontas = malhas;
        if (prontas != null) {
            return prontas;
        }
        synchronized (GoreTripa.class) {
            if (malhas == null) {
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
                malhas = lerTabela(linhas);
            }
            return malhas;
        }
    }

    static void usarTabela(Map<String, Malha> tabela) {
        malhas = tabela;
        ESTADOS.clear();
    }

    static Malha malha(String nome, boolean feminino) {
        return nome == null ? null : malhas().get(chave(nome, feminino));
    }

    static Map<String, Monte[]> lerMontes(List<String> linhas) {
        Map<String, Monte[]> lidos = new HashMap<>();
        long recusadas = 0;
        for (String linha : linhas) {
            if (linha.isBlank()) {
                continue;
            }
            Monte m = lerLinhaDoMonte(linha.trim());
            if (m == null) {
                recusadas++;
                continue;
            }
            lidos.computeIfAbsent(m.nome(), k -> new Monte[2])[m.feminino() ? 1 : 0] = m;
        }
        montesLinhasRecusadas = recusadas;
        return Collections.unmodifiableMap(lidos);
    }

    static Monte lerLinhaDoMonte(String linha) {
        String[] c = linha.split("\\|");
        if (c.length != 6 || !c[0].startsWith(MONTE) || !"M".equals(c[1]) && !"F".equals(c[1])) {
            return null;
        }
        try {
            float[] centro = numeros(c[2], 3);
            float[] eixo = numeros(c[3], 3);
            String[] p = c[4].split(",");
            String[] q = c[5].split(",");
            if (centro == null || eixo == null || p.length % 3 != 0 || p.length < 3 * PONTOS_MINIMOS_DA_CASCA || q.length % 4 != 0) {
                return null;
            }
            float[] casca = numeros(c[4], p.length);
            float[] colo = numeros(c[5], q.length);
            float n = GoreCadeia.norma(eixo[0], eixo[1], eixo[2]);
            if (casca == null || colo == null || !(n > 0.5f) || n > 2.0f) {
                return null;
            }
            for (int i = 3; i < colo.length; i += 4) {
                if (!(colo[i] >= 0.0f && colo[i] < 1.0f)) {
                    return null;
                }
            }
            eixo[0] /= n;
            eixo[1] /= n;
            eixo[2] /= n;
            return new Monte(c[0], "F".equals(c[1]), centro, eixo, casca, colo);
        } catch (RuntimeException erro) {
            return null;
        }
    }

    static Map<String, Monte[]> montes() {
        Map<String, Monte[]> prontos = montes;
        if (prontos != null) {
            return prontos;
        }
        synchronized (GoreTripa.class) {
            if (montes == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(TABELA_DOS_MONTES);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhar(erro);
                }
                montes = lerMontes(linhas);
            }
            return montes;
        }
    }

    static void usarMontes(Map<String, Monte[]> tabela) {
        montes = tabela;
    }

    static Monte monte(String nome, boolean feminino) {
        Monte[] par = nome == null ? null : montes().get(nome);
        return par == null ? null : par[feminino ? 1 : 0];
    }

    static String ossoNaQueda(String osso) {
        return OSSO_DO_MONTE.equals(osso) || RAIZ_DO_MONTE.equals(osso) ? GoreCadeia.RAIZ : osso;
    }

    static GoreCorteLivre.Pedido daParte(List<GoreCorteLivre.Pedido> pedidos) {
        if (pedidos == null || pedidos.isEmpty() || !pedidos.get(0).parte()) {
            return null;
        }
        for (int i = 0; i < pedidos.size(); i++) {
            GoreCorteLivre.Pedido p = pedidos.get(i);
            if (GoreCorteLivre.OSSO_DA_CINTURA.equals(p.osso()) && p.parte()) {
                return p;
            }
        }
        return null;
    }

    static boolean deveAssentar(boolean servidor, Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        return !servidor && (dono instanceof IsoDeadBody || dono instanceof IsoZombie) && daParte(pedidos) != null;
    }

    static String monteDoVisual(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual item = corpo.get(i);
            String n = item == null ? null : item.getClothingItemName();
            if (n != null && n.startsWith(MONTE)) {
                return n;
            }
        }
        return null;
    }

    static void moverMonte(AnimationPlayer jogador, Map<String, Integer> indices, Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        if (jogador == null || indices == null || !deveAssentar(GameServer.server, dono, pedidos)) {
            return;
        }
        try {
            HumanVisual visual = dono instanceof IsoDeadBody c ? c.getHumanVisual() : ((IsoZombie) dono).getHumanVisual();
            String nome = monteDoVisual(visual);
            Integer espinha = indices.get(GoreCadeia.RAIZ);
            Integer livre = indices.get(OSSO_DO_MONTE);
            Integer daRaiz = indices.get(RAIZ_DO_MONTE);
            int total = jogador.getModelTransformsCount();
            if (nome == null || espinha == null || livre == null || daRaiz == null || espinha >= total || livre >= total || daRaiz >= total) {
                return;
            }
            Matrix4f w = jogador.getModelTransformAt(espinha);
            Matrix4f f = jogador.getModelTransformAt(livre);
            Matrix4f raiz = jogador.getModelTransformAt(daRaiz);
            copiar(w, f);
            copiar(w, raiz);
            Monte m = monte(nome, visual.isFemale());
            if (m == null) {
                montesSemTabela++;
                return;
            }
            int estado = assentarMonte(m, w, f, raiz, null);
            montesQuadros++;
            if (estado == MONTE_APOIADO) {
                montesApoiados++;
            } else if (estado == MONTE_PENDURADO) {
                montesPendurados++;
            } else {
                montesNoChao++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void copiar(Matrix4f de, Matrix4f para) {
        para.m00 = de.m00;
        para.m01 = de.m01;
        para.m02 = de.m02;
        para.m03 = de.m03;
        para.m10 = de.m10;
        para.m11 = de.m11;
        para.m12 = de.m12;
        para.m13 = de.m13;
        para.m20 = de.m20;
        para.m21 = de.m21;
        para.m22 = de.m22;
        para.m23 = de.m23;
        para.m30 = de.m30;
        para.m31 = de.m31;
        para.m32 = de.m32;
        para.m33 = de.m33;
    }

    static float suave(float de, float ate, float x) {
        float t = Math.max(0.0f, Math.min(1.0f, (x - de) / (ate - de)));
        return t * t * (3.0f - 2.0f * t);
    }

    static int assentarMonte(Monte m, Matrix4f w, Matrix4f f, Matrix4f raiz, float[] saida) {
        float[] c0 = m.centro();
        float[] e0 = m.eixo();
        float cx = w.m00 * c0[0] + w.m01 * c0[1] + w.m02 * c0[2] + w.m03;
        float cy = w.m10 * c0[0] + w.m11 * c0[1] + w.m12 * c0[2] + w.m13;
        float cz = w.m20 * c0[0] + w.m21 * c0[1] + w.m22 * c0[2] + w.m23;
        float dx = w.m00 * e0[0] + w.m01 * e0[1] + w.m02 * e0[2];
        float dy = w.m10 * e0[0] + w.m11 * e0[1] + w.m12 * e0[2];
        float dz = w.m20 * e0[0] + w.m21 * e0[1] + w.m22 * e0[2];
        float n = GoreCadeia.norma(dx, dy, dz);
        float e = n > 0.0f ? Math.max(-1.0f, Math.min(1.0f, dy / n)) : 1.0f;
        float apoio = suave(APOIO_DE, APOIO_ATE, e);
        float hx = -dz;
        float hz = dx;
        float hn = (float) Math.sqrt(hx * hx + hz * hz);
        float angulo = hn > SEM_GIRO * n ? (float) -Math.asin(e) * (1.0f - apoio) : 0.0f;
        float kx = angulo != 0.0f ? hx / hn : 0.0f;
        float kz = angulo != 0.0f ? hz / hn : 0.0f;
        float s = (float) Math.sin(angulo);
        float v = 1.0f - (float) Math.cos(angulo);
        float r00 = 1.0f - v * kz * kz;
        float r01 = -s * kz;
        float r02 = v * kx * kz;
        float r10 = s * kz;
        float r11 = 1.0f - v * (kx * kx + kz * kz);
        float r12 = -s * kx;
        float r20 = v * kx * kz;
        float r21 = s * kx;
        float r22 = 1.0f - v * kx * kx;
        float a00 = r00 * w.m00 + r01 * w.m10 + r02 * w.m20;
        float a01 = r00 * w.m01 + r01 * w.m11 + r02 * w.m21;
        float a02 = r00 * w.m02 + r01 * w.m12 + r02 * w.m22;
        float a10 = r10 * w.m00 + r11 * w.m10 + r12 * w.m20;
        float a11 = r10 * w.m01 + r11 * w.m11 + r12 * w.m21;
        float a12 = r10 * w.m02 + r11 * w.m12 + r12 * w.m22;
        float a20 = r20 * w.m00 + r21 * w.m10 + r22 * w.m20;
        float a21 = r20 * w.m01 + r21 * w.m11 + r22 * w.m21;
        float a22 = r20 * w.m02 + r21 * w.m12 + r22 * w.m22;
        float px = w.m03 - cx;
        float py = w.m13 - cy;
        float pz = w.m23 - cz;
        float t0 = r00 * px + r01 * py + r02 * pz + cx;
        float t1 = r10 * px + r11 * py + r12 * pz + cy;
        float t2 = r20 * px + r21 * py + r22 * pz + cz;
        float alvo = CHAO + MONTE_FOLGA;
        float[] colo = m.colo();
        float raizBaixo = Float.MAX_VALUE;
        for (int i = 0; i < colo.length; i += 4) {
            raizBaixo = Math.min(raizBaixo, w.m10 * colo[i] + w.m11 * colo[i + 1] + w.m12 * colo[i + 2]);
        }
        float r = colo.length == 0 ? 0.0f : Math.max(0.0f, alvo - (raizBaixo + w.m13));
        float[] casca = m.casca();
        float baixo = Float.MAX_VALUE;
        for (int i = 0; i < casca.length; i += 3) {
            baixo = Math.min(baixo, a10 * casca[i] + a11 * casca[i + 1] + a12 * casca[i + 2]);
        }
        float t = alvo - (baixo + t1);
        for (int i = 0; i < colo.length; i += 4) {
            float peso = colo[i + 3];
            if (peso > 0.0f) {
                float naRaiz = w.m10 * colo[i] + w.m11 * colo[i + 1] + w.m12 * colo[i + 2] + w.m13 + r;
                float noMonte = a10 * colo[i] + a11 * colo[i + 1] + a12 * colo[i + 2] + t1;
                t = Math.max(t, (alvo - (1.0f - peso) * naRaiz - peso * noMonte) / peso);
            }
        }
        boolean pendurado = t < -MONTE_ALCANCE && apoio < 1.0f;
        t = (1.0f - apoio) * Math.max(t, -MONTE_ALCANCE) + apoio * Math.max(0.0f, t);
        copiar(w, raiz);
        raiz.m13 = w.m13 + r;
        f.m00 = a00;
        f.m01 = a01;
        f.m02 = a02;
        f.m03 = t0;
        f.m10 = a10;
        f.m11 = a11;
        f.m12 = a12;
        f.m13 = t1 + t;
        f.m20 = a20;
        f.m21 = a21;
        f.m22 = a22;
        f.m23 = t2;
        f.m30 = w.m30;
        f.m31 = w.m31;
        f.m32 = w.m32;
        f.m33 = w.m33;
        if (saida != null) {
            saida[0] = e;
            saida[1] = apoio;
            saida[2] = (float) Math.toDegrees(angulo);
            saida[3] = t;
            saida[4] = r;
        }
        return apoio >= 0.5f ? MONTE_APOIADO : pendurado ? MONTE_PENDURADO : MONTE_NO_CHAO;
    }

    static GoreCorteLivre.Pedido doMeioCorpo(List<GoreCorteLivre.Pedido> pedidos) {
        if (pedidos == null || pedidos.isEmpty() || pedidos.get(0).parte()) {
            return null;
        }
        for (int i = 0; i < pedidos.size(); i++) {
            GoreCorteLivre.Pedido p = pedidos.get(i);
            if (GoreCorteLivre.OSSO_DA_CINTURA.equals(p.osso()) && !p.parte()) {
                return p;
            }
        }
        return null;
    }

    static boolean deveMover(boolean servidor, Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        return !servidor && (dono instanceof IsoZombie || dono instanceof IsoDeadBody) && doMeioCorpo(pedidos) != null;
    }

    static void mover(AnimationPlayer jogador, Map<String, Integer> indices, Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        moverMonte(jogador, indices, dono, pedidos);
        if (jogador == null || indices == null || !deveMover(GameServer.server, dono, pedidos)) {
            return;
        }
        try {
            GoreCorteLivre.Pedido corte = doMeioCorpo(pedidos);
            boolean cadaver = dono instanceof IsoDeadBody;
            HumanVisual visual = cadaver ? ((IsoDeadBody) dono).getHumanVisual() : ((IsoZombie) dono).getHumanVisual();
            Estado e = estado(dono, visual);
            if (e == null) {
                return;
            }
            Integer espinha = indices.get(GoreCadeia.RAIZ);
            Integer acima = indices.get(GoreCadeia.ACIMA_DA_RAIZ);
            int total = jogador.getModelTransformsCount();
            if (espinha == null || acima == null || espinha >= total || acima >= total) {
                return;
            }
            Matrix4f a = jogador.getModelTransformAt(espinha);
            Matrix4f b = jogador.getModelTransformAt(acima);
            if (cadaver) {
                fixar(e, a, b, corte.fracao());
            } else {
                IsoZombie zumbi = (IsoZombie) dono;
                long agora = System.nanoTime();
                float dt = e.antesNs == 0L ? 0.0f : (agora - e.antesNs) / 1.0e9f;
                float angulo = jogador.getRenderedAngle();
                float[] movimento = null;
                if (e.antesNs != 0L) {
                    GoreCadeia.movimentoDoQuadro(e.x, e.y, e.z, e.angulo, zumbi.getX(), zumbi.getY(), zumbi.getZ(), angulo, e.movimento);
                    movimento = e.movimento;
                }
                e.antesNs = agora;
                e.x = zumbi.getX();
                e.y = zumbi.getY();
                e.z = zumbi.getZ();
                e.angulo = angulo;
                GoreCadeia.aplicar(e.cadeia, a, b, corte.fracao(), CHAO, movimento, dt);
            }
            for (int lado = 0; lado < e.malha.fios(); lado++) {
                for (int elo = 0; elo < GoreCadeia.ELOS; elo++) {
                    Integer i = indices.get(GoreCadeia.OSSOS[lado][elo]);
                    if (i != null && i < total) {
                        GoreCadeia.escrever(e.cadeia, lado, elo, null, jogador.getModelTransformAt(i));
                    }
                }
            }
            quadros++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static Estado estado(Object dono, HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        int tamanho = corpo == null ? 0 : corpo.size();
        Estado e = ESTADOS.get(dono);
        if (e != null && e.tamanho == tamanho && (e.malha == null || temItem(corpo, e.malha.nome()))) {
            return e.malha == null ? null : e;
        }
        return estadoNovo(dono, visual, corpo, tamanho);
    }

    static Estado estadoNovo(Object dono, HumanVisual visual, ItemVisuals corpo, int tamanho) {
        String nome = null;
        String marca = null;
        for (int i = 0; i < tamanho; i++) {
            ItemVisual item = corpo.get(i);
            String n = item == null ? null : item.getClothingItemName();
            if (n == null) {
                continue;
            }
            if (n.startsWith(TRIPA)) {
                nome = n;
            } else if (marca == null && tripaDaMarca(n) != null) {
                marca = n;
            }
        }
        Malha m = nome == null || marca == null ? null : malha(nome, visual.isFemale());
        if (nome != null && marca != null && m == null) {
            semMalha++;
        }
        Estado e = new Estado(m, marca == null ? 0L : GoreCorteLivre.sementeDaMarca(marca), tamanho);
        ESTADOS.put(dono, e);
        return m == null ? null : e;
    }

    static boolean temItem(ItemVisuals corpo, String nome) {
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual item = corpo.get(i);
            if (item != null && nome.equals(item.getClothingItemName())) {
                return true;
            }
        }
        return false;
    }

    static void fixar(Estado e, Matrix4f espinha, Matrix4f acima, float fracao) {
        GoreCadeia.Estado c = e.cadeia;
        GoreCadeia.raizDoEsqueleto(espinha, acima, fracao, c.entrada);
        if (e.fixo && GoreCadeia.distancia(c.raiz, c.entrada) <= GoreCadeia.SALTO) {
            GoreCadeia.passo(c, c.entrada, CHAO, null, 0.0f);
            return;
        }
        assentar(c, c.entrada, e.semente, e.movimento);
        e.fixo = true;
        cadaveres++;
    }

    static void assentar(GoreCadeia.Estado c, float[] raiz, long semente, float[] movimento) {
        double rumo = GoreSemente.uniforme(semente, CANAL_DO_CADAVER) * GoreCadeia.VOLTA;
        movimento[0] = 0.0f;
        movimento[1] = ARRASTO * (float) Math.cos(rumo);
        movimento[2] = 0.0f;
        movimento[3] = ARRASTO * (float) Math.sin(rumo);
        c.iniciado = false;
        GoreCadeia.passo(c, raiz, CHAO, null, 0.0f);
        for (int i = 0; i < PASSOS_DO_CADAVER; i++) {
            GoreCadeia.passo(c, raiz, CHAO, i < ARRASTO_DO_CADAVER ? movimento : null, GoreCadeia.PASSO);
        }
    }

    static Estado de(Object dono) {
        return ESTADOS.get(dono);
    }

    static void esquecer(Object dono) {
        ESTADOS.remove(dono);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
