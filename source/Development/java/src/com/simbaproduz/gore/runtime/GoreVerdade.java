package com.simbaproduz.gore.runtime;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.CRC32;
import se.krka.kahlua.vm.KahluaTable;
import zombie.CombatManager;
import zombie.Lua.LuaEventManager;
import zombie.Lua.LuaManager;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characterTextures.BloodClothingType;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.combat.HitReaction;
import zombie.combat.ShotDirection;
import zombie.core.raknet.UdpConnection;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.IHumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.types.Clothing;
import zombie.inventory.types.HandWeapon;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.network.ServerMap;
import zombie.network.packets.hit.PlayerHitZombiePacket;

public final class GoreVerdade {
    static final String COMANDO = "verdade";
    static final String CAMPO = "vs";
    static final String CAMPO_INTEIRO = "vt";
    static final String CAMPO_ZED = "zd";
    static final String PREFIXO_ZED = "Base.ZedDmg_";
    static final String SEM_ZED = "-";
    static final String ALFABETO = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_.";
    static final int PARTES = 18;
    static final int LETRAS_DO_HASH = 4;
    static final int LETRAS_DA_CONFERENCIA = 2;
    static final int META_DE_BYTES = 100;
    static final int TEXTO_MAXIMO = 4096;
    static final int PELE = -1;
    static final int FURO = 256;
    static final int SEM_FURO = 257;
    static final int SUJEIRA = 512;
    static final int CABECALHO = -1;
    static final char MARCA_DO_INTEIRO = ':';
    static final char MARCA_DA_SUJEIRA = '%';
    static final char MARCA_DA_SAIDA = '-';
    static final int SAIU = -2;
    static final int PARTES_NA_LINHA = 8;
    static final long VALIDADE_DO_GOLPE_NS = 250000000L;
    static final long PEDIDO_A_CADA_MS = 1500L;
    static final long PAUSA_SE_CONTINUA_DIFERENTE_MS = 10000L;
    static final long RESPOSTA_A_CADA_MS = 1000L;
    static final float DISTANCIA_DO_PEDIDO = 80.0f;
    private static final Map<IsoZombie, Base> BASES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> PEDIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Long> ESPERAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Long, Long> RESPOSTAS = new ConcurrentHashMap<>();
    private static final Map<IsoZombie, List<Object[]>> NA_MORTE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Object[]> NO_GOLPE = new ThreadLocal<>();
    private static final ThreadLocal<Object> FURO_DO_GOLPE = new ThreadLocal<>();
    private static volatile Method aplicarSangue;
    private static volatile Method ladoDoTiro;
    private static volatile long enviadas;
    private static volatile long bytesEnviados;
    private static volatile long maiorEnvio;
    private static volatile long acimaDaMeta;
    private static volatile long semBase;
    private static volatile long sanguesDoServidor;
    private static volatile long inteirasEnviadas;
    private static volatile long bytesDasInteiras;
    private static volatile long respostasSeguradas;
    private static volatile long pedidosRecebidos;
    private static volatile long pedidosLonge;
    private static volatile long pedidosSemZumbi;
    private static volatile long recebidas;
    private static volatile long iguais;
    private static volatile long diferentes;
    private static volatile long pecasTrocadas;
    private static volatile long semDono;
    private static volatile long pedidos;
    private static volatile long pedidosSegurados;
    private static volatile long inteirasRecebidas;
    private static volatile long curadas;
    private static volatile long inteirasDiferentes;
    private static volatile long primeirasEnviadas;
    private static volatile long bytesDasPrimeiras;
    private static volatile long maiorPrimeira;
    private static volatile long primeiras;
    private static volatile long primeirasIguais;
    private static volatile long barradasNoGolpe;
    private static volatile long barradasNoGolpeDaRede;
    private static volatile long barradasNaReacao;
    private static volatile long cotosNoCliente;
    private static volatile long golpesDaRede;
    private static volatile long golpesDoZumbi;
    private static volatile long furosDoGolpeBarrados;
    private static volatile long maiorEspera;
    private static volatile long basesDaChegada;
    private static volatile long eventosNoPendente;
    private static volatile long esperandoInventario;
    private static volatile long aplicadasNoInventario;
    private static volatile long saindoForaDaLista;
    private static volatile long saidasEnviadas;
    private static volatile long pecasQueSairam;
    private static volatile long saidasSemPeca;
    private static final Map<Short, Morto> MORTOS = new ConcurrentHashMap<>();
    static final int MORTOS_MAXIMO = 512;
    static final long MORTO_VALIDADE_MS = 120000L;
    static final String MARCA_DO_MORTO = "m";
    private static volatile long mortosDivergentes;
    private static volatile long pedidosDoMorto;
    private static volatile long pedidosDoMortoSegurados;
    private static volatile long pedidosDoMortoSemConexao;
    private static volatile long mortosReconciliados;
    private static volatile long inteirasDoCadaver;
    private static volatile long zedIguais;
    private static volatile long zedTrocados;
    private static volatile long zedRecusados;
    private static volatile long zedNaFila;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    record Base(Estado estado, int id, boolean primeiraEnviada) {
    }

    static final class Estado {
        final String[] tipos;
        final byte[][] sangue;
        final byte[][] sujeira;
        final boolean[][] furos;
        final byte[] pele;
        final byte[] peleSujeira;

        Estado(int pecas) {
            tipos = new String[pecas];
            sangue = new byte[pecas][PARTES];
            sujeira = new byte[pecas][PARTES];
            furos = new boolean[pecas][PARTES];
            pele = new byte[PARTES];
            peleSujeira = new byte[PARTES];
        }

        int pecas() {
            return tipos.length;
        }
    }

    private GoreVerdade() {
    }

    static String contagem() {
        return "verdade_enviadas=" + enviadas + " verdade_bytes=" + bytesEnviados + " verdade_bytes_maior=" + maiorEnvio + " verdade_acima_da_meta="
                + acimaDaMeta + " verdade_sem_base=" + semBase + " verdade_sangues_do_servidor=" + sanguesDoServidor + " verdade_inteiras_enviadas="
                + inteirasEnviadas + " verdade_inteiras_bytes=" + bytesDasInteiras + " verdade_respostas_seguradas=" + respostasSeguradas
                + " verdade_pedidos_recebidos=" + pedidosRecebidos + " verdade_pedidos_longe=" + pedidosLonge + " verdade_pedidos_sem_zumbi="
                + pedidosSemZumbi + " cli_verdade_recebidas=" + recebidas + " cli_verdade_iguais=" + iguais + " cli_verdade_diferentes=" + diferentes
                + " cli_verdade_pecas_trocadas=" + pecasTrocadas + " cli_verdade_sem_dono=" + semDono + " cli_verdade_pedidos=" + pedidos
                + " cli_verdade_pedidos_segurados=" + pedidosSegurados + " cli_verdade_inteiras=" + inteirasRecebidas + " cli_verdade_curadas=" + curadas
                + " cli_verdade_inteiras_diferentes=" + inteirasDiferentes + " verdade_primeiras_enviadas=" + primeirasEnviadas
                + " verdade_primeiras_bytes=" + bytesDasPrimeiras + " verdade_primeiras_bytes_maior=" + maiorPrimeira + " cli_verdade_primeiras="
                + primeiras + " cli_verdade_primeiras_iguais=" + primeirasIguais
                + " cli_verdade_espera_ms_maior=" + maiorEspera + " cli_sangue_do_golpe_barrado=" + barradasNoGolpe
                + " cli_sangue_golpe_da_rede_barrado=" + barradasNoGolpeDaRede + " cli_sangue_da_reacao_barrado=" + barradasNaReacao
                + " cli_sangue_do_coto_barrado=" + cotosNoCliente + " cli_golpes_da_rede=" + golpesDaRede + " cli_golpes_do_zumbi=" + golpesDoZumbi
                + " cli_furo_do_golpe_barrado=" + furosDoGolpeBarrados + " verdade_bases_da_chegada=" + basesDaChegada
                + " cli_verdade_eventos_no_pendente=" + eventosNoPendente + " cli_verdade_esperando_inventario=" + esperandoInventario
                + " cli_verdade_aplicadas_no_inventario=" + aplicadasNoInventario + " cli_verdade_saindo_fora_da_lista=" + saindoForaDaLista
                + " verdade_saidas_enviadas=" + saidasEnviadas + " cli_verdade_pecas_que_sairam=" + pecasQueSairam
                + " cli_verdade_saidas_sem_peca=" + saidasSemPeca + " cli_verdade_mortos_divergentes=" + mortosDivergentes
                + " cli_verdade_pedidos_do_morto=" + pedidosDoMorto + " cli_verdade_pedidos_do_morto_segurados=" + pedidosDoMortoSegurados
                + " cli_verdade_pedidos_do_morto_sem_conexao=" + pedidosDoMortoSemConexao + " cli_verdade_mortos_reconciliados=" + mortosReconciliados
                + " verdade_inteiras_do_cadaver=" + inteirasDoCadaver + " cli_verdade_zed_iguais=" + zedIguais + " cli_verdade_zed_trocados=" + zedTrocados
                + " cli_verdade_zed_recusados=" + zedRecusados + " cli_verdade_zed_na_fila=" + zedNaFila
                + " verdade_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " verdade_ultima_falha=" + ultimaFalha);
    }

    public static boolean semSangueDoGolpe(Object alvo) {
        if (!GameClient.client || !(alvo instanceof IsoZombie zumbi) || !GoreCorte.ativo()) {
            return false;
        }
        ESPERAS.put(zumbi, System.currentTimeMillis());
        barradasNoGolpe++;
        return true;
    }

    public static boolean semSangueLocal(Object personagem) {
        if (!GameClient.client || !(personagem instanceof IsoZombie) || !GoreCorte.ativo() || !noGolpe(personagem, System.nanoTime())) {
            return false;
        }
        barradasNoGolpeDaRede++;
        return true;
    }

    public static void sangueDaReacao(Object zumbi, Object parte, boolean arranhao, boolean mordida, boolean todasAsCamadas) {
        if (GameClient.client && zumbi instanceof IsoZombie && GoreCorte.ativo()) {
            barradasNaReacao++;
            return;
        }
        if (zumbi instanceof IsoGameCharacter personagem) {
            personagem.addBlood((BloodBodyPartType) parte, arranhao, mordida, todasAsCamadas);
        }
    }

    public static void golpeDoZumbi(String evento, Object zumbi, Object atacante, Object parte, Object arma) {
        if (!GameClient.client || !GoreCorte.ativo()) {
            LuaEventManager.triggerEvent(evento, zumbi, atacante, parte, arma);
            return;
        }
        noGolpeDoZumbi(zumbi, () -> LuaEventManager.triggerEvent(evento, zumbi, atacante, parte, arma));
    }

    static void noGolpeDoZumbi(Object zumbi, Runnable vanilla) {
        boolean barrar = GameClient.client && zumbi instanceof IsoZombie && GoreCorte.ativo();
        Object antes = barrar ? FURO_DO_GOLPE.get() : null;
        if (barrar) {
            FURO_DO_GOLPE.set(zumbi);
            golpesDoZumbi++;
        }
        try {
            vanilla.run();
        } finally {
            if (barrar) {
                if (antes == null) {
                    FURO_DO_GOLPE.remove();
                } else {
                    FURO_DO_GOLPE.set(antes);
                }
            }
        }
    }

    public static boolean semFuroLocal(Object personagem) {
        if (!GameClient.client || !(personagem instanceof IsoZombie) || FURO_DO_GOLPE.get() != personagem || !GoreCorte.ativo()) {
            return false;
        }
        furosDoGolpeBarrados++;
        return true;
    }

    static boolean cotoSoNoServidor() {
        if (GameClient.client && GoreCorte.ativo()) {
            cotosNoCliente++;
            return true;
        }
        return false;
    }

    static void entrarNoGolpe(Object pacote) {
        if (!GameClient.client || !GoreCorte.ativo() || !(pacote instanceof PlayerHitZombiePacket golpe)
                || !(golpe.getTargetCharacter() instanceof IsoZombie zumbi)) {
            return;
        }
        NO_GOLPE.set(new Object[] {zumbi, System.nanoTime()});
        golpesDaRede++;
    }

    static void sairDoGolpe() {
        NO_GOLPE.remove();
    }

    static boolean noGolpe(Object personagem, long agoraNs) {
        Object[] golpe = NO_GOLPE.get();
        return golpe != null && golpe[0] == personagem && golpe[1] instanceof Long desde && agoraNs - desde < VALIDADE_DO_GOLPE_NS;
    }

    static void esquecer(IsoZombie zumbi) {
        BASES.remove(zumbi);
        PEDIDOS.remove(zumbi);
        ESPERAS.remove(zumbi);
        GoreChegada.esquecer(zumbi);
    }

    static boolean tocado(IsoZombie zumbi) {
        Base b = zumbi == null ? null : BASES.get(zumbi);
        return b != null && b.id() == zumbi.getOnlineID();
    }

    static void antesDoGolpe(IsoZombie zumbi) {
        if (!GameServer.server || zumbi == null) {
            return;
        }
        try {
            if (!tocado(zumbi)) {
                BASES.put(zumbi, new Base(ler(zumbi), zumbi.getOnlineID(), false));
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void zerarBase(IsoZombie zumbi) {
        BASES.remove(zumbi);
    }

    static boolean baseDaChegada(IsoZombie zumbi, Estado estado) {
        if (!GameServer.server || zumbi == null || estado == null) {
            return false;
        }
        synchronized (BASES) {
            Base b = BASES.get(zumbi);
            if (b != null && b.id() == zumbi.getOnlineID()) {
                return false;
            }
            BASES.put(zumbi, new Base(estado, zumbi.getOnlineID(), true));
            basesDaChegada++;
            return true;
        }
    }

    static boolean sangueDoGolpe(IsoZombie zumbi, IsoGameCharacter atacante, HandWeapon arma, String reacao) {
        if (!GameServer.server || zumbi == null || atacante == null || arma == null) {
            return false;
        }
        try {
            Method aplicar = aplicarSangue;
            Method lado = ladoDoTiro;
            if (aplicar == null || lado == null) {
                aplicar = CombatManager.class.getDeclaredMethod("applyBlood", HandWeapon.class, IsoGameCharacter.class, HitReaction.class,
                        ShotDirection.class);
                lado = CombatManager.class.getDeclaredMethod("calculateShotDirection", IsoGameCharacter.class, IsoGameCharacter.class);
                aplicar.setAccessible(true);
                lado.setAccessible(true);
                aplicarSangue = aplicar;
                ladoDoTiro = lado;
            }
            CombatManager combate = CombatManager.getInstance();
            Object direcao = lado.invoke(combate, atacante, zumbi);
            aplicar.invoke(combate, arma, zumbi, HitReaction.fromString(reacao == null ? "" : reacao), direcao);
            sanguesDoServidor++;
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static String doEvento(IsoZombie zumbi, long evento, boolean letal) {
        if (!GameServer.server || zumbi == null) {
            return null;
        }
        try {
            Estado agora = ler(zumbi);
            Base b = BASES.get(zumbi);
            boolean comBase = b != null && b.id() == zumbi.getOnlineID();
            boolean inteiro = !comBase || !b.primeiraEnviada();
            String texto = inteiro ? inteiroCompacto(agora) : letras(hash(agora), LETRAS_DO_HASH) + delta(b.estado(), agora);
            BASES.put(zumbi, new Base(agora, zumbi.getOnlineID(), true));
            String hash = texto.substring(0, LETRAS_DO_HASH);
            int bytes = bytesDoCampo(CAMPO, texto);
            int mudancas = valores(operacoes(entradas(texto)));
            enviadas++;
            bytesEnviados += bytes;
            maiorEnvio = Math.max(maiorEnvio, bytes);
            if (bytes > META_DE_BYTES) {
                acimaDaMeta++;
            }
            if (!comBase) {
                semBase++;
            }
            if (inteiro) {
                primeirasEnviadas++;
                bytesDasPrimeiras += bytes;
                maiorPrimeira = Math.max(maiorPrimeira, bytes);
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_verdade", "z=" + zumbi.getOnlineID() + "|ev=" + evento + "|bytes=" + bytes + "|mudancas="
                        + mudancas + "|pecas=" + agora.pecas() + "|hash=" + hash + "|base=" + (comBase ? "sim" : "nao") + "|inteiro=" + (inteiro ? "sim" : "nao")
                        + "|letal=" + letal + "|morto=" + zumbi.isDead() + "|lista=" + lista(zumbi));
            }
            return texto;
        } catch (Throwable erro) {
            falhar(erro);
            return null;
        }
    }

    static boolean temMudanca(String texto) {
        return texto != null && texto.length() > LETRAS_DO_HASH;
    }

    static void noCliente(KahluaTable evento, IsoZombie zumbi, long numero, boolean letal) {
        if (!GameClient.client || evento == null || evento.rawget(CAMPO) == null) {
            return;
        }
        try {
            String texto = GoreRede.texto(evento, CAMPO, TEXTO_MAXIMO);
            boolean inteiro = inteiro(texto);
            List<int[]> ops = texto == null || texto.length() < LETRAS_DO_HASH ? null : operacoes(entradas(texto));
            if (ops == null) {
                GoreRede.invalido("verdade_formato");
                return;
            }
            recebidas++;
            if (letal && zumbi != null) {
                GoreReguas.morreu(zumbi);
            }
            if (zumbi != null && GoreChegada.eventoNoPendente(zumbi, ops, inteiro, numero(texto, 0, LETRAS_DO_HASH))) {
                eventosNoPendente++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_verdade", "z=" + chave(evento) + "|ev=" + numero + "|ops=" + valores(ops) + "|hash=" + texto.substring(0, LETRAS_DO_HASH)
                            + "|resultado=pendente|dono=pendente|inteiro=" + (inteiro ? "sim" : "nao") + "|letal=" + letal);
                }
                return;
            }
            if (zumbi != null && esperaInventario(zumbi)) {
                NA_MORTE.computeIfAbsent(zumbi, k -> Collections.synchronizedList(new ArrayList<>()))
                        .add(new Object[] {evento, texto, ops, inteiro, numero, letal, System.currentTimeMillis()});
                esperandoInventario++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_verdade", "z=" + chave(evento) + "|ev=" + numero + "|ops=" + valores(ops) + "|hash=" + texto.substring(0, LETRAS_DO_HASH)
                            + "|resultado=espera_inventario|dono=zumbi_morto|lista=vestidos_vazios|inteiro=" + (inteiro ? "sim" : "nao") + "|letal=" + letal);
                }
                return;
            }
            aplicarNoCliente(evento, texto, ops, inteiro, zumbi, numero, letal, -1L);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean esperaInventario(IsoZombie zumbi) {
        if (!GameClient.client || zumbi == null || !zumbi.isUsingWornItems()) {
            return false;
        }
        zombie.characters.WornItems.WornItems vestidos = zumbi.getWornItems();
        return vestidos == null || vestidos.isEmpty();
    }

    public static void inventarioDaMorte(Object personagem) {
        if (!GoreChave.ligado() || !GameClient.client || !(personagem instanceof IsoZombie zumbi)) {
            return;
        }
        GoreCadaver.guardarVestidosDoPacote(zumbi);
        List<Object[]> guardados = NA_MORTE.remove(zumbi);
        if (guardados == null) {
            return;
        }
        try {
            List<Object[]> copia;
            synchronized (guardados) {
                copia = new ArrayList<>(guardados);
            }
            long agora = System.currentTimeMillis();
            for (Object[] g : copia) {
                @SuppressWarnings("unchecked")
                List<int[]> ops = (List<int[]>) g[2];
                aplicadasNoInventario++;
                aplicarNoCliente((KahluaTable) g[0], (String) g[1], ops, (Boolean) g[3], zumbi, (Long) g[4], (Boolean) g[5], agora - (Long) g[6]);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static String lista(IHumanVisual dono) {
        return dono instanceof IsoZombie z ? z.isUsingWornItems() ? "vestidos" : "itens" : "cadaver";
    }

    static String zedDoServidor(IHumanVisual dono) {
        HumanVisual visual = dono == null ? null : dono.getHumanVisual();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        StringBuilder s = new StringBuilder();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            ItemVisual v = corpo.get(i);
            String tipo = v == null ? null : v.getItemType();
            if (tipo != null && tipo.startsWith(PREFIXO_ZED)) {
                s.append(s.isEmpty() ? "" : ",").append(tipo.substring(PREFIXO_ZED.length())).append('@').append(v.getTextureChoice()).append('.')
                        .append(v.getBaseTexture());
            }
        }
        return s.isEmpty() ? SEM_ZED : s.toString();
    }

    static List<Object[]> lerZed(String texto) {
        List<Object[]> lista = new ArrayList<>();
        if (SEM_ZED.equals(texto)) {
            return lista;
        }
        for (String item : texto.split(",")) {
            int arroba = item.indexOf('@');
            int ponto = item.lastIndexOf('.');
            if (arroba <= 0 || ponto <= arroba + 1 || ponto == item.length() - 1) {
                return null;
            }
            try {
                lista.add(new Object[] {PREFIXO_ZED + item.substring(0, arroba), Integer.parseInt(item.substring(arroba + 1, ponto)),
                    Integer.parseInt(item.substring(ponto + 1))});
            } catch (NumberFormatException erro) {
                return null;
            }
        }
        return lista;
    }

    static boolean zedNoCliente(KahluaTable evento, IHumanVisual dono) {
        if (dono == null || evento == null || evento.rawget(CAMPO_ZED) == null) {
            return false;
        }
        String texto = GoreRede.texto(evento, CAMPO_ZED, TEXTO_MAXIMO);
        List<Object[]> lista = texto == null ? null : lerZed(texto);
        if (lista == null) {
            zedRecusados++;
            GoreRede.invalido("verdade_zed");
            return false;
        }
        if (texto.equals(zedDoServidor(dono))) {
            zedIguais++;
            return false;
        }
        zedTrocados++;
        Runnable acao = () -> trocarZed(dono, lista);
        if (dono instanceof IsoZombie zumbi && GoreVisual.pendente(zumbi)) {
            zedNaFila++;
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ZED, null, null, acao);
            return true;
        }
        acao.run();
        if (dono instanceof IsoDeadBody cadaver) {
            GoreCadaver.redesenhar(cadaver);
        }
        return true;
    }

    static void trocarZed(IHumanVisual dono, List<Object[]> lista) {
        HumanVisual visual = dono.getHumanVisual();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return;
        }
        corpo.removeIf(v -> v != null && v.getItemType() != null && v.getItemType().startsWith(PREFIXO_ZED));
        for (Object[] z : lista) {
            corpo.add(itemDoZed((String) z[0], (Integer) z[1], (Integer) z[2]));
        }
    }

    static ItemVisual itemDoZed(String tipo, int textura, int base) {
        ItemVisual v = new ItemVisual();
        v.setItemType(tipo);
        zombie.scripting.objects.Item script = zombie.scripting.ScriptManager.instance == null ? null : zombie.scripting.ScriptManager.instance.getItem(tipo);
        zombie.core.skinnedmodel.population.ClothingItem roupa = script == null ? null : script.getClothingItemAsset();
        if (roupa != null) {
            zombie.core.skinnedmodel.population.ClothingItemReference referencia = new zombie.core.skinnedmodel.population.ClothingItemReference();
            referencia.itemGuid = roupa.guid;
            referencia.randomize();
            v.synchWithOutfit(referencia);
        } else {
            v.setClothingItemName(tipo.substring(tipo.indexOf('.') + 1));
        }
        v.setTextureChoice(textura);
        v.setBaseTexture(base);
        return v;
    }

    static void aplicarNoCliente(KahluaTable evento, String texto, List<int[]> ops, boolean inteiro, IsoZombie zumbi, long numero, boolean letal,
                                 long esperouInventario) {
        try {
            IHumanVisual dono = zumbi;
            String quem = zumbi == null ? "cadaver" : zumbi.isDead() ? "zumbi_morto" : "zumbi_vivo";
            if (dono == null) {
                Integer id = GoreRede.inteiro(evento, "id", Short.MIN_VALUE, Short.MAX_VALUE);
                dono = id == null ? null : GoreCorte.cadaverRecente((short) id.intValue());
            }
            Long desde = zumbi == null ? null : ESPERAS.remove(zumbi);
            long espera = desde == null ? -1L : System.currentTimeMillis() - desde;
            if (espera > maiorEspera) {
                maiorEspera = espera;
            }
            if (dono == null) {
                semDono++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_verdade", "z=" + chave(evento) + "|ev=" + numero + "|ops=" + valores(ops) + "|resultado=sem_dono|letal=" + letal);
                }
                return;
            }
            Estado antes = inteiro ? ler(dono) : null;
            int[] feito = aplicar(ops, dono, inteiro);
            if (letal) {
                zedNoCliente(evento, dono);
            }
            Estado depois = ler(dono);
            String local = letras(hash(depois), LETRAS_DO_HASH);
            String doServidor = texto.substring(0, LETRAS_DO_HASH);
            boolean igual = local.equals(doServidor);
            if (igual) {
                iguais++;
            } else {
                diferentes++;
            }
            pecasTrocadas += feito[1];
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_verdade", "z=" + chave(evento) + "|ev=" + numero + "|ops=" + valores(ops) + "|aplicadas=" + feito[0] + "|trocadas="
                        + feito[1] + "|mudou=" + (feito[2] > 0) + "|hash=" + doServidor + "|local=" + local + "|resultado=" + (igual ? "igual" : "diferente")
                        + "|dono=" + quem + "|lista=" + lista(dono) + "|pecas=" + depois.pecas() + "|inventario_ms=" + esperouInventario + "|espera_ms=" + espera
                        + "|inteiro=" + (inteiro ? "sim" : "nao") + "|letal=" + letal);
            }
            if (inteiro) {
                primeiras++;
                if (igual) {
                    primeirasIguais++;
                }
                anotarPrimeira(chave(evento), numero, "evento", bytesDoCampo(CAMPO, texto), antes, depois, feito[1], doServidor, igual, quem);
            }
            Integer chaveDoDono = GoreRede.inteiro(evento, "id", Short.MIN_VALUE, Short.MAX_VALUE);
            if (zumbi != null && !zumbi.isDead()) {
                if (chaveDoDono != null) {
                    MORTOS.remove(chaveDoDono.shortValue());
                }
                if (!igual) {
                    pedir(zumbi, "hash");
                }
            } else if (chaveDoDono != null) {
                doMorto(chaveDoDono.shortValue(), igual, zumbi == null ? "cadaver" : "morto", "evento");
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static final class Morto {
        final java.util.Set<String> motivos = new java.util.HashSet<>();
        final long desde = System.currentTimeMillis();
        volatile boolean divergente;
    }

    static IHumanVisual donoDoMorto(IsoZombie zumbi, IsoDeadBody cadaver) {
        return (zumbi == null || zumbi.isDead()) && cadaver != null ? cadaver : zumbi;
    }

    static void doMorto(short id, boolean igual, String motivo, String origem) {
        if (!GameClient.client || !GoreCorte.ativo()) {
            return;
        }
        Morto m = MORTOS.get(id);
        if (igual) {
            if (m != null && m.divergente) {
                MORTOS.remove(id);
                mortosReconciliados++;
                anotarMorto(id, "reconciliado", motivo, origem, m);
            }
            return;
        }
        if (m == null) {
            if (MORTOS.size() >= MORTOS_MAXIMO) {
                long agora = System.currentTimeMillis();
                MORTOS.entrySet().removeIf(e -> agora - e.getValue().desde > MORTO_VALIDADE_MS);
            }
            m = new Morto();
            MORTOS.put(id, m);
        }
        if (!m.divergente) {
            m.divergente = true;
            mortosDivergentes++;
            anotarMorto(id, "divergente", motivo, origem, m);
        }
        if (!"inteira".equals(origem)) {
            pedirMorto(id, motivo, m);
        }
    }

    static boolean pedirMorto(short id, String motivo, Morto m) {
        synchronized (m.motivos) {
            if (!m.motivos.add(motivo)) {
                pedidosDoMortoSegurados++;
                anotarMorto(id, "segurado", motivo, "pedido", m);
                return false;
            }
        }
        pedidosDoMorto++;
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_verdade_pedido", "z=" + id + "|motivo=" + motivo);
        }
        if (GameClient.connection == null) {
            pedidosDoMortoSemConexao++;
            return false;
        }
        KahluaTable pedido = LuaManager.platform.newTable();
        pedido.rawset("id", (double) id);
        pedido.rawset(MARCA_DO_MORTO, Boolean.TRUE);
        GoreRede.pedirAoServidor(IsoPlayer.getInstance(), COMANDO, pedido);
        return true;
    }

    static void anotarMorto(short id, String resultado, String motivo, String origem, Morto m) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_verdade_morto", "z=" + id + "|resultado=" + resultado + "|motivo=" + motivo + "|origem=" + origem + "|desde_ms="
                    + (System.currentTimeMillis() - m.desde) + "|motivos=" + String.join(",", new java.util.TreeSet<>(m.motivos)));
        }
    }

    static void cadaverNasceu(IsoZombie zumbi, IsoDeadBody cadaver) {
        if (!GameClient.client || zumbi == null || cadaver == null) {
            return;
        }
        Morto m = MORTOS.get(zumbi.getOnlineID());
        if (m != null && m.divergente) {
            pedirMorto(zumbi.getOnlineID(), "cadaver", m);
        }
    }

    static boolean temMorto(short id) {
        Morto m = MORTOS.get(id);
        return m != null && m.divergente;
    }

    static String motivosDoMorto(short id) {
        Morto m = MORTOS.get(id);
        if (m == null) {
            return "-";
        }
        synchronized (m.motivos) {
            return String.join(",", new java.util.TreeSet<>(m.motivos));
        }
    }

    static boolean pedir(IsoZombie zumbi, String motivo) {
        if (!GameClient.client || zumbi == null || !GoreCorte.ativo()) {
            return false;
        }
        long agora = System.currentTimeMillis();
        Long antes = PEDIDOS.get(zumbi);
        if (antes != null && agora - antes < PEDIDO_A_CADA_MS) {
            pedidosSegurados++;
            return false;
        }
        PEDIDOS.put(zumbi, agora);
        KahluaTable pedido = LuaManager.platform.newTable();
        pedido.rawset("id", (double) zumbi.getOnlineID());
        GoreRede.pedirAoServidor(IsoPlayer.getInstance(), COMANDO, pedido);
        pedidos++;
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_verdade_pedido", "z=" + zumbi.getOnlineID() + "|motivo=" + motivo);
        }
        return true;
    }

    static boolean pedidoDoCliente(Object jogador, KahluaTable pedido) {
        if (!GameServer.server || !(jogador instanceof IsoPlayer remetente) || pedido == null) {
            return false;
        }
        Integer id = GoreRede.inteiro(pedido, "id", Short.MIN_VALUE, Short.MAX_VALUE);
        if (id == null) {
            return GoreRede.invalido("verdade_pedido");
        }
        pedidosRecebidos++;
        short chaveDoPedido = (short) id.intValue();
        IsoZombie zumbi = ServerMap.instance.zombieMap.get(chaveDoPedido);
        if (Boolean.TRUE.equals(pedido.rawget(MARCA_DO_MORTO)) && zumbi != null && !zumbi.isDead()) {
            zumbi = null;
        }
        IHumanVisual dono = donoDoMorto(zumbi, zumbi == null || zumbi.isDead() ? GoreCorte.cadaverRecente(chaveDoPedido) : null);
        if (!(dono instanceof zombie.iso.IsoMovingObject objeto)) {
            pedidosSemZumbi++;
            return true;
        }
        UdpConnection conexao = GameServer.getConnectionFromPlayer(remetente);
        if (Math.hypot(objeto.getX() - remetente.getX(), objeto.getY() - remetente.getY()) > DISTANCIA_DO_PEDIDO
                && (conexao == null || !conexao.isRelevantTo(objeto.getX(), objeto.getY()))) {
            pedidosLonge++;
            return true;
        }
        return conexao != null && mandarInteira(dono, chaveDoPedido, conexao, "pedido");
    }

    static boolean mandarInteira(IsoZombie zumbi, UdpConnection conexao, String motivo) {
        return zumbi != null && mandarInteira(zumbi, zumbi.getOnlineID(), conexao, motivo);
    }

    static KahluaTable respostaInteira(IHumanVisual dono, short id, Estado estado) {
        KahluaTable resposta = dono instanceof IsoZombie zumbi ? GoreRede.tabela(zumbi) : LuaManager.platform.newTable();
        resposta.rawset("id", (double) id);
        resposta.rawset(CAMPO_INTEIRO, inteiroCompacto(estado));
        if (!(dono instanceof IsoZombie zumbi) || zumbi.isDead()) {
            resposta.rawset(MARCA_DO_MORTO, Boolean.TRUE);
        }
        return resposta;
    }

    static Estado estadoDoServidor(IHumanVisual dono) {
        return dono instanceof IsoZombie zumbi ? GoreChegada.verdadeDoServidor(zumbi) : ler(dono);
    }

    static boolean mandarInteira(IHumanVisual dono, short id, UdpConnection conexao, String motivo) {
        if (!GameServer.server || dono == null || conexao == null) {
            return false;
        }
        try {
            long agora = System.currentTimeMillis();
            long chave = conexao.getConnectedGUID() * 65599L + id;
            Long antes = RESPOSTAS.get(chave);
            if (antes != null && agora - antes < RESPOSTA_A_CADA_MS) {
                respostasSeguradas++;
                return true;
            }
            if (RESPOSTAS.size() > 2048) {
                RESPOSTAS.entrySet().removeIf(e -> agora - e.getValue() > 10000L);
            }
            RESPOSTAS.put(chave, agora);
            Estado estado = estadoDoServidor(dono);
            String hash = letras(hash(estado), LETRAS_DO_HASH);
            KahluaTable resposta = respostaInteira(dono, id, estado);
            String texto = (String) resposta.rawget(CAMPO_INTEIRO);
            if (texto.length() > TEXTO_MAXIMO) {
                return GoreRede.invalido("verdade_inteira_grande");
            }
            if (dono instanceof IsoDeadBody) {
                inteirasDoCadaver++;
            }
            GameServer.sendServerCommand(GoreRede.MODULO, COMANDO, resposta, conexao);
            GoreRede.contarBytes(COMANDO, resposta);
            int bytes = bytesDoCampo(CAMPO_INTEIRO, texto);
            inteirasEnviadas++;
            bytesDasInteiras += bytes;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("srv_verdade_inteira", "z=" + id + "|bytes=" + bytes + "|pecas=" + estado.pecas() + "|hash=" + hash
                        + "|motivo=" + motivo + "|morto=" + (!(dono instanceof IsoZombie z) || z.isDead()) + "|dono="
                        + (dono instanceof IsoDeadBody ? "cadaver" : "zumbi"));
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static boolean inteiraDoServidor(Object args) {
        if (!GameClient.client || !(args instanceof KahluaTable resposta)) {
            return false;
        }
        try {
            String texto = GoreRede.texto(resposta, CAMPO_INTEIRO, TEXTO_MAXIMO);
            List<int[]> ops = inteiro(texto) ? operacoes(entradas(texto)) : null;
            if (ops == null) {
                return GoreRede.invalido("verdade_inteira_formato");
            }
            inteirasRecebidas++;
            IsoZombie zumbi = GoreRede.zumbi(resposta);
            if (Boolean.TRUE.equals(resposta.rawget(MARCA_DO_MORTO)) && zumbi != null && !zumbi.isDead()) {
                zumbi = null;
            }
            if (zumbi != null && GoreChegada.respostaComoChegada(zumbi, ops, numero(texto, 0, LETRAS_DO_HASH), bytesDoCampo(CAMPO_INTEIRO, texto))) {
                return true;
            }
            Integer chaveDaResposta = GoreRede.inteiro(resposta, "id", Short.MIN_VALUE, Short.MAX_VALUE);
            boolean morto = zumbi == null || zumbi.isDead();
            IHumanVisual dono = donoDoMorto(zumbi, morto && chaveDaResposta != null ? GoreCorte.cadaverRecente(chaveDaResposta.shortValue()) : null);
            if (dono == null) {
                semDono++;
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_verdade_inteira", "z=" + chave(resposta) + "|resultado=sem_dono");
                }
                return true;
            }
            String quem = dono instanceof IsoDeadBody ? "cadaver" : morto ? "zumbi_morto" : "zumbi_vivo";
            Estado antes = ler(dono);
            int[] feito = aplicar(ops, dono, true);
            Estado depois = ler(dono);
            String local = letras(hash(depois), LETRAS_DO_HASH);
            String doServidor = texto.substring(0, LETRAS_DO_HASH);
            boolean igual = local.equals(doServidor);
            if (igual) {
                curadas++;
            } else {
                inteirasDiferentes++;
                if (zumbi != null) {
                    PEDIDOS.put(zumbi, System.currentTimeMillis() + PAUSA_SE_CONTINUA_DIFERENTE_MS - PEDIDO_A_CADA_MS);
                }
            }
            pecasTrocadas += feito[1];
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_verdade_inteira", "z=" + chave(resposta) + "|ops=" + valores(ops) + "|aplicadas=" + feito[0] + "|trocadas=" + feito[1]
                        + "|mudou=" + (feito[2] > 0) + "|hash=" + doServidor + "|local=" + local + "|resultado=" + (igual ? "igual" : "diferente") + "|dono="
                        + quem + "|motivos=" + (chaveDaResposta == null ? "-" : motivosDoMorto(chaveDaResposta.shortValue())));
            }
            anotarPrimeira(chave(resposta), -1L, "pedido", bytesDoCampo(CAMPO_INTEIRO, texto), antes, depois, feito[1], doServidor, igual, quem);
            if (morto && chaveDaResposta != null) {
                doMorto(chaveDaResposta.shortValue(), igual, dono instanceof IsoDeadBody ? "cadaver" : "morto", "inteira");
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static void anotarPrimeira(String z, long numero, String origem, int bytes, Estado antes, Estado depois, int trocadas, String doServidor,
                               boolean igual, String quem) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        java.util.Set<Integer> partes = new java.util.TreeSet<>();
        int[] campos = diferencas(antes, depois, partes);
        GoreRegistro.anotar("cli_verdade_primeira", "z=" + z + "|ev=" + numero + "|origem=" + origem + "|bytes=" + bytes + "|pecas=" + depois.pecas()
                + "|roupa_sangue=" + campos[0] + "|furos=" + campos[1] + "|pele=" + campos[2] + "|roupa_sujeira=" + campos[3] + "|pele_sujeira=" + campos[4]
                + "|trocadas=" + trocadas + "|partes=" + nomesDasPartes(partes) + "|hash=" + doServidor + "|antes=" + letras(hash(antes), LETRAS_DO_HASH)
                + "|depois=" + letras(hash(depois), LETRAS_DO_HASH) + "|resultado=" + (igual ? "igual" : "diferente") + "|dono=" + quem);
    }

    static int[] diferencas(Estado antes, Estado depois, java.util.Set<Integer> partes) {
        int[] campos = new int[5];
        int pecas = Math.min(antes.pecas(), depois.pecas());
        for (int i = 0; i < pecas; i++) {
            for (int p = 0; p < PARTES; p++) {
                if (antes.sangue[i][p] != depois.sangue[i][p]) {
                    campos[0]++;
                    partes.add(p);
                }
                if (antes.furos[i][p] != depois.furos[i][p]) {
                    campos[1]++;
                    partes.add(p);
                }
                if (antes.sujeira[i][p] != depois.sujeira[i][p]) {
                    campos[3]++;
                    partes.add(p);
                }
            }
        }
        for (int p = 0; p < PARTES; p++) {
            if (antes.pele[p] != depois.pele[p]) {
                campos[2]++;
                partes.add(p);
            }
            if (antes.peleSujeira[p] != depois.peleSujeira[p]) {
                campos[4]++;
                partes.add(p);
            }
        }
        return campos;
    }

    static String nomesDasPartes(java.util.Set<Integer> partes) {
        if (partes.isEmpty()) {
            return "-";
        }
        StringBuilder s = new StringBuilder();
        int n = 0;
        for (int p : partes) {
            if (n == PARTES_NA_LINHA) {
                s.append(",+").append(partes.size() - n);
                break;
            }
            if (n > 0) {
                s.append(',');
            }
            s.append(BloodBodyPartType.FromIndex(p).name());
            n++;
        }
        return s.toString();
    }

    static String chave(KahluaTable t) {
        return t != null && t.rawget("id") instanceof Double id ? Integer.toString(id.intValue()) : "-";
    }

    static int bytesDoCampo(String chave, String valor) {
        return 1 + 2 + chave.length() + 1 + 2 + valor.length();
    }

    static String tipo(ItemVisual v) {
        String t = v == null ? null : v.getItemType();
        return t == null ? "" : t;
    }

    static int byteDe(float valor) {
        return Math.max(0, Math.min(255, Math.round(valor * 255.0f)));
    }

    static float valorDe(int b) {
        return Math.min(1.0f, (b + 0.5f) / 255.0f);
    }

    static List<ItemVisual> canonica(IHumanVisual dono) {
        ItemVisuals lista = new ItemVisuals();
        dono.getItemVisuals(lista);
        IsoGameCharacter personagem = GameClient.client && dono instanceof IsoGameCharacter p ? p : null;
        List<ItemVisual> ordem = new ArrayList<>(lista.size());
        for (int i = 0; i < lista.size(); i++) {
            ItemVisual v = lista.get(i);
            if (v == null) {
                continue;
            }
            if (saindo(personagem, v)) {
                saindoForaDaLista++;
                continue;
            }
            ordem.add(v);
        }
        ordem.sort((a, b) -> tipo(a).compareTo(tipo(b)));
        return ordem;
    }

    static boolean saindo(IsoGameCharacter personagem, ItemVisual v) {
        return personagem != null && (GoreVisual.saindo(personagem, v) || v.getInventoryItem() != null && GoreVisual.saindo(personagem, v.getInventoryItem())
                || GoreChapeu.aguardandoPlano(personagem, v));
    }

    static Estado ler(IHumanVisual dono) {
        List<ItemVisual> pecas = canonica(dono);
        Estado e = new Estado(pecas.size());
        for (int i = 0; i < pecas.size(); i++) {
            ItemVisual v = pecas.get(i);
            e.tipos[i] = tipo(v);
            for (int p = 0; p < PARTES; p++) {
                BloodBodyPartType parte = BloodBodyPartType.FromIndex(p);
                e.sangue[i][p] = (byte) byteDe(v.getBlood(parte));
                e.sujeira[i][p] = (byte) byteDe(v.getDirt(parte));
                e.furos[i][p] = v.getHole(parte) > 0.0f;
            }
        }
        HumanVisual pele = dono.getHumanVisual();
        for (int p = 0; pele != null && p < PARTES; p++) {
            BloodBodyPartType parte = BloodBodyPartType.FromIndex(p);
            e.pele[p] = (byte) byteDe(pele.getBlood(parte));
            e.peleSujeira[p] = (byte) byteDe(pele.getDirt(parte));
        }
        return e;
    }

    static int hash(Estado e) {
        CRC32 crc = new CRC32();
        crc.update(e.pecas());
        for (int i = 0; i < e.pecas(); i++) {
            int t = e.tipos[i].hashCode();
            crc.update(t >>> 24);
            crc.update(t >>> 16);
            crc.update(t >>> 8);
            crc.update(t);
            crc.update(e.sangue[i]);
            crc.update(e.sujeira[i]);
            int bits = 0;
            for (int p = 0; p < PARTES; p++) {
                if (e.furos[i][p]) {
                    bits |= 1 << p;
                }
            }
            crc.update(bits >>> 16);
            crc.update(bits >>> 8);
            crc.update(bits);
        }
        crc.update(e.pele);
        crc.update(e.peleSujeira);
        return (int) (crc.getValue() & 0xFFFFFFL);
    }

    static String letras(int valor, int quantas) {
        char[] s = new char[quantas];
        int v = valor;
        for (int i = quantas - 1; i >= 0; i--) {
            s[i] = ALFABETO.charAt(v & 63);
            v >>>= 6;
        }
        return new String(s);
    }

    static int numero(String s, int de, int quantas) {
        int v = 0;
        for (int i = 0; i < quantas; i++) {
            int d = ALFABETO.indexOf(s.charAt(de + i));
            if (d < 0) {
                return -1;
            }
            v = v << 6 | d;
        }
        return v;
    }

    static int conferencia(String tipo) {
        return (tipo == null ? 0 : tipo.hashCode()) & 4095;
    }

    static int valores(List<int[]> ops) {
        int n = 0;
        for (int i = 0; ops != null && i < ops.size(); i++) {
            n += ops.get(i)[2] == CABECALHO ? 0 : 1;
        }
        return ops == null ? -1 : n;
    }

    static String inteiroCompacto(Estado e) {
        return letras(hash(e), LETRAS_DO_HASH) + MARCA_DO_INTEIRO + delta(null, e);
    }

    static boolean inteiro(String texto) {
        return texto != null && texto.length() > LETRAS_DO_HASH && texto.charAt(LETRAS_DO_HASH) == MARCA_DO_INTEIRO;
    }

    static String entradas(String texto) {
        return texto.substring(inteiro(texto) ? LETRAS_DO_HASH + 1 : LETRAS_DO_HASH);
    }

    static String delta(Estado base, Estado agora) {
        StringBuilder s = new StringBuilder();
        int j = 0;
        for (int b = 0; base != null && b < base.pecas(); b++) {
            String t = base.tipos[b];
            while (j < agora.pecas() && agora.tipos[j].compareTo(t) < 0) {
                j++;
            }
            if (j < agora.pecas() && agora.tipos[j].equals(t)) {
                j++;
                continue;
            }
            s.append(',').append(MARCA_DA_SAIDA).append(letras(conferencia(t), LETRAS_DA_CONFERENCIA));
            saidasEnviadas++;
        }
        j = 0;
        int limite = Math.min(agora.pecas(), ALFABETO.length());
        for (int i = 0; i < limite; i++) {
            String t = agora.tipos[i];
            while (base != null && j < base.pecas() && base.tipos[j].compareTo(t) < 0) {
                j++;
            }
            int k = -1;
            if (base != null && j < base.pecas() && base.tipos[j].equals(t)) {
                k = j;
                j++;
            }
            boolean aberto = false;
            for (int p = 0; p < PARTES; p++) {
                int velho = k < 0 ? 0 : base.sangue[k][p] & 0xFF;
                int novo = agora.sangue[i][p] & 0xFF;
                int sujeiraVelha = k < 0 ? 0 : base.sujeira[k][p] & 0xFF;
                int sujeiraNova = agora.sujeira[i][p] & 0xFF;
                boolean furoVelho = k >= 0 && base.furos[k][p];
                boolean furoNovo = agora.furos[i][p];
                if (velho == novo && sujeiraVelha == sujeiraNova && furoVelho == furoNovo) {
                    continue;
                }
                if (!aberto) {
                    s.append(',').append(ALFABETO.charAt(i)).append(letras(conferencia(t), LETRAS_DA_CONFERENCIA));
                    aberto = true;
                }
                if (velho != novo) {
                    s.append(ALFABETO.charAt(p)).append(letras(novo, 2));
                }
                if (sujeiraVelha != sujeiraNova) {
                    s.append(MARCA_DA_SUJEIRA).append(ALFABETO.charAt(p)).append(letras(sujeiraNova, 2));
                }
                if (furoVelho != furoNovo) {
                    s.append(furoNovo ? '+' : '-').append(ALFABETO.charAt(p));
                }
            }
        }
        boolean aberto = false;
        for (int p = 0; p < PARTES; p++) {
            int velho = base == null ? 0 : base.pele[p] & 0xFF;
            int novo = agora.pele[p] & 0xFF;
            int sujeiraVelha = base == null ? 0 : base.peleSujeira[p] & 0xFF;
            int sujeiraNova = agora.peleSujeira[p] & 0xFF;
            if (velho == novo && sujeiraVelha == sujeiraNova) {
                continue;
            }
            if (!aberto) {
                s.append(",@");
                aberto = true;
            }
            if (velho != novo) {
                s.append(ALFABETO.charAt(p)).append(letras(novo, 2));
            }
            if (sujeiraVelha != sujeiraNova) {
                s.append(MARCA_DA_SUJEIRA).append(ALFABETO.charAt(p)).append(letras(sujeiraNova, 2));
            }
        }
        return s.toString();
    }

    static List<int[]> operacoes(String s) {
        if (s == null) {
            return null;
        }
        List<int[]> ops = new ArrayList<>();
        boolean temAlvo = false;
        int alvo = 0;
        int conferida = -1;
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == ',') {
                if (i + 1 >= s.length()) {
                    return null;
                }
                if (s.charAt(i + 1) == MARCA_DA_SAIDA) {
                    int conf = i + 1 + LETRAS_DA_CONFERENCIA < s.length() ? numero(s, i + 2, LETRAS_DA_CONFERENCIA) : -1;
                    if (conf < 0) {
                        return null;
                    }
                    temAlvo = false;
                    ops.add(new int[] {SAIU, conf, CABECALHO, CABECALHO});
                    i += 2 + LETRAS_DA_CONFERENCIA;
                    continue;
                }
                if (s.charAt(i + 1) == '@') {
                    temAlvo = true;
                    alvo = PELE;
                    conferida = -1;
                    ops.add(new int[] {alvo, conferida, CABECALHO, CABECALHO});
                    i += 2;
                    continue;
                }
                if (i + 1 + LETRAS_DA_CONFERENCIA >= s.length()) {
                    return null;
                }
                int indice = ALFABETO.indexOf(s.charAt(i + 1));
                int conf = numero(s, i + 2, LETRAS_DA_CONFERENCIA);
                if (indice < 0 || conf < 0) {
                    return null;
                }
                temAlvo = true;
                alvo = indice;
                conferida = conf;
                ops.add(new int[] {alvo, conferida, CABECALHO, CABECALHO});
                i += 2 + LETRAS_DA_CONFERENCIA;
                continue;
            }
            if (!temAlvo) {
                return null;
            }
            if (c == '+' || c == '-') {
                if (alvo == PELE || i + 1 >= s.length()) {
                    return null;
                }
                int p = ALFABETO.indexOf(s.charAt(i + 1));
                if (p < 0 || p >= PARTES) {
                    return null;
                }
                ops.add(new int[] {alvo, conferida, p, c == '+' ? FURO : SEM_FURO});
                i += 2;
                continue;
            }
            if (c == MARCA_DA_SUJEIRA) {
                if (i + 3 >= s.length()) {
                    return null;
                }
                int p = ALFABETO.indexOf(s.charAt(i + 1));
                int v = numero(s, i + 2, 2);
                if (p < 0 || p >= PARTES || v < 0 || v > 255) {
                    return null;
                }
                ops.add(new int[] {alvo, conferida, p, SUJEIRA + v});
                i += 4;
                continue;
            }
            int p = ALFABETO.indexOf(c);
            if (p < 0 || p >= PARTES || i + 2 >= s.length()) {
                return null;
            }
            int v = numero(s, i + 1, 2);
            if (v < 0 || v > 255) {
                return null;
            }
            ops.add(new int[] {alvo, conferida, p, v});
            i += 3;
        }
        return ops;
    }

    static boolean ehSujeira(int valor) {
        return valor >= SUJEIRA && valor < SUJEIRA + 256;
    }

    static int[] aplicar(List<int[]> ops, Estado e, boolean zerarTudo) {
        int[] feito = new int[3];
        if (zerarTudo) {
            for (int i = 0; i < e.pecas(); i++) {
                for (int q = 0; q < PARTES; q++) {
                    feito[2] += e.sangue[i][q] != 0 || e.sujeira[i][q] != 0 || e.furos[i][q] ? 1 : 0;
                    e.sangue[i][q] = 0;
                    e.sujeira[i][q] = 0;
                    e.furos[i][q] = false;
                }
            }
            for (int q = 0; q < PARTES; q++) {
                feito[2] += e.pele[q] != 0 || e.peleSujeira[q] != 0 ? 1 : 0;
                e.pele[q] = 0;
                e.peleSujeira[q] = 0;
            }
        }
        for (int[] op : ops) {
            int p = op[2];
            if (p == CABECALHO) {
                continue;
            }
            if (op[0] == PELE) {
                if (ehSujeira(op[3])) {
                    feito[2] += (e.peleSujeira[p] & 0xFF) != op[3] - SUJEIRA ? 1 : 0;
                    e.peleSujeira[p] = (byte) (op[3] - SUJEIRA);
                } else {
                    feito[2] += (e.pele[p] & 0xFF) != op[3] ? 1 : 0;
                    e.pele[p] = (byte) op[3];
                }
                feito[0]++;
                continue;
            }
            if (op[0] >= e.pecas() || conferencia(e.tipos[op[0]]) != op[1]) {
                feito[1]++;
                continue;
            }
            if (op[3] == FURO || op[3] == SEM_FURO) {
                boolean furo = op[3] == FURO;
                feito[2] += e.furos[op[0]][p] != furo ? 1 : 0;
                e.furos[op[0]][p] = furo;
            } else if (ehSujeira(op[3])) {
                feito[2] += (e.sujeira[op[0]][p] & 0xFF) != op[3] - SUJEIRA ? 1 : 0;
                e.sujeira[op[0]][p] = (byte) (op[3] - SUJEIRA);
            } else {
                feito[2] += (e.sangue[op[0]][p] & 0xFF) != op[3] ? 1 : 0;
                e.sangue[op[0]][p] = (byte) op[3];
            }
            feito[0]++;
        }
        return feito;
    }

    static int[] aplicar(List<int[]> ops, IHumanVisual dono, boolean zerarTudo) {
        List<ItemVisual> pecas = canonica(dono);
        HumanVisual pele = dono.getHumanVisual();
        int[] feito = new int[3];
        if (zerarTudo) {
            for (ItemVisual v : pecas) {
                for (int p = 0; p < PARTES; p++) {
                    BloodBodyPartType parte = BloodBodyPartType.FromIndex(p);
                    if (v.getBlood(parte) > 0.0f || v.getHole(parte) > 0.0f || v.getDirt(parte) > 0.0f) {
                        feito[2]++;
                        v.setBlood(parte, 0.0f);
                        v.removeHole(p);
                        if (v.getDirt(parte) > 0.0f) {
                            v.setDirt(parte, 0.0f);
                        }
                    }
                }
            }
            for (int p = 0; pele != null && p < PARTES; p++) {
                BloodBodyPartType parte = BloodBodyPartType.FromIndex(p);
                if (pele.getBlood(parte) > 0.0f || pele.getDirt(parte) > 0.0f) {
                    feito[2]++;
                    pele.setBlood(parte, 0.0f);
                    pele.setDirt(parte, 0.0f);
                }
            }
        }
        for (int[] op : ops) {
            if (op[0] == SAIU) {
                tirarQueSaiu(dono, pecas, op[1]);
                continue;
            }
            if (op[2] == CABECALHO) {
                continue;
            }
            BloodBodyPartType parte = BloodBodyPartType.FromIndex(op[2]);
            if (op[0] == PELE) {
                if (pele != null) {
                    if (ehSujeira(op[3])) {
                        if (byteDe(pele.getDirt(parte)) != op[3] - SUJEIRA) {
                            pele.setDirt(parte, valorDe(op[3] - SUJEIRA));
                            feito[2]++;
                        }
                    } else if (byteDe(pele.getBlood(parte)) != op[3]) {
                        pele.setBlood(parte, valorDe(op[3]));
                        feito[2]++;
                    }
                    feito[0]++;
                }
                continue;
            }
            if (op[0] >= pecas.size() || conferencia(tipo(pecas.get(op[0]))) != op[1]) {
                feito[1]++;
                continue;
            }
            ItemVisual v = pecas.get(op[0]);
            if (op[3] == FURO) {
                if (v.getHole(parte) <= 0.0f) {
                    v.setHole(parte);
                    feito[2]++;
                }
            } else if (op[3] == SEM_FURO) {
                if (v.getHole(parte) > 0.0f) {
                    v.removeHole(op[2]);
                    feito[2]++;
                }
            } else if (ehSujeira(op[3])) {
                if (byteDe(v.getDirt(parte)) != op[3] - SUJEIRA) {
                    v.setDirt(parte, valorDe(op[3] - SUJEIRA));
                    feito[2]++;
                }
            } else if (byteDe(v.getBlood(parte)) != op[3]) {
                v.setBlood(parte, valorDe(op[3]));
                feito[2]++;
            }
            feito[0]++;
        }
        if (feito[2] > 0) {
            for (ItemVisual v : pecas) {
                if (v.getInventoryItem() instanceof Clothing roupa) {
                    BloodClothingType.calcTotalBloodLevel(roupa);
                    BloodClothingType.calcTotalDirtLevel(roupa);
                }
            }
            if (dono instanceof IsoGameCharacter personagem) {
                personagem.postUpdateModelTextures();
            } else if (dono instanceof IsoDeadBody cadaver) {
                GoreCadaver.redesenhar(cadaver);
            }
        }
        return feito;
    }

    static boolean tirarQueSaiu(IHumanVisual dono, List<ItemVisual> pecas, int conf) {
        for (int i = 0; i < pecas.size(); i++) {
            ItemVisual v = pecas.get(i);
            if (conferencia(tipo(v)) != conf) {
                continue;
            }
            pecas.remove(i);
            if (dono instanceof IsoZombie zumbi) {
                sair(zumbi, v);
            }
            pecasQueSairam++;
            return true;
        }
        saidasSemPeca++;
        return false;
    }

    static void sair(IsoZombie zumbi, ItemVisual v) {
        zombie.inventory.InventoryItem item = v.getInventoryItem();
        zombie.characters.WornItems.WornItems vestidos = zumbi.isUsingWornItems() ? zumbi.getWornItems() : null;
        if (vestidos != null && item != null) {
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, item, () -> vestidos.remove(item));
        } else {
            ItemVisuals lista = zumbi.getItemVisuals();
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_ROUPA, null, v, () -> lista.remove(v));
        }
        GoreVisual.trocar(zumbi, GoreVisual.EVENTO_ROUPA);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }
}
