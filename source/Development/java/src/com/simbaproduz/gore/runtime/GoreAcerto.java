package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import zombie.characters.IsoGameCharacter;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.iso.Vector3;
import zombie.network.fields.hit.TracerInfo;
import zombie.network.packets.hit.PlayerHit;

public final class GoreAcerto {
    static final float LONGE_DEMAIS = 0.25f;
    static final float ESCALA_XY = 1.5f;
    static final float ESCALA_Z = 0.61237234f;
    static final Segmento[] SEGMENTOS = {
        new Segmento("Bip01_Pelvis", "Bip01_Spine", RagdollBodyPart.BODYPART_PELVIS),
        new Segmento("Bip01_Spine", "Bip01_Neck", RagdollBodyPart.BODYPART_SPINE),
        new Segmento("Bip01_Neck", "Bip01_Head", RagdollBodyPart.BODYPART_HEAD),
        new Segmento("Bip01_Head", "Bip01_HeadNub", RagdollBodyPart.BODYPART_HEAD),
        new Segmento("Bip01_L_UpperArm", "Bip01_L_Forearm", RagdollBodyPart.BODYPART_LEFT_UPPER_ARM),
        new Segmento("Bip01_L_Forearm", "Bip01_L_Hand", RagdollBodyPart.BODYPART_LEFT_LOWER_ARM),
        new Segmento("Bip01_R_UpperArm", "Bip01_R_Forearm", RagdollBodyPart.BODYPART_RIGHT_UPPER_ARM),
        new Segmento("Bip01_R_Forearm", "Bip01_R_Hand", RagdollBodyPart.BODYPART_RIGHT_LOWER_ARM),
        new Segmento("Bip01_L_Thigh", "Bip01_L_Calf", RagdollBodyPart.BODYPART_LEFT_UPPER_LEG),
        new Segmento("Bip01_L_Calf", "Bip01_L_Foot", RagdollBodyPart.BODYPART_LEFT_LOWER_LEG),
        new Segmento("Bip01_R_Thigh", "Bip01_R_Calf", RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG),
        new Segmento("Bip01_R_Calf", "Bip01_R_Foot", RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG),
    };
    private static final Map<String, Integer> PARTES = new ConcurrentSkipListMap<>();
    private static volatile Field tracados;
    private static volatile Field tracadosDoCombate;
    private static volatile long achados;
    private static volatile long semPonto;
    private static volatile long longe;
    private static volatile long falhas;
    private static volatile String ultimo = "";
    private static volatile String ultimaFalha = "";

    record Segmento(String osso, String filho, RagdollBodyPart parte) {
    }

    record Acerto(String osso, float fracao, RagdollBodyPart parte, float distancia, float angulo) {
        Acerto(String osso, float fracao, RagdollBodyPart parte, float distancia) {
            this(osso, fracao, parte, distancia, 0.0f);
        }
    }

    private GoreAcerto() {
    }

    static String contagem() {
        return "acertos_no_osso=" + achados + " acertos_sem_ponto=" + semPonto + " acertos_longe=" + longe
                + " acertos_por_parte=" + PARTES + " acerto_falhas=" + falhas
                + (ultimo.isEmpty() ? "" : " acerto_ultimo=" + ultimo)
                + (ultimaFalha.isEmpty() ? "" : " acerto_ultima_falha=" + ultimaFalha);
    }

    static RagdollBodyPart parteDoOsso(String osso) {
        for (Segmento s : SEGMENTOS) {
            if (s.osso().equals(osso)) {
                return s.parte();
            }
        }
        return null;
    }

    static Acerto doTiro(PlayerHit golpe, IsoGameCharacter alvo) {
        try {
            return doPonto(pontoDaBala(lista(golpe), alvo), alvo);
        } catch (Throwable erro) {
            falhas++;
            ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
            return null;
        }
    }

    static Acerto doTiroSolo(IsoGameCharacter alvo) {
        try {
            Field campo = tracadosDoCombate;
            if (campo == null) {
                campo = zombie.CombatManager.class.getDeclaredField("tracers");
                campo.setAccessible(true);
                tracadosDoCombate = campo;
            }
            return doPonto(pontoDaBala((List<?>) campo.get(zombie.CombatManager.getInstance()), alvo), alvo);
        } catch (Throwable erro) {
            falhas++;
            ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
            return null;
        }
    }

    private static List<?> lista(PlayerHit golpe) throws ReflectiveOperationException {
        Field campo = tracados;
        if (campo == null) {
            campo = PlayerHit.class.getDeclaredField("tracers");
            campo.setAccessible(true);
            tracados = campo;
        }
        return (List<?>) campo.get(golpe);
    }

    private static Acerto doPonto(float[] ponto, IsoGameCharacter alvo) {
        try {
            if (ponto == null) {
                semPonto++;
                return null;
            }
            Acerto acerto = maisPerto(alvo, ponto[0], ponto[1], ponto[2]);
            if (acerto == null || acerto.distancia() > LONGE_DEMAIS) {
                longe++;
                return null;
            }
            achados++;
            PARTES.merge(acerto.osso(), 1, Integer::sum);
            ultimo = acerto.osso() + "@" + Math.round(acerto.fracao() * 100.0f) + "%";
            return acerto;
        } catch (Throwable erro) {
            falhas++;
            ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
            return null;
        }
    }

    static float[] pontoDaBala(List<?> tracos, IsoGameCharacter alvo) {
        float[] melhor = null;
        float menor = Float.MAX_VALUE;
        for (Object item : tracos) {
            if (item instanceof TracerInfo tracado && tracado.hasEndPosition) {
                float dx = tracado.endX - alvo.getX();
                float dy = tracado.endY - alvo.getY();
                float d = dx * dx + dy * dy;
                if (d < menor) {
                    menor = d;
                    melhor = new float[] {tracado.endX, tracado.endY, tracado.endZ};
                }
            }
        }
        return melhor;
    }

    static Acerto maisPerto(IsoGameCharacter alvo, float x, float y, float z) {
        AnimationPlayer jogador = alvo.getAnimationPlayer();
        if (jogador == null || !jogador.isReady()) {
            return null;
        }
        Vector3 a = new Vector3();
        Vector3 b = new Vector3();
        Acerto melhor = null;
        for (Segmento s : SEGMENTOS) {
            int i = jogador.getSkinningBoneIndex(s.osso(), -1);
            int j = jogador.getSkinningBoneIndex(s.filho(), -1);
            if (i < 0 || j < 0) {
                continue;
            }
            Model.boneToWorldCoords(alvo, i, a);
            Model.boneToWorldCoords(alvo, j, b);
            float[] r = noSegmento(a.x / ESCALA_XY, a.y / ESCALA_XY, a.z / ESCALA_Z, b.x / ESCALA_XY, b.y / ESCALA_XY,
                    b.z / ESCALA_Z, x / ESCALA_XY, y / ESCALA_XY, z / ESCALA_Z);
            if (melhor == null || r[1] < melhor.distancia()) {
                float[] frente = {alvo.getForwardDirectionX(), alvo.getForwardDirectionY(), 0.0f};
                melhor = new Acerto(s.osso(), r[0], s.parte(), r[1], angulo(a.x / ESCALA_XY, a.y / ESCALA_XY, a.z / ESCALA_Z,
                        b.x / ESCALA_XY, b.y / ESCALA_XY, b.z / ESCALA_Z, r[0], x / ESCALA_XY, y / ESCALA_XY, z / ESCALA_Z, frente,
                        new float[] {0.0f, 0.0f, 1.0f}));
            }
        }
        return melhor;
    }

    static float angulo(float ax, float ay, float az, float bx, float by, float bz, float t, float hx, float hy, float hz,
                        float[] frente, float[] cima) {
        float[] eixo = normal(bx - ax, by - ay, bz - az);
        float[] radial = {hx - (ax + (bx - ax) * t), hy - (ay + (by - ay) * t), hz - (az + (bz - az) * t)};
        return anguloNoQuadro(eixo, radial, frente, cima);
    }

    static float anguloNoQuadro(float[] eixo, float[] radial, float[] frente, float[] cima) {
        float[] referencia = Math.abs(ponto(frente, eixo)) > 0.9f ? cima : frente;
        float[] e1 = normal(referencia[0] - eixo[0] * ponto(referencia, eixo), referencia[1] - eixo[1] * ponto(referencia, eixo),
                referencia[2] - eixo[2] * ponto(referencia, eixo));
        float[] e2 = cruz(eixo, e1);
        return (float) Math.atan2(ponto(radial, e2), ponto(radial, e1));
    }

    static float[] direcaoNoQuadro(float[] eixo, float angulo, float[] frente, float[] cima) {
        float[] referencia = Math.abs(ponto(frente, eixo)) > 0.9f ? cima : frente;
        float[] e1 = normal(referencia[0] - eixo[0] * ponto(referencia, eixo), referencia[1] - eixo[1] * ponto(referencia, eixo),
                referencia[2] - eixo[2] * ponto(referencia, eixo));
        float[] e2 = cruz(eixo, e1);
        float c = (float) Math.cos(angulo);
        float s = (float) Math.sin(angulo);
        return normal(e1[0] * c + e2[0] * s, e1[1] * c + e2[1] * s, e1[2] * c + e2[2] * s);
    }

    static float ponto(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static float[] cruz(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static float[] normal(float x, float y, float z) {
        float n = (float) Math.sqrt(x * x + y * y + z * z);
        return n < 1.0e-8f ? new float[] {0.0f, 0.0f, 0.0f} : new float[] {x / n, y / n, z / n};
    }

    static String filhoDoSegmento(String osso) {
        for (Segmento s : SEGMENTOS) {
            if (s.osso().equals(osso)) {
                return s.filho();
            }
        }
        return null;
    }

    static float[] noSegmento(float ax, float ay, float az, float bx, float by, float bz, float px, float py, float pz) {
        float ux = bx - ax;
        float uy = by - ay;
        float uz = bz - az;
        float comprimento = ux * ux + uy * uy + uz * uz;
        float t = comprimento < 1.0e-8f ? 0.0f : ((px - ax) * ux + (py - ay) * uy + (pz - az) * uz) / comprimento;
        t = Math.max(0.0f, Math.min(1.0f, t));
        float qx = ax + ux * t - px;
        float qy = ay + uy * t - py;
        float qz = az + uz * t - pz;
        return new float[] {t, (float) Math.sqrt(qx * qx + qy * qy + qz * qz)};
    }
}
