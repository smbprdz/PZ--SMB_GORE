package com.simbaproduz.gore.runtime;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import zombie.inventory.types.HandWeapon;
import zombie.scripting.objects.WeaponCategory;

public final class GoreDano {
    static final float SATELITE_SO_NA_TEXTURA = 0.14f;
    static final float SATELITE_RASO = 0.45f;
    static final int SATELITES_MAXIMOS = 5;
    static final float AGRUPADO = 0.20f;
    static final float ESPALHADO = 0.14f;
    static final Map<String, Float> CALIBRE = Map.of("9mm", 9.0f, "38", 9.1f, "45", 11.4f, "357", 9.1f, "44", 10.9f, "556", 5.7f,
            "3030", 7.8f, "308", 7.8f);
    static final Set<String> DE_FUZIL = Set.of("556", "3030", "308");
    private static volatile long calculados;
    private static volatile long semFerida;
    private static volatile long reais;

    enum Mecanismo {
        BALA, CHUMBO, CORTE, MACHADO, PERFURACAO, PANCADA, NENHUM
    }

    record Arma(String nome, Mecanismo mecanismo, float danoMinimo, float danoMaximo, float alcance, int projeteis, float espalhamento,
                float chanceDeCritico, float multiplicadorDeCritico, float comprimento, float peso, float calibre, boolean fuzil,
                boolean queda) {
    }

    record Resultado(Mecanismo mecanismo, int tipo, float energia, float nivel, float escala, int satelites, float nivelDosSatelites,
                     boolean fratura, int pedacos) {
    }

    private GoreDano() {
    }

    static String contagem() {
        return "danos_calculados=" + calculados + " danos_reais=" + reais + " danos_sem_ferida=" + semFerida;
    }

    static String municao(String chave) {
        if (chave == null) {
            return "";
        }
        String c = chave.toLowerCase(Locale.ROOT);
        int i = c.indexOf(':');
        return i >= 0 ? c.substring(i + 1) : c;
    }

    static String chaveDaMunicao(zombie.scripting.objects.AmmoType tipo) {
        return tipo == null ? null : tipo.toString();
    }

    static String calibre(String municao) {
        return municao.startsWith("bullets_") ? municao.substring("bullets_".length()) : "";
    }

    static Mecanismo mecanismo(Set<String> categorias, String subcategoria, boolean distancia, String municao, float danoMaximo) {
        if (danoMaximo <= 0.0f) {
            return Mecanismo.NENHUM;
        }
        if (distancia) {
            if (municao.contains("shotgun")) {
                return Mecanismo.CHUMBO;
            }
            return municao.startsWith("bullets_") ? Mecanismo.BALA : Mecanismo.NENHUM;
        }
        boolean estoca = "Stab".equalsIgnoreCase(subcategoria) || "Spear".equalsIgnoreCase(subcategoria);
        if (categorias.contains("axe")) {
            return Mecanismo.MACHADO;
        }
        if (categorias.contains("longblade")) {
            return Mecanismo.CORTE;
        }
        if (categorias.contains("spear")) {
            return Mecanismo.PERFURACAO;
        }
        if (categorias.contains("smallblade")) {
            return estoca ? Mecanismo.PERFURACAO : Mecanismo.CORTE;
        }
        if (categorias.contains("blunt") || categorias.contains("smallblunt") || categorias.contains("unarmed")) {
            return Mecanismo.PANCADA;
        }
        if (categorias.contains("improvised")) {
            return estoca ? Mecanismo.PERFURACAO : Mecanismo.PANCADA;
        }
        return Mecanismo.NENHUM;
    }

    static Arma arma(String nome, Set<String> categorias, String subcategoria, boolean distancia, String chaveDaMunicao, float danoMinimo,
                     float danoMaximo, float alcance, int projeteis, float espalhamento, float chanceDeCritico, float multiplicadorDeCritico,
                     float comprimento, float peso, boolean queda) {
        String m = municao(chaveDaMunicao);
        String calibre = calibre(m);
        return new Arma(nome, mecanismo(categorias, subcategoria, distancia, m, danoMaximo), Math.max(0.0f, danoMinimo),
                Math.max(danoMinimo, danoMaximo), Math.max(0.1f, alcance), Math.max(1, projeteis), Math.max(0.0f, espalhamento),
                Math.max(0.0f, chanceDeCritico), Math.max(1.0f, multiplicadorDeCritico), Math.max(0.0f, comprimento), Math.max(0.0f, peso),
                CALIBRE.getOrDefault(calibre, m.contains("shotgun") ? 8.4f : 9.0f), DE_FUZIL.contains(calibre), queda);
    }

    static Arma daArma(HandWeapon arma) {
        if (arma == null) {
            return null;
        }
        Set<String> categorias = new HashSet<>();
        if (arma.isOfWeaponCategory(WeaponCategory.AXE)) {
            categorias.add("axe");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.LONG_BLADE)) {
            categorias.add("longblade");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SPEAR)) {
            categorias.add("spear");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SMALL_BLADE)) {
            categorias.add("smallblade");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.BLUNT)) {
            categorias.add("blunt");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SMALL_BLUNT)) {
            categorias.add("smallblunt");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.UNARMED)) {
            categorias.add("unarmed");
        }
        if (arma.isOfWeaponCategory(WeaponCategory.IMPROVISED)) {
            categorias.add("improvised");
        }
        return arma(arma.getFullType(), categorias, arma.getSubCategory(), arma.isRanged(),
                chaveDaMunicao(arma.getAmmoType()), arma.getMinDamage(), arma.getMaxDamage(),
                arma.getMaxRange(), arma.getProjectileCount(), arma.getProjectileSpread(), arma.getCriticalChance(),
                arma.getCriticalDamageMultiplier(), arma.weaponLength, arma.getActualWeight(), arma.isRangeFalloff());
    }

    static float resistencia(String osso) {
        if (osso == null) {
            return 1.0f;
        }
        if (osso.endsWith("Head")) {
            return 1.3f;
        }
        if (osso.endsWith("Neck")) {
            return 0.8f;
        }
        if (osso.contains("Spine") || osso.endsWith("Pelvis")) {
            return 1.25f;
        }
        if (osso.endsWith("UpperArm")) {
            return 0.9f;
        }
        if (osso.endsWith("Forearm")) {
            return 0.8f;
        }
        if (osso.endsWith("Hand") || osso.endsWith("Foot")) {
            return 0.65f;
        }
        if (osso.endsWith("Thigh")) {
            return 1.3f;
        }
        if (osso.endsWith("Calf")) {
            return 1.0f;
        }
        return 1.0f;
    }

    static float satura(float x) {
        return 1.0f - (float) Math.exp(-Math.max(0.0f, x));
    }

    static float limitar(float x, float menor, float maior) {
        return Math.max(menor, Math.min(maior, x));
    }

    static float danoDoGolpe(Arma a, long semente) {
        return a.danoMinimo() + (a.danoMaximo() - a.danoMinimo()) * GoreSemente.uniforme(semente, 600);
    }

    static boolean critico(Arma a, long semente) {
        return GoreSemente.uniforme(semente, 601) * 100.0f < a.chanceDeCritico();
    }

    static Resultado ferimento(Arma a, float dano, float distancia, String osso, boolean critico) {
        if (a == null || a.mecanismo() == Mecanismo.NENHUM || dano <= 0.0f) {
            semFerida++;
            return null;
        }
        return calcular(a, dano * (critico ? (float) Math.sqrt(a.multiplicadorDeCritico()) : 1.0f), a.projeteis(), distancia, osso);
    }

    static Resultado ferimentoReal(Arma a, float[] danos, float distancia, String osso) {
        float soma = 0.0f;
        float maior = 0.0f;
        for (int i = 0; danos != null && i < danos.length; i++) {
            soma += Math.max(0.0f, danos[i]);
            maior = Math.max(maior, danos[i]);
        }
        if (a == null || a.mecanismo() == Mecanismo.NENHUM || maior <= 0.0f) {
            semFerida++;
            return null;
        }
        reais++;
        boolean chumbo = a.mecanismo() == Mecanismo.CHUMBO;
        return calcular(a, chumbo ? soma / danos.length : maior, chumbo ? danos.length : a.projeteis(), distancia, osso);
    }

    private static Resultado calcular(Arma a, float e, int projeteis, float distancia, String osso) {
        calculados++;
        float r = resistencia(osso);
        boolean cabeca = osso != null && osso.endsWith("Head");
        float x = limitar(distancia / a.alcance(), 0.0f, 1.5f);
        switch (a.mecanismo()) {
            case BALA -> {
                float ed = e * (a.fuzil() ? 1.6f : 1.0f) * (x <= 0.6f ? 1.0f : Math.max(0.8f, 1.0f - 0.5f * (x - 0.6f)));
                float nivel = satura(1.5f * ed / r);
                float escala = limitar((float) Math.pow(a.calibre() / 9.0f, 0.6) * (a.fuzil() ? 1.1f : 1.0f), 0.7f, 1.4f)
                        * (0.9f + 0.2f * satura(ed));
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.BALA, ed, nivel, escala, 0, 0.0f,
                        nivel >= 0.92f && (a.fuzil() || ed >= 1.4f), 0);
            }
            case CHUMBO -> {
                float porChumbo = e * (a.queda() ? 1.0f - 0.55f * Math.min(1.0f, x) : 1.0f);
                float grupo = 0.025f + a.espalhamento() * 0.035f * Math.max(0.0f, distancia);
                float juntos = limitar((AGRUPADO - grupo) / ESPALHADO, 0.0f, 1.0f);
                int naCratera = Math.round(juntos * projeteis);
                int satelites = Math.min(SATELITES_MAXIMOS, projeteis - naCratera);
                float raso = Math.min(grupo > AGRUPADO + ESPALHADO * 0.5f ? SATELITE_SO_NA_TEXTURA : SATELITE_RASO, satura(0.6f * porChumbo / r));
                if (naCratera >= 2) {
                    float junto = porChumbo * (float) Math.pow(naCratera, 0.6);
                    float nivel = satura(1.1f * junto / r);
                    float escala = limitar(0.8f + 0.12f * naCratera, 0.8f, 1.9f) * (0.9f + 0.2f * satura(junto / 3.0f));
                    int pedacos = naCratera >= 7 && distancia <= 1.2f ? Math.min(6, 2 + (int) (junto / 3.0f)) : 0;
                    return new Resultado(a.mecanismo(), GoreFeridaVisivel.BALA, junto, nivel, escala, satelites, raso, nivel >= 0.92f, pedacos);
                }
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.BALA, porChumbo, raso, 0.55f, Math.max(0, satelites - 1), raso, false, 0);
            }
            case CORTE -> {
                float nivel = satura(0.55f * e / r);
                float escala = limitar((a.comprimento() > 0.0f ? a.comprimento() : 0.33f) / 0.33f, 0.6f, 1.5f) * (0.85f + 0.25f * satura(e / 1.5f));
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.CORTE, e, nivel, escala, 0, 0.0f, nivel >= 0.95f && e >= 2.5f, 0);
            }
            case MACHADO -> {
                float nivel = satura(0.8f * e / r);
                float escala = limitar(0.7f + 0.15f * a.peso(), 0.75f, 1.6f) * (0.85f + 0.25f * satura(e / 1.5f));
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.MACHADO, e, nivel, escala, 0, 0.0f, nivel >= 0.9f, 0);
            }
            case PERFURACAO -> {
                float nivel = satura(1.0f * e / r);
                float escala = limitar(0.45f + 0.3f * (a.comprimento() > 0.0f ? a.comprimento() : 0.6f), 0.45f, 0.75f) * (0.9f + 0.2f * satura(e));
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.BALA, e, nivel, escala, 0, 0.0f, nivel >= 0.97f && e >= 1.5f, 0);
            }
            default -> {
                float nivel = cabeca ? satura(0.6f * e / r) : 0.15f + 0.5f * satura(0.7f * e / r);
                float escala = limitar(0.6f + 0.18f * a.peso(), 0.6f, 1.8f) * (0.85f + 0.3f * satura(e));
                return new Resultado(a.mecanismo(), GoreFeridaVisivel.PANCADA, e, nivel, escala, 0, 0.0f, cabeca && nivel >= 0.9f, 0);
            }
        }
    }

    static float teto(int tipo) {
        return switch (tipo) {
            case GoreFeridaVisivel.CORTE -> 2.5f;
            case GoreFeridaVisivel.MACHADO -> 2.0f;
            case GoreFeridaVisivel.PANCADA -> 4.0f;
            default -> 3.0f;
        };
    }
}
