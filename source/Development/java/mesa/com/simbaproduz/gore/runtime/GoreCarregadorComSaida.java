package com.simbaproduz.gore.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.net.URL;
import java.util.Enumeration;
import java.util.Set;

public final class GoreCarregadorComSaida extends ClassLoader {
    static final String CORPO = "zombie.iso.objects.IsoDeadBody";
    static final String SAIDA = "removeFromWorld";
    private static final Set<String> DO_MUNDO = Set.of("zombie/iso/CorpseCount.corpseRemoved", "zombie/FliesSound.corpseRemoved",
            "zombie/network/id/ObjectIDManager.remove", "zombie/iso/IsoMovingObject.removeFromWorld");
    private static final ClassDesc ENCAIXE = ClassDesc.of("com.simbaproduz.gore.GorePatchForaDoMundo");
    private static final MethodTypeDesc UM = MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object);
    private final ClassLoader origem;

    public GoreCarregadorComSaida(ClassLoader pai) {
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
            if (nome.equals(CORPO)) {
                bytes = comEncaixe(bytes);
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

    private static byte[] comEncaixe(byte[] bytes) {
        ClassFile formato = ClassFile.of();
        ClassModel classe = formato.parse(bytes);
        ClassDesc dono = classe.thisClass().asSymbol();
        return formato.transformClass(classe, (novo, parte) -> {
            if (parte instanceof MethodModel m && m.methodName().equalsString(SAIDA) && m.methodTypeSymbol().parameterCount() == 0) {
                novo.transformMethod(m, (metodo, pedaco) -> {
                    if (pedaco instanceof CodeModel codigo) {
                        metodo.transformCode(codigo, GoreCarregadorComSaida::semMundo);
                    } else {
                        metodo.with(pedaco);
                    }
                });
                novo.withMethodBody(SAIDA + "$comEncaixe", m.methodTypeSymbol(), ClassFile.ACC_PUBLIC, c -> c.trying(corpo -> {
                    corpo.aload(0).invokestatic(ENCAIXE, "entrar", UM);
                    corpo.aload(0).invokevirtual(dono, SAIDA, m.methodTypeSymbol());
                    corpo.aload(0).invokestatic(ENCAIXE, "sair", UM).return_();
                }, pega -> pega.catchingAll(erro -> erro.astore(1).aload(0).invokestatic(ENCAIXE, "sair", UM).aload(1).athrow())));
            } else {
                novo.with(parte);
            }
        });
    }

    private static void semMundo(CodeBuilder c, CodeElement e) {
        if (e instanceof InvokeInstruction i && DO_MUNDO.contains(i.owner().asInternalName() + "." + i.name().stringValue())) {
            for (int n = i.typeSymbol().parameterCount(); n >= 0; n--) {
                c.pop();
            }
        } else {
            c.with(e);
        }
    }
}
