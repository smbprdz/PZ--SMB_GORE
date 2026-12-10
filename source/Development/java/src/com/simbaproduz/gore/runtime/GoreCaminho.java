package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import zombie.ZomboidFileSystem;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoWindow;
import zombie.pathfind.VehiclePoly;
import zombie.vehicles.BaseVehicle;

public final class GoreCaminho {
    static final String TABELA = "media/SMBGORE/chao.txt";
    static final float PASSO = 0.25f;
    static final float PASSO_DA_CAIXA = 0.5f;
    static final float CAIXA_PARADA = 0.05f;
    static final float GRAVIDADE = 5.0010414f;
    static final int ANDARES_PARA_BAIXO = 8;
    static final int QUADRO = 11;
    static final int PARADA = 6;
    static final int NULO = 1;
    static final int SEM_CHAO = 2;
    static final int SOLIDO = 4;
    static final int ARVORE = 8;
    static final int MOVEL = 16;
    static final int AGUA = 32;
    static final int ESCADA = 64;
    static final int LIVRE = 0;
    static final int BARRA = 1;
    static final int BAIXA = 2;
    static final int CHAO = 0;
    static final int AR = 1;
    static final int CARRO = 2;
    static final int OBSTACULO = 3;
    static final int PAREDE = 0;
    static final int CERCA = 1;
    static final int NO_MOVEL = 2;
    static final int NA_ARVORE = 3;
    static final int NA_AGUA = 4;
    static final int NA_ESCADA = 5;
    static final int NO_CARRO = 6;
    static final int FORA_DO_MUNDO = 7;
    static final int SEM_ANDAR_EMBAIXO = 8;
    static final int NO_SOLIDO = 9;
    static final String[] MOTIVOS = {"parede", "cerca", "movel", "arvore", "agua", "escada", "carro", "fora_do_mundo", "sem_andar_embaixo",
        "solido"};
    static final List<String> CLASSES = List.of("em_pe", "de_lado", "de_costas", "de_brucos", "no_ar", "no_carro");
    static final List<String> PONTAS = List.of("cabeca", "pes", "lado", "parado");
    static final int TILES_POR_CAIXA = 64;
    static final int TETO_POR_EVENTO = 8;
    private static volatile Map<String, Chao> chaos;
    private static final Map<String, Chao> DA_RAIZ = new ConcurrentHashMap<>();
    private static final ThreadLocal<MundoDoJogo> MUNDO = ThreadLocal.withInitial(MundoDoJogo::new);
    private static final long[] BARRADAS = new long[MOTIVOS.length];
    private static volatile long conferencias;
    private static volatile long cabem;
    private static volatile long quedasDeNivel;
    private static volatile long tetos;
    private static volatile long nanosTotal;
    private static volatile long nanosMaximo;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreCaminho() {
    }

    record Chao(String clipe, float[] quadros, float[] paradas, float alcance) {
    }

    static final class Evento {
        int conferidas;
        boolean tetou;
    }

    interface Mundo {
        int quadrado(int x, int y, int z);

        int borda(int x0, int y0, int x1, int y1, int z);

        boolean veiculo(float x, float y, int z);

        float alturaDaBorda(int x0, int y0, int x1, int y1, int z);

        float alturaDoMovel(int x, int y, int z);
    }

    static final class Resultado {
        boolean cabe;
        float x;
        float y;
        int z;
        float tempoDaBarra;
        int motivo;
        int parada;
        boolean caiu;
        final int[] tiles = new int[TILES_POR_CAIXA * 2];
        int quantos;
        float caixaX;
        float caixaY;
        float caixaGiro;
        int caixaZ;
        int barraX;
        int barraY;
        int barraZ;

        void limpar() {
            cabe = false;
            x = 0.0f;
            y = 0.0f;
            z = 0;
            tempoDaBarra = -1.0f;
            motivo = -1;
            parada = -1;
            caiu = false;
            quantos = 0;
            caixaX = Float.NaN;
            caixaY = Float.NaN;
            caixaGiro = Float.NaN;
            caixaZ = Integer.MIN_VALUE;
            barraX = Integer.MIN_VALUE;
            barraY = Integer.MIN_VALUE;
            barraZ = Integer.MIN_VALUE;
        }
    }

    static String contagem() {
        StringBuilder s = new StringBuilder("caminho_conferencias=").append(conferencias).append(" caminho_cabem=").append(cabem)
                .append(" caminho_quedas_de_nivel=").append(quedasDeNivel).append(" caminho_teto=").append(tetos).append(" caminho_us_medio=")
                .append(conferencias == 0 ? 0 : Math.round(nanosTotal / 1000.0 / conferencias)).append(" caminho_us_max=")
                .append(Math.round(nanosMaximo / 1000.0)).append(" caminho_tabela=").append(chaos == null ? 0 : chaos.size())
                .append(" caminho_barrado=");
        for (int i = 0; i < MOTIVOS.length; i++) {
            s.append(i == 0 ? "" : ",").append(MOTIVOS[i]).append(':').append(BARRADAS[i]);
        }
        return s.append(" caminho_falhas=").append(falhas).append(ultimaFalha.isEmpty() ? "" : " caminho_ultima_falha=" + ultimaFalha).toString();
    }

    static Map<String, Chao> lerTabela(List<String> linhas) {
        Map<String, Chao> lidos = new HashMap<>();
        for (String linha : linhas) {
            String[] c = linha.trim().split("\\|", -1);
            if (c.length != 3 || c[0].isEmpty() || c[0].length() > 160 || c[1].isEmpty()) {
                continue;
            }
            try {
                String[] q = c[1].split(";");
                float[] quadros = new float[q.length * QUADRO];
                float alcance = 0.0f;
                boolean certo = true;
                for (int i = 0; i < q.length && certo; i++) {
                    String[] v = q[i].split(",");
                    if (v.length != QUADRO) {
                        certo = false;
                        break;
                    }
                    for (int j = 0; j < QUADRO; j++) {
                        float x = Float.parseFloat(v[j]);
                        if (Float.isNaN(x) || Float.isInfinite(x) || Math.abs(x) > 1000.0f) {
                            certo = false;
                        }
                        quadros[i * QUADRO + j] = x;
                    }
                    int estado = (int) quadros[i * QUADRO + 10];
                    certo &= estado >= CHAO && estado <= OBSTACULO && (i == 0 || quadros[i * QUADRO] > quadros[(i - 1) * QUADRO])
                            && quadros[i * QUADRO + 5] >= 0.0f && quadros[i * QUADRO + 6] >= 0.0f;
                    alcance = Math.max(alcance, (float) Math.hypot(quadros[i * QUADRO + 1], quadros[i * QUADRO + 2]));
                }
                String[] p = c[2].isEmpty() ? new String[0] : c[2].split(";");
                float[] paradas = new float[p.length * PARADA];
                for (int i = 0; i < p.length && certo; i++) {
                    String[] v = p[i].split(",");
                    if (v.length != PARADA || !CLASSES.contains(v[3]) || !PONTAS.contains(v[4])) {
                        certo = false;
                        break;
                    }
                    paradas[i * PARADA] = Float.parseFloat(v[0]);
                    paradas[i * PARADA + 1] = Float.parseFloat(v[1]);
                    paradas[i * PARADA + 2] = Float.parseFloat(v[2]);
                    paradas[i * PARADA + 3] = CLASSES.indexOf(v[3]);
                    paradas[i * PARADA + 4] = PONTAS.indexOf(v[4]);
                    paradas[i * PARADA + 5] = Float.parseFloat(v[5]);
                }
                if (certo && q.length >= 2) {
                    lidos.put(c[0], new Chao(c[0], quadros, paradas, alcance));
                }
            } catch (NumberFormatException erro) {
                continue;
            }
        }
        return Collections.unmodifiableMap(lidos);
    }

    static Map<String, Chao> chaos() {
        Map<String, Chao> prontos = chaos;
        if (prontos != null) {
            return prontos;
        }
        synchronized (GoreCaminho.class) {
            if (chaos == null) {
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
                chaos = lerTabela(linhas);
            }
            return chaos;
        }
    }

    static void usarTabela(Map<String, Chao> tabela) {
        chaos = tabela;
        DA_RAIZ.clear();
    }

    static String original(String nome) {
        return nome.endsWith(GoreEspelho.SUFIXO) ? nome.substring(0, nome.length() - GoreEspelho.SUFIXO.length()) : nome;
    }

    static Chao daRaiz(String nome, float[] trajeto, float duracao, float escala) {
        int n = trajeto.length / 2;
        if (n < 2) {
            return null;
        }
        float[] quadros = new float[n * QUADRO];
        float alcance = 0.0f;
        for (int k = 0; k < n; k++) {
            quadros[k * QUADRO] = duracao * k / (n - 1);
            quadros[k * QUADRO + 1] = trajeto[k * 2 + 1] * escala;
            quadros[k * QUADRO + 2] = trajeto[k * 2] * escala;
            quadros[k * QUADRO + 3] = quadros[k * QUADRO + 1];
            quadros[k * QUADRO + 4] = quadros[k * QUADRO + 2];
            alcance = Math.max(alcance, (float) Math.hypot(quadros[k * QUADRO + 1], quadros[k * QUADRO + 2]));
        }
        return new Chao(nome, quadros, new float[0], alcance);
    }

    static Chao chaoDo(GoreQuedas.Clipe clipe) {
        String nome = original(clipe.nome());
        Chao c = chaos().get(nome);
        if (c != null) {
            return c;
        }
        return DA_RAIZ.computeIfAbsent(nome, k -> {
            float[] t = GoreQuedas.trajetoDe(k);
            Chao r = daRaiz(k, t, clipe.duracao(), zombie.core.skinnedmodel.advancedanimation.AdvancedAnimator.motionScale);
            return r == null ? new Chao(k, new float[0], new float[0], 0.0f) : r;
        });
    }

    static boolean conferirNoEvento(Evento ev, Mundo m, GoreQuedas.Clipe clipe, float x0, float y0, int z0, float angulo, float inicio,
                                    Resultado r) {
        return liberado(ev, r) && conferir(m, clipe, x0, y0, z0, angulo, inicio, r);
    }

    static boolean conferirNoEvento(Evento ev, Mundo m, Chao c, boolean espelho, float x0, float y0, int z0, float angulo, float inicio,
                                    Resultado r) {
        return liberado(ev, r) && conferir(m, c, espelho, x0, y0, z0, angulo, inicio, r);
    }

    private static boolean liberado(Evento ev, Resultado r) {
        if (ev.conferidas >= TETO_POR_EVENTO) {
            if (!ev.tetou) {
                ev.tetou = true;
                tetos++;
            }
            r.limpar();
            return false;
        }
        ev.conferidas++;
        return true;
    }

    static long conferencias() {
        return conferencias;
    }

    static long tetos() {
        return tetos;
    }

    static boolean conferir(Mundo m, GoreQuedas.Clipe clipe, float x0, float y0, int z0, float angulo, float inicio, Resultado r) {
        Chao c = chaoDo(clipe);
        return conferir(m, c, clipe.nome().endsWith(GoreEspelho.SUFIXO), x0, y0, z0, angulo, inicio, r);
    }

    static boolean conferir(Mundo m, Chao c, boolean espelho, float x0, float y0, int z0, float angulo, float inicio, Resultado r) {
        long comeco = System.nanoTime();
        r.limpar();
        try {
            boolean cabe = percorrer(m, c, espelho, x0, y0, z0, angulo, inicio, r);
            r.cabe = cabe;
            if (cabe) {
                cabem++;
            } else if (r.motivo >= 0) {
                BARRADAS[r.motivo]++;
            }
            return cabe;
        } catch (RuntimeException erro) {
            falhar(erro);
            r.cabe = false;
            return false;
        } finally {
            long gasto = System.nanoTime() - comeco;
            conferencias++;
            nanosTotal += gasto;
            if (gasto > nanosMaximo) {
                nanosMaximo = gasto;
            }
        }
    }

    static float[] ponto(Chao c, boolean espelho, float x0, float y0, float angulo, float inicio, float t) {
        float[] q = c == null ? new float[0] : c.quadros();
        int n = q.length / QUADRO;
        if (n < 2) {
            return null;
        }
        int k0 = 0;
        while (k0 + 1 < n && q[k0 * QUADRO] < inicio - 1.0e-4f) {
            k0++;
        }
        int k = k0;
        while (k + 1 < n && q[(k + 1) * QUADRO] <= t) {
            k++;
        }
        float f = q[k * QUADRO + 1];
        float e = q[k * QUADRO + 2];
        if (k + 1 < n && t > q[k * QUADRO]) {
            int b = (k + 1) * QUADRO;
            float a = Math.min(1.0f, (t - q[k * QUADRO]) / Math.max(1.0e-6f, q[b] - q[k * QUADRO]));
            f += (q[b + 1] - f) * a;
            e += (q[b + 2] - e) * a;
        }
        float fx = (float) Math.cos(angulo);
        float fy = (float) Math.sin(angulo);
        float df = f - q[k0 * QUADRO + 1];
        float de = (espelho ? -1.0f : 1.0f) * (e - q[k0 * QUADRO + 2]);
        return new float[] {x0 + df * fx + de * fy, y0 + df * fy - de * fx};
    }

    static float[] deslocamento(Chao c, boolean espelho, float angulo) {
        float[] q = c == null ? new float[0] : c.quadros();
        int n = q.length / QUADRO;
        if (n < 2) {
            return null;
        }
        int b = (n - 1) * QUADRO;
        float fx = (float) Math.cos(angulo);
        float fy = (float) Math.sin(angulo);
        float df = q[b + 1] - q[1];
        float de = (espelho ? -1.0f : 1.0f) * (q[b + 2] - q[2]);
        return new float[] {df * fx + de * fy, df * fy - de * fx};
    }

    private static boolean percorrer(Mundo m, Chao c, boolean espelho, float x0, float y0, int z0, float angulo, float inicio, Resultado r) {
        float[] q = c.quadros();
        int n = q.length / QUADRO;
        if (n < 2) {
            return false;
        }
        float fx = (float) Math.cos(angulo);
        float fy = (float) Math.sin(angulo);
        float lx = fy;
        float ly = -fx;
        float s = espelho ? -1.0f : 1.0f;
        int k0 = 0;
        while (k0 + 1 < n && q[k0 * QUADRO] < inicio - 1.0e-4f) {
            k0++;
        }
        float of = q[k0 * QUADRO + 1];
        float oe = q[k0 * QUADRO + 2];
        float[] p = c.paradas();
        int np = p.length / PARADA;
        int pi = 0;
        while (pi < np && p[pi * PARADA] <= q[k0 * QUADRO] + 1.0e-4f) {
            r.parada = pi;
            pi++;
        }
        int z = z0;
        boolean caindo = false;
        float pouso = 0.0f;
        int destino = z0;
        float px = x0;
        float py = y0;
        int tx = (int) Math.floor(px);
        int ty = (int) Math.floor(py);
        for (int k = k0 + 1; k < n; k++) {
            int b = k * QUADRO;
            float t = q[b];
            int estado = (int) q[b + 10];
            float hmin = q[b + 8];
            float df = q[b + 1] - of;
            float de = s * (q[b + 2] - oe);
            float wx = x0 + df * fx + de * lx;
            float wy = y0 + df * fy + de * ly;
            float d = (float) Math.hypot(wx - px, wy - py);
            int passos = Math.max(1, (int) Math.ceil(d / PASSO));
            for (int i = 1; i <= passos; i++) {
                float f = i / (float) passos;
                int nx = (int) Math.floor(px + (wx - px) * f);
                int ny = (int) Math.floor(py + (wy - py) * f);
                if (nx == tx && ny == ty) {
                    continue;
                }
                int motivo = atravessar(m, tx, ty, nx, ny, z, estado, hmin);
                if (motivo >= 0) {
                    return barrar(r, motivo, t, nx, ny, z);
                }
                tx = nx;
                ty = ny;
                if (!caindo && estado != CARRO && (m.quadrado(tx, ty, z) & SEM_CHAO) != 0) {
                    int embaixo = descer(m, tx, ty, z);
                    if (embaixo == Integer.MIN_VALUE) {
                        return barrar(r, SEM_ANDAR_EMBAIXO, t);
                    }
                    caindo = true;
                    destino = embaixo;
                    pouso = t + (float) Math.sqrt(2.0 * (z - embaixo) / GRAVIDADE);
                    r.caiu = true;
                }
            }
            px = wx;
            py = wy;
            if (caindo && t >= pouso) {
                z = destino;
                caindo = false;
                quedasDeNivel++;
                int motivo = conteudo(m, tx, ty, z, m.quadrado(tx, ty, z), estado, hmin);
                if (motivo >= 0) {
                    return barrar(r, motivo, t, tx, ty, z);
                }
            }
            if (!caindo && estado != CARRO) {
                int motivo = caixa(m, q, b, of, oe, s, x0, y0, fx, fy, lx, ly, z, estado, hmin, r);
                if (motivo >= 0) {
                    return barrar(r, motivo, t);
                }
            }
            while (pi < np && p[pi * PARADA] <= t + 1.0e-4f) {
                r.parada = pi;
                pi++;
            }
        }
        r.x = px;
        r.y = py;
        r.z = caindo ? destino : z;
        return true;
    }

    private static boolean barrar(Resultado r, int motivo, float t) {
        r.motivo = motivo;
        r.tempoDaBarra = t;
        return false;
    }

    private static boolean barrar(Resultado r, int motivo, float t, int x, int y, int z) {
        r.barraX = x;
        r.barraY = y;
        r.barraZ = z;
        return barrar(r, motivo, t);
    }

    static int segmento(Mundo m, float x0, float y0, float x1, float y1, int z) {
        float d = (float) Math.hypot(x1 - x0, y1 - y0);
        int passos = Math.max(1, (int) Math.ceil(d / PASSO));
        int tx = (int) Math.floor(x0);
        int ty = (int) Math.floor(y0);
        for (int i = 1; i <= passos; i++) {
            float f = i / (float) passos;
            int nx = (int) Math.floor(x0 + (x1 - x0) * f);
            int ny = (int) Math.floor(y0 + (y1 - y0) * f);
            if (nx == tx && ny == ty) {
                continue;
            }
            int motivo = atravessar(m, tx, ty, nx, ny, z, CHAO, 0.0f);
            if (motivo >= 0) {
                return motivo;
            }
            if ((m.quadrado(nx, ny, z) & SEM_CHAO) != 0) {
                return SEM_ANDAR_EMBAIXO;
            }
            tx = nx;
            ty = ny;
        }
        return -1;
    }

    static int descer(Mundo m, int x, int y, int z) {
        for (int zz = z - 1; zz >= z - ANDARES_PARA_BAIXO; zz--) {
            int c = m.quadrado(x, y, zz);
            if ((c & NULO) != 0) {
                return Integer.MIN_VALUE;
            }
            if ((c & SEM_CHAO) == 0) {
                return zz;
            }
        }
        return Integer.MIN_VALUE;
    }

    static int conteudo(Mundo m, int x, int y, int z, int c, int estado, float hmin) {
        if ((c & NULO) != 0) {
            return FORA_DO_MUNDO;
        }
        if ((c & SOLIDO) != 0) {
            return NO_SOLIDO;
        }
        if ((c & ARVORE) != 0) {
            return NA_ARVORE;
        }
        if ((c & ESCADA) != 0) {
            return NA_ESCADA;
        }
        if ((c & MOVEL) != 0 && !(acimaDoChao(estado) && hmin > m.alturaDoMovel(x, y, z))) {
            return NO_MOVEL;
        }
        if ((c & AGUA) != 0 && estado == CHAO) {
            return NA_AGUA;
        }
        return -1;
    }

    static boolean acimaDoChao(int estado) {
        return estado == AR || estado == CARRO;
    }

    static int passo(Mundo m, int ax, int ay, int bx, int by, int z, int estado, float hmin) {
        int borda = m.borda(ax, ay, bx, by, z);
        if (borda == BARRA) {
            return PAREDE;
        }
        if (borda == BAIXA && !(acimaDoChao(estado) && hmin > m.alturaDaBorda(ax, ay, bx, by, z))) {
            return CERCA;
        }
        return conteudo(m, bx, by, z, m.quadrado(bx, by, z), estado, hmin);
    }

    static int atravessar(Mundo m, int ax, int ay, int bx, int by, int z, int estado, float hmin) {
        if (Math.abs(bx - ax) + Math.abs(by - ay) == 1) {
            return passo(m, ax, ay, bx, by, z, estado, hmin);
        }
        int sx = Integer.signum(bx - ax);
        int sy = Integer.signum(by - ay);
        int primeiro = -1;
        int[][] rotas = {{ax + sx, ay}, {ax, ay + sy}};
        for (int[] meio : rotas) {
            int x = ax;
            int y = ay;
            int motivo = -1;
            int mx = meio[0];
            int my = meio[1];
            while ((x != bx || y != by) && motivo < 0) {
                int nx = x != bx && (mx != x || my == y) ? x + sx : x;
                int ny = nx == x ? y + sy : y;
                if (nx == x && ny == y) {
                    break;
                }
                motivo = passo(m, x, y, nx, ny, z, estado, hmin);
                x = nx;
                y = ny;
                mx = bx;
                my = by;
            }
            if (motivo < 0) {
                return -1;
            }
            if (primeiro < 0) {
                primeiro = motivo;
            }
        }
        return primeiro;
    }

    static int caixa(Mundo m, float[] q, int b, float of, float oe, float s, float x0, float y0, float fx, float fy, float lx, float ly,
                     int z, int estado, float hmin, Resultado r) {
        float cf = q[b + 3] - of;
        float ce = s * (q[b + 4] - oe);
        float cx = x0 + cf * fx + ce * lx;
        float cy = y0 + cf * fy + ce * ly;
        float comprimento = q[b + 5];
        float largura = q[b + 6];
        float g = q[b + 7];
        if (z == r.caixaZ && Math.abs(cx - r.caixaX) < CAIXA_PARADA && Math.abs(cy - r.caixaY) < CAIXA_PARADA
                && Math.abs(g - r.caixaGiro) < CAIXA_PARADA) {
            return -1;
        }
        r.caixaX = cx;
        r.caixaY = cy;
        r.caixaGiro = g;
        r.caixaZ = z;
        float uf = (float) Math.cos(g);
        float ue = s * (float) Math.sin(g);
        float ux = uf * fx + ue * lx;
        float uy = uf * fy + ue * ly;
        float vx = -uy;
        float vy = ux;
        int ni = Math.max(1, (int) Math.ceil(comprimento / PASSO_DA_CAIXA));
        int nj = Math.max(1, (int) Math.ceil(largura / PASSO_DA_CAIXA));
        r.quantos = 0;
        for (int i = 0; i <= ni; i++) {
            float a = comprimento * (i / (float) ni - 0.5f);
            for (int j = 0; j <= nj; j++) {
                float w = largura * (j / (float) nj - 0.5f);
                float x = cx + ux * a + vx * w;
                float y = cy + uy * a + vy * w;
                if ((i == 0 || i == ni || i == ni / 2) && (j == 0 || j == nj) && m.veiculo(x, y, z)) {
                    return NO_CARRO;
                }
                int tx = (int) Math.floor(x);
                int ty = (int) Math.floor(y);
                boolean novo = true;
                for (int k = 0; k < r.quantos && novo; k++) {
                    novo = r.tiles[k * 2] != tx || r.tiles[k * 2 + 1] != ty;
                }
                if (novo && r.quantos < TILES_POR_CAIXA) {
                    r.tiles[r.quantos * 2] = tx;
                    r.tiles[r.quantos * 2 + 1] = ty;
                    r.quantos++;
                }
            }
        }
        for (int k = 0; k < r.quantos; k++) {
            int tx = r.tiles[k * 2];
            int ty = r.tiles[k * 2 + 1];
            int c = m.quadrado(tx, ty, z);
            if ((c & SEM_CHAO) == 0 || (c & NULO) != 0) {
                int motivo = conteudo(m, tx, ty, z, c, estado, hmin);
                if (motivo >= 0) {
                    r.barraX = tx;
                    r.barraY = ty;
                    r.barraZ = z;
                    return motivo;
                }
            }
            for (int j = k + 1; j < r.quantos; j++) {
                int ox = r.tiles[j * 2];
                int oy = r.tiles[j * 2 + 1];
                if (Math.abs(ox - tx) + Math.abs(oy - ty) == 1) {
                    int borda = m.borda(tx, ty, ox, oy, z);
                    if (borda == BARRA) {
                        return PAREDE;
                    }
                    if (borda == BAIXA && !(estado == AR && hmin > m.alturaDaBorda(tx, ty, ox, oy, z))) {
                        return CERCA;
                    }
                }
            }
        }
        return -1;
    }

    static MundoDoJogo mundo(BaseVehicle excluido, float x, float y, float alcance) {
        MundoDoJogo m = MUNDO.get();
        m.preparar(excluido, x, y, alcance);
        return m;
    }

    static final class MundoDoJogo implements Mundo {
        private final List<VehiclePoly> perto = new ArrayList<>();
        private final List<float[]> circulos = new ArrayList<>();
        private int usados;

        void preparar(BaseVehicle excluido, float x, float y, float alcance) {
            usados = 0;
            IsoCell cell = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            if (cell == null) {
                return;
            }
            float limite = alcance + 6.0f;
            for (BaseVehicle v : cell.getVehicles()) {
                if (v == null || v == excluido || Math.abs(v.getX() - x) > limite || Math.abs(v.getY() - y) > limite) {
                    continue;
                }
                VehiclePoly p = v.getPolyPlusRadius();
                if (p == null) {
                    continue;
                }
                if (usados == perto.size()) {
                    perto.add(p);
                    circulos.add(new float[4]);
                } else {
                    perto.set(usados, p);
                }
                float[] c = circulos.get(usados);
                c[0] = (p.x1 + p.x2 + p.x3 + p.x4) * 0.25f;
                c[1] = (p.y1 + p.y2 + p.y3 + p.y4) * 0.25f;
                float raio = 0.0f;
                raio = Math.max(raio, (float) Math.hypot(p.x1 - c[0], p.y1 - c[1]));
                raio = Math.max(raio, (float) Math.hypot(p.x2 - c[0], p.y2 - c[1]));
                raio = Math.max(raio, (float) Math.hypot(p.x3 - c[0], p.y3 - c[1]));
                raio = Math.max(raio, (float) Math.hypot(p.x4 - c[0], p.y4 - c[1]));
                c[2] = raio * raio;
                c[3] = (float) Math.floor(p.z);
                usados++;
            }
        }

        private static IsoGridSquare q(int x, int y, int z) {
            IsoCell cell = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            return cell == null ? null : cell.getGridSquare(x, y, z);
        }

        @Override
        public int quadrado(int x, int y, int z) {
            IsoCell cell = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            if (cell == null || z < cell.getMinZ() || z > GoreJogo.tetoDoAndar(cell)) {
                return NULO;
            }
            IsoGridSquare a = cell.getGridSquare(x, y, z);
            if (a == null) {
                return z == 0 || cell.getGridSquare(x, y, 0) == null ? NULO : SEM_CHAO;
            }
            int f = 0;
            if (!a.TreatAsSolidFloor()) {
                f |= SEM_CHAO;
            }
            if (a.isSolid()) {
                f |= SOLIDO;
            }
            if (a.HasTree()) {
                f |= ARVORE;
            }
            if (a.isSolidTrans()) {
                f |= MOVEL;
            }
            if (a.isWaterSquare() || a.hasWater()) {
                f |= AGUA;
            }
            if (a.HasStairs()) {
                f |= ESCADA;
            }
            return f;
        }

        @Override
        public int borda(int x0, int y0, int x1, int y1, int z) {
            IsoGridSquare a = q(x0, y0, z);
            IsoGridSquare b = q(x1, y1, z);
            if (a == null || b == null) {
                return LIVRE;
            }
            if (a.isWindowTo(b)) {
                IsoWindow janela = a.getWindowTo(b);
                if (janela != null) {
                    boolean aberta = janela.isSmashed() || janela.isGlassRemoved() || janela.IsOpen();
                    return janela.isBarricaded() || !aberta ? BARRA : BAIXA;
                }
            }
            if (a.isBlockedTo(b)) {
                return a.isHoppableTo(b) ? BAIXA : BARRA;
            }
            return a.isHoppableTo(b) ? BAIXA : LIVRE;
        }

        @Override
        public float alturaDaBorda(int x0, int y0, int x1, int y1, int z) {
            IsoGridSquare a = q(x0, y0, z);
            IsoGridSquare b = q(x1, y1, z);
            if (a == null || b == null || a.isWindowTo(b)) {
                return GoreAlturas.ouReserva(Float.NaN);
            }
            IsoObject peca = a.getHoppableTo(b);
            if (peca == null) {
                peca = b.getHoppableTo(a);
            }
            return GoreAlturas.ouReserva(peca == null ? Float.NaN : GoreAlturas.altura(peca.getSpriteName()));
        }

        @Override
        public float alturaDoMovel(int x, int y, int z) {
            IsoGridSquare a = q(x, y, z);
            float maior = Float.NaN;
            if (a != null) {
                for (int i = 0; i < a.getObjects().size(); i++) {
                    IsoObject o = a.getObjects().get(i);
                    if (o == null || o.getProperties() == null || !o.getProperties().has(IsoFlagType.solidtrans)) {
                        continue;
                    }
                    float h = GoreAlturas.altura(o.getSpriteName());
                    if (Float.isNaN(h)) {
                        return GoreAlturas.ouReserva(Float.NaN);
                    }
                    maior = Float.isNaN(maior) ? h : Math.max(maior, h);
                }
            }
            return GoreAlturas.ouReserva(maior);
        }

        @Override
        public boolean veiculo(float x, float y, int z) {
            for (int i = 0; i < usados; i++) {
                float[] c = circulos.get(i);
                float dx = x - c[0];
                float dy = y - c[1];
                if (c[3] == z && dx * dx + dy * dy <= c[2] && perto.get(i).containsPoint(x, y)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
