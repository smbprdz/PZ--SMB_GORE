package com.simbaproduz.gore.runtime;

public final class GoreCarregadorQueFalha extends ClassLoader {
    static volatile int recusas;

    public GoreCarregadorQueFalha(ClassLoader pai) {
        super(pai);
    }

    @Override
    protected Class<?> loadClass(String nome, boolean resolver) throws ClassNotFoundException {
        if (GoreDevolucao.CAMERA_3D.equals(nome)) {
            recusas++;
            throw new IllegalStateException("o carregador recusou " + nome);
        }
        return super.loadClass(nome, resolver);
    }
}
