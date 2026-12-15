package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.iso.objects.ShadowParams;
import zombie.network.GameClient;

final class GoreRegistro {
    static final int TETO = 4096;
    static final int POR_VEZ = 40;
    static final int RAIO = 18;
    static final double LIMITE_MANUAL = 1.0e9;
    static final long IDADE_DA_SOMBRA_MS = 1500L;
    static final int AVISOS_NO_CONSOLE = 12;
    static final int TAMANHO_DO_MOTIVO = 240;
    private static final Set<String> AVISADOS = ConcurrentHashMap.newKeySet();
    private static final Set<String> JANELAS = ConcurrentHashMap.newKeySet();
    private static final ArrayDeque<String> JANELAS_NA_FILA = new ArrayDeque<>();
    private static final ArrayDeque<String> LINHAS = new ArrayDeque<>();
    private static final Map<Object, int[]> OSSOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, Long> VISTOS = new WeakHashMap<>();
    private static volatile boolean ligado;
    private static volatile long descartadas;
    private static volatile Field campoDaEntrada;
    private static volatile Field campoPronto;

    private GoreRegistro() {
    }

    static boolean ligado() {
        return ligado;
    }

    static boolean avisarUmaVez(String chave, String linha) {
        if (AVISADOS.size() >= AVISOS_NO_CONSOLE || !AVISADOS.add(chave)) {
            return false;
        }
        System.out.println("[SMB GORE] " + linha);
        return true;
    }

    static void janela(String chave) {
        if (chave != null && JANELAS.add(chave)) {
            synchronized (JANELAS_NA_FILA) {
                JANELAS_NA_FILA.addLast(chave);
            }
        }
    }

    static String proximaJanela() {
        synchronized (JANELAS_NA_FILA) {
            return JANELAS_NA_FILA.pollFirst();
        }
    }

    static String curto(String texto) {
        String s = String.valueOf(texto).replace('\r', ' ').replace('\n', ' ').replaceAll(" +", " ").trim();
        return s.length() <= TAMANHO_DO_MOTIVO ? s : s.substring(0, TAMANHO_DO_MOTIVO) + "...";
    }

    static String motivo(Throwable erro) {
        return erro.getClass().getSimpleName() + ": " + curto(erro.getMessage());
    }

    static void ligar(boolean valor) {
        ligado = valor;
    }

    static String pos(float x, float y) {
        StringBuilder s = new StringBuilder(24);
        duas(s, x);
        s.append(',');
        duas(s, y);
        return s.toString();
    }

    static String num(float v) {
        StringBuilder s = new StringBuilder(12);
        duas(s, v);
        return s.toString();
    }

    static void duas(StringBuilder s, float v) {
        double a = Math.abs((double) v);
        if (!(a < LIMITE_MANUAL)) {
            s.append(String.format(Locale.ROOT, "%.2f", v));
            return;
        }
        double escala = a * 100.0;
        double piso = Math.floor(escala);
        long centavos = (long) piso;
        if (escala - piso >= 0.5) {
            centavos++;
        }
        if (Float.floatToRawIntBits(v) < 0) {
            s.append('-');
        }
        s.append(centavos / 100).append('.');
        long fracao = centavos % 100;
        if (fracao < 10) {
            s.append('0');
        }
        s.append(fracao);
    }

    static void anotar(String tipo, String corpo) {
        if (!ligado) {
            return;
        }
        synchronized (LINHAS) {
            if (LINHAS.size() >= TETO) {
                LINHAS.pollFirst();
                descartadas++;
            }
            LINHAS.addLast(tipo + "|t=" + System.currentTimeMillis() + "|" + corpo);
        }
    }

    static void queda(String tipo, IsoZombie zumbi, String casa, int indice, float dx, float dy, String extra) {
        if (!ligado || zumbi == null) {
            return;
        }
        GoreQuedas.Clipe clipe = casa == null ? null : GoreQuedas.clipe(casa, indice);
        anotar(tipo, "z=" + zumbi.getOnlineID() + "|casa=" + casa + "|clipe=" + (clipe == null ? "-" : clipe.nome()) + "|em="
                + pos(zumbi.getX(), zumbi.getY()) + "|destino=" + pos(dx, dy) + "|ate_destino="
                + num((float) Math.hypot(dx - zumbi.getX(), dy - zumbi.getY())) + "|roupas=" + (zumbi.getItemVisuals() == null ? -1
                : zumbi.getItemVisuals().size()) + "|outfit=" + zumbi.getOutfitName() + (extra == null ? "" : "|" + extra));
    }

    static void queda(String tipo, IsoZombie zumbi, float dx, float dy, String extra) {
        if (!ligado || zumbi == null) {
            return;
        }
        String indice = GoreGolpe.clipeDaQueda(zumbi);
        int clipe;
        try {
            clipe = indice.isEmpty() ? -1 : Integer.parseInt(indice);
        } catch (NumberFormatException erro) {
            clipe = -1;
        }
        queda(tipo, zumbi, GoreGolpe.casaDaQueda(zumbi), clipe, dx, dy, extra);
    }

    static int[] ossosDe(Object dono) {
        return dono == null ? null : OSSOS.get(dono);
    }

    static void ossos(Object dono, int fechados, int total) {
        if (ligado && dono != null) {
            OSSOS.put(dono, new int[] {fechados, total});
        }
    }

    static String esvaziar(boolean ligar) {
        ligado = ligar;
        if (ligar && GameClient.client) {
            varrerSombras(System.currentTimeMillis());
        }
        StringBuilder s = new StringBuilder();
        synchronized (LINHAS) {
            if (descartadas > 0) {
                s.append("registro_descartadas|t=").append(System.currentTimeMillis()).append("|n=").append(descartadas);
                descartadas = 0;
            }
            for (int i = 0; i < POR_VEZ && !LINHAS.isEmpty(); i++) {
                if (!s.isEmpty()) {
                    s.append('\n');
                }
                s.append(LINHAS.pollFirst());
            }
        }
        return s.toString();
    }

    static void varrerSombras(long agora) {
        IsoPlayer jogador = IsoPlayer.getInstance();
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (jogador == null || celula == null) {
            return;
        }
        int cx = (int) Math.floor(jogador.getX());
        int cy = (int) Math.floor(jogador.getY());
        int cz = (int) Math.floor(jogador.getZ());
        for (int x = cx - RAIO; x <= cx + RAIO; x++) {
            for (int y = cy - RAIO; y <= cy + RAIO; y++) {
                IsoGridSquare casa = celula.getGridSquare(x, y, cz);
                if (casa == null) {
                    continue;
                }
                for (int i = 0; i < casa.getStaticMovingObjects().size(); i++) {
                    if (casa.getStaticMovingObjects().get(i) instanceof IsoDeadBody cadaver) {
                        olhar(cadaver, agora);
                    }
                }
            }
        }
    }

    private static void olhar(IsoDeadBody cadaver, long agora) {
        Long visto = VISTOS.get(cadaver);
        if (visto == null) {
            VISTOS.put(cadaver, agora);
            return;
        }
        if (visto < 0L || agora - visto < IDADE_DA_SOMBRA_MS) {
            return;
        }
        VISTOS.put(cadaver, -1L);
        anotar("cli_sombra", sombra(cadaver));
    }

    static String sombra(IsoDeadBody cadaver) {
        DeadBodyAtlas.BodyTexture atlas = cadaver.getAtlasTexture();
        ShadowParams doAtlas = atlas == null || pronto(atlas) == null ? null : atlas.getShadowParams();
        ShadowParams propria = cadaver.getShadowParams();
        int[] ossos = OSSOS.get(cadaver);
        return "id=" + cadaver.getObjectID().getObjectID() + "|c=" + cadaver.getCharacterOnlineID() + "|parte=" + GoreParte.ehParte(cadaver)
                + "|marcas=" + marcas(cadaver) + "|em=" + pos(cadaver.getX(), cadaver.getY()) + "|atlas=" + (atlas != null)
                + "|textura=" + (atlas != null && atlas.getTexture() != null) + "|pronto=" + (atlas == null ? "-" : pronto(atlas))
                + "|sombra_atlas=" + (doAtlas == null ? "-" : num(doAtlas.w) + "/" + num(doAtlas.fm) + "/" + num(doAtlas.bm))
                + "|sombra_propria=" + (propria == null ? "-" : num(propria.w) + "/" + num(propria.fm) + "/" + num(propria.bm))
                + "|ossos=" + (ossos == null ? "-" : ossos[0] + "/" + ossos[1]) + "|desenha=" + cadaver.getDoRender() + "|alfa="
                + num(cadaver.getAlpha(0)) + "|roupas=" + GoreCadaver.pecas(cadaver);
    }

    static String marcas(IsoDeadBody cadaver) {
        StringBuilder s = new StringBuilder();
        ItemVisuals corpo = cadaver.getHumanVisual() == null ? null : cadaver.getHumanVisual().getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            if (nome != null && nome.startsWith("SMBGORE_")) {
                s.append(s.isEmpty() ? "" : "+").append(nome.substring("SMBGORE_".length()));
            }
        }
        return s.isEmpty() ? "-" : s.toString();
    }

    static Boolean pronto(DeadBodyAtlas.BodyTexture atlas) {
        try {
            if (campoDaEntrada == null) {
                Field f = DeadBodyAtlas.BodyTexture.class.getDeclaredField("entry");
                f.setAccessible(true);
                campoDaEntrada = f;
            }
            Object entrada = campoDaEntrada.get(atlas);
            if (entrada == null) {
                return null;
            }
            if (campoPronto == null) {
                Field f = entrada.getClass().getDeclaredField("ready");
                f.setAccessible(true);
                campoPronto = f;
            }
            return campoPronto.getBoolean(entrada);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return null;
        }
    }

    static void zerar() {
        synchronized (LINHAS) {
            LINHAS.clear();
        }
        OSSOS.clear();
        VISTOS.clear();
        descartadas = 0;
        ligado = false;
    }
}
