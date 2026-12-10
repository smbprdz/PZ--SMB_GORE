package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.joml.Vector3f;
import zombie.GameTime;
import zombie.GameWindow;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.math.PZMath;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;
import zombie.scripting.objects.VehicleScript;
import zombie.vehicles.BaseVehicle;

public final class GorePneu {
    static final long DESCOBRE_MS = 100L;
    static final float ANDANDO_KMH = 2.0f;
    static final float ANDOU = 0.08f;
    static final float PERTO_DA_TELA = 45.0f;
    static final float OLHA_ADIANTE_S = 0.3f;
    static final int ATIVOS_MAXIMOS = 16;
    static final int CARROS_MAXIMOS = 64;
    static final int RODAS_MAXIMAS = 8;
    static final float LIMIAR = 0.25f;
    static final float LIMIAR_DO_CADAVER = 0.5f;
    static final float SANGUE_POR_CASA = 0.45f;
    static final float MOLHADO_QUE_CONTA = 1.0f;
    static final float ROLADO_MAXIMO = 0.5f;
    static final float PASSO_DE_AMOSTRA = 0.25f;
    static final float PASSO_MINIMO = 0.42f;
    static final float CARIMBOS_POR_SEGUNDO_POR_RODA = 24.0f;
    static final int CARIMBOS_POR_QUADRO = 4;
    static final float MEIA_VIDA = 7.0f;
    static final float[] FATOR_DO_PISO = {1.3f, 1.2f, 1.3f, 1.0f, 0.6f, 0.8f, 0.5f, 0.45f, 0.5f, 0.45f, 0.7f, 0.25f};
    static final float CHUVA = 0.5f;
    static final float FORCA_CHEIA = 0.45f;
    static final float FORCA_PARCIAL = 0.28f;
    static final float FORCA_SECA = 0.12f;
    static final float FORCA_RALA = 0.2f;
    static final float PULA_NO_FIM = 0.6f;
    static final float PARCIAL_NO_MEIO = 0.5f;
    static final int CANAL_DO_PNEU = 7310;
    static final float DERRAPA_ABAIXO = 0.75f;
    static final float CURVA_FORTE = 0.35f;
    static final float CURVA_SEPARA = 0.05f;
    static final float MOVEU = 0.02f;
    static final float SALTO = 3.0f;
    static final double SECA_PARADO_HORAS = 0.5;
    static final int ORCAMENTO = 64;
    static final int TETO_POR_SEGUNDO = 48;
    static final int TETO_NO_SERVIDOR = 96;
    static final float FOLGA_DO_TETO_S = 0.25f;
    static final float MEDE_EM_S = 0.2f;
    static final float QUADRO_MAXIMO_S = 0.25f;
    static final float MOLHA_NA_MORTE = 1.0f;
    static final float MOLHA_NA_DERRUBADA = 0.7f;
    static final float MOLHA_NO_CAMBALEIO = 0.4f;
    static final float ENTRE_EIXOS_PADRAO = 2.5f;
    static final float PERTO_DO_CARRO = 2.0f;
    static final String CHAVE_DA_BATIDA = "lataria_batida_";
    static final String CHAVE_DO_ESTADO = "lataria_estado_";
    static final String[] ZONAS = {"Front", "Rear", "Left", "Right"};
    static final int FRENTE = 0;
    static final int TRAS = 1;
    static final int ESQUERDA = 2;
    static final int DIREITA = 3;
    static final float KMH_SEM_MARCA = 8.0f;
    static final float KMH_DE_REFERENCIA = 60.0f;
    static final float ATROPELO_FORTE = 0.25f;
    static final float ATROPELO_FORTE_MINIMO = 0.05f;
    static final float MAXIMO_POR_FORTE = 1.2f;
    static final float TETO_DA_LATARIA = 1.0f;
    static final float CARGA_QUE_ESPALHA = 1.0f;
    static final float TETO_COMECA = 0.3f;
    static final float SOBE_SEM_EPISODIO = 1.6f;
    static final float CHUVA_LAVA_POR_HORA = 0.6f;
    static final int CURTO = 0;
    static final int LONGA1 = 1;
    static final int LONGA2 = 2;
    static final float ATE_O_CURTO = 0.47f;
    static final float ATE_A_LONGA1 = 0.88f;
    static final float AVANCO_DA_LONGA1 = 0.84f;
    static final float AVANCO_DA_LONGA2 = 1.28f;
    static final float SALTO_DA_CORRENTE = 3.0f;
    static final int INDICE_DA_CLASSE = 10;
    static final String[] CLASSES = {"", "longa1", "longa2"};
    static final float ESPALHA_NA_VIZINHA = 0.6f;
    static final float ESPALHA_NA_OPOSTA = 0.35f;
    static final int[][] VIZINHAS = {{2, 3}, {2, 3}, {0, 1}, {0, 1}};
    static final int[] OPOSTA = {1, 0, 3, 2};
    static final float[] FATOR_DA_LATERAL = {1.0f, 0.85f, 0.6f, 0.3f};
    private static volatile boolean ligado = true;
    private static volatile boolean latariaLigada = true;
    private static volatile float atropeloForte = ATROPELO_FORTE;
    private static final Map<BaseVehicle, Carro> CARROS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final List<BaseVehicle> ATIVOS = new ArrayList<>();
    private static final Vazao TETO = new Vazao();
    private static final ThreadLocal<Vector3f> VETOR = ThreadLocal.withInitial(Vector3f::new);
    private static final ThreadLocal<float[]> SAIDA = ThreadLocal.withInitial(() -> new float[CARIMBOS_POR_QUADRO * 5]);
    private static volatile long descobertaMs;
    private static volatile long molhadasNaBatida;
    private static volatile long molhadasDepois;
    private static volatile long batidasSemMolhar;
    private static volatile long batidasSemCarro;
    private static volatile long plantados;
    private static volatile long naTela;
    private static volatile long guardados;
    private static volatile long barradosTeto;
    private static volatile long barradosOrcamento;
    private static volatile long semChao;
    private static volatile long recusados;
    private static volatile long descobertas;
    private static volatile long vistos;
    private static volatile long parados;
    private static volatile long longe;
    private static volatile long semFresco;
    private static volatile long ativados;
    private static volatile long amostras;
    private static volatile long varridas;
    private static volatile long molhadas;
    private static volatile long cadaveres;
    private static volatile long secos;
    private static volatile long barradosOpcao;
    private static final long[] POR_VARIANTE = new long[GorePegadaTipos.VARIANTES_DO_PNEU];
    private static volatile long latarias;
    private static volatile long latariasSemEpisodio;
    private static volatile long espalhadas;
    private static volatile long noContato;
    private static volatile long lavadosNaChuva;
    private static volatile long cobertosNaChuva;
    private static final Map<BaseVehicle, float[]> RESTO_DA_CHUVA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BaseVehicle, Lavagem> LAVANDO = Collections.synchronizedMap(new WeakHashMap<>());
    static final int LAVAGENS_POR_TIQUE = 4;
    private static volatile long pedacoTrocado;
    private static volatile long longos;
    private static volatile float zonaDesenhadaMaior;
    private static volatile float tetoDesenhadoMaior;
    static final long CONTATO_MS = 3500L;
    private static final Map<IsoZombie, Long> CONTATOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long[] POR_ZONA = new long[ZONAS.length];
    private static volatile long latariaCentesimos;
    private static volatile long latariaSemMarca;
    private static volatile long latariaNoTeto;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GorePneu() {
    }

    static final class Roda {
        float x;
        float y;
        float ox;
        float oy;
        boolean temPosicao;
        float forca;
        float andado;
        float desde;
        float desdeAmostra = Float.MAX_VALUE;
        float fx;
        float fy;
        boolean temRumo;
        float curva;
        boolean naPoca;
        float meiaVida = MEIA_VIDA;
        float pontaX;
        float pontaY;
        boolean temPonta;
        int classe;
        float velocidade;
        float molharForca;
        float molharEm;
    }

    static final class Carro {
        final Roda[] rodas;
        final boolean[] frente;
        final float[] lateral;
        final float entreEixos;
        final int[] parceiro;
        final float[] andou;
        float x;
        float y;
        double hora;
        long ms;
        boolean medido;

        Carro(boolean[] frente, float[] lateral) {
            this(frente, lateral, null);
        }

        Carro(boolean[] frente, float[] lateral, float[] eixo) {
            int n = Math.min(RODAS_MAXIMAS, Math.min(frente.length, lateral.length));
            rodas = new Roda[n];
            this.frente = new boolean[n];
            this.lateral = new float[n];
            parceiro = new int[n];
            andou = new float[n];
            float naFrente = 0.0f;
            float atras = 0.0f;
            int nf = 0;
            int nt = 0;
            for (int i = 0; i < n; i++) {
                rodas[i] = new Roda();
                this.frente[i] = frente[i];
                this.lateral[i] = lateral[i];
                parceiro[i] = -1;
                if (eixo != null && i < eixo.length && frente[i]) {
                    naFrente += eixo[i];
                    nf++;
                } else if (eixo != null && i < eixo.length) {
                    atras += eixo[i];
                    nt++;
                }
            }
            entreEixos = nf > 0 && nt > 0 ? Math.abs(naFrente / nf - atras / nt) : ENTRE_EIXOS_PADRAO;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n && parceiro[i] < 0; j++) {
                    if (j != i && frente[j] != frente[i] && Math.signum(lateral[j]) == Math.signum(lateral[i])) {
                        parceiro[i] = j;
                    }
                }
            }
        }

        boolean molhado() {
            for (Roda r : rodas) {
                if (r.forca > 0.0f) {
                    return true;
                }
            }
            return false;
        }

        void secar() {
            for (Roda r : rodas) {
                r.forca = 0.0f;
            }
        }
    }

    static Carro carroDoScript(VehicleScript s) {
        int n = Math.min(RODAS_MAXIMAS, s.getWheelCount());
        boolean[] frente = new boolean[n];
        float[] lateral = new float[n];
        float[] eixo = new float[n];
        for (int i = 0; i < n; i++) {
            VehicleScript.Wheel w = s.getWheel(i);
            frente[i] = w != null && w.front;
            lateral[i] = w == null ? 0.0f : w.offset.x;
            eixo[i] = w == null ? 0.0f : w.offset.z;
        }
        return new Carro(frente, lateral, eixo);
    }

    static String chaveDeTeste(String chave) {
        if (chave == null || !(chave.startsWith("pneu") || chave.startsWith("lataria"))) {
            return null;
        }
        if (chave.startsWith("lataria_forte_")) {
            return atropeloForte(chave.substring("lataria_forte_".length()));
        }
        if (chave.startsWith(CHAVE_DA_BATIDA)) {
            return batidaDeTeste(chave);
        }
        if (chave.startsWith(CHAVE_DO_ESTADO)) {
            return estadoDeTeste(chave);
        }
        switch (chave) {
            case "pneu":
                return contagem();
            case "pneu_zerar":
                zerar();
                return "pneu_zerado";
            case "pneu_ligado":
            case "pneu_desligado":
                ligado = "pneu_ligado".equals(chave);
                if (!ligado) {
                    esquecerTudo();
                }
                return "pneu_ligado=" + ligado;
            case "lataria_ligada":
            case "lataria_desligada":
                latariaLigada = "lataria_ligada".equals(chave);
                return "lataria_ligada=" + latariaLigada;
            default:
                return null;
        }
    }

    static String contagem() {
        return "pneu_plantados=" + plantados + " pneu_na_tela=" + naTela + " pneu_guardados=" + guardados + " pneu_barrados_teto=" + barradosTeto
                + " pneu_barrados_orcamento=" + barradosOrcamento + " pneu_sem_chao=" + semChao + " pneu_recusados=" + recusados + " pneu_descobertas="
                + descobertas + " pneu_vistos=" + vistos + " pneu_parados=" + parados + " pneu_longe=" + longe + " pneu_sem_fresco=" + semFresco
                + " pneu_ativados=" + ativados + " pneu_ativos=" + ATIVOS.size() + " pneu_carros=" + CARROS.size() + " pneu_amostras=" + amostras
                + " pneu_varridas=" + varridas + " pneu_molhadas=" + molhadas + " pneu_cadaveres=" + cadaveres + " pneu_secos=" + secos + " pneu_barrados_opcao=" + barradosOpcao
                + " pneu_cheia=" + POR_VARIANTE[0] + " pneu_derrapada=" + POR_VARIANTE[1] + " pneu_parcial=" + POR_VARIANTE[2] + " pneu_falhada="
                + POR_VARIANTE[3] + " pneu_ligado=" + ligado + " lataria_marcadas=" + latarias + " lataria_sem_episodio=" + latariasSemEpisodio + " lataria_espalhadas=" + espalhadas + " lataria_lavada_na_chuva=" + lavadosNaChuva + " lataria_coberta_na_chuva=" + cobertosNaChuva + " pneu_no_contato=" + noContato + " pneu_pedaco_da_marca=" + pedacoTrocado + " pneu_longos=" + longos + " lataria_zona_desenhada_maior=" + zonaDesenhadaMaior + " lataria_teto_desenhado_maior=" + tetoDesenhadoMaior + " lataria_frente=" + POR_ZONA[FRENTE] + " lataria_tras="
                + POR_ZONA[TRAS] + " lataria_esquerda=" + POR_ZONA[ESQUERDA] + " lataria_direita=" + POR_ZONA[DIREITA] + " lataria_centesimos="
                + latariaCentesimos + " pneu_molhadas_na_batida=" + molhadasNaBatida + " pneu_molhadas_depois=" + molhadasDepois + " pneu_batidas_sem_molhar="
                + batidasSemMolhar + " pneu_batidas_sem_carro=" + batidasSemCarro + " lataria_sem_marca=" + latariaSemMarca + " lataria_no_teto=" + latariaNoTeto + " lataria_ligada=" + latariaLigada
                + " pneu_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " pneu_ultima_falha=" + ultimaFalha);
    }

    static void zerar() {
        plantados = 0L;
        naTela = 0L;
        guardados = 0L;
        barradosTeto = 0L;
        barradosOrcamento = 0L;
        semChao = 0L;
        recusados = 0L;
        descobertas = 0L;
        vistos = 0L;
        parados = 0L;
        longe = 0L;
        semFresco = 0L;
        ativados = 0L;
        amostras = 0L;
        varridas = 0L;
        molhadas = 0L;
        cadaveres = 0L;
        secos = 0L;
        barradosOpcao = 0L;
        java.util.Arrays.fill(POR_VARIANTE, 0L);
        latarias = 0L;
        java.util.Arrays.fill(POR_ZONA, 0L);
        latariaCentesimos = 0L;
        latariaSemMarca = 0L;
        latariaNoTeto = 0L;
        molhadasNaBatida = 0L;
        molhadasDepois = 0L;
        batidasSemMolhar = 0L;
        batidasSemCarro = 0L;
        TETO.zerar();
    }

    static String atropeloForte(String valor) {
        if ("padrao".equals(valor)) {
            atropeloForte = ATROPELO_FORTE;
            return "lataria_forte=" + atropeloForte;
        }
        try {
            float v = Float.parseFloat(valor.replace(',', '.'));
            if (Float.isNaN(v) || Float.isInfinite(v)) {
                return "lataria_forte=invalido";
            }
            atropeloForte = Math.max(ATROPELO_FORTE_MINIMO, Math.min(1.0f, v));
        } catch (NumberFormatException erro) {
            return "lataria_forte=invalido";
        }
        return "lataria_forte=" + atropeloForte;
    }

    static float atropeloForte() {
        return atropeloForte;
    }

    static float sorte(float x, float y) {
        return GoreSemente.uniforme(GoreSemente.misturar(PZMath.fastfloor(x * 8.0f), PZMath.fastfloor(y * 8.0f), CANAL_DO_PNEU, 0L, 0L), CANAL_DO_PNEU);
    }

    static boolean pula(float forca, float sorte) {
        return forca < FORCA_RALA && sorte < (FORCA_RALA - forca) / (FORCA_RALA - FORCA_SECA) * PULA_NO_FIM;
    }

    static float passoDoCarimbo(float casasPorSegundo) {
        return Math.max(PASSO_MINIMO, casasPorSegundo / CARIMBOS_POR_SEGUNDO_POR_RODA);
    }

    static float meiaVida(int material, boolean chuva) {
        float f = material >= 0 && material < FATOR_DO_PISO.length ? FATOR_DO_PISO[material] : 1.0f;
        return MEIA_VIDA * f * (chuva ? CHUVA : 1.0f);
    }

    static float enfraquecer(float forca, float passo, float meiaVida) {
        return forca * (float) Math.pow(0.5, passo / Math.max(0.1f, meiaVida));
    }

    static int variante(float forca, float skid, float sorte) {
        if (forca < FORCA_SECA) {
            return -1;
        }
        if (skid > 0.0f && skid < DERRAPA_ABAIXO && forca >= FORCA_PARCIAL) {
            return 1;
        }
        if (forca >= FORCA_CHEIA) {
            return 2;
        }
        if (forca >= FORCA_PARCIAL) {
            return sorte < PARCIAL_NO_MEIO ? 2 : 3;
        }
        return 3;
    }

    static int espessura(float forca) {
        return forca >= 0.8f ? 3 : forca >= 0.45f ? 2 : forca >= 0.2f ? 1 : 0;
    }

    static float mover(Roda r, float x, float y) {
        if (!r.temPosicao) {
            r.x = x;
            r.y = y;
            r.ox = x;
            r.oy = y;
            r.temPosicao = true;
            return 0.0f;
        }
        float dx = x - r.x;
        float dy = y - r.y;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d > SALTO) {
            r.x = x;
            r.y = y;
            r.ox = x;
            r.oy = y;
            r.temRumo = false;
            r.desde = 0.0f;
            r.curva = 0.0f;
            return 0.0f;
        }
        if (d < MOVEU) {
            return 0.0f;
        }
        float ux = dx / d;
        float uy = dy / d;
        if (r.temRumo) {
            float cos = Math.max(-1.0f, Math.min(1.0f, r.fx * ux + r.fy * uy));
            float angulo = (float) Math.acos(cos);
            if (angulo > 2.5f) {
                angulo = 0.0f;
            }
            r.curva = r.curva * 0.6f + angulo / Math.max(d, 0.1f) * 0.4f;
        }
        r.fx = ux;
        r.fy = uy;
        r.temRumo = true;
        r.ox = r.x;
        r.oy = r.y;
        r.x = x;
        r.y = y;
        r.desdeAmostra += d;
        return d;
    }

    static boolean ganhar(Roda r, float molhado, float rolado, float doCadaver) {
        boolean noChao = molhado >= LIMIAR;
        boolean noCorpo = doCadaver >= LIMIAR_DO_CADAVER;
        if (!noChao && !noCorpo) {
            return false;
        }
        if (r.forca <= 0.0f) {
            molhadas++;
            r.temPonta = false;
        }
        if (noChao) {
            r.forca = Math.min(1.0f, r.forca + Math.min(molhado, MOLHADO_QUE_CONTA) * Math.max(0.0f, Math.min(rolado, ROLADO_MAXIMO)) * SANGUE_POR_CASA);
        }
        if (noCorpo) {
            r.forca = Math.max(r.forca, Math.min(1.0f, doCadaver));
        }
        r.andado = 0.0f;
        return true;
    }

    static int carimbos(Roda r, float d, float passo, float skid, boolean imprime, float[] saida) {
        if (r.forca <= 0.0f || d <= 0.0f) {
            return 0;
        }
        int n = 0;
        r.desde += d;
        while (r.desde >= passo) {
            if (n >= CARIMBOS_POR_QUADRO) {
                r.desde = Math.min(r.desde, passo);
                break;
            }
            r.desde -= passo;
            float t = d - r.desde;
            float px = r.ox + r.fx * t;
            float py = r.oy + r.fy * t;
            if (r.naPoca) {
                continue;
            }
            r.forca = enfraquecer(r.forca, passo, r.meiaVida);
            r.andado += passo;
            if (r.forca < FORCA_SECA) {
                r.forca = 0.0f;
                r.desde = 0.0f;
                secos++;
                break;
            }
            if (!imprime) {
                continue;
            }
            float s = sorte(px, py);
            int v = variante(r.forca, skid, s);
            if (v < 0 || pula(r.forca, s)) {
                continue;
            }
            saida[n * 5] = px;
            saida[n * 5 + 1] = py;
            saida[n * 5 + 2] = v;
            saida[n * 5 + 3] = GorePegadaTipos.direcaoDoPneu(r.fx, r.fy);
            saida[n * 5 + 4] = espessura(r.forca);
            n++;
        }
        return n;
    }

    static boolean imprime(Carro c, int i, boolean adiante) {
        return imprime(c, i, adiante, true);
    }

    static boolean imprime(Carro c, int i, boolean adiante, boolean cabemTodas) {
        int par = c.parceiro[i];
        return c.frente[i] == adiante || par < 0 || c.rodas[par].forca <= 0.0f || cabemTodas && c.rodas[i].curva > CURVA_SEPARA;
    }

    static void medir(Carro c, int n, long agoraMs) {
        long antes = c.ms;
        if (antes <= 0L || agoraMs > antes || agoraMs < antes - 1000L) {
            c.ms = agoraMs;
        }
        if (antes <= 0L || agoraMs <= antes) {
            return;
        }
        float dt = (agoraMs - antes) / 1000.0f;
        if (dt > QUADRO_MAXIMO_S) {
            c.medido = false;
            return;
        }
        float peso = c.medido ? Math.min(1.0f, dt / MEDE_EM_S) : 1.0f;
        for (int i = 0; i < n; i++) {
            Roda r = c.rodas[i];
            r.velocidade += (c.andou[i] / dt - r.velocidade) * peso;
        }
        c.medido = true;
    }

    static float avancoDaRoda(Roda r, float avanco) {
        return Math.max(avanco, r.velocidade / CARIMBOS_POR_SEGUNDO_POR_RODA);
    }

    static boolean cabemTodas(Carro c, int n, float avanco) {
        float pedidos = 0.0f;
        for (int i = 0; i < n; i++) {
            pedidos += c.rodas[i].velocidade / avancoDaRoda(c.rodas[i], avanco);
        }
        return c.medido && avanco > 0.0f && pedidos <= TETO_POR_SEGUNDO;
    }

    static int classeDoPasso(float passo) {
        return passo <= ATE_O_CURTO ? CURTO : passo <= ATE_A_LONGA1 ? LONGA1 : LONGA2;
    }

    static float avanco(int classe, float casasPorSegundo) {
        return classe == LONGA1 ? AVANCO_DA_LONGA1 : classe == LONGA2 ? Math.max(AVANCO_DA_LONGA2, casasPorSegundo / CARIMBOS_POR_SEGUNDO_POR_RODA)
                : passoDoCarimbo(casasPorSegundo);
    }

    static int indiceDaClasse(int classe) {
        return classe == LONGA1 || classe == LONGA2 ? INDICE_DA_CLASSE + classe : 0;
    }

    static int classeDoIndice(int indice) {
        return indice == INDICE_DA_CLASSE + LONGA1 ? LONGA1 : indice == INDICE_DA_CLASSE + LONGA2 ? LONGA2 : CURTO;
    }

    static int direcaoDaCorrente(float dx, float dy) {
        double teta = Math.toDegrees(Math.atan2(dx, -dy));
        teta = ((teta % 360.0) + 360.0) % 360.0;
        return (int) Math.round(teta / 22.5) % 16;
    }

    static int corrente(Roda r, float avanco, float skid, boolean imprime, float[] saida) {
        if (r.forca <= 0.0f || !r.temPosicao || avanco <= 0.0f) {
            return 0;
        }
        if (!r.temPonta) {
            r.pontaX = r.x;
            r.pontaY = r.y;
            r.temPonta = true;
            return 0;
        }
        float dx = r.x - r.pontaX;
        float dy = r.y - r.pontaY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist > avanco * SALTO_DA_CORRENTE) {
            r.pontaX = r.x;
            r.pontaY = r.y;
            return 0;
        }
        int n = 0;
        while (dist >= avanco && n < CARIMBOS_POR_QUADRO) {
            int k = direcaoDaCorrente(dx, dy);
            double a = Math.toRadians(k * 22.5);
            float ux = (float) Math.sin(a);
            float uy = (float) -Math.cos(a);
            float cx = r.pontaX + ux * avanco * 0.5f;
            float cy = r.pontaY + uy * avanco * 0.5f;
            r.pontaX += ux * avanco;
            r.pontaY += uy * avanco;
            dx = r.x - r.pontaX;
            dy = r.y - r.pontaY;
            dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (r.naPoca) {
                continue;
            }
            r.forca = enfraquecer(r.forca, avanco, r.meiaVida);
            r.andado += avanco;
            if (r.forca < FORCA_SECA) {
                r.forca = 0.0f;
                r.temPonta = false;
                secos++;
                break;
            }
            if (!imprime) {
                continue;
            }
            float s = sorte(cx, cy);
            int v = variante(r.forca, skid, s);
            if (v < 0 || pula(r.forca, s)) {
                continue;
            }
            saida[n * 5] = cx;
            saida[n * 5 + 1] = cy;
            saida[n * 5 + 2] = v;
            saida[n * 5 + 3] = k % GorePegadaTipos.DIRECOES;
            saida[n * 5 + 4] = espessura(r.forca);
            n++;
        }
        return n;
    }

    static boolean opcaoDeixa() {
        return ligado && GorePegada.ligado() && GoreChave.ligado();
    }

    static boolean latariaPode() {
        return latariaLigada && GoreChave.ligado() && GoreSangue.sangueLigado() && GoreRede.autoridade();
    }

    static void quadro() {
        GoreLataria.quadro();
        if (GameServer.server || !opcaoDeixa()) {
            return;
        }
        long agoraMs = System.currentTimeMillis();
        if (ATIVOS.isEmpty() && agoraMs - descobertaMs < DESCOBRE_MS && agoraMs >= descobertaMs) {
            return;
        }
        try {
            if (Thread.currentThread() == GameWindow.gameThread) {
                andarTudo(agoraMs, false);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void quadroServidor() {
        GoreLataria.enviarPendentes(System.currentTimeMillis());
        if (!GameServer.server || !opcaoDeixa()) {
            return;
        }
        long agoraMs = System.currentTimeMillis();
        if (ATIVOS.isEmpty() && agoraMs - descobertaMs < DESCOBRE_MS && agoraMs >= descobertaMs) {
            return;
        }
        try {
            andarTudo(agoraMs, true);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void andarTudo(long agoraMs, boolean servidor) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return;
        }
        double agoraHoras = GameTime.getInstance().getWorldAgeHours();
        if (agoraMs - descobertaMs >= DESCOBRE_MS || agoraMs < descobertaMs) {
            descobertaMs = agoraMs;
            descobrir(celula, agoraHoras, servidor);
        }
        for (int i = 0; i < ATIVOS.size(); i++) {
            andar(celula, ATIVOS.get(i), agoraMs, agoraHoras, servidor);
        }
    }

    static void descobrir(IsoCell celula, double agoraHoras, boolean servidor) {
        ATIVOS.clear();
        descobertas++;
        Set<BaseVehicle> todos = celula.getVehicles();
        if (todos == null || todos.isEmpty()) {
            return;
        }
        IsoPlayer eu = servidor ? null : IsoPlayer.getInstance();
        if (!servidor && eu == null) {
            return;
        }
        for (BaseVehicle v : todos) {
            if (v == null) {
                continue;
            }
            vistos++;
            float x = v.getX();
            float y = v.getY();
            Carro c = CARROS.get(v);
            boolean andou = c != null && Math.hypot(x - c.x, y - c.y) > ANDOU;
            if (c != null) {
                c.x = x;
                c.y = y;
                if (c.molhado() && agoraHoras - c.hora > SECA_PARADO_HORAS) {
                    c.secar();
                }
            }
            if (!andou && v.getCurrentAbsoluteSpeedKmHour() < ANDANDO_KMH) {
                parados++;
                continue;
            }
            if (!servidor && Math.hypot(x - eu.getX(), y - eu.getY()) > PERTO_DA_TELA) {
                longe++;
                continue;
            }
            if ((c == null || !c.molhado()) && !frescoPerto(celula, v, x, y, agoraHoras)) {
                semFresco++;
                continue;
            }
            if (c == null) {
                VehicleScript s = v.getScript();
                if (s == null || s.getWheelCount() <= 0) {
                    continue;
                }
                if (CARROS.size() >= CARROS_MAXIMOS) {
                    esquecerSecos();
                }
                c = carroDoScript(s);
                c.x = x;
                c.y = y;
                c.hora = agoraHoras;
                CARROS.put(v, c);
            }
            if (ATIVOS.size() < ATIVOS_MAXIMOS) {
                ATIVOS.add(v);
                ativados++;
            }
        }
    }

    static boolean frescoPerto(IsoCell celula, BaseVehicle v, float x, float y, double agoraHoras) {
        int z = PZMath.fastfloor(v.getZ());
        if (fresco(celula, x, y, z, agoraHoras)) {
            return true;
        }
        Vector3f velocidade = v.getLinearVelocity(VETOR.get());
        return fresco(celula, x + velocidade.x * OLHA_ADIANTE_S, y + velocidade.z * OLHA_ADIANTE_S, z, agoraHoras);
    }

    static boolean fresco(IsoCell celula, float x, float y, int z, double agoraHoras) {
        IsoGridSquare q = celula.getGridSquare(PZMath.fastfloor(x), PZMath.fastfloor(y), z);
        IsoChunk c = q == null ? null : q.getChunk();
        return c != null && GorePegadaFresco.podeTerFresco(c.floorBloodSplats, agoraHoras);
    }

    static void andar(IsoCell celula, BaseVehicle v, long agoraMs, double agoraHoras, boolean servidor) {
        Carro c = CARROS.get(v);
        VehicleScript s = v.getScript();
        if (c == null || s == null) {
            return;
        }
        int n = Math.min(Math.min(s.getWheelCount(), c.rodas.length), v.wheelInfo.length);
        if (n <= 0) {
            return;
        }
        float casas = v.getCurrentAbsoluteSpeedKmHour() / 3.6f;
        float passo = passoDoCarimbo(casas);
        int classe = classeDoPasso(passo);
        float avanco = avanco(classe, casas);
        int z = PZMath.fastfloor(v.getZ());
        Vector3f p = VETOR.get();
        v.getForwardVector(p);
        float frenteX = p.x;
        float frenteY = p.z;
        for (int i = 0; i < n; i++) {
            VehicleScript.Wheel w = s.getWheel(i);
            if (w == null) {
                c.andou[i] = 0.0f;
                continue;
            }
            v.getWorldPos(w.offset.x, alturaDoContato(w.offset.y, s.getSuspensionRestLength(), v.wheelInfo[i].suspensionLength, w.radius), w.offset.z, p);
            noContato++;
            c.andou[i] = mover(c.rodas[i], p.x, p.y);
            passarPorCima(c.rodas[i], c.andou[i]);
        }
        Roda guia = c.rodas[0];
        boolean adiante = !guia.temRumo || guia.fx * frenteX + guia.fy * frenteY >= 0.0f;
        medir(c, n, agoraMs);
        boolean cabem = cabemTodas(c, n, avanco);
        float[] saida = SAIDA.get();
        for (int i = 0; i < n; i++) {
            Roda r = c.rodas[i];
            float d = c.andou[i];
            if (d <= 0.0f) {
                continue;
            }
            if (r.desdeAmostra >= PASSO_DE_AMOSTRA) {
                amostrar(celula, c, r, z, agoraHoras);
            }
            if (r.classe != classe) {
                r.classe = classe;
                r.temPonta = false;
                r.desde = 0.0f;
            }
            boolean deixa = imprime(c, i, adiante, cabem);
            int k = corrente(r, avancoDaRoda(r, avanco), v.wheelInfo[i].skidInfo, deixa, saida);
            for (int j = 0; j < k; j++) {
                carimbar(celula, saida[j * 5], saida[j * 5 + 1], z, (int) saida[j * 5 + 2], (int) saida[j * 5 + 3], (int) saida[j * 5 + 4], agoraMs,
                        agoraHoras, servidor, classe);
            }
        }
    }

    static void amostrar(IsoCell celula, Carro c, Roda r, int z, double agoraHoras) {
        float rolado = Math.min(r.desdeAmostra, ROLADO_MAXIMO);
        r.desdeAmostra = 0.0f;
        amostras++;
        IsoGridSquare q = celula.getGridSquare(PZMath.fastfloor(r.x), PZMath.fastfloor(r.y), z);
        IsoChunk ch = q == null ? null : q.getChunk();
        float molhado = 0.0f;
        float doCadaver = 0.0f;
        if (ch != null && GorePegadaFresco.podeTerFresco(ch.floorBloodSplats, agoraHoras)) {
            varridas++;
            molhado = GorePegada.molhadoNoPe(celula, ch, r.x, r.y, z, agoraHoras);
            doCadaver = cadaver(q, agoraHoras);
        }
        r.naPoca = ganhar(r, molhado, rolado, doCadaver);
        if (r.naPoca) {
            c.hora = agoraHoras;
        }
        if (q != null && r.forca > 0.0f) {
            r.meiaVida = meiaVida(GorePegada.material(q), GorePegada.molhaASola(q));
        }
    }

    static float cadaver(IsoGridSquare q, double agoraHoras) {
        List<IsoDeadBody> corpos = q.getDeadBodys();
        float melhor = 0.0f;
        for (int i = 0; corpos != null && i < corpos.size(); i++) {
            IsoDeadBody b = corpos.get(i);
            if (b == null || b.isSkeleton() || b.getDeathTime() < 0.0f) {
                continue;
            }
            melhor = Math.max(melhor, GoreCorChao.molhado((float) (agoraHoras - b.getDeathTime())));
        }
        if (melhor >= LIMIAR_DO_CADAVER) {
            cadaveres++;
        }
        return melhor;
    }

    static boolean carimbar(IsoCell celula, float x, float y, int z, int variante, int direcao, int espessura, long agoraMs, double agoraHoras,
                            boolean servidor) {
        return carimbar(celula, x, y, z, variante, direcao, espessura, agoraMs, agoraHoras, servidor, CURTO);
    }

    static boolean carimbar(IsoCell celula, float x, float y, int z, int variante, int direcao, int espessura, long agoraMs, double agoraHoras,
                            boolean servidor, int classe) {
        if (!opcaoDeixa()) {
            barradosOpcao++;
            return false;
        }
        IsoGridSquare q = celula.getGridSquare(PZMath.fastfloor(x), PZMath.fastfloor(y), z);
        if (q == null || q.getChunk() == null || !q.isSolidFloor() || q.HasStairs()) {
            semChao++;
            return false;
        }
        IsoChunk ch = GorePegada.pedacoDaMarca(q.getChunk(), x, y, z);
        if (ch != q.getChunk()) {
            pedacoTrocado++;
        }
        GorePegadaFresco.Mapa mapa = GorePegadaFresco.mapa(ch, ch.floorBloodSplats, agoraHoras, agoraMs);
        if (mapa.pneus >= ORCAMENTO) {
            barradosOrcamento++;
            return false;
        }
        if (!TETO.admitir(agoraMs, servidor ? TETO_NO_SERVIDOR : TETO_POR_SEGUNDO)) {
            barradosTeto++;
            return false;
        }
        int tipo = GorePegadaTipos.tipoDoPneu(variante, direcao);
        float zMarcada = GoreCorChao.marcarNova(z);
        float desloca = GorePegada.compensacao(zMarcada);
        float[] lugar = GoreManchas.celulas(ch.wx, ch.wy, x + desloca, y + desloca, tipo, 1, espessura);
        if (lugar.length < 2) {
            semChao++;
            return false;
        }
        if (!GoreGuarda.plantar(ch, lugar[0], lugar[1], zMarcada, tipo, indiceDaClasse(classe))) {
            recusados++;
            return false;
        }
        GorePegadaFresco.plantou(ch, false, true);
        plantados++;
        if (classe != CURTO) {
            longos++;
        }
        if (servidor) {
            guardados++;
        } else {
            naTela++;
        }
        POR_VARIANTE[variante]++;
        return true;
    }

    static float subida(float kmh, String golpe, int lateral) {
        float forte = atropeloForte;
        float base = Math.min(forte * MAXIMO_POR_FORTE, Math.max(0.0f, (kmh - KMH_SEM_MARCA) / (KMH_DE_REFERENCIA - KMH_SEM_MARCA)) * forte);
        float pelaLateral = FATOR_DA_LATERAL[Math.max(0, Math.min(FATOR_DA_LATERAL.length - 1, lateral))];
        return base * fatorDoGolpe(golpe) * pelaLateral;
    }

    static float fatorDoGolpe(String golpe) {
        return "mata".equals(golpe) ? 1.0f : "derruba".equals(golpe) ? 0.6f : "cambaleio".equals(golpe) ? 0.25f : 0.4f;
    }

    static int zona(float lx, float lz, float meiaLargura, float meioComprimento) {
        float pelaFrente = Math.abs(lz) / Math.max(0.1f, meioComprimento);
        float peloLado = Math.abs(lx) / Math.max(0.1f, meiaLargura);
        if (pelaFrente >= peloLado) {
            return lz >= 0.0f ? FRENTE : TRAS;
        }
        return lx >= 0.0f ? ESQUERDA : DIREITA;
    }

    static float novaIntensidade(float antes, float sobe) {
        return Math.min(TETO_DA_LATARIA, Math.max(0.0f, antes) + Math.max(0.0f, sobe));
    }

    static void lataria(Object veiculo, Object personagem, float kmh, GoreQuedas.Clipe clipe, int lateral) {
        try {
            if (!latariaPode() || !(veiculo instanceof BaseVehicle carro) || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            GoreAtropelo.Linha linha = clipe == null ? null : clipe.carro();
            float sobe = subida(kmh, linha == null ? "" : linha.golpe(), lateral >= 0 ? lateral : linha == null ? 0 : linha.lateral());
            if (sobe < 0.01f) {
                latariaSemMarca++;
                return;
            }
            VehicleScript s = carro.getScript();
            Vector3f local = carro.getLocalPos(zumbi.getX(), zumbi.getY(), zumbi.getZ(), VETOR.get());
            Vector3f ext = s == null ? null : s.getExtents();
            int qual = zona(local.x, local.z, ext == null ? 0.8f : ext.x * 0.5f, ext == null ? 2.0f : ext.z * 0.5f);
            float antes = carro.getBloodIntensity(ZONAS[qual]);
            float depois = novaIntensidade(antes, sobe);
            GoreLataria.anotarSangue(carro, somaDasZonas(carro), sobe);
            if (depois - antes < 0.01f) {
                latariaNoTeto++;
                return;
            }
            carro.setBloodIntensity(ZONAS[qual], depois);
            latarias++;
            POR_ZONA[qual]++;
            latariaCentesimos += Math.round((depois - antes) * 100.0f);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static int lateralDoContato(float lx, float meiaLargura) {
        float fora = Math.abs(lx) / Math.max(0.1f, meiaLargura);
        return fora < 0.35f ? 0 : fora < 0.7f ? 1 : fora < 1.0f ? 2 : 3;
    }

    static boolean novoContato(Long antes, long agoraMs) {
        return antes == null || agoraMs - antes >= CONTATO_MS || agoraMs < antes;
    }

    static void latariaSemEpisodio(BaseVehicle carro, IsoZombie zumbi, float kmh) {
        try {
            if (!latariaLigada || carro == null || zumbi == null || !GoreRede.autoridade() || !GoreSangue.sangueLigado()) {
                return;
            }
            long agora = System.currentTimeMillis();
            synchronized (CONTATOS) {
                if (!novoContato(CONTATOS.get(zumbi), agora)) {
                    return;
                }
                CONTATOS.put(zumbi, agora);
            }
            VehicleScript s = carro.getScript();
            Vector3f local = carro.getLocalPos(zumbi.getX(), zumbi.getY(), zumbi.getZ(), VETOR.get());
            Vector3f ext = s == null ? null : s.getExtents();
            String golpe = zumbi.isDead() ? "mata" : zumbi.isKnockedDown() ? "derruba" : "cambaleio";
            float meiaLargura = ext == null ? 0.8f : ext.x * 0.5f;
            int qual = zona(local.x, local.z, meiaLargura, ext == null ? 2.0f : ext.z * 0.5f);
            latariaDaBatida(carro, qual, golpe, kmh, qual == FRENTE || qual == TRAS ? lateralDoContato(local.x, meiaLargura) : 2);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean latariaDaBatida(BaseVehicle carro, int qual, String golpe, float kmh, int lateral) {
        try {
            float sobe = subida(kmh, golpe, lateral) * SOBE_SEM_EPISODIO;
            if (sobe < 0.01f) {
                latariaSemMarca++;
                return false;
            }
            float[] antes = new float[ZONAS.length];
            float havia = 0.0f;
            for (int z = 0; z < ZONAS.length; z++) {
                antes[z] = carro.getBloodIntensity(ZONAS[z]);
                havia += antes[z];
            }
            GoreLataria.anotarSangue(carro, havia, sobe);
            float[] depois = sujar(antes, qual, sobe);
            int mudou = 0;
            for (int z = 0; z < ZONAS.length; z++) {
                int ganho = Math.round(depois[z] * 100.0f) - Math.round(antes[z] * 100.0f);
                if (ganho >= 1) {
                    carro.setBloodIntensity(ZONAS[z], noByteDoJogo(depois[z]));
                    latariaCentesimos += ganho;
                    mudou++;
                    if (z != qual) {
                        espalhadas++;
                    }
                }
            }
            if (mudou == 0) {
                latariaNoTeto++;
                return false;
            }
            latarias++;
            latariasSemEpisodio++;
            POR_ZONA[qual]++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static Object[] lerBatida(String chave) {
        if (chave == null || !chave.startsWith(CHAVE_DA_BATIDA)) {
            return null;
        }
        String[] p = chave.substring(CHAVE_DA_BATIDA.length()).split("_");
        if (p.length < 4 || p.length > 5) {
            return null;
        }
        try {
            int id = Integer.parseInt(p[0]);
            int qual = "F".equals(p[1]) ? FRENTE : "T".equals(p[1]) ? TRAS : "E".equals(p[1]) ? ESQUERDA : "D".equals(p[1]) ? DIREITA : -1;
            String golpe = p[2];
            float kmh = Float.parseFloat(p[3]);
            int dano = -1;
            if (p.length == 5) {
                if (!p[4].startsWith("dano")) {
                    return null;
                }
                dano = Integer.parseInt(p[4].substring(4));
                if (dano < 0) {
                    return null;
                }
            }
            if (id < 0 || qual < 0 || !("mata".equals(golpe) || "derruba".equals(golpe) || "cambaleio".equals(golpe)) || !(kmh >= 0.0f && kmh <= 300.0f)
                    || dano > 100) {
                return null;
            }
            return new Object[] {id, qual, golpe, kmh, dano};
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static String batidaDeTeste(String chave) {
        return batidaDeTeste(chave, GoreRede.autoridade());
    }

    static String batidaDeTeste(String chave, boolean autoridade) {
        Object[] b = lerBatida(chave);
        if (b == null) {
            return "lataria_batida=invalida";
        }
        if (!autoridade) {
            return "lataria_batida=so_servidor";
        }
        if (!latariaLigada || !GoreChave.ligado() || !GoreSangue.sangueLigado()) {
            return "lataria_batida=desligada";
        }
        BaseVehicle carro = carroPerto(0.0f, 0.0f, (Integer) b[0]);
        if (carro == null) {
            return "lataria_batida=sem_carro";
        }
        int qual = (Integer) b[1];
        int lateral = qual == FRENTE || qual == TRAS ? 0 : 2;
        boolean subiu = latariaDaBatida(carro, qual, (String) b[2], (Float) b[3], lateral);
        int dano = (Integer) b[4];
        if (dano >= 0) {
            carro.damageFromHitChr(qual == TRAS ? 0 : dano, qual == TRAS ? dano : 0);
        }
        return "lataria_batida=feita subiu=" + subiu + " dano=" + (dano >= 0 ? String.valueOf(dano) : "nada") + " " + estadoDoCarro(carro);
    }

    static String estadoDeTeste(String chave) {
        try {
            int id = Integer.parseInt(chave.substring(CHAVE_DO_ESTADO.length()));
            BaseVehicle carro = carroPerto(0.0f, 0.0f, id);
            return carro == null ? "lataria_estado=sem_carro id=" + id : "lataria_estado " + estadoDoCarro(carro);
        } catch (NumberFormatException | IndexOutOfBoundsException erro) {
            return "lataria_estado=invalido";
        }
    }

    static String estadoDoCarro(BaseVehicle carro) {
        float[] z = new float[ZONAS.length];
        for (int k = 0; k < ZONAS.length; k++) {
            z[k] = carro.getBloodIntensity(ZONAS[k]);
        }
        Object hora = carro.hasModData() ? carro.getModData().rawget(GoreLataria.CHAVE_DA_HORA) : null;
        double agora = GameTime.getInstance() == null ? -1.0 : GameTime.getInstance().getWorldAgeHours();
        return GoreLataria.linhaDoEstado(carro.getId(), GameServer.server ? "servidor" : GoreRede.solo() ? "solo" : "cliente", z, hora, agora,
                carro.getSprite() == null || carro.getSprite().modelSlot == null ? null : carro.getSprite().modelSlot.model);
    }

    public static void teto(float[] zonas, float[] extras) {
        teto(null, zonas, extras);
    }

    public static float[][] teto(Object shader, float[] zonas, float[] extras) {
        float[][] par = GoreLataria.noDesenho(shader, zonas, extras);
        try {
            if (zonas == null || extras == null || zonas.length < 16 || extras.length < 1) {
                return par;
            }
            if (par[0] == zonas) {
                float t = tetoLigado() ? tetoDasZonas(zonas[0], zonas[4], zonas[11], zonas[3]) : 0.0f;
                if (extras[0] != t) {
                    extras[0] = t;
                }
            }
            float[] z = par[0];
            zonaDesenhadaMaior = Math.max(zonaDesenhadaMaior, Math.max(Math.max(z[0], z[4]), Math.max(z[11], z[3])));
            tetoDesenhadoMaior = Math.max(tetoDesenhadoMaior, par[1][0]);
        } catch (Throwable erro) {
            falhar(erro);
        }
        return par;
    }

    static float somaDasZonas(BaseVehicle carro) {
        float soma = 0.0f;
        for (String z : ZONAS) {
            soma += carro.getBloodIntensity(z);
        }
        return soma;
    }

    static boolean tetoLigado() {
        return latariaLigada && GoreChave.ligado();
    }

    static float tetoDasZonas(float frente, float tras, float esquerda, float direita) {
        float media = (Math.max(0.0f, frente) + Math.max(0.0f, tras) + Math.max(0.0f, esquerda) + Math.max(0.0f, direita)) / 4.0f;
        return Math.max(0.0f, Math.min(TETO_DA_LATARIA, (media - TETO_COMECA) / (TETO_DA_LATARIA - TETO_COMECA)));
    }

    static float baixaNaChuva(float chuva, float horas) {
        return chuva < GoreChuva.CHUVA_MINIMA || horas <= 0.0f ? 0.0f : CHUVA_LAVA_POR_HORA * chuva * horas;
    }

    static int lavarNaChuva(int[] centesimos, float[] resto, float baixa) {
        resto[0] += Math.max(0.0f, baixa);
        int u = (int) Math.floor(resto[0] * 100.0f + 1.0e-4f);
        if (u <= 0) {
            return 0;
        }
        resto[0] = Math.max(0.0f, resto[0] - u / 100.0f);
        int mudou = 0;
        for (int i = 0; i < centesimos.length; i++) {
            int depois = Math.max(0, centesimos[i] - u);
            if (depois != centesimos[i]) {
                centesimos[i] = depois;
                mudou++;
            }
        }
        return mudou;
    }

    static final class Lavagem {
        int faltam;
        double proxima;
        double passo;
    }

    static int centesimosDaChuva(float[] resto, float baixa) {
        resto[0] += Math.max(0.0f, baixa);
        int u = (int) Math.floor(resto[0] * 100.0f + 1.0e-4f);
        if (u <= 0) {
            return 0;
        }
        resto[0] = Math.max(0.0f, resto[0] - u / 100.0f);
        return u;
    }

    static void agendarLavagem(Lavagem l, int centesimos, double agoraHoras, float horas) {
        if (centesimos <= 0) {
            return;
        }
        l.faltam += centesimos;
        l.passo = Math.max(1.0e-6, horas) / l.faltam;
        if (l.proxima <= 0.0 || l.proxima > agoraHoras + horas) {
            l.proxima = agoraHoras;
        }
    }

    static int devidas(Lavagem l, double agoraHoras, int maximo) {
        int n = 0;
        while (l.faltam > 0 && agoraHoras >= l.proxima && n < maximo) {
            l.faltam--;
            l.proxima += l.passo;
            n++;
        }
        return n;
    }

    static boolean lavarUm(BaseVehicle v) {
        int resta = 0;
        boolean mudou = false;
        for (String zona : ZONAS) {
            int c = Math.round(v.getBloodIntensity(zona) * 100.0f);
            if (c > 0) {
                c--;
                v.setBloodIntensity(zona, noByteDoJogo(c / 100.0f));
                mudou = true;
            }
            resta += c;
        }
        if (resta == 0) {
            GoreLataria.esquecerSangue(v);
        }
        if (mudou) {
            lavadosNaChuva++;
        }
        return resta > 0;
    }

    static void lavarCarros(float chuva, float horas) {
        try {
            if (!latariaLigada || !GoreChave.ligado() || !GoreRede.autoridade() || GameTime.getInstance() == null) {
                return;
            }
            float baixa = baixaNaChuva(chuva, horas);
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
            if (baixa <= 0.0f || celula == null || celula.getVehicles() == null) {
                return;
            }
            double agora = GameTime.getInstance().getWorldAgeHours();
            for (BaseVehicle v : celula.getVehicles()) {
                if (v == null) {
                    continue;
                }
                if (somaDasZonas(v) <= 0.0f) {
                    RESTO_DA_CHUVA.remove(v);
                    LAVANDO.remove(v);
                    GoreLataria.esquecerSangue(v);
                    continue;
                }
                IsoGridSquare q = v.getSquare();
                if (q == null || !q.isOutside()) {
                    cobertosNaChuva++;
                    continue;
                }
                int u = centesimosDaChuva(RESTO_DA_CHUVA.computeIfAbsent(v, k -> new float[1]), baixa);
                if (u > 0) {
                    agendarLavagem(LAVANDO.computeIfAbsent(v, k -> new Lavagem()), u, agora, horas);
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void escorrerChuva(double agoraHoras) {
        try {
            if (LAVANDO.isEmpty() || !GoreRede.autoridade()) {
                return;
            }
            synchronized (LAVANDO) {
                Iterator<Map.Entry<BaseVehicle, Lavagem>> it = LAVANDO.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BaseVehicle, Lavagem> e = it.next();
                    BaseVehicle v = e.getKey();
                    Lavagem l = e.getValue();
                    if (v == null || l == null) {
                        it.remove();
                        continue;
                    }
                    IsoGridSquare q = v.getSquare();
                    if (q == null || !q.isOutside()) {
                        cobertosNaChuva++;
                        it.remove();
                        continue;
                    }
                    int n = devidas(l, agoraHoras, LAVAGENS_POR_TIQUE);
                    boolean resta = true;
                    for (int k = 0; k < n && resta; k++) {
                        resta = lavarUm(v);
                    }
                    if (!resta || l.faltam <= 0) {
                        it.remove();
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float molhaNaBatida(float kmh, boolean morto, boolean derrubado) {
        if (kmh < KMH_SEM_MARCA) {
            return 0.0f;
        }
        return morto ? MOLHA_NA_MORTE : derrubado ? MOLHA_NA_DERRUBADA : MOLHA_NO_CAMBALEIO;
    }

    static boolean molhar(Roda r, float forca) {
        float f = Math.min(1.0f, forca);
        if (f <= r.forca) {
            return false;
        }
        if (r.forca <= 0.0f) {
            molhadas++;
            r.temPonta = false;
        }
        r.forca = f;
        r.andado = 0.0f;
        return true;
    }

    static int aplicarBatida(Carro c, int zona, float forca) {
        if (forca <= 0.0f) {
            return 0;
        }
        int agora = 0;
        for (int i = 0; i < c.rodas.length; i++) {
            boolean ja = zona == FRENTE ? c.frente[i] : zona == TRAS ? !c.frente[i] : zona == ESQUERDA ? c.lateral[i] >= 0.0f : c.lateral[i] < 0.0f;
            if (ja) {
                agora += molhar(c.rodas[i], forca) ? 1 : 0;
            } else if (zona == FRENTE || zona == TRAS) {
                Roda r = c.rodas[i];
                r.molharForca = Math.max(r.molharForca, Math.min(1.0f, forca));
                r.molharEm = c.entreEixos;
            }
        }
        return agora;
    }

    static boolean passarPorCima(Roda r, float d) {
        if (r.molharEm <= 0.0f || d <= 0.0f) {
            return false;
        }
        r.molharEm -= d;
        if (r.molharEm > 0.0f) {
            return false;
        }
        r.molharEm = 0.0f;
        boolean molhou = molhar(r, r.molharForca);
        r.molharForca = 0.0f;
        if (molhou) {
            molhadasDepois++;
        }
        return molhou;
    }

    static BaseVehicle carroPerto(float x, float y, int id) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null || celula.getVehicles() == null) {
            return null;
        }
        BaseVehicle melhor = null;
        float perto = PERTO_DO_CARRO;
        for (BaseVehicle v : celula.getVehicles()) {
            if (v == null) {
                continue;
            }
            if (id >= 0) {
                if (v.getId() == id) {
                    return v;
                }
                continue;
            }
            float d = (float) Math.hypot(v.getX() - x, v.getY() - y);
            if (d <= perto) {
                perto = d;
                melhor = v;
            }
        }
        return melhor;
    }

    static void batidaMolha(BaseVehicle carro, float x, float y, float z, boolean morto, boolean derrubado) {
        GoreLataria.marcarBatida(carro);
        try {
            if (!opcaoDeixa()) {
                return;
            }
            if (carro == null) {
                batidasSemCarro++;
                return;
            }
            VehicleScript s = carro.getScript();
            float forca = molhaNaBatida(carro.getCurrentAbsoluteSpeedKmHour(), morto, derrubado);
            if (s == null || s.getWheelCount() <= 0 || forca <= 0.0f) {
                batidasSemMolhar++;
                return;
            }
            Carro c = CARROS.get(carro);
            if (c == null) {
                if (CARROS.size() >= CARROS_MAXIMOS) {
                    esquecerSecos();
                }
                c = carroDoScript(s);
                c.x = carro.getX();
                c.y = carro.getY();
                CARROS.put(carro, c);
            }
            Vector3f local = carro.getLocalPos(x, y, z, VETOR.get());
            Vector3f ext = s.getExtents();
            int qual = zona(local.x, local.z, ext == null ? 0.8f : ext.x * 0.5f, ext == null ? 2.0f : ext.z * 0.5f);
            aplicarBatida(c, qual, forca);
            if (GameTime.getInstance() != null) {
                c.hora = GameTime.getInstance().getWorldAgeHours();
            }
            descobertaMs = 0L;
            molhadasNaBatida++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float alturaDoContato(float centro, float repouso, float curso, float raio) {
        return (curso == 0.0f ? centro : centro + repouso - curso) - raio;
    }

    static float[] sujar(float[] zonas, int qual, float sobe) {
        float total = 0.0f;
        for (float z : zonas) {
            total += Math.max(0.0f, z);
        }
        float carga = Math.min(1.0f, total / CARGA_QUE_ESPALHA);
        float[] depois = zonas.clone();
        depois[qual] = novaIntensidade(zonas[qual], sobe);
        for (int v : VIZINHAS[qual]) {
            depois[v] = novaIntensidade(zonas[v], sobe * ESPALHA_NA_VIZINHA * carga);
        }
        depois[OPOSTA[qual]] = novaIntensidade(zonas[OPOSTA[qual]], sobe * ESPALHA_NA_OPOSTA * carga);
        return depois;
    }

    static float noByteDoJogo(float v) {
        return (Math.round(Math.max(0.0f, Math.min(TETO_DA_LATARIA, v)) * 100.0f) + 0.25f) / 100.0f;
    }

    static void esquecerSecos() {
        synchronized (CARROS) {
            Iterator<Map.Entry<BaseVehicle, Carro>> it = CARROS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<BaseVehicle, Carro> e = it.next();
                if (!e.getValue().molhado() && !ATIVOS.contains(e.getKey())) {
                    it.remove();
                }
            }
        }
    }

    static void esquecerTudo() {
        CARROS.clear();
        ATIVOS.clear();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    static final class Vazao {
        private long ultimoMs = -1L;
        private double fichas;

        synchronized boolean admitir(long agoraMs, int porSegundo) {
            double folga = Math.max(1.0, porSegundo * (double) FOLGA_DO_TETO_S);
            if (ultimoMs < 0L || agoraMs < ultimoMs) {
                ultimoMs = agoraMs;
                fichas = folga;
            }
            fichas = Math.min(folga, fichas + (agoraMs - ultimoMs) * porSegundo / 1000.0);
            ultimoMs = agoraMs;
            if (fichas < 1.0) {
                return false;
            }
            fichas -= 1.0;
            return true;
        }

        synchronized void zerar() {
            ultimoMs = -1L;
            fichas = 0.0;
        }
    }
}
