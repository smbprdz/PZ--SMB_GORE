package com.simbaproduz.gore.runtime;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import se.krka.kahlua.vm.KahluaTable;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.id.IIdentifiable;
import zombie.network.id.ObjectID;
import zombie.network.id.ObjectIDManager;
import zombie.network.id.ObjectIDType;

public final class GoreCadaver {
    private static final long JOVEM_MS = 120000L;
    private static final int SUMIDOS_GUARDADOS = 8;
    static final String DESCARREGADO = "descarregado";
    static final int SEM_NUMERO = -1;
    static final long CARENCIA_MS = 2000L;
    private static final Map<IsoDeadBody, long[]> VIGIADOS = new WeakHashMap<>();
    private static final ArrayDeque<String> SUMIDOS = new ArrayDeque<>();
    private static volatile long nascidos;
    private static volatile long sumidos;
    private static volatile long descarregados;
    private static volatile long trocadas;
    private static volatile long nasceramSemRoupa;
    private static volatile long perderamRoupa;
    private static volatile String ultimaTroca = "";
    private static volatile String ultimaPerda = "";

    private GoreCadaver() {
    }

    public static String contagem() {
        return "cadaveres_nascidos=" + nascidos + " cadaveres_sumidos=" + sumidos
                + (SUMIDOS.isEmpty() ? "" : " sumidos=" + String.join("|", SUMIDOS)) + " cadaveres_descarregados=" + descarregados
                + " poses_trocadas=" + trocadas
                + (ultimaTroca.isEmpty() ? "" : " ultima_troca=" + ultimaTroca) + " cadaver_nasceu_sem_roupa=" + nasceramSemRoupa
                + " cadaver_perdeu_roupa=" + perderamRoupa + (ultimaPerda.isEmpty() ? "" : " ultima_perda=" + ultimaPerda) + " "
                + GorePose.contagem() + " " + contagemDoDesenho() + " " + GoreIdentidade.contagem() + " " + GoreVerdade.contagem() + " " + GoreReguas.contagem();
    }

    public static void cadaverDoCliente(Object corpo, Object personagem) {
        if (!GoreChave.ligado() || !(corpo instanceof IsoDeadBody cadaver) || !(personagem instanceof IsoZombie zumbi)) {
            return;
        }
        GorePose.posar(zumbi, cadaver);
        Object clipe = cadaver.hasModData() ? cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE) : null;
        GoreEvento.esquecer(zumbi);
        GoreTrajeto.esquecer(zumbi);
        lembrar(cadaver);
        anotarCadaver(zumbi, cadaver, clipe);
    }

    static void anotarCadaver(IsoZombie zumbi, IsoDeadBody cadaver, Object clipe) {
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_cadaver", "z=" + zumbi.getOnlineID() + "|id=" + cadaver.getObjectID().getObjectID() + "|em="
                    + GoreRegistro.pos(cadaver.getX(), cadaver.getY()) + "|zumbi_em=" + GoreRegistro.pos(zumbi.getX(), zumbi.getY())
                    + "|raiz_visivel=" + raizVisivel(zumbi) + "|rumo_zumbi=" + GoreRegistro.num(zumbi.getDirectionAngleRadians())
                    + "|angulo_cadaver=" + GoreRegistro.num(cadaver.getAngle())
                    + "|clipe=" + (clipe == null ? "-" : clipe) + "|ossos=" + Long.toHexString(ossos(cadaver)) + "|roupas_cadaver=" + pecas(cadaver) + "|roupas_zumbi=" + (zumbi.getItemVisuals() == null ? -1 : zumbi.getItemVisuals().size()));
        }
    }

    static String raizVisivel(IsoZombie zumbi) {
        float[] raiz = GoreGotas.ossoNoMundo(zumbi, "Bip01");
        return raiz == null ? "-" : GoreRegistro.pos(raiz[0], raiz[1]);
    }

    static void nasceu(IsoZombie zumbi, IsoDeadBody cadaver) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GorePose.posar(zumbi, cadaver);
            java.util.List<String> tirados = igualarAoDesenho(zumbi, cadaver);
            conferirDesenho(zumbi, cadaver, tirados);
            if (!zombie.network.GameServer.server) {
                lembrar(cadaver);
                if (GoreRede.solo()) {
                    anotarCadaver(zumbi, cadaver, cadaver.hasModData() ? cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE) : null);
                }
            } else if (cadaver.hasModData() && cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE) != null) {
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("srv_cadaver", "z=" + zumbi.getOnlineID() + "|clipe=" + cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE)
                            + "|ossos=" + Long.toHexString(ossos(cadaver)));
                }
            }
        } finally {
            GoreTempo.terminar("morte_cadaver", relogioDoGore);
        }
    }

    static long assinatura(IsoDeadBody cadaver) {
        return cadaver.getDiedBoneTransforms() == null ? 0L : ossos(cadaver) ^ Float.floatToIntBits(cadaver.getAngle()) ^ (cadaver.isFallOnFront() ? 1L : 0L);
    }

    static long ossos(IsoDeadBody cadaver) {
        TwistableBoneTransform[] ossos = cadaver.getDiedBoneTransforms();
        if (ossos == null) {
            return 0L;
        }
        long h = 1469598103934665603L;
        Vector3f posicao = new Vector3f();
        Quaternion rotacao = new Quaternion();
        Vector3f escala = new Vector3f();
        for (TwistableBoneTransform osso : ossos) {
            osso.getPRS(posicao, rotacao, escala);
            h = (h ^ Float.floatToIntBits(posicao.x)) * 1099511628211L;
            h = (h ^ Float.floatToIntBits(posicao.y)) * 1099511628211L;
            h = (h ^ Float.floatToIntBits(posicao.z)) * 1099511628211L;
            h = (h ^ Float.floatToIntBits(rotacao.x)) * 1099511628211L;
            h = (h ^ Float.floatToIntBits(rotacao.w)) * 1099511628211L;
        }
        return h;
    }

    static int pecas(IsoDeadBody cadaver) {
        ItemVisuals roupa = new ItemVisuals();
        cadaver.getItemVisuals(roupa);
        return roupa.size();
    }

    static void lembrar(IsoDeadBody cadaver) {
        synchronized (VIGIADOS) {
            if (VIGIADOS.containsKey(cadaver)) {
                return;
            }
            int quantas = pecas(cadaver);
            vigiar(cadaver, new long[] {System.currentTimeMillis(), assinatura(cadaver), quantas, 0L});
            nascidos++;
            if (quantas == 0 && !GoreParte.ehParte(cadaver)) {
                nasceramSemRoupa++;
                ultimaPerda = "nasceu_sem_roupa:" + cadaver.getObjectID().getObjectID();
            }
        }
    }

    static void vigiar(IsoDeadBody cadaver, long[] dados) {
        synchronized (VIGIADOS) {
            VIGIADOS.put(cadaver, dados.length < 4 ? java.util.Arrays.copyOf(dados, 4) : dados);
        }
    }

    static String apurar(String motivo, long[] dados, long agora) {
        if (motivo == null) {
            dados[3] = 0L;
            return null;
        }
        if (DESCARREGADO.equals(motivo)) {
            return DESCARREGADO;
        }
        if (dados[3] == 0L) {
            dados[3] = agora;
        }
        return agora - dados[3] >= CARENCIA_MS ? motivo : null;
    }

    private static final Map<IsoZombie, Object[]> DESENHOS = java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, java.util.List<String>> SAIRAM = java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, java.util.List<Object[]>> DO_PACOTE = java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long pacotesGuardados;
    private static volatile long vestidosDoPacote;
    static final long VALIDADE_DO_DESENHO_MS = 30000L;
    private static volatile long desenhosGuardados;
    private static volatile long cadaveresIgualados;
    private static volatile long cadaveresSemDesenho;
    private static volatile long roupasTiradas;
    private static volatile long roupasMantidas;
    private static volatile long roupasFaltando;
    private static final Map<IsoZombie, Object[]> MEDIDOS = java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static final java.util.Set<IsoZombie> MEDIR_DE_NOVO = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new WeakHashMap<>()));
    private static volatile long desenhosMedidos;
    private static volatile long conferidosIguais;
    private static volatile long conferidosDiferentes;
    private static volatile long conferidosSemDesenho;
    private static volatile long medidasComFalha;

    static String contagemDoDesenho() {
        return "troca_visual_desenhos_guardados=" + desenhosGuardados + " troca_visual_cadaveres_igualados=" + cadaveresIgualados
                + " troca_visual_cadaveres_sem_desenho=" + cadaveresSemDesenho + " troca_visual_cadaver_roupas_tiradas=" + roupasTiradas
                + " troca_visual_cadaver_roupas_mantidas=" + roupasMantidas + " troca_visual_cadaver_roupas_faltando=" + roupasFaltando
                + " cadaver_pacotes_guardados=" + pacotesGuardados + " cadaver_vestidos_do_pacote=" + vestidosDoPacote
                + " desenho_medidas=" + desenhosMedidos + " cadaver_conferidos_iguais=" + conferidosIguais + " cadaver_conferidos_diferentes="
                + conferidosDiferentes + " cadaver_conferidos_sem_desenho=" + conferidosSemDesenho + " desenho_medidas_com_falha=" + medidasComFalha;
    }

    static void esquecerDesenho(IsoZombie zumbi) {
        DESENHOS.remove(zumbi);
        SAIRAM.remove(zumbi);
        DO_PACOTE.remove(zumbi);
        MEDIDOS.remove(zumbi);
        MEDIR_DE_NOVO.remove(zumbi);
    }

    static void medirDesenho(IsoZombie zumbi, String evento) {
        if (zumbi == null || zombie.network.GameServer.server) {
            return;
        }
        medir(zumbi, evento);
        MEDIR_DE_NOVO.add(zumbi);
        desenhosMedidos++;
    }

    static void medir(IsoZombie zumbi, String evento) {
        try {
            ItemVisuals desenho = new ItemVisuals();
            zumbi.getItemVisuals(desenho);
            MEDIDOS.put(zumbi, new Object[] {tipos(desenho), System.currentTimeMillis(), evento});
        } catch (Throwable erro) {
            MEDIDOS.remove(zumbi);
            medidasComFalha++;
        }
    }

    static void medirDeNovo() {
        if (MEDIR_DE_NOVO.isEmpty()) {
            return;
        }
        java.util.List<IsoZombie> lista;
        synchronized (MEDIR_DE_NOVO) {
            lista = new java.util.ArrayList<>(MEDIR_DE_NOVO);
            MEDIR_DE_NOVO.clear();
        }
        for (IsoZombie zumbi : lista) {
            Object[] medido = zumbi == null ? null : MEDIDOS.get(zumbi);
            if (medido != null) {
                medir(zumbi, (String) medido[2]);
            }
        }
    }

    static java.util.List<String> tipos(ItemVisuals visuais) {
        java.util.List<String> tipos = new java.util.ArrayList<>(visuais.size());
        for (int i = 0; i < visuais.size(); i++) {
            if (visuais.get(i) != null) {
                tipos.add(tipo(visuais.get(i)));
            }
        }
        return tipos;
    }

    static String[] conferencia(java.util.List<String> desenho, java.util.List<String> noCadaver) {
        if (desenho == null) {
            return new String[] {"sem_desenho", "-", "-", "-"};
        }
        java.util.List<String> faltando = new java.util.ArrayList<>(desenho);
        java.util.List<String> sobrando = new java.util.ArrayList<>();
        for (String t : noCadaver) {
            if (!faltando.remove(t)) {
                sobrando.add(t);
            }
        }
        return new String[] {faltando.isEmpty() && sobrando.isEmpty() ? "igualado" : "diferente", juntar(sobrando), juntar(faltando),
            String.valueOf(noCadaver.size() - sobrando.size())};
    }

    static String juntar(java.util.List<String> tipos) {
        return tipos == null || tipos.isEmpty() ? "-" : String.join(",", tipos);
    }

    static String conferirDesenho(IsoZombie zumbi, IsoDeadBody cadaver, java.util.List<String> tirados) {
        if (zumbi == null || cadaver == null || zombie.network.GameServer.server || !GoreRegistro.ligado()) {
            return null;
        }
        try {
            ItemVisuals roupa = new ItemVisuals();
            cadaver.getItemVisuals(roupa);
            return conferirTipos(zumbi, tipos(roupa), tirados, GoreRegistro.pos(cadaver.getX(), cadaver.getY()));
        } catch (Throwable erro) {
            conferidosSemDesenho++;
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    static String conferirTipos(IsoZombie zumbi, java.util.List<String> noCadaver, java.util.List<String> tirados, String em) {
        Object[] medido = MEDIDOS.remove(zumbi);
        java.util.List<String> desenho = medido == null ? null : (java.util.List<String>) medido[0];
        String[] r = conferencia(desenho, noCadaver);
        if (desenho == null) {
            conferidosSemDesenho++;
        } else if ("igualado".equals(r[0])) {
            conferidosIguais++;
        } else {
            conferidosDiferentes++;
        }
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar("cli_cadaver_visual", "z=" + GorePose.idDaMorte(zumbi) + "|resultado=" + r[0] + "|desenho="
                    + (desenho == null ? "-" : String.valueOf(desenho.size())) + "|cadaver=" + noCadaver.size() + "|tirados=" + juntar(tirados)
                    + "|sobrando=" + r[1] + "|faltando=" + r[2] + "|mantidos=" + r[3] + "|reset=" + (medido == null ? "-" : medido[2]) + "|idade_ms="
                    + (medido == null ? "-" : String.valueOf(System.currentTimeMillis() - (Long) medido[1])) + "|em=" + em);
        }
        return r[0];
    }

    static void guardarDesenho(IsoZombie zumbi) {
        if (zumbi == null || zombie.network.GameServer.server || zumbi.isUsingWornItems()) {
            return;
        }
        ItemVisuals atuais = zumbi.getItemVisuals();
        java.util.List<String> tipos = new java.util.ArrayList<>();
        for (int i = 0; atuais != null && i < atuais.size(); i++) {
            zombie.core.skinnedmodel.visual.ItemVisual v = atuais.get(i);
            if (v != null) {
                tipos.add(tipo(v));
            }
        }
        DESENHOS.put(zumbi, new Object[] {tipos, System.currentTimeMillis()});
        desenhosGuardados++;
    }

    static void guardarVestidosDoPacote(IsoZombie zumbi) {
        if (zumbi == null || !zombie.network.GameClient.client) {
            return;
        }
        zombie.characters.WornItems.WornItems vestidos = zumbi.getWornItems();
        if (vestidos == null) {
            return;
        }
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        for (int i = 0; i < vestidos.size(); i++) {
            zombie.characters.WornItems.WornItem v = vestidos.get(i);
            if (v != null && v.getLocation() != null && v.getItem() != null) {
                lista.add(new Object[] {v.getLocation(), v.getItem()});
            }
        }
        DO_PACOTE.put(zumbi, lista);
        pacotesGuardados++;
    }

    static int vestirDoPacote(java.util.List<Object[]> doPacote, IsoDeadBody cadaver) {
        zombie.characters.WornItems.WornItems vestidos = cadaver == null ? null : cadaver.getWornItems();
        zombie.inventory.ItemContainer saque = cadaver == null ? null : cadaver.getContainer();
        if (doPacote == null || vestidos == null || saque == null) {
            return 0;
        }
        int postos = 0;
        for (Object[] p : doPacote) {
            zombie.scripting.objects.ItemBodyLocation lugar = (zombie.scripting.objects.ItemBodyLocation) p[0];
            zombie.inventory.InventoryItem item = (zombie.inventory.InventoryItem) p[1];
            if (!saque.contains(item) || vestidos.contains(item) || vestidos.getItem(lugar) != null
                    || vestidos.getBodyLocationGroup().getLocation(lugar) == null) {
                continue;
            }
            vestidos.setItem(lugar, item);
            item.synchWithVisual();
            postos++;
        }
        vestidosDoPacote += postos;
        return postos;
    }

    static void saiu(IsoZombie zumbi, Object peca) {
        if (zumbi == null || !zombie.network.GameClient.client) {
            return;
        }
        zombie.core.skinnedmodel.visual.ItemVisual v = peca instanceof zombie.core.skinnedmodel.visual.ItemVisual visual ? visual
                : peca instanceof zombie.inventory.InventoryItem item ? item.getVisual() : null;
        String t = v == null ? null : tipo(v);
        if (t != null) {
            SAIRAM.computeIfAbsent(zumbi, k -> java.util.Collections.synchronizedList(new java.util.ArrayList<>())).add(t);
        }
    }

    static java.util.List<String> igualarAoQueSaiu(IsoDeadBody cadaver, java.util.List<String> sairam) {
        if (sairam == null || sairam.isEmpty()) {
            cadaveresSemDesenho++;
            return null;
        }
        java.util.List<String> faltando = new java.util.ArrayList<>(sairam);
        java.util.List<String> tirados = new java.util.ArrayList<>();
        int mantidos = 0;
        zombie.characters.WornItems.WornItems vestidos = cadaver.getWornItems();
        for (int i = vestidos == null ? -1 : vestidos.size() - 1; i >= 0; i--) {
            zombie.inventory.InventoryItem item = vestidos.getItemByIndex(i);
            zombie.core.skinnedmodel.visual.ItemVisual v = item == null ? null : item.getVisual();
            String t = v == null ? null : tipo(v);
            if (t != null && faltando.remove(t)) {
                vestidos.remove(item);
                tirados.add(t);
                continue;
            }
            mantidos++;
        }
        cadaveresIgualados++;
        roupasTiradas += tirados.size();
        roupasMantidas += mantidos;
        roupasFaltando += faltando.size();
        return tirados;
    }

    static String tipo(zombie.core.skinnedmodel.visual.ItemVisual v) {
        zombie.scripting.objects.Item s = v == null ? null : v.getScriptItem();
        return s != null ? s.getFullName() : v == null ? null : v.getItemType();
    }

    static int indiceDoTipo(java.util.List<String> tipos, boolean[] usados, String tipo) {
        for (int i = 0; tipo != null && i < tipos.size(); i++) {
            if (!usados[i] && tipo.equals(tipos.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    static java.util.List<String> igualarAoDesenho(IsoZombie zumbi, IsoDeadBody cadaver) {
        if (zumbi == null || cadaver == null || zombie.network.GameServer.server) {
            return null;
        }
        try {
            Object[] d = DESENHOS.remove(zumbi);
            java.util.List<String> sairam = SAIRAM.remove(zumbi);
            java.util.List<Object[]> doPacote = DO_PACOTE.remove(zumbi);
            if (zombie.network.GameClient.client) {
                vestirDoPacote(doPacote, cadaver);
                return igualarAoQueSaiu(cadaver, sairam);
            }
            if (d == null || System.currentTimeMillis() - (Long) d[1] > VALIDADE_DO_DESENHO_MS) {
                cadaveresSemDesenho++;
                return null;
            }
            java.util.List<String> tipos = (java.util.List<String>) d[0];
            boolean[] usados = new boolean[tipos.size()];
            java.util.List<String> tirados = new java.util.ArrayList<>();
            int mantidos = 0;
            zombie.characters.WornItems.WornItems vestidos = cadaver.getWornItems();
            for (int i = vestidos == null ? -1 : vestidos.size() - 1; i >= 0; i--) {
                zombie.inventory.InventoryItem item = vestidos.getItemByIndex(i);
                zombie.core.skinnedmodel.visual.ItemVisual v = item == null ? null : item.getVisual();
                if (v == null) {
                    continue;
                }
                String t = tipo(v);
                int k = indiceDoTipo(tipos, usados, t);
                if (k < 0) {
                    vestidos.remove(item);
                    tirados.add(t);
                    continue;
                }
                usados[k] = true;
                mantidos++;
            }
            java.util.List<String> faltando = new java.util.ArrayList<>();
            for (int i = 0; i < tipos.size(); i++) {
                if (!usados[i]) {
                    faltando.add(tipos.get(i));
                }
            }
            cadaveresIgualados++;
            roupasTiradas += tirados.size();
            roupasMantidas += mantidos;
            roupasFaltando += faltando.size();
            return tirados;
        } catch (Throwable erro) {
            cadaveresSemDesenho++;
            return null;
        }
    }

    static boolean vigiado(IsoDeadBody cadaver) {
        synchronized (VIGIADOS) {
            return VIGIADOS.containsKey(cadaver);
        }
    }

    static void esquecer(IsoDeadBody cadaver) {
        synchronized (VIGIADOS) {
            VIGIADOS.remove(cadaver);
        }
    }

    static String motivo(Object casa, boolean naCasa, Object casaNaCelula) {
        if (naCasa) {
            return null;
        }
        if (casaNaCelula == null || casa != null && casaNaCelula != casa) {
            return DESCARREGADO;
        }
        return casa == null ? "sem_casa" : "fora_da_casa";
    }

    static IsoGridSquare casaNaCelula(IsoDeadBody cadaver) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        return celula == null ? null : celula.getGridSquare((int) Math.floor(cadaver.getX()), (int) Math.floor(cadaver.getY()),
                (int) Math.floor(cadaver.getZ()));
    }

    static void tique() {
        long agora = System.currentTimeMillis();
        synchronized (VIGIADOS) {
            Iterator<Map.Entry<IsoDeadBody, long[]>> lista = VIGIADOS.entrySet().iterator();
            while (lista.hasNext()) {
                Map.Entry<IsoDeadBody, long[]> e = lista.next();
                IsoDeadBody cadaver = e.getKey();
                long[] dados = e.getValue();
                if (agora - dados[0] > JOVEM_MS) {
                    lista.remove();
                    continue;
                }
                IsoGridSquare quadrado = cadaver.getSquare();
                String apurado = apurar(motivo(quadrado, quadrado != null && quadrado.getStaticMovingObjects().contains(cadaver),
                        casaNaCelula(cadaver)), dados, agora);
                if (DESCARREGADO.equals(apurado)) {
                    descarregados++;
                    lista.remove();
                    continue;
                }
                if (apurado != null) {
                    anotarSumico(cadaver, dados[3] - dados[0], apurado);
                    lista.remove();
                    continue;
                }
                if (dados[3] != 0L) {
                    continue;
                }
                int depois = pecas(cadaver);
                if (depois < dados[2]) {
                    perderamRoupa++;
                    ultimaPerda = "perdeu:" + cadaver.getObjectID().getObjectID() + ":" + dados[2] + ">" + depois;
                    dados[2] = depois;
                }
                long assinatura = assinatura(cadaver);
                if (assinatura != dados[1]) {
                    trocadas++;
                    ultimaTroca = (assinatura == 0L ? "ossos_sumiram" : "ossos_mudaram") + ":" + cadaver.getObjectID().getObjectID();
                    dados[1] = assinatura;
                }
            }
        }
    }

    private static void anotarSumico(IsoDeadBody cadaver, long idade, String motivo) {
        sumidos++;
        StringBuilder marcas = new StringBuilder();
        ItemVisuals corpo = cadaver.getHumanVisual() == null ? null : cadaver.getHumanVisual().getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            if (nome != null && nome.startsWith("SMBGORE_")) {
                marcas.append(marcas.isEmpty() ? "" : "+").append(nome.substring("SMBGORE_".length()));
            }
        }
        if (SUMIDOS.size() >= SUMIDOS_GUARDADOS) {
            SUMIDOS.removeFirst();
        }
        SUMIDOS.addLast(cadaver.getObjectID().getObjectID() + ":" + idade + "ms:" + motivo + ":c" + cadaver.getCharacterOnlineID() + ":"
                + (marcas.isEmpty() ? "sem_marca" : marcas) + ":roupas" + pecas(cadaver));
    }

    static void redesenhar(IsoDeadBody cadaver) {
        GoreDesenho.refazerCarta(cadaver);
    }

    static Integer numero(KahluaTable tabela) {
        Integer id = GoreRede.inteiro(tabela, "id", Short.MIN_VALUE, Short.MAX_VALUE);
        return id == null || id == SEM_NUMERO ? null : id;
    }

    static IsoDeadBody achar(long id) {
        if (id == SEM_NUMERO || id < Short.MIN_VALUE || id > Short.MAX_VALUE) {
            return null;
        }
        ObjectID chave = ObjectIDManager.createObjectID(ObjectIDType.DeadBody);
        ByteBuffer modelo = ByteBuffer.allocate(8);
        chave.save(modelo);
        byte tipo = modelo.get(2);
        ByteBuffer pedido = ByteBuffer.allocate(8);
        pedido.putShort((short) id);
        pedido.put(tipo);
        pedido.flip();
        chave.load(pedido);
        IIdentifiable achado = ObjectIDManager.get(chave);
        return achado instanceof IsoDeadBody cadaver ? cadaver : null;
    }
}
