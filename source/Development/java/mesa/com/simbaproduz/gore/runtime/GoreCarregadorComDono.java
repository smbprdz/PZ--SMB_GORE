package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.MethodModel;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.net.URL;
import java.util.Enumeration;

public final class GoreCarregadorComDono extends ClassLoader {
    static final String ANIMADO = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel";
    static final String JOGADOR = "zombie.core.skinnedmodel.animation.AnimationPlayer";
    private static final ClassDesc ENCAIXE = ClassDesc.of("com.simbaproduz.gore.GoreEncaixe");
    private static final MethodTypeDesc UM = MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object);
    static volatile int trocados;
    private final ClassLoader origem;

    public GoreCarregadorComDono(ClassLoader pai) {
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
            if (nome.equals(ANIMADO) || nome.equals(JOGADOR)) {
                bytes = comEncaixes(bytes);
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

    private static byte[] comEncaixes(byte[] bytes) {
        ClassFile formato = ClassFile.of();
        ClassModel classe = formato.parse(bytes);
        ClassDesc dono = classe.thisClass().asSymbol();
        boolean animado = classe.thisClass().asInternalName().equals(ANIMADO.replace('.', '/'));
        return formato.transformClass(classe, (novo, parte) -> {
            if (parte instanceof MethodModel m && m.methodTypeSymbol().parameterCount() == 0 && alvo(animado, m.methodName().stringValue())) {
                String nome = m.methodName().stringValue();
                novo.withMethod(nome + "$jogo", m.methodTypeSymbol(), m.flags().flagsMask(), metodo -> m.forEach(metodo::with));
                novo.withMethodBody(nome, m.methodTypeSymbol(), m.flags().flagsMask(), c -> remendo(c, nome, dono, m.methodTypeSymbol()));
                trocados++;
            } else {
                novo.with(parte);
            }
        });
    }

    private static boolean alvo(boolean animado, String nome) {
        return animado ? nome.equals("getAnimationPlayer") || nome.equals("renderMain") : nome.equals("onReleased") || nome.equals("updateModelTransformsInternal");
    }

    private static void remendo(CodeBuilder c, String nome, ClassDesc dono, MethodTypeDesc tipo) {
        switch (nome) {
            case "getAnimationPlayer" -> {
                c.aload(0).invokestatic(ENCAIXE, "jogadorDoModelo", MethodTypeDesc.of(ConstantDescs.CD_Object, ConstantDescs.CD_Object)).astore(1);
                c.aload(0).invokevirtual(dono, nome + "$jogo", tipo).astore(2);
                c.aload(0).aload(1).aload(2).invokestatic(ENCAIXE, "vinculo",
                        MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object, ConstantDescs.CD_Object, ConstantDescs.CD_Object));
                c.aload(2).areturn();
            }
            case "renderMain" -> {
                c.aload(0).invokestatic(ENCAIXE, "modeloEntra", UM);
                c.aload(0).invokevirtual(dono, nome + "$jogo", tipo).istore(1);
                c.aload(0).invokestatic(ENCAIXE, "modeloSai", UM);
                c.iload(1).ireturn();
            }
            case "onReleased" -> {
                c.aload(0).invokestatic(ENCAIXE, "soltura", UM);
                c.aload(0).invokevirtual(dono, nome + "$jogo", tipo);
                c.return_();
            }
            default -> {
                c.aload(0).invokespecial(dono, nome + "$jogo", tipo);
                c.aload(0).invokestatic(ENCAIXE, "esqueleto", UM);
                c.return_();
            }
        }
    }
}
