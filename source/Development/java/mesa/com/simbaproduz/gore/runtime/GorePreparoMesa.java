package com.simbaproduz.gore.runtime;

import com.simbaproduz.gore.GoreEncaixe;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.annotation.Annotation;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import me.zed_0xff.zombie_buddy.Patch;
import org.lwjgl.util.vector.Matrix4f;
import zombie.asset.Asset;
import zombie.core.SpriteRenderer;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.sprite.SpriteRenderState;
import zombie.core.sprite.SpriteRendererStates;
import zombie.iso.IsoCamera;

public final class GorePreparoMesa {
    static final String ATLAS = "zombie/core/skinnedmodel/DeadBodyAtlas";
    static final String TRABALHO = ATLAS + "$RenderJob";
    static final String ANIMADO = "zombie/core/skinnedmodel/advancedanimation/AnimatedModel";
    static final String LINHA = "[SMB GORE] guarda do preparo repetido desligada (";
    static final int PECAS = 5;
    static final int[] LOTES = {1, 2, 7, 20};
    private static int falhas;
    private static Class<?> classeDoTrabalho;
    private static Constructor<?> novoTrabalho;
    private static Constructor<?> novaEntrada;
    private static SkinningData ossos;
    private static Model modelo;
    private static Model fragil;

    private GorePreparoMesa() {
    }

    enum Ritmo {
        MESMO_QUADRO, UM_POR_QUADRO, SORTEADO
    }

    static final class Corpo {
        int numero;
        int nasce;
        int texturaPronta;
        int desenhosEmFalso;
        Object trabalho;
        AnimatedModel animado;
        List<ModelInstance> pecas = new ArrayList<>();
        boolean pediu;
        String pronto = "nunca";

        void fragil(boolean sim) {
            if (!pecas.isEmpty() && (pecas.get(2).model == fragil) != sim) {
                pecas.get(2).model = sim ? fragil : modelo;
            }
        }
    }

    static final class Cena {
        final List<Corpo> corpos = new ArrayList<>();
        final List<String> filas = new ArrayList<>();
        final Set<Integer> semDesenho = new HashSet<>();
        final Set<Integer> semFim = new HashSet<>();
        final Map<Integer, Integer> quebra = new HashMap<>();
        int quadros;
        int atraso;
        int jogadores = 1;
        Random sorte;
        int preparos;
        int pedidos;
        int quebras;
    }

    record Resultado(List<String> filas, List<String> prontos, int preparos, int pedidos, int sobras, int presas, long evitados) {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        preparar();
        formaDoJogo();
        formaDoGore();
        for (int n : LOTES) {
            lote(n, Ritmo.MESMO_QUADRO, 0);
            lote(n, Ritmo.MESMO_QUADRO, 1);
            lote(n, Ritmo.UM_POR_QUADRO, 1);
        }
        desenhoEmFalso();
        doisJogadores();
        sorteados(false);
        sorteados(true);
        quadroPerdido();
        quebraNoMeio();
        contadorDePresas();
        chaveDesligada();
        freio();
        if (falhas == 0) {
            System.out.println("MESA_PREPARO_PASS " + rotulo);
        } else {
            System.out.println("MESA_PREPARO_FALHOU " + rotulo + " falhas=" + falhas);
            System.exit(1);
        }
    }

    static void formaDoJogo() throws Exception {
        List<CodeElement> render = codigo(ATLAS, "render", "()V");
        conferir("jogo_atlas_prepara_em_um_lugar", chamadas(render, TRABALHO, "renderMain") == 1, "");
        conferir("jogo_atlas_poe_na_fila_quem_preparou", chamadas(render, "zombie/core/SpriteRenderer", "drawGeneric") == 2, "");
        List<CodeElement> preparo = codigo(TRABALHO, "renderMain", "()Z");
        conferir("jogo_trabalho_prepara_o_modelo", chamadas(preparo, ANIMADO, "renderMain") == 1, "");
        List<CodeElement> modeloPrepara = codigo(ANIMADO, "renderMain", "()I");
        conferir("jogo_modelo_soma_o_uso", chamadas(modeloPrepara, ANIMADO, "incrementRefCount") == 1, "");
        conferir("jogo_modelo_nao_desconta_a_passada_anterior", chamadas(modeloPrepara, "zombie/core/skinnedmodel/ModelManager", "derefModelInstance") == 0
                && chamadas(modeloPrepara, ANIMADO, "release") == 0, "");
    }

    static void formaDoGore() throws Exception {
        Class<?> remendo = Class.forName("com.simbaproduz.gore.GorePatchPreparo");
        Patch alvo = remendo.getAnnotation(Patch.class);
        conferir("gore_remendo_no_trabalho", alvo != null && alvo.className().equals(TRABALHO.replace('/', '.')) && alvo.methodName().equals("renderMain")
                && alvo.strictMatch(), "");
        String entrada = null;
        String saida = null;
        boolean pula = false;
        boolean soNormal = false;
        for (Method m : remendo.getDeclaredMethods()) {
            Patch.OnEnter entra = m.getAnnotation(Patch.OnEnter.class);
            Patch.OnExit sai = m.getAnnotation(Patch.OnExit.class);
            if (entra != null) {
                entrada = local(m);
                pula = entra.skipOn() && m.getReturnType() == boolean.class;
            }
            if (sai != null) {
                saida = local(m);
                soNormal = sai.onThrowable() != Throwable.class;
            }
        }
        conferir("gore_entrada_pula_e_saida_sabe", pula && entrada != null && entrada.equals(saida), "entrada=" + entrada + " saida=" + saida);
        conferir("gore_saida_so_no_retorno_normal", soNormal, "");
        conferir("gore_ponto_contado", contaDoPonto() == 0, "contas=" + contaDoPonto());
        int trocados = campo(ClassLoader.getSystemClassLoader().getClass(), "trocados").getInt(null);
        conferir("gore_mesa_com_o_remendo", trocados == 1, "trocados=" + trocados);
    }

    static void lote(int n, Ritmo ritmo, int atraso) throws Exception {
        String nome = (ritmo == Ritmo.MESMO_QUADRO ? "mesmo_quadro" : "um_por_quadro") + (atraso == 0 ? "" : "_desenho_atrasado") + "_n" + n;
        Resultado jogo = rodar(false, cena(n, ritmo, atraso, 0L));
        Resultado gore = rodar(true, cena(n, ritmo, atraso, 0L));
        boolean vazaSemGuarda = n > 1;
        conferir(nome + "_jogo_prende", vazaSemGuarda ? jogo.presas == (n - 1) * PECAS : jogo.presas == 0,
                "preparos=" + jogo.preparos + " sobras=" + jogo.sobras + " presas=" + jogo.presas);
        conferir(nome + "_guarda_nao_prende", gore.sobras == 0 && gore.presas == 0,
                "preparos=" + gore.preparos + " sobras=" + gore.sobras + " presas=" + gore.presas);
        conferir(nome + "_mesma_fila_e_mesmo_quadro", gore.filas.equals(jogo.filas) && gore.prontos.equals(jogo.prontos) && !gore.prontos.contains("nunca"),
                "prontos=" + gore.prontos);
        conferir(nome + "_conta_certa", gore.evitados == jogo.preparos - gore.preparos && gore.pedidos == jogo.pedidos
                && GorePreparo.contagem().contains("preparo=ligada preparo_repetidos_evitados=" + gore.evitados + " preparo_pecas_presas=0 preparo_falhas=0"),
                GorePreparo.contagem());
        if (ritmo == Ritmo.MESMO_QUADRO && atraso == 0) {
            conferir(nome + "_um_preparo_por_corpo", gore.preparos == n && jogo.preparos == n * (n + 1) / 2, "");
        }
    }

    static void desenhoEmFalso() throws Exception {
        for (Ritmo ritmo : new Ritmo[] {Ritmo.MESMO_QUADRO, Ritmo.UM_POR_QUADRO}) {
            for (int atraso : new int[] {0, 1}) {
                for (boolean porTempo : new boolean[] {false, true}) {
                    int maisTarde = 0;
                    int presas = 0;
                    int casos = 0;
                    StringBuilder amostra = new StringBuilder();
                    for (int n : LOTES) {
                        for (int vezes = 1; vezes <= 3; vezes++) {
                            Cena a = cena(n, ritmo, atraso, 0L);
                            Cena b = cena(n, ritmo, atraso, 0L);
                            for (Cena c : new Cena[] {a, b}) {
                                for (Corpo k : c.corpos) {
                                    if (porTempo) {
                                        k.texturaPronta = k.nasce + vezes;
                                    } else {
                                        k.desenhosEmFalso = vezes;
                                    }
                                }
                                c.quadros += 4;
                            }
                            Resultado jogo = rodar(false, a);
                            Resultado gore = rodar(true, b);
                            casos += n;
                            presas += gore.presas + gore.sobras;
                            for (int i = 0; i < n; i++) {
                                maisTarde += gore.prontos.get(i).equals(jogo.prontos.get(i)) && !gore.prontos.get(i).equals("nunca") ? 0 : 1;
                            }
                            if (n == 7 && vezes == 1) {
                                amostra.append(gore.prontos);
                            }
                        }
                    }
                    conferir("desenho_em_falso_" + (ritmo == Ritmo.MESMO_QUADRO ? "mesmo_quadro" : "um_por_quadro") + (atraso == 0 ? "" : "_desenho_atrasado")
                            + (porTempo ? "_por_tempo" : "_por_tentativa"), maisTarde == 0 && presas == 0, "corpos=" + casos + " fora_do_quadro_do_jogo="
                            + maisTarde + " presas=" + presas + " n7=" + amostra);
                }
            }
        }
    }

    static void doisJogadores() throws Exception {
        Cena a = cena(1, Ritmo.MESMO_QUADRO, 1, 0L);
        Cena b = cena(1, Ritmo.MESMO_QUADRO, 1, 0L);
        a.jogadores = 2;
        b.jogadores = 2;
        Resultado jogo = rodar(false, a);
        Resultado gore = rodar(true, b);
        conferir("dois_jogadores_na_mesma_tela", jogo.presas == PECAS && gore.presas == 0 && gore.sobras == 0 && gore.filas.equals(jogo.filas)
                && gore.prontos.equals(jogo.prontos), "presas_jogo=" + jogo.presas + " presas_gore=" + gore.presas);
    }

    static void sorteados(boolean comPerda) throws Exception {
        String nome = comPerda ? "sorteados_com_perda" : "sorteados";
        int iguais = 0;
        int comVazamento = 0;
        int nunca = 0;
        int presasDaGuarda = 0;
        int presasDoJogo = 0;
        int quebras = 0;
        long evitados = 0;
        String diferente = "";
        int total = 400;
        for (int semente = 1; semente <= total; semente++) {
            int n = 1 + new Random(semente).nextInt(12);
            Cena a = cena(n, Ritmo.SORTEADO, 1, semente);
            Cena b = cena(n, Ritmo.SORTEADO, 1, semente);
            if (comPerda) {
                Random perda = new Random(semente * 17 + 3);
                for (int i = 0; i < 4; i++) {
                    int desenho = perda.nextInt(8);
                    int fim = 3 + perda.nextInt(6);
                    int quadro = perda.nextInt(8);
                    int quem = perda.nextInt(n);
                    for (Cena c : new Cena[] {a, b}) {
                        c.semDesenho.add(desenho);
                        c.semFim.add(fim);
                        c.quebra.put(quadro, quem);
                    }
                }
                a.quadros += 12;
                b.quadros += 12;
            }
            Resultado jogo = rodar(false, a);
            Resultado gore = rodar(true, b);
            if (gore.filas.equals(jogo.filas) && gore.prontos.equals(jogo.prontos)) {
                iguais++;
            } else if (diferente.isEmpty()) {
                diferente = "semente=" + semente + " jogo=" + jogo.prontos + " gore=" + gore.prontos;
            }
            comVazamento += jogo.presas > 0 ? 1 : 0;
            nunca += gore.prontos.contains("nunca") ? 1 : 0;
            presasDaGuarda += gore.presas;
            presasDoJogo += jogo.presas;
            evitados += gore.evitados;
            quebras += b.quebras;
        }
        conferir(nome + "_mesma_fila_e_mesmo_quadro", iguais == total, "iguais=" + iguais + " de " + total + " " + diferente);
        conferir(nome + "_nenhum_corpo_sem_figura", nunca == 0, "nunca=" + nunca);
        conferir(nome + "_presas", comVazamento > total / 2 && (comPerda ? presasDaGuarda < presasDoJogo && quebras > total / 4 : presasDaGuarda == 0),
                "cenas_em_que_o_jogo_prende=" + comVazamento + " presas_jogo=" + presasDoJogo + " presas_gore=" + presasDaGuarda + " evitados=" + evitados
                + " quebras=" + quebras);
    }

    static void quadroPerdido() throws Exception {
        for (int perdidos : new int[] {1, 2, 3, 6}) {
            Cena a = cena(7, Ritmo.MESMO_QUADRO, 1, 0L);
            Cena b = cena(7, Ritmo.MESMO_QUADRO, 1, 0L);
            for (Cena c : new Cena[] {a, b}) {
                for (int q = 0; q < perdidos; q++) {
                    c.semDesenho.add(q);
                    c.semFim.add(q + 3);
                }
                c.quadros += 2 * perdidos;
                for (Corpo k : c.corpos) {
                    k.texturaPronta = perdidos + k.numero % 3;
                }
            }
            Resultado jogo = rodar(false, a);
            Resultado gore = rodar(true, b);
            conferir("quadro_perdido_" + perdidos + "_sem_fim_de_quadro_a_figura_sai", !gore.prontos.contains("nunca") && gore.prontos.equals(jogo.prontos)
                    && gore.filas.equals(jogo.filas) && gore.presas <= jogo.presas, "prontos=" + gore.prontos + " presas_jogo=" + jogo.presas + " presas_gore="
                    + gore.presas);
        }
    }

    static void quebraNoMeio() throws Exception {
        Cena a = cena(7, Ritmo.MESMO_QUADRO, 1, 0L);
        Cena b = cena(7, Ritmo.MESMO_QUADRO, 1, 0L);
        for (Cena c : new Cena[] {a, b}) {
            c.quebra.put(1, 3);
            c.semDesenho.addAll(List.of(0, 1, 2, 3));
            c.quadros += 6;
        }
        Resultado jogo = rodar(false, a);
        Resultado gore = rodar(true, b);
        conferir("quebra_no_meio_do_preparo_a_figura_sai_inteira", b.quebras == 1 && gore.prontos.equals(jogo.prontos) && gore.filas.equals(jogo.filas)
                && gore.prontos.stream().allMatch(p -> p.endsWith(" pecas " + PECAS)), "prontos=" + gore.prontos + " " + GorePreparo.contagem());
    }

    static void contadorDePresas() throws Exception {
        comecar(true);
        Corpo c = corpo(0, 0);
        int n = 0;
        for (int volta = 0; volta < 2; volta++) {
            quadroNovo();
            fila().add(c.trabalho);
            DeadBodyAtlas.instance.render();
            if (volta == 0) {
                Method direto = classeDoTrabalho.getDeclaredMethod(GoreCarregadorComPreparo.DO_JOGO);
                direto.setAccessible(true);
                conferir("contador_vazamento_provocado", (boolean) direto.invoke(c.trabalho), "");
            }
            por(c.trabalho, "done", 1);
            virarQuadro();
            for (int i = 0; i < 4; i++) {
                quadroNovo();
                DeadBodyAtlas.instance.render();
                virarQuadro();
            }
            conferir("contador_antes_do_reuso_" + volta, GorePreparo.presas() == n, GorePreparo.contagem());
            reusar(c);
            quadroNovo();
            fila().add(c.trabalho);
            DeadBodyAtlas.instance.render();
            n += volta == 0 ? PECAS : 0;
            conferir("contador_depois_do_reuso_" + volta, GorePreparo.presas() == n, GorePreparo.contagem());
            por(c.trabalho, "done", 1);
            virarQuadro();
            for (int i = 0; i < 4; i++) {
                quadroNovo();
                DeadBodyAtlas.instance.render();
                virarQuadro();
            }
            reusar(c);
        }
        terminar();
    }

    static void chaveDesligada() throws Exception {
        Resultado jogo = rodar(false, cena(7, Ritmo.MESMO_QUADRO, 0, 0L));
        conferir("gore_desligado_deixa_o_jogo_como_e", jogo.evitados == 0 && jogo.preparos == 28 && jogo.presas == 6 * PECAS, GorePreparo.contagem());
    }

    static void freio() throws Exception {
        PrintStream real = System.out;
        ByteArrayOutputStream captura = new ByteArrayOutputStream();
        comecar(true);
        System.setOut(new PrintStream(captura, true, StandardCharsets.UTF_8));
        boolean saiu;
        boolean entrou;
        try {
            saiu = GoreEncaixe.preparoSai(new Object(), false, true);
            entrou = GoreEncaixe.preparoEntra(new Object());
            GorePreparo.preparou(new Object());
        } finally {
            System.setOut(real);
        }
        String texto = captura.toString(StandardCharsets.UTF_8);
        conferir("freio_devolve_o_que_o_jogo_devolveu", saiu && !entrou, "");
        conferir("freio_desliga_e_conta", GorePreparo.parada() && GorePreparo.contagem().contains(" preparo_falhas=1"), GorePreparo.contagem());
        conferir("freio_uma_linha_no_console", texto.indexOf(LINHA) >= 0 && texto.indexOf(LINHA) == texto.lastIndexOf(LINHA), texto.trim());
        Cena cena = cena(7, Ritmo.MESMO_QUADRO, 0, 0L);
        Resultado parado = rodarSemZerar(cena);
        conferir("freio_o_jogo_segue_como_antes", parado.preparos == 28 && parado.presas == 6 * PECAS && !parado.prontos.contains("nunca")
                && GorePreparo.evitados() == 0, GorePreparo.contagem());
        comecar(true);
        System.setOut(new PrintStream(captura, true, StandardCharsets.UTF_8));
        try {
            GorePreparo.semPonto("classe_RenderJob");
        } finally {
            System.setOut(real);
        }
        conferir("sem_ponto_desliga_e_diz_qual", GorePreparo.estado().equals("parada:sem_ponto_classe_RenderJob"), GorePreparo.estado());
        terminar();
    }

    static Cena cena(int n, Ritmo ritmo, int atraso, long semente) {
        Cena c = new Cena();
        c.atraso = atraso;
        c.sorte = ritmo == Ritmo.SORTEADO ? new Random(semente * 31 + 7) : null;
        int ultimo = 0;
        for (int i = 0; i < n; i++) {
            Corpo k = new Corpo();
            k.numero = i;
            k.nasce = ritmo == Ritmo.MESMO_QUADRO ? 0 : ritmo == Ritmo.UM_POR_QUADRO ? i : c.sorte.nextInt(5);
            k.texturaPronta = c.sorte == null ? 0 : k.nasce + Math.max(0, c.sorte.nextInt(8) - 4);
            ultimo = Math.max(ultimo, Math.max(k.nasce, k.texturaPronta));
            c.corpos.add(k);
        }
        c.quadros = ultimo + 10;
        return c;
    }

    static Resultado rodar(boolean ligado, Cena cena) throws Exception {
        comecar(ligado);
        Resultado r = rodarSemZerar(cena);
        return r;
    }

    static Resultado rodarSemZerar(Cena cena) throws Exception {
        Map<Object, Corpo> dono = new IdentityHashMap<>();
        for (int quadro = 0; quadro < cena.quadros; quadro++) {
            if (cena.semFim.contains(quadro)) {
                estados().getPopulating().postRender.clear();
            }
            quadroNovo();
            int corte = cena.sorte == null ? 0 : cena.sorte.nextInt(3);
            if (cena.atraso > 0 && corte > 0) {
                desenhar(cena, dono, quadro - 1, quadro - 1, 0, corte == 1 ? 0.5f : 1.0f);
            }
            Integer quem = cena.quebra.get(quadro);
            for (Corpo k : cena.corpos) {
                if (k.nasce == quadro) {
                    nascer(k, dono);
                }
                k.fragil(quem != null && quem == k.numero);
            }
            try {
                for (int j = 0; j < cena.jogadores; j++) {
                    pedir(cena, dono);
                }
                for (Corpo k : cena.corpos) {
                    if (k.trabalho != null && !k.pediu) {
                        k.pediu = true;
                        fila().add(k.trabalho);
                        pedir(cena, dono);
                    }
                }
            } catch (ClassCastException erro) {
                cena.quebras++;
            } finally {
                for (Corpo k : cena.corpos) {
                    k.fragil(false);
                }
            }
            cena.filas.add(filaDoQuadro(estados().getPopulating(), dono));
            if (cena.atraso > 0) {
                desenhar(cena, dono, quadro - 1, quadro, corte == 0 ? 0.0f : corte == 1 ? 0.5f : 1.0f, 1.0f);
            }
            virarQuadro();
            if (cena.atraso == 0) {
                desenhar(cena, dono, quadro, quadro, 0, 1.0f);
            }
        }
        int sobras = 0;
        int presas = 0;
        List<String> prontos = new ArrayList<>();
        for (Corpo k : cena.corpos) {
            for (ModelInstance p : k.pecas) {
                sobras += p.renderRefCount;
            }
            prontos.add(k.pronto);
        }
        for (Corpo k : cena.corpos) {
            List<ModelInstance> pecas = new ArrayList<>(k.pecas);
            ModelManager.instance.resetModelInstanceRecurse(pecas.get(0), k.animado);
            for (ModelInstance p : pecas) {
                presas += p.resetAfterRender ? 1 : 0;
            }
        }
        fila().clear();
        return new Resultado(cena.filas, prontos, cena.preparos, cena.pedidos, sobras, presas, GorePreparo.evitados());
    }

    static void nascer(Corpo k, Map<Object, Corpo> dono) throws Exception {
        Corpo feito = corpo(k.numero, k.nasce);
        k.trabalho = feito.trabalho;
        k.animado = feito.animado;
        k.pecas = feito.pecas;
        dono.put(k.trabalho, k);
    }

    static void pedir(Cena cena, Map<Object, Corpo> dono) throws Exception {
        Map<Object, Integer> antes = new IdentityHashMap<>();
        for (Corpo k : dono.values()) {
            antes.put(k, k.pecas.get(0).renderRefCount);
        }
        cena.pedidos++;
        try {
            DeadBodyAtlas.instance.render();
        } finally {
            for (Corpo k : dono.values()) {
                cena.preparos += k.pecas.get(0).renderRefCount - antes.get(k);
            }
        }
    }

    static String filaDoQuadro(SpriteRenderState estado, Map<Object, Corpo> dono) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < estado.numSprites; i++) {
            Corpo k = dono.get(estado.sprite[i].drawer);
            if (k != null) {
                s.append(k.numero).append(' ');
            }
        }
        return s.toString();
    }

    static void desenhar(Cena cena, Map<Object, Corpo> dono, int doQuadro, int agora, float de, float ate) throws Exception {
        if (doQuadro < 0 || cena.semDesenho.contains(doQuadro)) {
            return;
        }
        SpriteRenderState estado = estados().getRendering();
        int total = estado.numSprites;
        for (int i = (int) (total * de); i < (int) (total * ate); i++) {
            Corpo k = dono.get(estado.sprite[i].drawer);
            if (k != null && (int) ler(k.trabalho, "done") != 1 && agora >= k.texturaPronta && k.desenhosEmFalso-- <= 0) {
                Object doEstado = ((Object[]) ler(k.animado, "stateInfos"))[estado.index];
                por(k.trabalho, "done", 1);
                k.pronto = "quadro " + doQuadro + " lugar " + i + " pecas " + ((List<?>) ler(doEstado, "instData")).size();
            }
        }
    }

    static void quadroNovo() {
        IsoCamera.frameState.frameCount++;
        SpriteRenderer.instance.clearSprites();
    }

    static void virarQuadro() {
        SpriteRenderer.instance.pushFrameDown();
        SpriteRenderer.instance.acquireStateForRendering(() -> false).onRendered();
    }

    static void comecar(boolean ligado) throws Exception {
        for (int i = 0; i < 4; i++) {
            quadroNovo();
            virarQuadro();
        }
        fila().clear();
        GorePreparo.zerar();
        GoreChave.ligar(ligado);
    }

    static void terminar() throws Exception {
        comecar(false);
    }

    static Corpo corpo(int numero, int nasce) throws Exception {
        Corpo c = new Corpo();
        c.numero = numero;
        c.nasce = nasce;
        c.trabalho = novoTrabalho.newInstance();
        c.animado = new AnimatedModel();
        c.animado.setAnimate(false);
        por(c.animado, "baseVisual", new HumanVisual(c.animado));
        for (Object s : (Object[]) ler(c.animado, "stateInfos")) {
            por(s, "modelsReady", true);
        }
        por(c.trabalho, "animatedModel", c.animado);
        montar(c);
        return c;
    }

    static void montar(Corpo c) throws Exception {
        por(c.trabalho, "entry", novaEntrada.newInstance());
        por(c.trabalho, "done", 0);
        por(c.trabalho, "renderRefCount", 0);
        c.pecas = new ArrayList<>();
        ModelInstance raiz = ModelManager.instance.newInstance(modelo, null, c.animado.getAnimationPlayer());
        raiz.setOwner(c.animado);
        por(c.animado, "modelInstance", raiz);
        c.pecas.add(raiz);
        for (int i = 1; i < PECAS; i++) {
            ModelInstance roupa = ModelManager.instance.newInstance(modelo, null, c.animado.getAnimationPlayer());
            roupa.matrixModel = raiz;
            roupa.setOwner(c.animado);
            raiz.sub.add(roupa);
            c.pecas.add(roupa);
        }
    }

    static void reusar(Corpo c) throws Exception {
        ModelManager.instance.resetModelInstanceRecurse(c.pecas.get(0), c.animado);
        montar(c);
    }

    static void preparar() throws Exception {
        classeDoTrabalho = Class.forName(TRABALHO.replace('/', '.'));
        novoTrabalho = classeDoTrabalho.getDeclaredConstructor();
        novoTrabalho.setAccessible(true);
        novaEntrada = Class.forName(ATLAS.replace('/', '.') + "$AtlasEntry").getDeclaredConstructor();
        novaEntrada.setAccessible(true);
        String[] nomes = {"Dummy01", "Bip01", "Bip01_Pelvis", "Bip01_Head", "Bip01_L_Foot", "Bip01_R_Foot", "Translation_Data"};
        List<Matrix4f> matrizes = new ArrayList<>();
        HashMap<String, Integer> indices = new HashMap<>();
        for (int i = 0; i < nomes.length; i++) {
            Matrix4f m = new Matrix4f();
            m.setIdentity();
            matrizes.add(m);
            indices.put(nomes[i], i);
        }
        ossos = new SkinningData(new HashMap<>(), matrizes, matrizes, matrizes, Arrays.asList(-1, 0, 1, 2, 2, 2, 0), indices);
        ModelMesh malha = semConstrutor(ModelMesh.class);
        pronto(malha);
        malha.hasVbo = true;
        malha.vb = semConstrutor(VertexBufferObject.class);
        malha.skinningData = ossos;
        modelo = semConstrutor(Model.class);
        fragil = semConstrutor(Model.class);
        for (Model m : new Model[] {modelo, fragil}) {
            pronto(m);
            por(m, "mesh", malha);
            por(m, "tag", m == modelo ? ossos : "sem esqueleto");
        }
        ModelManager.instance.maleModel = modelo;
    }

    static <T> T semConstrutor(Class<T> classe) throws Exception {
        Constructor<?> vazio = sun.reflect.ReflectionFactory.getReflectionFactory().newConstructorForSerialization(classe, Object.class.getDeclaredConstructor());
        return classe.cast(vazio.newInstance());
    }

    static void pronto(Asset recurso) throws Exception {
        Class<?> guardado = Class.forName("zombie.asset.Asset$PRIVATE");
        Constructor<?> fazer = guardado.getDeclaredConstructor(Asset.class);
        fazer.setAccessible(true);
        Object p = fazer.newInstance(recurso);
        por(p, "currentState", Asset.State.READY);
        por(recurso, "priv", p);
    }

    @SuppressWarnings("unchecked")
    static List<Object> fila() throws Exception {
        return (List<Object>) ler(DeadBodyAtlas.instance, "renderJobs");
    }

    static SpriteRendererStates estados() throws Exception {
        return (SpriteRendererStates) ler(SpriteRenderer.instance, "states");
    }

    static long contaDoPonto() throws Exception {
        Field nomes = GoreEncaixe.class.getDeclaredField("NOMES");
        Field contas = GoreEncaixe.class.getDeclaredField("CONTAS");
        nomes.setAccessible(true);
        contas.setAccessible(true);
        int qual = Arrays.asList((String[]) nomes.get(null)).indexOf("preparo");
        long antes = ((long[]) contas.get(null))[qual];
        GoreChave.ligar(false);
        GoreEncaixe.preparoEntra(new Object());
        return ((long[]) contas.get(null))[qual] - antes - 1;
    }

    static Field campo(Class<?> classe, String nome) throws NoSuchFieldException {
        for (Class<?> c = classe; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(nome)) {
                    f.setAccessible(true);
                    return f;
                }
            }
        }
        throw new NoSuchFieldException(classe + "." + nome);
    }

    static Object ler(Object dono, String nome) throws Exception {
        return campo(dono.getClass(), nome).get(dono);
    }

    static void por(Object dono, String nome, Object valor) throws Exception {
        campo(dono.getClass(), nome).set(dono, valor);
    }

    static String local(Method m) {
        for (Annotation[] anotacoes : m.getParameterAnnotations()) {
            for (Annotation a : anotacoes) {
                if (a instanceof Patch.Local l) {
                    return l.value();
                }
            }
        }
        return null;
    }

    static List<CodeElement> codigo(String dono, String metodo, String tipo) throws Exception {
        List<CodeElement> c = new ArrayList<>();
        int achados = 0;
        try (InputStream in = ClassLoader.getSystemResourceAsStream(dono + ".class")) {
            for (MethodModel m : ClassFile.of().parse(in.readAllBytes()).methods()) {
                if (m.methodName().equalsString(metodo) && m.methodType().equalsString(tipo) && m.code().isPresent()) {
                    achados++;
                    m.code().get().forEach(c::add);
                }
            }
        }
        conferir("metodo_" + dono.substring(dono.lastIndexOf('/') + 1) + "." + metodo, achados == 1, "achados=" + achados);
        return c;
    }

    static int chamadas(List<CodeElement> c, String dono, String nome) {
        int n = 0;
        for (CodeElement e : c) {
            if (e instanceof InvokeInstruction i && i.owner().asInternalName().equals(dono) && i.name().equalsString(nome)) {
                n++;
            }
        }
        return n;
    }

    static void conferir(String nome, boolean passou, String detalhe) {
        System.out.println((passou ? "PASS " : "FALHA ") + nome + (detalhe.isEmpty() ? "" : " " + detalhe));
        if (!passou) {
            falhas++;
        }
    }
}
