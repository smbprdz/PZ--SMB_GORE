package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import zombie.characters.IsoZombie;
import zombie.characters.SurvivorDesc;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class GoreColoSexoMesa {
    private static final int HOMEM = (0x27 << 16) | 0xE9;
    private static final int MULHER = Integer.MIN_VALUE | (0x27 << 16) | 0xE9;
    private static int falhas;
    private static BodyLocationGroup grupo;

    private GoreColoSexoMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        iniciarSorte();
        grupo = new BodyLocationGroup("SMBMesaColoSexo");

        casoJogoClienteSorteiaOSexo();
        casoJogoSoAcertaAoVestir();
        casoJogoServidorPoeOSexoDoCadaver();
        casoJogoLargaPeloZumbiDoCliente();
        casoSetFemaleEtcPoeNoDescritor();
        casoCliente("cliente_cadaver_homem_zumbi_do_pacote_mulher", false, true, HOMEM, true);
        casoCliente("cliente_cadaver_mulher_zumbi_do_pacote_homem", true, false, MULHER, true);
        casoCliente("cliente_mesmo_sexo_fica_e_nao_conta", false, false, HOMEM, false);
        casoCadaverDeJogador();
        casoForaDoCliente("servidor", true, false);
        casoForaDoCliente("solo", false, false);
        casoLigacaoNoColo();
        casoAssinaturaLeOSexo();

        System.out.println(falhas == 0 ? "MESA_COLO_SEXO_PASS build=" + rotulo : "MESA_COLO_SEXO_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void casoJogoClienteSorteiaOSexo() throws Exception {
        List<String> pacote = chamadas("zombie/popman/NetworkZombieSimulator", "parseZombie", null);
        boolean criaAntesDoColo = antes(pacote, "VirtualZombieManager.createRealZombieAlways", "NetworkZombieVariables.setBooleanVariables", "ObjectID.getObject");
        List<String> fora = chamadas("zombie/VirtualZombieManager", "createZombieOutsideWorld", null);
        boolean semDescritor = fora.contains("IsoZombie.<init>(Lzombie/iso/IsoCell;)V");
        List<String> construtor = chamadas("zombie/characters/IsoZombie", "<init>", "(Lzombie/iso/IsoCell;Lzombie/characters/SurvivorDesc;I)V");
        boolean sorteado = antes(construtor, "SurvivorFactory.CreateSurvivor()Lzombie/characters/SurvivorDesc;", "SurvivorDesc.isFemale()Z", "IsoZombie.setFemale(Z)V");
        List<String> sorteio = chamadas("zombie/characters/SurvivorFactory", "CreateSurvivor", "(Lzombie/characters/SurvivorFactory$SurvivorType;)Lzombie/characters/SurvivorDesc;");
        boolean meioAMeio = antes(sorteio, "Rand.Next(I)I", "SurvivorFactory.CreateSurvivor(Lzombie/characters/SurvivorFactory$SurvivorType;Z)Lzombie/characters/SurvivorDesc;");
        conferir("jogo_cliente_cria_o_zumbi_do_colo_pelo_pacote_com_sexo_sorteado", criaAntesDoColo && semDescritor && sorteado && meioAMeio,
                "pacote_cria<reanimado<colo=" + criaAntesDoColo + " sem_descritor=" + semDescritor + " descritor_sorteado=" + sorteado + " sorteio=" + meioAMeio);
    }

    private static void casoJogoSoAcertaAoVestir() throws Exception {
        List<String> vestir = chamadas("zombie/core/skinnedmodel/ModelManager", "dressInRandomOutfit", "(Lzombie/characters/IsoGameCharacter;)V");
        boolean soSemMarca = antes(vestir, "IsoZombie.isReanimatedPlayer()Z", "IsoGameCharacter.isPersistentOutfitInit()Z", "IsoZombie.dressInPersistentOutfitID(I)V");
        List<String> descritor = chamadas("zombie/characters/IsoZombie", "useDescriptor", null);
        boolean poeOSexo = antes(descritor, "SharedDescriptors$Descriptor.isFemale()Z", "IsoZombie.setFemaleEtc(Z)V");
        conferir("jogo_cliente_so_acerta_o_sexo_ao_vestir_pelo_numero_sem_a_marca_de_vestido", soSemMarca && poeOSexo,
                "model_manager_pergunta_a_marca=" + soSemMarca + " useDescriptor_poe_o_sexo=" + poeOSexo);
    }

    private static void casoJogoServidorPoeOSexoDoCadaver() throws Exception {
        List<String> reanimar = chamadas("zombie/iso/objects/IsoDeadBody", "reanimate", "()Lzombie/characters/IsoGameCharacter;");
        boolean doCadaver = antes(reanimar, "IsoDeadBody.isFemale()Z", "SurvivorDesc.setFemale(Z)V", "IsoZombie.<init>(Lzombie/iso/IsoCell;Lzombie/characters/SurvivorDesc;I)V",
                "SharedDescriptors.createPlayerZombieDescriptor(Lzombie/characters/IsoZombie;)V");
        List<String> criar = chamadas("zombie/SharedDescriptors", "createPlayerZombieDescriptor", null);
        boolean noDescritor = criar.contains("IsoZombie.isFemale()Z") && criar.contains("IsoZombie.setPersistentOutfitID(I)V");
        conferir("jogo_servidor_nasce_com_o_sexo_do_cadaver_e_so_o_descritor_o_leva", doCadaver && noDescritor,
                "reanimar_le_o_cadaver=" + doCadaver + " descritor_le_o_sexo_e_troca_o_numero=" + noDescritor);
    }

    private static void casoJogoLargaPeloZumbiDoCliente() throws Exception {
        List<String> morte = chamadas("zombie/network/packets/character/DeadCharacterPacket", "processClient", null);
        boolean peloZumbi = indice(morte, "IsoGameCharacter.dieNetwork") >= 0;
        List<String> corpo = chamadas("zombie/iso/objects/IsoDeadBody", "<init>", "(Lzombie/characters/IsoGameCharacter;ZZ)V");
        boolean copia = corpo.contains("IsoGameCharacter.isFemale()Z");
        conferir("jogo_cliente_larga_o_cadaver_feito_do_proprio_zumbi_do_colo", peloZumbi && copia, "dieNetwork=" + peloZumbi + " cadaver_copia_o_sexo=" + copia);
    }

    private static void casoSetFemaleEtcPoeNoDescritor() throws Exception {
        IsoZombie z = zumbi(true, HOMEM, false);
        z.setFemaleEtc(false);
        IsoZombie w = zumbi(false, HOMEM, false);
        w.setFemaleEtc(true);
        conferir("jogo_setFemaleEtc_poe_o_sexo_no_zumbi_e_no_descritor", !z.isFemale() && !z.getDescriptor().isFemale() && w.isFemale() && w.getDescriptor().isFemale(),
                "mulher_para_homem=" + z.isFemale() + "/" + z.getDescriptor().isFemale() + " homem_para_mulher=" + w.isFemale() + "/" + w.getDescriptor().isFemale());
    }

    private static void casoCliente(String nome, boolean cadaverMulher, boolean zumbiMulher, int numero, boolean conta) throws Exception {
        boolean cliente0 = GameClient.client;
        boolean servidor0 = GameServer.server;
        GameClient.client = true;
        GameServer.server = false;
        try {
            IsoZombie z = zumbi(zumbiMulher, numero, false);
            IsoDeadBody c = cadaver(cadaverMulher, numero);
            long antes = numero(GoreCorte.contagem(), "colos_sexo_do_cadaver");
            GoreCorte.colo(z, c);
            long depois = numero(GoreCorte.contagem(), "colos_sexo_do_cadaver");
            boolean sexo = z.isFemale() == cadaverMulher && z.getDescriptor().isFemale() == cadaverMulher;
            boolean numeroIgual = z.getPersistentOutfitID() == numero && z.isPersistentOutfitInit();
            boolean contou = antes >= 0 && depois == antes + (conta ? 1 : 0);
            conferir(nome, sexo && numeroIgual && contou, "cadaver_mulher=" + cadaverMulher + " zumbi_mulher_antes=" + zumbiMulher + " zumbi_mulher_depois=" + z.isFemale()
                    + " descritor_mulher=" + z.getDescriptor().isFemale() + " numero=" + Integer.toHexString(z.getPersistentOutfitID()) + " vestido=" + z.isPersistentOutfitInit()
                    + " colos_sexo_do_cadaver " + antes + "->" + depois);
        } finally {
            GameClient.client = cliente0;
            GameServer.server = servidor0;
        }
    }

    private static void casoCadaverDeJogador() throws Exception {
        boolean cliente0 = GameClient.client;
        boolean servidor0 = GameServer.server;
        GameClient.client = true;
        GameServer.server = false;
        try {
            int especial = (0x40 << 16) | 3;
            IsoZombie z = zumbi(true, especial, false);
            IsoDeadBody c = cadaver(false, 0);
            GoreCorte.colo(z, c);
            conferir("cliente_cadaver_de_jogador_numero_0_fica_no_caminho_do_jogo", z.isFemale() && z.getPersistentOutfitID() == especial && !z.isPersistentOutfitInit(),
                    "zumbi_mulher=" + z.isFemale() + " numero=" + Integer.toHexString(z.getPersistentOutfitID()) + " vestido=" + z.isPersistentOutfitInit());
        } finally {
            GameClient.client = cliente0;
            GameServer.server = servidor0;
        }
    }

    private static void casoForaDoCliente(String lado, boolean servidor, boolean cliente) throws Exception {
        boolean cliente0 = GameClient.client;
        boolean servidor0 = GameServer.server;
        GameClient.client = cliente;
        GameServer.server = servidor;
        try {
            IsoZombie z = zumbi(true, HOMEM, false);
            String voz = z.getDescriptor().getVoicePrefix();
            IsoDeadBody c = cadaver(false, HOMEM);
            long antes = numero(GoreCorte.contagem(), "colos_sexo_do_cadaver");
            GoreCorte.colo(z, c);
            long depois = numero(GoreCorte.contagem(), "colos_sexo_do_cadaver");
            conferir(lado + "_nao_mexe_no_sexo_do_zumbi_do_colo", z.isFemale() && z.getDescriptor().isFemale() && voz.equals(z.getDescriptor().getVoicePrefix()) && antes >= 0 && depois == antes,
                    "zumbi_mulher=" + z.isFemale() + " voz=" + z.getDescriptor().getVoicePrefix() + " colos_sexo_do_cadaver " + antes + "->" + depois);
        } finally {
            GameClient.client = cliente0;
            GameServer.server = servidor0;
        }
    }

    private static void casoLigacaoNoColo() throws Exception {
        List<String> colo = chamadas(GoreCorte.class, "com/simbaproduz/gore/runtime/GoreCorte", "colo", "(Ljava/lang/Object;Ljava/lang/Object;)V");
        boolean ordem = antes(colo, "GoreCorte.mesmoNumero(Lzombie/characters/IsoZombie;Lzombie/iso/objects/IsoDeadBody;Z)Z",
                "GoreCorte.assinaturaSegura(Lzombie/core/skinnedmodel/visual/HumanVisual;Lzombie/core/skinnedmodel/visual/ItemVisuals;)I",
                "GoreCorte.sexoDoCadaver(Lzombie/characters/IsoZombie;Lzombie/iso/objects/IsoDeadBody;Z)Z",
                "HumanVisual.copyFrom(Lzombie/core/skinnedmodel/visual/BaseVisual;)V", "GoreVisual.trocar(Lzombie/characters/IsoGameCharacter;Ljava/lang/String;)V");
        List<String> sexo = chamadas(GoreCorte.class, "com/simbaproduz/gore/runtime/GoreCorte", "sexoDoCadaver", null);
        boolean doCadaver = antes(sexo, "GoreCorte.numeroDoCadaver(Lzombie/iso/objects/IsoDeadBody;)I", "IsoDeadBody.isFemale()Z", "IsoZombie.setFemaleEtc(Z)V");
        conferir("colo_poe_o_sexo_do_cadaver_depois_do_numero_e_antes_da_copia_e_do_modelo", ordem && doCadaver,
                "numero<assinatura<sexo<copia<modelo=" + ordem + " le_o_cadaver_e_usa_setFemaleEtc=" + doCadaver);
    }

    private static void casoAssinaturaLeOSexo() throws Exception {
        List<String> assinatura = chamadas(GoreCorte.class, "com/simbaproduz/gore/runtime/GoreCorte", "assinaturaDoColo", null);
        boolean primeiro = antes(assinatura, "HumanVisual.isFemale()Z", "HumanVisual.getSkinTexture()Ljava/lang/String;", "HumanVisual.getHairModel()Ljava/lang/String;");
        conferir("assinatura_do_colo_le_o_sexo_antes_do_cabelo_e_pede_o_modelo_novo_quando_ele_muda", primeiro, "isFemale<pele<cabelo=" + primeiro);
    }

    private static IsoZombie zumbi(boolean mulher, int numero, boolean vestido) throws Exception {
        IsoZombie z = (IsoZombie) semConstrutor(IsoZombie.class);
        SurvivorDesc desc = new SurvivorDesc(true);
        desc.setFemale(mulher);
        desc.setVoicePrefix(mulher ? "FemaleZombie" : "MaleZombie");
        campo(z, "descriptor", desc);
        campo(z, "itemVisuals", new ItemVisuals());
        campo(z, "wornItems", new WornItems(grupo));
        campo(z, "reanimatedPlayer", true);
        z.setFemale(mulher);
        z.setPersistentOutfitID(numero, vestido);
        return z;
    }

    private static IsoDeadBody cadaver(boolean mulher, int numero) throws Exception {
        IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(c, "wasZombie", true);
        campo(c, "female", mulher);
        campo(c, "persistentOutfitId", numero);
        return c;
    }

    private static List<String> chamadas(String classe, String metodo, String descritor) throws Exception {
        return chamadas(IsoZombie.class, classe, metodo, descritor);
    }

    private static List<String> chamadas(Class<?> dona, String classe, String metodo, String descritor) throws Exception {
        byte[] bytes;
        try (InputStream in = dona.getResourceAsStream("/" + classe + ".class")) {
            if (in == null) {
                return List.of();
            }
            bytes = in.readAllBytes();
        }
        List<String> feitas = new ArrayList<>();
        for (MethodModel m : ClassFile.of().parse(bytes).methods()) {
            if (!m.methodName().equalsString(metodo) || (descritor != null && !m.methodType().equalsString(descritor)) || m.code().isEmpty()) {
                continue;
            }
            for (CodeElement elemento : m.code().get()) {
                if (elemento instanceof InvokeInstruction chamada) {
                    String dono = chamada.owner().asInternalName();
                    feitas.add(dono.substring(dono.lastIndexOf('/') + 1) + "." + chamada.name().stringValue() + chamada.type().stringValue());
                }
            }
        }
        return feitas;
    }

    private static boolean antes(List<String> lista, String... ordem) {
        int ultimo = -1;
        for (String nome : ordem) {
            int achado = indice(lista, nome);
            if (achado <= ultimo) {
                return false;
            }
            ultimo = achado;
        }
        return true;
    }

    private static int indice(List<String> lista, String nome) {
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).equals(nome) || lista.get(i).startsWith(nome + "(")) {
                return i;
            }
        }
        return -1;
    }

    private static long numero(String texto, String chave) {
        Matcher m = Pattern.compile("(?:^| )" + chave + "=(-?\\d+)").matcher(texto);
        return m.find() ? Long.parseLong(m.group(1)) : -1L;
    }

    private static void iniciarSorte() {
        try {
            Class<?> sorte = Class.forName("zombie.core.random.RandStandard");
            sorte.getMethod("init").invoke(sorte.getField("INSTANCE").get(null));
            System.out.println("MESA|sorte_iniciada|RandStandard.init");
        } catch (ReflectiveOperationException erro) {
            System.out.println("MESA|sorte_iniciada|nao_precisa:" + erro.getClass().getSimpleName());
        }
    }

    private static Object semConstrutor(Class<?> tipo) throws Exception {
        Class<?> classe = Class.forName("sun.misc.Unsafe");
        Field campo = classe.getDeclaredField("theUnsafe");
        campo.setAccessible(true);
        Object unsafe = campo.get(null);
        return classe.getMethod("allocateInstance", Class.class).invoke(unsafe, tipo);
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
        throw new NoSuchFieldException(nome + " em " + dono.getClass().getName());
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        if (!ok) {
            falhas++;
        }
        System.out.println("MESA|" + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
