package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import zombie.ZomboidFileSystem;

public final class GoreAlturas {
    static final String ARQUIVO = "media/tileGeometry.txt";
    static final float UNIDADE = 10000.0f;
    static final float RESERVA = 0.9f;
    private static volatile Map<String, Float> topos;
    private static volatile long reservas;
    private static volatile long falhas;

    private GoreAlturas() {
    }

    static String contagem() {
        return "alturas_sprites=" + (topos == null ? 0 : topos.size()) + " alturas_reserva=" + reservas + " alturas_falhas=" + falhas;
    }

    static float altura(String sprite) {
        Float topo = sprite == null ? null : topos().get(sprite);
        return topo == null ? Float.NaN : topo;
    }

    static float ouReserva(float altura) {
        if (Float.isNaN(altura)) {
            reservas++;
            return RESERVA;
        }
        return altura;
    }

    static Map<String, Float> topos() {
        Map<String, Float> prontos = topos;
        if (prontos != null) {
            return prontos;
        }
        synchronized (GoreAlturas.class) {
            if (topos == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(ARQUIVO);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhas++;
                }
                topos = ler(linhas);
            }
            return topos;
        }
    }

    static void usar(Map<String, Float> tabela) {
        topos = tabela;
    }

    static Map<String, Float> ler(List<String> linhas) {
        Map<String, Float> lidos = new HashMap<>();
        String tile = null;
        float topo = Float.NEGATIVE_INFINITY;
        String forma = null;
        Map<String, String> campos = new HashMap<>();
        for (String bruta : linhas) {
            String linha = bruta.trim();
            int n = linha.length();
            if (n > 4 && linha.charAt(0) == '/' && linha.charAt(1) == '*' && linha.charAt(n - 2) == '*' && linha.charAt(n - 1) == '/') {
                if (tile != null && topo > Float.NEGATIVE_INFINITY) {
                    lidos.put(tile, topo);
                }
                tile = linha.substring(2, linha.length() - 2).trim();
                topo = Float.NEGATIVE_INFINITY;
                forma = null;
                continue;
            }
            if (tile == null) {
                continue;
            }
            if (linha.equals("box") || linha.equals("cylinder") || linha.equals("polygon")) {
                forma = linha;
                campos.clear();
                continue;
            }
            if (forma == null) {
                continue;
            }
            int igual = linha.indexOf('=');
            if (igual > 0 && linha.endsWith(",")) {
                campos.put(linha.substring(0, igual).trim(), linha.substring(igual + 1, linha.length() - 1).trim());
                continue;
            }
            if (linha.equals("}")) {
                try {
                    topo = Math.max(topo, topoDaForma(forma, campos));
                } catch (RuntimeException erro) {
                    falhas++;
                }
                forma = null;
            }
        }
        if (tile != null && topo > Float.NEGATIVE_INFINITY) {
            lidos.put(tile, topo);
        }
        return Collections.unmodifiableMap(lidos);
    }

    private static float[] numeros(String texto, String separador) {
        String[] partes = texto.trim().split(separador);
        float[] v = new float[partes.length];
        for (int i = 0; i < partes.length; i++) {
            v[i] = Integer.parseInt(partes[i].trim()) / UNIDADE;
        }
        return v;
    }

    static float topoDaForma(String forma, Map<String, String> c) {
        float[] t = numeros(c.getOrDefault("translate", "0x0x0"), "x");
        String[] giro = c.getOrDefault("rotate", "0x0x0").split("x");
        float rx = Integer.parseInt(giro[0].trim()) / UNIDADE;
        boolean girado = false;
        for (String g : giro) {
            girado |= Integer.parseInt(g.trim()) != 0;
        }
        float ty = t[1];
        switch (forma) {
            case "box" -> {
                float[] min = numeros(c.get("min"), "x");
                float[] max = numeros(c.get("max"), "x");
                if (!girado) {
                    return ty + max[1];
                }
                float maior = 0.0f;
                for (int i = 0; i < 3; i++) {
                    maior = Math.max(maior, Math.max(Math.abs(min[i]), Math.abs(max[i])));
                }
                return ty + maior;
            }
            case "cylinder" -> {
                float r1 = Integer.parseInt(c.get("radius1").trim()) / UNIDADE;
                float r2 = Integer.parseInt(c.getOrDefault("radius2", c.get("radius1")).trim()) / UNIDADE;
                float h = Integer.parseInt(c.get("height").trim()) / UNIDADE;
                boolean vertical = Math.abs(rx % 180.0f - 90.0f) < 1.0e-3f && giro.length == 3
                        && Integer.parseInt(giro[1].trim()) == 0 && Integer.parseInt(giro[2].trim()) == 0;
                return vertical ? ty + h / 2.0f : ty + Math.max(h / 2.0f, Math.max(r1, r2));
            }
            default -> {
                String plano = c.getOrDefault("plane", "XY").trim();
                float maior = Float.NEGATIVE_INFINITY;
                float absoluto = 0.0f;
                for (String par : c.getOrDefault("points", "").trim().split("\\s+")) {
                    if (par.isEmpty()) {
                        continue;
                    }
                    float[] p = numeros(par, "x");
                    absoluto = Math.max(absoluto, Math.max(Math.abs(p[0]), Math.abs(p[1])));
                    maior = Math.max(maior, switch (plano) {
                        case "XZ" -> 0.0f;
                        case "YZ" -> p[0];
                        default -> p[1];
                    });
                }
                if (maior == Float.NEGATIVE_INFINITY) {
                    return ty;
                }
                return girado ? ty + absoluto : ty + maior;
            }
        }
    }
}
