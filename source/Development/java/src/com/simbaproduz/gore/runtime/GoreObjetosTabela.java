package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class GoreObjetosTabela {
    static final String ARQUIVO = "media/SMBGORE/sangue_objetos.txt";
    static final char ESCADA = 'E';
    static final char MOVEL = 'M';
    static final char PORTA = 'P';
    static final char LISA = 'L';
    static final char POROSA = 'P';
    static final java.util.Set<String> FAMILIAS_DE_PAREDE = java.util.Set.of("WR", "WF", "WP", "WJ");

    record Forma(int id, String nome, String familia, int largura, int altura, float ancoraX, float ancoraY, float[] parametros) {
        boolean deParede() {
            return FAMILIAS_DE_PAREDE.contains(familia);
        }

        boolean naFaceNorte() {
            return deParede() && parametro(0) > 0.0f;
        }

        float inclinacao() {
            return switch (familia) {
                case "DP", "DG", "DQ", "DR", "FE", "FR", "PR", "PM" -> parametros.length > 0 ? parametros[0] : 0.0f;
                default -> 0.0f;
            };
        }

        float parametro(int i) {
            return i < parametros.length ? parametros[i] : 0.0f;
        }
    }

    record Degrau(float cx, float topo, float base, float x0, float x1, float altura, float plano, int espelho, int fechado) {
        float inclinacao(char orientacao) {
            return orientacao == 'N' ? 0.5f : -0.5f;
        }

        float meio(float x, char orientacao) {
            return (topo + base) * 0.5f + (x - cx) * inclinacao(orientacao);
        }

        float borda(float x, char orientacao) {
            return base + (x - cx) * inclinacao(orientacao);
        }

        float espessura() {
            return base - topo;
        }
    }

    record Face(float x0, float y0, float x1, float y1, float altura, float plano) {
        float topo(float x) {
            return x1 == x0 ? y0 : y0 + (x - x0) * (y1 - y0) / (x1 - x0);
        }

        float inclinacao() {
            return x1 == x0 ? 0.0f : (y1 - y0) / (x1 - x0);
        }
    }

    record Entrada(char tipo, String sprite, char orientacao, char peca, Degrau[] degraus, float altura, float[] tampo, Face faceS, Face faceE,
            char eixo, float[] folha, float plano) {
    }

    private static volatile GoreObjetosTabela atual;
    private static volatile String falha = "";
    private static volatile long tentativas;

    final List<Forma> formas = new ArrayList<>();
    final Map<String, Entrada> entradas = new HashMap<>();
    final Map<String, String> ORIGINAIS = new java.util.concurrent.ConcurrentHashMap<>();
    final Map<String, List<Forma>> porFamilia = new HashMap<>();
    final Map<Integer, Integer> gemeas = new HashMap<>();
    final Map<String, Character> superficies = new HashMap<>();
    final Map<String, Integer> peitoris = new HashMap<>();

    private GoreObjetosTabela() {
    }

    static GoreObjetosTabela tabela() {
        GoreObjetosTabela t = atual;
        if (t != null) {
            return t;
        }
        synchronized (GoreObjetosTabela.class) {
            if (atual == null && tentativas < 3) {
                tentativas++;
                try {
                    String caminho = zombie.ZomboidFileSystem.instance == null ? null : zombie.ZomboidFileSystem.instance.getString(ARQUIVO);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        atual = ler(Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8));
                    } else {
                        falha = "sem_arquivo";
                    }
                } catch (IOException | RuntimeException erro) {
                    falha = erro.getClass().getSimpleName();
                }
            }
            return atual;
        }
    }

    static void usar(GoreObjetosTabela t) {
        atual = t;
    }

    static String falha() {
        return falha;
    }

    static GoreObjetosTabela ler(List<String> linhas) {
        GoreObjetosTabela t = new GoreObjetosTabela();
        Map<String, Integer> porNome = new HashMap<>();
        for (String linha : linhas) {
            if (linha.isEmpty()) {
                continue;
            }
            String[] p = linha.split("\\|", -1);
            switch (p[0]) {
                case "F" -> {
                    String[] q = p[8].split(",");
                    float[] parametros = new float[q.length];
                    for (int i = 0; i < q.length; i++) {
                        parametros[i] = Float.parseFloat(q[i]);
                    }
                    Forma f = new Forma(Integer.parseInt(p[1]), p[2], p[3], Integer.parseInt(p[4]), Integer.parseInt(p[5]), Float.parseFloat(p[6]),
                            Float.parseFloat(p[7]), parametros);
                    if (f.id() != t.formas.size()) {
                        throw new IllegalArgumentException("forma fora de ordem: " + f.id());
                    }
                    t.formas.add(f);
                    t.porFamilia.computeIfAbsent(f.familia(), k -> new ArrayList<>()).add(f);
                    porNome.put(f.nome(), f.id());
                }
                case "E" -> {
                    String[] d = p[4].split(";");
                    Degrau[] degraus = new Degrau[d.length];
                    for (int i = 0; i < d.length; i++) {
                        float[] n = numeros(d[i]);
                        degraus[i] = new Degrau(n[0], n[1], n[2], n[3], n[4], n[5], n[6], (int) n[7], (int) n[8]);
                    }
                    t.entradas.put(p[1], new Entrada(ESCADA, p[1], p[2].charAt(0), p[3].charAt(0), degraus, 0.0f, null, null, null, ' ', null, 0.0f));
                }
                case "M" -> t.entradas.put(p[1], new Entrada(MOVEL, p[1], ' ', ' ', null, Float.parseFloat(p[2]), numeros(p[3]), face(p[4]), face(p[5]), ' ',
                        null, 0.0f));
                case "P" -> t.entradas.put(p[1], new Entrada(PORTA, p[1], ' ', ' ', null, 0.0f, null, null, null, p[2].charAt(0), numeros(p[3]),
                        Float.parseFloat(p[4])));
                case "S" -> t.superficies.put(p[1], p[2].isEmpty() ? POROSA : p[2].charAt(0));
                case "J" -> t.peitoris.put(p[1], Integer.parseInt(p[2]));
                default -> {
                }
            }
        }
        for (Forma f : t.formas) {
            String gemea = f.nome().contains("_0p5_") ? f.nome().replace("_0p5_", "_m0p5_") : f.nome().replace("_m0p5_", "_0p5_");
            Integer g = porNome.get(gemea);
            t.gemeas.put(f.id(), g == null ? f.id() : g);
        }
        return t;
    }

    private static Face face(String texto) {
        if ("-".equals(texto) || texto.isEmpty()) {
            return null;
        }
        float[] n = numeros(texto);
        return new Face(n[0], n[1], n[2], n[3], n[4], n[5]);
    }

    private static float[] numeros(String texto) {
        String[] q = texto.split(",");
        float[] n = new float[q.length];
        for (int i = 0; i < q.length; i++) {
            n[i] = Float.parseFloat(q[i]);
        }
        return n;
    }

    Entrada entrada(String sprite) {
        return sprite == null ? null : entradas.get(sprite);
    }

    String original(String sprite) {
        if (sprite == null || entradas.containsKey(sprite)) {
            return sprite;
        }
        String achado = ORIGINAIS.get(sprite);
        if (achado == null) {
            achado = "";
            for (int i = sprite.indexOf('_'); i > 0 && i < sprite.length() - 1; i = sprite.indexOf('_', i + 1)) {
                String resto = sprite.substring(i + 1);
                if (entradas.containsKey(resto)) {
                    achado = resto;
                    break;
                }
            }
            if (ORIGINAIS.size() < 4096) {
                ORIGINAIS.put(sprite, achado);
            }
        }
        return achado.isEmpty() ? null : achado;
    }

    Forma forma(int id) {
        return id >= 0 && id < formas.size() ? formas.get(id) : null;
    }

    int gemea(int id, float inclinacao) {
        Forma f = forma(id);
        if (f == null || f.inclinacao() == 0.0f || Math.signum(f.inclinacao()) == Math.signum(inclinacao)) {
            return id;
        }
        return gemeas.getOrDefault(id, id);
    }

    Forma escolher(String familia, long semente, java.util.function.Predicate<Forma> serve) {
        List<Forma> lista = porFamilia.get(familia);
        if (lista == null) {
            return null;
        }
        List<Forma> boas = new ArrayList<>();
        for (Forma f : lista) {
            if (serve.test(f)) {
                boas.add(f);
            }
        }
        if (boas.isEmpty()) {
            return null;
        }
        return boas.get((int) Math.floorMod(semente, (long) boas.size()));
    }

    static String tileset(String sprite) {
        if (sprite == null) {
            return "";
        }
        int i = sprite.lastIndexOf('_');
        return i <= 0 ? sprite : sprite.substring(0, i);
    }

    char superficie(String sprite) {
        Character c = superficies.get(tileset(sprite));
        return c == null ? POROSA : c;
    }

    int peitoril(String sprite) {
        Integer p = peitoris.get(tileset(sprite));
        return p == null ? -1 : p;
    }

    String contagem() {
        return "objetos_tabela_formas=" + formas.size() + " objetos_tabela_entradas=" + entradas.size() + " objetos_tabela_superficies="
                + superficies.size() + " objetos_tabela_peitoris=" + peitoris.size();
    }
}
