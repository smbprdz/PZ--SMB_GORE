package com.simbaproduz.gore.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

public final class GoreArrastoEventosMesa {
    static final String PREFIXO = "SMBGore_";
    static final List<String> VALORES = List.of("axilas", "pernaL", "pernaR");
    static final Map<String, Integer> PAPEIS = Map.of("draggingBody-", 12, "pickUpBody-", 6, "layDownBody-", 6);

    private GoreArrastoEventosMesa() {
    }

    static String texto(Element pai, String nome) {
        for (Node n = pai.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && e.getTagName().equals(nome)) {
                return e.getTextContent().trim();
            }
        }
        return "";
    }

    static List<String> filhos(Path arquivo, String tag, String a, String b, String c) throws Exception {
        Element raiz = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(arquivo.toFile()).getDocumentElement();
        List<String> out = new ArrayList<>();
        for (Node n = raiz.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && e.getTagName().equals(tag)) {
                out.add(texto(e, a) + "|" + texto(e, b) + "|" + texto(e, c));
            }
        }
        return out;
    }

    static List<String> eventos(Path arquivo) throws Exception {
        return filhos(arquivo, "m_Events", "m_EventName", "m_Time", "m_ParameterValue");
    }

    static List<String> condicoes(Path arquivo) throws Exception {
        return filhos(arquivo, "m_Conditions", "m_Name", "m_Type", "m_Value");
    }

    static List<String> menos(List<String> de, List<String> tirar) {
        List<String> resto = new ArrayList<>(de);
        for (String t : tirar) {
            resto.remove(t);
        }
        return resto;
    }

    static String vanillaDe(Path no) {
        String nome = no.getFileName().toString().substring(PREFIXO.length());
        return nome.substring(nome.indexOf('_') + 1);
    }

    public static void main(String[] args) throws Exception {
        String rotulo = args[0];
        Path jogo = Path.of(args[1]);
        Path gore = Path.of(args[2]);
        List<Path> outros = new ArrayList<>();
        for (int i = 3; i < args.length; i++) {
            outros.add(Path.of(args[i]));
        }
        List<Path> nos;
        try (Stream<Path> s = Files.walk(gore.resolve("player"))) {
            nos = s.filter(p -> p.getFileName().toString().startsWith(PREFIXO) && p.toString().endsWith(".xml"))
                    .filter(p -> PAPEIS.keySet().stream().anyMatch(k -> p.getParent().getFileName().toString().startsWith(k))).sorted().toList();
        }
        Map<String, Integer> contagem = new TreeMap<>();
        List<String> falhas = new ArrayList<>();
        int sobrasJustificadas = 0;
        int condicoesDeOutraBuild = 0;
        for (Path no : nos) {
            String pasta = no.getParent().getFileName().toString();
            String papel = PAPEIS.keySet().stream().filter(pasta::startsWith).findFirst().orElseThrow();
            contagem.merge(papel, 1, Integer::sum);
            String rel = pasta + "/" + no.getFileName();
            Path vanilla = jogo.resolve("player").resolve(pasta).resolve(vanillaDe(no));
            if (!Files.isRegularFile(vanilla)) {
                falhas.add(rel + " sem no do jogo " + vanillaDe(no));
                continue;
            }
            List<String> evJogo = eventos(vanilla);
            List<String> evGore = eventos(no);
            List<String> faltam = menos(evJogo, evGore);
            List<String> sobram = menos(evGore, evJogo);
            List<String> semOrigem = new ArrayList<>();
            for (String s : sobram) {
                boolean emOutra = false;
                for (Path outro : outros) {
                    Path v = outro.resolve("player").resolve(pasta).resolve(vanillaDe(no));
                    emOutra |= Files.isRegularFile(v) && eventos(v).contains(s);
                }
                if (emOutra) {
                    sobrasJustificadas++;
                } else {
                    semOrigem.add(s);
                }
            }
            List<String> coJogo = condicoes(vanilla);
            List<String> coGore = condicoes(no);
            List<String> coFaltam = menos(coJogo, coGore);
            List<String> coSobram = menos(coGore, coJogo);
            List<String> pegada = coSobram.stream().filter(s -> s.startsWith("$GrappledTarget.smbGoreArrasto|STRING|")).toList();
            List<String> coSemOrigem = new ArrayList<>();
            for (String s : menos(coSobram, pegada)) {
                boolean emOutra = false;
                for (Path outro : outros) {
                    Path v = outro.resolve("player").resolve(pasta).resolve(vanillaDe(no));
                    emOutra |= Files.isRegularFile(v) && condicoes(v).contains(s);
                }
                if (emOutra) {
                    condicoesDeOutraBuild++;
                } else {
                    coSemOrigem.add(s);
                }
            }
            boolean condicaoOk = coFaltam.isEmpty() && coSemOrigem.isEmpty() && pegada.size() == 1
                    && VALORES.contains(pegada.get(0).substring(pegada.get(0).lastIndexOf('|') + 1));
            System.out.println("NO " + rel + " <- " + vanillaDe(no) + " jogo=" + evJogo + " gore=" + evGore + " faltam=" + faltam + " sobram=" + sobram
                    + " condicoes_faltam=" + coFaltam + " condicoes_a_mais=" + coSobram);
            if (!faltam.isEmpty()) {
                falhas.add(rel + " falta evento do jogo " + faltam);
            }
            if (!semOrigem.isEmpty()) {
                falhas.add(rel + " evento sem origem em build nenhuma " + semOrigem);
            }
            if (!condicaoOk) {
                falhas.add(rel + " condicoes fora do contrato faltam=" + coFaltam + " sem_origem=" + coSemOrigem + " pegada=" + pegada);
            }
        }
        for (Map.Entry<String, Integer> e : PAPEIS.entrySet()) {
            if (!e.getValue().equals(contagem.getOrDefault(e.getKey(), 0))) {
                falhas.add("papel " + e.getKey() + " tem " + contagem.getOrDefault(e.getKey(), 0) + " nos, esperado " + e.getValue());
            }
        }
        String resumo = "build=" + rotulo + " nos=" + nos.size() + " por_papel=" + contagem + " eventos_de_outra_build=" + sobrasJustificadas
                + " condicoes_de_outra_build=" + condicoesDeOutraBuild;
        if (!falhas.isEmpty()) {
            for (String f : falhas) {
                System.out.println("FALHA " + f);
            }
            System.out.println("MESA_ARRASTO_EVENTOS_FAIL " + resumo + " falhas=" + falhas.size());
            System.exit(1);
        }
        System.out.println("MESA_ARRASTO_EVENTOS_PASS " + resumo);
    }
}
