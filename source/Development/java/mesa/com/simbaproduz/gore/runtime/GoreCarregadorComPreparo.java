package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.Label;
import java.lang.classfile.MethodModel;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.net.URL;
import java.util.Enumeration;

public final class GoreCarregadorComPreparo extends ClassLoader {
    static final String ALVO = "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob";
    static final String DO_JOGO = "renderMain$jogo";
    static volatile int trocados;
    private final ClassLoader origem;

    public GoreCarregadorComPreparo(ClassLoader pai) {
        super(pai.getParent());
        origem = pai;
    }

    @Override
    protected Class<?> findClass(String nome) throws ClassNotFoundException {
        try (InputStream entrada = origem.getResourceAsStream(nome.replace('.', '/') + ".class")) {
            if (entrada == null) {
                throw new ClassNotFoundException(nome);
            }
            byte[] bytes = entrada.readAllBytes();
            if (nome.equals(ALVO)) {
                bytes = comPreparo(bytes);
                trocados++;
            }
            return defineClass(nome, bytes, 0, bytes.length);
        } catch (IOException erro) {
            throw new ClassNotFoundException(nome, erro);
        }
    }

    @Override
    protected URL findResource(String nome) {
        return origem.getResource(nome);
    }

    @Override
    protected Enumeration<URL> findResources(String nome) throws IOException {
        return origem.getResources(nome);
    }

    static byte[] comPreparo(byte[] bytes) {
        ClassFile formato = ClassFile.of();
        ClassModel classe = formato.parse(bytes);
        ClassDesc dono = classe.thisClass().asSymbol();
        ClassDesc encaixe = ClassDesc.of("com.simbaproduz.gore.GoreEncaixe");
        MethodTypeDesc semNada = MethodTypeDesc.of(ConstantDescs.CD_boolean);
        return formato.transformClass(classe, (novo, parte) -> {
            if (parte instanceof MethodModel m && m.methodName().equalsString("renderMain") && m.methodTypeSymbol().equals(semNada)) {
                novo.withMethod(DO_JOGO, semNada, m.flags().flagsMask(), metodo -> m.forEach(metodo::with));
                novo.withMethodBody("renderMain", semNada, m.flags().flagsMask(), codigo -> remendo(codigo, dono, encaixe, semNada));
            } else {
                novo.with(parte);
            }
        });
    }

    private static void remendo(CodeBuilder c, ClassDesc dono, ClassDesc encaixe, MethodTypeDesc semNada) {
        Label pula = c.newLabel();
        c.aload(0).invokestatic(encaixe, "preparoEntra", MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_Object)).istore(1);
        c.iconst_0().istore(2);
        c.iload(1).ifne(pula);
        c.aload(0).invokevirtual(dono, DO_JOGO, semNada).istore(2);
        c.labelBinding(pula);
        c.aload(0).iload(1).iload(2).invokestatic(encaixe, "preparoSai",
                MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_Object, ConstantDescs.CD_boolean, ConstantDescs.CD_boolean));
        c.ireturn();
    }
}
