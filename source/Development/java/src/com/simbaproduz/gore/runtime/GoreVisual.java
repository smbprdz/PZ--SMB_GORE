package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.CharacterMask;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstanceRenderData;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;
import zombie.core.skinnedmodel.population.HairStyle;
import zombie.core.skinnedmodel.population.HairStyles;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;
import zombie.scripting.objects.ModelScript;

public final class GoreVisual {
    static final String PREFIXO = "SMBGORE_";
    static final long TETO_MS = 1000L;
    static final long JANELA_DO_3D_MS = 1000L;
    static final long TETO_DA_QUEDA_MS = 600L;
    static final String EVENTO_CORTE = "corte";
    static final String EVENTO_MARCA = "marca";
    static final String EVENTO_ROUPA = "roupa";
    static final String EVENTO_CHAPEU = "chapeu";
    static final String EVENTO_VIVO = "vivo";
    static final String EVENTO_COLO = "colo";
    static final String EVENTO_OUTRO = "outro";
    static final String EVENTO_VANILLA = "vanilla";
    static final String EVENTO_MORTE_EQUIPADOS = "morte_equipados";
    static final String EVENTO_ZED = "zed";
    static volatile long resetsDaMorte;
    static volatile long resetsDaMorteLeves;
    private static final Map<IsoGameCharacter, long[]> ESPERAM_QUEDA = Collections.synchronizedMap(new WeakHashMap<>());
    static final float PESO_DA_TROCA = 0.5f;
    private static volatile long tiques;
    private static volatile long semQuedaMarcada;
    private static final Map<IsoGameCharacter, Long> ULTIMO_QUADRO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, long[]> TEMPOS = Collections.synchronizedMap(new WeakHashMap<>());
    static final long TEMPOS_MAXIMO_MS = 2000L;
    private static volatile long quadro3D;
    private static volatile long esperaramQueda;
    private static volatile long soltasComAQueda;
    private static volatile long quedaNoTeto;
    private static volatile long semQuedaNaDerruba;
    private static volatile long buracosNo3D;
    private static final Map<IsoGameCharacter, Long> PENDENTES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, Long> TROCADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, String> MOTIVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, String> NO_3D = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, Set<String>> EVENTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, List<Object[]>> MUDANCAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<String> EVENTO_DO_RESET = new ThreadLocal<>();
    private static final List<String> AQUECENDO_TEXTURAS = new ArrayList<>();
    private static volatile long texturasAquecidas;
    private static volatile long esperaramTextura;
    private static volatile long esperaramMalha;
    private static volatile long resetsNoQuadro;
    private static volatile long recusadosNaCaptura;
    private static volatile long esperaramCabelo;
    private static volatile long cargasDeCabelo;
    private static final long[] cabelosPedidos = new long[4];
    private static final Map<IsoGameCharacter, long[]> CABELO = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long[] malhasPedidas = new long[4];
    private static final Map<IsoGameCharacter, Malhas> MALHAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean aquecido;
    private static volatile long aquecidas;
    private static volatile long aquecidosPresos;
    private static volatile long aquecerMs = -1L;
    private static final List<Object[]> AQUECENDO = new ArrayList<>();
    private static volatile long aquecerHeapAntes;
    private static volatile long aquecerHeapMb = -1L;
    private static volatile long aquecerProntoMs = -1L;
    private static volatile long aquecerInicio;
    private static volatile long trocas;
    private static volatile long adiadas;
    private static volatile long noTeto;
    private static volatile long esperaMaximaMs;
    private static volatile long quadrosSemCorpo;
    private static volatile long quadrosComCorpo;
    private static volatile long mudancasGuardadas;
    private static volatile long mudancasAplicadas;
    private static volatile long cargasPedidas;
    private static volatile long esperaramPreso;
    private static volatile long soltasNoCadaver;
    private static volatile long falhas;
    static final int MOTIVOS_POR_MORTE = 4;
    private static final Map<IsoGameCharacter, Map<String, Integer>> ESPERAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoGameCharacter, Integer> AQUECIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long tiquesDeEspera;
    private static volatile long zumbisAquecidos;
    private static volatile long texturasPreaquecidas;

    private GoreVisual() {
    }

    static boolean pendente(IsoGameCharacter personagem) {
        return personagem != null && (PENDENTES.containsKey(personagem) || MUDANCAS.containsKey(personagem));
    }

    static String motivoDaEspera(boolean pedido, boolean esperandoQueda, String motivoDoPortao) {
        if (!pedido) {
            return "sem_pedido";
        }
        if (esperandoQueda) {
            return "queda";
        }
        return motivoDoPortao == null ? "outro" : motivoDoPortao.replace(':', '/').replace('|', '/').replace(',', '/');
    }

    static void anotarEspera(Map<String, Integer> esperas, String motivo) {
        if (esperas.containsKey(motivo) || esperas.size() < MOTIVOS_POR_MORTE) {
            esperas.merge(motivo, 1, Integer::sum);
        } else {
            esperas.merge("outros", 1, Integer::sum);
        }
    }

    static String esperaTexto(Map<String, Integer> esperas) {
        if (esperas == null || esperas.isEmpty()) {
            return "-";
        }
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, Integer> e : esperas.entrySet()) {
            if (s.length() > 0) {
                s.append(',');
            }
            s.append(e.getKey()).append('*').append(e.getValue());
        }
        return s.toString();
    }

    static int assinaturaDasRoupas(HumanVisual visual, ItemVisuals itens) {
        int h = visual == null ? 0 : String.valueOf(visual.getSkinTexture()).hashCode();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (ItemVisuals lista : new ItemVisuals[] {corpo, itens}) {
            for (int i = 0; lista != null && i < lista.size(); i++) {
                ItemVisual v = lista.get(i);
                h = h * 31 + (v == null || v.getItemType() == null ? 0 : v.getItemType().hashCode());
            }
        }
        return h;
    }

    static void preaquecerZumbis(List<zombie.characters.IsoZombie> lista) {
        if (lista == null || GameServer.server || ModelManager.instance == null) {
            return;
        }
        try {
            for (int i = 0; i < lista.size(); i++) {
                zombie.characters.IsoZombie z = lista.get(i);
                if (z == null) {
                    continue;
                }
                HumanVisual visual = visualDe(z);
                ItemVisuals roupas = z.getItemVisuals();
                int assinatura = assinaturaDasRoupas(visual, roupas) * 31 + estaticosPresos(z).hashCode();
                Integer antes = AQUECIDOS.get(z);
                if (antes != null && antes == assinatura) {
                    continue;
                }
                AQUECIDOS.put(z, assinatura);
                texturasPreaquecidas += GoreProntidao.carregar(GoreProntidao.doPersonagem(visual, roupas, z.isFemale()));
                for (String estatico : estaticosPresos(z)) {
                    estaticoPronto(estatico);
                }
                contarMalhas(z, new ItemVisuals[] {visual == null ? null : visual.getBodyVisuals(), roupas}, MALHA_NA_CHEGADA, true, null);
                ItemVisual chapeu = chapeuQueCai(roupas);
                if (chapeu != null) {
                    pedirCabelo(z, chapeu, CABELO_NA_CHEGADA);
                }
                zumbisAquecidos++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String contagem() {
        return "troca_visual=" + trocas + " troca_visual_adiada=" + adiadas + " troca_visual_no_teto=" + noTeto + " troca_visual_espera_max_ms="
                + esperaMaximaMs + " troca_visual_quadros_sem_corpo=" + quadrosSemCorpo + " troca_visual_quadros_com_corpo=" + quadrosComCorpo
                + " troca_visual_aquecidas=" + aquecidas + " troca_visual_aquecidos_presos=" + aquecidosPresos + " troca_visual_aquecer_ms=" + aquecerMs
                + " troca_visual_aquecer_pronto_ms=" + aquecerProntoMs + " troca_visual_aquecer_heap_mb=" + aquecerHeapMb
                + " troca_visual_esperaram_queda=" + esperaramQueda + " troca_visual_com_a_queda=" + soltasComAQueda
                + GoreTocoDoCorpo.contagem() + " troca_visual_aquecer_texturas=" + texturasAquecidas + " troca_visual_esperaram_textura=" + esperaramTextura
                + " troca_visual_esperaram_malha=" + esperaramMalha + " troca_visual_esperaram_preso=" + esperaramPreso
                + " troca_visual_cargas_pedidas=" + cargasPedidas + " troca_visual_reset_no_quadro=" + resetsNoQuadro
                + " troca_visual_recusados_na_captura=" + recusadosNaCaptura + " troca_visual_esperaram_cabelo=" + esperaramCabelo
                + " troca_visual_cargas_de_cabelo=" + cargasDeCabelo + " troca_visual_cabelo_na_chegada=" + cabelosPedidos[CABELO_NA_CHEGADA]
                + " troca_visual_cabelo_no_plano=" + cabelosPedidos[CABELO_NO_PLANO] + " troca_visual_cabelo_no_portao=" + cabelosPedidos[CABELO_NO_PORTAO] + " troca_visual_malhas_na_chegada=" + malhasPedidas[MALHA_NA_CHEGADA]
                + " troca_visual_malhas_na_morte=" + malhasPedidas[MALHA_NA_MORTE] + " troca_visual_malhas_no_portao=" + malhasPedidas[MALHA_NO_PORTAO] + " troca_visual_mudancas_guardadas=" + mudancasGuardadas
                + " troca_visual_mudancas_aplicadas=" + mudancasAplicadas + " troca_visual_soltas_no_cadaver=" + soltasNoCadaver
                + " troca_visual_tiques_de_espera=" + tiquesDeEspera
                + " troca_visual_zumbis_aquecidos=" + zumbisAquecidos + " troca_visual_texturas_preaquecidas=" + texturasPreaquecidas
                + " troca_visual_queda_no_teto=" + quedaNoTeto + " troca_visual_sem_queda_marcada=" + semQuedaMarcada + " troca_visual_sem_queda_na_derruba="
                + semQuedaNaDerruba + " troca_visual_buracos_no_3d="
                + buracosNo3D + " troca_visual_resets_da_morte=" + resetsDaMorte + " troca_visual_resets_da_morte_leves=" + resetsDaMorteLeves
                + " troca_visual_falhas=" + falhas;
    }

    static boolean resetLeveNaMorte(boolean cliente, boolean zumbi, boolean usaInventario) {
        return cliente && zumbi && !usaInventario;
    }

    public static void resetDaMorte(Object personagem) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            IsoGameCharacter p = (IsoGameCharacter) personagem;
            pedirMalhasDaMorte(p);
            boolean leve = GoreChave.ligado() && resetLeveNaMorte(GameClient.client, p instanceof zombie.characters.IsoZombie,
                    p instanceof zombie.characters.IsoZombie z && z.isUsingWornItems());
            if (!leve) {
                resetsDaMorte++;
                p.resetModelNextFrame();
                return;
            }
            resetsDaMorteLeves++;
            p.resetEquippedHandsModels();
            GoreReguas.resetLeve(p, EVENTO_MORTE_EQUIPADOS);
        } finally {
            GoreTempo.terminar("morte_reset", relogioDoGore);
        }
    }

    static void aquecer() {
        if (aquecido) {
            GoreTocoDoCorpo.tique();
            return;
        }
        if (GameServer.server || ModelManager.instance == null || ScriptManager.instance == null) {
            return;
        }
        if (!GoreTocoDoCorpo.podeAquecer()) {
            return;
        }
        aquecido = true;
        GoreAquecimento.cliente();
        long inicio = System.nanoTime();
        aquecerInicio = System.currentTimeMillis();
        aquecerHeapAntes = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        try {
            for (Item item : ScriptManager.instance.getAllItems()) {
                ClothingItem roupa = item == null || !nossa(item.getClothingItem()) ? null : item.getClothingItemAsset();
                if (roupa == null) {
                    continue;
                }
                for (boolean feminino : new boolean[] {false, true}) {
                    String malha = roupa.getModel(feminino);
                    List<String> imagens = new ArrayList<>();
                    for (String escolha : roupa.textureChoices.isEmpty() ? roupa.getBaseTextures() : roupa.textureChoices) {
                        String nome = GoreProntidao.nomeDaTextura(false, null, escolha);
                        if (nome != null) {
                            imagens.add(nome);
                        }
                    }
                    GoreProntidao.mascaras(imagens, roupa.masksFolder);
                    GoreProntidao.mascaras(imagens, roupa.underlayMasksFolder);
                    texturasAquecidas += GoreProntidao.carregar(imagens);
                    synchronized (AQUECENDO_TEXTURAS) {
                        AQUECENDO_TEXTURAS.addAll(imagens);
                    }
                    if (malha == null || malha.isBlank()) {
                        continue;
                    }
                    String chave = chaveDaMalha(malha);
                    List<String> texturas = roupa.textureChoices.isEmpty() ? Collections.singletonList(null) : roupa.textureChoices;
                    for (String textura : texturas) {
                        if (ModelManager.instance.tryGetLoadedModel(chave, textura, false, roupa.shader, false) == null) {
                            ModelManager.instance.loadAdditionalModel(chave, textura, false, roupa.shader);
                            aquecidas++;
                        }
                        synchronized (AQUECENDO) {
                            AQUECENDO.add(new Object[] {chave, textura, roupa.shader});
                        }
                    }
                }
            }
            for (String estatico : estaticosComuns()) {
                if (!estaticoPronto(estatico)) {
                    aquecidosPresos++;
                }
            }
            List<String> feridas = GoreProntidao.dasFeridasDoGolpe(zombie.Lua.LuaManager.env == null ? null
                    : zombie.Lua.LuaManager.env.rawget("DamageModelDefinitions"));
            texturasAquecidas += GoreProntidao.carregar(feridas);
            synchronized (AQUECENDO_TEXTURAS) {
                AQUECENDO_TEXTURAS.addAll(feridas);
            }
        } catch (Throwable erro) {
            falhas++;
        }
        List<String> globais = new ArrayList<>();
        GoreProntidao.globais(globais);
        GoreProntidao.mascaras(globais, GoreProntidao.MASCARAS_DO_CORPO);
        texturasAquecidas += GoreProntidao.carregar(globais);
        synchronized (AQUECENDO_TEXTURAS) {
            AQUECENDO_TEXTURAS.addAll(globais);
        }
        aquecerMs = (System.nanoTime() - inicio) / 1000000L;
    }

    static List<String> estaticosComuns() {
        List<String> nomes = new ArrayList<>();
        zombie.characters.AttachedItems.AttachedWeaponDefinitions armas = zombie.characters.AttachedItems.AttachedWeaponDefinitions.instance;
        if (armas != null && zombie.Lua.LuaManager.env != null) {
            armas.checkDirty();
        }
        for (int i = 0; armas != null && i < armas.definitions.size(); i++) {
            for (String tipo : armas.definitions.get(i).weapons) {
                for (String modelo : modelosDoScript(ScriptManager.instance.FindItem(tipo))) {
                    if (!nomes.contains(modelo)) {
                        nomes.add(modelo);
                    }
                }
            }
        }
        return nomes;
    }

    static List<String> modelosDoScript(Item script) {
        List<String> modelos = new ArrayList<>();
        if (script == null) {
            return modelos;
        }
        List<String> candidatos = new ArrayList<>();
        candidatos.add(script.getStaticModel());
        candidatos.add(script.getWeaponSprite());
        if (script.getWeaponSpritesByIndex() != null) {
            candidatos.addAll(script.getWeaponSpritesByIndex());
        }
        if (script.getStaticModelsByIndex() != null) {
            candidatos.addAll(script.getStaticModelsByIndex());
        }
        for (String modelo : candidatos) {
            if (modelo != null && !modelo.isBlank() && !modelos.contains(modelo)) {
                modelos.add(modelo);
            }
        }
        return modelos;
    }

    static void conferirAquecimento() {
        if (aquecerProntoMs >= 0L || !aquecido || ModelManager.instance == null) {
            return;
        }
        synchronized (AQUECENDO) {
            for (Object[] m : AQUECENDO) {
                Model modelo = ModelManager.instance.tryGetLoadedModel((String) m[0], (String) m[1], false, (String) m[2], false);
                if (modelo != null && !(modelo.isReady() && modelo.mesh != null && modelo.mesh.isReady() && modelo.mesh.vb != null)) {
                    return;
                }
            }
        }
        synchronized (AQUECENDO_TEXTURAS) {
            if (GoreProntidao.primeiraNaoPronta(AQUECENDO_TEXTURAS) != null) {
                return;
            }
            AQUECENDO_TEXTURAS.clear();
        }
        synchronized (AQUECENDO) {
            AQUECENDO.clear();
        }
        aquecerProntoMs = System.currentTimeMillis() - aquecerInicio;
        aquecerHeapMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory() - aquecerHeapAntes) / (1024L * 1024L);
    }

    static HumanVisual visualDe(IsoGameCharacter personagem) {
        return personagem instanceof zombie.core.skinnedmodel.visual.IHumanVisual humano ? humano.getHumanVisual() : null;
    }

    static void mudar(IsoGameCharacter personagem, String evento, String marca, Runnable acao) {
        mudar(personagem, evento, marca, null, acao);
    }

    static void mudar(IsoGameCharacter personagem, String evento, String marca, Object saindo, Runnable acao) {
        if (personagem == null || acao == null) {
            return;
        }
        if (GameServer.server) {
            acao.run();
            return;
        }
        MUDANCAS.computeIfAbsent(personagem, k -> Collections.synchronizedList(new ArrayList<>())).add(new Object[] {marca, acao, saindo});
        anotarEvento(personagem, evento);
        mudancasGuardadas++;
        if (saindo != null) {
            pedirCabelo(personagem, null, CABELO_NO_PLANO);
        }
    }

    static boolean saindo(IsoGameCharacter personagem, Object objeto) {
        List<Object[]> lista = personagem == null || objeto == null || MUDANCAS.isEmpty() ? null : MUDANCAS.get(personagem);
        if (lista == null) {
            return false;
        }
        synchronized (lista) {
            for (Object[] m : lista) {
                if (m.length > 2 && m[2] == objeto) {
                    return true;
                }
            }
        }
        return false;
    }

    static List<String> marcasPendentes(IsoGameCharacter personagem) {
        List<Object[]> lista = personagem == null || MUDANCAS.isEmpty() ? null : MUDANCAS.get(personagem);
        if (lista == null) {
            return List.of();
        }
        List<String> marcas = new ArrayList<>();
        synchronized (lista) {
            for (Object[] m : lista) {
                if (m[0] instanceof String nome) {
                    marcas.add(nome);
                }
            }
        }
        return marcas;
    }

    static int aplicarMudancas(IsoGameCharacter personagem) {
        List<Object[]> lista = MUDANCAS.remove(personagem);
        if (lista == null) {
            return 0;
        }
        int n = 0;
        synchronized (lista) {
            for (Object[] m : lista) {
                try {
                    ((Runnable) m[1]).run();
                    n++;
                    if (m.length > 2 && m[2] != null && personagem instanceof zombie.characters.IsoZombie zumbi) {
                        GoreCadaver.saiu(zumbi, m[2]);
                    }
                } catch (Throwable erro) {
                    falhas++;
                }
            }
        }
        mudancasAplicadas += n;
        return n;
    }

    static void anotarEvento(IsoGameCharacter personagem, String evento) {
        EVENTOS.computeIfAbsent(personagem, k -> Collections.synchronizedSet(new LinkedHashSet<>())).add(evento == null ? EVENTO_OUTRO : evento);
    }

    static String eventoDoReset() {
        String e = EVENTO_DO_RESET.get();
        return e == null ? EVENTO_VANILLA : e;
    }

    static String juntarEventos(Set<String> eventos) {
        if (eventos == null || eventos.isEmpty()) {
            return EVENTO_OUTRO;
        }
        synchronized (eventos) {
            return String.join(",", eventos);
        }
    }

    static void trocar(IsoGameCharacter personagem) {
        trocar(personagem, EVENTO_OUTRO);
    }

    static void trocar(IsoGameCharacter personagem, String evento) {
        if (personagem == null) {
            return;
        }
        anotarEvento(personagem, evento);
        if (!GameServer.server && personagem instanceof zombie.characters.IsoZombie zumbi) {
            GoreVoo3D.guardarAncora(zumbi);
            if (GoreRede.solo() && GoreEvento.aberto(zumbi) != null && !ESPERAM_QUEDA.containsKey(zumbi)) {
                esperarQueda(zumbi);
            }
        }
        long agora = System.currentTimeMillis();
        long[] marcas = GameServer.server ? null : TEMPOS.get(personagem);
        if (marcas != null && marcas.length > 8 && marcas[8] < 0L) {
            marcas[8] = tiques;
        }
        if (GameServer.server) {
            soltar(personagem, agora);
            return;
        }
        if (PENDENTES.putIfAbsent(personagem, agora) == null) {
            adiadas++;
            contarPecasNoPedido(personagem);
        }
    }

    static void antesDoCadaver(IsoGameCharacter personagem) {
        if (personagem == null || GameServer.server || !pendente(personagem)) {
            return;
        }
        long agora = System.currentTimeMillis();
        Long desde = PENDENTES.remove(personagem);
        ESPERAM_QUEDA.remove(personagem);
        MOTIVOS.remove(personagem);
        soltasNoCadaver++;
        if (GoreRegistro.ligado()) {
            List<Object[]> lista = MUDANCAS.get(personagem);
            GoreRegistro.anotar("cli_troca_no_cadaver", "z=" + (personagem instanceof zombie.characters.IsoZombie z ? z.getOnlineID() : -1)
                    + "|mudancas=" + (lista == null ? 0 : lista.size()) + "|esperou_ms=" + (desde == null ? -1L : agora - desde));
        }
        soltar(personagem, agora);
    }

    static void esperarQueda(IsoGameCharacter personagem) {
        if (personagem != null && !GameServer.server) {
            long agora = System.currentTimeMillis();
            ESPERAM_QUEDA.put(personagem, new long[] {agora, tiques});
            TEMPOS.put(personagem, new long[] {agora, tiques, -1L, -1L, -1L, -1L, -1L, 0L, -1L});
            ESPERAS.remove(personagem);
        }
    }

    static String tempos(long[] t) {
        return "troca_tique=" + (t[3] < 0L ? "-" : String.valueOf(t[3] - t[1])) + "|queda_tique=" + (t[5] < 0L ? "-" : String.valueOf(t[5] - t[1]))
                + "|ate_troca_ms=" + (t[2] < 0L ? "-" : String.valueOf(t[2] - t[0])) + "|ate_queda_ms=" + (t[4] < 0L ? "-" : String.valueOf(t[4] - t[0]))
                + "|peso_na_troca=" + (t[6] < 0L ? "-" : GoreRegistro.num(t[6] / 1000.0f)) + "|teto=" + (t[7] != 0L) + "|pedido_tique="
                + (t.length > 8 && t[8] >= 0L ? String.valueOf(t[8] - t[1]) : "-");
    }

    static boolean temposProntos(long[] t, long agora) {
        return t[2] >= 0L && t[4] >= 0L || agora - t[0] > TEMPOS_MAXIMO_MS;
    }

    private static void medirTempos(long agora) {
        if (TEMPOS.isEmpty()) {
            return;
        }
        List<Map.Entry<IsoGameCharacter, long[]>> lista;
        synchronized (TEMPOS) {
            lista = new ArrayList<>(TEMPOS.entrySet());
        }
        for (Map.Entry<IsoGameCharacter, long[]> e : lista) {
            IsoGameCharacter p = e.getKey();
            long[] t = e.getValue();
            if (p == null) {
                continue;
            }
            if (t[4] < 0L && pesoDaQueda(p) >= PESO_DA_TROCA) {
                t[4] = agora;
                t[5] = tiques;
            }
            if (t[4] >= 0L && t[2] < 0L && t[5] < tiques) {
                Map<String, Integer> esperas = ESPERAS.computeIfAbsent(p, k -> new java.util.LinkedHashMap<>());
                anotarEspera(esperas, motivoDaEspera(PENDENTES.containsKey(p), ESPERAM_QUEDA.containsKey(p), MOTIVOS.get(p)));
                tiquesDeEspera++;
            }
            if (temposProntos(t, agora)) {
                TEMPOS.remove(p);
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_tempos_da_morte", "z=" + (p instanceof zombie.characters.IsoZombie z ? z.getOnlineID() : -1) + "|" + tempos(t)
                            + "|espera=" + esperaTexto(ESPERAS.remove(p)));
                }
            }
        }
    }

    static boolean semQuedaNaDerruba(boolean derrubando, boolean marcada, float peso) {
        return derrubando && !(marcada && peso >= PESO_DA_TROCA);
    }

    static boolean aindaEspera(long desde, long agora, long tiqueDoEvento, long tiqueAgora, boolean marcada, float peso) {
        if (desde < 0L || agora - desde >= TETO_DA_QUEDA_MS) {
            return false;
        }
        if (!marcada) {
            return tiqueAgora == tiqueDoEvento;
        }
        return peso < PESO_DA_TROCA;
    }

    static float pesoDaQueda(IsoGameCharacter personagem) {
        if (!(personagem instanceof zombie.characters.IsoZombie zumbi)) {
            return -1.0f;
        }
        GoreQuedas.Clipe clipe = GoreQuedas.clipeMarcado(zumbi);
        zombie.core.skinnedmodel.animation.AnimationPlayer jogador = clipe == null || !zumbi.hasAnimationPlayer() ? null : zumbi.getAnimationPlayer();
        if (jogador == null || jogador.getMultiTrack() == null) {
            return -1.0f;
        }
        float maior = -1.0f;
        for (zombie.core.skinnedmodel.animation.AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
            zombie.core.skinnedmodel.animation.AnimationClip c = faixa == null ? null : faixa.getClip();
            if (c != null && clipe.nome().equals(c.name)) {
                maior = Math.max(maior, faixa.getBlendWeight());
            }
        }
        return maior;
    }

    static boolean esperaQueda(IsoGameCharacter personagem, long agora) {
        long[] espera = ESPERAM_QUEDA.get(personagem);
        if (espera == null) {
            return false;
        }
        boolean marcada = personagem instanceof zombie.characters.IsoZombie zumbi && GoreQuedas.clipeMarcado(zumbi) != null;
        float peso = marcada ? pesoDaQueda(personagem) : -1.0f;
        boolean naDerruba = semQuedaNaDerruba(personagem instanceof zombie.characters.IsoZombie caindo && GoreDerruba.derrubando(caindo), marcada, peso);
        if (!naDerruba && aindaEspera(espera[0], agora, espera[1], tiques, marcada, peso)) {
            return true;
        }
        ESPERAM_QUEDA.remove(personagem);
        esperaramQueda++;
        if (naDerruba) {
            semQuedaNaDerruba++;
            TEMPOS.remove(personagem);
            ESPERAS.remove(personagem);
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_troca_na_derruba", "z=" + (personagem instanceof zombie.characters.IsoZombie z ? z.getOnlineID() : -1) + "|marcada="
                        + marcada + "|peso=" + GoreRegistro.num(peso) + "|esperou_ms=" + (agora - espera[0]));
            }
        } else if (marcada && peso >= PESO_DA_TROCA) {
            soltasComAQueda++;
        } else if (!marcada && agora - espera[0] < TETO_DA_QUEDA_MS) {
            semQuedaMarcada++;
            TEMPOS.remove(personagem);
        } else {
            quedaNoTeto++;
            long[] t = TEMPOS.get(personagem);
            if (t != null) {
                t[7] = 1L;
            }
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_troca_no_teto", "z=" + (personagem instanceof zombie.characters.IsoZombie z ? z.getOnlineID() : -1) + "|marcada="
                        + marcada + "|peso=" + GoreRegistro.num(peso) + "|esperou_ms=" + (agora - espera[0]));
            }
        }
        return false;
    }

    private static void soltar(IsoGameCharacter personagem, long agora) {
        Set<String> eventos = EVENTOS.remove(personagem);
        if (!GameServer.server) {
            long[] cabelo = CABELO.isEmpty() ? null : CABELO.remove(personagem);
            anotarCabeloDaTroca(personagem, cabelo, agora);
            Malhas malhas = MALHAS.isEmpty() ? null : MALHAS.remove(personagem);
            anotarMalhasDaTroca(personagem, malhas, agora);
            aplicarMudancas(personagem);
            ULTIMO_QUADRO.put(personagem, quadro3D);
            long[] t = TEMPOS.get(personagem);
            if (t != null && t[2] < 0L) {
                t[2] = agora;
                t[3] = tiques;
                t[6] = (long) (pesoDaQueda(personagem) * 1000.0f);
            }
            if (personagem instanceof zombie.characters.IsoZombie zumbi) {
                GoreVoo3D.renovarAncora(zumbi);
            }
            GoreChapeu.naTroca(personagem);
            if (personagem instanceof zombie.characters.IsoZombie zumbi) {
                GoreCadaver.guardarDesenho(zumbi);
            }
        }
        EVENTO_DO_RESET.set(juntarEventos(eventos));
        try {
            personagem.resetModelNextFrame();
        } finally {
            EVENTO_DO_RESET.remove();
        }
        TROCADOS.put(personagem, agora);
        trocas++;
    }

    static boolean deveSoltar(boolean pronto, long esperou) {
        return pronto || esperou >= TETO_MS;
    }

    static void tique() {
        tiques++;
        conferirAquecimento();
        long agora = System.currentTimeMillis();
        medirTempos(agora);
        GoreChapeu.vencidos(agora);
        GoreReguas.tique();
        GoreAquecimento.anotar();
        if (PENDENTES.isEmpty()) {
            return;
        }
        List<Map.Entry<IsoGameCharacter, Long>> lista;
        synchronized (PENDENTES) {
            lista = new ArrayList<>(PENDENTES.entrySet());
        }
        for (Map.Entry<IsoGameCharacter, Long> e : lista) {
            IsoGameCharacter personagem = e.getKey();
            if (personagem == null) {
                continue;
            }
            long esperou = agora - e.getValue();
            boolean caiu = !esperaQueda(personagem, agora);
            boolean pronto = pronto(personagem) && caiu;
            if (caiu && !pronto && !CABELO.isEmpty()) {
                contarCabeloQueSegurou(personagem);
            }
            if (caiu && !pronto && !MALHAS.isEmpty()) {
                contarMalhaQueSegurou(personagem);
            }
            if (deveSoltar(pronto, esperou)) {
                PENDENTES.remove(personagem);
                esperaMaximaMs = Math.max(esperaMaximaMs, esperou);
                if (!pronto) {
                    noTeto++;
                    if (GoreRegistro.ligado()) {
                        GoreRegistro.anotar("cli_troca_portao", "z=" + (personagem instanceof zombie.characters.IsoZombie z ? z.getOnlineID() : -1)
                                + "|motivo=" + MOTIVOS.getOrDefault(personagem, "-") + "|esperou_ms=" + esperou);
                    }
                }
                MOTIVOS.remove(personagem);
                soltar(personagem, agora);
            }
        }
    }

    static HumanVisual visualFuturo(IsoGameCharacter personagem, HumanVisual atual) {
        List<String> marcas = marcasPendentes(personagem);
        if (marcas.isEmpty() || atual == null || !(personagem instanceof zombie.core.skinnedmodel.visual.IHumanVisual humano)) {
            return atual;
        }
        HumanVisual copia = new HumanVisual(humano);
        copia.copyFrom(atual);
        for (String marca : marcas) {
            GoreCorteLivre.colocar(copia, marca);
        }
        return copia;
    }

    static List<String> estaticosPresos(IsoGameCharacter personagem) {
        List<String> nomes = new ArrayList<>();
        zombie.characters.AttachedItems.AttachedItems presos = personagem.getAttachedItems();
        for (int i = 0; presos != null && i < presos.size(); i++) {
            InventoryItem item = presos.getItemByIndex(i);
            String modelo = item == null ? null : item.getStaticModelException();
            if (modelo != null && !modelo.isBlank()) {
                nomes.add(modelo);
            }
        }
        for (InventoryItem item : new InventoryItem[] {personagem.getPrimaryHandItem(), personagem.getSecondaryHandItem()}) {
            String modelo = item == null ? null : item.getStaticModel();
            if (modelo != null && !modelo.isBlank()) {
                nomes.add(modelo);
            }
        }
        return nomes;
    }

    static boolean estaticoPronto(String nome) {
        ModelScript script = ScriptManager.instance == null ? null : ScriptManager.instance.getModelScript(nome);
        if (script == null || ModelManager.instance == null) {
            return true;
        }
        Model modelo = ModelManager.instance.tryGetLoadedModel(script.getMeshName(), script.getTextureName(), true, script.getShaderName(), false);
        if (modelo == null) {
            ModelManager.instance.loadStaticModel(script.getMeshName(), script.getTextureName(), script.getShaderName());
            cargasPedidas++;
            return false;
        }
        return modeloPronto(modelo);
    }

    static boolean modeloPronto(Model modelo) {
        return modelo != null && modelo.isReady() && modelo.mesh != null && modelo.mesh.isReady() && modelo.mesh.vb != null
                && (modelo.tex == null || modelo.tex.isReady());
    }

    static boolean pronto(IsoGameCharacter personagem) {
        try {
            HumanVisual visual = visualFuturo(personagem, visualDe(personagem));
            ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
            if (corpo == null || ModelManager.instance == null) {
                return true;
            }
            ItemVisuals roupas = personagem instanceof zombie.characters.IsoZombie z ? z.getItemVisuals() : null;
            String malha = null;
            for (ItemVisuals lista : new ItemVisuals[] {corpo, roupas}) {
                for (int i = 0; lista != null && i < lista.size() && malha == null; i++) {
                    ItemVisual item = lista.get(i);
                    if (item != null && !saindo(personagem, item) && !roupaPronta(item, personagem.isFemale())) {
                        malha = item.getClothingItemName() == null ? item.getItemType() : item.getClothingItemName();
                    }
                }
            }
            if (malha != null) {
                esperaramMalha++;
                MOTIVOS.put(personagem, "malha:" + malha);
                marcarMalhaQueFaltou(personagem, malha);
                return false;
            }
            String cabelo = cabeloQueFalta(personagem, visual, roupas);
            if (cabelo != null) {
                esperaramCabelo++;
                MOTIVOS.put(personagem, "cabelo:" + cabelo.replace(' ', '_'));
                return false;
            }
            for (String estatico : estaticosPresos(personagem)) {
                if (!estaticoPronto(estatico)) {
                    esperaramPreso++;
                    MOTIVOS.put(personagem, "preso:" + estatico.replace(' ', '_'));
                    return false;
                }
            }
            String textura = GoreProntidao.primeiraNaoPronta(GoreProntidao.doPersonagem(visual, roupas, personagem.isFemale()));
            if (textura != null) {
                esperaramTextura++;
                MOTIVOS.put(personagem, "textura:" + textura.replace(' ', '_'));
                return false;
            }
            return true;
        } catch (Throwable erro) {
            falhas++;
            return true;
        }
    }

    static final int CABELO_SEM_PEDIDO = 0;
    static final int CABELO_NA_CHEGADA = 1;
    static final int CABELO_NO_PLANO = 2;
    static final int CABELO_NO_PORTAO = 3;
    static final String[] ORIGENS_DO_CABELO = {"-", "chegada", "plano", "portao"};

    static ItemVisual chapeuQueCai(ItemVisuals roupas) {
        if (roupas == null || roupas.isEmpty()) {
            return null;
        }
        List<String> locais = new ArrayList<>(roupas.size());
        for (int i = 0; i < roupas.size(); i++) {
            locais.add(roupas.get(i) == null ? null : GoreCorte.local(roupas.get(i)));
        }
        int i = GoreCorte.chapeuNoTopo(locais);
        return i < 0 ? null : roupas.get(i);
    }

    static boolean ficaNaTroca(IsoGameCharacter personagem, ItemVisual item) {
        return item != null && !saindo(personagem, item) && !(item.getInventoryItem() != null && saindo(personagem, item.getInventoryItem()));
    }

    static ItemVisuals semOsQueSaem(IsoGameCharacter personagem, ItemVisuals roupas, Object chapeuQueSai) {
        ItemVisuals ficam = new ItemVisuals();
        for (int i = 0; roupas != null && i < roupas.size(); i++) {
            ItemVisual item = roupas.get(i);
            if (ficaNaTroca(personagem, item) && item != chapeuQueSai) {
                ficam.add(item);
            }
        }
        return ficam;
    }

    static HairStyle estiloMontado(IsoGameCharacter personagem, HumanVisual visual, ItemVisuals itens) {
        HairStyles estilos = HairStyles.instance;
        if (visual == null || estilos == null || itens == null || !HumanVisual.GetMask(itens).isPartVisible(CharacterMask.Part.Head)) {
            return null;
        }
        HairStyle estilo = personagem.isFemale() ? estilos.FindFemaleStyle(visual.getHairModel()) : estilos.FindMaleStyle(visual.getHairModel());
        ItemVisual chapeu = itens.findHat();
        if (estilo != null && chapeu != null && chapeu.getClothingItem() != null) {
            estilo = estilos.getAlternateForHat(estilo, chapeu.getClothingItem().hatCategory);
        }
        return estilo == null || !estilo.isValid() || estilo.model == null || estilo.model.isBlank() ? null : estilo;
    }

    static boolean malhaDoCabeloPronta(HairStyle estilo, boolean pedir) {
        if (estilo == null || ModelManager.instance == null) {
            return true;
        }
        String chave = chaveDaMalha(estilo.model);
        Model modelo = ModelManager.instance.tryGetLoadedModel(chave, estilo.texture, false, null, false);
        if (modelo == null) {
            if (pedir) {
                ModelManager.instance.loadAdditionalModel(chave, estilo.texture, false, null);
                cargasDeCabelo++;
            }
            return false;
        }
        return modelo.isReady() && modelo.mesh != null && modelo.mesh.isReady() && modelo.mesh.vb != null;
    }

    static void pedirCabelo(IsoGameCharacter personagem, Object chapeuQueSai, int origem) {
        try {
            if (personagem == null || GameServer.server || HairStyles.instance == null || ModelManager.instance == null
                    || !(personagem instanceof zombie.characters.IsoZombie zumbi)) {
                return;
            }
            HairStyle depois = estiloMontado(personagem, visualDe(personagem), semOsQueSaem(personagem, zumbi.getItemVisuals(), chapeuQueSai));
            if (!malhaDoCabeloPronta(depois, true)) {
                long[] c = CABELO.computeIfAbsent(personagem, k -> new long[] {-1L, CABELO_SEM_PEDIDO, 0L, 0L});
                if (c[0] < 0L) {
                    c[0] = System.currentTimeMillis();
                    c[1] = origem;
                }
                cabelosPedidos[origem]++;
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String cabeloQueFalta(IsoGameCharacter personagem, HumanVisual visual, ItemVisuals roupas) {
        HairStyle depois = estiloMontado(personagem, visual, semOsQueSaem(personagem, roupas, null));
        if (malhaDoCabeloPronta(depois, true)) {
            return null;
        }
        long[] c = CABELO.computeIfAbsent(personagem, k -> new long[] {-1L, CABELO_SEM_PEDIDO, 0L, 0L});
        if (c[0] < 0L) {
            c[0] = System.currentTimeMillis();
            c[1] = CABELO_NO_PORTAO;
            cabelosPedidos[CABELO_NO_PORTAO]++;
        }
        c[2]++;
        return depois == null ? "-" : depois.name;
    }

    static String linhaDoCabelo(int z, boolean muda, String estilo, boolean pronto, long[] c, long agora) {
        return "z=" + z + "|muda=" + (muda ? "sim" : "nao") + "|estilo=" + (estilo == null ? "-" : estilo.replace(' ', '_').replace('|', '/')) + "|pronto="
                + (pronto ? "sim" : "nao") + "|faltou_quadros=" + (c == null ? 0L : c[2]) + "|segurou_quadros=" + (c == null ? 0L : c[3]) + "|pedido="
                + ORIGENS_DO_CABELO[c == null ? 0 : (int) c[1]]
                + "|pedido_ms=" + (c == null || c[0] < 0L ? -1L : agora - c[0]);
    }

    static final int MALHA_SEM_PEDIDO = 0;
    static final int MALHA_NA_CHEGADA = 1;
    static final int MALHA_NA_MORTE = 2;
    static final int MALHA_NO_PORTAO = 3;
    static final int NOMES_DA_TROCA = 8;
    static final String[] ORIGENS_DA_MALHA = {"-", "chegada", "morte", "portao"};

    static final class Malhas {
        long pedido = -1L;
        int origem = MALHA_SEM_PEDIDO;
        long faltou;
        long segurou;
        int pecas = -1;
        int prontas = -1;
        final Set<String> faltaram = new LinkedHashSet<>();
    }

    static String nomeDaPeca(String nome) {
        return nome == null ? "-" : nome.replace(' ', '_').replace('|', '/').replace(',', '/').replace('=', '/');
    }

    static Malhas registroDasMalhas(IsoGameCharacter personagem, int origem) {
        Malhas m = MALHAS.computeIfAbsent(personagem, k -> new Malhas());
        if (m.pedido < 0L && origem != MALHA_SEM_PEDIDO) {
            m.pedido = System.currentTimeMillis();
            m.origem = origem;
        }
        return m;
    }

    static boolean temMalha(ItemVisual item, boolean feminino) {
        ClothingItem roupa = item.getClothingItem();
        String malha = roupa == null ? null : roupa.getModel(feminino);
        return malha != null && !malha.isBlank();
    }

    static int[] contarMalhas(IsoGameCharacter personagem, ItemVisuals[] listas, int origem, boolean pedir, Set<String> nomes) {
        int[] conta = {0, 0};
        if (personagem == null || GameServer.server || ModelManager.instance == null || listas == null) {
            return conta;
        }
        try {
            boolean feminino = personagem.isFemale();
            for (ItemVisuals lista : listas) {
                for (int i = 0; lista != null && i < lista.size(); i++) {
                    ItemVisual item = lista.get(i);
                    if (item == null || saindo(personagem, item) || !temMalha(item, feminino)) {
                        continue;
                    }
                    conta[0]++;
                    if (roupaPronta(item, feminino, pedir)) {
                        conta[1]++;
                    } else if (pedir) {
                        registroDasMalhas(personagem, origem);
                        malhasPedidas[origem]++;
                        if (nomes != null && nomes.size() < NOMES_DA_TROCA) {
                            nomes.add(nomeDaPeca(item.getClothingItemName() == null ? item.getItemType() : item.getClothingItemName()));
                        }
                    }
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
        return conta;
    }

    static void pedirMalhasDaMorte(IsoGameCharacter personagem) {
        if (personagem == null || GameServer.server || !GoreChave.ligado() || personagem.getWornItems() == null) {
            return;
        }
        try {
            ItemVisuals vestidas = new ItemVisuals();
            personagem.getWornItems().getItemVisuals(vestidas);
            contarMalhas(personagem, new ItemVisuals[] {vestidas}, MALHA_NA_MORTE, true, null);
            for (String estatico : estaticosPresos(personagem)) {
                if (!estaticoPronto(estatico)) {
                    registroDasMalhas(personagem, MALHA_NA_MORTE);
                    malhasPedidas[MALHA_NA_MORTE]++;
                }
            }
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void contarPecasNoPedido(IsoGameCharacter personagem) {
        HumanVisual visual = visualDe(personagem);
        ItemVisuals roupas = personagem instanceof zombie.characters.IsoZombie z ? z.getItemVisuals() : null;
        Malhas m = registroDasMalhas(personagem, MALHA_SEM_PEDIDO);
        int[] conta = contarMalhas(personagem, new ItemVisuals[] {visual == null ? null : visual.getBodyVisuals(), roupas}, MALHA_NO_PORTAO, true,
                m.faltaram);
        m.pecas = conta[0];
        m.prontas = conta[1];
    }

    static void marcarMalhaQueFaltou(IsoGameCharacter personagem, String nome) {
        Malhas m = registroDasMalhas(personagem, MALHA_NO_PORTAO);
        m.faltou++;
        if (m.faltaram.size() < NOMES_DA_TROCA) {
            m.faltaram.add(nomeDaPeca(nome));
        }
    }

    static void contarMalhaQueSegurou(IsoGameCharacter personagem) {
        Malhas m = MALHAS.get(personagem);
        String motivo = MOTIVOS.get(personagem);
        if (m != null && motivo != null && motivo.startsWith("malha:")) {
            m.segurou++;
        }
    }

    static String linhaDasMalhas(int z, int pecas, int prontasNoPedido, int prontasNaTroca, Set<String> faltaram, long faltou, long segurou, int origem,
            long pedido, long agora) {
        return "z=" + z + "|pecas=" + pecas + "|prontas_no_pedido=" + prontasNoPedido + "|prontas_na_troca=" + prontasNaTroca + "|faltaram="
                + (faltaram == null || faltaram.isEmpty() ? "-" : String.join(",", faltaram)) + "|faltou_quadros=" + faltou + "|segurou_quadros=" + segurou
                + "|pedido=" + ORIGENS_DA_MALHA[origem] + "|pedido_ms=" + (pedido < 0L ? -1L : agora - pedido);
    }

    static void anotarMalhasDaTroca(IsoGameCharacter personagem, Malhas m, long agora) {
        if (!GoreRegistro.ligado() || !(personagem instanceof zombie.characters.IsoZombie zumbi)) {
            return;
        }
        try {
            HumanVisual visual = visualDe(personagem);
            int[] naTroca = contarMalhas(personagem, new ItemVisuals[] {visual == null ? null : visual.getBodyVisuals(), zumbi.getItemVisuals()},
                    MALHA_SEM_PEDIDO, false, null);
            GoreRegistro.anotar("cli_troca_malhas", linhaDasMalhas(zumbi.getOnlineID(), m == null || m.pecas < 0 ? naTroca[0] : m.pecas,
                    m == null ? -1 : m.prontas, naTroca[1], m == null ? null : m.faltaram, m == null ? 0L : m.faltou, m == null ? 0L : m.segurou,
                    m == null ? MALHA_SEM_PEDIDO : m.origem, m == null ? -1L : m.pedido, agora));
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void contarCabeloQueSegurou(IsoGameCharacter personagem) {
        long[] c = CABELO.get(personagem);
        String motivo = MOTIVOS.get(personagem);
        if (c != null && motivo != null && motivo.startsWith("cabelo:")) {
            c[3]++;
        }
    }

    static void anotarCabeloDaTroca(IsoGameCharacter personagem, long[] c, long agora) {
        if (!GoreRegistro.ligado() || !(personagem instanceof zombie.characters.IsoZombie zumbi)) {
            return;
        }
        try {
            HumanVisual visual = visualDe(personagem);
            ItemVisuals roupas = zumbi.getItemVisuals();
            HairStyle antes = estiloMontado(personagem, visual, roupas);
            HairStyle depois = estiloMontado(personagem, visual, semOsQueSaem(personagem, roupas, null));
            boolean muda = depois != null && (antes == null || !depois.model.equals(antes.model));
            GoreRegistro.anotar("cli_troca_cabelo", linhaDoCabelo(zumbi.getOnlineID(), muda, depois == null ? null : depois.name,
                    malhaDoCabeloPronta(depois, false), c, agora));
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String faltaNaPeca(boolean malhaPronta, boolean estatico, int paleta) {
        if (!malhaPronta) {
            return "malha";
        }
        return !estatico && paleta < 16 ? "paleta" : null;
    }

    static String pecaRecusada(Object dados) {
        if (!(dados instanceof ModelSlotRenderData slot) || slot.modelData == null) {
            return "-";
        }
        for (int i = 0; i < slot.modelData.size(); i++) {
            ModelInstanceRenderData m = slot.modelData.get(i);
            Model modelo = m == null ? null : m.model;
            boolean pronta = modelo != null && modelo.mesh != null && modelo.mesh.vb != null && modelo.mesh.isReady();
            String falta = faltaNaPeca(pronta, modelo != null && modelo.isStatic, m == null || m.matrixPalette == null ? -1 : m.matrixPalette.limit());
            if (falta != null) {
                return falta + ":" + (modelo == null || modelo.name == null ? "-" : modelo.name.replace(' ', '_').replace('|', '/'));
            }
        }
        return "outra";
    }

    static boolean nossa(String nomeDaRoupa) {
        return nomeDaRoupa != null && nomeDaRoupa.startsWith(PREFIXO);
    }

    static String chaveDaMalha(String malha) {
        return malha.replace('\\', '/').toLowerCase(Locale.ENGLISH);
    }

    static boolean roupaPronta(ItemVisual item, boolean feminino) {
        return roupaPronta(item, feminino, true);
    }

    static boolean roupaPronta(ItemVisual item, boolean feminino, boolean pedir) {
        ClothingItem roupa = item.getClothingItem();
        String malha = roupa == null ? null : roupa.getModel(feminino);
        if (malha == null || malha.isBlank()) {
            return true;
        }
        String chave = chaveDaMalha(malha);
        String textura = item.getTextureChoice(roupa);
        boolean estatico = roupa.attachBone != null && !roupa.attachBone.isEmpty();
        Model modelo = ModelManager.instance.tryGetLoadedModel(chave, textura, estatico, roupa.shader, false);
        if (modelo == null) {
            if (!pedir) {
                return false;
            }
            if (estatico) {
                ModelManager.instance.loadStaticModel(chave, textura, roupa.shader);
            } else {
                ModelManager.instance.loadAdditionalModel(chave, textura, false, roupa.shader);
            }
            cargasPedidas++;
            return false;
        }
        return modelo.isReady() && modelo.mesh != null && modelo.mesh.isReady() && modelo.mesh.vb != null;
    }

    static void noQuadro3D(Object dono, boolean desenhou) {
        noQuadro3D(dono, desenhou, null);
    }

    static void noQuadro3D(Object dono, boolean desenhou, Object dados) {
        if (!(dono instanceof IsoGameCharacter personagem) || TROCADOS.isEmpty()) {
            return;
        }
        Long quando = TROCADOS.get(personagem);
        if (quando == null) {
            return;
        }
        if (System.currentTimeMillis() - quando > JANELA_DO_3D_MS) {
            TROCADOS.remove(personagem);
            return;
        }
        int z = personagem instanceof zombie.characters.IsoZombie zumbi ? zumbi.getOnlineID() : -1;
        if (desenhou) {
            quadrosComCorpo++;
            Long antes = ULTIMO_QUADRO.put(personagem, quadro3D);
            long buraco = antes == null ? 0L : buraco(antes, quadro3D);
            buracosNo3D += buraco;
            quadrosSemCorpo += buraco;
            if (buraco > 0L) {
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_sem_corpo", "z=" + z + "|quadros=" + buraco + "|motivo=" + NO_3D.getOrDefault(personagem, "pulado"));
                }
            }
        } else {
            quadrosSemCorpo++;
            recusadosNaCaptura++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_sem_corpo", "z=" + z + "|quadros=1|motivo=captura_recusada|peca=" + pecaRecusada(dados));
            }
        }
    }

    static String motivoNo3D(IsoGameCharacter personagem) {
        if (!personagem.hasActiveModel()) {
            return "sem_modelo_ativo";
        }
        if (personagem.legsSprite == null || personagem.legsSprite.modelSlot == null || personagem.legsSprite.modelSlot.model == null
                || personagem.legsSprite.modelSlot.model.object == null) {
            return "modelo_sem_objeto";
        }
        return personagem.legsSprite.modelSlot.model.tex == null ? "sem_textura_composta" : "pulado";
    }

    static void conferirNo3D() {
        if (TROCADOS.isEmpty()) {
            return;
        }
        List<IsoGameCharacter> lista;
        synchronized (TROCADOS) {
            lista = new ArrayList<>(TROCADOS.keySet());
        }
        for (IsoGameCharacter p : lista) {
            if (p != null) {
                NO_3D.put(p, motivoNo3D(p));
            }
        }
    }

    static final int LINHAS_DO_RESET_NO_QUADRO = 400;
    private static volatile long linhasDoResetNoQuadro;

    static boolean resetNoQuadro(boolean zumbiTrocado, boolean cadaverDoGore, boolean texturaPronta) {
        return (zumbiTrocado || cadaverDoGore) && !texturaPronta;
    }

    static boolean descartadoPorTextura(Object dono, zombie.core.textures.Texture daInstancia, zombie.core.textures.Texture doDesenho, String peca) {
        boolean trocado = dono instanceof IsoGameCharacter p && !TROCADOS.isEmpty() && TROCADOS.containsKey(p);
        boolean cadaver = dono instanceof zombie.iso.objects.IsoDeadBody c && GoreCadaver3D.jaRegistrado(c);
        zombie.core.textures.Texture t = daInstancia != null ? daInstancia : doDesenho;
        if (!resetNoQuadro(trocado, cadaver, t != null && t.isReady())) {
            return false;
        }
        resetsNoQuadro++;
        if (linhasDoResetNoQuadro < LINHAS_DO_RESET_NO_QUADRO) {
            linhasDoResetNoQuadro++;
            if (GoreRegistro.ligado()) {
                GoreRegistro.anotar("cli_reset_no_quadro", "z=" + (dono instanceof zombie.characters.IsoZombie zumbi ? zumbi.getOnlineID() : -1) + "|tipo="
                        + (cadaver ? "cadaver" : "zumbi") + "|textura=" + (t == null ? "nula" : "nao_pronta") + "|peca="
                        + (peca == null ? "-" : peca.replace(' ', '_').replace('|', '/')));
            }
        }
        return true;
    }

    static void esquecer(IsoGameCharacter p) {
        ESPERAM_QUEDA.remove(p);
        ULTIMO_QUADRO.remove(p);
        TEMPOS.remove(p);
        PENDENTES.remove(p);
        TROCADOS.remove(p);
        MOTIVOS.remove(p);
        NO_3D.remove(p);
        ESPERAS.remove(p);
        AQUECIDOS.remove(p);
        EVENTOS.remove(p);
        MUDANCAS.remove(p);
        CABELO.remove(p);
        MALHAS.remove(p);
    }

    static long buraco(long antes, long agora) {
        return Math.max(0L, agora - antes - 1L);
    }

    static void novoQuadro3D() {
        quadro3D++;
        conferirNo3D();
    }
}
