package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.network.GameServer;
import zombie.network.fields.hit.Hit;
import zombie.network.packets.hit.PlayerHit;
import zombie.network.packets.hit.PlayerHitZombiePacket;

public final class GoreHits {
    static final int BITS_DA_SENHA = 24;
    static final int MASCARA_DA_SENHA = (1 << BITS_DA_SENHA) - 1;
    static final float DANO_MAXIMO_DO_FIO = 200.0f;
    static final String MORTE_INSTANTANEA = "KnifeDeath";
    private static final long PRIMO = 1099511628211L;
    private static final long BASE = 1469598103934665603L;
    private static final Map<Object, Integer> SENHAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Campos campos;
    private static volatile long guardadas;
    private static volatile long tardias;
    private static volatile long falhas;
    private static volatile long danosForaDaFaixa;
    private static volatile long execucoesNoTeto;
    private static volatile String ultimaFalha = "";

    private GoreHits() {
    }

    record Campos(VarHandle hits, VarHandle forca, VarHandle direcaoX, VarHandle direcaoY, VarHandle cabeca, VarHandle pernas, VarHandle ignorado,
                  VarHandle dano, VarHandle reacao) {
    }

    static String contagem() {
        return "senhas_guardadas=" + guardadas + " senhas_tardias=" + tardias + " hits_falhas=" + falhas + " danos_fora_da_faixa=" + danosForaDaFaixa
                + " execucoes_no_teto=" + execucoesNoTeto + (ultimaFalha.isEmpty() ? "" : " hits_ultima_falha=" + ultimaFalha);
    }

    static Campos campos() throws ReflectiveOperationException {
        Campos prontos = campos;
        if (prontos == null) {
            MethodHandles.Lookup doPacote = MethodHandles.privateLookupIn(PlayerHit.class, MethodHandles.lookup());
            MethodHandles.Lookup doHit = MethodHandles.privateLookupIn(Hit.class, MethodHandles.lookup());
            MethodHandles.Lookup doAtacante = MethodHandles.privateLookupIn(zombie.network.fields.hit.Character.class, MethodHandles.lookup());
            prontos = new Campos(doPacote.findVarHandle(PlayerHit.class, "hits", List.class),
                    doHit.findVarHandle(Hit.class, "hitForce", float.class), doHit.findVarHandle(Hit.class, "hitDirectionX", float.class),
                    doHit.findVarHandle(Hit.class, "hitDirectionY", float.class), doHit.findVarHandle(Hit.class, "hitHead", byte.class),
                    doHit.findVarHandle(Hit.class, "isHitLegs", boolean.class), doHit.findVarHandle(Hit.class, "isIgnoreDamage", boolean.class),
                    doHit.findVarHandle(Hit.class, "hitDamage", float.class),
                    doAtacante.findVarHandle(zombie.network.fields.hit.Character.class, "zombieReaction", String.class));
            campos = prontos;
        }
        return prontos;
    }

    static List<?> lista(PlayerHit golpe) throws ReflectiveOperationException {
        Object lida = campos().hits().get(golpe);
        return lida instanceof List<?> hits ? hits : List.of();
    }

    static String reacao(PlayerHit golpe) throws ReflectiveOperationException {
        Object lida = campos().reacao().get((zombie.network.fields.hit.Character) golpe);
        return lida instanceof String r ? r : "";
    }

    static boolean morteInstantanea(String reacao) {
        return MORTE_INSTANTANEA.equals(reacao);
    }

    static float danoDaExecucaoNoTeto() {
        execucoesNoTeto++;
        return DANO_MAXIMO_DO_FIO;
    }

    static int cabeca(Object hit) throws ReflectiveOperationException {
        return (byte) campos().cabeca().get((Hit) hit);
    }

    static boolean pernas(Object hit) throws ReflectiveOperationException {
        return (boolean) campos().pernas().get((Hit) hit);
    }

    static boolean ignorado(Object hit) throws ReflectiveOperationException {
        return (boolean) campos().ignorado().get((Hit) hit) || GoreJogo.errou((Hit) hit);
    }

    static float dano(Object hit) throws ReflectiveOperationException {
        return (float) campos().dano().get((Hit) hit);
    }

    static void definirDano(Object hit, float dano) throws ReflectiveOperationException {
        campos().dano().set((Hit) hit, dano);
    }

    static boolean danoDoFioVale(float dano) {
        if (dano >= 0.0f && dano <= DANO_MAXIMO_DO_FIO) {
            return true;
        }
        danosForaDaFaixa++;
        return false;
    }

    static int senha(float[] numeros) {
        long h = BASE;
        h = (h ^ (numeros.length / 4)) * PRIMO;
        for (float n : numeros) {
            h = (h ^ Float.floatToIntBits(n)) * PRIMO;
        }
        return (int) ((h ^ (h >>> 24) ^ (h >>> 48)) & MASCARA_DA_SENHA);
    }

    static float[] numeros(PlayerHit golpe) throws ReflectiveOperationException {
        Campos c = campos();
        List<?> hits = lista(golpe);
        float[] numeros = new float[hits.size() * 4];
        int k = 0;
        for (Object item : hits) {
            Hit hit = (Hit) item;
            numeros[k++] = (float) c.forca().get(hit);
            numeros[k++] = (float) c.direcaoX().get(hit);
            numeros[k++] = (float) c.direcaoY().get(hit);
            numeros[k++] = (float) c.dano().get(hit);
        }
        return numeros;
    }

    static int senhaDosHits(PlayerHit golpe) {
        try {
            return senha(numeros(golpe));
        } catch (Throwable erro) {
            falhar(erro);
            return 0;
        }
    }

    public static void depoisDeLer(Object pacote) {
        if (!GameServer.server || !(pacote instanceof PlayerHitZombiePacket golpe)) {
            return;
        }
        SENHAS.put(golpe, senhaDosHits(golpe));
        guardadas++;
    }

    static int senhaDoPacote(PlayerHit golpe) {
        Integer guardada = SENHAS.remove(golpe);
        if (guardada != null) {
            return guardada;
        }
        tardias++;
        return senhaDosHits(golpe);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
