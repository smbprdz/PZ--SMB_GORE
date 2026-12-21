package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.GameTime;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.inventory.InventoryItem;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class GoreCarrega {
    static final long AMOSTRA_MS = 250L;
    static final long SUJAR_A_CADA_MS = 3000L;
    static final float ANDAR_PARA_SUJAR = 0.6f;
    static final int SUJADAS_POR_CARGA = 10;
    static final float PASSO_DO_PINGO = 0.55f;
    static final float PINGO_MAIS_LONGE = 3.0f;
    static final float PARTE_SANGRA = 3.0f;
    static final float MAO_AO_LADO = 0.22f;
    static final float MAO_A_FRENTE = 0.12f;
    static final float FRESCOR_MINIMO = 0.05f;
    static final float ANDOU_MINIMO = 0.05f;
    static final float SALTO = 1.0f;
    static final float VELOCIDADE_MAXIMA = 10.0f;
    static final int CANAL = 5600;
    static final int CANAL_DO_ARRASTO = 3;
    static final int CANAL_DA_CARGA = 4;
    static final BloodBodyPartType[] DO_ARRASTO = {BloodBodyPartType.Hand_L, BloodBodyPartType.Hand_R};
    static final BloodBodyPartType[] DO_ARRASTO_FORTE = {BloodBodyPartType.ForeArm_L, BloodBodyPartType.ForeArm_R};
    static final BloodBodyPartType[] DA_MAO_DIREITA = {BloodBodyPartType.Hand_R, BloodBodyPartType.ForeArm_R};
    static final BloodBodyPartType[] DA_MAO_ESQUERDA = {BloodBodyPartType.Hand_L, BloodBodyPartType.ForeArm_L};
    static final BloodBodyPartType[] DO_CORPO_NO_COLO = {BloodBodyPartType.Hand_L, BloodBodyPartType.Hand_R, BloodBodyPartType.Torso_Upper};
    private static final Map<IsoZombie, GoreTrilha.Trilha> RASTROS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoPlayer, Mao> MAOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long ultimaAmostraMs;
    private static volatile long arrastosComSangue;
    private static volatile long marcasDoArrasto;
    private static volatile long cargasComSangue;
    private static volatile long cargasNoBolso;
    private static volatile long pingos;
    private static volatile long pingosSemChao;
    private static volatile long sujadas;
    private static volatile long sincronizadas;
    private static volatile long teto;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreCarrega() {
    }

    static final class Sujeira {
        Object fonte;
        float andado;
        long ultimaMs;
        int sujadas;
        long sorteios;
    }

    static final class Mao {
        boolean ancorada;
        float x;
        float y0;
        float x0;
        long quandoMs;
        float y;
        int andar;
        float andado;
        long gotas;
        final Sujeira doArrasto = new Sujeira();
        final Sujeira daCarga = new Sujeira();
    }

    static String contagem() {
        return "carrega_arrastos_com_sangue=" + arrastosComSangue + " carrega_marcas_do_arrasto=" + marcasDoArrasto + " carrega_cargas_com_sangue="
                + cargasComSangue + " carrega_cargas_no_bolso=" + cargasNoBolso + " carrega_pingos=" + pingos + " carrega_pingos_sem_chao=" + pingosSemChao + " carrega_sujadas=" + sujadas
                + " carrega_sincronizadas=" + sincronizadas + " carrega_teto=" + teto + " carrega_rastros=" + RASTROS.size() + " carrega_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " carrega_ultima_falha=" + ultimaFalha);
    }

    static float horasDaParte(float minutosPorDia, long sangraMs) {
        if (minutosPorDia <= 0.0f || sangraMs <= 0L) {
            return 0.0f;
        }
        float msPorHora = minutosPorDia * 60000.0f / 24.0f;
        return sangraMs * PARTE_SANGRA / msPorHora;
    }

    static float frescorDaParte(float idadeHoras, float janelaHoras) {
        if (janelaHoras <= 0.0f || idadeHoras < 0.0f) {
            return 0.0f;
        }
        return Math.max(0.0f, 1.0f - idadeHoras / janelaHoras);
    }

    static boolean ehParte(String tipo) {
        return tipo != null && tipo.startsWith(GoreParte.PREFIXO_DO_ITEM);
    }

    static float frescor(InventoryItem item, long agoraMs) {
        if (item == null) {
            return 0.0f;
        }
        IsoDeadBody corpo = item.getDeadBodyObject();
        float doRegistro = GorePocaViva.resta(corpo, agoraMs);
        if (doRegistro > 0.0f || corpo == null || !ehParte(item.getFullType()) || corpo.getDeathTime() < 0.0f) {
            return doRegistro;
        }
        GameTime tempo = GameTime.getInstance();
        return frescorDaParte((float) tempo.getWorldAgeHours() - corpo.getDeathTime(), horasDaParte(tempo.getMinutesPerDay(), GoreManchas.sangraPorMs()));
    }

    static float passoDoPingo(float frescor) {
        return PASSO_DO_PINGO + (PINGO_MAIS_LONGE - PASSO_DO_PINGO) * (1.0f - Math.max(0.0f, Math.min(1.0f, frescor)));
    }

    static float intensidadeDoArrasto(float frescor) {
        return GoreTrilha.PISO + (1.0f - GoreTrilha.PISO) * Math.max(0.0f, Math.min(1.0f, frescor));
    }

    static float saltoAte(long passouMs) {
        return Math.max(SALTO, VELOCIDADE_MAXIMA * Math.max(0L, passouMs) / 1000.0f);
    }

    static float andar(Mao m, float x, float y, int andar, long agoraMs) {
        long passou = agoraMs - m.quandoMs;
        if (!m.ancorada || m.andar != andar) {
            m.ancorada = true;
            m.x = x;
            m.y = y;
            m.x0 = x;
            m.y0 = y;
            m.andar = andar;
            m.quandoMs = agoraMs;
            return 0.0f;
        }
        float d = (float) Math.hypot(x - m.x, y - m.y);
        if (d > saltoAte(passou)) {
            m.x = x;
            m.y = y;
            m.x0 = x;
            m.y0 = y;
            m.quandoMs = agoraMs;
            return 0.0f;
        }
        if (d < ANDOU_MINIMO) {
            return 0.0f;
        }
        m.x0 = m.x;
        m.y0 = m.y;
        m.x = x;
        m.y = y;
        m.quandoMs = agoraMs;
        return d;
    }

    static int pingosDevidos(Mao m, float andou, float frescor) {
        m.andado += andou;
        float passo = passoDoPingo(frescor);
        int n = 0;
        while (m.andado >= passo && n < 4) {
            m.andado -= passo;
            n++;
        }
        if (m.andado >= passo) {
            m.andado = 0.0f;
        }
        return n;
    }

    static void andou(Mao m, float andou) {
        m.doArrasto.andado += andou;
        m.daCarga.andado += andou;
    }

    static void tocar(Sujeira s, Object fonte) {
        if (s.fonte == fonte) {
            return;
        }
        s.fonte = fonte;
        s.andado = fonte == null ? 0.0f : ANDAR_PARA_SUJAR;
        s.ultimaMs = 0L;
        s.sujadas = 0;
        s.sorteios = 0L;
    }

    static boolean deveSujar(Sujeira s, long agoraMs, float frescor, long semente) {
        if (s.fonte == null || s.sujadas > 0 && agoraMs - s.ultimaMs < SUJAR_A_CADA_MS && agoraMs >= s.ultimaMs || s.sujadas >= SUJADAS_POR_CARGA
                || s.andado < ANDAR_PARA_SUJAR) {
            return false;
        }
        return GoreSemente.uniforme(semente, CANAL + 7) < 0.35f + 0.65f * Math.max(0.0f, Math.min(1.0f, frescor));
    }

    static boolean amostra(Sujeira s, Object fonte, long chave, int canal, long agoraMs, float frescor) {
        tocar(s, fonte);
        long semente = GoreSemente.misturar(chave, 0x5A7E, s.sorteios++, s.sujadas, canal);
        if (!deveSujar(s, agoraMs, frescor, semente)) {
            return false;
        }
        s.sujadas++;
        s.ultimaMs = agoraMs;
        s.andado = 0.0f;
        return true;
    }

    static List<IsoPlayer> jogadores() {
        List<IsoPlayer> lista = new ArrayList<>();
        if (GameServer.server) {
            synchronized (GameServer.IDToPlayerMap) {
                lista.addAll(GameServer.IDToPlayerMap.values());
            }
            return lista;
        }
        for (IsoPlayer p : IsoPlayer.players) {
            if (p != null) {
                lista.add(p);
            }
        }
        return lista;
    }

    static GoreTrilha.Trilha trilha(IsoZombie corpo, float frescor, long agoraMs) {
        synchronized (RASTROS) {
            GoreTrilha.Trilha t = RASTROS.get(corpo);
            if (t == null) {
                long semente = GoreSemente.misturar(GoreRede.chave(corpo), 0xA77A, (long) (corpo.getX() * 16.0f), (long) (corpo.getY() * 16.0f), 2);
                t = new GoreTrilha.Trilha(semente, frescor > 0.5f ? GoreCorteLivre.BORDA_DERRAMADA : GoreCorteLivre.BORDA_RASGADA,
                        intensidadeDoArrasto(frescor), agoraMs);
                RASTROS.put(corpo, t);
            }
            return t;
        }
    }

    static void sujar(IsoPlayer p, Sujeira s, Object fonte, int canal, long agoraMs, float frescor, BloodBodyPartType[] partes, BloodBodyPartType[] fortes) {
        tocar(s, fonte);
        if (!GoreSangue.sangueLigado() || !amostra(s, fonte, GoreRede.chave(p), canal, agoraMs, frescor)) {
            return;
        }
        boolean mudou = false;
        for (BloodBodyPartType parte : partes) {
            if (GoreSangueNaRoupa.muda(p, parte)) {
                p.addBlood(parte, false, false, false);
                mudou = true;
            }
        }
        if (fortes != null && frescor > 0.5f && s.sujadas % 2 == 0) {
            for (BloodBodyPartType parte : fortes) {
                if (GoreSangueNaRoupa.muda(p, parte)) {
                    p.addBlood(parte, false, false, false);
                    mudou = true;
                }
            }
        }
        sujadas++;
        if (mudou && GameServer.server) {
            p.syncVisuals();
            sincronizadas++;
        }
    }

    static void pingar(IsoPlayer p, Mao m, int quantos, float lado, long agoraMs) {
        float fx = p.getForwardDirectionX();
        float fy = p.getForwardDirectionY();
        int andar = PZMath.fastfloor(p.getZ());
        for (int i = 0; i < quantos; i++) {
            float k = (i + 1.0f) / quantos;
            float cx = m.x0 + (m.x - m.x0) * k;
            float cy = m.y0 + (m.y - m.y0) * k;
            long semente = GoreSemente.misturar(GoreRede.chave(p), 0x9161, m.gotas++, (long) (cx * 16.0f), (long) (cy * 16.0f));
            if (!GoreTrilha.admitir(agoraMs)) {
                teto++;
                continue;
            }
            float frente = MAO_A_FRENTE + 0.08f * (GoreSemente.uniforme(semente, CANAL) - 0.5f);
            float aoLado = lado * MAO_AO_LADO + 0.06f * (GoreSemente.uniforme(semente, CANAL + 1) - 0.5f);
            float x = cx + fx * frente - fy * aoLado;
            float y = cy + fy * frente + fx * aoLado;
            int tipo = (int) (GoreSemente.uniforme(semente, CANAL + 2) * GoreManchas.PEQUENAS * 0.999f);
            if (GoreManchas.pousarNaTrilha(cx, cy, x, y, andar, tipo, 0)) {
                pingos++;
            } else {
                pingosSemChao++;
            }
        }
    }

    static float ladoDoItem(IsoPlayer p, InventoryItem item) {
        boolean direita = item == p.getPrimaryHandItem();
        boolean esquerda = item == p.getSecondaryHandItem();
        return direita && esquerda ? 0.0f : direita ? 1.0f : -1.0f;
    }

    public static void tique() {
        long agora = System.currentTimeMillis();
        if (agora - ultimaAmostraMs < AMOSTRA_MS && agora >= ultimaAmostraMs) {
            return;
        }
        ultimaAmostraMs = agora;
        if (!GoreRede.autoridade() || !GoreChave.ligado()) {
            return;
        }
        long relogioDoGore = GoreTempo.comecar();
        try {
            boolean noChao = GoreManchas.ligado() && GoreManchas.nivel() > 1 && GoreManchas.sangraPorMs() > 0L;
            float fator = noChao ? GoreTrilha.fator(GoreManchas.nivel(), GoreOpcoes.fatorDasManchas()) : 0.0f;
            List<GoreTrilha.Marca> saida = new ArrayList<>();
            for (IsoPlayer p : jogadores()) {
                if (p == null || p.isDead() || p.getCurrentSquare() == null) {
                    continue;
                }
                Mao m;
                synchronized (MAOS) {
                    m = MAOS.computeIfAbsent(p, k -> new Mao());
                }
                float andou = andar(m, p.getX(), p.getY(), PZMath.fastfloor(p.getZ()), agora);
                andou(m, andou);
                boolean comSangue = false;
                IsoZombie arrastado = null;
                if (p.isDraggingCorpse() && p.getGrapplingTarget() instanceof IsoZombie corpo) {
                    float f = GorePocaViva.resta(corpo, agora);
                    if (f > FRESCOR_MINIMO) {
                        comSangue = true;
                        arrastado = corpo;
                        arrastosComSangue++;
                        if (fator > 0.0f && corpo.getCurrentSquare() != null) {
                            int antes = saida.size();
                            GoreTrilha.avancarNovo(trilha(corpo, f, agora), corpo.getX(), corpo.getY(), PZMath.fastfloor(corpo.getZ()),
                                    intensidadeDoArrasto(f), fator, saida);
                            marcasDoArrasto += saida.size() - antes;
                        }
                        sujar(p, m.doArrasto, corpo, CANAL_DO_ARRASTO, agora, f, DO_ARRASTO, DO_ARRASTO_FORTE);
                    } else {
                        RASTROS.remove(corpo);
                    }
                }
                if (arrastado == null) {
                    tocar(m.doArrasto, null);
                }
                InventoryItem primeira = p.getPrimaryHandItem();
                InventoryItem segunda = p.getSecondaryHandItem();
                float melhor = 0.0f;
                float lado = 0.0f;
                boolean naMao = false;
                InventoryItem segurado = null;
                for (InventoryItem item : new InventoryItem[] {primeira, segunda == primeira ? null : segunda}) {
                    float f = frescor(item, agora);
                    if (f > melhor) {
                        melhor = f;
                        lado = ladoDoItem(p, item);
                        naMao = true;
                        segurado = item;
                    }
                }
                List<InventoryItem> bolso = p.getInventory() == null ? null : p.getInventory().getItems();
                for (int i = 0; bolso != null && i < bolso.size(); i++) {
                    InventoryItem item = bolso.get(i);
                    if (item == null || item == primeira || item == segunda || !ehParte(item.getFullType())) {
                        continue;
                    }
                    float f = frescor(item, agora);
                    if (f > melhor) {
                        melhor = f;
                        lado = 0.0f;
                        naMao = false;
                        segurado = null;
                    }
                }
                if (melhor > FRESCOR_MINIMO) {
                    comSangue = true;
                    cargasComSangue++;
                    if (!naMao) {
                        cargasNoBolso++;
                    }
                    if (noChao && andou > 0.0f) {
                        pingar(p, m, pingosDevidos(m, andou, melhor), lado, agora);
                    }
                    if (naMao) {
                        sujar(p, m.daCarga, segurado, CANAL_DA_CARGA, agora, melhor, lado > 0.0f ? DA_MAO_DIREITA : lado < 0.0f ? DA_MAO_ESQUERDA : DO_CORPO_NO_COLO, null);
                    }
                }
                if (!naMao || melhor <= FRESCOR_MINIMO) {
                    tocar(m.daCarga, null);
                }
                if (!comSangue) {
                    m.andado = 0.0f;
                }
            }
            if (!saida.isEmpty()) {
                GoreTrilha.pintar(saida, agora);
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("carrega_tique", relogioDoGore);
        }
    }

    static void esquecer(IsoZombie corpo) {
        if (corpo != null) {
            RASTROS.remove(corpo);
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
