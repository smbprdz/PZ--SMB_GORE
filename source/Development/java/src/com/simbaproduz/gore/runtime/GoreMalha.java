package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import zombie.core.skinnedmodel.model.VertexBufferObject;

public final class GoreMalha {
    static final int PERFIL = 16;
    static final float TETO_DA_SECAO = 1.6f;
    private static final Map<VertexBufferObject, Optional<Lida>> LIDAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field alca;
    private static volatile Field indices;
    private static volatile Field formato;
    private static volatile long lidas;
    private static volatile long perfis;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    record Lida(float[] posicoes, float[] pesos, float[] ossos, int[] triangulos) {
        int vertices() {
            return posicoes.length / 3;
        }
    }

    private GoreMalha() {
    }

    static String contagem() {
        return "malhas_lidas=" + lidas + " perfis=" + perfis + " malha_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " malha_ultima_falha=" + ultimaFalha);
    }

    static Lida lida(VertexBufferObject vb) {
        if (vb == null) {
            return null;
        }
        return LIDAS.computeIfAbsent(vb, v -> Optional.ofNullable(ler(v))).orElse(null);
    }

    private static Lida ler(VertexBufferObject vb) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (alca == null) {
                    Field a = VertexBufferObject.class.getDeclaredField("handle");
                    Field i = VertexBufferObject.class.getDeclaredField("elements");
                    Field f = VertexBufferObject.class.getDeclaredField("vertexFormat");
                    a.setAccessible(true);
                    i.setAccessible(true);
                    f.setAccessible(true);
                    indices = i;
                    formato = f;
                    alca = a;
                }
                VertexBufferObject.Vbo vbo = (VertexBufferObject.Vbo) alca.get(vb);
                int[] elementos = (int[]) indices.get(vb);
                VertexBufferObject.VertexFormat forma = (VertexBufferObject.VertexFormat) formato.get(vb);
                if (vbo == null || elementos == null || forma == null || vbo.vboId <= 0) {
                    return null;
                }
                int posicao = -1;
                int peso = -1;
                int osso = -1;
                for (int e = 0; e < forma.getNumElements(); e++) {
                    VertexBufferObject.VertexElement elemento = forma.getElement(e);
                    switch (elemento.type) {
                        case VertexArray -> posicao = elemento.byteOffset;
                        case BlendWeightArray -> peso = elemento.byteOffset;
                        case BlendIndexArray -> osso = elemento.byteOffset;
                        default -> {
                        }
                    }
                }
                int passo = forma.getStride();
                if (posicao < 0 || peso < 0 || osso < 0 || passo <= 0) {
                    return null;
                }
                int antes = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
                ByteBuffer dados;
                try {
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo.vboId);
                    int tamanho = GL15.glGetBufferParameteri(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE);
                    if (tamanho <= 0 || tamanho % passo != 0) {
                        return null;
                    }
                    dados = BufferUtils.createByteBuffer(tamanho);
                    GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, dados);
                } finally {
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, antes);
                }
                int n = dados.capacity() / passo;
                float[] posicoes = new float[n * 3];
                float[] pesos = new float[n * 4];
                float[] ossos = new float[n * 4];
                for (int v = 0; v < n; v++) {
                    int base = v * passo;
                    for (int k = 0; k < 3; k++) {
                        posicoes[v * 3 + k] = dados.getFloat(base + posicao + k * 4);
                    }
                    for (int k = 0; k < 4; k++) {
                        pesos[v * 4 + k] = dados.getFloat(base + peso + k * 4);
                        ossos[v * 4 + k] = dados.getFloat(base + osso + k * 4);
                    }
                }
                for (int e : elementos) {
                    if (e < 0 || e >= n) {
                        return null;
                    }
                }
                lidas++;
                return new Lida(posicoes, pesos, ossos, elementos.clone());
            } catch (Throwable erro) {
                falhar(erro);
                return null;
            }
        } finally {
            GoreTempo.terminar("malha_leitura", relogioDoGore);
        }
    }

    static float[] perfil(Lida malha, FloatBuffer membro, float nx, float ny, float nz, float d, float cx, float cy, float cz) {
        if (malha == null || membro == null) {
            return null;
        }
        int n = malha.vertices();
        float[] lado = new float[n];
        boolean[] dentro = new boolean[n];
        boolean[] perto = new boolean[n];
        float[] ladoDeTodos = new float[n];
        for (int v = 0; v < n; v++) {
            float peso = 0.0f;
            for (int k = 0; k < 4; k++) {
                int o = Math.round(malha.ossos()[v * 4 + k]);
                if (o >= 0 && o < membro.capacity() && membro.get(o) > 0.5f) {
                    peso += malha.pesos()[v * 4 + k];
                }
            }
            dentro[v] = peso >= 0.5f;
            perto[v] = peso > 0.0f;
            ladoDeTodos[v] = malha.posicoes()[v * 3] * nx + malha.posicoes()[v * 3 + 1] * ny + malha.posicoes()[v * 3 + 2] * nz - d;
            lado[v] = dentro[v] ? ladoDeTodos[v] : 0.0f;
        }
        float[] u = base(nx, ny, nz);
        float wx = ny * u[2] - nz * u[1];
        float wy = nz * u[0] - nx * u[2];
        float wz = nx * u[1] - ny * u[0];
        float[] limpo = contorno(malha, dentro, lado, true, u, wx, wy, wz, cx, cy, cz);
        if (cheias(limpo) < PERFIL / 2) {
            limpo = contorno(malha, perto, ladoDeTodos, true, u, wx, wy, wz, cx, cy, cz);
        }
        return doTamanhoDoMembro(preencher(cheias(limpo) >= PERFIL / 2 ? limpo : contorno(malha, dentro, lado, false, u, wx, wy, wz, cx, cy, cz)));
    }

    static int cheias(float[] raio) {
        int n = 0;
        for (float r : raio) {
            n += r > 0.0f ? 1 : 0;
        }
        return n;
    }

    static float[] atrasDoToco(float[] raio) {
        if (raio == null) {
            return null;
        }
        float[] ordem = raio.clone();
        java.util.Arrays.sort(ordem);
        float teto = ordem[PERFIL / 4];
        if (teto <= 0.0f) {
            return raio;
        }
        float[] menor = raio.clone();
        for (int i = 0; i < PERFIL; i++) {
            menor[i] = Math.min(menor[i], teto);
        }
        return menor;
    }

    static float[] doTamanhoDoMembro(float[] raio) {
        if (raio == null) {
            return null;
        }
        float[] ordem = raio.clone();
        java.util.Arrays.sort(ordem);
        float teto = (ordem[PERFIL / 2 - 1] + ordem[PERFIL / 2]) * 0.5f * TETO_DA_SECAO;
        float[] semAsPontas = raio.clone();
        for (int i = 0; i < PERFIL; i++) {
            semAsPontas[i] = semAsPontas[i] > teto ? 0.0f : semAsPontas[i];
        }
        float[] pronto = preencher(semAsPontas);
        if (pronto == null) {
            pronto = raio.clone();
            for (int i = 0; i < PERFIL; i++) {
                pronto[i] = Math.min(pronto[i], teto);
            }
        }
        return pronto;
    }

    private static float[] contorno(Lida malha, boolean[] dentro, float[] lado, boolean soMembro, float[] u, float wx, float wy, float wz,
            float cx, float cy, float cz) {
        float[] raio = new float[PERFIL];
        float[] pontos = new float[6];
        int[] t = malha.triangulos();
        for (int i = 0; i + 2 < t.length; i += 3) {
            if (soMembro && (!dentro[t[i]] || !dentro[t[i + 1]] || !dentro[t[i + 2]])) {
                continue;
            }
            int achados = 0;
            for (int k = 0; k < 3 && achados < 3; k++) {
                int a = t[i + k];
                int b = t[i + (k + 1) % 3];
                if ((lado[a] > 0.0f) == (lado[b] > 0.0f)) {
                    continue;
                }
                float f = lado[a] / (lado[a] - lado[b]);
                float px = malha.posicoes()[a * 3] + f * (malha.posicoes()[b * 3] - malha.posicoes()[a * 3]) - cx;
                float py = malha.posicoes()[a * 3 + 1] + f * (malha.posicoes()[b * 3 + 1] - malha.posicoes()[a * 3 + 1]) - cy;
                float pz = malha.posicoes()[a * 3 + 2] + f * (malha.posicoes()[b * 3 + 2] - malha.posicoes()[a * 3 + 2]) - cz;
                pontos[achados * 2] = px * u[0] + py * u[1] + pz * u[2];
                pontos[achados * 2 + 1] = px * wx + py * wy + pz * wz;
                achados++;
            }
            if (achados == 2) {
                segmento(raio, pontos[0], pontos[1], pontos[2], pontos[3]);
            }
        }
        return raio;
    }

    static void segmento(float[] raio, float ax, float ay, float bx, float by) {
        anotar(raio, ax, ay);
        anotar(raio, bx, by);
        double de = Math.atan2(ay, ax);
        double ate = Math.atan2(by, bx);
        double arco = Math.IEEEremainder(ate - de, 2.0 * Math.PI);
        float ex = bx - ax;
        float ey = by - ay;
        for (int c = 0; c < PERFIL; c++) {
            double centro = -Math.PI + (c + 0.5) * 2.0 * Math.PI / PERFIL;
            double dentro = Math.IEEEremainder(centro - de, 2.0 * Math.PI);
            if (arco >= 0 ? dentro < 0 || dentro > arco : dentro > 0 || dentro < arco) {
                continue;
            }
            float dx = (float) Math.cos(centro);
            float dy = (float) Math.sin(centro);
            float cruz = dx * ey - dy * ex;
            if (Math.abs(cruz) < 1.0e-9f) {
                continue;
            }
            float distancia = (ax * ey - ay * ex) / cruz;
            if (distancia > 0.0f) {
                raio[c] = Math.max(raio[c], distancia);
            }
        }
    }

    static void anotar(float[] raio, float x, float y) {
        int caixa = Math.floorMod((int) Math.floor((Math.atan2(y, x) + Math.PI) / (2.0 * Math.PI) * PERFIL), PERFIL);
        raio[caixa] = Math.max(raio[caixa], (float) Math.sqrt(x * x + y * y));
    }

    static float[] base(float nx, float ny, float nz) {
        float ax = 0.0f;
        float ay = Math.abs(ny) < 0.9f ? 1.0f : 0.0f;
        float az = Math.abs(ny) < 0.9f ? 0.0f : 1.0f;
        float ux = ny * az - nz * ay;
        float uy = nz * ax - nx * az;
        float uz = nx * ay - ny * ax;
        float tamanho = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        return new float[] {ux / tamanho, uy / tamanho, uz / tamanho};
    }

    static float[] preencher(float[] raio) {
        int cheias = 0;
        for (float r : raio) {
            if (r > 0.0f) {
                cheias++;
            }
        }
        if (cheias < 3) {
            return null;
        }
        float[] pronto = raio.clone();
        for (int i = 0; i < PERFIL; i++) {
            if (raio[i] > 0.0f) {
                continue;
            }
            int antes = 1;
            while (raio[Math.floorMod(i - antes, PERFIL)] <= 0.0f) {
                antes++;
            }
            int depois = 1;
            while (raio[(i + depois) % PERFIL] <= 0.0f) {
                depois++;
            }
            float a = raio[Math.floorMod(i - antes, PERFIL)];
            float b = raio[(i + depois) % PERFIL];
            pronto[i] = a + (b - a) * antes / (float) (antes + depois);
        }
        perfis++;
        return pronto;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
