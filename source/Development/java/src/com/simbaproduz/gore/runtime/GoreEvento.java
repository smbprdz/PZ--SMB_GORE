package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.characters.IsoZombie;
import zombie.core.physics.RagdollBodyPart;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreEvento {
    static final String COMANDO = "evento";
    static final int VERSAO = 1;
    static final long VALIDADE = 12000L;
    static final float MUNDO = 1.0e6f;
    private static final int LEMBRADOS = 512;
    private static final ThreadLocal<Aberto> ATUAL = new ThreadLocal<>();
    private static final AtomicLong SEQUENCIA = new AtomicLong();
    static final int TETO_POR_SEGUNDO_PADRAO = 60;
    private static final Object JANELA = new Object();
    private static volatile int tetoPorSegundo = TETO_POR_SEGUNDO_PADRAO;
    private static long janelaDesdeMs;
    private static int naJanela;
    private static volatile long tetoAlcancado;
    private static final Map<IsoZombie, Recebido> RECEBIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<Double> VISTOS = Collections.synchronizedSet(new LinkedHashSet<>());
    private static volatile long abertos;
    private static volatile long decapitacoesProprias;
    private static volatile long enviados;
    private static volatile long letais;
    private static volatile long aplicados;
    private static volatile long depoisDaMorte;
    private static volatile long repetidos;
    private static volatile long semZumbi;
    private static volatile long quedasDoEvento;
    private static volatile long quedasNaMorte;
    private static volatile long indicesAceitos;
    private static volatile long impactosDoEvento;
    private static volatile long derrubadasDoEvento;
    private static volatile long morteNoChaoSemQueda;
    private static volatile long eventosNoChao;
    private static volatile long mortesNaDerrubada;
    private static volatile long recebidasNaDerrubada;
    private static volatile long quedasNoSolo;
    static final String CAMPO_DA_DERRUBADA = "dd";
    private static final RagdollBodyPart[] PARTES = RagdollBodyPart.values();

    private GoreEvento() {
    }

    static final String CASA_DA_DECAPITACAO = "decapitado";

    static final class Aberto {
        final IsoZombie zumbi;
        final long id;
        final long semente;
        GoreGolpe.Golpe golpe;
        String faixa = "";
        String classe = "";
        GoreSequencia.Passo passo;
        boolean passoDoDono;
        GoreSequencia.Quadro quadroDoCliente;
        boolean quadroDoDono;
        GoreSequencia.Quadro quadroDoServidor;
        zombie.characters.IsoPlayer matador;
        boolean matadorDono;
        final KahluaTable partes = LuaManager.platform.newTable();
        int quantas;
        boolean enviado;
        boolean naDerrubada;
        Object[] estouro;
        float distancia = Float.NaN;
        float distanciaDoCliente = Float.NaN;
        float anguloDoCliente = Float.NaN;
        String arma = "";

        Aberto(IsoZombie zumbi, long id, long semente) {
            this.zumbi = zumbi;
            this.id = id;
            this.semente = semente;
        }
    }

    record Recebido(String queda, int clipe, long quando, boolean marcada, boolean apresentacaoEncerrada) {
    }

    static void tetoPorSegundo(int teto) {
        tetoPorSegundo = Math.max(1, teto);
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

    static String contagem() {
        return "eventos_teto=" + tetoAlcancado + " eventos_decapitacao_propria=" + decapitacoesProprias + " eventos_abertos=" + abertos + " eventos_enviados=" + enviados + " eventos_letais=" + letais
                + " eventos_aplicados=" + aplicados + " eventos_depois_da_morte=" + depoisDaMorte + " eventos_repetidos=" + repetidos + " eventos_sem_zumbi=" + semZumbi
                + " quedas_do_evento=" + quedasDoEvento + " quedas_na_morte=" + quedasNaMorte + " indices_aceitos=" + indicesAceitos
                + " impactos_do_evento=" + impactosDoEvento + " derrubadas_do_evento=" + derrubadasDoEvento
                + " morte_no_chao_sem_queda=" + morteNoChaoSemQueda + " cli_evento_no_chao=" + eventosNoChao + " morte_na_derrubada=" + mortesNaDerrubada
                + " cli_morte_na_derrubada=" + recebidasNaDerrubada + " quedas_no_solo=" + quedasNoSolo;
    }

    static long abrir(IsoZombie zumbi, long base) {
        fecharAberto();
        long id = SEQUENCIA.incrementAndGet();
        long semente = GoreSemente.misturar(id, GoreRede.chave(zumbi), base, 0x60E, VERSAO);
        ATUAL.set(new Aberto(zumbi, id, semente));
        abertos++;
        return semente;
    }

    static void definirGolpe(IsoZombie zumbi, GoreGolpe.Golpe golpe) {
        definirGolpe(zumbi, golpe, "", null, "");
    }

    static void definirGolpe(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, GoreSequencia.Passo passo, String classe) {
        definirGolpe(zumbi, golpe, faixa, passo, classe, false);
    }

    static void definirGolpe(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, GoreSequencia.Passo passo, String classe, boolean passoDoDono) {
        Aberto a = aberto(zumbi);
        if (a != null) {
            a.golpe = golpe;
            a.faixa = faixa == null ? "" : faixa;
            a.passo = passo;
            a.passoDoDono = passo != null && passoDoDono;
            a.classe = classe == null ? "" : classe;
        }
    }

    static void definirQuadros(IsoZombie zumbi, GoreSequencia.Quadro doCliente, boolean doDono, GoreSequencia.Quadro doServidor) {
        Aberto a = aberto(zumbi);
        if (a != null) {
            a.quadroDoCliente = doCliente;
            a.quadroDoDono = doDono;
            a.quadroDoServidor = doServidor;
        }
    }

    static void definirDistancia(IsoZombie zumbi, float distancia, String arma) {
        Aberto a = aberto(zumbi);
        if (a != null) {
            a.distancia = distancia;
            a.arma = arma == null ? "" : arma;
        }
    }

    static void definirMedidaDoCliente(IsoZombie zumbi, float distancia, float angulo) {
        Aberto a = aberto(zumbi);
        if (a != null) {
            a.distanciaDoCliente = distancia;
            a.anguloDoCliente = angulo;
        }
    }

    static void definirMatador(IsoZombie zumbi, Object atacante, boolean dono) {
        Aberto a = aberto(zumbi);
        if (a != null) {
            a.matador = atacante instanceof zombie.characters.IsoPlayer jogador ? jogador : null;
            a.matadorDono = a.matador != null && dono;
        }
    }

    static zombie.characters.IsoPlayer matadorDoAberto(IsoZombie zumbi) {
        Aberto a = aberto(zumbi);
        return a != null && a.matadorDono ? a.matador : null;
    }

    static boolean guardarEstouro(IsoZombie zumbi, Object[] tiro) {
        Aberto a = aberto(zumbi);
        if (a == null) {
            return false;
        }
        a.estouro = tiro;
        return true;
    }

    private static void resolverEstouro(Aberto a, boolean letal) {
        Object[] tiro = a.estouro;
        a.estouro = null;
        if (tiro != null) {
            GoreCorte.estourarNaMorte(a.zumbi, tiro, letal);
        }
    }

    static Aberto aberto(IsoZombie zumbi) {
        Aberto a = ATUAL.get();
        return a != null && a.zumbi == zumbi && !a.enviado ? a : null;
    }

    static boolean anotar(String comando, KahluaTable tabela) {
        Aberto a = ATUAL.get();
        if (a == null || a.enviado) {
            return false;
        }
        KahluaTable parte = LuaManager.platform.newTable();
        parte.rawset("c", comando);
        parte.rawset("t", tabela);
        a.quantas++;
        a.partes.rawset((double) a.quantas, parte);
        return true;
    }

    static boolean decapitado(String estado, int clipesDaCasa) {
        return clipesDaCasa > 0 && estado != null && !estado.isEmpty() && GoreVivo.temLetal(estado);
    }

    static void morte(IsoZombie zumbi) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            Aberto a = aberto(zumbi);
            if (a == null) {
                return;
            }
            resolverEstouro(a, true);
            GoreQuedas.Clipe daDerrubada = quedaDaDerrubada(GoreDerruba.casaEmCurso(zumbi), GoreQuedas.clipeMarcado(zumbi));
            if (daDerrubada != null) {
                float[] destino = GoreTrajeto.destino(zumbi);
                float dx = destino == null ? zumbi.getX() : destino[0];
                float dy = destino == null ? zumbi.getY() : destino[1];
                GoreQuedas.Escolha naDerrubada = new GoreQuedas.Escolha(daDerrubada, dx, dy, (int) Math.floor(zumbi.getZ()), 0, 0);
                if (GoreRede.autoridade()) {
                    GoreQuedas.guardarDestino(zumbi, dx, dy, naDerrubada.z());
                }
                a.naDerrubada = true;
                GoreDerruba.virouMorte(zumbi);
                mortesNaDerrubada++;
                GoreRegistro.queda("srv_morte_na_derrubada", zumbi, daDerrubada.casa(), daDerrubada.indice(), dx, dy, "letal=true");
                letais++;
                enviar(a, true, naDerrubada);
                return;
            }
            String deitado = GoreDerruba.sinalSemQueda(zumbi, a.golpe == null ? null : a.golpe.reacao());
            if (!quedaNaMorte(deitado)) {
                GoreQuedas.esquecerDestino(zumbi);
                GoreDerruba.esquecerDeitado(zumbi);
                morteNoChaoSemQueda++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("srv_morte_no_chao", "z=" + zumbi.getOnlineID() + "|sinal=" + deitado + "|em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY())
                            + "|estado=" + zumbi.getCurrentActionContextStateName() + "|real=" + zumbi.realState + "|reacao="
                            + (a.golpe == null ? "-" : a.golpe.reacao()));
                }
                letais++;
                enviar(a, true, null);
                return;
            }
            boolean decapitado = decapitado(GoreVivo.estado(zumbi), GoreSequencia.temDecapitacao(a.faixa, GoreQuedas.casas()) ? 1 : 0);
            float distanciaDoPar = a.distancia;
            if (a.golpe != null) {
                String recusa = GorePar.recusa(GorePar.tipo(a.faixa, a.golpe.reacao(), GoreGolpe.lado(a.golpe)), a.distanciaDoCliente,
                        a.anguloDoCliente, a.distancia, GorePar.anguloDoZumbi(a.golpe));
                distanciaDoPar = recusa.isEmpty() ? a.distanciaDoCliente : a.distancia;
                if (GoreRegistro.ligado()) {
                    GorePar.medir(a.golpe, a.distancia, a.arma, a.matador, a.distanciaDoCliente, a.anguloDoCliente, recusa);
                }
            }
            GoreSequencia.Decisao sequencia = a.golpe == null ? null
                    : GoreSequencia.decidirMorte(zumbi, a.golpe.comoLetal(), a.faixa, a.passo, a.semente, decapitado, distanciaDoPar);
            if (decapitado && sequencia != null && GoreSequencia.DECAPITACAO.equals(sequencia.golpe())) {
                decapitacoesProprias++;
            }
            String casa = sequencia != null ? sequencia.casa() : "";
            GoreQuedas.Escolha escolha = sequencia != null ? sequencia.escolha() : null;
            if (escolha != null) {
                if (GoreRede.autoridade()) {
                    float[] fim = GoreTrajeto.destinoPeloClipe(zumbi, casa, escolha.clipe().indice(), escolha.x(), escolha.y());
                    escolha = new GoreQuedas.Escolha(escolha.clipe(), fim[0], fim[1], escolha.z(), escolha.vez(), escolha.saco());
                }
                GoreGolpe.marcarQueda(zumbi, casa, escolha.clipe().indice());
                if (GoreRede.autoridade()) {
                    GoreQuedas.guardarDestino(zumbi, escolha.x(), escolha.y(), escolha.z());
                }
                GoreRegistro.queda("srv_decide", zumbi, casa, escolha.clipe().indice(), escolha.x(), escolha.y(), "letal=true");
                quedasDoEvento++;
                if (GoreRede.solo()) {
                    quedaNoSolo(zumbi, casa, escolha.clipe().indice(), escolha.x(), escolha.y());
                }
            } else {
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("srv_sem_queda", "z=" + zumbi.getOnlineID() + "|casa=" + casa + "|em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY()));
                }
            }
            letais++;
            enviar(a, true, escolha);
        } finally {
            GoreTempo.terminar("morte_decisao", relogioDoGore);
        }
    }

    static void quedaNoSolo(IsoZombie zumbi, String queda, int clipe, float x, float y) {
        quedasNoSolo++;
        GoreRegistro.queda("cli_evento", zumbi, queda, clipe, x, y, "solo=true");
        GoreTrajeto.comecar(zumbi, queda, clipe, x, y, GoreTrajeto.LIMITE_DO_DERRUBA);
    }

    static GoreQuedas.Clipe quedaDaDerrubada(String casaEmCurso, GoreQuedas.Clipe marcado) {
        return casaEmCurso != null && marcado != null && casaEmCurso.equals(marcado.casa()) ? marcado : null;
    }

    static boolean continuaNaDerrubada(boolean pedido, String casaEmCurso, String casaMarcada, String clipeMarcado, String queda, int clipe) {
        return pedido && casaEmCurso != null && casaEmCurso.equals(queda) && queda.equals(casaMarcada) && Integer.toString(clipe).equals(clipeMarcado);
    }

    static boolean quedaNaMorte(String sinalDeDeitado) {
        return sinalDeDeitado == null || sinalDeDeitado.isEmpty();
    }

    static void fechar(IsoZombie zumbi) {
        Aberto a = ATUAL.get();
        if (a != null && (zumbi == null || a.zumbi == zumbi)) {
            if (!a.enviado && (a.zumbi.isDead() || a.zumbi.getHealth() <= 0.0f)) {
                morte(a.zumbi);
            } else if (!a.enviado) {
                resolverEstouro(a, false);
                long antesDaDecisao = System.nanoTime();
                GoreSequencia.Decisao derruba = GoreDerruba.decidir(a.zumbi, a.golpe, a.faixa, a.classe, a.passo, a.passoDoDono, a.quadroDoCliente,
                        a.quadroDoDono, a.quadroDoServidor, a.semente);
                long decisaoUs = (System.nanoTime() - antesDaDecisao) / 1000L;
                if (derruba != null) {
                    GoreDerruba.marcar(a.zumbi, derruba.casa(), derruba.escolha().clipe().indice());
                    if (GoreRegistro.ligado()) {
                        GoreRegistro.queda("srv_derruba", a.zumbi, derruba.casa(), derruba.escolha().clipe().indice(), derruba.escolha().x(),
                                derruba.escolha().y(), "classe=" + a.classe + "|saco=" + derruba.escolha().vez() + "/" + derruba.escolha().saco() + "|decisao_us=" + decisaoUs);
                    }
                    if (!GameClient.client) {
                        GoreTrajeto.comecar(a.zumbi, derruba.casa(), derruba.escolha().clipe().indice(), derruba.escolha().x(),
                                derruba.escolha().y(), GoreTrajeto.LIMITE_DO_DERRUBA);
                    }
                }
                enviar(a, false, derruba == null ? null : derruba.escolha());
            }
            ATUAL.remove();
        }
    }

    private static void fecharAberto() {
        Aberto a = ATUAL.get();
        if (a != null) {
            if (!a.enviado) {
                resolverEstouro(a, GoreCorte.letal(a.zumbi));
                enviar(a, false, null);
            }
            ATUAL.remove();
        }
    }

    private static void enviar(Aberto a, boolean letal, GoreQuedas.Escolha escolha) {
        GoreChapeu.planejarAdiado(a.zumbi);
        a.enviado = true;
        String verdade = GoreVerdade.doEvento(a.zumbi, a.id, letal);
        if (a.quantas == 0 && !letal && a.golpe == null && !GoreVerdade.temMudanca(verdade)) {
            return;
        }
        KahluaTable evento = GoreRede.tabela(a.zumbi);
        if (verdade != null) {
            evento.rawset(GoreVerdade.CAMPO, verdade);
        }
        evento.rawset("v", (double) VERSAO);
        evento.rawset("ev", (double) a.id);
        evento.rawset("s", Long.toString(a.semente));
        evento.rawset("n", (double) a.quantas);
        evento.rawset("partes", a.partes);
        evento.rawset("letal", letal ? Boolean.TRUE : Boolean.FALSE);
        if (letal) {
            evento.rawset(GoreVerdade.CAMPO_ZED, GoreVerdade.zedDoServidor(a.zumbi));
        }
        GoreGolpe.Golpe g = a.golpe;
        if (g != null && (g.tipo() == GoreGolpe.Tipo.TIRO || g.tipo() == GoreGolpe.Tipo.CORPO)) {
            evento.rawset("gt", g.tipo().name());
            evento.rawset("gk", g.categoria());
            if (g.reacao() != null && !g.reacao().isEmpty()) {
                evento.rawset("gr", g.reacao());
            }
            evento.rawset("gp", (double) g.parte().ordinal());
            evento.rawset("gx", (double) g.dx());
            evento.rawset("gy", (double) g.dy());
            evento.rawset("gh", (double) g.baseHorizontal());
            evento.rawset("gfx", (double) g.fx());
            evento.rawset("gfy", (double) g.fy());
        }
        if (escolha != null) {
            evento.rawset("q", escolha.clipe().casa());
            evento.rawset("c", (double) escolha.clipe().indice());
            evento.rawset("x", (double) escolha.x());
            evento.rawset("y", (double) escolha.y());
            evento.rawset("z", (double) escolha.z());
            evento.rawset("sv", (double) escolha.vez());
            evento.rawset("st", (double) escolha.saco());
            if (a.naDerrubada) {
                evento.rawset(CAMPO_DA_DERRUBADA, Boolean.TRUE);
            }
        }
        enviados++;
        GoreRede.entregar(a.zumbi.getX(), a.zumbi.getY(), COMANDO, evento);
    }

    static boolean doServidor(KahluaTable evento) {
        if (!(evento.rawget("v") instanceof Double v) || v != VERSAO) {
            return GoreRede.invalido("evento_versao");
        }
        Float numeroDoEvento = GoreRede.numero(evento, "ev", 1.0f, 9.0e15f);
        Integer quantas = GoreRede.inteiro(evento, "n", 0, GoreRede.PARTES_MAXIMAS, 0);
        if (numeroDoEvento == null || quantas == null) {
            return GoreRede.invalido("evento_numero");
        }
        if (quantas > 0 && !(evento.rawget("partes") instanceof KahluaTable)) {
            return GoreRede.invalido("evento_sem_partes");
        }
        if (evento.rawget("q") != null && !quedaValida(GoreRede.texto(evento, "q", 64))) {
            return GoreRede.invalido("evento_queda");
        }
        Integer clipe = GoreRede.inteiro(evento, "c", 0, GoreQuedas.CLIPES_MAXIMOS - 1, -1);
        Float x = GoreRede.numero(evento, "x", 0.0f, MUNDO, -1.0f);
        Float y = GoreRede.numero(evento, "y", 0.0f, MUNDO, -1.0f);
        Integer z = GoreRede.inteiro(evento, "z", -64, 64, GoreQuedas.SEM_ANDAR);
        if (clipe == null || x == null || y == null || z == null || evento.rawget("q") != null && (x < 0.0f || y < 0.0f
                || GoreQuedas.clipe((String) evento.rawget("q"), clipe) == null)) {
            return GoreRede.invalido("evento_clipe");
        }
        if (GoreRede.semente(evento, "s", 0L) == null || !GoreRede.bandeira(evento, "letal")) {
            return GoreRede.invalido("evento_campo");
        }
        GoreGolpe.Golpe golpe = evento.rawget("gt") == null ? null : golpeDoEvento(evento);
        if (evento.rawget("gt") != null && golpe == null) {
            return GoreRede.invalido("evento_golpe");
        }
        Double ev = (Double) evento.rawget("ev");
        synchronized (VISTOS) {
            if (!VISTOS.add(ev)) {
                repetidos++;
                return false;
            }
            if (VISTOS.size() > LEMBRADOS) {
                VISTOS.remove(VISTOS.iterator().next());
            }
        }
        IsoZombie antes = GameClient.client && Boolean.TRUE.equals(evento.rawget("letal")) && evento.rawget("q") instanceof String q0 && !q0.isEmpty()
                ? GoreRede.zumbi(evento) : null;
        boolean pedidaNaDerrubada = Boolean.TRUE.equals(evento.rawget(CAMPO_DA_DERRUBADA));
        long chegadaNs = System.nanoTime();
        if (antes != null && !antes.isOnDeathDone() && GoreEsperaMorte.podeApresentar(antes, chegadaNs)
                && (pedidaNaDerrubada || GoreDerruba.sinalDeDeitado(antes, golpe == null ? null : golpe.reacao()).isEmpty())) {
            GoreVisual.esperarQueda(antes);
        }
        GoreQuedaMeio.anunciar(evento);
        int n = quantas;
        KahluaTable partes = evento.rawget("partes") instanceof KahluaTable lista ? lista : null;
        for (int i = 1; partes != null && i <= n; i++) {
            if (!(partes.rawget((double) i) instanceof KahluaTable parte) || !(parte.rawget("t") instanceof KahluaTable)) {
                GoreRede.invalido("evento_parte");
                continue;
            }
            String comando = GoreRede.texto(parte, "c", 32);
            if (comando == null || COMANDO.equals(comando)) {
                GoreRede.invalido("evento_comando");
                continue;
            }
            GoreRede.doServidor(comando, parte.rawget("t"));
        }
        IsoZombie zumbi = GoreRede.zumbi(evento);
        GoreVerdade.noCliente(evento, zumbi, ev.longValue(), Boolean.TRUE.equals(evento.rawget("letal")));
        String queda = evento.rawget("q") instanceof String q ? q : "";
        boolean letal = Boolean.TRUE.equals(evento.rawget("letal"));
        if (zumbi != null && golpe != null) {
            GoreMedirPose.golpe(zumbi, golpe);
        }
        if (zumbi == null) {
            semZumbi++;
        } else if (letal) {
            String deitado = GameClient.client && !queda.isEmpty() && !pedidaNaDerrubada ? GoreDerruba.sinalDeDeitado(zumbi, golpe == null ? null : golpe.reacao())
                    : "";
            if (!deitado.isEmpty()) {
                eventosNoChao++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.queda("cli_evento_no_chao", zumbi, queda, clipe, x, y, "sinal=" + deitado);
                }
                queda = "";
            }
            boolean marcada = GameClient.client && !queda.isEmpty() && !zumbi.isOnDeathDone();
            boolean apresentacaoEncerrada = marcada && !GoreEsperaMorte.podeApresentar(zumbi, chegadaNs);
            if (apresentacaoEncerrada) {
                marcada = false;
                GoreQuedas.guardarDestino(zumbi, x, y, z);
                GoreRegistro.queda("cli_espera_morte_expirada", zumbi, queda, clipe, x, y, null);
            }
            if (GameClient.client && !queda.isEmpty() && zumbi.isOnDeathDone()) {
                depoisDaMorte++;
                GoreRegistro.queda("cli_evento_tarde", zumbi, queda, clipe, x, y, null);
            }
            if (marcada) {
                GoreEsperaMorte.confirmou(zumbi, chegadaNs);
                boolean naDerrubada = continuaNaDerrubada(pedidaNaDerrubada, GoreDerruba.casaEmCurso(zumbi),
                        GoreGolpe.casaDaQueda(zumbi), GoreGolpe.clipeDaQueda(zumbi), queda, clipe);
                if (!naDerrubada) {
                    GoreGolpe.marcarQueda(zumbi, queda, clipe);
                }
                GoreQuedas.guardarDestino(zumbi, x, y, z);
                GoreRegistro.queda("cli_evento", zumbi, queda, clipe, x, y, null);
                if (naDerrubada) {
                    GoreDerruba.virouMorte(zumbi);
                    recebidasNaDerrubada++;
                    GoreRegistro.queda("cli_morte_na_derrubada", zumbi, queda, clipe, x, y, "trajeto=" + GoreTrajeto.conduzindo(zumbi));
                } else {
                    GoreTrajeto.comecar(zumbi, queda, clipe, x, y, GoreTrajeto.LIMITE_DO_DERRUBA);
                }
            }
            RECEBIDOS.put(zumbi, new Recebido(queda, clipe, System.currentTimeMillis(), marcada, apresentacaoEncerrada));
        } else if (GameClient.client && !queda.isEmpty() && !zumbi.isDead()) {
            if (GoreRegistro.ligado()) {
                GoreRegistro.queda("cli_derruba", zumbi, queda, clipe, x, y, "saco=" + GoreRede.inteiro(evento, "sv", 0, GoreQuedas.CLIPES_MAXIMOS, -1)
                        + "/" + GoreRede.inteiro(evento, "st", 0, GoreQuedas.CLIPES_MAXIMOS, -1));
            }
            if (GoreDerruba.tarde(zumbi)) {
                if (GoreRegistro.ligado()) {
                    GoreRegistro.queda("cli_derruba_tarde", zumbi, queda, clipe, x, y, "ja_caindo=" + GoreRegistro.num(GoreDerruba.tempoDaQuedaDoJogo(zumbi)));
                }
            } else {
                GoreDerruba.recebida(zumbi, queda, clipe);
                GoreTrajeto.comecar(zumbi, queda, clipe, x, y, GoreTrajeto.LIMITE_DO_DERRUBA);
                derrubadasDoEvento++;
            }
        }
        if (zumbi != null && golpe != null && GoreImpacto.comecar(zumbi, golpe)) {
            impactosDoEvento++;
        }
        aplicados++;
        return true;
    }

    public static boolean indiceDoCadaver(boolean bate, Object quadrado, Object personagem) {
        if (!GoreChave.ligado() || !(personagem instanceof IsoZombie zumbi)) {
            return bate;
        }
        GoreQuedas.conferirPosicao(zumbi, zumbi.getX(), zumbi.getY());
        if (bate || quadrado == null) {
            return bate;
        }
        Recebido r = RECEBIDOS.get(zumbi);
        if (r == null || System.currentTimeMillis() - r.quando() > VALIDADE) {
            return false;
        }
        indicesAceitos++;
        return true;
    }

    static GoreGolpe.Golpe golpeDoEvento(KahluaTable evento) {
        String tipo = GoreRede.texto(evento, "gt", 8);
        String categoria = GoreRede.texto(evento, "gk", 16);
        String reacao = evento.rawget("gr") == null ? "" : GoreRede.texto(evento, "gr", 32);
        Integer parte = GoreRede.inteiro(evento, "gp", 0, PARTES.length - 1);
        Float dx = GoreRede.numero(evento, "gx", -1.5f, 1.5f);
        Float dy = GoreRede.numero(evento, "gy", -1.5f, 1.5f);
        Float horizontal = GoreRede.numero(evento, "gh", 0.0f, 1000.0f);
        Float fx = GoreRede.numero(evento, "gfx", -1.5f, 1.5f);
        Float fy = GoreRede.numero(evento, "gfy", -1.5f, 1.5f);
        Long semente = GoreRede.semente(evento, "s");
        if (!("TIRO".equals(tipo) || "CORPO".equals(tipo)) || categoria == null || reacao == null || parte == null || dx == null
                || dy == null || horizontal == null || fx == null || fy == null || semente == null) {
            return null;
        }
        return new GoreGolpe.Golpe(GoreGolpe.Tipo.valueOf(tipo), categoria, reacao, PARTES[parte], dx, dy, horizontal, 0.0f, 0.0f,
                semente, Boolean.TRUE.equals(evento.rawget("letal")), System.currentTimeMillis(), fx, fy, 0.0f, false);
    }

    static boolean quedaValida(String queda) {
        if (queda == null) {
            return false;
        }
        for (int i = 0; i < queda.length(); i++) {
            char c = queda.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_')) {
                return false;
            }
        }
        return true;
    }

    static void morteDaRede(IsoZombie zumbi) {
        Recebido r = RECEBIDOS.get(zumbi);
        if (r == null || r.marcada() || r.apresentacaoEncerrada() || r.queda().isEmpty()
                || System.currentTimeMillis() - r.quando() > VALIDADE) {
            return;
        }
        long agora = System.nanoTime();
        if (!GoreEsperaMorte.podeApresentar(zumbi, agora)) {
            RECEBIDOS.put(zumbi, new Recebido(r.queda(), r.clipe(), r.quando(), false, true));
            return;
        }
        GoreEsperaMorte.confirmou(zumbi, agora);
        GoreGolpe.marcarQueda(zumbi, r.queda(), r.clipe());
        RECEBIDOS.put(zumbi, new Recebido(r.queda(), r.clipe(), r.quando(), true, false));
        quedasNaMorte++;
    }

    static String quedaRecebida(IsoZombie zumbi) {
        Recebido r = RECEBIDOS.get(zumbi);
        return r == null || System.currentTimeMillis() - r.quando() > VALIDADE ? "" : r.queda();
    }

    static void esquecer(IsoZombie zumbi) {
        GoreEsperaMorte.esquecer(zumbi);
        RECEBIDOS.remove(zumbi);
    }
}
