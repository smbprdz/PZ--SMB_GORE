package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class GoreConserto3D {
    static final String PROPRIEDADE = "smbgore.consertoDoViewpoint";
    static final int MATERIAL = 16;
    static final int POR_DESENHO = 6;
    static final float TINTA_MINIMA = 1.0e-4f;
    static final float TINTA_IGUAL = 1.0e-4f;
    static final String ADIANTADO = "adiantado";
    static final String DO_VIEWPOINT = "viewpoint";
    static final String FORA_DA_LISTA = "fora_da_lista";
    static final String SEM_POSE = "sem_pose";
    static final String MODELO_NAO_PRONTO = "modelo_nao_pronto";
    static final String TEXTURA_NAO_PRONTA = "textura_nao_pronta";
    static final String SEM_QUADRO = "sem_quadro";
    static final String DESLIGADO = "desligado";
    static final String EM_CAMADAS = "viewpoint_em_camadas";
    private static final Map<Object, float[]> TINTAS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Map<Object, int[]> CORRIGIDOS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Set<Object> POSES = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Set<Object> TEXTURAS = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static volatile boolean chave = ligadaPelaPropriedade(System.getProperty(PROPRIEDADE));
    private static volatile int versao;
    private static volatile String lida = "-";
    private static volatile String recusa = "";
    private static volatile Object quadro;
    private static volatile Field conhecidos;
    private static volatile Field listados;
    private static volatile Method escolher;
    private static volatile Method parte;
    private static volatile Field poseDaEntrada;
    private static volatile Field distanciaDaEntrada;
    private static volatile Field texturasDaPose;
    private static volatile Field bytesDaPose;
    private static volatile Method avancar;
    private static volatile Method desenhavelDaPose;
    private static volatile Method segurar;
    private static volatile Method feita;
    private static volatile Method compor;
    private static volatile Field cenaDoQuadro;
    private static volatile Field modelosDaCena;
    private static volatile Method olhar;
    private static volatile Field vagas;
    private static volatile Field vagasN;
    private static volatile long tintasMudaram;
    private static volatile long tintasCorrigidas;
    private static volatile long canaisSemFator;
    private static volatile long adiantados;
    private static volatile long cadaveresEmCamadas;
    private static volatile long composicoesForcadas;
    private static volatile long olharesRefeitos;
    private static volatile long escolhasRefeitas;
    private static volatile long bytesRefeitos;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GoreConserto3D() {
    }

    static String contagem() {
        return "viewpoint_conserto=" + estado() + " viewpoint_versao=" + lida + " viewpoint_tintas_mudaram=" + tintasMudaram
                + " viewpoint_tintas_corrigidas=" + tintasCorrigidas + " viewpoint_canais_sem_fator=" + canaisSemFator
                + " viewpoint_cadaveres_adiantados=" + adiantados + " viewpoint_cadaveres_em_camadas=" + cadaveresEmCamadas
                + " viewpoint_composicoes_forcadas=" + composicoesForcadas
                + " viewpoint_olhares_refeitos=" + olharesRefeitos + " viewpoint_escolhas_refeitas=" + escolhasRefeitas
                + " viewpoint_bytes_refeitos=" + bytesRefeitos + " viewpoint_falhas=" + falhas
                + (recusa.isEmpty() ? "" : " viewpoint_recusa=" + recusa) + (ultimaFalha.isEmpty() ? "" : " viewpoint_ultima_falha=" + ultimaFalha);
    }

    static String estado() {
        if (!chave) {
            return "desligado";
        }
        return versao == 1 ? "ligado" : versao < 0 ? "recusado" : "nao_conferido";
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName();
    }

    static boolean ligadaPelaPropriedade(String valor) {
        return valor == null || !"false".equalsIgnoreCase(valor.trim());
    }

    static boolean versaoConferida() {
        int v = versao;
        if (v != 0) {
            return v == 1;
        }
        String texto = GoreViewpointConferido.versaoParaORegistro();
        lida = texto.replace(' ', '_');
        String diferente;
        try {
            Class.forName(GoreViewpointConferido.CLASSE_DA_VERSAO);
            diferente = GoreViewpointConferido.diferente();
        } catch (Throwable erro) {
            diferente = "classe " + GoreViewpointConferido.CLASSE_DA_VERSAO + " ausente";
        }
        if (diferente == null) {
            versao = 1;
            System.out.println("[SMB GORE] conserto do Viewpoint conferido por conteudo: Viewpoint " + texto + " (versao so para o registro), "
                    + GoreViewpointConferido.CLASSES.size() + " classes iguais as conferidas (tinta do registro e cadaver no quadro em que nasce)");
            return true;
        }
        recusar("Viewpoint " + texto + " nao conferido: " + diferente);
        return false;
    }

    static void recusar(String porque) {
        if (versao != -1) {
            versao = -1;
            recusa = porque.replace(' ', '_');
            System.out.println("[SMB GORE] conserto do Viewpoint desligado: " + porque);
        }
        soltarTudo();
    }

    public static boolean ativo() {
        return chave && GoreChave.ligado() && !GameServer.server && versaoConferida();
    }

    static boolean chave(boolean ligar) {
        if (chave != ligar) {
            chave = ligar;
            System.out.println("[SMB GORE] conserto do Viewpoint " + (ligar ? "ligado" : "desligado") + " pela chave");
            if (!ligar) {
                soltarTudo();
            }
        }
        return ativo();
    }

    static void soltarTudo() {
        POSES.clear();
        TEXTURAS.clear();
        CORRIGIDOS.clear();
    }

    static float corrigido(float registro, float tintaNaCaptura, float tintaAgora) {
        return tintaNaCaptura > TINTA_MINIMA ? registro * tintaAgora / tintaNaCaptura : Float.NaN;
    }

    static boolean mudou(float[] tintas, int o, float r, float g, float b) {
        return tintas[o + 3] >= 0.0f && (Math.abs(tintas[o + 3] - r) > TINTA_IGUAL || Math.abs(tintas[o + 4] - g) > TINTA_IGUAL
                || Math.abs(tintas[o + 5] - b) > TINTA_IGUAL);
    }

    static float[] tintasDe(Object desenhos) {
        return desenhos == null ? null : TINTAS.get(desenhos);
    }

    static int corrigidosDe(Object dono) {
        int[] n = dono == null || CORRIGIDOS.isEmpty() ? null : CORRIGIDOS.get(dono);
        return n == null ? 0 : n[0];
    }

    static void capturou(Object desenhos, float[] valores, ModelInstance[] instancias, int de, int ate) {
        if (desenhos == null || valores == null || instancias == null || ate <= de || !(GoreRegistro.ligado() || ativo())) {
            return;
        }
        float[] t;
        synchronized (TINTAS) {
            t = TINTAS.get(desenhos);
            if (t == null || t.length < ate * POR_DESENHO) {
                t = t == null ? new float[Math.max(256, ate) * POR_DESENHO] : Arrays.copyOf(t, Math.max(t.length * 2, ate * POR_DESENHO));
                TINTAS.put(desenhos, t);
            }
        }
        for (int d = de; d < ate && d < instancias.length; d++) {
            int v = d * GoreCamada3D.VALORES_POR_DESENHO + MATERIAL;
            if (v + 2 >= valores.length) {
                return;
            }
            int o = d * POR_DESENHO;
            ModelInstance inst = instancias[d];
            t[o] = valores[v];
            t[o + 1] = valores[v + 1];
            t[o + 2] = valores[v + 2];
            t[o + 3] = inst == null ? -1.0f : inst.tintR;
            t[o + 4] = inst == null ? -1.0f : inst.tintG;
            t[o + 5] = inst == null ? -1.0f : inst.tintB;
        }
    }

    public static void texturasProntas(Object desenhos) {
        if (!CORRIGIDOS.isEmpty()) {
            CORRIGIDOS.clear();
        }
        if (desenhos == null || !ativo()) {
            return;
        }
        try {
            if (vagas == null) {
                refletirDesenhos(desenhos.getClass());
            }
            comporAdiantados(desenhos);
            corrigirTintas(desenhos);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    private static void refletirDesenhos(Class<?> tipo) throws ReflectiveOperationException {
        Field s = tipo.getDeclaredField("slots");
        Field n = tipo.getDeclaredField("slotCount");
        s.setAccessible(true);
        n.setAccessible(true);
        vagasN = n;
        vagas = s;
    }

    static Object[] vagasDe(Object desenhos) {
        try {
            if (vagas == null) {
                refletirDesenhos(desenhos.getClass());
            }
            return (Object[]) vagas.get(desenhos);
        } catch (Throwable erro) {
            return null;
        }
    }

    static int vagasN(Object desenhos) {
        try {
            if (vagasN == null) {
                refletirDesenhos(desenhos.getClass());
            }
            return vagasN.getInt(desenhos);
        } catch (Throwable erro) {
            return 0;
        }
    }

    static void comporAdiantados(Object desenhos) throws ReflectiveOperationException {
        if (TEXTURAS.isEmpty() || feita == null) {
            return;
        }
        Object[] lista = (Object[]) vagas.get(desenhos);
        int n = Math.min(vagasN.getInt(desenhos), lista.length);
        for (int s = 0; s < n; s++) {
            Object vaga = lista[s];
            if (vaga != null && TEXTURAS.contains(vaga) && !(Boolean) feita.invoke(vaga)) {
                compor.invoke(vaga);
                composicoesForcadas++;
            }
        }
    }

    static void corrigirTintas(Object desenhos) {
        Object capturados = GoreCamada3D.capturadosDe(desenhos);
        Object[] donos = GoreCamada3D.donosDe(capturados);
        float[] t = capturados == null ? null : TINTAS.get(capturados);
        float[] valores = GoreCamada3D.valoresDe(desenhos);
        ModelInstance[] instancias = GoreCamada3D.instanciasDe(capturados);
        if (donos == null || t == null || valores == null || instancias == null) {
            return;
        }
        int n = Math.min(GoreCamada3D.contaDe(desenhos), Math.min(donos.length, Math.min(instancias.length, t.length / POR_DESENHO)));
        n = Math.min(n, valores.length / GoreCamada3D.VALORES_POR_DESENHO);
        for (int d = 0; d < n; d++) {
            ModelInstance inst = instancias[d];
            int o = d * POR_DESENHO;
            if (donos[d] == null || inst == null || !mudou(t, o, inst.tintR, inst.tintG, inst.tintB)) {
                continue;
            }
            tintasMudaram++;
            int v = d * GoreCamada3D.VALORES_POR_DESENHO + MATERIAL;
            float[] agora = {inst.tintR, inst.tintG, inst.tintB};
            boolean mexeu = false;
            for (int c = 0; c < 3; c++) {
                float novo = corrigido(t[o + c], t[o + 3 + c], agora[c]);
                if (Float.isNaN(novo)) {
                    canaisSemFator++;
                    continue;
                }
                valores[v + c] = novo;
                mexeu = true;
            }
            if (mexeu) {
                tintasCorrigidas++;
                CORRIGIDOS.computeIfAbsent(donos[d], k -> new int[1])[0]++;
            }
        }
    }

    public static void comecou(Object quadroDoViewpoint) {
        quadro = quadroDoViewpoint;
        if (POSES.isEmpty() || feita == null) {
            return;
        }
        try {
            List<Object> lista;
            synchronized (POSES) {
                lista = new ArrayList<>(POSES);
            }
            for (Object pose : lista) {
                Object textura = pose == null ? null : texturasDaPose.get(pose);
                if (textura == null || (Boolean) feita.invoke(textura)) {
                    POSES.remove(pose);
                    if (textura != null) {
                        TEXTURAS.remove(textura);
                    }
                    if (pose != null) {
                        bytesDaPose.setLong(pose, 0L);
                        bytesRefeitos++;
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
            soltarTudo();
        }
    }

    public static boolean desenhavel(boolean doViewpoint, Object pose) {
        if (doViewpoint || POSES.isEmpty()) {
            return doViewpoint;
        }
        return POSES.contains(pose);
    }

    static boolean emCamadas(Object texturaDaPose) {
        return texturaDaPose == null;
    }

    private static void refletirCadaveres(Class<?> corpses) throws ReflectiveOperationException {
        ClassLoader dono = corpses.getClassLoader();
        Field k = corpses.getDeclaredField("known");
        Field l = corpses.getDeclaredField("listed");
        Method e = corpses.getDeclaredMethod("choose", float.class);
        Method p = corpses.getMethod("share", IsoDeadBody.class);
        Class<?> entrada = Class.forName(corpses.getName() + "$Corpse", false, dono);
        Field po = entrada.getDeclaredField("pose");
        Field di = entrada.getDeclaredField("distance");
        Class<?> tipoDaPose = po.getType();
        Field tx = tipoDaPose.getDeclaredField("textures");
        Field by = tipoDaPose.getDeclaredField("bytes");
        Method av = tipoDaPose.getDeclaredMethod("advance");
        Method de = tipoDaPose.getDeclaredMethod("drawable");
        Class<?> tipoDoQuadro = Class.forName("viewpoint.core.Frame", false, dono);
        Method ho = tipoDaPose.getDeclaredMethod("hold", tipoDoQuadro);
        Class<?> tipoDaTextura = tx.getType();
        Method fe = tipoDaTextura.getMethod("made");
        Method co = tipoDaTextura.getMethod("ready");
        Field ce = tipoDoQuadro.getField("scene");
        Field mo = ce.getType().getField("models");
        Method ol = mo.getType().getMethod("look", tipoDaTextura, float.class);
        for (java.lang.reflect.AccessibleObject a : new java.lang.reflect.AccessibleObject[] {k, l, e, po, di, tx, by, av, de, ho}) {
            a.setAccessible(true);
        }
        cenaDoQuadro = ce;
        modelosDaCena = mo;
        olhar = ol;
        compor = co;
        segurar = ho;
        desenhavelDaPose = de;
        avancar = av;
        bytesDaPose = by;
        texturasDaPose = tx;
        distanciaDaEntrada = di;
        poseDaEntrada = po;
        parte = p;
        escolher = e;
        listados = l;
        feita = fe;
        conhecidos = k;
    }

    static boolean texturasDoCadaverProntas(IsoDeadBody corpo) {
        ItemVisuals roupas = new ItemVisuals();
        corpo.getItemVisuals(roupas);
        return GoreProntidao.primeiraNaoPronta(GoreProntidao.doPersonagem(corpo.getHumanVisual(), roupas, corpo.isFemale())) == null;
    }

    public static void posesFeitas(Object classe) {
        List<IsoDeadBody> novos = GoreCadaver3D.novos();
        if (!(classe instanceof Class<?> corpses) || novos.isEmpty() && POSES.isEmpty()) {
            return;
        }
        try {
            if (conhecidos == null) {
                refletirCadaveres(corpses);
            }
        } catch (Throwable erro) {
            falhar(erro);
            recusar("o Viewpoint mudou os cadaveres: " + erro.getClass().getSimpleName());
            return;
        }
        try {
            boolean ligado = ativo();
            Object q = quadro;
            Object desenhos = ligado && q != null ? modelosDaCena.get(cenaDoQuadro.get(q)) : null;
            Map<?, ?> mapa = (Map<?, ?>) conhecidos.get(null);
            Set<Object> agora = Collections.newSetFromMap(new IdentityHashMap<>());
            boolean refazer = false;
            for (IsoDeadBody corpo : novos) {
                Object entrada = mapa.get(corpo);
                Object pose = entrada == null ? null : poseDaEntrada.get(entrada);
                String motivo;
                if (!ligado) {
                    motivo = DESLIGADO;
                } else if (entrada == null) {
                    motivo = FORA_DA_LISTA;
                } else if (pose == null) {
                    motivo = SEM_POSE;
                } else if (POSES.contains(pose)) {
                    motivo = ADIANTADO;
                } else if ((Boolean) desenhavelDaPose.invoke(pose)) {
                    motivo = DO_VIEWPOINT;
                } else if (!(Boolean) avancar.invoke(pose)) {
                    motivo = MODELO_NAO_PRONTO;
                } else if (emCamadas(texturasDaPose.get(pose))) {
                    motivo = EM_CAMADAS;
                    cadaveresEmCamadas++;
                } else if (!texturasDoCadaverProntas(corpo)) {
                    motivo = TEXTURA_NAO_PRONTA;
                } else if (desenhos == null) {
                    motivo = SEM_QUADRO;
                } else {
                    Object textura = texturasDaPose.get(pose);
                    olhar.invoke(desenhos, textura, distanciaDaEntrada.getFloat(entrada));
                    segurar.invoke(pose, q);
                    POSES.add(pose);
                    TEXTURAS.add(textura);
                    agora.add(pose);
                    adiantados++;
                    refazer = true;
                    motivo = ADIANTADO;
                }
                GoreCadaver3D.motivo(corpo, motivo);
            }
            if (ligado && desenhos != null && !POSES.isEmpty()) {
                for (Object entrada : new ArrayList<>((List<?>) listados.get(null))) {
                    Object pose = poseDaEntrada.get(entrada);
                    Object textura = pose == null ? null : texturasDaPose.get(pose);
                    if (pose != null && !agora.contains(pose) && POSES.contains(pose) && textura != null && !(Boolean) feita.invoke(textura)) {
                        olhar.invoke(desenhos, textura, distanciaDaEntrada.getFloat(entrada));
                        segurar.invoke(pose, q);
                        olharesRefeitos++;
                    }
                }
            }
            if (refazer) {
                escolher.invoke(null, 0.0f);
                escolhasRefeitas++;
            }
            for (IsoDeadBody corpo : novos) {
                GoreCadaver3D.parte(corpo, (Float) parte.invoke(null, corpo));
            }
        } catch (Throwable erro) {
            falhar(erro);
            soltarTudo();
        }
    }
}
