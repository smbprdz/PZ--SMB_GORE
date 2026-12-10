package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AdvancedAnimator;
import zombie.core.skinnedmodel.advancedanimation.AnimLayer;
import zombie.core.skinnedmodel.advancedanimation.AnimNode;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;
import zombie.pathfind.PolygonalMap2;

public final class GoreQuedas {
    static final String TABELA = "media/SMBGORE/quedas.txt";
    static final String VARIAVEL_DO_CLIPE = "smbGoreClipe";
    static final String PREFIXO_DO_NO = "SMBGore_";
    static final String PREFIXO_DO_RASTEJO = "SMBGore_Rastejo_";
    static final String SOM_DO_BAQUE = "BodyHitGround";
    static final int CLIPES_MAXIMOS = 4096;
    static final int SEM_ANDAR = 9999;
    static final int ANDARES_DE_CORRECAO = 2;
    static final float DESTINO_MAXIMO = 4.0f;
    static final float LEVAR_MAXIMO = DESTINO_MAXIMO;
    static final float FOLGA_DO_CARRO = 1.0f;
    static final String[] FICA_POR = {"longe", "caminho", "andar", "malha"};
    private static final long[] FICOU = new long[FICA_POR.length];
    private static volatile long noDestino;
    private static volatile Map<String, List<Clipe>> casas;
    private static final Map<String, Saco> SACOS = new ConcurrentHashMap<>();
    private static final Map<String, float[]> TRAJETOS = new ConcurrentHashMap<>();
    private static final Map<IsoZombie, float[]> DESTINOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long escolhas;
    private static volatile long semEspaco;
    private static volatile long semTabela;
    private static volatile long trocadosNoNo;
    private static volatile long levados;
    private static volatile long conferidos;
    private static volatile float desvioMaximo;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";
    private static volatile long linhasRecusadas;
    private static volatile long estadoPelaEntrada;
    private static volatile Indice indice;

    private GoreQuedas() {
    }

    record Clipe(String casa, int indice, String nome, float duracao, float batida, boolean brucos, GoreAtropelo.Linha carro,
                 GoreSequencia.Linha seq) {
    }

    record Indice(Map<String, List<Clipe>> de, List<Clipe> todas, Map<String, int[]> grupos) {
        int[] grupo(String familia, String desfecho, String golpe) {
            int[] ids = grupos.get(chaveDoGrupo(familia, desfecho, golpe));
            return ids == null ? new int[0] : ids;
        }
    }

    static String chaveDoGrupo(String familia, String desfecho, String golpe) {
        return familia + "|" + desfecho + "|" + golpe;
    }

    static final class Saco {
        final int[] conjunto;
        final int[] ordem;
        int usados;
        int ultimo = -1;

        Saco(int[] conjunto) {
            this.conjunto = conjunto;
            this.ordem = conjunto.clone();
            this.usados = conjunto.length;
        }
    }

    record Escolha(Clipe clipe, float x, float y, int z, int vez, int saco) {
    }

    private static final ThreadLocal<int[]> TIRADA = ThreadLocal.withInitial(() -> new int[] {0, 0});

    static String contagem() {
        return "quedas_escolhidas=" + escolhas + " quedas_sem_espaco=" + semEspaco + " quedas_sem_tabela=" + semTabela
                + " clipes_do_servidor_no_no=" + trocadosNoNo + " tabela_casas=" + (casas == null ? 0 : casas.size())
                + " cadaveres_levados=" + levados + " cadaver_no_destino=" + noDestino + " cadaver_na_posicao_do_servidor="
                + (FICOU[0] + FICOU[1] + FICOU[2] + FICOU[3]) + " cadaver_fica_por=" + FICA_POR[0] + ":" + FICOU[0] + "," + FICA_POR[1] + ":"
                + FICOU[1] + "," + FICA_POR[2] + ":" + FICOU[2] + "," + FICA_POR[3] + ":" + FICOU[3] + " quedas_posicao_conferida=" + conferidos + " queda_desvio_max="
                + Math.round(desvioMaximo * 1000.0f) / 1000.0f + " quedas_linhas_recusadas=" + linhasRecusadas + " quedas_estado_pela_entrada="
                + estadoPelaEntrada + " quedas_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " quedas_ultima_falha=" + ultimaFalha);
    }

    static Map<String, List<Clipe>> lerTabela(List<String> linhas) {
        Map<String, List<Clipe>> lidas = new LinkedHashMap<>();
        for (String linha : linhas) {
            String[] c = linha.trim().split("\\|");
            if (c.length != 6 && c.length != 7 || c[0].isEmpty() || c[0].length() > 64 || !GoreEvento.quedaValida(c[0]) || c[2].isEmpty()) {
                continue;
            }
            GoreAtropelo.Linha carro = c.length == 7 ? GoreAtropelo.Linha.ler(c[6]) : null;
            GoreSequencia.Linha seq = c.length == 7 && carro == null ? GoreSequencia.Linha.ler(c[6]) : null;
            if (c.length == 7 && carro == null && seq == null) {
                continue;
            }
            try {
                int indice = Integer.parseInt(c[1]);
                float duracao = Float.parseFloat(c[3]);
                float batida = Float.parseFloat(c[4]);
                if (indice < 0 || !(duracao > 0.0f) || !(batida >= 0.0f || (carro != null || seq != null && GoreSequencia.FAMILIA_CAMBALEIO.equals(seq.desfecho()))
                        && batida == -1.0f) || batida > duracao
                        || carro != null && carro.contato() >= duracao) {
                    continue;
                }
                List<Clipe> lista = lidas.get(c[0]);
                int esperado = lista == null ? 0 : lista.size();
                if (indice != esperado || esperado >= CLIPES_MAXIMOS) {
                    continue;
                }
                lidas.computeIfAbsent(c[0], k -> new ArrayList<>()).add(new Clipe(c[0], indice, c[2], duracao, batida, Boolean.parseBoolean(c[5]), carro, seq));
            } catch (RuntimeException erro) {
                continue;
            }
        }
        for (Map.Entry<String, List<Clipe>> e : lidas.entrySet()) {
            e.setValue(List.copyOf(e.getValue()));
        }
        return Collections.unmodifiableMap(lidas);
    }

    static Map<String, List<Clipe>> casas() {
        Map<String, List<Clipe>> prontas = casas;
        if (prontas != null) {
            return prontas;
        }
        synchronized (GoreQuedas.class) {
            if (casas == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(TABELA);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhar(erro);
                }
                Map<String, List<Clipe>> lidas = lerTabela(linhas);
                linhasRecusadas = linhas.stream().filter(l -> !l.isBlank()).count() - lidas.values().stream().mapToLong(List::size).sum();
                estadoPelaEntrada = linhasComEstadoPelaEntrada(lidas);
                casas = lidas;
            }
            return casas;
        }
    }

    static long linhasComEstadoPelaEntrada(Map<String, List<Clipe>> tabela) {
        return tabela.values().stream().flatMap(List::stream).filter(c -> c.seq() != null && !c.seq().estado().equals(c.seq().estadoDoCampo()))
                .count();
    }

    static void usarTabela(Map<String, List<Clipe>> tabela) {
        casas = tabela;
        SACOS.clear();
        TRAJETOS.clear();
    }

    static Indice indice() {
        Map<String, List<Clipe>> tabela = casas();
        Indice pronto = indice;
        if (pronto != null && pronto.de() == tabela) {
            return pronto;
        }
        List<Clipe> lista = new ArrayList<>();
        Map<String, List<Integer>> grupos = new LinkedHashMap<>();
        for (List<Clipe> clipes : tabela.values()) {
            for (Clipe c : clipes) {
                if (c.seq() != null) {
                    grupos.computeIfAbsent(chaveDoGrupo(c.seq().familia(), c.seq().desfecho(), c.seq().golpe()), k -> new ArrayList<>())
                            .add(lista.size());
                }
                lista.add(c);
            }
        }
        Map<String, int[]> prontos = new java.util.HashMap<>();
        grupos.forEach((k, v) -> prontos.put(k, v.stream().mapToInt(Integer::intValue).toArray()));
        pronto = new Indice(tabela, List.copyOf(lista), Map.copyOf(prontos));
        indice = pronto;
        return pronto;
    }

    static Clipe clipe(String casa, int indice) {
        List<Clipe> lista = casa == null ? null : casas().get(casa);
        return lista == null || indice < 0 || indice >= lista.size() ? null : lista.get(indice);
    }

    static Clipe clipeMarcado(IsoZombie zumbi) {
        String casa = GoreGolpe.casaDaQueda(zumbi);
        String indice = GoreGolpe.clipeDaQueda(zumbi);
        if (casa.isEmpty() || indice.isEmpty()) {
            return null;
        }
        try {
            return clipe(casa, Integer.parseInt(indice));
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static int escolherIndice(String casa, int quantos, long semente, IntPredicate cabe) {
        if (quantos <= 0) {
            return -1;
        }
        int[] todos = new int[quantos];
        for (int i = 0; i < quantos; i++) {
            todos[i] = i;
        }
        return tirar("queda|" + casa, todos, semente, cabe);
    }

    static int tirar(String chave, int[] candidatos, long semente, IntPredicate cabe) {
        if (candidatos.length == 0) {
            return -1;
        }
        Saco saco = SACOS.compute(chave, (k, s) -> s != null && Arrays.equals(s.conjunto, candidatos) ? s : new Saco(candidatos.clone()));
        synchronized (saco) {
            if (saco.usados >= saco.ordem.length) {
                embaralhar(saco, semente);
            }
            for (int i = saco.usados; i < saco.ordem.length; i++) {
                int c = saco.ordem[i];
                if (cabe.test(c)) {
                    System.arraycopy(saco.ordem, saco.usados, saco.ordem, saco.usados + 1, i - saco.usados);
                    saco.ordem[saco.usados] = c;
                    saco.usados++;
                    saco.ultimo = c;
                    TIRADA.get()[0] = saco.usados;
                    TIRADA.get()[1] = saco.ordem.length;
                    return c;
                }
            }
            for (int i = saco.usados - 1; i >= 0; i--) {
                int c = saco.ordem[i];
                if (cabe.test(c)) {
                    saco.ultimo = c;
                    TIRADA.get()[0] = 0;
                    TIRADA.get()[1] = saco.ordem.length;
                    return c;
                }
            }
            return -1;
        }
    }

    static void embaralhar(Saco saco, long semente) {
        int[] o = saco.ordem;
        for (int i = o.length - 1; i > 0; i--) {
            int j = Math.min(i, (int) (GoreSemente.uniforme(semente, 500 + i) * (i + 1)));
            int v = o[i];
            o[i] = o[j];
            o[j] = v;
        }
        if (o.length > 1 && o[0] == saco.ultimo) {
            int j = 1 + Math.min(o.length - 2, (int) (GoreSemente.uniforme(semente, 499) * (o.length - 1)));
            o[0] = o[j];
            o[j] = saco.ultimo;
        }
        saco.usados = 0;
    }

    static Escolha escolherEntre(IsoZombie zumbi, Indice indice, int[] ids, String chave, long semente) {
        return escolherEntre(zumbi, indice, ids, chave, semente, Float.NaN, Float.NaN, Float.NaN);
    }

    static Escolha escolherEntre(IsoZombie zumbi, Indice indice, int[] ids, String chave, long semente, float xDoDono, float yDoDono,
                                 float anguloDoDono) {
        try {
            if (indice == null || ids == null || ids.length == 0) {
                semTabela++;
                return null;
            }
            boolean doDono = !Float.isNaN(xDoDono) && !Float.isNaN(yDoDono) && !Float.isNaN(anguloDoDono);
            float angulo = doDono ? anguloDoDono : zumbi.getAnimAngleRadians();
            float x = doDono ? xDoDono : zumbi.getX();
            float y = doDono ? yDoDono : zumbi.getY();
            int z = (int) Math.floor(zumbi.getZ());
            List<Clipe> todas = indice.todas();
            float alcance = 0.0f;
            for (int id : ids) {
                alcance = Math.max(alcance, GoreCaminho.chaoDo(todas.get(id)).alcance());
            }
            GoreCaminho.Mundo mundo;
            long relogioDoMundo = GoreTempo.comecar();
            try {
                mundo = GoreCaminho.mundo(null, x, y, alcance);
            } finally {
                GoreTempo.terminar("queda_mundo", relogioDoMundo);
            }
            GoreMemoriaDaQueda guardado = GoreMemoriaDaQueda.pegar(mundo);
            try {
                return escolherNoMundo(guardado == null ? mundo : guardado, indice, ids, chave, semente, x, y, z, angulo, doDono);
            } finally {
                if (guardado != null) {
                    guardado.soltar();
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    static Escolha escolherNoMundo(GoreCaminho.Mundo mundo, Indice indice, int[] ids, String chave, long semente, float x, float y, int z,
                                   float angulo, boolean doDono) {
        List<Clipe> todas = indice.todas();
        Conferencia conferencia = CONFERENCIA.get();
        conferencia.limpar();
        conferencia.feita = true;
        conferencia.doDono = doDono;
        conferencia.x = x;
        conferencia.y = y;
        conferencia.z = z;
        conferencia.angulo = angulo;
        GoreCaminho.Resultado r = new GoreCaminho.Resultado();
        GoreCaminho.Evento evento = new GoreCaminho.Evento();
        Map<Integer, float[]> destinos = new java.util.HashMap<>();
        int i;
        long relogioDoGore = GoreTempo.comecar();
        try {
        i = tirar(chave, ids, semente, k -> {
            conferencia.testados++;
            if (!GoreCaminho.conferirNoEvento(evento, mundo, todas.get(k), x, y, z, angulo, 0.0f, r)) {
                if (r.motivo >= 0) {
                    conferencia.motivo = r.motivo;
                    conferencia.barraX = r.barraX;
                    conferencia.barraY = r.barraY;
                }
                return false;
            }
            destinos.put(k, new float[] {r.x, r.y, r.z});
            return true;
        });
        } finally {
            GoreTempo.terminar("queda_conferir", relogioDoGore);
        }
        conferencia.tetou = evento.tetou;
        if (i < 0) {
            semEspaco++;
            return null;
        }
        escolhas++;
        int[] tirada = TIRADA.get();
        float[] d = destinos.get(i);
        return new Escolha(todas.get(i), d[0], d[1], (int) d[2], tirada[0], tirada[1]);
    }

    static final class Conferencia {
        boolean feita;
        boolean doDono;
        boolean tetou;
        float x;
        float y;
        int z;
        float angulo;
        int testados;
        int motivo;
        int barraX;
        int barraY;

        void limpar() {
            feita = false;
            doDono = false;
            tetou = false;
            testados = 0;
            motivo = -1;
            barraX = Integer.MIN_VALUE;
            barraY = Integer.MIN_VALUE;
        }
    }

    private static final ThreadLocal<Conferencia> CONFERENCIA = ThreadLocal.withInitial(Conferencia::new);

    static Conferencia conferencia() {
        return CONFERENCIA.get();
    }

    static float[] girar(float[] local, float angulo) {
        float[] mundo = new float[local.length];
        double giro = angulo + Math.PI / 2.0;
        float c = (float) Math.cos(giro);
        float s = (float) Math.sin(giro);
        float escala = AdvancedAnimator.motionScale;
        for (int i = 0; i + 1 < local.length; i += 2) {
            float lx = local[i];
            float ly = local[i + 1];
            mundo[i] = -(lx * c - ly * s) * escala;
            mundo[i + 1] = -(lx * s + ly * c) * escala;
        }
        return mundo;
    }

    static float[] trajetoDe(String clipe) {
        return TRAJETOS.computeIfAbsent(clipe, GoreQuedas::trajetoDoClipe);
    }

    private static float[] trajetoDoClipe(String clipe) {
        AnimationClip animacao = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(clipe);
        return animacao == null ? new float[0] : trajetoDoClipe(animacao);
    }

    static float[] trajetoDoClipe(AnimationClip animacao) {
        try {
            int[] espelho = GoreEspelho.tabelaDoClipe(animacao);
            GoreCompacto compacto = GoreCompacto.de(animacao);
            if (compacto != null) {
                return trajetoCompacto(compacto, espelho);
            }
            Integer raiz = GorePose.indiceDoOsso(GorePose.OSSO_DEFERIDO);
            if (raiz == null) {
                raiz = indiceNoClipe(animacao);
            }
            Keyframe[] quadros = raiz == null || raiz >= 60 ? null : animacao.getBoneFramesAt(raiz);
            if (quadros == null) {
                return new float[0];
            }
            if (espelho != null) {
                Keyframe[] refletidos = new Keyframe[quadros.length];
                for (int k = 0; k < quadros.length; k++) {
                    refletidos[k] = GoreEspelho.refletir(new Keyframe(quadros[k].position, quadros[k].rotation, quadros[k].scale), espelho, raiz);
                }
                quadros = refletidos;
            }
            return trajeto(quadros);
        } catch (Throwable erro) {
            falhar(erro);
            return new float[0];
        }
    }

    static Integer indiceNoClipe(AnimationClip animacao) {
        for (Keyframe k : animacao.getKeyframes()) {
            if (GorePose.OSSO_DEFERIDO.equals(k.boneName)) {
                return k.bone;
            }
        }
        return null;
    }

    static float[] trajetoCompacto(GoreCompacto compacto, int[] espelho) {
        int raiz = -1;
        for (int i = 0; i < GoreCompacto.OSSOS; i++) {
            if (GorePose.OSSO_DEFERIDO.equals(compacto.nomes[i])) {
                raiz = i;
                break;
            }
        }
        if (raiz < 0 || compacto.quantos[raiz] == 0) {
            return new float[0];
        }
        int n = compacto.quantos[raiz];
        float[] tempos = compacto.tempos[raiz];
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        float[] pontos = new float[n * 2];
        float x0 = 0.0f;
        float y0 = 0.0f;
        for (int k = 0; k < n; k++) {
            compacto.amostrar(GoreEspelho.par(raiz, espelho), tempos[k], true, p, q, s);
            GoreEspelho.refletir(espelho, raiz, p, null, null);
            if (k == 0) {
                x0 = p.x;
                y0 = p.y;
            }
            pontos[k * 2] = p.x - x0;
            pontos[k * 2 + 1] = p.y - y0;
        }
        return pontos;
    }

    static int registrarEspelhos() {
        java.util.Set<String> originais = new java.util.LinkedHashSet<>();
        for (List<Clipe> lista : casas().values()) {
            for (Clipe c : lista) {
                if (c.nome().endsWith(GoreEspelho.SUFIXO)) {
                    originais.add(c.nome().substring(0, c.nome().length() - GoreEspelho.SUFIXO.length()));
                }
            }
        }
        return originais.isEmpty() ? 0 : GoreEspelho.registrarNoJogo(originais);
    }

    static float[] trajeto(Keyframe[] quadros) {
        if (quadros.length == 0) {
            return new float[0];
        }
        float x0 = quadros[0].position.x;
        float y0 = quadros[0].position.y;
        float[] pontos = new float[quadros.length * 2];
        for (int k = 0; k < quadros.length; k++) {
            pontos[k * 2] = quadros[k].position.x - x0;
            pontos[k * 2 + 1] = quadros[k].position.y - y0;
        }
        return pontos;
    }

    static void guardarDestino(IsoZombie zumbi, float x, float y, int z) {
        DESTINOS.put(zumbi, new float[] {x, y, z});
    }

    static float[] ondeFicaOCadaver(float x, float y, float[] destino, int fica) {
        return destino == null || fica >= 0 ? new float[] {x, y} : new float[] {destino[0], destino[1]};
    }

    static void esquecerDestino(IsoZombie zumbi) {
        DESTINOS.remove(zumbi);
    }

    static void levar(IsoZombie zumbi) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                levarAteODestino(zumbi);
            } finally {
                if (GameServer.server) {
                    GoreGolpe.esquecerQuedaNoServidor(zumbi);
                }
            }
        } finally {
            GoreTempo.terminar("morte_queda_levar", relogioDoGore);
        }
    }

    private static void levarAteODestino(IsoZombie zumbi) {
        Clipe clipe = clipeMarcado(zumbi);
        if (clipe != null) {
            zumbi.setFallOnFront(clipe.brucos());
        }
        float[] destino = DESTINOS.remove(zumbi);
        if (!GoreRede.autoridade() || destino == null) {
            if (GameServer.server) {
                GoreRegistro.queda("srv_corpo", zumbi, zumbi.getX(), zumbi.getY(), "resultado=sem_destino");
            }
            return;
        }
        float x = zumbi.getX();
        float y = zumbi.getY();
        int z = (int) Math.floor(zumbi.getZ());
        String desvio = "|servidor=" + GoreRegistro.pos(x, y) + "|desvio=" + GoreRegistro.num((float) Math.hypot(destino[0] - x, destino[1] - y));
        float maximo = levarMaximo(clipe);
        int fica = porQueFica(GoreCaminho.mundo(null, x, y, maximo + 1.0f), x, y, z, destino, GoreQuedas::malhaDoJogo, maximo);
        if (fica >= 0) {
            FICOU[fica]++;
            GoreRegistro.queda("srv_corpo", zumbi, destino[0], destino[1], "resultado=fica_" + FICA_POR[fica] + desvio);
            return;
        }
        GoreRegistro.queda("srv_corpo", zumbi, destino[0], destino[1], "resultado=levado" + desvio);
        float[] fim = ondeFicaOCadaver(x, y, destino, fica);
        zumbi.setX(zumbi.setLastX(zumbi.setNextX(fim[0])));
        zumbi.setY(zumbi.setLastY(zumbi.setNextY(fim[1])));
        noDestino++;
        levados++;
    }

    interface Malha {
        boolean bate(float x0, float y0, float x1, float y1, int z);
    }

    static boolean malhaDoJogo(float x0, float y0, float x1, float y1, int z) {
        return PolygonalMap2.instance != null && PolygonalMap2.instance.lineClearCollide(x0, y0, x1, y1, z, null, false, true);
    }

    static int porQueFica(GoreCaminho.Mundo m, float x, float y, int z, float[] destino, Malha malha) {
        return porQueFica(m, x, y, z, destino, malha, LEVAR_MAXIMO);
    }

    static float levarMaximo(Clipe clipe) {
        if (clipe == null || clipe.carro() == null) {
            return LEVAR_MAXIMO;
        }
        GoreCaminho.Chao chao = GoreCaminho.chaoDo(clipe);
        return Math.max(LEVAR_MAXIMO, (chao == null ? 0.0f : chao.alcance()) + FOLGA_DO_CARRO);
    }

    static int porQueFica(GoreCaminho.Mundo m, float x, float y, int z, float[] destino, Malha malha, float maximo) {
        if (Math.hypot(destino[0] - x, destino[1] - y) > maximo) {
            return 0;
        }
        int andar = (int) destino[2];
        if (andar != SEM_ANDAR && andar != z) {
            return 2;
        }
        if (GoreCaminho.segmento(m, x, y, destino[0], destino[1], z) >= 0) {
            return 1;
        }
        return malha.bate(x, y, destino[0], destino[1], z) ? 3 : -1;
    }

    static void conferirPosicao(IsoZombie zumbi, float x, float y) {
        float[] destino = DESTINOS.remove(zumbi);
        if (destino == null) {
            return;
        }
        float dx = destino[0] - x;
        float dy = destino[1] - y;
        conferidos++;
        desvioMaximo = Math.max(desvioMaximo, (float) Math.sqrt(dx * dx + dy * dy));
        GoreRegistro.queda("cli_fim", zumbi, destino[0], destino[1], null);
    }

    public static String clipeNoNo(String sorteado, Object no, Object camada) {
        try {
            if (!GoreChave.ligado() || !(no instanceof AnimNode fonte) || !(camada instanceof AnimLayer cam)
                    || cam.getVariableSource() == null) {
                return sorteado;
            }
            String escolhido = clipeDoNo(fonte, cam.getVariableSource().getVariableString(VARIAVEL_DO_CLIPE));
            if (escolhido == null) {
                return sorteado;
            }
            trocadosNoNo++;
            return escolhido;
        } catch (RuntimeException erro) {
            falhar(erro);
            return sorteado;
        }
    }

    static String clipeDoNo(AnimNode fonte, String texto) {
        if (fonte.name == null || !fonte.name.startsWith(PREFIXO_DO_NO) || fonte.name.startsWith(PREFIXO_DO_RASTEJO) || texto == null
                || texto.isEmpty()) {
            return null;
        }
        int indice;
        try {
            indice = Integer.parseInt(texto);
        } catch (NumberFormatException erro) {
            return null;
        }
        String escolhido = indice == 0 ? fonte.animName
                : indice > 0 && indice - 1 < fonte.alternateAnims.size() ? fonte.alternateAnims.get(indice - 1) : null;
        return escolhido == null || escolhido.isEmpty() ? null : escolhido;
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
