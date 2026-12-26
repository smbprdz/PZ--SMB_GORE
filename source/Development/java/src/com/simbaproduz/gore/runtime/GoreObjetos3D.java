package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import zombie.core.textures.Texture;
import zombie.iso.IsoDirections;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWallBloodSplat;

public final class GoreObjetos3D {
    static final float NIVEL_3D = 2.4494896f;
    static final float MARCA = -1.0f;
    static final int PASSO = 25;
    static final float AFASTAR = 0.03f;
    private static volatile boolean pronto;
    private static volatile boolean quebrado;
    private static Field decal;
    private static Field tinta;
    private static Method somar;
    private static Method marcarVelho;
    private static Field valoresDoNivel;
    private static Field texturasDoNivel;
    private static Field contaDoNivel;
    private static volatile boolean semLimpeza;
    private static volatile java.util.Set<Object> nossas;
    private static volatile int nossasDe;
    private static volatile long copiasTiradas;
    private static volatile long postos;
    private static volatile long pintados;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreObjetos3D() {
    }

    private static boolean preparar(Object nivel) {
        if (pronto) {
            return true;
        }
        if (quebrado || nivel == null) {
            return false;
        }
        synchronized (GoreObjetos3D.class) {
            if (pronto) {
                return true;
            }
            try {
                Class<?> sangue = Class.forName("viewpoint.world.Blood", false, nivel.getClass().getClassLoader());
                decal = sangue.getDeclaredField("decal");
                decal.setAccessible(true);
                tinta = sangue.getDeclaredField("tint");
                tinta.setAccessible(true);
                somar = sangue.getDeclaredMethod("add", nivel.getClass(), Texture.class);
                somar.setAccessible(true);
                marcarVelho = sangue.getDeclaredMethod("stale", int.class, int.class, int.class);
                marcarVelho.setAccessible(true);
                pronto = true;
            } catch (Throwable erro) {
                quebrado = true;
                falhar(erro);
            }
            try {
                valoresDoNivel = nivel.getClass().getDeclaredField("values");
                valoresDoNivel.setAccessible(true);
                texturasDoNivel = nivel.getClass().getDeclaredField("textures");
                texturasDoNivel.setAccessible(true);
                contaDoNivel = nivel.getClass().getDeclaredField("count");
                contaDoNivel.setAccessible(true);
            } catch (Throwable erro) {
                semLimpeza = true;
                falhar(erro);
            }
            return pronto;
        }
    }

    static float[] plano(char plano, float constante, float fx, float fy, float largura, float altura) {
        float[] v = new float[9];
        switch (plano) {
            case 'H', 'T' -> {
                float h = constante * 192.0f;
                float s = (fy - 192.0f + h) / 32.0f;
                float d = (fx - 64.0f) / 64.0f;
                v[0] = (s + d) * 0.5f;
                v[1] = (s - d) * 0.5f;
                v[2] = constante;
                v[3] = altura / 64.0f;
                v[4] = altura / 64.0f;
                v[5] = 0.0f;
                v[6] = largura / 128.0f;
                v[7] = -largura / 128.0f;
                v[8] = 0.0f;
            }
            case 'S' -> {
                float u = (fx - 64.0f) / 64.0f + constante;
                float h = 192.0f + 32.0f * (u + constante) - fy;
                v[0] = u;
                v[1] = constante;
                v[2] = h / 192.0f;
                v[3] = 0.0f;
                v[4] = 0.0f;
                v[5] = -altura / 192.0f;
                v[6] = largura / 64.0f;
                v[7] = 0.0f;
                v[8] = largura / 384.0f;
            }
            default -> {
                float w = constante - (fx - 64.0f) / 64.0f;
                float h = 192.0f + 32.0f * (constante + w) - fy;
                v[0] = constante;
                v[1] = w;
                v[2] = h / 192.0f;
                v[3] = 0.0f;
                v[4] = 0.0f;
                v[5] = -altura / 192.0f;
                v[6] = 0.0f;
                v[7] = -largura / 64.0f;
                v[8] = -largura / 384.0f;
            }
        }
        return v;
    }

    public static void noViewpoint(Object nivel, Object quadrado, int x, int y) {
        try {
            if (!(quadrado instanceof IsoGridSquare q) || !GoreObjetos.ligado() || !GoreChave.ligado()) {
                return;
            }
            boolean temAlgum = false;
            for (int i = 0; i < q.getObjects().size() && !temAlgum; i++) {
                IsoObject o = q.getObjects().get(i);
                temAlgum = o.wallBloodSplats != null && !o.wallBloodSplats.isEmpty();
            }
            if (!temAlgum || !preparar(nivel)) {
                return;
            }
            GoreObjetosTabela t = GoreObjetos.tabela();
            if (t == null) {
                return;
            }
            tirarCopiasDoViewpoint(nivel, x, y);
            float[] d = (float[]) decal.get(null);
            for (int i = 0; i < q.getObjects().size(); i++) {
                IsoObject o = q.getObjects().get(i);
                if (o.wallBloodSplats == null) {
                    continue;
                }
                for (int j = 0; j < o.wallBloodSplats.size(); j++) {
                    IsoWallBloodSplat s = o.wallBloodSplats.get(j);
                    GoreObjetos.Colocacao c = GoreObjetos.colocacao(s);
                    if (c == null || GoreCorObjeto.escondida(c, o)) {
                        continue;
                    }
                    GoreCorObjeto.oculto(s, o);
                    float[] p = GoreCorObjeto.ancora(c, o);
                    int id = c.forma();
                    char plano = c.plano();
                    float constante = c.constante();
                    if (plano == 'D') {
                        GoreObjetosTabela.Entrada e = GoreObjetos.entrada(o);
                        if (e == null) {
                            continue;
                        }
                        id = t.gemea(id, e.folha()[4] - e.folha()[1] >= 0.0f ? 0.5f : -0.5f);
                        plano = e.eixo();
                        constante = e.plano();
                    }
                    GoreObjetosTabela.Forma f = t.forma(id);
                    Texture tex = s.sprite == null ? null : s.sprite.getTextureForCurrentFrame(IsoDirections.N);
                    if (p == null || f == null || tex == null || !tex.isReady() || tex.getTextureId() == null) {
                        continue;
                    }
                    float fx = p[0] - f.ancoraX();
                    float fy = p[1] - f.ancoraY();
                    float[] v = plano(plano, constante, fx, fy, f.largura(), f.altura());
                    java.util.Arrays.fill(d, 0.0f);
                    d[0] = x + v[0];
                    d[1] = y + v[1];
                    d[2] = v[2] * NIVEL_3D;
                    d[3] = v[3];
                    d[4] = v[4];
                    d[5] = v[5] * NIVEL_3D;
                    d[6] = v[6];
                    d[7] = v[7];
                    d[8] = v[8] * NIVEL_3D;
                    d[9] = tex.getXStart();
                    d[10] = tex.getYStart();
                    d[11] = 0.0f;
                    d[12] = tex.getYEnd() - tex.getYStart();
                    d[13] = tex.getXEnd() - tex.getXStart();
                    d[14] = 0.0f;
                    d[15] = tex.getXStart();
                    d[16] = tex.getYStart();
                    d[17] = tex.getXEnd();
                    d[18] = tex.getYEnd();
                    d[19] = MARCA;
                    d[20] = 1.0f;
                    d[21] = 1.0f;
                    d[22] = 1.0f;
                    d[23] = c.nascer() - GoreObjetos.chuvaDe(o);
                    d[24] = plano == 'E' ? 2.0f : 1.0f;
                    afastar(d, plano);
                    somar.invoke(null, nivel, tex);
                    postos++;
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static java.util.Set<Object> texturasNossas() {
        zombie.iso.sprite.IsoSprite[] s = GoreObjetos.sprites();
        if (s == null) {
            return null;
        }
        java.util.Set<Object> n = nossas;
        if (n != null && nossasDe == s.length) {
            return n;
        }
        java.util.Set<Object> novas = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        boolean todas = true;
        for (zombie.iso.sprite.IsoSprite sp : s) {
            Texture tex = sp == null ? null : sp.getTextureForCurrentFrame(IsoDirections.N);
            if (tex == null) {
                todas = false;
            } else {
                novas.add(tex);
            }
        }
        nossas = novas;
        nossasDe = todas ? s.length : -1;
        return novas;
    }

    static int tirarCopias(float[] valores, Object[] texturas, int conta, int x, int y, java.util.Set<Object> doGore) {
        int i = conta - 1;
        while (i >= 0) {
            int b = i * PASSO;
            boolean marcaDeFora = Float.isNaN(valores[b + 23]);
            if (!marcaDeFora && (valores[b + 19] == MARCA || valores[b] != x || valores[b + 1] != y)) {
                break;
            }
            i--;
        }
        int escrito = i + 1;
        for (int k = i + 1; k < conta; k++) {
            if (doGore.contains(texturas[k])) {
                continue;
            }
            if (escrito != k) {
                System.arraycopy(valores, k * PASSO, valores, escrito * PASSO, PASSO);
                texturas[escrito] = texturas[k];
            }
            escrito++;
        }
        for (int k = escrito; k < conta; k++) {
            texturas[k] = null;
        }
        return escrito;
    }

    static void tirarCopiasDoViewpoint(Object nivel, int x, int y) {
        if (semLimpeza || valoresDoNivel == null) {
            return;
        }
        try {
            java.util.Set<Object> doGore = texturasNossas();
            if (doGore == null || doGore.isEmpty()) {
                return;
            }
            int conta = contaDoNivel.getInt(nivel);
            int depois = tirarCopias((float[]) valoresDoNivel.get(nivel), (Object[]) texturasDoNivel.get(nivel), conta, x, y, doGore);
            if (depois != conta) {
                contaDoNivel.setInt(nivel, depois);
                copiasTiradas += conta - depois;
            }
        } catch (Throwable erro) {
            semLimpeza = true;
            falhar(erro);
        }
    }

    static void afastar(float[] d, char plano) {
        if (plano == 'H' || plano == 'T') {
            d[2] += AFASTAR;
        } else if (plano == 'E') {
            d[0] += AFASTAR;
        } else {
            d[1] += AFASTAR;
        }
    }

    public static void idade(float[] valores, int base, float agora) {
        try {
            if (valores == null || base + 23 >= valores.length || valores[base + 19] != MARCA || !pronto) {
                return;
            }
            float h = agora - valores[base + 23];
            float a = Math.max(0.0f, Math.min(1.0f, GoreCorObjeto.opacidade(h)));
            float[] t = (float[]) tinta.get(null);
            t[0] = GoreCorObjeto.vermelho(h);
            t[1] = 1.0f;
            t[2] = 1.0f;
            t[3] = a;
            pintados++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void velho(int wx, int wy, int z) {
        try {
            if (pronto && marcarVelho != null) {
                marcarVelho.invoke(null, wx, wy, z);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    static String contagem() {
        return "objetos_3d_postos=" + postos + " objetos_3d_pintados=" + pintados + " objetos_3d_pronto=" + pronto + " objetos_3d_copias_tiradas="
                + copiasTiradas + " objetos_3d_limpeza=" + !semLimpeza + " objetos_3d_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " objetos_3d_ultima_falha=" + ultimaFalha);
    }
}
