package com.simbaproduz.gore;

import com.simbaproduz.gore.runtime.GoreAtlas;
import com.simbaproduz.gore.runtime.GoreAtropelo;
import com.simbaproduz.gore.runtime.GoreCadaver;
import com.simbaproduz.gore.runtime.GoreChapeu;
import com.simbaproduz.gore.runtime.GoreChave;
import com.simbaproduz.gore.runtime.GoreChegada;
import com.simbaproduz.gore.runtime.GoreCompacto;
import com.simbaproduz.gore.runtime.GoreCorChao;
import com.simbaproduz.gore.runtime.GoreCorObjeto;
import com.simbaproduz.gore.runtime.GoreCorpo;
import com.simbaproduz.gore.runtime.GoreCorte;
import com.simbaproduz.gore.runtime.GoreCorteLivre;
import com.simbaproduz.gore.runtime.GoreCorteVisivel;
import com.simbaproduz.gore.runtime.GoreDesenho;
import com.simbaproduz.gore.runtime.GoreDevolucao;
import com.simbaproduz.gore.runtime.GoreEsperaMorte;
import com.simbaproduz.gore.runtime.GoreEvento;
import com.simbaproduz.gore.runtime.GoreFisica;
import com.simbaproduz.gore.runtime.GoreGolpe;
import com.simbaproduz.gore.runtime.GoreGotas;
import com.simbaproduz.gore.runtime.GoreHits;
import com.simbaproduz.gore.runtime.GoreIdentidade;
import com.simbaproduz.gore.runtime.GoreImpacto;
import com.simbaproduz.gore.runtime.GoreLimpeza;
import com.simbaproduz.gore.runtime.GoreMedirPose;
import com.simbaproduz.gore.runtime.GoreMeioVivo;
import com.simbaproduz.gore.runtime.GoreNatural;
import com.simbaproduz.gore.runtime.GoreObjetos;
import com.simbaproduz.gore.runtime.GoreParte;
import com.simbaproduz.gore.runtime.GorePedaco;
import com.simbaproduz.gore.runtime.GorePegada;
import com.simbaproduz.gore.runtime.GorePendurado;
import com.simbaproduz.gore.runtime.GorePneu;
import com.simbaproduz.gore.runtime.GorePorte;
import com.simbaproduz.gore.runtime.GorePreparo;
import com.simbaproduz.gore.runtime.GoreQueda;
import com.simbaproduz.gore.runtime.GoreQuedas;
import com.simbaproduz.gore.runtime.GoreRastejo;
import com.simbaproduz.gore.runtime.GoreReguas;
import com.simbaproduz.gore.runtime.GoreSemSaque;
import com.simbaproduz.gore.runtime.GoreSombra;
import com.simbaproduz.gore.runtime.GoreTextura;
import com.simbaproduz.gore.runtime.GoreTroca;
import com.simbaproduz.gore.runtime.GoreVerdade;
import com.simbaproduz.gore.runtime.GoreVigia;
import com.simbaproduz.gore.runtime.GoreVisual;
import com.simbaproduz.gore.runtime.GoreVivo;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.inventory.ItemContainer;
import zombie.iso.CorpseCount;
import zombie.iso.IsoChunk;
import zombie.iso.objects.IsoDeadBody;
import zombie.FliesSound;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.iso.IsoCamera;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreEncaixe {
    static final int QUADROS_PARA_CONFERIR = 600;
    static final String[] NOMES = {"esqueleto", "compartilhado", "soltura", "tocar", "atualizar", "modelo", "vinculo", "malha", "poseDoCadaver", "carro",
        "postura", "cadaver", "morte", "passo", "movimento", "golpe", "consequencias", "desenho", "texturas", "sangueDoCorpo", "manchaNova",
        "sangue", "furo", "reset", "boneco", "reacaoFisica", "reacao", "pedacinhos", "sangueDaRede", "chao", "arteDoChao", "tiles",
        "sombrasDoMundo", "manchaCarregada", "chapeu", "reciclado", "vestida", "golpeNoZumbi", "evento", "roupa", "roupaNomeada", "atualizacao",
        "remocao", "pacote", "sincronia", "envio", "golpeDaRede", "atacante", "senha", "morteDaRede", "carroDaRede", "cadaverDoCliente",
        "morteNaRede", "inventario", "morreu", "indice", "colo", "item", "arrasto", "sombraDoCadaver", "sombra", "desenhoDoCadaver", "carta",
        "rastejo", "falsoMorto", "reanimar", "apodrece", "recipiente", "noMundo", "cheiro", "corpoHumano", "rumo", "noVivo", "sorteio",
        "trecho", "poseDaFaixa", "lerp", "raiz", "faixa", "compactar", "chave", "soma", "fimDoAtaque", "sangueDoGolpe", "chegada",
        "zumbiDaRede", "zumbiCriado", "mapaDeZumbis", "objetoDaRede", "shader", "uniformes", "teto", "criador", "texturaDoCorpo",
        "calculo", "composta", "pintura", "decalque", "sprite", "salvar", "decalqueSalvo", "carregar", "sobreOModelo", "limpeza",
        "porta", "portaSincronizada", "roupaDoPersonagem", "roupaDoAnimado", "unidadeDoShader", "programaDoShader",
        "logDoShader", "preparo", "falhas"};
    static final int[] EXIGIDOS_CLIENTE = {ponto("esqueleto"), ponto("tocar"), ponto("atualizar"), ponto("poseDaFaixa"), ponto("desenho"),
        ponto("texturas"), ponto("uniformes"), ponto("criador"), ponto("pintura"), ponto("tiles"), ponto("sombrasDoMundo"), ponto("faixa"),
        ponto("texturaDoCorpo")};
    static final int[] EXIGIDOS_SERVIDOR = {ponto("cadaver"), ponto("morte")};
    static final int M_COMPARTILHADO = 0;
    static final int M_MALHA = 1;
    static final int M_CARRO = 2;
    static final int M_MOVIMENTO = 3;
    static final int M_GOLPE = 4;
    static final int M_SANGUE = 5;
    static final int M_TILES = 6;
    static final int M_INVENTARIO = 7;
    static final int M_MORREU = 8;
    static final int M_CLIENTE = 9;
    static final int M_SOMBRA = 10;
    static final int M_CADAVER = 11;
    static final int M_APODRECE = 12;
    static final int M_MUNDO = 13;
    static final int M_NO_VIVO = 14;
    static final int M_POSE = 15;
    static final int M_ATLAS = 16;
    static final int M_PARSE = 17;
    static final int M_GOLPE_ZUMBI = 18;
    static final int M_ROUPA = 19;
    static final int M_ATUALIZACAO = 20;
    static final int M_PACOTE = 21;
    static final int M_TEXTURA = 22;
    static final int M_DECALQUE = 23;
    static final int M_TETO = 24;
    static final int MARCAS = 25;
    static final int SANGUE_COM_DONO = 1;
    static final int SANGUE_SEM_DONO = 2;
    static final int SANGUE_DA_REACAO = 3;

    private static final long[] CONTAS = new long[NOMES.length];
    private static final AtomicInteger[] ABERTAS = new AtomicInteger[MARCAS];
    private static final ThreadLocal<Marca[]> MARCAS_DA_THREAD = ThreadLocal.withInitial(GoreEncaixe::novasMarcas);
    private static final AtomicInteger AVISOS = new AtomicInteger();
    private static volatile boolean pronto;
    private static volatile boolean cliente = true;
    private static volatile Field personagemDaRede;
    private static volatile Field quadradoDoAdiado;
    private static volatile Field alvoDoCarro;
    private static volatile Field idDoPersonagem;
    private static volatile Field origemDoNo;
    private static volatile Field camadaDoNo;
    private static volatile Field texturaDoPersonagem;
    private static volatile Field texturaDaRoupa;
    private static volatile Field naoProntas;
    private static volatile Field pintado;
    private static volatile Field clipesDoEsqueleto;
    private static volatile Field jogadorDoAnimado;
    private static volatile MethodHandle somarNaChave;
    private static int quadroInicial = -1;
    private static boolean pendente = true;
    private static volatile String conferencia = "esperando";

    static {
        for (int i = 0; i < MARCAS; i++) {
            ABERTAS[i] = new AtomicInteger();
        }
    }

    private GoreEncaixe() {
    }

    static int ponto(String nome) {
        for (int i = 0; i < NOMES.length; i++) {
            if (NOMES[i].equals(nome)) {
                return i;
            }
        }
        throw new IllegalArgumentException(nome);
    }

    private static Marca[] novasMarcas() {
        Marca[] m = new Marca[MARCAS];
        for (int i = 0; i < MARCAS; i++) {
            m[i] = new Marca();
        }
        return m;
    }

    static void lado(boolean ladoCliente) {
        cliente = ladoCliente;
    }

    static boolean cliente() {
        return cliente;
    }

    static void pronto() {
        pronto = true;
    }

    static void campos(Field rede, Field adiado, Field carro, Field personagem, Field origem, Field camada, Field doPersonagem, Field daRoupa,
            Field faltam, Field desenhado, Field clipes, Field animado, MethodHandle soma) {
        personagemDaRede = rede;
        quadradoDoAdiado = adiado;
        alvoDoCarro = carro;
        idDoPersonagem = personagem;
        origemDoNo = origem;
        camadaDoNo = camada;
        texturaDoPersonagem = doPersonagem;
        texturaDaRoupa = daRoupa;
        naoProntas = faltam;
        pintado = desenhado;
        clipesDoEsqueleto = clipes;
        jogadorDoAnimado = animado;
        somarNaChave = soma;
    }

    private static void contar(int ponto) {
        CONTAS[ponto]++;
    }

    private static Marca abrir(int qual) {
        Marca m = MARCAS_DA_THREAD.get()[qual];
        if (m.profundidade++ == 0) {
            ABERTAS[qual].incrementAndGet();
            m.a = null;
            m.b = null;
            m.c = null;
            m.f = 0.0f;
            m.i = 0;
            m.j = 0;
            m.feito = false;
            return m;
        }
        return null;
    }

    private static void fechar(int qual) {
        Marca m = MARCAS_DA_THREAD.get()[qual];
        if (m.profundidade <= 0) {
            return;
        }
        if (--m.profundidade == 0) {
            ABERTAS[qual].decrementAndGet();
            m.a = null;
            m.b = null;
            m.c = null;
        }
    }

    private static Marca aberta(int qual) {
        if (ABERTAS[qual].get() == 0) {
            return null;
        }
        Marca m = MARCAS_DA_THREAD.get()[qual];
        return m.profundidade > 0 ? m : null;
    }

    private static void falhar(String ponto, Throwable erro) {
        contar(NOMES.length - 1);
        if (AVISOS.incrementAndGet() <= 8) {
            GoreEntrada.avisar("point " + ponto + " skipped: " + erro);
        }
    }

    private static Object ler(Field f, Object dono) {
        try {
            return f == null || dono == null ? null : f.get(dono);
        } catch (IllegalAccessException erro) {
            return null;
        }
    }

    public static void esqueleto(Object jogador) {
        contar(0);
        AnimationPlayer p = (AnimationPlayer) jogador;
        GoreImpacto.somar(p);
        GoreMedirPose.amostrar(p);
        GorePendurado.somar(p);
        GoreCorte.esconder(p);
    }

    public static void compartilhadoEntra(Object jogador) {
        contar(1);
        Marca m = abrir(M_COMPARTILHADO);
        if (m != null) {
            m.a = jogador;
        }
    }

    public static void compartilhadoSai() {
        fechar(M_COMPARTILHADO);
    }

    public static void peleRefeita(Object jogador) {
        Marca m = aberta(M_COMPARTILHADO);
        if (m == null || m.feito || m.a != jogador) {
            return;
        }
        m.feito = true;
        AnimationPlayer p = (AnimationPlayer) jogador;
        GoreImpacto.somar(p);
        GoreMedirPose.amostrar(p);
        GorePendurado.somar(p);
        GoreCorte.esconder(p);
    }

    public static void soltura(Object jogador) {
        contar(2);
        GoreCorpo.soltar((AnimationPlayer) jogador);
    }

    public static void tocou(Object faixa, Object jogador, Object camada) {
        contar(3);
        GoreEsperaMorte.iniciar(faixa, jogador, camada);
    }

    public static void atualizar(Object jogador) {
        contar(4);
        GoreEsperaMorte.antesDeAtualizar(jogador);
    }

    public static void modeloEntra(Object modelo) {
        contar(5);
        GoreCorpo.entrar(modelo);
    }

    public static void modeloSai(Object modelo) {
        GoreCorpo.sair(modelo);
    }

    public static Object jogadorDoModelo(Object modelo) {
        return ler(jogadorDoAnimado, modelo);
    }

    public static void vinculo(Object modelo, Object antes, Object agora) {
        if (agora != antes || !GoreCorpo.vinculado(modelo, agora)) {
            contar(6);
            GoreCorpo.vincular(modelo, (AnimationPlayer) agora);
        }
    }

    public static void desenhoAnimadoEntra(Object modelo, Object dados) {
        Marca m = abrir(M_MALHA);
        if (m != null) {
            m.a = modelo;
            m.b = dados;
        }
    }

    public static void desenhoAnimadoSai() {
        fechar(M_MALHA);
    }

    public static void malha(Object malha, Object shader) {
        Marca m = aberta(M_MALHA);
        if (m != null) {
            contar(7);
            GoreCorteLivre.uniformesDoModelo(m.a, m.b);
        }
        GoreCorteLivre.avesso(malha, shader);
    }

    public static boolean poseDoCadaver(Object personagem, boolean doJogo) {
        if (!GameClient.client || doJogo || GoreQueda.bloqueiaPose(personagem) || GameServer.server) {
            return doJogo;
        }
        contar(8);
        IsoGameCharacter p = (IsoGameCharacter) personagem;
        if (p.isSceneCulled() || !p.hasActiveModel()) {
            return false;
        }
        AnimationPlayer animador = p.getAnimationPlayer();
        if (animador == null) {
            return false;
        }
        return p.isRagdollSimulationActive() || !animador.isBoneTransformsNeedFirstFrame();
    }

    public static void carroEntra(Object personagem, Object veiculo, float velocidade) {
        contar(9);
        GoreGolpe.carro(personagem, veiculo);
        Marca m = abrir(M_CARRO);
        if (m != null) {
            m.a = personagem;
            m.b = veiculo;
            m.f = velocidade;
        }
    }

    public static void carroSai() {
        fechar(M_CARRO);
    }

    public static void posturaEntra(Object personagem) {
        Marca m = aberta(M_CARRO);
        if (m == null || m.a != personagem) {
            return;
        }
        if (m.j++ == 0) {
            contar(10);
            GoreAtropelo.antesDaPostura(personagem);
        }
    }

    public static void posturaSai(Object personagem, Throwable erro) {
        Marca m = aberta(M_CARRO);
        if (m == null || m.a != personagem || m.j <= 0) {
            return;
        }
        if (--m.j == 0 && erro == null) {
            GoreAtropelo.depoisDaPostura(personagem, m.b, m.f);
        }
    }

    public static void cadaverEntra(Object personagem) {
        contar(11);
        GoreQueda.antesDoCadaver(personagem);
    }

    public static void cadaverSai(Object personagem, Object corpo) {
        GoreCorte.cadaverNasceu(personagem, corpo);
    }

    public static boolean morte(Object personagem) {
        contar(12);
        if (GoreAtropelo.adiarMorte(personagem)) {
            return true;
        }
        GoreCorte.antesDaMorte(personagem);
        return false;
    }

    public static void passo(Object personagem) {
        contar(13);
        GorePegada.passo(personagem);
    }

    public static void movimentoEntra(Object personagem) {
        Marca m = abrir(M_MOVIMENTO);
        if (m != null) {
            m.a = personagem;
        }
    }

    public static void movimentoSai() {
        fechar(M_MOVIMENTO);
    }

    public static boolean redeLigada(Object personagem, boolean doJogo) {
        Marca m = aberta(M_MOVIMENTO);
        if (m == null || m.a != personagem) {
            return doJogo;
        }
        contar(14);
        return GoreQueda.deslizaNaRede(doJogo, personagem);
    }

    public static void golpeEntra(Object alvo, Object[] argumentos) {
        contar(15);
        if (argumentos == null || argumentos.length != 6) {
            return;
        }
        Marca m = abrir(M_GOLPE);
        if (m != null) {
            m.a = alvo;
            m.b = argumentos[0];
            m.c = argumentos[1];
            m.i = Boolean.TRUE.equals(argumentos[3]) ? 1 : 0;
        }
    }

    public static void golpeSai(Object alvo, Object[] argumentos, Throwable erro) {
        if (argumentos == null) {
            return;
        }
        if (argumentos.length == 6) {
            fechar(M_GOLPE);
        } else if (argumentos.length == 5 && erro == null) {
            GoreCorte.depoisDoGolpeSolo(alvo);
        }
    }

    public static float consequenciasEntra(Object alvo, Object arma, Object atacante, boolean ignorado, float dano, boolean remoto) {
        Marca m = aberta(M_GOLPE);
        if (m == null || m.a != alvo || m.j++ != 0) {
            return dano;
        }
        contar(16);
        GoreCorte.golpeSolo(alvo, arma, atacante, dano, ignorado);
        return GoreMeioVivo.aplicado(alvo, arma, atacante, ignorado, dano, remoto);
    }

    public static void consequenciasSai(Object alvo) {
        Marca m = aberta(M_GOLPE);
        if (m != null && m.a == alvo && m.j > 0) {
            m.j--;
        }
    }

    public static void desenho(Object personagem) {
        contar(17);
        GoreDesenho.chamado(personagem);
    }

    public static void texturas(Object personagem) {
        contar(18);
        GoreDesenho.modelo(personagem);
    }

    public static void sangueEntra(int tipo, Object dono, int ponto) {
        contar(ponto);
        Marca m = abrir(M_SANGUE);
        if (m != null) {
            m.i = tipo;
            m.a = dono;
        }
    }

    public static void sangueSai() {
        fechar(M_SANGUE);
    }

    public static boolean manchaNova(Object pedaco, float x, float y, float z, int tipo) {
        Marca m = aberta(M_SANGUE);
        if (m == null || m.feito) {
            return false;
        }
        contar(20);
        m.feito = true;
        try {
            if (m.i == SANGUE_COM_DONO) {
                GoreCorChao.sangueDoPersonagem((IsoChunk) pedaco, x, y, z, tipo, m.a);
            } else {
                GoreCorChao.sangueDeZumbi((IsoChunk) pedaco, x, y, z, tipo);
            }
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static boolean sangueNoCorpo(Object personagem, Object parte, boolean arranhao, boolean mordida, boolean todas) {
        contar(21);
        Marca m = aberta(M_SANGUE);
        if (m != null && !m.feito && m.i == SANGUE_DA_REACAO && m.a == personagem) {
            m.feito = true;
            try {
                GoreVerdade.sangueDaReacao(personagem, parte, arranhao, mordida, todas);
            } finally {
                m.feito = false;
            }
            return true;
        }
        return GoreVerdade.semSangueLocal(personagem);
    }

    public static boolean furo(Object personagem) {
        contar(22);
        return GoreVerdade.semFuroLocal(personagem);
    }

    public static boolean reset(Object personagem) {
        contar(23);
        Marca m = aberta(M_INVENTARIO);
        if (m != null && !m.feito && m.a == personagem) {
            m.feito = true;
            try {
                GoreVisual.resetDaMorte(personagem);
            } finally {
                m.feito = false;
            }
            return true;
        }
        GoreReguas.reset(personagem);
        return false;
    }

    public static boolean semFisica(int ponto) {
        contar(ponto);
        return GoreFisica.desligaAFisicaDoJogo();
    }

    public static void chaoEntra(Object celula, Object pedaco, int andar, int x0, int y0, int x1, int y1) {
        contar(29);
        GoreNatural.chaoEntra(celula, pedaco, andar, x0, y0, x1, y1);
    }

    public static void chaoSai(Object pedaco, int andar, int x0, int y0, int x1, int y1, Throwable erro) {
        GoreNatural.chaoSai(erro == null);
        if (erro == null) {
            GoreVigia.sangueSaiu(pedaco, andar, x0, y0, x1, y1);
        }
    }

    public static boolean arteDoChao(Object sprite, float x, float y, float z, Object tinta) {
        boolean feito = GoreNatural.manchaDoChao(sprite, x, y, z, tinta);
        if (feito) {
            contar(30);
        }
        return feito;
    }

    public static void tilesEntra() {
        contar(31);
        abrir(M_TILES);
    }

    public static void tilesSai() {
        fechar(M_TILES);
    }

    public static void sombrasDoMundo() {
        contar(32);
        if (aberta(M_TILES) != null) {
            GoreGotas.noMundo();
        }
    }

    public static void manchaCarregada() {
        contar(33);
    }

    public static boolean chapeu(Object chapeu) {
        contar(34);
        return GoreChapeu.noAr(chapeu);
    }

    public static void reciclado(Object zumbi) {
        contar(35);
        GoreIdentidade.reciclado(zumbi);
    }

    public static void vestindo(Object zumbi) {
        GoreVivo.vestindo(zumbi);
    }

    public static void vestida(Object zumbi) {
        contar(36);
        GoreVivo.vestido(zumbi);
        GoreChegada.vestido(zumbi);
    }

    public static void golpeNoZumbiEntra(Object zumbi) {
        contar(37);
        Marca m = abrir(M_GOLPE_ZUMBI);
        if (m != null) {
            m.a = zumbi;
        }
    }

    public static void golpeNoZumbiSai() {
        fechar(M_GOLPE_ZUMBI);
    }

    public static boolean evento(String nome, Object a, Object b, Object c, Object d) {
        Marca m = aberta(M_GOLPE_ZUMBI);
        if (m == null || m.feito || !"OnHitZombie".equals(nome)) {
            return false;
        }
        contar(38);
        m.feito = true;
        try {
            GoreVerdade.golpeDoZumbi(nome, a, b, c, d);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static void roupaEntra(Object zumbi) {
        contar(39);
        Marca m = abrir(M_ROUPA);
        if (m != null) {
            m.a = zumbi;
        }
    }

    public static void roupaSai() {
        fechar(M_ROUPA);
    }

    public static boolean roupaNomeada(Object zumbi, String nome) {
        Marca m = aberta(M_ROUPA);
        if (m == null || m.feito || m.a != zumbi) {
            return false;
        }
        contar(40);
        m.feito = true;
        try {
            GoreChegada.vestirPendente(zumbi, nome);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static void atualizacaoEntra(Object zumbi, short ultima) {
        contar(41);
        Marca m = abrir(M_ATUALIZACAO);
        if (m != null) {
            m.a = zumbi;
            m.i = ultima;
        }
    }

    public static void atualizacaoSai() {
        fechar(M_ATUALIZACAO);
    }

    public static boolean remocao(Object zumbi) {
        Marca m = aberta(M_ATUALIZACAO);
        if (m == null || m.a != zumbi || !(zumbi instanceof IsoZombie z) || z.lastRemoteUpdate == (short) m.i) {
            return false;
        }
        contar(42);
        return GoreLimpeza.manter(z);
    }

    public static void pacoteEntra(Object conexao) {
        contar(43);
        Marca m = abrir(M_PACOTE);
        if (m != null) {
            m.a = conexao;
        }
    }

    public static void pacoteSai() {
        fechar(M_PACOTE);
    }

    public static boolean sincronia(Object pacote, Object escritor) {
        Marca m = aberta(M_PACOTE);
        if (m == null || m.feito) {
            return false;
        }
        contar(44);
        m.feito = true;
        try {
            GoreChegada.escrever(pacote, escritor, m.a);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static boolean envio(Object tipo, Object conexao) {
        Marca m = aberta(M_PACOTE);
        if (m == null || m.feito) {
            return false;
        }
        contar(45);
        m.feito = true;
        try {
            GoreChegada.enviar(tipo, conexao);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static void golpeDaRedeEntra(Object pacote) {
        contar(46);
        GoreCorte.antesDoGolpe(pacote);
    }

    public static void golpeDaRedeSai(Object pacote) {
        GoreGolpe.golpeDaRede(pacote);
    }

    public static void atacante(Object pacote) {
        contar(47);
        GoreGolpe.doPacote(pacote);
    }

    public static void senha(Object pacote) {
        contar(48);
        GoreHits.depoisDeLer(pacote);
    }

    public static void morteDaRede(Object pacote) {
        contar(49);
        Object id = ler(idDoPersonagem, pacote);
        GoreGolpe.morteDaRede(id instanceof zombie.network.fields.character.CharacterID c ? c.getCharacter() : null);
    }

    public static void carroDaRedeEntra(Object pacote) {
        contar(50);
        GoreCorte.carroDaRede(pacote, zumbiDoCarro(pacote));
    }

    public static void carroDaRedeSai(Object pacote) {
        GoreAtropelo.doServidor(pacote, zumbiDoCarro(pacote));
    }

    private static Object zumbiDoCarro(Object pacote) {
        Object alvo = ler(alvoDoCarro, pacote);
        return alvo instanceof zombie.network.fields.hit.Zombie z ? z.getZombie() : null;
    }

    public static void clienteEntra() {
        contar(51);
        abrir(M_CLIENTE);
    }

    public static void clienteSai() {
        fechar(M_CLIENTE);
    }

    public static void morteNaRede(Object personagem, Object corpo) {
        if (aberta(M_CLIENTE) == null) {
            return;
        }
        contar(52);
        GoreCadaver.cadaverDoCliente(corpo, personagem);
    }

    public static void inventarioEntra(Object pacote) {
        contar(53);
        Marca m = abrir(M_INVENTARIO);
        if (m != null) {
            Object id = ler(idDoPersonagem, pacote);
            m.a = id instanceof zombie.network.fields.character.CharacterID c ? c.getCharacter() : null;
        }
    }

    public static void inventarioSai(Object pacote, Throwable erro) {
        fechar(M_INVENTARIO);
        if (erro == null) {
            Object id = ler(idDoPersonagem, pacote);
            GoreVerdade.inventarioDaMorte(id instanceof zombie.network.fields.character.CharacterID c ? c.getCharacter() : null);
        }
    }

    public static boolean morreuSegura(Object rede) {
        contar(54);
        return GoreTroca.segurar(ler(personagemDaRede, rede));
    }

    public static void morreuEntra(Object rede) {
        Marca m = abrir(M_MORREU);
        if (m != null) {
            m.a = rede;
            m.b = ler(personagemDaRede, rede);
        }
    }

    public static void morreuSai() {
        fechar(M_MORREU);
    }

    public static boolean indice(Object adiado, boolean doJogo) {
        Marca m = aberta(M_MORREU);
        if (m == null) {
            return doJogo;
        }
        contar(55);
        return GoreEvento.indiceDoCadaver(doJogo, ler(quadradoDoAdiado, adiado), m.b);
    }

    public static void colo(Object corpo, Object zumbi) {
        contar(56);
        GoreCorte.colo(zumbi, corpo);
    }

    public static String item(Object corpo, String doJogo) {
        contar(57);
        return GoreParte.tipoDoItem(doJogo, corpo);
    }

    public static boolean arrasto(Object corpo, Object quem, float efeito) {
        contar(58);
        if (quem == null || efeito < 0.5f || !(corpo instanceof IsoDeadBody cadaver)) {
            return false;
        }
        boolean pode = cadaver.canBeGrappled();
        if (!pode || GoreParte.podeArrastar(true, cadaver)) {
            return false;
        }
        ((zombie.core.skinnedmodel.IGrappleable) quem).RejectGrapple(cadaver);
        return true;
    }

    public static boolean sombraEntra(Object corpo) {
        contar(59);
        Marca m = abrir(M_SOMBRA);
        if (m != null) {
            m.a = corpo;
            m.c = GoreNatural.sombraDoPedaco(corpo);
        }
        return GoreCorteVisivel.esconderSombra(corpo) || GoreSombra.esperando(corpo);
    }

    public static void sombraSai() {
        fechar(M_SOMBRA);
    }

    public static float[] sombra() {
        Marca m = aberta(M_SOMBRA);
        if (m == null || !(m.c instanceof float[] s)) {
            return null;
        }
        contar(60);
        return s;
    }

    public static boolean cadaverDesenhoEntra(Object corpo) {
        contar(61);
        GoreDesenho.chamado(corpo);
        Marca m = abrir(M_CADAVER);
        if (m != null) {
            m.a = corpo;
        }
        return GoreCorteVisivel.esconderPedaco(corpo);
    }

    public static void cadaverDesenhoSai() {
        fechar(M_CADAVER);
    }

    public static boolean carta(Object carta, float ox, float oy, float oz, float x, float y, float r, float g, float b, float a) {
        Marca m = aberta(M_CADAVER);
        if (m == null || m.feito) {
            return false;
        }
        contar(62);
        GoreDesenho.desenhado(m.a);
        m.feito = true;
        try {
            GoreDesenho.desenharTronco((DeadBodyAtlas.BodyTexture) carta, ox, oy, oz, x, y, r, g, b, a, (IsoDeadBody) m.a);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static void rastejo(Object corpo) {
        contar(63);
        GoreRastejo.noCorpo(corpo);
    }

    public static boolean falsoMorto(Object corpo, boolean pedido) {
        contar(64);
        return GoreSemSaque.falsoMorto(pedido, corpo);
    }

    public static float reanimar(Object corpo, float horas) {
        contar(65);
        return GoreSemSaque.reanimar(horas, corpo);
    }

    public static void carregou(Object corpo) {
        GoreSemSaque.carregou(corpo);
        GoreRastejo.noCorpo(corpo);
    }

    public static void apodreceEntra(Object corpo) {
        contar(66);
        Marca m = abrir(M_APODRECE);
        if (m != null) {
            m.a = corpo;
        }
    }

    public static void apodreceSai() {
        fechar(M_APODRECE);
    }

    public static ItemContainer recipiente(Object objeto, ItemContainer doJogo) {
        if (doJogo != null) {
            return doJogo;
        }
        Marca m = aberta(M_APODRECE);
        if (m == null || m.a != objeto) {
            return null;
        }
        contar(67);
        return new ItemContainer();
    }

    public static void mundoEntra(Object corpo) {
        contar(68);
        Marca m = abrir(M_MUNDO);
        if (m != null) {
            m.a = corpo;
        }
    }

    public static void mundoSai() {
        fechar(M_MUNDO);
    }

    public static void foraDoMundoEntra(Object corpo) {
        mundoEntra(corpo);
        Marca m = aberta(M_MUNDO);
        if (m != null && m.a == corpo) {
            m.b = GorePedaco.copiarPose(corpo);
        }
    }

    public static void foraDoMundoSai(Object corpo) {
        Marca m = aberta(M_MUNDO);
        Object pose = m != null && m.a == corpo ? m.b : null;
        mundoSai();
        GorePedaco.devolverPose(corpo, pose);
    }

    public static boolean cheiro(Object quem, int x, int y, int z, boolean somar) {
        Marca m = aberta(M_MUNDO);
        if (m == null || m.feito) {
            return false;
        }
        contar(69);
        m.feito = true;
        try {
            if (quem instanceof CorpseCount contagem) {
                if (somar) {
                    GoreSemSaque.somarCorpo(contagem, x, y, z, m.a);
                } else {
                    GoreSemSaque.tirarCorpo(contagem, x, y, z, m.a);
                }
            } else if (quem instanceof FliesSound moscas) {
                if (somar) {
                    GoreSemSaque.somarMoscas(moscas, x, y, z, m.a);
                } else {
                    GoreSemSaque.tirarMoscas(moscas, x, y, z, m.a);
                }
            } else {
                return false;
            }
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static boolean corpoHumano(Object item, boolean doJogo) {
        contar(70);
        return GoreParte.humana(doJogo, item);
    }

    public static float rumo(Object quem, float doJogo) {
        contar(71);
        return GoreParte.pontaDoArrasto(doJogo, quem);
    }

    public static void noVivoEntra(Object no) {
        contar(72);
        Marca m = abrir(M_NO_VIVO);
        if (m != null) {
            m.a = ler(origemDoNo, no);
            m.b = ler(camadaDoNo, no);
        }
    }

    public static void noVivoSai() {
        fechar(M_NO_VIVO);
    }

    public static String sorteio(Object no, String doJogo) {
        Marca m = aberta(M_NO_VIVO);
        if (m == null || m.feito || m.a != no) {
            return doJogo;
        }
        contar(73);
        m.feito = true;
        return GoreQuedas.clipeNoNo(doJogo, m.a, m.b);
    }

    public static int trecho(Object faixa, int osso) {
        contar(74);
        return GoreNatural.ossoPar((AnimationTrack) faixa, osso);
    }

    public static void poseEntra(Object faixa, int osso) {
        contar(75);
        AnimationTrack t = (AnimationTrack) faixa;
        if (!GoreNatural.clipeDoGore(t.currentClip)) {
            return;
        }
        Marca m = abrir(M_POSE);
        if (m != null) {
            m.a = faixa;
            m.i = osso;
        }
    }

    public static void poseSai(Object faixa) {
        Marca m = aberta(M_POSE);
        if (m != null && m.a == faixa) {
            fechar(M_POSE);
        }
    }

    public static void lerp(Object p, Object q, Object s) {
        Marca m = aberta(M_POSE);
        if (m == null || m.feito) {
            return;
        }
        contar(76);
        m.feito = true;
        GoreNatural.amostrar((AnimationTrack) m.a, m.i, p, q, s);
    }

    public static Keyframe raiz(Object faixa, Keyframe chave, int osso, float tempo) {
        contar(77);
        return GoreNatural.raiz((AnimationTrack) faixa, chave, osso, tempo);
    }

    public static void faixa(Object faixa) {
        contar(78);
        GorePorte.naFaixa(faixa);
    }

    @SuppressWarnings("unchecked")
    public static void compactar(Object esqueleto, Object animacao) {
        contar(79);
        if (!(animacao instanceof jassimp.AiAnimation a) || clipesDoEsqueleto == null) {
            return;
        }
        String nome = a.getName();
        int p = nome.indexOf('|');
        if (p > -1) {
            nome = nome.substring(p + 1);
        }
        nome = nome.trim();
        Object mapa = ler(clipesDoEsqueleto, esqueleto);
        if (mapa instanceof Map<?, ?> clipes && clipes.get(nome) instanceof AnimationClip clipe) {
            AnimationClip compacto = GoreCompacto.compactar(clipe);
            if (compacto != clipe) {
                ((Map<String, AnimationClip>) clipes).put(nome, compacto);
            }
        }
    }

    public static void chaveEntra(Object parametros) {
        contar(80);
        Marca m = abrir(M_ATLAS);
        if (m != null) {
            m.a = parametros;
        }
    }

    public static void chaveSai() {
        fechar(M_ATLAS);
    }

    public static void soma(Object somador) {
        Marca m = aberta(M_ATLAS);
        if (m == null || !(m.a instanceof DeadBodyAtlas.BodyParams p) || somarNaChave == null) {
            return;
        }
        contar(81);
        try {
            somarNaChave.invoke(somador, GoreAtlas.assinatura(p.baseVisual, p.grappleable));
        } catch (Throwable erro) {
            falhar("soma", erro);
        }
    }

    public static void fimDoAtaque(Object atacante) {
        contar(82);
        GoreCorte.fimDoAtaque(atacante);
    }

    public static boolean sangueDoGolpe(Object alvo) {
        contar(83);
        return GoreVerdade.semSangueDoGolpe(alvo);
    }

    public static void chegada(Object leitor) {
        contar(84);
        GoreChegada.daRede(leitor);
    }

    public static void parseEntra() {
        contar(85);
        abrir(M_PARSE);
    }

    public static void parseSai() {
        fechar(M_PARSE);
    }

    public static void zumbiCriado(Object zumbi) {
        Marca m = aberta(M_PARSE);
        if (m != null) {
            contar(86);
            m.a = zumbi;
        }
    }

    public static void mapaDeZumbis(Object valor) {
        if (aberta(M_PARSE) != null) {
            contar(87);
            GoreChegada.criado(valor);
        }
    }

    public static void objetoDaRede(Object id, Object objeto) {
        Marca m = aberta(M_PARSE);
        if (m == null || !(m.a instanceof IsoZombie z) || !(objeto instanceof IsoDeadBody)) {
            return;
        }
        if (z.getNetworkCharacterAI() instanceof zombie.characters.NetworkZombieAI ia && ia.reanimatedBodyId == id) {
            contar(88);
            GoreCorte.colo(z, objeto);
        }
    }

    public static String shader(String codigo, String arquivo, Object unidade) {
        contar(89);
        if (GoreCorteVisivel.semOGoreNoPrograma(unidade)) {
            return codigo;
        }
        String novo = GoreCorteLivre.shader(codigo, arquivo);
        if (novo != codigo) {
            GoreCorteVisivel.unidadeInjetada(unidade);
        }
        return novo;
    }

    public static void uniformes(Object efeito, Object fatia, Object dados) {
        contar(90);
        GoreCorteLivre.uniformes(efeito, fatia, dados);
    }

    public static boolean teto(Object shader, Object zonas, Object extras) {
        Marca m = MARCAS_DA_THREAD.get()[M_TETO];
        if (m.feito || !(zonas instanceof float[] a) || !(extras instanceof float[] b)) {
            return false;
        }
        contar(91);
        float[][] novas = GorePneu.teto(shader, a, b);
        if (novas == null || novas.length < 2 || novas[0] == a && novas[1] == b) {
            return false;
        }
        m.feito = true;
        try {
            ((zombie.core.skinnedmodel.shader.Shader) shader).setMatrixBlood1(novas[0], novas[1]);
        } finally {
            m.feito = false;
        }
        return true;
    }

    public static void criador(Object criador, Object visual, Object instancia) {
        contar(92);
        GoreTextura.iniciou(criador, visual, instancia, ler(naoProntas, criador));
    }

    public static void texturaEntra(Object criador, boolean doPersonagem) {
        contar(93);
        Marca m = abrir(M_TEXTURA);
        if (m != null) {
            m.a = criador;
            m.b = ler(doPersonagem ? texturaDoPersonagem : texturaDaRoupa, criador);
        }
    }

    public static void texturaSai() {
        fechar(M_TEXTURA);
    }

    public static void calculo(Object textura) {
        Marca m = aberta(M_TEXTURA);
        if (m == null || m.feito || m.b != textura) {
            return;
        }
        contar(94);
        m.feito = true;
        GoreTextura.ampliar(m.a, textura);
    }

    public static Object calculoEntra(Object textura) {
        calculo(textura);
        return GoreDevolucao.antes(textura);
    }

    public static void calculoSai(Object textura, Object antiga) {
        GoreDevolucao.depois(textura, antiga);
    }

    public static boolean composta(Object criador, Object item, boolean doJogo) {
        contar(95);
        return GoreTextura.simples(criador, item, doJogo);
    }

    public static boolean pinturaEntra(Object criador) {
        Object v = ler(pintado, criador);
        return v instanceof Boolean b && b;
    }

    public static void pinturaSai(Object criador, boolean antes) {
        contar(96);
        Object v = ler(pintado, criador);
        if (!antes && v instanceof Boolean b && b) {
            GoreTextura.pintar(criador);
        }
    }

    public static boolean decalqueEntra(Object mancha, Object objeto, Object luz) {
        contar(97);
        if (GoreCorObjeto.oculto(mancha, objeto)) {
            return true;
        }
        Marca m = abrir(M_DECALQUE);
        if (m != null) {
            m.a = mancha;
            m.b = objeto;
            m.c = luz;
        }
        return false;
    }

    public static void decalqueSai() {
        fechar(M_DECALQUE);
    }

    public static boolean sprite() {
        Marca m = aberta(M_DECALQUE);
        return m != null && !m.feito;
    }

    public static float spriteX(Object tinta, float x) {
        Marca m = aberta(M_DECALQUE);
        contar(98);
        m.feito = true;
        GoreCorObjeto.cor(m.a, m.b, tinta, m.c);
        return GoreCorObjeto.dx(m.a, m.b, x);
    }

    public static float spriteY(float y) {
        Marca m = aberta(M_DECALQUE);
        return m == null ? y : GoreCorObjeto.dy(m.a, m.b, y);
    }

    public static void salvarEntra(Object objeto) {
        contar(99);
        GoreNatural.salvarEntra(objeto);
    }

    public static void salvarSai(Object objeto, Object saida, Throwable erro) {
        GoreNatural.salvarSai(objeto, saida, erro == null);
    }

    public static boolean decalqueSalvo(Object decalque, Object saida) {
        boolean pular = GoreNatural.decalqueNoSave(decalque, saida);
        if (pular) {
            contar(100);
        }
        return pular;
    }

    public static void carregar(Object objeto) {
        contar(101);
        GoreObjetos.carregou(objeto);
    }

    public static void sobreOModelo(Object objeto, float x, float y, float z, Object luz) {
        contar(102);
        GoreCorObjeto.depoisDoModelo(objeto, x, y, z, luz);
    }

    public static void limpeza(Object quadrado, boolean soParede) {
        contar(103);
        GoreObjetos.limpou(quadrado, soParede);
    }

    public static void porta(Object porta, Object quem) {
        contar(104);
        GoreObjetos.mexeuNaPorta(porta, quem);
    }

    public static void portaSincronizada(Object porta) {
        contar(105);
        GoreObjetos.portaSincronizada(porta);
    }

    public static boolean roupaDoPersonagem(Object visual) {
        contar(106);
        return GoreCorteVisivel.esconderRoupa(visual);
    }

    public static boolean roupaDoAnimado(Object visual) {
        contar(107);
        return GoreCorteVisivel.esconderRoupa(visual);
    }

    public static void unidadeDoShader(Object unidade) {
        contar(108);
        GoreCorteVisivel.unidadeCompilada(unidade);
    }

    public static void programaDoShader(Object programa) {
        contar(109);
        GoreCorteVisivel.programaCompilado(programa);
    }

    public static void logDoShader(String log) {
        contar(110);
        GoreCorteVisivel.logDoPrograma(log);
    }

    public static boolean preparoEntra(Object trabalho) {
        contar(111);
        return GorePreparo.repetido(trabalho);
    }

    public static boolean preparoSai(Object trabalho, boolean jaPreparado, boolean doJogo) {
        if (doJogo && !jaPreparado) {
            GorePreparo.preparou(trabalho);
        }
        return doJogo || jaPreparado;
    }

    static synchronized String conferirAgindo() {
        if (!pendente || !pronto || !cliente) {
            return conferencia;
        }
        int quadro = IsoCamera.frameState.frameCount;
        if (quadroInicial < 0) {
            quadroInicial = quadro;
            return conferencia;
        }
        if (quadro - quadroInicial < QUADROS_PARA_CONFERIR) {
            return conferencia;
        }
        pendente = false;
        terminar(faltando(EXIGIDOS_CLIENTE), quadro - quadroInicial + " frames");
        return conferencia;
    }

    static synchronized String conferirServidor() {
        if (!pendente || !pronto || cliente || CONTAS[ponto("cadaver")] == 0L) {
            return conferencia;
        }
        pendente = false;
        terminar(faltando(EXIGIDOS_SERVIDOR), "the first zombie death");
        return conferencia;
    }

    private static StringBuilder faltando(int[] exigidos) {
        StringBuilder falta = new StringBuilder();
        for (int i : exigidos) {
            if (CONTAS[i] == 0L) {
                if (falta.length() > 0) {
                    falta.append(',');
                }
                falta.append(NOMES[i]);
            }
        }
        return falta;
    }

    private static void terminar(StringBuilder falta, String janela) {
        if (falta.length() == 0) {
            conferencia = "ok";
            GoreEntrada.avisar("ZombieBuddy: the @Patch points acted in " + janela + "; " + contas());
        } else {
            conferencia = "sem_efeito:" + falta;
            GoreEntrada.avisar("ZombieBuddy: @Patch points without effect in " + janela + " (" + falta + "); " + contas());
            GoreEntrada.recusar("encaixe_sem_efeito:" + falta);
        }
    }

    static String conferencia() {
        return conferencia;
    }

    static String contas() {
        StringBuilder s = new StringBuilder(1400);
        for (int i = 0; i < NOMES.length; i++) {
            if (i > 0) {
                s.append(' ');
            }
            s.append(NOMES[i]).append(':').append(CONTAS[i]);
        }
        return s.toString();
    }

    static boolean ligado() {
        return GoreChave.ligado();
    }

    static MethodHandle procurarSoma(Class<?> somador) throws ReflectiveOperationException {
        MethodHandles.Lookup acesso = MethodHandles.privateLookupIn(somador, MethodHandles.lookup());
        return acesso.findVirtual(somador, "update", MethodType.methodType(void.class, String.class));
    }

    private static final class Marca {
        int profundidade;
        Object a;
        Object b;
        Object c;
        float f;
        int i;
        int j;
        boolean feito;
    }
}
