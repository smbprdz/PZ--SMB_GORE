package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import se.krka.kahlua.vm.KahluaTable;
import se.krka.kahlua.vm.KahluaTableIterator;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.types.HandWeapon;
import zombie.iso.IsoCell;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.world.moddata.GlobalModData;

public final class GoreRastejo {
    static final String TABELA = "SMBGORE_rastejo";
    static final int MAXIMO_NA_TABELA = 20000;
    static final String ROUPA_DA_KATE = "Kate";
    static final float RASGADA_NO_NATO = 0.60f;
    static final float DERRAMADA_NO_NATO = 0.25f;
    static final int CANAL_DO_PONTO = 472;
    static final int CANAL_DO_OSSO = 473;
    static final int CANAL_DA_FRACAO = 360;
    static final long VALIDADE_DO_GOLPE = 10000L;
    static final long SEMENTE_DO_CORPO = 0x4E47AL;
    static final long SEMENTE_DO_COTO = 0x8A5EL;
    static final String NATO = "nato";
    static final String NATO_DO_CORPO = "nato_do_corpo";
    static final String LAMINA = "lamina";
    static final String GOLPE = "golpe";
    static final String CARRO = "carro";
    static final String QUEDA = "queda";
    private static final Map<IsoZombie, Golpe> GOLPES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, String> NATOS_NO_CORPO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, Integer> CAUSAS = new ConcurrentHashMap<>();
    private static volatile long natos;
    private static volatile long corposMarcados;
    private static volatile long corposDesmarcados;
    private static volatile long levantaramPelaMetade;
    private static volatile long cotosDaLamina;
    private static volatile long kates;
    private static volatile long cheia;
    private static volatile long falhas;
    private static volatile long viradosDeBrucos;
    private static volatile String ultimaFalha = "";

    private GoreRastejo() {
    }

    record Golpe(String causa, boolean fina, boolean direitaNaLamina, long semente, float deX, float deY, long quando) {
    }

    static String contagem() {
        return "rastejo_natos=" + natos + " rastejo_corpos_marcados=" + corposMarcados + " rastejo_corpos_desmarcados=" + corposDesmarcados
                + " rastejo_levantaram_pela_metade=" + levantaramPelaMetade + " rastejo_cotos_da_lamina=" + cotosDaLamina
                + " rastejo_kates=" + kates + " rastejo_causas=" + CAUSAS.toString().replace(" ", "") + " rastejo_tabela_cheia=" + cheia
                + " rastejo_virados_de_brucos=" + viradosDeBrucos + " rastejo_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " rastejo_ultima_falha=" + ultimaFalha);
    }

    static String borda(long semente) {
        float u = GoreSemente.uniforme(semente, GoreCorte.CANAL_DA_BORDA);
        return u < RASGADA_NO_NATO ? GoreCorteLivre.BORDA_RASGADA
                : u < RASGADA_NO_NATO + DERRAMADA_NO_NATO ? GoreCorteLivre.BORDA_DERRAMADA : GoreCorteLivre.BORDA_LIMPA;
    }

    static float fracao(long semente) {
        int pontos = GoreCorteLivre.PONTO_MAXIMO_DA_CINTURA;
        return (1 + Math.min(pontos - 1, (int) (GoreSemente.uniforme(semente, CANAL_DO_PONTO) * pontos))) / 10.0f;
    }

    static String marca(long semente) {
        return GoreCorteLivre.marcaDaCintura(fracao(semente), false, borda(semente), semente);
    }

    static boolean natoNoCorpo(boolean humano, boolean esqueleto, boolean fakeDead, boolean crawling, boolean marcado, String roupa) {
        return humano && !esqueleto && fakeDead && crawling && !marcado && !ROUPA_DA_KATE.equals(roupa);
    }

    static boolean nato(boolean canWalk, boolean marcado, boolean wasFakeDead, String roupa, boolean visto) {
        return !canWalk && !marcado && !wasFakeDead && !visto && !ROUPA_DA_KATE.equals(roupa);
    }

    static String causa(Golpe golpe, long agora) {
        return golpe == null || agora - golpe.quando() >= VALIDADE_DO_GOLPE ? QUEDA : golpe.causa();
    }

    static GoreFerida.Corte coto(Golpe golpe) {
        long s = golpe.semente();
        boolean direita = (GoreSemente.uniforme(s, GorePartes.CANAL_LADO) < GorePartes.LADO_DA_LAMINA) == golpe.direitaNaLamina();
        boolean canela = GoreSemente.uniforme(s, CANAL_DO_OSSO) < (golpe.fina() ? GorePartes.CANELA_FINA : GorePartes.CANELA_PESADA);
        return new GoreFerida.Corte("Bip01_" + (direita ? "R" : "L") + (canela ? "_Calf" : "_Thigh"),
                0.25f + 0.5f * GoreSemente.uniforme(s, CANAL_DA_FRACAO), 1.0f);
    }

    static boolean marcado(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual v = corpo.get(i);
            String nome = v == null ? null : v.getClothingItemName();
            if (GoreVivo.marcaDeCinturaDoCorpo(nome) || GoreVivo.marcaDePernaDoCorpo(nome)) {
                return true;
            }
        }
        return false;
    }

    static boolean marcado(IsoZombie zumbi) {
        return GoreVivo.pernaDoCorpo(zumbi) || GoreVivo.cinturaDoCorpo(zumbi);
    }

    static boolean precisaVirar(boolean vivo, boolean rastejando, boolean deBrucos, boolean reanimando) {
        return vivo && rastejando && !deBrucos && !reanimando;
    }

    static boolean deBrucos(IsoZombie zumbi) {
        if (zumbi == null || GameServer.server || !precisaVirar(!zumbi.isDead(), zumbi.isCrawling(), zumbi.isFallOnFront(), zumbi.isReanimate())
                || GoreRede.remoto(zumbi) || !marcado(zumbi)) {
            return false;
        }
        zumbi.setFallOnFront(true);
        viradosDeBrucos++;
        return true;
    }

    static int deBrucos(List<IsoZombie> zumbis) {
        int virados = 0;
        for (int i = 0; zumbis != null && i < zumbis.size(); i++) {
            virados += deBrucos(zumbis.get(i)) ? 1 : 0;
        }
        return virados;
    }

    static void deBrucosNoCliente() {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        deBrucos(celula == null ? null : celula.getZombieList());
    }

    static void anotarGolpe(IsoZombie zumbi, boolean lamina, boolean fina, boolean direitaNaLamina, long semente, float deX, float deY) {
        if (GoreRede.autoridade() && zumbi != null) {
            GOLPES.put(zumbi, new Golpe(lamina ? LAMINA : GOLPE, fina, direitaNaLamina, semente, deX, deY, System.currentTimeMillis()));
        }
    }

    static void anotarCarro(IsoZombie zumbi) {
        if (GameServer.server && zumbi != null) {
            GOLPES.put(zumbi, new Golpe(CARRO, false, false, 0L, zumbi.getX(), zumbi.getY(), System.currentTimeMillis()));
        }
    }

    static void depoisDoGolpe(IsoZombie zumbi, HandWeapon arma) {
        try {
            if (!GoreRede.autoridade() || zumbi == null || zumbi.isDead() || !zumbi.isBecomeCrawler() || !zumbi.isCanWalk() || zumbi.isCrawling()
                    || zumbi.persistentId == 0 || !GoreCorteCadaver.lamina(arma) || marcado(zumbi)) {
                return;
            }
            long agora = System.currentTimeMillis();
            Golpe golpe = GOLPES.get(zumbi);
            if (golpe == null || !LAMINA.equals(causa(golpe, agora))) {
                golpe = new Golpe(LAMINA, false, false, GoreSemente.doZumbi(zumbi) ^ agora, zumbi.getX(), zumbi.getY(), agora);
            }
            GoreCorte.aplicarLivre(zumbi, coto(golpe), GoreCorte.Classe.CORPO, 1.0f, golpe.semente() ^ SEMENTE_DO_COTO, golpe.deX(),
                    golpe.deY(), null);
            if (!GoreVivo.pernaDoCorpo(zumbi)) {
                return;
            }
            cotosDaLamina++;
            registrar(GlobalModData.instance.getOrCreate(TABELA), Integer.toString(zumbi.persistentId), LAMINA);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void noTique(IsoZombie zumbi, String anterior, KahluaTable vivos) {
        try {
            if (!GoreRede.autoridade() || zumbi == null || zumbi.isDead() || zumbi.isCanWalk() || zumbi.persistentId == 0) {
                return;
            }
            deBrucos(zumbi);
            KahluaTable rastejo = GlobalModData.instance.getOrCreate(TABELA);
            String chave = Integer.toString(zumbi.persistentId);
            if (rastejo.rawget(chave) != null) {
                return;
            }
            if (marcado(zumbi)) {
                if (anterior == null && zumbi.wasFakeDead() && GoreVivo.cinturaDoCorpo(zumbi)) {
                    levantouPelaMetade(zumbi, rastejo, chave);
                }
                return;
            }
            if (anterior != null) {
                if (!anterior.endsWith("#1")) {
                    registrar(rastejo, chave, causa(GOLPES.remove(zumbi), System.currentTimeMillis()));
                }
                return;
            }
            if (vivos.rawget(chave) == null) {
                natoNoZumbi(zumbi, rastejo, chave);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void naChegada(IsoZombie zumbi) {
        if (GameServer.server && zumbi != null && !GoreVivo.conhecido(zumbi)) {
            noTique(zumbi, null, GlobalModData.instance.getOrCreate(GoreVivo.TABELA));
        }
    }

    static void natoNoZumbi(IsoZombie zumbi, KahluaTable rastejo, String chave) {
        if (ROUPA_DA_KATE.equals(zumbi.getOutfitName())) {
            kates++;
            registrar(rastejo, chave, ROUPA_DA_KATE);
            return;
        }
        if (!nato(zumbi.isCanWalk(), false, zumbi.wasFakeDead(), zumbi.getOutfitName(), false)) {
            return;
        }
        String marca = marca(GoreSemente.doZumbi(zumbi) ^ (long) zumbi.persistentId * 0x9E3779B97F4A7C15L);
        if (marca == null || !GoreVivo.aplicar(zumbi, marca + "##1") || !GoreVivo.cinturaDoCorpo(zumbi)) {
            return;
        }
        natos++;
        registrar(rastejo, chave, NATO);
    }

    static void levantouPelaMetade(IsoZombie zumbi, KahluaTable rastejo, String chave) {
        GoreCorteLivre.Pedido pedido = GoreCorteLivre.pedidosDoVisual(zumbi.getHumanVisual()).stream()
                .filter(p -> GoreCorteLivre.OSSO_DA_CINTURA.equals(p.osso()) && !p.parte()).findFirst().orElse(null);
        if (pedido != null && GoreCorte.tirarDoMembro(zumbi, GoreCorte.roupasDaCintura(pedido.fracao()))) {
            GoreVisual.trocar(zumbi, GoreVisual.EVENTO_VIVO);
        }
        levantaramPelaMetade++;
        registrar(rastejo, chave, NATO_DO_CORPO);
    }

    static void ficaComoEsta(IsoDeadBody corpo) {
        NATOS_NO_CORPO.remove(corpo);
    }

    public static void noCorpo(Object objeto) {
        try {
            if (GameClient.client || !GoreChave.ligado() || !(objeto instanceof IsoDeadBody corpo)) {
                return;
            }
            HumanVisual visual = corpo.getHumanVisual();
            String marcaDoNato = NATOS_NO_CORPO.get(corpo);
            boolean deveSer = visual != null && !corpo.isSkeleton() && corpo.isFakeDead() && corpo.isCrawling();
            if (marcaDoNato != null) {
                if (!deveSer && tirar(visual, marcaDoNato)) {
                    NATOS_NO_CORPO.remove(corpo);
                    corposDesmarcados++;
                }
                return;
            }
            if (!natoNoCorpo(visual != null, corpo.isSkeleton(), corpo.isFakeDead(), corpo.isCrawling(), marcado(visual),
                    visual == null ? null : corpo.getOutfitName())) {
                return;
            }
            long semente = GoreSemente.misturar((long) (corpo.getX() * 1000.0f), (long) (corpo.getY() * 1000.0f), (long) corpo.getZ(),
                    visual.getSkinTextureIndex(), SEMENTE_DO_CORPO ^ System.identityHashCode(visual));
            String marca = marca(semente);
            if (marca != null && GoreCorteLivre.colocar(visual, marca)) {
                NATOS_NO_CORPO.put(corpo, marca);
                corposMarcados++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean tirar(HumanVisual visual, String marca) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        boolean tirou = corpo != null && corpo.removeIf(v -> v != null && marca.equals(v.getClothingItemName()));
        if (tirou) {
            GoreCorteLivre.acertarBorda(visual);
        }
        return tirou;
    }

    static void registrar(KahluaTable rastejo, String chave, String causa) {
        CAUSAS.merge(causa, 1, Integer::sum);
        if (rastejo.rawget(chave) != null || contar(rastejo) < MAXIMO_NA_TABELA) {
            rastejo.rawset(chave, causa);
        } else {
            cheia++;
        }
    }

    private static int contar(KahluaTable tabela) {
        int n = 0;
        KahluaTableIterator it = tabela.iterator();
        while (it.advance()) {
            n++;
        }
        return n;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
