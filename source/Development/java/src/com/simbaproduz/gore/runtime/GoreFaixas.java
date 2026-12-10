package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.core.skinnedmodel.animation.LiveAnimationTrackEntries;
import zombie.core.skinnedmodel.animation.LiveAnimationTrackEntry;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.iso.Vector3;

public final class GoreFaixas {
    static final long DESENHO_A_CADA_MS = 10L;
    private static final Map<IsoZombie, Long> ULTIMO_DESENHO = new ConcurrentHashMap<>();
    private static volatile Field entradasVivas;
    private static volatile Field campoDaPaleta;
    private static volatile long falhas;

    private GoreFaixas() {
    }

    static String faixas(AnimationPlayer jogador, String segurado) {
        StringBuilder s = new StringBuilder();
        if (jogador == null || jogador.getMultiTrack() == null) {
            return "-";
        }
        for (AnimationTrack faixa : jogador.getMultiTrack().getTracks()) {
            if (faixa == null) {
                continue;
            }
            String nome = faixa.currentClip == null ? "-" : faixa.currentClip.name;
            s.append(s.length() == 0 ? "" : ";").append(nome).append(String.format(Locale.ROOT, ",t=%.3f,v=%.2f,p=%.3f", faixa.getCurrentTimeValue(),
                    faixa.getSpeedDelta(), faixa.getBlendWeight())).append(faixa.looping ? ",laco" : "").append(nome.equals(segurado) ? ",segurada" : "");
        }
        s.append("|vivas=");
        try {
            Field campo = entradasVivas;
            if (campo == null) {
                campo = AnimationPlayer.class.getDeclaredField("liveAnimationTrackEntries");
                campo.setAccessible(true);
                entradasVivas = campo;
            }
            LiveAnimationTrackEntries vivas = (LiveAnimationTrackEntries) campo.get(jogador);
            for (int i = 0; i < vivas.count(); i++) {
                LiveAnimationTrackEntry e = vivas.get(i);
                AnimationTrack faixa = e.getTrack();
                s.append(i == 0 ? "" : ";").append(faixa == null || faixa.currentClip == null ? "-" : faixa.currentClip.name)
                        .append(String.format(Locale.ROOT, ",w=%.3f,camada=%d", e.getBlendWeight(), e.getLayer()));
            }
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhas++;
            s.append("erro");
        }
        return s.toString();
    }

    static String paleta(Object dados, AnimationPlayer jogador, String nome) {
        try {
            SkinningBone osso = jogador == null || jogador.getSkinningData() == null ? null : jogador.getSkinningData().getBone(nome);
            Field campo = campoDaPaleta;
            if (campo == null) {
                for (Class<?> c = dados.getClass(); c != null && campo == null; c = c.getSuperclass()) {
                    try {
                        campo = c.getDeclaredField("matrixPalette");
                    } catch (NoSuchFieldException erro) {
                        campo = null;
                    }
                }
                if (campo == null) {
                    return "sem_campo";
                }
                campo.setAccessible(true);
                campoDaPaleta = campo;
            }
            Object valor = campo.get(dados);
            if (osso == null || !(valor instanceof java.nio.FloatBuffer paleta) || paleta.capacity() < (osso.index + 1) * 16) {
                return "-";
            }
            int b = osso.index * 16;
            return String.format(Locale.ROOT, "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f", paleta.get(b), paleta.get(b + 1), paleta.get(b + 2), paleta.get(b + 12),
                    paleta.get(b + 13), paleta.get(b + 14));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhas++;
            return "erro";
        }
    }

    static String osso(ModelSlotRenderData slot, String nome) {
        AnimationPlayer jogador = slot.animPlayer;
        SkinningBone osso = jogador == null || jogador.getSkinningData() == null ? null : jogador.getSkinningData().getBone(nome);
        if (osso == null) {
            return "-";
        }
        Vector3 v = new Vector3();
        Model.boneToWorldCoords(slot, osso, v);
        return String.format(Locale.ROOT, "%.3f,%.3f,%.3f", v.x, v.y, v.z);
    }

    static void noDesenho(Object fatia, Object dados) {
        try {
            if (!(fatia instanceof ModelSlotRenderData slot) || !(slot.character instanceof IsoZombie zumbi) || !GoreDerruba.medindo(zumbi)) {
                return;
            }
            long agora = System.currentTimeMillis();
            Long antes = ULTIMO_DESENHO.get(zumbi);
            if (antes != null && agora - antes < DESENHO_A_CADA_MS) {
                return;
            }
            ULTIMO_DESENHO.put(zumbi, agora);
            GoreRegistro.anotar("cli_faixas_des", "z=" + zumbi.getOnlineID() + "|estado=" + zumbi.getCurrentActionContextStateName() + "|angulo_slot="
                    + String.format(Locale.ROOT, "%.4f", slot.animPlayerAngle) + "|cabeca=" + osso(slot, "Bip01_Head") + "|bacia=" + osso(slot, "Bip01_Pelvis")
                    + "|paleta_cabeca=" + paleta(dados, slot.animPlayer, "Bip01_Head") + "|paleta_bacia=" + paleta(dados, slot.animPlayer, "Bip01_Pelvis")
                    + "|faixas=" + faixas(slot.animPlayer, null));
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static void noUpdate(IsoZombie zumbi, AnimationPlayer jogador) {
        try {
            GoreRegistro.anotar("cli_faixas_upd", "z=" + zumbi.getOnlineID() + "|estado=" + zumbi.getCurrentActionContextStateName()
                    + "|faixas=" + faixas(jogador, null));
        } catch (Throwable erro) {
            falhas++;
        }
    }

    static String contagem() {
        return "faixas_falhas=" + falhas;
    }
}
