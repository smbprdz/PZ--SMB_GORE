package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.characters.IsoPlayer;
import zombie.inventory.types.HandWeapon;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoMovingObject;
import zombie.iso.IsoWorld;
import zombie.iso.LosUtil;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class GoreCorteCadaver {
    static final String MODULO = "SMBGORE";
    static final String PEDIDO = "cadaver";
    static final String AVISO = "corte_cadaver";
    static final float DISTANCIA_DA_FERIDA = 0.5f;
    private static final int VIZINHANCA = 2;
    private static final float PERTO_PARA_O_JOGO = 9.0f;
    static final float ANGULO_DO_CAIDO = 1.5f;
    private static final float ALCANCE_DO_SERVIDOR = 2.2f;
    private static final long INTERVALO = 350L;
    private static final int TENTATIVAS_GUARDADAS = 4096;
    private static final Map<Object, Long> ULTIMO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Long, Integer> TENTATIVAS = new HashMap<>();
    private static volatile long pedidos;
    private static volatile long cortados;
    private static volatile long semCorte;
    private static volatile long recusados;
    private static volatile long avisos;
    private static volatile long cabecas;
    private static volatile long noChao;
    private static volatile long feridos;
    private static volatile long noAr;
    private static volatile long foraDoAlcance;
    private static volatile long avisosSemCorpo;
    private static volatile String ultimaRecusa = "";
    private static volatile String corteFixo;
    private static volatile String ultimoFixo = "";
    private static volatile long fixosUsados;
    private static volatile long fixosRecusados;

    record Ferida(String osso, float fracao, float angulo, int tipo, float dano, float giro, float escala) {
    }

    record Empurrao(String osso, float wx, float wy, float energia) {
    }

    private GoreCorteCadaver() {
    }

    public static String contagem() {
        return "cadaver_pedidos=" + pedidos + " cadaver_cortados=" + cortados + " cadaver_sem_corte=" + semCorte
                + " cadaver_recusados=" + recusados + (ultimaRecusa.isEmpty() ? "" : " cadaver_ultima_recusa=" + ultimaRecusa)
                + " cadaver_avisos=" + avisos + " cadaver_cabecas=" + cabecas + " cadaver_no_chao=" + noChao + " cadaver_feridos=" + feridos
                + " cadaver_golpe_no_ar=" + noAr + " cadaver_fora_do_alcance=" + foraDoAlcance + " cadaver_aviso_sem_corpo=" + avisosSemCorpo
                + GoreSangueDeQuemBate.contagem();
    }

    static boolean lamina(HandWeapon arma) {
        if (arma == null || arma.isRanged()) {
            return false;
        }
        String categoria = GoreGolpe.categoria(arma);
        return "Axe".equals(categoria) || "LongBlade".equals(categoria);
    }

    static float chance(HandWeapon arma) {
        return "Axe".equals(GoreGolpe.categoria(arma)) ? 0.5f : 0.4f;
    }

    static boolean cortaNoCadaver(boolean pisao, boolean lamina, float sorteio, float chance) {
        return !pisao && lamina && sorteio < chance;
    }

    public static boolean golpe(Object quem, Object comQue) {
        if (!GoreRede.apresentacao() || !GoreCorte.ativo() || !(quem instanceof IsoPlayer jogador) || !jogador.isLocalPlayer()
                || !(comQue instanceof HandWeapon arma) || arma.isRanged()) {
            return false;
        }
        if (!jogador.isAimAtFloor()) {
            noAr++;
            return false;
        }
        IsoDeadBody alvo = alvoNoChao(jogador, arma);
        if (alvo == null || alvo.getObjectID() == null) {
            return false;
        }
        KahluaTable tabela = LuaManager.platform.newTable();
        tabela.rawset("id", (double) alvo.getObjectID().getObjectID());
        tabela.rawset("x", (double) alvo.getX());
        tabela.rawset("y", (double) alvo.getY());
        tabela.rawset("f", 1.0);
        tabela.rawset("p", GoreCansaco.pisao(jogador) ? 1.0 : 0.0);
        if (GoreRede.solo()) {
            tabela.rawset("cadaver", alvo);
        }
        GoreRede.pedirAoServidor(jogador, PEDIDO, tabela);
        pedidos++;
        GoreSangueDeQuemBate.golpeAceito(jogador, alvo);
        return true;
    }

    private static IsoDeadBody alvoNoChao(IsoPlayer jogador, HandWeapon arma) {
        IsoGridSquare centro = jogador.getCurrentSquare();
        if (centro == null) {
            return null;
        }
        float alcance = arma.getMaxRange(jogador) * arma.getRangeMod(jogador);
        IsoDeadBody melhor = null;
        float menor = Float.MAX_VALUE;
        for (int dx = -VIZINHANCA; dx <= VIZINHANCA; dx++) {
            for (int dy = -VIZINHANCA; dy <= VIZINHANCA; dy++) {
                IsoGridSquare q = IsoWorld.instance.currentCell.getGridSquare(centro.getX() + dx, centro.getY() + dy, centro.getZ());
                if (q == null) {
                    continue;
                }
                for (IsoMovingObject objeto : q.getStaticMovingObjects()) {
                    if (!(objeto instanceof IsoDeadBody corpo) || !alvoAceito(corpo) || jogador.DistToSquared(corpo) > PERTO_PARA_O_JOGO) {
                        continue;
                    }
                    float[][] pontos = GoreEmpurrao.pontosDeMira(corpo);
                    float[] dots = new float[pontos.length];
                    for (int i = 0; i < pontos.length; i++) {
                        dots[i] = jogador.getDotWithForwardDirection(pontos[i][0], pontos[i][1]);
                    }
                    float d = noAlcance(true, jogador.getX(), jogador.getY(), jogador.getZ(), corpo.getZ(), pontos, dots, arma.getMinAngle(),
                            arma.getMaxAngle(), alcance);
                    if (d < 0.0f) {
                        foraDoAlcance++;
                        continue;
                    }
                    if (d < menor && semParede(jogador, corpo, q, arma)) {
                        menor = d;
                        melhor = corpo;
                    }
                }
            }
        }
        return melhor;
    }

    static float noAlcance(boolean chao, float jx, float jy, float jz, float cz, float[][] pontos, float[] dots, float minAngulo, float maxAngulo,
                           float alcance) {
        if (!chao || pontos.length == 0 || Math.abs(cz - jz) >= 0.5f) {
            return -1.0f;
        }
        float dot = Float.NEGATIVE_INFINITY;
        float menor = Float.MAX_VALUE;
        for (int i = 0; i < pontos.length; i++) {
            dot = Math.max(dot, Math.max(-1.0f, Math.min(1.0f, dots[i])));
            float dx = pontos[i][0] - jx;
            float dy = pontos[i][1] - jy;
            menor = Math.min(menor, dx * dx + dy * dy);
        }
        if (dot < minAngulo / ANGULO_DO_CAIDO || dot > maxAngulo || !(menor < alcance * alcance)) {
            return -1.0f;
        }
        return menor;
    }

    private static boolean semParede(IsoPlayer jogador, IsoDeadBody corpo, IsoGridSquare dele, HandWeapon arma) {
        LosUtil.TestResults linha = LosUtil.lineClear(jogador.getCell(), (int) Math.floor(jogador.getX()), (int) Math.floor(jogador.getY()),
                (int) Math.floor(jogador.getZ()), (int) Math.floor(corpo.getX()), (int) Math.floor(corpo.getY()), (int) Math.floor(corpo.getZ()), false);
        if (linha == LosUtil.TestResults.Blocked || linha == LosUtil.TestResults.ClearThroughClosedDoor) {
            return false;
        }
        IsoGridSquare meu = jogador.getCurrentSquare();
        if (meu == null || dele == meu) {
            return true;
        }
        if (dele.isWindowBlockedTo(meu)) {
            return false;
        }
        return meu.getTransparentWallTo(dele) == null || arma.canAttackPierceTransparentWall(jogador, arma);
    }

    static boolean alvoAceito(IsoDeadBody corpo) {
        return corpo != null && !corpo.isAnimal() && corpo.isZombie() && !GoreParte.ehParte(corpo);
    }

    static List<String> livres(List<String> feitos) {
        List<String> livres = new ArrayList<>();
        for (String corte : GoreCorte.CORTES) {
            if (!GoreCorte.bloqueado(corte, feitos)) {
                livres.add(corte);
            }
        }
        return livres;
    }

    static GoreCabecaEtapas.Golpe golpeNaCabeca(IsoDeadBody cadaver, List<String> feitos, long semente) {
        return GoreCabecaEtapas.golpe(GoreCabecaEtapas.NO_CADAVER, GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual()),
                feitos.contains("pescoco"), semente);
    }

    static String decidirCorte(IsoDeadBody cadaver, long semente) {
        List<String> feitos = GoreCorte.cortesFeitosNoCadaver(cadaver);
        String corte = escolher(livres(feitos), semente);
        if (!GoreOpcoes.corteLiberado(corte)) {
            return null;
        }
        if (!"pescoco".equals(corte)) {
            return corte;
        }
        GoreCabecaEtapas.Golpe golpe = golpeNaCabeca(cadaver, feitos, semente);
        if (golpe == null) {
            return null;
        }
        return golpe.plano() != null ? GoreCabeca.NA_MARCA + "_" + golpe.plano() : corte;
    }

    static boolean nomeDeCorte(String nome) {
        if (nome == null) {
            return false;
        }
        String plano = GoreCorteLivre.planoDoNome(nome);
        return plano != null ? GoreCabeca.PLANOS.containsKey(plano) : java.util.Arrays.asList(GoreCorte.CORTES).contains(nome);
    }

    static String fixarProximo(String nome) {
        if (nome == null || nome.isEmpty() || "padrao".equals(nome)) {
            corteFixo = null;
            return estadoDoFixo();
        }
        if (!nomeDeCorte(nome)) {
            return "desconhecido=" + nome + " " + estadoDoFixo();
        }
        corteFixo = nome;
        return estadoDoFixo();
    }

    static String estadoDoFixo() {
        String fixo = corteFixo;
        return "fixo=" + (fixo == null ? "-" : fixo) + " ultimo=" + (ultimoFixo.isEmpty() ? "-" : ultimoFixo) + " usados=" + fixosUsados
                + " recusados=" + fixosRecusados;
    }

    static String fixoValido(String fixo, List<String> feitos, List<GoreCorteLivre.Pedido> doCorpo) {
        if (!nomeDeCorte(fixo)) {
            return null;
        }
        List<String> livres = livres(feitos);
        String plano = GoreCorteLivre.planoDoNome(fixo);
        if (plano == null) {
            return livres.contains(fixo) ? fixo : null;
        }
        if (!livres.contains("pescoco")) {
            return null;
        }
        GoreCabecaEtapas.Etapa etapa = GoreCabecaEtapas.proxima(GoreCabecaEtapas.NO_CADAVER, doCorpo, feitos.contains("pescoco"));
        return etapa != null && etapa.dePlano() && etapa.planos().contains(plano) ? fixo : null;
    }

    static String usarFixo(IsoDeadBody cadaver) {
        String fixo = corteFixo;
        if (fixo == null) {
            return null;
        }
        corteFixo = null;
        String aceito = fixoValido(fixo, GoreCorte.cortesFeitosNoCadaver(cadaver), GoreCorteLivre.pedidosDoVisual(cadaver.getHumanVisual()));
        if (aceito == null) {
            fixosRecusados++;
            ultimoFixo = "recusado:" + fixo;
            return null;
        }
        fixosUsados++;
        ultimoFixo = "usado:" + fixo;
        return aceito;
    }

    static String escolher(List<String> livres, long semente) {
        if (livres.isEmpty()) {
            return null;
        }
        int i = Math.min(livres.size() - 1, (int) (GoreSemente.uniforme(semente, 701) * livres.size()));
        return livres.get(i);
    }

    static String ossoPorSorte(long semente) {
        List<String> c = GoreEmpurrao.CANDIDATOS;
        return c.get(Math.min(c.size() - 1, (int) (GoreSemente.uniforme(semente, 707) * c.size())));
    }

    static Ferida ferida(GoreDano.Arma arma, String osso, long semente) {
        GoreDano.Resultado r = arma == null ? null
                : GoreDano.ferimento(arma, GoreDano.danoDoGolpe(arma, semente), DISTANCIA_DA_FERIDA, osso, GoreDano.critico(arma, semente));
        if (r == null || r.nivel() <= 0.0f) {
            return null;
        }
        return new Ferida(osso, 0.15f + 0.7f * GoreSemente.uniforme(semente, 704), (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 705)),
                r.tipo(), r.nivel() * GoreDano.teto(r.tipo()), GoreSemente.uniforme(semente, 706) * 6.2831855f, r.escala());
    }

    public static boolean noServidor(Object quem, Object pedido) {
        if (!GoreRede.autoridade() || !GoreCorte.ativo() || !(quem instanceof IsoPlayer jogador) || !(pedido instanceof KahluaTable tabela)) {
            return false;
        }
        try {
            Object id = tabela.rawget("id");
            if (GoreCadaver.numero(tabela) == null
                    || GoreRede.numero(tabela, "x", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f) == null
                    || GoreRede.numero(tabela, "y", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f) == null
                    || GoreRede.numero(tabela, "f", 0.0f, 1.0f, 0.0f) == null || GoreRede.numero(tabela, "p", 0.0f, 1.0f, 0.0f) == null) {
                GoreRede.invalido("cadaver_pedido");
                return recusar("pedido_ilegivel");
            }
            Double numero = (Double) id;
            if (jogador.isDead()) {
                return recusar("pedido_ilegivel");
            }
            long agora = System.currentTimeMillis();
            Long antes = ULTIMO.put(jogador, agora);
            if (antes != null && agora - antes < INTERVALO) {
                return recusar("rapido_demais");
            }
            IsoDeadBody cadaver = tabela.rawget("cadaver") instanceof IsoDeadBody proprio ? proprio : GoreCadaver.achar(numero.longValue());
            if (!alvoAceito(cadaver)) {
                return recusar("cadaver_ausente");
            }
            float dx = jogador.getX() - cadaver.getX();
            float dy = jogador.getY() - cadaver.getY();
            float distancia = (float) Math.sqrt(dx * dx + dy * dy);
            if (distancia > ALCANCE_DO_SERVIDOR || Math.abs(jogador.getZ() - cadaver.getZ()) > 0.5f) {
                return recusar("longe");
            }
            boolean chao = Double.valueOf(1.0).equals(tabela.rawget("f"));
            boolean pisao = Double.valueOf(1.0).equals(tabela.rawget("p"));
            HandWeapon arma = jogador.getPrimaryHandItem() instanceof HandWeapon empunhada ? empunhada : jogador.bareHands;
            if (arma == null || arma.isRanged()) {
                return recusar("sem_arma");
            }
            if (!chao) {
                return recusar("no_ar");
            }
            int tentativa;
            synchronized (TENTATIVAS) {
                if (TENTATIVAS.size() > TENTATIVAS_GUARDADAS) {
                    TENTATIVAS.clear();
                }
                tentativa = TENTATIVAS.merge(numero.longValue(), 1, Integer::sum);
            }
            long semente = GoreSemente.misturar(numero.longValue(), GoreRede.chave(jogador), tentativa, arma.getFullType().hashCode(), 11);
            KahluaTable aviso = LuaManager.platform.newTable();
            aviso.rawset("id", numero);
            if (GoreRede.solo()) {
                aviso.rawset("cadaver", cadaver);
            }
            aviso.rawset("s", Long.toString(semente));
            String corte = cortaNoCadaver(pisao, lamina(arma), GoreSemente.uniforme(semente, 700), chance(arma)) ? cortar(cadaver, semente) : null;
            aviso.rawset("corte", corte == null ? "" : corte);
            if (corte == null) {
                semCorte++;
            } else {
                cortados++;
            }
            if (chao) {
                float fx = jogador.getForwardDirectionX();
                float fy = jogador.getForwardDirectionY();
                String osso = GoreEmpurrao.ossoAtingido(cadaver, jogador.getX() + fx * distancia, jogador.getY() + fy * distancia);
                osso = osso == null ? ossoPorSorte(semente) : osso;
                float wx = distancia < 1.0e-3f ? fx : -dx / distancia;
                float wy = distancia < 1.0e-3f ? fy : -dy / distancia;
                GoreDano.Arma doDano = GoreDano.daArma(arma);
                float energia = pisao ? 1.0f : GoreEmpurrao.energia(doDano == null ? 0.0f : GoreDano.danoDoGolpe(doDano, semente),
                        GoreGolpe.categoria(arma), false);
                aviso.rawset("o", osso);
                aviso.rawset("dx", (double) wx);
                aviso.rawset("dy", (double) wy);
                aviso.rawset("e", (double) energia);
                Ferida f = pisao ? null : ferida(doDano, osso, semente);
                if (f != null) {
                    aviso.rawset("fo", f.osso());
                    aviso.rawset("ff", (double) f.fracao());
                    aviso.rawset("fa", (double) f.angulo());
                    aviso.rawset("ft", (double) f.tipo());
                    aviso.rawset("fd", (double) f.dano());
                    aviso.rawset("fg", (double) f.giro());
                    aviso.rawset("fw", (double) f.escala());
                }
                if (GameServer.server) {
                    aplicarNoChao(cadaver, osso, wx, wy, energia, semente, f, false);
                }
                GoreCansaco.noCadaver(jogador, arma);
                noChao++;
            }
            if (corte == null && !chao) {
                return true;
            }
            cadaver.flagForHotSave();
            GoreRede.entregar(cadaver.getX(), cadaver.getY(), AVISO, aviso);
            return true;
        } catch (Throwable erro) {
            return recusar(erro.getClass().getSimpleName());
        }
    }

    private static String cortar(IsoDeadBody cadaver, long semente) throws java.io.IOException, ReflectiveOperationException {
        String fixo = usarFixo(cadaver);
        String corte = fixo != null ? fixo : decidirCorte(cadaver, semente);
        if (corte == null) {
            return null;
        }
        String plano = GoreCorteLivre.planoDoNome(corte);
        if (plano != null) {
            GoreCorte.cortarCabecaDoCadaver(cadaver, plano, semente);
            cabecas++;
            semFingir(cadaver, true);
            return corte;
        }
        if (!GoreCorte.cortarCadaver(cadaver, new GoreCorte.Decisao(corte, false), semente)) {
            return null;
        }
        semFingir(cadaver, "pescoco".equals(corte));
        if (cadaver.isFakeDead() && (corte.startsWith("joelho") || corte.startsWith("tornozelo"))) {
            cadaver.setCrawling(true);
        }
        return corte;
    }

    static void semFingir(IsoDeadBody cadaver, boolean cabeca) {
        if (cabeca && cadaver.isFakeDead()) {
            GoreRastejo.ficaComoEsta(cadaver);
            cadaver.setFakeDead(false);
            cadaver.setReanimateTime(-1.0f);
        }
    }

    static void aplicarNoChao(IsoDeadBody cadaver, String osso, float wx, float wy, float energia, long semente, Ferida f, boolean transicao) {
        GoreEmpurrao.empurrarCadaver(cadaver, osso, wx, wy, true, energia, semente, transicao);
        if (f != null) {
            GoreFeridaVisivel.ferirCadaver(cadaver, f.osso(), f.fracao(), f.angulo(), f.tipo(), f.dano(), f.giro(), semente, f.escala());
            feridos++;
        }
    }

    static Empurrao lerEmpurrao(KahluaTable tabela) {
        if (tabela.rawget("o") == null) {
            return null;
        }
        String osso = GoreRede.texto(tabela, "o", 48);
        Float wx = GoreRede.numero(tabela, "dx", -1.5f, 1.5f);
        Float wy = GoreRede.numero(tabela, "dy", -1.5f, 1.5f);
        Float energia = GoreRede.numero(tabela, "e", 0.0f, Float.MAX_VALUE);
        if (osso == null || !GoreEmpurrao.CANDIDATOS.contains(osso) || wx == null || wy == null || energia == null) {
            return null;
        }
        return new Empurrao(osso, wx, wy, Math.min(GoreEmpurrao.ENERGIA_MAXIMA, energia));
    }

    static Ferida lerFerida(KahluaTable tabela) {
        if (tabela.rawget("fo") == null) {
            return null;
        }
        String osso = GoreRede.texto(tabela, "fo", 48);
        Float fracao = GoreRede.numero(tabela, "ff", 0.0f, 1.0f);
        Float angulo = GoreRede.numero(tabela, "fa", -7.0f, 7.0f);
        Integer tipo = GoreRede.inteiro(tabela, "ft", 0, 9);
        Float dano = GoreRede.numero(tabela, "fd", 0.0f, 100.0f);
        Float giro = GoreRede.numero(tabela, "fg", -7.0f, 7.0f);
        Float escala = GoreRede.numero(tabela, "fw", GoreFeridaVisivel.ESCALA_MINIMA, GoreFeridaVisivel.ESCALA_MAXIMA);
        if (osso == null || !GoreEmpurrao.CANDIDATOS.contains(osso) || fracao == null || angulo == null || tipo == null || dano == null
                || giro == null || escala == null) {
            return null;
        }
        return new Ferida(osso, fracao, angulo, tipo, dano, giro, escala);
    }

    public static boolean noCliente(Object pedido) {
        if (!GoreRede.apresentacao() || !GoreCorte.ativo() || !(pedido instanceof KahluaTable tabela)) {
            return false;
        }
        Object id = tabela.rawget("id");
        Object corte = tabela.rawget("corte");
        Object s = tabela.rawget("s");
        String nome = "".equals(corte) ? "" : GoreRede.texto(tabela, "corte", 64);
        if (GoreCadaver.numero(tabela) == null || nome == null || GoreRede.semente(tabela, "s", 0L) == null) {
            GoreRede.invalido("cadaver_aviso");
            return recusar("aviso_ilegivel");
        }
        String plano = nome.isEmpty() ? null : GoreCorteLivre.planoDoNome(nome);
        if (!(id instanceof Double numero) || !nome.isEmpty() && !GoreCorte.RAMO.containsKey(nome)
                && (plano == null || !GoreCabeca.PLANOS.containsKey(plano))) {
            return recusar("aviso_ilegivel");
        }
        Empurrao empurrao = lerEmpurrao(tabela);
        if (tabela.rawget("o") != null && empurrao == null) {
            GoreRede.invalido("cadaver_empurrao");
            return recusar("aviso_ilegivel");
        }
        Ferida f = lerFerida(tabela);
        if (tabela.rawget("fo") != null && f == null) {
            GoreRede.invalido("cadaver_ferida");
            return recusar("aviso_ilegivel");
        }
        IsoDeadBody cadaver = tabela.rawget("cadaver") instanceof IsoDeadBody proprio ? proprio : GoreCadaver.achar(numero.longValue());
        if (cadaver == null) {
            avisosSemCorpo += nome.isEmpty() ? 0 : 1;
            return false;
        }
        long semente = s instanceof String texto ? Long.parseLong(texto) : 0L;
        if (plano != null) {
            GoreCorte.cabecaNoCadaverCliente(cadaver, plano, semente);
        } else if (!nome.isEmpty()) {
            GoreCorte.corteDoCadaverNoCliente(cadaver, nome, semente);
        }
        if (empurrao != null) {
            aplicarNoChao(cadaver, empurrao.osso(), empurrao.wx(), empurrao.wy(), empurrao.energia(), semente, f, true);
        }
        avisos++;
        GoreSangueDeQuemBate.servidorRespondeu();
        return true;
    }

    private static boolean recusar(String motivo) {
        recusados++;
        ultimaRecusa = motivo;
        return false;
    }
}
