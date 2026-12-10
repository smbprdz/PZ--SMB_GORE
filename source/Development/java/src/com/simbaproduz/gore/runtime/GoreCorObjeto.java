package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.Core;
import zombie.core.textures.ColorInfo;
import zombie.iso.IsoCamera;
import zombie.iso.IsoObject;
import zombie.iso.IsoWallBloodSplat;
import zombie.iso.objects.IsoDoor;
import zombie.iso.sprite.IsoSprite;

public final class GoreCorObjeto {
    private static final Map<IsoDoor, Boolean> ABERTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoObject, Long> MEXIDAS = Collections.synchronizedMap(new WeakHashMap<>());
    static final long MEXENDO_MS = 700L;
    static final float PORTA_PERTO = 5.0f;
    private static volatile long desenhados;
    private static volatile long ocultos;
    private static volatile long porModelo;
    private static volatile long porTextura;
    private static volatile long falhas;

    private GoreCorObjeto() {
    }

    static float horas(GoreObjetos.Colocacao c, IsoObject o) {
        return GoreObjetos.agora() - c.nascer() + (o == null ? 0.0f : GoreObjetos.chuvaDe(o));
    }

    static float vermelho(float horas) {
        return GoreCorChao.curva(GoreCorChao.VERMELHO, Math.max(0.0f, horas)) / GoreCorChao.VERMELHO[0];
    }

    static float opacidade(float horas) {
        return GoreCorChao.curva(GoreCorChao.OPACIDADE, Math.max(0.0f, horas)) / GoreCorChao.OPACIDADE[0];
    }

    static float[] ancora(GoreObjetos.Colocacao c, IsoObject o) {
        if (c.plano() != 'D') {
            return new float[] {c.x(), c.y()};
        }
        GoreObjetosTabela.Entrada e = GoreObjetos.entrada(o);
        if (e == null || e.tipo() != GoreObjetosTabela.PORTA) {
            return null;
        }
        float[] f = e.folha();
        float s = c.x();
        float t = c.y();
        float x = f[0] + s * (f[3] - f[0]);
        float topo = f[1] + s * (f[4] - f[1]);
        float base = f[2] + s * (f[5] - f[2]);
        return new float[] {x, topo + t * (base - topo)};
    }

    static boolean escondida(GoreObjetos.Colocacao c, IsoObject o) {
        if (c == null || o == null) {
            return true;
        }
        if (GoreObjetos.agora() < c.nascer()) {
            return true;
        }
        if (horas(c, o) >= GoreObjetos.LAVA_DESDE_HORAS && GoreObjetos.chuvaDe(o) > 0.0f) {
            return true;
        }
        if (!GoreObjetos.MANCHA_EM_PORTA && (c.plano() == 'D' || GoreObjetos.ehPorta(o))) {
            return true;
        }
        GoreObjetosTabela.Entrada e = GoreObjetos.entrada(o);
        if (c.frente() && GoreObjetos.aberto(o, e)) {
            return true;
        }
        if (c.plano() == 'D') {
            if (e == null || e.tipo() != GoreObjetosTabela.PORTA) {
                return true;
            }
            if (o.isAnimating()) {
                return true;
            }
            Long mexeu = MEXIDAS.get(o);
            return mexeu != null && System.currentTimeMillis() - mexeu < MEXENDO_MS;
        }
        return false;
    }

    public static boolean oculto(Object mancha, Object objeto) {
        try {
            if (!(mancha instanceof IsoWallBloodSplat s)) {
                return false;
            }
            GoreObjetos.Colocacao c = GoreObjetos.colocacao(s);
            if (c == null) {
                return false;
            }
            IsoObject o = objeto instanceof IsoObject x ? x : null;
            if (escondida(c, o)) {
                ocultos++;
                return true;
            }
            if (c.plano() == 'D') {
                GoreObjetosTabela.Entrada e = GoreObjetos.entrada(o);
                GoreObjetosTabela t = GoreObjetos.tabela();
                IsoSprite[] sprites = GoreObjetos.sprites();
                if (e != null && t != null && sprites != null) {
                    float inc = e.folha()[4] - e.folha()[1] >= 0.0f ? 0.5f : -0.5f;
                    int g = t.gemea(c.forma(), inc);
                    if (g >= 0 && g < sprites.length) {
                        s.sprite = sprites[g];
                    }
                }
            }
            desenhados++;
            return false;
        } catch (Throwable erro) {
            falhas++;
            return true;
        }
    }

    public static float dx(Object mancha, Object objeto, float padrao) {
        return deslocamento(mancha, objeto, padrao, 0);
    }

    public static float dy(Object mancha, Object objeto, float padrao) {
        return deslocamento(mancha, objeto, padrao, 1);
    }

    static float deslocamento(Object mancha, Object objeto, float padrao, int eixo) {
        try {
            if (!(mancha instanceof IsoWallBloodSplat s)) {
                return padrao;
            }
            GoreObjetos.Colocacao c = GoreObjetos.colocacao(s);
            if (c == null) {
                return padrao;
            }
            GoreObjetosTabela t = GoreObjetos.tabela();
            float[] p = ancora(c, objeto instanceof IsoObject o ? o : null);
            if (t == null || p == null) {
                return padrao;
            }
            int id = c.forma();
            if (c.plano() == 'D' && objeto instanceof IsoObject o) {
                GoreObjetosTabela.Entrada e = GoreObjetos.entrada(o);
                if (e != null) {
                    id = t.gemea(id, e.folha()[4] - e.folha()[1] >= 0.0f ? 0.5f : -0.5f);
                }
            }
            GoreObjetosTabela.Forma f = t.forma(id);
            if (f == null || s.sprite == null) {
                return padrao;
            }
            if (pelaTextura(f)) {
                zombie.core.textures.Texture tex = s.sprite.getTextureForCurrentFrame(zombie.iso.IsoDirections.N);
                if (tex != null) {
                    if (eixo == 0) {
                        s.sprite.soffX = 0;
                        tex.offsetX = Math.round(p[0] - f.ancoraX());
                    } else {
                        s.sprite.soffY = 0;
                        tex.offsetY = Math.round(p[1] - f.ancoraY());
                    }
                    porTextura++;
                    return padrao;
                }
            }
            if (eixo == 0) {
                s.sprite.soffX = (short) Math.round(p[0] - f.ancoraX());
            } else {
                s.sprite.soffY = (short) Math.round(p[1] - f.ancoraY());
            }
            return padrao;
        } catch (Throwable erro) {
            falhas++;
            return padrao;
        }
    }

    public static void cor(Object mancha, Object objeto, Object tinta, Object luz) {
        try {
            if (!(mancha instanceof IsoWallBloodSplat s) || !(tinta instanceof ColorInfo info) || !(luz instanceof ColorInfo l)) {
                return;
            }
            GoreObjetos.Colocacao c = GoreObjetos.colocacao(s);
            if (c == null) {
                return;
            }
            float h = horas(c, objeto instanceof IsoObject o ? o : null);
            float a = Math.max(0.0f, Math.min(1.0f, opacidade(h)));
            if (objeto instanceof IsoObject m && m.getSpriteModel() != null) {
                a *= Math.max(0.0f, Math.min(1.0f, m.getAlpha(IsoCamera.frameState.playerIndex)));
            }
            info.r = vermelho(h) * l.r;
            info.g = l.g;
            info.b = l.b;
            info.a = a;
        } catch (Throwable erro) {
            falhas++;
        }
    }

    public static void depoisDoModelo(Object objeto, float x, float y, float z, Object luz) {
        try {
            if (!(objeto instanceof IsoObject o) || o.wallBloodSplats == null || o.wallBloodSplats.isEmpty() || !(luz instanceof ColorInfo l)) {
                return;
            }
            if (Core.getInstance().getOptionBloodDecals() == 0 || !GoreObjetos.MANCHA_EM_PORTA && GoreObjetos.ehPorta(o)) {
                return;
            }
            float altura = o.getRenderYOffset();
            o.setRenderYOffset(altura + PORTA_PERTO);
            try {
                for (int i = 0; i < o.wallBloodSplats.size(); i++) {
                    IsoWallBloodSplat s = o.wallBloodSplats.get(i);
                    if (GoreObjetos.doGore(s)) {
                        s.render(o, o.getForwardIsoDirection(), x, y, z, l, null);
                        porModelo++;
                    }
                }
            } finally {
                o.setRenderYOffset(altura);
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static boolean pelaTextura(GoreObjetosTabela.Forma f) {
        return f != null && f.deParede();
    }

    static boolean portaMudou(IsoDoor d) {
        Boolean antes = ABERTAS.put(d, d.isOpen());
        boolean mudou = antes != null && antes != d.isOpen();
        if (mudou) {
            MEXIDAS.put(d, System.currentTimeMillis());
        }
        return mudou;
    }

    static String contagem() {
        return "objetos_desenhados=" + desenhados + " objetos_ocultos=" + ocultos + " objetos_por_modelo=" + porModelo + " objetos_pela_textura=" + porTextura
                + " objetos_cor_falhas=" + falhas;
    }
}
