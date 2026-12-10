package com.simbaproduz.gore.runtime;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.iso.IsoGridSquare;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class GoreCadaver3D {
    static final long JANELA_MS = 2000L;
    static final long VIEWPOINT_VIVO_MS = 5000L;
    static final int NASCIDO = 0;
    static final int LISTADO = 1;
    static final int APARECEU = 2;
    static final int QUADRO_DO_NASCIMENTO = 3;
    static final int PRIMEIRO_DESENHO = 4;
    static final int CARTAS = 5;
    static final int DESCARTADOS = 6;
    static final int MS_ATE_O_3D = 7;
    static final String NO_QUADRO = "no_quadro";
    static final String BURACO = "buraco";
    static final String ATRASADO = "atrasado";
    static final String SEM_3D = "sem_3d";
    private static final Map<IsoDeadBody, long[]> NOVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, String> MOTIVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final DeadBodyAtlas.BodyParams PARAMS = new DeadBodyAtlas.BodyParams();
    private static volatile Method listar;
    private static volatile long ultimoQuadro;
    private static volatile long quadro3D;
    private static volatile long registrados;
    private static volatile long listados;
    private static volatile long apareceram;
    private static volatile long semAparecer;
    private static volatile long quadrosSomados;
    private static volatile long quadrosMaximo;
    private static volatile long noQuadro;
    private static volatile long comBuraco;
    private static volatile long atrasados;
    private static volatile long sem3D;
    private static volatile long quadrosDeCarta;
    private static volatile long atrasoMaximo;
    private static volatile long falhas;

    private GoreCadaver3D() {
    }

    static String contagem() {
        return "cadaver3d_novos=" + registrados + " cadaver3d_listados=" + listados + " cadaver3d_apareceram=" + apareceram
                + " cadaver3d_sem_aparecer=" + semAparecer + " cadaver3d_quadros_medio=" + (apareceram == 0 ? 0 : quadrosSomados / apareceram)
                + " cadaver3d_quadros_max=" + quadrosMaximo + " cadaver3d_no_quadro=" + noQuadro + " cadaver3d_buraco=" + comBuraco
                + " cadaver3d_atrasados=" + atrasados + " cadaver3d_sem_3d=" + sem3D + " cadaver3d_atraso_max=" + atrasoMaximo
                + " cadaver3d_quadros_de_carta=" + quadrosDeCarta + " cadaver3d_falhas=" + falhas;
    }

    static boolean viewpointVivo(long agora, long ultimo) {
        return ultimo > 0L && agora - ultimo < VIEWPOINT_VIVO_MS;
    }

    static boolean jaRegistrado(IsoDeadBody corpo) {
        return corpo != null && NOVOS.containsKey(corpo);
    }

    static boolean jaApareceu(IsoDeadBody corpo) {
        long[] v = corpo == null ? null : NOVOS.get(corpo);
        return v != null && v[APARECEU] >= 0L;
    }

    static boolean apareceu(float parte) {
        return parte >= 1.0f;
    }

    static boolean dentroDaJanela(long nascido, long agora) {
        return agora - nascido <= JANELA_MS;
    }

    static String resultado(long atraso, long descartados) {
        if (atraso < 0L) {
            return SEM_3D;
        }
        if (atraso > 0L) {
            return ATRASADO;
        }
        return descartados > 0L ? BURACO : NO_QUADRO;
    }

    static String linhaDoNascimento(int z, long atraso, long[] v, String motivo, String resultado) {
        return "z=" + z + "|quadros=" + atraso + "|cartas=" + v[CARTAS] + "|descartados=" + v[DESCARTADOS] + "|ms=" + v[MS_ATE_O_3D] + "|motivo="
                + (motivo == null ? "-" : motivo) + "|resultado=" + resultado;
    }

    static long[] novo(long agora) {
        return new long[] {agora, 0L, -1L, -1L, -1L, 0L, -1L, -1L};
    }

    static void nasceu(IsoDeadBody corpo) {
        long agora = System.currentTimeMillis();
        if (GameServer.server || corpo == null || !viewpointVivo(agora, ultimoQuadro)) {
            return;
        }
        NOVOS.put(corpo, novo(agora));
        registrados++;
        try {
            aparencia(corpo);
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static Object aparencia(IsoDeadBody corpo) {
        if (DeadBodyAtlas.instance == null) {
            return null;
        }
        synchronized (PARAMS) {
            PARAMS.init(corpo);
            for (IsoGridSquare.ResultLight luz : PARAMS.lights) {
                luz.radius = 0;
            }
            return DeadBodyAtlas.instance.getBodyTexture(PARAMS);
        }
    }

    static List<IsoDeadBody> novos() {
        if (NOVOS.isEmpty()) {
            return List.of();
        }
        List<IsoDeadBody> lista = new ArrayList<>();
        synchronized (NOVOS) {
            for (Map.Entry<IsoDeadBody, long[]> e : NOVOS.entrySet()) {
                if (e.getKey() != null && e.getValue()[QUADRO_DO_NASCIMENTO] >= 0L) {
                    lista.add(e.getKey());
                }
            }
        }
        return lista;
    }

    static void motivo(IsoDeadBody corpo, String motivo) {
        if (corpo != null && motivo != null && NOVOS.containsKey(corpo)) {
            MOTIVOS.putIfAbsent(corpo, motivo);
        }
    }

    static void parte(IsoDeadBody corpo, float parteDoViewpoint) {
        long[] v = corpo == null ? null : NOVOS.get(corpo);
        if (v == null) {
            return;
        }
        if (parteDoViewpoint < 1.0f) {
            v[CARTAS]++;
            quadrosDeCarta++;
            GoreReguas.carta(corpo, parteDoViewpoint);
        }
        if (v[APARECEU] < 0L && apareceu(parteDoViewpoint)) {
            v[APARECEU] = v[LISTADO];
            apareceram++;
            quadrosSomados += v[LISTADO];
            quadrosMaximo = Math.max(quadrosMaximo, v[LISTADO]);
        }
    }

    static void desenhado(IsoDeadBody corpo) {
        long[] v = NOVOS.isEmpty() || corpo == null ? null : NOVOS.get(corpo);
        if (v == null || v[PRIMEIRO_DESENHO] >= 0L) {
            return;
        }
        v[PRIMEIRO_DESENHO] = quadro3D;
        v[MS_ATE_O_3D] = System.currentTimeMillis() - v[NASCIDO];
    }

    static boolean medindo(IsoDeadBody corpo) {
        long[] v = NOVOS.isEmpty() || corpo == null ? null : NOVOS.get(corpo);
        return v != null && v[PRIMEIRO_DESENHO] >= 0L && v[DESCARTADOS] < 0L;
    }

    static void preparado(IsoDeadBody corpo, int descartados) {
        long[] v = NOVOS.isEmpty() || corpo == null ? null : NOVOS.get(corpo);
        if (v != null && v[PRIMEIRO_DESENHO] >= 0L && v[DESCARTADOS] < 0L) {
            v[DESCARTADOS] = descartados;
        }
    }

    static void fechar(IsoDeadBody corpo, long[] v) {
        long atraso = v[PRIMEIRO_DESENHO] < 0L || v[QUADRO_DO_NASCIMENTO] < 0L ? -1L : v[PRIMEIRO_DESENHO] - v[QUADRO_DO_NASCIMENTO];
        String r = resultado(atraso, v[DESCARTADOS]);
        switch (r) {
            case NO_QUADRO -> noQuadro++;
            case BURACO -> comBuraco++;
            case ATRASADO -> atrasados++;
            default -> sem3D++;
        }
        atrasoMaximo = Math.max(atrasoMaximo, atraso);
        if (v[APARECEU] < 0L) {
            semAparecer++;
        }
        String motivo = MOTIVOS.remove(corpo);
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_cadaver3d_nasce", linhaDoNascimento(corpo.getCharacterOnlineID(), atraso, v, motivo, r));
        }
    }

    public static void listar(Object classe) {
        long agora = System.currentTimeMillis();
        ultimoQuadro = agora;
        quadro3D++;
        GoreVisual.novoQuadro3D();
        if (NOVOS.isEmpty() || !(classe instanceof Class<?> corpses) || !GoreChave.ligado()) {
            return;
        }
        try {
            if (listar == null) {
                listar = corpses.getMethod("listed", IsoDeadBody.class, Object.class, float.class, boolean.class);
            }
            List<Map.Entry<IsoDeadBody, long[]>> lista;
            synchronized (NOVOS) {
                lista = new ArrayList<>(NOVOS.entrySet());
            }
            for (Map.Entry<IsoDeadBody, long[]> e : lista) {
                IsoDeadBody corpo = e.getKey();
                long[] v = e.getValue();
                if (corpo == null) {
                    continue;
                }
                if (!dentroDaJanela(v[NASCIDO], agora) || corpo.getSquare() == null) {
                    NOVOS.remove(corpo);
                    fechar(corpo, v);
                    continue;
                }
                if (v[QUADRO_DO_NASCIMENTO] < 0L) {
                    v[QUADRO_DO_NASCIMENTO] = quadro3D;
                }
                v[LISTADO]++;
                Object aparencia = aparencia(corpo);
                if (aparencia != null) {
                    listar.invoke(null, corpo, aparencia, 1.0f, true);
                    listados++;
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }
}
