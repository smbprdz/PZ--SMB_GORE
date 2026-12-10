package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import zombie.characters.AttachedItems.AttachedItem;
import zombie.characters.AttachedItems.AttachedItems;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelInstanceRenderData;
import zombie.core.skinnedmodel.model.ModelInstanceTextureCreator;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.textures.Texture;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;
import zombie.scripting.objects.ModelAttachment;

public final class GoreReguas {
    static final long JANELA_MS = 4000L;
    static final float RAIO_DE_INTERESSE = 14.0f;
    static final int LINHAS_MAXIMAS = 6000;
    static final float R2_CM = 1.0f;
    static final float R2_GRAUS = 1.0f;
    static final float R5_CM = 1.0f;
    static final float R5_GRAUS = 0.5f;
    static final long ULTIMA_VALE_MS = 5000L;
    static final long MORRENDO_MS = 15000L;
    static final float ESCALA_MINIMA = 1.0e-3f;
    static final String RAIZ = "Bip01";
    static final float CM_POR_UNIDADE = 100.0f;
    static final long CHEGADA_MS = 1000L;
    static final long DEPOIS_DO_RESET_MS = 1000L;
    static final long SUMIU_MS = 1000L;
    static final float R9_TOLERANCIA = 0.01f;
    static final int R1B_MAXIMAS = 600;
    static final String CHEGADA = "chegada";
    static final String RESET = "reset";
    static final String AMBOS = "ambos";
    static final String OUTRO = "outro";
    private static final Map<Object, long[]> CHEGADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Long> RESETS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Janela> JANELAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Integer, Object[]> ULTIMAS = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Set<Object> CADAVERES_MEDIDOS = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Set<Integer> ZUMBIS_MEDIDOS = Collections.synchronizedSet(new java.util.HashSet<>());
    private static final Map<Integer, Long> MORRENDO = Collections.synchronizedMap(new java.util.HashMap<>());
    private static volatile Field campoHeld;
    private static volatile Field campoDrawn;
    private static volatile Field campoDraws;
    private static volatile Field campoTexturas;
    private static volatile Field campoFontes;
    private static volatile Field campoProprios;
    private static volatile Field campoEsperando;
    private static volatile Field campoEsperandoN;
    private static volatile Field campoConta;
    private static volatile Field campoSlotFirst;
    private static volatile Field campoSlotDraws;
    private static volatile Method guardadoDaTaxa;
    private static volatile Field campoDados;
    private static volatile Field campoNaoProntas;
    private static volatile Field campoDoPersonagem;
    private static volatile Field campoInstanciaDoPersonagem;
    private static volatile long linhas;
    private static volatile long r1Quadros;
    private static volatile long r1SemCorpo;
    private static volatile long r1Descartados;
    private static volatile long r1Longe;
    private static volatile long r1Chegada;
    private static volatile long r1Reset;
    private static volatile long r1Ambos;
    private static volatile long r1Outro;
    private static volatile long r1bLinhas;
    private static volatile long r2Quadros;
    private static volatile long r2Fora;
    private static volatile long r2Lod;
    private static volatile long r2Colapsados;
    private static volatile float r2MaiorCm;
    private static volatile float r2MaiorGraus;
    private static volatile long r3Quadros;
    private static volatile long r3AcimaDeUm;
    private static volatile long r3Maior;
    private static volatile long r4Quadros;
    private static volatile long r4Velhos;
    private static volatile long r4Lod;
    private static volatile long r5Medidos;
    private static volatile long r5Acima;
    private static volatile long r5Cartas;
    private static volatile long r5SemUltima;
    private static volatile float r5MaiorCm;
    private static volatile float r5MaiorGraus;
    private static volatile long r6Resets;
    private static volatile long r9Quadros;
    private static volatile long r9Mudou;
    private static volatile long r9Desencontros;
    private static volatile long r9Desenhos;
    private static volatile long r9Corrigidos;
    private static volatile float r9Pior;
    private static volatile long r10Quadros;
    private static volatile long r10SemCasa;
    private static final Map<String, Long> R6_POR_EVENTO = Collections.synchronizedMap(new LinkedHashMap<>());
    private static volatile long falhas;
    private static volatile long reabertas;
    private static volatile String ultimaFalha = "";

    static final class Janela {
        long desde;
        int id = Integer.MIN_VALUE;
        String z = "-";
        String dono = "zumbi";
        String origem = "-";
        int r1Quadros;
        int r1SemCorpo;
        int r1Descartados;
        int r1Longe;
        String r1Motivo = "-";
        String r1Peca = "-";
        int r1Chegada;
        int r1Reset;
        int r1Ambos;
        int r1Outro;
        int r3Quadros;
        int r3Max;
        int r3Modelo;
        int r3Ar;
        int r3Chao;
        String r3Item = "-";
        String r3Tipo = "-";
        int r4Quadros;
        int r4Velhos;
        int r4Lod;
        int r9Quadros;
        int r9Mudou;
        int r9Desencontros;
        int r9Desenhos;
        int r9Corrigidos;
        float r9Pior;
        String r9Peca = "-";
        int r10Quadros;
        int r10SemCasa;
        final Map<String, float[]> r2 = new LinkedHashMap<>();
    }

    private GoreReguas() {
    }

    static String contagem() {
        StringBuilder porEvento = new StringBuilder();
        synchronized (R6_POR_EVENTO) {
            for (Map.Entry<String, Long> e : R6_POR_EVENTO.entrySet()) {
                porEvento.append(" r6_resets_").append(e.getKey()).append('=').append(e.getValue());
            }
        }
        return "r1_quadros=" + r1Quadros + " r1_quadros_sem_corpo=" + r1SemCorpo + " r1_desenhos_descartados=" + r1Descartados + " r1_quadros_longe="
                + r1Longe + " r1_sem_corpo_chegada=" + r1Chegada + " r1_sem_corpo_reset=" + r1Reset + " r1_sem_corpo_ambos=" + r1Ambos
                + " r1_sem_corpo_outro=" + r1Outro + " r1b_linhas=" + r1bLinhas + " r2_quadros=" + r2Quadros + " r2_fora_do_osso=" + r2Fora + " r2_lod=" + r2Lod + " r2_colapsados=" + r2Colapsados
                + " r2_maior_cm=" + num(r2MaiorCm) + " r2_maior_graus=" + num(r2MaiorGraus) + " r3_quadros=" + r3Quadros + " r3_acima_de_um="
                + r3AcimaDeUm + " r3_maior=" + r3Maior + " r4_quadros=" + r4Quadros + " r4_velhos=" + r4Velhos + " r4_lod=" + r4Lod + " r5_medidos="
                + r5Medidos + " r5_acima=" + r5Acima + " r5_cartas=" + r5Cartas + " r5_sem_ultima=" + r5SemUltima + " r5_maior_cm=" + num(r5MaiorCm)
                + " r5_maior_graus=" + num(r5MaiorGraus) + " r6_resets=" + r6Resets + porEvento + " r9_quadros=" + r9Quadros + " r9_mudou=" + r9Mudou
                + " r9_desencontros=" + r9Desencontros + " r9_desenhos=" + r9Desenhos + " r9_corrigidos=" + r9Corrigidos + " r9_pior="
                + String.format(Locale.ROOT, "%.3f", r9Pior) + " r10_quadros=" + r10Quadros + " r10_sem_casa=" + r10SemCasa + " reguas_janelas_reabertas=" + reabertas + " reguas_linhas=" + linhas + " reguas_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " reguas_ultima_falha=" + ultimaFalha);
    }

    static String num(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    private static void anotar(String tipo, String corpo) {
        if (linhas >= LINHAS_MAXIMAS) {
            return;
        }
        linhas++;
        GoreRegistro.anotar(tipo, corpo);
    }

    static String limpo(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "-";
        }
        return texto.replace(' ', '_').replace('|', '/').replace(',', '/').replace('=', '/');
    }

    static String zDe(Object dono) {
        if (dono instanceof IsoZombie z) {
            return Integer.toString(z.getOnlineID());
        }
        if (dono instanceof IsoDeadBody c) {
            if (GoreParte.ehParte(c)) {
                return "peca" + c.getObjectID().getObjectID();
            }
            return Integer.toString(c.getCharacterOnlineID());
        }
        return "-";
    }

    static String origemDe(Object dono) {
        if (dono instanceof IsoDeadBody c && c.hasModData() && c.getModData().rawget(GoreCorte.CHAVE_DA_ORIGEM) instanceof Double d) {
            return Integer.toString(d.intValue());
        }
        if (dono instanceof IsoDeadBody c) {
            return Integer.toString(c.getCharacterOnlineID());
        }
        return zDe(dono);
    }

    static String tipoDoDono(Object dono) {
        return dono instanceof IsoZombie ? "zumbi" : dono instanceof IsoDeadBody c && GoreParte.ehParte(c) ? "peca" : "cadaver";
    }

    static boolean interessa(Object dono) {
        IsoPlayer eu = IsoPlayer.getInstance();
        if (eu == null || !(dono instanceof zombie.iso.IsoMovingObject m)) {
            return false;
        }
        float dx = m.getX() - eu.getX();
        float dy = m.getY() - eu.getY();
        return dx * dx + dy * dy <= RAIO_DE_INTERESSE * RAIO_DE_INTERESSE;
    }

    static Janela janela(Object dono, long agora) {
        Janela j = JANELAS.get(dono);
        if (j == null) {
            j = new Janela();
            j.desde = agora;
            identificar(j, dono);
            JANELAS.put(dono, j);
        } else if (outroId(j, dono)) {
            fechar(j, agora);
            identificar(j, dono);
            reabertas++;
        } else if (agora - j.desde >= JANELA_MS) {
            fechar(j, agora);
        }
        return j;
    }

    static void identificar(Janela j, Object dono) {
        j.id = dono instanceof IsoZombie z ? z.getOnlineID() : Integer.MIN_VALUE;
        j.z = zDe(dono);
        j.dono = tipoDoDono(dono);
        j.origem = origemDe(dono);
        j.r3Item = "-";
        j.r3Tipo = "-";
    }

    static boolean outroId(Janela j, Object dono) {
        return dono instanceof IsoZombie z && z.getOnlineID() != j.id;
    }

    static void fechar(Janela j, long agora) {
        if (j.r1Quadros > 0) {
            anotar("cli_r1_corpo", "z=" + j.z + "|dono=" + j.dono + "|quadros=" + j.r1Quadros + "|sem_corpo=" + j.r1SemCorpo + "|descartados="
                    + j.r1Descartados + "|longe=" + j.r1Longe + "|motivo=" + j.r1Motivo + "|peca=" + j.r1Peca + "|chegada=" + j.r1Chegada + "|reset="
                    + j.r1Reset + "|ambos=" + j.r1Ambos + "|outro=" + j.r1Outro);
        }
        for (Map.Entry<String, float[]> e : j.r2.entrySet()) {
            float[] v = e.getValue();
            String[] chave = e.getKey().split("\\|", -1);
            anotar("cli_r2_estatico", "z=" + j.z + "|dono=" + j.dono + "|origem=" + j.origem + "|item=" + chave[0] + "|local=" + chave[1] + "|osso="
                    + chave[2] + "|quadros=" + (int) v[0] + "|cm_max=" + num(v[1]) + "|graus_max=" + num(v[2]) + "|lod=" + (int) v[3] + "|colapsado="
                    + (int) v[4]);
        }
        if (j.r3Quadros > 0) {
            anotar("cli_r3_chapeu", "z=" + j.z + "|quadros=" + j.r3Quadros + "|max=" + j.r3Max + "|modelo=" + j.r3Modelo + "|no_ar=" + j.r3Ar + "|chao="
                    + j.r3Chao + "|item=" + j.r3Item + "|tipo=" + j.r3Tipo);
        }
        if (j.r4Quadros > 0) {
            anotar("cli_r4_retrato", "z=" + j.z + "|quadros=" + j.r4Quadros + "|velhos=" + j.r4Velhos + "|lod=" + j.r4Lod);
        }
        if (j.r9Quadros > 0) {
            anotar("cli_r9_tinta", "z=" + j.z + "|dono=" + j.dono + "|quadros=" + j.r9Quadros + "|mudou=" + j.r9Mudou + "|desencontros=" + j.r9Desencontros
                    + "|desenhos=" + j.r9Desenhos + "|corrigidos=" + j.r9Corrigidos + "|pior=" + String.format(Locale.ROOT, "%.3f", j.r9Pior) + "|peca="
                    + j.r9Peca);
        }
        if (j.r10Quadros > 0) {
            anotar("cli_r10_sem_casa", "z=" + j.z + "|dono=" + j.dono + "|quadros=" + j.r10Quadros + "|sem_casa=" + j.r10SemCasa);
        }
        j.desde = agora;
        j.r1Quadros = 0;
        j.r1SemCorpo = 0;
        j.r1Descartados = 0;
        j.r1Longe = 0;
        j.r1Motivo = "-";
        j.r1Peca = "-";
        j.r1Chegada = 0;
        j.r1Reset = 0;
        j.r1Ambos = 0;
        j.r1Outro = 0;
        j.r3Quadros = 0;
        j.r3Max = 0;
        j.r3Modelo = 0;
        j.r3Ar = 0;
        j.r3Chao = 0;
        j.r4Quadros = 0;
        j.r4Velhos = 0;
        j.r4Lod = 0;
        j.r9Quadros = 0;
        j.r9Mudou = 0;
        j.r9Desencontros = 0;
        j.r9Desenhos = 0;
        j.r9Corrigidos = 0;
        j.r9Pior = 0.0f;
        j.r9Peca = "-";
        j.r10Quadros = 0;
        j.r10SemCasa = 0;
        j.r2.clear();
    }

    static void tique() {
        GoreCadaver.medirDeNovo();
        if (JANELAS.isEmpty()) {
            return;
        }
        long agora = System.currentTimeMillis();
        synchronized (JANELAS) {
            for (Janela j : new ArrayList<>(JANELAS.values())) {
                if (agora - j.desde >= JANELA_MS) {
                    fechar(j, agora);
                }
            }
        }
        if (ULTIMAS.size() > 256) {
            synchronized (ULTIMAS) {
                ULTIMAS.entrySet().removeIf(e -> agora - (Long) e.getValue()[0] > ULTIMA_VALE_MS);
            }
        }
    }

    static String descarte(Object malhaPresa, Texture textura) {
        if (malhaPresa == null) {
            return "malha";
        }
        if (textura == null) {
            return "textura_nula";
        }
        return textura.isReady() ? null : "textura_nao_pronta";
    }

    private static void refletirPasse(Class<?> passe) throws ReflectiveOperationException {
        Field ds = passe.getDeclaredField("draws");
        Field t = passe.getDeclaredField("characterTextures");
        Field fo = null;
        Field pr = null;
        Field h;
        Field d;
        if (java.util.Arrays.stream(passe.getDeclaredFields()).anyMatch(f -> f.getName().equals("held"))) {
            h = passe.getDeclaredField("held");
            d = passe.getDeclaredField("drawn");
        } else {
            fo = passe.getDeclaredField("sources");
            pr = passe.getDeclaredField("own");
            h = fo.getType().getDeclaredField("held");
            d = fo.getType().getDeclaredField("drawn");
            fo.setAccessible(true);
            pr.setAccessible(true);
        }
        for (Field f : new Field[] {h, d, ds, t}) {
            f.setAccessible(true);
        }
        Field w = t.getType().getDeclaredField("waiting");
        Field wn = t.getType().getDeclaredField("waitingCount");
        Field c = ds.getType().getDeclaredField("count");
        Field sf = ds.getType().getDeclaredField("slotFirst");
        Field sd = ds.getType().getDeclaredField("slotDraws");
        for (Field f : new Field[] {w, wn, c, sf, sd}) {
            f.setAccessible(true);
        }
        campoEsperando = w;
        campoEsperandoN = wn;
        campoConta = c;
        campoSlotFirst = sf;
        campoSlotDraws = sd;
        campoHeld = h;
        campoDrawn = d;
        campoTexturas = t;
        campoFontes = fo;
        campoProprios = pr;
        campoDraws = ds;
    }

    static boolean[] longe(long[] esperando, int esperandoN, int[] primeiro, int[] quantos, int n) {
        boolean[] r = new boolean[n];
        for (int k = Math.min(4, esperandoN); k < esperandoN; k++) {
            int s = (int) esperando[k];
            if (s < 0 || s >= primeiro.length) {
                continue;
            }
            for (int d = primeiro[s]; d < primeiro[s] + quantos[s] && d < n; d++) {
                if (d >= 0) {
                    r[d] = true;
                }
            }
        }
        return r;
    }

    static String linhaR1b(String z, String causa, long msChegada, long msReset, String motivo, String peca, int descartados, String[] doCompositor) {
        return "z=" + z + "|causa=" + causa + "|ms_chegada=" + msChegada + "|ms_reset=" + msReset + "|motivo=" + motivo + "|peca=" + peca
                + "|descartados=" + descartados + "|compositor=" + doCompositor[0] + "|item=" + doCompositor[1] + "|instancia=" + doCompositor[2];
    }

    static String causaDoR1(long agora, long chegada, long reset) {
        boolean chegando = chegada >= 0L && agora - chegada <= CHEGADA_MS;
        boolean depoisDoReset = reset >= 0L && agora - reset <= DEPOIS_DO_RESET_MS;
        return chegando && depoisDoReset ? AMBOS : chegando ? CHEGADA : depoisDoReset ? RESET : OUTRO;
    }

    static boolean voltou(long ultimoVisto, long agora) {
        return agora - ultimoVisto > SUMIU_MS;
    }

    static long chegou(Object dono, long agora) {
        long[] c = CHEGADAS.get(dono);
        if (c == null || voltou(c[1], agora)) {
            c = new long[] {agora, agora};
            CHEGADAS.put(dono, c);
        } else {
            c[1] = agora;
        }
        return c[0];
    }

    static float erroDaTinta(float registro, float registroNaCaptura, float tintaNaCaptura, float tintaAgora) {
        if (tintaNaCaptura <= GoreConserto3D.TINTA_MINIMA) {
            return 0.0f;
        }
        return Math.abs(registro - registroNaCaptura * tintaAgora / tintaNaCaptura);
    }

    static void medirTinta(Object dono, int de, int ate, Object[] presas, Texture[] texturas, boolean[] longe, float[] valores, float[] tintas,
                           ModelInstance[] instancias, long agora) {
        if (valores == null || tintas == null || instancias == null) {
            return;
        }
        boolean mudou = false;
        int desencontros = 0;
        float pior = 0.0f;
        String peca = "-";
        for (int d = de; d < ate; d++) {
            ModelInstance inst = d < instancias.length ? instancias[d] : null;
            int o = d * GoreConserto3D.POR_DESENHO;
            int v = d * GoreCamada3D.VALORES_POR_DESENHO + GoreConserto3D.MATERIAL;
            if (inst == null || longe[d] || o + 5 >= tintas.length || v + 2 >= valores.length || tintas[o + 3] < 0.0f
                    || descarte(presas[d], texturas[d]) != null) {
                continue;
            }
            mudou |= GoreConserto3D.mudou(tintas, o, inst.tintR, inst.tintG, inst.tintB);
            float[] agoraNaInstancia = {inst.tintR, inst.tintG, inst.tintB};
            float erro = 0.0f;
            for (int c = 0; c < 3; c++) {
                erro = Math.max(erro, erroDaTinta(valores[v + c], tintas[o + c], tintas[o + 3 + c], agoraNaInstancia[c]));
            }
            if (erro > R9_TOLERANCIA) {
                desencontros++;
                if (erro > pior) {
                    pior = erro;
                    peca = inst.model == null ? "-" : limpo(inst.model.name);
                }
            }
        }
        int corrigidos = GoreConserto3D.corrigidosDe(dono);
        synchronized (JANELAS) {
            Janela j = janela(dono, agora);
            j.r9Quadros++;
            r9Quadros++;
            if (mudou) {
                j.r9Mudou++;
                r9Mudou++;
            }
            if (desencontros > 0) {
                j.r9Desencontros++;
                j.r9Desenhos += desencontros;
                r9Desencontros++;
                r9Desenhos += desencontros;
            }
            j.r9Corrigidos += corrigidos;
            r9Corrigidos += corrigidos;
            if (pior > j.r9Pior) {
                j.r9Pior = pior;
                j.r9Peca = peca;
            }
            r9Pior = Math.max(r9Pior, pior);
        }
    }

    private static void refletirCompositor(Class<?> foto) throws ReflectiveOperationException {
        Field d = foto.getDeclaredField("data");
        Field n = ModelInstanceTextureCreator.class.getDeclaredField("texturesNotReady");
        Field p = ModelInstanceTextureCreator.class.getDeclaredField("chrData");
        Field i = p.getType().getDeclaredField("modelInstance");
        for (Field f : new Field[] {d, n, p, i}) {
            f.setAccessible(true);
        }
        campoInstanciaDoPersonagem = i;
        campoDoPersonagem = p;
        campoNaoProntas = n;
        campoDados = d;
    }

    static String[] compositor(Object desenhos, int d, int[] primeiros, int[] quantos, ModelInstance[] instancias) {
        String[] r = {"sem_vaga", "-", "-"};
        try {
            Object[] vagas = GoreConserto3D.vagasDe(desenhos);
            int n = vagas == null ? 0 : Math.min(GoreConserto3D.vagasN(desenhos), Math.min(vagas.length, Math.min(primeiros.length, quantos.length)));
            for (int s = 0; s < n; s++) {
                if (d < primeiros[s] || d >= primeiros[s] + quantos[s] || vagas[s] == null) {
                    continue;
                }
                Object vaga = vagas[s];
                if (!vaga.getClass().getName().endsWith("CharacterTextures$Snapshot")) {
                    r[0] = "outra_vaga";
                    return r;
                }
                if (campoDados == null) {
                    refletirCompositor(vaga.getClass());
                }
                ModelSlotRenderData dados = (ModelSlotRenderData) campoDados.get(vaga);
                ModelInstanceTextureCreator criador = dados == null ? null : dados.textureCreator;
                if (criador == null) {
                    r[0] = "nao";
                    return r;
                }
                r[0] = criador.isRendered() ? "pronto" : "sim";
                java.util.List<?> naoProntas = (java.util.List<?>) campoNaoProntas.get(criador);
                if (naoProntas != null && !naoProntas.isEmpty() && naoProntas.get(0) instanceof Texture t) {
                    r[1] = limpo(t.getName());
                }
                Object doPersonagem = campoDoPersonagem.get(criador);
                Object instancia = doPersonagem == null ? null : campoInstanciaDoPersonagem.get(doPersonagem);
                ModelInstance desenhada = instancias == null || primeiros[s] >= instancias.length ? null : instancias[primeiros[s]];
                r[2] = instancia == null ? "sem" : instancia == desenhada ? "igual" : "outra";
                return r;
            }
        } catch (Throwable erro) {
            r[0] = "falha";
        }
        return r;
    }

    public static void preparado(Object passe, Object cena) {
        if (!GoreChave.ligado() || !GoreRegistro.ligado() || passe == null || GameServer.server) {
            return;
        }
        try {
            if (campoDraws == null) {
                refletirPasse(passe.getClass());
            }
            Object desenhos = campoDraws.get(passe);
            Object proprios = campoProprios == null ? desenhos : campoProprios.get(passe);
            Object[] donos = desenhos == null || proprios == null ? null : GoreCamada3D.donosDe(proprios);
            if (donos == null) {
                return;
            }
            Object fontes = campoFontes == null ? passe : campoFontes.get(passe);
            Object[] presas = (Object[]) campoHeld.get(fontes);
            Texture[] texturas = (Texture[]) campoDrawn.get(fontes);
            ModelInstance[] instancias = GoreCamada3D.instanciasDe(proprios);
            int n = Math.min(campoConta.getInt(desenhos), Math.min(donos.length, Math.min(presas.length, texturas.length)));
            Object comp = campoTexturas.get(passe);
            int[] primeiros = (int[]) campoSlotFirst.get(desenhos);
            int[] quantos = (int[]) campoSlotDraws.get(desenhos);
            boolean[] longe = longe((long[]) campoEsperando.get(comp), campoEsperandoN.getInt(comp), primeiros, quantos, n);
            float[] valores = GoreCamada3D.valoresDe(desenhos);
            float[] tintas = GoreConserto3D.tintasDe(proprios);
            long agora = System.currentTimeMillis();
            int i = 0;
            while (i < n) {
                Object dono = donos[i];
                int fim = i;
                while (fim < n && donos[fim] == dono) {
                    fim++;
                }
                long chegada = dono instanceof IsoZombie ? chegou(dono, agora) : -1L;
                if (dono instanceof IsoDeadBody c && GoreCadaver3D.medindo(c)) {
                    int fora = 0;
                    for (int d = i; d < fim; d++) {
                        if (!longe[d] && descarte(presas[d], texturas[d]) != null) {
                            fora++;
                        }
                    }
                    GoreCadaver3D.preparado(c, fora);
                }
                if ((dono instanceof IsoZombie || dono instanceof IsoDeadBody) && interessa(dono)) {
                    medirTinta(dono, i, fim, presas, texturas, longe, valores, tintas, instancias, agora);
                }
                if (dono instanceof IsoZombie && interessa(dono)) {
                    int descartados = 0;
                    boolean foiLonge = false;
                    String motivo = null;
                    String peca = null;
                    int primeiro = -1;
                    for (int d = i; d < fim; d++) {
                        if (longe[d]) {
                            foiLonge = true;
                            continue;
                        }
                        String m = descarte(presas[d], texturas[d]);
                        if (m != null) {
                            descartados++;
                            motivo = m;
                            primeiro = primeiro < 0 ? d : primeiro;
                            peca = instancias == null || d >= instancias.length || instancias[d] == null || instancias[d].model == null ? "-"
                                    : limpo(instancias[d].model.name);
                        }
                    }
                    Long reset = RESETS.isEmpty() ? null : RESETS.get(dono);
                    String causa = causaDoR1(agora, chegada, reset == null ? -1L : reset);
                    synchronized (JANELAS) {
                        Janela j = janela(dono, agora);
                        j.r1Quadros++;
                        r1Quadros++;
                        if (foiLonge) {
                            j.r1Longe++;
                            r1Longe++;
                        }
                        if (descartados > 0) {
                            j.r1SemCorpo++;
                            j.r1Descartados += descartados;
                            j.r1Motivo = motivo;
                            j.r1Peca = peca;
                            r1SemCorpo++;
                            r1Descartados += descartados;
                            switch (causa) {
                                case CHEGADA -> {
                                    j.r1Chegada++;
                                    r1Chegada++;
                                }
                                case RESET -> {
                                    j.r1Reset++;
                                    r1Reset++;
                                }
                                case AMBOS -> {
                                    j.r1Ambos++;
                                    r1Ambos++;
                                }
                                default -> {
                                    j.r1Outro++;
                                    r1Outro++;
                                }
                            }
                        }
                    }
                    if (descartados > 0 && r1bLinhas < R1B_MAXIMAS) {
                        r1bLinhas++;
                        String[] doCompositor = compositor(desenhos, primeiro, primeiros, quantos, instancias);
                        anotar("cli_r1b", linhaR1b(zDe(dono), causa, chegada < 0L ? -1L : agora - chegada, reset == null ? -1L : agora - reset, motivo, peca,
                                descartados, doCompositor));
                    }
                }
                i = Math.max(fim, i + 1);
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static Matrix4f deLinhas(float[] paletas, int osso, Matrix4f saida) {
        int o = osso * 12;
        return saida.set(paletas[o], paletas[o + 4], paletas[o + 8], 0.0f, paletas[o + 1], paletas[o + 5], paletas[o + 9], 0.0f, paletas[o + 2],
                paletas[o + 6], paletas[o + 10], 0.0f, paletas[o + 3], paletas[o + 7], paletas[o + 11], 1.0f);
    }

    static Matrix4f transposta(org.lwjgl.util.vector.Matrix4f b, Matrix4f saida) {
        return saida.set(b.m00, b.m10, b.m20, b.m30, b.m01, b.m11, b.m21, b.m31, b.m02, b.m12, b.m22, b.m32, b.m03, b.m13, b.m23, b.m33);
    }

    static Matrix4f ossoNoModelo(float[] paletas, int primeiro, int k, org.lwjgl.util.vector.Matrix4f deslocamento, Matrix4f saida) {
        Matrix4f pele = deLinhas(paletas, primeiro + k, new Matrix4f());
        Matrix4f b = transposta(deslocamento, new Matrix4f());
        return pele.mul(b.invert(), saida);
    }

    static boolean colapsado(Matrix4f m) {
        return new Vector3f(m.m00(), m.m01(), m.m02()).length() < ESCALA_MINIMA || new Vector3f(m.m10(), m.m11(), m.m12()).length() < ESCALA_MINIMA;
    }

    static float grausEntre(Matrix4f a, Matrix4f b) {
        Vector3f[] x = {new Vector3f(a.m00(), a.m01(), a.m02()), new Vector3f(a.m10(), a.m11(), a.m12()), new Vector3f(a.m20(), a.m21(), a.m22())};
        Vector3f[] y = {new Vector3f(b.m00(), b.m01(), b.m02()), new Vector3f(b.m10(), b.m11(), b.m12()), new Vector3f(b.m20(), b.m21(), b.m22())};
        float traco = 0.0f;
        for (int i = 0; i < 3; i++) {
            if (x[i].length() < ESCALA_MINIMA || y[i].length() < ESCALA_MINIMA) {
                return 0.0f;
            }
            traco += x[i].normalize().dot(y[i].normalize());
        }
        double c = Math.max(-1.0, Math.min(1.0, (traco - 1.0) / 2.0));
        return (float) Math.toDegrees(Math.acos(c));
    }

    static float cmEntre(Matrix4f a, Matrix4f b) {
        float dx = a.m30() - b.m30();
        float dy = a.m31() - b.m31();
        float dz = a.m32() - b.m32();
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * CM_POR_UNIDADE;
    }

    static Matrix4f relativoCanonico(ModelInstance inst) {
        Matrix4f rel = new Matrix4f();
        ModelInstance pai = inst.parent;
        ModelAttachment noPai = pai == null ? null : pai.getAttachmentById(inst.attachmentNameParent);
        if (noPai == null && pai != null && inst.parentBoneName != null) {
            noPai = pai.getAttachmentById(inst.parentBoneName);
        }
        if (noPai != null) {
            rel.mul(ModelInstanceRenderData.makeAttachmentTransform(noPai, new Matrix4f()));
        }
        ModelAttachment proprio = inst.getAttachmentById(inst.attachmentNameSelf);
        if (proprio == null && inst.parentBoneName != null) {
            proprio = inst.getAttachmentById(inst.parentBoneName);
        }
        if (proprio != null) {
            Matrix4f a = ModelInstanceRenderData.makeAttachmentTransform(proprio, new Matrix4f());
            if (ModelInstanceRenderData.invertAttachmentSelfTransform) {
                a.invert();
            }
            rel.mul(a);
        }
        ModelInstanceRenderData.postMultiplyMeshTransform(rel, inst.model.mesh);
        if (inst.scale != 1.0f) {
            rel.scale(inst.scale);
        }
        return rel;
    }

    static String ossoPai(ModelInstance inst) {
        ModelInstance pai = inst.parent;
        ModelAttachment noPai = pai == null ? null : pai.getAttachmentById(inst.attachmentNameParent);
        if (noPai == null && pai != null && inst.parentBoneName != null) {
            noPai = pai.getAttachmentById(inst.parentBoneName);
        }
        return noPai != null ? noPai.getBone() : inst.parentBoneName;
    }

    static String[] itemDoEstatico(Object dono, ModelInstance inst) {
        ItemVisual visual = inst.getItemVisual();
        if (visual != null) {
            String local = GoreCorte.local(visual);
            String tipo = visual.getItemType();
            boolean chapeu = local != null && GoreCabeca.NO_TOPO.contains(local);
            return new String[] {limpo(tipo), chapeu ? "chapeu" : limpo(local)};
        }
        AttachedItems presos = dono instanceof IsoGameCharacter p ? p.getAttachedItems() : dono instanceof IsoDeadBody c ? c.getAttachedItems() : null;
        String anexo = inst.attachmentNameParent;
        for (int i = 0; presos != null && anexo != null && i < presos.size(); i++) {
            AttachedItem a = presos.get(i);
            var local = presos.getGroup() == null ? null : presos.getGroup().getLocation(a.getLocation());
            if (local != null && anexo.equals(local.getAttachmentName())) {
                return new String[] {limpo(a.getItem() == null ? null : a.getItem().getFullType()), limpo(a.getLocation())};
            }
        }
        return new String[] {limpo(inst.model == null ? null : inst.model.name), limpo(anexo)};
    }

    static int corpoDoDono(ModelMesh[] malha, int[] paleta, int de, int ate) {
        for (int d = de; d < ate; d++) {
            if (paleta[d] >= 0 && malha[d] != null && malha[d].skinningData != null && malha[d].skinningData.boneIndices != null
                    && malha[d].skinningData.boneIndices.containsKey(RAIZ)) {
                return d;
            }
        }
        return -1;
    }

    static float[] erroDoEstatico(float[] valores, float[] paletas, int corpo, int paletaDoCorpo, SkinningData pele, int estatico, ModelInstance inst,
                                  int valoresPorDesenho) {
        String osso = ossoPai(inst);
        Integer k = osso == null || pele.boneIndices == null ? null : pele.boneIndices.get(osso);
        if (k == null || k >= pele.boneOffset.size() || pele.boneOffset.get(k) == null) {
            return null;
        }
        Matrix4f noModelo = ossoNoModelo(paletas, paletaDoCorpo, k, pele.boneOffset.get(k), new Matrix4f());
        if (colapsado(noModelo)) {
            return new float[] {-1.0f, -1.0f};
        }
        Matrix4f lugar = new Matrix4f().set(valores, corpo * valoresPorDesenho);
        Matrix4f esperado = lugar.mul(noModelo, new Matrix4f()).mul(relativoCanonico(inst));
        Matrix4f desenhado = new Matrix4f().set(valores, estatico * valoresPorDesenho);
        return new float[] {cmEntre(esperado, desenhado), grausEntre(esperado, desenhado)};
    }

    static void medirEstaticos(Object dono, Janela j, float[] valores, ModelMesh[] malha, ModelInstance[] instancia, int[] paleta, float[] paletas,
                               int de, int ate, boolean lod, int valoresPorDesenho) {
        int corpo = corpoDoDono(malha, paleta, de, ate);
        if (corpo < 0) {
            return;
        }
        SkinningData pele = malha[corpo].skinningData;
        for (int d = de; d < ate; d++) {
            ModelInstance inst = instancia[d];
            if (paleta[d] >= 0 || inst == null || inst.model == null || !inst.model.isStatic || inst.parent == null) {
                continue;
            }
            String[] item = itemDoEstatico(dono, inst);
            String chave = item[0] + "|" + item[1] + "|" + limpo(ossoPai(inst));
            float[] v = j.r2.computeIfAbsent(chave, c -> new float[5]);
            v[0]++;
            r2Quadros++;
            if (lod) {
                v[3]++;
                r2Lod++;
                continue;
            }
            float[] erro = erroDoEstatico(valores, paletas, corpo, paleta[corpo], pele, d, inst, valoresPorDesenho);
            if (erro == null) {
                continue;
            }
            if (erro[0] < 0.0f) {
                v[4]++;
                r2Colapsados++;
                continue;
            }
            v[1] = Math.max(v[1], erro[0]);
            v[2] = Math.max(v[2], erro[1]);
            r2MaiorCm = Math.max(r2MaiorCm, erro[0]);
            r2MaiorGraus = Math.max(r2MaiorGraus, erro[1]);
            if (erro[0] > R2_CM || erro[1] > R2_GRAUS) {
                r2Fora++;
            }
        }
    }

    static int chapeusNoDesenho(ModelSlotRenderData dados, String[] item) {
        if (dados == null || dados.modelData == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < dados.modelData.size(); i++) {
            ModelInstanceRenderData m = dados.modelData.get(i);
            ItemVisual v = m == null || m.modelInstance == null ? null : m.modelInstance.getItemVisual();
            String local = v == null ? null : GoreCorte.local(v);
            if (local != null && GoreCabeca.NO_TOPO.contains(local)) {
                n++;
                item[1] = limpo(v.getItemType());
            }
        }
        return n;
    }

    static boolean velho(String pose, Object dados, Object guardado) {
        return "SNAPSHOT".equals(pose) && guardado != null && guardado != dados;
    }

    private static Object guardadoDaTaxa(Object pose, IsoGameCharacter personagem) {
        try {
            Method m = guardadoDaTaxa;
            if (m == null) {
                Class<?> taxa = Class.forName("viewpoint.models.CharacterRate", false, pose.getClass().getClassLoader());
                m = taxa.getDeclaredMethod("kept", IsoGameCharacter.class);
                m.setAccessible(true);
                guardadoDaTaxa = m;
            }
            return m.invoke(null, personagem);
        } catch (Throwable erro) {
            return null;
        }
    }

    static float[][] ossosNoMundo(float[] valores, float[] paletas, ModelMesh[] malha, int[] paleta, int de, int ate, float cx, float cy, float cz,
                                  int valoresPorDesenho, float[] raizGiro) {
        int corpo = corpoDoDono(malha, paleta, de, ate);
        if (corpo < 0) {
            return null;
        }
        SkinningData pele = malha[corpo].skinningData;
        int n = pele.boneOffset.size();
        Matrix4f lugar = new Matrix4f().set(valores, corpo * valoresPorDesenho);
        float[][] saida = new float[n][];
        Integer raiz = pele.boneIndices.get(RAIZ);
        Matrix4f noModelo = new Matrix4f();
        Matrix4f noMundo = new Matrix4f();
        for (int k = 0; k < n; k++) {
            if (pele.boneOffset.get(k) == null) {
                continue;
            }
            ossoNoModelo(paletas, paleta[corpo], k, pele.boneOffset.get(k), noModelo);
            if (colapsado(noModelo)) {
                continue;
            }
            lugar.mul(noModelo, noMundo);
            saida[k] = new float[] {noMundo.m30() - cx, noMundo.m31() + cz * 2.4494896f, noMundo.m32() - cy};
            if (raiz != null && raiz == k && raizGiro != null) {
                raizGiro[0] = noMundo.m00();
                raizGiro[1] = noMundo.m01();
                raizGiro[2] = noMundo.m02();
                raizGiro[3] = noMundo.m10();
                raizGiro[4] = noMundo.m11();
                raizGiro[5] = noMundo.m12();
                raizGiro[6] = noMundo.m20();
                raizGiro[7] = noMundo.m21();
                raizGiro[8] = noMundo.m22();
            }
        }
        return saida;
    }

    static float[] saltoDoCadaver(float[][] antes, float[] giroAntes, float[][] depois, float[] giroDepois, int raiz, String[] pior) {
        float maior = 0.0f;
        int medidos = 0;
        float raizCm = -1.0f;
        for (int k = 0; k < Math.min(antes.length, depois.length); k++) {
            if (antes[k] == null || depois[k] == null) {
                continue;
            }
            float dx = antes[k][0] - depois[k][0];
            float dy = antes[k][1] - depois[k][1];
            float dz = antes[k][2] - depois[k][2];
            float cm = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * CM_POR_UNIDADE;
            medidos++;
            if (k == raiz) {
                raizCm = cm;
            }
            if (cm > maior) {
                maior = cm;
                pior[0] = Integer.toString(k);
            }
        }
        Matrix4f a = new Matrix4f().set3x3(new org.joml.Matrix3f(giroAntes[0], giroAntes[1], giroAntes[2], giroAntes[3], giroAntes[4], giroAntes[5],
                giroAntes[6], giroAntes[7], giroAntes[8]));
        Matrix4f b = new Matrix4f().set3x3(new org.joml.Matrix3f(giroDepois[0], giroDepois[1], giroDepois[2], giroDepois[3], giroDepois[4], giroDepois[5],
                giroDepois[6], giroDepois[7], giroDepois[8]));
        return new float[] {maior, medidos, raizCm, grausEntre(a, b)};
    }

    static void guardarUltima(IsoZombie z, float[][] ossos, float[] giro) {
        if (ossos == null) {
            return;
        }
        ULTIMAS.put((int) z.getOnlineID(), new Object[] {System.currentTimeMillis(), ossos, giro});
    }

    static void medirSalto(Object dono, String tipo, float[][] depois, float[] giroDepois, SkinningData pele, int z) {
        Object[] ultima = ULTIMAS.get(z);
        long agora = System.currentTimeMillis();
        if (ultima == null || agora - (Long) ultima[0] > ULTIMA_VALE_MS) {
            r5SemUltima++;
            anotar("cli_r5_cadaver", "z=" + z + "|tipo=" + tipo + "|resultado=sem_ultima");
            return;
        }
        String[] pior = {"-"};
        Integer raiz = pele == null || pele.boneIndices == null ? null : pele.boneIndices.get(RAIZ);
        float[] s = saltoDoCadaver((float[][]) ultima[1], (float[]) ultima[2], depois, giroDepois, raiz == null ? -1 : raiz, pior);
        r5Medidos++;
        r5MaiorCm = Math.max(r5MaiorCm, s[0]);
        r5MaiorGraus = Math.max(r5MaiorGraus, s[3]);
        if (s[0] >= R5_CM || s[3] >= R5_GRAUS) {
            r5Acima++;
        }
        String nome = pior[0];
        if (pele != null && pele.boneIndices != null && !"-".equals(pior[0])) {
            int k = Integer.parseInt(pior[0]);
            for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
                if (e.getValue() == k) {
                    nome = e.getKey();
                }
            }
        }
        anotar("cli_r5_cadaver", "z=" + z + "|tipo=" + tipo + "|ossos=" + (int) s[1] + "|cm_max=" + num(s[0]) + "|osso_pior=" + limpo(nome)
                + "|raiz_cm=" + num(s[2]) + "|giro_graus=" + num(s[3]) + "|ms=" + (agora - (Long) ultima[0]) + "|resultado="
                + (s[0] < R5_CM && s[3] < R5_GRAUS ? "ok" : "salto"));
    }

    public static void carta(Object corpo, float parte) {
        if (!GoreChave.ligado() || !GoreRegistro.ligado() || !(corpo instanceof IsoDeadBody c) || parte >= 1.0f || GoreCorte.ehParte(c)) {
            return;
        }
        if (CADAVERES_MEDIDOS.add(c)) {
            r5Cartas++;
            anotar("cli_r5_cadaver", "z=" + c.getCharacterOnlineID() + "|tipo=carta|ossos=0|resultado=nao_medido");
        }
    }

    static void capturado(Object dados, Object dono, Object pose, float[] valores, ModelMesh[] malha, ModelInstance[] instancia, int[] paleta,
                          float[] paletas, int de, int ate, float cx, float cy, float cz, int valoresPorDesenho) {
        if (!GoreChave.ligado() || !GoreRegistro.ligado() || GameServer.server || ate <= de || valores == null || paletas == null) {
            return;
        }
        try {
            long agora = System.currentTimeMillis();
            if (dono instanceof IsoZombie z) {
                String nomeDaPose = pose instanceof Enum<?> e ? e.name() : "-";
                if (z.isDead() || z.getHealth() <= 0.0f || z.isOnDeathDone() || morrendo(z.getOnlineID(), agora)) {
                    float[] giro = new float[9];
                    guardarUltima(z, ossosNoMundo(valores, paletas, malha, paleta, de, ate, cx, cy, cz, valoresPorDesenho, giro), giro);
                }
                if (!interessa(z)) {
                    return;
                }
                boolean lod = "LAST".equals(nomeDaPose);
                synchronized (JANELAS) {
                    Janela j = janela(z, agora);
                    j.r10Quadros++;
                    r10Quadros++;
                    if (z.getCurrentSquare() == null) {
                        j.r10SemCasa++;
                        r10SemCasa++;
                    }
                    j.r4Quadros++;
                    r4Quadros++;
                    if (lod) {
                        j.r4Lod++;
                        r4Lod++;
                    } else if (velho(nomeDaPose, dados, guardadoDaTaxa(pose, z))) {
                        j.r4Velhos++;
                        r4Velhos++;
                    }
                    medirEstaticos(z, j, valores, malha, instancia, paleta, paletas, de, ate, lod, valoresPorDesenho);
                    String[] item = {Integer.toString(GoreChapeu.itemDoChapeu(z.getOnlineID())), "-"};
                    int modelo = dados instanceof ModelSlotRenderData d ? chapeusNoDesenho(d, item) : 0;
                    int ar = GoreChapeu.noAr(z.getOnlineID());
                    int chao = GoreChapeu.noChao(z.getOnlineID());
                    int total = modelo + ar + chao;
                    if (total > 0 || GoreChapeu.teveChapeu(z.getOnlineID())) {
                        j.r3Quadros++;
                        r3Quadros++;
                        if (total > j.r3Max) {
                            j.r3Max = total;
                            j.r3Modelo = modelo;
                            j.r3Ar = ar;
                            j.r3Chao = chao;
                        }
                        if (!"-".equals(item[1])) {
                            j.r3Tipo = item[1];
                        }
                        String tipoDoEvento = GoreChapeu.tipoDoChapeu(z.getOnlineID());
                        if (tipoDoEvento != null) {
                            j.r3Tipo = limpo(tipoDoEvento);
                        }
                        j.r3Item = item[0];
                        r3Maior = Math.max(r3Maior, total);
                        if (total > 1) {
                            r3AcimaDeUm++;
                        }
                    }
                }
                return;
            }
            if (dono instanceof IsoDeadBody c) {
                if (medeR5(GoreCorte.ehParte(c), GoreCadaver3D.jaRegistrado(c)) && CADAVERES_MEDIDOS.add(c)
                        && !ZUMBIS_MEDIDOS.contains((int) c.getCharacterOnlineID())) {
                    float[] giro = new float[9];
                    float[][] ossos = ossosNoMundo(valores, paletas, malha, paleta, de, ate, cx, cy, cz, valoresPorDesenho, giro);
                    int corpo = corpoDoDono(malha, paleta, de, ate);
                    if (ossos != null && corpo >= 0) {
                        ZUMBIS_MEDIDOS.add((int) c.getCharacterOnlineID());
                        medirSalto(c, "cadaver3d", ossos, giro, malha[corpo].skinningData, c.getCharacterOnlineID());
                    }
                }
                if (!interessa(c)) {
                    return;
                }
                synchronized (JANELAS) {
                    Janela j = janela(c, agora);
                    j.r10Quadros++;
                    r10Quadros++;
                    if (c.getSquare() == null) {
                        j.r10SemCasa++;
                        r10SemCasa++;
                    }
                    medirEstaticos(c, j, valores, malha, instancia, paleta, paletas, de, ate, false, valoresPorDesenho);
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static boolean medeR5(boolean peca, boolean morteNo3D) {
        return !peca && morteNo3D;
    }

    static void morreu(IsoZombie zumbi) {
        if (zumbi != null && !GameServer.server) {
            MORRENDO.put((int) zumbi.getOnlineID(), System.currentTimeMillis());
        }
    }

    static boolean morrendo(int z, long agora) {
        Long desde = MORRENDO.isEmpty() ? null : MORRENDO.get(z);
        if (desde != null && agora - desde > MORRENDO_MS) {
            MORRENDO.remove(z);
            return false;
        }
        return desde != null;
    }

    static void esquecer(IsoZombie zumbi) {
        MORRENDO.remove((int) zumbi.getOnlineID());
        JANELAS.remove(zumbi);
        ZUMBIS_MEDIDOS.remove((int) zumbi.getOnlineID());
        ULTIMAS.remove((int) zumbi.getOnlineID());
        CHEGADAS.remove(zumbi);
        RESETS.remove(zumbi);
    }

    public static void reset(Object personagem) {
        if (!GoreChave.ligado() || !(personagem instanceof IsoZombie z)) {
            return;
        }
        try {
            String evento = GoreVisual.eventoDoReset();
            r6Resets++;
            R6_POR_EVENTO.merge(evento.contains(",") ? "varios" : evento, 1L, Long::sum);
            if (GoreRegistro.ligado()) {
                RESETS.put(z, System.currentTimeMillis());
                anotar(GameServer.server ? "srv_r6_reset" : "cli_r6_reset", "z=" + z.getOnlineID() + "|evento=" + evento + "|chamador=" + chamador());
                if (!GameServer.server) {
                    GoreCadaver.medirDesenho(z, evento);
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static long ultimoReset(Object personagem) {
        Long quando = personagem == null ? null : RESETS.get(personagem);
        return quando == null ? -1L : quando;
    }

    static long desdeReset(Object personagem) {
        long quando = ultimoReset(personagem);
        return quando < 0L ? -1L : System.currentTimeMillis() - quando;
    }

    static void resetLeve(Object personagem, String evento) {
        if (!GoreChave.ligado() || !(personagem instanceof IsoZombie z)) {
            return;
        }
        try {
            R6_POR_EVENTO.merge(evento, 1L, Long::sum);
            if (GoreRegistro.ligado()) {
                RESETS.put(z, System.currentTimeMillis());
                anotar(GameServer.server ? "srv_r6_reset" : "cli_r6_reset", "z=" + z.getOnlineID() + "|evento=" + evento + "|chamador=" + chamador());
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static String chamador() {
        return StackWalker.getInstance().walk(s -> s.filter(f -> {
            String c = f.getClassName();
            return !c.endsWith(".GoreReguas") && !c.endsWith(".IsoGameCharacter") && !c.endsWith(".IsoZombie") && !c.endsWith(".GoreVisual");
        }).findFirst().map(f -> {
            String c = f.getClassName();
            return c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber();
        }).orElse("-"));
    }
}
