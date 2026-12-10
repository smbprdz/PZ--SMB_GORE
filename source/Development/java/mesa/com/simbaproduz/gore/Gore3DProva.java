package com.simbaproduz.gore;

import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import me.zed_0xff.zombie_buddy.Patch;

public final class Gore3DProva {
    private static final Map<String, Integer> CASAM_MAIS_DE_UM = Map.of("LerShader", 2);
    private static int falhas;

    private Gore3DProva() {
    }

    public static void main(String[] args) throws Exception {
        ClassLoader carregador = Gore3DProva.class.getClassLoader();
        List<String> nomes = new ArrayList<>();
        try (JarFile jar = new JarFile(args[0])) {
            Enumeration<JarEntry> itens = jar.entries();
            while (itens.hasMoreElements()) {
                String nome = itens.nextElement().getName();
                if (nome.startsWith("com/simbaproduz/gore/vp/") && nome.endsWith(".class") && !nome.contains("$")) {
                    nomes.add(nome.substring(0, nome.length() - 6).replace('/', '.'));
                }
            }
        }
        int patches = 0;
        for (String nome : nomes.stream().sorted().toList()) {
            Class<?> classe = Class.forName(nome, false, carregador);
            Patch anotacao = classe.getAnnotation(Patch.class);
            if (anotacao == null) {
                continue;
            }
            patches++;
            Class<?> alvo;
            try {
                alvo = Class.forName(anotacao.className(), false, carregador);
            } catch (ClassNotFoundException erro) {
                conferir(classe.getSimpleName(), false, "alvo ausente " + anotacao.className());
                continue;
            }
            List<String> casam = GoreEntrada.casam(classe, anotacao, alvo);
            conferir(classe.getSimpleName(), casam.size() == CASAM_MAIS_DE_UM.getOrDefault(classe.getSimpleName(), 1), anotacao.className() + "." + anotacao.methodName() + " " + casam);
        }
        conferir("patches_na_camada", patches == Integer.parseInt(args[1]), "patches=" + patches);
        System.out.println(falhas == 0 ? "GORE3D_MESA_PASS patches=" + patches : "GORE3D_MESA_FALHOU falhas=" + falhas);
        if (falhas != 0) {
            System.exit(1);
        }
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA3D|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
