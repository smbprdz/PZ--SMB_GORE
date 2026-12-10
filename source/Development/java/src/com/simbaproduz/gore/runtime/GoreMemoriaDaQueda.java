package com.simbaproduz.gore.runtime;

public final class GoreMemoriaDaQueda implements GoreCaminho.Mundo {
    static final int CAPACIDADE = 4096;
    static final int USO_MAXIMO = CAPACIDADE * 3 / 4;
    static final int COORDENADA_MAXIMA = 1 << 20;
    private static final ThreadLocal<GoreMemoriaDaQueda> DA_LINHA = ThreadLocal.withInitial(GoreMemoriaDaQueda::new);
    private final Tabela quadrados = new Tabela();
    private final Tabela bordas = new Tabela();
    private final Tabela alturasDaBorda = new Tabela();
    private final Tabela alturasDoMovel = new Tabela();
    private GoreCaminho.Mundo bruto;
    private boolean emUso;
    private long perguntas;
    private long respondidas;
    private static volatile long perguntasNoTotal;
    private static volatile long respondidasNoTotal;
    private static volatile long decisoes;

    static final class Tabela {
        final long[] chaves = new long[CAPACIDADE];
        final int[] valores = new int[CAPACIDADE];
        final int[] geracoes = new int[CAPACIDADE];
        int geracao = 1;
        int usados;

        void limpar() {
            usados = 0;
            geracao++;
            if (geracao == Integer.MAX_VALUE) {
                java.util.Arrays.fill(geracoes, 0);
                geracao = 1;
            }
        }

        int vaga(long chave) {
            int i = (int) ((chave * 0x9E3779B97F4A7C15L) >>> 52) & (CAPACIDADE - 1);
            while (geracoes[i] == geracao && chaves[i] != chave) {
                i = (i + 1) & (CAPACIDADE - 1);
            }
            return i;
        }

        boolean tem(int i) {
            return geracoes[i] == geracao;
        }

        void guardar(int i, long chave, int valor) {
            if (usados >= USO_MAXIMO) {
                return;
            }
            chaves[i] = chave;
            valores[i] = valor;
            geracoes[i] = geracao;
            usados++;
        }
    }

    private GoreMemoriaDaQueda() {
    }

    static GoreMemoriaDaQueda pegar(GoreCaminho.Mundo bruto) {
        GoreMemoriaDaQueda g = DA_LINHA.get();
        if (g.emUso || bruto == null) {
            return null;
        }
        g.emUso = true;
        g.bruto = bruto;
        g.perguntas = 0L;
        g.respondidas = 0L;
        g.quadrados.limpar();
        g.bordas.limpar();
        g.alturasDaBorda.limpar();
        g.alturasDoMovel.limpar();
        return g;
    }

    void soltar() {
        perguntasNoTotal += perguntas;
        respondidasNoTotal += respondidas;
        decisoes++;
        bruto = null;
        emUso = false;
    }

    static String contagem() {
        return "memoria_queda_decisoes=" + decisoes + " memoria_queda_perguntas=" + perguntasNoTotal + " memoria_queda_respondidas="
                + respondidasNoTotal;
    }

    long perguntas() {
        return perguntas;
    }

    long respondidas() {
        return respondidas;
    }

    static long chave(int x, int y, int z) {
        if (x < 0 || y < 0 || x >= COORDENADA_MAXIMA || y >= COORDENADA_MAXIMA || z < -32 || z > 31) {
            return -1L;
        }
        return ((long) x << 30) | ((long) y << 10) | ((long) (z + 32) << 4);
    }

    static long chaveDaBorda(int x0, int y0, int x1, int y1, int z) {
        int dx = x1 - x0;
        int dy = y1 - y0;
        long c = chave(x0, y0, z);
        if (c < 0L || dx < -1 || dx > 1 || dy < -1 || dy > 1) {
            return -1L;
        }
        return c | ((dx + 1) * 3L + (dy + 1));
    }

    @Override
    public int quadrado(int x, int y, int z) {
        perguntas++;
        long c = chave(x, y, z);
        if (c < 0L) {
            return bruto.quadrado(x, y, z);
        }
        int i = quadrados.vaga(c);
        if (quadrados.tem(i)) {
            respondidas++;
            return quadrados.valores[i];
        }
        int v = bruto.quadrado(x, y, z);
        quadrados.guardar(i, c, v);
        return v;
    }

    @Override
    public int borda(int x0, int y0, int x1, int y1, int z) {
        perguntas++;
        long c = chaveDaBorda(x0, y0, x1, y1, z);
        if (c < 0L) {
            return bruto.borda(x0, y0, x1, y1, z);
        }
        int i = bordas.vaga(c);
        if (bordas.tem(i)) {
            respondidas++;
            return bordas.valores[i];
        }
        int v = bruto.borda(x0, y0, x1, y1, z);
        bordas.guardar(i, c, v);
        return v;
    }

    @Override
    public boolean veiculo(float x, float y, int z) {
        perguntas++;
        return bruto.veiculo(x, y, z);
    }

    @Override
    public float alturaDaBorda(int x0, int y0, int x1, int y1, int z) {
        perguntas++;
        long c = chaveDaBorda(x0, y0, x1, y1, z);
        if (c < 0L) {
            return bruto.alturaDaBorda(x0, y0, x1, y1, z);
        }
        int i = alturasDaBorda.vaga(c);
        if (alturasDaBorda.tem(i)) {
            respondidas++;
            return Float.intBitsToFloat(alturasDaBorda.valores[i]);
        }
        float v = bruto.alturaDaBorda(x0, y0, x1, y1, z);
        alturasDaBorda.guardar(i, c, Float.floatToRawIntBits(v));
        return v;
    }

    @Override
    public float alturaDoMovel(int x, int y, int z) {
        perguntas++;
        long c = chave(x, y, z);
        if (c < 0L) {
            return bruto.alturaDoMovel(x, y, z);
        }
        int i = alturasDoMovel.vaga(c);
        if (alturasDoMovel.tem(i)) {
            respondidas++;
            return Float.intBitsToFloat(alturasDoMovel.valores[i]);
        }
        float v = bruto.alturaDoMovel(x, y, z);
        alturasDoMovel.guardar(i, c, Float.floatToRawIntBits(v));
        return v;
    }
}
