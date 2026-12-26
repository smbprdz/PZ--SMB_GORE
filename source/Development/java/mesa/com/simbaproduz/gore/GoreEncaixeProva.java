package com.simbaproduz.gore;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import me.zed_0xff.zombie_buddy.Patch;

public final class GoreEncaixeProva {
    private static int falhas;

    private GoreEncaixeProva() {
    }

    static final class SemClasse {
        @Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$NaoExiste", methodName = "renderMain", strictMatch = true)
        static final class GorePatchPreparo {
            @Patch.OnEnter
            static void entrar(@Patch.This Object trabalho) {
            }
        }

        @Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$NaoExiste", methodName = "renderMain", strictMatch = true)
        static final class GorePatchCarta {
            @Patch.OnEnter
            static void entrar(@Patch.This Object trabalho) {
            }
        }
    }

    static final class SemMetodo {
        @Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob", methodName = "naoExiste", strictMatch = true)
        static final class GorePatchPreparo {
            @Patch.OnEnter
            static void entrar(@Patch.This Object trabalho) {
            }
        }

        @Patch(className = "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob", methodName = "naoExiste", strictMatch = true)
        static final class GorePatchCarta {
            @Patch.OnEnter
            static void entrar(@Patch.This Object trabalho) {
            }
        }
    }

    private static String faltaCom(Class<?> patch) {
        StringBuilder falta = new StringBuilder();
        GoreEntrada.conferirPatches(falta, List.of(patch), true, null);
        return falta.toString().trim();
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args[0];
        List<Class<?>> patches = GoreEntrada.patchesDoJar(GoreEncaixeProva.class.getClassLoader());
        conferir("patches_no_jar", patches.size() == Integer.parseInt(args[1]), "patches=" + patches.size());
        for (boolean cliente : new boolean[] {true, false}) {
            StringBuilder falta = new StringBuilder();
            Map<String, List<String>> casados = GoreEntrada.conferirPatches(falta, patches, cliente, new TreeMap<>());
            for (Map.Entry<String, List<String>> e : casados.entrySet()) {
                int esperado = GoreEntrada.CASAM_MAIS_DE_UM.getOrDefault(e.getKey(), 1);
                conferir((cliente ? "cliente_" : "servidor_") + e.getKey(), e.getValue().size() == esperado, e.getValue().toString());
            }
            conferir((cliente ? "cliente" : "servidor") + "_sem_falta", falta.length() == 0, falta.toString());
            falta.setLength(0);
            Object[] campos = GoreEntrada.conferirCampos(falta, cliente);
            conferir((cliente ? "cliente" : "servidor") + "_campos", falta.length() == 0 && campos.length == 13, falta.toString());
        }
        for (String classe : new String[] {"zombie.characters.IsoZombie", "zombie.iso.IsoFloorBloodSplat", "zombie.iso.IsoChunk", "zombie.iso.IsoObject"}) {
            for (String nome : new String[] {"lastRemoteUpdate", "type", "floorBloodSplats", "wallBloodSplats"}) {
                try {
                    Field f = Class.forName(classe, false, GoreEncaixeProva.class.getClassLoader()).getField(nome);
                    System.out.println("MESA|campo_publico|" + classe + "." + f.getName() + "|ok");
                } catch (NoSuchFieldException erro) {
                    continue;
                }
            }
        }
        conferir("opcional_sem_classe_nao_para_o_gore", faltaCom(SemClasse.GorePatchPreparo.class).isEmpty(), faltaCom(SemClasse.GorePatchPreparo.class));
        conferir("opcional_sem_metodo_nao_para_o_gore", faltaCom(SemMetodo.GorePatchPreparo.class).isEmpty(), faltaCom(SemMetodo.GorePatchPreparo.class));
        conferir("exigido_sem_classe_para_o_gore", faltaCom(SemClasse.GorePatchCarta.class).equals("classe_NaoExiste"), faltaCom(SemClasse.GorePatchCarta.class));
        conferir("exigido_sem_metodo_para_o_gore", faltaCom(SemMetodo.GorePatchCarta.class).equals("metodo_RenderJob.naoExiste:0"),
                faltaCom(SemMetodo.GorePatchCarta.class));
        System.out.println(falhas == 0 ? "GORE_ENCAIXE_MESA_PASS build=" + rotulo + " patches=" + patches.size()
                : "GORE_ENCAIXE_MESA_FALHOU build=" + rotulo + " falhas=" + falhas);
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
