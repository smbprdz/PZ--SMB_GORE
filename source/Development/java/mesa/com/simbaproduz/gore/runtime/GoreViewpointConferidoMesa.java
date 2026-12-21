package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public final class GoreViewpointConferidoMesa {
    private static int falhas;

    private GoreViewpointConferidoMesa() {
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args[1];
        try (URLClassLoader viewpoint = new URLClassLoader(new URL[] {Path.of(args[0]).toUri().toURL()}, null)) {
            String diferenca = GoreViewpointConferido.diferenca(viewpoint, GoreViewpointConferido.CLASSES);
            conferir("classes_conferidas", diferenca.isEmpty(), GoreViewpointConferido.CLASSES.size() + " classes " + (diferenca.isEmpty() ? "iguais" : diferenca));
            for (Map.Entry<String, String> e : new TreeMap<>(GoreCamada3D.TEXTOS).entrySet()) {
                String lido;
                try (InputStream entrada = viewpoint.getResourceAsStream("viewpoint/shaders/" + e.getKey())) {
                    lido = entrada == null ? null : GoreCamada3D.hash(new String(entrada.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                }
                conferir("shader_" + e.getKey(), e.getValue().equals(lido), lido == null ? "ausente" : GoreViewpointConferido.curto(lido));
            }
            Map<String, String> trocada = new TreeMap<>(GoreViewpointConferido.CLASSES);
            String alvo = "viewpoint.render.ModelDraws";
            trocada.put(alvo, "0".repeat(64));
            String linha = GoreViewpointConferido.diferenca(viewpoint, trocada);
            conferir("classe_diferente_diz_qual", linha.startsWith("classe " + alvo + ": lido ") && linha.endsWith(", esperado 000000000000"), linha);
            Map<String, String> ausente = new TreeMap<>(GoreViewpointConferido.CLASSES);
            ausente.put("viewpoint.render.NaoExiste", "1".repeat(64));
            String linhaAusente = GoreViewpointConferido.diferenca(viewpoint, ausente);
            conferir("classe_ausente_diz_qual", linhaAusente.equals("classe viewpoint.render.NaoExiste ausente (esperado 111111111111)"), linhaAusente);
            String porque = "Viewpoint 9.9.9 nao conferido: " + linha;
            conferir("janela_de_hoje_para_classe", "versao".equals(GoreCamada3D.tipoDoMotivo(porque)), porque);
            String doShader = GoreCamada3D.shaderDiferente("model.vert", "a".repeat(64), GoreCamada3D.TEXTOS.get("model.vert"));
            conferir("janela_de_hoje_para_shader", "outro_mod".equals(GoreCamada3D.tipoDoMotivo(doShader)), doShader);
        }
        System.out.println(falhas == 0 ? "MESA_VIEWPOINT_CONFERIDO_PASS viewpoint=" + rotulo : "MESA_VIEWPOINT_CONFERIDO_FALHOU viewpoint=" + rotulo + " falhas=" + falhas);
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
