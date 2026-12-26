package com.simbaproduz.gore.runtime;

import zombie.characters.IsoZombie;
import zombie.network.GameServer;

public final class GoreIdentidade {
    private static volatile long reciclados;
    private static volatile long falhas;

    private GoreIdentidade() {
    }

    static String contagem() {
        return "troca_visual_zumbis_reciclados=" + reciclados + " troca_visual_identidade_falhas=" + falhas;
    }

    public static void reciclado(Object objeto) {
        if (objeto instanceof IsoZombie velho) {
            try {
                GoreSemSaque.esquecer(velho);
                GoreChapeu.esquecer(velho);
            } catch (Throwable erro) {
                falhas++;
            }
        }
        if (!GoreChave.ligado() || !(objeto instanceof IsoZombie zumbi)) {
            return;
        }
        reciclados++;
        if (GoreRegistro.ligado()) {
            GoreRegistro.anotar(GameServer.server ? "srv_zumbi_reciclado" : "cli_zumbi_reciclado", "z=" + zumbi.getOnlineID() + "|origem=resetForReuse"
                    + "|morto=" + zumbi.isDead());
        }
        esquecerTudo(zumbi);
        GoreVigia.esquecer(zumbi);
    }

    static void esquecerTudo(IsoZombie zumbi) {
        try {
            GoreVivo.reciclado(zumbi);
            GoreDesenho.esquecerCarta(zumbi);
            GorePose.esquecer(zumbi);
            GoreChapeu.esquecer(zumbi);
            GoreVisual.esquecer(zumbi);
            GoreLancamento.esquecer(zumbi);
            GoreTroca.esquecer(zumbi);
            GoreCadaver.esquecerDesenho(zumbi);
            GoreEvento.esquecer(zumbi);
            GoreDerruba.esquecerDeitado(zumbi);
            GoreQuedas.esquecerDestino(zumbi);
            GoreTrajeto.esquecer(zumbi);
            GoreQueda.esquecer(zumbi);
            GoreGolpe.esquecerQueda(zumbi);
            GoreVerdade.esquecer(zumbi);
            GoreReguas.esquecer(zumbi);
            GoreFeridaVisivel.esquecer(zumbi);
            GoreFerida.esquecer(zumbi);
            GoreCorte.esquecerZumbi(zumbi);
            GoreCorteLivre.esquecerZumbi(zumbi);
            GoreTextura.esquecer(zumbi);
            GoreAtropelo.esquecer(zumbi);
            GoreTrilha.esquecer(zumbi);
        } catch (Throwable erro) {
            falhas++;
        }
    }
}
