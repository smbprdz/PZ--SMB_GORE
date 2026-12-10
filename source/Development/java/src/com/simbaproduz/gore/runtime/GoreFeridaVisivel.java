package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characterTextures.BloodClothingType;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.scripting.objects.Item;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreFeridaVisivel {
    static final int MAXIMO = 12;
    static final String CHAVE_DO_CADAVER = "SMBGORE_feridas";
    static final String MODULO = "SMBGORE";
    static final String AVISO = "ferida";
    static final int BALA = 0;
    static final int CORTE = 1;
    static final int MACHADO = 2;
    static final int PANCADA = 3;
    static final float JUNTAR_FRACAO = 0.15f;
    static final float JUNTAR_ANGULO = 0.7f;
    static final float IDADE_DO_CADAVER = 20.0f;
    static final float ESCALA_DA_FERIDA = 2.2f;
    static final float OBLIQUO_MAXIMO = 1.15f;
    static final float ALONGAMENTO_MAXIMO = 2.2f;
    static final float ESCALA_MINIMA = 0.4f;
    static final float ESCALA_MAXIMA = 2.2f;
    static final float SANGUE_MINIMO = 0.4f;
    static final float FURO_DESDE = 0.45f;
    static final float SEGUNDO_FURO_DESDE = 0.9f;
    static final int FUROS_POR_VEZ = 3;
    static final Map<String, BloodBodyPartType> PARTE_DO_OSSO = Map.ofEntries(Map.entry("Bip01_Head", BloodBodyPartType.Head),
            Map.entry("Bip01_Neck", BloodBodyPartType.Neck), Map.entry("Bip01_Spine1", BloodBodyPartType.Torso_Upper),
            Map.entry("Bip01_Spine", BloodBodyPartType.Torso_Lower), Map.entry("Bip01_Pelvis", BloodBodyPartType.Groin),
            Map.entry("Bip01_L_UpperArm", BloodBodyPartType.UpperArm_L), Map.entry("Bip01_R_UpperArm", BloodBodyPartType.UpperArm_R),
            Map.entry("Bip01_L_Forearm", BloodBodyPartType.ForeArm_L), Map.entry("Bip01_R_Forearm", BloodBodyPartType.ForeArm_R),
            Map.entry("Bip01_L_Hand", BloodBodyPartType.Hand_L), Map.entry("Bip01_R_Hand", BloodBodyPartType.Hand_R),
            Map.entry("Bip01_L_Thigh", BloodBodyPartType.UpperLeg_L), Map.entry("Bip01_R_Thigh", BloodBodyPartType.UpperLeg_R),
            Map.entry("Bip01_L_Calf", BloodBodyPartType.LowerLeg_L), Map.entry("Bip01_R_Calf", BloodBodyPartType.LowerLeg_R),
            Map.entry("Bip01_L_Foot", BloodBodyPartType.Foot_L), Map.entry("Bip01_R_Foot", BloodBodyPartType.Foot_R));
    private static final Map<Object, List<Ferida>> FERIDAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, List<Ferida>> PRONTAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoDeadBody, Object[]> DO_CADAVER = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long marcadas;
    private static volatile long juntadas;
    private static volatile long avisos;
    private static volatile long recebidas;
    private static volatile long noCadaver;
    private static volatile long desgastes;
    private static volatile long furos;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    record Ferida(String osso, float fracao, float angulo, int tipo, float dano, float giro, float semente, long nasceu, float obliquo,
                  float escala) {
        Ferida(String osso, float fracao, float angulo, int tipo, float dano, float giro, float semente, long nasceu) {
            this(osso, fracao, angulo, tipo, dano, giro, semente, nasceu, 0.0f, 1.0f);
        }

        Ferida(String osso, float fracao, float angulo, int tipo, float dano, float giro, float semente, long nasceu, float obliquo) {
            this(osso, fracao, angulo, tipo, dano, giro, semente, nasceu, obliquo, 1.0f);
        }

        float alongamento() {
            return tipo == BALA ? Math.min(ALONGAMENTO_MAXIMO, 1.0f / (float) Math.cos(Math.min(Math.abs(obliquo), OBLIQUO_MAXIMO))) : 1.0f;
        }

        float nivel() {
            float teto = switch (tipo) {
                case CORTE -> 2.5f;
                case MACHADO -> 2.0f;
                case PANCADA -> 4.0f;
                default -> 3.0f;
            };
            return Math.max(0.0f, Math.min(1.0f, dano / teto));
        }

        float raio() {
            float n = nivel();
            return ESCALA_DA_FERIDA * escala * switch (tipo) {
                case CORTE -> 0.0045f + 0.006f * n;
                case MACHADO -> 0.006f + 0.008f * n;
                case PANCADA -> 0.010f + 0.010f * n;
                default -> 0.0045f + 0.010f * n;
            };
        }

        boolean membro() {
            return osso.endsWith("UpperArm") || osso.endsWith("Forearm") || osso.endsWith("Thigh") || osso.endsWith("Calf");
        }
    }

    private GoreFeridaVisivel() {
    }

    static String contagem() {
        return "feridas_marcadas=" + marcadas + " feridas_juntadas=" + juntadas + " feridas_avisos=" + avisos + " feridas_recebidas="
                + recebidas + " feridas_no_cadaver=" + noCadaver + " feridas_desgastes=" + desgastes + " feridas_furos=" + furos
                + " feridas_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " feridas_ultima_falha=" + ultimaFalha);
    }

    static float distanciaAngular(float a, float b) {
        float d = Math.abs(a - b) % (float) (2.0 * Math.PI);
        return d > Math.PI ? (float) (2.0 * Math.PI) - d : d;
    }

    static int somar(List<Ferida> lista, String osso, float fracao, float angulo, int tipo, float dano, float giro, float semente,
                     long agora) {
        return somar(lista, osso, fracao, angulo, tipo, dano, giro, semente, agora, 0.0f, 1.0f);
    }

    static int somar(List<Ferida> lista, String osso, float fracao, float angulo, int tipo, float dano, float giro, float semente,
                     long agora, float obliquo, float escala) {
        boolean pancada = tipo == PANCADA;
        for (int i = 0; i < lista.size(); i++) {
            Ferida f = lista.get(i);
            if (f.osso().equals(osso) && (f.tipo() == PANCADA) == pancada && Math.abs(f.fracao() - fracao) < JUNTAR_FRACAO
                    && distanciaAngular(f.angulo(), angulo) < JUNTAR_ANGULO) {
                float peso = dano / Math.max(f.dano() + dano, 0.0001f);
                float meio = f.angulo() + (float) Math.atan2(Math.sin(angulo - f.angulo()), Math.cos(angulo - f.angulo())) * peso;
                lista.set(i, new Ferida(osso, f.fracao() + (fracao - f.fracao()) * peso, meio, Math.max(f.tipo(), tipo), f.dano() + dano,
                        f.giro(), f.semente(), f.nasceu(), f.obliquo() + (obliquo - f.obliquo()) * peso, Math.max(f.escala(), escala)));
                juntadas++;
                return i;
            }
        }
        Ferida nova = new Ferida(osso, fracao, angulo, tipo, dano, giro, semente, agora, obliquo, escala);
        if (lista.size() < MAXIMO) {
            lista.add(nova);
            return lista.size() - 1;
        }
        int fraca = 0;
        for (int i = 1; i < lista.size(); i++) {
            if (lista.get(i).dano() < lista.get(fraca).dano()) {
                fraca = i;
            }
        }
        lista.set(fraca, nova);
        return fraca;
    }

    static float sangueDaFerida(Ferida f) {
        return Math.min(1.0f, SANGUE_MINIMO + (1.0f - SANGUE_MINIMO) * f.nivel());
    }

    static int furosDaFerida(Ferida f) {
        if (f.tipo() == PANCADA) {
            return 0;
        }
        return f.nivel() >= SEGUNDO_FURO_DESDE ? 2 : f.nivel() >= FURO_DESDE ? 1 : 0;
    }

    static boolean cobre(ItemVisual peca, BloodBodyPartType parte) {
        Item script = peca == null ? null : peca.getScriptItem();
        return script != null && script.getBloodClothingType() != null
                && BloodClothingType.getCoveredParts(script.getBloodClothingType()).contains(parte);
    }

    static void desgastar(HumanVisual pele, List<ItemVisual> roupa, Ferida f) {
        if (pele == null || f == null) {
            return;
        }
        BloodBodyPartType parte = PARTE_DO_OSSO.getOrDefault(f.osso(), BloodBodyPartType.Torso_Upper);
        float alvo = sangueDaFerida(f);
        pele.setBlood(parte, Math.max(pele.getBlood(parte), alvo));
        int furados = 0;
        for (ItemVisual peca : roupa) {
            if (cobre(peca, parte)) {
                peca.setBlood(parte, Math.max(peca.getBlood(parte), alvo));
                furados += peca.getHole(parte) > 0.0f ? 1 : 0;
            }
        }
        ArrayList<ItemVisual> lista = new ArrayList<>(roupa);
        for (int vez = 0; vez < FUROS_POR_VEZ && furados < furosDaFerida(f); vez++) {
            if (!BloodClothingType.addHole(parte, pele, lista, false)) {
                break;
            }
            furados++;
            furos++;
        }
        desgastes++;
    }

    static void esquecer(Object dono) {
        FERIDAS.remove(dono);
        PRONTAS.remove(dono);
    }

    static void desgastar(IsoZombie zumbi, Ferida f) {
        desgastar(zumbi.getHumanVisual(), zumbi.getItemVisuals(), f);
        zumbi.postUpdateModelTextures();
    }

    static void desgastar(IsoDeadBody cadaver, Ferida f) {
        ItemVisuals roupa = new ItemVisuals();
        cadaver.getItemVisuals(roupa);
        desgastar(cadaver.getHumanVisual(), roupa, f);
    }

    static void ferir(IsoZombie zumbi, String osso, float fracao, float angulo, int tipo, float dano, float giro, long semente) {
        ferir(zumbi, osso, fracao, angulo, tipo, dano, giro, semente, 0.0f);
    }

    static void ferir(IsoZombie zumbi, String osso, float fracao, float angulo, int tipo, float dano, float giro, long semente, float obliquo) {
        ferir(zumbi, osso, fracao, angulo, tipo, dano, giro, semente, obliquo, 1.0f);
    }

    static void ferir(IsoZombie zumbi, String osso, float fracao, float angulo, int tipo, float dano, float giro, long semente, float obliquo,
                      float escala) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (zumbi == null || osso == null || dano <= 0.0f || !GoreOpcoes.feridas()) {
                    return;
                }
                List<Ferida> lista = FERIDAS.computeIfAbsent(zumbi, z -> Collections.synchronizedList(new ArrayList<>()));
                float s = (semente & 0xFFFF) / 6553.6f;
                int i;
                Ferida f;
                synchronized (lista) {
                    i = somar(lista, osso, Math.max(0.02f, Math.min(0.98f, fracao)), angulo, tipo, dano, giro, s, System.currentTimeMillis(),
                            Math.max(-OBLIQUO_MAXIMO, Math.min(OBLIQUO_MAXIMO, obliquo)), Math.max(ESCALA_MINIMA, Math.min(ESCALA_MAXIMA, escala)));
                    f = lista.get(i);
                    zumbi.getModData().rawset(CHAVE_DO_CADAVER, serializar(lista));
                    PRONTAS.put(zumbi, pronta(lista));
                }
                marcadas++;
                desgastar(zumbi, f);
                GoreTextura.recompor(zumbi);
                if (zumbi.isDead() && GameServer.server) {
                    IsoDeadBody cadaver = GoreCorte.cadaverRecente(zumbi.getOnlineID());
                    if (cadaver != null) {
                        synchronized (lista) {
                            gravarNoCadaver(cadaver, new ArrayList<>(lista));
                        }
                        desgastar(cadaver, f);
                    }
                }
                if (GameServer.server) {
                    KahluaTable aviso = GoreRede.tabela(zumbi);
                    aviso.rawset("i", (double) i);
                    aviso.rawset("o", f.osso());
                    aviso.rawset("f", (double) f.fracao());
                    aviso.rawset("a", (double) f.angulo());
                    aviso.rawset("t", (double) f.tipo());
                    aviso.rawset("d", (double) f.dano());
                    aviso.rawset("g", (double) f.giro());
                    aviso.rawset("s", (double) f.semente());
                    aviso.rawset("b", (double) f.obliquo());
                    aviso.rawset("w", (double) f.escala());
                    GoreRede.avisarPerto(zumbi.getX(), zumbi.getY(), AVISO, aviso);
                    avisos++;
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("ferida", relogioDoGore);
        }
    }

    static void ferirCadaver(IsoDeadBody cadaver, String osso, float fracao, float angulo, int tipo, float dano, float giro, long semente,
                             float escala) {
        try {
            if (cadaver == null || osso == null || dano <= 0.0f) {
                return;
            }
            List<Ferida> lista = new ArrayList<>(doCadaver(cadaver));
            float s = (semente & 0xFFFF) / 6553.6f;
            int i = somar(lista, osso, Math.max(0.02f, Math.min(0.98f, fracao)), angulo, tipo, dano, giro, s, System.currentTimeMillis(), 0.0f,
                    Math.max(ESCALA_MINIMA, Math.min(ESCALA_MAXIMA, escala)));
            Ferida f = lista.get(i);
            gravarNoCadaver(cadaver, lista);
            desgastar(cadaver, f);
            GoreCadaver.redesenhar(cadaver);
            marcadas++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static boolean doServidor(Object pedido) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GameClient.client || !(pedido instanceof KahluaTable a)) {
                    return false;
                }
                Ferida lida = lerFerida(a);
                if (lida == null) {
                    return false;
                }
                Double id = (Double) a.rawget("id");
                String osso = (String) a.rawget("o");
                Double i = (Double) a.rawget("i");
                Ferida f = new Ferida(osso, numero(a, "f"), numero(a, "a"), (int) numero(a, "t"), numero(a, "d"), numero(a, "g"),
                        numero(a, "s"), System.currentTimeMillis(), lida.obliquo(), lida.escala());
                short chave = (short) id.intValue();
                IsoZombie zumbi = GameClient.IDToZombieMap.get(chave);
                boolean feito = false;
                if (zumbi != null) {
                    List<Ferida> lista = FERIDAS.computeIfAbsent(zumbi, z -> Collections.synchronizedList(new ArrayList<>()));
                    synchronized (lista) {
                        colocar(lista, i.intValue(), f);
                        zumbi.getModData().rawset(CHAVE_DO_CADAVER, serializar(lista));
                        PRONTAS.put(zumbi, pronta(lista));
                    }
                    desgastar(zumbi, f);
                    GoreTextura.recompor(zumbi);
                    GoreVivo.lembrar(zumbi);
                    feito = true;
                }
                IsoDeadBody cadaver = GoreCorte.cadaverRecente(chave);
                if (cadaver != null) {
                    List<Ferida> lista = new ArrayList<>(doCadaver(cadaver));
                    colocar(lista, i.intValue(), f);
                    gravarNoCadaver(cadaver, lista);
                    desgastar(cadaver, f);
                    GoreCadaver.redesenhar(cadaver);
                    feito = true;
                }
                recebidas++;
                return feito;
            } catch (Throwable erro) {
                falhar(erro);
                return false;
            }
        } finally {
            GoreTempo.terminar("ferida_cliente", relogioDoGore);
        }
    }

    private static void colocar(List<Ferida> lista, int i, Ferida f) {
        if (i < 0 || i >= MAXIMO) {
            return;
        }
        while (lista.size() <= i) {
            lista.add(null);
        }
        Ferida velha = lista.get(i);
        lista.set(i, velha != null && velha.osso().equals(f.osso()) ? new Ferida(f.osso(), f.fracao(), f.angulo(), f.tipo(), f.dano(),
                f.giro(), f.semente(), velha.nasceu(), f.obliquo(), f.escala()) : f);
    }

    static Ferida lerFerida(KahluaTable a) {
        Integer id = GoreRede.inteiro(a, "id", Short.MIN_VALUE, Short.MAX_VALUE);
        Integer i = GoreRede.inteiro(a, "i", 0, MAXIMO - 1);
        String osso = GoreRede.texto(a, "o", 32);
        if (id == null || i == null || osso == null || GoreAcerto.parteDoOsso(osso) == null && !PARTE_DO_OSSO.containsKey(osso)) {
            GoreRede.invalido("ferida_identidade");
            return null;
        }
        Float f = GoreRede.numero(a, "f", 0.0f, 1.0f);
        Float angulo = GoreRede.numero(a, "a", -100.0f, 100.0f);
        Integer tipo = GoreRede.inteiro(a, "t", 0, 32);
        Float dano = GoreRede.numero(a, "d", 0.0f, 100.0f);
        Float giro = GoreRede.numero(a, "g", -100.0f, 100.0f);
        Float semente = GoreRede.numero(a, "s", -1.0e7f, 1.0e7f);
        Float obliquo = a.rawget("b") == null ? Float.valueOf(0.0f) : GoreRede.numero(a, "b", -OBLIQUO_MAXIMO, OBLIQUO_MAXIMO);
        Float escala = a.rawget("w") == null ? Float.valueOf(1.0f) : GoreRede.numero(a, "w", ESCALA_MINIMA, ESCALA_MAXIMA);
        if (f == null || angulo == null || tipo == null || dano == null || giro == null || semente == null || obliquo == null || escala == null) {
            GoreRede.invalido("ferida_numero");
            return null;
        }
        return new Ferida(osso, f, angulo, tipo, dano, giro, semente, System.currentTimeMillis(), obliquo, escala);
    }

    private static float numero(KahluaTable t, String chave) {
        return t.rawget(chave) instanceof Double d ? d.floatValue() : 0.0f;
    }

    static void substituir(IsoZombie zumbi, List<Ferida> feridas) {
        List<Ferida> lista = FERIDAS.computeIfAbsent(zumbi, z -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (lista) {
            lista.clear();
            for (Ferida f : feridas) {
                if (lista.size() < MAXIMO) {
                    lista.add(new Ferida(f.osso(), f.fracao(), f.angulo(), f.tipo(), f.dano(), f.giro(), f.semente(), System.currentTimeMillis(),
                            f.obliquo(), f.escala()));
                }
            }
            zumbi.getModData().rawset(CHAVE_DO_CADAVER, serializar(lista));
            PRONTAS.put(zumbi, pronta(lista));
            for (Ferida f : lista) {
                desgastar(zumbi.getHumanVisual(), zumbi.getItemVisuals(), f);
            }
        }
        zumbi.postUpdateModelTextures();
    }

    public static void cadaverNasceu(Object personagem, Object corpo) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            try {
                if (!GoreChave.ligado() || !(personagem instanceof IsoZombie zumbi) || !(corpo instanceof IsoDeadBody cadaver)) {
                    return;
                }
                List<Ferida> lista = FERIDAS.get(zumbi);
                if (lista == null || lista.isEmpty()) {
                    return;
                }
                List<Ferida> copia;
                synchronized (lista) {
                    copia = new ArrayList<>(lista);
                }
                gravarNoCadaver(cadaver, copia);
                FERIDAS.remove(zumbi);
                PRONTAS.remove(zumbi);
                noCadaver++;
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("morte_feridas_cadaver", relogioDoGore);
        }
    }

    static String serializar(List<Ferida> lista) {
        StringBuilder texto = new StringBuilder();
        for (Ferida f : lista) {
            if (f == null) {
                continue;
            }
            if (!texto.isEmpty()) {
                texto.append(';');
            }
            texto.append(String.format(Locale.ROOT, "%s|%.3f|%.3f|%d|%.3f|%.3f|%.3f|%.3f|%.3f", f.osso(), f.fracao(), f.angulo(), f.tipo(),
                    f.dano(), f.giro(), f.semente(), f.obliquo(), f.escala()));
        }
        return texto.toString();
    }

    static List<Ferida> ler(String texto) {
        List<Ferida> lista = new ArrayList<>();
        if (texto == null || texto.isEmpty()) {
            return lista;
        }
        for (String parte : texto.split(";")) {
            String[] c = parte.split("\\|");
            if (c.length < 7 || c.length > 9 || lista.size() >= MAXIMO) {
                continue;
            }
            try {
                float obliquo = c.length >= 8 ? Math.max(-OBLIQUO_MAXIMO, Math.min(OBLIQUO_MAXIMO, Float.parseFloat(c[7]))) : 0.0f;
                float escala = c.length == 9 ? Math.max(ESCALA_MINIMA, Math.min(ESCALA_MAXIMA, Float.parseFloat(c[8]))) : 1.0f;
                lista.add(new Ferida(c[0], Float.parseFloat(c[1]), Float.parseFloat(c[2]), Integer.parseInt(c[3]), Float.parseFloat(c[4]),
                        Float.parseFloat(c[5]), Float.parseFloat(c[6]), 0L, obliquo, escala));
            } catch (NumberFormatException erro) {
                falhar(erro);
            }
        }
        return lista;
    }

    private static void gravarNoCadaver(IsoDeadBody cadaver, List<Ferida> lista) {
        cadaver.getModData().rawset(CHAVE_DO_CADAVER, serializar(lista));
        DO_CADAVER.remove(cadaver);
    }

    static List<Ferida> doCadaver(IsoDeadBody cadaver) {
        if (!cadaver.hasModData()) {
            return List.of();
        }
        Object valor = cadaver.getModData().rawget(CHAVE_DO_CADAVER);
        if (!(valor instanceof String texto) || texto.isEmpty()) {
            return List.of();
        }
        Object[] guardado = DO_CADAVER.get(cadaver);
        if (guardado != null && guardado[0] == texto) {
            @SuppressWarnings("unchecked")
            List<Ferida> pronta = (List<Ferida>) guardado[1];
            return pronta;
        }
        List<Ferida> lista = ler(texto);
        DO_CADAVER.put(cadaver, new Object[] {texto, lista});
        return lista;
    }

    static Ferida maisPerto(Object dono, String osso, float fracao, float angulo) {
        Ferida melhor = null;
        float menor = Float.MAX_VALUE;
        for (Ferida f : de(dono)) {
            if (!f.osso().equals(osso)) {
                continue;
            }
            float giro = (float) Math.atan2(Math.sin(f.angulo() - angulo), Math.cos(f.angulo() - angulo));
            float d = Math.abs(f.fracao() - fracao) + 0.1f * Math.abs(giro);
            if (d < menor) {
                menor = d;
                melhor = f;
            }
        }
        return melhor;
    }

    static List<Ferida> de(Object dono) {
        if (dono instanceof IsoDeadBody cadaver) {
            return doCadaver(cadaver);
        }
        List<Ferida> pronta = dono == null ? null : PRONTAS.get(dono);
        return pronta == null ? List.of() : pronta;
    }

    private static List<Ferida> pronta(List<Ferida> lista) {
        List<Ferida> copia = new ArrayList<>(lista.size());
        for (Ferida f : lista) {
            if (f != null) {
                copia.add(f);
            }
        }
        return List.copyOf(copia);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
