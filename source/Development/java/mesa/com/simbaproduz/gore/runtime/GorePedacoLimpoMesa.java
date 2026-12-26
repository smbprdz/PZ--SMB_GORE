package com.simbaproduz.gore.runtime;

import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import se.krka.kahlua.j2se.KahluaTableImpl;
import zombie.characterTextures.BloodBodyPartType;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.objects.IsoDeadBody;

public final class GorePedacoLimpoMesa {
    private static final String RT = "com/simbaproduz/gore/runtime/";
    private static final BloodBodyPartType[] PARTES = {BloodBodyPartType.UpperLeg_L, BloodBodyPartType.LowerLeg_L, BloodBodyPartType.ForeArm_R,
        BloodBodyPartType.Torso_Upper, BloodBodyPartType.Head};
    private static final String FERIDAS = "osso|0.5|1.0";
    private static int falhas;

    private GorePedacoLimpoMesa() {
    }

    public static void main(String[] argumentos) throws Exception {
        String rotulo = argumentos.length > 0 ? argumentos[0] : "?";
        conferir("padrao_do_candidato_pele_e_feridas_limpas_sujeira_e_roupa_como_hoje", GorePedacoLimpo.limpa(GorePedacoLimpo.SANGUE_DA_PELE)
                && GorePedacoLimpo.limpa(GorePedacoLimpo.FERIDAS) && !GorePedacoLimpo.limpa(GorePedacoLimpo.SUJEIRA)
                && !GorePedacoLimpo.limpa(GorePedacoLimpo.SANGUE_DA_ROUPA), GorePedacoLimpo.estado());
        for (boolean doCadaver : new boolean[] {true, false}) {
            String onde = doCadaver ? "corte_no_cadaver" : "corte_em_vida";
            Dono d = dono(doCadaver);
            IsoDeadBody pedaco = pedacoDe(d);
            Medida antes = medir(d.visual, d.dados, d.roupa);
            GorePedacoLimpo.nascer(pedaco);
            Medida doPedaco = medir(pedaco.getHumanVisual(), pedaco.getModData(), roupaDe(pedaco.getHumanVisual()));
            Medida depois = medir(d.visual, d.dados, d.roupa);
            conferir(onde + "_pedaco_nasce_com_pele_e_feridas_limpas_e_sujeira_e_roupa_iguais_ao_dono", doPedaco.sangue == 0.0f && doPedaco.buracos == 0.0f
                    && !doPedaco.feridas && doPedaco.sujeira == antes.sujeira && doPedaco.sangueDaRoupa == antes.sangueDaRoupa && antes.sangue > 0.0f
                    && antes.buracos > 0.0f && antes.sujeira > 0.0f && antes.sangueDaRoupa > 0.0f, "dono=" + antes + " pedaco=" + doPedaco);
            conferir(onde + "_dono_fica_como_estava", antes.equals(depois), "antes=" + antes + " depois=" + depois);
        }
        chaveLigada(GorePedacoLimpo.SUJEIRA, true, "sujeira_ligada_pedaco_sem_sujeira", m -> m.sujeira == 0.0f);
        chaveLigada(GorePedacoLimpo.SANGUE_DA_ROUPA, true, "sangue_da_roupa_ligado_roupa_do_pedaco_sem_sangue", m -> m.sangueDaRoupa == 0.0f);
        chaveLigada(GorePedacoLimpo.SANGUE_DA_PELE, false, "sangue_da_pele_desligado_pedaco_herda_o_sangue", m -> m.sangue > 0.0f);
        chaveLigada(GorePedacoLimpo.FERIDAS, false, "feridas_desligadas_pedaco_herda_lista_e_buracos", m -> m.feridas && m.buracos > 0.0f);
        conferir("chave_desconhecida_nao_muda_nada", GorePedacoLimpo.chave("outra", true).startsWith("chave_desconhecida")
                && GorePedacoLimpo.padrao().equals(GorePedacoLimpo.estado()), GorePedacoLimpo.estado());
        ligacoes();
        System.out.println(falhas == 0 ? "MESA_PEDACO_LIMPO_PASS build=" + rotulo : "MESA_PEDACO_LIMPO_FALHOU build=" + rotulo + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    interface Regra {
        boolean ok(Medida m);
    }

    private static void chaveLigada(String chave, boolean limpar, String nome, Regra regra) throws Exception {
        GorePedacoLimpo.padrao();
        GorePedacoLimpo.chave(chave, limpar);
        boolean certo = true;
        StringBuilder detalhe = new StringBuilder();
        for (boolean doCadaver : new boolean[] {true, false}) {
            Dono d = dono(doCadaver);
            IsoDeadBody pedaco = pedacoDe(d);
            Medida antes = medir(d.visual, d.dados, d.roupa);
            GorePedacoLimpo.nascer(pedaco);
            Medida doPedaco = medir(pedaco.getHumanVisual(), pedaco.getModData(), roupaDe(pedaco.getHumanVisual()));
            Medida depois = medir(d.visual, d.dados, d.roupa);
            certo &= regra.ok(doPedaco) && antes.equals(depois);
            detalhe.append(doCadaver ? "cadaver:" : "vida:").append(doPedaco).append(' ');
        }
        GorePedacoLimpo.padrao();
        conferir(nome, certo, GorePedacoLimpo.estado() + " " + detalhe);
    }

    record Dono(HumanVisual visual, KahluaTableImpl dados, List<ItemVisual> roupa) {
    }

    record Medida(float sangue, float sujeira, float buracos, boolean feridas, float sangueDaRoupa) {
    }

    private static Dono dono(boolean cadaver) throws Exception {
        HumanVisual visual;
        KahluaTableImpl dados = new KahluaTableImpl(new HashMap<>());
        if (cadaver) {
            IsoDeadBody c = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
            campo(c, "wasZombie", true);
            visual = new HumanVisual(c);
            campo(c, "baseVisual", visual);
        } else {
            IsoZombie z = (IsoZombie) semConstrutor(IsoZombie.class);
            visual = new HumanVisual(z);
            campo(z, "humanVisual", visual);
        }
        for (BloodBodyPartType p : PARTES) {
            visual.setBlood(p, 0.9f);
            visual.setDirt(p, 0.6f);
            visual.setHole(p);
        }
        dados.rawset(GoreFeridaVisivel.CHAVE_DO_CADAVER, FERIDAS);
        List<ItemVisual> roupa = new ArrayList<>();
        ItemVisual calca = new ItemVisual();
        calca.setItemType("Base.Trousers");
        calca.setClothingItemName("Trousers");
        for (BloodBodyPartType p : PARTES) {
            calca.setBlood(p, 0.8f);
            calca.setDirt(p, 0.5f);
        }
        roupa.add(calca);
        visual.getBodyVisuals().add(calca);
        return new Dono(visual, dados, roupa);
    }

    private static IsoDeadBody pedacoDe(Dono d) throws Exception {
        IsoDeadBody pedaco = (IsoDeadBody) semConstrutor(IsoDeadBody.class);
        campo(pedaco, "wasZombie", true);
        HumanVisual visual = new HumanVisual(pedaco);
        campo(pedaco, "baseVisual", visual);
        for (int i = 0; i < BloodBodyPartType.MAX.index(); i++) {
            BloodBodyPartType p = BloodBodyPartType.FromIndex(i);
            visual.setBlood(p, d.visual.getBlood(p));
            visual.setDirt(p, d.visual.getDirt(p));
            if (d.visual.getHole(p) > 0.0f) {
                visual.setHole(p);
            }
        }
        for (ItemVisual v : d.roupa) {
            ItemVisual copia = new ItemVisual();
            copia.copyFrom(v);
            visual.getBodyVisuals().add(copia);
        }
        KahluaTableImpl dados = new KahluaTableImpl(new HashMap<>());
        dados.rawset(GoreFeridaVisivel.CHAVE_DO_CADAVER, d.dados.rawget(GoreFeridaVisivel.CHAVE_DO_CADAVER));
        campo(pedaco, "table", dados);
        return pedaco;
    }

    private static List<ItemVisual> roupaDe(HumanVisual visual) {
        List<ItemVisual> roupa = new ArrayList<>();
        for (ItemVisual v : visual.getBodyVisuals()) {
            if (v != null && v.getItemType() != null) {
                roupa.add(v);
            }
        }
        return roupa;
    }

    private static Medida medir(HumanVisual v, se.krka.kahlua.vm.KahluaTable dados, List<ItemVisual> roupa) {
        float sangue = 0.0f;
        float sujeira = 0.0f;
        float buracos = 0.0f;
        float daRoupa = 0.0f;
        for (BloodBodyPartType p : PARTES) {
            sangue += v.getBlood(p);
            sujeira += v.getDirt(p);
            buracos += v.getHole(p);
            for (ItemVisual r : roupa) {
                daRoupa += r.getBlood(p);
            }
        }
        return new Medida(sangue, sujeira, buracos, dados != null && dados.rawget(GoreFeridaVisivel.CHAVE_DO_CADAVER) != null, daRoupa);
    }

    private static void ligacoes() throws Exception {
        String corte = RT + "GoreCorte.class";
        conferir("o_nascimento_do_pedaco_e_um_lugar_so", chama(corte, "vestirParte", "nascer") == 1 && chama(corte, "soltarDoCadaver", "vestirParte") == 1
                && chama(corte, "soltarDoCadaver", "semSaque") == 0, "vestirParte_chama_nascer=" + chama(corte, "vestirParte", "nascer"));
        StringBuilder sem = new StringBuilder();
        List<String> caminhos = new ArrayList<>();
        for (MethodModel m : metodos(corte)) {
            if (m.code().isEmpty()) {
                continue;
            }
            boolean cria = false;
            boolean veste = false;
            for (CodeElement e : m.code().get()) {
                if (e instanceof InvokeInstruction i) {
                    cria |= i.name().equalsString("<init>") && i.owner().asInternalName().equals("zombie/iso/objects/IsoDeadBody");
                    veste |= i.name().equalsString("vestirParte");
                }
            }
            if (cria) {
                caminhos.add(m.methodName().stringValue());
                if (!veste) {
                    sem.append(m.methodName().stringValue()).append(' ');
                }
            }
        }
        conferir("todo_caminho_que_cria_pedaco_passa_pela_limpeza", sem.length() == 0 && caminhos.size() >= 6, "caminhos=" + caminhos + " sem_limpeza=" + sem);
        conferir("cratera_do_pedaco_da_cabeca_estourada_entra_depois_da_limpeza", ordem(corte, "soltarPedaco", "vestirParte", "serializar", "lancarParte"), "");
        conferir("pedaco_limpo_antes_de_ir_ao_chao_e_a_rede", ordem(corte, "soltarDoCadaver", "colocar", "vestirParte", "porNoChao", "sendCorpse")
                && ordem(corte, "soltarParteLivre", "vestirParte", "lancarParte") && ordem(corte, "soltarParteCabeca", "vestirParte", "lancarParte")
                && ordem(corte, "nascerMetadeDeBaixo", "vestirParte", "porNoChao", "sendCorpse"), "");
    }

    private static List<MethodModel> metodos(String recurso) throws Exception {
        try (InputStream in = GorePedacoLimpoMesa.class.getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                return List.of();
            }
            return ClassFile.of().parse(in.readAllBytes()).methods();
        }
    }

    private static int chama(String recurso, String metodo, String alvo) throws Exception {
        int n = 0;
        boolean achou = false;
        for (MethodModel m : metodos(recurso)) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            achou = true;
            for (CodeElement e : m.code().get()) {
                if (e instanceof InvokeInstruction i && i.name().equalsString(alvo)) {
                    n++;
                }
            }
        }
        return achou ? n : -1;
    }

    private static boolean ordem(String recurso, String metodo, String... alvos) throws Exception {
        for (MethodModel m : metodos(recurso)) {
            if (!m.methodName().equalsString(metodo) || m.code().isEmpty()) {
                continue;
            }
            int proximo = 0;
            for (CodeElement e : m.code().get()) {
                if (proximo < alvos.length && e instanceof InvokeInstruction i && i.name().equalsString(alvos[proximo])) {
                    proximo++;
                }
            }
            if (proximo == alvos.length) {
                return true;
            }
        }
        return false;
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
