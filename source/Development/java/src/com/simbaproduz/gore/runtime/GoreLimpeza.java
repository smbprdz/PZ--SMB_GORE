package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.characters.NetworkCharacterAI;
import zombie.network.GameClient;

public final class GoreLimpeza {
    static final long TETO_MS = GoreTroca.TETO_MS;
    private static final Map<IsoZombie, Boolean> MANTIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field campoDoAdiado;
    private static volatile Field campoDoPacote;
    private static volatile Field campoDoPrazo;
    private static volatile long quadros;
    private static volatile long mantidos;
    private static volatile long semPacote;
    private static volatile long vencidos;
    private static volatile long falhas;

    private GoreLimpeza() {
    }

    static String contagem() {
        return "limpeza_quadros=" + quadros + " limpeza_mantidos=" + mantidos + " limpeza_sem_pacote=" + semPacote + " limpeza_vencidos=" + vencidos
                + " limpeza_falhas=" + falhas;
    }

    public static boolean manter(IsoZombie zumbi) {
        quadros++;
        try {
            if (!GameClient.client || zumbi == null || !GoreChave.ligado()) {
                return false;
            }
            long prazo = prazoDaMorte(zumbi.getNetworkCharacterAI());
            long agora = System.currentTimeMillis();
            boolean manter = manterPorPrazo(true, true, prazo, agora);
            if (prazo <= 0L) {
                semPacote++;
            } else if (!manter) {
                vencidos++;
            }
            if (manter && MANTIDOS.put(zumbi, Boolean.TRUE) == null) {
                mantidos++;
                anotar(zumbi, prazo, agora);
            }
            return manter;
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    static boolean manterPorPrazo(boolean cliente, boolean ligado, long prazoDaMorte, long agora) {
        return cliente && ligado && prazoDaMorte > 0L && agora <= prazoDaMorte + TETO_MS;
    }

    static long prazoDaMorte(NetworkCharacterAI rede) throws ReflectiveOperationException {
        if (rede == null) {
            return -1L;
        }
        Field adiado = campoDoAdiado;
        if (adiado == null) {
            adiado = NetworkCharacterAI.class.getDeclaredField("deadCharacterPacket");
            adiado.setAccessible(true);
            campoDoAdiado = adiado;
        }
        Object espera = adiado.get(rede);
        if (espera == null) {
            return -1L;
        }
        Field pacote = campoDoPacote;
        Field prazo = campoDoPrazo;
        if (pacote == null || prazo == null) {
            pacote = NetworkCharacterAI.PostponedPacket.class.getDeclaredField("packet");
            pacote.setAccessible(true);
            prazo = NetworkCharacterAI.PostponedPacket.class.getDeclaredField("timestamp");
            prazo.setAccessible(true);
            campoDoPacote = pacote;
            campoDoPrazo = prazo;
        }
        return pacote.get(espera) == null ? -1L : prazo.getLong(espera);
    }

    private static void anotar(IsoZombie zumbi, long prazo, long agora) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
        float fracao = clipe == null ? -1.0f : GoreTrajeto.tempoDoClipe(zumbi, clipe.nome());
        GoreRegistro.anotar("cli_limpeza", "z=" + zumbi.getOnlineID() + "|em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY()) + "|ultima_noticia="
                + zumbi.lastRemoteUpdate + "|falta_do_prazo_ms=" + (prazo - agora) + "|clipe=" + (clipe == null ? "-" : clipe.nome()) + "|fracao="
                + GoreRegistro.num(fracao));
    }
}
