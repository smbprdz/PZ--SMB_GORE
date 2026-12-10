package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.network.GameClient;

public final class GoreTroca {
    static final long FOLGA_MS = 300L;
    static final long TETO_MS = 6000L;
    static final float FIM_DO_CLIPE = 0.999f;
    private static final Map<IsoZombie, long[]> SEGURADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Boolean> SOLTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> MARCADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> SOLTANDO = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Map<IsoZombie, Object> FOTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long seguradas;
    private static volatile long soltasNoFim;
    private static volatile long soltasNoTeto;
    private static volatile long soltasForaDaArea;
    private static volatile long esperaMaximaMs;
    private static volatile long seguradasSemFaixa;
    private static volatile long soltasNoChao;
    private static volatile long semFim;
    private static volatile long semFimPorTeto;
    private static volatile long semFimPelaFaixa;
    private static volatile long semFimForaDaArea;
    private static volatile long fotosPedidas;
    private static volatile long fotosProntas;
    private static volatile long fotosNoTeto;
    private static volatile java.lang.reflect.Field entradaDaFoto;
    private static volatile java.lang.reflect.Field prontaDaFoto;
    static final long FOTO_TETO_MS = 200L;
    static final long FOLGA_DO_TETO_MS = 1000L;

    private GoreTroca() {
    }

    static String contagem() {
        return "troca_seguradas=" + seguradas + " troca_soltas_no_fim=" + soltasNoFim + " troca_soltas_no_teto=" + soltasNoTeto
                + " troca_soltas_fora_da_area=" + soltasForaDaArea + " troca_espera_maxima_ms=" + esperaMaximaMs
                + " troca_seguradas_sem_faixa=" + seguradasSemFaixa + " troca_no_chao_sem_segurar=" + soltasNoChao + " troca_sem_fim=" + semFim
                + " troca_sem_fim_teto=" + semFimPorTeto + " troca_sem_fim_faixa_sumiu=" + semFimPelaFaixa + " troca_sem_fim_fora=" + semFimForaDaArea
                + " troca_foto_pedidas=" + fotosPedidas + " troca_foto_prontas=" + fotosProntas + " troca_foto_no_teto=" + fotosNoTeto;
    }

    static long prazo(long agora, float fracao, float duracao) {
        long falta = (long) (Math.max(0.0f, 1.0f - Math.max(0.0f, fracao)) * duracao * 2000.0f) + FOLGA_DO_TETO_MS;
        return agora + Math.min(TETO_MS, falta);
    }

    static String motivoSemFim(boolean fora, boolean faixaSumiu, boolean teto) {
        return fora ? "fora" : faixaSumiu ? "faixa_sumiu" : teto ? "teto" : "";
    }

    static boolean fotoPronta(Object foto) {
        try {
            if (foto == null) {
                return false;
            }
            java.lang.reflect.Field e = entradaDaFoto;
            if (e == null) {
                e = foto.getClass().getDeclaredField("entry");
                e.setAccessible(true);
                entradaDaFoto = e;
            }
            Object entrada = e.get(foto);
            if (entrada == null) {
                return false;
            }
            java.lang.reflect.Field p = prontaDaFoto;
            if (p == null) {
                p = entrada.getClass().getDeclaredField("ready");
                p.setAccessible(true);
                prontaDaFoto = p;
            }
            return p.getBoolean(entrada);
        } catch (Throwable erro) {
            return true;
        }
    }

    static boolean aindaSemFaixa(float fracao, long marcadaHaMs, float duracao) {
        return fracao < 0.0f && marcadaHaMs >= 0L && marcadaHaMs <= (long) (duracao * 1000.0f) + FOLGA_MS;
    }

    static boolean deveSegurar(boolean cliente, boolean soltando, boolean marcada, float fracao, boolean semFaixa) {
        return cliente && !soltando && marcada && (semFaixa || fracao >= 0.0f && fracao < FIM_DO_CLIPE);
    }

    static boolean deitadoSemClipe(float fracao, boolean deitado) {
        return fracao < 0.0f && deitado;
    }

    static boolean fimDaEspera(float fracao, boolean viuFaixa) {
        return fracao >= FIM_DO_CLIPE;
    }

    static Object pedirFoto(IsoZombie zumbi) {
        try {
            if (zombie.core.skinnedmodel.DeadBodyAtlas.instance == null) {
                return null;
            }
            fotosPedidas++;
            return zombie.core.skinnedmodel.DeadBodyAtlas.instance.getBodyTexture(zumbi);
        } catch (Throwable erro) {
            return null;
        }
    }

    static void marcou(IsoZombie zumbi) {
        if (zumbi != null) {
            MARCADAS.put(zumbi, System.currentTimeMillis());
        }
    }

    static long marcadaHa(IsoZombie zumbi, long agora) {
        Long quando = MARCADAS.get(zumbi);
        return quando == null ? -1L : agora - quando;
    }

    static void esquecer(IsoZombie zumbi) {
        SEGURADAS.remove(zumbi);
        SOLTAS.remove(zumbi);
        MARCADAS.remove(zumbi);
        FOTOS.remove(zumbi);
    }

    public static boolean segurar(Object personagem) {
        try {
            if (!(personagem instanceof IsoZombie zumbi) || !GoreChave.ligado()) {
                return false;
            }
            GoreCadaver.guardarDesenho(zumbi);
            if (SEGURADAS.containsKey(zumbi)) {
                return !SOLTANDO.get();
            }
            if (SOLTAS.containsKey(zumbi)) {
                return false;
            }
            GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
            if (clipe == null) {
                return false;
            }
            long agora = System.currentTimeMillis();
            float fracao = GoreTrajeto.tempoDoClipe(zumbi, clipe.nome());
            if (deitadoSemClipe(fracao, GoreDerruba.deitado(zumbi, null))) {
                soltasNoChao++;
                return false;
            }
            boolean semFaixa = aindaSemFaixa(fracao, marcadaHa(zumbi, agora), clipe.duracao());
            if (!deveSegurar(GameClient.client, SOLTANDO.get(), GoreQueda.marcada(zumbi), fracao, semFaixa)) {
                return false;
            }
            SEGURADAS.put(zumbi, new long[] {agora, prazo(agora, fracao, clipe.duracao()), fracao >= 0.0f ? 1L : 0L,
                (long) (Math.max(0.0f, fracao) * 1000.0f), 0L});
            seguradas++;
            if (semFaixa) {
                seguradasSemFaixa++;
            }
            return true;
        } catch (Throwable erro) {
            return false;
        }
    }

    static void tique() {
        if (!GameClient.client || SEGURADAS.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        List<IsoZombie> soltar = new ArrayList<>();
        synchronized (SEGURADAS) {
            for (Map.Entry<IsoZombie, long[]> e : SEGURADAS.entrySet()) {
                IsoZombie zumbi = e.getKey();
                if (zumbi == null) {
                    continue;
                }
                long[] v = e.getValue();
                GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
                float fracao = clipe == null ? -1.0f : GoreTrajeto.tempoDoClipe(zumbi, clipe.nome());
                boolean fora = zumbi.getCurrentSquare() == null;
                if (fracao >= 0.0f) {
                    v[2] = 1L;
                    v[3] = Math.max(v[3], (long) (fracao * 1000.0f));
                }
                boolean fim = fracao >= FIM_DO_CLIPE;
                boolean faixaSumiu = clipe == null || fracao < 0.0f && v[2] == 1L;
                boolean teto = agora >= v[1];
                if (fim && v[4] == 0L) {
                    v[4] = agora;
                    FOTOS.put(zumbi, pedirFoto(zumbi));
                }
                boolean fotoFeita = fim && (fotoPronta(FOTOS.get(zumbi)) || agora - v[4] >= FOTO_TETO_MS);
                String motivo = fim ? "" : motivoSemFim(fora, faixaSumiu, teto);
                if (fotoFeita || !motivo.isEmpty()) {
                    if (fotoFeita) {
                        soltasNoFim++;
                        if (fotoPronta(FOTOS.get(zumbi))) {
                            fotosProntas++;
                        } else {
                            fotosNoTeto++;
                        }
                    } else {
                        semFim++;
                        if (fora) {
                            soltasForaDaArea++;
                            semFimForaDaArea++;
                        } else if (faixaSumiu) {
                            semFimPelaFaixa++;
                        } else {
                            soltasNoTeto++;
                            semFimPorTeto++;
                        }
                        GoreRegistro.anotar("cli_troca_sem_fim", "z=" + zumbi.getOnlineID() + "|motivo=" + motivo + "|fracao_max="
                                + GoreRegistro.num(v[3] / 1000.0f) + "|esperou_ms=" + (agora - v[0]) + "|clipe=" + (clipe == null ? "-" : clipe.nome()));
                    }
                    FOTOS.remove(zumbi);
                    esperaMaximaMs = Math.max(esperaMaximaMs, agora - v[0]);
                    soltar.add(zumbi);
                }
            }
            for (IsoZombie zumbi : soltar) {
                SEGURADAS.remove(zumbi);
                SOLTAS.put(zumbi, Boolean.TRUE);
            }
        }
        for (IsoZombie zumbi : soltar) {
            SOLTANDO.set(Boolean.TRUE);
            try {
                zumbi.getNetworkCharacterAI().onDied();
            } catch (Throwable erro) {
                GoreRegistro.anotar("cli_troca_falha", "z=" + zumbi.getOnlineID() + "|erro=" + erro.getClass().getSimpleName());
            } finally {
                SOLTANDO.set(Boolean.FALSE);
            }
        }
    }
}
