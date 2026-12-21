package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeSet;

final class GoreViewpointConferido {
    static final int CURTO = 12;
    static final String CLASSE_DA_VERSAO = "viewpoint.platform.Build";
    static final Map<String, String> CLASSES = Map.ofEntries(
            Map.entry("viewpoint.core.Frame", "c8680e44de376f822d383ba5a20380ad9b7ed267b40d29908c817266195381ef"),
            Map.entry("viewpoint.core.View", "54cfb99bcc0f196196c8e22633b2051a7c40def681458daf149b0ee041e23876"),
            Map.entry("viewpoint.game.WorldText", "d30732e47fcbbeed0af05cec5c3efa30dd17a2478daf4af6ccdc3ccb6e301239"),
            Map.entry("viewpoint.models.CharacterRate", "ea24e54c232a14ea54ca2a85d9cac467766b280fc4c9b28b4e7940b91ab0525c"),
            Map.entry("viewpoint.models.CorpseCapture", "a9010e6d7e4a6de74b9b868dca0d40a7412aad422688e2e89c5c0e02541a5782"),
            Map.entry("viewpoint.models.CorpsePose", "5117237fead2573cfa34b1a191b41eb3f7a7a14e74f998a2a371ad71d9ae165a"),
            Map.entry("viewpoint.models.Corpses", "3d5a8d729e395723a1ac81494fcabd38980b97171ec060ded406241d58980603"),
            Map.entry("viewpoint.models.Corpses$Corpse", "c485f0b862aa031dfb9157b0ac14bfa160170e7885760b9a30a4c49a7fa1ddf3"),
            Map.entry("viewpoint.models.ModelCapture", "1ee127ff2f8df7c58105121dab90f12723228593ee433edc9e8cc286684e2bf5"),
            Map.entry("viewpoint.platform.Build", "fbf2a8e35b3f97c951531e8c002f3fc4c134e584df3ffb32bca439f497b973d5"),
            Map.entry("viewpoint.platform.GlProgram", "d2f611b082c807bbd4159912adfcd984d658fd8be34454198ab10875e62fef33"),
            Map.entry("viewpoint.platform.ShaderPacks$Active", "19b13f9422185c8082c2021a3ff550cc21c5aba11c387709807f820cbec184a9"),
            Map.entry("viewpoint.platform.Shaders", "4cf171406c2e1b5eb3c9a6d897ff565421158a335edff87db6569c916ebf8183"),
            Map.entry("viewpoint.platform.Shaders$Source", "da54d3eb2f642288de87f4beee75474df24a340855d35e0a19c2082578cd1041"),
            Map.entry("viewpoint.render.CharacterTextures", "6768673be9efe30377a3711471292c7b5c4319c54dc396e6bb9364f3d5d1a43e"),
            Map.entry("viewpoint.render.CorpseTextures", "139ae278e506c22c8c61e6bd975328b1400c014fdf08570d8746dab2b23046d0"),
            Map.entry("viewpoint.render.ModelDraws", "3998d735ad886ecb6f821603f54beae3c44ce148ccdd4a1fc9cbfe4c216928af"),
            Map.entry("viewpoint.render.ModelPass", "5bddaa3df34681863ff26a59ac77a4afdcb12cff6b2c46b85e91844b9c2cb49c"),
            Map.entry("viewpoint.render.RendererStart", "f8d948cbf973b498514dd0745399d858500003f87464702b971b0eb22c0f1ff3"),
            Map.entry("viewpoint.render.SceneData", "8d5dbc108d88813e4740cb844de0e0da3bc85ffc4c2ee6cf47a28e301d411165"),
            Map.entry("viewpoint.sim.SkeletonPort", "dd501e5a593a3500c55ae51bd2a0e66f5ae8c5b7589c8a9225c674a25e504fff"),
            Map.entry("viewpoint.world.Blood", "ddb1afc40c9862b073a474692695371f128063ba273b0ea9f3ed3ebab3ece28b"),
            Map.entry("viewpoint.world.Blood$Level", "66302c1835a22ad65b2ca506b813520cac670da9fad535667a0a5fa583c865c3"),
            Map.entry("viewpoint.world.Flames", "e816835d40eefcfba174d41c51782968d5d6a9873f34f85e3019e43a1c2b7661"),
            Map.entry("viewpoint.world.FloorBlood", "f70578f36aa1e76779c0fdfb73007288342e13486b8fbc7f7f743aef92f9c972"),
            Map.entry("viewpoint.world.FloorGather", "b0c2c6e2d1570e2071753db3a922f4e1f79f1c8291de01eed07d94b033e07eb5"));
    private static volatile String resultado;

    private GoreViewpointConferido() {
    }

    static String versaoParaORegistro() {
        try {
            return String.valueOf(Class.forName(CLASSE_DA_VERSAO).getField("VERSION").get(null));
        } catch (Throwable erro) {
            return "ausente";
        }
    }

    static ClassLoader carregadorDoViewpoint() {
        try {
            ClassLoader dele = Class.forName(CLASSE_DA_VERSAO).getClassLoader();
            return dele != null ? dele : ClassLoader.getSystemClassLoader();
        } catch (Throwable erro) {
            return ClassLoader.getSystemClassLoader();
        }
    }

    static String diferente() {
        String lido = resultado;
        if (lido == null) {
            lido = diferenca(carregadorDoViewpoint(), CLASSES);
            resultado = lido;
        }
        return lido.isEmpty() ? null : lido;
    }

    static String diferenca(ClassLoader carregador, Map<String, String> tabela) {
        for (String classe : new TreeSet<>(tabela.keySet())) {
            String esperado = tabela.get(classe);
            String lido = hash(carregador, classe);
            if (lido == null) {
                return "classe " + classe + " ausente (esperado " + curto(esperado) + ")";
            }
            if (!lido.equals(esperado)) {
                return "classe " + classe + ": lido " + curto(lido) + ", esperado " + curto(esperado);
            }
        }
        return "";
    }

    static String hash(ClassLoader carregador, String classe) {
        try (InputStream entrada = carregador.getResourceAsStream(classe.replace('.', '/') + ".class")) {
            return entrada == null ? null : HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(entrada.readAllBytes()));
        } catch (Exception erro) {
            return "erro_" + erro.getClass().getSimpleName();
        }
    }

    static String curto(String hash) {
        return hash == null ? "-" : hash.substring(0, Math.min(CURTO, hash.length()));
    }
}
