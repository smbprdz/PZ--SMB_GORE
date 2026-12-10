package com.simbaproduz.gore.runtime;

public final class GoreAssinatura {
    static final float PERTO = 2.0f;
    static final float GRANDE = 1.8f;
    static final float CONTIDO = 0.8f;
    static final String CABECA = "BODYPART_HEAD";

    enum Familia {
        CONTUNDENTE,
        LAMINA,
        BALA,
        FUZIL,
        ESCOPETA,
        CARRO
    }

    record Assinatura(Familia familia, boolean grande, int borrifoMinimo, int borrifoMaximo, float porGota, float alcanceMinimo,
                      float alcanceMaximo, float abertura, float paraTras, int nevoas, float tamanhoDaNevoa, boolean pedacos,
                      float aberturaVertical) {
        float escala() {
            return grande ? GRANDE : familia == Familia.CONTUNDENTE || familia == Familia.LAMINA ? CONTIDO : 1.0f;
        }
    }

    private GoreAssinatura() {
    }

    static Familia familia(GoreCorte.Classe classe, String categoria) {
        if (classe == null) {
            return Familia.LAMINA;
        }
        return switch (classe) {
            case PISTOLA -> Familia.BALA;
            case FUZIL -> Familia.FUZIL;
            case ESCOPETA -> Familia.ESCOPETA;
            case CARRO -> Familia.CARRO;
            case CORPO -> categoria != null && (categoria.equals("Blunt") || categoria.equals("SmallBlunt") || categoria.equals("Unarmed")
                    || GoreGolpe.ePisao(categoria)) ? Familia.CONTUNDENTE : Familia.LAMINA;
        };
    }

    static boolean grande(GoreCorte.Classe classe, String parte, float distancia, boolean estouro) {
        return estouro || CABECA.equals(parte) || classe == GoreCorte.Classe.ESCOPETA && distancia > 0.0f && distancia <= PERTO;
    }

    static Assinatura de(GoreCorte.Classe classe, String categoria, String parte, float distancia, boolean estouro) {
        Familia f = familia(classe, categoria);
        boolean g = grande(classe, parte, distancia, estouro);
        if (GoreGolpe.ePisao(categoria) && !estouro) {
            return new Assinatura(f, false, 4, 10, 1.2f, 0.12f, 0.4f, 2.4f, 0.3f, 0, 0.0f, GoreGolpe.PISAO_FUNDO.equals(categoria), 0.25f);
        }
        return switch (f) {
            case CONTUNDENTE -> new Assinatura(f, g, 6, 18, 1.4f, 0.15f, 0.5f, 2.2f, 0.3f, 0, 0.0f, false, 0.9f);
            case LAMINA -> new Assinatura(f, g, 5, 16, 1.0f, 0.4f, 1.4f, 0.5f, 0.1f, 0, 0.0f, false, 0.35f);
            case BALA -> new Assinatura(f, g, 4, 12, 0.9f, 0.5f, 1.6f, 0.35f, 0.15f, g ? 2 : 1, 0.7f, false, 0.25f);
            case FUZIL -> new Assinatura(f, g, 8, 20, 1.1f, 0.8f, 2.2f, 0.3f, 0.12f, g ? 3 : 2, 1.0f, false, 0.25f);
            case ESCOPETA -> new Assinatura(f, g, 14, 28, 1.3f, 0.4f, 1.8f, 1.1f, 0.2f, g ? 4 : 3, 1.2f, g, 0.8f);
            case CARRO -> new Assinatura(f, g, 10, 24, 1.2f, 0.4f, 1.6f, 1.2f, 0.25f, 0, 0.0f, false, 0.6f);
        };
    }

    static Assinatura doEvento(String tipo, String classe, String categoria, String parte, float distancia, boolean explodido) {
        GoreCorte.Classe c = null;
        try {
            c = classe == null || classe.isEmpty() ? null : GoreCorte.Classe.valueOf(classe);
        } catch (IllegalArgumentException erro) {
            c = null;
        }
        boolean estouro = GoreManchas.ESTOURO.equals(tipo) || explodido;
        if (GoreManchas.CORTE.equals(tipo)) {
            return de(GoreCorte.Classe.CORPO, "Axe", "pescoco".equals(parte) ? CABECA : parte, 0.0f, estouro);
        }
        if (estouro) {
            return de(c == null ? GoreCorte.Classe.ESCOPETA : c, categoria, CABECA, 0.0f, true);
        }
        return de(c, categoria, parte, distancia, false);
    }
}
