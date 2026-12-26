package com.simbaproduz.gore.runtime;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class GoreCabecaEtapas {
    static final String TODOS_OS_PLANOS = "*";
    static final float PLANO_NO_CADAVER = 0.6f;
    static final int CANAL_DO_PLANO = 702;
    static final int CANAL_DE_QUAL_PLANO = 703;
    static final List<String> PLANOS = List.copyOf(new TreeSet<>(GoreCabeca.PLANOS.keySet()));
    static final List<Etapa> NO_CADAVER = List.of(
            new Etapa("plano", GoreCabeca.OSSO, 0.5f, PLANOS, PLANO_NO_CADAVER, Set.of()),
            new Etapa("pescoco", "Bip01_Neck", 0.5f, List.of(), 1.0f, Set.of(TODOS_OS_PLANOS)));

    record Etapa(String nome, String osso, float fracao, List<String> planos, float chance, Set<String> levaNoPedaco) {
        boolean dePlano() {
            return !planos.isEmpty();
        }

        String marca(String plano, boolean parte) {
            return dePlano() ? GoreCorteLivre.marcaDaCabeca(plano, parte) : GoreCorteLivre.marca(osso, fracao, parte);
        }

        String item(String plano) {
            return dePlano() ? GoreCabeca.ITEM.get(plano) : GoreParte.ITEM_DO_OSSO.get(osso);
        }

        boolean doMesmoTipo(GoreCorteLivre.Pedido p) {
            return p != null && p.borda() == null && osso.equals(p.osso())
                    && (dePlano() ? p.plano() != null && planos.contains(p.plano()) : p.plano() == null);
        }

        String sortear(long semente) {
            if (!dePlano() || GoreSemente.uniforme(semente, CANAL_DO_PLANO) >= chance) {
                return null;
            }
            return planos.get(Math.min(planos.size() - 1, (int) (GoreSemente.uniforme(semente, CANAL_DE_QUAL_PLANO) * planos.size())));
        }

        boolean leva(GoreCorteLivre.Pedido p) {
            return p != null && !p.parte() && p.plano() != null
                    && (levaNoPedaco.contains(TODOS_OS_PLANOS) || levaNoPedaco.contains(p.plano()));
        }
    }

    record Golpe(Etapa etapa, String plano) {
        String marca(boolean parte) {
            return etapa.marca(plano, parte);
        }
    }

    private GoreCabecaEtapas() {
    }

    static boolean feita(Etapa e, List<GoreCorteLivre.Pedido> doCorpo, boolean pescocoAntigo) {
        if (!e.dePlano() && pescocoAntigo) {
            return true;
        }
        for (GoreCorteLivre.Pedido p : doCorpo) {
            if (!p.parte() && e.doMesmoTipo(p)) {
                return true;
            }
        }
        return false;
    }

    static Etapa proxima(List<Etapa> tabela, List<GoreCorteLivre.Pedido> doCorpo, boolean pescocoAntigo) {
        Etapa proxima = null;
        for (Etapa e : tabela) {
            if (feita(e, doCorpo, pescocoAntigo)) {
                proxima = null;
            } else if (proxima == null) {
                proxima = e;
            }
        }
        return proxima;
    }

    static Golpe golpe(List<Etapa> tabela, List<GoreCorteLivre.Pedido> doCorpo, boolean pescocoAntigo, long semente) {
        Etapa e = proxima(tabela, doCorpo, pescocoAntigo);
        while (e != null && e.dePlano()) {
            String plano = e.sortear(semente);
            if (plano != null) {
                return new Golpe(e, plano);
            }
            int i = tabela.indexOf(e);
            e = i + 1 < tabela.size() ? tabela.get(i + 1) : null;
        }
        return e == null ? null : new Golpe(e, null);
    }

    static Etapa daParte(List<Etapa> tabela, GoreCorteLivre.Pedido parte) {
        for (Etapa e : tabela) {
            if (parte != null && parte.parte() && e.doMesmoTipo(parte)) {
                return e;
            }
        }
        return null;
    }

    static boolean leva(GoreCorteLivre.Pedido parte, GoreCorteLivre.Pedido p) {
        Etapa dona = daParte(NO_CADAVER, parte);
        return dona != null && dona.leva(p);
    }
}
