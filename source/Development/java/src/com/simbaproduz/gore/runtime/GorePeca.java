package com.simbaproduz.gore.runtime;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.ItemVisual;

final class GorePeca {
    static final String PREFIXO = "SMBGORE_";
    static final int TOCOS_MAXIMOS = 1024;
    private static final Map<String, Optional<GoreCorteLivre.Pedido>> TOCOS = new ConcurrentHashMap<>();

    private GorePeca() {
    }

    static String marca(ModelInstance peca) {
        return marca(peca == null ? null : peca.getItemVisual());
    }

    static String marca(ItemVisual item) {
        return marca(item == null ? null : item.getClothingItemName());
    }

    static String marca(String item) {
        return item != null && item.startsWith(PREFIXO) ? item : null;
    }

    static boolean doGore(ModelInstance peca) {
        return marca(peca) != null;
    }

    static GoreCorteLivre.Pedido toco(ModelInstance peca) {
        return toco(marca(peca));
    }

    static GoreCorteLivre.Pedido toco(String marca) {
        if (!GoreCorte.marcaDoGore(marca)) {
            return null;
        }
        Optional<GoreCorteLivre.Pedido> guardado = TOCOS.get(marca);
        if (guardado == null) {
            guardado = lerToco(marca);
            if (TOCOS.size() < TOCOS_MAXIMOS) {
                TOCOS.put(marca, guardado);
            }
        }
        return guardado.orElse(null);
    }

    private static Optional<GoreCorteLivre.Pedido> lerToco(String marca) {
        GoreCorteLivre.Pedido p = GoreCorte.pedidoDaMarca(marca);
        if (p == null || p.parte() || p.borda() != null) {
            return Optional.empty();
        }
        return p.plano() != null || GoreCorteLivre.OSSOS_DOS_MEMBROS.contains(p.osso()) ? Optional.of(p) : Optional.empty();
    }

    static boolean tocoSuperado(ModelInstance peca, List<GoreCorteLivre.Pedido> pedidos) {
        return GoreCorteLivre.marcaSuperada(toco(peca), pedidos);
    }

    static boolean tocoEscondido(ModelInstance peca, List<GoreCorteLivre.Pedido> pedidos, Object dono) {
        return tocoSuperado(peca, pedidos) || marca(peca) != null && GorePreFratura.doCorpo(dono) != null;
    }

    static String nomeDaPeca(ModelInstance peca) {
        String marca = marca(peca);
        return !GoreCorte.marcaDoGore(marca) ? null : marca.substring(PREFIXO.length()).toLowerCase(Locale.ROOT);
    }
}
