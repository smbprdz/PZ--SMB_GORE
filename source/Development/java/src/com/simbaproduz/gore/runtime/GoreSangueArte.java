package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.math.PZMath;
import zombie.core.textures.ColorInfo;
import zombie.core.textures.Texture;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoDirections;
import zombie.iso.IsoFloorBloodSplat;
import zombie.iso.IsoGridSquare;
import zombie.iso.sprite.IsoSprite;
import zombie.iso.sprite.IsoSpriteManager;

public final class GoreSangueArte {
    static final String DONO = "com/simbaproduz/gore/runtime/GoreSangueArte";
    static final String DESCRITOR_DO_DESENHO = "(Lzombie/iso/sprite/IsoSprite;FFFLzombie/core/textures/ColorInfo;Ljava/lang/Object;)V";
    static final String PREFIXO = "smbgore_chao_";
    static final String TEXTURA_DE_PROVA = "smbgore_chao_corpo_0_s";
    static final String DO_JOGO_SEM_MARCA = "j_";
    static final float MOLHADO_ATE_HORAS = 0.5f;
    static final int CODIGO = 16;
    static final int SO_VOO = -2;
    static final int CODIGOS = 16;
    static final int GOTAS = 12;
    static final int PEQUENAS = 12;
    static final int DIRECIONAIS = 2;
    static final int POCAS = 4;
    static final int PRIMEIRA_GOTA = 0;
    static final int PRIMEIRA_PEQUENA = 8;
    static final int GOLPE = 16;
    static final int TIRO = 17;
    static final int JATO = 18;
    static final int ARRASTO = 19;
    static final int POCA = 20;
    static final int DO_JOGO = 21;
    static final int POCA_CORPO = 0;
    static final int POCA_PESCOCO = 1;
    static final int POCA_EXPLOSAO = 2;
    static final int POCA_MEDIA = 3;
    static final String[] FAMILIA = {"golpe", "tiro", "jato", "arrasto"};
    static final String[] TIPO_DA_POCA = {"corpo", "pescoco", "explosao", "media"};
    static final String[] ESTAGIO = {"m", "s"};
    static final float FRENTE_DO_RESPINGO = 0.6f;
    static final float FRENTE_DO_JATO = 0.55f;
    static final float RAIO_DA_POCA_GRANDE = 0.55f;
    static final float RAIO_DA_POCA_MEDIA = 0.35f;
    static final float ALCANCE_DO_RESPINGO = 1.3f;
    static final float PASSO_DO_ARRASTO = 0.6f;
    static final float FERIDA_FUNDA = 0.7f;
    static final boolean ESTILO_DO_JOGO_DE_SAIDA = true;
    static final float[] T_HORAS = {0.5f, 24.0f, 72.0f, 168.0f, 300.0f, 600.0f};
    static final float[] T_R = {1.0f, 0.80f, 0.64f, 0.58f, 0.55f, 0.50f};
    static final float[] T_G = {0.36f, 0.60f, 1.0f, 1.0f, 1.0f, 1.0f};
    static final float[] T_B = {0.48f, 0.62f, 1.0f, 1.0f, 1.0f, 1.0f};
    static final float[] T_A = {1.0f, 0.96f, 0.90f, 0.78f, 0.50f, 0.30f};
    static final float[] DEGRAUS_DO_3D = {MOLHADO_ATE_HORAS, 6.0f, 24.0f, 48.0f, 72.0f, 96.0f};
    static final int COMPOSTA = 32;
    static final int RESPINGO = 8;
    static final int MIOLO = 16;
    static final int LOBULO = 17;
    static final int FRANJA = 18;
    static final int TRECHOS = 4;
    static final int DESENHOS = 4;
    static final int TRECHO_PERTO = 0;
    static final int TRECHO_MEIO = 1;
    static final int TRECHO_LONGE = 2;
    static final int TRECHO_NEVOA = 3;
    static final int EVENTO_GOLPE = 0;
    static final int EVENTO_TIRO = 1;
    static final int EVENTO_CORTE = 2;
    static final int EVENTO_ESTOURO = 3;
    static final int EVENTO_PEDACO = 4;
    static final int EVENTO_RASTRO = 5;
    static final boolean COMPOSTAS_DE_SAIDA = true;
    static final String LISTA_DO_PEDACO = "lista_do_pedaco_";
    static final String PECAS_DO_PEDACO = "pecas_do_pedaco_";
    static final String POCA_RAIO = "poca_raio_";
    static final String RESPINGO_DOSE = "respingo_dose_";
    static final String[] ETAPA = {"v", "c", "l"};
    static final int VIVA = 0;
    static final int CROSTA = 1;
    static final int LASCADA = 2;
    static final float CROSTA_DESDE_HORAS = 72.0f;
    static final float LASCADA_DESDE_HORAS = 240.0f;
    static final float[] CROSTA_HORAS = {72.0f, 240.0f, 720.0f};
    static final float[] CROSTA_BRILHO = {0.463f, 1.0f, 0.85f};
    static final float[] DEGRAUS_DA_PECA = {0.25f, 2.0f, 24.0f, 72.0f, 240.0f, 720.0f};
    static final float TOM_DA_PECA = 1.2f;
    static final int ELEVACAO_DA_PECA_NO_PACOTE = 18;
    static final float VARIA_A_PECA = 0.6f;
    static final float PERTO_ATE = 0.6f;
    static final float MEIO_ATE = 1.3f;
    static final float NEVOA_DESDE = 1.6f;
    static final float JUNTA_GOTA_ATE = 0.9f;
    static final float PESO_DA_MEDIA = 2.0f;
    static final float GRUPO_PESADO = 10.0f;
    static final float PESO_DO_TRECHO = 13.0f;
    static final float DOSE_DO_RESPINGO = 1.5f;
    static final float DOSE_DA_PANCADA = 1.0f;
    static final String PANCADA_DOSE = "pancada_dose_";
    static final float AMONTOADO = 0.35f;
    static final float AMONTOADO_RAIO = 1.25f;
    static final float AMONTOADO_HORAS = 1.0f;
    static final String AMONTOADO_CHAVE = "amontoado_";
    static final float MARCAS_POR_PECA = 3.0f;
    static final int POCA_CHEIA = 15;
    static final int POCA_FARTA = 27;
    static final int SETORES_MAXIMOS = 6;
    static final float GRUPO_MINIMO = 3.0f;
    static final float AVANCO_DO_SEGUNDO = 0.3f;
    static final int POCA_COM_MIOLO = 9;
    static final float ESCALA_DA_POCA_DO_CORPO = 1.25f;
    static final float PARTE_DO_MIOLO = 0.45f;
    static final float PARTE_DOS_LOBULOS = 0.35f;
    static final int LOBULOS_MAXIMOS = 4;
    static final int FRANJAS_MAXIMAS = 2;
    static final int PEQUENOS = 8;
    static final int BOLSAS = 8;
    static final int FERIDAS = 12;
    static final float RAIO_DO_MIOLO = 0.5f;
    static final float RAIO_DO_LOBULO = 0.3f;
    static final float RAIO_DO_RESPINGO = 0.35f;
    private static volatile boolean compostas = COMPOSTAS_DE_SAIDA;
    private static volatile float escalaDaPoca = ESCALA_DA_POCA_DO_CORPO;
    private static volatile float doseDoRespingo = DOSE_DO_RESPINGO;
    private static volatile float doseDaPancada = DOSE_DA_PANCADA;
    private static volatile float amontoado = AMONTOADO;
    private static volatile long amontoadas;
    private static final IsoSprite[] PECAS = new IsoSprite[DO_JOGO * CODIGOS * 3];
    private static final boolean[] PECAS_TENTADAS = new boolean[PECAS.length];
    private static final IsoSprite[] CROSTAS = new IsoSprite[DO_JOGO * 3];
    private static final boolean[] CROSTAS_TENTADAS = new boolean[CROSTAS.length];
    private static volatile long pecasPlantadas;
    private static volatile long pecasDesenhadas;
    private static volatile long crostasDesenhadas;
    private static volatile long pecasSemTextura;
    private static volatile long gotasSoltas;
    private static volatile boolean novo = true;
    private static volatile boolean chaoDoJogo = ESTILO_DO_JOGO_DE_SAIDA;
    private static volatile boolean ligado = true;
    private static volatile int pacote = -1;
    private static final IsoSprite[] SPRITES = new IsoSprite[(DO_JOGO * CODIGOS * 2) * 2 + 224 * 2];
    private static final IsoSprite[] SPRITES_LONGOS = new IsoSprite[2 * 32 * 2];
    private static final boolean[] TENTADOS_LONGOS = new boolean[2 * 32 * 2];
    private static final boolean[] TENTADOS = new boolean[SPRITES.length];
    private static final Map<Object, float[]> ARRASTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long condensados;
    private static volatile long manchasNovas;
    private static volatile long soVoo;
    private static volatile long desenhadas;
    private static volatile long desenhadasVanilla;
    private static volatile long semTextura;
    private static volatile long noViewpoint;
    private static volatile long resumos;
    private static volatile long secaram;
    private static volatile long rebaixadas;
    private static volatile long pocasDoCorpo;
    private static volatile long pedacosDeArrasto;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreSangueArte() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    static void plantarNovo(boolean valor) {
        novo = valor;
    }

    static void fingirPacote(Boolean valor) {
        pacote = valor == null ? -1 : valor ? 1 : 0;
    }

    static boolean novo() {
        return novo && !chaoDoJogo && GoreChave.ligado();
    }

    static void estiloDoJogo(boolean valor) {
        chaoDoJogo = valor;
    }

    static boolean chaoDoJogo() {
        return chaoDoJogo;
    }

    static String contagem() {
        return "arte_condensados=" + condensados + " arte_manchas_novas=" + manchasNovas + " arte_so_voo=" + soVoo + " arte_desenhadas=" + desenhadas
                + " arte_desenhadas_vanilla=" + desenhadasVanilla + " arte_sem_textura=" + semTextura + " arte_viewpoint=" + noViewpoint
                + " arte_resumos_3d=" + resumos + " arte_secaram=" + secaram + " arte_rebaixadas=" + rebaixadas + " arte_pocas_do_corpo=" + pocasDoCorpo
                + " arte_pedacos_de_arrasto=" + pedacosDeArrasto + " arte_estilo_do_jogo=" + chaoDoJogo + " arte_pacote=" + pacote + " arte_falhas=" + falhas
                + " arte_compostas=" + compostas + " arte_pecas_plantadas=" + pecasPlantadas + " arte_pecas_desenhadas=" + pecasDesenhadas
                + " arte_crostas_desenhadas=" + crostasDesenhadas + " arte_pecas_sem_textura=" + pecasSemTextura + " arte_gotas_soltas=" + gotasSoltas
                + " arte_pocas_amontoadas=" + amontoadas
                + (ultimaFalha.isEmpty() ? "" : " arte_ultima_falha=" + ultimaFalha);
    }

    static String chaveDeTeste(String chave) {
        if ("chao_composto".equals(chave) || "chao_em_camadas".equals(chave)) {
            compostas = "chao_composto".equals(chave);
            return "chao_composto=" + compostas;
        }
        if (chave != null && (chave.startsWith(LISTA_DO_PEDACO) || chave.startsWith(PECAS_DO_PEDACO))) {
            return listaDoPedaco(chave);
        }
        if ("doses_padrao".equals(chave)) {
            escalaDaPoca = ESCALA_DA_POCA_DO_CORPO;
            doseDoRespingo = DOSE_DO_RESPINGO;
            doseDaPancada = DOSE_DA_PANCADA;
            amontoado = AMONTOADO;
            return doses();
        }
        if ("doses".equals(chave)) {
            return doses();
        }
        if (chave != null && chave.startsWith(AMONTOADO_CHAVE)) {
            try {
                float valor = Float.parseFloat(chave.substring(AMONTOADO_CHAVE.length()));
                if (!Float.isFinite(valor)) {
                    return "dose=invalida";
                }
                amontoado = Math.max(0.0f, Math.min(2.0f, valor));
            } catch (NumberFormatException erro) {
                return "dose=invalida";
            }
            return doses();
        }
        if (chave != null && chave.startsWith(PANCADA_DOSE)) {
            try {
                float valor = Float.parseFloat(chave.substring(PANCADA_DOSE.length()));
                if (!Float.isFinite(valor)) {
                    return "dose=invalida";
                }
                doseDaPancada = Math.max(0.3f, Math.min(4.0f, valor));
            } catch (NumberFormatException erro) {
                return "dose=invalida";
            }
            return doses();
        }
        if (chave != null && (chave.startsWith(POCA_RAIO) || chave.startsWith(RESPINGO_DOSE))) {
            boolean daPoca = chave.startsWith(POCA_RAIO);
            try {
                float valor = Float.parseFloat(chave.substring((daPoca ? POCA_RAIO : RESPINGO_DOSE).length()));
                if (!Float.isFinite(valor)) {
                    return "dose=invalida";
                }
                if (daPoca) {
                    escalaDaPoca = Math.max(0.8f, Math.min(1.6f, valor));
                } else {
                    doseDoRespingo = Math.max(0.3f, Math.min(4.0f, valor));
                    doseDaPancada = doseDoRespingo;
                }
            } catch (NumberFormatException erro) {
                return "dose=invalida";
            }
            return doses();
        }
        return null;
    }

    static String resumoDaLista(int wx, int wy, List<IsoFloorBloodSplat> lista, boolean comPecas) {
        int miolo = 0;
        int lobulo = 0;
        int franja = 0;
        int respingo = 0;
        int antigas = 0;
        int pegadas = 0;
        int outras = 0;
        StringBuilder pecas = new StringBuilder();
        for (IsoFloorBloodSplat s : lista) {
            if (s == null) {
                outras++;
                continue;
            }
            int marca = GoreCorChao.marca(s.z);
            boolean peca = marca == GoreCorChao.MARCA_COMPOSTA && s.type >= RESPINGO && s.type <= FRANJA;
            if (peca) {
                if (s.type == MIOLO) {
                    miolo++;
                } else if (s.type == LOBULO) {
                    lobulo++;
                } else if (s.type == FRANJA) {
                    franja++;
                } else {
                    respingo++;
                }
                if (comPecas) {
                    if (pecas.length() > 0) {
                        pecas.append(';');
                    }
                    pecas.append(s.type).append(':').append(Math.round((wx * 8 + s.x) * 1000.0f)).append(':').append(Math.round((wy * 8 + s.y) * 1000.0f))
                            .append(':').append(marca);
                }
            } else if (marca == GoreCorChao.MARCA_ANTIGA) {
                antigas++;
            } else if (marca == GoreCorChao.MARCA_NOVA) {
                pegadas++;
            } else {
                outras++;
            }
        }
        return "pedaco=" + wx + "," + wy + " total=" + lista.size() + " miolo=" + miolo + " lobulo=" + lobulo + " franja=" + franja + " respingo=" + respingo
                + " antigas=" + antigas + " pegadas=" + pegadas + " outras=" + outras + (comPecas ? " pecas=" + pecas : "");
    }

    static String listaDoPedaco(String chave) {
        boolean comPecas = chave.startsWith(PECAS_DO_PEDACO);
        String[] p = chave.substring((comPecas ? PECAS_DO_PEDACO : LISTA_DO_PEDACO).length()).split("_");
        if (p.length != 3) {
            return "pedaco=invalido total=-1";
        }
        int wx = 0;
        int wy = 0;
        try {
            int x = Integer.parseInt(p[0]);
            int y = Integer.parseInt(p[1]);
            int z = Integer.parseInt(p[2]);
            wx = Math.floorDiv(x, 8);
            wy = Math.floorDiv(y, 8);
            IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            IsoGridSquare q = celula == null ? null : celula.getGridSquare(x, y, z);
            IsoChunk c = q != null ? q.getChunk() : celula == null ? null : celula.getChunkForGridSquare(x, y, z);
            if (c == null) {
                return "pedaco=" + wx + "," + wy + " total=-1";
            }
            List<IsoFloorBloodSplat> lista = new ArrayList<>(c.floorBloodSplats.size());
            for (int i = 0; i < c.floorBloodSplats.size(); i++) {
                lista.add(c.floorBloodSplats.get(i));
            }
            return resumoDaLista(c.wx, c.wy, lista, comPecas);
        } catch (Throwable erro) {
            falhar(erro);
            return "pedaco=" + wx + "," + wy + " total=-1";
        }
    }

    static String doses() {
        return "poca_raio=" + escalaDaPoca + " respingo_dose=" + doseDoRespingo + " amontoado=" + amontoado + " pancada_dose=" + doseDaPancada;
    }

    static float escalaDaPoca() {
        return escalaDaPoca;
    }

    static void comCompostas(boolean valor) {
        compostas = valor;
    }

    static boolean compostas() {
        return compostas && chaoDoJogo && GoreChave.ligado();
    }

    static boolean temPacote() {
        return pacote == 1;
    }

    static void conferirPacote() {
        int p = pacote;
        if (p < 0) {
            try {
                p = Texture.getSharedTexture(TEXTURA_DE_PROVA) != null ? 1 : 0;
            } catch (Throwable erro) {
                p = 0;
            }
            pacote = p;
        }
    }

    static boolean ativa() {
        return ligado && GoreChave.ligado() && temPacote();
    }

    static int estagio(float idade) {
        return idade < MOLHADO_ATE_HORAS ? 0 : 1;
    }

    static float curva(float[] valores, float horas) {
        if (horas <= T_HORAS[0]) {
            return valores[0];
        }
        for (int i = 1; i < T_HORAS.length; i++) {
            if (horas <= T_HORAS[i]) {
                float f = (horas - T_HORAS[i - 1]) / (T_HORAS[i] - T_HORAS[i - 1]);
                return valores[i - 1] + (valores[i] - valores[i - 1]) * f;
            }
        }
        return valores[valores.length - 1];
    }

    static final float TOM_NO_JOGO = 0.66f;
    static final float ALFA_NO_JOGO = 0.9f;

    static void tinta(float idade, float[] rgba) {
        if (estagio(idade) == 0) {
            rgba[0] = 1.0f;
            rgba[1] = 1.0f;
            rgba[2] = 1.0f;
            rgba[3] = 1.0f;
        } else {
            rgba[0] = curva(T_R, idade);
            rgba[1] = curva(T_G, idade);
            rgba[2] = curva(T_B, idade);
            rgba[3] = curva(T_A, idade);
        }
        if (chaoDoJogo && GoreChave.ligado()) {
            rgba[0] *= TOM_NO_JOGO;
            rgba[1] *= TOM_NO_JOGO;
            rgba[2] *= TOM_NO_JOGO;
            rgba[3] *= ALFA_NO_JOGO;
        }
    }

    static int degrau(float idade) {
        int d = 0;
        while (d < DEGRAUS_DO_3D.length && idade >= DEGRAUS_DO_3D[d]) {
            d++;
        }
        return d;
    }

    static int celulaLocal(float local) {
        return PZMath.fastfloor(local * GoreCorChao.CELULAS_POR_ANDAR + GoreCorChao.FOLGA_DA_CELULA);
    }

    static int codigo(float x, float y) {
        return (celulaLocal(x) & 3) | ((celulaLocal(y) & 3) << 2);
    }

    static int direcao(float dx, float dy) {
        double a = Math.atan2(dy, dx);
        return Math.floorMod((int) Math.round(a / (Math.PI / 4.0)), 8);
    }

    static int codigoDirecional(float dx, float dy, int variante) {
        return direcao(dx, dy) | (Math.floorMod(variante, DIRECIONAIS) << 3);
    }

    static int codigoDaPoca(int tipoDaPoca, int variante) {
        return (tipoDaPoca & 3) | (Math.floorMod(variante, POCAS) << 2);
    }

    static String nome(int tipo, int codigo, int estagio, boolean doGore) {
        String e = "_" + ESTAGIO[estagio & 1];
        String p = doGore ? PREFIXO : PREFIXO + DO_JOGO_SEM_MARCA;
        if (tipo >= PRIMEIRA_GOTA && tipo < PRIMEIRA_PEQUENA) {
            return p + "gotas_" + Math.floorMod(tipo * CODIGOS + codigo, GOTAS) + e;
        }
        if (tipo >= PRIMEIRA_PEQUENA && tipo < GOLPE) {
            return p + "pequena_" + Math.floorMod(tipo * CODIGOS + codigo, PEQUENAS) + e;
        }
        if (tipo >= GOLPE && tipo <= POCA && !doGore) {
            return p + "media_" + Math.floorMod(tipo * CODIGOS + codigo, POCAS) + e;
        }
        if (tipo >= GOLPE && tipo <= ARRASTO) {
            return PREFIXO + FAMILIA[tipo - GOLPE] + "_" + (codigo & 7) + "_" + ((codigo >> 3) % DIRECIONAIS) + e;
        }
        if (tipo == POCA) {
            return PREFIXO + TIPO_DA_POCA[codigo & 3] + "_" + ((codigo >> 2) % POCAS) + e;
        }
        if (GorePegadaTipos.ehPegada(tipo)) {
            return PREFIXO + "pe_" + tipo + e;
        }
        if (GorePegadaTipos.ehPneu(tipo)) {
            return PREFIXO + "pneu_" + tipo + e;
        }
        return null;
    }

    static int indice(int tipo, int codigo, int estagio, boolean doGore) {
        if (tipo >= 0 && tipo < DO_JOGO) {
            return ((doGore ? 1 : 0) * DO_JOGO * CODIGOS + tipo * CODIGOS + (codigo & 15)) * 2 + (estagio & 1);
        }
        if (tipo >= GorePegadaTipos.PRIMEIRA && tipo <= GorePegadaTipos.ULTIMO_PNEU) {
            return DO_JOGO * CODIGOS * 2 * 2 + (tipo - GorePegadaTipos.PRIMEIRA) * 2 + (estagio & 1);
        }
        return -1;
    }

    static IsoSprite sprite(int tipo, int codigo, int estagio, boolean doGore) {
        int i = indice(tipo, codigo, estagio, doGore);
        if (i < 0) {
            return null;
        }
        IsoSprite s = SPRITES[i];
        if (s != null || TENTADOS[i]) {
            return s;
        }
        TENTADOS[i] = true;
        String n = nome(tipo, codigo, estagio, doGore);
        if (n == null || Texture.getSharedTexture(n) == null) {
            semTextura++;
            return null;
        }
        s = IsoSprite.CreateSprite(IsoSpriteManager.instance);
        s.LoadSingleTexture(n);
        SPRITES[i] = s;
        return s;
    }

    static int etapaDaIdade(float idade) {
        return idade >= LASCADA_DESDE_HORAS ? LASCADA : idade >= CROSTA_DESDE_HORAS ? CROSTA : VIVA;
    }

    static String nomeDaPeca(int tipo, int codigo, int etapa) {
        String e = "_" + ETAPA[etapa];
        int c = codigo & 15;
        if (tipo == MIOLO) {
            return PREFIXO + "miolo_" + c + e;
        }
        if (tipo == LOBULO) {
            return PREFIXO + "lobulo_" + c + e;
        }
        if (tipo == FRANJA) {
            return PREFIXO + "franja_" + c + e;
        }
        if (tipo >= RESPINGO && tipo < RESPINGO + 8) {
            return PREFIXO + "respingo_" + (tipo - RESPINGO) + "_" + c + e;
        }
        return null;
    }

    static String nomeDaCrosta(int tipo, int etapa) {
        return tipo < 0 || tipo >= DO_JOGO || etapa <= VIVA ? null : PREFIXO + "crosta_" + tipo + "_" + ETAPA[etapa];
    }

    static IsoSprite carregar(IsoSprite[] onde, boolean[] tentados, int i, String nome) {
        IsoSprite s = onde[i];
        if (s != null || tentados[i]) {
            return s;
        }
        tentados[i] = true;
        if (nome == null || Texture.getSharedTexture(nome) == null) {
            pecasSemTextura++;
            return null;
        }
        s = IsoSprite.CreateSprite(IsoSpriteManager.instance);
        s.LoadSingleTexture(nome);
        onde[i] = s;
        return s;
    }

    static IsoSprite peca(int tipo, int codigo, int etapa) {
        if (tipo < 0 || tipo >= DO_JOGO || etapa < VIVA || etapa > LASCADA) {
            return null;
        }
        return carregar(PECAS, PECAS_TENTADAS, (tipo * CODIGOS + (codigo & 15)) * 3 + etapa, nomeDaPeca(tipo, codigo, etapa));
    }

    static IsoSprite crosta(int tipo, int etapa) {
        if (tipo < 0 || tipo >= DO_JOGO || etapa <= VIVA || etapa > LASCADA) {
            return null;
        }
        return carregar(CROSTAS, CROSTAS_TENTADAS, tipo * 3 + etapa, nomeDaCrosta(tipo, etapa));
    }

    static int ultimaEtapa(int tipo) {
        return tipo >= RESPINGO && tipo < MIOLO ? CROSTA : LASCADA;
    }

    static int etapaDaPeca(IsoFloorBloodSplat b, float idade) {
        if (b == null || !ativa()) {
            return -1;
        }
        int c = codigo(b.x, b.y);
        for (int e = Math.min(etapaDaIdade(idade), ultimaEtapa(b.type)); e >= VIVA; e--) {
            if (peca(b.type, c, e) != null) {
                return e;
            }
        }
        return -1;
    }

    static int etapaDaCrosta(IsoFloorBloodSplat b, float idade) {
        if (b == null || !chaoDoJogo || !ativa()) {
            return VIVA;
        }
        for (int e = etapaDaIdade(idade); e > VIVA; e--) {
            if (crosta(b.type, e) != null) {
                return e;
            }
        }
        return VIVA;
    }

    static void tintaViva(float idade, float x, float y, float[] rgba) {
        float h = Math.max(0.0f, idade);
        float v = GoreCorChao.curvaEm(GoreCorChao.HORAS_NO_JOGO, GoreCorChao.VERMELHO_NO_JOGO, h) * TOM_DA_PECA
                * (1.0f + GoreCorChao.variacao(x, y) * VARIA_A_PECA);
        rgba[0] = Math.max(0.0f, Math.min(1.0f, v));
        rgba[1] = 0.0f;
        rgba[2] = 0.0f;
        rgba[3] = alfaDaPeca(h);
    }

    static float alfaDaPilha(float opacidade) {
        return 1.0f - (1.0f - opacidade) * (1.0f - opacidade);
    }

    static float alfaDaPeca(float horas) {
        float o = GoreCorChao.curvaEm(GoreCorChao.HORAS_NO_JOGO, GoreCorChao.OPACIDADE_NO_JOGO, Math.max(0.0f, horas));
        return Math.max(0.0f, Math.min(1.0f, alfaDaPilha(o) / alfaDaPilha(GoreCorChao.OPACIDADE_NO_JOGO[0])));
    }

    static float cinzaDaCrosta(float horas) {
        return GoreCorChao.curvaEm(CROSTA_HORAS, CROSTA_BRILHO, Math.max(0.0f, horas));
    }

    static void tintaDaCrosta(float idade, float[] rgba) {
        float k = cinzaDaCrosta(idade);
        rgba[0] = k;
        rgba[1] = k;
        rgba[2] = k;
        rgba[3] = alfaDaPeca(idade);
    }

    static void tintaDaCrostaAntiga(float idade, float x, float y, float[] rgba) {
        float k = cinzaDaCrosta(idade);
        float o = GoreCorChao.curvaEm(GoreCorChao.HORAS_NO_JOGO, GoreCorChao.OPACIDADE_NO_JOGO, Math.max(0.0f, idade));
        rgba[0] = k;
        rgba[1] = k;
        rgba[2] = k;
        rgba[3] = Math.min(1.0f, o * GoreCorChao.ALFA_DA_ESPESSURA[GoreCorChao.espessura(x, y)]);
    }

    static int degrauDaPeca(float idade) {
        int d = 0;
        while (d < DEGRAUS_DA_PECA.length && idade >= DEGRAUS_DA_PECA[d]) {
            d++;
        }
        return d;
    }

    static IsoSprite escolher(IsoFloorBloodSplat b, float agora) {
        if (b == null || !ativa()) {
            return null;
        }
        int marca = GoreCorChao.marca(b.z);
        if (marca == GoreCorChao.MARCA_COMPOSTA) {
            int etapa = etapaDaPeca(b, agora - b.worldAge);
            return etapa < 0 ? null : peca(b.type, codigo(b.x, b.y), etapa);
        }
        if (marca == GoreCorChao.MARCA_ANTIGA) {
            int etapa = etapaDaCrosta(b, agora - b.worldAge);
            return etapa <= VIVA ? null : crosta(b.type, etapa);
        }
        boolean doGore = marca == GoreCorChao.MARCA_NOVA;
        if (!doGore && (chaoDoJogo || b.type >= DO_JOGO)) {
            return null;
        }
        int classe = GorePneu.classeDoIndice(b.index);
        if (doGore && classe != GorePneu.CURTO && GorePegadaTipos.ehPneu(b.type)) {
            IsoSprite longo = spriteLongo(b.type, classe, estagio(agora - b.worldAge));
            if (longo != null) {
                return longo;
            }
        }
        return sprite(b.type, codigo(b.x, b.y), estagio(agora - b.worldAge), doGore);
    }

    static String nomeDoPneuLongo(int tipo, int classe, int estagio) {
        if (!GorePegadaTipos.ehPneu(tipo) || classe <= GorePneu.CURTO || classe >= GorePneu.CLASSES.length) {
            return null;
        }
        return PREFIXO + "pneu_" + tipo + "_" + GorePneu.CLASSES[classe] + "_" + ESTAGIO[estagio & 1];
    }

    static IsoSprite spriteLongo(int tipo, int classe, int estagio) {
        String n = nomeDoPneuLongo(tipo, classe, estagio);
        if (n == null) {
            return null;
        }
        int i = ((classe - 1) * 32 + (tipo - GorePegadaTipos.PRIMEIRO_PNEU)) * 2 + (estagio & 1);
        if (i < 0 || i >= SPRITES_LONGOS.length) {
            return null;
        }
        IsoSprite s = SPRITES_LONGOS[i];
        if (s != null || TENTADOS_LONGOS[i]) {
            return s;
        }
        TENTADOS_LONGOS[i] = true;
        if (Texture.getSharedTexture(n) == null) {
            semTextura++;
            return null;
        }
        s = IsoSprite.CreateSprite(IsoSpriteManager.instance);
        s.LoadSingleTexture(n);
        SPRITES_LONGOS[i] = s;
        return s;
    }

    static float agora() {
        return (float) zombie.GameTime.getInstance().getWorldAgeHours();
    }

    static float deslocamentoNoIso(IsoFloorBloodSplat b) {
        if (b == null || !(GorePegadaTipos.ehPegada(b.type) || GorePegadaTipos.ehPneu(b.type))) {
            return 0.0f;
        }
        return GorePegada.compensacao(b.z);
    }

    public static void desenhar(IsoSprite sprite, float x, float y, float z, ColorInfo tinta, Object mancha) {
        IsoSprite usar = sprite;
        try {
            conferirPacote();
            IsoSprite nosso = mancha instanceof IsoFloorBloodSplat b ? escolher(b, agora() + GoreCorChao.idadeDeTeste()) : null;
            if (nosso != null) {
                usar = nosso;
                desenhadas++;
                int marca = GoreCorChao.marca(((IsoFloorBloodSplat) mancha).z);
                if (marca == GoreCorChao.MARCA_COMPOSTA) {
                    pecasDesenhadas++;
                } else if (marca == GoreCorChao.MARCA_ANTIGA) {
                    crostasDesenhadas++;
                }
            } else {
                desenhadasVanilla++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
        float d = mancha instanceof IsoFloorBloodSplat m ? deslocamentoNoIso(m) : 0.0f;
        usar.renderBloodSplat(x - d, y - d, z, tinta);
    }

    public static Texture textura(Object mancha, float agora, Texture doJogo) {
        try {
            conferirPacote();
            IsoSprite nosso = mancha instanceof IsoFloorBloodSplat b ? escolher(b, agora + GoreCorChao.idadeDeTeste()) : null;
            if (nosso == null) {
                return doJogo;
            }
            Texture t = nosso.getTextureForCurrentFrame(IsoDirections.N);
            if (t != null) {
                noViewpoint++;
                return t;
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
        return doJogo;
    }

    static long resumo(List<IsoFloorBloodSplat> manchas, int nivel, float agora, long doJogo) {
        long r = doJogo;
        int n = 0;
        for (int i = 0; i < manchas.size(); i++) {
            IsoFloorBloodSplat m = manchas.get(i);
            if (m == null || PZMath.fastfloor(m.z) != nivel) {
                continue;
            }
            int marca = GoreCorChao.marca(m.z);
            if (marca == GoreCorChao.MARCA_ANTIGA) {
                int etapa = etapaDaIdade(agora - m.worldAge);
                if (etapa == VIVA || !chaoDoJogo) {
                    continue;
                }
                r = r * 31L + 7 + etapa;
                n++;
                continue;
            }
            r = r * 31L + (marca == GoreCorChao.MARCA_COMPOSTA ? 16 + degrauDaPeca(agora - m.worldAge) : degrau(agora - m.worldAge));
            n++;
        }
        return n == 0 ? doJogo : r ^ 0x5E53L;
    }

    public static long resumoDoChao(Object chunk, int nivel, long doJogo) {
        try {
            conferirPacote();
            if (!ativa() || !(chunk instanceof IsoChunk c)) {
                return doJogo;
            }
            List<IsoFloorBloodSplat> lista = new ArrayList<>(c.floorBloodSplats.size());
            for (int i = 0; i < c.floorBloodSplats.size(); i++) {
                lista.add(c.floorBloodSplats.get(i));
            }
            resumos++;
            return resumo(lista, nivel, agora() + GoreCorChao.idadeDeTeste(), doJogo);
        } catch (Throwable erro) {
            falhar(erro);
            return doJogo;
        }
    }

    static boolean pancada(GoreCorte.Classe classe, String categoria) {
        if (classe != GoreCorte.Classe.CORPO) {
            return false;
        }
        String c = categoria == null ? "" : categoria;
        return !("Axe".equals(c) || "LongBlade".equals(c) || "SmallBlade".equals(c) || "Spear".equals(c));
    }

    static int eventoDoGolpe(GoreCorte.Classe classe) {
        return classe == GoreCorte.Classe.PISTOLA || classe == GoreCorte.Classe.FUZIL || classe == GoreCorte.Classe.ESCOPETA ? EVENTO_TIRO : EVENTO_GOLPE;
    }

    static float mediaDoAtraso(List<GoreManchas.Mancha> lista) {
        float soma = 0.0f;
        int n = 0;
        for (GoreManchas.Mancha m : lista) {
            if (m.voa()) {
                soma += m.atraso();
                n++;
            }
        }
        return n == 0 ? GoreManchas.TEMPO_MINIMO : soma / n;
    }

    static boolean temPoca(List<GoreManchas.Mancha> lista) {
        for (GoreManchas.Mancha m : lista) {
            if (!m.voa() && m.espessura() >= 0) {
                return true;
            }
        }
        return false;
    }

    static int variante(List<GoreManchas.Mancha> lista, int canal) {
        int h = canal * 0x9E3779B1;
        for (int i = 0; i < Math.min(4, lista.size()); i++) {
            h = h * 31 + Float.floatToIntBits(lista.get(i).frente()) * 17 + Float.floatToIntBits(lista.get(i).lado());
        }
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }

    static GoreManchas.Mancha nova(float frente, float lado, int tipo, float atraso, int codigo) {
        return new GoreManchas.Mancha(frente, lado, tipo, atraso, false, CODIGO + (codigo & 15));
    }

    static boolean ehComposta(GoreManchas.Mancha m) {
        return m.espessura() >= COMPOSTA && m.espessura() < COMPOSTA + CODIGOS;
    }

    static int codigoDe(GoreManchas.Mancha m) {
        return m.espessura() - (ehComposta(m) ? COMPOSTA : CODIGO);
    }

    static GoreManchas.Mancha composta(float frente, float lado, int tipo, float atraso, int codigo) {
        return new GoreManchas.Mancha(frente, lado, tipo, atraso, false, COMPOSTA + (codigo & 15));
    }

    static int tipoParaObjetos(GoreManchas.Mancha m) {
        if (!ehComposta(m)) {
            return m.tipo();
        }
        return m.tipo() == MIOLO ? 16 : m.tipo() == LOBULO ? 8 : 0;
    }

    static int espessuraParaObjetos(GoreManchas.Mancha m) {
        if (!ehComposta(m)) {
            return m.espessura();
        }
        return m.tipo() == MIOLO ? 3 : m.tipo() == LOBULO ? 1 : 0;
    }

    static boolean ehNova(GoreManchas.Mancha m) {
        return m.espessura() >= CODIGO;
    }

    static int sorteio(int v, int canal) {
        int h = v * 0x9E3779B1 + canal * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return h & 0x7FFFFFFF;
    }

    static int tetoDeTrechos(int evento) {
        return evento == EVENTO_ESTOURO ? 8 : evento == EVENTO_CORTE ? 5 : evento == EVENTO_RASTRO || evento == EVENTO_PEDACO ? 2 : 4;
    }

    static int lobuloDaBolsa(int marcas, int sorte) {
        return marcas >= 2 ? BOLSAS + sorte % 4 : sorte % PEQUENOS;
    }

    static int lobuloDaPoca(int marcas, int sorte) {
        return marcas > 5 ? FERIDAS + sorte % 4 : marcas > 2 ? BOLSAS + sorte % 4 : sorte % PEQUENOS;
    }

    static int alvoDeTrechos(int evento, float peso, float dose) {
        return Math.max(1, Math.min(tetoDeTrechos(evento), Math.round(peso * dose / PESO_DO_TRECHO)));
    }

    static int faixaDe(float d, boolean fino) {
        return d < PERTO_ATE ? TRECHO_PERTO : d < MEIO_ATE ? TRECHO_MEIO : fino && d >= NEVOA_DESDE ? TRECHO_NEVOA : TRECHO_LONGE;
    }

    static List<GoreManchas.Mancha> trechos(int evento, List<GoreManchas.Mancha> marcas, float dx, float dy, int v, boolean explodido, int[] dono) {
        return trechos(evento, marcas, dx, dy, v, explodido, dono, false);
    }

    static List<GoreManchas.Mancha> trechos(int evento, List<GoreManchas.Mancha> marcas, float dx, float dy, int v, boolean explodido, int[] dono,
                                            boolean pancada) {
        List<GoreManchas.Mancha> pecas = new ArrayList<>();
        List<GoreManchas.Mancha> soltas = new ArrayList<>();
        int total = marcas.size();
        if (total == 0) {
            return pecas;
        }
        int grupos = 32;
        float[] f = new float[grupos];
        float[] l = new float[grupos];
        float[] t = new float[grupos];
        float[] peso = new float[grupos];
        int[] n = new int[grupos];
        int[] pequena = new int[grupos];
        int[] para = new int[grupos];
        int[] solta = new int[grupos];
        int[] linha = new int[grupos];
        int[] grupoDe = new int[total];
        for (int g = 0; g < grupos; g++) {
            para[g] = g;
            solta[g] = -1;
            linha[g] = -1;
        }
        int rumoDoEvento = direcao(dx, dy);
        float soma = 0.0f;
        for (int i = 0; i < total; i++) {
            GoreManchas.Mancha m = marcas.get(i);
            float d = (float) Math.hypot(m.frente(), m.lado());
            int rumo = d < 0.05f ? rumoDoEvento : direcao(dx * m.frente() - dy * m.lado(), dy * m.frente() + dx * m.lado());
            float w = m.tipo() >= GoreManchas.PEQUENAS ? PESO_DA_MEDIA : 1.0f;
            int g = rumo * 4 + faixaDe(d, false);
            f[g] += m.frente() * w;
            l[g] += m.lado() * w;
            t[g] += m.atraso() * w;
            peso[g] += w;
            n[g]++;
            pequena[g] = m.tipo() < GoreManchas.PEQUENAS ? m.tipo() : pequena[g];
            grupoDe[i] = g;
            soma += w;
        }
        if (soma < GRUPO_MINIMO) {
            for (int i = 0; i < total; i++) {
                GoreManchas.Mancha m = marcas.get(i);
                soltas.add(new GoreManchas.Mancha(m.frente(), m.lado(), m.tipo(), m.atraso(), false));
                if (dono != null) {
                    dono[i] = i;
                }
            }
            gotasSoltas += total;
            return soltas;
        }
        int teto = alvoDeTrechos(evento, soma, pancada ? doseDaPancada : doseDoRespingo);
        while (true) {
            int vivos = 0;
            int leve = -1;
            for (int g = 0; g < grupos; g++) {
                if (n[g] > 0) {
                    vivos++;
                    if (leve < 0 || peso[g] < peso[leve]) {
                        leve = g;
                    }
                }
            }
            if (leve < 0 || vivos <= 1 || vivos <= teto && peso[leve] >= PESO_DA_MEDIA) {
                break;
            }
            int perto = -1;
            float menor = Float.MAX_VALUE;
            for (int g = 0; g < grupos; g++) {
                if (g == leve || n[g] == 0) {
                    continue;
                }
                float d = (float) Math.hypot(f[g] / peso[g] - f[leve] / peso[leve], l[g] / peso[g] - l[leve] / peso[leve]);
                if (d < menor) {
                    menor = d;
                    perto = g;
                }
            }
            if (vivos <= teto && menor > JUNTA_GOTA_ATE && peso[leve] < PESO_DA_MEDIA) {
                solta[leve] = soltas.size();
                soltas.add(new GoreManchas.Mancha(f[leve] / peso[leve], l[leve] / peso[leve], pequena[leve], t[leve] / peso[leve], false));
                gotasSoltas++;
            } else {
                f[perto] += f[leve];
                l[perto] += l[leve];
                t[perto] += t[leve];
                peso[perto] += peso[leve];
                n[perto] += n[leve];
                para[leve] = perto;
            }
            n[leve] = 0;
            peso[leve] = 0.0f;
        }
        int feitas = 0;
        for (int g = 0; g < grupos; g++) {
            if (n[g] > 0) {
                feitas++;
            }
        }
        boolean fino = evento == EVENTO_TIRO || evento == EVENTO_ESTOURO || explodido;
        for (int g = 0; g < grupos; g++) {
            if (n[g] == 0) {
                continue;
            }
            float cf = f[g] / peso[g];
            float cl = l[g] / peso[g];
            float d = (float) Math.hypot(cf, cl);
            int rumo = d < 0.05f ? rumoDoEvento : direcao(dx * cf - dy * cl, dy * cf + dx * cl);
            int desenho = sorteio(v, g) % DESENHOS;
            linha[g] = pecas.size();
            pecas.add(composta(cf, cl, RESPINGO + rumo, t[g] / peso[g], faixaDe(d, fino) * DESENHOS + desenho));
            if (peso[g] >= GRUPO_PESADO && feitas < teto && d >= 0.05f) {
                float k = (d + AVANCO_DO_SEGUNDO) / d;
                pecas.add(composta(cf * k, cl * k, RESPINGO + rumo, t[g] / peso[g],
                        faixaDe(d * k, fino) * DESENHOS + (desenho + 1 + sorteio(v, g + 64) % (DESENHOS - 1)) % DESENHOS));
                feitas++;
            }
        }
        if (dono != null) {
            for (int i = 0; i < total; i++) {
                int g = grupoDe[i];
                while (solta[g] < 0 && para[g] != g) {
                    g = para[g];
                }
                dono[i] = solta[g] >= 0 ? pecas.size() + solta[g] : linha[g];
            }
        }
        pecas.addAll(soltas);
        return pecas;
    }

    static int orcamentoDaPoca(int marcas) {
        return Math.max(1, Math.round(marcas / MARCAS_POR_PECA));
    }

    static int orcamentoNoAmontoado(int orcamento, int vizinhas, float quanto) {
        return Math.max(1, Math.round(orcamento / (1.0f + Math.max(0, vizinhas) * Math.max(0.0f, quanto))));
    }

    static boolean nucleoDePoca(IsoFloorBloodSplat s) {
        return s != null && GoreCorChao.marca(s.z) == GoreCorChao.MARCA_COMPOSTA
                && (s.type == MIOLO || s.type == LOBULO && codigo(s.x, s.y) >= FERIDAS);
    }

    static int pocasPerto(float x, float y, float z) {
        try {
            IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            if (celula == null || amontoado <= 0.0f) {
                return 0;
            }
            int andar = PZMath.fastfloor(z);
            double agora = zombie.GameTime.getInstance().getWorldAgeHours();
            List<IsoChunk> vistos = new ArrayList<>(4);
            int n = 0;
            for (int i = 0; i < 4; i++) {
                float px = x + (i % 2 == 0 ? -AMONTOADO_RAIO : AMONTOADO_RAIO);
                float py = y + (i < 2 ? -AMONTOADO_RAIO : AMONTOADO_RAIO);
                IsoChunk c = celula.getChunkForGridSquare(PZMath.fastfloor(px), PZMath.fastfloor(py), andar);
                if (c == null || vistos.contains(c)) {
                    continue;
                }
                vistos.add(c);
                for (int k = 0; k < c.floorBloodSplats.size(); k++) {
                    IsoFloorBloodSplat s = c.floorBloodSplats.get(k);
                    if (nucleoDePoca(s) && PZMath.fastfloor(s.z) == andar && agora - s.worldAge < AMONTOADO_HORAS
                            && Math.hypot(c.wx * 8 + s.x - x, c.wy * 8 + s.y - y) <= AMONTOADO_RAIO) {
                        n++;
                    }
                }
            }
            return n;
        } catch (Throwable erro) {
            falhar(erro);
            return 0;
        }
    }

    static List<GoreManchas.Mancha> pecasDaPoca(List<GoreManchas.Mancha> poca, float dx, float dy, int v, float escala, int[] dono) {
        return pecasDaPoca(poca, dx, dy, v, escala, dono, 0);
    }

    static List<GoreManchas.Mancha> pecasDaPoca(List<GoreManchas.Mancha> poca, float dx, float dy, int v, float escala, int[] dono, int vizinhas) {
        List<GoreManchas.Mancha> saida = new ArrayList<>();
        int n = poca.size();
        if (n == 0) {
            return saida;
        }
        Integer[] ordem = new Integer[n];
        for (int i = 0; i < n; i++) {
            ordem[i] = i;
        }
        java.util.Arrays.sort(ordem, (a, b) -> Float.compare(poca.get(a).atraso(), poca.get(b).atraso()));
        if (n < POCA_COM_MIOLO) {
            float cf = 0.0f;
            float cl = 0.0f;
            for (GoreManchas.Mancha m : poca) {
                cf += m.frente() * escala;
                cl += m.lado() * escala;
            }
            saida.add(composta(cf / n, cl / n, LOBULO, poca.get(ordem[0]).atraso(), lobuloDaPoca(orcamentoNoAmontoado(n, vizinhas, amontoado), sorteio(v, 21))));
            if (dono != null) {
                java.util.Arrays.fill(dono, 0, n, 0);
            }
            return saida;
        }
        int orcamento = orcamentoNoAmontoado(orcamentoDaPoca(n), vizinhas, amontoado);
        int setores = n >= POCA_FARTA ? SETORES_MAXIMOS : LOBULOS_MAXIMOS;
        int doMiolo = Math.max(1, Math.round(n * PARTE_DO_MIOLO));
        int dosLobulos = Math.max(1, Math.round(n * PARTE_DOS_LOBULOS));
        float cf = 0.0f;
        float cl = 0.0f;
        for (int i = 0; i < doMiolo; i++) {
            cf += poca.get(ordem[i]).frente() * escala;
            cl += poca.get(ordem[i]).lado() * escala;
        }
        cf /= doMiolo;
        cl /= doMiolo;
        if (n >= POCA_CHEIA && orcamento >= 3) {
            saida.add(composta(cf, cl, MIOLO, poca.get(ordem[0]).atraso(), (direcao(dx, dy) & 3) * 4 + sorteio(v, 22) % 4));
        } else {
            saida.add(composta(cf, cl, LOBULO, poca.get(ordem[0]).atraso(), FERIDAS + sorteio(v, 22) % 4));
        }
        float[] sf = new float[SETORES_MAXIMOS];
        float[] sl = new float[SETORES_MAXIMOS];
        float[] st = new float[SETORES_MAXIMOS];
        int[] sn = new int[SETORES_MAXIMOS];
        int[] parte = new int[n];
        for (int i = doMiolo; i < Math.min(n, doMiolo + dosLobulos); i++) {
            GoreManchas.Mancha m = poca.get(ordem[i]);
            int setor = Math.floorMod((int) Math.floor((Math.atan2(m.lado() * escala - cl, m.frente() * escala - cf) + Math.PI) / (2.0 * Math.PI / setores)),
                    setores);
            sf[setor] += m.frente() * escala;
            sl[setor] += m.lado() * escala;
            st[setor] += m.atraso();
            sn[setor]++;
            parte[ordem[i]] = 1 + setor;
        }
        Integer[] porHora = new Integer[SETORES_MAXIMOS];
        for (int s = 0; s < SETORES_MAXIMOS; s++) {
            porHora[s] = s;
        }
        java.util.Arrays.sort(porHora, (a, b) -> Float.compare(sn[a] == 0 ? Float.MAX_VALUE : st[a] / sn[a], sn[b] == 0 ? Float.MAX_VALUE : st[b] / sn[b]));
        int[] linhaDaParte = new int[1 + SETORES_MAXIMOS + FRANJAS_MAXIMAS];
        for (int s : porHora) {
            if (sn[s] > 0 && saida.size() < orcamento) {
                linhaDaParte[1 + s] = saida.size();
                saida.add(composta(sf[s] / sn[s], sl[s] / sn[s], LOBULO, st[s] / sn[s], lobuloDaBolsa(sn[s], sorteio(v, 30 + s))));
            }
        }
        float[] ff = new float[FRANJAS_MAXIMAS];
        float[] fl = new float[FRANJAS_MAXIMAS];
        float[] ft = new float[FRANJAS_MAXIMAS];
        int[] fn = new int[FRANJAS_MAXIMAS];
        for (int i = doMiolo + dosLobulos; i < n; i++) {
            GoreManchas.Mancha m = poca.get(ordem[i]);
            int lado = m.frente() * escala - cf >= 0.0f ? 0 : 1;
            ff[lado] += m.frente() * escala;
            fl[lado] += m.lado() * escala;
            ft[lado] += m.atraso();
            fn[lado]++;
            parte[ordem[i]] = 1 + SETORES_MAXIMOS + lado;
        }
        for (int s = 0; s < FRANJAS_MAXIMAS; s++) {
            if (fn[s] > 0 && saida.size() < orcamento) {
                float of = ff[s] / fn[s] - cf;
                float ol = fl[s] / fn[s] - cl;
                int rumo = direcao(dx * of - dy * ol, dy * of + dx * ol);
                linhaDaParte[1 + SETORES_MAXIMOS + s] = saida.size();
                saida.add(composta(ff[s] / fn[s], fl[s] / fn[s], FRANJA, ft[s] / fn[s], rumo * 2 + sorteio(v, 40 + s) % 2));
            }
        }
        if (dono != null) {
            for (int i = 0; i < n; i++) {
                dono[i] = linhaDaParte[parte[i]];
            }
        }
        return saida;
    }

    static List<GoreManchas.Mancha> compor(int evento, List<GoreManchas.Mancha> plano, float dx, float dy, boolean explodido) {
        return compor(evento, plano, dx, dy, explodido, null);
    }

    static List<GoreManchas.Mancha> compor(int evento, List<GoreManchas.Mancha> plano, float dx, float dy, boolean explodido, int[] dono) {
        return compor(evento, plano, dx, dy, explodido, dono, false);
    }

    static List<GoreManchas.Mancha> compor(int evento, List<GoreManchas.Mancha> plano, float dx, float dy, boolean explodido, int[] dono,
                                           boolean pancada) {
        if (dono != null) {
            java.util.Arrays.fill(dono, -1);
        }
        if (evento == EVENTO_RASTRO) {
            return plano;
        }
        List<GoreManchas.Mancha> saida = new ArrayList<>(plano.size() + 12);
        List<GoreManchas.Mancha> respingo = new ArrayList<>();
        List<GoreManchas.Mancha> poca = new ArrayList<>();
        List<Integer> doRespingo = new ArrayList<>();
        List<Integer> daPoca = new ArrayList<>();
        int voam = 0;
        for (int i = 0; i < plano.size(); i++) {
            GoreManchas.Mancha m = plano.get(i);
            if (m.voa()) {
                saida.add(new GoreManchas.Mancha(m.frente(), m.lado(), m.tipo(), m.atraso(), true, SO_VOO));
                respingo.add(m);
                doRespingo.add(i);
                voam++;
            } else if (m.espessura() >= 0 && m.espessura() < CODIGO) {
                poca.add(m);
                daPoca.add(i);
            } else {
                respingo.add(m);
                doRespingo.add(i);
            }
        }
        soVoo += voam;
        int v = variante(plano, evento);
        int antes = saida.size();
        int[] rastroDoRespingo = new int[respingo.size()];
        int[] rastroDaPoca = new int[poca.size()];
        int linhasDoRespingo;
        if (evento == EVENTO_PEDACO) {
            for (int i = 0; i < respingo.size(); i++) {
                GoreManchas.Mancha m = respingo.get(i);
                saida.add(new GoreManchas.Mancha(m.frente(), m.lado(), m.tipo(), m.atraso(), false));
                rastroDoRespingo[i] = i;
                gotasSoltas++;
            }
            linhasDoRespingo = respingo.size();
            if (!poca.isEmpty()) {
                saida.add(composta(0.0f, 0.0f, LOBULO, poca.get(0).atraso(), sorteio(v, 23) % PEQUENOS));
            }
        } else {
            List<GoreManchas.Mancha> t = trechos(evento, respingo, dx, dy, v, explodido, rastroDoRespingo, pancada);
            saida.addAll(t);
            linhasDoRespingo = t.size();
            saida.addAll(pecasDaPoca(poca, dx, dy, v, 1.0f, rastroDaPoca));
        }
        if (dono != null) {
            for (int i = 0; i < doRespingo.size(); i++) {
                dono[doRespingo.get(i)] = rastroDoRespingo[i];
            }
            for (int i = 0; i < daPoca.size(); i++) {
                dono[daPoca.get(i)] = linhasDoRespingo + rastroDaPoca[i];
            }
        }
        pecasPlantadas += saida.size() - antes;
        condensados++;
        return saida;
    }

    static List<GoreManchas.Mancha> comporPoca(List<GoreManchas.Mancha> doJogo, float dx, float dy, int canal, float escala, int[] dono) {
        return comporPoca(doJogo, dx, dy, canal, escala, dono, 0);
    }

    static List<GoreManchas.Mancha> comporPoca(List<GoreManchas.Mancha> doJogo, float dx, float dy, int canal, float escala, int[] dono, int vizinhas) {
        List<GoreManchas.Mancha> saida = pecasDaPoca(doJogo, dx, dy, variante(doJogo, canal), escala, dono, vizinhas);
        pecasPlantadas += saida.size();
        return saida;
    }

    static List<GoreManchas.Mancha> condensar(int evento, List<GoreManchas.Mancha> plano, float dx, float dy, boolean explodido, boolean pancada) {
        if (compostas() && plano != null && !plano.isEmpty()) {
            return compor(evento, plano, dx, dy, explodido, null, pancada);
        }
        return condensar(evento, plano, dx, dy, explodido);
    }

    static List<GoreManchas.Mancha> condensar(int evento, List<GoreManchas.Mancha> plano, float dx, float dy, boolean explodido) {
        if (compostas() && plano != null && !plano.isEmpty()) {
            return compor(evento, plano, dx, dy, explodido);
        }
        if (!novo() || plano == null || plano.isEmpty()) {
            return plano;
        }
        List<GoreManchas.Mancha> saida = new ArrayList<>(plano.size() + 3);
        for (GoreManchas.Mancha m : plano) {
            saida.add(new GoreManchas.Mancha(m.frente(), m.lado(), m.tipo(), m.atraso(), m.voa(), SO_VOO));
        }
        soVoo += plano.size();
        float atraso = mediaDoAtraso(plano);
        int v = variante(plano, evento);
        int antes = saida.size();
        switch (evento) {
            case EVENTO_GOLPE, EVENTO_TIRO -> {
                saida.add(nova(FRENTE_DO_RESPINGO, 0.0f, evento == EVENTO_TIRO ? TIRO : GOLPE, atraso, codigoDirecional(dx, dy, v)));
                if (temPoca(plano)) {
                    saida.add(nova(0.0f, 0.0f, PRIMEIRA_PEQUENA + v % 8, 0.3f, v >> 3));
                }
            }
            case EVENTO_CORTE -> {
                saida.add(nova(FRENTE_DO_JATO, 0.0f, JATO, atraso, codigoDirecional(dx, dy, v)));
                saida.add(nova(0.0f, 0.0f, PRIMEIRA_PEQUENA + v % 8, 0.3f, v >> 3));
                if (explodido) {
                    saida.add(nova(0.0f, 0.0f, POCA, atraso, codigoDaPoca(POCA_EXPLOSAO, v >> 4)));
                }
            }
            case EVENTO_ESTOURO -> {
                saida.add(nova(0.0f, 0.0f, POCA, atraso, codigoDaPoca(POCA_EXPLOSAO, v)));
                saida.add(nova(FRENTE_DO_RESPINGO, 0.0f, GOLPE, atraso, codigoDirecional(dx, dy, v >> 3)));
            }
            case EVENTO_PEDACO -> {
                saida.add(nova(0.0f, 0.0f, PRIMEIRA_PEQUENA + v % 8, plano.get(0).atraso(), v >> 3));
                saida.add(nova(-0.15f, 0.0f, PRIMEIRA_GOTA + (v >> 3) % 8, plano.get(plano.size() - 1).atraso(), v >> 6));
            }
            default -> saida.add(nova(0.0f, 0.0f, PRIMEIRA_GOTA + v % 8, atraso, v >> 3));
        }
        manchasNovas += saida.size() - antes;
        condensados++;
        return saida;
    }

    static int tipoDaPocaDoCorpo(List<GoreFeridaVisivel.Ferida> feridas, List<String> cortes) {
        if (cortes != null && cortes.contains("pescoco")) {
            return POCA_PESCOCO;
        }
        float maior = 0.0f;
        boolean bala = false;
        boolean corte = false;
        for (GoreFeridaVisivel.Ferida f : feridas == null ? List.<GoreFeridaVisivel.Ferida>of() : feridas) {
            if (f == null || f.tipo() == GoreFeridaVisivel.PANCADA) {
                continue;
            }
            maior = Math.max(maior, f.nivel());
            bala |= f.tipo() == GoreFeridaVisivel.BALA;
            corte |= f.tipo() == GoreFeridaVisivel.CORTE || f.tipo() == GoreFeridaVisivel.MACHADO;
        }
        if (cortes != null && !cortes.isEmpty() || corte && maior >= FERIDA_FUNDA) {
            return POCA_CORPO;
        }
        if (maior > 0.0f || bala) {
            return POCA_MEDIA;
        }
        return -1;
    }

    static List<GoreManchas.Mancha> pocaDoCorpo(List<GoreManchas.Mancha> doJogo, List<GoreFeridaVisivel.Ferida> feridas, List<String> cortes, float dx,
                                                float dy) {
        return pocaDoCorpo(doJogo, feridas, cortes, dx, dy, 0);
    }

    static List<GoreManchas.Mancha> pocaDoCorpo(List<GoreManchas.Mancha> doJogo, List<GoreFeridaVisivel.Ferida> feridas, List<String> cortes, float dx,
                                                float dy, int vizinhas) {
        if (compostas() && doJogo != null && !doJogo.isEmpty()) {
            pocasDoCorpo++;
            if (vizinhas > 0 && amontoado > 0.0f) {
                amontoadas++;
            }
            return comporPoca(doJogo, dx, dy, 7, escalaDaPoca, null, vizinhas);
        }
        return pocaDoCorpo(doJogo, feridas, cortes);
    }

    static List<GoreManchas.Mancha> pocaDoCorpo(List<GoreManchas.Mancha> doJogo, List<GoreFeridaVisivel.Ferida> feridas, List<String> cortes) {
        if (!novo() || doJogo == null || doJogo.isEmpty()) {
            return doJogo;
        }
        int tipo = tipoDaPocaDoCorpo(feridas, cortes);
        int v = variante(doJogo, 7);
        pocasDoCorpo++;
        manchasNovas++;
        if (tipo < 0) {
            return List.of(nova(0.0f, 0.0f, PRIMEIRA_PEQUENA + v % 8, GoreManchas.TEMPO_MINIMO, v >> 3));
        }
        return List.of(nova(0.0f, 0.0f, POCA, GoreManchas.TEMPO_MINIMO, codigoDaPoca(tipo, v)));
    }

    static List<GoreManchas.Mancha> pocaPequena(List<GoreManchas.Mancha> doJogo, int canal) {
        return pocaPequena(doJogo, canal, 0);
    }

    static List<GoreManchas.Mancha> pocaPequena(List<GoreManchas.Mancha> doJogo, int canal, int vizinhas) {
        if (compostas() && doJogo != null && !doJogo.isEmpty()) {
            return comporPoca(doJogo, 1.0f, 0.0f, canal, 1.0f, null, vizinhas);
        }
        if (!novo() || doJogo == null || doJogo.isEmpty()) {
            return doJogo;
        }
        int v = variante(doJogo, canal);
        manchasNovas++;
        return List.of(nova(0.0f, 0.0f, PRIMEIRA_PEQUENA + v % 8, GoreManchas.TEMPO_MINIMO, v >> 3));
    }

    static boolean grande(GoreManchas.Mancha m) {
        return ehNova(m) && !ehComposta(m) && m.tipo() == POCA && ((m.espessura() - CODIGO) & 3) != POCA_MEDIA;
    }

    static GoreManchas.Mancha caberComposta(IsoCell celula, IsoGridSquare q, float x, float y, int z, GoreManchas.Mancha m) {
        if (m.tipo() == MIOLO) {
            if (livre(celula, q, x, y, z, RAIO_DO_MIOLO)) {
                return m;
            }
            rebaixadas++;
            m = composta(m.frente(), m.lado(), LOBULO, m.atraso(), PEQUENOS + (codigoDe(m) & 7));
        }
        float raio = m.tipo() == FRANJA ? RAIO_DO_LOBULO : m.tipo() == LOBULO ? (codigoDe(m) >= PEQUENOS ? RAIO_DO_LOBULO : RAIO_DO_LOBULO * 0.6f)
                : RAIO_DO_RESPINGO;
        if (livre(celula, q, x, y, z, raio)) {
            return m;
        }
        rebaixadas++;
        if (m.tipo() == LOBULO && codigoDe(m) >= PEQUENOS && livre(celula, q, x, y, z, RAIO_DO_LOBULO * 0.6f)) {
            return composta(m.frente(), m.lado(), LOBULO, m.atraso(), codigoDe(m) & 7);
        }
        return new GoreManchas.Mancha(m.frente(), m.lado(), GoreManchas.PEQUENAS + (codigoDe(m) & 7), m.atraso(), false);
    }

    static boolean livre(IsoCell celula, IsoGridSquare q, float x, float y, int z, float r) {
        if (celula == null || q == null) {
            return true;
        }
        float[][] lados = {{r, 0.0f}, {-r, 0.0f}, {0.0f, r}, {0.0f, -r}};
        for (float[] l : lados) {
            IsoGridSquare outro = celula.getGridSquare(PZMath.fastfloor(x + l[0]), PZMath.fastfloor(y + l[1]), z);
            if (outro == null || !outro.isSolidFloor()) {
                return false;
            }
            if (outro != q && q.isWallTo(outro)) {
                return false;
            }
        }
        return true;
    }

    static GoreManchas.Mancha caber(IsoCell celula, IsoGridSquare q, float x, float y, int z, GoreManchas.Mancha m) {
        if (!ehNova(m)) {
            return m;
        }
        if (ehComposta(m)) {
            return caberComposta(celula, q, x, y, z, m);
        }
        int codigo = m.espessura() - CODIGO;
        if (grande(m)) {
            if (livre(celula, q, x, y, z, RAIO_DA_POCA_GRANDE)) {
                return m;
            }
            rebaixadas++;
            if (livre(celula, q, x, y, z, RAIO_DA_POCA_MEDIA)) {
                return nova(m.frente(), m.lado(), POCA, m.atraso(), (codigo & ~3) | POCA_MEDIA);
            }
            return nova(m.frente(), m.lado(), PRIMEIRA_PEQUENA + (codigo >> 2), m.atraso(), codigo);
        }
        if (m.tipo() == POCA && !livre(celula, q, x, y, z, RAIO_DA_POCA_MEDIA)) {
            rebaixadas++;
            return nova(m.frente(), m.lado(), PRIMEIRA_PEQUENA + (codigo >> 2), m.atraso(), codigo);
        }
        return m;
    }

    static boolean direcional(GoreManchas.Mancha m) {
        return ehNova(m) && !ehComposta(m) && m.tipo() >= GOLPE && m.tipo() <= ARRASTO;
    }

    static GoreManchas.Mancha semParede(GoreManchas.Mancha m) {
        rebaixadas++;
        return nova(m.frente(), m.lado(), PRIMEIRA_GOTA + ((m.espessura() - CODIGO) & 7), m.atraso(), m.espessura() - CODIGO);
    }

    static float[] celula(int wx, int wy, float x, float y, int codigo) {
        int bx = PZMath.fastfloor((x - wx * 8) / 8.0f * 255.0f);
        int by = PZMath.fastfloor((y - wy * 8) / 8.0f * 255.0f);
        int cx = perto(bx, codigo & 3);
        int cy = perto(by, (codigo >> 2) & 3);
        return new float[] {wx * 8 + (cx + 0.5f) * GoreManchas.PASSO_GRAVADO, wy * 8 + (cy + 0.5f) * GoreManchas.PASSO_GRAVADO};
    }

    static int perto(int base, int resto) {
        int melhor = -1;
        for (int d = 0; d <= 4; d++) {
            for (int s : new int[] {base - d, base + d}) {
                if (s >= 1 && s <= 254 && (s & 3) == resto) {
                    if (melhor < 0 || Math.abs(s - base) < Math.abs(melhor - base)) {
                        melhor = s;
                    }
                }
            }
            if (melhor >= 0) {
                return melhor;
            }
        }
        return Math.max(1, Math.min(254, base));
    }

    static int arrasto(Object trilha, float andou, float x, float y, float ux, float uy, int andar, float intensidade, List<GoreTrilha.Marca> saida,
                       int antes) {
        if (!novo()) {
            return saida.size() - antes;
        }
        List<GoreTrilha.Marca> gotas = new ArrayList<>();
        for (int i = antes; i < saida.size(); i++) {
            GoreTrilha.Marca m = saida.get(i);
            if (m.tipo() < PRIMEIRA_PEQUENA) {
                gotas.add(new GoreTrilha.Marca(m.x(), m.y(), m.tipo(), CODIGO + (i & 15), m.origemX(), m.origemY(), m.andar()));
            }
        }
        soVoo += saida.size() - antes;
        saida.subList(antes, saida.size()).clear();
        saida.addAll(gotas);
        if (!(andou > 0.0f) || trilha == null) {
            return saida.size() - antes;
        }
        float[] estado;
        synchronized (ARRASTOS) {
            estado = ARRASTOS.computeIfAbsent(trilha, k -> new float[] {PASSO_DO_ARRASTO * 0.5f});
        }
        estado[0] += andou;
        int v = intensidade >= 0.6f ? 0 : 1;
        while (estado[0] >= PASSO_DO_ARRASTO) {
            estado[0] -= PASSO_DO_ARRASTO;
            float atras = estado[0] + PASSO_DO_ARRASTO * 0.5f;
            float cx = x - ux * atras;
            float cy = y - uy * atras;
            saida.add(new GoreTrilha.Marca(cx, cy, ARRASTO, CODIGO + codigoDirecional(ux, uy, v), cx, cy, andar));
            pedacosDeArrasto++;
            manchasNovas++;
        }
        return saida.size() - antes;
    }

    static boolean cruzou(float idade, float horas, float limiar) {
        return idade >= limiar && idade - horas < limiar;
    }

    static boolean secou(float idade, float horas) {
        return cruzou(idade, horas, MOLHADO_ATE_HORAS)
                || chaoDoJogo && (cruzou(idade, horas, CROSTA_DESDE_HORAS) || cruzou(idade, horas, LASCADA_DESDE_HORAS));
    }

    static void contarSecas(int n) {
        secaram += n;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
