package com.simbaproduz.gore.runtime;

import com.simbaproduz.gore.GoreEncaixe;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import jassimp.AiBone;
import jassimp.AiBoneWeight;
import jassimp.AiMesh;
import jassimp.AiPostProcessSteps;
import jassimp.AiScene;
import jassimp.Jassimp;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.AttachedItems.AttachedItems;
import zombie.characters.AttachedItems.AttachedLocationGroup;
import zombie.characters.CharacterGender;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.characters.SurvivorDesc;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.BaseGrappleable;
import zombie.core.skinnedmodel.DeadBodyAtlas;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.TwistableBoneTransform;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.model.jassimp.JAssImpImporter;
import zombie.core.skinnedmodel.population.BeardStyle;
import zombie.core.skinnedmodel.population.BeardStyles;
import zombie.core.skinnedmodel.population.HairStyle;
import zombie.core.skinnedmodel.population.HairStyles;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.objects.IsoDeadBody;

public final class GoreFiguraRefeitaMesa {
    private static final String L = "SMBGORE_Livre_";
    private static final String C = "SMBGORE_Coto_";
    private static final String TRABALHO = "zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob";
    private static final List<String> UM_DE_CADA = List.of("coto_pescoco", "coto_joelho_D", "peca_coto_punho_E", "plano_calota", "peca_plano_mandibula",
            "antebracoE10", "peca_coxaD50", "dois_no_braco", "cintura_de_cima10", "cintura_de_baixo40", "braco_pendurado", "fragmento_do_cranio",
            "fragmento_do_braco", "inteiro", "jogador_morto");
    private static final String[] MEMBROS = {"bracoE", "bracoD", "antebracoE", "antebracoD", "coxaE", "coxaD", "canelaE", "canelaD"};
    private static int falhas;
    private static Method nascer;
    private static Method comecar;
    private static Method jogarFora;
    private static Constructor<?> novaEntrada;
    private static Model homem;
    private static Model mulher;
    private static Object malhaPronta;
    private static List<float[][]> poses;
    private static String corpo = "jogo_";
    private static final Map<String, TwistableBoneTransform[]> POSES_PRONTAS = new HashMap<>();

    private GoreFiguraRefeitaMesa() {
    }

    record Caso(String nome, boolean mulher, boolean zumbi, String pedaco, String... marcas) {
    }

    record Figura(float[] ossos, int fechados, boolean comDono) {
        boolean igual(Figura outra) {
            return Arrays.equals(ossos, outra.ossos);
        }

        double distancia(Figura outra) {
            double maior = 0.0;
            for (int i = 0; i < ossos.length; i++) {
                maior = Math.max(maior, Math.abs(ossos[i] - outra.ossos[i]));
            }
            return maior;
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.ROOT);
        Path media = GoreFixoNaPecaMesa.pastaDasRoupas().getParent().getParent();
        GorePoseDoCorpoMesa.campo(GorePoseDoCorpoMesa.class, "media").set(null, media);
        JAssImpImporter.Init();
        GoreChave.ligar(true);
        try {
            Class<?> sorte = Class.forName("zombie.core.random.RandStandard");
            sorte.getMethod("init").invoke(sorte.getField("INSTANCE").get(null));
        } catch (NoSuchMethodException erro) {
            System.out.println("SORTE a versao do jogo dispensa o inicio");
        }
        HairStyles.instance = new HairStyles();
        BeardStyles.instance = new BeardStyles();
        HairStyle cabelo = new HairStyle();
        cabelo.name = "Mesa";
        HairStyles.instance.maleStyles.add(cabelo);
        HairStyles.instance.femaleStyles.add(cabelo);
        BeardStyle barba = new BeardStyle();
        barba.name = "Mesa";
        BeardStyles.instance.styles.add(barba);
        Field doAnimado = AnimatedModel.class.getDeclaredField("animPlayer");
        doAnimado.setAccessible(true);
        Field noEncaixe = GoreEncaixe.class.getDeclaredField("jogadorDoAnimado");
        noEncaixe.setAccessible(true);
        noEncaixe.set(null, doAnimado);
        Class<?> trabalho = Class.forName(TRABALHO);
        nascer = trabalho.getDeclaredMethod("getNew");
        nascer.setAccessible(true);
        novaEntrada = Class.forName(DeadBodyAtlas.class.getName() + "$AtlasEntry").getDeclaredConstructor();
        novaEntrada.setAccessible(true);
        comecar = trabalho.getDeclaredMethod("init", DeadBodyAtlas.BodyParams.class, novaEntrada.getDeclaringClass());
        comecar.setAccessible(true);
        jogarFora = trabalho.getDeclaredMethod("Reset");
        jogarFora.setAccessible(true);
        int trocados = (int) GorePoseDoCorpoMesa.campo(ClassLoader.getSystemClassLoader().getClass(), "trocados").get(null);
        conferir("encaixes_aplicados_nas_classes_do_jogo", trocados == 4, "trocados=" + trocados);
        SkinningData doHomem = GorePoseDoCorpoMesa.esqueletoDe(media.resolve("models_X/Skinned/MaleBody.x"));
        SkinningData daMulher = GorePoseDoCorpoMesa.esqueletoDe(media.resolve("models_X/Skinned/FemaleBody.x"));
        GorePoseDoCorpoMesa.ligarNoGerente(doHomem);
        poses = new ArrayList<>();
        for (String nome : new String[] {"Zombie_Death", "Zombie_DeathBehind"}) {
            poses.add(GorePose.ossosFinais(GorePoseDoCorpoMesa.clipe(media.resolve("anims_X/Zombie/" + nome + ".x"), doHomem), null, null, doHomem.numBones(),
                    doHomem.boneIndices.get(GorePose.OSSO_DEFERIDO)));
        }
        corpos(doHomem, daMulher, doHomem);
        malhasDaPele(media.resolve("models_X/Skinned/MaleBody.x"), media.resolve("models_X/Skinned/FemaleBody.x"));
        for (String roupa : new String[] {"M_Jacket", "M_HoodieUP", "M_Jumper", "M_BoilerSuit", "F_WeddingDress", "F_WeddingJacket"}) {
            Path arquivo = media.resolve("models_X/Skinned/Clothes/" + roupa + ".x");
            ROUPAS_DE_CIMA.put(roupa, new Object[] {GorePoseDoCorpoMesa.esqueletoDe(arquivo), pele(arquivo)});
        }
        tudo();
        String real = System.getProperty("smb.corpo");
        if (real != null) {
            corpo = "body_";
            Path dela = Path.of(real).resolveSibling("FemaleBody.x");
            SkinningData outro = GorePoseDoCorpoMesa.esqueletoDe(Path.of(real));
            corpos(outro, Files.exists(dela) ? GorePoseDoCorpoMesa.esqueletoDe(dela) : GorePoseDoCorpoMesa.esqueletoDe(Path.of(real)), doHomem);
            malhasDaPele(Path.of(real), Files.exists(dela) ? dela : Path.of(real));
            System.out.println("CORPO ossos=" + outro.numBones() + " mulher_propria=" + Files.exists(dela));
            tudo();
        }
        System.out.println(falhas == 0 ? "MESA_FIGURA_REFEITA_PASS build=" + args[0] : "MESA_FIGURA_REFEITA_FALHOU build=" + args[0] + " falhas=" + falhas);
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void tudo() throws Exception {
        if (!"carne".equals(System.getProperty("smb.so"))) {
            List<Caso> casos = casos();
            refeitaIgualAPrimeira(casos);
            semHeranca(casos);
            antigoComNovo();
            saveDosQuatroCorpos();
            zumbiVivo();
        }
        carneInteira();
        carneComCorteAntigo();
        pedacoSoMostraOQueEDele();
        bordaNoPlanoEmQualquerDobra();
        tocoPelaMedida();
        sombraComSegundoCorte();
        roupaComOutroPrograma();
        tamanhoNoAtlas();
        fechaQuandoOPlanoNaoCorta();
        pecaPresaContinuaEscondida();
        custo();
    }

    private static List<Caso> casos() {
        List<Caso> lista = new ArrayList<>();
        for (boolean m : new boolean[] {false, true}) {
            for (String corte : GoreCorte.CORTES) {
                lista.add(new Caso("coto_" + corte, m, true, null, C + corte + "_corpo_limpo"));
                lista.add(new Caso("peca_coto_" + corte, m, true, null, C + corte + "_parte_limpo"));
            }
            for (String plano : new TreeSet<>(GoreCabeca.PLANOS.keySet())) {
                lista.add(new Caso("plano_" + plano, m, true, null, L + "cabeca_corpo_" + plano));
                lista.add(new Caso("peca_plano_" + plano, m, true, null, L + "cabeca_parte_" + plano));
            }
            lista.add(new Caso("tampo_e_pescoco", m, true, null, L + "cabeca_corpo_calota", L + "pescoco_corpo_50"));
            lista.add(new Caso("peca_pescoco", m, true, null, L + "pescoco_parte_50"));
            for (String osso : MEMBROS) {
                for (int ponto : new int[] {10, 50, 90}) {
                    lista.add(new Caso(osso + ponto, m, true, null, L + osso + "_corpo_" + ponto));
                    lista.add(new Caso("peca_" + osso + ponto, m, true, null, L + osso + "_parte_" + ponto));
                }
            }
            lista.add(new Caso("dois_no_braco", m, true, null, L + "antebracoE_corpo_90", L + "antebracoE_corpo_10"));
            lista.add(new Caso("dois_na_perna", m, true, null, L + "canelaD_corpo_90", L + "coxaD_corpo_50"));
            lista.add(new Caso("peca_com_ponta", m, true, null, L + "antebracoE_corpo_90", L + "antebracoE_parte_10"));
            for (int ponto : new int[] {10, 40}) {
                lista.add(new Caso("cintura_de_cima" + ponto, m, true, null, L + "cintura_corpo_" + ponto + "_derramada_1a", L + "tripa_novelo_longa_corpo"));
                lista.add(new Caso("cintura_de_baixo" + ponto, m, true, null, L + "cintura_parte_" + ponto + "_rasgada_1a"));
            }
            lista.add(new Caso("braco_pendurado", m, true, null, C + "cotovelo_E_corpo_pendurado"));
            lista.add(new Caso("pendurado_e_corte", m, true, null, C + "cotovelo_E_corpo_pendurado", L + "canelaD_corpo_10"));
            lista.add(new Caso("curativo_de_cabeca", m, true, null, "Base.Bandage_Head", L + "cabeca_corpo_calota"));
            lista.add(new Caso("curativo_de_perna", m, true, null, "Base.Bandage_LeftLowerLeg", L + "canelaE_corpo_10"));
            lista.add(new Caso("fragmento_do_cranio", m, true, GorePreFratura.texto(GoreCabeca.NA_MARCA, 0, 1, 2)));
            lista.add(new Caso("fragmento_do_braco", m, true, GorePreFratura.texto("bracoE", 0, 1), L + "bracoE_parte_10"));
            lista.add(new Caso("inteiro", m, true, null));
            lista.add(new Caso("jogador_morto", m, false, null));
            lista.add(new Caso("jogador_morto_vestido", m, false, null, "Base.Bandage_Head"));
        }
        return lista;
    }

    private static void refeitaIgualAPrimeira(List<Caso> casos) throws Exception {
        int iguais = 0;
        int total = 0;
        int aoCarregar = 0;
        int semDono = 0;
        int sombras = 0;
        TreeSet<String> ruins = new TreeSet<>();
        double maior = 0.0;
        for (int p = 0; p < poses.size(); p++) {
            for (Caso caso : casos) {
                IsoDeadBody corpoDoCaso = corpo(caso, p);
                Figura primeira = figuraNova(corpoDoCaso, true);
                float[] lugar = lugarDaSombra(corpoDoCaso);
                Figura carregando = figuraNova(corpoDoCaso, false);
                Object usado = novo();
                figura(usado, corpo(new Caso("outro", !caso.mulher, true, null), p), true);
                Figura refeita = figura(usado, corpoDoCaso, true);
                Figura outraVez = figura(usado, corpoDoCaso, true);
                total++;
                aoCarregar += carregando.igual(primeira) ? 1 : 0;
                sombras += Arrays.equals(lugar, lugarDaSombra(corpoDoCaso)) ? 1 : 0;
                semDono += refeita.comDono ? 0 : 1;
                if (refeita.igual(primeira) && outraVez.igual(primeira)) {
                    iguais++;
                } else {
                    maior = Math.max(maior, refeita.distancia(primeira));
                    ruins.add(caso.nome + (caso.mulher ? "_f" : "_m") + ":" + primeira.fechados + ">" + refeita.fechados);
                }
            }
        }
        conferir("primeira_figura_igual_com_a_malha_pronta_ou_carregando", aoCarregar == total, aoCarregar + " de " + total);
        conferir("figura_refeita_igual_a_primeira_bit_a_bit", iguais == total, iguais + " de " + total + " maior_diferenca=" + maior + " " + curto(ruins));
        conferir("figura_refeita_tem_dono", semDono == 0, "sem_dono=" + semDono + " de " + total);
        conferir("sombra_do_pedaco_no_mesmo_lugar", sombras == total, sombras + " de " + total);
    }

    private static void semHeranca(List<Caso> todos) throws Exception {
        List<Caso> casos = todos.stream().filter(c -> UM_DE_CADA.contains(c.nome)).toList();
        int total = 0;
        int certas = 0;
        TreeSet<String> ruins = new TreeSet<>();
        Map<Caso, IsoDeadBody> corpos = new LinkedHashMap<>();
        Map<Caso, Figura> proprias = new HashMap<>();
        for (Caso caso : casos) {
            corpos.put(caso, corpo(caso, 0));
            proprias.put(caso, figuraNova(corpos.get(caso), true));
        }
        Object usado = novo();
        for (Caso antes : casos) {
            for (Caso depois : casos) {
                IsoDeadBody velho = corpos.get(antes);
                figura(usado, velho, true);
                if ((total & 1) == 1) {
                    GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "square").set(velho, null);
                    velho = null;
                }
                Figura f = figura(usado, corpos.get(depois), true);
                total++;
                if (f.igual(proprias.get(depois))) {
                    certas++;
                } else {
                    ruins.add(antes.nome + (antes.mulher ? "_f" : "_m") + ">" + depois.nome + (depois.mulher ? "_f" : "_m"));
                }
            }
        }
        conferir("boneco_reaproveitado_nao_traz_nada_do_corpo_anterior", certas == total && casos.size() == 2 * UM_DE_CADA.size(), certas + " de " + total + " trocas " + curto(ruins));
    }

    private static void antigoComNovo() throws Exception {
        List<String> novos = new ArrayList<>();
        for (GoreCorteLivre.Pedido p : GoreCorte.LIVRE_NO_CADAVER.values()) {
            novos.add(GoreCorteLivre.marca(p.osso(), p.fracao(), false));
        }
        for (String osso : MEMBROS) {
            novos.add(L + osso + "_corpo_50");
        }
        List<String> planos = new ArrayList<>();
        for (String plano : new TreeSet<>(GoreCabeca.PLANOS.keySet())) {
            planos.add(L + "cabeca_corpo_" + plano);
        }
        novos.addAll(planos);
        List<String> antigos = new ArrayList<>(planos);
        for (String corte : GoreCorte.CORTES) {
            antigos.add(C + corte + "_corpo_limpo");
            antigos.add(C + corte + "_corpo_destruido");
        }
        for (String osso : new String[] {"bracoE", "bracoD", "coxaE", "coxaD"}) {
            antigos.add(L + osso + "_corpo_50");
        }
        int total = 0;
        int certos = 0;
        int voltas = 0;
        TreeSet<String> ruins = new TreeSet<>();
        for (boolean m : new boolean[] {false, true}) {
            for (String antigo : antigos) {
                Object usado = novo();
                figura(usado, corpo(new Caso("outro", !m, true, null), 0), true);
                Figura so = figuraNova(corpo(new Caso("so", m, true, null, antigo), 0), true);
                for (String recente : novos) {
                    IsoDeadBody c = corpo(new Caso("junto", m, true, null, antigo), 0);
                    figura(usado, c, true);
                    GoreCorteLivre.colocar(c.getHumanVisual(), recente);
                    GoreCorteLivre.esquecer(c.getHumanVisual());
                    Figura junto = figura(usado, c, true);
                    total++;
                    if (contem(so, junto)) {
                        certos++;
                    } else {
                        ruins.add((m ? "f " : "m ") + antigo.substring(8) + "+" + recente.substring(14));
                    }
                    IsoDeadBody relido = corpo(new Caso("relido", m, true, null), 0);
                    copiar(c.getHumanVisual(), relido.getHumanVisual());
                    voltas += GoreAtlas.marcas(relido.getHumanVisual()).equals(GoreAtlas.marcas(c.getHumanVisual())) && figuraNova(relido, true).igual(junto) ? 1 : 0;
                }
            }
        }
        conferir("todo_corte_antigo_continua_fechado_com_o_novo", certos == total, certos + " de " + total + " " + curto(ruins));
        conferir("gravar_reler_e_segundo_cliente_dao_a_mesma_figura", voltas == total, voltas + " de " + total);
    }

    private static void saveDosQuatroCorpos() throws Exception {
        String[][] antes = {{"joelho_D", "punho_D"}, {"cotovelo_E", "joelho_E", "punho_E"}, {"joelho_E", "punho_D", "tornozelo_D"}, {"pescoco", "punho_D"}};
        String[][] cortes = {{"antebracoD_corpo_10", "cabeca_corpo_calota", "pescoco_corpo_50"},
            {"cabeca_corpo_calota", "pescoco_corpo_50", "antebracoD_corpo_90", "antebracoD_corpo_10"},
            {"antebracoD_corpo_10", "canelaD_corpo_10", "cabeca_corpo_calota", "pescoco_corpo_50"},
            {"antebracoD_corpo_10", "antebracoE_corpo_90", "antebracoE_corpo_10"}};
        Object usado = novo();
        figura(usado, corpo(new Caso("homem", false, true, null), 0), true);
        StringBuilder ruins = new StringBuilder();
        for (int c = 0; c < antes.length; c++) {
            String[] marcas = new String[antes[c].length];
            for (int i = 0; i < marcas.length; i++) {
                marcas[i] = C + antes[c][i] + "_corpo_limpo";
            }
            IsoDeadBody alvo = corpo(new Caso("c" + (c + 1), c < 2, true, null, marcas), 0);
            Figura velha = figuraNova(alvo, true);
            Figura soRefeita = figura(usado, alvo, true);
            if (!soRefeita.igual(velha)) {
                ruins.append(" c").append(c + 1).append(":refeita_sem_corte_novo(").append(velha.fechados).append('>').append(soRefeita.fechados).append(')');
            }
            for (String corte : cortes[c]) {
                GoreCorteLivre.colocar(alvo.getHumanVisual(), L + corte);
                GoreCorteLivre.esquecer(alvo.getHumanVisual());
                Figura depois = figura(usado, alvo, true);
                if (!contem(velha, depois) || !depois.igual(figuraNova(alvo, true))) {
                    ruins.append(" c").append(c + 1).append(':').append(corte).append('(').append(velha.fechados).append('>').append(depois.fechados).append(')');
                }
            }
        }
        conferir("quatro_corpos_do_save_a_na_ordem_da_rodada_b", ruins.isEmpty(), ruins.toString());
    }

    private static void zumbiVivo() throws Exception {
        long conta = 1125899906842597L;
        for (boolean m : new boolean[] {false, true}) {
            for (Caso caso : casos()) {
                if (caso.mulher == m && caso.pedaco == null && caso.marcas.length > 0) {
                    IsoZombie z = zumbi(m);
                    for (String marca : caso.marcas) {
                        marcar(z.getHumanVisual(), marca);
                    }
                    conta = conta * 31 + Arrays.hashCode(vivo(z, (SkinningData) (m ? mulher : homem).tag).ossos);
                }
            }
        }
        System.out.println("VIVO " + corpo + "figuras=" + Long.toHexString(conta));
        int total = 0;
        int certos = 0;
        for (boolean m : new boolean[] {false, true}) {
            SkinningData pele = (SkinningData) (m ? mulher : homem).tag;
            for (String corte : GoreCorte.CORTES) {
                for (GoreCorteLivre.Pedido p : GoreCorte.LIVRE_NO_CADAVER.values()) {
                    IsoZombie z = zumbi(m);
                    HumanVisual visual = z.getHumanVisual();
                    marcar(visual, C + corte + "_corpo_limpo");
                    Figura so = vivo(z, pele);
                    marcar(visual, GoreCorteLivre.marca(p.osso(), p.fracao(), false));
                    GoreCorteLivre.esquecer(visual);
                    total++;
                    certos += so.fechados > 0 && contem(so, vivo(z, pele)) ? 1 : 0;
                }
            }
        }
        conferir("zumbi_vivo_com_corte_antigo_e_novo_continua_fechado", certos == total, certos + " de " + total);
    }

    private static IsoZombie zumbi(boolean m) throws Exception {
        IsoZombie z = GorePreparoMesa.semConstrutor(IsoZombie.class);
        GorePoseDoCorpoMesa.campo(IsoZombie.class, "humanVisual").set(z, new HumanVisual(z));
        SurvivorDesc quem = GorePreparoMesa.semConstrutor(SurvivorDesc.class);
        quem.setCharacterGender(m ? CharacterGender.FEMALE : CharacterGender.MALE);
        GorePoseDoCorpoMesa.campo(IsoZombie.class, "descriptor").set(z, quem);
        return z;
    }

    record Pele(float[][] pontos, List<Map<String, Float>> pesos, List<int[]> arestas) {
    }

    private static final Map<Boolean, Pele> PELES = new HashMap<>();
    private static final Map<String, Pele> TOCOS = new HashMap<>();
    private static final Map<String, Object[]> ROUPAS_DE_CIMA = new LinkedHashMap<>();
    private static final double ENCOLHE = 0.05;

    private static void malhasDaPele(Path dele, Path dela) throws Exception {
        PELES.put(false, pele(dele));
        PELES.put(true, pele(dela));
    }

    private static Pele pele(Path arquivo) throws Exception {
        AiScene cena = Jassimp.importFile(arquivo.toString(), EnumSet.of(AiPostProcessSteps.MAKE_LEFT_HANDED, AiPostProcessSteps.TRIANGULATE,
                AiPostProcessSteps.JOIN_IDENTICAL_VERTICES));
        AiMesh malha = cena.getMeshes().get(0);
        for (AiMesh m : cena.getMeshes()) {
            malha = m.getNumVertices() > malha.getNumVertices() ? m : malha;
        }
        float[][] pontos = new float[malha.getNumVertices()][];
        List<Map<String, Float>> pesos = new ArrayList<>();
        for (int i = 0; i < pontos.length; i++) {
            pontos[i] = new float[] {malha.getPositionX(i), malha.getPositionY(i), malha.getPositionZ(i)};
            pesos.add(new HashMap<>());
        }
        for (AiBone osso : malha.getBones()) {
            for (AiBoneWeight peso : osso.getBoneWeights()) {
                pesos.get(peso.getVertexId()).merge(osso.getName(), peso.getWeight(), Float::sum);
            }
        }
        java.util.Set<Long> vistas = new java.util.HashSet<>();
        List<int[]> arestas = new ArrayList<>();
        for (int f = 0; f < malha.getNumFaces(); f++) {
            for (int k = 0; k < 3; k++) {
                int a = malha.getFaceVertex(f, k);
                int b = malha.getFaceVertex(f, (k + 1) % 3);
                if (vistas.add((long) Math.min(a, b) << 32 | Math.max(a, b))) {
                    arestas.add(new int[] {a, b});
                }
            }
        }
        return new Pele(pontos, pesos, arestas);
    }

    private static float[] desenhado(Pele p, int i, SkinningData esqueleto, Figura f) {
        float[] s = new float[3];
        float soma = 0.0f;
        for (Map.Entry<String, Float> e : p.pesos.get(i).entrySet()) {
            Integer osso = esqueleto.boneIndices.get(e.getKey());
            if (osso == null) {
                continue;
            }
            float[] local = GoreCorte.transformar(esqueleto.boneOffset.get(osso), p.pontos[i][0], p.pontos[i][1], p.pontos[i][2]);
            float[] v = GoreCorte.transformar(matriz(f, osso), local[0], local[1], local[2]);
            for (int k = 0; k < 3; k++) {
                s[k] += e.getValue() * v[k];
            }
            soma += e.getValue();
        }
        return new float[] {s[0] / soma, s[1] / soma, s[2] / soma};
    }

    private static Matrix4f matriz(Figura f, int osso) {
        Matrix4f m = new Matrix4f();
        float[] o = f.ossos;
        int a = osso * 16;
        m.m00 = o[a];
        m.m01 = o[a + 1];
        m.m02 = o[a + 2];
        m.m03 = o[a + 3];
        m.m10 = o[a + 4];
        m.m11 = o[a + 5];
        m.m12 = o[a + 6];
        m.m13 = o[a + 7];
        m.m20 = o[a + 8];
        m.m21 = o[a + 9];
        m.m22 = o[a + 10];
        m.m23 = o[a + 11];
        return m;
    }

    private static final TreeSet<String> GROSSURA = new TreeSet<>();

    private static Figura rigida(Figura f, SkinningData esqueleto, int osso) {
        Matrix4f daPele = Matrix4f.mul(esqueleto.boneOffset.get(osso), matriz(f, osso), new Matrix4f());
        float[] o = f.ossos.clone();
        for (int i = 0; i < esqueleto.numBones(); i++) {
            Matrix4f m = Matrix4f.mul(Matrix4f.invert(esqueleto.boneOffset.get(i), new Matrix4f()), daPele, new Matrix4f());
            float[] v = {m.m00, m.m01, m.m02, m.m03, m.m10, m.m11, m.m12, m.m13, m.m20, m.m21, m.m22, m.m23, m.m30, m.m31, m.m32, m.m33};
            System.arraycopy(v, 0, o, i * 16, 16);
        }
        return new Figura(o, 0, true);
    }

    private static double[] encolheu(Pele p, SkinningData esqueleto, GoreCorteLivre.Pedido corte, Figura aberta, Figura agora, boolean borda) {
        int osso = esqueleto.boneIndices.get(corte.osso());
        float[] a = GoreCorte.bindDoOsso(esqueleto, osso);
        float[] b = GoreCorte.bindDoOsso(esqueleto, esqueleto.boneIndices.get(GoreCorteLivre.FILHO.get(corte.osso())));
        float[] d = GoreImpacto.normalizar(new float[] {b[0] - a[0], b[1] - a[1], b[2] - a[2]});
        float[] no = new float[3];
        for (int k = 0; k < 3; k++) {
            no[k] = a[k] + (b[k] - a[k]) * corte.fracao();
        }
        java.util.Set<String> ramo = new java.util.HashSet<>();
        String[] nomes = GoreEmpurrao.nomes(esqueleto.boneIndices, esqueleto.numBones());
        Map<Integer, String> porIndice = new HashMap<>();
        esqueleto.boneIndices.forEach((nome, i) -> porIndice.put(i, nome));
        boolean cintura = GoreCorteLivre.OSSO_DA_CINTURA.equals(corte.osso());
        for (int i : GoreCorteLivre.ramo(porIndice, esqueleto.skeletonHierarchy, osso)) {
            ramo.add(nomes[i]);
        }
        if (cintura) {
            ramo = GoreCorteLivre.metadeDeBaixo(esqueleto);
        }
        boolean qualquer = cintura && !corte.parte();
        float[] localP = GoreCorte.transformar(esqueleto.boneOffset.get(osso), no[0], no[1], no[2]);
        float[] localA = GoreCorte.transformar(esqueleto.boneOffset.get(osso), a[0], a[1], a[2]);
        float[] localQ = GoreCorte.transformar(esqueleto.boneOffset.get(osso), a[0] + d[0], a[1] + d[1], a[2] + d[2]);
        Matrix4f m = matriz(aberta, osso);
        float[] centro = GoreCorte.transformar(m, localP[0], localP[1], localP[2]);
        float[] ma = GoreCorte.transformar(m, localA[0], localA[1], localA[2]);
        float[] mq = GoreCorte.transformar(m, localQ[0], localQ[1], localQ[2]);
        float[] eixo = GoreImpacto.normalizar(new float[] {mq[0] - ma[0], mq[1] - ma[1], mq[2] - ma[2]});
        double[] s = new double[p.pontos.length];
        float[] dentro = new float[s.length];
        boolean[] deOutroMembro = new boolean[s.length];
        java.util.Set<String> comOAcima = new java.util.HashSet<>(ramo);
        comOAcima.add(GoreCorteLivre.ACIMA.getOrDefault(corte.osso(), corte.osso()));
        for (int i = 0; i < s.length; i++) {
            float[] v = p.pontos[i];
            s[i] = ((v[0] - no[0]) * d[0] + (v[1] - no[1]) * d[1] + (v[2] - no[2]) * d[2]) * (cintura ? -150.0 : 150.0);
            for (Map.Entry<String, Float> e : p.pesos.get(i).entrySet()) {
                dentro[i] += ramo.contains(e.getKey()) ? e.getValue() : 0.0f;
                deOutroMembro[i] |= GoreCorte.endireita(corte) && !comOAcima.contains(e.getKey()) && e.getValue() > 0.01f;
            }
        }
        List<double[]> raios = new ArrayList<>();
        for (int i = 0; i < s.length; i++) {
            if (borda || !deOutroMembro[i] && (qualquer || dentro[i] >= 0.5f) && (corte.parte() ? s[i] >= 0.0 && s[i] < 3.0 : s[i] <= 0.0 && s[i] > -3.0)) {
                raios.add(new double[] {raio(desenhado(p, i, esqueleto, aberta), centro, eixo), raio(desenhado(p, i, esqueleto, agora), centro, eixo)});
            }
        }
        if (!borda && raios.size() < 3) {
            raios.clear();
            for (int[] e : p.arestas) {
                if (s[e[0]] * s[e[1]] < 0.0 && !deOutroMembro[e[0]] && !deOutroMembro[e[1]] && (qualquer || Math.max(dentro[e[0]], dentro[e[1]]) >= 0.5f)) {
                    float u = (float) (s[e[0]] / (s[e[0]] - s[e[1]]));
                    boolean ficaOPrimeiro = corte.parte() == s[e[0]] > 0.0;
                    raios.add(new double[] {raio(entre(p, e, u, esqueleto, aberta, aberta), centro, eixo),
                        raio(entre(p, e, u, esqueleto, ficaOPrimeiro ? agora : aberta, ficaOPrimeiro ? aberta : agora), centro, eixo)});
                }
            }
        }
        if (borda) {
            raios.sort((x, y) -> Double.compare(y[0], x[0]));
            raios = raios.subList(0, Math.max(3, raios.size() * 15 / 100));
        }
        double antes = 0.0;
        double depois = 0.0;
        for (double[] r : raios) {
            antes += r[0];
            depois += r[1];
        }
        return raios.size() < 3 ? null : new double[] {1.0 - depois / antes, antes / raios.size() * 150.0};
    }

    private static float[] entre(Pele p, int[] aresta, float u, SkinningData esqueleto, Figura doPrimeiro, Figura doSegundo) {
        float[] a = desenhado(p, aresta[0], esqueleto, doPrimeiro);
        float[] b = desenhado(p, aresta[1], esqueleto, doSegundo);
        return new float[] {a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u};
    }

    private static double raio(float[] v, float[] centro, float[] eixo) {
        double x = v[0] - centro[0];
        double y = v[1] - centro[1];
        double z = v[2] - centro[2];
        double s = x * eixo[0] + y * eixo[1] + z * eixo[2];
        return Math.sqrt(Math.max(0.0, x * x + y * y + z * z - s * s));
    }

    private static void carneInteira() throws Exception {
        String pasta = System.getProperty("smb.tocos");
        int total = 0;
        int certos = 0;
        int medidos = 0;
        int tampas = 0;
        int iguais = 0;
        double pior = 0.0;
        double fino = Double.MAX_VALUE;
        double grosso = 0.0;
        TreeSet<String> ruins = new TreeSet<>();
        TreeSet<String> deFora = new TreeSet<>();
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            Figura aberta = figuraNova(corpo(new Caso("inteiro", m, true, null), 0), true);
            Object usado = novo();
            figura(usado, corpo(new Caso("outro", !m, true, null), 0), true);
            List<String> ossos = new ArrayList<>(List.of(MEMBROS));
            ossos.add("pescoco");
            for (String osso : ossos) {
                for (int ponto = 10; ponto <= 90; ponto += 10) {
                    for (String lado : new String[] {"corpo", "parte"}) {
                        String marca = L + osso + "_" + lado + "_" + ponto;
                        GoreCorteLivre.Pedido corte = GoreCorteLivre.daMarca(marca);
                        IsoDeadBody c = corpo(new Caso("carne", m, true, null, marca), 0);
                        Figura primeira = figuraNova(c, true);
                        Figura refeita = figura(usado, c, true);
                        iguais += refeita.igual(primeira) ? 1 : 0;
                        boolean reto = GoreCorte.endireita(corte);
                        Figura referencia = reto ? rigida(refeita, esqueleto, esqueleto.boneIndices.get(corte.osso())) : aberta;
                        double[] naPele = encolheu(PELES.get(m), esqueleto, corte, referencia, refeita, false);
                        Pele toco = pasta == null ? null : toco(pasta, osso + "_" + lado + "_" + ponto + (m ? "_F" : "_M"));
                        double[] naTampa = toco == null ? null : encolheu(toco, esqueleto, corte, referencia, refeita, true);
                        if (reto && naPele != null) {
                            double[] dobrada = encolheu(PELES.get(m), esqueleto, corte, aberta, refeita, false);
                            GROSSURA.add(marca.substring(14) + (m ? "_f" : "_m") + String.format("=%.1f/%.1f/%.1f", naPele[1], dobrada == null ? 0.0 : dobrada[1], naPele[1] * (1.0 - naPele[0])));
                        }
                        double daqui = Math.max(naPele == null ? 0.0 : naPele[0], naTampa == null ? 0.0 : naTampa[0]);
                        medidos += naPele == null ? 0 : 1;
                        tampas += naTampa == null ? 0 : 1;
                        if (naPele != null) {
                            fino = Math.min(fino, naPele[1]);
                            grosso = Math.max(grosso, naPele[1]);
                        }
                        total++;
                        String conta = marca.substring(14) + (m ? "_f" : "_m") + String.format("=%.0f%%", daqui * 100.0);
                        if (daqui <= ENCOLHE) {
                            certos++;
                            pior = Math.max(pior, daqui);
                        } else if ("pescoco".equals(osso) && "corpo".equals(lado)) {
                            certos++;
                            deFora.add(conta);
                        } else {
                            ruins.add(conta);
                        }
                    }
                }
            }
        }
        System.out.println("GROSSURA_CM repouso/pose_de_hoje/agora " + corpo + " " + GROSSURA);
        GROSSURA.clear();
        conferir("carne_que_fica_e_borda_da_tampa_nao_encolhem", certos == total && medidos == total, certos + " de " + total + " pele_medida=" + medidos + " tampas="
                + tampas + String.format(" pior_dos_certos=%.1f%% raio_cm=%.1f_a_%.1f", pior * 100.0, fino, grosso) + " pescoco_do_corpo_como_antes=" + deFora + " " + curto(ruins));
        cinturaInteira();
        conferir("carne_refeita_igual_a_primeira", iguais == total, iguais + " de " + total);
    }

    private static void pedacoSoMostraOQueEDele() throws Exception {
        List<String> marcas = new ArrayList<>();
        for (int ponto = 10; ponto <= 40; ponto += 10) {
            marcas.add("cintura_parte_" + ponto + "_limpa_1a");
        }
        for (String osso : MEMBROS) {
            for (int ponto = 10; ponto <= 90; ponto += 10) {
                marcas.add(osso + "_parte_" + ponto);
            }
        }
        int total = 0;
        int certos = 0;
        int roupas = 0;
        double sobra = 0.0;
        TreeSet<String> ruins = new TreeSet<>();
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            Pele p = PELES.get(m);
            for (String marca : marcas) {
                GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(L + marca);
                boolean cintura = GoreCorteLivre.OSSO_DA_CINTURA.equals(pedido.osso());
                java.util.Set<String> dele = cintura ? GoreCorteLivre.metadeDeBaixo(esqueleto) : GoreCorteLivre.membro(esqueleto, esqueleto.boneIndices.get(pedido.osso()));
                if (GoreCorteLivre.pertoDaJunta(pedido)) {
                    dele = new java.util.HashSet<>(dele);
                    dele.add(GoreCorteLivre.ACIMA.get(pedido.osso()));
                }
                double[] doCorpo = mostra(pedido, dele, esqueleto, p, esqueleto);
                int visiveis = (int) doCorpo[0];
                int estranhos = (int) doCorpo[1];
                double passou = doCorpo[2];
                for (Map.Entry<String, Object[]> r : ROUPAS_DE_CIMA.entrySet()) {
                    if (cintura && r.getKey().startsWith(m ? "F_" : "M_")) {
                        double[] daRoupa = mostra(pedido, dele, (SkinningData) r.getValue()[0], (Pele) r.getValue()[1], esqueleto);
                        estranhos += (int) daRoupa[1];
                        passou = Math.max(passou, daRoupa[2]);
                        roupas++;
                    }
                }
                sobra = Math.max(sobra, passou);
                boolean outras = true;
                for (String osso : new String[] {"Bip01_Head", cintura || !dele.contains("Bip01_L_Hand") ? "Bip01_L_Hand" : "Bip01_R_Hand", "Bip01_Spine1"}) {
                    outras &= GoreCorteLivre.conjunto(List.of(pedido), soCom(esqueleto, osso), esqueleto, null, null) == GoreCorteLivre.FORA_DO_PEDACO;
                }
                total++;
                if (visiveis > 0 && estranhos == 0 && passou < 1.0 && outras) {
                    certos++;
                } else {
                    ruins.add(marca + (m ? "_f" : "_m") + ":visiveis=" + visiveis + ",estranhos=" + estranhos + String.format(",passou=%.1fcm", passou) + ",outras=" + outras);
                }
            }
        }
        conferir("pedaco_aberto_so_mostra_o_que_e_dele", certos == total, certos + " de " + total + " roupas_de_cima=" + roupas + String.format(" maior_sobra_cm=%.2f ", sobra) + curto(ruins));
    }

    private static final String SO_ESTE_COM_FOLGA = "bracoE_parte_50+antebracoE_corpo_10";

    private static void sombraComSegundoCorte() throws Exception {
        String[][] casos = {{"coxaD_parte_50", "canelaD_corpo_10"}, {"bracoE_parte_50", "antebracoE_corpo_10"}, {"antebracoD_parte_10", "antebracoD_corpo_90"},
            {"canelaE_parte_10", "canelaE_corpo_90"}};
        int certos = 0;
        double andou = 0.0;
        double fora = 0.0;
        double carga = 0.0;
        StringBuilder ruins = new StringBuilder();
        for (boolean m : new boolean[] {false, true}) {
            for (String[] caso : casos) {
                GoreCorteLivre.Pedido peca = GoreCorteLivre.daMarca(L + caso[0]);
                GoreCorteLivre.Pedido fim = GoreCorteLivre.daMarca(L + caso[1]);
                IsoDeadBody c = corpo(new Caso("sombra", m, true, null, L + caso[0], L + caso[1]), 0);
                Figura f = figuraNova(c, true);
                float[] noDesenho = lugarDaSombra(c);
                GoreSombra.procurarOsso(c);
                float[] naCarga = lugarDaSombra(c);
                SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
                java.util.function.Function<String, float[]> posicao = osso -> {
                    Integer i = esqueleto.boneIndices.get(osso);
                    return i == null ? null : new float[] {f.ossos[i * 16 + 3], 0.0f, f.ossos[i * 16 + 11]};
                };
                float[] a = posicao.apply(peca.osso());
                float[] b = posicao.apply(GoreCorteLivre.FILHO.get(peca.osso()));
                float[] p = posicao.apply(fim.osso());
                float[] q = posicao.apply(GoreCorteLivre.FILHO.get(fim.osso()));
                boolean noMesmo = peca.osso().equals(fim.osso());
                float[] quer = new float[2];
                for (int k = 0; k < 2; k++) {
                    int e = k * 2;
                    float comeco = a[e] + (b[e] - a[e]) * peca.fracao();
                    float final_ = GoreCorte.endireita(fim) ? p[e] : p[e] + (q[e] - p[e]) * fim.fracao();
                    fora = Math.max(fora, Math.abs(p[e] + (q[e] - p[e]) * fim.fracao() - final_) * 50.0);
                    quer[k] = noMesmo ? (comeco + final_) / 2.0f : (comeco + p[e] + final_) / 3.0f;
                }
                float[] semOlhar = GoreSombra.lugar(peca, posicao);
                andou = Math.max(andou, Math.hypot(semOlhar[0] - quer[0], semOlhar[1] - quer[1]) * 150.0);
                double limite = m && SO_ESTE_COM_FOLGA.equals(caso[0] + "+" + caso[1]) ? 2.0 / 150.0 : 1.0e-3;
                boolean certo = noDesenho != null && naCarga != null && Math.hypot(noDesenho[0] - quer[0], noDesenho[1] - quer[1]) < 1.0e-3
                        && Math.hypot(naCarga[0] - quer[0], naCarga[1] - quer[1]) < limite;
                carga = Math.max(carga, naCarga == null ? 99.0 : Math.hypot(naCarga[0] - quer[0], naCarga[1] - quer[1]) * 150.0);
                certos += certo ? 1 : 0;
                ruins.append(certo ? "" : " " + caso[0] + "+" + caso[1] + (m ? "_f" : "_m") + Arrays.toString(noDesenho) + Arrays.toString(naCarga) + Arrays.toString(quer));
            }
        }
        conferir("sombra_do_pedaco_com_segundo_corte_nao_conta_o_que_falta", certos == 2 * casos.length && andou > 5.0 && fora < 1.5,
                certos + " de " + 2 * casos.length + String.format(" andava_ate_cm=%.1f ponto_na_junta_desvia_cm=%.2f so_%s_da_mulher_tem_folga_de_2_cm_e_deu_cm=%.2f", andou, fora, SO_ESTE_COM_FOLGA, carga) + ruins);
    }

    private static void roupaComOutroPrograma() throws Exception {
        Method refazer = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        refazer.setAccessible(true);
        IsoDeadBody c = corpo(new Caso("outro_programa", false, true, null, L + "canelaE_parte_10"), 0);
        int fechado = fechadosComoAntes(c, false);
        int[] vistos = new int[3];
        String[] nomes = {null, "basicEffect", "efeito_de_outro_mod"};
        for (int k = 0; k < nomes.length; k++) {
            Object trabalho = novo();
            figura(trabalho, c, true);
            AnimatedModel modelo = (AnimatedModel) GorePreparoMesa.ler(trabalho, "animatedModel");
            ModelInstance roupa = ModelManager.instance.newInstance(modelo((SkinningData) homem.tag), null, modelo.getAnimationPlayer());
            if (nomes[k] != null) {
                zombie.core.skinnedmodel.shader.Shader efeito = GorePreparoMesa.semConstrutor(zombie.core.skinnedmodel.shader.Shader.class);
                GorePreparoMesa.por(efeito, "name", nomes[k]);
                roupa.model.effect = efeito;
            }
            modelo.getModelInstance().sub.add(roupa);
            refazer.invoke(modelo.getAnimationPlayer());
            vistos[k] = figuraDe(modelo.getAnimationPlayer()).fechados;
            modelo.getModelInstance().sub.remove(roupa);
        }
        conferir("roupa_com_outro_programa_fecha_como_antes", vistos[0] == 0 && vistos[1] == 0 && vistos[2] == fechado, "fechados=" + Arrays.toString(vistos) + " antes=" + fechado);
    }

    private static void tamanhoNoAtlas() {
        try {
            Method medir = Class.forName(TRABALHO).getDeclaredMethod("calcEntrySize");
            medir.setAccessible(true);
            StringBuilder s = new StringBuilder();
            for (String marca : new String[] {null, "canelaE_parte_10", "antebracoE_parte_90"}) {
                for (boolean comPose : new boolean[] {true, false}) {
                    IsoDeadBody c = marca == null ? corpo(new Caso("inteiro", false, true, null), 0) : corpo(new Caso("atlas", false, true, null, L + marca), 0);
                    c.ragdollFall = comPose;
                    Object trabalho = novo();
                    figura(trabalho, c, true);
                    medir.invoke(trabalho);
                    s.append(' ').append(marca == null ? "inteiro" : marca).append(comPose ? "/com_pose=" : "/sem_pose=").append(GorePreparoMesa.ler(trabalho, "entryW"))
                            .append('x').append(GorePreparoMesa.ler(trabalho, "entryH"));
                }
            }
            System.out.println("ATLAS " + corpo + s);
        } catch (Throwable erro) {
            System.out.println("ATLAS nao_medido " + (erro.getCause() == null ? erro : erro.getCause()));
        }
    }

    private static void bordaNoPlanoEmQualquerDobra() throws Exception {
        boolean doJogo = "jogo_".equals(corpo);
        int total = 0;
        int certos = 0;
        double maior = 0.0;
        double variou = 0.0;
        TreeSet<String> ruins = new TreeSet<>();
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            for (String osso : new String[] {"canelaE", "canelaD", "antebracoE", "antebracoD"}) {
                for (String lado : new String[] {"parte", "corpo"}) {
                    for (int ponto : new int[] {10, 20}) {
                        String marca = L + osso + "_" + lado + "_" + ponto;
                        double[] reta = null;
                        for (int graus : new int[] {0, 30, 60, 90}) {
                            double[] b = bordaDobrada(m, marca, esqueleto, PELES.get(m), graus);
                            reta = reta == null ? b : reta;
                            double muda = Math.max(Math.abs(b[0] - reta[0]), Math.abs(b[1] - reta[1]));
                            double longe = Math.max(Math.abs(b[0]), Math.abs(b[1]));
                            maior = Math.max(maior, longe);
                            variou = Math.max(variou, muda);
                            total++;
                            if (b[2] >= 4 && muda < 0.05 && longe < (doJogo ? 3.5 : 1.5)) {
                                certos++;
                            } else {
                                ruins.add(osso + lado + ponto + (m ? "_f" : "_m") + graus + String.format(":%.1f_a_%.1f,muda=%.2f,arestas=%.0f", b[0], b[1], muda, b[2]));
                            }
                        }
                    }
                }
            }
        }
        conferir("borda_no_plano_em_qualquer_dobra", certos == total && dobrou > 60.0, certos + " de " + total + String.format(" maior_cm=%.2f mudou_cm=%.3f maior_dobra=%.0f ", maior, variou, dobrou) + curto(ruins));
    }

    private static double[] bordaDobrada(boolean m, String marca, SkinningData esqueleto, Pele p, int graus) throws Exception {
        GoreCorteLivre.Pedido pedido = GoreCorteLivre.daMarca(marca);
        int osso = esqueleto.boneIndices.get(pedido.osso());
        int filho = esqueleto.boneIndices.get(GoreCorteLivre.FILHO.get(pedido.osso()));
        int pose = 1000 + osso * 100 + graus;
        float[][] locais = noEsqueleto(poses.get(0), esqueleto);
        for (int i = 0; i < locais.length; i++) {
            locais[i] = locais[i].clone();
        }
        float[] u = GoreImpacto.normalizar(new float[] {locais[filho][0], locais[filho][1], locais[filho][2]});
        float[] eixo = GoreImpacto.normalizar(Math.abs(u[2]) < 0.7f ? new float[] {u[1], -u[0], 0.0f} : new float[] {0.0f, u[2], -u[1]});
        float seno = (float) Math.sin(Math.toRadians(graus) / 2.0);
        Quaternion q = Quaternion.mul(new Quaternion(locais[osso][3], locais[osso][4], locais[osso][5], locais[osso][6]),
                new Quaternion(eixo[0] * seno, eixo[1] * seno, eixo[2] * seno, (float) Math.cos(Math.toRadians(graus) / 2.0)), new Quaternion());
        locais[osso][3] = q.x;
        locais[osso][4] = q.y;
        locais[osso][5] = q.z;
        locais[osso][6] = q.w;
        POSES_PRONTAS.put(corpo + pose + m, ossos(locais));
        dobrou = Math.max(dobrou, Math.abs(anguloDaJunta(esqueleto, figuraNova(corpo(new Caso("aberta", m, true, null), pose), true), osso, filho)
                - anguloDaJunta(esqueleto, figuraNova(corpo(new Caso("aberta", m, true, null), 0), true), osso, filho)));
        Figura f = figuraNova(corpo(new Caso("dobra", m, true, null, marca), pose), true);
        GoreCorteLivre.Conjunto conjunto = GoreCorteLivre.conjunto(List.of(pedido), esqueleto, esqueleto, null, null);
        GoreCorteLivre.Plano plano = conjunto.planos().get(0);
        float[] no = {plano.nx() * plano.d(), plano.ny() * plano.d(), plano.nz() * plano.d()};
        float[] zero = noOsso(esqueleto, f, osso, no);
        float[] um = noOsso(esqueleto, f, osso, new float[] {no[0] + plano.nx(), no[1] + plano.ny(), no[2] + plano.nz()});
        float[] normal = GoreImpacto.normalizar(new float[] {um[0] - zero[0], um[1] - zero[1], um[2] - zero[2]});
        double[] dentro = new double[p.pontos.length];
        double[] s = new double[p.pontos.length];
        for (int i = 0; i < s.length; i++) {
            for (Map.Entry<String, Float> e : p.pesos.get(i).entrySet()) {
                Integer o = esqueleto.boneIndices.get(e.getKey());
                dentro[i] += o != null && conjunto.ossos().get(o) > 0.5f ? e.getValue() : 0.0f;
            }
            s[i] = p.pontos[i][0] * plano.nx() + p.pontos[i][1] * plano.ny() + p.pontos[i][2] * plano.nz() - plano.d();
        }
        double menor = Double.MAX_VALUE;
        double maior = -Double.MAX_VALUE;
        int quantas = 0;
        for (int[] e : p.arestas) {
            if (dentro[e[0]] < 0.99 || dentro[e[1]] < 0.99 || s[e[0]] < 0.0 == s[e[1]] < 0.0) {
                continue;
            }
            int fica = s[e[0]] < 0.0 == pedido.parte() ? e[1] : e[0];
            int some = fica == e[0] ? e[1] : e[0];
            float[] v = desenhado(p, fica, esqueleto, f);
            double t = s[fica] / (s[fica] - s[some]);
            double longe = ((v[0] - zero[0]) * normal[0] + (v[1] - zero[1]) * normal[1] + (v[2] - zero[2]) * normal[2]) * 150.0 * (1.0 - t);
            menor = Math.min(menor, longe);
            maior = Math.max(maior, longe);
            quantas++;
        }
        return new double[] {menor, maior, quantas};
    }

    private static float[] noOsso(SkinningData esqueleto, Figura f, int osso, float[] v) {
        float[] local = GoreCorte.transformar(esqueleto.boneOffset.get(osso), v[0], v[1], v[2]);
        return GoreCorte.transformar(matriz(f, osso), local[0], local[1], local[2]);
    }

    private static double dobrou;

    private static double anguloDaJunta(SkinningData esqueleto, Figura f, int osso, int filho) {
        Matrix4f p = matriz(f, esqueleto.skeletonHierarchy.get(osso));
        Matrix4f o = matriz(f, osso);
        Matrix4f q = matriz(f, filho);
        float[] a = GoreImpacto.normalizar(new float[] {o.m03 - p.m03, o.m13 - p.m13, o.m23 - p.m23});
        float[] b = GoreImpacto.normalizar(new float[] {q.m03 - o.m03, q.m13 - o.m13, q.m23 - o.m23});
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, a[0] * b[0] + a[1] * b[1] + a[2] * b[2]))));
    }

    private static void tocoPelaMedida() {
        boolean body = "body_".equals(corpo);
        int certos = 0;
        StringBuilder medidas = new StringBuilder();
        for (boolean m : new boolean[] {false, true}) {
            float[] pontos = new float[PELES.get(m).pontos.length * 3];
            for (int i = 0; i < pontos.length; i++) {
                pontos[i] = PELES.get(m).pontos[i / 3][i % 3];
            }
            float[] caixa = GoreTocoDoCorpo.caixa(new GoreMalha.Lida(pontos, null, null, null));
            certos += GoreTocoDoCorpo.doBody(caixa, m) == body ? 1 : 0;
            medidas.append(String.format(" %.4f/%.4f/%.4f", caixa[0], caixa[1], caixa[2]));
        }
        String raiz = "media\\models_X\\Skinned\\SMBGORE\\";
        boolean nomes = (raiz + "BODY\\Livre_canelaD_parte_10_M.x").equals(GoreTocoDoCorpo.doOutroCorpo(raiz + "Livre_canelaD_parte_10_M.x"))
                && GoreTocoDoCorpo.doOutroCorpo(raiz + "Livre_canelaD_parte_40_M.x") == null && GoreTocoDoCorpo.doOutroCorpo(raiz + "Livre_coxaD_parte_10_M.x") == null
                && GoreTocoDoCorpo.doOutroCorpo(null) == null;
        boolean tomb = GoreTocoDoCorpo.doBody(new float[] {0.4819f, 0.9726f, 0.1203f}, false)
                && GoreTocoDoCorpo.doBody(new float[] {0.4773f, 0.9634f, 0.1110f}, true)
                && !GoreTocoDoCorpo.doBody(new float[] {0.4932f, 0.9798f, 0.1220f}, false)
                && !GoreTocoDoCorpo.doBody(new float[] {0.4864f, 0.9682f, 0.1081f}, true);
        boolean outros = !GoreTocoDoCorpo.doBody(new float[3], false) && !GoreTocoDoCorpo.doBody(null, true)
                && !GoreTocoDoCorpo.doBody(new float[] {Float.NaN, Float.NaN, Float.NaN}, false);
        conferir("toco_pela_medida_da_malha", certos == 2 && nomes && outros && tomb, "certos=" + certos + " tomb_como_body=" + tomb + " nomes=" + nomes + " outros=" + outros + medidas);
    }

    private static double[] mostra(GoreCorteLivre.Pedido pedido, java.util.Set<String> dele, SkinningData malha, Pele p, SkinningData base) {
        boolean[] comPeso = new boolean[GoreCorteLivre.OSSOS];
        for (Map<String, Float> pesos : p.pesos) {
            for (Map.Entry<String, Float> e : pesos.entrySet()) {
                Integer osso = malha.boneIndices.get(e.getKey());
                if (osso != null && osso < comPeso.length && e.getValue() > 0.0f) {
                    comPeso[osso] = true;
                }
            }
        }
        GoreCorteLivre.Conjunto c = GoreCorteLivre.conjunto(List.of(pedido), malha, base, null, comPeso);
        if (c == GoreCorteLivre.FORA_DO_PEDACO) {
            return new double[] {0.0, 0.0, 0.0};
        }
        GoreCorteLivre.Plano plano = c.planos().get(0);
        double[] lado = new double[p.pontos.length];
        double[] alem = new double[p.pontos.length];
        int estranhos = 0;
        int visiveis = 0;
        for (int i = 0; i < lado.length; i++) {
            float[] v = p.pontos[i];
            float[] soma = new float[3];
            float peso = 0.0f;
            float deOutro = 0.0f;
            for (Map.Entry<String, Float> e : p.pesos.get(i).entrySet()) {
                Integer osso = malha.boneIndices.get(e.getKey());
                deOutro += dele.contains(e.getKey()) ? 0.0f : e.getValue();
                if (osso == null || c.ossos().get(osso) < 0.5f || !base.boneIndices.containsKey(e.getKey())) {
                    continue;
                }
                float[] local = GoreCorte.transformar(malha.boneOffset.get(osso), v[0], v[1], v[2]);
                Matrix4f volta = Matrix4f.invert(base.boneOffset.get(base.boneIndices.get(e.getKey())), new Matrix4f());
                float[] noCorpo = GoreCorte.transformar(volta, local[0], local[1], local[2]);
                for (int k = 0; k < 3; k++) {
                    soma[k] += noCorpo[k] * e.getValue();
                }
                peso += e.getValue();
            }
            float[] q = peso > 0.0f ? new float[] {soma[0] / peso, soma[1] / peso, soma[2] / peso} : v;
            double aqui = q[0] * plano.nx() + q[1] * plano.ny() + q[2] * plano.nz() - plano.d();
            lado[i] = peso >= 0.5f ? -aqui : 1.0;
            alem[i] = -aqui * 150.0;
            visiveis += lado[i] <= 0.0 ? 1 : 0;
            estranhos += lado[i] <= 0.0 && deOutro > 0.5f ? 1 : 0;
        }
        double passou = 0.0;
        for (int[] e : p.arestas) {
            if (lado[e[0]] <= 0.0 != lado[e[1]] <= 0.0) {
                double u = lado[e[0]] / (lado[e[0]] - lado[e[1]]);
                passou = Math.max(passou, alem[e[0]] + (alem[e[1]] - alem[e[0]]) * u);
            }
        }
        return new double[] {visiveis, estranhos, passou};
    }

    private static SkinningData soCom(SkinningData esqueleto, String osso) {
        int i = esqueleto.boneIndices.get(osso);
        HashMap<String, Integer> indices = new HashMap<>(Map.of(osso, 0));
        return new SkinningData(new HashMap<>(), new ArrayList<>(List.of(esqueleto.bindPose.get(i))), new ArrayList<>(List.of(esqueleto.boneOffset.get(i))),
                new ArrayList<>(List.of(esqueleto.boneOffset.get(i))), new ArrayList<>(List.of(-1)), indices);
    }

    private static void cinturaInteira() throws Exception {
        TreeSet<String> deCima = new TreeSet<>();
        TreeSet<String> deBaixo = new TreeSet<>();
        TreeSet<String> comTudoFechado = new TreeSet<>();
        Field motivo = GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "motivoGuardado");
        Field quadro = GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "quadroGuardado");
        double pior = 0.0;
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            Figura aberta = figuraNova(corpo(new Caso("inteiro", m, true, null), 0), true);
            for (int ponto = 10; ponto <= 40; ponto += 10) {
                for (String lado : new String[] {"corpo", "parte"}) {
                    String marca = L + "cintura_" + lado + "_" + ponto + "_limpa_1a";
                    double[] carne = encolheu(PELES.get(m), esqueleto, GoreCorteLivre.daMarca(marca), aberta, figuraNova(corpo(new Caso("cintura", m, true, null, marca), 0), true), false);
                    ("corpo".equals(lado) ? deCima : deBaixo).add(ponto + (m ? "_f" : "_m") + (carne == null ? "=sem_pele" : String.format("=%.0f%%", carne[0] * 100.0)));
                    pior = carne == null ? 1.0 : Math.max(pior, carne[0]);
                    if ("parte".equals(lado)) {
                        quadro.setInt(null, zombie.iso.IsoCamera.frameState.frameCount);
                        motivo.set(null, GoreCorteVisivel.SHADER_RECUSADO);
                        double[] fechada = encolheu(PELES.get(m), esqueleto, GoreCorteLivre.daMarca(marca), aberta, figuraNova(corpo(new Caso("cintura", m, true, null, marca), 0), true), false);
                        motivo.set(null, null);
                        comTudoFechado.add(ponto + (m ? "_f" : "_m") + (fechada == null ? "=sem_pele" : String.format("=%.0f%%", fechada[0] * 100.0)));
                    }
                }
            }
        }
        conferir("cintura_nao_encolhe", pior <= ENCOLHE, "de_cima=" + deCima + " de_baixo=" + deBaixo + " de_baixo_com_tudo_fechado=" + comTudoFechado);
    }

    private static Pele toco(String pasta, String nome) throws Exception {
        Path dele = Path.of(pasta, GoreTocoDoCorpo.PASTA, "Livre_" + nome + ".x");
        Path arquivo = "body_".equals(corpo) && Files.exists(dele) ? dele : Path.of(pasta, "Livre_" + nome + ".x");
        String chave = arquivo.toString();
        if (!TOCOS.containsKey(chave) && Files.exists(arquivo)) {
            TOCOS.put(chave, pele(arquivo));
        }
        return TOCOS.get(chave);
    }

    private static void carneComCorteAntigo() throws Exception {
        String[][] casos = {{"punho_D", "antebracoD_corpo_10"}, {"punho_D", "bracoD_corpo_50"}, {"tornozelo_D", "canelaD_corpo_10"}, {"tornozelo_E", "coxaE_corpo_50"},
            {"cotovelo_E", "bracoE_corpo_50"}, {"joelho_D", "coxaD_corpo_50"}, {"joelho_D", "antebracoD_corpo_10"}, {"pescoco", "canelaE_corpo_90"},
            {"punho_E", "coxaD_corpo_90"}, {"cotovelo_E", "canelaD_corpo_10"}, {"tornozelo_D", "bracoE_corpo_90"}};
        int certos = 0;
        TreeSet<String> ruins = new TreeSet<>();
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            Figura aberta = figuraNova(corpo(new Caso("inteiro", m, true, null), 0), true);
            Object usado = novo();
            figura(usado, corpo(new Caso("outro", !m, true, null), 0), true);
            for (String[] caso : casos) {
                String antigo = C + caso[0] + "_corpo_limpo";
                Figura so = figuraNova(corpo(new Caso("so", m, true, null, antigo), 0), true);
                IsoDeadBody c = corpo(new Caso("os_dois", m, true, null, antigo, L + caso[1]), 0);
                Figura junto = figura(usado, c, true);
                double[] carne = encolheu(PELES.get(m), esqueleto, GoreCorteLivre.daMarca(L + caso[1]), aberta, junto, false);
                if (contem(so, junto) && junto.igual(figuraNova(c, true)) && carne != null && carne[0] <= ENCOLHE) {
                    certos++;
                } else {
                    ruins.add(caso[0] + "+" + caso[1] + (m ? "_f" : "_m") + (carne == null ? "=sem_pele" : String.format("=%.0f%%", carne[0] * 100.0)));
                }
            }
        }
        conferir("corte_antigo_fechado_e_carne_do_novo_inteira", certos == 2 * casos.length, certos + " de " + 2 * casos.length + " " + curto(ruins));
    }

    private static void fechaQuandoOPlanoNaoCorta() throws Exception {
        Field motivo = GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "motivoGuardado");
        Field quadro = GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "quadroGuardado");
        Field presente = GorePoseDoCorpoMesa.campo(GoreCorteVisivel.class, "viewpointPresente");
        Field estado = GorePoseDoCorpoMesa.campo(GoreCamada3D.class, "estado");
        String[] casos = {"antebracoE_corpo_90", "coxaD_corpo_50", "canelaE_parte_10", "pescoco_parte_50"};
        int abertas = 0;
        int comCamada = 0;
        StringBuilder ruins = new StringBuilder();
        for (boolean m : new boolean[] {false, true}) {
            for (String caso : casos) {
                IsoDeadBody c = corpo(new Caso("sem_plano", m, true, null, L + caso), 0);
                int livre = figuraNova(c, true).fechados;
                int fechado = fechadosComoAntes(c, m);
                abertas += livre < fechado ? 1 : 0;
                for (String porque : new String[] {GoreCorteVisivel.SHADER_RECUSADO, GoreCorteVisivel.OPENGL_ABAIXO_DA_33, GoreCorteVisivel.VIEWPOINT_NAO_CONFERIDO}) {
                    quadro.setInt(null, zombie.iso.IsoCamera.frameState.frameCount);
                    motivo.set(null, porque);
                    int n = figuraNova(c, true).fechados;
                    motivo.set(null, null);
                    ruins.append(n == fechado ? "" : " " + porque + ":" + caso + "(" + fechado + ">" + n + ")");
                }
                presente.setBoolean(null, true);
                for (int valor : new int[] {-1, 0, 1}) {
                    estado.setInt(null, valor);
                    quadro.setInt(null, zombie.iso.IsoCamera.frameState.frameCount);
                    motivo.set(null, "");
                    int n = figuraNova(c, true).fechados;
                    ruins.append(valor == 1 || n == fechado ? "" : " camada" + valor + ":" + caso + "(" + fechado + ">" + n + ")");
                    comCamada += valor == 1 && n == livre ? 1 : 0;
                }
                presente.setBoolean(null, false);
                estado.setInt(null, 0);
                motivo.set(null, null);
            }
        }
        conferir("sem_o_plano_no_desenho_fecha_como_antes", ruins.isEmpty() && abertas == 2 * casos.length && comCamada == 2 * casos.length,
                "abertas=" + abertas + " com_a_camada_3d=" + comCamada + ruins);
    }

    private static int fechadosComoAntes(IsoDeadBody c, boolean m) {
        SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
        GoreCorteLivre.Pedido corte = GoreCorteLivre.pedidosDoVisual(c.getHumanVisual()).get(0);
        Map<Integer, String> porIndice = new HashMap<>();
        esqueleto.boneIndices.forEach((nome, i) -> porIndice.put(i, nome));
        int ramo = GoreCorteLivre.ramo(porIndice, esqueleto.skeletonHierarchy, esqueleto.boneIndices.get(corte.osso())).length;
        return corte.parte() ? esqueleto.numBones() - ramo : ramo - 1;
    }

    private static void pecaPresaContinuaEscondida() throws Exception {
        String[][] casos = {{"coxaE_corpo_50", "Bip01_L_Calf"}, {"antebracoD_corpo_10", "Bip01_R_Hand"}, {"canelaE_parte_10", "Bip01_L_Thigh"},
            {"bracoE_parte_10", "Bip01_Head"}, {"antebracoE_parte_90", "Bip01_Spine1"}, {"cintura_parte_20_limpa_1a", "Bip01_Head"}, {"cintura_parte_40_limpa_1a", "Bip01_L_Forearm"}};
        Method refazer = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        refazer.setAccessible(true);
        int certos = 0;
        StringBuilder ruins = new StringBuilder();
        for (boolean m : new boolean[] {false, true}) {
            SkinningData esqueleto = (SkinningData) (m ? mulher : homem).tag;
            for (String[] caso : casos) {
                Object trabalho = novo();
                Figura sem = figura(trabalho, corpo(new Caso("presa", m, true, null, L + caso[0]), 0), true);
                AnimatedModel modelo = (AnimatedModel) GorePreparoMesa.ler(trabalho, "animatedModel");
                ModelInstance presa = ModelManager.instance.newInstance(m ? mulher : homem, null, modelo.getAnimationPlayer());
                presa.parentBoneName = caso[1];
                modelo.getModelInstance().sub.add(presa);
                refazer.invoke(modelo.getAnimationPlayer());
                Figura com = figuraDe(modelo.getAnimationPlayer());
                int osso = esqueleto.boneIndices.get(caso[1]);
                modelo.getModelInstance().sub.remove(presa);
                if (!fechado(sem.ossos, osso * 16) && fechado(com.ossos, osso * 16) && com.fechados == sem.fechados + 1) {
                    certos++;
                } else {
                    ruins.append(' ').append(caso[0]).append('/').append(caso[1]).append(m ? "_f" : "_m");
                }
            }
        }
        conferir("peca_presa_ao_osso_cortado_continua_escondida", certos == 2 * casos.length, certos + " de " + 2 * casos.length + ruins);
    }

    private static Figura vivo(IsoGameCharacter z, SkinningData pele) throws Exception {
        AnimationPlayer jogador = GorePoseDoCorpoMesa.jogadorNaPose(ossos(noEsqueleto(poses.get(0), pele)), pele);
        GoreCorpo.soltar(jogador);
        GorePoseDoCorpoMesa.campo(AnimationPlayer.class, "character").set(jogador, z);
        Method refazer = AnimationPlayer.class.getDeclaredMethod("updateModelTransformsInternal");
        refazer.setAccessible(true);
        refazer.invoke(jogador);
        return figuraDe(jogador);
    }

    private static void custo() throws Exception {
        int n = 40;
        List<Object> trabalhos = new ArrayList<>();
        List<IsoDeadBody> pilha = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            trabalhos.add(novo());
            pilha.add(corpo(new Caso("pilha", i % 2 == 1, true, null, C + "cotovelo_E_corpo_limpo", L + "canelaD_corpo_10"), i % 2));
        }
        for (int volta = 0; volta < 20; volta++) {
            for (int i = 0; i < n; i++) {
                figura(trabalhos.get(i), pilha.get((i + volta) % n), true);
            }
        }
        long antes = chamadas();
        long inicio = System.nanoTime();
        for (int volta = 0; volta < 10; volta++) {
            for (int i = 0; i < n; i++) {
                comecar(trabalhos.get(i), pilha.get((i + volta) % n));
            }
        }
        double ms = (System.nanoTime() - inicio) / 1.0e7;
        long juntas = (chamadas() - antes) / 10;
        List<Object> fila = GorePreparoMesa.fila();
        fila.clear();
        for (Object t : trabalhos) {
            GorePreparoMesa.por(t, "done", 1);
            GorePreparoMesa.por(t, "renderRefCount", 0);
            fila.add(t);
        }
        antes = chamadas();
        for (int quadro = 0; quadro < 100; quadro++) {
            DeadBodyAtlas.instance.render();
        }
        long parados = chamadas() - antes;
        conferir("quarenta_corpos_parados_nao_custam_nada", parados == 0 && fila.isEmpty(), "vezes_em_100_quadros=" + parados);
        conferir("quarenta_refeitos_juntos_uma_vez_cada", juntas == n, "vezes=" + juntas + " ms_dos_40_com_o_preparo_do_jogo=" + String.format("%.2f", ms));
    }

    private static long chamadas() throws Exception {
        Field f = GoreEncaixe.class.getDeclaredField("CONTAS");
        f.setAccessible(true);
        return ((long[]) f.get(null))[0];
    }

    private static boolean contem(Figura antes, Figura depois) {
        for (int i = 0; i < antes.ossos.length; i += 16) {
            if (fechado(antes.ossos, i) && !fechado(depois.ossos, i)) {
                return false;
            }
        }
        return antes.fechados <= depois.fechados;
    }

    private static boolean fechado(float[] o, int i) {
        return Math.abs(o[i]) + Math.abs(o[i + 1]) + Math.abs(o[i + 2]) + Math.abs(o[i + 4]) + Math.abs(o[i + 5]) + Math.abs(o[i + 6]) < 1.0e-6f;
    }

    private static Object novo() throws Exception {
        java.util.Stack<?> guardados = (java.util.Stack<?>) GorePoseDoCorpoMesa.campo(DeadBodyAtlas.class, "JobPool").get(null);
        guardados.clear();
        return nascer.invoke(null);
    }

    private static void comecar(Object trabalho, IsoDeadBody cadaver) throws Exception {
        DeadBodyAtlas.BodyParams p = new DeadBodyAtlas.BodyParams();
        p.init(cadaver);
        comecar.invoke(trabalho, p, novaEntrada.newInstance());
        zombie.util.Pool.tryRelease(p.diedBoneTransforms);
    }

    private static Figura figura(Object trabalho, IsoDeadBody cadaver, boolean pronta) throws Exception {
        malhas(pronta);
        comecar(trabalho, cadaver);
        malhas(true);
        AnimatedModel modelo = (AnimatedModel) GorePreparoMesa.ler(trabalho, "animatedModel");
        modelo.renderMain();
        AnimationPlayer jogador = modelo.getAnimationPlayer();
        Figura f = figuraDe(jogador);
        return new Figura(f.ossos, f.fechados, GoreCorpo.dono(jogador) == cadaver);
    }

    private static Figura figuraNova(IsoDeadBody cadaver, boolean pronta) throws Exception {
        Object trabalho = novo();
        Figura f = figura(trabalho, cadaver, pronta);
        jogarFora.invoke(trabalho);
        return f;
    }

    private static Figura figuraDe(AnimationPlayer jogador) {
        float[] o = new float[jogador.getModelTransformsCount() * 16];
        int fechados = 0;
        for (int i = 0; i < jogador.getModelTransformsCount(); i++) {
            Matrix4f m = jogador.getModelTransformAt(i);
            float[] v = {m.m00, m.m01, m.m02, m.m03, m.m10, m.m11, m.m12, m.m13, m.m20, m.m21, m.m22, m.m23, m.m30, m.m31, m.m32, m.m33};
            System.arraycopy(v, 0, o, i * 16, 16);
            fechados += Math.abs(m.m00) + Math.abs(m.m01) + Math.abs(m.m02) + Math.abs(m.m10) + Math.abs(m.m11) + Math.abs(m.m12) < 1.0e-6f ? 1 : 0;
        }
        return new Figura(o, fechados, true);
    }

    private static float[] lugarDaSombra(IsoDeadBody cadaver) throws Exception {
        Object lugar = ((Map<?, ?>) GorePoseDoCorpoMesa.campo(GoreSombra.class, "NO_OSSO").get(null)).get(cadaver);
        return lugar == null ? null : ((float[]) lugar).clone();
    }

    private static void malhas(boolean prontas) throws Exception {
        for (Model m : new Model[] {homem, mulher}) {
            m.mesh.vb = prontas ? (VertexBufferObject) malhaPronta : null;
        }
    }

    private static void corpos(SkinningData dele, SkinningData dela, SkinningData doJogo) throws Exception {
        malhaPronta = GorePreparoMesa.semConstrutor(VertexBufferObject.class);
        homem = modelo(dele);
        mulher = modelo(dela);
        ModelManager.instance.maleModel = homem;
        ModelManager.instance.femaleModel = mulher;
        doJogoPara = doJogo;
    }

    private static SkinningData doJogoPara;

    private static Model modelo(SkinningData pele) throws Exception {
        ModelMesh malha = GorePreparoMesa.semConstrutor(ModelMesh.class);
        GorePreparoMesa.pronto(malha);
        malha.hasVbo = true;
        malha.vb = (VertexBufferObject) malhaPronta;
        malha.skinningData = pele;
        Model m = GorePreparoMesa.semConstrutor(Model.class);
        GorePreparoMesa.pronto(m);
        GorePreparoMesa.por(m, "mesh", malha);
        GorePreparoMesa.por(m, "tag", pele);
        return m;
    }

    private static IsoDeadBody corpo(Caso caso, int pose) throws Exception {
        SkinningData pele = (SkinningData) (caso.mulher ? mulher : homem).tag;
        String chave = corpo + pose + caso.mulher;
        TwistableBoneTransform[] ossos = POSES_PRONTAS.get(chave);
        if (ossos == null) {
            ossos = ossos(noEsqueleto(poses.get(pose), pele));
            POSES_PRONTAS.put(chave, ossos);
        }
        IsoDeadBody c = GorePoseDoCorpoMesa.cadaver(ossos, 10600.5f, 9500.5f, 0.7f);
        se.krka.kahlua.j2se.KahluaTableImpl tabela = new se.krka.kahlua.j2se.KahluaTableImpl(new HashMap<>());
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "table").set(c, tabela);
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "wasZombie").setBoolean(c, caso.zumbi);
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "female").setBoolean(c, caso.mulher);
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "wornItems").set(c, new WornItems(new BodyLocationGroup("Human")));
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "attachedItems").set(c, new AttachedItems(new AttachedLocationGroup("Human")));
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "grappleable").set(c, new BaseGrappleable(c));
        c.ragdollFall = true;
        HumanVisual visual = new HumanVisual(c);
        arrumar(visual);
        GorePoseDoCorpoMesa.campo(IsoDeadBody.class, "baseVisual").set(c, visual);
        if (caso.pedaco != null) {
            tabela.rawset(GorePreFratura.CHAVE_DO_PEDACO, caso.pedaco);
        }
        for (String marca : caso.marcas) {
            marcar(visual, marca);
        }
        return c;
    }

    private static void arrumar(HumanVisual visual) {
        zombie.core.ImmutableColor cor = new zombie.core.ImmutableColor(0.3f, 0.2f, 0.1f);
        visual.setHairColor(cor);
        visual.setNaturalHairColor(cor);
        visual.setBeardColor(cor);
        visual.setNaturalBeardColor(cor);
        visual.setSkinTextureIndex(1);
        visual.setHairModel("Mesa");
        visual.setBeardModel("Mesa");
        visual.setBodyHairIndex(0);
        visual.setSkinTextureName("M_ZedBody01");
    }

    private static void marcar(HumanVisual visual, String marca) {
        ItemVisual v = new ItemVisual();
        v.setClothingItemName(marca);
        visual.getBodyVisuals().add(v);
    }

    private static void copiar(HumanVisual de, HumanVisual para) throws Exception {
        ByteBuffer dados = ByteBuffer.allocate(65536);
        de.save(dados);
        dados.flip();
        para.load(dados, zombie.iso.IsoWorld.getWorldVersion());
    }

    private static float[][] noEsqueleto(float[][] o, SkinningData para) {
        String[] nomes = GoreEmpurrao.nomes(para.boneIndices, para.numBones());
        float[][] s = new float[nomes.length][];
        for (int i = 0; i < s.length; i++) {
            Integer g = doJogoPara.boneIndices.get(nomes[i]);
            s[i] = g != null ? o[g] : new float[] {0.05f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, 1.0f};
        }
        return s;
    }

    private static TwistableBoneTransform[] ossos(float[][] o) {
        TwistableBoneTransform[] pose = TwistableBoneTransform.allocArray(o.length);
        for (int i = 0; i < o.length; i++) {
            pose[i].set(new Vector3f(o[i][0], o[i][1], o[i][2]), new Quaternion(o[i][3], o[i][4], o[i][5], o[i][6]), new Vector3f(o[i][7], o[i][8], o[i][9]));
        }
        return pose;
    }

    private static String curto(TreeSet<String> lista) {
        String t = lista.size() + " " + lista;
        return lista.isEmpty() ? "" : t.length() > 700 ? t.substring(0, 700) + "..." : t;
    }

    private static void conferir(String nome, boolean ok, String detalhe) {
        falhas += ok ? 0 : 1;
        System.out.println("MESA|" + corpo + nome + "|" + (ok ? "ok" : "FALHOU") + "|" + detalhe);
    }
}
