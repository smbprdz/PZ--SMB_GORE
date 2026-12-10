package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import se.krka.kahlua.vm.KahluaTable;
import zombie.GameTime;
import zombie.Lua.LuaManager;
import zombie.characterTextures.BloodBodyPartType;
import zombie.core.properties.PropertyContainer;
import zombie.core.textures.Texture;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoDirections;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWallBloodSplat;
import zombie.iso.IsoWorld;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.iso.objects.IsoBarricade;
import zombie.iso.objects.IsoCurtain;
import zombie.iso.objects.IsoDoor;
import zombie.iso.objects.IsoThumpable;
import zombie.iso.objects.IsoWindow;
import zombie.iso.sprite.IsoSprite;
import zombie.iso.sprite.IsoSpriteManager;
import zombie.network.GameServer;

public final class GoreObjetos {
    static final String AVISO = "objetos";
    static final String CHAVE = "smbgoreSangue";
    static final String DADOS_DO_MOVEL = "movableData";
    static final int TETO_ESCADA = 12;
    static final int TETO_MOVEL = 6;
    static final int TETO_PORTA = 4;
    static final boolean MANCHA_EM_PORTA = false;
    static final int TETO_POR_NIVEL = 96;
    static final int TETO_POR_SEGUNDO = 12;
    static final int AGENDA_MAXIMA = 64;
    static final int REFAZER_POR_QUADRO = 32;
    static final float ESCORRE_PRIMEIRO = 5.0f / 60.0f;
    static final float ESCORRE_SEGUNDO = 0.5f;
    static final float ESCORRE_PASSO = 0.04f;
    static final float FRESCO_HORAS = 96.0f;
    static final float CHUVA_HORAS_POR_HORA = 16.0f;
    static final float LAVA_DESDE_HORAS = 120.0f;
    static final float CHUVA_MINIMA = 0.05f;
    static final float PASSO_DA_CHUVA_HORAS = 5.0f / 60.0f;
    static final float MAO_SUJA = 0.3f;
    static final long PORTA_ESPERA_MS = 10000L;
    static final float[] MAO_S = {0.62f, 0.73f, 0.84f};
    static final float[] MAO_T = {0.38f, 0.46f, 0.54f};
    static final float MAO_PERTO_S = 0.09f;
    static final float MAO_PERTO_T = 0.07f;
    static final long JANELA_MS = 150L;
    static final long CONTA_DO_NIVEL_MS = 10000L;
    static final int VERSAO = 1;
    static final int TETO_PAREDE = 6;
    static final float PLANO_NORTE = 0.033f;
    static final float PLANO_OESTE = 0.009f;
    static final int NAO_E_PAREDE = 0;
    static final int FORA_DA_PAREDE = 1;
    static final int MOLDURA = 2;
    static final int JANELA = 3;
    static final int PAREDE = 4;
    static final float ALTURA_MINIMA_PX = 12.0f;
    static final float ALTURA_MAXIMA_PX = 150.0f;
    static final int SORTEIO_DA_ALTURA_PX = 4;
    static final float FOLGA_DO_PEITORIL_PX = 3.0f;
    static final float FOLGA_DO_PE_PX = 3.0f;
    static final int[] FIO_MEDIO_LISA = {48, 32, 20, 12};
    static final int[] FIO_MEDIO_POROSA = {32, 20, 12};
    static final float MESMO_GOLPE_HORAS = 0.01f;
    static final long MESMO_GOLPE_MS = 500L;
    static final float RUMO_OBLIQUO = 0.45f;
    static final int[] FIO_AO_PE = {8, 16, 24, 32, 44, 56, 68, 80, 92, 108, 128};
    static final int FIO_LONGO_POROSA = 48;
    static final float POROSA_CHEGA_AO_PE_PX = 92.0f;
    static final float POCA_ENTRA_NO_PE = 0.3f;
    static final float POCA_FUNDO_DO_DEGRAU = 0.95f;

    record Colocacao(int forma, float x, float y, char plano, float constante, float nascer) {
        boolean frente() {
            return plano == 'S' || plano == 'E';
        }
    }

    static final class Dados {
        String base = "";
        String sobre = "";
        float chuva;
        final List<Colocacao> lista = new ArrayList<>();
    }

    private static volatile boolean ligado = true;
    private static volatile boolean paredeLigada = true;
    private static volatile boolean pocaLigada = true;
    private static volatile long paredes;
    private static volatile long paredesVistas;
    private static volatile long paredesEscondidas;
    private static volatile long paredesMolduras;
    private static volatile long paredesSemVaga;
    private static volatile long paredesForaDaFace;
    private static volatile long pocasAoPe;
    private static volatile long paredesDesligadas;
    private static volatile float rumoX;
    private static volatile float rumoY;
    private static volatile boolean temRumo;
    private static final Map<IsoObject, Long> ULTIMA_NA_PAREDE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoObject, Boolean> PARA_AVISAR = new LinkedHashMap<>();
    private static final ConcurrentLinkedQueue<IsoObject> PARA_REFAZER = new ConcurrentLinkedQueue<>();
    private static final Map<IsoObject, Boolean> AO_AR_LIVRE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoObject, Long> PORTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Long, long[]> NIVEIS = new LinkedHashMap<>();
    private static final Map<Long, Float> FRESCOS = new LinkedHashMap<>();
    private static final List<float[]> AGENDA = new ArrayList<>();
    private static final Map<IsoWallBloodSplat, Colocacao> COLOCACOES = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile IsoSprite[] sprites;
    private static volatile IsoSprite marcador;
    private static long janelaMs;
    private static long segundoMs;
    private static int noSegundo;
    private static float ultimaHoraDeRedesenho = -1.0f;
    private static float ultimaChuva = -1.0f;
    private static volatile long carimbos;
    private static volatile long recusadosPorSegundo;
    private static volatile long recusadosPorNivel;
    private static volatile long substituidos;
    private static volatile long avisos;
    private static volatile long recebidos;
    private static volatile long recusados;
    private static volatile long refeitos;
    private static volatile long limpos;
    private static volatile long agendados;
    private static volatile long nascidos;
    private static volatile long escadas;
    private static volatile long moveis;
    private static volatile long portas;
    private static volatile long maos;
    private static volatile long abertos;
    private static volatile long portasMexidas;
    private static volatile long lavados;
    private static volatile long filtradosNoSalvar;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreObjetos() {
    }

    static void ligar(boolean valor) {
        ligado = valor;
    }

    static boolean ligado() {
        return ligado;
    }

    static boolean naParede(IsoCell celula, float[] bate, int z, int tipo, float altura, int sorte) {
        try {
            if (!ligado || !GoreChave.ligado() || celula == null || bate == null || bate.length < 5) {
                return false;
            }
            int lado = (int) bate[2];
            if (lado != GoreManchas.PAREDE_NORTE && lado != GoreManchas.PAREDE_OESTE) {
                return false;
            }
            return naParede(celula.getGridSquare((int) bate[3], (int) bate[4], z), bate, tipo, altura, sorte);
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static boolean naParede(IsoGridSquare dono, float[] bate, int tipo, float altura, int sorte) {
        if (GoreManchas.chanceNaParede() <= 0.0f) {
            paredesDesligadas++;
            return true;
        }
        GoreObjetosTabela t = tabela();
        if (!paredeLigada || dono == null || t == null) {
            return false;
        }
        boolean norte = (int) bate[2] == GoreManchas.PAREDE_NORTE;
        IsoObject[] achada = new IsoObject[1];
        int classe = paredeDoQuadrado(dono, norte, achada);
        if (classe != PAREDE && classe != JANELA && classe != MOLDURA) {
            return false;
        }
        paredesVistas++;
        if (!faceVisivel(norte, bate, dono.getX(), dono.getY())) {
            paredesEscondidas++;
            return true;
        }
        if (classe == MOLDURA) {
            paredesMolduras++;
            return true;
        }
        if (!autoridade()) {
            return true;
        }
        int tamanho = tamanhoNaParede(tipo);
        if (!entraNaParede(tamanho, sorte)) {
            return true;
        }
        IsoObject o = achada[0];
        String nome = o.getSprite().getName();
        int peitoril = classe == JANELA ? t.peitoril(nome) : -1;
        if (classe == JANELA && peitoril < 0) {
            paredesSemVaga++;
            return true;
        }
        float s = norte ? bate[0] - dono.getX() : bate[1] - dono.getY();
        List<Colocacao> novas = marcasDaParede(t, norte, t.superficie(nome), tamanho, s, altura, sorte, peitoril, agora(), rumoNaFace(norte, sorte));
        if (novas.isEmpty()) {
            paredesSemVaga++;
            return true;
        }
        long agoraMs = System.currentTimeMillis();
        Long ultima = ULTIMA_NA_PAREDE.get(o);
        boolean mesmoGolpe = ultima != null && agoraMs - ultima >= 0L && agoraMs - ultima < MESMO_GOLPE_MS;
        if ((mesmoGolpe || podeNoSegundo(agoraMs, 1)) && carimbar(o, novas, agoraMs, TETO_PAREDE, true) > 0) {
            ULTIMA_NA_PAREDE.put(o, mesmoGolpe ? ultima : agoraMs);
            paredes++;
        }
        return true;
    }

    static void rumoDaGota(float dx, float dy) {
        rumoX = dx;
        rumoY = dy;
        temRumo = true;
    }

    static int rumoNaFace(boolean norte, int sorte) {
        if (!temRumo) {
            return Math.floorMod(sorte >>> 17, 3) - 1;
        }
        temRumo = false;
        return rumoNaFace(norte, rumoX, rumoY);
    }

    static int rumoNaFace(boolean norte, float dx, float dy) {
        float aoLongo = norte ? dx : dy;
        float n = (float) Math.hypot(dx, dy);
        if (n < 1.0e-4f || Math.abs(aoLongo) < RUMO_OBLIQUO * n) {
            return 0;
        }
        return (norte ? aoLongo > 0.0f : aoLongo < 0.0f) ? 1 : -1;
    }

    static int paredeDoQuadrado(IsoGridSquare q, boolean norte, IsoObject[] achada) {
        int melhor = NAO_E_PAREDE;
        List<IsoObject> objetos = q.getObjects();
        for (int i = 0; objetos != null && i < objetos.size(); i++) {
            IsoObject o = objetos.get(i);
            if (o == null || o instanceof IsoWindow || o instanceof IsoBarricade || o instanceof IsoCurtain || o.getSprite() == null
                    || o.getSprite().getProperties() == null) {
                continue;
            }
            boolean porta = o instanceof IsoDoor || o instanceof IsoThumpable th && th.isDoor();
            int c = classeDaParede(norte, o.getSprite().getProperties(), porta);
            if (c > melhor) {
                melhor = c;
                if (achada != null) {
                    achada[0] = o;
                }
            }
        }
        return melhor;
    }

    static int classeDaParede(boolean norte, PropertyContainer p, boolean porta) {
        if (!p.has(norte ? IsoFlagType.cutN : IsoFlagType.cutW)) {
            return NAO_E_PAREDE;
        }
        if (porta || p.has(norte ? IsoFlagType.doorN : IsoFlagType.doorW) || p.has(norte ? IsoFlagType.HoppableN : IsoFlagType.HoppableW)) {
            return FORA_DA_PAREDE;
        }
        if (p.has(norte ? IsoFlagType.WindowN : IsoFlagType.WindowW)) {
            return JANELA;
        }
        if (p.has(norte ? IsoFlagType.DoorWallN : IsoFlagType.DoorWallW)) {
            return MOLDURA;
        }
        if (p.has(norte ? IsoFlagType.WallNTrans : IsoFlagType.WallWTrans) || p.has(norte ? IsoFlagType.transparentN : IsoFlagType.transparentW)
                || !norte && p.has(IsoFlagType.WallSE)) {
            return FORA_DA_PAREDE;
        }
        return p.has(norte ? IsoFlagType.WallN : IsoFlagType.WallW) || p.has(IsoFlagType.WallNW) ? PAREDE : FORA_DA_PAREDE;
    }

    static boolean faceVisivel(boolean norte, float[] bate, int donoX, int donoY) {
        return norte ? bate[1] >= donoY - 0.001f : bate[0] >= donoX - 0.001f;
    }

    static int tamanhoNaParede(int tipo) {
        return tipo >= GoreManchas.PEQUENAS + GoreManchas.MEDIAS / 2 ? 3 : tipo >= GoreManchas.PEQUENAS ? 2 : 1;
    }

    static boolean entraNaParede(int tamanho, int sorte) {
        return tamanho >= 1 && GoreManchas.chanceNaParede() > 0.0f;
    }

    static float xNaFace(boolean norte, float s) {
        return norte ? 64.0f + s * 64.0f : 64.0f - s * 64.0f;
    }

    static float baseDaFace(boolean norte, float x) {
        return norte ? 195.0f + (x - 64.0f) * 0.5f : 193.0f + (64.0f - x) * 0.5f;
    }

    static List<Colocacao> marcasDaParede(GoreObjetosTabela t, boolean norte, char superficie, int tamanho, float s, float altura, int sorte, int peitoril,
                                          float agora) {
        return marcasDaParede(t, norte, superficie, tamanho, s, altura, sorte, peitoril, agora, 0);
    }

    static List<Colocacao> marcasDaParede(GoreObjetosTabela t, boolean norte, char superficie, int tamanho, float s, float altura, int sorte, int peitoril,
                                          float agora, int rumo) {
        List<Colocacao> novas = new ArrayList<>();
        final float lado = rumo;
        final float inc = norte ? 0.5f : -0.5f;
        final float sup = superficie == GoreObjetosTabela.LISA ? 0.0f : 1.0f;
        final float tam = tamanho;
        SplittableRandom r = new SplittableRandom(sorte * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L);
        final boolean naJanela = peitoril >= 0;
        GoreObjetosTabela.Forma f = t.escolher(naJanela ? "WJ" : "WR", r.nextLong(), x -> x.parametro(0) == inc && x.parametro(1) == tam
                && x.parametro(2) == sup && x.parametro(3) == (naJanela ? 0.0f : lado));
        if (f == null) {
            return novas;
        }
        char plano = norte ? 'S' : 'E';
        float constante = norte ? PLANO_NORTE : PLANO_OESTE;
        float lo = (norte ? 64.0f : 1.0f) + mioloDoRespingo(f) + 2.0f;
        float hi = (norte ? 127.0f : 64.0f) - mioloDoRespingo(f) - 2.0f;
        float px = xNaFace(norte, Math.max(0.02f, Math.min(0.98f, s)));
        px = lo > hi ? (lo + hi) * 0.5f : Math.max(lo, Math.min(hi, px));
        float hpx = altura * 192.0f + Math.floorMod(sorte >>> 3, 2 * SORTEIO_DA_ALTURA_PX + 1) - SORTEIO_DA_ALTURA_PX;
        hpx = Math.max(ALTURA_MINIMA_PX, Math.min(ALTURA_MAXIMA_PX, hpx));
        if (peitoril >= 0 && hpx + f.ancoraY() > peitoril - FOLGA_DO_PEITORIL_PX) {
            return novas;
        }
        float base = baseDaFace(norte, px);
        float y = base - hpx;
        novas.add(new Colocacao(f.id(), px, y, plano, constante, agora));
        if (tamanho < 2) {
            return novas;
        }
        float ponta = y + pontaDoFioCurto(f);
        int[] medios = sup == 0.0f ? FIO_MEDIO_LISA : FIO_MEDIO_POROSA;
        long sementeDoMedio = r.nextLong();
        long sementeDoPe = r.nextLong();
        boolean porosaAlta = sup != 0.0f && base - ponta > POROSA_CHEGA_AO_PE_PX + medios[0];
        for (int comp : medios) {
            float y0 = ponta - 1.0f;
            if (y0 + comp > base - FOLGA_DO_PE_PX) {
                continue;
            }
            GoreObjetosTabela.Forma pe = null;
            if (tamanho >= 3 && !porosaAlta) {
                pe = peQueCobre(t, sementeDoPe, inc, sup, base, y0 + 1.0f, y0 + comp - 2.0f);
                if (pe == null) {
                    continue;
                }
            }
            final float c = comp;
            GoreObjetosTabela.Forma m = t.escolher("WF", sementeDoMedio, x -> x.parametro(0) == inc && x.parametro(1) == c && x.parametro(2) == sup);
            if (m == null) {
                break;
            }
            novas.add(new Colocacao(m.id(), px, y0, plano, constante, agora + ESCORRE_PRIMEIRO));
            if (pe != null) {
                novas.add(new Colocacao(pe.id(), px, base, plano, constante, agora + ESCORRE_SEGUNDO));
            } else if (tamanho >= 3) {
                final float longo = FIO_LONGO_POROSA;
                float y1 = y0 + comp - 1.0f;
                GoreObjetosTabela.Forma l = y1 + longo <= base - FOLGA_DO_PE_PX
                        ? t.escolher("WF", sementeDoPe, x -> x.parametro(0) == inc && x.parametro(1) == longo && x.parametro(2) == sup) : null;
                if (l != null) {
                    novas.add(new Colocacao(l.id(), px, y1, plano, constante, agora + ESCORRE_SEGUNDO));
                }
            }
            return novas;
        }
        if (tamanho >= 3) {
            GoreObjetosTabela.Forma pe = peQueCobre(t, sementeDoPe, inc, sup, base, y - f.ancoraY() + 2.0f, ponta - 1.0f);
            if (pe != null) {
                novas.add(new Colocacao(pe.id(), px, base, plano, constante, agora + ESCORRE_SEGUNDO));
            }
        }
        return novas;
    }

    static GoreObjetosTabela.Forma peQueCobre(GoreObjetosTabela t, long semente, float inc, float sup, float base, float de, float ate) {
        for (int comp : FIO_AO_PE) {
            final float c = comp;
            GoreObjetosTabela.Forma p = t.escolher("WP", semente, x -> x.parametro(0) == inc && x.parametro(1) == c && x.parametro(2) == sup);
            if (p == null) {
                continue;
            }
            float topo = base - p.ancoraY();
            if (topo <= ate && topo >= de) {
                return p;
            }
        }
        return null;
    }

    static int gotasNaParede(Dados d) {
        java.util.Set<Integer> chaves = new java.util.HashSet<>();
        for (Colocacao c : d.lista) {
            chaves.add(Math.round(c.x() * 2.0f));
        }
        return chaves.size();
    }

    static int apararParede(Dados d, int teto) {
        int tirados = 0;
        while (gotasNaParede(d) > teto || d.lista.size() > TETO_ESCADA) {
            int velha = -1;
            long idade = Long.MAX_VALUE;
            for (int i = 0; i < d.lista.size(); i++) {
                int chave = Math.round(d.lista.get(i).x() * 2.0f);
                float desde = Float.MAX_VALUE;
                int pecas = 0;
                for (Colocacao c : d.lista) {
                    if (Math.round(c.x() * 2.0f) == chave) {
                        desde = Math.min(desde, c.nascer());
                        pecas++;
                    }
                }
                long ordem = (long) Math.floor(desde / MESMO_GOLPE_HORAS) * 16L + Math.min(15, pecas);
                if (ordem < idade) {
                    idade = ordem;
                    velha = chave;
                }
            }
            final int alvo = velha;
            int antes = d.lista.size();
            d.lista.removeIf(c -> Math.round(c.x() * 2.0f) == alvo);
            tirados += antes - d.lista.size();
        }
        return tirados;
    }

    static boolean ehRespingo(GoreObjetosTabela.Forma f) {
        return "WR".equals(f.familia()) || "WJ".equals(f.familia());
    }

    static float pontaDoFioCurto(GoreObjetosTabela.Forma f) {
        return f.parametro(5);
    }

    static float mioloDoRespingo(GoreObjetosTabela.Forma f) {
        return Math.max(1.0f, f.parametro(6));
    }

    static int indiceDaFolha(GoreObjetosTabela.Forma f) {
        return f != null && f.deParede() && !f.naFaceNorte() ? 4 : 0;
    }

    static float[][] pontosDaForma(Colocacao c, GoreObjetosTabela.Forma f) {
        if (ehRespingo(f)) {
            float m = mioloDoRespingo(f);
            return new float[][] {{c.x(), c.y()}, {c.x() - m, c.y()}, {c.x() + m, c.y()}, {c.x(), c.y() - m}, {c.x(), c.y() + m}};
        }
        if ("WF".equals(f.familia())) {
            return new float[][] {{c.x(), c.y() + 1.0f}, {c.x(), c.y() + f.altura() - 3.0f}};
        }
        return new float[][] {{c.x(), c.y() - 3.0f}, {c.x(), c.y() - f.altura() + 3.0f}};
    }

    static boolean naFaceDoSprite(IsoObject o, Colocacao c, GoreObjetosTabela.Forma f) {
        if (f == null || !f.deParede()) {
            return true;
        }
        try {
            Texture tex = o.getSprite() == null ? null : o.getSprite().getTextureForCurrentFrame(IsoDirections.N);
            if (tex == null || tex.getMask() == null) {
                return true;
            }
            return naFace(c, f, tex::isMaskSet);
        } catch (Throwable erro) {
            return true;
        }
    }

    static boolean naFace(Colocacao c, GoreObjetosTabela.Forma f, java.util.function.BiPredicate<Integer, Integer> temPixel) {
        int faltam = 0;
        for (float[] p : pontosDaForma(c, f)) {
            faltam += temPixel.test(Math.round(p[0]), Math.round(p[1])) ? 0 : 1;
        }
        return ehRespingo(f) ? faltam <= 1 : faltam == 0;
    }

    static boolean temChao(IsoGridSquare q) {
        return q != null && q.isSolidFloor();
    }

    static float[] lugarDaPoca(char orientacao, int x, int y, float px) {
        float ao = (px - 64.0f) / 64.0f;
        if (orientacao == 'N') {
            return new float[] {x + Math.max(0.15f, Math.min(0.85f, ao + POCA_FUNDO_DO_DEGRAU)), y + 1.0f + POCA_ENTRA_NO_PE};
        }
        return new float[] {x + 1.0f + POCA_ENTRA_NO_PE, y + Math.max(0.15f, Math.min(0.85f, POCA_FUNDO_DO_DEGRAU - ao))};
    }

    static float segundosAte(float horasDeJogo, float minutosPorDia) {
        float porDia = minutosPorDia > 0.0f ? minutosPorDia : 60.0f;
        return Math.max(0.0f, horasDeJogo) * porDia * 60.0f / 24.0f;
    }

    static float minutosPorDia() {
        GameTime t = GameTime.getInstance();
        return t == null ? 60.0f : t.getMinutesPerDay();
    }

    static boolean deveAgendarPoca(GoreObjetosTabela.Entrada pe, boolean ultimoDegrau, IsoGridSquare abaixo) {
        return pocaLigada && pe != null && pe.tipo() == GoreObjetosTabela.ESCADA && pe.peca() == 'B' && ultimoDegrau && temChao(abaixo);
    }

    static boolean pocaAoPe(GoreObjetosTabela.Entrada pe, IsoGridSquare quadrado, IsoGridSquare abaixo, boolean ultimoDegrau, float px, float nascer, float agora,
                            SplittableRandom r) {
        if (quadrado == null || !deveAgendarPoca(pe, ultimoDegrau, abaixo)) {
            return false;
        }
        float[] lugar = lugarDaPoca(pe.orientacao(), quadrado.getX(), quadrado.getY(), px);
        GoreManchas.Mancha m = GoreSangueArte.composta(0.0f, 0.0f, GoreSangueArte.LOBULO, 0.0f, GoreSangueArte.FERIDAS + r.nextInt(4));
        if (GoreManchas.agendarNoChao(lugar[0], lugar[1], quadrado.getZ(), m, segundosAte(nascer - agora, minutosPorDia()))) {
            pocasAoPe++;
            return true;
        }
        return false;
    }

    static String chaveDeTeste(String chave) {
        if ("parede_escorre".equals(chave) || "parede_do_jogo".equals(chave)) {
            paredeLigada = "parede_escorre".equals(chave);
            return "parede_escorre=" + paredeLigada;
        }
        if ("escada_poca_ao_pe".equals(chave) || "escada_sem_poca".equals(chave)) {
            pocaLigada = "escada_poca_ao_pe".equals(chave);
            return "escada_poca_ao_pe=" + pocaLigada;
        }
        return null;
    }

    static float agora() {
        GameTime t = GameTime.getInstance();
        return t == null ? 0.0f : (float) t.getWorldAgeHours();
    }

    static GoreObjetosTabela tabela() {
        return GoreObjetosTabela.tabela();
    }

    static GoreObjetosTabela.Entrada entrada(IsoObject o) {
        GoreObjetosTabela t = tabela();
        if (t == null || o == null || o.getSprite() == null) {
            return null;
        }
        String nome = o.getSprite().getName();
        GoreObjetosTabela.Entrada e = t.entrada(nome);
        return e != null ? e : t.entrada(t.original(nome));
    }

    static boolean ehPorta(IsoObject o) {
        if (o instanceof IsoDoor || o instanceof IsoThumpable th && th.isDoor()) {
            return true;
        }
        GoreObjetosTabela.Entrada e = entrada(o);
        return e != null && e.tipo() == GoreObjetosTabela.PORTA;
    }

    static boolean naTabela(IsoObject o) {
        GoreObjetosTabela t = tabela();
        return t != null && o != null && o.getSprite() != null && t.entrada(o.getSprite().getName()) != null;
    }

    static String escrever(Dados d) {
        StringBuilder s = new StringBuilder(32 + d.lista.size() * 28);
        s.append(VERSAO).append('|').append(d.base);
        if (!d.sobre.isEmpty()) {
            s.append('~').append(d.sobre);
        }
        s.append('|');
        numero(s, d.chuva, 100.0f).append('|');
        for (int i = 0; i < d.lista.size(); i++) {
            Colocacao c = d.lista.get(i);
            if (i > 0) {
                s.append(';');
            }
            s.append(c.forma()).append(':');
            numero(s, c.x(), 1000.0f).append(':');
            numero(s, c.y(), 1000.0f).append(':').append(c.plano()).append(':');
            numero(s, c.constante(), 10000.0f).append(':');
            numero(s, c.nascer(), 1000.0f);
        }
        return s.toString();
    }

    static StringBuilder numero(StringBuilder s, float valor, float escala) {
        long n = Math.round((double) valor * escala);
        if (n < 0) {
            s.append('-');
            n = -n;
        }
        long inteiro = n / (long) escala;
        long resto = n % (long) escala;
        s.append(inteiro);
        if (resto != 0) {
            s.append('.');
            String r = Long.toString(resto + (long) escala).substring(1);
            int fim = r.length();
            while (fim > 1 && r.charAt(fim - 1) == '0') {
                fim--;
            }
            s.append(r, 0, fim);
        }
        return s;
    }

    static Dados interpretar(String texto) {
        if (texto == null || texto.length() > 4096) {
            return null;
        }
        String[] p = texto.split("\\|", -1);
        if (p.length != 4 || !String.valueOf(VERSAO).equals(p[0]) || p[1].length() > 96) {
            return null;
        }
        try {
            Dados d = new Dados();
            int til = p[1].indexOf('~');
            d.base = til < 0 ? p[1] : p[1].substring(0, til);
            d.sobre = til < 0 ? "" : p[1].substring(til + 1);
            d.chuva = Float.parseFloat(p[2]);
            if (!Float.isFinite(d.chuva) || d.chuva < 0.0f) {
                return null;
            }
            if (!p[3].isEmpty()) {
                for (String item : p[3].split(";")) {
                    String[] q = item.split(":");
                    if (q.length != 6 || q[3].length() != 1 || "HSEDT".indexOf(q[3].charAt(0)) < 0) {
                        return null;
                    }
                    Colocacao c = new Colocacao(Integer.parseInt(q[0]), Float.parseFloat(q[1]), Float.parseFloat(q[2]), q[3].charAt(0),
                            Float.parseFloat(q[4]), Float.parseFloat(q[5]));
                    if (c.forma() < 0 || c.forma() > 4096 || !Float.isFinite(c.x()) || !Float.isFinite(c.y()) || !Float.isFinite(c.nascer())
                            || Math.abs(c.x()) > 512.0f || Math.abs(c.y()) > 512.0f) {
                        return null;
                    }
                    d.lista.add(c);
                }
            }
            if (d.lista.size() > TETO_ESCADA) {
                return null;
            }
            return d;
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static boolean dadosNoMovel(IsoObject o, Dados d) {
        GoreObjetosTabela.Entrada e = entrada(o);
        GoreObjetosTabela t = tabela();
        if (e == null && d != null && t != null) {
            e = t.entrada(d.base);
        }
        return e != null && e.tipo() == GoreObjetosTabela.MOVEL && !(o instanceof IsoThumpable);
    }

    static KahluaTable modData(IsoObject o) {
        return o != null && o.hasModData() ? o.getModData() : null;
    }

    static String texto(IsoObject o) {
        KahluaTable t = modData(o);
        if (t == null) {
            return null;
        }
        if (t.rawget(CHAVE) instanceof String s) {
            return s;
        }
        if (t.rawget(DADOS_DO_MOVEL) instanceof KahluaTable m && m.rawget(CHAVE) instanceof String s) {
            return s;
        }
        return null;
    }

    static Dados ler(IsoObject o) {
        return interpretar(texto(o));
    }

    static void gravar(IsoObject o, Dados d) {
        boolean vazio = d == null || d.lista.isEmpty();
        KahluaTable t = modData(o);
        if (t != null) {
            t.rawset(CHAVE, null);
            if (t.rawget(DADOS_DO_MOVEL) instanceof KahluaTable m) {
                m.rawset(CHAVE, null);
            }
        }
        if (vazio) {
            return;
        }
        String s = escrever(d);
        if (dadosNoMovel(o, d)) {
            KahluaTable m = o.getModData().rawget(DADOS_DO_MOVEL) instanceof KahluaTable ja ? ja : LuaManager.platform.newTable();
            m.rawset(CHAVE, s);
            o.getModData().rawset(DADOS_DO_MOVEL, m);
        } else {
            o.getModData().rawset(CHAVE, s);
        }
    }

    static int teto(GoreObjetosTabela.Entrada e) {
        return e.tipo() == GoreObjetosTabela.ESCADA ? TETO_ESCADA : e.tipo() == GoreObjetosTabela.PORTA ? TETO_PORTA : TETO_MOVEL;
    }

    static boolean podeNoSegundo(long agoraMs, int quantos) {
        if (agoraMs - segundoMs >= 1000L) {
            segundoMs = agoraMs;
            noSegundo = 0;
        }
        if (noSegundo + quantos > TETO_POR_SEGUNDO) {
            recusadosPorSegundo++;
            return false;
        }
        noSegundo += quantos;
        return true;
    }

    static long chaveDoNivel(IsoGridSquare q) {
        return ((long) Math.floorDiv(q.getX(), 8) & 0xFFFFFFL) << 40 | ((long) Math.floorDiv(q.getY(), 8) & 0xFFFFFFL) << 16 | (q.getZ() + 64L & 0xFFFFL);
    }

    static int noNivel(IsoGridSquare q, long agoraMs) {
        long chave = chaveDoNivel(q);
        long[] conta = NIVEIS.get(chave);
        if (conta != null && agoraMs - conta[1] < CONTA_DO_NIVEL_MS) {
            return (int) conta[0];
        }
        int total = 0;
        IsoChunk chunk = q.getChunk();
        if (chunk != null) {
            for (int i = 0; i < 64; i++) {
                IsoGridSquare outro = chunk.getGridSquare(i % 8, i / 8, q.getZ());
                if (outro == null) {
                    continue;
                }
                for (int j = 0; j < outro.getObjects().size(); j++) {
                    Dados d = ler(outro.getObjects().get(j));
                    if (d != null) {
                        total += d.lista.size();
                    }
                }
            }
        }
        if (NIVEIS.size() > 256) {
            NIVEIS.clear();
        }
        NIVEIS.put(chave, new long[] {total, agoraMs});
        return total;
    }

    static int carimbar(IsoObject o, GoreObjetosTabela.Entrada e, List<Colocacao> novas, long agoraMs) {
        return carimbar(o, novas, agoraMs, teto(e), false);
    }

    static int carimbar(IsoObject o, List<Colocacao> novas, long agoraMs, int teto, boolean porGota) {
        if (novas.isEmpty() || o.getSquare() == null) {
            return 0;
        }
        if (!MANCHA_EM_PORTA && ehPorta(o)) {
            return 0;
        }
        Dados d = ler(o);
        boolean novo = d == null;
        if (novo) {
            d = new Dados();
            GoreObjetosTabela t = tabela();
            String original = t == null ? null : t.original(o.getSprite().getName());
            d.base = original == null ? o.getSprite().getName() : original;
            d.sobre = sobreposicao(o);
        }
        int nivel = noNivel(o.getSquare(), agoraMs);
        if (!cabeNoNivel(novo, nivel, novas.size())) {
            recusadosPorNivel++;
            return 0;
        }
        d.lista.addAll(novas);
        substituidos += porGota ? apararParede(d, teto) : aparar(d, teto);
        gravar(o, d);
        long[] conta = NIVEIS.get(chaveDoNivel(o.getSquare()));
        if (conta != null) {
            conta[0] += novas.size();
        }
        carimbos += novas.size();
        if (o.getSquare().isOutside()) {
            AO_AR_LIVRE.put(o, Boolean.TRUE);
        }
        if (GameServer.server) {
            synchronized (PARA_AVISAR) {
                PARA_AVISAR.put(o, Boolean.TRUE);
            }
        } else {
            refazer(o);
        }
        return novas.size();
    }

    static boolean cabeNoNivel(boolean novo, int noNivel, int novas) {
        return !novo || noNivel + novas <= TETO_POR_NIVEL;
    }

    static int aparar(Dados d, int teto) {
        int tirados = 0;
        while (d.lista.size() > teto) {
            int velha = 0;
            for (int i = 1; i < d.lista.size(); i++) {
                if (d.lista.get(i).nascer() < d.lista.get(velha).nascer()) {
                    velha = i;
                }
            }
            d.lista.remove(velha);
            tirados++;
        }
        return tirados;
    }

    static void usarSprites(IsoSprite[] s) {
        sprites = s;
        marcador = s == null || s.length == 0 ? null : s[0];
    }

    static int pendentes() {
        synchronized (PARA_AVISAR) {
            return PARA_AVISAR.size();
        }
    }

    static void marcarParaAvisar(IsoObject o) {
        synchronized (PARA_AVISAR) {
            PARA_AVISAR.put(o, Boolean.TRUE);
        }
    }

    static Colocacao remapear(Colocacao c, GoreObjetosTabela.Entrada antiga, GoreObjetosTabela.Entrada nova) {
        if (antiga == null || nova == null || antiga == nova || antiga.tipo() != GoreObjetosTabela.MOVEL || nova.tipo() != GoreObjetosTabela.MOVEL) {
            return c;
        }
        if (c.plano() == 'T') {
            float[] a = antiga.tampo();
            float[] n = nova.tampo();
            float rx = a[2] <= 0.0f ? 0.0f : (c.x() - a[0]) / a[2];
            float ry = a[3] <= 0.0f ? 0.0f : (c.y() - a[1]) / a[3];
            return new Colocacao(c.forma(), n[0] + rx * n[2], n[1] + ry * n[3], 'T', nova.altura(), c.nascer());
        }
        GoreObjetosTabela.Face de = c.plano() == 'S' ? antiga.faceS() : antiga.faceE();
        GoreObjetosTabela.Face para = c.plano() == 'S' ? nova.faceS() : nova.faceE();
        if (de == null || para == null) {
            return null;
        }
        float s = de.x1() == de.x0() ? 0.5f : (c.x() - de.x0()) / (de.x1() - de.x0());
        float x = para.x0() + s * (para.x1() - para.x0());
        float abaixo = c.y() - de.topo(c.x());
        return new Colocacao(c.forma(), x, para.topo(x) + Math.min(abaixo, Math.max(1.0f, para.altura() - 6.0f)), c.plano(), para.plano(), c.nascer());
    }

    static boolean autoridade() {
        return ligado && GoreChave.ligado() && GoreRede.autoridade();
    }

    static long semente(float x, float y, int z, int tipo, long extra) {
        long h = Float.floatToIntBits(x) * 0x9E3779B97F4A7C15L ^ Float.floatToIntBits(y) * 0xC2B2AE3D27D4EB4FL ^ (z + 31L) * 0x165667B19E3779F9L;
        h ^= (tipo + 7L) * 0xD6E8FEB86659FD93L ^ extra * 0x94D049BB133111EBL ^ carimbos * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 31;
        return h;
    }

    static boolean pousou(IsoGridSquare q, float x, float y, int z, int tipo, int espessura, boolean trilha) {
        try {
            if (!autoridade() || q == null || tabela() == null) {
                return false;
            }
            for (int i = 0; i < q.getObjects().size(); i++) {
                IsoObject o = q.getObjects().get(i);
                GoreObjetosTabela.Entrada e = entrada(o);
                if (e == null || o.getSpriteModel() != null && e.tipo() != GoreObjetosTabela.PORTA) {
                    continue;
                }
                if (e.tipo() == GoreObjetosTabela.ESCADA) {
                    return escada(q, o, e, x - q.getX(), y - q.getY(), tipo, espessura, trilha);
                }
                if (e.tipo() == GoreObjetosTabela.MOVEL) {
                    return movel(o, e, x - q.getX(), y - q.getY(), tipo, espessura);
                }
            }
            return false;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static float[] naTela(float fx, float fy, float alturaPx) {
        return new float[] {64.0f + (fx - fy) * 64.0f, 192.0f + (fx + fy) * 32.0f - alturaPx};
    }

    static int degrauMaisPerto(GoreObjetosTabela.Entrada e, float fx, float fy) {
        int melhor = -1;
        float distancia = Float.MAX_VALUE;
        for (int k = 0; k < e.degraus().length; k++) {
            GoreObjetosTabela.Degrau g = e.degraus()[k];
            float[] p = naTela(fx, fy, g.altura() * 192.0f);
            float px = Math.max(g.x0(), Math.min(g.x1(), p[0]));
            float d = Math.abs(p[1] - g.meio(px, e.orientacao())) + Math.abs(p[0] - px);
            if (d < distancia) {
                distancia = d;
                melhor = k;
            }
        }
        return melhor;
    }

    static float classeDaEspessura(float espessura) {
        return espessura >= 17.0f ? 16.0f : espessura >= 13.0f ? 12.0f : 8.0f;
    }

    static boolean escada(IsoGridSquare q, IsoObject o, GoreObjetosTabela.Entrada e, float fx, float fy, int tipo, int espessura, boolean trilha) {
        GoreObjetosTabela t = tabela();
        int k = degrauMaisPerto(e, fx, fy);
        if (k < 0) {
            return false;
        }
        long agoraMs = System.currentTimeMillis();
        GoreObjetosTabela.Degrau g = e.degraus()[k];
        float inc = g.inclinacao(e.orientacao());
        float[] p = naTela(fx, fy, g.altura() * 192.0f);
        long s = semente(fx, fy, q.getZ(), tipo, k);
        SplittableRandom r = new SplittableRandom(s);
        float banda = classeDaEspessura(g.espessura());
        String familia;
        float metade;
        boolean grande = tipo >= 16 || espessura >= 2;
        boolean media = tipo >= 8 || espessura >= 1;
        if (trilha) {
            familia = "DR";
            metade = 10.0f;
        } else if (grande) {
            familia = "DP";
            metade = r.nextInt(2) == 0 ? 13.0f : 19.0f;
        } else if (media) {
            familia = r.nextInt(3) == 0 ? "DQ" : "DP";
            metade = 8.0f;
        } else {
            familia = "DG";
            metade = 10.0f;
        }
        final float m = metade;
        GoreObjetosTabela.Forma f = t.escolher(familia, r.nextLong(), x -> x.inclinacao() == inc && ("DP".equals(x.familia()) ? x.parametro(1) <= banda
                && x.parametro(2) == m : !"DR".equals(x.familia()) || x.parametro(1) <= banda));
        if (f == null) {
            return false;
        }
        float margem = Math.min((g.x1() - g.x0()) * 0.45f, f.largura() * 0.5f + 2.0f);
        float px = Math.max(g.x0() + margem, Math.min(g.x1() - margem, p[0]));
        if (!podeNoSegundo(agoraMs, 1)) {
            return true;
        }
        float agora = agora();
        List<Colocacao> novas = new ArrayList<>();
        novas.add(new Colocacao(f.id(), px, g.meio(px, e.orientacao()), 'H', g.altura(), agora));
        int feitas = carimbar(o, e, novas, agoraMs);
        if (feitas > 0) {
            escadas++;
            if (!trilha && grande) {
                cascata(q, o, e, k, px, agora, r, agoraMs);
            }
        }
        return true;
    }

    static GoreObjetosTabela.Forma escorrido(float comprimento, long semente) {
        GoreObjetosTabela t = tabela();
        float alvo = comprimento >= 32.0f ? 32.0f : comprimento >= 22.0f ? 22.0f : comprimento >= 14.0f ? 14.0f : comprimento >= 8.0f ? 8.0f : 4.0f;
        return t.escolher("DE", semente, x -> x.parametro(0) == alvo);
    }

    static float queda(GoreObjetosTabela.Degrau g, GoreObjetosTabela.Degrau seguinte, float px, char orientacao) {
        float queda = g.espelho();
        if (seguinte != null && g.fechado() == 1) {
            queda = Math.max(queda, seguinte.topo() + (px - seguinte.cx()) * g.inclinacao(orientacao) - g.borda(px, orientacao));
        }
        return queda;
    }

    static boolean cabeNoDegrau(GoreObjetosTabela.Degrau d, float px) {
        return d != null && px >= d.x0() + 3.0f && px <= d.x1() - 3.0f;
    }

    static float xNaPecaDeBaixo(float px, char orientacao) {
        return px + (orientacao == 'N' ? 64.0f : -64.0f);
    }

    static float fluxo(GoreObjetosTabela.Entrada e, int degrau) {
        GoreObjetosTabela.Degrau[] d = e.degraus();
        if (degrau + 1 < d.length) {
            return d[degrau + 1].cx() - d[degrau].cx();
        }
        if (degrau > 0) {
            return d[degrau].cx() - d[degrau - 1].cx();
        }
        return e.orientacao() == 'N' ? -14.0f : 14.0f;
    }

    static char planoDoEspelho(char orientacao) {
        return orientacao == 'N' ? 'S' : 'E';
    }

    static void cascata(IsoGridSquare q, IsoObject o, GoreObjetosTabela.Entrada e, int k, float x, float agora, SplittableRandom r, long agoraMs) {
        GoreObjetosTabela t = tabela();
        IsoObject peca = o;
        GoreObjetosTabela.Entrada pe = e;
        IsoGridSquare quadrado = q;
        int degrau = k;
        float px = x;
        float volume = 1.0f;
        float nascer = agora + ESCORRE_PRIMEIRO;
        List<Colocacao> daPeca = new ArrayList<>();
        int passos = 0;
        while (passos < 8 && volume > 0.3f && peca != null) {
            GoreObjetosTabela.Degrau g = pe.degraus()[degrau];
            float inc = g.inclinacao(pe.orientacao());
            float borda = g.borda(px, pe.orientacao());
            GoreObjetosTabela.Degrau seguinte = degrau + 1 < pe.degraus().length ? pe.degraus()[degrau + 1] : null;
            float queda = queda(g, seguinte, px, pe.orientacao());
            if (queda >= 2.0f) {
                GoreObjetosTabela.Forma d = escorrido(queda, r.nextLong());
                if (d != null) {
                    daPeca.add(new Colocacao(d.id(), px, borda + 1.0f, planoDoEspelho(pe.orientacao()), g.plano(), nascer));
                }
            }
            if (cabeNoDegrau(seguinte, px)) {
                degrau++;
            } else {
                if (!daPeca.isEmpty()) {
                    carimbar(peca, pe, daPeca, agoraMs);
                    daPeca = new ArrayList<>();
                }
                IsoGridSquare abaixo = quadrado.getCell() == null ? null : quadrado.getCell().getGridSquare(quadrado.getX() + (pe.orientacao() == 'W' ? 1 : 0),
                        quadrado.getY() + (pe.orientacao() == 'N' ? 1 : 0), quadrado.getZ());
                peca = null;
                if (abaixo != null) {
                    for (int i = 0; i < abaixo.getObjects().size(); i++) {
                        GoreObjetosTabela.Entrada outra = entrada(abaixo.getObjects().get(i));
                        if (outra != null && outra.tipo() == GoreObjetosTabela.ESCADA && outra.orientacao() == pe.orientacao()) {
                            peca = abaixo.getObjects().get(i);
                            pe = outra;
                            quadrado = abaixo;
                            px = xNaPecaDeBaixo(px, pe.orientacao());
                            degrau = 0;
                            break;
                        }
                    }
                }
                if (peca == null) {
                    pocaAoPe(pe, quadrado, abaixo, seguinte == null, px, nascer, agora, r);
                    break;
                }
                if (!cabeNoDegrau(pe.degraus()[0], px)) {
                    break;
                }
            }
            GoreObjetosTabela.Degrau alvo = pe.degraus()[degrau];
            final float incAlvo = alvo.inclinacao(pe.orientacao());
            final float banda = classeDaEspessura(alvo.espessura());
            final float tam = volume > 0.7f ? 13.0f : 8.0f;
            GoreObjetosTabela.Forma poca = t.escolher("DP", r.nextLong(), f -> f.inclinacao() == incAlvo && f.parametro(1) <= banda && f.parametro(2) == tam);
            GoreObjetosTabela.Forma pingo = t.escolher("DQ", r.nextLong(), f -> f.inclinacao() == incAlvo);
            float traseira = alvo.topo() + (px - alvo.cx()) * incAlvo + Math.min(3.0f, alvo.espessura() * 0.25f);
            if (pingo != null) {
                daPeca.add(new Colocacao(pingo.id(), px, traseira, 'H', alvo.altura(), nascer));
            }
            px = Math.max(alvo.x0() + 6.0f, Math.min(alvo.x1() - 6.0f, px + fluxo(pe, degrau)));
            float py = alvo.meio(px, pe.orientacao());
            if (poca != null && r.nextInt(3) > 0) {
                daPeca.add(new Colocacao(poca.id(), px, py, 'H', alvo.altura(), nascer + ESCORRE_PASSO));
            }
            if (passos == 1) {
                nascer = agora + ESCORRE_SEGUNDO * 0.5f;
            } else {
                nascer += ESCORRE_PASSO + (passos >= 1 ? (ESCORRE_SEGUNDO * 0.5f) / 6.0f : 0.0f);
            }
            volume *= 0.82f + 0.06f * (float) r.nextDouble();
            passos++;
            agendados++;
        }
        if (peca != null && !daPeca.isEmpty()) {
            carimbar(peca, pe, daPeca, agoraMs);
        }
    }

    static boolean movel(IsoObject o, GoreObjetosTabela.Entrada e, float fx, float fy, int tipo, int espessura) {
        GoreObjetosTabela t = tabela();
        long agoraMs = System.currentTimeMillis();
        if (aberto(o, e)) {
            return true;
        }
        long s = semente(fx, fy, o.getSquare().getZ(), tipo, 3);
        SplittableRandom r = new SplittableRandom(s);
        boolean grande = tipo >= 16 || espessura >= 2;
        float[] tampo = e.tampo();
        float alturaPx = e.altura() * 192.0f;
        float[] p = naTela(fx, fy, alturaPx);
        List<Colocacao> novas = new ArrayList<>();
        GoreObjetosTabela.Forma f;
        if (grande || tipo >= 8) {
            float tamanho = grande ? (r.nextInt(2) == 0 ? 11.0f : 16.0f) : 7.0f;
            final float tm = Math.min(tamanho, tampo[2] * 0.8f);
            f = t.escolher("TP", r.nextLong(), x -> x.parametro(0) <= tm + 0.1f && x.parametro(0) >= Math.min(7.0f, tm));
        } else {
            f = t.escolher("TG", r.nextLong(), x -> true);
        }
        if (f == null) {
            return true;
        }
        float rx = Math.max(0.0f, tampo[2] - f.largura() * 0.5f);
        float ry = Math.max(0.0f, tampo[3] - f.altura() * 0.5f);
        float cx = Math.max(tampo[0] - rx, Math.min(tampo[0] + rx, p[0]));
        float cy = Math.max(tampo[1] - ry, Math.min(tampo[1] + ry, p[1]));
        if (!podeNoSegundo(agoraMs, 1)) {
            return true;
        }
        float agora = agora();
        novas.add(new Colocacao(f.id(), cx, cy, 'T', e.altura(), agora));
        if (grande) {
            GoreObjetosTabela.Face face = Math.abs(cx - (e.faceS() == null ? 1.0e9f : (e.faceS().x0() + e.faceS().x1()) * 0.5f))
                    <= Math.abs(cx - (e.faceE() == null ? 1.0e9f : (e.faceE().x0() + e.faceE().x1()) * 0.5f)) ? e.faceS() : e.faceE();
            if (face != null) {
                char plano = face == e.faceS() ? 'S' : 'E';
                final float inc = face.inclinacao() >= 0.0f ? 0.5f : -0.5f;
                GoreObjetosTabela.Forma fe = t.escolher("FE", r.nextLong(), x -> x.inclinacao() == inc);
                if (fe != null) {
                    float fxp = Math.max(face.x0() + 6.0f, Math.min(face.x1() - 6.0f, cx));
                    novas.add(new Colocacao(fe.id(), fxp, face.topo(fxp) + 1.0f, plano, face.plano(), agora + 2.0f / 60.0f));
                }
            }
        }
        if (carimbar(o, e, novas, agoraMs) > 0) {
            moveis++;
        }
        return true;
    }

    static void respingou(IsoCell celula, float ox, float oy, float[] ponto, float[] bate, int z, int tipo, int sorte) {
        try {
            if (!autoridade() || celula == null || tabela() == null || tipo < 4) {
                return;
            }
            float dx = ponto[0] - ox;
            float dy = ponto[1] - oy;
            float n = (float) Math.hypot(dx, dy);
            if (n < 0.05f) {
                return;
            }
            float ux = dx / n;
            float uy = dy / n;
            float ex = bate[0] + ux * 0.2f;
            float ey = bate[1] + uy * 0.2f;
            IsoGridSquare q = celula.getGridSquare((int) Math.floor(ex), (int) Math.floor(ey), z);
            IsoGridSquare de = celula.getGridSquare((int) Math.floor(bate[0] - ux * 0.05f), (int) Math.floor(bate[1] - uy * 0.05f), z);
            for (IsoGridSquare alvo : new IsoGridSquare[] {q, de}) {
                if (alvo == null) {
                    continue;
                }
                for (int i = 0; i < alvo.getObjects().size(); i++) {
                    IsoObject o = alvo.getObjects().get(i);
                    GoreObjetosTabela.Entrada e = entrada(o);
                    if (e == null) {
                        continue;
                    }
                    if (e.tipo() == GoreObjetosTabela.PORTA && o instanceof IsoDoor && (int) bate[2] == GoreManchas.BARRADO) {
                        porta(o, e, 0.2f + 0.6f * ((sorte & 0xFF) / 255.0f), 0.25f + 0.4f * (((sorte >>> 8) & 0xFF) / 255.0f), "PR", sorte);
                        return;
                    }
                    if (e.tipo() == GoreObjetosTabela.MOVEL && alvo == q && !aberto(o, e) && (uy < -0.3f && e.faceS() != null || ux < -0.3f && e.faceE() != null)) {
                        GoreObjetosTabela.Face face = uy < -0.3f && e.faceS() != null ? e.faceS() : e.faceE();
                        char plano = face == e.faceS() ? 'S' : 'E';
                        final float inc = face.inclinacao() >= 0.0f ? 0.5f : -0.5f;
                        GoreObjetosTabela.Forma f = tabela().escolher("FR", sorte, x -> x.inclinacao() == inc);
                        if (f != null && podeNoSegundo(System.currentTimeMillis(), 1)) {
                            float s = ((sorte >>> 4) & 0xFF) / 255.0f;
                            float x = face.x0() + 6.0f + s * Math.max(0.0f, face.x1() - face.x0() - 12.0f);
                            float y = face.topo(x) + Math.max(6.0f, Math.min(face.altura() - 8.0f, face.altura() * 0.4f));
                            List<Colocacao> novas = new ArrayList<>();
                            novas.add(new Colocacao(f.id(), x, y, plano, face.plano(), agora()));
                            if (carimbar(o, e, novas, System.currentTimeMillis()) > 0) {
                                moveis++;
                            }
                        }
                        return;
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float[] lugarDaMao(List<Colocacao> naFolha, long sorte) {
        int lugares = MAO_S.length * MAO_T.length;
        int primeiro = (int) Math.floorMod(sorte >>> 8, (long) lugares);
        for (int k = 0; k < lugares; k++) {
            int i = (primeiro + k) % lugares;
            float s = MAO_S[i % MAO_S.length];
            float t = MAO_T[i / MAO_S.length];
            boolean livre = true;
            for (int j = 0; naFolha != null && j < naFolha.size(); j++) {
                Colocacao c = naFolha.get(j);
                if (c.plano() == 'D' && Math.abs(c.x() - s) < MAO_PERTO_S && Math.abs(c.y() - t) < MAO_PERTO_T) {
                    livre = false;
                    break;
                }
            }
            if (livre) {
                return new float[] {s, t};
            }
        }
        return null;
    }

    static boolean porta(IsoObject o, GoreObjetosTabela.Entrada e, float s, float alturaNaFolha, String familia, long sorte) {
        long agoraMs = System.currentTimeMillis();
        final float inc = e.folha()[4] - e.folha()[1] >= 0.0f ? 0.5f : -0.5f;
        GoreObjetosTabela.Forma f = tabela().escolher(familia, sorte, x -> x.inclinacao() == inc);
        if (f == null || !podeNoSegundo(agoraMs, 1)) {
            return false;
        }
        List<Colocacao> novas = new ArrayList<>();
        novas.add(new Colocacao(f.id(), s, alturaNaFolha, 'D', 0.0f, agora()));
        if (carimbar(o, e, novas, agoraMs) > 0) {
            portas++;
            return true;
        }
        return false;
    }

    public static void portaSincronizada(Object porta) {
        try {
            if (porta instanceof IsoDoor d && texto(d) != null && GoreCorObjeto.portaMudou(d) && d.getSquare() != null && d.getSquare().getChunk() != null) {
                d.getSquare().getChunk().invalidateRenderChunkLevel(d.getSquare().getZ(), 1L);
                portasMexidas++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void mexeuNaPorta(Object porta, Object quem) {
        portaSincronizada(porta);
        try {
            if (!autoridade() || !(porta instanceof IsoDoor d) || !(quem instanceof zombie.characters.IsoPlayer c) || tabela() == null) {
                return;
            }
            GoreObjetosTabela.Entrada e = entrada(d);
            if (e == null || e.tipo() != GoreObjetosTabela.PORTA || c.getHumanVisual() == null) {
                return;
            }
            float mao = Math.max(c.getHumanVisual().getBlood(BloodBodyPartType.Hand_L), c.getHumanVisual().getBlood(BloodBodyPartType.Hand_R));
            if (mao < MAO_SUJA) {
                return;
            }
            long agoraMs = System.currentTimeMillis();
            Long antes = PORTAS.get(d);
            if (antes != null && agoraMs - antes < PORTA_ESPERA_MS) {
                return;
            }
            PORTAS.put(d, agoraMs);
            long sorte = semente(d.getX(), d.getY(), (int) d.getZ(), 99, agoraMs / 1000L);
            Dados jaTem = ler(d);
            float[] lugar = lugarDaMao(jaTem == null ? null : jaTem.lista, sorte);
            if (lugar != null && porta(d, e, lugar[0], lugar[1], "PM", sorte)) {
                maos++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static String sobreposicao(IsoObject o) {
        IsoSprite s = o.getOverlaySprite();
        int anexos = o.getAttachedAnimSprite() == null ? 0 : o.getAttachedAnimSprite().size();
        return (s == null || s.getName() == null ? "" : s.getName()) + (anexos == 0 ? "" : "+" + anexos);
    }

    static boolean aberto(IsoObject o, GoreObjetosTabela.Entrada base) {
        if (o == null || o.getSprite() == null || base == null || base.tipo() != GoreObjetosTabela.MOVEL || naTabela(o)) {
            return false;
        }
        abertos++;
        return true;
    }

    static IsoSprite[] sprites() {
        IsoSprite[] s = sprites;
        if (s != null) {
            return s;
        }
        GoreObjetosTabela t = tabela();
        if (t == null || IsoSpriteManager.instance == null) {
            return null;
        }
        synchronized (GoreObjetos.class) {
            if (sprites == null) {
                IsoSprite[] novos = new IsoSprite[t.formas.size()];
                for (int i = 0; i < novos.length; i++) {
                    IsoSprite sp = IsoSprite.CreateSprite(IsoSpriteManager.instance);
                    sp.LoadSingleTexture(t.formas.get(i).nome());
                    if (t.formas.get(i).deParede()) {
                        sp.tileSheetIndex = indiceDaFolha(t.formas.get(i));
                    }
                    novos[i] = comProfundidadeDoObjeto(sp);
                }
                marcador = novos.length > 0 ? novos[0] : null;
                sprites = novos;
            }
            return sprites;
        }
    }

    static IsoSprite comProfundidadeDoObjeto(IsoSprite sp) {
        sp.depthFlags |= 1;
        return sp;
    }

    static Colocacao colocacao(IsoWallBloodSplat s) {
        return s == null ? null : COLOCACOES.get(s);
    }

    static boolean doGore(IsoWallBloodSplat s) {
        return s != null && COLOCACOES.containsKey(s);
    }

    static void refazer(IsoObject o) {
        if (GameServer.server || o == null) {
            return;
        }
        IsoSprite[] s = sprites();
        if (s == null) {
            return;
        }
        Dados d = ler(o);
        if (o.wallBloodSplats != null) {
            Iterator<IsoWallBloodSplat> it = o.wallBloodSplats.iterator();
            while (it.hasNext()) {
                IsoWallBloodSplat m = it.next();
                if (COLOCACOES.remove(m) != null) {
                    it.remove();
                }
            }
        }
        if (d != null && !d.lista.isEmpty()) {
            if (o.wallBloodSplats == null) {
                o.wallBloodSplats = new ArrayList<>();
            }
            float agora = agora();
            GoreObjetosTabela t = tabela();
            GoreObjetosTabela.Entrada antiga = t == null ? null : t.entrada(d.base);
            GoreObjetosTabela.Entrada atual = entrada(o);
            for (Colocacao original : d.lista) {
                Colocacao c = remapear(original, antiga, atual);
                if (c == null || c.forma() < 0 || c.forma() >= s.length) {
                    continue;
                }
                if (t != null && !naFaceDoSprite(o, c, t.forma(c.forma()))) {
                    paredesForaDaFace++;
                    continue;
                }
                IsoWallBloodSplat m = new IsoWallBloodSplat(c.nascer(), s[c.forma()]);
                COLOCACOES.put(m, c);
                o.wallBloodSplats.add(m);
                if (c.nascer() > agora) {
                    agendar(c.nascer(), o.getSquare());
                }
            }
            if (o.getSquare() != null) {
                synchronized (FRESCOS) {
                    FRESCOS.put(chaveDoNivel(o.getSquare()), agora);
                }
            }
        }
        refeitos++;
        if (o.getSquare() != null && o.getSquare().getChunk() != null) {
            o.getSquare().getChunk().invalidateRenderChunkLevel(o.getSquare().getZ(), 1L);
            GoreObjetos3D.velho(o.getSquare().getChunk().wx, o.getSquare().getChunk().wy, o.getSquare().getZ());
        }
    }

    static void agendar(float hora, IsoGridSquare q) {
        if (q == null) {
            return;
        }
        synchronized (AGENDA) {
            if (AGENDA.size() >= AGENDA_MAXIMA) {
                return;
            }
            for (float[] ja : AGENDA) {
                if (ja[0] == hora && ja[1] == q.getX() && ja[2] == q.getY() && ja[3] == q.getZ()) {
                    return;
                }
            }
            float[] item = {hora, q.getX(), q.getY(), q.getZ()};
            int i = 0;
            while (i < AGENDA.size() && AGENDA.get(i)[0] <= hora) {
                i++;
            }
            AGENDA.add(i, item);
        }
    }

    public static void carregou(Object objeto) {
        try {
            if (!(objeto instanceof IsoObject o) || !ligado || !o.hasModData()) {
                return;
            }
            String s = texto(o);
            if (s == null) {
                return;
            }
            if (GameServer.server) {
                if (o.getSquare() != null && o.getSquare().isOutside()) {
                    AO_AR_LIVRE.put(o, Boolean.TRUE);
                }
                return;
            }
            PARA_REFAZER.add(o);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void limpou(Object quadrado, boolean soParede) {
        try {
            if (!(quadrado instanceof IsoGridSquare q)) {
                return;
            }
            for (int i = 0; i < q.getObjects().size(); i++) {
                IsoObject o = q.getObjects().get(i);
                if (texto(o) != null) {
                    gravar(o, null);
                    AO_AR_LIVRE.remove(o);
                    limpos++;
                    if (GameServer.server) {
                        marcarParaAvisar(o);
                    } else if (q.getChunk() != null) {
                        GoreObjetos3D.velho(q.getChunk().wx, q.getChunk().wy, q.getZ());
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    private static final ThreadLocal<ArrayList<IsoWallBloodSplat>> PARA_SALVAR = ThreadLocal.withInitial(ArrayList::new);

    public static ArrayList<IsoWallBloodSplat> paraSalvar(ArrayList<IsoWallBloodSplat> lista) {
        if (lista == null || COLOCACOES.isEmpty()) {
            return lista;
        }
        boolean tem = false;
        for (int i = 0; i < lista.size(); i++) {
            if (COLOCACOES.containsKey(lista.get(i))) {
                tem = true;
                break;
            }
        }
        if (!tem) {
            return lista;
        }
        ArrayList<IsoWallBloodSplat> filtrada = PARA_SALVAR.get();
        filtrada.clear();
        for (int i = 0; i < lista.size(); i++) {
            IsoWallBloodSplat s = lista.get(i);
            if (!COLOCACOES.containsKey(s)) {
                filtrada.add(s);
            }
        }
        filtradosNoSalvar++;
        return filtrada;
    }

    static void quadro() {
        if (!ligado || GameServer.server) {
            return;
        }
        try {
            int feitos = 0;
            IsoObject o;
            while (feitos < REFAZER_POR_QUADRO && (o = PARA_REFAZER.poll()) != null) {
                refazer(o);
                feitos++;
            }
            float agora = agora();
            if (!AGENDA.isEmpty()) {
                synchronized (AGENDA) {
                    while (!AGENDA.isEmpty() && AGENDA.get(0)[0] <= agora) {
                        float[] item = AGENDA.remove(0);
                        invalidar((int) item[1], (int) item[2], (int) item[3]);
                        nascidos++;
                    }
                }
            }
            if (agora - ultimaHoraDeRedesenho >= 1.0f && !FRESCOS.isEmpty()) {
                ultimaHoraDeRedesenho = agora;
                synchronized (FRESCOS) {
                    Iterator<Map.Entry<Long, Float>> it = FRESCOS.entrySet().iterator();
                    while (it.hasNext()) {
                        Map.Entry<Long, Float> n = it.next();
                        if (agora - n.getValue() > FRESCO_HORAS) {
                            it.remove();
                            continue;
                        }
                        long k = n.getKey();
                        invalidarChunk((int) (k >> 40), (int) (k >> 16 & 0xFFFFFFL), (int) (k & 0xFFFFL) - 64);
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void invalidar(int x, int y, int z) {
        IsoCell c = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        IsoGridSquare q = c == null ? null : c.getGridSquare(x, y, z);
        if (q != null && q.getChunk() != null) {
            q.getChunk().invalidateRenderChunkLevel(z, 1L);
            GoreObjetos3D.velho(q.getChunk().wx, q.getChunk().wy, z);
        }
    }

    static void invalidarChunk(int wx, int wy, int z) {
        IsoCell c = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        IsoChunk ch = c == null ? null : c.getChunk(wx, wy);
        if (ch != null) {
            ch.invalidateRenderChunkLevel(z, 1L);
        }
    }

    static void quadroServidor() {
        if (!ligado || !GoreRede.autoridade()) {
            return;
        }
        try {
            long agoraMs = System.currentTimeMillis();
            if (GameServer.server && agoraMs - janelaMs >= JANELA_MS) {
                janelaMs = agoraMs;
                List<IsoObject> lote;
                synchronized (PARA_AVISAR) {
                    if (PARA_AVISAR.isEmpty()) {
                        lote = null;
                    } else {
                        lote = new ArrayList<>(PARA_AVISAR.keySet());
                        PARA_AVISAR.clear();
                    }
                }
                if (lote != null) {
                    for (IsoObject o : lote) {
                        avisar(o);
                    }
                }
            }
            chuva();
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void avisar(IsoObject o) {
        IsoGridSquare q = o.getSquare();
        if (q == null) {
            return;
        }
        String s = texto(o);
        KahluaTable a = aviso(LuaManager.platform.newTable(), q.getX(), q.getY(), q.getZ(), q.getObjects().indexOf(o),
                o.getSprite() == null ? "" : o.getSprite().getName(), s == null ? "" : s);
        GoreRede.avisarPerto(q.getX(), q.getY(), AVISO, a);
        avisos++;
    }

    static KahluaTable aviso(KahluaTable a, int x, int y, int z, int i, String b, String d) {
        a.rawset("x", (double) x);
        a.rawset("y", (double) y);
        a.rawset("z", (double) z);
        a.rawset("i", (double) i);
        a.rawset("b", b);
        a.rawset("d", d);
        return a;
    }

    static String dadoDoAviso(KahluaTable a) {
        return a.rawget("d") instanceof String d && d.length() <= 4096 ? d : null;
    }

    static boolean doServidor(KahluaTable a) {
        try {
            if (!ligado) {
                return false;
            }
            Integer x = GoreRede.inteiro(a, "x", -1000000, 1000000);
            Integer y = GoreRede.inteiro(a, "y", -1000000, 1000000);
            Integer z = GoreRede.inteiro(a, "z", -32, 32);
            Integer i = GoreRede.inteiro(a, "i", 0, 512);
            String b = GoreRede.texto(a, "b", 96);
            String d = dadoDoAviso(a);
            if (x == null || y == null || z == null || i == null || b == null || d == null) {
                recusados++;
                return GoreRede.invalido("objetos_campo");
            }
            Dados dados = d.isEmpty() ? new Dados() : interpretar(d);
            if (dados == null) {
                recusados++;
                return GoreRede.invalido("objetos_dados");
            }
            IsoCell c = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            IsoGridSquare q = c == null ? null : c.getGridSquare(x, y, z);
            if (q == null || i >= q.getObjects().size()) {
                recusados++;
                return false;
            }
            IsoObject o = acharAlvo(q.getObjects(), i, b, dados);
            if (o == null) {
                recusados++;
                return GoreRede.invalido("objetos_identidade");
            }
            gravar(o, dados);
            refazer(o);
            recebidos++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static IsoObject acharAlvo(List<IsoObject> objetos, int i, String b, Dados chegando) {
        if (i >= 0 && i < objetos.size() && mesmoObjeto(objetos.get(i), b, chegando)) {
            return objetos.get(i);
        }
        for (int k = 0; k < objetos.size(); k++) {
            IsoObject outro = objetos.get(k);
            String nome = outro.getSprite() == null ? "" : outro.getSprite().getName();
            if (nome.equals(b) && (entrada(outro) != null || ler(outro) != null)) {
                return outro;
            }
        }
        for (int k = 0; k < objetos.size(); k++) {
            IsoObject outro = objetos.get(k);
            if ((ler(outro) != null || entrada(outro) != null) && mesmoObjeto(outro, b, chegando)) {
                return outro;
            }
        }
        return null;
    }

    static boolean mesmoObjeto(IsoObject o, String b, Dados chegando) {
        String atual = o.getSprite() == null ? "" : o.getSprite().getName();
        if (atual.equals(b)) {
            return true;
        }
        GoreObjetosTabela.Entrada e = entrada(o);
        if (e != null && e.tipo() == GoreObjetosTabela.PORTA) {
            return true;
        }
        if (!chegando.base.isEmpty() && chegando.base.equals(atual)) {
            return true;
        }
        Dados aqui = ler(o);
        return aqui != null && (chegando.lista.isEmpty() || aqui.base.equals(b) || aqui.base.equals(chegando.base));
    }

    static void chuva() {
        float agora = agora();
        if (ultimaChuva < 0.0f) {
            ultimaChuva = agora;
            return;
        }
        if (agora - ultimaChuva < PASSO_DA_CHUVA_HORAS) {
            return;
        }
        float passo = agora - ultimaChuva;
        ultimaChuva = agora;
        if (AO_AR_LIVRE.isEmpty()) {
            return;
        }
        zombie.iso.weather.ClimateManager clima = zombie.iso.weather.ClimateManager.getInstance();
        float intensidade = clima == null ? 0.0f : clima.getRainIntensity();
        if (intensidade < CHUVA_MINIMA) {
            return;
        }
        List<IsoObject> lista;
        synchronized (AO_AR_LIVRE) {
            lista = new ArrayList<>(AO_AR_LIVRE.keySet());
        }
        for (IsoObject o : lista) {
            Dados d = ler(o);
            if (d == null || o.getSquare() == null || !o.getSquare().isOutside()) {
                AO_AR_LIVRE.remove(o);
                continue;
            }
            d.chuva += CHUVA_HORAS_POR_HORA * intensidade * passo;
            int antes = d.lista.size();
            float chuvaFinal = d.chuva;
            d.lista.removeIf(c -> agora - c.nascer() + chuvaFinal >= LAVA_DESDE_HORAS);
            lavados += antes - d.lista.size();
            gravar(o, d);
            if (GameServer.server) {
                synchronized (PARA_AVISAR) {
                    PARA_AVISAR.put(o, Boolean.TRUE);
                }
            } else {
                refazer(o);
            }
        }
    }

    public static boolean pousouDaSonda(Object quadrado, Object x, Object y, Object tipo, Object espessura, Object trilha) {
        if (!(quadrado instanceof IsoGridSquare q) || !(x instanceof Double px) || !(y instanceof Double py) || !(tipo instanceof Double t)
                || !(espessura instanceof Double e)) {
            return false;
        }
        return pousou(q, px.floatValue(), py.floatValue(), q.getZ(), t.intValue(), e.intValue(), Boolean.TRUE.equals(trilha));
    }

    public static boolean paredeDaSonda(Object quadrado, Object norte, Object x, Object y, Object tipo, Object altura) {
        try {
            if (!(quadrado instanceof IsoGridSquare q) || !(x instanceof Double px) || !(y instanceof Double py) || !(tipo instanceof Double t)
                    || !(altura instanceof Double h) || !ligado || !GoreChave.ligado()) {
                return false;
            }
            float[] bate = {px.floatValue(), py.floatValue(), Boolean.TRUE.equals(norte) ? GoreManchas.PAREDE_NORTE : GoreManchas.PAREDE_OESTE, q.getX(), q.getY()};
            return naParede(q, bate, t.intValue(), h.floatValue(), (int) (semente(px.floatValue(), py.floatValue(), q.getZ(), t.intValue(), 57L) & 0x7FFFFFFFL));
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    public static String diagnostico(Object objeto) {
        if (!(objeto instanceof IsoObject o)) {
            return "-";
        }
        StringBuilder s = new StringBuilder();
        IsoSprite base = o.getSprite();
        boolean profundidade = base != null && base.depthTexture != null && !base.depthTexture.isEmpty();
        s.append("sprite=").append(base == null ? "-" : base.getName()).append(" tabela=").append(naTabela(o)).append(" entrada=")
                .append(entrada(o) == null ? "-" : String.valueOf(entrada(o).tipo())).append(" profundidade_do_objeto=").append(profundidade)
                .append(" agora=").append(agora());
        if (o.wallBloodSplats != null) {
            for (int i = 0; i < o.wallBloodSplats.size(); i++) {
                IsoWallBloodSplat m = o.wallBloodSplats.get(i);
                Colocacao c = colocacao(m);
                if (c == null) {
                    continue;
                }
                boolean textura = m.sprite != null && !m.sprite.hasNoTextures();
                s.append(" ;").append(c.forma()).append(':').append(c.plano()).append(":x=").append(c.x()).append(":y=").append(c.y()).append(":nasce=")
                        .append(c.nascer()).append(":escondida=").append(GoreCorObjeto.escondida(c, o)).append(":textura=").append(textura)
                        .append(":prof_flag=").append(m.sprite != null && (m.sprite.depthFlags & 1) != 0);
            }
        }
        return s.toString();
    }

    public static String daSonda(Object objeto) {
        if (!(objeto instanceof IsoObject o)) {
            return "-";
        }
        GoreObjetosTabela.Entrada e = entrada(o);
        Dados d = ler(o);
        int lista = 0;
        if (o.wallBloodSplats != null) {
            for (int i = 0; i < o.wallBloodSplats.size(); i++) {
                lista += doGore(o.wallBloodSplats.get(i)) ? 1 : 0;
            }
        }
        return (e == null ? "-" : String.valueOf(e.tipo())) + "|dado=" + (d == null ? 0 : d.lista.size()) + "|lista=" + lista + "|base="
                + (d == null ? "-" : d.base) + "|aberto=" + (e != null && d != null && aberto(o, e));
    }

    static float chuvaDe(IsoObject o) {
        Dados d = ler(o);
        return d == null ? 0.0f : d.chuva;
    }

    static IsoSprite marcador() {
        return marcador;
    }

    static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    static String contagem() {
        GoreObjetosTabela t = GoreObjetosTabela.tabela();
        return "objetos_carimbos=" + carimbos + " objetos_escadas=" + escadas + " objetos_moveis=" + moveis + " objetos_portas=" + portas
                + " objetos_maos=" + maos + " objetos_recusados_segundo=" + recusadosPorSegundo + " objetos_recusados_nivel=" + recusadosPorNivel
                + " objetos_substituidos=" + substituidos + " objetos_avisos=" + avisos + " objetos_recebidos=" + recebidos + " objetos_recusados=" + recusados
                + " objetos_refeitos=" + refeitos + " objetos_limpos=" + limpos + " objetos_agendados=" + agendados + " objetos_nascidos=" + nascidos
                + " objetos_lavados=" + lavados + " objetos_filtrados_ao_salvar=" + filtradosNoSalvar + " objetos_ao_ar_livre=" + AO_AR_LIVRE.size()
                + " objetos_agenda=" + AGENDA.size() + " objetos_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " objetos_ultima_falha=" + ultimaFalha)
                + " " + (t == null ? "objetos_tabela=" + (GoreObjetosTabela.falha().isEmpty() ? "nao_lida" : GoreObjetosTabela.falha()) : t.contagem())
                + " objetos_abertos=" + abertos + " objetos_portas_mexidas=" + portasMexidas + " objetos_paredes=" + paredes + " objetos_paredes_vistas="
                + paredesVistas + " objetos_paredes_face_escondida=" + paredesEscondidas + " objetos_paredes_moldura=" + paredesMolduras
                + " objetos_paredes_opcao_desligada=" + paredesDesligadas + " objetos_paredes_sem_vaga=" + paredesSemVaga + " objetos_paredes_fora_do_sprite=" + paredesForaDaFace + " objetos_paredes_ligada="
                + paredeLigada + " objetos_pocas_ao_pe=" + pocasAoPe + " " + GoreCorObjeto.contagem() + " " + GoreObjetos3D.contagem();
    }
}
