package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.util.List;
import zombie.core.PerformanceSettings;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.fields.hit.Hit;

final class GoreJogo {
    static final String FBO_DO_CHAO = "fboRenderChunk";
    static final String JOGADORES = "getPlayers";
    static final String ERROU = "isMiss";
    static final String TETO = "maxZ";
    private static final VarHandle CHAO_POR_FBO = chaoPorFbo0();
    private static final MethodHandle JOGADORES_DO_CLIENTE = jogadoresDoCliente0();
    private static final boolean TETO_NA_CELULA = tetoNaCelula0();
    private static volatile VarHandle errou;
    private static volatile boolean semErrou;

    private GoreJogo() {
    }

    private static VarHandle chaoPorFbo0() {
        try {
            return MethodHandles.publicLookup().findStaticVarHandle(PerformanceSettings.class, FBO_DO_CHAO, boolean.class);
        } catch (NoSuchFieldException erro) {
            return null;
        } catch (IllegalAccessException erro) {
            throw new IllegalStateException("SMB GORE: PerformanceSettings." + FBO_DO_CHAO + " sem acesso", erro);
        }
    }

    private static MethodHandle jogadoresDoCliente0() {
        try {
            return MethodHandles.publicLookup().unreflect(GameClient.class.getMethod(JOGADORES))
                    .asType(MethodType.methodType(List.class, GameClient.class));
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException("SMB GORE: GameClient." + JOGADORES + " ausente", erro);
        }
    }

    private static boolean tetoNaCelula0() {
        try {
            IsoCell.class.getField(TETO);
            return true;
        } catch (NoSuchFieldException erro) {
            return false;
        }
    }

    static int tetoDoAndar(IsoCell celula) {
        if (TETO_NA_CELULA) {
            return celula.getMaxZ();
        }
        return GameServer.server ? 0 : IsoCell.getMaxHeight();
    }

    static boolean chaoPorFbo() {
        return CHAO_POR_FBO == null || (boolean) CHAO_POR_FBO.get();
    }

    static List<?> jogadoresDoCliente(GameClient cliente) {
        try {
            return (List<?>) JOGADORES_DO_CLIENTE.invokeExact(cliente);
        } catch (RuntimeException | Error erro) {
            throw erro;
        } catch (Throwable erro) {
            throw new IllegalStateException(erro);
        }
    }

    static boolean errou(Hit hit) throws ReflectiveOperationException {
        if (semErrou) {
            return false;
        }
        VarHandle campo = errou;
        if (campo == null) {
            try {
                campo = MethodHandles.privateLookupIn(Hit.class, MethodHandles.lookup()).findVarHandle(Hit.class, ERROU, boolean.class);
            } catch (NoSuchFieldException erro) {
                semErrou = true;
                return false;
            }
            errou = campo;
        }
        return (boolean) campo.get(hit);
    }

    @SuppressWarnings("deprecation")
    static void porNoChao(IsoGridSquare quadrado, IsoDeadBody parte) {
        quadrado.addCorpse(parte, false);
    }
}
