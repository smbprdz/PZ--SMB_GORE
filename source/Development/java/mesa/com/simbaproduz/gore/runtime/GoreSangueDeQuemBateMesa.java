package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characters.IsoPlayer;
import zombie.core.raknet.UdpConnection;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;

public final class GoreSangueDeQuemBateMesa {
    private static final String CADAVER = "com/simbaproduz/gore/runtime/GoreCorteCadaver.class";
    private static final String QUEM_BATE = "com/simbaproduz/gore/runtime/GoreSangueDeQuemBate.class";
    private static int falhas;
    private static boolean sangue = true;
    private static int sujas;
    private static int enviadas;
    private static IsoPlayer quem;

    private GoreSangueDeQuemBateMesa() {
    }

    public static void main(String[] args) throws Exception {
        for (java.lang.reflect.Method m : zombie.core.random.RandStandard.class.getMethods()) {
            if ("init".equals(m.getName()) && m.getParameterCount() == 0) {
                m.invoke(zombie.core.random.RandStandard.INSTANCE);
            }
        }
        IsoPlayer eu = (IsoPlayer) novo(IsoPlayer.class);
        IsoDeadBody corpo = corpo(0);
        conferir("solo_um_golpe_suja_uma_vez_so_quem_bateu", bater(eu, corpo, true) && sujas == 1 && enviadas == 0 && quem == eu, "sujas=" + sujas + " enviadas=" + enviadas);
        conferir("com_tudo_no_maximo_nao_recompoe", !bater(eu, corpo, false) && sujas == 0, "sujas=" + sujas);
        conferir("corpo_com_esqueleto_nao_suja", !bater(eu, corpo(2), true) && sujas == 0, "sujas=" + sujas);
        sangue = false;
        boolean desligado = !bater(eu, corpo, true) && sujas == 0;
        sangue = true;
        conferir("com_o_sangue_desligado_nao_suja", desligado, "");
        conferir("a_opcao_de_sangue_do_mod_e_lida", chama(QUEM_BATE, "golpeAceito", "getAsBoolean") == 1, "");
        GameClient.client = true;
        try {
            GameClient.connection = (UdpConnection) novo(UdpConnection.class);
            conferir("servidor_que_nunca_respondeu_nao_suja", !bater(eu, corpo, true) && sujas == 0, "");
            GoreSangueDeQuemBate.servidorRespondeu();
            conferir("servidor_que_respondeu_suja_e_envia_uma_vez", bater(eu, corpo, true) && sujas == 1 && enviadas == 1, "sujas=" + sujas + " enviadas=" + enviadas);
            GameClient.connection = (UdpConnection) novo(UdpConnection.class);
            conferir("outro_servidor_comeca_de_novo", !bater(eu, corpo, true) && sujas == 0, "");
        } finally {
            GameClient.client = false;
            GameClient.connection = null;
        }
        conferir("so_o_golpe_aceito_do_proprio_jogador_suja", chama(CADAVER, "golpe", "golpeAceito") == 1 && chama(CADAVER, "golpe", "isLocalPlayer") == 1
                && ordem(CADAVER, "golpe", "alvoNoChao", "pedirAoServidor", "golpeAceito") && chama(CADAVER, "noServidor", "golpeAceito") == 0
                && chama(CADAVER, "noCliente", "golpeAceito") == 0 && chama(CADAVER, "noCliente", "servidorRespondeu") == 1, "");
        conferir("envia_so_os_dois_pacotes_do_sangue", chama(QUEM_BATE, "enviar", "send") == 2 && chama(QUEM_BATE, "enviar", "syncVisuals") == 0, "");
        System.out.println(falhas == 0 ? "MESA_SANGUE_DE_QUEM_BATE_PASS build=" + args[0] : "MESA_SANGUE_DE_QUEM_BATE_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static boolean bater(IsoPlayer eu, IsoDeadBody corpo, boolean sobe) {
        sujas = 0;
        enviadas = 0;
        quem = null;
        return GoreSangueDeQuemBate.golpeAceito(eu, corpo, () -> sangue, parte -> sobe && parte == BloodBodyPartType.Groin, j -> {
            sujas++;
            quem = j;
        }, j -> enviadas++);
    }

    private static IsoDeadBody corpo(int esqueleto) throws Exception {
        IsoDeadBody c = (IsoDeadBody) novo(IsoDeadBody.class);
        HumanVisual v = new HumanVisual(c);
        campo(c, "baseVisual", v);
        campo(c, "wasZombie", true);
        campo(c, "wasSkeleton", esqueleto > 0);
        return c;
    }

    private static Object novo(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field u = classe.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        return classe.getMethod("allocateInstance", Class.class).invoke(u.get(null), tipo);
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        int n = 0;
        for (String c : chamadas(recurso, metodo)) {
            n += c.equals(alvo) ? 1 : 0;
        }
        return n;
    }

    private static boolean ordem(String recurso, String metodo, String... alvos) throws Exception {
        int i = 0;
        for (String c : chamadas(recurso, metodo)) {
            i += i < alvos.length && c.equals(alvos[i]) ? 1 : 0;
        }
        return i == alvos.length;
    }

    private static java.util.List<String> chamadas(String recurso, String metodo) throws Exception {
        java.util.List<String> lista = new java.util.ArrayList<>();
        try (InputStream in = GoreSangueDeQuemBateMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            for (MethodModel m : ClassFile.of().parse(in.readAllBytes()).methods()) {
                if (m.methodName().equalsString(metodo) && m.code().isPresent()) {
                    for (CodeElement e : m.code().get()) {
                        if (e instanceof InvokeInstruction c) {
                            lista.add(c.name().stringValue());
                        }
                    }
                }
            }
        }
        return lista;
    }

    private static void campo(Object dono, String nome, Object valor) throws Exception {
        for (Class<?> c = dono.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(nome)) {
                    f.setAccessible(true);
                    f.set(dono, valor);
                    return;
                }
            }
        }
        throw new NoSuchFieldException(nome);
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
