package com.simbaproduz.gore.runtime;

public final class GoreCorteVisivelMesa {
    private static int falhas;

    private GoreCorteVisivelMesa() {
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args[0];
        String viewpoint = args[1];
        conferir("chaves_como_entregues", GoreCorteVisivel.CHAVE_OPENGL_ABAIXO_DA_33 && GoreCorteVisivel.CHAVE_SHADER_RECUSADO
                && GoreCorteVisivel.CHAVE_VIEWPOINT_NAO_CONFERIDO, "opengl=ligada shader=ligada viewpoint=ligada");
        String[] nomes = {"opengl", "shader", "viewpoint"};
        String[] motivos = {GoreCorteVisivel.OPENGL_ABAIXO_DA_33, GoreCorteVisivel.SHADER_RECUSADO, GoreCorteVisivel.VIEWPOINT_NAO_CONFERIDO};
        for (int k = 0; k < 3; k++) {
            for (boolean chave : new boolean[] {true, false}) {
                for (boolean condicao : new boolean[] {true, false}) {
                    boolean[] c = new boolean[3];
                    boolean[] v = new boolean[3];
                    c[k] = chave;
                    v[k] = condicao;
                    String lido = GoreCorteVisivel.motivoPelasChaves(c[0], c[1], c[2], v[0], v[1], v[2]);
                    String esperado = chave && condicao ? motivos[k] : "";
                    conferir(nomes[k] + "_chave_" + (chave ? "ligada" : "desligada") + "_condicao_" + (condicao ? "verdadeira" : "falsa"),
                            esperado.equals(lido), "lido=" + (lido.isEmpty() ? "-" : lido));
                }
            }
        }
        conferir("ordem_opengl_primeiro", GoreCorteVisivel.OPENGL_ABAIXO_DA_33.equals(GoreCorteVisivel.motivoPelasChaves(true, true, true, true, true, true)), "");
        conferir("ordem_shader_antes_do_viewpoint", GoreCorteVisivel.SHADER_RECUSADO.equals(GoreCorteVisivel.motivoPelasChaves(true, true, true, false, true, true)), "");
        conferir("viewpoint_regra_ausente", !GoreCorteVisivel.naoConferido(false, null) && !GoreCorteVisivel.naoConferido(false, "classe x ausente"), "");
        conferir("viewpoint_regra_presente_conferido", !GoreCorteVisivel.naoConferido(true, null), "");
        conferir("viewpoint_regra_presente_diferente", GoreCorteVisivel.naoConferido(true, "classe viewpoint.world.Flames: lido a, esperado b"), "");
        boolean naoConferido = GoreCorteVisivel.viewpointNaoConferido();
        boolean esperadoNaoConferido = "diferente".equals(viewpoint);
        conferir("viewpoint_nesta_jvm_" + viewpoint + "_sem_gore3d", naoConferido == esperadoNaoConferido && !GoreCamada3D.ligada(),
                "presente=" + GoreCorteVisivel.viewpointPresente() + " nao_conferido=" + naoConferido + " camada_ligada=" + GoreCamada3D.ligada()
                        + " diferente=" + (GoreCorteVisivel.viewpointPresente() ? GoreViewpointConferido.diferente() : "-"));
        conferir("viewpoint_nesta_jvm_" + viewpoint + "_regra", GoreCorteVisivel.podeDesenhar() == !esperadoNaoConferido, GoreCorteVisivel.contagem());
        conferir("shader_do_jogo_vert", "basiceffect.vert".equals(GoreCorteLivre.doJogo("media/shaders/basicEffect.vert")), "");
        conferir("shader_do_jogo_barra_invertida", "basiceffect.frag".equals(GoreCorteLivre.doJogo("media\\shaders\\basicEffect.frag")), "");
        conferir("shader_do_jogo_estatico", "basiceffect_static.vert".equals(GoreCorteLivre.doJogo("media/shaders/basicEffect_static.vert")), "");
        conferir("shader_de_outro_mod_mesmo_nome", GoreCorteLivre.doJogo("media/shaders/outromod/basicEffect.vert") == null
                && GoreCorteLivre.doJogo("basicEffect.vert") == null && GoreCorteLivre.doJogo("media/shaders/basicEffect_instanced.vert") == null, "");
        String texto = "#version 330\nvoid main()\n{\n}\n";
        conferir("shader_de_outro_mod_nao_e_editado", GoreCorteLivre.shader(texto, "media/shaders/outromod/basicEffect.vert") == texto, "");
        conferir("recusa_unidade_do_gore_nao_compilou", GoreCorteVisivel.RECUSA.equals(GoreCorteVisivel.decidir(true, true, true, false)), "");
        conferir("prova_outra_unidade_ou_ligacao", GoreCorteVisivel.PROVAR_SEM_O_GORE.equals(GoreCorteVisivel.decidir(true, false, true, false)), "");
        conferir("prova_sem_o_gore_ligou_e_recusa", GoreCorteVisivel.RECUSA.equals(GoreCorteVisivel.decidir(false, false, false, true)), "");
        conferir("prova_sem_o_gore_falhou_nao_e_do_gore", GoreCorteVisivel.NAO_E_DO_GORE.equals(GoreCorteVisivel.decidir(false, false, true, true)), "");
        conferir("programa_sem_unidade_do_gore_nao_dispara", "".equals(GoreCorteVisivel.decidir(false, false, true, false)), "");
        conferir("programa_do_gore_que_ligou_nao_dispara", "".equals(GoreCorteVisivel.decidir(true, false, false, false)), "");
        conferir("pc_sem_recusa_nao_volta_ao_vanilla", !GoreCorteVisivel.voltarAoShaderDoJogo(), "");
        conferir("solo_sem_desenho_desliga_o_corte", !GoreOpcoes.cortesNesteComputador(true, true, true), "");
        conferir("solo_com_desenho_mantem_o_corte", GoreOpcoes.cortesNesteComputador(true, true, false), "");
        conferir("cliente_mp_segue_o_servidor", GoreOpcoes.cortesNesteComputador(true, false, true), "");
        conferir("opcao_desligada_continua_desligada", !GoreOpcoes.cortesNesteComputador(false, true, false), "");
        conferir("aviso_corte_calado_sem_desenho", "".equals(GoreVigia.paraOAviso("corte|outro", false)) && "".equals(GoreVigia.paraOAviso("corte|viewpoint", false))
                && "".equals(GoreVigia.paraOAviso("corte|camada", false)), "");
        conferir("aviso_corte_fala_com_desenho", "corte|outro".equals(GoreVigia.paraOAviso("corte|outro", true)), "");
        conferir("aviso_sangue_fala_sem_desenho", "sangue|pzopt".equals(GoreVigia.paraOAviso("sangue|pzopt", false))
                && "sangue|outro".equals(GoreVigia.paraOAviso("sangue|outro", false)), "");
        conferir("aviso_sangue_fala_com_desenho", "sangue|pzopt".equals(GoreVigia.paraOAviso("sangue|pzopt", true)), "");
        conferir("aviso_vazio_fica_vazio", "".equals(GoreVigia.paraOAviso("", false)) && "".equals(GoreVigia.paraOAviso("", true)), "");
        conferir("janelas_sao_as_de_hoje", "UI_SMB_GORE_CorteForaDoShader".equals(GoreCorteVisivel.JANELA_DO_SHADER)
                && "UI_SMB_GORE_VigiaCorteCamadaVersao".equals(GoreCorteVisivel.JANELA_DO_VIEWPOINT), "");
        Class<?> unidade = Class.forName("zombie.core.opengl.ShaderUnit", false, GoreCorteVisivelMesa.class.getClassLoader());
        Class<?> programa = Class.forName("zombie.core.opengl.ShaderProgram", false, GoreCorteVisivelMesa.class.getClassLoader());
        conferir("membros_lidos_existem_" + rotulo, unidade.getDeclaredField("glId").getType() == int.class
                && unidade.getDeclaredField("parentProgram").getType() == programa && unidade.getMethod("getFileName").getReturnType() == String.class
                && programa.getDeclaredField("compileFailed").getType() == boolean.class && programa.getDeclaredMethod("onShaderFileChanged") != null
                && programa.getMethod("getName").getReturnType() == String.class && programa.getMethod("getLogInfo", int.class).getReturnType() == String.class
                && programa.getMethod("compile") != null && unidade.getMethod("compile").getReturnType() == boolean.class, rotulo);
        System.out.println(falhas == 0 ? "MESA_CORTE_VISIVEL_PASS build=" + rotulo + " viewpoint=" + viewpoint
                : "MESA_CORTE_VISIVEL_FALHOU build=" + rotulo + " viewpoint=" + viewpoint + " falhas=" + falhas);
        if (falhas != 0) {
            System.exit(1);
        }
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
