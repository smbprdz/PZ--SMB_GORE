package com.simbaproduz.gore.runtime;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characters.IsoPlayer;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.PacketTypes;
import zombie.network.packets.INetworkPacket;

final class GoreSangueDeQuemBate {
    private static volatile Object conexaoQueRespondeu;
    private static volatile long sujou;

    private GoreSangueDeQuemBate() {
    }

    static String contagem() {
        return " cadaver_sujou=" + sujou;
    }

    static void servidorRespondeu() {
        conexaoQueRespondeu = GameClient.connection;
    }

    static void golpeAceito(IsoPlayer jogador, IsoDeadBody corpo) {
        golpeAceito(jogador, corpo, GoreSangue::sangueLigado, parte -> GoreSangueNaRoupa.muda(jogador, parte), j -> j.addBlood(null, false, false, false),
                GoreSangueDeQuemBate::enviar);
    }

    static boolean golpeAceito(IsoPlayer jogador, IsoDeadBody corpo, BooleanSupplier sangue, Predicate<BloodBodyPartType> sobe, Consumer<IsoPlayer> sujar,
                               Consumer<IsoPlayer> enviar) {
        if (!sangue.getAsBoolean() || corpo.isSkeleton() || !GoreRede.solo() && (conexaoQueRespondeu == null
                || conexaoQueRespondeu != GameClient.connection) || !algumaSobe(sobe)) {
            return false;
        }
        sujar.accept(jogador);
        if (GameClient.client) {
            enviar.accept(jogador);
        }
        sujou++;
        return true;
    }

    private static boolean algumaSobe(Predicate<BloodBodyPartType> sobe) {
        for (int i = 0; i < BloodBodyPartType.MAX.index(); i++) {
            if (sobe.test(BloodBodyPartType.FromIndex(i))) {
                return true;
            }
        }
        return false;
    }

    private static void enviar(IsoPlayer jogador) {
        if (jogador.getOnlineID() != -1) {
            INetworkPacket.send(PacketTypes.PacketType.SyncVisuals, jogador);
            INetworkPacket.send(PacketTypes.PacketType.HumanVisual, jogador);
        }
    }
}
