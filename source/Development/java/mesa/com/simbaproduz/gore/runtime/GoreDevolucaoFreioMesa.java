package com.simbaproduz.gore.runtime;

import com.simbaproduz.gore.GoreEncaixe;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.List;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombiner;

public final class GoreDevolucaoFreioMesa {
    static final String LINHA = "[SMB GORE] devolucao da textura antiga desligada (";
    private static int falhas;
    private static PrintStream real;
    private static ByteArrayOutputStream captura;

    static final class TexturaQueFalha extends Texture {
        private static final long serialVersionUID = 1L;
        int perguntas;

        @Override
        public boolean isDestroyed() {
            perguntas++;
            throw new IllegalStateException("isDestroyed recusado");
        }
    }

    record Volta(Object antiga, Throwable lancado) {
    }

    private GoreDevolucaoFreioMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        String modo = argumentos.length > 1 ? argumentos[1] : "?";
        real = System.out;
        if (modo.equals("entrada")) {
            entrada();
        } else if (modo.equals("saida")) {
            saidaPeloEstoque();
            saidaPelaTextura();
        } else {
            conferir("modo_conhecido", false, modo);
        }
        GoreChave.ligar(false);
        GoreDevolucao.zerar();
        if (falhas == 0) {
            real.println("MESA_FREIO_PASS " + rotulo + " " + modo);
        } else {
            real.println("MESA_FREIO_FALHOU " + rotulo + " " + modo + " falhas=" + falhas);
            System.exit(1);
        }
    }

    static void entrada() throws Exception {
        conferir("entrada_carregador_de_teste_e_o_do_sistema", ClassLoader.getSystemClassLoader() instanceof GoreCarregadorQueFalha,
                String.valueOf(ClassLoader.getSystemClassLoader()));
        Texture velha = textura();
        Texture nova = textura();
        SmartTexture composta = new SmartTexture();
        comecar(true);
        composta.result = velha;
        Volta v = recompor(composta, nova);
        conferir("entrada_erro_aconteceu_na_procura_da_classe", GoreCarregadorQueFalha.recusas >= 1, "recusas=" + GoreCarregadorQueFalha.recusas);
        conferir("entrada_nada_lancado_ao_jogo", v.lancado() == null, String.valueOf(v.lancado()));
        conferir("entrada_nao_guardou_a_antiga", v.antiga() == null, "");
        conferir("entrada_desligou", GoreDevolucao.parada() && GoreDevolucao.estado().equals("parada:antes_IllegalStateException"),
                GoreDevolucao.estado());
        conferir("entrada_contou_a_falha", GoreDevolucao.contagem().contains(" devolucao_falhas=1"), GoreDevolucao.contagem());
        conferir("entrada_result_do_jogo_intacto", composta.result == nova, "");
        conferir("entrada_antiga_intacta", !destruida(velha) && !noEstoque(velha) && GoreDevolucao.devolvidas() == 0, "");
        int recusas = GoreCarregadorQueFalha.recusas;
        Texture outra = textura();
        Volta depois = recompor(composta, outra);
        conferir("entrada_fica_desligada", depois.lancado() == null && depois.antiga() == null && composta.result == outra && !destruida(nova)
                && !noEstoque(nova) && GoreDevolucao.devolvidas() == 0 && GoreDevolucao.contagem().contains(" devolucao_falhas=1")
                && GoreCarregadorQueFalha.recusas == recusas, GoreDevolucao.contagem());
        conferir("entrada_linha_no_console_uma_vez", linhas() == 1, "linhas=" + linhas());
        terminar();
        semConserto("entrada", textura());
    }

    static void saidaPeloEstoque() throws Exception {
        Texture velha = textura();
        Texture nova = textura();
        SmartTexture composta = new SmartTexture();
        comecar(true);
        composta.result = velha;
        Object antiga = GoreEncaixe.calculoEntra(composta);
        conferir("saida_estoque_entrada_guardou_a_antiga", antiga == velha, "");
        Object estranho = new Object();
        lista().add(estranho);
        Throwable lancado = null;
        try {
            composta.result = nova;
            GoreEncaixe.calculoSai(composta, antiga);
        } catch (Throwable erro) {
            lancado = erro;
        } finally {
            lista().remove(estranho);
        }
        conferir("saida_estoque_nada_lancado_ao_jogo", lancado == null, String.valueOf(lancado));
        conferir("saida_estoque_desligou", GoreDevolucao.parada() && GoreDevolucao.estado().equals("parada:depois_IllegalArgumentException"),
                GoreDevolucao.estado());
        conferir("saida_estoque_contou_a_falha", GoreDevolucao.contagem().contains(" devolucao_falhas=1"), GoreDevolucao.contagem());
        conferir("saida_estoque_result_do_jogo_intacto", composta.result == nova, "");
        conferir("saida_estoque_antiga_intacta", !destruida(velha) && !noEstoque(velha) && GoreDevolucao.devolvidas() == 0, "");
        Texture outra = textura();
        Volta depois = recompor(composta, outra);
        conferir("saida_estoque_fica_desligada", depois.lancado() == null && depois.antiga() == null && composta.result == outra
                && !destruida(nova) && !noEstoque(nova) && GoreDevolucao.devolvidas() == 0, GoreDevolucao.contagem());
        conferir("saida_estoque_linha_no_console_uma_vez", linhas() == 1, "linhas=" + linhas());
        terminar();
        semConserto("saida_estoque", textura());
    }

    static void saidaPelaTextura() throws Exception {
        TexturaQueFalha velha = new TexturaQueFalha();
        medir(velha);
        Texture nova = textura();
        SmartTexture composta = new SmartTexture();
        comecar(true);
        composta.result = velha;
        Volta v = recompor(composta, nova);
        conferir("saida_textura_erro_aconteceu_na_conferencia_da_antiga", velha.perguntas >= 1, "perguntas=" + velha.perguntas);
        conferir("saida_textura_nada_lancado_ao_jogo", v.lancado() == null, String.valueOf(v.lancado()));
        conferir("saida_textura_desligou", GoreDevolucao.parada() && GoreDevolucao.estado().equals("parada:depois_IllegalStateException"),
                GoreDevolucao.estado());
        conferir("saida_textura_contou_a_falha", GoreDevolucao.contagem().contains(" devolucao_falhas=1"), GoreDevolucao.contagem());
        conferir("saida_textura_result_do_jogo_intacto", composta.result == nova, "");
        conferir("saida_textura_antiga_intacta", !destruida(velha) && !noEstoque(velha) && GoreDevolucao.devolvidas() == 0, "");
        Texture outra = textura();
        Volta depois = recompor(composta, outra);
        conferir("saida_textura_fica_desligada", depois.lancado() == null && depois.antiga() == null && composta.result == outra
                && !destruida(nova) && !noEstoque(nova) && GoreDevolucao.devolvidas() == 0, GoreDevolucao.contagem());
        conferir("saida_textura_linha_no_console_uma_vez", linhas() == 1, "linhas=" + linhas());
        terminar();
    }

    static void semConserto(String caso, Texture velha) throws Exception {
        Texture nova = textura();
        SmartTexture composta = new SmartTexture();
        comecar(false);
        composta.result = velha;
        Volta v = recompor(composta, nova);
        conferir(caso + "_igual_ao_jogo_sem_conserto", v.lancado() == null && v.antiga() == null && composta.result == nova && !destruida(velha)
                && !noEstoque(velha) && linhas() == 0, "");
        terminar();
    }

    static Volta recompor(SmartTexture composta, Texture nova) {
        Object antiga = null;
        Throwable lancado = null;
        try {
            antiga = GoreEncaixe.calculoEntra(composta);
            composta.result = nova;
            GoreEncaixe.calculoSai(composta, antiga);
        } catch (Throwable erro) {
            lancado = erro;
        }
        return new Volta(antiga, lancado);
    }

    static void comecar(boolean ligado) {
        GoreDevolucao.zerar();
        GoreChave.ligar(ligado);
        captura = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captura, true, StandardCharsets.UTF_8));
    }

    static void terminar() {
        System.setOut(real);
        String texto = captura.toString(StandardCharsets.UTF_8);
        if (!texto.isEmpty()) {
            real.print("CONSOLE " + texto);
        }
    }

    static int linhas() {
        String texto = captura.toString(StandardCharsets.UTF_8);
        int n = 0;
        for (int i = texto.indexOf(LINHA); i >= 0; i = texto.indexOf(LINHA, i + 1)) {
            n++;
        }
        return n;
    }

    static Texture textura() throws Exception {
        Texture t = new Texture();
        medir(t);
        return t;
    }

    static void medir(Texture t) throws Exception {
        for (String nome : new String[] {"width", "height"}) {
            Field f = Texture.class.getDeclaredField(nome);
            f.setAccessible(true);
            f.setInt(t, 256);
        }
    }

    static boolean destruida(Texture t) throws Exception {
        Field f = Texture.class.getDeclaredField("destroyed");
        f.setAccessible(true);
        return f.getBoolean(t);
    }

    static boolean noEstoque(Texture t) throws Exception {
        Class<?> doEstoque = Class.forName("zombie.core.textures.TextureCombiner$CombinerFBO");
        Field texturas = doEstoque.getDeclaredField("textures");
        texturas.setAccessible(true);
        for (Object tamanho : lista()) {
            if (doEstoque.isInstance(tamanho)) {
                for (Object guardada : (ArrayDeque<?>) texturas.get(tamanho)) {
                    if (guardada == t) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static List<Object> lista() throws Exception {
        Field f = TextureCombiner.class.getDeclaredField("fboPool");
        f.setAccessible(true);
        return (List<Object>) f.get(TextureCombiner.instance);
    }

    static void conferir(String nome, boolean passou, String detalhe) {
        PrintStream saida = real != null ? real : System.out;
        saida.println((passou ? "PASS " : "FALHA ") + nome + (detalhe.isEmpty() ? "" : " " + detalhe));
        if (!passou) {
            falhas++;
        }
    }
}
