package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import se.krka.kahlua.vm.KahluaTable;
import zombie.Lua.LuaManager;
import zombie.characters.IsoPlayer;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GorePoseViva {
    static final String PEDIDO = "pose_viva";
    static final String MARCA = "_viva";
    static final long ESPERA_MS = 15000L;
    static final float ALCANCE = 30.0f;
    static final int OSSOS_MAXIMOS = 128;
    static final int NUMEROS_DO_OSSO = 10;
    static final int LETRAS_DO_OSSO = NUMEROS_DO_OSSO * 8;
    static final float POSICAO_MAXIMA = 100.0f;
    static final float ESCALA_MINIMA = 0.01f;
    static final float ESCALA_MAXIMA = 10.0f;
    private static final Map<IsoDeadBody, Object[]> ESPERADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<IsoDeadBody> ENVIADAS = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static volatile long enviadas;
    private static volatile long esperadas;
    private static volatile long recebidas;
    private static volatile long recusadas;
    private static volatile long negadas;
    private static volatile float desvioMaximoCm;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    private GorePoseViva() {
    }

    static String contagem() {
        return "cli_pose_viva_enviadas=" + enviadas + " pose_viva_esperadas=" + esperadas + " pose_viva_recebidas=" + recebidas
                + " pose_viva_recusadas=" + recusadas + " pose_viva_negadas=" + negadas
                + " pose_viva_desvio_da_tabela_cm_max=" + Math.round(desvioMaximoCm * 100.0f) / 100.0f + " pose_viva_falhas=" + falhas
                + (ultimaFalha.isEmpty() ? "" : " pose_viva_ultima_falha=" + ultimaFalha);
    }

    static String chave(String clipe, int id) {
        return clipe + MARCA + id;
    }

    static boolean aceitar(Long desde, long agora, Object clipeDoServidor, String clipeDoPedido, float distancia, boolean doMatador) {
        return desde != null && agora >= desde && agora - desde <= ESPERA_MS && clipeDoPedido != null && clipeDoPedido.equals(clipeDoServidor)
                && distancia <= ALCANCE && doMatador;
    }

    static String osso(float[] numeros) {
        StringBuilder texto = new StringBuilder(LETRAS_DO_OSSO);
        for (float n : numeros) {
            String hex = Integer.toHexString(Float.floatToRawIntBits(n));
            texto.append("00000000", hex.length(), 8).append(hex);
        }
        return texto.toString();
    }

    static float[] numerosDoOsso(String texto) {
        if (texto == null || texto.length() != LETRAS_DO_OSSO) {
            return null;
        }
        float[] n = new float[NUMEROS_DO_OSSO];
        for (int i = 0; i < NUMEROS_DO_OSSO; i++) {
            try {
                n[i] = Float.intBitsToFloat(Integer.parseUnsignedInt(texto.substring(i * 8, i * 8 + 8), 16));
            } catch (NumberFormatException erro) {
                return null;
            }
            if (!Float.isFinite(n[i])) {
                return null;
            }
        }
        float giro = n[3] * n[3] + n[4] * n[4] + n[5] * n[5] + n[6] * n[6];
        for (int i = 0; i < 3; i++) {
            if (Math.abs(n[i]) > POSICAO_MAXIMA || !(n[7 + i] >= ESCALA_MINIMA && n[7 + i] <= ESCALA_MAXIMA)) {
                return null;
            }
        }
        return giro >= 0.81f && giro <= 1.21f ? n : null;
    }

    static String[] ossosEmTexto(TwistableBoneTransform[] pose) {
        if (pose == null || pose.length == 0 || pose.length > OSSOS_MAXIMOS) {
            return null;
        }
        Vector3f p = new Vector3f();
        Quaternion q = new Quaternion();
        Vector3f s = new Vector3f();
        String[] textos = new String[pose.length];
        for (int i = 0; i < pose.length; i++) {
            if (pose[i] == null) {
                return null;
            }
            pose[i].getPRS(p, q, s);
            textos[i] = osso(new float[] {p.x, p.y, p.z, q.x, q.y, q.z, q.w, s.x, s.y, s.z});
        }
        return textos;
    }

    static float[][] ossosDoTexto(String[] textos) {
        if (textos == null || textos.length == 0 || textos.length > OSSOS_MAXIMOS) {
            return null;
        }
        float[][] ossos = new float[textos.length][];
        for (int i = 0; i < textos.length; i++) {
            ossos[i] = numerosDoOsso(textos[i]);
            if (ossos[i] == null) {
                return null;
            }
        }
        return ossos;
    }

    static TwistableBoneTransform[] pose(float[][] ossos) {
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(ossos.length);
        for (int i = 0; i < ossos.length; i++) {
            float[] n = ossos[i];
            pose[i].set(new Vector3f(n[0], n[1], n[2]), new Quaternion(n[3], n[4], n[5], n[6]), new Vector3f(n[7], n[8], n[9]));
        }
        return pose;
    }

    static float gravar(IsoDeadBody cadaver, float[][] ossos) throws ReflectiveOperationException {
        TwistableBoneTransform[] pose = pose(ossos);
        TwistableBoneTransform[] tabela = cadaver.getDiedBoneTransforms();
        SkinningData pele = tabela == null || tabela.length != pose.length ? null : GorePose.esqueletoDoJogo();
        float cm = pele == null ? -1.0f : GorePose.desvioEmCm(tabela, pose, pele.skeletonHierarchy);
        GorePose.gravarOssos(cadaver, pose);
        cadaver.ragdollFall = true;
        return cm;
    }

    static void esperar(IsoDeadBody cadaver, IsoPlayer matador) {
        if (GameServer.server && cadaver != null) {
            ESPERADAS.put(cadaver, new Object[] {System.currentTimeMillis(), matador == null ? null : (int) matador.getOnlineID()});
            esperadas++;
        }
    }

    static void enviar(IsoDeadBody cadaver, String clipe) {
        try {
            if (!GameClient.client || cadaver == null || clipe == null || cadaver.getObjectID() == null || ENVIADAS.contains(cadaver)) {
                return;
            }
            IsoPlayer jogador = IsoPlayer.getInstance();
            String[] textos = ossosEmTexto(cadaver.getDiedBoneTransforms());
            if (jogador == null || textos == null) {
                return;
            }
            ENVIADAS.add(cadaver);
            long id = cadaver.getObjectID().getObjectID();
            KahluaTable pedido = LuaManager.platform.newTable();
            pedido.rawset("id", (double) id);
            pedido.rawset("c", clipe);
            pedido.rawset("n", (double) textos.length);
            for (int i = 0; i < textos.length; i++) {
                pedido.rawset("o" + i, textos[i]);
            }
            GoreRede.pedirAoServidor(jogador, PEDIDO, pedido);
            enviadas++;
            GoreRegistro.anotar("cli_pose_viva_enviada", "cadaver=" + id + "|clipe=" + clipe + "|ossos=" + textos.length + "|em="
                    + GoreRegistro.pos(cadaver.getX(), cadaver.getY()));
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static boolean doCliente(Object quem, Object pedido) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!GameServer.server || !(pedido instanceof KahluaTable a)) {
                return false;
            }
            Integer id = GoreRede.inteiro(a, "id", 0, Short.MAX_VALUE);
            String clipe = GoreRede.texto(a, "c", GoreRede.TEXTO_MAXIMO);
            Integer n = GoreRede.inteiro(a, "n", 1, OSSOS_MAXIMOS);
            if (id == null || clipe == null || n == null) {
                recusadas++;
                return GoreRede.invalido("pose_viva_campo");
            }
            if (!(quem instanceof IsoPlayer jogador)) {
                recusadas++;
                return GoreRede.invalido("pose_viva_jogador");
            }
            IsoDeadBody cadaver = GoreCadaver.achar(id);
            if (cadaver == null) {
                recusadas++;
                return GoreRede.invalido("pose_viva_cadaver");
            }
            String[] textos = new String[n];
            for (int i = 0; i < n; i++) {
                textos[i] = GoreRede.texto(a, "o" + i, LETRAS_DO_OSSO);
            }
            float[][] ossos = ossosDoTexto(textos);
            if (ossos == null) {
                recusadas++;
                return GoreRede.invalido("pose_viva_ossos");
            }
            Object doServidor = cadaver.hasModData() ? cadaver.getModData().rawget(GorePose.CHAVE_DO_CLIPE) : null;
            float distancia = (float) Math.hypot(jogador.getX() - cadaver.getX(), jogador.getY() - cadaver.getY());
            synchronized (ESPERADAS) {
                Object[] espera = ESPERADAS.get(cadaver);
                if (!aceitar(espera == null ? null : (Long) espera[0], System.currentTimeMillis(), doServidor, clipe, distancia,
                        espera == null || espera[1] == null || espera[1].equals((int) jogador.getOnlineID()))) {
                    negadas++;
                    return false;
                }
                ESPERADAS.remove(cadaver);
            }
            float cm = gravar(cadaver, ossos);
            cadaver.getModData().rawset(GorePose.CHAVE_DO_CLIPE, chave(clipe, id));
            recebidas++;
            desvioMaximoCm = Math.max(desvioMaximoCm, cm);
            GoreRegistro.anotar("srv_pose_viva", "cadaver=" + id + "|clipe=" + clipe + "|ossos=" + n + "|desvio_da_tabela_cm="
                    + (cm < 0.0f ? "-" : GoreRegistro.num(cm)) + "|em=" + GoreRegistro.pos(cadaver.getX(), cadaver.getY()));
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        } finally {
            GoreTempo.terminar("pose_viva_servidor", relogioDoGore);
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + " " + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
