package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.Core;
import zombie.iso.IsoCamera;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoMovingObject;
import zombie.iso.IsoUtils;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreDesenho {
    static final long ATE_MS = 30000L;
    static final long JANELA_MS = 250L;
    static final int MARGEM = 96;
    private static final Map<Object, Alvo> ALVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Long> SAIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    static final long DE_NOVO_MS = 60000L;
    private static volatile long quadros;
    private static volatile long ultimaJanela;
    private static volatile long sumicos;
    private static volatile long saidas;
    static final int TROCA_QUADROS = 30;
    private static final List<Troca> TROCAS = new ArrayList<>();
    private static final Map<Object, Long> ULTIMO_DO_ZUMBI = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field[] camposDaFila;
    private static volatile long trocas;
    private static volatile long trocasComBuraco;
    static final long ADIAR_ATE_MS = 1500L;
    static final float CARTA_DO_ZUMBI_A_PARTIR = 0.6f;
    static final float CARTA_DO_ZUMBI_GIRO_MAXIMO = 0.05f;
    private static final Map<IsoZombie, Object[]> CARTA_DO_ZUMBI = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long cartasDoZumbiPedidas;
    private static volatile long cartasDoZumbiUsadas;
    private static volatile long cartasDoZumbiRecusadas;
    private static volatile long cartasDoZumbiFalhas;
    private static final Map<IsoDeadBody, DeadBodyAtlas.BodyTexture> ULTIMA_PRONTA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, Long> ADIADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field[] camposDaCarta;
    private static volatile long cartasSeguradas;
    private static volatile long cartasSemDesenho;
    private static volatile long refeitas;
    private static volatile long adiadas;
    private static volatile long adiadasRefeitas;
    private static volatile long falhasDaCarta;
    private static final Map<Object, Boolean> MODELO_NO_QUADRO = new java.util.IdentityHashMap<>();
    private static volatile Thread modeloThread;
    private static volatile long modeloChamadas;
    private static volatile long modeloQuadros;
    private static volatile long modeloOutraThread;
    private static volatile long modeloRepetidos;
    private static int modeloQuadro = Integer.MIN_VALUE;

    private GoreDesenho() {
    }

    static final class Troca {
        final IsoZombie zumbi;
        final IsoDeadBody cadaver;
        final long nasceu;
        final long zumbiUltimo;
        final String inicio;
        final char[] doZumbi = new char[TROCA_QUADROS];
        final char[] doTronco = new char[TROCA_QUADROS];
        Object ultimaCarta;
        int cartas;

        Troca(IsoZombie zumbi, IsoDeadBody cadaver, long nasceu, long zumbiUltimo, String inicio) {
            this.zumbi = zumbi;
            this.cadaver = cadaver;
            this.nasceu = nasceu;
            this.zumbiUltimo = zumbiUltimo;
            this.inicio = inicio;
            Arrays.fill(doZumbi, '.');
            Arrays.fill(doTronco, '.');
        }
    }

    static final class Alvo {
        final boolean cadaver;
        final long desde;
        final int z;
        final int objeto;
        long chamadas;
        long desenhos;
        long quadroInicial;
        boolean desenhou;
        boolean noMundo = true;
        boolean tela;
        String estado = "";
        float x;
        float y;
        int de = -1;

        Alvo(boolean cadaver, long desde, int z, int objeto) {
            this.cadaver = cadaver;
            this.desde = desde;
            this.z = z;
            this.objeto = objeto;
        }
    }

    public static void chamado(Object dono) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GorePorte.doCorte(dono);
            GoreCorte.desenhoDoIso(dono);
            GoreMetadeBaixo.desenhoDoIso(dono);
            if (ALVOS.isEmpty() || dono == null) {
                return;
            }
            Alvo a = ALVOS.get(dono);
            if (a != null) {
                a.chamadas++;
            }
        } finally {
            GoreTempo.terminar("desenho_iso", relogioDoGore);
        }
    }

    static String contagemDoModelo() {
        return "modelo_chamadas=" + modeloChamadas + " modelo_quadros=" + modeloQuadros + " modelo_outra_thread=" + modeloOutraThread
                + " modelo_repetidos_no_quadro=" + modeloRepetidos;
    }

    static boolean primeiroNoQuadro(Object dono, int quadro) {
        modeloChamadas++;
        Thread agora = Thread.currentThread();
        if (modeloThread == null) {
            modeloThread = agora;
        } else if (modeloThread != agora) {
            modeloOutraThread++;
        }
        synchronized (MODELO_NO_QUADRO) {
            if (quadro != modeloQuadro) {
                modeloQuadro = quadro;
                modeloQuadros++;
                MODELO_NO_QUADRO.clear();
            }
            if (MODELO_NO_QUADRO.put(dono, Boolean.TRUE) != null) {
                modeloRepetidos++;
                return false;
            }
        }
        return true;
    }

    public static void modelo(Object dono) {
        if (dono == null || !primeiroNoQuadro(dono, IsoCamera.frameState.frameCount)) {
            return;
        }
        GoreVigia.naTela(dono);
        desenhado(dono);
    }

    public static void desenhado(Object dono) {
        GorePorte.doCorte(dono);
        GoreDerruba.naTela(dono);
        if (dono instanceof IsoZombie z) {
            prepararCartaDoZumbi(z);
        }
        marcarTroca(dono);
        if (ALVOS.isEmpty() || dono == null) {
            return;
        }
        Alvo a = ALVOS.get(dono);
        if (a != null) {
            a.desenhos++;
        }
    }

    public static void desenharTronco(DeadBodyAtlas.BodyTexture carta, float ox, float oy, float oz, float x, float y, float r, float g, float b, float a,
                                      IsoDeadBody dono) {
        DeadBodyAtlas.BodyTexture usar = carta;
        try {
            DeadBodyAtlas.BodyTexture velha = dono == null ? null : ULTIMA_PRONTA.get(dono);
            boolean mesma = carta == velha;
            boolean novaPronta = mesma || pronta(carta);
            boolean novaNaFila = !novaPronta && naFila(carta);
            boolean velhaPronta = !novaPronta && !novaNaFila && velha != null && pronta(velha);
            usar = escolherCarta(carta, velha, novaPronta, novaNaFila, velhaPronta);
            char estado = usar != carta ? 'V' : novaPronta ? 'C' : novaNaFila ? 'F' : 'c';
            if (novaPronta && !mesma && dono != null) {
                ULTIMA_PRONTA.put(dono, carta);
            }
            if (estado == 'V') {
                cartasSeguradas++;
            } else if (estado == 'c') {
                cartasSemDesenho++;
            }
            if (dono != null && GoreRegistro.ligado()) {
                marcarTronco(dono, carta, estado);
            }
        } catch (Throwable erro) {
            falhasDaCarta++;
            usar = carta;
        }
        usar.render(ox, oy, oz, x, y, r, g, b, a);
    }

    static void prepararCartaDoZumbi(IsoZombie z) {
        if (GameServer.server || DeadBodyAtlas.instance == null || !(z.isDead() || z.getHealth() <= 0.0f) || CARTA_DO_ZUMBI.containsKey(z)) {
            return;
        }
        GoreQuedas.Clipe marcado = GoreQuedas.clipeMarcado(z);
        if (marcado == null || GoreTrajeto.tempoDoClipe(z, marcado.nome()) < CARTA_DO_ZUMBI_A_PARTIR) {
            return;
        }
        try {
            zombie.core.skinnedmodel.animation.TwistableBoneTransform[] pose = GorePose.noCorpoDoZumbi(GorePose.poseFinal(GorePose.clipeDaPose(z)), z);
            if (pose == null) {
                CARTA_DO_ZUMBI.put(z, new Object[] {null});
                return;
            }
            DeadBodyAtlas.BodyParams p = new DeadBodyAtlas.BodyParams();
            p.init(z);
            zombie.util.Pool.tryRelease(p.diedBoneTransforms);
            p.diedBoneTransforms = pose;
            DeadBodyAtlas.BodyTexture carta = DeadBodyAtlas.instance.getBodyTexture(p);
            CARTA_DO_ZUMBI.put(z, new Object[] {carta, p.angle, pose});
            cartasDoZumbiPedidas++;
        } catch (Throwable erro) {
            CARTA_DO_ZUMBI.put(z, new Object[] {null});
            cartasDoZumbiFalhas++;
        }
    }

    static boolean mesmoGiro(float daCarta, float doTronco) {
        return Math.abs(Math.IEEEremainder(daCarta - doTronco, 2.0 * Math.PI)) <= CARTA_DO_ZUMBI_GIRO_MAXIMO;
    }

    static void esquecerCarta(IsoZombie zumbi) {
        Object[] e = zumbi == null ? null : CARTA_DO_ZUMBI.remove(zumbi);
        devolverPose(e);
    }

    static void devolverPose(Object[] e) {
        if (e != null && e.length > 2 && e[2] instanceof zombie.core.skinnedmodel.animation.TwistableBoneTransform[] pose) {
            zombie.util.Pool.tryRelease(pose);
        }
    }

    public static void cartaDoZumbiNoTronco(Object personagem, Object corpo) {
        if (GameServer.server || !(personagem instanceof IsoZombie z) || !(corpo instanceof IsoDeadBody cadaver)) {
            return;
        }
        Object[] e = CARTA_DO_ZUMBI.remove(z);
        if (e == null || e[0] == null) {
            return;
        }
        try {
            zombie.core.skinnedmodel.animation.TwistableBoneTransform[] pose = (zombie.core.skinnedmodel.animation.TwistableBoneTransform[]) e[2];
            zombie.core.skinnedmodel.animation.TwistableBoneTransform[] doTronco = cadaver.getDiedBoneTransforms();
            boolean mesmoGiro = mesmoGiro((Float) e[1], cadaver.getAngle());
            boolean mesmaPose = doTronco != null && pose.length == doTronco.length && !GorePose.acimaDoP95(GorePose.desvio(doTronco, pose));
            if (!mesmoGiro || !mesmaPose) {
                cartasDoZumbiRecusadas++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_carta_do_zumbi", "z=" + z.getOnlineID() + "|usada=nao|giro=" + mesmoGiro + "|pose=" + mesmaPose);
                }
                return;
            }
            ULTIMA_PRONTA.putIfAbsent(cadaver, (DeadBodyAtlas.BodyTexture) e[0]);
            cartasDoZumbiUsadas++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_carta_do_zumbi", "z=" + z.getOnlineID() + "|usada=sim|pronta=" + pronta((DeadBodyAtlas.BodyTexture) e[0]));
            }
        } catch (Throwable erro) {
            cartasDoZumbiFalhas++;
        } finally {
            devolverPose(e);
        }
    }

    static <T> T escolherCarta(T nova, T velha, boolean novaPronta, boolean novaNaFila, boolean velhaPronta) {
        if (novaPronta || novaNaFila || velha == null || !velhaPronta) {
            return nova;
        }
        return velha;
    }

    public static void refazerCarta(IsoDeadBody cadaver) {
        if (cadaver == null) {
            return;
        }
        try {
            DeadBodyAtlas.BodyTexture atual = GameServer.server ? null : cadaver.getAtlasTexture();
            if (atual != null && !pronta(atual)) {
                ADIADAS.putIfAbsent(cadaver, System.currentTimeMillis());
                adiadas++;
                return;
            }
        } catch (Throwable erro) {
            falhasDaCarta++;
        }
        cadaver.invalidateCorpse();
        refeitas++;
    }

    static boolean refazerAgora(boolean temCarta, boolean pronta, long desde, long agora) {
        return !temCarta || pronta || agora - desde > ADIAR_ATE_MS;
    }

    private static void refazerAdiadas() {
        if (ADIADAS.isEmpty()) {
            return;
        }
        List<Map.Entry<IsoDeadBody, Long>> lista;
        synchronized (ADIADAS) {
            lista = new ArrayList<>(ADIADAS.entrySet());
        }
        long agora = System.currentTimeMillis();
        for (Map.Entry<IsoDeadBody, Long> e : lista) {
            IsoDeadBody cadaver = e.getKey();
            if (cadaver == null) {
                continue;
            }
            try {
                DeadBodyAtlas.BodyTexture atual = cadaver.getAtlasTexture();
                if (!refazerAgora(atual != null, atual != null && pronta(atual), e.getValue(), agora)) {
                    continue;
                }
                ADIADAS.remove(cadaver);
                if (atual != null) {
                    cadaver.invalidateCorpse();
                    adiadasRefeitas++;
                }
            } catch (Throwable erro) {
                ADIADAS.remove(cadaver);
                falhasDaCarta++;
            }
        }
    }

    static boolean pronta(DeadBodyAtlas.BodyTexture carta) throws ReflectiveOperationException {
        if (carta == null) {
            return false;
        }
        Field[] f = camposDaCarta;
        if (f == null) {
            Class<?> entrada = Class.forName(DeadBodyAtlas.class.getName() + "$AtlasEntry");
            f = new Field[] {DeadBodyAtlas.BodyTexture.class.getDeclaredField("entry"), entrada.getDeclaredField("ready"), entrada.getDeclaredField("tex")};
            for (Field campo : f) {
                campo.setAccessible(true);
            }
            camposDaCarta = f;
        }
        Object entrada = f[0].get(carta);
        if (entrada == null || !f[1].getBoolean(entrada)) {
            return false;
        }
        Object textura = f[2].get(entrada);
        return textura instanceof zombie.core.textures.Texture t && t.isReady();
    }

    static void nasceu(IsoZombie zumbi, IsoDeadBody cadaver) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GoreRegistro.ligado() || !GameClient.client || zumbi == null || cadaver == null) {
                return;
            }
            Alvo a = seguir(cadaver, System.currentTimeMillis());
            if (a != null) {
                a.de = zumbi.getOnlineID();
            }
        } finally {
            GoreTempo.terminar("morte_desenho", relogioDoGore);
        }
    }

    static String contagem() {
        return "desenho_seguidos=" + ALVOS.size() + " desenho_sumicos=" + sumicos + " desenho_saidas=" + saidas + " desenho_trocas=" + trocas
                + " desenho_trocas_com_buraco=" + trocasComBuraco + " carta_segurada_quadros=" + cartasSeguradas + " carta_sem_desenho_quadros="
                + cartasSemDesenho + " carta_refeitas=" + refeitas + " carta_adiadas=" + adiadas + " carta_adiadas_refeitas=" + adiadasRefeitas
                + " carta_falhas=" + falhasDaCarta + " carta_do_zumbi_pedidas=" + cartasDoZumbiPedidas + " carta_do_zumbi_usadas=" + cartasDoZumbiUsadas
                + " carta_do_zumbi_recusadas=" + cartasDoZumbiRecusadas + " carta_do_zumbi_falhas=" + cartasDoZumbiFalhas;
    }

    public static void trocou(Object personagem, Object corpo) {
        try {
            if (!GoreRegistro.ligado() || GameServer.server || !(personagem instanceof IsoZombie zumbi) || !(corpo instanceof IsoDeadBody cadaver)) {
                return;
            }
            Long ultimo = ULTIMO_DO_ZUMBI.get(zumbi);
            GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
            float fracao = clipe == null ? -1.0f : GoreTrajeto.tempoDoClipe(zumbi, clipe.nome());
            String inicio = "z=" + zumbi.getOnlineID() + "|id=" + cadaver.getObjectID().getObjectID() + "|zumbi_em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY())
                    + "|tronco_em=" + GoreRegistro.pos(cadaver.getX(), cadaver.getY()) + "|zumbi_angulo=" + GoreRegistro.num(zumbi.getAnimAngleRadians())
                    + "|tronco_angulo=" + GoreRegistro.num(cadaver.getAngle()) + "|clipe=" + (clipe == null ? "-" : clipe.nome()) + "|fracao="
                    + GoreRegistro.num(fracao) + "|carta_ao_nascer=" + carta(cadaver);
            synchronized (TROCAS) {
                TROCAS.add(new Troca(zumbi, cadaver, quadros, ultimo == null ? -1L : ultimo, inicio));
            }
        } catch (Throwable erro) {
            GoreRegistro.anotar("cli_troca_falha", "erro=" + erro);
        }
    }

    private static void marcarTroca(Object dono) {
        if (!GoreRegistro.ligado() || dono == null) {
            return;
        }
        if (dono instanceof IsoZombie z && (z.isDead() || z.getHealth() <= 0.0f)) {
            ULTIMO_DO_ZUMBI.put(z, quadros);
        }
        synchronized (TROCAS) {
            for (Troca t : TROCAS) {
                int k = (int) (quadros - t.nasceu);
                if (k < 0 || k >= TROCA_QUADROS) {
                    continue;
                }
                if (dono == t.zumbi) {
                    t.doZumbi[k] = 'Z';
                }
            }
        }
    }

    private static void marcarTronco(IsoDeadBody dono, Object carta, char estado) {
        synchronized (TROCAS) {
            for (Troca t : TROCAS) {
                int k = (int) (quadros - t.nasceu);
                if (dono != t.cadaver || k < 0 || k >= TROCA_QUADROS) {
                    continue;
                }
                t.doTronco[k] = estado;
                if (carta != t.ultimaCarta) {
                    t.ultimaCarta = carta;
                    t.cartas++;
                }
            }
        }
    }

    static int semDesenho(char[] doTronco, int buraco) {
        int primeiro = -1;
        int vazios = 0;
        for (int k = 0; k < doTronco.length; k++) {
            if (primeiro < 0 && desenhou(doTronco[k])) {
                primeiro = k;
            } else if (primeiro >= 0 && doTronco[k] == 'c') {
                vazios++;
            }
        }
        return primeiro < 0 ? -1 : Math.max(0, buraco) + vazios;
    }

    static boolean desenhou(char estado) {
        return estado == 'C' || estado == 'F' || estado == 'V';
    }

    static char carta(IsoDeadBody cadaver) {
        DeadBodyAtlas.BodyTexture atlas = cadaver.getAtlasTexture();
        if (atlas == null) {
            return 'n';
        }
        if (Boolean.TRUE.equals(GoreRegistro.pronto(atlas))) {
            return 'C';
        }
        return naFila(atlas) ? 'F' : 'c';
    }

    static boolean naFila(DeadBodyAtlas.BodyTexture atlas) {
        try {
            Field[] f = camposDaFila;
            if (f == null) {
                Class<?> trabalho = Class.forName(DeadBodyAtlas.class.getName() + "$RenderJob");
                f = new Field[] {DeadBodyAtlas.class.getDeclaredField("renderJobs"), DeadBodyAtlas.BodyTexture.class.getDeclaredField("entry"),
                    trabalho.getDeclaredField("entry"), trabalho.getDeclaredField("renderRefCount")};
                for (Field campo : f) {
                    campo.setAccessible(true);
                }
                camposDaFila = f;
            }
            Object entrada = f[1].get(atlas);
            for (Object trabalho : (List<?>) f[0].get(DeadBodyAtlas.instance)) {
                if (f[2].get(trabalho) == entrada) {
                    return f[3].getInt(trabalho) > 0;
                }
            }
            return false;
        } catch (Throwable erro) {
            return false;
        }
    }

    static int buraco(char[] doZumbi, char[] doTronco, long zumbiUltimo, long origem) {
        long ultimoZumbi = zumbiUltimo;
        for (int k = 0; k < doZumbi.length; k++) {
            if (doZumbi[k] == 'Z') {
                ultimoZumbi = Math.max(ultimoZumbi, origem + k);
            }
        }
        for (int k = 0; k < doTronco.length; k++) {
            if (desenhou(doTronco[k])) {
                return ultimoZumbi < 0L ? -1 : (int) Math.max(0L, origem + k - ultimoZumbi - 1L);
            }
        }
        return -1;
    }

    private static void fecharTrocas() {
        List<Troca> prontas = new ArrayList<>();
        synchronized (TROCAS) {
            for (int i = TROCAS.size() - 1; i >= 0; i--) {
                if (quadros - TROCAS.get(i).nasceu >= TROCA_QUADROS) {
                    prontas.add(TROCAS.remove(i));
                }
            }
        }
        for (Troca t : prontas) {
            int b = buraco(t.doZumbi, t.doTronco, t.zumbiUltimo, t.nasceu);
            int sem = semDesenho(t.doTronco, b);
            trocas++;
            if (sem != 0) {
                trocasComBuraco++;
            }
            GoreRegistro.anotar("cli_troca", t.inicio + "|zumbi_ultimo=" + (t.zumbiUltimo < 0L ? "-" : String.valueOf(t.zumbiUltimo - t.nasceu)) + "|zumbi="
                    + new String(t.doZumbi) + "|tronco=" + new String(t.doTronco) + "|buraco=" + b + "|sem_desenho=" + sem + "|cartas=" + t.cartas);
        }
    }

    static void tique() {
        if (GameServer.server) {
            return;
        }
        refazerAdiadas();
        if (!GoreRegistro.ligado()) {
            if (!TROCAS.isEmpty()) {
                synchronized (TROCAS) {
                    TROCAS.clear();
                }
            }
            return;
        }
        quadros++;
        fecharTrocas();
        if (!GameClient.client) {
            return;
        }
        long agora = System.currentTimeMillis();
        if (agora - ultimaJanela < JANELA_MS) {
            return;
        }
        ultimaJanela = agora;
        try {
            varrer(agora);
            amostrar(agora);
        } catch (Throwable erro) {
            GoreRegistro.anotar("cli_desenho_falha", "erro=" + erro);
        }
    }

    private static Alvo seguir(Object dono, long agora) {
        Alvo a = ALVOS.get(dono);
        if (a != null) {
            return a;
        }
        if (dono instanceof IsoDeadBody cadaver) {
            a = new Alvo(true, agora, cadaver.getCharacterOnlineID(), (int) cadaver.getObjectID().getObjectID());
        } else if (dono instanceof IsoZombie zumbi) {
            a = new Alvo(false, agora, zumbi.getOnlineID(), -1);
        } else {
            return null;
        }
        a.quadroInicial = quadros;
        IsoMovingObject obj = (IsoMovingObject) dono;
        a.x = obj.getX();
        a.y = obj.getY();
        ALVOS.put(dono, a);
        return a;
    }

    private static void varrer(long agora) {
        IsoPlayer jogador = IsoPlayer.getInstance();
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (jogador == null || celula == null) {
            return;
        }
        int cx = (int) Math.floor(jogador.getX());
        int cy = (int) Math.floor(jogador.getY());
        int cz = (int) Math.floor(jogador.getZ());
        int raio = GoreRegistro.RAIO;
        for (int x = cx - raio; x <= cx + raio; x++) {
            for (int y = cy - raio; y <= cy + raio; y++) {
                IsoGridSquare casa = celula.getGridSquare(x, y, cz);
                if (casa == null) {
                    continue;
                }
                for (int i = 0; i < casa.getStaticMovingObjects().size(); i++) {
                    if (casa.getStaticMovingObjects().get(i) instanceof IsoDeadBody cadaver && !ALVOS.containsKey(cadaver) && !saiuHaPouco(cadaver, agora)) {
                        Alvo a = seguir(cadaver, agora);
                        if (a != null) {
                            GoreRegistro.anotar("cli_desenho_novo", "tipo=cadaver|z=" + a.z + "|id=" + a.objeto + "|em="
                                    + GoreRegistro.pos(cadaver.getX(), cadaver.getY()) + "|de=" + a.de);
                        }
                    }
                }
            }
        }
        List<IsoZombie> zumbis = celula.getZombieList();
        for (int i = 0; i < zumbis.size(); i++) {
            IsoZombie z = zumbis.get(i);
            if (z != null && (z.isDead() || z.getHealth() <= 0.0f) && !ALVOS.containsKey(z) && !saiuHaPouco(z, agora)
                    && Math.abs(z.getX() - cx) <= raio && Math.abs(z.getY() - cy) <= raio) {
                Alvo a = seguir(z, agora);
                if (a != null) {
                    GoreRegistro.anotar("cli_desenho_novo", "tipo=zumbi|z=" + a.z + "|em=" + GoreRegistro.pos(z.getX(), z.getY()));
                }
            }
        }
    }

    static IsoGridSquare quadrado(IsoMovingObject obj) {
        IsoGridSquare casa = obj.getCurrentSquare();
        return casa != null ? casa : obj.getSquare();
    }

    private static boolean saiuHaPouco(Object dono, long agora) {
        Long quando = SAIDOS.get(dono);
        return quando != null && agora - quando < DE_NOVO_MS;
    }

    private static boolean naTela(float x, float y, float z) {
        float sx = IsoUtils.XToScreen(x, y, z, 0) - IsoCamera.getOffX();
        float sy = IsoUtils.YToScreen(x, y, z, 0) - IsoCamera.getOffY();
        int w = IsoCamera.getOffscreenWidth(0);
        int h = Core.getInstance().getOffscreenHeight(0);
        return sx >= -MARGEM && sy >= -MARGEM && sx <= w + MARGEM && sy <= h + MARGEM;
    }

    private static void amostrar(long agora) {
        List<Map.Entry<Object, Alvo>> lista;
        synchronized (ALVOS) {
            lista = new ArrayList<>(ALVOS.entrySet());
        }
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        for (Map.Entry<Object, Alvo> e : lista) {
            Object dono = e.getKey();
            Alvo a = e.getValue();
            if (dono == null) {
                continue;
            }
            long idade = agora - a.desde;
            long nQuadros = quadros - a.quadroInicial;
            long chamadas = a.chamadas;
            long desenhos = a.desenhos;
            a.chamadas = 0;
            a.desenhos = 0;
            a.quadroInicial = quadros;
            IsoMovingObject obj = (IsoMovingObject) dono;
            IsoGridSquare casa = quadrado(obj);
            boolean noMundo;
            String motivo = "-";
            if (dono instanceof IsoDeadBody cadaver) {
                IsoGridSquare daCelula = celula == null ? null : celula.getGridSquare((int) Math.floor(a.x), (int) Math.floor(a.y),
                        (int) Math.floor(cadaver.getZ()));
                noMundo = casa != null && casa.getStaticMovingObjects().contains(cadaver);
                if (!noMundo) {
                    motivo = daCelula == null ? "casa_descarregada" : casa == null ? "sem_casa" : "fora_da_casa";
                } else if ((int) cadaver.getObjectID().getObjectID() != a.objeto) {
                    motivo = "objeto_reciclado";
                }
            } else {
                IsoZombie z = (IsoZombie) dono;
                noMundo = casa != null && celula != null && celula.getZombieList().contains(z);
                if (!noMundo) {
                    motivo = casa == null ? "sem_casa" : "fora_da_lista";
                }
            }
            if (noMundo) {
                a.x = obj.getX();
                a.y = obj.getY();
            }
            boolean tela = noMundo && naTela(obj.getX(), obj.getY(), obj.getZ());
            boolean visto = casa != null && casa.isCanSee(0);
            boolean podia = casa != null && casa.isCouldSee(0);
            float alfa = obj.getAlpha(0);
            String extra;
            if (dono instanceof IsoDeadBody cadaver) {
                extra = "|pronto=" + (cadaver.getAtlasTexture() == null ? "sem_atlas" : String.valueOf(GoreRegistro.pronto(cadaver.getAtlasTexture())))
                        + "|desenha=" + cadaver.getDoRender();
            } else {
                IsoZombie z = (IsoZombie) dono;
                extra = "|modelo=" + z.hasActiveModel() + "|desenha=" + z.getDoRender() + "|morto=" + z.isDead();
            }
            boolean desenhando = desenhos > 0;
            String estado = noMundo + "/" + tela + "/" + (chamadas > 0) + "/" + desenhando + "/" + visto + "/" + podia + "/"
                    + (alfa < 0.3f ? "transparente" : alfa < 0.95f ? "meio" : "cheio") + extra;
            String base = "tipo=" + (a.cadaver ? "cadaver" : "zumbi") + "|z=" + a.z + "|id=" + a.objeto + "|idade_ms=" + idade + "|em="
                    + GoreRegistro.pos(a.x, a.y);
            if (a.desenhou && !desenhando && tela && noMundo) {
                sumicos++;
                GoreRegistro.anotar("cli_sumiu", base + "|chamadas=" + chamadas + "|quadros=" + nQuadros + "|visto=" + visto + "|podia_ver="
                        + podia + "|alfa=" + GoreRegistro.num(alfa) + extra);
            }
            if (a.noMundo && !noMundo) {
                saidas++;
                GoreRegistro.anotar("cli_saiu_do_mundo", base + "|motivo=" + motivo + "|desenhava=" + a.desenhou + "|na_tela_antes=" + a.tela);
            }
            if (!estado.equals(a.estado)) {
                GoreRegistro.anotar("cli_desenho", base + "|no_mundo=" + noMundo + "|na_tela=" + tela + "|chamadas=" + chamadas + "|desenhos="
                        + desenhos + "|quadros=" + nQuadros + "|visto=" + visto + "|podia_ver=" + podia + "|alfa=" + GoreRegistro.num(alfa)
                        + "|motivo=" + motivo + extra);
            }
            a.estado = estado;
            a.noMundo = noMundo;
            a.tela = tela;
            if (noMundo && tela) {
                a.desenhou = desenhando;
            }
            if (!noMundo) {
                SAIDOS.put(dono, agora);
            }
            if (idade > ATE_MS || !noMundo) {
                if (idade > ATE_MS) {
                    GoreRegistro.anotar("cli_desenho_fim", base + "|no_mundo=" + noMundo);
                }
                ALVOS.remove(dono);
            }
        }
    }

    static void zerar() {
        ALVOS.clear();
        SAIDOS.clear();
        sumicos = 0;
        saidas = 0;
    }
}
