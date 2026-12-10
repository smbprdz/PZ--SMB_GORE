package com.simbaproduz.gore.runtime;

import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;
import se.krka.kahlua.vm.KahluaTable;
import zombie.GameTime;
import zombie.characters.IsoPlayer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import zombie.core.Core;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.VehicleModelInstance;
import zombie.core.skinnedmodel.shader.Shader;
import zombie.core.textures.Texture;
import zombie.iso.IsoCell;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;
import zombie.vehicles.BaseVehicle;

public final class GoreLataria {
    static final String PASTA = "media/textures/SMBGORE/carro/";
    static final String MASCARA = PASTA + "smbgore_lataria_mascara.png";
    static final String MANCHA_DO_JOGO = "Veh_Blood_Hvy";
    static final String MASCARA_DO_JOGO = "Veh_Blood_Mask";
    static final String CHAVE_DA_HORA = "smbgoreSangueHora";
    static final int PASSOS_ATE_SECA = 30;
    static final int PASSOS_ATE_CROSTA = 16;
    static final int RAMPA = PASSOS_ATE_SECA + PASSOS_ATE_CROSTA + 1;
    static final double REENVIO_HORAS = GoreSangueArte.MOLHADO_ATE_HORAS / PASSOS_ATE_SECA / 4.0;
    static final long A_CADA_MS = 500L;
    static final int Z_FRENTE = 0;
    static final int Z_TRAS = 4;
    static final int Z_ESQUERDA = 11;
    static final int Z_DIREITA = 3;
    static final float SUJO = 0.005f;
    static final float BATE = 0.006f;
    static final String[] ZONAS_DO_JOGO = {"Front", "Rear", "Left", "Right"};
    static final String UNIDADE_DA_MANCHA = "TextureDamage2Overlay";
    static final String UNIDADE_DA_MASCARA = "TextureDamage1Overlay";
    static final int CANAL_DA_MANCHA = 6;
    static final int CANAL_DA_MASCARA = 4;
    private static final Map<VehicleModelInstance, Texture[]> ORIGINAIS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<float[], Estado> DO_DESENHO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<VehicleModelInstance, Boolean> VISTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BaseVehicle, Double> ENVIADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BaseVehicle, Long> PENDENTES = Collections.synchronizedMap(new WeakHashMap<>());
    static final long ATRASO_DA_HORA_MS = 2000L;
    private static final Texture[] DA_RAMPA = new Texture[RAMPA];
    private static final ThreadLocal<float[][]> PAR = ThreadLocal.withInitial(() -> new float[2][]);
    private static volatile Texture mascara;
    private static volatile boolean carregou;
    private static long ultimoMs;
    private static volatile long trocados;
    private static volatile long envelhecidos;
    private static volatile long devolvidos;
    private static volatile long deFora;
    private static volatile long semArte;
    private static volatile long anotados;
    private static volatile long enviados;
    private static volatile long esquecidos;
    private static volatile long atrasadas;
    static final int CAIXA = 120;
    static final int DESPEJOS_MAXIMOS = 10;
    static final float SUJO_DA_CAIXA = 0.5f;
    static final int EV_SANGUE = 1;
    static final int EV_PELE = 2;
    static final int EV_INSTANCIA = 4;
    static final int EV_BATIDA = 8;
    private static final Object CAIXA_TRAVA = new Object();
    private static final long[] CX_TIQUE = new long[CAIXA];
    private static final float[] CX_VIVAS = new float[CAIXA * 4];
    private static final float[] CX_COPIA = new float[CAIXA * 4];
    private static final float[] CX_TETO = new float[CAIXA];
    private static final Texture[] CX_MANCHA = new Texture[CAIXA];
    private static final Texture[] CX_MASCARA = new Texture[CAIXA];
    private static final int[] CX_EVENTO = new int[CAIXA];
    private static final AtomicInteger EVENTOS = new AtomicInteger();
    private static final float[] ZONAS_DIRIGIDAS = new float[4];
    private static final ThreadLocal<Texture[]> LIGADAS = ThreadLocal.withInitial(() -> new Texture[2]);
    static volatile float[] dirigido;
    private static volatile VehicleModelInstance instanciaDirigida;
    private static volatile BaseVehicle carroDirigido;
    static volatile boolean dirigidoDeFora;
    static volatile long tique;
    private static int cxPos;
    private static int cxCheios;
    private static long cxUltimoTique = -1L;
    private static float cxSomaAnterior;
    static volatile long caixaPreta;
    static volatile long caixaDespejos;
    private static volatile long ultimoTiqueGl = -1L;
    static volatile BooleanSupplier depuracao = () -> depuracaoDoJogo();
    static volatile IntUnaryOperator lerPlaca = nome -> GL11.glGetInteger(nome);
    static volatile IntConsumer ativarUnidade = unidade -> GL13.glActiveTexture(unidade);
    static volatile long leiturasDaPlaca;
    private static volatile boolean depuracaoVista;
    static final String[] UNIDADES_DO_CARRO = {"Texture0", "TextureRust", "TextureMask", "TextureLights", "TextureDamage1Overlay", "TextureDamage1Shell",
        "TextureDamage2Overlay", "TextureDamage2Shell"};
    private static volatile long copias;
    private static volatile long esperandoRampa;
    private static volatile long matrizRefeita;
    private static volatile long instanciaNovaSuja;
    private static volatile long quadroZeradoEvitado;
    private static volatile long quadroComTexturaDoJogo;
    private static volatile long quadroSujoDesconhecido;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreLataria() {
    }

    static final class Copia {
        final float[] m1;
        final float[] m2;

        Copia(float[] m1, float[] m2) {
            this.m1 = m1;
            this.m2 = m2;
        }
    }

    static final class Estado {
        final VehicleModelInstance i;
        volatile Texture alvo;
        volatile Texture mascara;
        volatile Copia copia;

        Estado(VehicleModelInstance i) {
            this.i = i;
        }
    }

    static String contagem() {
        int carregadas = 0;
        for (Texture t : DA_RAMPA) {
            carregadas += t != null ? 1 : 0;
        }
        return "lataria_propria_trocados=" + trocados + " lataria_propria_envelhecidos=" + envelhecidos + " lataria_propria_devolvidos=" + devolvidos
                + " lataria_propria_de_fora=" + deFora + " lataria_propria_sem_arte=" + semArte + " lataria_propria_mascara=" + (mascara != null)
                + " lataria_propria_ativos=" + ORIGINAIS.size() + " lataria_rampa_carregadas=" + carregadas + " lataria_rampa_esperando=" + esperandoRampa
                + " lataria_hora_anotada=" + anotados + " lataria_hora_enviada=" + enviados + " lataria_hora_esquecida=" + esquecidos + " lataria_hora_atrasada=" + atrasadas + " lataria_hora_pendente=" + PENDENTES.size()
                + " lataria_copias_publicadas=" + copias + " lataria_matriz_refeita=" + matrizRefeita + " lataria_instancia_nova_suja=" + instanciaNovaSuja
                + " lataria_quadro_zerado_evitado=" + quadroZeradoEvitado + " lataria_quadro_com_textura_do_jogo=" + quadroComTexturaDoJogo
                + " lataria_quadro_sujo_desconhecido=" + quadroSujoDesconhecido
                + " lataria_caixa_preta=" + caixaPreta + " lataria_caixa_preta_despejos=" + caixaDespejos + " lataria_placa_depuracao=" + depuracaoVista
                + " lataria_placa_leituras=" + leiturasDaPlaca + " lataria_propria_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " lataria_propria_ultima_falha=" + ultimaFalha);
    }

    static String nome(int passo) {
        return PASTA + String.format(Locale.ROOT, "smbgore_lataria_rampa_%02d.png", passo);
    }

    static boolean doJogo(Texture t, String nome) {
        return t != null && doJogo(t.getName(), nome);
    }

    static boolean doJogo(String caminho, String nome) {
        return caminho != null && nome != null && caminho.replace('\\', '/').contains("/" + nome) || caminho != null && caminho.equals(nome);
    }

    static boolean nossa(Texture t, Texture[] nossas) {
        if (t == null || nossas == null) {
            return false;
        }
        for (Texture n : nossas) {
            if (n != null && n == t) {
                return true;
            }
        }
        return false;
    }

    static double posicao(double idade) {
        if (!(idade > 0.0)) {
            return 0.0;
        }
        if (idade < GoreSangueArte.MOLHADO_ATE_HORAS) {
            return idade / GoreSangueArte.MOLHADO_ATE_HORAS * PASSOS_ATE_SECA;
        }
        if (idade < GoreSangueArte.CROSTA_DESDE_HORAS) {
            return PASSOS_ATE_SECA + (idade - GoreSangueArte.MOLHADO_ATE_HORAS) / (GoreSangueArte.CROSTA_DESDE_HORAS - GoreSangueArte.MOLHADO_ATE_HORAS) * PASSOS_ATE_CROSTA;
        }
        return RAMPA - 1;
    }

    static double idadeDaPosicao(double pos) {
        if (!(pos > 0.0)) {
            return 0.0;
        }
        if (pos < PASSOS_ATE_SECA) {
            return pos / PASSOS_ATE_SECA * GoreSangueArte.MOLHADO_ATE_HORAS;
        }
        if (pos < RAMPA - 1) {
            return GoreSangueArte.MOLHADO_ATE_HORAS + (pos - PASSOS_ATE_SECA) / PASSOS_ATE_CROSTA * (GoreSangueArte.CROSTA_DESDE_HORAS - GoreSangueArte.MOLHADO_ATE_HORAS);
        }
        return GoreSangueArte.CROSTA_DESDE_HORAS;
    }

    static int passoDaIdade(Object hora, double agoraHoras) {
        if (!(hora instanceof Double h) || h.isNaN() || h > agoraHoras) {
            return 0;
        }
        return Math.max(0, Math.min(RAMPA - 1, (int) Math.floor(posicao(agoraHoras - h))));
    }

    static double horaComPeso(Object antes, double agoraHoras, float havia, float novo) {
        if (!(antes instanceof Double h) || h.isNaN() || h > agoraHoras || havia <= 0.0f) {
            return agoraHoras;
        }
        if (novo <= 0.0f) {
            return h;
        }
        double pos = posicao(agoraHoras - h) * havia / (havia + novo);
        return agoraHoras - idadeDaPosicao(pos);
    }

    static boolean reenviar(Double enviada, double hora) {
        return enviada == null || Math.abs(hora - enviada) >= REENVIO_HORAS;
    }

    static boolean pronta(Texture t) {
        try {
            return t != null && t.isReady();
        } catch (RuntimeException erro) {
            return false;
        }
    }

    static Texture escolher(Texture[] rampa, int passo) {
        if (rampa == null || rampa.length == 0) {
            return null;
        }
        int p = Math.max(0, Math.min(rampa.length - 1, passo));
        if (pronta(rampa[p])) {
            return rampa[p];
        }
        for (int d = 1; d < rampa.length; d++) {
            if (p - d >= 0 && pronta(rampa[p - d])) {
                return rampa[p - d];
            }
            if (p + d < rampa.length && pronta(rampa[p + d])) {
                return rampa[p + d];
            }
        }
        return null;
    }

    static boolean trocar(VehicleModelInstance i, Texture alvo, Texture nossaMascara, Texture[] nossas) {
        if (i == null || alvo == null || i.textureDamage2Overlay == alvo) {
            return false;
        }
        if (nossa(i.textureDamage2Overlay, nossas)) {
            i.textureDamage2Overlay = alvo;
            envelhecidos++;
            return true;
        }
        if (!doJogo(i.textureDamage2Overlay, MANCHA_DO_JOGO)) {
            deFora++;
            return false;
        }
        ORIGINAIS.put(i, new Texture[] {i.textureDamage2Overlay, i.textureDamage1Overlay});
        i.textureDamage2Overlay = alvo;
        if (nossaMascara != null && doJogo(i.textureDamage1Overlay, MASCARA_DO_JOGO)) {
            i.textureDamage1Overlay = nossaMascara;
        }
        trocados++;
        return true;
    }

    static int devolver(Texture[] nossas, Texture nossaMascara) {
        int n = 0;
        synchronized (ORIGINAIS) {
            Iterator<Map.Entry<VehicleModelInstance, Texture[]>> it = ORIGINAIS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<VehicleModelInstance, Texture[]> e = it.next();
                VehicleModelInstance i = e.getKey();
                Texture[] o = e.getValue();
                if (i != null && o != null) {
                    if (nossa(i.textureDamage2Overlay, nossas)) {
                        i.textureDamage2Overlay = o[0];
                    }
                    if (nossaMascara != null && i.textureDamage1Overlay == nossaMascara) {
                        i.textureDamage1Overlay = o[1];
                    }
                    n++;
                }
                it.remove();
            }
        }
        devolvidos += n;
        return n;
    }

    static boolean sujo(float[] m1) {
        return m1 != null && m1.length >= 16 && (m1[Z_FRENTE] > SUJO || m1[Z_TRAS] > SUJO || m1[Z_ESQUERDA] > SUJO || m1[Z_DIREITA] > SUJO);
    }

    static boolean bate(float[] m1, float[] zonas) {
        return Math.abs(m1[Z_FRENTE] - zonas[0]) < BATE && Math.abs(m1[Z_TRAS] - zonas[1]) < BATE && Math.abs(m1[Z_ESQUERDA] - zonas[2]) < BATE
                && Math.abs(m1[Z_DIREITA] - zonas[3]) < BATE;
    }

    static boolean iguais(Copia c, float[] m1, float[] m2) {
        if (c == null || !Arrays.equals(c.m1, m1)) {
            return false;
        }
        for (int k = 1; k < m2.length && k < c.m2.length; k++) {
            if (c.m2[k] != m2[k]) {
                return false;
            }
        }
        return true;
    }

    static Copia copiar(float[] m1, float[] m2) {
        float[] a = m1.clone();
        float[] b = m2.clone();
        b[0] = GorePneu.tetoLigado() ? GorePneu.tetoDasZonas(a[Z_FRENTE], a[Z_TRAS], a[Z_ESQUERDA], a[Z_DIREITA]) : 0.0f;
        return new Copia(a, b);
    }

    static boolean publicar(Estado e, boolean carroSujo) {
        VehicleModelInstance i = e.i;
        if (!carroSujo) {
            boolean tinha = e.copia != null;
            e.copia = null;
            return tinha;
        }
        if (iguais(e.copia, i.matrixBlood1Enables1, i.matrixBlood1Enables2)) {
            return false;
        }
        e.copia = copiar(i.matrixBlood1Enables1, i.matrixBlood1Enables2);
        copias++;
        return true;
    }

    static float[][] desenhar(Shader shader, float[] m1, float[] m2, Estado e) {
        float[][] par = PAR.get();
        par[0] = m1;
        par[1] = m2;
        Texture[] ligadas = LIGADAS.get();
        VehicleModelInstance doCarro = e != null ? e.i : m1 == dirigido ? instanciaDirigida : null;
        ligadas[0] = doCarro == null ? null : doCarro.textureDamage2Overlay;
        ligadas[1] = doCarro == null ? null : doCarro.textureDamage1Overlay;
        if (e == null) {
            if (sujo(m1)) {
                quadroSujoDesconhecido++;
            }
            return par;
        }
        Copia c = e.copia;
        Texture alvo = e.alvo;
        if (c == null) {
            return par;
        }
        if (alvo != null) {
            ligadas[0] = alvo;
            ligadas[1] = e.mascara != null ? e.mascara : ligadas[1];
        }
        if (alvo != null && !nossa(e.i.textureDamage2Overlay, DA_RAMPA)) {
            quadroComTexturaDoJogo++;
        }
        if (shader != null && alvo != null) {
            shader.setTexture(alvo, UNIDADE_DA_MANCHA, CANAL_DA_MANCHA);
            Texture masc = e.mascara;
            if (masc != null) {
                shader.setTexture(masc, UNIDADE_DA_MASCARA, CANAL_DA_MASCARA);
            }
        }
        if (!sujo(m1)) {
            quadroZeradoEvitado++;
        }
        par[0] = c.m1;
        par[1] = c.m2;
        return par;
    }

    public static float[][] noDesenho(Object shader, float[] m1, float[] m2) {
        try {
            if (!GoreChave.ligado() || GameServer.server || m1 == null || m2 == null) {
                float[][] par = PAR.get();
                par[0] = m1;
                par[1] = m2;
                return par;
            }
            float[][] par = desenhar(shader instanceof Shader s ? s : null, m1, m2, DO_DESENHO.get(m1));
            if (m1 == dirigido) {
                String gl = null;
                VehicleModelInstance doCarro = instanciaDirigida;
                if (tique != ultimoTiqueGl && doCarro != null) {
                    ultimoTiqueGl = tique;
                    boolean comDepuracao = depuracao.getAsBoolean();
                    depuracaoVista = comDepuracao;
                    if (comDepuracao) {
                        gl = conferirGl(doCarro, LIGADAS.get());
                    }
                }
                String despejo = gravarCaixa(m1, par[0], par[1], LIGADAS.get(), gl);
                if (despejo != null) {
                    System.out.println(despejo);
                }
            }
            return par;
        } catch (Throwable erro) {
            falhar(erro);
            float[][] par = PAR.get();
            par[0] = m1;
            par[1] = m2;
            return par;
        }
    }

    static boolean gatilho(float somaAnterior, float soma, boolean texturasNossas) {
        return somaAnterior > SUJO_DA_CAIXA && (soma < somaAnterior * 0.5f || !texturasNossas);
    }

    static float soma4(float[] z, int base) {
        return z[base] + z[base + 1] + z[base + 2] + z[base + 3];
    }

    static boolean depuracaoDoJogo() {
        return Core.debug;
    }

    static int lerDaPlaca(int nome) {
        leiturasDaPlaca++;
        return lerPlaca.applyAsInt(nome);
    }

    static String conferirGl(VehicleModelInstance i, Texture[] ligadas) {
        Texture[] esperadas = {i.tex, i.textureRust, i.textureMask, i.textureLights, ligadas[1], i.textureDamage1Shell, ligadas[0], i.textureDamage2Shell};
        int ativa = lerDaPlaca(GL13.GL_ACTIVE_TEXTURE);
        try {
            for (int u = 0; u < esperadas.length; u++) {
                Texture t = esperadas[u];
                int id = t == null ? -1 : t.getID();
                if (id <= 0) {
                    continue;
                }
                ativarUnidade.accept(GL13.GL_TEXTURE0 + u);
                int achada = lerDaPlaca(GL11.GL_TEXTURE_BINDING_2D);
                if (achada != id) {
                    return descreverGl(u, t, achada, esperadas);
                }
            }
            return null;
        } finally {
            ativarUnidade.accept(ativa);
        }
    }

    static String descreverGl(int unidade, Texture esperada, int achada, Texture[] esperadas) {
        String nome = "id" + achada;
        for (Texture t : esperadas) {
            if (t != null && t.getID() == achada) {
                nome = nomeCurto(t);
                break;
            }
        }
        for (Texture t : DA_RAMPA) {
            if (t != null && t.getID() == achada) {
                nome = nomeCurto(t);
                break;
            }
        }
        return "unidade=" + unidade + ":" + UNIDADES_DO_CARRO[unidade] + " esperada=" + nomeCurto(esperada) + " achada=" + nome;
    }

    static String gravarCaixa(float[] vivas, float[] copia, float[] extras, Texture[] ligadas) {
        return gravarCaixa(vivas, copia, extras, ligadas, null);
    }

    static String gravarCaixa(float[] vivas, float[] copia, float[] extras, Texture[] ligadas, String gl) {
        long t = tique;
        String despejo = null;
        synchronized (CAIXA_TRAVA) {
            if (t == cxUltimoTique) {
                return null;
            }
            cxUltimoTique = t;
            int k = cxPos;
            CX_TIQUE[k] = t;
            CX_VIVAS[k * 4] = vivas[Z_FRENTE];
            CX_VIVAS[k * 4 + 1] = vivas[Z_TRAS];
            CX_VIVAS[k * 4 + 2] = vivas[Z_ESQUERDA];
            CX_VIVAS[k * 4 + 3] = vivas[Z_DIREITA];
            CX_COPIA[k * 4] = copia[Z_FRENTE];
            CX_COPIA[k * 4 + 1] = copia[Z_TRAS];
            CX_COPIA[k * 4 + 2] = copia[Z_ESQUERDA];
            CX_COPIA[k * 4 + 3] = copia[Z_DIREITA];
            CX_TETO[k] = extras == null || extras.length == 0 ? 0.0f : extras[0];
            CX_MANCHA[k] = ligadas[0];
            CX_MASCARA[k] = ligadas[1];
            CX_EVENTO[k] = EVENTOS.getAndSet(0);
            cxPos = (k + 1) % CAIXA;
            cxCheios = Math.min(CAIXA, cxCheios + 1);
            float soma = soma4(CX_COPIA, k * 4);
            boolean nossas = dirigidoDeFora || nossa(ligadas[0], DA_RAMPA) && (mascara == null || ligadas[1] == mascara);
            boolean pelaPlaca = gl != null && (soma > SUJO_DA_CAIXA || cxSomaAnterior > SUJO_DA_CAIXA);
            if (pelaPlaca || gatilho(cxSomaAnterior, soma, nossas)) {
                caixaPreta++;
                if (caixaDespejos < DESPEJOS_MAXIMOS) {
                    caixaDespejos++;
                    despejo = despejar(pelaPlaca ? "gl " + gl : soma < cxSomaAnterior * 0.5f ? "queda" : "textura", t);
                }
            }
            cxSomaAnterior = soma;
        }
        return despejo;
    }

    static String despejar(String porque, long t) {
        StringBuilder s = new StringBuilder();
        s.append("[SMB GORE] LATARIA_CAIXA_PRETA despejo=").append(caixaDespejos).append(" tique=").append(t).append(" gatilho=").append(porque)
                .append(" quadros=").append(cxCheios);
        int inicio = (cxPos - cxCheios + CAIXA) % CAIXA;
        for (int n = 0; n < cxCheios; n++) {
            int k = (inicio + n) % CAIXA;
            int ev = CX_EVENTO[k];
            s.append(System.lineSeparator()).append("LATARIA_CAIXA_PRETA q=").append(CX_TIQUE[k])
                    .append(String.format(Locale.ROOT, " vivas=%.2f/%.2f/%.2f/%.2f copia=%.2f/%.2f/%.2f/%.2f teto=%.2f", CX_VIVAS[k * 4], CX_VIVAS[k * 4 + 1],
                            CX_VIVAS[k * 4 + 2], CX_VIVAS[k * 4 + 3], CX_COPIA[k * 4], CX_COPIA[k * 4 + 1], CX_COPIA[k * 4 + 2], CX_COPIA[k * 4 + 3], CX_TETO[k]))
                    .append(" mancha=").append(nomeCurto(CX_MANCHA[k])).append(" mascara=").append(nomeCurto(CX_MASCARA[k])).append(" ev=")
                    .append((ev & EV_SANGUE) != 0 ? "s" : "").append((ev & EV_PELE) != 0 ? "p" : "").append((ev & EV_INSTANCIA) != 0 ? "i" : "")
                    .append((ev & EV_BATIDA) != 0 ? "b" : "").append(ev == 0 ? "-" : "");
        }
        return s.toString();
    }

    static void marcarBatida(BaseVehicle v) {
        if (v != null && v == carroDirigido) {
            EVENTOS.getAndAccumulate(EV_BATIDA, (a, b) -> a | b);
        }
    }

    static void acompanharDirigido(BaseVehicle v, VehicleModelInstance i, boolean nova, float[] zonas, Estado e) {
        if (i.matrixBlood1Enables1 != dirigido) {
            dirigido = i.matrixBlood1Enables1;
            instanciaDirigida = i;
        }
        int ev = 0;
        if (nova) {
            ev |= EV_INSTANCIA;
        }
        if (zonas[0] != ZONAS_DIRIGIDAS[0] || zonas[1] != ZONAS_DIRIGIDAS[1] || zonas[2] != ZONAS_DIRIGIDAS[2] || zonas[3] != ZONAS_DIRIGIDAS[3]) {
            ev |= EV_SANGUE;
            System.arraycopy(zonas, 0, ZONAS_DIRIGIDAS, 0, 4);
        }
        if (e != null && e.alvo != null && !nossa(i.textureDamage2Overlay, DA_RAMPA)) {
            ev |= EV_PELE;
        }
        dirigidoDeFora = e != null && e.alvo == null;
        if (ev != 0) {
            final int marca = ev;
            EVENTOS.getAndAccumulate(marca, (a, b) -> a | b);
        }
    }

    static Estado registrar(VehicleModelInstance i, Texture alvo, Texture nossaMascara) {
        Estado e = DO_DESENHO.get(i.matrixBlood1Enables1);
        if (e == null || e.i != i) {
            e = new Estado(i);
            DO_DESENHO.put(i.matrixBlood1Enables1, e);
        }
        e.alvo = alvo;
        e.mascara = i.textureDamage1Overlay == nossaMascara ? nossaMascara : i.textureDamage1Overlay;
        return e;
    }

    public static void devolverTudo() {
        try {
            DO_DESENHO.clear();
            VISTAS.clear();
            devolver(DA_RAMPA, mascara);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void anotarSangue(BaseVehicle v, float havia, float novo) {
        try {
            if (v == null || !GoreRede.autoridade() || GameTime.getInstance() == null || novo <= 0.0f) {
                return;
            }
            double agora = GameTime.getInstance().getWorldAgeHours();
            KahluaTable t = v.getModData();
            double hora = horaComPeso(t.rawget(CHAVE_DA_HORA), agora, havia, novo);
            t.rawset(CHAVE_DA_HORA, hora);
            anotados++;
            if (reenviar(ENVIADAS.get(v), hora)) {
                ENVIADAS.put(v, hora);
                PENDENTES.remove(v);
                v.transmitModData();
                enviados++;
            } else if (GameServer.server) {
                PENDENTES.put(v, System.currentTimeMillis());
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void esquecerSangue(BaseVehicle v) {
        try {
            if (v == null || !GoreRede.autoridade() || !v.hasModData() || v.getModData().rawget(CHAVE_DA_HORA) == null) {
                return;
            }
            v.getModData().rawset(CHAVE_DA_HORA, null);
            ENVIADAS.remove(v);
            PENDENTES.remove(v);
            v.transmitModData();
            esquecidos++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean atrasoVencido(Long desde, long agoraMs) {
        return desde != null && (agoraMs - desde >= ATRASO_DA_HORA_MS || agoraMs < desde);
    }

    public static void enviarPendentes(long agoraMs) {
        try {
            if (!GameServer.server || PENDENTES.isEmpty()) {
                return;
            }
            synchronized (PENDENTES) {
                Iterator<Map.Entry<BaseVehicle, Long>> it = PENDENTES.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BaseVehicle, Long> e = it.next();
                    BaseVehicle v = e.getKey();
                    if (v == null) {
                        it.remove();
                        continue;
                    }
                    if (!atrasoVencido(e.getValue(), agoraMs)) {
                        continue;
                    }
                    it.remove();
                    Object hora = v.hasModData() ? v.getModData().rawget(CHAVE_DA_HORA) : null;
                    if (hora instanceof Double h) {
                        ENVIADAS.put(v, h);
                        v.transmitModData();
                        enviados++;
                        atrasadas++;
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static Texture daRampa(int passo) {
        int p = Math.max(0, Math.min(RAMPA - 1, passo));
        if (DA_RAMPA[p] == null) {
            DA_RAMPA[p] = Texture.getSharedTexture(nome(p), ModelManager.instance == null ? 0 : ModelManager.instance.getTextureFlags());
        }
        return DA_RAMPA[p];
    }

    static void carregar() {
        if (carregou) {
            return;
        }
        carregou = true;
        if (daRampa(0) == null) {
            semArte++;
            return;
        }
        daRampa(1);
        mascara = Texture.getSharedTexture(MASCARA, ModelManager.instance == null ? 0 : ModelManager.instance.getTextureFlags());
    }

    static float[] zonasDoCarro(BaseVehicle v, float[] saida) {
        for (int z = 0; z < ZONAS_DO_JOGO.length; z++) {
            saida[z] = v.getBloodIntensity(ZONAS_DO_JOGO[z]);
        }
        return saida;
    }

    static boolean algumaSuja(float[] zonas) {
        for (float z : zonas) {
            if (z > SUJO) {
                return true;
            }
        }
        return false;
    }

    public static void quadro() {
        try {
            if (GameServer.server || !GoreChave.ligado()) {
                return;
            }
            long agora = System.currentTimeMillis();
            boolean todos = agora - ultimoMs >= A_CADA_MS || agora < ultimoMs;
            if (todos) {
                ultimoMs = agora;
            }
            carregar();
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
            if (DA_RAMPA[0] == null || celula == null || celula.getVehicles() == null || GameTime.getInstance() == null) {
                return;
            }
            boolean decalques = Core.getInstance() == null || Core.getInstance().getOptionBloodDecals() != 0;
            double horas = GameTime.getInstance().getWorldAgeHours();
            float[] zonas = new float[ZONAS_DO_JOGO.length];
            tique++;
            IsoPlayer eu = IsoPlayer.getInstance();
            BaseVehicle dirigindo = eu == null ? null : eu.getVehicle();
            if (dirigindo != null && !dirigindo.isDriver(eu)) {
                dirigindo = null;
            }
            carroDirigido = dirigindo;
            if (dirigindo == null) {
                dirigido = null;
                instanciaDirigida = null;
            }
            for (BaseVehicle v : celula.getVehicles()) {
                if (v == null || v.getSprite() == null || v.getSprite().modelSlot == null || !(v.getSprite().modelSlot.model instanceof VehicleModelInstance i)) {
                    continue;
                }
                boolean nova = VISTAS.put(i, Boolean.TRUE) == null;
                boolean carroSujo = decalques && algumaSuja(zonasDoCarro(v, zonas));
                if (carroSujo && !bate(i.matrixBlood1Enables1, zonas)) {
                    v.doBloodOverlay();
                    if (nova) {
                        instanciaNovaSuja++;
                    } else {
                        matrizRefeita++;
                    }
                }
                Estado e = DO_DESENHO.get(i.matrixBlood1Enables1);
                if (e != null && e.i != i) {
                    e = null;
                }
                if (v == dirigindo) {
                    acompanharDirigido(v, i, nova, zonas, e);
                }
                if (e != null && e.alvo == null) {
                    publicar(e, carroSujo);
                    continue;
                }
                if (nova || todos || e == null) {
                    int passo = passoDaIdade(v.hasModData() ? v.getModData().rawget(CHAVE_DA_HORA) : null, horas);
                    daRampa(passo);
                    if (passo + 1 < RAMPA) {
                        daRampa(passo + 1);
                    }
                    Texture alvo = escolher(DA_RAMPA, passo);
                    if (alvo == null) {
                        esperandoRampa++;
                        continue;
                    }
                    if (alvo != DA_RAMPA[passo]) {
                        esperandoRampa++;
                    }
                    trocar(i, alvo, mascara, DA_RAMPA);
                    e = registrar(i, i.textureDamage2Overlay == alvo ? alvo : null, mascara);
                } else if (e.alvo != null && i.textureDamage2Overlay != e.alvo) {
                    trocar(i, e.alvo, mascara, DA_RAMPA);
                    e.mascara = i.textureDamage1Overlay == mascara ? mascara : i.textureDamage1Overlay;
                }
                publicar(e, carroSujo);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static String nomeCurto(Texture t) {
        if (t == null) {
            return "nada";
        }
        String n = t.getName();
        if (n == null) {
            return "sem_nome";
        }
        n = n.replace('\\', '/');
        return n.substring(n.lastIndexOf('/') + 1);
    }

    static String linhaDoEstado(int id, String lado, float[] zonas, Object hora, double agoraHoras, Object modelo) {
        StringBuilder s = new StringBuilder();
        s.append("id=").append(id).append(" lado=").append(lado).append(" zonas=");
        for (int k = 0; k < zonas.length; k++) {
            s.append(k == 0 ? "" : "/").append(String.format(Locale.ROOT, "%.2f", zonas[k]));
        }
        boolean temHora = hora instanceof Double;
        s.append(" hora=").append(temHora ? String.format(Locale.ROOT, "%.4f", (Double) hora) : "nada");
        s.append(" idade_h=").append(temHora && agoraHoras >= 0.0 ? String.format(Locale.ROOT, "%.4f", agoraHoras - (Double) hora) : "nada");
        s.append(" passo=").append(passoDaIdade(hora, agoraHoras));
        if (!(modelo instanceof VehicleModelInstance i)) {
            return s.append(" campo_mancha=nada campo_mascara=nada ligada_mancha=nada ligada_mascara=nada copia=nada").toString();
        }
        Estado e = DO_DESENHO.get(i.matrixBlood1Enables1);
        if (e != null && e.i != i) {
            e = null;
        }
        Copia c = e == null ? null : e.copia;
        s.append(" campo_mancha=").append(nomeCurto(i.textureDamage2Overlay)).append(" campo_mascara=").append(nomeCurto(i.textureDamage1Overlay));
        s.append(" ligada_mancha=").append(e == null ? "nada" : nomeCurto(e.alvo)).append(" ligada_mascara=").append(e == null ? "nada" : nomeCurto(e.mascara));
        s.append(" copia=");
        if (c == null) {
            s.append("nada");
        } else {
            s.append(String.format(Locale.ROOT, "%.2f/%.2f/%.2f/%.2f teto=%.2f", c.m1[Z_FRENTE], c.m1[Z_TRAS], c.m1[Z_ESQUERDA], c.m1[Z_DIREITA], c.m2[0]));
        }
        return s.toString();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
