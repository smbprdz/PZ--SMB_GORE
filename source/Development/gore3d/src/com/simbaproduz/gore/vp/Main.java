package com.simbaproduz.gore.vp;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        String versao = Ponte.versaoDoViewpoint();
        String camada = versao == null ? "esperando_o_viewpoint" : Ponte.iniciar();
        System.out.println(Ponte.PREFIXO + "jar carregado pelo ZombieBuddy; Viewpoint " + (versao == null ? "ausente" : versao) + "; camada "
                + camada);
    }
}
