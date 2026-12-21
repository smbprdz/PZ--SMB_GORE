package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.Label;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.BranchInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LabelTarget;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GoreSujarPeMesa {
    private static int falhas;

    private GoreSujarPeMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        conferirMetodo(rotulo, "com/simbaproduz/gore/runtime/GorePegada.class", "sujarPe", 1);
        conferirMetodo(rotulo, "com/simbaproduz/gore/runtime/GoreCarrega.class", "sujar", 2);
        if (falhas == 0) {
            System.out.println("MESA_SUJAR_PE_PASS " + rotulo);
        } else {
            System.out.println("MESA_SUJAR_PE_FALHOU " + rotulo + " falhas=" + falhas);
            System.exit(1);
        }
    }

    static void conferirMetodo(String rotulo, String recurso, String metodo, int chamadasEsperadas) throws Exception {
        byte[] bytes;
        try (InputStream in = GoreSujarPeMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                conferir(metodo + "_classe_presente", false, recurso);
                return;
            }
            bytes = in.readAllBytes();
        }
        ClassModel classe = ClassFile.of().parse(bytes);
        for (MethodModel m : classe.methods()) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            CodeModel codigo = m.code().get();
            List<CodeElement> elementos = new ArrayList<>();
            codigo.forEach(elementos::add);
            Map<Label, Integer> posicao = new HashMap<>();
            for (int i = 0; i < elementos.size(); i++) {
                if (elementos.get(i) instanceof LabelTarget alvo) {
                    posicao.put(alvo.label(), i);
                }
            }
            int chamadas = 0;
            int guardadas = 0;
            for (int p = 0; p < elementos.size(); p++) {
                if (!(elementos.get(p) instanceof InvokeInstruction chamada) || !chamada.name().equalsString("addBlood")) {
                    continue;
                }
                chamadas++;
                if (guardada(elementos, posicao, p)) {
                    guardadas++;
                }
            }
            conferir(metodo + "_chama_o_sangue_do_jogo", chamadas == chamadasEsperadas, "chamadas=" + chamadas + " esperadas=" + chamadasEsperadas);
            conferir(metodo + "_so_chama_quando_o_sangue_ainda_muda", chamadas > 0 && guardadas == chamadas,
                    "guardadas=" + guardadas + " de " + chamadas + " (" + rotulo + ")");
            return;
        }
        conferir(metodo + "_metodo_presente", false, recurso);
    }

    static boolean guardada(List<CodeElement> elementos, Map<Label, Integer> posicao, int p) {
        for (int q = p - 1; q >= 0; q--) {
            if (elementos.get(q) instanceof InvokeInstruction pergunta && pergunta.name().equalsString("muda")
                    && pergunta.owner().asInternalName().equals("com/simbaproduz/gore/runtime/GoreSangueNaRoupa")) {
                for (int r = q + 1; r < Math.min(elementos.size(), q + 6); r++) {
                    if (elementos.get(r) instanceof BranchInstruction desvio && desvio.opcode() == Opcode.IFEQ) {
                        Integer destino = posicao.get(desvio.target());
                        return destino != null && destino > p;
                    }
                }
                return false;
            }
        }
        return false;
    }

    static void conferir(String nome, boolean passou, String detalhe) {
        System.out.println((passou ? "PASS " : "FALHA ") + nome + (detalhe.isEmpty() ? "" : " " + detalhe));
        if (!passou) {
            falhas++;
        }
    }
}
