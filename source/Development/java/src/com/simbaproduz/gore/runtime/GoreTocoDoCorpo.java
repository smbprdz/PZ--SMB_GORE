package com.simbaproduz.gore.runtime;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import zombie.ZomboidFileSystem;
import zombie.core.opengl.RenderThread;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;
import zombie.scripting.ScriptManager;
import zombie.scripting.objects.Item;

final class GoreTocoDoCorpo {
    static final float[][] CAIXA_DO_BODY = {{0.4819f, 0.9726f, 0.1203f}, {0.4731f, 0.9634f, 0.1124f}};
    static final float[][] CAIXA_DO_JOGO = {{0.4932f, 0.9798f, 0.1220f}, {0.4864f, 0.9682f, 0.1081f}};
    static final long TETO_DA_ESPERA_MS = 10000L;
    static final String PASTA = "BODY";
    private static final Pattern PERTO_DA_JUNTA = Pattern.compile("(.*[\\\\/])(Livre_(?:canela|antebraco)[ED]_(?:parte|corpo)_(?:10|20|30)_[MF]\\.x)",
            Pattern.CASE_INSENSITIVE);
    private static final Map<ClothingItem, String[]> DE_FABRICA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Medida[] PEDIDAS = new Medida[2];
    private static volatile long primeiraVez;
    private static volatile String aplicado = "";
    private static Medida aplicadoNoHomem;
    private static Medida aplicadoNaMulher;
    private static int aplicadoNoMundo;
    private static volatile int trocados;
    private static volatile int semArquivo;
    private static volatile long falhas;
    private static volatile boolean desistiu;

    private GoreTocoDoCorpo() {
    }

    static final class Medida {
        final WeakReference<VertexBufferObject> malha;
        volatile float[] caixa;
        volatile boolean pronta;

        Medida(VertexBufferObject malha) {
            this.malha = new WeakReference<>(malha);
        }
    }

    static String contagem() {
        return " toco_do_corpo=" + (aplicado.isEmpty() ? "-" : aplicado) + " toco_trocados=" + trocados + " toco_sem_arquivo=" + semArquivo
                + " toco_desistiu=" + desistiu + " toco_falhas=" + falhas;
    }

    static float[] caixa(GoreMalha.Lida malha) {
        if (malha == null || malha.posicoes().length == 0) {
            return null;
        }
        float[] maior = new float[3];
        for (int i = 0; i < malha.posicoes().length; i++) {
            maior[i % 3] = Math.max(maior[i % 3], Math.abs(malha.posicoes()[i]));
        }
        return maior;
    }

    static boolean doBody(float[] caixa, boolean mulher) {
        if (caixa == null) {
            return false;
        }
        for (float lado : caixa) {
            if (!(lado > 0.0f)) {
                return false;
            }
        }
        int s = mulher ? 1 : 0;
        return distancia(caixa, CAIXA_DO_BODY[s]) < distancia(caixa, CAIXA_DO_JOGO[s]);
    }

    static float distancia(float[] caixa, float[] outra) {
        float maior = 0.0f;
        for (int k = 0; k < 3; k++) {
            maior = Math.max(maior, Math.abs(caixa[k] - outra[k]));
        }
        return maior;
    }

    static String doOutroCorpo(String malha) {
        Matcher m = malha == null ? null : PERTO_DA_JUNTA.matcher(malha);
        return m == null || !m.matches() ? null : m.group(1) + PASTA + m.group(1).charAt(m.group(1).length() - 1) + m.group(2);
    }

    static boolean podeAquecer() {
        if (GameServer.server) {
            return true;
        }
        if (primeiraVez == 0L) {
            primeiraVez = System.currentTimeMillis();
        }
        if (tique()) {
            return true;
        }
        desistiu = System.currentTimeMillis() - primeiraVez > TETO_DA_ESPERA_MS;
        return desistiu;
    }

    static boolean tique() {
        if (GameServer.server || ModelManager.instance == null || ScriptManager.instance == null) {
            return false;
        }
        try {
            boolean homemPronto = medida(false);
            boolean mulherPronta = medida(true);
            if (!homemPronto || !mulherPronta) {
                return false;
            }
            int mundo = System.identityHashCode(IsoWorld.instance == null ? null : IsoWorld.instance.getCell());
            if (aplicadoNoHomem != PEDIDAS[0] || aplicadoNaMulher != PEDIDAS[1] || aplicadoNoMundo != mundo) {
                boolean homem = doBody(PEDIDAS[0].caixa, false);
                boolean mulher = doBody(PEDIDAS[1].caixa, true);
                aplicar(homem, mulher);
                aplicado = (homem ? "body" : "jogo") + "/" + (mulher ? "body" : "jogo") + "@" + mundo;
                aplicadoNoHomem = PEDIDAS[0];
                aplicadoNaMulher = PEDIDAS[1];
                aplicadoNoMundo = mundo;
            }
            return true;
        } catch (Throwable erro) {
            falhas++;
            return false;
        }
    }

    private static boolean medida(boolean mulher) {
        Model corpo = mulher ? ModelManager.instance.femaleModel : ModelManager.instance.maleModel;
        VertexBufferObject vb = corpo == null || corpo.mesh == null || !corpo.mesh.isReady() ? null : corpo.mesh.vb;
        if (vb == null) {
            return false;
        }
        int s = mulher ? 1 : 0;
        Medida atual = PEDIDAS[s];
        if (atual == null || atual.malha.get() != vb) {
            Medida nova = new Medida(vb);
            PEDIDAS[s] = nova;
            RenderThread.queueInvokeOnRenderContext(() -> {
                nova.caixa = caixa(GoreMalha.lida(vb));
                nova.pronta = true;
            });
            return false;
        }
        return atual.pronta;
    }

    private static void aplicar(boolean homem, boolean mulher) {
        int trocadosAgora = 0;
        int faltam = 0;
        for (Item item : ScriptManager.instance.getAllItems()) {
            ClothingItem roupa = item == null || !GoreVisual.nossa(item.getClothingItem()) ? null : item.getClothingItemAsset();
            if (roupa == null) {
                continue;
            }
            String[] deFabrica = DE_FABRICA.computeIfAbsent(roupa, r -> new String[] {r.maleModel, r.femaleModel});
            String[] agora = deFabrica.clone();
            for (int s = 0; s < 2; s++) {
                String outro = (s == 0 ? homem : mulher) ? doOutroCorpo(deFabrica[s]) : null;
                if (outro != null && existe(outro)) {
                    agora[s] = outro;
                    trocadosAgora++;
                } else if (outro != null) {
                    faltam++;
                }
            }
            roupa.maleModel = agora[0];
            roupa.femaleModel = agora[1];
        }
        trocados = trocadosAgora;
        semArquivo = faltam;
    }

    static boolean existe(String malha) {
        String caminho = ZomboidFileSystem.instance == null ? null : ZomboidFileSystem.instance.getString(malha.replace('\\', '/'));
        return caminho != null && new File(caminho).isFile();
    }
}
