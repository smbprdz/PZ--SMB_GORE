package com.simbaproduz.gore.runtime;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import org.lwjgl.BufferUtils;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.IsoObject;
import zombie.iso.objects.IsoDeadBody;

public final class GorePreFratura {
    static final String CHAVE_DO_PEDACO = "SMBGORE_pedaco";
    static final String CHAVE_DAS_USADAS = "SMBGORE_celulas";
    static final int SITIOS_MAXIMOS = 16;
    static final int CELULAS_POR_PEDACO = 4;
    static final float VIZINHA_DO_PEDACO = 0.030f;
    static final int TEXELS = 3 + SITIOS_MAXIMOS;
    static final float OMBRO_ATE = 0.35f;
    static final float TRONCO_ALTO_DESDE = 0.45f;
    static final float SEM_PLANO = 1.0e6f;
    static final String INTEIRA = "*";
    static final String GRUPO = "/";
    static final int SEMENTES_POR_PEDACO = 3;
    static final Map<String, String[]> OSSOS = Map.of("cabeca", new String[] {"Bip01_Head"}, "ombroE", new String[] {"Bip01_L_Clavicle"},
            "ombroD", new String[] {"Bip01_R_Clavicle"}, "troncoAlto", new String[] {"Bip01_Spine1", "Bip01_Spine2"}, "troncoBaixo",
            new String[] {"Bip01_Spine", "Bip01_Pelvis"}, "coxaE", new String[] {"Bip01_L_Thigh"}, "coxaD", new String[] {"Bip01_R_Thigh"});
    static final Map<String, String> PARCIAL = Map.of("ombroE", "Bip01_L_UpperArm", "ombroD", "Bip01_R_UpperArm");
    private static final Map<IsoDeadBody, Object[]> LIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, Map<Pedaco, FloatBuffer>> FICHAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Pedaco, float[]> CENTROS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long escolhidas;
    private static volatile long semRegiao;
    private static volatile long semCelulaNaBoca;

    record Pedaco(String regiao, List<Integer> celulas, boolean feminino, int dentro) {
        Pedaco(String regiao, List<Integer> celulas, boolean feminino) {
            this(regiao, celulas, feminino, celulas.size());
        }

        boolean inteira() {
            return dentro < celulas.size();
        }
    }

    record Divisao(int[][] sementes, int[][] grupos) {
    }

    private GorePreFratura() {
    }

    static String contagem() {
        return "celulas_escolhidas=" + escolhidas + " celulas_sem_regiao=" + semRegiao + " cratera_sem_celula=" + semCelulaNaBoca;
    }

    static String sexo(boolean feminino) {
        return feminino ? "F" : "M";
    }

    static float[][] sitios(boolean feminino, String regiao) {
        return GorePreFraturaDados.SITIOS.get(sexo(feminino) + "." + regiao);
    }

    static float[] posicao(boolean feminino, String osso) {
        return GorePreFraturaDados.POSICOES.get(sexo(feminino) + "." + osso);
    }

    static String regiaoDoAcerto(String osso, float fracao) {
        if (osso == null) {
            return null;
        }
        return switch (osso) {
            case "Bip01_Head" -> "cabeca";
            case "Bip01_L_UpperArm" -> fracao < OMBRO_ATE ? "ombroE" : null;
            case "Bip01_R_UpperArm" -> fracao < OMBRO_ATE ? "ombroD" : null;
            case "Bip01_Spine" -> fracao < TRONCO_ALTO_DESDE ? "troncoBaixo" : "troncoAlto";
            case "Bip01_Pelvis" -> "troncoBaixo";
            case "Bip01_L_Thigh" -> "coxaE";
            case "Bip01_R_Thigh" -> "coxaD";
            default -> null;
        };
    }

    static float boca(float nivel) {
        if (nivel < 0.15f) {
            return 0.0f;
        }
        float t = Math.max(0.0f, Math.min(1.0f, (nivel - 0.15f) / 0.85f));
        return 0.35f + 0.5f * t * t * (3.0f - 2.0f * t);
    }

    static String texto(String regiao, int... celulas) {
        return new StringBuilder(regiao).append(':').append(lista(celulas)).toString();
    }

    static String lista(int[] celulas) {
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < celulas.length; i++) {
            t.append(i == 0 ? "" : ",").append(celulas[i]);
        }
        return t.toString();
    }

    static String textoInteiro(String regiao, int[][] sementes, int dono) {
        StringBuilder t = new StringBuilder(regiao).append(INTEIRA).append(':').append(lista(sementes[dono]));
        for (int g = 0; g < sementes.length; g++) {
            if (g != dono) {
                t.append(GRUPO).append(lista(sementes[g]));
            }
        }
        return t.toString();
    }

    static Pedaco ler(String texto, boolean feminino) {
        if (texto == null) {
            return null;
        }
        String[] partes = texto.split(":");
        if (partes.length != 2 || partes[1].isEmpty()) {
            return null;
        }
        boolean inteira = partes[0].endsWith(INTEIRA);
        String regiao = inteira ? partes[0].substring(0, partes[0].length() - INTEIRA.length()) : partes[0];
        if (!OSSOS.containsKey(regiao)) {
            return null;
        }
        float[][] s = sitios(feminino, regiao);
        String[] grupos = inteira ? partes[1].split(GRUPO, -1) : new String[] {partes[1]};
        if (inteira && grupos.length < 2) {
            return null;
        }
        int teto = inteira ? SITIOS_MAXIMOS : CELULAS_POR_PEDACO;
        List<Integer> celulas = new ArrayList<>();
        int dentro = 0;
        try {
            for (int g = 0; g < grupos.length; g++) {
                if (grupos[g].isEmpty()) {
                    return null;
                }
                for (String item : grupos[g].split(",")) {
                    int i = Integer.parseInt(item);
                    if (s == null || i < 0 || i >= s.length || celulas.contains(i) || celulas.size() >= teto) {
                        return null;
                    }
                    celulas.add(i);
                }
                if (g == 0) {
                    dentro = celulas.size();
                }
            }
        } catch (NumberFormatException erro) {
            return null;
        }
        return new Pedaco(regiao, List.copyOf(celulas), feminino, dentro);
    }

    static Pedaco doCorpo(Object dono) {
        if (!(dono instanceof IsoDeadBody cadaver) || !cadaver.hasModData()) {
            return null;
        }
        Object valor = cadaver.getModData().rawget(CHAVE_DO_PEDACO);
        if (!(valor instanceof String texto)) {
            return null;
        }
        Object[] lido = LIDOS.get(cadaver);
        if (lido != null && lido[0] == texto) {
            return (Pedaco) lido[1];
        }
        Pedaco p = ler(texto, cadaver.isFemale());
        LIDOS.put(cadaver, new Object[] {texto, p});
        return p;
    }

    static Set<Integer> usadas(IsoObject dono, String regiao) {
        Set<Integer> lista = new TreeSet<>();
        Object valor = dono != null && dono.hasModData() ? dono.getModData().rawget(CHAVE_DAS_USADAS) : null;
        if (!(valor instanceof String texto)) {
            return lista;
        }
        for (String item : texto.split(";")) {
            String[] partes = item.split(":");
            if (partes.length == 2 && partes[0].equals(regiao)) {
                for (String celula : partes[1].split(",")) {
                    try {
                        lista.add(Integer.parseInt(celula));
                    } catch (NumberFormatException erro) {
                        semRegiao++;
                    }
                }
            }
        }
        return lista;
    }

    static void guardarUsadas(IsoObject dono, String regiao, int[][] grupos) {
        if (dono == null || grupos.length == 0) {
            return;
        }
        Object valor = dono.getModData().rawget(CHAVE_DAS_USADAS);
        StringBuilder texto = new StringBuilder(valor instanceof String antigo ? antigo : "");
        for (int[] grupo : grupos) {
            texto.append(texto.isEmpty() ? "" : ";").append(texto(regiao, grupo));
        }
        dono.getModData().rawset(CHAVE_DAS_USADAS, texto.toString());
    }

    static int[][] escolher(boolean feminino, String osso, float fracao, float angulo, float raioDaBoca, int pedacos, long semente,
                            Set<Integer> usadas) {
        String regiao = regiaoDoAcerto(osso, fracao);
        float[][] s = regiao == null ? null : sitios(feminino, regiao);
        String filho = GoreAcerto.filhoDoSegmento(osso);
        if (s == null || pedacos <= 0 || filho == null || raioDaBoca <= 0.0f) {
            semRegiao++;
            return new int[0][];
        }
        float[] geo = GoreCorteLivre.geometria(posicao(feminino, osso), posicao(feminino, filho), posicao(feminino, "Bip01_Neck"),
                new GoreFeridaVisivel.Ferida(osso, fracao, angulo, GoreFeridaVisivel.BALA, 1.0f, 0.0f, 0.0f, 0L));
        if (geo == null) {
            semRegiao++;
            return new int[0][];
        }
        List<Integer> naBoca = new ArrayList<>();
        for (int i = 0; i < s.length; i++) {
            float vx = s[i][0] - geo[0];
            float vy = s[i][1] - geo[1];
            float vz = s[i][2] - geo[2];
            float t = vx * geo[3] + vy * geo[4] + vz * geo[5];
            float qx = vx - geo[3] * t;
            float qy = vy - geo[4] * t;
            float qz = vz - geo[5] * t;
            if (t > 0.0f && qx * qx + qy * qy + qz * qz < raioDaBoca * raioDaBoca && !usadas.contains(i)) {
                naBoca.add(i);
            }
        }
        if (naBoca.isEmpty()) {
            semCelulaNaBoca++;
            return new int[0][];
        }
        Collections.shuffle(naBoca, new java.util.Random(semente));
        Set<Integer> livres = new TreeSet<>(naBoca);
        List<int[]> grupos = new ArrayList<>();
        for (int semente0 : naBoca) {
            if (grupos.size() >= pedacos) {
                break;
            }
            if (!livres.remove(semente0)) {
                continue;
            }
            List<Integer> grupo = new ArrayList<>(List.of(semente0));
            List<Integer> perto = new ArrayList<>(livres);
            perto.sort((x, y) -> Float.compare(d2(s[x], s[semente0]), d2(s[y], s[semente0])));
            for (int c : perto) {
                if (grupo.size() >= CELULAS_POR_PEDACO || d2(s[c], s[semente0]) > VIZINHA_DO_PEDACO * VIZINHA_DO_PEDACO) {
                    break;
                }
                grupo.add(c);
                livres.remove(c);
            }
            grupos.add(grupo.stream().mapToInt(Integer::intValue).toArray());
        }
        escolhidas += grupos.size();
        return grupos.toArray(new int[0][]);
    }

    static Divisao dividir(boolean feminino, String regiao, int pedacos, long semente, Set<Integer> usadas) {
        float[][] s = sitios(feminino, regiao);
        List<Integer> livres = new ArrayList<>();
        for (int i = 0; s != null && i < s.length; i++) {
            if (!usadas.contains(i)) {
                livres.add(i);
            }
        }
        int k = Math.min(pedacos, livres.size());
        if (k <= 0) {
            semRegiao++;
            return new Divisao(new int[0][], new int[0][]);
        }
        Collections.shuffle(livres, new java.util.Random(semente));
        List<Integer> chefes = afastadas(s, livres, List.of(livres.get(0)), k);
        k = chefes.size();
        int m = Math.max(1, Math.min(SEMENTES_POR_PEDACO, SITIOS_MAXIMOS / k));
        List<List<Integer>> doChefe = new ArrayList<>();
        for (int g = 0; g < k; g++) {
            doChefe.add(new ArrayList<>());
        }
        for (int c : livres) {
            doChefe.get(maisPerto(s, s[c], chefes)).add(c);
        }
        int[][] sementes = new int[k][];
        List<Integer> todas = new ArrayList<>();
        List<Integer> dono = new ArrayList<>();
        for (int g = 0; g < k; g++) {
            List<Integer> sub = afastadas(s, doChefe.get(g), List.of(chefes.get(g)), Math.min(m, doChefe.get(g).size()));
            sementes[g] = sub.stream().mapToInt(Integer::intValue).toArray();
            for (int i : sub) {
                todas.add(i);
                dono.add(g);
            }
        }
        List<List<Integer>> grupos = new ArrayList<>();
        for (int g = 0; g < k; g++) {
            grupos.add(new ArrayList<>());
        }
        for (int i = 0; i < s.length; i++) {
            if (!usadas.contains(i)) {
                grupos.get(dono.get(maisPerto(s, s[i], todas))).add(i);
            }
        }
        int[][] saida = new int[k][];
        for (int g = 0; g < k; g++) {
            saida[g] = grupos.get(g).stream().mapToInt(Integer::intValue).toArray();
        }
        escolhidas += livres.size();
        return new Divisao(sementes, saida);
    }

    static List<Integer> afastadas(float[][] s, List<Integer> candidatas, List<Integer> comeco, int quantas) {
        List<Integer> feitas = new ArrayList<>(comeco);
        float[] perto = new float[candidatas.size()];
        for (int c = 0; c < perto.length; c++) {
            perto[c] = Float.MAX_VALUE;
            for (int e : feitas) {
                perto[c] = Math.min(perto[c], d2(s[candidatas.get(c)], s[e]));
            }
        }
        while (feitas.size() < quantas) {
            int melhor = -1;
            for (int c = 0; c < perto.length; c++) {
                if (perto[c] > 0.0f && (melhor < 0 || perto[c] > perto[melhor])) {
                    melhor = c;
                }
            }
            if (melhor < 0) {
                break;
            }
            int nova = candidatas.get(melhor);
            feitas.add(nova);
            for (int c = 0; c < perto.length; c++) {
                perto[c] = Math.min(perto[c], d2(s[candidatas.get(c)], s[nova]));
            }
        }
        return feitas;
    }

    static int maisPerto(float[][] s, float[] ponto, List<Integer> sementes) {
        int melhor = 0;
        float menor = Float.MAX_VALUE;
        for (int k = 0; k < sementes.size(); k++) {
            float d = d2(ponto, s[sementes.get(k)]);
            if (d < menor) {
                menor = d;
                melhor = k;
            }
        }
        return melhor;
    }

    static float[] centro(Pedaco pedaco) {
        if (pedaco == null) {
            return null;
        }
        float[] pronto = CENTROS.get(pedaco);
        if (pronto != null) {
            return pronto;
        }
        float[][] s = sitios(pedaco.feminino(), pedaco.regiao());
        if (s == null) {
            return null;
        }
        float[] c = new float[3];
        int n = 0;
        for (int i = 0; i < s.length; i++) {
            boolean meu = pedaco.inteira() ? maisPerto(s, s[i], pedaco.celulas()) < pedaco.dentro() : pedaco.celulas().contains(i);
            if (meu) {
                for (int e = 0; e < 3; e++) {
                    c[e] += s[i][e];
                }
                n++;
            }
        }
        if (n == 0) {
            return null;
        }
        for (int e = 0; e < 3; e++) {
            c[e] /= n;
        }
        CENTROS.put(pedaco, c);
        return c;
    }

    static FloatBuffer ficha(Pedaco pedaco, SkinningData pele) {
        if (pedaco == null || pele == null) {
            return null;
        }
        Map<Pedaco, FloatBuffer> daPele = FICHAS.computeIfAbsent(pele, p -> Collections.synchronizedMap(new HashMap<>()));
        FloatBuffer pronta = daPele.get(pedaco);
        if (pronta != null) {
            return pronta;
        }
        float[][] s = sitios(pedaco.feminino(), pedaco.regiao());
        List<Integer> ordem = new ArrayList<>(pedaco.celulas());
        int n = Math.min(SITIOS_MAXIMOS, ordem.size());
        if (!pedaco.inteira()) {
            float[] centro = new float[3];
            for (int c : pedaco.celulas()) {
                for (int e = 0; e < 3; e++) {
                    centro[e] += s[c][e] / pedaco.celulas().size();
                }
            }
            List<Integer> fora = new ArrayList<>();
            for (int i = 0; i < s.length; i++) {
                if (!pedaco.celulas().contains(i)) {
                    fora.add(i);
                }
            }
            fora.sort((x, y) -> Float.compare(d2(s[x], centro), d2(s[y], centro)));
            ordem.addAll(fora);
            n = Math.min(SITIOS_MAXIMOS, s.length);
        }
        String[] ossos = OSSOS.get(pedaco.regiao());
        float[] plano = GorePreFraturaDados.PLANOS.get(sexo(pedaco.feminino()) + "." + pedaco.regiao());
        float[] f = new float[TEXELS * 4];
        f[0] = 1.0f;
        f[1] = pedaco.dentro();
        f[2] = n;
        f[3] = pedaco.inteira() ? 1.0f : 0.0f;
        f[4] = indice(pele, ossos.length > 0 ? ossos[0] : null);
        f[5] = indice(pele, ossos.length > 1 ? ossos[1] : null);
        f[6] = indice(pele, PARCIAL.get(pedaco.regiao()));
        f[7] = tecido(pedaco, s);
        if (plano != null) {
            System.arraycopy(plano, 0, f, 8, 4);
        } else {
            f[11] = SEM_PLANO;
        }
        for (int i = 0; i < n; i++) {
            System.arraycopy(s[ordem.get(i)], 0, f, 12 + i * 4, 3);
        }
        FloatBuffer buffer = BufferUtils.createFloatBuffer(f.length).put(f);
        buffer.flip();
        daPele.put(pedaco, buffer);
        return buffer;
    }

    static float tecido(Pedaco pedaco, float[][] s) {
        if (!GoreCabeca.NA_MARCA.equals(pedaco.regiao()) || pedaco.celulas().isEmpty()) {
            return 0.0f;
        }
        float[] centro = new float[3];
        for (int c : pedaco.celulas()) {
            for (int e = 0; e < 3; e++) {
                centro[e] += s[c][e] / pedaco.celulas().size();
            }
        }
        return GoreCabeca.noCerebro(pedaco.feminino(), centro[0], centro[1], centro[2]) ? 1.0f : 2.0f;
    }

    static float d2(float[] a, float[] b) {
        float x = a[0] - b[0];
        float y = a[1] - b[1];
        float z = a[2] - b[2];
        return x * x + y * y + z * z;
    }

    static float indice(SkinningData pele, String osso) {
        Integer i = osso == null ? null : pele.boneIndices.get(osso);
        return i == null ? -1.0f : i;
    }
}
