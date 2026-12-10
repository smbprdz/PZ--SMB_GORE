package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.SandboxOptions;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.core.physics.RagdollBodyPart;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreManchas {
    static final int PEQUENAS = 8;
    static final int MEDIAS = 8;
    static final int GRANDES = 5;
    static final float TEMPO_MINIMO = 0.03f;
    static final float ALTURA_EM_PE = 0.5f;
    static final float ORIGEM_NO_ZUMBI_ATE = 4.0f;
    static final float ALTURA_NO_CHAO = 0.2f;
    static final float PINGA_DESDE = 0.25f;
    static final int FILA_MAXIMA = 1600;
    static final String MODULO = "SMBGORE";
    static final String AVISO = "manchas";
    static final String GOLPE = "golpe";
    static final String CORTE = "corte";
    static final String MORTE = "morte";
    static final String RASTRO = "rastro";
    static final String ESTOURO = "estouro";
    static final String PEDACO = "pedaco";
    static final float ARRASTO_DO_PEDACO = 0.22f;
    static final float POCA_DO_PEDACO = 0.10f;
    static final float POCA_DO_PISAO = 0.35f;
    static final float PASSO_NA_PAREDE = 0.05f;
    static final float CHANCE_NA_PAREDE = 0.35f;
    static final String PAREDE = "overlay_blood_wall_01_";
    static final int SEM_PAREDE = 0;
    static final int PAREDE_OESTE = 1;
    static final int PAREDE_NORTE = 2;
    static final int BARRADO = 3;
    static final long SANGRA_POR_MS = 90000L;
    static final long BATIDAS_DA_SANGRIA = 3L;
    static final long JANELA_DE_GRAVACAO_MS = 150L;
    static final float PASSO_DO_RASTRO = 0.45f;
    static final int TETO_POR_SEGUNDO_PADRAO = 40;
    static final float PASSO_GRAVADO = 8.0f / 255.0f;
    static final int CAMADAS_PEQUENA = 1;
    static final int CAMADAS_MEDIA = 3;
    static final int CAMADAS_GRANDE = 3;
    static final int[] CAMADAS_DA_ESPESSURA = {1, 2, 3, 4};
    static final int ALCANCE_DA_ESPESSURA = 2;
    static final float LARGURA_DA_POCA = 0.55f;
    static final float JUNTA_FERIDAS = 0.3f;
    static final int ORIGENS_MAXIMAS = 3;
    static final float PESO_DO_COTO = 1.2f;
    static final String CORPO = "corpo";
    static final String FERIDA = "ferida";
    static final String POCAS = "pocas";
    static final int DO_SERVIDOR = 1;
    static final int DO_CLIENTE = 2;
    static final int DO_RASTRO = 4;
    static final int TETO_DO_RASTRO_POR_SEGUNDO = 20;
    static final int TETO_DO_CLIENTE_POR_SEGUNDO = 400;
    static final int TETO_DO_VOO_POR_SEGUNDO = 400;
    static final long ONDE_VALE_MS = 1500L;
    static final float ALCANCE_DA_POCA = 1.5f;
    static final float PESO_MAXIMO_DA_POCA = 64.0f;
    static final long POCAS_ESPERAM_MS = 15000L;
    private static final Object JANELA = new Object();
    private static final Object JANELA_DO_CLIENTE = new Object();
    private static long janelaDoClienteDesdeMs;
    private static int naJanelaDoCliente;
    private static volatile long tetoDoClienteAlcancado;
    private static final Object JANELA_DO_VOO = new Object();
    private static long janelaDoVooDesdeMs;
    private static int naJanelaDoVoo;
    private static volatile long tetoDoVooAlcancado;
    private static volatile long garantidas;
    private static final Object JANELA_DO_RASTRO = new Object();
    private static long janelaDoRastroDesdeMs;
    private static int naJanelaDoRastro;
    private static volatile long tetoDoRastroAlcancado;
    private static volatile long rastrosGarantidos;
    private static volatile long sangraPorMs = SANGRA_POR_MS;
    private static volatile float chanceNaParede = CHANCE_NA_PAREDE;
    private static volatile int tetoPorSegundo = TETO_POR_SEGUNDO_PADRAO;
    private static long janelaDesdeMs;
    private static int naJanela;
    private static volatile long tetoAlcancado;
    private static final List<Pendente> FILA = new ArrayList<>();
    private static final Map<IsoZombie, double[]> SANGRANDO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, long[]> BATIDAS_DO_CARRO = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long batidasDoCarro;
    private static volatile long batidasNoContato;
    private static volatile long batidasSemVaga;
    private static volatile long primeirasGarantidas;
    private static volatile long rastejantesQueSangram;
    private static volatile long rastrosSemVaga;
    private static volatile long sangriasVencidas;
    private static volatile long pocasDoCarro;
    private static final Map<IsoZombie, double[]> ONDE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<zombie.iso.objects.IsoDeadBody, Long> POCAS_ESPERADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean ligado = true;
    private static volatile long golpes;
    private static volatile long cortes;
    private static volatile long mortes;
    private static volatile long feridasQueSangram;
    private static volatile long pocasDeFerida;
    private static volatile long rastros;
    private static volatile long estouros;
    private static volatile long pedacos;
    private static volatile long avisos;
    private static volatile long recebidos;
    private static volatile long noZumbi;
    private static volatile long manchas;
    private static volatile long camadas;
    private static volatile long gravacoes;
    private static volatile long chunksInvalidados;
    private static volatile long janelaMsMaior;
    private static final Janela<IsoChunk, Camada> JANELAS = new Janela<>();
    private static volatile long naParede;
    private static volatile long semChao;
    private static volatile long descartadas;
    private static volatile long falhas;
    private static volatile long soParede;
    private static volatile long pocasPedidas;
    private static volatile long pocasRecebidas;
    private static volatile long pocasRepetidas;
    private static volatile long pocasRecusadas;
    private static volatile String ultimaFalha = "";

    record Respingo(int gotas, float alcance, float abertura, int medias) {
    }

    record Mancha(float frente, float lado, int tipo, float atraso, boolean voa, int espessura) {
        Mancha(float frente, float lado, int tipo, float atraso, boolean voa) {
            this(frente, lado, tipo, atraso, voa, -1);
        }
    }

    record Camada(float x, float y, float z, int tipo) {
    }

    interface Gravador<K, C> {
        void gravar(K chave, List<C> camadas, long janelaMs);
    }

    static final class Janela<K, C> {
        private final LinkedHashMap<K, Lote<C>> lotes = new LinkedHashMap<>();

        private static final class Lote<T> {
            final long desdeMs;
            final List<T> camadas = new ArrayList<>();

            Lote(long desdeMs) {
                this.desdeMs = desdeMs;
            }
        }

        synchronized void somar(K chave, C camada, long agoraMs) {
            lotes.computeIfAbsent(chave, k -> new Lote<>(agoraMs)).camadas.add(camada);
        }

        synchronized int pendentes() {
            int n = 0;
            for (Lote<C> l : lotes.values()) {
                n += l.camadas.size();
            }
            return n;
        }

        int gravar(long agoraMs, long janelaMs, boolean tudo, Gravador<K, C> gravador) {
            List<K> chaves = null;
            List<Lote<C>> prontos = null;
            synchronized (this) {
                if (lotes.isEmpty()) {
                    return 0;
                }
                Iterator<Map.Entry<K, Lote<C>>> it = lotes.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<K, Lote<C>> e = it.next();
                    if (tudo || agoraMs - e.getValue().desdeMs >= janelaMs || agoraMs < e.getValue().desdeMs) {
                        if (prontos == null) {
                            prontos = new ArrayList<>();
                            chaves = new ArrayList<>();
                        }
                        chaves.add(e.getKey());
                        prontos.add(e.getValue());
                        it.remove();
                    }
                }
            }
            if (prontos == null) {
                return 0;
            }
            for (int i = 0; i < prontos.size(); i++) {
                Lote<C> l = prontos.get(i);
                gravador.gravar(chaves.get(i), l.camadas, Math.max(0L, agoraMs - l.desdeMs));
            }
            return prontos.size();
        }
    }

    private static final class Pendente {
        float x;
        float y;
        float z;
        float dx;
        float dy;
        Mancha mancha;
        long quandoMs;
        int copias = 1;
        boolean soParede;
        float altura = ALTURA_EM_PE;
    }

    private GoreManchas() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static boolean ligado() {
        return ligado;
    }

    static void configurar(int rastroSegundos, boolean comParede, int teto) {
        sangraPorMs = Math.max(0, rastroSegundos) * 1000L;
        chanceNaParede = comParede ? CHANCE_NA_PAREDE : 0.0f;
        tetoPorSegundo = Math.max(1, teto);
    }

    static long sangraPorMs() {
        return sangraPorMs;
    }

    static float chanceNaParede() {
        return chanceNaParede;
    }

    static int tetoPorSegundo() {
        return tetoPorSegundo;
    }

    static int naFila() {
        synchronized (FILA) {
            return FILA.size();
        }
    }

    static boolean admitir(long agoraMs) {
        synchronized (JANELA) {
            if (agoraMs - janelaDesdeMs >= 1000L || agoraMs < janelaDesdeMs) {
                janelaDesdeMs = agoraMs;
                naJanela = 0;
            }
            if (naJanela >= tetoPorSegundo) {
                tetoAlcancado++;
                return false;
            }
            naJanela++;
            return true;
        }
    }

    static boolean cabeNaJanela(long agoraMs) {
        synchronized (JANELA) {
            if (agoraMs - janelaDesdeMs >= 1000L || agoraMs < janelaDesdeMs) {
                janelaDesdeMs = agoraMs;
                naJanela = 0;
            }
            return naJanela < tetoPorSegundo;
        }
    }

    static <K> long batidaNova(Map<K, long[]> mapa, K quem, long agoraMs) {
        synchronized (mapa) {
            long[] antes = mapa.get(quem);
            if (antes != null && !GorePneu.novoContato(antes[0], agoraMs)) {
                return 0L;
            }
            long n = antes == null ? 1L : antes[1] + 1L;
            mapa.put(quem, new long[] {agoraMs, n});
            return n;
        }
    }

    static long sangriaDaBatida(long fimAntes, long agoraMs, long passoMs, long tetoMs) {
        return Math.max(fimAntes, Math.min(agoraMs + tetoMs, Math.max(fimAntes, agoraMs) + passoMs));
    }

    static long sementeDaBatida(int zumbi, int carro, long n) {
        return GoreSemente.misturar(zumbi, carro, n, 0, 0xCA);
    }

    static boolean garanteAPrimeira(long n) {
        return n == 1L;
    }

    static Mancha primeiraNoChao(List<Mancha> plano) {
        for (Mancha m : plano) {
            if (m.espessura() != GoreSangueArte.SO_VOO) {
                return m;
            }
        }
        return null;
    }

    static void primeiraGarantida(IsoZombie zumbi, float deX, float deY, long semente) {
        float[] o = onde(zumbi);
        float[] d = direcao(o[0] - deX, o[1] - deY);
        float altura = altura(zumbi, parteBaixa(RagdollBodyPart.BODYPART_PELVIS));
        GoreAssinatura.Assinatura assinatura = GoreAssinatura.de(GoreCorte.Classe.CARRO, "carro", RagdollBodyPart.BODYPART_PELVIS.name(),
                Math.min(64.0f, (float) Math.hypot(o[0] - deX, o[1] - deY)), false);
        Mancha m = primeiraNoChao(GoreSangueArte.condensar(GoreSangueArte.eventoDoGolpe(GoreCorte.Classe.CARRO),
                planoDoGolpe(GoreCorte.Classe.CARRO, "carro", nivel(), semente, altura, assinatura), d[0], d[1], false,
                GoreSangueArte.pancada(GoreCorte.Classe.CARRO, "carro")));
        if (m == null) {
            return;
        }
        agendar(o[0], o[1], zumbi.getZ(), d[0], d[1], List.of(m), 0.0f, fontes(CORPO), false, altura);
        primeirasGarantidas++;
    }

    static long fimDoRastejante(double[] s, long sangraMs) {
        return s != null && s.length > 4 && s[4] > 0.0 ? (long) s[4] + sangraMs : 0L;
    }

    static boolean batidoPeloCarro(Object zumbi) {
        return zumbi != null && BATIDAS_DO_CARRO.containsKey(zumbi);
    }

    public static void batidaDoCarro(IsoZombie zumbi, float deX, float deY, int carro) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRede.autoridade() || !ligado || zumbi == null || nivel() <= 1) {
                return;
            }
            try {
                long agora = System.currentTimeMillis();
                long n = batidaNova(BATIDAS_DO_CARRO, zumbi, agora);
                if (n == 0L) {
                    batidasNoContato++;
                    return;
                }
                batidasDoCarro++;
                if (sangraPorMs > 0L) {
                    synchronized (SANGRANDO) {
                        double[] s = SANGRANDO.get(zumbi);
                        long fim = sangriaDaBatida(s == null ? 0L : (long) s[2], agora, sangraPorMs / BATIDAS_DA_SANGRIA, sangraPorMs);
                        if (s == null) {
                            SANGRANDO.put(zumbi, new double[] {zumbi.getX(), zumbi.getY(), fim, altura(zumbi, parteBaixa(RagdollBodyPart.BODYPART_PELVIS)), agora});
                        } else {
                            s[2] = fim;
                        }
                    }
                }
                long semente = sementeDaBatida(GoreRede.chave(zumbi), carro, n);
                if (!cabeNaJanela(agora)) {
                    batidasSemVaga++;
                    if (garanteAPrimeira(n)) {
                        primeiraGarantida(zumbi, deX, deY, semente);
                    }
                    return;
                }
                long golpesAntes = golpes;
                golpe(zumbi, deX, deY, GoreCorte.Classe.CARRO, "carro", semente, RagdollBodyPart.BODYPART_PELVIS);
                if (golpes != golpesAntes && GameServer.server) {
                    float[] o = onde(zumbi);
                    GorePneu.batidaMolha(GorePneu.carroPerto(deX, deY, carro), o[0], o[1], zumbi.getZ(), zumbi.isDead(), zumbi.isKnockedDown());
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("manchas_carro", relogioDoGore);
        }
    }

    static boolean admitirDoCliente(long agoraMs) {
        synchronized (JANELA_DO_CLIENTE) {
            if (agoraMs - janelaDoClienteDesdeMs >= 1000L || agoraMs < janelaDoClienteDesdeMs) {
                janelaDoClienteDesdeMs = agoraMs;
                naJanelaDoCliente = 0;
            }
            if (naJanelaDoCliente >= TETO_DO_CLIENTE_POR_SEGUNDO) {
                tetoDoClienteAlcancado++;
                return false;
            }
            naJanelaDoCliente++;
            return true;
        }
    }

    static boolean admitirVoo(long agoraMs) {
        synchronized (JANELA_DO_VOO) {
            if (agoraMs - janelaDoVooDesdeMs >= 1000L || agoraMs < janelaDoVooDesdeMs) {
                janelaDoVooDesdeMs = agoraMs;
                naJanelaDoVoo = 0;
            }
            if (naJanelaDoVoo >= TETO_DO_VOO_POR_SEGUNDO) {
                tetoDoVooAlcancado++;
                return false;
            }
            naJanelaDoVoo++;
            return true;
        }
    }

    static void garantir(long agoraMs) {
        synchronized (JANELA) {
            if (agoraMs - janelaDesdeMs >= 1000L || agoraMs < janelaDesdeMs) {
                janelaDesdeMs = agoraMs;
                naJanela = 0;
            }
            naJanela++;
            garantidas++;
        }
    }

    static boolean garantirRastro(long agoraMs) {
        synchronized (JANELA_DO_RASTRO) {
            if (agoraMs - janelaDoRastroDesdeMs >= 1000L || agoraMs < janelaDoRastroDesdeMs) {
                janelaDoRastroDesdeMs = agoraMs;
                naJanelaDoRastro = 0;
            }
            if (naJanelaDoRastro >= TETO_DO_RASTRO_POR_SEGUNDO) {
                tetoDoRastroAlcancado++;
                return false;
            }
            naJanelaDoRastro++;
        }
        synchronized (JANELA) {
            if (agoraMs - janelaDesdeMs >= 1000L || agoraMs < janelaDesdeMs) {
                janelaDesdeMs = agoraMs;
                naJanela = 0;
            }
            naJanela++;
        }
        rastrosGarantidos++;
        return true;
    }

    static boolean daPocaDoCorpo(Mancha m, int fontes) {
        return fontes == DO_SERVIDOR && (GoreSangueArte.ehNova(m) || GoreSangueArte.chaoDoJogo());
    }

    static int copiasDe(Mancha m, int fontes, long agoraMs) {
        if (m.espessura() == GoreSangueArte.SO_VOO) {
            return admitirVoo(agoraMs) ? 1 : 0;
        }
        if (daPocaDoCorpo(m, fontes)) {
            garantir(agoraMs);
            return 1;
        }
        if ((fontes & DO_RASTRO) != 0 && garantirRastro(agoraMs)) {
            return 1;
        }
        if (GoreSangueArte.compostas()) {
            return admitir(agoraMs) ? 1 : 0;
        }
        return copias(fontes, agoraMs);
    }

    static int fontes(String tipo) {
        return CORPO.equals(tipo) ? DO_SERVIDOR : FERIDA.equals(tipo) ? DO_CLIENTE : RASTRO.equals(tipo) ? DO_SERVIDOR | DO_CLIENTE | DO_RASTRO : DO_SERVIDOR | DO_CLIENTE;
    }

    static int copias(int fontes, long agoraMs) {
        int n = (fontes & DO_SERVIDOR) != 0 && admitir(agoraMs) ? 1 : 0;
        return n + ((fontes & DO_CLIENTE) != 0 && admitirDoCliente(agoraMs) ? 1 : 0);
    }

    static String contagem() {
        return "manchas_teto=" + tetoAlcancado + " manchas_golpes=" + golpes + " manchas_cortes=" + cortes + " manchas_mortes=" + mortes + " manchas_feridas_que_sangram=" + feridasQueSangram + " manchas_pocas_de_ferida=" + pocasDeFerida + " manchas_rastros=" + rastros
                + " manchas_estouros=" + estouros + " manchas_pedacos=" + pedacos + " manchas_avisos=" + avisos + " manchas_recebidos=" + recebidos + " manchas_no_zumbi=" + noZumbi + " manchas=" + manchas + " manchas_camadas=" + camadas + " manchas_gravacoes=" + gravacoes + " manchas_chunks_invalidados=" + chunksInvalidados + " manchas_janela_ms_maior=" + janelaMsMaior + " manchas_na_parede=" + naParede + " manchas_sem_chao="
                + semChao + " manchas_descartadas=" + descartadas + " manchas_falhas=" + falhas + " manchas_teto_do_cliente=" + tetoDoClienteAlcancado
                + " manchas_so_parede=" + soParede + " manchas_pocas_pedidas=" + pocasPedidas + " manchas_pocas_recebidas=" + pocasRecebidas
                + " manchas_pocas_repetidas=" + pocasRepetidas + " manchas_pocas_recusadas=" + pocasRecusadas
                + " manchas_teto_do_voo=" + tetoDoVooAlcancado + " manchas_garantidas=" + garantidas + " manchas_na_fila=" + naFila()
                + " manchas_batidas_do_carro=" + batidasDoCarro + " manchas_carro_no_contato=" + batidasNoContato + " manchas_carro_sem_vaga=" + batidasSemVaga
                + " manchas_carro_primeira_garantida=" + primeirasGarantidas + " manchas_rastejantes_que_sangram=" + rastejantesQueSangram
                + " manchas_rastros_sem_vaga=" + rastrosSemVaga + " manchas_rastros_garantidos=" + rastrosGarantidos + " manchas_teto_do_rastro=" + tetoDoRastroAlcancado + " manchas_sangrias_vencidas=" + sangriasVencidas + " manchas_pocas_do_carro=" + pocasDoCarro
                + (ultimaFalha.isEmpty() ? "" : " manchas_ultima_falha=" + ultimaFalha);
    }

    static Respingo doGolpe(GoreCorte.Classe classe, String categoria) {
        return switch (classe) {
            case PISTOLA -> new Respingo(7, 1.8f, 0.35f, 1);
            case FUZIL -> new Respingo(12, 2.8f, 0.3f, 2);
            case ESCOPETA -> new Respingo(24, 2.4f, 0.9f, 4);
            case CARRO -> new Respingo(16, 1.8f, 1.1f, 4);
            case CORPO -> switch (categoria == null ? "" : categoria) {
                case "Axe" -> new Respingo(14, 1.8f, 0.6f, 3);
                case "LongBlade" -> new Respingo(12, 1.9f, 0.45f, 2);
                case "Blunt" -> new Respingo(10, 0.8f, 1.6f, 2);
                case "SmallBlunt" -> new Respingo(7, 0.7f, 1.5f, 1);
                case "SmallBlade" -> new Respingo(5, 1.2f, 0.4f, 1);
                case "Spear" -> new Respingo(6, 1.3f, 0.35f, 1);
                case "Unarmed" -> new Respingo(0, 0.0f, 0.0f, 0);
                case GoreGolpe.PISAO -> new Respingo(6, 0.6f, 1.8f, 2);
                case GoreGolpe.PISAO_FUNDO -> new Respingo(9, 0.7f, 1.8f, 3);
                default -> new Respingo(6, 1.0f, 0.7f, 1);
            };
        };
    }

    static Respingo noNivel(Respingo r, int nivel) {
        float fator = switch (nivel) {
            case 1 -> 0.0f;
            case 2 -> 0.5f;
            case 4 -> 1.5f;
            case 5 -> 2.0f;
            default -> 1.0f;
        };
        return new Respingo(Math.round(r.gotas() * fator), r.alcance(), r.abertura(), fator == 0.0f ? 0 : r.medias());
    }

    static List<Mancha> planejar(Respingo r, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int medias = GoreOpcoes.escalarManchas(r.medias());
        for (int i = 0; i < medias; i++) {
            float frente = 0.1f + 0.5f * GoreSemente.uniforme(semente, 760 + i);
            float lado = (GoreSemente.uniforme(semente, 770 + i) * 2.0f - 1.0f) * 0.3f;
            int tipo = PEQUENAS + (int) (GoreSemente.uniforme(semente, 780 + i) * MEDIAS * 0.999f);
            lista.add(new Mancha(frente, lado, tipo, TEMPO_MINIMO + 0.08f * i, true));
        }
        int gotas = GoreOpcoes.escalarManchas(r.gotas());
        for (int i = 0; i < gotas; i++) {
            float distancia = r.alcance() * (0.2f + 0.8f * (float) Math.sqrt(GoreSemente.uniforme(semente, 700 + i)));
            float angulo = (GoreSemente.uniforme(semente, 730 + i) * 2.0f - 1.0f) * r.abertura();
            int tipo = (int) (GoreSemente.uniforme(semente, 790 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(distancia * (float) Math.cos(angulo), distancia * (float) Math.sin(angulo), tipo, TEMPO_MINIMO, true));
        }
        return lista;
    }

    static List<Mancha> respingoEmCone(int quantas, float alcance, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int gotas = GoreOpcoes.escalarManchas(quantas);
        for (int i = 0; i < gotas; i++) {
            float angulo = GoreSemente.noCone(i, gotas, semente, 1400);
            float distancia = alcance * (0.2f + 0.8f * (float) Math.sqrt(GoreSemente.uniforme(semente, 700 + i))) * (0.6f + 0.4f * (float) Math.cos(angulo));
            int tipo = (int) (GoreSemente.uniforme(semente, 790 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(distancia * (float) Math.cos(angulo), distancia * (float) Math.sin(angulo), tipo, TEMPO_MINIMO, true));
        }
        return lista;
    }

    static List<Mancha> anelEmCone(int quantas, float alcance, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int gotas = GoreOpcoes.escalarManchas(quantas);
        for (int i = 0; i < gotas; i++) {
            float angulo = GoreSemente.noCone(i, gotas, semente, 1500);
            float distancia = alcance * (0.25f + 0.75f * GoreSemente.uniforme(semente, 850 + i)) * (0.6f + 0.4f * (float) Math.cos(angulo));
            int tipo = i < 2 ? PEQUENAS + (int) (GoreSemente.uniforme(semente, 880 + i) * MEDIAS * 0.999f)
                    : (int) (GoreSemente.uniforme(semente, 880 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(distancia * (float) Math.cos(angulo), distancia * (float) Math.sin(angulo), tipo, TEMPO_MINIMO, true));
        }
        return lista;
    }

    static List<Mancha> anel(int quantas, float alcance, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int gotas = GoreOpcoes.escalarManchas(quantas);
        for (int i = 0; i < gotas; i++) {
            float angulo = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 820 + i));
            float distancia = alcance * (0.25f + 0.75f * GoreSemente.uniforme(semente, 850 + i));
            int tipo = i < 2 ? PEQUENAS + (int) (GoreSemente.uniforme(semente, 880 + i) * MEDIAS * 0.999f)
                    : (int) (GoreSemente.uniforme(semente, 880 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(distancia * (float) Math.cos(angulo), distancia * (float) Math.sin(angulo), tipo, TEMPO_MINIMO, true));
        }
        return lista;
    }

    static List<Mancha> poca(int grandes, int medias, float raio, float duracao, long semente, int canal) {
        List<Mancha> lista = new ArrayList<>();
        grandes = GoreOpcoes.escalarManchas(grandes);
        medias = GoreOpcoes.escalarManchas(medias);
        int total = grandes + medias;
        for (int i = 0; i < total; i++) {
            float passo = total <= 1 ? 0.0f : (float) i / (total - 1);
            float r = raio * (0.15f + 0.85f * passo) * (0.6f + 0.4f * GoreSemente.uniforme(semente, canal + i));
            float angulo = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, canal + 40 + i));
            int tipo = i < grandes ? PEQUENAS + MEDIAS + (int) (GoreSemente.uniforme(semente, canal + 80 + i) * GRANDES * 0.999f)
                    : PEQUENAS + (int) (GoreSemente.uniforme(semente, canal + 80 + i) * MEDIAS * 0.999f);
            lista.add(new Mancha(r * (float) Math.cos(angulo), r * (float) Math.sin(angulo), tipo,
                    0.3f + duracao * passo * passo, false, espessuraDaPoca(passo)));
        }
        return lista;
    }

    static List<Mancha> doCorte(GoreCorte.Decisao decisao, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int pulsos = GoreSangue.pulsosDoJorro(semente, decisao.destruido());
        float intervalo = 0.35f + 0.2f * GoreSemente.uniforme(semente, 401);
        for (int p = 0; p < pulsos; p++) {
            float forca = GoreSangue.forcaDoPulso(p, pulsos, 1.0f);
            Respingo r = new Respingo(Math.max(2, Math.round(6.0f * forca)), 0.6f + 1.0f * forca, 0.5f, forca > 0.5f ? 2 : 1);
            for (Mancha m : planejar(r, semente ^ (0x9E3779B97F4A7C15L * (p + 1)))) {
                lista.add(new Mancha(m.frente(), m.lado(), m.tipo(), m.atraso() + p * intervalo, m.voa()));
            }
        }
        boolean cabeca = "pescoco".equals(decisao.corte());
        lista.addAll(poca(cabeca ? 12 : 6, cabeca ? 8 : 5, cabeca ? 1.2f : 0.7f, cabeca ? 10.0f : 5.0f, semente, 900));
        if (decisao.explodido()) {
            lista.addAll(anel(16, 2.2f, semente));
        }
        return lista;
    }

    static List<Mancha> daMorte(long semente) {
        return poca(10, 12, 1.15f, 16.0f, semente, 1000);
    }

    static final float RAIO_DA_POCA_DO_CORPO = 0.75f;
    static final float RAIO_DA_POCA_NO_JOGO = 0.8f;
    static final int HALO_DA_POCA = 5;
    static final int SATELITES_DA_POCA = 4;

    static List<Mancha> sobOCorpo(long semente) {
        List<Mancha> lista = new ArrayList<>();
        boolean doJogo = GoreSangueArte.chaoDoJogo();
        float raio = doJogo ? RAIO_DA_POCA_NO_JOGO : RAIO_DA_POCA_DO_CORPO;
        for (Mancha m : poca(5, 7, raio, 9.0f, semente, 1000)) {
            lista.add(new Mancha(m.frente(), m.lado() * LARGURA_DA_POCA, m.tipo(), m.atraso(), false, m.espessura()));
        }
        if (doJogo) {
            acabamentoDaPoca(lista, raio, semente);
        }
        return lista;
    }

    static void acabamentoDaPoca(List<Mancha> lista, float raio, long semente) {
        int halo = GoreOpcoes.escalarManchas(HALO_DA_POCA);
        for (int i = 0; i < halo; i++) {
            float r = raio * (0.92f + 0.25f * GoreSemente.uniforme(semente, 1200 + i));
            float angulo = (float) (2.0 * Math.PI * (i + GoreSemente.uniforme(semente, 1210 + i)) / halo);
            int tipo = PEQUENAS + (int) (GoreSemente.uniforme(semente, 1220 + i) * MEDIAS * 0.999f);
            lista.add(new Mancha(r * (float) Math.cos(angulo), r * (float) Math.sin(angulo) * LARGURA_DA_POCA, tipo, 9.3f, false, 0));
        }
        int satelites = GoreOpcoes.escalarManchas(SATELITES_DA_POCA);
        for (int i = 0; i < satelites; i++) {
            float r = raio * (1.2f + 0.5f * GoreSemente.uniforme(semente, 1230 + i));
            float angulo = (float) (2.0 * Math.PI * (i + GoreSemente.uniforme(semente, 1240 + i)) / satelites);
            int tipo = (int) (GoreSemente.uniforme(semente, 1250 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(r * (float) Math.cos(angulo), r * (float) Math.sin(angulo) * LARGURA_DA_POCA, tipo, 9.3f, false, 1));
        }
    }

    static List<Mancha> daFerida(float peso, long semente, int canal) {
        float p = Math.max(0.3f, Math.min(1.5f, peso));
        return poca(1 + Math.round(2.0f * p), 2 + Math.round(3.0f * p), 0.22f + 0.3f * p, 5.0f + 6.0f * p, semente, canal);
    }

    static List<float[]> juntarOrigens(List<float[]> pontos) {
        List<float[]> juntas = new ArrayList<>();
        for (float[] p : pontos) {
            float[] perto = null;
            for (float[] j : juntas) {
                if (Math.hypot(j[0] - p[0], j[1] - p[1]) <= JUNTA_FERIDAS) {
                    perto = j;
                    break;
                }
            }
            if (perto == null) {
                juntas.add(new float[] {p[0], p[1], p[2], p[3]});
            } else {
                float soma = perto[3] + p[3];
                perto[0] = (perto[0] * perto[3] + p[0] * p[3]) / soma;
                perto[1] = (perto[1] * perto[3] + p[1] * p[3]) / soma;
                perto[3] = soma;
            }
        }
        juntas.sort((a, b) -> Float.compare(b[3], a[3]));
        return juntas.size() > ORIGENS_MAXIMAS ? new ArrayList<>(juntas.subList(0, ORIGENS_MAXIMAS)) : juntas;
    }

    static <T> List<T> feridasDaMorte(List<T> doZumbi, List<T> doCadaver) {
        return doZumbi.isEmpty() ? doCadaver : doZumbi;
    }

    static long fimDaFeridaAberta(List<GoreFeridaVisivel.Ferida> feridas, long agoraMs, long sangraMs) {
        float maior = 0.0f;
        for (GoreFeridaVisivel.Ferida f : feridas) {
            if (f != null && f.tipo() != GoreFeridaVisivel.PANCADA) {
                maior = Math.max(maior, f.nivel());
            }
        }
        return maior <= 0.0f || sangraMs <= 0L ? 0L : agoraMs + (long) (sangraMs * maior);
    }

    public static void pocaDoCadaver(IsoZombie zumbi, zombie.iso.objects.IsoDeadBody cadaver) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!ligado || zumbi == null || cadaver == null || nivel() <= 1) {
                return;
            }
            try {
                List<GoreFeridaVisivel.Ferida> feridas = feridasDaMorte(GoreFeridaVisivel.de(zumbi), GoreFeridaVisivel.de(cadaver));
                List<String> cortes = GoreCorte.cortesDe(zumbi);
                if (feridas.isEmpty() && cortes.isEmpty() && !GoreCorte.temGore(zumbi.getHumanVisual()) && !batidoPeloCarro(zumbi)) {
                    return;
                }
                if (feridas.isEmpty() && cortes.isEmpty() && GoreRede.autoridade()) {
                    pocasDoCarro++;
                }
                long semente = GoreSemente.misturar(zumbi.getOnlineID(), 0x30E7, (long) (cadaver.getX() * 16.0f), (long) (cadaver.getY() * 16.0f), 0);
                if (zumbi.isReanimatedForGrappleOnly()) {
                    if (GoreRede.autoridade()) {
                        GorePocaViva.largou(zumbi, cadaver, sobOCorpo(semente), fontes(CORPO));
                    }
                    return;
                }
                if (GoreRede.autoridade()) {
                    float angulo = cadaver.getAngle();
                    double[] sangra = SANGRANDO.get(zumbi);
                    long fimDaFerida = fimDaFeridaAberta(feridas, System.currentTimeMillis(), sangraPorMs);
                    if (fimDaFerida > 0L && (sangra == null || (long) sangra[2] < fimDaFerida)) {
                        feridasQueSangram++;
                    }
                    agendar(cadaver.getX(), cadaver.getY(), cadaver.getZ(), (float) Math.cos(angulo), (float) Math.sin(angulo),
                            GorePocaViva.comecar(zumbi, cadaver, (float) Math.cos(angulo), (float) Math.sin(angulo),
                                    GoreSangueArte.pocaDoCorpo(sobOCorpo(semente), feridas, cortes, (float) Math.cos(angulo), (float) Math.sin(angulo),
                                            GoreSangueArte.pocasPerto(cadaver.getX(), cadaver.getY(), cadaver.getZ())),
                                    Math.max(sangra == null ? 0L : (long) sangra[2], fimDaFerida), fontes(CORPO)), 0.0f,
                            fontes(CORPO), false);
                    if (GameServer.server) {
                        POCAS_ESPERADAS.put(cadaver, System.currentTimeMillis());
                    }
                }
                if (!GoreRede.apresentacao()) {
                    return;
                }
                List<float[]> pontos = new ArrayList<>();
                for (GoreFeridaVisivel.Ferida f : feridas) {
                    float[] origem = GoreGotas.ossoNoMundo(zumbi, f.osso());
                    if (origem == null) {
                        continue;
                    }
                    String filho = GoreCorte.FILHO_DO_OSSO.get(f.osso());
                    float[] ponto = GoreCorte.pontoNoOsso(origem, filho == null ? null : GoreGotas.ossoNoMundo(zumbi, filho), f.fracao());
                    pontos.add(new float[] {ponto[0], ponto[1], ponto[2], Math.max(0.3f, Math.min(1.0f, f.dano()))});
                }
                for (String corte : cortes) {
                    float[] ponto = GoreGotas.ossoNoMundo(zumbi, GoreGotas.ossoDoCoto(corte));
                    if (ponto != null) {
                        pontos.add(new float[] {ponto[0], ponto[1], ponto[2], PESO_DO_COTO});
                    }
                }
                long daRede = GoreSemente.misturar(zumbi.getOnlineID(), 0x30E8, feridas.size(), cortes.size(), 0);
                List<float[]> origens = juntarOrigens(pontos);
                if (GameClient.client) {
                    pedirPocas(cadaver, origens, daRede);
                    return;
                }
                pintarPocas(origens, cadaver.getZ(), daRede);
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("morte_manchas_poca", relogioDoGore);
        }
    }

    static void pintarPocas(List<float[]> origens, float z, long semente) {
        int canal = 1400;
        for (float[] o : origens) {
            agendar(o[0], o[1], z, 1.0f, 0.0f, GorePocaViva.ferida(o[0], o[1], z, GoreSangueArte.pocaPequena(daFerida(o[3], semente, canal), canal,
                    Math.max(0, GoreSangueArte.pocasPerto(o[0], o[1], z) - 1)),
                    fontes(FERIDA)), 0.0f,
                    fontes(FERIDA), false);
            canal += 160;
            pocasDeFerida++;
        }
    }

    static void agendarDaPoca(float x, float y, float z, float dx, float dy, List<Mancha> lista, int fontes) {
        agendar(x, y, z, dx, dy, lista, 0.0f, fontes, false);
    }

    static void pedirPocas(zombie.iso.objects.IsoDeadBody cadaver, List<float[]> origens, long semente) {
        IsoPlayer jogador = IsoPlayer.getInstance();
        if (jogador == null || origens.isEmpty() || cadaver.getObjectID() == null) {
            return;
        }
        KahluaTable pedido = LuaManager.platform.newTable();
        pedido.rawset("id", (double) cadaver.getObjectID().getObjectID());
        pedido.rawset("s", Long.toString(semente));
        pedido.rawset("n", (double) origens.size());
        for (int i = 0; i < origens.size(); i++) {
            pedido.rawset("x" + i, (double) origens.get(i)[0]);
            pedido.rawset("y" + i, (double) origens.get(i)[1]);
            pedido.rawset("p" + i, (double) origens.get(i)[3]);
        }
        GoreRede.pedirAoServidor(jogador, POCAS, pedido);
        pocasPedidas++;
    }

    static List<float[]> origensDoPedido(KahluaTable a, float cx, float cy, float cz) {
        Integer n = GoreRede.inteiro(a, "n", 1, ORIGENS_MAXIMAS);
        if (n == null) {
            return null;
        }
        List<float[]> origens = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Float x = GoreRede.numero(a, "x" + i, cx - ALCANCE_DA_POCA, cx + ALCANCE_DA_POCA);
            Float y = GoreRede.numero(a, "y" + i, cy - ALCANCE_DA_POCA, cy + ALCANCE_DA_POCA);
            Float p = GoreRede.numero(a, "p" + i, 0.3f, PESO_MAXIMO_DA_POCA);
            if (x == null || y == null || p == null) {
                return null;
            }
            origens.add(new float[] {x, y, cz, p});
        }
        return origens;
    }

    static boolean pocaNaHora(Long desde, long agora) {
        return desde != null && agora >= desde && agora - desde <= POCAS_ESPERAM_MS;
    }

    public static boolean pocasDoCliente(Object quem, Object pedido) {
        try {
            if (!GameServer.server || !ligado || !(pedido instanceof KahluaTable a)) {
                return false;
            }
            Integer id = GoreRede.inteiro(a, "id", 0, Short.MAX_VALUE);
            if (id == null || GoreRede.semente(a, "s") == null || GoreRede.inteiro(a, "n", 1, ORIGENS_MAXIMAS) == null) {
                pocasRecusadas++;
                return GoreRede.invalido("pocas_campo");
            }
            if (!(quem instanceof IsoPlayer)) {
                pocasRecusadas++;
                return GoreRede.invalido("pocas_jogador");
            }
            zombie.iso.objects.IsoDeadBody cadaver = GoreCadaver.achar(id);
            if (cadaver == null) {
                pocasRecusadas++;
                return GoreRede.invalido("pocas_cadaver");
            }
            List<float[]> origens = origensDoPedido(a, cadaver.getX(), cadaver.getY(), cadaver.getZ());
            if (origens == null) {
                pocasRecusadas++;
                return GoreRede.invalido("pocas_origem");
            }
            synchronized (POCAS_ESPERADAS) {
                if (!pocaNaHora(POCAS_ESPERADAS.get(cadaver), System.currentTimeMillis())) {
                    pocasRepetidas++;
                    return false;
                }
                POCAS_ESPERADAS.remove(cadaver);
            }
            pintarPocas(origens, cadaver.getZ(), GoreRede.semente(a, "s"));
            pocasRecebidas++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static List<Mancha> doEstouro(long semente) {
        List<Mancha> lista = new ArrayList<>(planejar(new Respingo(0, 2.2f, (float) Math.PI, 5), semente ^ 0x5E7A11L));
        lista.addAll(respingoEmCone(22, 2.2f, semente ^ 0x5E7A11L));
        lista.addAll(anelEmCone(24, 2.6f, semente));
        lista.addAll(poca(6, 6, 0.8f, 6.0f, semente, 1200));
        return lista;
    }

    static List<Mancha> doPedaco(long semente) {
        float pouso = GoreCorte.DURACAO_DO_VOO;
        float parado = GoreCorte.DURACAO_DO_VOO + GoreCorte.DURACAO_DO_QUIQUE;
        List<Mancha> lista = new ArrayList<>();
        lista.add(new Mancha(0.0f, 0.0f, PEQUENAS + (int) (GoreSemente.uniforme(semente, 1310) * MEDIAS * 0.999f), pouso, false));
        int arrasto = 2 + (int) (GoreSemente.uniforme(semente, 1311) * 1.999f);
        for (int i = 0; i < arrasto; i++) {
            float f = (i + 1.0f) / arrasto;
            lista.add(new Mancha(-ARRASTO_DO_PEDACO * f, (GoreSemente.uniforme(semente, 1320 + i) - 0.5f) * 0.06f,
                    (int) (GoreSemente.uniforme(semente, 1330 + i) * PEQUENAS * 0.999f), pouso + (parado - pouso) * (1.0f - f), false));
        }
        for (Mancha m : poca(0, 2, POCA_DO_PEDACO, 1.2f, semente, 1340)) {
            lista.add(new Mancha(m.frente(), m.lado(), m.tipo(), parado + m.atraso(), false, m.espessura()));
        }
        return lista;
    }

    static List<Mancha> naFisicaDoJogo(List<Mancha> plano, float altura, long semente) {
        return naFisicaDoJogo(plano, altura, semente, 0.0f);
    }

    static List<Mancha> naFisicaDoJogo(List<Mancha> plano, float altura, long semente, float aberturaVertical) {
        List<Mancha> lista = new ArrayList<>(plano.size() * 2);
        int canal = 2000;
        for (Mancha m : plano) {
            if (!m.voa()) {
                lista.add(m);
                continue;
            }
            int passos = GoreGotas.passosDaQueda(altura, GoreGotas.subidaDaMancha(m.frente(), m.lado(), aberturaVertical));
            float queda = passos / (float) GoreGotas.PASSOS_POR_SEGUNDO;
            float total = GoreGotas.andado(passos);
            lista.add(new Mancha(m.frente(), m.lado(), m.tipo(), m.atraso() + queda, true));
            if (Math.hypot(m.frente(), m.lado()) <= PINGA_DESDE) {
                continue;
            }
            int pingos = passos / GoreGotas.PINGO_A_CADA
                    + (GoreSemente.uniforme(semente, canal++) * GoreGotas.PINGO_A_CADA < passos % GoreGotas.PINGO_A_CADA ? 1 : 0);
            for (int i = 0; i < pingos; i++) {
                float passo = passos * GoreSemente.uniforme(semente, canal++);
                float f = GoreGotas.andado(passo) / total;
                lista.add(new Mancha(m.frente() * f, m.lado() * f, (int) (GoreSemente.uniforme(semente, canal++) * PEQUENAS * 0.999f),
                        m.atraso() + passo / GoreGotas.PASSOS_POR_SEGUNDO, false));
            }
        }
        return lista;
    }

    static float altura(IsoZombie zumbi, boolean baixo) {
        return baixo || zumbi.isOnFloor() || zumbi.isCrawling() ? ALTURA_NO_CHAO : ALTURA_EM_PE;
    }

    static boolean parteBaixa(RagdollBodyPart parte) {
        return parte == RagdollBodyPart.BODYPART_PELVIS || parte == RagdollBodyPart.BODYPART_LEFT_UPPER_LEG
                || parte == RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG || parte == RagdollBodyPart.BODYPART_LEFT_LOWER_LEG
                || parte == RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG;
    }

    static boolean juntaBaixa(String junta) {
        return junta != null && (junta.startsWith("joelho") || junta.startsWith("tornozelo"));
    }

    static List<Mancha> planoDoGolpe(GoreCorte.Classe classe, String categoria, int nivel, long semente, float altura) {
        return naFisicaDoJogo(planejar(noNivel(doGolpe(classe, categoria), nivel), semente), altura, semente,
                GoreAssinatura.de(classe, categoria, "", 0.0f, false).aberturaVertical());
    }

    static List<Mancha> planoDoGolpe(GoreCorte.Classe classe, String categoria, int nivel, long semente, float altura,
                                     GoreAssinatura.Assinatura assinatura) {
        List<Mancha> plano = naFisicaDoJogo(planejar(naEscala(noNivel(doGolpe(classe, categoria), nivel), assinatura.escala()), semente), altura,
                semente, assinatura.aberturaVertical());
        if (!GoreGolpe.ePisao(categoria) || nivel <= 1) {
            return plano;
        }
        List<Mancha> comPoca = new ArrayList<>(plano);
        comPoca.addAll(poca(GoreGolpe.PISAO_FUNDO.equals(categoria) ? 2 : 1, 3, POCA_DO_PISAO, 2.0f, semente, 1600));
        return comPoca;
    }

    static Respingo naEscala(Respingo r, float escala) {
        return new Respingo(Math.round(r.gotas() * escala), r.alcance() * (escala > 1.0f ? 1.25f : 1.0f), r.abertura(),
                Math.max(r.medias() > 0 ? 1 : 0, Math.round(r.medias() * escala)));
    }



    static List<Mancha> planoDoCorte(GoreCorte.Decisao decisao, long semente, float altura) {
        return naFisicaDoJogo(doCorte(decisao, semente), altura, semente,
                GoreAssinatura.doEvento(CORTE, null, null, decisao.corte(), 0.0f, decisao.explodido()).aberturaVertical());
    }

    static List<Mancha> planoDoEstouro(long semente, float altura) {
        return naFisicaDoJogo(doEstouro(semente), altura, semente, GoreAssinatura.doEvento(ESTOURO, null, null, null, 0.0f, true).aberturaVertical());
    }

    static List<Mancha> planoDoRastro(float andou, long semente, float altura) {
        return naFisicaDoJogo(doRastro(andou, semente), altura, semente, GoreAssinatura.doEvento(RASTRO, null, null, null, 0.0f, false).aberturaVertical());
    }

    static int nivel() {
        return SandboxOptions.instance.bloodLevel.getValue();
    }

    public static void golpe(IsoZombie zumbi, float deX, float deY, GoreCorte.Classe classe, String categoria, long semente,
                             RagdollBodyPart parte) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRede.autoridade() || !ligado || zumbi == null) {
                return;
            }
            try {
                Respingo r = noNivel(doGolpe(classe, categoria), nivel());
                if (r.gotas() <= 0 && r.medias() <= 0) {
                    return;
                }
                float[] o = onde(zumbi);
                float[] d = direcao(o[0] - deX, o[1] - deY);
                float distancia = Math.min(64.0f, (float) Math.hypot(o[0] - deX, o[1] - deY));
                KahluaTable aviso = aviso(GOLPE, zumbi, o[0], o[1], zumbi.getZ(), d, semente);
                aviso.rawset("c", classe.name());
                aviso.rawset("a", categoria == null ? "" : categoria);
                aviso.rawset("p", parte == null ? "" : parte.name());
                aviso.rawset("r", (double) distancia);
                float altura = altura(zumbi, parteBaixa(parte));
                aviso.rawset("h", (double) altura);
                GoreAssinatura.Assinatura assinatura = GoreAssinatura.de(classe, categoria, parte == null ? "" : parte.name(), distancia, false);
                agendar(o[0], o[1], zumbi.getZ(), d[0], d[1], GoreSangueArte.condensar(GoreSangueArte.eventoDoGolpe(classe),
                        planoDoGolpe(classe, categoria, nivel(), semente, altura, assinatura), d[0], d[1], false,
                        GoreSangueArte.pancada(classe, categoria)), 0.0f, fontes(GOLPE), false, altura);
                enviar(o[0], o[1], aviso);
                golpes++;
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("manchas_golpe", relogioDoGore);
        }
    }

    public static void corte(IsoZombie zumbi, GoreCorte.Decisao decisao, long semente, float deX, float deY) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRede.autoridade() || !ligado || zumbi == null || decisao == null || nivel() <= 1) {
                return;
            }
            try {
                float[] o = onde(zumbi);
                float[] d = direcao(o[0] - deX, o[1] - deY);
                KahluaTable aviso = aviso(CORTE, zumbi, o[0], o[1], zumbi.getZ(), d, semente);
                aviso.rawset("j", decisao.corte());
                aviso.rawset("e", decisao.destruido() ? 1.0 : 0.0);
                aviso.rawset("x2", decisao.explodido() ? 1.0 : 0.0);
                float altura = altura(zumbi, juntaBaixa(decisao.corte()));
                aviso.rawset("h", (double) altura);
                agendar(o[0], o[1], zumbi.getZ(), d[0], d[1], GoreSangueArte.condensar(GoreSangueArte.EVENTO_CORTE, planoDoCorte(decisao, semente, altura),
                        d[0], d[1], decisao.explodido()), 0.0f, fontes(CORTE), false, altura);
                enviar(o[0], o[1], aviso);
                if (sangraPorMs > 0L) {
                    SANGRANDO.put(zumbi, new double[] {zumbi.getX(), zumbi.getY(), System.currentTimeMillis() + sangraPorMs, altura});
                }
                cortes++;
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("manchas_corte", relogioDoGore);
        }
    }

    public static void estouro(IsoZombie zumbi, long semente, float deX, float deY) {
        if (!GoreRede.autoridade() || !ligado || zumbi == null || nivel() <= 1) {
            return;
        }
        try {
            float[] o = onde(zumbi);
            float[] d = direcao(o[0] - deX, o[1] - deY);
            float altura = altura(zumbi, false);
            KahluaTable aviso = aviso(ESTOURO, zumbi, o[0], o[1], zumbi.getZ(), d, semente);
            aviso.rawset("h", (double) altura);
            agendar(o[0], o[1], zumbi.getZ(), d[0], d[1], GoreSangueArte.condensar(GoreSangueArte.EVENTO_ESTOURO, planoDoEstouro(semente, altura), d[0],
                    d[1], true), 0.0f, fontes(ESTOURO), false, altura);
            enviar(o[0], o[1], aviso);
            estouros++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void pedaco(float deX, float deY, float x, float y, float z, long semente) {
        if (!GoreRede.autoridade() || !ligado || nivel() <= 1) {
            return;
        }
        try {
            float[] d = direcao(x - deX, y - deY);
            KahluaTable aviso = aviso(PEDACO, null, x, y, z, d, semente);
            agendar(x, y, z, d[0], d[1], GoreSangueArte.condensar(GoreSangueArte.EVENTO_PEDACO, doPedaco(semente), d[0], d[1], false), 0.0f,
                    fontes(PEDACO), false);
            enviar(x, y, aviso);
            pedacos++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void morte(Object morto) {
        if (!GoreRede.autoridade() || !ligado || !(morto instanceof IsoZombie zumbi) || nivel() <= 1) {
            return;
        }
        try {
            double[] sangrava = SANGRANDO.remove(zumbi);
            if (sangrava != null) {
                GorePocaViva.sangrou(zumbi, (long) sangrava[2] - sangraPorMs, (long) sangrava[2]);
            }
            mortes++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void rastros() {
        long agora = System.currentTimeMillis();
        List<Object[]> gotas = new ArrayList<>();
        synchronized (SANGRANDO) {
            Iterator<Map.Entry<IsoZombie, double[]>> it = SANGRANDO.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<IsoZombie, double[]> e = it.next();
                IsoZombie zumbi = e.getKey();
                double[] s = e.getValue();
                if (zumbi != null && !zumbi.isDead() && zumbi.isCrawling() && fimDoRastejante(s, sangraPorMs) > (long) s[2]) {
                    s[2] = fimDoRastejante(s, sangraPorMs);
                    rastejantesQueSangram++;
                }
                if (zumbi == null || zumbi.isDead() || zumbi.getCurrentSquare() == null || agora > (long) s[2]) {
                    if (zumbi != null && !zumbi.isDead() && agora > (long) s[2]) {
                        sangriasVencidas++;
                    }
                    it.remove();
                    continue;
                }
                float dx = zumbi.getX() - (float) s[0];
                float dy = zumbi.getY() - (float) s[1];
                float andou = (float) Math.sqrt(dx * dx + dy * dy);
                if (andou < PASSO_DO_RASTRO) {
                    continue;
                }
                gotas.add(new Object[] {zumbi, (float) s[0], (float) s[1], dx / andou, dy / andou, andou, (float) s[3]});
                s[0] = zumbi.getX();
                s[1] = zumbi.getY();
            }
        }
        for (Object[] g : gotas) {
            IsoZombie zumbi = (IsoZombie) g[0];
            float[] d = {(Float) g[3], (Float) g[4]};
            long semente = GoreSemente.misturar(zumbi.getOnlineID(), 0x7A57, (long) ((Float) g[1] * 16.0f), (long) ((Float) g[2] * 16.0f), 1);
            KahluaTable aviso = aviso(RASTRO, null, (Float) g[1], (Float) g[2], zumbi.getZ(), d, semente);
            aviso.rawset("l", (double) (Float) g[5]);
            aviso.rawset("h", (double) (Float) g[6]);
            int naFilaAntes = naFila();
            agendar((Float) g[1], (Float) g[2], zumbi.getZ(), d[0], d[1], GoreSangueArte.condensar(GoreSangueArte.EVENTO_RASTRO,
                    planoDoRastro((Float) g[5], semente, (Float) g[6]), d[0], d[1], false), 0.0f, fontes(RASTRO), false);
            if (naFila() == naFilaAntes) {
                rastrosSemVaga++;
            }
            enviar((Float) g[1], (Float) g[2], aviso);
            rastros++;
        }
    }

    static List<Mancha> doRastro(float andou, long semente) {
        List<Mancha> lista = new ArrayList<>();
        int gotas = Math.max(1, Math.min(6, Math.round(andou / PASSO_DO_RASTRO) + (int) (GoreSemente.uniforme(semente, 1100) * 2.0f)));
        for (int i = 0; i < gotas; i++) {
            float frente = andou * GoreSemente.uniforme(semente, 1110 + i);
            float lado = (GoreSemente.uniforme(semente, 1130 + i) * 2.0f - 1.0f) * 0.12f;
            int tipo = GoreSemente.uniforme(semente, 1150 + i) < 0.15f ? PEQUENAS + (int) (GoreSemente.uniforme(semente, 1170 + i) * MEDIAS * 0.999f)
                    : (int) (GoreSemente.uniforme(semente, 1170 + i) * PEQUENAS * 0.999f);
            lista.add(new Mancha(frente, lado, tipo, 0.3f * GoreSemente.uniforme(semente, 1190 + i), true));
        }
        return lista;
    }

    private static KahluaTable aviso(String tipo, IsoZombie seguir, float x, float y, float z, float[] d, long semente) {
        KahluaTable aviso = LuaManager.platform.newTable();
        aviso.rawset("k", tipo);
        aviso.rawset("x", (double) x);
        aviso.rawset("y", (double) y);
        aviso.rawset("z", (double) z);
        aviso.rawset("dx", (double) d[0]);
        aviso.rawset("dy", (double) d[1]);
        aviso.rawset("s", Long.toString(semente));
        aviso.rawset("n", (double) nivel());
        if (seguir != null) {
            aviso.rawset("id", (double) GoreRede.chave(seguir));
            if (GoreRede.solo()) {
                aviso.rawset(GoreRede.ZUMBI, seguir);
            }
        }
        return aviso;
    }

    static void ondeDoGolpe(IsoZombie zumbi, float x, float y) {
        if (zumbi != null && GoreRede.autoridade()) {
            ONDE.put(zumbi, new double[] {x, y, System.currentTimeMillis()});
        }
    }

    static float[] onde(IsoZombie zumbi) {
        double[] g = ONDE.get(zumbi);
        float[] o = onde(g != null, g == null ? 0.0f : (float) g[0], g == null ? 0.0f : (float) g[1], g == null ? 0L : (long) g[2],
                System.currentTimeMillis(), zumbi.getX(), zumbi.getY());
        if (o[0] != zumbi.getX() || o[1] != zumbi.getY()) {
            noZumbi++;
        }
        return o;
    }

    static float[] onde(boolean doGolpe, float gx, float gy, long quando, long agora, float zx, float zy) {
        return doGolpe && agora >= quando && agora - quando <= ONDE_VALE_MS && Math.hypot(gx - zx, gy - zy) <= ORIGEM_NO_ZUMBI_ATE
                ? new float[] {gx, gy} : new float[] {zx, zy};
    }

    private static void enviar(float x, float y, KahluaTable aviso) {
        GoreRede.avisarPerto(x, y, AVISO, aviso);
        avisos++;
    }

    public static boolean doServidor(Object pedido) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreRede.apresentacao() || !ligado || !(pedido instanceof KahluaTable a)) {
                    return false;
                }
                if (!avisoValido(a)) {
                    return false;
                }
                String tipo = (String) a.rawget("k");
                long semente = GoreRede.semente(a, "s");
                float x = numero(a, "x");
                float y = numero(a, "y");
                float z = numero(a, "z");
                float[] d = {numero(a, "dx"), numero(a, "dy")};
                int nivel = (int) numero(a, "n");
                IsoZombie alvo = GoreRede.zumbi(a);
                boolean explodido = numero(a, "x2") > 0.5f;
                float altura = numero(a, "h") > 0.0f ? numero(a, "h") : ALTURA_EM_PE;
                String parteDoAviso = CORTE.equals(tipo) ? String.valueOf(a.rawget("j")) : a.rawget("p") instanceof String p ? p : "";
                GoreAssinatura.Assinatura assinatura = GoreAssinatura.doEvento(tipo, a.rawget("c") instanceof String c ? c : null,
                        a.rawget("a") instanceof String categoria ? categoria : null, parteDoAviso, numero(a, "r"), explodido);
                List<Mancha> lista = switch (tipo) {
                    case GOLPE -> planoDoGolpe(GoreCorte.Classe.valueOf(String.valueOf(a.rawget("c"))), String.valueOf(a.rawget("a")), nivel,
                            semente, altura, assinatura);
                    case CORTE -> planoDoCorte(new GoreCorte.Decisao(String.valueOf(a.rawget("j")), numero(a, "e") > 0.5f, false, explodido),
                            semente, altura);
                    case MORTE -> daMorte(semente);
                    case RASTRO -> planoDoRastro(numero(a, "l"), semente, altura);
                    case ESTOURO -> planoDoEstouro(semente, altura);
                    case PEDACO -> doPedaco(semente);
                    default -> List.of();
                };
                if (GameClient.client) {
                    agendar(x, y, z, d[0], d[1], lista, 0.0f, DO_CLIENTE, true, altura);
                }
                String osso = switch (tipo) {
                    case GOLPE -> GoreGotas.ossoDaParte(a.rawget("p") instanceof String parte ? parte : null);
                    case CORTE -> GoreGotas.ossoDoCoto(String.valueOf(a.rawget("j")));
                    case ESTOURO -> "Bip01_Head";
                    default -> null;
                };
                if (!PEDACO.equals(tipo)) {
                    GoreGotas.doEvento(tipo, alvo, osso, x, y, z, d[0], d[1], lista, semente, ESTOURO.equals(tipo) || explodido, altura, assinatura);
                }
                contar(tipo);
                if (GOLPE.equals(tipo) && GoreCorte.Classe.CARRO.name().equals(a.rawget("c"))) {
                    float r = numero(a, "r");
                    GorePneu.batidaMolha(GorePneu.carroPerto(x - d[0] * r, y - d[1] * r, -1), x, y, z, alvo != null && alvo.isDead(),
                            alvo != null && alvo.isKnockedDown());
                }
                recebidos++;
                return true;
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        } finally {
            GoreTempo.terminar("manchas_cliente", relogioDoGore);
        }
    }

    static boolean avisoValido(KahluaTable a) {
        String tipo = GoreRede.texto(a, "k", 16);
        if (tipo == null || !Set.of(GOLPE, CORTE, MORTE, RASTRO, ESTOURO, PEDACO).contains(tipo)) {
            return GoreRede.invalido("manchas_tipo");
        }
        if (GoreRede.semente(a, "s") == null) {
            return GoreRede.invalido("manchas_semente");
        }
        float m = GoreRede.COORDENADA_MAXIMA;
        if (GoreRede.numero(a, "x", -m, m) == null || GoreRede.numero(a, "y", -m, m) == null || GoreRede.numero(a, "z", -64.0f, 64.0f) == null
                || GoreRede.numero(a, "dx", -2.0f, 2.0f, 0.0f) == null || GoreRede.numero(a, "dy", -2.0f, 2.0f, 0.0f) == null
                || GoreRede.inteiro(a, "n", 0, 10, 0) == null || GoreRede.numero(a, "h", 0.0f, 4.0f, 0.0f) == null
                || GoreRede.numero(a, "l", 0.0f, 64.0f, 0.0f) == null || GoreRede.numero(a, "x2", 0.0f, 1.0f, 0.0f) == null
                || GoreRede.numero(a, "e", 0.0f, 1.0f, 0.0f) == null || GoreRede.numero(a, "r", 0.0f, 64.0f, 0.0f) == null
                || GoreRede.inteiro(a, "id", Short.MIN_VALUE, Short.MAX_VALUE, -1) == null) {
            return GoreRede.invalido("manchas_numero");
        }
        if (GOLPE.equals(tipo)) {
            String classe = GoreRede.texto(a, "c", 16);
            boolean conhecida = false;
            for (GoreCorte.Classe c : GoreCorte.Classe.values()) {
                conhecida |= c.name().equals(classe);
            }
            if (!conhecida || a.rawget("a") != null && GoreRede.texto(a, "a", 32) == null
                    || a.rawget("p") != null && GoreRede.texto(a, "p", 48) == null) {
                return GoreRede.invalido("manchas_golpe");
            }
        }
        if (CORTE.equals(tipo) && !GoreCorte.RAMO.containsKey(String.valueOf(a.rawget("j")))) {
            return GoreRede.invalido("manchas_corte");
        }
        return true;
    }

    private static void contar(String tipo) {
        switch (tipo) {
            case GOLPE -> golpes++;
            case CORTE -> cortes++;
            case MORTE -> mortes++;
            case RASTRO -> rastros++;
            case ESTOURO -> estouros++;
            case PEDACO -> pedacos++;
            default -> {
            }
        }
    }

    private static float numero(KahluaTable a, String chave) {
        return a.rawget(chave) instanceof Double v ? v.floatValue() : 0.0f;
    }

    static float[] direcao(float dx, float dy) {
        float n = (float) Math.sqrt(dx * dx + dy * dy);
        return n < 1.0e-3f ? new float[] {1.0f, 0.0f} : new float[] {dx / n, dy / n};
    }

    static float[] noMundo(float ox, float oy, float dx, float dy, Mancha m) {
        return new float[] {ox + dx * m.frente() - dy * m.lado(), oy + dy * m.frente() + dx * m.lado()};
    }

    private static void agendar(float x, float y, float z, float dx, float dy, List<Mancha> lista, float depois, int fontes, boolean soParede) {
        agendar(x, y, z, dx, dy, lista, depois, fontes, soParede, ALTURA_EM_PE);
    }

    static boolean agendarNoChao(float x, float y, float z, Mancha m, float depois) {
        if (!GoreRede.autoridade() || m == null) {
            return false;
        }
        agendar(x, y, z, 1.0f, 0.0f, List.of(new Mancha(0.0f, 0.0f, m.tipo(), m.atraso(), false, m.espessura())), depois, DO_SERVIDOR, false, ALTURA_NO_CHAO);
        return true;
    }

    private static void agendar(float x, float y, float z, float dx, float dy, List<Mancha> lista, float depois, int fontes, boolean soParede,
                                float altura) {
        long agora = System.currentTimeMillis();
        synchronized (FILA) {
            for (Mancha m : lista) {
                int copias = GoreRede.autoridade() ? copiasDe(m, fontes, agora) : 1;
                if (copias == 0) {
                    continue;
                }
                if (FILA.size() >= FILA_MAXIMA) {
                    descartadas++;
                    continue;
                }
                Pendente p = new Pendente();
                p.x = x;
                p.y = y;
                p.z = z;
                p.dx = dx;
                p.dy = dy;
                p.mancha = m;
                p.quandoMs = agora + (long) ((depois + m.atraso()) * 1000.0f);
                p.copias = copias;
                p.soParede = soParede;
                p.altura = altura;
                FILA.add(p);
            }
        }
    }

    static int gravarJanelas(long agoraMs, boolean tudo) {
        return JANELAS.gravar(agoraMs, JANELA_DE_GRAVACAO_MS, tudo, GoreManchas::gravarNoChunk);
    }

    public static void tique() {
        if (!GoreChave.ligado()) {
            gravarJanelas(System.currentTimeMillis(), true);
            return;
        }
        if (GoreRede.autoridade()) {
            rastros();
        }
        pintarProntas();
    }

    public static void quadro() {
        pintarProntas();
    }

    static void pintarProntas() {
        List<Pendente> prontos = null;
        long agora = System.currentTimeMillis();
        try {
            gravarJanelas(agora, false);
        } catch (Throwable erro) {
            falhar(erro);
        }
        synchronized (FILA) {
            if (FILA.isEmpty()) {
                return;
            }
            Iterator<Pendente> it = FILA.iterator();
            while (it.hasNext()) {
                Pendente p = it.next();
                if (p.quandoMs <= agora) {
                    if (prontos == null) {
                        prontos = new ArrayList<>();
                    }
                    prontos.add(p);
                    it.remove();
                }
            }
        }
        if (prontos == null) {
            return;
        }
        for (Pendente p : prontos) {
            try {
                pintar(p);
            } catch (Throwable erro) {
                falhar(erro);
            }
        }
    }

    private static void pintar(Pendente p) {
        float ox = p.x;
        float oy = p.y;
        float[] ponto = noMundo(ox, oy, p.dx, p.dy, p.mancha);
        int z = PZMath.fastfloor(p.z);
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        if (GoreSangueArte.ehNova(p.mancha)) {
            pintarNova(p, celula, ox, oy, ponto, z);
            return;
        }
        GoreObjetos.rumoDaGota(ponto[0] - ox, ponto[1] - oy);
        float[] bate = ateAParede(celula, ox, oy, ponto, z);
        GoreObjetos.respingou(celula, ox, oy, ponto, bate, z, p.mancha.tipo(), sorteDaMancha(p.mancha, 7));
        if ((int) bate[2] != SEM_PAREDE) {
            ponto = bate;
            if ((int) bate[2] != BARRADO && !GoreObjetos.naParede(celula, bate, z, p.mancha.tipo(), p.altura, sorteDaMancha(p.mancha, 9))) {
                sujarParede(celula, bate, z, p.mancha);
            }
        }
        if (p.soParede) {
            soParede++;
            return;
        }
        if (p.mancha.espessura() == GoreSangueArte.SO_VOO) {
            return;
        }
        pousar(celula, ponto, z, p.mancha, p.copias);
    }

    private static void pintarNova(Pendente p, IsoCell celula, float ox, float oy, float[] ponto, int z) {
        if (p.soParede) {
            soParede++;
            return;
        }
        Mancha m = p.mancha;
        if (GoreSangueArte.direcional(m)) {
            float[] longe = noMundo(ox, oy, p.dx, p.dy, new Mancha(m.frente() + GoreSangueArte.ALCANCE_DO_RESPINGO * 0.5f, m.lado(), 0, 0.0f, false));
            if ((int) ateAParede(celula, ox, oy, longe, z)[2] != SEM_PAREDE) {
                m = GoreSangueArte.semParede(m);
            }
        }
        float[] bate = ateAParede(celula, ox, oy, ponto, z);
        pousar(celula, (int) bate[2] != SEM_PAREDE ? bate : ponto, z, m, p.copias);
    }

    static boolean pousarNaTrilha(float ox, float oy, float x, float y, int z, int tipo, int espessura) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        float[] ate = ateAParede(celula, ox, oy, new float[] {x, y}, z);
        IsoGridSquare naTrilha = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(ate[0]), PZMath.fastfloor(ate[1]), z);
        if (naTrilha != null && GoreObjetos.pousou(naTrilha, ate[0], ate[1], z, tipo, espessura, true)) {
            return true;
        }
        return pousar(celula, ate, z, new Mancha(0.0f, 0.0f, tipo, 0.0f, false, espessura), 1);
    }

    private static boolean pousar(IsoCell celula, float[] ponto, int z, Mancha m, int copias) {
        IsoGridSquare quadrado = celula == null ? null : celula.getGridSquare(PZMath.fastfloor(ponto[0]), PZMath.fastfloor(ponto[1]), z);
        if (quadrado == null || quadrado.getChunk() == null || !quadrado.isSolidFloor()) {
            semChao++;
            return false;
        }
        m = GoreSangueArte.caber(celula, quadrado, ponto[0], ponto[1], z, m);
        if (GoreObjetos.pousou(quadrado, ponto[0], ponto[1], z, GoreSangueArte.tipoParaObjetos(m), GoreSangueArte.espessuraParaObjetos(m), false)) {
            return true;
        }
        IsoChunk chunk = quadrado.getChunk();
        boolean composta = GoreSangueArte.ehComposta(m);
        float zMarcado = composta ? GoreCorChao.marcarComposta(z) : GoreCorChao.marcar(z);
        float[] lugares = posicoes(chunk.wx, chunk.wy, ponto[0], ponto[1], m);
        if (GameServer.server) {
            for (int c = 0; c < copias; c++) {
                for (int i = 0; i < lugares.length; i += 2) {
                    GoreCorChao.abrirVaga(chunk, lugares[i], lugares[i + 1], z);
                    chunk.addBloodSplat(lugares[i], lugares[i + 1], zMarcado, m.tipo());
                    camadas++;
                }
            }
        } else {
            long agoraMs = System.currentTimeMillis();
            for (int c = 0; c < copias; c++) {
                for (int i = 0; i < lugares.length; i += 2) {
                    JANELAS.somar(chunk, new Camada(lugares[i], lugares[i + 1], zMarcado, m.tipo()), agoraMs);
                    camadas++;
                }
            }
        }
        manchas++;
        return true;
    }

    private static void gravarNoChunk(IsoChunk chunk, List<Camada> lote, long janelaMs) {
        int invalidados = 0;
        try {
            invalidados = gravarCamadas(chunk, lote);
        } catch (Throwable erro) {
            falhar(erro);
        }
        gravacoes++;
        chunksInvalidados += invalidados;
        if (janelaMs > janelaMsMaior) {
            janelaMsMaior = janelaMs;
        }
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_manchas_gravadas", "chunk=" + chunk.wx + "," + chunk.wy + "|camadas=" + lote.size() + "|janela_ms=" + janelaMs);
        }
    }

    static int niveisDistintos(List<Camada> lote) {
        long niveis = 0L;
        int fora = 0;
        for (Camada c : lote) {
            int nivel = PZMath.fastfloor(c.z()) + 32;
            if (nivel >= 0 && nivel < 64) {
                niveis |= 1L << nivel;
            } else {
                fora++;
            }
        }
        return Long.bitCount(niveis) + fora;
    }

    private static int gravarCamadas(IsoChunk chunk, List<Camada> lote) {
        for (Camada c : lote) {
            GoreCorChao.abrirVaga(chunk, c.x(), c.y(), c.z());
            chunk.addBloodSplat(c.x(), c.y(), c.z(), c.tipo());
        }
        return niveisDistintos(lote);
    }

    static int espessuraDaPoca(float passo) {
        return passo < 0.3f ? 3 : passo < 0.6f ? 2 : passo < 0.85f ? 1 : 0;
    }

    static int espessuraDoTipo(int tipo) {
        return tipo >= PEQUENAS ? 2 : 1;
    }

    static float[] posicoes(int wx, int wy, float x, float y, Mancha m) {
        if (GoreSangueArte.ehNova(m)) {
            return GoreSangueArte.celula(wx, wy, x, y, GoreSangueArte.codigoDe(m));
        }
        int espessura = m.espessura() >= 0 ? m.espessura() : espessuraDoTipo(m.tipo());
        int quantas = m.espessura() >= 0 ? CAMADAS_DA_ESPESSURA[espessura] : camadasDoTipo(m.tipo());
        return celulas(wx, wy, x, y, m.tipo(), quantas, espessura);
    }

    static float[] celulas(int wx, int wy, float x, float y, int tipo, int quantas, int espessura) {
        int base = PZMath.fastfloor((x - wx * 8) / 8.0f * 255.0f);
        int baseY = PZMath.fastfloor((y - wy * 8) / 8.0f * 255.0f);
        int lado = 2 * ALCANCE_DA_ESPESSURA + 1;
        float[] candidatos = new float[lado * lado * 3];
        int n = 0;
        for (int i = -ALCANCE_DA_ESPESSURA; i <= ALCANCE_DA_ESPESSURA; i++) {
            for (int j = -ALCANCE_DA_ESPESSURA; j <= ALCANCE_DA_ESPESSURA; j++) {
                int cx = base + i;
                int cy = baseY + j;
                if (cx < 1 || cy < 1 || cx > 254 || cy > 254 || ((cx & 1) | ((cy & 1) << 1)) != espessura) {
                    continue;
                }
                float px = wx * 8 + (cx + 0.5f) * PASSO_GRAVADO;
                float py = wy * 8 + (cy + 0.5f) * PASSO_GRAVADO;
                float mx = px - wx * 8;
                float my = py - wy * 8;
                float tomDoJogo = Math.min(tom(mx, my, tipo), tom(gravado(mx), gravado(my), tipo));
                candidatos[n * 3] = px;
                candidatos[n * 3 + 1] = py;
                candidatos[n * 3 + 2] = tomDoJogo - 0.15f * (float) Math.hypot(i, j);
                n++;
            }
        }
        int k = Math.min(quantas, n);
        float[] saida = new float[k * 2];
        for (int e = 0; e < k; e++) {
            int melhor = e;
            for (int c = e + 1; c < n; c++) {
                if (candidatos[c * 3 + 2] > candidatos[melhor * 3 + 2]) {
                    melhor = c;
                }
            }
            for (int v = 0; v < 3; v++) {
                float troca = candidatos[e * 3 + v];
                candidatos[e * 3 + v] = candidatos[melhor * 3 + v];
                candidatos[melhor * 3 + v] = troca;
            }
            saida[e * 2] = candidatos[e * 3];
            saida[e * 2 + 1] = candidatos[e * 3 + 1];
        }
        return saida;
    }

    static int camadasDoTipo(int tipo) {
        return tipo >= PEQUENAS + MEDIAS ? CAMADAS_GRANDE : tipo >= PEQUENAS ? CAMADAS_MEDIA : CAMADAS_PEQUENA;
    }

    static float tom(float x, float y, int tipo) {
        float a = (x + y / x) * (tipo + 1);
        float b = a * x / y * (tipo + 1) / (a + y);
        float c = b * a * b * x / (y + 2.0f);
        a = Math.min(0.25f, a * 42367.543f % 1000.0f / 1000.0f);
        b = b * 6367.123f % 1000.0f / 1000.0f;
        c = c * 23367.133f % 1000.0f / 1000.0f;
        return 2.0f * a + c / 3.0f + b / 6.0f;
    }

    static float gravado(float local) {
        int celula = Math.max(0, Math.min(255, PZMath.fastfloor(local / 8.0f * 255.0f)));
        return celula / 255.0f * 8.0f;
    }

    static float[] escuras(int wx, int wy, float x, float y, int tipo, int quantas) {
        int base = PZMath.fastfloor((x - wx * 8) / 8.0f * 255.0f);
        int baseY = PZMath.fastfloor((y - wy * 8) / 8.0f * 255.0f);
        float[] candidatos = new float[27];
        int n = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int cx = base + i;
                int cy = baseY + j;
                if (cx < 1 || cy < 1 || cx > 254 || cy > 254) {
                    continue;
                }
                float px = wx * 8 + (cx + 0.5f) * PASSO_GRAVADO;
                float py = wy * 8 + (cy + 0.5f) * PASSO_GRAVADO;
                float mx = px - wx * 8;
                float my = py - wy * 8;
                candidatos[n * 3] = px;
                candidatos[n * 3 + 1] = py;
                candidatos[n * 3 + 2] = Math.min(tom(mx, my, tipo), tom(gravado(mx), gravado(my), tipo));
                n++;
            }
        }
        int k = Math.min(quantas, n);
        float[] saida = new float[k * 2];
        for (int e = 0; e < k; e++) {
            int melhor = e;
            for (int c = e + 1; c < n; c++) {
                if (candidatos[c * 3 + 2] > candidatos[melhor * 3 + 2]) {
                    melhor = c;
                }
            }
            for (int v = 0; v < 3; v++) {
                float troca = candidatos[e * 3 + v];
                candidatos[e * 3 + v] = candidatos[melhor * 3 + v];
                candidatos[melhor * 3 + v] = troca;
            }
            saida[e * 2] = candidatos[e * 3];
            saida[e * 2 + 1] = candidatos[e * 3 + 1];
        }
        return saida;
    }

    static float[] ateAParede(IsoCell celula, float ox, float oy, float[] ponto, int z) {
        float[] saida = {ponto[0], ponto[1], SEM_PAREDE, 0.0f, 0.0f};
        if (celula == null) {
            return saida;
        }
        float dx = ponto[0] - ox;
        float dy = ponto[1] - oy;
        int passos = Math.max(1, (int) Math.ceil(Math.hypot(dx, dy) / PASSO_NA_PAREDE));
        IsoGridSquare antes = celula.getGridSquare(PZMath.fastfloor(ox), PZMath.fastfloor(oy), z);
        float px = ox;
        float py = oy;
        for (int i = 1; i <= passos && antes != null; i++) {
            float x = ox + dx * i / passos;
            float y = oy + dy * i / passos;
            int qx = PZMath.fastfloor(x);
            int qy = PZMath.fastfloor(y);
            if (qx != antes.getX() || qy != antes.getY()) {
                IsoGridSquare depois = celula.getGridSquare(qx, qy, z);
                IsoGridSquare meio = qx != antes.getX() && qy != antes.getY() ? celula.getGridSquare(qx, antes.getY(), z) : depois;
                if (meio == null || depois == null || barreira(antes, meio, saida) || meio != depois && barreira(meio, depois, saida)) {
                    float n = Math.max(1.0e-4f, (float) Math.hypot(dx, dy));
                    saida[0] = px - dx / n * PASSO_NA_PAREDE;
                    saida[1] = py - dy / n * PASSO_NA_PAREDE;
                    if ((int) saida[2] == SEM_PAREDE) {
                        saida[2] = BARRADO;
                    }
                    return saida;
                }
                antes = depois;
            }
            px = x;
            py = y;
        }
        return saida;
    }

    static boolean barreira(IsoGridSquare de, IsoGridSquare para, float[] saida) {
        if (de.isWallTo(para)) {
            boolean oeste = para.getX() != de.getX();
            IsoGridSquare dono = oeste ? (para.getX() > de.getX() ? para : de) : (para.getY() > de.getY() ? para : de);
            saida[2] = oeste ? PAREDE_OESTE : PAREDE_NORTE;
            saida[3] = dono.getX();
            saida[4] = dono.getY();
            return true;
        }
        return de.isBlockedTo(para);
    }

    static int sorteDaMancha(Mancha m, int canal) {
        int h = Float.floatToIntBits(m.frente()) * 31 + Float.floatToIntBits(m.lado());
        h = h * 31 + Float.floatToIntBits(m.atraso()) + canal * 0x9E3779B9;
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h & 0x7FFFFFFF;
    }

    static String nomeNaParede(boolean oeste, Mancha m) {
        int grupo = sorteDaMancha(m, 2) % 3;
        int indice = (oeste ? 0 : 4) + grupo * 8 + sorteDaMancha(m, 3) % 4;
        return PAREDE + indice;
    }

    static float alturaNaParede(boolean oeste, Mancha m, String nome) {
        int indice = Integer.parseInt(nome.substring(PAREDE.length()));
        boolean noChao = oeste ? indice == 17 || indice == 19 : indice == 20 || indice == 22;
        return noChao ? 0.0f : (sorteDaMancha(m, 4) % 100) / 300.0f;
    }

    private static void sujarParede(IsoCell celula, float[] bate, int z, Mancha m) {
        if ((sorteDaMancha(m, 1) % 1000) / 1000.0f >= chanceNaParede) {
            return;
        }
        IsoGridSquare dono = celula.getGridSquare((int) bate[3], (int) bate[4], z);
        if (dono == null) {
            return;
        }
        boolean oeste = (int) bate[2] == PAREDE_OESTE;
        String nome = nomeNaParede(oeste, m);
        dono.DoSplat(nome, false, oeste ? IsoFlagType.cutW : IsoFlagType.cutN, 0.0f, alturaNaParede(oeste, m, nome), 1.0f);
        naParede++;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
