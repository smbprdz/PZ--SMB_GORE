package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ThreadLocalRandom;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.physics.RagdollBodyPart;
import zombie.inventory.types.HandWeapon;
import zombie.network.GameClient;

public final class GoreMeioVivo {
    static final String CAMPO = "viva";
    static final String REACAO_DO_ATAQUE = "ZombieHitReaction";
    static final int SORTEIO_MAXIMO = GoreHits.MASCARA_DA_SENHA;
    static final long VALIDADE_MS = 2000L;
    static final float FIO_DA_VIDA = 1000.0f;
    static final float CHANCE_PADRAO = 0.10f;
    static final float CHANCE_DA_LAMINA_LONGA = 0.073f;
    static final float CHANCE_DO_MACHADO = 0.17f;
    static final float CHANCE_DO_LENHADOR = 0.05f;
    static final float CHANCE_DA_FERRAMENTA = 0.10f;
    static final float CHANCE_DO_PORRETE = 0.08f;
    static final float CHANCE_DA_IMPROVISADA = 0.05f;
    static final float CHANCE_DE_UMA_MAO = 0.02f;
    static final Map<String, Float> CHANCE_POR_ARMA = Map.ofEntries(
            Map.entry("Base.Katana", CHANCE_DA_LAMINA_LONGA),
            Map.entry("Base.Sword", CHANCE_DA_LAMINA_LONGA),
            Map.entry("Base.CrudeSword", CHANCE_DA_LAMINA_LONGA),
            Map.entry("Base.Sword_Scrap", CHANCE_DA_LAMINA_LONGA),
            Map.entry("Base.Axe", CHANCE_DO_MACHADO),
            Map.entry("Base.Axe_Old", CHANCE_DO_MACHADO),
            Map.entry("Base.WoodAxe", CHANCE_DO_LENHADOR),
            Map.entry("Base.WoodAxeForged", CHANCE_DO_LENHADOR),
            Map.entry("Base.PickAxe", CHANCE_DA_FERRAMENTA),
            Map.entry("Base.PickAxeForged", CHANCE_DA_FERRAMENTA),
            Map.entry("Base.StoneAxeLarge", CHANCE_DA_FERRAMENTA),
            Map.entry("Base.AxeStone", CHANCE_DA_FERRAMENTA),
            Map.entry("Base.Cudgel_Brake", CHANCE_DO_PORRETE),
            Map.entry("Base.Cudgel_Sawblade", CHANCE_DO_PORRETE),
            Map.entry("Base.Cudgel_SpadeHead", CHANCE_DO_PORRETE),
            Map.entry("Base.Axe_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.Axe_ScrapCleaver", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.BaseballBat_Metal_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.BaseballBat_RailSpike", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.BaseballBat_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.FieldHockeyStick_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.JawboneBovide_Axe", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.LongHandle_Railspike", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.LongHandle_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.Plank_Brake", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.Plank_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.ScrapWeaponGardenFork", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.ScrapWeaponSpade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.ScrapWeapon_Brake", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.TableLeg_Sawblade", CHANCE_DA_IMPROVISADA),
            Map.entry("Base.Axe_Sawblade_Hatchet", CHANCE_DE_UMA_MAO),
            Map.entry("Base.EntrenchingTool", CHANCE_DE_UMA_MAO),
            Map.entry("Base.HandAxe", CHANCE_DE_UMA_MAO),
            Map.entry("Base.HandAxeForged", CHANCE_DE_UMA_MAO),
            Map.entry("Base.HandAxe_Old", CHANCE_DE_UMA_MAO),
            Map.entry("Base.HandScythe", CHANCE_DE_UMA_MAO),
            Map.entry("Base.HandScytheForged", CHANCE_DE_UMA_MAO),
            Map.entry("Base.Hatchet_Bone", CHANCE_DE_UMA_MAO),
            Map.entry("Base.IceAxe", CHANCE_DE_UMA_MAO),
            Map.entry("Base.LargeBoneClub_Spiked", CHANCE_DE_UMA_MAO),
            Map.entry("Base.MeatCleaver", CHANCE_DE_UMA_MAO),
            Map.entry("Base.MeatCleaverForged", CHANCE_DE_UMA_MAO),
            Map.entry("Base.MeatCleaver_Scrap", CHANCE_DE_UMA_MAO),
            Map.entry("Base.MetalPipe_Railspike", CHANCE_DE_UMA_MAO),
            Map.entry("Base.PrimitiveScythe", CHANCE_DE_UMA_MAO),
            Map.entry("Base.Saw_Flint", CHANCE_DE_UMA_MAO),
            Map.entry("Base.ShortBat_RailSpike", CHANCE_DE_UMA_MAO),
            Map.entry("Base.ShortBat_Sawblade", CHANCE_DE_UMA_MAO),
            Map.entry("Base.TreeBranch_Railspike", CHANCE_DE_UMA_MAO));
    static volatile int sorteioDoLaboratorio;
    private static final Map<IsoZombie, long[]> PREVISTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, Integer> RECUSADAS = new ConcurrentSkipListMap<>();
    private static final ThreadLocal<GolpeDoSolo> DO_SOLO = ThreadLocal.withInitial(GolpeDoSolo::new);
    private static volatile long previstas;
    private static volatile long limitadas;
    private static volatile long avisadas;
    private static volatile long vencidas;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreMeioVivo() {
    }

    record Previsao(int sorteio, float aplicado, String motivo) {
    }

    static String contagem() {
        return "vivas_previstas=" + previstas + " vivas_limitadas_no_cliente=" + limitadas + " vivas_avisadas=" + avisadas + " vivas_vencidas="
                + vencidas + " vivas_recusadas_no_cliente=" + RECUSADAS.toString().replace(" ", "") + " vivas_sorteio_do_laboratorio="
                + (sorteioDoLaboratorio != 0) + " vivas_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " vivas_ultima_falha=" + ultimaFalha);
    }

    static int sortear() {
        int fixo = sorteioDoLaboratorio;
        return fixo != 0 ? fixo : 1 + ThreadLocalRandom.current().nextInt(SORTEIO_MAXIMO);
    }

    static float chance(String arma) {
        Float daArma = arma == null ? null : CHANCE_POR_ARMA.get(arma);
        return daArma == null ? CHANCE_PADRAO : daArma;
    }

    static GorePartes.Escolha cintura() {
        return new GorePartes.Escolha(RagdollBodyPart.BODYPART_SPINE, null, false, GorePartes.CINTURA);
    }

    static boolean sorteada(float chance, boolean podeCintura, String reacao, boolean deitado, long sorteio) {
        return sorteio != 0L && podeCintura && !deitado && !GorePartes.vertical(reacao)
                && GoreSemente.uniforme(sorteio, GorePartes.CANAL_FINAL) < chance;
    }

    static boolean sobraNoFio(float sobra) {
        return (short) (sobra * FIO_DA_VIDA) >= 1;
    }

    static float limite(HandWeapon arma, float vida, float dano) {
        if (!(vida > 0.0f) || !(dano >= 0.0f && dano <= GoreHits.DANO_MAXIMO_DO_FIO)) {
            return Float.NaN;
        }
        float cheio = GoreCorte.danoNoVanilla(arma, new float[] {dano});
        if (!GoreCorte.letalPelaConta(vida, cheio)) {
            return Float.NaN;
        }
        float fator = GoreCorte.fatorDoLimite(vida, cheio);
        if (!(fator > 0.0f)) {
            return Float.NaN;
        }
        float limitado = dano * fator;
        float aplicado = GoreCorte.danoNoVanilla(arma, new float[] {limitado});
        return GoreCorte.letalPelaConta(vida, aplicado) || !sobraNoFio(vida - aplicado) ? Float.NaN : limitado;
    }

    static boolean noChaoAntesDoGolpe(boolean noChao, boolean rastejando, boolean derrubado, boolean derrubadoPeloGolpe) {
        return noChao || rastejando || derrubado && !derrubadoPeloGolpe;
    }

    static String motivo(float chance, String categoria, boolean duasMaos, boolean deLonge, boolean pisou, GoreDano.Mecanismo mecanismo, float gume,
                         String reacao, boolean noChao, boolean critico, float energia, boolean pernaCortada, boolean cinturaCortada,
                         int sorteio) {
        if (deLonge || !GorePartes.temTabela(categoria)) {
            return "arma";
        }
        if (pisou) {
            return "pisao";
        }
        if (GoreHits.morteInstantanea(reacao)) {
            return "execucao";
        }
        if (cinturaCortada) {
            return "ja_cortada";
        }
        String daCintura = GoreCorte.motivoDaCintura(mecanismo, gume, reacao, noChao, true, true, critico, 0.5f, energia, sorteio, pernaCortada);
        if (daCintura != null) {
            return daCintura;
        }
        boolean fina = GorePartes.fina(categoria, duasMaos);
        return sorteada(chance, "Axe".equals(categoria) || fina, reacao, GorePartes.deitado(reacao, noChao), sorteio) ? null : "sorteio";
    }

    static Previsao prever(float chance, HandWeapon arma, String categoria, boolean duasMaos, boolean deLonge, boolean pisou, GoreDano.Mecanismo mecanismo,
                           float gume, String reacao, boolean noChao, boolean critico, boolean pernaCortada, boolean cinturaCortada,
                           boolean local, float vida, float dano, int sorteio) {
        String motivo = motivo(chance, categoria, duasMaos, deLonge, pisou, mecanismo, gume, reacao, noChao, critico, dano, pernaCortada, cinturaCortada,
                sorteio);
        if (motivo != null) {
            return new Previsao(0, dano, motivo);
        }
        if (!local) {
            return new Previsao(sorteio, dano, null);
        }
        float limitado = limite(arma, vida, dano);
        return Float.isNaN(limitado) ? new Previsao(0, dano, "sem_limite") : new Previsao(sorteio, limitado, null);
    }

    public static void consequencias(Object alvo, Object arma, Object atacante, boolean ignorado, float dano, boolean remoto) {
        ((IsoGameCharacter) alvo).hitConsequences((HandWeapon) arma, (IsoGameCharacter) atacante, ignorado, aplicado(alvo, arma, atacante, ignorado, dano, remoto), remoto);
    }

    public static float aplicado(Object alvo, Object arma, Object atacante, boolean ignorado, float dano, boolean remoto) {
        float aplicado = dano;
        if (GameClient.client && !remoto && !ignorado && alvo instanceof IsoZombie zumbi && atacante instanceof IsoPlayer jogador
                && arma instanceof HandWeapon lamina) {
            long relogioDoGore = GoreTempo.comecar();
            try {
                aplicado = noClienteQueBate(zumbi, lamina, jogador, dano);
            } catch (Throwable erro) {
                falhas++;
                ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
                aplicado = dano;
            } finally {
                GoreTempo.terminar("viva_prevista", relogioDoGore);
            }
        } else if (GoreRede.solo() && !remoto && alvo instanceof IsoZombie doSolo) {
            aplicado = danoDoSolo(doSolo, dano);
        }
        return aplicado;
    }

    static final class GolpeDoSolo {
        IsoZombie zumbi;
        float dano;
        float limitado = Float.NaN;
        boolean aceito;
    }

    static float preverNoSolo(IsoZombie zumbi, HandWeapon arma, IsoGameCharacter atacante, boolean ignorado, float dano) {
        float aplicado = dano;
        if (GoreRede.solo() && !ignorado && zumbi != null && arma != null && atacante instanceof IsoPlayer jogador) {
            try {
                aplicado = noClienteQueBate(zumbi, arma, jogador, dano);
            } catch (Throwable erro) {
                falhas++;
                ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
                aplicado = dano;
            }
        }
        guardarNoSolo(zumbi, dano, aplicado);
        return aplicado;
    }

    static void guardarNoSolo(IsoZombie zumbi, float dano, float aplicado) {
        GolpeDoSolo g = DO_SOLO.get();
        g.zumbi = zumbi;
        g.dano = dano;
        g.limitado = aplicado != dano ? aplicado : Float.NaN;
        g.aceito = false;
    }

    static boolean limiteNoSolo(IsoZombie zumbi) {
        GolpeDoSolo g = DO_SOLO.get();
        return zumbi != null && g.zumbi == zumbi && !Float.isNaN(g.limitado);
    }

    static float limitadoNoSolo(IsoZombie zumbi) {
        return limiteNoSolo(zumbi) ? DO_SOLO.get().limitado : Float.NaN;
    }

    static boolean aceitarNoSolo(IsoZombie zumbi, HandWeapon arma, float vida) {
        if (!limiteNoSolo(zumbi)) {
            return false;
        }
        GolpeDoSolo g = DO_SOLO.get();
        float aplicado = GoreCorte.danoNoVanilla(arma, new float[] {g.limitado});
        g.aceito = !GoreCorte.letalPelaConta(vida, aplicado) && sobraNoFio(vida - aplicado);
        return g.aceito;
    }

    static float danoDoSolo(IsoZombie zumbi, float dano) {
        GolpeDoSolo g = DO_SOLO.get();
        float aplicado = zumbi != null && g.zumbi == zumbi && g.aceito && g.dano == dano ? g.limitado : dano;
        g.zumbi = null;
        g.limitado = Float.NaN;
        g.aceito = false;
        return aplicado;
    }

    static float noClienteQueBate(IsoZombie zumbi, HandWeapon arma, IsoPlayer atacante, float dano) {
        if (!atacante.isLocalPlayer() || !GoreCorte.ativo() || !GoreCorte.livre || zumbi.isInvulnerable()
                || zumbi.isOnlyJawStab() && !zumbi.isCloseKilled()) {
            return dano;
        }
        String categoria = GoreGolpe.categoria(arma);
        if (arma.isRanged() || !GorePartes.temTabela(categoria)) {
            return dano;
        }
        boolean local = !GoreRede.remoto(zumbi);
        boolean critico = atacante.isCriticalHit();
        boolean noChao = noChaoAntesDoGolpe(zumbi.isOnFloor(), zumbi.isCrawling(), zumbi.isKnockedDown(), false);
        GoreDano.Arma daArma = GoreDano.daArma(arma);
        String reacao = atacante.getVariableString(REACAO_DO_ATAQUE);
        float vida = zumbi.getHealth();
        Previsao p = prever(chance(arma.getFullType()), arma, categoria, arma.isTwoHandWeapon(), false, GoreGolpe.pisao(atacante, zumbi),
                daArma == null ? null : daArma.mecanismo(), GoreFerida.gume(arma), reacao, noChao, critico, GoreVivo.pernaDoCorpo(zumbi),
                GoreVivo.cinturaDoCorpo(zumbi), local, vida, dano, sortear());
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_viva_prevista", String.format(Locale.ROOT, "z=%d|sorteio=%d|motivo=%s|local=%s|critico=%s|no_chao=%s|reacao=%s"
                    + "|energia=%.3f|vida=%.4f|aplicado=%.4f|chance=%.3f", zumbi.getOnlineID(), p.sorteio(), p.motivo() == null ? "-" : p.motivo(), local, critico,
                    noChao, reacao == null || reacao.isEmpty() ? "-" : reacao, dano, vida, GoreCorte.danoNoVanilla(arma, new float[] {p.aplicado()}), chance(arma.getFullType())));
        }
        if (p.sorteio() == 0) {
            RECUSADAS.merge(p.motivo(), 1, Integer::sum);
            return dano;
        }
        PREVISTAS.put(zumbi, new long[] {p.sorteio(), System.currentTimeMillis()});
        previstas++;
        if (p.aplicado() != dano) {
            limitadas++;
        }
        return p.aplicado();
    }

    static int tirar(IsoZombie zumbi) {
        long[] prevista = zumbi == null || PREVISTAS.isEmpty() ? null : PREVISTAS.remove(zumbi);
        if (prevista == null) {
            return 0;
        }
        if (System.currentTimeMillis() - prevista[1] > VALIDADE_MS) {
            vencidas++;
            return 0;
        }
        avisadas++;
        return (int) prevista[0];
    }

    static long doAviso(Object[] doCliente) {
        return doCliente != null && doCliente.length > GoreCorte.SORTEIO_NO_AVISO && doCliente[GoreCorte.SORTEIO_NO_AVISO] instanceof Integer s
                ? s.longValue() : 0L;
    }
}
