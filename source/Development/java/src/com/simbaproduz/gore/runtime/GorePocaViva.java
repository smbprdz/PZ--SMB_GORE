package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.iso.objects.IsoDeadBody;

public final class GorePocaViva {
    static final long PASSO_MS = 500L;
    static final float NUCLEO = 0.35f;
    static final float NUCLEO_AO_LARGAR = 0.2f;
    static final long MINIMO_MS = 9000L;
    static final long MINIMO_NO_JOGO_MS = 26000L;
    static final float SAIU_DO_LUGAR = 0.35f;
    static final float PERTO_DA_FERIDA = GoreManchas.ALCANCE_DA_POCA + 0.5f;
    static final long LEMBRAR_SANGRIA_MS = 600000L;
    static final int VIVAS_MAXIMAS = 96;
    private static final Map<IsoDeadBody, Poca> VIVAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, long[]> SANGRIA = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long ultimoPassoMs;
    private static volatile long comecadas;
    private static volatile long feridasJuntas;
    private static volatile long plantadas;
    private static volatile long estancadas;
    private static volatile long saiuDoLugar;
    private static volatile long reancoradas;
    private static volatile long arrastadas;
    private static volatile long largadasComSangue;
    private static volatile long largadasSecas;
    private static volatile long cheias;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GorePocaViva() {
    }

    static final class Parte {
        float x;
        float y;
        final float dx;
        final float dy;
        final int fontes;
        final List<GoreManchas.Mancha> resto;
        final int total;
        int plantadas;

        Parte(float x, float y, float dx, float dy, int fontes, List<GoreManchas.Mancha> resto, int total, int jaPlantadas) {
            this.x = x;
            this.y = y;
            this.dx = dx;
            this.dy = dy;
            this.fontes = fontes;
            this.resto = resto;
            this.total = total;
            this.plantadas = jaPlantadas;
        }
    }

    static final class Poca {
        float x;
        float y;
        final float z;
        final long inicioMs;
        final long fimMs;
        final float nucleo;
        final List<Parte> partes = new ArrayList<>();

        Poca(float x, float y, float z, long inicioMs, long fimMs, float nucleo) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.inicioMs = inicioMs;
            this.fimMs = fimMs;
            this.nucleo = nucleo;
        }
    }

    static String contagem() {
        return "poca_viva_ativas=" + VIVAS.size() + " poca_viva_comecadas=" + comecadas + " poca_viva_feridas=" + feridasJuntas
                + " poca_viva_plantadas=" + plantadas + " poca_viva_estancadas=" + estancadas + " poca_viva_saiu_do_lugar=" + saiuDoLugar
                + " poca_viva_reancoradas=" + reancoradas
                + " poca_viva_arrastadas=" + arrastadas + " poca_viva_largadas_com_sangue=" + largadasComSangue
                + " poca_viva_largadas_secas=" + largadasSecas + " poca_viva_cheias=" + cheias + " poca_viva_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " poca_viva_ultima_falha=" + ultimaFalha);
    }

    static boolean ligada() {
        return GoreManchas.ligado() && GoreManchas.sangraPorMs() > 0L && GoreRede.autoridade();
    }

    static float fracao(long agoraMs, long inicioMs, long fimMs) {
        if (fimMs <= inicioMs) {
            return 1.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (agoraMs - inicioMs) / (float) (fimMs - inicioMs)));
    }

    static float volume(float u, float nucleo) {
        float resta = 1.0f - u;
        return nucleo + (1.0f - nucleo) * (1.0f - resta * resta);
    }

    static float nucleoDaLista(List<GoreManchas.Mancha> lista) {
        return !lista.isEmpty() && GoreSangueArte.ehComposta(lista.get(0)) ? 1.0f / lista.size() : NUCLEO;
    }

    static int noNucleo(int total, float nucleo) {
        return total <= 0 ? 0 : Math.max(1, Math.min(total, (int) Math.ceil(total * nucleo)));
    }

    static int devidas(int total, float volume) {
        return Math.max(0, Math.min(total, (int) Math.ceil(total * volume - 1.0e-4f)));
    }

    static List<GoreManchas.Mancha> semAtraso(List<GoreManchas.Mancha> lista) {
        List<GoreManchas.Mancha> saida = new ArrayList<>(lista.size());
        for (GoreManchas.Mancha m : lista) {
            saida.add(new GoreManchas.Mancha(m.frente(), m.lado(), m.tipo(), GoreManchas.TEMPO_MINIMO, m.voa(), m.espessura()));
        }
        return saida;
    }

    static long minimoMs() {
        return GoreSangueArte.chaoDoJogo() ? MINIMO_NO_JOGO_MS : MINIMO_MS;
    }

    static long fimDaSangria(long agoraMs, long doCorte, long lembrada) {
        return Math.max(agoraMs + minimoMs(), Math.max(doCorte, lembrada));
    }

    static void sangrou(Object quem, long inicioMs, long fimMs) {
        if (quem != null && fimMs > inicioMs) {
            SANGRIA.put(quem, new long[] {inicioMs, fimMs});
        }
    }

    static long[] sangria(Object quem) {
        return quem == null ? null : SANGRIA.get(quem);
    }

    static float resta(Object quem, long agoraMs) {
        long[] s = sangria(quem);
        if (s == null || agoraMs >= s[1]) {
            return 0.0f;
        }
        return 1.0f - fracao(agoraMs, s[0], s[1]);
    }

    static List<GoreManchas.Mancha> comecar(IsoZombie zumbi, IsoDeadBody cadaver, float dx, float dy, List<GoreManchas.Mancha> lista,
                                            long fimDoCorte, int fontes) {
        try {
            if (!ligada() || cadaver == null || lista.isEmpty()) {
                return lista;
            }
            long agora = System.currentTimeMillis();
            long[] antes = sangria(zumbi);
            long fim = fimDaSangria(agora, fimDoCorte, antes == null ? 0L : antes[1]);
            float naQueda = nucleoDaLista(lista);
            Poca poca = new Poca(cadaver.getX(), cadaver.getY(), cadaver.getZ(), agora, fim, naQueda);
            int nucleo = noNucleo(lista.size(), naQueda);
            poca.partes.add(new Parte(poca.x, poca.y, dx, dy, fontes, semAtraso(lista), lista.size(), nucleo));
            synchronized (VIVAS) {
                if (VIVAS.size() >= VIVAS_MAXIMAS && !VIVAS.containsKey(cadaver)) {
                    cheias++;
                    return lista;
                }
                VIVAS.put(cadaver, poca);
            }
            sangrou(cadaver, agora, fim);
            comecadas++;
            return new ArrayList<>(lista.subList(0, nucleo));
        } catch (Throwable erro) {
            falhar(erro);
            return lista;
        }
    }

    static Poca perto(float x, float y, float z) {
        Poca melhor = null;
        float menor = PERTO_DA_FERIDA;
        synchronized (VIVAS) {
            for (Poca p : VIVAS.values()) {
                if (PZMath.fastfloor(p.z) != PZMath.fastfloor(z)) {
                    continue;
                }
                float d = (float) Math.hypot(p.x - x, p.y - y);
                if (d <= menor) {
                    menor = d;
                    melhor = p;
                }
            }
        }
        return melhor;
    }

    static List<GoreManchas.Mancha> ferida(float x, float y, float z, List<GoreManchas.Mancha> lista, int fontes) {
        try {
            if (!ligada() || lista.isEmpty()) {
                return lista;
            }
            Poca poca = perto(x, y, z);
            if (poca == null) {
                return lista;
            }
            long agora = System.currentTimeMillis();
            int nucleo = noNucleo(lista.size(), poca.nucleo);
            int devidas = Math.max(nucleo, devidas(lista.size(), volume(fracao(agora, poca.inicioMs, poca.fimMs), poca.nucleo)));
            synchronized (VIVAS) {
                poca.partes.add(new Parte(x, y, 1.0f, 0.0f, fontes, semAtraso(lista), lista.size(), devidas));
            }
            feridasJuntas++;
            return new ArrayList<>(lista.subList(0, devidas));
        } catch (Throwable erro) {
            falhar(erro);
            return lista;
        }
    }

    static float[] noMundo(IsoDeadBody cadaver) {
        if (cadaver == null || cadaver.getSquare() == null || cadaver.getStaticMovingObjectIndex() < 0) {
            return null;
        }
        return new float[] {cadaver.getX(), cadaver.getY(), cadaver.getZ()};
    }

    static boolean reancorar(Poca p, float[] onde) {
        if (PZMath.fastfloor(onde[2]) != PZMath.fastfloor(p.z)) {
            return false;
        }
        float dx = onde[0] - p.x;
        float dy = onde[1] - p.y;
        if (Math.hypot(dx, dy) <= SAIU_DO_LUGAR) {
            return true;
        }
        p.x += dx;
        p.y += dy;
        for (Parte parte : p.partes) {
            parte.x += dx;
            parte.y += dy;
        }
        reancoradas++;
        return true;
    }

    static void arrastou(IsoDeadBody cadaver, IsoZombie zumbi) {
        try {
            if (cadaver == null || !GoreRede.autoridade()) {
                return;
            }
            if (VIVAS.remove(cadaver) != null) {
                arrastadas++;
            }
            long[] s = sangria(cadaver);
            if (zumbi != null && s != null && System.currentTimeMillis() < s[1]) {
                sangrou(zumbi, s[0], s[1]);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void largou(IsoZombie zumbi, IsoDeadBody cadaver, List<GoreManchas.Mancha> poca, int fontes) {
        try {
            if (!ligada() || zumbi == null || cadaver == null) {
                return;
            }
            poca = GoreSangueArte.pocaPequena(poca, 11);
            long agora = System.currentTimeMillis();
            long[] s = SANGRIA.remove(zumbi);
            float resta = s == null || agora >= s[1] ? 0.0f : 1.0f - fracao(agora, s[0], s[1]);
            if (resta <= 0.0f || poca.isEmpty()) {
                largadasSecas++;
                return;
            }
            int total = Math.max(1, Math.round(poca.size() * resta));
            Poca nova = new Poca(cadaver.getX(), cadaver.getY(), cadaver.getZ(), agora, Math.max(agora + 1000L, s[1]), NUCLEO_AO_LARGAR);
            List<GoreManchas.Mancha> parte = semAtraso(poca.subList(0, total));
            nova.partes.add(new Parte(nova.x, nova.y, 1.0f, 0.0f, fontes, parte, total, 0));
            synchronized (VIVAS) {
                if (VIVAS.size() >= VIVAS_MAXIMAS) {
                    cheias++;
                    return;
                }
                VIVAS.put(cadaver, nova);
            }
            sangrou(cadaver, s[0], s[1]);
            largadasComSangue++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    record Plantio(float x, float y, float z, float dx, float dy, List<GoreManchas.Mancha> lista, int fontes) {
    }

    static List<Plantio> passo(long agoraMs, java.util.function.Function<IsoDeadBody, float[]> ondeEsta) {
        List<Plantio> saida = new ArrayList<>();
        synchronized (VIVAS) {
            Iterator<Map.Entry<IsoDeadBody, Poca>> it = VIVAS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<IsoDeadBody, Poca> e = it.next();
                Poca p = e.getValue();
                float[] onde = e.getKey() == null ? null : ondeEsta.apply(e.getKey());
                if (onde == null || !reancorar(p, onde)) {
                    it.remove();
                    saiuDoLugar++;
                    continue;
                }
                float v = volume(fracao(agoraMs, p.inicioMs, p.fimMs), p.nucleo);
                boolean faltam = false;
                for (Parte parte : p.partes) {
                    int alvo = devidas(parte.total, v);
                    if (alvo > parte.plantadas) {
                        saida.add(new Plantio(parte.x, parte.y, p.z, parte.dx, parte.dy, new ArrayList<>(parte.resto.subList(parte.plantadas, alvo)),
                                parte.fontes));
                        plantadas += alvo - parte.plantadas;
                        parte.plantadas = alvo;
                    }
                    faltam |= parte.plantadas < parte.total;
                }
                if (agoraMs >= p.fimMs && !faltam) {
                    it.remove();
                    estancadas++;
                }
            }
        }
        return saida;
    }

    static void esquecerSangrias(long agoraMs) {
        synchronized (SANGRIA) {
            SANGRIA.values().removeIf(s -> agoraMs > s[1] + LEMBRAR_SANGRIA_MS || agoraMs < s[0] - LEMBRAR_SANGRIA_MS);
        }
    }

    static void tique() {
        long agora = System.currentTimeMillis();
        if (agora - ultimoPassoMs < PASSO_MS && agora >= ultimoPassoMs) {
            return;
        }
        ultimoPassoMs = agora;
        if (!GoreRede.autoridade()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        try {
            esquecerSangrias(agora);
            if (VIVAS.isEmpty()) {
                return;
            }
            for (Plantio p : passo(agora, GorePocaViva::noMundo)) {
                GoreManchas.agendarDaPoca(p.x(), p.y(), p.z(), p.dx(), p.dy(), p.lista(), p.fontes());
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("poca_viva_tique", relogioDoGore);
        }
    }

    static int ativas() {
        return VIVAS.size();
    }

    static void esquecerTudo() {
        VIVAS.clear();
        SANGRIA.clear();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
