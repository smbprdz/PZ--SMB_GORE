package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.GameTime;
import zombie.core.Color;
import zombie.core.Core;
import zombie.core.PerformanceSettings;
import zombie.core.math.PZMath;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.core.textures.ColorInfo;
import zombie.debug.DebugOptions;
import zombie.iso.IsoCamera;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWallBloodSplat;
import zombie.iso.fboRenderChunk.FBORenderCell;
import zombie.iso.sprite.IsoSprite;
import zombie.iso.sprite.IsoSpriteManager;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;

public final class GoreNatural {
    static final float ALFA_DO_JOGO = 0.27f;
    static final float HORAS_DO_DESBOTE = 72.0f;
    private static final Map<AnimationClip, int[]> ESPELHOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<AnimationClip, GoreCompacto> COMPACTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Chao> CHAO = ThreadLocal.withInitial(Chao::new);
    private static final ThreadLocal<Salvar> SALVAR = ThreadLocal.withInitial(Salvar::new);
    private static volatile Field manchasPorTipo;
    private static volatile Field tamanhoDoCadaver;
    private static volatile long manchasAchadas;
    private static volatile long manchasPerdidas;
    private static volatile long coresNoDesenho;
    private static volatile long pegadasDesenhadas;
    private static volatile long decalquesFora;
    private static volatile long decalquesPuxados;
    private static volatile long sombrasDePedaco;
    private static volatile long pegadasNo3D;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "-";

    private GoreNatural() {
    }

    static String contagem() {
        return "natural_manchas_achadas=" + manchasAchadas + " natural_manchas_perdidas=" + manchasPerdidas + " natural_cor_no_desenho=" + coresNoDesenho
                + " natural_pegadas_desenhadas=" + pegadasDesenhadas + " natural_decalques_fora_do_save=" + decalquesFora + " natural_decalques_puxados="
                + decalquesPuxados + " natural_sombras_de_pedaco=" + sombrasDePedaco + " natural_pegadas_no_3d=" + pegadasNo3D + " natural_falhas=" + falhas
                + " natural_ultima_falha=" + ultimaFalha;
    }

    public static boolean pegadaForaDaLista(IsoFloorBloodSplat mancha) {
        return mancha != null && mancha.type >= IsoFloorBloodSplat.FLOOR_BLOOD_TYPES.length && mancha.type >= GorePegadaTipos.DO_JOGO
                && mancha.type < GorePegadaTipos.TOTAL;
    }

    public static zombie.core.textures.Texture texturaDaPegada(IsoFloorBloodSplat mancha) {
        pegadasNo3D++;
        return sprite(mancha.type).getTextureForCurrentFrame(zombie.iso.IsoDirections.N);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }

    static void guardarEspelho(AnimationClip clipe, int[] tabela) {
        if (clipe != null && tabela != null) {
            ESPELHOS.put(clipe, tabela);
        }
    }

    static int[] espelho(AnimationClip clipe) {
        return ESPELHOS.get(clipe);
    }

    static void guardarCompacto(AnimationClip clipe, GoreCompacto compacto) {
        if (clipe != null && compacto != null) {
            COMPACTOS.put(clipe, compacto);
        }
    }

    static GoreCompacto compacto(AnimationClip clipe) {
        return COMPACTOS.get(clipe);
    }

    public static boolean clipeDoGore(AnimationClip clipe) {
        String nome = clipe == null ? null : clipe.name;
        return nome != null && (nome.startsWith(GoreCompacto.PREFIXO) || nome.endsWith(GoreEspelho.SUFIXO));
    }

    public static int ossoPar(AnimationTrack faixa, int osso) {
        AnimationClip clipe = faixa.currentClip;
        return clipeDoGore(clipe) ? GoreEspelho.par(osso, ESPELHOS.get(clipe)) : osso;
    }

    public static void amostrar(AnimationTrack faixa, int osso, Object p, Object q, Object s) {
        AnimationClip clipe = faixa.currentClip;
        if (clipeDoGore(clipe)) {
            GoreEspelho.amostrar(ESPELHOS.get(clipe), COMPACTOS.get(clipe), osso, faixa.getCurrentAnimationTime(), (org.lwjgl.util.vector.Vector3f) p,
                    (org.lwjgl.util.vector.Quaternion) q, (org.lwjgl.util.vector.Vector3f) s);
        }
    }

    public static Keyframe raiz(AnimationTrack faixa, Keyframe chave, int osso, float tempo) {
        AnimationClip clipe = faixa.currentClip;
        return clipeDoGore(clipe) ? GoreEspelho.raiz(chave, ESPELHOS.get(clipe), COMPACTOS.get(clipe), osso, tempo) : chave;
    }

    public static void chaoEntra(Object celula, Object pedaco, int andar, int x0, int y0, int x1, int y1) {
        Chao c = CHAO.get();
        c.profundidade++;
        if (c.profundidade > 1) {
            return;
        }
        c.celula = (FBORenderCell) celula;
        c.pedaco = (IsoChunk) pedaco;
        c.andar = andar;
        c.x0 = x0;
        c.y0 = y0;
        c.x1 = x1;
        c.y1 = y1;
        c.tipo = 0;
        c.indice = 0;
        c.listas = null;
        c.desenhando = false;
        c.idade = (float) GameTime.getInstance().getWorldAgeHours();
    }

    public static void chaoSai(boolean semErro) {
        Chao c = CHAO.get();
        if (c.profundidade <= 0) {
            return;
        }
        c.profundidade--;
        if (c.profundidade > 0) {
            return;
        }
        try {
            if (semErro) {
                pegadas(c);
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            c.celula = null;
            c.pedaco = null;
            c.listas = null;
        }
    }

    public static boolean manchaDoChao(Object sprite, float x, float y, float z, Object tinta) {
        Chao c = CHAO.get();
        if (c.profundidade != 1 || c.desenhando || !(sprite instanceof IsoSprite usar) || !(tinta instanceof ColorInfo inf)) {
            return false;
        }
        IsoFloorBloodSplat b;
        try {
            b = achar(c, x, y, z);
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
        if (b == null) {
            manchasPerdidas++;
            return false;
        }
        manchasAchadas++;
        try {
            corDoGore(c, b, inf);
        } catch (Throwable erro) {
            falhar(erro);
        }
        c.desenhando = true;
        try {
            GoreSangueArte.desenhar(usar, x, y, z, inf, b);
        } finally {
            c.desenhando = false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static IsoFloorBloodSplat achar(Chao c, float x, float y, float z) throws ReflectiveOperationException {
        if (c.listas == null) {
            Field f = manchasPorTipo;
            if (f == null) {
                f = FBORenderCell.class.getDeclaredField("splatByType");
                f.setAccessible(true);
                manchasPorTipo = f;
            }
            c.listas = (ArrayList<ArrayList<IsoFloorBloodSplat>>) f.get(c.celula);
        }
        for (int n = c.tipo; n < c.listas.size(); n++) {
            ArrayList<IsoFloorBloodSplat> lista = c.listas.get(n);
            for (int i = n == c.tipo ? c.indice : 0; i < lista.size(); i++) {
                IsoFloorBloodSplat b = lista.get(i);
                if (b.chunk.wx * 8 + b.x == x && b.chunk.wy * 8 + b.y == y && b.z == z) {
                    c.tipo = n;
                    c.indice = i + 1;
                    return b;
                }
            }
        }
        return null;
    }

    private static void corDoGore(Chao c, IsoFloorBloodSplat b, ColorInfo inf) {
        ColorInfo gore = c.cor;
        gore.a = -1.0f;
        GoreCorChao.noJogo(b, gore);
        if (gore.a < 0.0f) {
            return;
        }
        coresNoDesenho++;
        float r = gore.r;
        float g = gore.g;
        float bl = gore.b;
        if (inf.r == 0.0f && inf.g == 0.0f && inf.b == 0.0f) {
            r = 0.0f;
            g = 0.0f;
            bl = 0.0f;
        } else {
            IsoGridSquare quadrado = b.chunk.getGridSquare(PZMath.fastfloor(b.x), PZMath.fastfloor(b.y), PZMath.fastfloor(b.z));
            if (quadrado != null) {
                int jogador = IsoCamera.frameState.playerIndex;
                float[] luz = luz(quadrado, jogador, c.luz);
                r *= luz[0];
                g *= luz[1];
                bl *= luz[2];
            }
        }
        float alfaDoJogo = alfaDoJogo(c.idade, b.worldAge);
        float a = gore.a;
        if (inf.a != alfaDoJogo && alfaDoJogo > 0.0f) {
            a *= inf.a / alfaDoJogo;
        }
        inf.r = r;
        inf.g = g;
        inf.b = bl;
        inf.a = a;
    }

    static float alfaDoJogo(float agora, float idadeDaMancha) {
        float a = ALFA_DO_JOGO;
        float delta = agora - idadeDaMancha;
        if (delta >= 0.0f && delta < HORAS_DO_DESBOTE) {
            float f = 1.0f - delta / HORAS_DO_DESBOTE;
            a *= 0.25f + f * 0.75f;
        } else {
            a *= 0.25f;
        }
        return a;
    }

    static float[] luz(IsoGridSquare quadrado, int jogador, float[] saida) {
        int l0 = quadrado.getVertLight(0, jogador);
        int l1 = quadrado.getVertLight(1, jogador);
        int l2 = quadrado.getVertLight(2, jogador);
        int l3 = quadrado.getVertLight(3, jogador);
        saida[0] = (Color.getRedChannelFromABGR(l0) + Color.getRedChannelFromABGR(l1) + Color.getRedChannelFromABGR(l2) + Color.getRedChannelFromABGR(l3)) / 4.0f;
        saida[1] = (Color.getGreenChannelFromABGR(l0) + Color.getGreenChannelFromABGR(l1) + Color.getGreenChannelFromABGR(l2) + Color.getGreenChannelFromABGR(l3))
                / 4.0f;
        saida[2] = (Color.getBlueChannelFromABGR(l0) + Color.getBlueChannelFromABGR(l1) + Color.getBlueChannelFromABGR(l2) + Color.getBlueChannelFromABGR(l3))
                / 4.0f;
        return saida;
    }

    private static void pegadas(Chao c) {
        if (!DebugOptions.instance.terrain.renderTiles.bloodDecals.getValue()) {
            return;
        }
        int opcao = Core.getInstance().getOptionBloodDecals();
        if (opcao == 0) {
            return;
        }
        IsoChunk pedaco = c.pedaco;
        List<List<IsoFloorBloodSplat>> porTipo = c.porTipo;
        boolean alguma = false;
        int cx = pedaco.wx * 8;
        int cy = pedaco.wy * 8;
        for (int n = 0; n < pedaco.floorBloodSplatsFade.size(); n++) {
            alguma |= juntar(c, porTipo, pedaco.floorBloodSplatsFade.get(n), opcao, cx, cy);
        }
        for (int i = 0; i < pedaco.floorBloodSplats.size(); i++) {
            alguma |= juntar(c, porTipo, pedaco.floorBloodSplats.get(i), opcao, cx, cy);
        }
        if (!alguma) {
            return;
        }
        int jogador = IsoCamera.frameState.playerIndex;
        var corte = pedaco.getCutawayDataForLevel(c.andar);
        ColorInfo inf = c.tinta;
        try {
            for (int t = 0; t < porTipo.size(); t++) {
                List<IsoFloorBloodSplat> lista = porTipo.get(t);
                if (lista.isEmpty()) {
                    continue;
                }
                IsoSprite usar = sprite(GorePegadaTipos.DO_JOGO + t);
                for (int i = 0; i < lista.size(); i++) {
                    IsoFloorBloodSplat b = lista.get(i);
                    tintaDoJogo(b, c.idade, inf);
                    GoreCorChao.noJogo(b, inf);
                    if (b.fade > 0) {
                        inf.a = inf.a * (b.fade / (PerformanceSettings.getLockFPS() * 5.0f));
                        if (--b.fade == 0) {
                            b.chunk.floorBloodSplatsFade.remove(b);
                        }
                    }
                    IsoGridSquare quadrado = b.chunk.getGridSquare(PZMath.fastfloor(b.x), PZMath.fastfloor(b.y), PZMath.fastfloor(b.z));
                    if (!corte.shouldRenderSquare(jogador, quadrado)) {
                        continue;
                    }
                    if (c.celula.isBlackedOutBuildingSquare(quadrado)) {
                        inf.set(0.0f, 0.0f, 0.0f, inf.a);
                    }
                    if (quadrado != null) {
                        float[] luz = luz(quadrado, jogador, c.luz);
                        inf.r *= luz[0];
                        inf.g *= luz[1];
                        inf.b *= luz[2];
                    }
                    c.desenhando = true;
                    try {
                        GoreSangueArte.desenhar(usar, b.chunk.wx * 8 + b.x, b.chunk.wy * 8 + b.y, b.z, inf, b);
                    } finally {
                        c.desenhando = false;
                    }
                    pegadasDesenhadas++;
                }
            }
        } finally {
            for (int t = 0; t < porTipo.size(); t++) {
                porTipo.get(t).clear();
            }
        }
    }

    private static boolean juntar(Chao c, List<List<IsoFloorBloodSplat>> porTipo, IsoFloorBloodSplat b, int opcao, int cx, int cy) {
        int tipo = b.type;
        if (tipo < GorePegadaTipos.DO_JOGO || tipo >= GorePegadaTipos.TOTAL) {
            return false;
        }
        if (b.index >= 1 && b.index <= 10 && IsoChunk.renderByIndex[opcao - 1][b.index - 1] == 0) {
            return false;
        }
        if (cx + b.x < c.x0 || cx + b.x > c.x1 || cy + b.y < c.y0 || cy + b.y > c.y1 || PZMath.fastfloor(b.z) != c.andar) {
            return false;
        }
        b.chunk = c.pedaco;
        porTipo.get(tipo - GorePegadaTipos.DO_JOGO).add(b);
        return true;
    }

    static IsoSprite sprite(int tipo) {
        String nome = GorePegadaTipos.nome(tipo);
        IsoSprite usar = IsoFloorBloodSplat.spriteMap.get(nome);
        if (usar == null) {
            usar = IsoSprite.CreateSprite(IsoSpriteManager.instance);
            usar.LoadSingleTexture(nome);
            IsoFloorBloodSplat.spriteMap.put(nome, usar);
        }
        return usar;
    }

    static void tintaDoJogo(IsoFloorBloodSplat b, float agora, ColorInfo inf) {
        inf.r = 1.0f;
        inf.g = 1.0f;
        inf.b = 1.0f;
        inf.a = ALFA_DO_JOGO;
        float aa = (b.x + b.y / b.x) * (b.type + 1);
        float bb = aa * b.x / b.y * (b.type + 1) / (aa + b.y);
        float cc = bb * aa * bb * b.x / (b.y + 2.0f);
        aa *= 42367.543f;
        bb *= 6367.123f;
        cc *= 23367.133f;
        aa %= 1000.0f;
        bb %= 1000.0f;
        cc %= 1000.0f;
        aa /= 1000.0f;
        bb /= 1000.0f;
        cc /= 1000.0f;
        if (aa > 0.25f) {
            aa = 0.25f;
        }
        inf.r -= aa * 2.0f;
        inf.g -= aa * 2.0f;
        inf.b -= aa * 2.0f;
        inf.r += bb / 3.0f;
        inf.g -= cc / 3.0f;
        inf.b -= cc / 3.0f;
        float delta = agora - b.worldAge;
        if (delta >= 0.0f && delta < HORAS_DO_DESBOTE) {
            float f = 1.0f - delta / HORAS_DO_DESBOTE;
            inf.r *= 0.2f + f * 0.8f;
            inf.g *= 0.2f + f * 0.8f;
            inf.b *= 0.2f + f * 0.8f;
            inf.a *= 0.25f + f * 0.75f;
        } else {
            inf.r *= 0.2f;
            inf.g *= 0.2f;
            inf.b *= 0.2f;
            inf.a *= 0.25f;
        }
    }

    public static void salvarEntra(Object objeto) {
        Salvar s = SALVAR.get();
        s.pilha.add(new Quadro(objeto));
    }

    public static void salvarSai(Object objeto, Object saida, boolean semErro) {
        Salvar s = SALVAR.get();
        if (s.pilha.isEmpty()) {
            return;
        }
        Quadro q = s.pilha.remove(s.pilha.size() - 1);
        if (!semErro || q.objeto != objeto || q.posicaoDaConta < 0 || !(saida instanceof ByteBuffer bb)) {
            return;
        }
        if (q.escritos != q.contaDoJogo) {
            bb.put(q.posicaoDaConta, (byte) q.escritos);
        }
    }

    public static boolean decalqueNoSave(Object decalque, Object saida) {
        Salvar s = SALVAR.get();
        if (s.pilha.isEmpty() || s.puxando || !(saida instanceof ByteBuffer bb)) {
            return false;
        }
        Quadro q = s.pilha.get(s.pilha.size() - 1);
        if (!(q.objeto instanceof IsoObject o) || o.wallBloodSplats == null) {
            return false;
        }
        ArrayList<IsoWallBloodSplat> lista = o.wallBloodSplats;
        if (q.posicaoDaConta < 0) {
            q.posicaoDaConta = bb.position() - 1;
            q.contaDoJogo = Math.min(lista.size(), 32);
            ArrayList<IsoWallBloodSplat> filtrada = GoreObjetos.paraSalvar(lista);
            if (filtrada == lista) {
                q.filtrada = null;
            } else {
                q.filtrada = new ArrayList<>(filtrada);
                int conta = Math.min(q.filtrada.size(), 32);
                q.alvo = new ArrayList<>(q.filtrada.subList(q.filtrada.size() - conta, q.filtrada.size()));
                int inicioDoJogo = lista.size() - q.contaDoJogo;
                List<IsoWallBloodSplat> antes = new ArrayList<>();
                for (IsoWallBloodSplat m : q.alvo) {
                    if (lista.indexOf(m) < inicioDoJogo) {
                        antes.add(m);
                    }
                }
                s.puxando = true;
                try {
                    for (IsoWallBloodSplat m : antes) {
                        m.save(bb);
                        q.escritos++;
                        decalquesPuxados++;
                    }
                } finally {
                    s.puxando = false;
                }
            }
        }
        if (q.filtrada == null) {
            q.escritos++;
            return false;
        }
        if (q.alvo.contains(decalque)) {
            q.escritos++;
            return false;
        }
        decalquesFora++;
        return true;
    }

    public static float[] sombraDoPedaco(Object corpo) {
        try {
            ShadowParams feita = GoreSombra.doCadaver(corpo, null);
            if (feita == null || !(corpo instanceof IsoDeadBody cadaver)) {
                return null;
            }
            Field f = tamanhoDoCadaver;
            if (f == null) {
                f = IsoDeadBody.class.getDeclaredField("animalSize");
                f.setAccessible(true);
                tamanhoDoCadaver = f;
            }
            float tamanho = f.getFloat(cadaver);
            float w = feita.w > 0.0f ? feita.w * tamanho : 0.45f;
            float fm = feita.fm > 0.0f ? feita.fm * tamanho : 1.4f;
            float bm = feita.bm > 0.0f ? feita.bm * tamanho : 1.125f;
            sombrasDePedaco++;
            return new float[] {GoreSombra.x(cadaver, 0.0f), GoreSombra.y(cadaver, 0.0f), w, fm, bm};
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    private static final class Chao {
        int profundidade;
        FBORenderCell celula;
        IsoChunk pedaco;
        int andar;
        int x0;
        int y0;
        int x1;
        int y1;
        int tipo;
        int indice;
        float idade;
        boolean desenhando;
        ArrayList<ArrayList<IsoFloorBloodSplat>> listas;
        final ColorInfo cor = new ColorInfo();
        final ColorInfo tinta = new ColorInfo();
        final float[] luz = new float[3];
        final List<List<IsoFloorBloodSplat>> porTipo = new ArrayList<>();

        Chao() {
            for (int t = GorePegadaTipos.DO_JOGO; t < GorePegadaTipos.TOTAL; t++) {
                porTipo.add(new ArrayList<>());
            }
        }
    }

    private static final class Salvar {
        final List<Quadro> pilha = new ArrayList<>();
        boolean puxando;
    }

    private static final class Quadro {
        final Object objeto;
        int posicaoDaConta = -1;
        int contaDoJogo;
        int escritos;
        ArrayList<IsoWallBloodSplat> filtrada;
        List<IsoWallBloodSplat> alvo;

        Quadro(Object objeto) {
            this.objeto = objeto;
        }
    }
}
