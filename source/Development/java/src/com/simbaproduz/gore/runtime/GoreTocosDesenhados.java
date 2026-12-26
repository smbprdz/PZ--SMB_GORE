package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import zombie.core.skinnedmodel.model.ModelInstance;

final class GoreTocosDesenhados {
    static final long PASSADA_NANOS = 5_000_000L;
    private static final Map<Object, Registro> REGISTROS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean ligado;
    private static volatile long anotados;

    static final class Registro {
        long ultimo;
        final TreeMap<String, Boolean> malhas = new TreeMap<>();
        final TreeMap<String, String> crus = new TreeMap<>();
    }

    private GoreTocosDesenhados() {
    }

    static String ligar(boolean sim) {
        ligado = sim;
        if (!sim) {
            REGISTROS.clear();
        }
        return estado();
    }

    static String estado() {
        return "tocos_desenhados=" + (ligado ? "ligado" : "desligado") + " donos=" + REGISTROS.size() + " anotados=" + anotados;
    }

    static String cru(String nome) {
        return nome == null ? "-" : nome.replace("%", "%25").replace("|", "%7C").replace("+", "%2B");
    }

    static void anotar(Object dono, ModelInstance peca, boolean desenhado) {
        if (!ligado) {
            return;
        }
        anotar(dono, peca, desenhado, System.nanoTime());
    }

    static void anotar(Object dono, ModelInstance peca, boolean desenhado, long agora) {
        if (!ligado || dono == null) {
            return;
        }
        String n = GorePeca.nomeDaPeca(peca);
        if (n == null) {
            return;
        }
        String cru = cru(peca.model == null ? null : peca.model.name);
        synchronized (REGISTROS) {
            Registro r = REGISTROS.computeIfAbsent(dono, d -> new Registro());
            if (agora - r.ultimo > PASSADA_NANOS) {
                r.malhas.clear();
                r.crus.clear();
            }
            r.ultimo = agora;
            r.malhas.merge(n, desenhado, Boolean::logicalOr);
            r.crus.put(n, cru);
        }
        anotados++;
    }

    static String ler(Object dono) {
        return ler(dono, System.nanoTime());
    }

    static String ler(Object dono, long agora) {
        List<String> desenhados = new ArrayList<>();
        List<String> escondidos = new ArrayList<>();
        List<String> crus = new ArrayList<>();
        long ultimo;
        synchronized (REGISTROS) {
            Registro r = dono == null ? null : REGISTROS.get(dono);
            if (r == null) {
                return "sem_desenho";
            }
            ultimo = r.ultimo;
            for (Map.Entry<String, Boolean> e : r.malhas.entrySet()) {
                (e.getValue() ? desenhados : escondidos).add(e.getKey());
                crus.add(r.crus.getOrDefault(e.getKey(), "-"));
            }
        }
        return "desenhados=" + String.join("+", desenhados) + "|escondidos=" + String.join("+", escondidos) + "|idade_ms=" + Math.max(0L, (agora - ultimo) / 1_000_000L)
                + "|crus=" + String.join("+", crus);
    }
}
