package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntPredicate;
import org.joml.Vector3f;
import se.krka.kahlua.vm.KahluaTable;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.ServerMap;
import zombie.network.packets.hit.VehicleHit;
import zombie.vehicles.BaseVehicle;
import zombie.vehicles.VehicleManager;

public final class GoreAtropelo {
    static final String COMANDO = "atropelo";
    static final int VERSAO = 1;
    static final String TABELA_DOS_VEICULOS = "media/SMBGORE/veiculos.txt";
    static final float LIMITE_DO_PACOTE = 2.0f;
    static final float KMH_POR_MS = 3.6f;
    static final long CONTATO_PERSISTENTE_MS = 3500L;
    static final long PRAZO_DO_DONO_MS = 400L;
    static final long FOLGA_DO_FIM_MS = 1500L;
    static final float MEIA_LARGURA_PADRAO = 0.8f;
    static final float CARRO_PERTO = 8.0f;
    static final float JOGADOR_PERTO = 60.0f;
    static final float ENTRADA_MAXIMA = 0.5f;
    static final float GIRO_MAXIMO = 1.7453293f;
    static final float[] NIVEIS = {0.0f, 0.4f, 0.75f, 1.0f};
    static final List<String> LATERAIS = List.of("centro", "meio", "quina", "raspao");
    static final List<String> FAMILIAS = List.of("atropelo", "encostada");
    static final List<String> FORMAS = List.of("capo", "alta", "reta", "baixa");
    static final List<String> GOLPES = List.of("mata", "derruba", "cambaleio");
    static final List<String> DESFECHOS = List.of("morre", "cai_e_levanta", "vive");
    static final List<String> ESTADOS = List.of("parado", "andando", "correndo");
    static final List<String> DIRECOES = List.of("frente", "costas", "lado");
    static final Map<String, List<String>> FORMAS_PERTO = Map.of("capo", List.of("capo", "alta", "reta"), "alta",
            List.of("alta", "capo", "reta"), "reta", List.of("reta", "alta", "capo"), "baixa", List.of("baixa", "capo", "alta", "reta"));
    private static final AtomicLong SEQUENCIA = new AtomicLong();
    private static final Map<IsoZombie, Episodio> EPISODIOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Antes> ANTES = new ThreadLocal<>();
    private static volatile Map<String, String[]> veiculos;
    private static volatile Catalogo catalogo;
    private static volatile long medidas;
    private static volatile long decididos;
    private static volatile long escolhidosNoServidor;
    private static volatile long recebidosDoDono;
    private static volatile long enviadosPeloDono;
    private static volatile long aplicadosNoCliente;
    private static volatile long corrigidos;
    private static volatile long confirmados;
    private static volatile long reservas;
    private static volatile long esperando;
    private static volatile long persistentes;
    private static volatile long semClipe;
    private static volatile long semForma;
    private static volatile long encerrados;
    private static volatile long alinhados;
    private static volatile float entradaMaxima;
    private static volatile float atrasoMaximo;
    private static volatile long giros;
    private static volatile long girosGrandes;
    private static volatile long mortesAdiadas;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreAtropelo() {
    }

    record Linha(String familia, String forma, String golpe, String desfecho, String estado, String direcao, int lateral, char lado,
                 boolean freio, float kmh, float vmin, float vmax, float escala, float contato, float separa, boolean espelho,
                 float[] comeca) {
        static final List<String> CHAVES = List.of("familia", "forma", "golpe", "desfecho", "estado", "direcao", "lateral",
                "lado", "freio", "espelho", "kmh", "vmin", "vmax", "escala", "contato", "separa");

        static Linha ler(String texto) {
            if (texto == null || texto.isEmpty() || texto.length() > 400) {
                return null;
            }
            Map<String, String> m = new HashMap<>();
            for (String par : texto.split(";")) {
                int i = par.indexOf('=');
                if (i <= 0 || m.put(par.substring(0, i), par.substring(i + 1)) != null) {
                    return null;
                }
            }
            if (!m.keySet().containsAll(CHAVES)) {
                return null;
            }
            try {
                String familia = m.get("familia");
                String forma = m.get("forma");
                String golpe = m.get("golpe");
                String desfecho = m.get("desfecho");
                String estado = m.get("estado");
                String direcao = m.get("direcao");
                int lateral = LATERAIS.indexOf(m.get("lateral"));
                String lado = m.get("lado");
                String freio = m.get("freio");
                String espelho = m.get("espelho");
                float kmh = numero(m.get("kmh"));
                float vmin = numero(m.get("vmin"));
                float vmax = numero(m.get("vmax"));
                float escala = numero(m.get("escala"));
                float contato = numero(m.get("contato"));
                float separa = numero(m.get("separa"));
                float[] comeca = m.containsKey("comeca") ? pares(m.get("comeca")) : new float[0];
                if (!FAMILIAS.contains(familia) || !FORMAS.contains(forma) || !GOLPES.contains(golpe) || !DESFECHOS.contains(desfecho)
                        || !ESTADOS.contains(estado) || !DIRECOES.contains(direcao) || lateral < 0 || !("e".equals(lado) || "d".equals(lado))
                        || !("0".equals(freio) || "1".equals(freio)) || !("0".equals(espelho) || "1".equals(espelho))
                        || !(vmin > 0.0f) || !(vmin <= kmh) || !(kmh <= vmax) || !(vmax <= 400.0f) || !(escala > 0.5f) || !(escala < 2.0f)
                        || !(contato >= 0.0f) || !(separa >= contato) || comeca == null) {
                    return null;
                }
                return new Linha(familia, forma, golpe, desfecho, estado, direcao, lateral, lado.charAt(0), "1".equals(freio), kmh, vmin,
                        vmax, escala, contato, separa, "1".equals(espelho), comeca);
            } catch (NumberFormatException erro) {
                return null;
            }
        }

        private static float[] pares(String texto) {
            String[] itens = texto.split(",");
            if (itens.length == 0 || itens.length > 8) {
                return null;
            }
            float[] v = new float[itens.length * 2];
            for (int i = 0; i < itens.length; i++) {
                String[] par = itens[i].split(":");
                if (par.length != 2) {
                    return null;
                }
                v[i * 2] = numero(par[0]);
                v[i * 2 + 1] = numero(par[1]);
                if (!(v[i * 2] > 0.5f) || !(v[i * 2] < 2.0f) || !(v[i * 2 + 1] > 0.0f) || !(v[i * 2 + 1] < 400.0f)) {
                    return null;
                }
            }
            return v;
        }

        private static float numero(String texto) {
            float v = Float.parseFloat(texto == null ? "x" : texto);
            if (Float.isNaN(v) || Float.isInfinite(v)) {
                throw new NumberFormatException(texto);
            }
            return v;
        }

        boolean vive() {
            return "cambaleio".equals(golpe);
        }
    }

    record Batida(String forma, float kmh, String estado, String direcao, float lateral, char lado, boolean freio, boolean morto,
                  float escala) {
    }

    record Escolha(GoreQuedas.Clipe clipe, float x, float y, int z, GoreQuedas.Clipe batida, float corte, float angulo) {
    }

    static final class Catalogo {
        final Map<String, List<GoreQuedas.Clipe>> origem;
        final List<GoreQuedas.Clipe> carros = new ArrayList<>();
        final Map<String, Float> inicioDoAtropelo = new HashMap<>();
        final Map<String, java.util.TreeMap<Float, Float>> inicioPorEscala = new HashMap<>();
        int conflitosDoInicio;
        float fimDaEncostada = -1.0f;
        float minimoDaEncostada = Float.MAX_VALUE;

        Catalogo(Map<String, List<GoreQuedas.Clipe>> tabela) {
            origem = tabela;
            for (List<GoreQuedas.Clipe> lista : tabela.values()) {
                for (GoreQuedas.Clipe c : lista) {
                    Linha l = c.carro();
                    if (l == null) {
                        continue;
                    }
                    carros.add(c);
                    java.util.TreeMap<Float, Float> porEscala = inicioPorEscala.computeIfAbsent(l.forma(), k -> new java.util.TreeMap<>());
                    for (int i = 0; i + 1 < l.comeca().length; i += 2) {
                        Float antes = porEscala.putIfAbsent(l.comeca()[i], l.comeca()[i + 1]);
                        if (antes != null && Math.abs(antes - l.comeca()[i + 1]) > 1.0e-4f) {
                            conflitosDoInicio++;
                        }
                    }
                    if ("atropelo".equals(l.familia())) {
                        inicioDoAtropelo.merge(l.forma(), l.kmh(), Math::min);
                    } else {
                        fimDaEncostada = Math.max(fimDaEncostada, l.kmh());
                        minimoDaEncostada = Math.min(minimoDaEncostada, l.vmin());
                    }
                }
            }
        }
    }

    static final class Episodio {
        final short carro;
        final long inicio;
        long id;
        boolean decidido;
        boolean dono;
        long prazo;
        String golpe = "";
        String casa = "";
        int indice = -1;
        long fim;
        Batida medida;
        long semente;
        boolean fisicaAntes;
        boolean marcou;
        GoreQuedas.Clipe origem;
        GoreQuedas.Clipe batida;
        float corte = -1.0f;
        long corteMs;
        boolean trocou;
        boolean adiouMorte;

        Episodio(short carro, long inicio) {
            this.carro = carro;
            this.inicio = inicio;
        }
    }

    record Antes(IsoZombie zumbi, boolean staggerBack, boolean knockedDown, boolean becomeCrawler, float unbalanced) {
    }

    static String contagem() {
        Catalogo c = catalogo;
        return "atropelo_clipes=" + (c == null ? 0 : c.carros.size()) + " atropelo_inicio_em_conflito=" + (c == null ? 0 : c.conflitosDoInicio)
                + " atropelo_veiculos=" + (veiculos == null ? 0 : veiculos.size())
                + " atropelo_medidas=" + medidas + " atropelo_decididos=" + decididos + " atropelo_do_servidor=" + escolhidosNoServidor
                + " atropelo_do_dono=" + recebidosDoDono + " atropelo_enviados_pelo_dono=" + enviadosPeloDono + " atropelo_aplicados_no_cliente="
                + aplicadosNoCliente + " atropelo_confirmados=" + confirmados + " atropelo_corrigidos=" + corrigidos
                + " atropelo_reservas=" + reservas + " atropelo_esperando=" + esperando + " atropelo_persistentes=" + persistentes
                + " atropelo_sem_clipe=" + semClipe + " atropelo_sem_forma=" + semForma + " atropelo_encerrados=" + encerrados
                + " atropelo_alinhados=" + alinhados + " atropelo_entrada_max=" + Math.round(entradaMaxima * 1000.0f) / 1000.0f
                + " atropelo_atraso_max=" + Math.round(atrasoMaximo * 1000.0f) / 1000.0f + " atropelo_giros=" + giros
                + " atropelo_giros_grandes=" + girosGrandes + " atropelo_mortes_adiadas=" + mortesAdiadas
                + " atropelo_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " atropelo_ultima_falha=" + ultimaFalha);
    }

    static Catalogo catalogo() {
        Map<String, List<GoreQuedas.Clipe>> tabela = GoreQuedas.casas();
        Catalogo pronto = catalogo;
        if (pronto != null && pronto.origem == tabela) {
            return pronto;
        }
        pronto = new Catalogo(tabela);
        catalogo = pronto;
        return pronto;
    }

    static Map<String, String[]> lerVeiculos(List<String> linhas) {
        Map<String, String[]> lidos = new LinkedHashMap<>();
        for (String linha : linhas) {
            String[] c = linha.trim().split("\\|");
            if (c.length != 4 || c[0].isEmpty() || c[0].length() > 64 || !FORMAS.contains(c[1]) || !FORMAS.contains(c[2])) {
                continue;
            }
            try {
                float meia = Float.parseFloat(c[3]);
                if (meia > 0.2f && meia < 3.0f) {
                    lidos.put(c[0], new String[] {c[1], c[2], c[3]});
                }
            } catch (NumberFormatException erro) {
                continue;
            }
        }
        return Collections.unmodifiableMap(lidos);
    }

    static Map<String, String[]> veiculos() {
        Map<String, String[]> prontos = veiculos;
        if (prontos != null) {
            return prontos;
        }
        synchronized (GoreAtropelo.class) {
            if (veiculos == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(TABELA_DOS_VEICULOS);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhar(erro);
                }
                veiculos = lerVeiculos(linhas);
            }
            return veiculos;
        }
    }

    static void usarVeiculos(Map<String, String[]> tabela) {
        veiculos = tabela;
    }

    static int nivel(float lateral) {
        int melhor = 0;
        for (int i = 1; i < NIVEIS.length; i++) {
            if (Math.abs(lateral - NIVEIS[i]) < Math.abs(lateral - NIVEIS[melhor])) {
                melhor = i;
            }
        }
        return melhor;
    }

    static Batida medir(String forma, float kmh, float zx, float zy, float fx, float fy, float cx, float cy, float ux, float uy, float meia,
                        String estado, boolean freio, boolean morto, float escala) {
        float df = ux * fx + uy * fy;
        float lx = fy;
        float ly = -fx;
        float dl = ux * lx + uy * ly;
        String direcao = df <= -0.70710677f ? "frente" : df >= 0.70710677f ? "costas" : "lado";
        float px = zx - cx;
        float py = zy - cy;
        float ao = px * ux + py * uy;
        float qx = px - ao * ux;
        float qy = py - ao * uy;
        float lateral = (float) Math.sqrt(qx * qx + qy * qy) / Math.max(0.2f, meia);
        float centroNaEsquerda = -qx * lx - qy * ly;
        char lado = "lado".equals(direcao) ? dl > 0.0f ? 'd' : 'e' : centroNaEsquerda > 0.0f ? 'e' : 'd';
        return new Batida(forma, kmh, estado, direcao, lateral, lado, freio, morto, escala);
    }

    static float inicioDoAtropelo(Catalogo c, String forma, float escala) {
        for (String f : FORMAS_PERTO.getOrDefault(forma, List.of("capo", "alta", "reta"))) {
            java.util.TreeMap<Float, Float> porEscala = c.inicioPorEscala.get(f);
            if (porEscala == null || porEscala.isEmpty()) {
                continue;
            }
            Float melhor = null;
            for (Float e : porEscala.keySet()) {
                if (melhor == null || Math.abs(e - escala) < Math.abs(melhor - escala)) {
                    melhor = e;
                }
            }
            return porEscala.get(melhor);
        }
        return c.inicioDoAtropelo.getOrDefault(forma, c.inicioDoAtropelo.values().stream().min(Float::compare).orElse(-1.0f));
    }

    static String familia(Catalogo c, Batida b, long semente) {
        float inicio = inicioDoAtropelo(c, b.forma(), b.escala());
        if (c.minimoDaEncostada == Float.MAX_VALUE && inicio < 0.0f) {
            return null;
        }
        float minimo = c.minimoDaEncostada == Float.MAX_VALUE ? inicio : c.minimoDaEncostada;
        if (b.kmh() < minimo) {
            return null;
        }
        if (inicio < 0.0f || b.kmh() < inicio) {
            return c.minimoDaEncostada == Float.MAX_VALUE ? null : "encostada";
        }
        if (c.fimDaEncostada < 0.0f || b.kmh() > c.fimDaEncostada) {
            return "atropelo";
        }
        return GoreSemente.uniforme(semente, 610) < 0.5f ? "encostada" : "atropelo";
    }

    static float distanciaDaFaixa(Linha l, float kmh) {
        if (kmh >= l.vmin() && kmh <= l.vmax()) {
            return 0.0f;
        }
        return Math.min(Math.abs(kmh - l.vmin()), Math.abs(kmh - l.vmax())) / Math.max(1.0f, kmh);
    }

    static int pontos(Linha l, Batida b) {
        int n = nivel(b.lateral());
        int s = 0;
        if (l.direcao().equals(b.direcao())) {
            s += 64;
        }
        if (l.estado().equals(b.estado())) {
            s += 8;
        }
        s += 4 * (3 - Math.abs(l.lateral() - n));
        if (l.lateral() == 0 || n == 0 || l.lado() == b.lado()) {
            s += 6;
        }
        if (l.freio() == b.freio()) {
            s += 3;
        }
        if (b.morto() ? "morre".equals(l.desfecho()) : !"morre".equals(l.desfecho())) {
            s += 2;
        }
        if (Math.abs(l.escala() - b.escala()) < 0.05f) {
            s += 1;
        }
        return s;
    }

    static String formaComClipes(Catalogo c, String familia, String forma) {
        for (String f : FORMAS_PERTO.getOrDefault(forma, List.of("capo", "alta", "reta"))) {
            for (GoreQuedas.Clipe clipe : c.carros) {
                if (clipe.carro().familia().equals(familia) && clipe.carro().forma().equals(f)) {
                    return f;
                }
            }
        }
        return null;
    }

    static List<int[]> camadas(Catalogo c, String familia, Batida b) {
        String forma = formaComClipes(c, familia, b.forma());
        if (forma == null) {
            return List.of();
        }
        List<Integer> daForma = new ArrayList<>();
        float melhor = Float.MAX_VALUE;
        for (int i = 0; i < c.carros.size(); i++) {
            Linha l = c.carros.get(i).carro();
            if (l.familia().equals(familia) && l.forma().equals(forma)) {
                daForma.add(i);
                melhor = Math.min(melhor, distanciaDaFaixa(l, b.kmh()));
            }
        }
        Map<Integer, List<Integer>> porPontos = new java.util.TreeMap<>(Collections.reverseOrder());
        for (int i : daForma) {
            Linha l = c.carros.get(i).carro();
            if (distanciaDaFaixa(l, b.kmh()) <= melhor + 1.0e-4f) {
                porPontos.computeIfAbsent(pontos(l, b), k -> new ArrayList<>()).add(i);
            }
        }
        List<int[]> camadas = new ArrayList<>();
        for (List<Integer> ids : porPontos.values()) {
            camadas.add(ids.stream().mapToInt(Integer::intValue).toArray());
        }
        return camadas;
    }

    static int escolherId(Catalogo c, String familia, Batida b, long semente, boolean saco, IntPredicate cabe) {
        for (int[] ids : camadas(c, familia, b)) {
            int i;
            if (saco) {
                i = GoreQuedas.tirar("carro|" + familia + "|" + Arrays.hashCode(ids), ids, semente, cabe);
            } else {
                i = -1;
                int inicio = Math.min(ids.length - 1, (int) (GoreSemente.uniforme(semente, 620) * ids.length));
                for (int k = 0; k < ids.length && i < 0; k++) {
                    int id = ids[(inicio + k) % ids.length];
                    if (cabe.test(id)) {
                        i = id;
                    }
                }
            }
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    static Escolha escolher(IsoZombie zumbi, BaseVehicle carro, Batida b, long semente, boolean saco) {
        if (!GoreOpcoes.atropelo()) {
            return null;
        }
        Catalogo c = catalogo();
        String familia = familia(c, b, semente);
        if (familia == null) {
            return null;
        }
        float anguloDoZumbi = zumbi.getAnimAngleRadians();
        float[] rumo = rumoDoCarro(carro);
        float[] anguloDaBatida = {Float.NaN};
        float x = zumbi.getX();
        float y = zumbi.getY();
        int z = (int) Math.floor(zumbi.getZ());
        float alcance = 0.0f;
        for (GoreQuedas.Clipe k : c.carros) {
            if (k.carro().familia().equals(familia)) {
                alcance = Math.max(alcance, GoreCaminho.chaoDo(k).alcance());
            }
        }
        GoreCaminho.Mundo mundo = GoreCaminho.mundo(carro, x, y, alcance);
        GoreCaminho.Resultado r = new GoreCaminho.Resultado();
        GoreCaminho.Evento evento = new GoreCaminho.Evento();
        Map<Integer, float[]> destinos = new HashMap<>();
        List<GoreBatida.Tentada> tentadas = new ArrayList<>();
        int id = escolherId(c, familia, b, semente, saco, k -> {
            GoreQuedas.Clipe clipe = c.carros.get(k);
            float angulo = anguloDoClipe(clipe.carro(), rumo, anguloDoZumbi);
            if (Float.isNaN(angulo)) {
                girosGrandes++;
                return false;
            }
            if (!GoreCaminho.conferirNoEvento(evento, mundo, clipe, x, y, z, angulo, clipe.carro().contato(), r)) {
                if (r.motivo >= 0 && r.tempoDaBarra >= 0.0f) {
                    tentadas.add(new GoreBatida.Tentada(k, r.tempoDaBarra, r.motivo, r.motivo == GoreCaminho.NO_MOVEL
                            ? mundo.alturaDoMovel(r.barraX, r.barraY, r.barraZ) : Float.NaN));
                    if (Float.isNaN(anguloDaBatida[0])) {
                        anguloDaBatida[0] = angulo;
                    }
                }
                return false;
            }
            destinos.put(k, new float[] {r.x, r.y, r.z, angulo});
            return true;
        });
        if (id < 0) {
            float naBatida = Float.isNaN(anguloDaBatida[0]) ? anguloDoZumbi : anguloDaBatida[0];
            GoreBatida.Saida s = GoreBatida.cortar(c.carros, tentadas, x, y, naBatida);
            if (s != null) {
                decididos++;
                return new Escolha(s.origem(), s.destino()[0], s.destino()[1], z, s.batida(), s.corte(), naBatida);
            }
            semClipe++;
            return null;
        }
        float[] p = destinos.get(id);
        decididos++;
        return new Escolha(c.carros.get(id), p[0], p[1], (int) p[2], null, -1.0f, p[3]);
    }

    static float[] rumoDoCarro(BaseVehicle carro) {
        if (carro == null) {
            return null;
        }
        Vector3f v = carro.getLinearVelocity(new Vector3f());
        float vx = v.x;
        float vy = v.z;
        float n = (float) Math.sqrt(vx * vx + vy * vy);
        if (n < 0.05f) {
            Vector3f frente = carro.getForwardVector(new Vector3f());
            vx = frente.x;
            vy = frente.z;
            n = (float) Math.sqrt(vx * vx + vy * vy);
        }
        return n < 1.0e-4f ? null : new float[] {vx / n, vy / n};
    }

    static float anguloDoClipe(Linha l, float[] rumo, float anguloDoZumbi) {
        if (l == null || rumo == null) {
            return anguloDoZumbi;
        }
        float ux = rumo[0];
        float uy = rumo[1];
        float a;
        if ("frente".equals(l.direcao())) {
            a = (float) Math.atan2(-uy, -ux);
        } else if ("costas".equals(l.direcao())) {
            a = (float) Math.atan2(uy, ux);
        } else {
            float s = l.lado() == 'd' ? 1.0f : -1.0f;
            a = (float) Math.atan2(s * ux, -s * uy);
        }
        return Math.abs(diferenca(a, anguloDoZumbi)) > GIRO_MAXIMO ? Float.NaN : a;
    }

    static float diferenca(float a, float b) {
        double d = (a - b) % (2.0 * Math.PI);
        if (d > Math.PI) {
            d -= 2.0 * Math.PI;
        } else if (d < -Math.PI) {
            d += 2.0 * Math.PI;
        }
        return (float) d;
    }

    static void virar(IsoZombie zumbi, float angulo) {
        if (zumbi == null || Float.isNaN(angulo)) {
            return;
        }
        zumbi.setTargetAndCurrentDirection((float) Math.cos(angulo), (float) Math.sin(angulo));
        giros++;
    }

    static Batida medirNoJogo(IsoZombie zumbi, BaseVehicle carro, float velocidadeDoGolpe) {
        float kmh = Math.max(carro.getCurrentAbsoluteSpeedKmHour(), velocidadeDoGolpe * KMH_POR_MS);
        Vector3f v = carro.getLinearVelocity(new Vector3f());
        Vector3f frente = carro.getForwardVector(new Vector3f());
        float vx = v.x;
        float vy = v.z;
        float n = (float) Math.sqrt(vx * vx + vy * vy);
        boolean re = false;
        if (n < 0.05f) {
            vx = frente.x;
            vy = frente.z;
            n = (float) Math.sqrt(vx * vx + vy * vy);
        } else {
            re = vx * frente.x + vy * frente.z < 0.0f;
        }
        if (n < 1.0e-4f) {
            return null;
        }
        String[] dados = carro.getScript() == null ? null : veiculos().get(carro.getScript().getName());
        if (dados == null) {
            semForma++;
        }
        String forma = dados == null ? "capo" : dados[re ? 1 : 0];
        float meia = dados == null ? MEIA_LARGURA_PADRAO : Float.parseFloat(dados[2]);
        float[] f = GoreGolpe.frente(zumbi);
        if (f[0] == 0.0f && f[1] == 0.0f) {
            f = new float[] {-vx / n, -vy / n};
        }
        float movendo = GoreGolpe.movendo(zumbi);
        String estado = movendo <= 0.0f ? "parado" : movendo >= 1.0f ? "correndo" : "andando";
        medidas++;
        return medir(forma, kmh, zumbi.getX(), zumbi.getY(), f[0], f[1], carro.getX(), carro.getY(), vx / n, vy / n, meia, estado,
                carro.isBrakePedalPressed(), zumbi.isDead() || zumbi.getHealth() <= 0.0f, 1.0f);
    }

    static long semente(IsoZombie zumbi, BaseVehicle carro) {
        return GoreSemente.misturar(GoreRede.chave(zumbi), carro.getId(), 0x7A7, VERSAO, 11);
    }

    static void postura(IsoZombie zumbi, String golpe) {
        if ("cambaleio".equals(golpe)) {
            zumbi.setKnockedDown(false);
            zumbi.setStaggerBack(true);
        } else {
            zumbi.setStaggerBack(false);
            zumbi.setKnockedDown(true);
        }
    }

    static void restaurar(Antes a) {
        a.zumbi().setStaggerBack(a.staggerBack());
        a.zumbi().setKnockedDown(a.knockedDown());
        a.zumbi().setBecomeCrawler(a.becomeCrawler());
        a.zumbi().setUnbalancedLevel(a.unbalanced());
    }

    static void marcar(IsoZombie zumbi, Episodio e, Escolha escolha) {
        marcar(zumbi, e, escolha.clipe());
        virar(zumbi, escolha.angulo());
        anotarDecisao(zumbi, e, escolha);
        e.batida = escolha.batida();
        e.corte = escolha.corte();
        e.trocou = false;
        if (e.batida == null) {
            return;
        }
        e.corteMs = System.currentTimeMillis() + (long) (Math.max(0.0f, e.corte - escolha.clipe().carro().contato()) * 1000.0f);
        e.fim = Math.max(e.fim, e.corteMs + (long) (e.batida.duracao() * 1000.0f) + FOLGA_DO_FIM_MS);
        if (!GameServer.server) {
            GoreBatida.pedir(e.batida.nome());
        }
    }

    static void anotarDecisao(IsoZombie zumbi, Episodio e, Escolha escolha) {
        if (!GoreRegistro.ligado() || zumbi == null) {
            return;
        }
        GoreRegistro.anotar((GameServer.server ? "srv_" : "cli_") + "atropelo", "z=" + zumbi.getOnlineID() + "|clipe="
                + escolha.clipe().nome() + "|kmh=" + (e.medida == null ? "-" : GoreRegistro.num(e.medida.kmh())) + "|angulo="
                + (Float.isNaN(escolha.angulo()) ? "-" : GoreRegistro.num(escolha.angulo())) + "|destino="
                + GoreRegistro.pos(escolha.x(), escolha.y()) + "|batida=" + (escolha.batida() == null ? "-" : escolha.batida().nome()));
    }

    static void marcar(IsoZombie zumbi, Episodio e, GoreQuedas.Clipe clipe) {
        if (!e.marcou) {
            e.fisicaAntes = zumbi.usePhysicHitReaction();
            e.marcou = true;
        }
        e.origem = clipe;
        e.decidido = true;
        e.golpe = clipe.carro().golpe();
        e.casa = clipe.casa();
        e.indice = clipe.indice();
        e.fim = System.currentTimeMillis() + (long) (clipe.duracao() * 1000.0f) + FOLGA_DO_FIM_MS;
        postura(zumbi, e.golpe);
        GoreGolpe.marcarQueda(zumbi, clipe.casa(), clipe.indice());
    }

    public static void antesDaPostura(Object personagem) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (GoreChave.ligado() && GoreOpcoes.atropelo() && personagem instanceof IsoZombie zumbi) {
                ANTES.set(new Antes(zumbi, zumbi.isStaggerBack(), zumbi.isKnockedDown(), zumbi.isBecomeCrawler(), zumbi.getUnbalancedLevel()));
            }
        } finally {
            GoreTempo.terminar("atropelo_postura_antes", relogioDoGore);
        }
    }

    public static void depoisDaPostura(Object personagem, Object veiculo, float velocidade) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            Antes a = ANTES.get();
            ANTES.remove();
            try {
                if (GoreChave.ligado() && !GoreOpcoes.atropelo() && GoreRede.solo() && personagem instanceof IsoZombie semQueda
                        && veiculo instanceof BaseVehicle doContato) {
                    GorePneu.latariaSemEpisodio(doContato, semQueda, doContato.getCurrentAbsoluteSpeedKmHour());
                }
                if (!GoreChave.ligado() || !GoreOpcoes.atropelo() || GameServer.server || !(personagem instanceof IsoZombie zumbi) || !(veiculo instanceof BaseVehicle carro)
                        || a == null || a.zumbi() != zumbi || GoreQuedas.casas().isEmpty()) {
                    return;
                }
                long agora = System.currentTimeMillis();
                Episodio e = EPISODIOS.get(zumbi);
                if (e != null && e.carro == carro.getId() && agora - e.inicio < CONTATO_PERSISTENTE_MS) {
                    restaurar(a);
                    if (e.decidido) {
                        postura(zumbi, e.golpe);
                    }
                    persistentes++;
                    return;
                }
                Batida b = medirNoJogo(zumbi, carro, velocidade);
                Catalogo c = catalogo();
                long semente = semente(zumbi, carro);
                if (b == null || familia(c, b, semente) == null) {
                    return;
                }
                restaurar(a);
                e = new Episodio(carro.getId(), agora);
                e.medida = b;
                e.semente = semente;
                EPISODIOS.put(zumbi, e);
                if (GoreRede.solo()) {
                    Escolha escolha = escolher(zumbi, carro, b, semente, true);
                    if (escolha != null) {
                        marcar(zumbi, e, escolha);
                        GorePneu.lataria(carro, zumbi, b.kmh(), escolha.clipe(), nivel(b.lateral()));
                    }
                    return;
                }
                if (velocidade > LIMITE_DO_PACOTE) {
                    Escolha previa = escolher(zumbi, carro, b, semente, false);
                    if (previa != null) {
                        postura(zumbi, previa.clipe().carro().golpe());
                    }
                    e.prazo = agora + PRAZO_DO_DONO_MS * 4L;
                    esperando++;
                    return;
                }
                if (zumbi.isLocal()) {
                    Escolha escolha = escolher(zumbi, carro, b, semente, true);
                    if (escolha == null) {
                        return;
                    }
                    marcar(zumbi, e, escolha);
                    e.dono = true;
                    e.id = SEQUENCIA.incrementAndGet() ^ ((long) GoreRede.chave(zumbi) << 40);
                    IsoPlayer jogador = IsoPlayer.getInstance();
                    if (jogador != null) {
                        GoreRede.pedirAoServidor(jogador, COMANDO, tabela(zumbi, carro.getId(), e.id, escolha, true));
                        enviadosPeloDono++;
                    }
                    return;
                }
                e.prazo = agora + PRAZO_DO_DONO_MS;
                esperando++;
            } catch (Throwable erro) {
                if (a != null) {
                    restaurar(a);
                }
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("atropelo_postura_depois", relogioDoGore);
        }
    }

    static KahluaTable tabela(IsoZombie zumbi, short carro, long id, Escolha escolha, boolean dono) {
        KahluaTable t = GoreRede.tabela(zumbi);
        t.rawset("v", (double) VERSAO);
        t.rawset("ev", Long.toString(id));
        t.rawset("cv", (double) carro);
        t.rawset("q", escolha.clipe().casa());
        t.rawset("c", (double) escolha.clipe().indice());
        t.rawset("x", (double) escolha.x());
        t.rawset("y", (double) escolha.y());
        t.rawset("z", (double) escolha.z());
        t.rawset("dono", dono ? Boolean.TRUE : Boolean.FALSE);
        if (!Float.isNaN(escolha.angulo())) {
            t.rawset("a", (double) escolha.angulo());
        }
        if (escolha.batida() != null) {
            t.rawset("bq", escolha.batida().casa());
            t.rawset("bc", (double) escolha.batida().indice());
            t.rawset("bt", (double) escolha.corte());
        }
        return t;
    }

    record Aviso(int zumbi, long id, short carro, GoreQuedas.Clipe clipe, float x, float y, int z, boolean dono, GoreQuedas.Clipe batida,
                 float corte, float angulo) {
        Escolha escolha() {
            return new Escolha(clipe, x, y, z, batida, corte, angulo);
        }
    }

    static Aviso ler(KahluaTable t) {
        if (!(t.rawget("v") instanceof Double v) || v != VERSAO) {
            GoreRede.invalido("atropelo_versao");
            return null;
        }
        Integer zumbi = GoreRede.inteiro(t, "id", 0, Short.MAX_VALUE);
        Long id = GoreRede.semente(t, "ev");
        Integer carro = GoreRede.inteiro(t, "cv", Short.MIN_VALUE, Short.MAX_VALUE);
        String casa = GoreRede.texto(t, "q", 64);
        Integer indice = GoreRede.inteiro(t, "c", 0, GoreQuedas.CLIPES_MAXIMOS - 1);
        Float x = GoreRede.numero(t, "x", 0.0f, GoreEvento.MUNDO);
        Float y = GoreRede.numero(t, "y", 0.0f, GoreEvento.MUNDO);
        Integer z = GoreRede.inteiro(t, "z", -64, 64, GoreQuedas.SEM_ANDAR);
        if (zumbi == null || id == null || carro == null || casa == null || indice == null || x == null || y == null || z == null
                || !GoreEvento.quedaValida(casa) || !GoreRede.bandeira(t, "dono")) {
            GoreRede.invalido("atropelo_campo");
            return null;
        }
        GoreQuedas.Clipe clipe = GoreQuedas.clipe(casa, indice);
        if (clipe == null || clipe.carro() == null) {
            GoreRede.invalido("atropelo_clipe");
            return null;
        }
        boolean dono = Boolean.TRUE.equals(t.rawget("dono"));
        if (dono && !"encostada".equals(clipe.carro().familia())) {
            GoreRede.invalido("atropelo_dono_fora_da_encostada");
            return null;
        }
        GoreQuedas.Clipe batida = null;
        float corte = -1.0f;
        if (t.rawget("bq") != null || t.rawget("bc") != null || t.rawget("bt") != null) {
            String bq = GoreRede.texto(t, "bq", 64);
            Integer bc = GoreRede.inteiro(t, "bc", 0, GoreQuedas.CLIPES_MAXIMOS - 1);
            Float bt = GoreRede.numero(t, "bt", 0.0f, clipe.duracao());
            batida = bq == null || bc == null || !GoreEvento.quedaValida(bq) ? null : GoreQuedas.clipe(bq, bc);
            if (batida == null || bt == null || batida.carro() != null || dono) {
                GoreRede.invalido("atropelo_batida");
                return null;
            }
            corte = bt;
        }
        float angulo = Float.NaN;
        if (t.rawget("a") != null) {
            Float lido = GoreRede.numero(t, "a", -7.0f, 7.0f);
            if (lido == null) {
                GoreRede.invalido("atropelo_angulo");
                return null;
            }
            angulo = lido;
        }
        return new Aviso(zumbi, id, carro.shortValue(), clipe, x, y, z, dono, batida, corte, angulo);
    }

    public static void doServidor(Object pacote, Object personagem) {
        try {
            if (GoreChave.ligado() && !GoreOpcoes.atropelo() && GameServer.server && pacote instanceof VehicleHit semQueda
                    && personagem instanceof IsoZombie batido && semQueda.getVehicle() != null) {
                GorePneu.latariaSemEpisodio(semQueda.getVehicle(), batido, semQueda.getVehicle().getCurrentAbsoluteSpeedKmHour());
                return;
            }
            if (!GoreChave.ligado() || !GoreOpcoes.atropelo() || !GameServer.server || !(pacote instanceof VehicleHit batida) || !(personagem instanceof IsoZombie zumbi)
                    || GoreQuedas.casas().isEmpty()) {
                return;
            }
            BaseVehicle carro = batida.getVehicle();
            if (carro == null) {
                return;
            }
            GoreRastejo.anotarCarro(zumbi);
            long agora = System.currentTimeMillis();
            Episodio e = EPISODIOS.get(zumbi);
            if (e != null && e.carro == carro.getId() && agora - e.inicio < CONTATO_PERSISTENTE_MS) {
                if (e.decidido) {
                    postura(zumbi, e.golpe);
                }
                persistentes++;
                return;
            }
            Batida b = medirNoJogo(zumbi, carro, carro.getImpactVelocity());
            if (b == null) {
                return;
            }
            long semente = semente(zumbi, carro);
            Escolha escolha = escolher(zumbi, carro, b, semente, true);
            if (escolha == null) {
                return;
            }
            e = new Episodio(carro.getId(), agora);
            e.medida = b;
            e.semente = semente;
            e.id = SEQUENCIA.incrementAndGet();
            EPISODIOS.put(zumbi, e);
            marcar(zumbi, e, escolha);
            GorePneu.lataria(carro, zumbi, b.kmh(), escolha.clipe(), nivel(b.lateral()));
            if (zumbi.isDead()) {
                GoreQuedas.guardarDestino(zumbi, escolha.x(), escolha.y(), escolha.z());
            }
            escolhidosNoServidor++;
            GoreRede.entregar(zumbi.getX(), zumbi.getY(), COMANDO, tabela(zumbi, carro.getId(), e.id, escolha, false));
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static boolean doDono(Object jogador, KahluaTable t) {
        try {
            if (!GameServer.server || !GoreOpcoes.atropelo() || !(jogador instanceof IsoPlayer remetente)) {
                return false;
            }
            Aviso a = ler(t);
            if (a == null) {
                return false;
            }
            if (!a.dono()) {
                return GoreRede.invalido("atropelo_sem_dono");
            }
            IsoZombie zumbi = ServerMap.instance.zombieMap.get((short) a.zumbi());
            BaseVehicle carro = VehicleManager.instance == null ? null : VehicleManager.instance.getVehicleByID(a.carro());
            if (zumbi == null || carro == null || zumbi.isDead()) {
                return GoreRede.invalido("atropelo_sem_alvo");
            }
            if (zumbi.DistTo(carro) > CARRO_PERTO || remetente.DistTo(zumbi) > JOGADOR_PERTO) {
                return GoreRede.invalido("atropelo_longe");
            }
            long agora = System.currentTimeMillis();
            Episodio e = EPISODIOS.get(zumbi);
            if (e != null && e.decidido && agora - e.inicio < CONTATO_PERSISTENTE_MS) {
                return false;
            }
            e = new Episodio(a.carro(), agora);
            e.id = a.id();
            e.dono = true;
            EPISODIOS.put(zumbi, e);
            marcar(zumbi, e, a.escolha());
            GorePneu.lataria(carro, zumbi, carro.getCurrentAbsoluteSpeedKmHour(), a.clipe(), -1);
            recebidosDoDono++;
            GoreRede.entregar(zumbi.getX(), zumbi.getY(), COMANDO, t);
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    public static boolean noCliente(KahluaTable t) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreOpcoes.atropelo()) {
                    return false;
                }
                Aviso a = ler(t);
                if (a == null) {
                    return false;
                }
                IsoZombie zumbi = GoreRede.zumbi(t);
                if (zumbi == null) {
                    return false;
                }
                Episodio e = EPISODIOS.get(zumbi);
                if (e != null && e.id == a.id() && e.decidido) {
                    return true;
                }
                long agora = System.currentTimeMillis();
                if (e == null || e.carro != a.carro() || agora - e.inicio >= CONTATO_PERSISTENTE_MS) {
                    e = new Episodio(a.carro(), agora);
                    EPISODIOS.put(zumbi, e);
                }
                if (e.decidido) {
                    if (e.casa.equals(a.clipe().casa()) && e.indice == a.clipe().indice()) {
                        confirmados++;
                    } else {
                        corrigidos++;
                    }
                }
                e.id = a.id();
                e.dono = a.dono();
                marcar(zumbi, e, a.escolha());
                if (zumbi.isDead()) {
                    GoreQuedas.guardarDestino(zumbi, a.x(), a.y(), a.z());
                }
                aplicadosNoCliente++;
                return true;
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        } finally {
            GoreTempo.terminar("atropelo_cliente", relogioDoGore);
        }
    }

    public static void quadro() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            long agora = System.currentTimeMillis();
            List<Map.Entry<IsoZombie, Episodio>> vencidos = new ArrayList<>();
            List<Map.Entry<IsoZombie, Episodio>> cortes = new ArrayList<>();
            synchronized (EPISODIOS) {
                for (Map.Entry<IsoZombie, Episodio> par : EPISODIOS.entrySet()) {
                    Episodio e = par.getValue();
                    if (!e.decidido && e.prazo > 0L && agora > e.prazo || e.decidido && agora > e.fim) {
                        vencidos.add(Map.entry(par.getKey(), e));
                    } else if (e.decidido && e.batida != null && !e.trocou) {
                        cortes.add(Map.entry(par.getKey(), e));
                    }
                }
            }
            for (Map.Entry<IsoZombie, Episodio> par : cortes) {
                try {
                    cortar(par.getKey(), par.getValue(), agora);
                } catch (Throwable erro) {
                    falhar(erro);
                }
            }
            for (Map.Entry<IsoZombie, Episodio> par : vencidos) {
                IsoZombie zumbi = par.getKey();
                Episodio e = par.getValue();
                try {
                    if (!e.decidido) {
                        e.prazo = 0L;
                        if (e.medida != null && !zumbi.isDead()) {
                            BaseVehicle carro = VehicleManager.instance == null ? null : VehicleManager.instance.getVehicleByID(e.carro);
                            Escolha reserva = escolher(zumbi, carro, e.medida, e.semente, false);
                            if (reserva != null) {
                                marcar(zumbi, e, reserva);
                                reservas++;
                            }
                        }
                        continue;
                    }
                    encerrar(zumbi, e);
                } catch (Throwable erro) {
                    falhar(erro);
                }
            }
        } finally {
            GoreTempo.terminar("atropelo_quadro", relogioDoGore);
        }
    }

    static void cortar(IsoZombie zumbi, Episodio e, long agora) {
        float tempo = GameServer.server || e.origem == null ? -1.0f : GoreBatida.tempoDaFaixa(zumbi, e.origem.nome());
        if (tempo < 0.0f) {
            tempo = agora >= e.corteMs ? e.corte : -1.0f;
        }
        int decisao = GoreBatida.noCorte(tempo, e.corte, GameServer.server || GoreBatida.pronta(e.batida.nome()));
        if (decisao == GoreBatida.ESPERA) {
            return;
        }
        e.trocou = true;
        GoreBatida.contar(decisao);
        if (decisao == GoreBatida.TROCA) {
            e.casa = e.batida.casa();
            e.indice = e.batida.indice();
            e.fim = agora + (long) (e.batida.duracao() * 1000.0f) + FOLGA_DO_FIM_MS;
            GoreGolpe.marcarQueda(zumbi, e.batida.casa(), e.batida.indice());
            return;
        }
        if (e.casa.equals(GoreGolpe.casaDaQueda(zumbi))) {
            GoreGolpe.esquecerQueda(zumbi);
        }
        if (e.marcou) {
            zumbi.setUsePhysicHitReaction(e.fisicaAntes);
        }
        GoreQueda.esquecer(zumbi);
    }

    static void encerrar(IsoZombie zumbi, Episodio e) {
        EPISODIOS.remove(zumbi);
        if (zumbi.isDead() || zumbi.getHealth() <= 0.0f) {
            return;
        }
        if (e.casa.equals(GoreGolpe.casaDaQueda(zumbi))) {
            GoreGolpe.esquecerQueda(zumbi);
        }
        if (e.marcou) {
            zumbi.setUsePhysicHitReaction(e.fisicaAntes);
        }
        GoreQueda.esquecer(zumbi);
        encerrados++;
    }

    static float entrada(GoreQuedas.Clipe clipe, IsoZombie zumbi) {
        Linha l = clipe.carro();
        Episodio e = EPISODIOS.get(zumbi);
        float atraso = e == null ? 0.0f : Math.max(0.0f, (System.currentTimeMillis() - e.inicio) / 1000.0f);
        float inicio = inicioDaFaixa(l, clipe.duracao(), atraso);
        alinhados++;
        entradaMaxima = Math.max(entradaMaxima, inicio - l.contato());
        atrasoMaximo = Math.max(atrasoMaximo, atraso);
        return inicio;
    }

    static float inicioDaFaixa(Linha l, float duracao, float atraso) {
        return Math.min(l.contato(), Math.max(0.0f, duracao - 0.1f));
    }

    public static boolean adiarMorte(Object personagem) {
        try {
            if (!GoreChave.ligado() || GameClient.client || !(personagem instanceof IsoZombie zumbi) || !GoreOpcoes.atropelo()) {
                return false;
            }
            Episodio e = EPISODIOS.get(zumbi);
            long agora = System.currentTimeMillis();
            if (!adiar(e, agora)) {
                return false;
            }
            if (!e.adiouMorte) {
                e.adiouMorte = true;
                mortesAdiadas++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("srv_morte_adiada", "z=" + zumbi.getOnlineID() + "|clipe=" + e.origem.nome() + "|falta_ms="
                            + (e.fim - FOLGA_DO_FIM_MS - agora));
                }
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static boolean adiar(Episodio e, long agora) {
        return e != null && e.decidido && e.origem != null && e.origem.carro() != null && agora < e.fim - FOLGA_DO_FIM_MS;
    }

    static void esquecer(IsoZombie zumbi) {
        EPISODIOS.remove(zumbi);
    }

    static void usarCatalogo(Map<String, List<GoreQuedas.Clipe>> tabela) {
        catalogo = new Catalogo(tabela);
        EPISODIOS.clear();
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
