package com.simbaproduz.gore.runtime;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.characters.IsoZombie;
import zombie.network.GameServer;

public final class GoreQuedaMeio {
    static final String FAMILIA = GoreSequencia.FAMILIA_QUEDA_MEIO;
    static final String PREFIXO = FAMILIA + "_";
    static final String SUFIXO = "_brucos";
    static final String GOLPE = "cintura";
    static final String CHAVE_DO_SACO = "meio|";
    static final long VALIDADE_MS = 3000L;
    static final Set<String> ESTADOS = Set.of(GoreSequencia.SITUACAO_PARADO, GoreSequencia.ANDANDO, GoreSequencia.SITUACAO_AVANCO,
            GoreSequencia.SITUACAO_CORRENDO);
    private static final Map<IsoZombie, Pendente> PENDENTES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> ANUNCIADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long decididas;
    private static volatile long semGolpe;
    private static volatile long deitados;
    private static volatile long semEstado;
    private static volatile long semCasa;
    private static volatile long semEspaco;
    private static volatile long tiradas;
    private static volatile long vencidas;
    private static volatile long anunciadas;
    private static volatile long caidas;
    private static volatile long falhas;

    private GoreQuedaMeio() {
    }

    record Pendente(GoreSequencia.Decisao decisao, long quando) {
    }

    static String contagem() {
        return "meio_decididas=" + decididas + " meio_sem_golpe=" + semGolpe + " meio_deitado=" + deitados + " meio_sem_estado=" + semEstado
                + " meio_sem_casa=" + semCasa + " meio_sem_espaco=" + semEspaco + " meio_tiradas=" + tiradas + " meio_vencidas=" + vencidas
                + " meio_anunciadas=" + anunciadas + " meio_caidas=" + caidas + " meio_falhas=" + falhas;
    }

    static boolean ehDaFamilia(String casa) {
        return casa != null && casa.startsWith(PREFIXO);
    }

    static String estadoDaCasa(String estado) {
        if (GoreSequencia.SITUACAO_ATACANDO.equals(estado)) {
            return GoreSequencia.SITUACAO_PARADO;
        }
        return estado != null && ESTADOS.contains(estado) ? estado : null;
    }

    static String casa(String estado, GoreGolpe.Lado lado) {
        String daCasa = estadoDaCasa(estado);
        return daCasa == null || lado == null ? null : PREFIXO + daCasa + "_" + lado.name().toLowerCase(Locale.ROOT) + SUFIXO;
    }

    static String casaDoGolpe(String situacao, GoreGolpe.Golpe golpe) {
        return golpe == null ? null : casa(GoreSequencia.estadoDoGolpe(situacao, golpe, false), GoreGolpe.lado(golpe));
    }

    static String estadoDoCorte(IsoZombie zumbi, GoreEvento.Aberto aberto) {
        GoreGolpe.Golpe golpe = aberto == null ? null : aberto.golpe;
        String situacao = GoreSequencia.situacaoNoGolpe(zumbi, Set.of(), aberto == null ? null : aberto.passo).estado();
        return estadoDaCasa(golpe == null ? situacao : GoreSequencia.estadoDoGolpe(situacao, golpe, false));
    }

    static char ladoDaPerna(GoreGolpe.Golpe golpe) {
        GoreGolpe.Lado lado = golpe == null ? null : GoreGolpe.lado(golpe);
        return lado == GoreGolpe.Lado.ESQUERDA ? 'e' : lado == GoreGolpe.Lado.DIREITA ? 'd' : ' ';
    }

    private static final ThreadLocal<IsoZombie> EM_PE_NO_GOLPE = new ThreadLocal<>();

    static void emPeNoGolpe(IsoZombie zumbi) {
        if (zumbi == null) {
            EM_PE_NO_GOLPE.remove();
        } else {
            EM_PE_NO_GOLPE.set(zumbi);
        }
    }

    static boolean dePe(boolean noChao, boolean rastejando, boolean derrubado, String sinal) {
        return !noChao && !rastejando && !derrubado && (sinal == null || sinal.isEmpty());
    }

    static int[] daCasa(GoreQuedas.Indice indice, String casa) {
        if (indice == null || casa == null) {
            return new int[0];
        }
        List<GoreQuedas.Clipe> todas = indice.todas();
        int[] ids = new int[todas.size()];
        int n = 0;
        for (int i = 0; i < todas.size(); i++) {
            GoreQuedas.Clipe c = todas.get(i);
            if (casa.equals(c.casa()) && c.seq() != null && FAMILIA.equals(c.seq().familia())) {
                ids[n++] = i;
            }
        }
        return Arrays.copyOf(ids, n);
    }

    static GoreSequencia.Decisao decisao(String casa, GoreQuedas.Escolha escolha) {
        return escolha == null ? null : new GoreSequencia.Decisao(casa, escolha, GoreSequencia.CHAVE, GOLPE);
    }

    static GoreSequencia.Decisao escolherNoMundo(GoreCaminho.Mundo mundo, GoreQuedas.Indice indice, String casa, long semente, float x, float y,
                                                 int z, float angulo) {
        int[] ids = daCasa(indice, casa);
        return ids.length == 0 ? null : decisao(casa, GoreQuedas.escolherNoMundo(mundo, indice, ids, CHAVE_DO_SACO + casa, semente, x, y, z,
                angulo, false));
    }

    static GoreSequencia.Decisao decidir(IsoZombie zumbi, long semente) {
        try {
            if (!GoreRede.autoridade() || zumbi == null || zumbi.isDead()) {
                return null;
            }
            GoreEvento.Aberto aberto = GoreEvento.aberto(zumbi);
            GoreGolpe.Golpe golpe = aberto == null ? null : aberto.golpe;
            if (golpe == null) {
                semGolpe++;
                return null;
            }
            if (!dePe(zumbi.isOnFloor(), zumbi.isCrawling(), zumbi.isKnockedDown() && EM_PE_NO_GOLPE.get() != zumbi,
                    GoreDerruba.sinalSemQueda(zumbi, golpe.reacao()))) {
                deitados++;
                return null;
            }
            String casa = casa(estadoDoCorte(zumbi, aberto), GoreGolpe.lado(golpe));
            if (casa == null) {
                semEstado++;
                return null;
            }
            GoreQuedas.Indice indice = GoreQuedas.indice();
            int[] ids = daCasa(indice, casa);
            if (ids.length == 0) {
                semCasa++;
                return null;
            }
            GoreSequencia.Decisao d = decisao(casa, GoreQuedas.escolherEntre(zumbi, indice, ids, CHAVE_DO_SACO + casa, semente));
            if (d == null) {
                semEspaco++;
                return null;
            }
            PENDENTES.put(zumbi, new Pendente(d, System.currentTimeMillis()));
            decididas++;
            return d;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static GoreSequencia.Decisao tirar(IsoZombie zumbi) {
        Pendente p = zumbi == null || PENDENTES.isEmpty() ? null : PENDENTES.remove(zumbi);
        if (p == null) {
            return null;
        }
        if (zumbi.isDead() || System.currentTimeMillis() - p.quando() > VALIDADE_MS) {
            vencidas++;
            return null;
        }
        tiradas++;
        return p.decisao();
    }

    static void anunciar(KahluaTable evento) {
        try {
            if (GameServer.server || evento == null || Boolean.TRUE.equals(evento.rawget("letal")) || !(evento.rawget("q") instanceof String q)
                    || !ehDaFamilia(q)) {
                return;
            }
            IsoZombie zumbi = GoreRede.zumbi(evento);
            if (zumbi != null) {
                ANUNCIADAS.put(zumbi, System.currentTimeMillis());
                anunciadas++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static boolean vem(IsoZombie zumbi) {
        if (zumbi == null) {
            return false;
        }
        Pendente p = PENDENTES.isEmpty() ? null : PENDENTES.get(zumbi);
        Long anunciada = ANUNCIADAS.isEmpty() ? null : ANUNCIADAS.get(zumbi);
        return vem(p == null ? -1L : p.quando(), anunciada == null ? -1L : anunciada, ehDaFamilia(GoreDerruba.casaEmCurso(zumbi)),
                System.currentTimeMillis());
    }

    static boolean vem(long pendenteDesde, long anunciadaDesde, boolean emCurso, long agora) {
        return emCurso || pendenteDesde >= 0L && agora - pendenteDesde <= VALIDADE_MS
                || anunciadaDesde >= 0L && agora - anunciadaDesde <= VALIDADE_MS;
    }

    static boolean podeCair(boolean servidor, boolean remoto, boolean morto, boolean noChao, boolean rastejando) {
        return !servidor && !remoto && !morto && !noChao && !rastejando;
    }

    static boolean cair(IsoZombie zumbi) {
        if (zumbi == null || !podeCair(GameServer.server, GoreRede.remoto(zumbi), zumbi.isDead(), zumbi.isOnFloor(), zumbi.isCrawling())) {
            return false;
        }
        zumbi.setKnockedDown(true);
        caidas++;
        return true;
    }
}
