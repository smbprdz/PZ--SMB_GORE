package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaEventManager;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.characters.WornItems.WornItems;
import zombie.core.raknet.UdpConnection;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;
import zombie.inventory.types.Clothing;
import zombie.iso.IsoGridSquare;
import zombie.iso.objects.IsoFallingClothing;
import zombie.iso.objects.IsoWorldInventoryObject;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.scripting.objects.Item;

public final class GoreChapeu {
    static final String AVISO = "chapeu";
    static final float ACIMA_DO_OSSO = 0.17f;
    static final float ALTURA_SEM_OSSO = 1.75f;
    static final float TERMINAL_DO_BONE = 6.0f;
    static final float TERMINAL_DO_CAPACETE = 15.0f;
    static final float DEFESA_DE_CAPACETE = 50.0f;
    static final long ESPERA_DA_TROCA_MS = 1500L;
    static final long CHAPEU_LEMBRADO_MS = 30000L;
    static final float LARGADA_LONGE_M = 0.5f;
    static final int AMOSTRAS_POR_CHAPEU = 40;
    static final int AMOSTRAS_NO_TOTAL = 600;
    static final int TEXTO_MAXIMO = 400;
    static final String ORIGEM = "chapeu_origem";
    static final long TEMPO_DA_ORIGEM_MS = 300L;
    static final long RELOGIO_MS = 20L;
    static final long OBSERVADOR_SEM_FINAL_MS = 1500L;
    static final int ESPERANDO_MAXIMO = 256;
    static final String MATADOR = "matador";
    static final String OBSERVADOR = "observador";
    static final String DO_SERVIDOR = "servidor";
    static final String SOLO = "solo";
    static final String ACEITA = "aceita";
    static final String SEM_RESPOSTA = "sem_resposta";
    private static final Map<IsoZombie, Object[]> PENDENTES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Object[]> ADIADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long adiados;
    private static final Set<IsoZombie> JA_CAIU = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Map<IsoGameCharacter, Object[]> NA_TROCA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Object[]> NO_AR = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<InventoryItem> CAINDO = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Map<IsoZombie, ItemVisual> NA_HORA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Integer, Object[]> CHAPEUS = Collections.synchronizedMap(new java.util.HashMap<>());
    private static final Map<Integer, Object[]> ESPERANDO_ORIGEM = Collections.synchronizedMap(new java.util.HashMap<>());
    private static final Map<IsoGameCharacter, Object[]> AGUARDANDO_PLANO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Long, Object[]> DO_MATADOR = Collections.synchronizedMap(new java.util.HashMap<>());
    private static Field campoDoTimer;
    private static Method largar;
    private static volatile long caem;
    private static volatile long soltosNaHora;
    private static volatile long ficaram;
    private static volatile long segundos;
    private static volatile long comCabeca;
    private static volatile long semCabeca;
    private static volatile long planejados;
    private static volatile long enviados;
    private static volatile long recebidos;
    private static volatile long soltosNaTroca;
    private static volatile long soltosSemTroca;
    private static volatile long soltosSemZumbi;
    private static volatile long semVisual;
    private static volatile long vanillaQuadros;
    private static volatile long pousados;
    private static volatile long falhas;
    private static volatile long amostras;
    private static volatile long quadrosMedidos;
    private static volatile long origensEsperadas;
    private static volatile long origensAceitas;
    private static volatile long origensRecusadas;
    private static volatile long origensDeOutro;
    private static volatile long origensTarde;
    private static volatile long semResposta;
    private static volatile long matadorSoltos;
    private static volatile long matadorConfirmados;
    private static volatile long matadorCorrigidos;
    private static volatile long matadorAntesDaSoltura;
    private static volatile long matadorPousados;
    private static volatile long matadorPousadosMovidos;
    private static volatile long observadorPedidos;
    private static volatile long observadorFinais;
    private static volatile long observadorSemFinal;
    private static volatile String ultimaRecusa = "";
    private static volatile float largadaMaximaCm;
    private static volatile float tempoMaximo;
    private static volatile float picoMaximo;
    private static volatile String ultimaFalha = "";

    private GoreChapeu() {
    }

    static String contagem() {
        return "chapeu_caem=" + caem + " chapeu_soltos_na_hora=" + soltosNaHora + " chapeu_ficaram_na_cabeca=" + ficaram + " chapeu_segundo_recusado=" + segundos + " chapeu_com_a_cabeca="
                + comCabeca + " chapeu_sem_cabeca=" + semCabeca + " chapeu_planos=" + planejados + " chapeu_enviados=" + enviados + " chapeu_recebidos="
                + recebidos + " chapeu_soltos_na_troca=" + soltosNaTroca + " chapeu_soltos_sem_troca=" + soltosSemTroca + " chapeu_soltos_sem_zumbi="
                + soltosSemZumbi + " chapeu_sem_visual=" + semVisual + " chapeu_vanilla_quadros=" + vanillaQuadros + " chapeu_amostras=" + amostras + " chapeu_quadros_medidos=" + quadrosMedidos
                + " chapeu_pousados=" + pousados + " chapeu_falhas=" + falhas + " chapeu_largada_max_cm=" + Math.round(largadaMaximaCm * 10.0f) / 10.0f
                + " chapeu_adiados_ate_a_morte=" + adiados + " chapeu_tempo_max_s=" + Math.round(tempoMaximo * 1000.0f) / 1000.0f + " chapeu_pico_max_m=" + Math.round(picoMaximo * 1000.0f) / 1000.0f
                + " chapeu_origem_esperadas=" + origensEsperadas + " chapeu_origem_aceitas=" + origensAceitas + " chapeu_origem_recusadas=" + origensRecusadas
                + " chapeu_origem_sem_resposta=" + semResposta + " chapeu_origem_de_outro=" + origensDeOutro + " chapeu_origem_tarde=" + origensTarde
                + " chapeu_matador_soltos=" + matadorSoltos + " chapeu_matador_confirmados=" + matadorConfirmados + " chapeu_matador_corrigidos=" + matadorCorrigidos
                + " chapeu_matador_antes_da_soltura=" + matadorAntesDaSoltura + " chapeu_matador_pousados=" + matadorPousados + " chapeu_matador_pousados_movidos="
                + matadorPousadosMovidos + " chapeu_observador_pedidos=" + observadorPedidos + " chapeu_observador_finais="
                + observadorFinais + " chapeu_observador_sem_final=" + observadorSemFinal + (ultimaRecusa.isEmpty() ? "" : " chapeu_ultima_recusa=" + ultimaRecusa)
                + (ultimaFalha.isEmpty() ? "" : " chapeu_ultima_falha=" + ultimaFalha);
    }

    static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    static void esquecer(IsoZombie zumbi) {
        PENDENTES.remove(zumbi);
        ADIADOS.remove(zumbi);
        JA_CAIU.remove(zumbi);
        NA_TROCA.remove(zumbi);
        AGUARDANDO_PLANO.remove(zumbi);
        NA_HORA.remove(zumbi);
    }

    static void tiradoNaHora(IsoZombie zumbi, ItemVisual visual) {
        if (zumbi != null && visual != null) {
            NA_HORA.put(zumbi, visual);
        }
    }

    public static void soltarAntesDoCadaver(Object personagem) {
        try {
            if (!GameClient.client && personagem instanceof IsoGameCharacter p) {
                naTroca(p);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean fica(boolean preso, boolean cabecaInteira) {
        return preso && cabecaInteira;
    }

    static boolean preso(int chanceDeCair) {
        return chanceDeCair <= 0;
    }

    static float terminal(boolean preso, float defesaContraMordida) {
        return preso || defesaContraMordida >= DEFESA_DE_CAPACETE ? TERMINAL_DO_CAPACETE : TERMINAL_DO_BONE;
    }

    static Object[] olhar(IsoZombie zumbi) {
        if (zumbi.isUsingWornItems()) {
            WornItems vestidos = zumbi.getWornItems();
            List<String> locais = new ArrayList<>();
            for (int i = 0; vestidos != null && i < vestidos.size(); i++) {
                InventoryItem v = vestidos.getItemByIndex(i);
                var onde = v == null ? null : vestidos.getLocation(v);
                locais.add(onde == null ? null : onde.toString());
            }
            int i = GoreCorte.chapeuNoTopo(locais);
            if (i < 0) {
                return null;
            }
            InventoryItem item = vestidos.getItemByIndex(i);
            int chance = item instanceof Clothing c ? c.getChanceToFall() : item.getScriptItem() == null ? 0 : item.getScriptItem().getChanceToFall();
            return new Object[] {preso(chance), chance};
        }
        ItemVisuals visuais = zumbi.getItemVisuals();
        List<String> locais = new ArrayList<>();
        for (int i = 0; visuais != null && i < visuais.size(); i++) {
            locais.add(visuais.get(i) == null ? null : GoreCorte.local(visuais.get(i)));
        }
        int i = GoreCorte.chapeuNoTopo(locais);
        if (i < 0) {
            return null;
        }
        Item script = visuais.get(i).getScriptItem();
        int chance = script == null ? 0 : script.getChanceToFall();
        return new Object[] {preso(chance), chance};
    }

    static float[] ondeEsta(IsoZombie zumbi) {
        return ondeEsta(zumbi, 0.0f);
    }

    static float[] ondeEsta(IsoZombie zumbi, float tempoDoClipe) {
        float[] topo = GoreSoltura.osso(zumbi, GoreSoltura.TOPO_DA_CABECA, tempoDoClipe);
        if (topo != null) {
            return new float[] {topo[0], topo[1], topo[2] * GoreBalistica.ANDAR, topo[3]};
        }
        float[] osso = GoreSoltura.osso(zumbi, GoreCabeca.OSSO, tempoDoClipe);
        if (osso != null) {
            return new float[] {osso[0], osso[1], osso[2] * GoreBalistica.ANDAR + ACIMA_DO_OSSO, osso[3]};
        }
        return new float[] {zumbi.getX(), zumbi.getY(), zumbi.getZ() * GoreBalistica.ANDAR + ALTURA_SEM_OSSO, -1.0f};
    }

    static boolean cair(IsoZombie zumbi, boolean cabecaInteira) {
        if (zumbi == null || GameClient.client || !GoreRede.autoridade()) {
            return false;
        }
        try {
            Object[] visto = olhar(zumbi);
            if (visto == null) {
                return false;
            }
            boolean preso = (Boolean) visto[0];
            if (fica(preso, cabecaInteira)) {
                ficaram++;
                return false;
            }
            if (JA_CAIU.contains(zumbi)) {
                segundos++;
                return false;
            }
            float[] inicio = ondeEsta(zumbi);
            InventoryItem item = GoreCorte.tirarChapeu(zumbi);
            if (item == null) {
                return false;
            }
            float defesa = item instanceof Clothing c ? c.getBiteDefense() : 0.0f;
            JA_CAIU.add(zumbi);
            PENDENTES.put(zumbi, new Object[] {item, inicio, terminal(preso, defesa), preso, System.currentTimeMillis(), visto[1], defesa});
            caem++;
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CHAPEU, null, zumbi::onWornItemsChanged);
            GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CHAPEU);
            try {
                GoreSemSaque.paraOChao(zumbi, item);
            } catch (Throwable erro) {
                falhar(erro);
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static void comACabeca(IsoZombie zumbi, float[] v, float[] w, GoreBalistica.Parede parede) {
        Object[] p = zumbi == null ? null : PENDENTES.remove(zumbi);
        if (p != null) {
            comCabeca++;
            voar(zumbi, p, v, w, parede);
        }
    }

    static void soltarPendente(IsoZombie zumbi) {
        Object[] p = zumbi == null ? null : PENDENTES.remove(zumbi);
        if (p == null) {
            return;
        }
        semCabeca++;
        try {
            int andar = (int) Math.floor(zumbi.getZ());
            GoreCaminho.Mundo mundo = GoreCaminho.mundo(null, zumbi.getX(), zumbi.getY(), GoreCorte.ALCANCE_DO_VOO);
            voar(zumbi, p, GoreLancamento.daCabecaSemPeca(zumbi), new float[] {0.0f, 0.0f, 0.0f},
                    (x0, y0, x1, y1) -> GoreCorte.livreAte(mundo, x0, y0, x1, y1, andar));
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean existe(InventoryItem item) {
        return item != null && (item.getWorldItem() != null || CAINDO.contains(item));
    }

    static boolean adiar(boolean servidor, boolean eventoAberto) {
        return servidor && eventoAberto;
    }

    static void voar(IsoZombie zumbi, Object[] pendente, float[] v, float[] w, GoreBalistica.Parede parede) {
        if (adiar(GameServer.server, GoreEvento.aberto(zumbi) != null)) {
            ADIADOS.put(zumbi, new Object[] {pendente, v, w, parede});
            adiados++;
            return;
        }
        voarAgora(zumbi, pendente, v, w, parede);
    }

    static void planejarAdiado(IsoZombie zumbi) {
        Object[] a = zumbi == null || ADIADOS.isEmpty() ? null : ADIADOS.remove(zumbi);
        if (a == null) {
            return;
        }
        try {
            Object[] pendente = (Object[]) a[0];
            long agora = System.currentTimeMillis();
            float[] inicio = ondeEsta(zumbi, tempoDaSoltura(GoreDerruba.ehMorte(zumbi, agora), GoreDerruba.segundosEmCurso(zumbi, agora)));
            if (inicio != null) {
                pendente[1] = inicio;
            }
            voarAgora(zumbi, pendente, (float[]) a[1], (float[]) a[2], (GoreBalistica.Parede) a[3]);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float tempoDaSoltura(boolean naDerrubada, float segundosDaDerrubada) {
        return naDerrubada && segundosDaDerrubada >= 0.0f ? Math.max(segundosDaDerrubada, GoreSoltura.TEMPO_DA_SOLTURA) : GoreSoltura.TEMPO_DA_SOLTURA;
    }

    static void voarAgora(IsoZombie zumbi, Object[] pendente, float[] v, float[] w, GoreBalistica.Parede parede) {
        try {
            InventoryItem item = (InventoryItem) pendente[0];
            float[] inicio = (float[]) pendente[1];
            float terminal = (Float) pendente[2];
            float andar = (float) Math.floor(zumbi.getZ());
            GoreBalistica.Plano plano = GoreBalistica.planejarChapeu(inicio, v, w, andar * GoreBalistica.ANDAR, terminal, parede);
            float[] fim = GoreBalistica.centro(plano, plano.total());
            float lx = fim[0];
            float ly = fim[1];
            IsoGridSquare quadrado = zumbi.getCell() == null ? null : zumbi.getCell().getGridSquare(lx, ly, andar);
            if (quadrado == null) {
                quadrado = zumbi.getCurrentSquare();
                lx = zumbi.getX();
                ly = zumbi.getY();
            }
            if (quadrado == null) {
                falhas++;
                return;
            }
            planejados++;
            tempoMaximo = Math.max(tempoMaximo, plano.total());
            picoMaximo = Math.max(picoMaximo, GoreBalistica.picoDoPlano(plano));
            String texto = GoreBalistica.texto(plano);
            int matadorId = -1;
            if (GameServer.server) {
                IsoPlayer matador = GoreEvento.matadorDoAberto(zumbi);
                UdpConnection doMatador = conexaoDoMatador(zumbi, matador);
                KahluaTable aviso = GoreRede.tabela(zumbi);
                aviso.rawset("p", texto);
                aviso.rawset("x", (double) lx);
                aviso.rawset("y", (double) ly);
                aviso.rawset("i", item.getFullType());
                aviso.rawset("n", Integer.toString(item.getID()));
                String velocidade = emTexto(v);
                if (doMatador != null && esperarOrigem(zumbi, texto, item, andar, doMatador, matador.getOnlineID(), lx, ly, velocidade)) {
                    matadorId = matador.getOnlineID();
                    aviso.rawset("m", (double) matadorId);
                    aviso.rawset("v", velocidade);
                } else {
                    quadrado.AddWorldInventoryItem(item, lx % 1.0f, ly % 1.0f, 0.0f, false);
                }
                GoreRede.avisarPerto(zumbi.getX(), zumbi.getY(), AVISO, aviso);
                enviados++;
            } else {
                esperarATroca(zumbi, plano, item, lx, ly, andar, GoreRede.chave(zumbi), SOLO, texto, System.currentTimeMillis(), item.getID(), -1, emTexto(v));
                ItemVisual naHora = NA_HORA.remove(zumbi);
                if (naHora != null) {
                    soltosNaHora++;
                    naTroca(zumbi);
                    if (existe(item)) {
                        GoreCorte.tirarVisualNaHora(zumbi, naHora);
                    }
                }
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_chapeu_plano", "z=" + zumbi.getOnlineID() + "|zumbi_em=" + emMetros(zumbi.getX(), zumbi.getY()) + "|item="
                        + item.getFullType() + "|preso=" + pendente[3] + "|chance="
                        + pendente[5] + "|defesa=" + GoreRegistro.num((Float) pendente[6]) + "|terminal=" + GoreRegistro.num(terminal) + "|saida="
                        + GoreLancamento.metros(inicio) + "|fonte=" + (inicio.length > 3 && inicio[3] >= 0.0f ? GoreSoltura.FONTES[(int) inicio[3]] : "sem_osso")
                        + "|clipe=" + (inicio.length > 3 && inicio[3] == GoreSoltura.CLIPE ? GoreSoltura.ultimo() : "-")
                        + "|v0=" + GoreLancamento.metros(new float[] {plano.vx(), plano.vy(), plano.vz()}) + "|t=" + String.format(Locale.ROOT, "%.3f", plano.tempo())
                        + "|pico=" + String.format(Locale.ROOT, "%.3f", GoreBalistica.picoDoPlano(plano)) + "|pouso="
                        + String.format(Locale.ROOT, "%.3f,%.3f,%.3f", lx, ly, andar * GoreBalistica.ANDAR) + "|flags=" + plano.flags() + "|matador="
                        + (matadorId < 0 ? "-" : Integer.toString(matadorId)) + "|plano=" + marca(texto));
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static UdpConnection conexaoDoMatador(IsoZombie zumbi, IsoPlayer matador) {
        if (!GameServer.server || zumbi == null || matador == null) {
            return null;
        }
        UdpConnection conexao = GameServer.getConnectionFromPlayer(matador);
        return conexao != null && conexao == zumbi.getOwner() ? conexao : null;
    }

    static boolean esperarOrigem(IsoZombie zumbi, String texto, InventoryItem item, float andar, UdpConnection conexao, int matador, float lx, float ly,
                                 String velocidade) {
        int chave = zumbi.getOnlineID();
        synchronized (ESPERANDO_ORIGEM) {
            if (ESPERANDO_ORIGEM.size() >= ESPERANDO_MAXIMO || ESPERANDO_ORIGEM.containsKey(chave)) {
                return false;
            }
            ESPERANDO_ORIGEM.put(chave, new Object[] {zumbi, texto, item, andar, System.currentTimeMillis(), conexao, matador, lx, ly, velocidade});
        }
        origensEsperadas++;
        return true;
    }

    static String marca(String texto) {
        return texto == null ? "-" : Integer.toHexString(texto.hashCode());
    }

    static String emTexto(float[] c) {
        return c == null || c.length < 3 ? null : String.format(Locale.ROOT, "%.4f,%.4f,%.4f", c[0], c[1], c[2]);
    }

    static String textoDaCabeca(float[] c) {
        return emTexto(c);
    }

    static GoreBalistica.Parede paredeDoVoo(float[] em, float andar) {
        GoreCaminho.Mundo mundo = GoreCaminho.mundo(null, em[0], em[1], GoreCorte.ALCANCE_DO_VOO);
        int z = (int) Math.floor(andar);
        return (x0, y0, x1, y1) -> GoreCorte.livreAte(mundo, x0, y0, x1, y1, z);
    }

    static float[] cabecaDoTexto(String s) {
        if (s == null || s.isEmpty() || s.length() > 64) {
            return null;
        }
        String[] p = s.split(",");
        if (p.length != 3) {
            return null;
        }
        try {
            float[] c = {Float.parseFloat(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2])};
            for (float v : c) {
                if (!Float.isFinite(v) || Math.abs(v) > GoreRede.COORDENADA_MAXIMA) {
                    return null;
                }
            }
            return c;
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static float distancia(float[] c, GoreBalistica.Plano plano) {
        float dx = c[0] - plano.sx();
        float dy = c[1] - plano.sy();
        float dz = c[2] - plano.sz();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    static float[] cabecaParaOrigem(GoreBalistica.Plano plano, String cabecaEmTexto) {
        float[] c = cabecaDoTexto(cabecaEmTexto);
        return c == null || plano == null || !(distancia(c, plano) <= LARGADA_LONGE_M) ? null : c;
    }

    static String motivoDaOrigem(boolean doMatador, boolean temCabeca, float distanciaM, long esperaDoServidorMs, long esperaDoClienteMs) {
        if (!doMatador) {
            return "nao_matador";
        }
        if (!temCabeca) {
            return "sem_cabeca";
        }
        if (!(distanciaM <= LARGADA_LONGE_M)) {
            return "longe";
        }
        if (esperaDoServidorMs > TEMPO_DA_ORIGEM_MS) {
            return "tarde";
        }
        if (esperaDoClienteMs < 0L || esperaDoClienteMs > esperaDoServidorMs + RELOGIO_MS) {
            return "tempo";
        }
        return ACEITA;
    }

    static String planoFinal(String base, float[] cabeca) {
        return planoFinal(base, cabeca, null, null);
    }

    static String planoFinal(String base, float[] cabeca, String velocidade, GoreBalistica.Parede parede) {
        GoreBalistica.Plano plano = cabeca == null ? null : GoreBalistica.ler(base);
        return plano == null ? base : GoreBalistica.texto(GoreBalistica.reorigem(plano, cabeca, cabecaDoTexto(velocidade), parede));
    }

    public static boolean origemDoMatador(Object jogador, Object pedido) {
        try {
            if (!GameServer.server || !(jogador instanceof IsoPlayer remetente) || !(pedido instanceof KahluaTable t)) {
                return false;
            }
            Integer id = GoreRede.inteiro(t, "id", 0, Short.MAX_VALUE);
            Long numero = GoreRede.semente(t, "n", 0L);
            Integer esperou = GoreRede.inteiro(t, "e", 0, 60000, -1);
            String h = t.rawget("h") == null ? null : GoreRede.texto(t, "h", 64);
            if (id == null || numero == null || esperou == null || t.rawget("h") != null && h == null) {
                return GoreRede.invalido("chapeu_origem");
            }
            Object[] e = ESPERANDO_ORIGEM.get(id);
            if (e == null || ((InventoryItem) e[2]).getID() != numero.intValue()) {
                origensTarde++;
                anotarRecusaSemFechar(id, numero, "tarde", remetente);
                return true;
            }
            if (GameServer.getConnectionFromPlayer(remetente) != e[5]) {
                origensDeOutro++;
                anotarRecusaSemFechar(id, numero, "nao_matador", remetente);
                return true;
            }
            float[] cabeca = cabecaDoTexto(h);
            GoreBalistica.Plano base = GoreBalistica.ler((String) e[1]);
            float d = cabeca == null || base == null ? Float.NaN : distancia(cabeca, base);
            String motivo = motivoDaOrigem(true, cabeca != null, d, System.currentTimeMillis() - (Long) e[4], esperou);
            finalizar(id, e, ACEITA.equals(motivo) ? cabeca : null, motivo, esperou, d);
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static void anotarRecusaSemFechar(int id, long numero, String motivo, IsoPlayer remetente) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("srv_chapeu_origem", "z=" + id + "|n=" + numero + "|fechou=false|origem=-|motivo=" + motivo + "|de=" + remetente.getOnlineID());
        }
    }

    static void tiqueServidor() {
        if (ESPERANDO_ORIGEM.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        List<Map.Entry<Integer, Object[]>> lista;
        synchronized (ESPERANDO_ORIGEM) {
            lista = new ArrayList<>(ESPERANDO_ORIGEM.entrySet());
        }
        for (Map.Entry<Integer, Object[]> e : lista) {
            if (agora - (Long) e.getValue()[4] > TEMPO_DA_ORIGEM_MS) {
                semResposta++;
                finalizar(e.getKey(), e.getValue(), null, SEM_RESPOSTA, -1L, Float.NaN);
            }
        }
    }

    static void finalizar(int chave, Object[] e, float[] cabeca, String motivo, long esperaDoCliente, float distanciaM) {
        if (!ESPERANDO_ORIGEM.remove(chave, e)) {
            return;
        }
        try {
            IsoZombie zumbi = (IsoZombie) e[0];
            String base = (String) e[1];
            InventoryItem item = (InventoryItem) e[2];
            float andar = (Float) e[3];
            boolean aceita = cabeca != null && ACEITA.equals(motivo);
            String velocidade = e.length > 9 && e[9] instanceof String vel ? vel : null;
            String texto = aceita ? planoFinal(base, cabeca, velocidade, velocidade == null ? null : paredeDoVoo(cabeca, andar)) : base;
            GoreBalistica.Plano fim = GoreBalistica.ler(texto);
            float[] pouso = fim == null ? new float[] {(Float) e[7], (Float) e[8], andar * GoreBalistica.ANDAR} : GoreBalistica.centro(fim, fim.total());
            if (aceita) {
                origensAceitas++;
            } else {
                origensRecusadas++;
                ultimaRecusa = motivo;
            }
            long esperaMs = System.currentTimeMillis() - (Long) e[4];
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_chapeu_origem", "z=" + chave + "|n=" + item.getID() + "|fechou=true|origem=" + (aceita ? MATADOR : DO_SERVIDOR) + "|motivo="
                        + motivo + "|d_cm=" + (Float.isNaN(distanciaM) ? "-" : GoreRegistro.num(distanciaM * 100.0f)) + "|espera_ms="
                        + esperaMs + "|venceu=" + (esperaMs > TEMPO_DA_ORIGEM_MS ? "sim" : "nao") + "|teto_ms="
                        + TEMPO_DA_ORIGEM_MS + "|e_ms=" + (esperaDoCliente < 0L ? "-" : Long.toString(esperaDoCliente)) + "|matador="
                        + e[6] + "|base=" + marca(base) + "|plano=" + marca(texto) + "|saida="
                        + (fim == null ? "-" : GoreLancamento.metros(new float[] {fim.sx(), fim.sy(), fim.sz()})) + "|v0="
                        + (fim == null ? "-" : GoreLancamento.metros(new float[] {fim.vx(), fim.vy(), fim.vz()})) + "|t="
                        + (fim == null ? "-" : String.format(Locale.ROOT, "%.3f", fim.tempo())) + "|pouso="
                        + String.format(Locale.ROOT, "%.3f,%.3f,%.3f", pouso[0], pouso[1], andar * GoreBalistica.ANDAR) + "|flags=" + (fim == null ? "-" : fim.flags()));
            }
            colocarEAvisar(zumbi, item, texto, pouso[0], pouso[1], andar, aceita, (Integer) e[6], (Float) e[7], (Float) e[8]);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void colocarEAvisar(IsoZombie zumbi, InventoryItem item, String texto, float lx, float ly, float andar, boolean aceita, int matador, float lx0,
                               float ly0) {
        float x = lx;
        float y = ly;
        IsoGridSquare quadrado = zumbi.getCell() == null ? null : zumbi.getCell().getGridSquare(x, y, andar);
        if (quadrado == null && zumbi.getCell() != null) {
            x = lx0;
            y = ly0;
            quadrado = zumbi.getCell().getGridSquare(x, y, andar);
        }
        if (quadrado == null) {
            quadrado = zumbi.getCurrentSquare();
            x = zumbi.getX();
            y = zumbi.getY();
        }
        if (quadrado == null) {
            falhas++;
            return;
        }
        quadrado.AddWorldInventoryItem(item, x % 1.0f, y % 1.0f, 0.0f, false);
        KahluaTable aviso = GoreRede.tabela(zumbi);
        aviso.rawset("p", texto);
        aviso.rawset("x", (double) x);
        aviso.rawset("y", (double) y);
        aviso.rawset("i", item.getFullType());
        aviso.rawset("n", Integer.toString(item.getID()));
        aviso.rawset("m", (double) matador);
        aviso.rawset("f", Boolean.TRUE);
        aviso.rawset("o", aceita ? "m" : "s");
        GoreRede.entregar(zumbi.getX(), zumbi.getY(), AVISO, aviso);
        enviados++;
    }

    static IsoPlayer jogadorLocal(int matador) {
        if (!GameClient.client || matador < 0) {
            return null;
        }
        for (int i = 0; i < IsoPlayer.players.length; i++) {
            IsoPlayer p = IsoPlayer.players[i];
            if (p != null && p.getOnlineID() == matador) {
                return p;
            }
        }
        return null;
    }

    static boolean aguardandoPlano(IsoGameCharacter personagem, ItemVisual v) {
        if (AGUARDANDO_PLANO.isEmpty() || personagem == null || v == null) {
            return false;
        }
        Object[] a = AGUARDANDO_PLANO.get(personagem);
        return a != null && a[0].equals(v.getItemType());
    }

    static void limparEsperas(long agora) {
        if (!AGUARDANDO_PLANO.isEmpty()) {
            synchronized (AGUARDANDO_PLANO) {
                java.util.Iterator<Object[]> it = AGUARDANDO_PLANO.values().iterator();
                while (it.hasNext()) {
                    Object[] a = it.next();
                    if (a == null || agora - (Long) a[1] > OBSERVADOR_SEM_FINAL_MS) {
                        it.remove();
                        observadorSemFinal++;
                    }
                }
            }
        }
        if (!DO_MATADOR.isEmpty()) {
            synchronized (DO_MATADOR) {
                DO_MATADOR.values().removeIf(l -> l == null || agora - (Long) l[2] > OBSERVADOR_SEM_FINAL_MS);
            }
        }
    }

    static boolean enviarOrigem(int id, int matador, long numero, String cabeca, long esperou) {
        IsoPlayer jogador = jogadorLocal(matador);
        if (jogador == null || id < 0) {
            return false;
        }
        KahluaTable pedido = GoreRede.tabela(null);
        pedido.rawset("id", (double) id);
        pedido.rawset("n", Long.toString(numero));
        if (cabeca != null) {
            pedido.rawset("h", cabeca);
        }
        pedido.rawset("e", (double) Math.max(0L, Math.min(60000L, esperou)));
        GoreRede.pedirAoServidor(jogador, ORIGEM, pedido);
        return true;
    }

    static boolean conferirDoMatador(IsoZombie zumbi, Long numero, GoreBalistica.Plano fim, String texto, float x, float y, Object origem) {
        Object[] local = DO_MATADOR.remove(numero);
        long agora = System.currentTimeMillis();
        if (local == null) {
            Object[] espera = zumbi == null ? null : NA_TROCA.get(zumbi);
            if (espera == null || espera.length <= 12 || !numero.equals(espera[11]) || !MATADOR.equals(espera[8])) {
                return false;
            }
            espera[0] = fim;
            espera[2] = x;
            espera[3] = y;
            espera[8] = OBSERVADOR;
            espera[9] = texto;
            matadorAntesDaSoltura++;
            anotarFinal(espera[6], numero, origem, texto, "-", false, "-", agora - (Long) espera[10], "true");
            return true;
        }
        String textoLocal = (String) local[1];
        boolean igual = texto.equals(textoLocal);
        float corrigido = 0.0f;
        if (igual) {
            matadorConfirmados++;
        } else {
            matadorCorrigidos++;
            corrigido = corrigir(local[0], fim, x, y, agora);
            if (corrigido < 0.0f) {
                pousado(local, numero, x, y);
            }
        }
        anotarFinal(local[3], numero, origem, texto, marca(textoLocal), igual, corrigido < 0.0f ? "pousado" : GoreRegistro.num(corrigido),
                agora - (Long) local[2], "false");
        return true;
    }

    interface Chao {
        Object achar(float x, float y, float z, int id);

        float[] onde(Object objeto);

        InventoryItem item(Object objeto);

        boolean cabe(float x, float y, float z);

        boolean tirar(Object objeto);

        boolean por(InventoryItem item, float x, float y, float z);

        void avisar(float x, float y, float z);
    }

    static final Chao CHAO_DO_JOGO = new Chao() {
        @Override
        public Object achar(float x, float y, float z, int id) {
            zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            for (int dx = -1; celula != null && dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    IsoGridSquare q = celula.getGridSquare(x + dx, y + dy, z);
                    for (int i = 0; q != null && q.getWorldObjects() != null && i < q.getWorldObjects().size(); i++) {
                        IsoWorldInventoryObject o = q.getWorldObjects().get(i);
                        if (o != null && o.getItem() != null && o.getItem().getID() == id) {
                            return o;
                        }
                    }
                }
            }
            return null;
        }

        @Override
        public float[] onde(Object objeto) {
            IsoWorldInventoryObject o = (IsoWorldInventoryObject) objeto;
            return new float[] {o.getWorldPosX(), o.getWorldPosY()};
        }

        @Override
        public InventoryItem item(Object objeto) {
            return ((IsoWorldInventoryObject) objeto).getItem();
        }

        @Override
        public boolean cabe(float x, float y, float z) {
            zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            return celula != null && celula.getGridSquare(x, y, z) != null;
        }

        @Override
        public boolean tirar(Object objeto) {
            IsoWorldInventoryObject o = (IsoWorldInventoryObject) objeto;
            if (o.getSquare() == null) {
                return false;
            }
            o.getSquare().removeWorldObject(o);
            return true;
        }

        @Override
        public boolean por(InventoryItem item, float x, float y, float z) {
            zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            IsoGridSquare q = celula == null ? null : celula.getGridSquare(x, y, z);
            if (q == null) {
                return false;
            }
            q.AddWorldInventoryItem(item, x % 1.0f, y % 1.0f, q.getApparentZ(x % 1.0f, y % 1.0f) - q.getZ(), false);
            return true;
        }

        @Override
        public void avisar(float x, float y, float z) {
            zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            IsoGridSquare q = celula == null ? null : celula.getGridSquare(x, y, z);
            if (q != null) {
                LuaEventManager.triggerEvent("OnContainerUpdate", q);
            }
        }
    };

    static Object[] moverPousado(Chao chao, int id, float lx, float ly, float z, float x, float y) {
        Object antigo = chao.achar(lx, ly, z, id);
        if (antigo == null) {
            return new Object[] {Float.NaN, Boolean.FALSE, "sem_item", null};
        }
        float[] de = chao.onde(antigo);
        float distancia = (float) Math.hypot(de[0] - x, de[1] - y) * 100.0f;
        InventoryItem item = chao.item(antigo);
        if (item == null || !chao.cabe(x, y, z)) {
            return new Object[] {distancia, Boolean.FALSE, "sem_quadrado", item};
        }
        if (!chao.tirar(antigo)) {
            return new Object[] {distancia, Boolean.FALSE, "sem_tirar", item};
        }
        if (!chao.por(item, x, y, z)) {
            chao.por(item, de[0], de[1], z);
            chao.avisar(de[0], de[1], z);
            return new Object[] {distancia, Boolean.FALSE, "sem_por", item};
        }
        chao.avisar(de[0], de[1], z);
        if ((int) Math.floor(de[0]) != (int) Math.floor(x) || (int) Math.floor(de[1]) != (int) Math.floor(y)) {
            chao.avisar(x, y, z);
        }
        return new Object[] {distancia, Boolean.TRUE, "movido", item};
    }

    static void pousado(Object[] local, Long numero, float x, float y) {
        matadorPousados++;
        Object[] r = local[0] instanceof IsoFallingClothing caindo
                ? moverPousado(CHAO_DO_JOGO, numero.intValue(), caindo.targetX, caindo.targetY, caindo.targetZ, x, y)
                : new Object[] {Float.NaN, Boolean.FALSE, "sem_chapeu", null};
        boolean movido = Boolean.TRUE.equals(r[1]);
        if (movido) {
            matadorPousadosMovidos++;
            if (local[3] instanceof Integer z && r[3] instanceof InventoryItem item && local[0] instanceof IsoFallingClothing caindo) {
                lembrar(z, item, x, y, caindo.targetZ);
            }
        }
        if (GoreRegistro.ligado()) {
            float distancia = (Float) r[0];
            GoreRegistro.anotar("cli_chapeu_pousado", "z=" + local[3] + "|n=" + numero + "|distancia_cm=" + (Float.isNaN(distancia) ? "-" : GoreRegistro.num(distancia))
                    + "|movido=" + (movido ? "sim" : "nao") + "|motivo=" + r[2] + "|para=" + emMetros(x, y));
        }
    }

    static void anotarFinal(Object z, Long numero, Object origem, String texto, String local, boolean igual, String corrigido, long esperaMs, String antes) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_chapeu_final", "z=" + z + "|n=" + numero + "|papel=" + MATADOR + "|origem=" + origem + "|plano=" + marca(texto) + "|local="
                    + local + "|igual=" + igual + "|corrigido_cm=" + corrigido + "|espera_ms=" + esperaMs + "|antes_da_soltura=" + antes);
        }
    }

    static float corrigir(Object caindo, GoreBalistica.Plano fim, float x, float y, long agora) {
        Object[] voo = caindo == null ? null : NO_AR.get(caindo);
        if (voo == null || voo.length < 6) {
            return -1.0f;
        }
        float t = (agora - (Long) voo[1]) / 1000.0f;
        float desde = voo[5] instanceof Float d ? d : 0.0f;
        float[] onde = posicao((GoreBalistica.Plano) voo[0], (float[]) voo[2], t, desde);
        float[] lei = GoreBalistica.centro(fim, Math.min(Math.max(0.0f, t), fim.total()));
        float[] dif = {onde[0] - lei[0], onde[1] - lei[1], onde[2] - lei[2]};
        voo[0] = fim;
        voo[2] = dif;
        voo[5] = t;
        if (caindo instanceof IsoFallingClothing c) {
            c.targetX = x;
            c.targetY = y;
        }
        return (float) Math.sqrt(dif[0] * dif[0] + dif[1] * dif[1] + dif[2] * dif[2]) * 100.0f;
    }

    static void esperarATroca(IsoZombie zumbi, GoreBalistica.Plano plano, InventoryItem item, float lx, float ly, float andar, int id) {
        esperarATroca(zumbi, plano, item, lx, ly, andar, id, GoreRede.solo() ? SOLO : DO_SERVIDOR, null, System.currentTimeMillis(),
                item == null ? -1L : item.getID(), -1, null);
    }

    static void esperarATroca(IsoZombie zumbi, GoreBalistica.Plano plano, InventoryItem item, float lx, float ly, float andar, int id, String papel,
                              String texto, long pedidoEm, long numero, int matador, String velocidade) {
        Object[] espera = {plano, item, lx, ly, andar, System.currentTimeMillis(), id, null, papel, texto, pedidoEm, numero, matador, velocidade};
        if (zumbi == null) {
            soltosSemZumbi++;
            soltar(null, espera, false);
            return;
        }
        if (GoreRegistro.ligado()) {
            espera[7] = medirQuadro(zumbi, null);
        }
        NA_TROCA.put(zumbi, espera);
        GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CHAPEU);
    }

    static int indiceNoVisual(ItemVisuals visuais, String tipo) {
        for (int i = 0; visuais != null && i < visuais.size(); i++) {
            ItemVisual v = visuais.get(i);
            Item script = v == null ? null : v.getScriptItem();
            if (script != null && (script.getFullName().equals(tipo) || script.name.equals(tipo))) {
                return i;
            }
        }
        return -1;
    }

    static ItemVisual tirarDoVisual(IsoZombie zumbi, String tipo) {
        ItemVisuals visuais = zumbi.getItemVisuals();
        int i = indiceNoVisual(visuais, tipo);
        return i < 0 ? null : visuais.remove(i);
    }

    static void lembrar(int z, InventoryItem item, float x, float y, float andar) {
        if (z < 0 || item == null) {
            return;
        }
        CHAPEUS.put(z, new Object[] {item.getID(), item.getFullType(), x, y, andar, System.currentTimeMillis()});
    }

    static Object[] lembrado(int z) {
        Object[] c = CHAPEUS.get(z);
        if (c != null && System.currentTimeMillis() - (Long) c[5] > CHAPEU_LEMBRADO_MS) {
            CHAPEUS.remove(z);
            return null;
        }
        return c;
    }

    static boolean teveChapeu(int z) {
        return lembrado(z) != null;
    }

    static int itemDoChapeu(int z) {
        Object[] c = lembrado(z);
        return c == null ? -1 : (Integer) c[0];
    }

    static String tipoDoChapeu(int z) {
        Object[] c = lembrado(z);
        return c == null ? null : (String) c[1];
    }

    static int noAr(int z) {
        if (NO_AR.isEmpty()) {
            return 0;
        }
        int n = 0;
        synchronized (NO_AR) {
            for (Object[] v : NO_AR.values()) {
                if (v != null && v[3] instanceof Integer id && id == z) {
                    n++;
                }
            }
        }
        return n;
    }

    static int noChao(int z) {
        Object[] c = lembrado(z);
        zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
        if (c == null || celula == null) {
            return 0;
        }
        int id = (Integer) c[0];
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                IsoGridSquare q = celula.getGridSquare((Float) c[2] + dx, (Float) c[3] + dy, (Float) c[4]);
                for (int i = 0; q != null && q.getWorldObjects() != null && i < q.getWorldObjects().size(); i++) {
                    InventoryItem item = q.getWorldObjects().get(i) == null ? null : q.getWorldObjects().get(i).getItem();
                    if (item != null && item.getID() == id) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    static boolean doServidor(KahluaTable aviso) {
        String texto = GoreRede.texto(aviso, "p", TEXTO_MAXIMO);
        GoreBalistica.Plano plano = texto == null ? null : GoreBalistica.ler(texto);
        Float x = GoreRede.numero(aviso, "x", 0.0f, 1.0e6f);
        Float y = GoreRede.numero(aviso, "y", 0.0f, 1.0e6f);
        String tipo = GoreRede.texto(aviso, "i", 96);
        Long numero = GoreRede.semente(aviso, "n", 0L);
        Integer matador = GoreRede.inteiro(aviso, "m", 0, Short.MAX_VALUE, -1);
        String velocidade = aviso.rawget("v") == null ? null : GoreRede.texto(aviso, "v", 64);
        if (plano == null || x == null || y == null || tipo == null || numero == null || matador == null || (plano.flags() & GoreBalistica.FLAG_CHAPEU) == 0
                || !GoreRede.bandeira(aviso, "f") || aviso.rawget("v") != null && cabecaDoTexto(velocidade) == null) {
            return GoreRede.invalido("chapeu");
        }
        boolean fim = Boolean.TRUE.equals(aviso.rawget("f"));
        recebidos++;
        try {
            IsoZombie zumbi = GoreRede.zumbi(aviso);
            boolean souOMatador = jogadorLocal(matador) != null;
            if (matador >= 0 && !fim && !souOMatador) {
                if (zumbi != null) {
                    AGUARDANDO_PLANO.put(zumbi, new Object[] {tipo, System.currentTimeMillis(), numero});
                }
                observadorPedidos++;
                return true;
            }
            if (fim && souOMatador && conferirDoMatador(zumbi, numero, plano, texto, x, y, aviso.rawget("o"))) {
                return true;
            }
            Object[] aguardou = zumbi == null || AGUARDANDO_PLANO.isEmpty() ? null : AGUARDANDO_PLANO.remove(zumbi);
            long agora = System.currentTimeMillis();
            String papel = matador < 0 ? DO_SERVIDOR : fim ? OBSERVADOR : MATADOR;
            if (fim) {
                observadorFinais++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_chapeu_final", "z=" + (zumbi == null ? -1 : GoreRede.chave(zumbi)) + "|n=" + numero + "|papel="
                            + (souOMatador ? "matador_sem_local" : OBSERVADOR) + "|origem=" + aviso.rawget("o") + "|plano=" + marca(texto) + "|espera_ms="
                            + (aguardou == null ? "-" : Long.toString(agora - (Long) aguardou[1])));
                }
            }
            InventoryItem item = zombie.inventory.InventoryItemFactory.CreateItem(tipo);
            if (item == null) {
                return GoreRede.invalido("chapeu_item");
            }
            if (numero != 0L) {
                item.setID(numero.intValue());
            }
            ItemVisuals visuais = zumbi == null ? null : zumbi.getItemVisuals();
            int indice = indiceNoVisual(visuais, tipo);
            ItemVisual visual = indice < 0 ? null : visuais.get(indice);
            if (visual != null && item.getVisual() != null) {
                item.getVisual().copyFrom(visual);
                item.synchWithVisual();
            } else if (zumbi != null) {
                semVisual++;
            }
            if (zumbi != null) {
                lembrar(GoreRede.chave(zumbi), item, x, y, (float) Math.floor(zumbi.getZ()));
                GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CHAPEU, null, visual, () -> {
                    tirarDoVisual(zumbi, tipo);
                    zombie.PersistentOutfits.instance.setFallenHat(zumbi, true);
                    zumbi.onWornItemsChanged();
                });
            }
            esperarATroca(zumbi, plano, item, x, y, (float) Math.floor(zumbi == null ? plano.pouso() / GoreBalistica.ANDAR : zumbi.getZ()),
                    zumbi == null ? -1 : GoreRede.chave(zumbi), papel, texto, aguardou == null ? agora : (Long) aguardou[1], numero, matador, velocidade);
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static void naTroca(IsoGameCharacter personagem) {
        Object[] espera = personagem == null || NA_TROCA.isEmpty() ? null : NA_TROCA.remove(personagem);
        if (espera != null) {
            soltar(personagem instanceof IsoZombie z ? z : null, espera, true);
        }
    }

    static void vencidos(long agora) {
        if (!AGUARDANDO_PLANO.isEmpty() || !DO_MATADOR.isEmpty()) {
            limparEsperas(agora);
        }
        if (NA_TROCA.isEmpty()) {
            return;
        }
        List<Map.Entry<IsoGameCharacter, Object[]>> lista;
        synchronized (NA_TROCA) {
            lista = new ArrayList<>(NA_TROCA.entrySet());
        }
        boolean medir = GoreRegistro.ligado();
        for (Map.Entry<IsoGameCharacter, Object[]> e : lista) {
            if (medir && e.getKey() instanceof IsoZombie zumbi && e.getValue().length > 7 && e.getValue()[7] instanceof double[] quadro) {
                medirQuadro(zumbi, quadro);
            }
            if (e.getKey() != null && !GoreVisual.pendente(e.getKey()) && agora - (Long) e.getValue()[5] > ESPERA_DA_TROCA_MS
                    && NA_TROCA.remove(e.getKey()) != null) {
                soltar(e.getKey() instanceof IsoZombie z ? z : null, e.getValue(), false);
            }
        }
    }

    static double[] medirQuadro(IsoZombie zumbi, double[] quadro) {
        double[] q = quadro == null ? quadroVazio() : quadro;
        try {
            amostrar(q, quadroDoJogo(), System.currentTimeMillis(), desvioDaCabeca(zumbi, ondeEsta(zumbi)));
            quadrosMedidos++;
        } catch (Throwable erro) {
            falhar(erro);
        }
        return q;
    }

    static double[] quadroVazio() {
        double[] q = new double[10];
        java.util.Arrays.fill(q, Double.NaN);
        return q;
    }

    static long quadroDoJogo() {
        return zombie.iso.IsoWorld.instance == null ? -1L : zombie.iso.IsoWorld.instance.getFrameNo();
    }

    static float[] desvioDaCabeca(IsoZombie zumbi, float[] cabeca) {
        if (zumbi == null || cabeca == null) {
            return null;
        }
        return new float[] {cabeca[0] - zumbi.getX(), cabeca[1] - zumbi.getY(), cabeca[2] - zumbi.getZ() * GoreBalistica.ANDAR};
    }

    static void amostrar(double[] q, long quadro, long ms, float[] desvio) {
        if (q == null || desvio == null) {
            return;
        }
        if (q[5] != quadro) {
            System.arraycopy(q, 5, q, 0, 5);
        }
        q[5] = quadro;
        q[6] = ms;
        q[7] = desvio[0];
        q[8] = desvio[1];
        q[9] = desvio[2];
    }

    static String[] doQuadro(double[] q, long quadro, long ms, float[] desvio) {
        int i = q == null || desvio == null ? -1 : q[5] < quadro ? 5 : q[0] < quadro ? 0 : -1;
        if (i < 0) {
            return new String[] {"-", "-"};
        }
        double dx = desvio[0] - q[i + 2];
        double dy = desvio[1] - q[i + 3];
        double dz = desvio[2] - q[i + 4];
        return new String[] {String.format(Locale.ROOT, "%.1f", Math.sqrt(dx * dx + dy * dy + dz * dz) * 100.0), Long.toString(ms - (long) q[i + 1])};
    }

    static String emMetros(float x, float y) {
        return String.format(Locale.ROOT, "%.3f,%.3f", x, y);
    }

    static String emCm(float[] daqui, float sx, float sy, float sz) {
        if (daqui == null) {
            return "-";
        }
        return String.format(Locale.ROOT, "%.1f,%.1f,%.1f", (daqui[0] - sx) * 100.0f, (daqui[1] - sy) * 100.0f, (daqui[2] - sz) * 100.0f);
    }

    static float[] largada(GoreBalistica.Plano plano, float[] daqui) {
        if (daqui == null) {
            return new float[3];
        }
        float[] e = {daqui[0] - plano.sx(), daqui[1] - plano.sy(), daqui[2] - plano.sz()};
        float n = (float) Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]);
        return n > LARGADA_LONGE_M ? new float[3] : e;
    }

    static void soltar(IsoZombie zumbi, Object[] espera, boolean naTroca) {
        try {
            GoreBalistica.Plano recebido = (GoreBalistica.Plano) espera[0];
            InventoryItem item = (InventoryItem) espera[1];
            String papel = espera.length > 12 && espera[8] instanceof String p ? p : DO_SERVIDOR;
            float[] aqui = zumbi == null ? null : ondeEsta(zumbi);
            String cabecaEmTexto = (MATADOR.equals(papel) || SOLO.equals(papel)) && aqui != null ? textoDaCabeca(aqui) : null;
            float[] cabeca = cabecaParaOrigem(recebido, cabecaEmTexto);
            String velocidade = espera.length > 13 && espera[13] instanceof String vel ? vel : null;
            GoreBalistica.Plano plano = cabeca == null ? recebido
                    : GoreBalistica.reorigem(recebido, cabeca, cabecaDoTexto(velocidade), velocidade == null ? null : paredeDoVoo(cabeca, (Float) espera[4]));
            if (cabeca != null) {
                float[] pouso = GoreBalistica.centro(plano, plano.total());
                espera[2] = pouso[0];
                espera[3] = pouso[1];
            }
            float[] erro = largada(plano, aqui);
            float cm = (float) Math.sqrt(erro[0] * erro[0] + erro[1] * erro[1] + erro[2] * erro[2]) * 100.0f;
            largadaMaximaCm = Math.max(largadaMaximaCm, cm);
            zombie.iso.IsoCell celula = zombie.iso.IsoWorld.instance == null ? null : zombie.iso.IsoWorld.instance.currentCell;
            if (celula == null) {
                falhas++;
                return;
            }
            IsoFallingClothing caindo = new IsoFallingClothing(celula, plano.sx() + erro[0], plano.sy() + erro[1],
                    (plano.sz() + erro[2]) / GoreBalistica.ANDAR, 0.0f, 0.0f, item);
            CAINDO.add(item);
            caindo.targetX = (Float) espera[2];
            caindo.targetY = (Float) espera[3];
            caindo.targetZ = (Float) espera[4];
            long agora = System.currentTimeMillis();
            NO_AR.put(caindo, new Object[] {plano, agora, erro, espera[6], new int[1], 0.0f});
            if (espera[6] instanceof Integer z) {
                lembrar(z, item, (Float) espera[2], (Float) espera[3], (Float) espera[4]);
            }
            if (naTroca) {
                soltosNaTroca++;
            } else {
                soltosSemTroca++;
            }
            String voado = cabeca != null ? GoreBalistica.texto(plano) : espera.length > 12 && espera[9] instanceof String t ? t : null;
            boolean enviou = false;
            if (MATADOR.equals(papel)) {
                matadorSoltos++;
                DO_MATADOR.put((Long) espera[11], new Object[] {caindo, voado, agora, espera[6]});
                enviou = enviarOrigem((Integer) espera[6], (Integer) espera[12], (Long) espera[11], cabecaEmTexto, agora - (Long) espera[10]);
            }
            if (GoreRegistro.ligado()) {
                String[] quadro = doQuadro(espera.length > 7 && espera[7] instanceof double[] q ? q : null, quadroDoJogo(), agora, desvioDaCabeca(zumbi, aqui));
                GoreRegistro.anotar("cli_chapeu", "z=" + espera[6] + "|na_troca=" + naTroca + "|esperou_ms=" + (agora - (Long) espera[5]) + "|largada_cm="
                        + GoreRegistro.num(cm) + "|t=" + String.format(Locale.ROOT, "%.3f", plano.total()) + "|zumbi=" + (zumbi != null) + "|flags="
                        + plano.flags() + "|erro_cm=" + emCm(aqui, plano.sx(), plano.sy(), plano.sz()) + "|zumbi_em=" + (zumbi == null ? "-" : emMetros(zumbi.getX(), zumbi.getY())) + "|real_em="
                        + (zumbi == null ? "-" : emMetros(zumbi.realx, zumbi.realy)) + "|quadro_cm=" + quadro[0] + "|quadro_ms=" + quadro[1] + "|papel=" + papel
                        + "|plano=" + marca(voado) + "|base=" + marca(espera.length > 12 && espera[9] instanceof String b ? b : null) + "|origem="
                        + (cabeca != null ? "cabeca" : "plano") + "|enviou=" + enviou + "|n=" + (espera.length > 12 ? espera[11] : "-"));
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static float[] posicao(GoreBalistica.Plano plano, float[] erroInicio, float t) {
        return posicao(plano, erroInicio, t, 0.0f);
    }

    static float[] posicao(GoreBalistica.Plano plano, float[] erroInicio, float t, float desde) {
        float[] c = GoreBalistica.centro(plano, Math.min(Math.max(0.0f, t), plano.total()));
        float[] e = GoreBalistica.emenda(erroInicio, t - desde);
        return new float[] {c[0] + e[0], c[1] + e[1], c[2] + e[2]};
    }

    static int timerDoGiro(float angulo) {
        double graus = Math.toDegrees(angulo) % 360.0;
        if (graus < 0.0) {
            graus += 360.0;
        }
        return Math.max(1, 60 - (int) (graus / 6.0));
    }

    public static boolean noAr(Object objeto) {
        if (!GoreChave.ligado() || !(objeto instanceof IsoFallingClothing caindo)) {
            return false;
        }
        Object[] voo = NO_AR.get(caindo);
        if (voo == null) {
            vanillaQuadros++;
            return false;
        }
        try {
            GoreBalistica.Plano plano = (GoreBalistica.Plano) voo[0];
            float t = (System.currentTimeMillis() - (Long) voo[1]) / 1000.0f;
            float[] c = posicao(plano, (float[]) voo[2], t, voo.length > 5 && voo[5] instanceof Float desde ? desde : 0.0f);
            amostrar(voo, t, c);
            if (t >= plano.total()) {
                NO_AR.remove(caindo);
                caindo.setNextX(caindo.targetX);
                caindo.setNextY(caindo.targetY);
                if (largar == null) {
                    Method m = IsoFallingClothing.class.getDeclaredMethod("drop");
                    m.setAccessible(true);
                    largar = m;
                }
                largar.invoke(caindo);
                pousados++;
                return true;
            }
            caindo.setNextX(c[0]);
            caindo.setNextY(c[1]);
            caindo.setZ(c[2] / GoreBalistica.ANDAR);
            if (campoDoTimer == null) {
                Field f = IsoFallingClothing.class.getDeclaredField("dropTimer");
                f.setAccessible(true);
                campoDoTimer = f;
            }
            campoDoTimer.setInt(caindo, timerDoGiro(GoreBalistica.angulo(plano, t)));
            return true;
        } catch (Throwable erro) {
            NO_AR.remove(caindo);
            falhar(erro);
            return false;
        }
    }

    static void amostrar(Object[] voo, float t, float[] c) {
        int[] n = (int[]) voo[4];
        if (!GoreRegistro.ligado() || n[0] >= AMOSTRAS_POR_CHAPEU || amostras >= AMOSTRAS_NO_TOTAL) {
            return;
        }
        n[0]++;
        amostras++;
        GoreRegistro.anotar("cli_chapeu_amostra", "z=" + voo[3] + "|t=" + String.format(Locale.ROOT, "%.3f", t) + "|x="
                + String.format(Locale.ROOT, "%.3f", c[0]) + "|y=" + String.format(Locale.ROOT, "%.3f", c[1]) + "|z="
                + String.format(Locale.ROOT, "%.3f", c[2]));
    }
}
