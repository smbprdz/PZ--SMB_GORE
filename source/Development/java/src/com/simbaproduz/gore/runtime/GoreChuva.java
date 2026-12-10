package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import zombie.GameTime;
import zombie.characters.IsoPlayer;
import zombie.core.utils.BoundedQueue;
import zombie.core.math.PZMath;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoChunkMap;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.weather.ClimateManager;
import zombie.network.GameServer;
import zombie.network.ServerMap;

public final class GoreChuva {
    static final float PASSO_HORAS = 5.0f / 60.0f;
    static final float HORAS_POR_HORA_DE_CHUVA = 16.0f;
    static final float LAVA_DESDE_HORAS = 72.0f;
    static final float LAVA_VARIA_HORAS = 48.0f;
    static final float LAVA_POR_HORA = 0.6f;
    static final float CHUVA_MINIMA = 0.05f;
    static final float DILUI_HORAS = 600.0f;
    static final float LAVA_RAPIDA_DESDE_HORAS = 480.0f;
    static final float LAVA_RAPIDA_HORAS = 12.0f;
    static final float MAXIMO_HORAS_POR_PASSO = 12.0f;
    static final int MAXIMO_DE_PASSOS = 144;
    static final float REFRESCAR_HORAS = 1.0f;
    static final float JOVEM_ATE_HORAS = GoreCorChao.HORAS[GoreCorChao.HORAS.length - 1];
    static final int NIVEIS_POR_PASSO = 64;
    static final int NIVEL_MINIMO = -32;
    static final int CHUNKS_POR_CHAMADA = 16;
    static final int NIVEIS_POR_CHAMADA = 8;
    private static double ultimaHora = -1.0;
    private static long ultimoPasso = Long.MIN_VALUE;
    private static double ultimoRefresco = -1.0;
    private static Lote lote;
    private static volatile long adiantados;
    private static volatile long passos;
    private static volatile long passosComChuva;
    private static volatile long envelhecidas;
    private static volatile long diluidas;
    private static volatile long lavadas;
    private static volatile long dentro;
    private static volatile long chunks;
    private static volatile long niveisRefeitos;
    private static volatile long niveisAdiados;
    private static volatile long maiorPassoUs;
    private static volatile float ultimaChuva;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreChuva() {
    }

    static String contagem() {
        return "chuva_passos=" + passos + " chuva_passos_com_chuva=" + passosComChuva + " chuva_intensidade=" + ultimaChuva
                + " chuva_envelhecidas=" + envelhecidas + " chuva_diluidas=" + diluidas + " chuva_lavadas=" + lavadas + " chuva_sob_teto=" + dentro + " chuva_chunks=" + chunks
                + " chuva_niveis_refeitos=" + niveisRefeitos + " chuva_niveis_adiados=" + niveisAdiados + " chuva_lotes_adiantados=" + adiantados
                + " chuva_maior_passo_us=" + maiorPassoUs
                + " chuva_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " chuva_ultima_falha=" + ultimaFalha);
    }

    static int celula(float local) {
        return Math.max(0, Math.min(255, PZMath.fastfloor(local / 8.0f * 255.0f + GoreCorChao.FOLGA_DA_CELULA)));
    }

    static int misturar(int a, int b, int c, long d) {
        int h = a * 0x27D4EB2D ^ b * 0x165667B1 ^ c * 0x61C88647 ^ (int) (d ^ (d >>> 32)) * 0x9E3779B9;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }

    static float sorte(float x, float y, int tipo, long canal) {
        return misturar(celula(x), celula(y), tipo, canal) / (float) Integer.MAX_VALUE;
    }

    static float limiar(float x, float y, int tipo) {
        return LAVA_DESDE_HORAS + LAVA_VARIA_HORAS * sorte(x, y, tipo, 0x51A7L);
    }

    static float envelhece(float chuva, float horas) {
        return chuva < CHUVA_MINIMA ? 0.0f : HORAS_POR_HORA_DE_CHUVA * chuva * horas;
    }

    static float chanceDeLavar(float chuva, int passosDados) {
        if (chuva < CHUVA_MINIMA || passosDados <= 0) {
            return 0.0f;
        }
        double umPasso = Math.min(1.0, LAVA_POR_HORA * chuva * PASSO_HORAS);
        return (float) (1.0 - Math.pow(1.0 - umPasso, passosDados));
    }

    static float dilui(float chuva) {
        return chuva < CHUVA_MINIMA ? 0.0f : DILUI_HORAS * chuva * chuva;
    }

    static float acelera(float idade) {
        return 1.0f + Math.max(0.0f, idade - LAVA_RAPIDA_DESDE_HORAS) / LAVA_RAPIDA_HORAS;
    }

    static boolean lava(float idade, float x, float y, int tipo, long passo, float chance) {
        return chance > 0.0f && idade >= limiar(x, y, tipo) && sorte(x, y, tipo, passo) < Math.min(1.0f, chance * acelera(idade));
    }

    interface Teto {
        boolean aberto(IsoFloorBloodSplat mancha);
    }

    static Teto doJogo(IsoChunk chunk) {
        return m -> {
            IsoGridSquare q = chunk.getGridSquare(PZMath.fastfloor(m.x), PZMath.fastfloor(m.y), PZMath.fastfloor(m.z));
            return q != null && q.isOutside();
        };
    }

    static long[] passar(BoundedQueue<IsoFloorBloodSplat> manchas, float agora, float horas, float chuva, int passosDados, long passo, Teto teto) {
        long mudou = 0L;
        long jovens = 0L;
        long secas = 0L;
        float soma = envelhece(chuva, horas);
        float diluir = dilui(chuva);
        float desde = agora - horas;
        float chance = chanceDeLavar(chuva, passosDados);
        for (int i = 0; i < manchas.size(); i++) {
            IsoFloorBloodSplat m = manchas.get(i);
            if (m == null || !GoreCorChao.doGore(m.z)) {
                continue;
            }
            int nivel = PZMath.fastfloor(m.z) - NIVEL_MINIMO;
            long bit = nivel >= 0 && nivel < 64 ? 1L << nivel : 0L;
            float idade = agora - m.worldAge;
            if (soma > 0.0f) {
                if (!teto.aberto(m)) {
                    dentro++;
                } else {
                    boolean nasceuNaChuva = diluir > 0.0f && m.worldAge > desde;
                    float mais = nasceuNaChuva ? soma + diluir : soma;
                    m.worldAge -= mais;
                    idade += mais;
                    envelhecidas++;
                    if (nasceuNaChuva) {
                        diluidas++;
                    }
                    mudou |= bit;
                    if (lava(idade, m.x, m.y, m.type, passo, chance)) {
                        manchas.remove(i);
                        i--;
                        lavadas++;
                        continue;
                    }
                }
            }
            if (GoreSangueArte.secou(idade, horas)) {
                secas |= bit;
            }
            if (idade < JOVEM_ATE_HORAS) {
                jovens |= bit;
            }
        }
        return new long[] {mudou, jovens, secas};
    }

    static List<IsoChunk> carregados() {
        List<IsoChunk> lista = new ArrayList<>();
        Map<IsoChunk, Boolean> vistos = new IdentityHashMap<>();
        if (GameServer.server) {
            ServerMap mapa = ServerMap.instance;
            if (mapa == null || mapa.loadedCells == null) {
                return lista;
            }
            for (int c = 0; c < mapa.loadedCells.size(); c++) {
                ServerMap.ServerCell celula = mapa.loadedCells.get(c);
                if (celula == null || !celula.isLoaded || celula.chunks == null) {
                    continue;
                }
                for (IsoChunk[] linha : celula.chunks) {
                    for (IsoChunk chunk : linha) {
                        if (chunk != null && !chunk.floorBloodSplats.isEmpty() && vistos.put(chunk, Boolean.TRUE) == null) {
                            lista.add(chunk);
                        }
                    }
                }
            }
            return lista;
        }
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return lista;
        }
        for (int j = 0; j < IsoPlayer.numPlayers && j < celula.chunkMap.length; j++) {
            IsoChunkMap mapa = celula.getChunkMap(j);
            if (mapa == null || mapa.ignore || IsoPlayer.players[j] == null) {
                continue;
            }
            for (int x = 0; x < IsoChunkMap.chunkGridWidth; x++) {
                for (int y = 0; y < IsoChunkMap.chunkGridWidth; y++) {
                    IsoChunk chunk = mapa.getChunk(x, y);
                    if (chunk != null && !chunk.floorBloodSplats.isEmpty() && vistos.put(chunk, Boolean.TRUE) == null) {
                        lista.add(chunk);
                    }
                }
            }
        }
        return lista;
    }

    static int refazer(IsoChunk chunk, long niveis, int vagas) {
        int feitos = 0;
        for (int n = 0; n < 64 && niveis != 0L; n++) {
            if ((niveis & (1L << n)) == 0L) {
                continue;
            }
            niveis &= ~(1L << n);
            if (feitos >= vagas) {
                niveisAdiados++;
                continue;
            }
            chunk.invalidateRenderChunkLevel(n + NIVEL_MINIMO, 1L);
            feitos++;
        }
        return feitos;
    }

    public static void tique() {
        if (!GoreChave.ligado()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        long comeco = System.nanoTime();
        try {
            GameTime tempo = GameTime.getInstance();
            if (tempo == null) {
                return;
            }
            double hora = tempo.getWorldAgeHours();
            GorePneu.escorrerChuva(hora);
            long passo = (long) Math.floor(hora / PASSO_HORAS);
            if (ultimaHora < 0.0 || hora < ultimaHora) {
                ultimaHora = hora;
                ultimoPasso = passo;
                ultimoRefresco = hora;
                return;
            }
            if (passo == ultimoPasso) {
                if (lote != null) {
                    processar(lote, CHUNKS_POR_CHAMADA);
                    if (lote.proximo >= lote.chunks.size()) {
                        lote = null;
                    }
                }
                return;
            }
            float horas = (float) Math.min(MAXIMO_HORAS_POR_PASSO, hora - ultimaHora);
            int dados = (int) Math.min(MAXIMO_DE_PASSOS, passo - ultimoPasso);
            ultimaHora = hora;
            ultimoPasso = passo;
            passos++;
            ClimateManager clima = ClimateManager.getInstance();
            float chuva = clima == null ? 0.0f : clima.getRainIntensity();
            ultimaChuva = chuva;
            boolean desenha = !GameServer.server && GoreJogo.chaoPorFbo();
            boolean refrescar = desenha && hora - ultimoRefresco >= REFRESCAR_HORAS;
            if (refrescar) {
                ultimoRefresco = hora;
            }
            boolean molha = chuva >= CHUVA_MINIMA && GoreManchas.ligado();
            if (chuva >= CHUVA_MINIMA) {
                GorePneu.lavarCarros(chuva, horas);
            }
            boolean secando = desenha && GoreSangueArte.ativa();
            if (!molha && !refrescar && !secando) {
                return;
            }
            if (molha) {
                passosComChuva++;
            }
            Lote novo = new Lote(carregados(), (float) hora, horas, molha ? chuva : 0.0f, dados, passo, desenha, refrescar);
            if (lote != null) {
                adiantados++;
                processar(lote, Integer.MAX_VALUE, Integer.MAX_VALUE);
            }
            lote = novo;
            processar(lote, CHUNKS_POR_CHAMADA);
            if (lote.proximo >= lote.chunks.size()) {
                lote = null;
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            long us = (System.nanoTime() - comeco) / 1000L;
            if (us > maiorPassoUs) {
                maiorPassoUs = us;
            }
            GoreTempo.terminar("chuva_tique", relogioDoGore);
        }
    }

    static final class Lote {
        final List<IsoChunk> chunks;
        final float hora;
        final float horas;
        final float chuva;
        final int dados;
        final long passo;
        final boolean desenha;
        final boolean refrescar;
        int proximo;
        int vagas = NIVEIS_POR_PASSO;

        Lote(List<IsoChunk> chunks, float hora, float horas, float chuva, int dados, long passo, boolean desenha, boolean refrescar) {
            this.chunks = chunks;
            this.hora = hora;
            this.horas = horas;
            this.chuva = chuva;
            this.dados = dados;
            this.passo = passo;
            this.desenha = desenha;
            this.refrescar = refrescar;
        }
    }

    static void processar(Lote l, int quantos) {
        processar(l, quantos, NIVEIS_POR_CHAMADA);
    }

    static void processar(Lote l, int quantos, int niveisAgora) {
        int feitos = 0;
        int refeitosAgora = 0;
        while (l.proximo < l.chunks.size() && feitos < quantos && refeitosAgora < niveisAgora) {
            IsoChunk chunk = l.chunks.get(l.proximo++);
            feitos++;
            if (chunk == null || chunk.floorBloodSplats.isEmpty()) {
                continue;
            }
            chunks++;
            long[] r = passar(chunk.floorBloodSplats, l.hora, l.horas, l.chuva, l.dados, l.passo, doJogo(chunk));
            if (l.desenha) {
                long secas = GoreSangueArte.ativa() ? r[2] : 0L;
                GoreSangueArte.contarSecas(Long.bitCount(secas));
                int refeitos = refazer(chunk, r[0] | (l.refrescar ? r[1] : 0L) | secas, Math.min(l.vagas, niveisAgora - refeitosAgora));
                l.vagas -= refeitos;
                refeitosAgora += refeitos;
                niveisRefeitos += refeitos;
            }
        }
    }

    static void zerarRelogio() {
        ultimaHora = -1.0;
        ultimoPasso = Long.MIN_VALUE;
        ultimoRefresco = -1.0;
        lote = null;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
