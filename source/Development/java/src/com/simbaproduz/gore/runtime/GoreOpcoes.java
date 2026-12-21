package com.simbaproduz.gore.runtime;

import se.krka.kahlua.vm.KahluaTable;

public final class GoreOpcoes {
    static final int FORCA_PADRAO = 2;
    static final int MANCHAS_PADRAO = 2;
    static final int RASTRO_PADRAO = 90;
    static final int CHANCE_DO_PISAO_PADRAO = 40;
    private static volatile boolean quedas = true;
    private static volatile boolean desmembramento = true;
    private static volatile boolean sangue = true;
    private static volatile boolean reacao = true;
    private static volatile boolean membros = true;
    private static volatile boolean decapitacao = true;
    private static volatile boolean feridas = true;
    private static volatile boolean derrubadas = true;
    private static volatile boolean cadaverNaPose = true;
    private static volatile boolean atropelo = false;
    private static volatile boolean pisaoAbreCabeca = true;
    private static volatile int chanceDoPisao = CHANCE_DO_PISAO_PADRAO;
    private static volatile int forcaDoCorte = FORCA_PADRAO;
    private static volatile int quantidadeDeManchas = MANCHAS_PADRAO;
    private static volatile float volumeDoBaque = 1.0f;
    private static volatile boolean desmembramentoPedido = true;
    private static volatile boolean aplicado;

    private GoreOpcoes() {
    }

    static String contagem() {
        return "opcao_quedas=" + quedas + " opcao_desmembramento=" + desmembramento + " opcao_sangue=" + sangue
                + " opcao_reacao=" + reacao + " opcao_membros=" + membros + " opcao_decapitacao=" + decapitacao
                + " opcao_feridas=" + feridas + " opcao_derrubadas=" + derrubadas + " opcao_cadaver_na_pose=" + cadaverNaPose
                + " opcao_atropelo=" + atropelo + " opcao_forca_do_corte=" + forcaDoCorte + " opcao_manchas=" + quantidadeDeManchas
                + " opcao_volume_do_baque=" + volumeDoBaque + " opcao_pisao_abre_cabeca=" + pisaoAbreCabeca + " opcao_chance_do_pisao=" + chanceDoPisao;
    }

    static void aplicar(boolean comQuedas, boolean comDesmembramento, boolean comSangue, boolean comReacao) {
        boolean comCortes = cortesNesteComputador(comDesmembramento, GoreRede.solo(), !GoreCorteVisivel.podeDesenhar());
        desmembramentoPedido = comDesmembramento;
        aplicado = true;
        quedas = comQuedas;
        desmembramento = comCortes;
        sangue = comSangue;
        reacao = comReacao;
        GoreGolpe.ligarQuedaAnimada(comQuedas);
        GoreCorte.desligar(!comCortes);
        GorePendurado.ligar(comCortes && membros);
        GoreTextura.ligado = comCortes;
        GoreSangue.desligar(!comSangue);
        GoreManchas.ligar(comSangue);
        GoreGotas.ligar(comSangue);
        GoreImpacto.ligar(comReacao);
    }

    static boolean cortesNesteComputador(boolean comDesmembramento, boolean solo, boolean semDesenhoDoCorte) {
        return comDesmembramento && !(solo && semDesenhoDoCorte);
    }

    static void conferirCortes() {
        if (aplicado && cortesNesteComputador(desmembramentoPedido, GoreRede.solo(), !GoreCorteVisivel.podeDesenhar()) != desmembramento) {
            aplicar(quedas, desmembramentoPedido, sangue, reacao);
        }
    }

    static void aplicarSandbox(KahluaTable t) {
        membros = logico(t, "Membros", true);
        decapitacao = logico(t, "Decapitacao", true);
        feridas = logico(t, "Feridas", true);
        forcaDoCorte = inteiro(t, "ForcaDoCorte", 1, 3, FORCA_PADRAO);
        derrubadas = logico(t, "Derrubadas", true);
        cadaverNaPose = logico(t, "CadaverNaPose", true);
        atropelo = logico(t, "Atropelo", false);
        pisaoAbreCabeca = logico(t, "PisaoAbreCabeca", true);
        chanceDoPisao = inteiro(t, "ChanceEstouroPisao", 0, 100, CHANCE_DO_PISAO_PADRAO);
        quantidadeDeManchas = inteiro(t, "QuantidadeDeManchas", 1, 3, MANCHAS_PADRAO);
        GorePendurado.ligar(desmembramento && membros);
        GoreManchas.configurar(inteiro(t, "RastroSegundos", 0, 180, RASTRO_PADRAO), logico(t, "ManchasNaParede", true),
                inteiro(t, "TetoManchasPorSegundo", 5, 200, GoreManchas.TETO_POR_SEGUNDO_PADRAO));
        GoreEvento.tetoPorSegundo(inteiro(t, "TetoEventosPorSegundo", 10, 300, GoreEvento.TETO_POR_SEGUNDO_PADRAO));
        GorePegada.ligar(logico(t, "Pegadas", true));
    }

    static void aplicarJogador(KahluaTable t) {
        float fatorDeSangue = inteiro(t, "SangueQueVejo", 0, 200, 100) / 100.0f;
        GoreSangue.fatorDeSangue(fatorDeSangue);
        GoreGotas.fatorDeGotas(fatorDeSangue);
        GoreSangue.jorroDoJogador(logico(t, "Jorro", true));
        GoreGotas.pedacoNoChaoSegundos(inteiro(t, "PedacinhosNoChao", 5, 60, 25));
        GoreImpacto.ganho(GoreImpacto.GANHO_PADRAO * (inteiro(t, "ReacaoQueVejo", 0, 150, 100) / 100.0f));
        GoreSombra.sombraDoPedaco(logico(t, "SombraDosPedacos", true));
        volumeDoBaque = inteiro(t, "VolumeDoBaque", 0, 100, 100) / 100.0f;
    }

    static boolean logico(KahluaTable t, String chave, boolean padrao) {
        return t.rawget(chave) instanceof Boolean valor ? valor : padrao;
    }

    static int inteiro(KahluaTable t, String chave, int minimo, int maximo, int padrao) {
        if (!(t.rawget(chave) instanceof Number numero) || Double.isNaN(numero.doubleValue())) {
            return padrao;
        }
        return (int) Math.max(minimo, Math.min(maximo, Math.round(numero.doubleValue())));
    }

    static boolean corteLiberado(String corte) {
        return "pescoco".equals(corte) ? decapitacao : membros;
    }

    static boolean marcaLiberada(String item) {
        if (item == null) {
            return true;
        }
        return item.contains("_cabeca_") || item.contains("_pescoco_") ? decapitacao : membros;
    }

    static boolean precisaDoEvento() {
        return precisaDoEvento(quedas, derrubadas, sangue, reacao);
    }

    static boolean precisaDoEvento(boolean comQuedas, boolean comDerrubadas, boolean comSangue, boolean comReacao) {
        return comQuedas || comDerrubadas || comSangue || comReacao;
    }

    static boolean feridas() {
        return feridas;
    }

    static boolean derrubadas() {
        return derrubadas;
    }

    static boolean cadaverNaPose() {
        return cadaverNaPose;
    }

    static boolean atropelo() {
        return atropelo;
    }

    static boolean pisaoAbreCabeca() {
        return pisaoAbreCabeca;
    }

    static int chanceDoPisao() {
        return chanceDoPisao;
    }

    static float fatorDoCorte() {
        return switch (forcaDoCorte) {
            case 1 -> 1.5f;
            case 3 -> 0.5f;
            default -> 1.0f;
        };
    }

    static final float DENSIDADE_NO_JOGO = 1.0f;

    static float fatorDasManchas() {
        return fatorDaOpcao() * (GoreSangueArte.chaoDoJogo() ? DENSIDADE_NO_JOGO : 1.0f);
    }

    static float fatorDaOpcao() {
        return switch (quantidadeDeManchas) {
            case 1 -> 0.5f;
            case 3 -> 1.6f;
            default -> 1.0f;
        };
    }

    static int escalarManchas(int quantas) {
        return Math.max(0, Math.round(quantas * fatorDasManchas()));
    }

    static float volumeDoBaque() {
        return volumeDoBaque;
    }
}
