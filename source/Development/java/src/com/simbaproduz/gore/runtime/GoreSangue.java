package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import zombie.SandboxOptions;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.core.physics.RagdollBodyPart;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.SkeletonBone;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.core.skinnedmodel.model.SkinningBoneHierarchy;
import zombie.iso.IsoCell;
import zombie.iso.IsoWorld;
import zombie.iso.Vector3;
import zombie.iso.objects.IsoZombieGiblets;

public final class GoreSangue {
    private static final int GOTAS_MAXIMAS = 40;
    private static volatile int gotasMaximas = GOTAS_MAXIMAS;
    private static volatile float fatorDeSangue = 1.0f;
    private static volatile boolean jorroDoJogador = true;
    private static final Vector3 PONTO = new Vector3();
    private static volatile long sprays;
    private static volatile long gibletsTirados;
    private static volatile long gotas;
    private static volatile boolean desligado;
    private static volatile long jorros;
    private static volatile long pulsos;
    private static final List<Jorro> ATIVOS = new ArrayList<>();

    private GoreSangue() {
    }

    record Jato(int quantidade, float rapidez, float abertura, float subida) {
    }

    private static final class Jorro {
        IsoZombie zumbi;
        String ramo;
        String referencia;
        long semente;
        long inicio;
        int pulsos;
        int feitos;
        float intervalo;
        float forca;
        float x;
        float y;
        float z;
        float dx;
        float dy;
        float subida;
        int zumbiDoInicio;
        float x0;
        float y0;
    }

    public static void desligar(boolean valor) {
        desligado = valor;
    }

    static void fatorDeSangue(float fator) {
        fatorDeSangue = Math.max(0.0f, fator);
        gotasMaximas = Math.round(GOTAS_MAXIMAS * fatorDeSangue);
    }

    static void jorroDoJogador(boolean valor) {
        jorroDoJogador = valor;
    }

    static int gotasMaximas() {
        return gotasMaximas;
    }

    public static String contagem() {
        return "sangue_sprays=" + sprays + " sangue_giblets_tirados=" + gibletsTirados + " sangue_gotas=" + gotas + " jorros=" + jorros + " jorro_pulsos=" + pulsos
                + " sangue_desligado=" + desligado;
    }

    static Jato daArma(GoreGolpe.Tipo tipo, String categoria, RagdollBodyPart parte, boolean letal) {
        Jato base = switch (tipo) {
            case TIRO -> parte == RagdollBodyPart.BODYPART_HEAD ? new Jato(18, 1.7f, 0.4f, 0.03f) : new Jato(10, 1.4f, 0.35f, 0.02f);
            case CARRO -> new Jato(16, 1.3f, 0.9f, 0.04f);
            case CORPO -> switch (categoria == null ? "" : categoria) {
                case "Axe" -> new Jato(18, 1.5f, 0.5f, 0.035f);
                case "LongBlade" -> new Jato(15, 1.4f, 0.4f, 0.03f);
                case "Blunt" -> new Jato(10, 1.0f, 0.75f, 0.025f);
                case "SmallBlunt" -> new Jato(7, 0.9f, 0.65f, 0.02f);
                case "SmallBlade" -> new Jato(6, 1.0f, 0.35f, 0.015f);
                case "Spear" -> new Jato(7, 1.1f, 0.3f, 0.02f);
                case "Unarmed" -> new Jato(2, 0.6f, 0.5f, 0.01f);
                default -> new Jato(7, 1.0f, 0.55f, 0.02f);
            };
        };
        if (!letal) {
            return base;
        }
        return new Jato(Math.min(gotasMaximas, Math.round(base.quantidade() * 1.5f)), base.rapidez() * 1.15f, base.abertura(),
                base.subida());
    }

    static boolean sangueLigado() {
        return !desligado && SandboxOptions.instance.bloodLevel.getValue() > 1;
    }

    public static void porrada(IsoGameCharacter alvo, GoreGolpe.Golpe golpe) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (alvo == null || golpe == null || !sangueLigado()) {
                return;
            }
            Jato jato = daArma(golpe.tipo(), golpe.categoria(), golpe.parte(), golpe.letal());
            float[] ponto = pontoDaParte(alvo, golpe.parte());
            float x = ponto == null ? alvo.getX() : ponto[0];
            float y = ponto == null ? alvo.getY() : ponto[1];
            float z = ponto == null ? alvo.getZ() + 0.5f : ponto[2];
            espirrar(x, y, z, golpe.dx(), golpe.dy(), jato, golpe.semente());
        } finally {
            GoreTempo.terminar("sangue_porrada", relogioDoGore);
        }
    }

    static void espirrar(float x, float y, float z, float dx, float dy, Jato jato, long semente) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
        if (celula == null || jato.quantidade() <= 0 || gotasMaximas <= 0) {
            return;
        }
        float[] vel = new float[3];
        for (int i = 0; i < Math.min(jato.quantidade(), gotasMaximas); i++) {
            velocidade(dx, dy, jato, semente, i, vel);
            IsoZombieGiblets.GibletType tipo = GoreSemente.uniforme(semente, 200 + i) < 0.5f ? IsoZombieGiblets.GibletType.A
                    : IsoZombieGiblets.GibletType.B;
            IsoZombieGiblets gota = new IsoZombieGiblets(tipo, celula, x, y, z, vel[0], vel[1]);
            gota.velZ = vel[2];
            gotas++;
        }
        sprays++;
    }

    static void velocidade(float dx, float dy, Jato jato, long semente, int i, float[] saida) {
        float desvio = (GoreSemente.uniforme(semente, 100 + i) * 2.0f - 1.0f) * jato.abertura();
        float c = (float) Math.cos(desvio);
        float s = (float) Math.sin(desvio);
        float vx = dx * c - dy * s;
        float vy = dx * s + dy * c;
        float rapidez = jato.rapidez() * (0.6f + 0.6f * GoreSemente.uniforme(semente, 130 + i));
        saida[0] = vx * rapidez;
        saida[1] = vy * rapidez;
        saida[2] = jato.subida() * (0.4f + 0.9f * GoreSemente.uniforme(semente, 160 + i));
    }

    static float[] pontoDaParte(IsoGameCharacter alvo, RagdollBodyPart parte) {
        if (parte == null) {
            return null;
        }
        AnimationPlayer animador = alvo.getAnimationPlayer();
        SkinningBoneHierarchy hierarquia = animador == null ? null : animador.getSkeletonBoneHierarchy();
        if (hierarquia == null) {
            return null;
        }
        SkinningBone osso = hierarquia.getBone(ossoDaParte(parte));
        if (osso == null) {
            return null;
        }
        Model.boneToWorldCoords(alvo, osso, PONTO);
        return new float[] {PONTO.x, PONTO.y, PONTO.z};
    }

    static int pulsosDoJorro(long semente, boolean destruido) {
        return (destruido ? 3 : 2) + (int) (GoreSemente.uniforme(semente, 400) * 2.0f);
    }

    static float forcaDoPulso(int pulso, int total, float forca) {
        return forca * Math.max(0.15f, 1.0f - (float) pulso / Math.max(total, 1));
    }

    public static void jorro(IsoZombie zumbi, GoreCorte.Decisao decisao, long semente, float deX, float deY) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (zumbi == null || decisao == null || !sangueLigado() || !jorroDoJogador || fatorDeSangue <= 0.0f) {
                return;
            }
            Jorro j = new Jorro();
            j.zumbi = zumbi;
            j.ramo = GoreCorte.RAMO.get(decisao.corte());
            j.referencia = referencia(j.ramo);
            j.semente = semente;
            j.inicio = System.currentTimeMillis();
            j.pulsos = pulsosDoJorro(semente, decisao.destruido());
            j.intervalo = 0.25f + 0.1f * GoreSemente.uniforme(semente, 401);
            j.forca = (decisao.destruido() ? 1.3f : 1.0f) * (0.85f + 0.3f * GoreSemente.uniforme(semente, 402));
            float dx = zumbi.getX() - deX;
            float dy = zumbi.getY() - deY;
            float n = (float) Math.sqrt(dx * dx + dy * dy);
            j.dx = n < 1.0e-3f ? 1.0f : dx / n;
            j.dy = n < 1.0e-3f ? 0.0f : dy / n;
            j.subida = "pescoco".equals(decisao.corte()) ? 0.06f : 0.03f;
            j.x = zumbi.getX();
            j.y = zumbi.getY();
            j.z = zumbi.getZ() + 0.5f;
            j.zumbiDoInicio = zumbi.getOnlineID();
            j.x0 = j.x;
            j.y0 = j.y;
            GoreRegistro.anotar("cli_jorro_inicio", "z=" + j.zumbiDoInicio + "|corte=" + decisao.corte() + "|pulsos=" + j.pulsos + "|em="
                    + GoreRegistro.pos(j.x, j.y));
            synchronized (ATIVOS) {
                ATIVOS.add(j);
            }
            jorros++;
        } finally {
            GoreTempo.terminar("sangue_jorro", relogioDoGore);
        }
    }

    public static void explosao(float x, float y, float z, long semente, boolean cabeca) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!sangueLigado() || fatorDeSangue <= 0.0f) {
                return;
            }
            IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
            if (celula == null) {
                return;
            }
            gibletsTirados += cabeca ? 20 : 12;
            sprays++;
        } finally {
            GoreTempo.terminar("sangue_explosao", relogioDoGore);
        }
    }

    static String referencia(String ramo) {
        if (ramo == null) {
            return null;
        }
        return switch (ramo) {
            case "Bip01_Head" -> "Bip01_Neck";
            case "Bip01_L_Hand" -> "Bip01_L_Forearm";
            case "Bip01_R_Hand" -> "Bip01_R_Forearm";
            case "Bip01_L_Forearm" -> "Bip01_L_UpperArm";
            case "Bip01_R_Forearm" -> "Bip01_R_UpperArm";
            case "Bip01_L_Foot" -> "Bip01_L_Calf";
            case "Bip01_R_Foot" -> "Bip01_R_Calf";
            case "Bip01_L_Calf" -> "Bip01_L_Thigh";
            case "Bip01_R_Calf" -> "Bip01_R_Thigh";
            case "Bip01_Pelvis" -> "Bip01_Spine";
            default -> null;
        };
    }

    public static void tique() {
        if (!sangueLigado()) {
            return;
        }
        long agora = System.currentTimeMillis();
        synchronized (ATIVOS) {
            Iterator<Jorro> it = ATIVOS.iterator();
            while (it.hasNext()) {
                Jorro j = it.next();
                float t = (agora - j.inicio) / 1000.0f;
                if (t < j.feitos * j.intervalo) {
                    continue;
                }
                if (j.zumbi == null || j.zumbi.getCurrentSquare() == null) {
                    it.remove();
                    continue;
                }
                atualizarPonto(j);
                if (GoreRegistro.ligado()) {
                    GoreRegistro.anotar("cli_jorro", "z0=" + j.zumbiDoInicio + "|z=" + (j.zumbi == null ? -1 : j.zumbi.getOnlineID()) + "|pulso="
                            + j.feitos + "|em=" + GoreRegistro.pos(j.x, j.y) + "|alt=" + GoreRegistro.num(j.z) + "|do_inicio="
                            + GoreRegistro.num((float) Math.hypot(j.x - j.x0, j.y - j.y0)) + "|morto=" + (j.zumbi != null && j.zumbi.isDead())
                            + "|no_mundo=" + (j.zumbi != null && j.zumbi.getCurrentSquare() != null) + "|desde_ms=" + (agora - j.inicio));
                }
                float forca = forcaDoPulso(j.feitos, j.pulsos, j.forca);
                int quantidade = Math.max(2, Math.round(5 * forca));
                espirrar(j.x, j.y, j.z, j.dx, j.dy, new Jato(quantidade, 0.5f * forca, 0.3f, j.subida * forca),
                        j.semente ^ (0x9E3779B97F4A7C15L * (j.feitos + 1)));
                pulsos++;
                j.feitos++;
                if (j.feitos >= j.pulsos) {
                    it.remove();
                }
            }
        }
    }

    private static void atualizarPonto(Jorro j) {
        IsoZombie zumbi = j.zumbi;
        if (zumbi == null || j.ramo == null || j.referencia == null) {
            return;
        }
        AnimationPlayer animador = zumbi.getAnimationPlayer();
        SkinningBoneHierarchy hierarquia = animador == null ? null : animador.getSkeletonBoneHierarchy();
        if (hierarquia == null) {
            return;
        }
        SkinningBone coto = hierarquia.getBone(SkeletonBone.valueOf(j.ramo));
        SkinningBone base = hierarquia.getBone(SkeletonBone.valueOf(j.referencia));
        if (coto == null || base == null) {
            return;
        }
        Model.boneToWorldCoords(zumbi, base, PONTO);
        float bx = PONTO.x;
        float by = PONTO.y;
        float bz = PONTO.z;
        Model.boneToWorldCoords(zumbi, coto, PONTO);
        float ax = PONTO.x - bx;
        float ay = PONTO.y - by;
        float n = (float) Math.sqrt(ax * ax + ay * ay);
        if (n > 1.0e-3f) {
            j.dx = ax / n;
            j.dy = ay / n;
        }
        j.subida = Math.max(0.01f, Math.min(0.07f, (PONTO.z - bz) * 0.4f + 0.02f));
        j.x = PONTO.x;
        j.y = PONTO.y;
        j.z = PONTO.z;
    }

    static SkeletonBone ossoDaParte(RagdollBodyPart parte) {
        return switch (parte) {
            case BODYPART_PELVIS -> SkeletonBone.Bip01_Pelvis;
            case BODYPART_SPINE -> SkeletonBone.Bip01_Spine1;
            case BODYPART_HEAD -> SkeletonBone.Bip01_Head;
            case BODYPART_LEFT_UPPER_LEG -> SkeletonBone.Bip01_L_Thigh;
            case BODYPART_LEFT_LOWER_LEG -> SkeletonBone.Bip01_L_Calf;
            case BODYPART_RIGHT_UPPER_LEG -> SkeletonBone.Bip01_R_Thigh;
            case BODYPART_RIGHT_LOWER_LEG -> SkeletonBone.Bip01_R_Calf;
            case BODYPART_LEFT_UPPER_ARM -> SkeletonBone.Bip01_L_UpperArm;
            case BODYPART_LEFT_LOWER_ARM -> SkeletonBone.Bip01_L_Forearm;
            case BODYPART_RIGHT_UPPER_ARM -> SkeletonBone.Bip01_R_UpperArm;
            case BODYPART_RIGHT_LOWER_ARM -> SkeletonBone.Bip01_R_Forearm;
            default -> SkeletonBone.Bip01_Spine1;
        };
    }
}
