package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombiner;

public final class GoreDevolucao {
    static final int NADA = 0;
    static final int DEVOLVER = 1;
    static final int PARAR = 2;
    static final long RECONFERIR_CAMERA_MS = 10000L;
    static final String CAMERA_3D = GoreViewpointConferido.CLASSE_DA_VERSAO;
    private static volatile boolean parada;
    private static volatile String motivo = "";
    private static volatile boolean camera;
    private static volatile long cameraConferidaEm;
    private static volatile boolean cameraConferida;
    private static volatile long devolvidas;
    private static volatile long jaDevolvidas;
    private static volatile long comCamera;
    private static volatile long falhas;
    private static Field estoque;
    private static Field texturasDoEstoque;

    private GoreDevolucao() {
    }

    static String contagem() {
        return "devolucao=" + estado() + " devolucao_texturas_antigas=" + devolvidas + " devolucao_ja_devolvidas=" + jaDevolvidas
                + " devolucao_com_camera=" + comCamera + " devolucao_falhas=" + falhas;
    }

    static String estado() {
        if (parada) {
            return "parada:" + motivo;
        }
        return camera ? "camera3d" : "ligada";
    }

    static boolean parada() {
        return parada;
    }

    public static Object antes(Object textura) {
        try {
            if (parada || !GoreChave.ligado() || !(textura instanceof SmartTexture composta)) {
                return null;
            }
            Texture velha = composta.result;
            if (velha == null) {
                return null;
            }
            if (cameraPresente(System.currentTimeMillis())) {
                comCamera++;
                return null;
            }
            return velha;
        } catch (Throwable erro) {
            falhas++;
            parar("antes_" + erro.getClass().getSimpleName());
            return null;
        }
    }

    public static void depois(Object textura, Object antes) {
        if (!(antes instanceof Texture velha) || !(textura instanceof SmartTexture composta)) {
            return;
        }
        try {
            Texture nova = composta.result;
            int decisao = decidir(velha, nova, parada, velha.isDestroyed() || noEstoque(velha));
            if (decisao == PARAR) {
                jaDevolvidas++;
                parar("textura_antiga_ja_devolvida");
            } else if (decisao == DEVOLVER) {
                TextureCombiner.instance.releaseTexture(velha);
                devolvidas++;
            }
        } catch (Throwable erro) {
            falhas++;
            parar("depois_" + erro.getClass().getSimpleName());
        }
    }

    static int decidir(Object velha, Object nova, boolean jaParada, boolean jaDevolvida) {
        if (jaParada || velha == null || nova == null || nova == velha) {
            return NADA;
        }
        return jaDevolvida ? PARAR : DEVOLVER;
    }

    static boolean noEstoque(Texture textura) throws ReflectiveOperationException {
        if (estoque == null) {
            Field e = TextureCombiner.class.getDeclaredField("fboPool");
            Class<?> doEstoque = Class.forName(TextureCombiner.class.getName() + "$CombinerFBO", false, TextureCombiner.class.getClassLoader());
            Field t = doEstoque.getDeclaredField("textures");
            e.setAccessible(true);
            t.setAccessible(true);
            texturasDoEstoque = t;
            estoque = e;
        }
        for (Object tamanho : (List<?>) estoque.get(TextureCombiner.instance)) {
            for (Object guardada : (Collection<?>) texturasDoEstoque.get(tamanho)) {
                if (guardada == textura) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean cameraPresente(long agora) {
        if (cameraConferida && agora - cameraConferidaEm < RECONFERIR_CAMERA_MS) {
            return camera;
        }
        camera = camera(GoreDevolucao.class.getClassLoader()) || camera(ClassLoader.getSystemClassLoader());
        cameraConferidaEm = agora;
        cameraConferida = true;
        return camera;
    }

    static boolean camera(ClassLoader carregador) {
        try {
            Class.forName(CAMERA_3D, false, carregador);
            return true;
        } catch (ClassNotFoundException | LinkageError erro) {
            return false;
        }
    }

    static void parar(String porque) {
        if (parada) {
            return;
        }
        motivo = porque;
        parada = true;
        System.out.println("[SMB GORE] devolucao da textura antiga desligada (" + porque + "); o jogo segue como antes");
    }

    static void zerar() {
        parada = false;
        motivo = "";
        camera = false;
        cameraConferida = false;
        cameraConferidaEm = 0L;
        devolvidas = 0L;
        jaDevolvidas = 0L;
        comCamera = 0L;
        falhas = 0L;
    }

    static long devolvidas() {
        return devolvidas;
    }

    static long jaDevolvidas() {
        return jaDevolvidas;
    }
}
