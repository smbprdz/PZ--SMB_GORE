package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import zombie.ZomboidFileSystem;
import zombie.asset.AssetPath;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.core.skinnedmodel.model.AnimationAsset;
import zombie.core.skinnedmodel.model.AnimationAssetManager;
import zombie.core.skinnedmodel.model.ModelMesh;

public final class GoreBatida {
    static final String TABELA = "media/SMBGORE/cortes.txt";
    static final String PASTA = "smbgorebatida";
    static final String PASSOU = "passou";
    static final String SEM_CONTATO = "sem_contato";
    static final String REPROVADO = "reprovado";
    static final String ALTO = "alto";
    static final String BAIXO = "baixo";
    static final float FACE_S = 0.1f;
    static final float MURETA_ATE = 1.2f;
    static final int ESPERA = 0;
    static final int TROCA = 1;
    static final int ATRASADA = 2;
    private static volatile Map<String, List<Corte>> cortes;
    private static volatile Map<String, GoreQuedas.Clipe> porNome;
    private static volatile Map<String, List<GoreQuedas.Clipe>> casasDoIndice;
    private static volatile Field malha;
    private static final ModelManager.ModAnimations DONO = new ModelManager.ModAnimations("SMB_GORE");
    private static final Map<String, AnimationAsset> PEDIDAS = new ConcurrentHashMap<>();
    private static volatile long decididas;
    private static volatile long origemSegue;
    private static volatile long semCortes;
    private static volatile long semObstaculo;
    private static volatile long semCorte;
    private static volatile long semClipe;
    private static volatile long pedidas;
    private static volatile long trocadas;
    private static volatile long atrasadas;
    private static volatile long falhas;
    private static volatile String ultimaFalha = "";

    static {
        DONO.setPriority(1);
    }

    private GoreBatida() {
    }

    record Corte(String origem, int indice, float t, String obstaculo, String estado, float contato, String clipe) {
        static Corte ler(String linha) {
            String[] c = linha.split("\\|", -1);
            if (c.length != 7) {
                return null;
            }
            try {
                int indice = Integer.parseInt(c[1]);
                float t = Float.parseFloat(c[2]);
                float contato = Float.parseFloat(c[5]);
                if (!c[0].startsWith(GoreCompacto.PREFIXO) || indice < 0 || !(t >= 0.0f) || t > 60.0f || !(ALTO.equals(c[3]) || BAIXO.equals(c[3]))
                        || !(PASSOU.equals(c[4]) || SEM_CONTATO.equals(c[4]) || REPROVADO.equals(c[4])) || !(contato >= 0.0f) || contato > 10.0f
                        || PASSOU.equals(c[4]) && !c[6].startsWith(GoreCompacto.PREFIXO)) {
                    return null;
                }
                return new Corte(c[0], indice, t, c[3], c[4], contato, c[6]);
            } catch (NumberFormatException erro) {
                return null;
            }
        }

        float chegada() {
            return t + (PASSOU.equals(estado) ? contato : FACE_S);
        }
    }

    static String contagem() {
        return "batida_origens=" + cortes().size() + " batida_decididas=" + decididas + " batida_origem_segue=" + origemSegue
                + " batida_sem_cortes=" + semCortes + " batida_sem_obstaculo=" + semObstaculo + " batida_sem_corte=" + semCorte
                + " batida_sem_clipe=" + semClipe + " batida_pedidas=" + pedidas + " batida_trocadas=" + trocadas
                + " batida_atrasada=" + atrasadas + " batida_falhas=" + falhas + (ultimaFalha.isEmpty() ? "" : " batida_ultima_falha=" + ultimaFalha);
    }

    static Map<String, List<Corte>> lerTabela(List<String> linhas) {
        Map<String, List<Corte>> mapa = new HashMap<>();
        for (String linha : linhas) {
            if (linha.isBlank()) {
                continue;
            }
            Corte c = Corte.ler(linha.trim());
            if (c == null) {
                falhas++;
                continue;
            }
            mapa.computeIfAbsent(c.origem(), k -> new ArrayList<>()).add(c);
        }
        for (List<Corte> lista : mapa.values()) {
            lista.sort(Comparator.comparingDouble((Corte c) -> c.t()).reversed().thenComparing(Corte::obstaculo));
        }
        return mapa;
    }

    static Map<String, List<Corte>> cortes() {
        Map<String, List<Corte>> prontos = cortes;
        if (prontos != null) {
            return prontos;
        }
        synchronized (GoreBatida.class) {
            if (cortes == null) {
                List<String> linhas = List.of();
                try {
                    ZomboidFileSystem sistema = ZomboidFileSystem.instance;
                    String caminho = sistema == null ? null : sistema.getString(TABELA);
                    if (caminho != null && Files.isRegularFile(Path.of(caminho))) {
                        linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
                    }
                } catch (IOException | RuntimeException erro) {
                    falhar(erro);
                }
                cortes = lerTabela(linhas);
            }
            return cortes;
        }
    }

    static void usarTabela(Map<String, List<Corte>> tabela) {
        cortes = tabela;
    }

    static String obstaculo(int motivo, float alturaDoMovel) {
        return switch (motivo) {
            case GoreCaminho.PAREDE, GoreCaminho.NO_SOLIDO -> ALTO;
            case GoreCaminho.CERCA -> BAIXO;
            case GoreCaminho.NO_MOVEL -> alturaDoMovel <= MURETA_ATE ? BAIXO : ALTO;
            default -> null;
        };
    }

    static Corte escolher(List<Corte> lista, String obstaculo, float tempoDaBarra) {
        for (Corte c : lista) {
            if (c.obstaculo().equals(obstaculo) && !REPROVADO.equals(c.estado()) && c.chegada() <= tempoDaBarra + 1.0e-4f) {
                return c;
            }
        }
        return null;
    }

    static GoreQuedas.Clipe clipe(String nome) {
        Map<String, List<GoreQuedas.Clipe>> casas = GoreQuedas.casas();
        Map<String, GoreQuedas.Clipe> pronto = porNome;
        if (pronto == null || casasDoIndice != casas) {
            Map<String, GoreQuedas.Clipe> novo = new HashMap<>();
            for (List<GoreQuedas.Clipe> lista : casas.values()) {
                for (GoreQuedas.Clipe c : lista) {
                    novo.putIfAbsent(c.nome(), c);
                }
            }
            porNome = novo;
            casasDoIndice = casas;
            pronto = novo;
        }
        return pronto.get(nome);
    }

    record Tentada(int id, float tempoDaBarra, int motivo, float alturaDoMovel) {
    }

    record Saida(GoreQuedas.Clipe origem, GoreQuedas.Clipe batida, float corte, float[] destino) {
    }

    static Saida cortar(List<GoreQuedas.Clipe> carros, List<Tentada> tentadas, float x, float y, float angulo) {
        for (Tentada t : tentadas) {
            GoreQuedas.Clipe origem = carros.get(t.id());
            boolean espelho = origem.nome().endsWith(GoreEspelho.SUFIXO);
            List<Corte> lista = cortes().get(GoreCaminho.original(origem.nome()));
            if (lista == null) {
                semCortes++;
                continue;
            }
            String ob = obstaculo(t.motivo(), t.alturaDoMovel());
            if (ob == null) {
                semObstaculo++;
                continue;
            }
            Corte c = escolher(lista, ob, t.tempoDaBarra());
            if (c == null) {
                semCorte++;
                continue;
            }
            float inicio = origem.carro().contato();
            GoreCaminho.Chao chaoDaOrigem = GoreCaminho.chaoDo(origem);
            if (SEM_CONTATO.equals(c.estado())) {
                float[] p = GoreCaminho.ponto(chaoDaOrigem, espelho, x, y, angulo, inicio, t.tempoDaBarra());
                if (p == null) {
                    semClipe++;
                    continue;
                }
                origemSegue++;
                return new Saida(origem, null, -1.0f, p);
            }
            GoreQuedas.Clipe batida = clipe(espelho ? c.clipe() + GoreEspelho.SUFIXO : c.clipe());
            float[] p = batida == null ? null : GoreCaminho.ponto(chaoDaOrigem, espelho, x, y, angulo, inicio, c.t());
            float[] d = batida == null ? null : GoreCaminho.deslocamento(GoreCaminho.chaoDo(batida), espelho, angulo);
            if (p == null || d == null) {
                semClipe++;
                continue;
            }
            decididas++;
            return new Saida(origem, batida, c.t(), new float[] {p[0] + d[0], p[1] + d[1]});
        }
        return null;
    }

    static int noCorte(float tempo, float corte, boolean pronta) {
        if (tempo < corte) {
            return ESPERA;
        }
        return pronta ? TROCA : ATRASADA;
    }

    static void contar(int decisao) {
        if (decisao == TROCA) {
            trocadas++;
        } else if (decisao == ATRASADA) {
            atrasadas++;
        }
    }

    static float tempoDaFaixa(IsoZombie zumbi, String nome) {
        try {
            AnimationPlayer p = zumbi.getAnimationPlayer();
            if (p == null || p.getMultiTrack() == null) {
                return -1.0f;
            }
            for (AnimationTrack t : p.getMultiTrack().getTracks()) {
                AnimationClip c = t == null ? null : t.currentClip;
                if (c != null && nome.equals(c.name)) {
                    return t.getCurrentAnimationTime();
                }
            }
            return -1.0f;
        } catch (Throwable erro) {
            falhar(erro);
            return -1.0f;
        }
    }

    static boolean pronta(String nome) {
        ModelManager gerente = ModelManager.instance;
        if (gerente == null) {
            return false;
        }
        String original = GoreCaminho.original(nome);
        if (gerente.getAnimationClip(original) == null) {
            return false;
        }
        if (!original.equals(nome) && gerente.getAnimationClip(nome) == null) {
            GoreEspelho.registrarNoJogo(List.of(original));
        }
        return gerente.getAnimationClip(nome) != null;
    }

    static void pedir(String nome) {
        try {
            ModelManager gerente = ModelManager.instance;
            String original = GoreCaminho.original(nome);
            if (gerente == null || gerente.getAnimationClip(original) != null || PEDIDAS.containsKey(original)) {
                return;
            }
            Field f = malha;
            if (f == null) {
                f = ModelManager.class.getDeclaredField("animModel");
                f.setAccessible(true);
                malha = f;
            }
            ModelMesh modelo = (ModelMesh) f.get(gerente);
            if (modelo == null) {
                return;
            }
            String chave = PASTA + "/" + original.toLowerCase(Locale.ROOT);
            AnimationAsset.AnimationAssetParams params = new AnimationAsset.AnimationAssetParams();
            params.animationsMesh = modelo;
            AnimationAsset asset = (AnimationAsset) AnimationAssetManager.instance.load(new AssetPath(chave), params);
            asset.skinningData = modelo.skinningData;
            asset.modelManagerKey = chave;
            asset.modAnimations = DONO;
            PEDIDAS.put(original, asset);
            pedidas++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + String.valueOf(erro.getMessage()).replace(' ', '_');
    }
}
