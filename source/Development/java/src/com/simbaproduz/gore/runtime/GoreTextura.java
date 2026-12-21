package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import zombie.characterTextures.CharacterSmartTexture;
import zombie.characterTextures.ItemSmartTexture;
import zombie.characters.IsoGameCharacter;
import zombie.core.Core;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombinerCommand;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class GoreTextura {
    static final int RESOLUCAO = 512;
    static final String PECA_DO_PED = "Base.SMB_PED_";
    static final String PREFIXO = "SMBGORE_";
    static final float TINTA = 0.0f;
    static final float SANGUE = 1.0f;
    static final float CORTE = 2.0f;
    static final float CONTAR = 3.0f;
    static final int MEDIDAS_MAXIMAS = 200;
    static final float QUASE_TUDO = 0.85f;
    static final String VERTICE = "#version 330\n\n"
            + "layout (location = 0) in vec4 vertex;\nlayout (location = 1) in vec4 normal;\n"
            + "layout (location = 2) in vec4 boneWeights;\nlayout (location = 3) in vec4 boneIndices;\nlayout (location = 4) in vec2 uv;\n\n"
            + "out vec3 vertNormal;\nout vec2 texCoords;\n"
            + GoreCorteLivre.VERTICE_DECLARA
            + "void main()\n{\n"
            + GoreCorteLivre.VERTICE_MEMBRO
            + "\tsmbOlho = vec4(0.0, 0.0, 1.0, 0.0);\n\tsmbNormal = vec3(0.0, 1.0, 0.0);\n"
            + "\tsmbTangente = vec3(1.0, 0.0, 0.0);\n\tsmbBitangente = vec3(0.0, 0.0, 1.0);\n\tsmbVista = vec3(0.0, 0.0, 1.0);\n"
            + "\tsmbEixoX = vec3(1.0, 0.0, 0.0);\n\tsmbEixoY = vec3(0.0, 1.0, 0.0);\n\tsmbEixoZ = vec3(0.0, 0.0, 1.0);\n"
            + "\tvertNormal = normal.xyz;\n\ttexCoords = uv;\n"
            + "\tgl_Position = vec4(uv.x * 2.0 - 1.0, uv.y * 2.0 - 1.0, 0.0, 1.0);\n}\n";
    static final String FRAGMENTO = "#version 110\n\n"
            + "varying vec3 vertNormal;\nvarying vec2 texCoords;\n"
            + "uniform vec3 AmbientColour;\nuniform vec3 Light0Direction;\nuniform vec3 Light0Colour;\nuniform vec3 Light1Direction;\n"
            + "uniform vec3 Light1Colour;\nuniform vec3 Light2Direction;\nuniform vec3 Light2Colour;\nuniform vec3 Light3Direction;\n"
            + "uniform vec3 Light3Colour;\nuniform vec3 Light4Direction;\nuniform vec3 Light4Colour;\nuniform float SmbPasso;\n"
            + GoreCorteLivre.FRAGMENTO_DECLARA
            + "void main()\n{\n"
            + "\tsmbModo = 2.0;\n"
            + "\tbool roupa = SmbFeridas.x > 0.5 && SmbFeridas.y > 1.5;\n"
            + "\tif (SmbPasso > 2.5)\n\t{\n\t\tgl_FragColor = vec4(0.0);\n\t\treturn;\n\t}\n"
            + "\tif (SmbPasso > 1.5)\n\t{\n"
            + "\t\tbool tirar = smbLado > 0.0;\n"
            + "\t\tif (!tirar && roupa)\n\t\t{\n\t\t\tsmbFerir();\n\t\t\ttirar = smbBuraco > 0.5;\n\t\t}\n"
            + "\t\tif (!tirar)\n\t\t\tdiscard;\n"
            + "\t\tgl_FragColor = vec4(0.0);\n\t\treturn;\n\t}\n"
            + "\tif (smbLado > 0.0)\n\t\tdiscard;\n"
            + "\tif (SmbPasso > 0.5)\n\t{\n"
            + "\t\tif (smbAtivo > 0.5 && smbMembro >= 0.5 && smbTemRasgo(int(smbCorteN + 0.5)))\n\t\t\tsmbRasgar(int(smbCorteN + 0.5));\n"
            + "\t\telse if (smbAtivo > 0.5 && smbMembro > 0.5)\n\t\t\tsmbSangue = smbBorda(int(smbCorteN + 0.5));\n"
            + "\t\tif (roupa)\n\t\t\tsmbFerir();\n"
            + "\t\tvec3 f = mix(vec3(1.0), vec3(0.5, 0.07, 0.05), smbSangue);\n"
            + "\t\tf *= mix(vec3(1.0), vec3(0.32, 0.05, 0.04), smbEnsopado);\n"
            + "\t\tgl_FragColor = vec4(f, 1.0);\n\t\treturn;\n\t}\n"
            + "\tif (SmbFeridas.x > 0.5 && SmbFeridas.y > 0.5 && !roupa)\n\t\tsmbFerir();\n"
            + "\tif (smbMarca.a <= 0.0)\n\t\tdiscard;\n"
            + "\tgl_FragColor = smbMarca;\n}\n";
    public static volatile boolean ligado = true;
    private static final Map<Object, Alvo> ALVOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Object[]> PINTADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final FloatBuffer FERIDA = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_DIR = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_INFO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_EIXO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_FORMA = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final IntBuffer QUATRO = BufferUtils.createIntBuffer(16);
    private static Texture medida;
    private static final List<Propria> PROPRIAS = new ArrayList<>();
    private static final Map<Texture, Texture> ORIGINAL_DA_COPIA = new java.util.IdentityHashMap<>();
    private static final int PROPRIAS_MAXIMAS = 96;
    private static int leitura;
    private static java.lang.reflect.Method criarNaHora;
    private static final Map<IsoGameCharacter, Long> PENDENTES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long JUNTAR_MS = 400L;
    private static volatile long pintarNanos;
    private static volatile long pintarMaximo;
    private static volatile long recomposicoesJuntadas;
    private static volatile long subsVistos;
    private static volatile long subsEstaticos;
    private static volatile long subsSemTextura;
    private static volatile long subsCompostos;
    private static volatile long subsSemCopia;
    private static volatile long copiasEsperando;
    private static volatile long copiaSemId;
    private static volatile long originalSemId;
    private static volatile long copiaFalhou;
    private static volatile long pecasDeForaSimples;
    private static volatile String ultimaCopiaFalha = "";
    private static volatile boolean aquecido;
    private static volatile long aquecerNanos;
    private static volatile long cabelosCortados;
    private static volatile long propriasCriadas;
    private static volatile long propriasLiberadas;
    private static int programa;
    private static int quadro;
    private static int vao;
    private static boolean desistiu;
    static final String JANELA = "UI_SMB_GORE_PinturaRecusada";
    private static Field chrData;
    private static Field chrInstancia;
    private static Field itens;
    private static Field itemInstancia;
    private static Field alca;
    private static Field formato;
    private static Locais locais;
    private static volatile long iniciados;
    private static volatile long ampliados;
    private static volatile long pecasPintadas;
    private static volatile long pecasSemDados;
    private static volatile long roupasMedidas;
    private static volatile long roupasApagadas;
    private static volatile String ultimaRoupaApagada = "";
    static final int CONSULTAS_MAXIMAS = 32;
    static final Leitor LEITOR_GL = new LeitorGl();
    private static final java.util.ArrayDeque<int[]> CONSULTAS_LIVRES = new java.util.ArrayDeque<>();
    private static final java.util.ArrayDeque<Object[]> CONSULTAS_PENDENTES = new java.util.ArrayDeque<>();
    private static int consultasCriadas;
    static final float RAIO_DO_XADREZ = 25.0f;
    static final int XADREZ_LINHAS_MAXIMAS = 400;
    static final int XADREZ_PERSISTE = 30;
    private static final Map<Texture, int[]> XADREZ_RUIM = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, java.util.Set<Texture>> XADREZ_VISTO = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field dadosDaTextura;
    private static volatile long xadrezes;
    private static volatile long devolvidas;
    private static volatile long roupasPedidas;
    private static volatile long consultasSemVaga;
    private static volatile long composicoes;
    private static volatile long falhas;
    private static volatile long desenhosNaTextura;
    private static volatile long recomposicoes;
    private static volatile String ultimaFalha = "";

    record Alvo(Object dono, HumanVisual visual, IsoGameCharacter personagem, boolean cadaver) {
    }

    record Propria(java.lang.ref.WeakReference<Object> dono, Texture original, Texture copia, List<java.lang.ref.WeakReference<ModelInstance>> usos) {
    }

    private record Locais(int estado, int corte, int centro, int ossos, int bind, int perfil, int ossoA, int ossoB, int feridas,
            int ferida, int feridaDir, int feridaInfo, int passo, int feridaEixo, int feridaForma, int rasgo) {
    }

    private GoreTextura() {
    }

    static String contagem() {
        return "textura_ligada=" + ligado + " textura_iniciados=" + iniciados + " textura_ampliados=" + ampliados
                + " textura_composicoes=" + composicoes + " textura_pecas=" + pecasPintadas + " textura_pecas_sem_dados=" + pecasSemDados
                + " textura_roupas_medidas=" + roupasMedidas + " textura_roupas_apagadas=" + roupasApagadas
                + (ultimaRoupaApagada.isEmpty() ? "" : " textura_ultima_roupa_apagada=" + ultimaRoupaApagada)
                + " textura_programa=" + (desistiu ? "falhou" : programa > 0 ? "ok" : "nao_criado") + " textura_falhas=" + falhas
                + " textura_desenhos=" + desenhosNaTextura + " textura_recomposicoes=" + recomposicoes
                + " textura_ms=" + pintarNanos / 1_000_000L + " textura_ms_maximo=" + pintarMaximo / 1_000_000L
                + " textura_juntadas=" + recomposicoesJuntadas
                + " textura_aquecer_ms=" + aquecerNanos / 1_000_000L
                + " textura_subs=" + subsVistos + "/" + subsEstaticos + "/" + subsSemTextura + "/" + subsCompostos + "/" + subsSemCopia
                + " textura_cabelos_cortados=" + cabelosCortados + " textura_proprias=" + PROPRIAS.size() + "/" + propriasCriadas + "/"
                + propriasLiberadas + " textura_copias_esperando=" + copiasEsperando + " textura_copia_sem_id=" + copiaSemId + " textura_xadrez=" + xadrezes + " textura_devolvidas=" + devolvidas
                + " textura_original_sem_id=" + originalSemId + " textura_copia_falhou=" + copiaFalhou + " textura_pecas_de_fora_simples=" + pecasDeForaSimples
                + (ultimaCopiaFalha.isEmpty() ? "" : " textura_ultima_copia_falha=" + ultimaCopiaFalha)
                + (ultimaFalha.isEmpty() ? "" : " textura_ultima_falha=" + ultimaFalha);
    }

    static boolean ativa() {
        return ligado && GoreCorteVisivel.podeDesenhar();
    }

    static int assinatura(List<GoreCorteLivre.Pedido> pedidos, Object dono) {
        return 31 * pedidos.hashCode() + GoreFeridaVisivel.de(dono).hashCode();
    }

    static boolean naTextura(Object dono, List<GoreCorteLivre.Pedido> pedidos) {
        if (!ativa() || dono == null) {
            return false;
        }
        Object[] pintada = PINTADOS.get(dono);
        if (pintada == null) {
            return false;
        }
        List<GoreFeridaVisivel.Ferida> feridas = GoreFeridaVisivel.de(dono);
        if ((pintada[0] != pedidos || pintada[1] != feridas) && (Integer) pintada[2] != assinatura(pedidos, dono)) {
            return false;
        }
        desenhosNaTextura++;
        return true;
    }

    static void esquecer(IsoGameCharacter personagem) {
        PENDENTES.remove(personagem);
        PINTADOS.remove(personagem);
    }

    static void recompor(IsoGameCharacter personagem) {
        if (ativa() && GoreChave.ligado() && personagem != null && !GameServer.server && PENDENTES.putIfAbsent(personagem, System.currentTimeMillis()) != null) {
            recomposicoesJuntadas++;
        }
    }

    static void tique() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (GoreTempo.medir && GoreRegistro.ligado()) {
                vigiarXadrez();
            }
            if (PENDENTES.isEmpty()) {
                return;
            }
            long agora = System.currentTimeMillis();
            List<IsoGameCharacter> prontos = new ArrayList<>();
            synchronized (PENDENTES) {
                java.util.Iterator<Map.Entry<IsoGameCharacter, Long>> it = PENDENTES.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<IsoGameCharacter, Long> e = it.next();
                    if (agora - e.getValue() >= JUNTAR_MS) {
                        prontos.add(e.getKey());
                        it.remove();
                    }
                }
            }
            for (IsoGameCharacter personagem : prontos) {
                if (personagem != null) {
                    personagem.postUpdateModelTextures();
                    recomposicoes++;
                }
            }
        } finally {
            GoreTempo.terminar("textura_tique", relogioDoGore);
        }
    }

    static boolean temGore(HumanVisual visual, Object dono) {
        if (visual != null && visual.getBodyVisuals() != null) {
            for (int i = 0; i < visual.getBodyVisuals().size(); i++) {
                ItemVisual item = visual.getBodyVisuals().get(i);
                String nome = item == null ? null : item.getClothingItemName();
                if (nome != null && nome.startsWith(GoreCorteLivre.MARCA)) {
                    return true;
                }
            }
        }
        return !GoreFeridaVisivel.de(dono).isEmpty();
    }

    public static void iniciou(Object criador, Object visual, Object instancia, Object naoProntas) {
        try {
            if (GameServer.server || !ativa() || !GoreChave.ligado() || criador == null) {
                return;
            }
            if (!(visual instanceof HumanVisual humano) || !(instancia instanceof ModelInstance modelo)) {
                ALVOS.remove(criador);
                return;
            }
            IsoGameCharacter personagem = modelo.character;
            Object dono = personagem != null ? personagem : modelo.animPlayer == null ? null : GoreCorpo.dono(modelo.animPlayer);
            if (dono != null) {
                PINTADOS.remove(dono);
            }
            if (!temGore(humano, dono)) {
                ALVOS.remove(criador);
                return;
            }
            ALVOS.put(criador, new Alvo(dono, humano, personagem, dono instanceof IsoDeadBody));
            iniciados++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void aquecer() {
        if (aquecido || !ativa() || GameServer.server || desistiu) {
            return;
        }
        aquecido = true;
        long comeco = System.nanoTime();
        prontoParaDesenhar();
        aquecerNanos = System.nanoTime() - comeco;
    }

    public static boolean simples(Object criador, boolean simples) {
        return simples && (!GoreChave.ligado() || !ALVOS.containsKey(criador));
    }

    public static boolean simples(Object criador, Object item, boolean simples) {
        boolean doGore = simples(criador, simples);
        if (doGore || !simples || !pecaDeFora(tipoDaPeca(item))) {
            return doGore;
        }
        pecasDeForaSimples++;
        return true;
    }

    static boolean pecaDeFora(String tipo) {
        return tipo != null && tipo.startsWith(PECA_DO_PED);
    }

    static String tipoDaPeca(Object item) {
        try {
            if (item == null) {
                return null;
            }
            if (itemInstancia == null) {
                itemInstancia = item.getClass().getDeclaredField("modelInstance");
                itemInstancia.setAccessible(true);
            }
            if (!(itemInstancia.get(item) instanceof ModelInstance peca)) {
                return null;
            }
            ItemVisual visual = peca.getItemVisual();
            return visual == null ? null : visual.getItemType();
        } catch (Throwable erro) {
            return null;
        }
    }

    public static void ampliar(Object criador, Object textura) {
        try {
            if (!GoreChave.ligado() || !(textura instanceof CharacterSmartTexture composta) || !ALVOS.containsKey(criador)) {
                return;
            }
            if (medida == null) {
                medida = new Texture(RESOLUCAO, RESOLUCAO, 0);
            }
            composta.commands.add(TextureCombinerCommand.get().initSeparate(medida, null, GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ZERO, GL11.GL_ONE));
            ampliados++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void pintar(Object criador) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            Alvo alvo = GoreChave.ligado() ? ALVOS.get(criador) : null;
            if (alvo == null || desistiu || GorePreFratura.doCorpo(alvo.dono()) != null) {
                return;
            }
            long comeco = System.nanoTime();
            try {
                if (chrData == null) {
                    Class<?> classe = criador.getClass();
                    chrData = classe.getDeclaredField("chrData");
                    chrData.setAccessible(true);
                    itens = classe.getDeclaredField("localItemData");
                    itens.setAccessible(true);
                    Object dados = chrData.get(criador);
                    chrInstancia = dados.getClass().getDeclaredField("modelInstance");
                    chrInstancia.setAccessible(true);
                    alca = VertexBufferObject.class.getDeclaredField("handle");
                    alca.setAccessible(true);
                    formato = VertexBufferObject.class.getDeclaredField("vertexFormat");
                    formato.setAccessible(true);
                }
                if (!prontoParaDesenhar()) {
                    return;
                }
                lerConsultas(LEITOR_GL);
                List<GoreCorteLivre.Pedido> pedidos = GoreCorteLivre.pedidosDe(alvo.visual(), alvo.personagem(), alvo.cadaver(), false);
                ModelInstance corpo = (ModelInstance) chrInstancia.get(chrData.get(criador));
                AnimationPlayer esqueleto = corpo == null ? null : corpo.animPlayer;
                boolean pintouCorpo = corpo != null && corpo.tex instanceof SmartTexture composta
                        && pintarPeca(corpo, composta.result, pedidos, alvo, esqueleto, false);
                List<?> lista = new ArrayList<>((List<?>) itens.get(criador));
                for (Object item : lista) {
                    if (itemInstancia == null) {
                        itemInstancia = item.getClass().getDeclaredField("modelInstance");
                        itemInstancia.setAccessible(true);
                    }
                    ModelInstance peca = (ModelInstance) itemInstancia.get(item);
                    if (peca == null || !(peca.tex instanceof ItemSmartTexture composta) || ehDoGore(peca)) {
                        continue;
                    }
                    pintarPeca(peca, composta.result, pedidos, alvo, peca.animPlayer != null ? peca.animPlayer : esqueleto, true);
                }
                liberarVelhas();
                if (corpo != null && temPlanoDeCabeca(pedidos)) {
                    java.util.LinkedHashSet<ModelInstance> pecas = new java.util.LinkedHashSet<>(corpo.sub);
                    IsoGameCharacter personagem = alvo.personagem();
                    if (personagem != null && personagem.legsSprite != null && personagem.legsSprite.modelSlot != null) {
                        pecas.addAll(new ArrayList<>(personagem.legsSprite.modelSlot.sub));
                    }
                    for (ModelInstance sub : pecas) {
                        subsVistos++;
                        if (sub == null || sub.model == null || sub.model.isStatic || ehDoGore(sub)) {
                            subsEstaticos++;
                            continue;
                        }
                        if (sub.tex == null) {
                            subsSemTextura++;
                            continue;
                        }
                        if (sub.tex instanceof SmartTexture) {
                            subsCompostos++;
                            continue;
                        }
                        Texture propria = propria(alvo, sub);
                        if (propria == null) {
                            subsSemCopia++;
                        }
                        if (propria != null && pintarPeca(sub, propria, pedidos, alvo, sub.animPlayer != null ? sub.animPlayer : esqueleto, true)) {
                            cabelosCortados++;
                        }
                    }
                }
                if (pintouCorpo && alvo.dono() != null) {
                    PINTADOS.put(alvo.dono(), new Object[] {pedidos, GoreFeridaVisivel.de(alvo.dono()), assinatura(pedidos, alvo.dono())});
                }
                composicoes++;
            } catch (Throwable erro) {
                falhar(erro);
            } finally {
                long gasto = System.nanoTime() - comeco;
                pintarNanos += gasto;
                pintarMaximo = Math.max(pintarMaximo, gasto);
            }
        } finally {
            GoreTempo.terminar("pintura", relogioDoGore);
        }
    }

    static boolean temPlanoDeCabeca(List<GoreCorteLivre.Pedido> pedidos) {
        for (GoreCorteLivre.Pedido p : pedidos) {
            if (p.plano() != null) {
                return true;
            }
        }
        return false;
    }

    private static void liberarVelhas() {
        synchronized (PROPRIAS) {
            java.util.Iterator<Propria> it = PROPRIAS.iterator();
            while (it.hasNext()) {
                Propria p = it.next();
                if (podeDestruir(p.dono().get())) {
                    devolver(p);
                    ORIGINAL_DA_COPIA.remove(p.copia());
                    p.copia().destroy();
                    propriasLiberadas++;
                    it.remove();
                }
            }
        }
    }

    static boolean podeDestruir(Object dono) {
        if (dono == null) {
            return true;
        }
        if (dono instanceof IsoDeadBody corpo) {
            return corpo.getSquare() == null;
        }
        if (dono instanceof zombie.iso.IsoMovingObject movel) {
            return !movel.isExistInTheWorld();
        }
        return true;
    }

    static void usar(Propria p, ModelInstance sub) {
        for (java.lang.ref.WeakReference<ModelInstance> r : p.usos()) {
            if (r.get() == sub) {
                return;
            }
        }
        p.usos().removeIf(r -> r.get() == null);
        p.usos().add(new java.lang.ref.WeakReference<>(sub));
    }

    static void devolver(Propria p) {
        for (java.lang.ref.WeakReference<ModelInstance> r : p.usos()) {
            ModelInstance s = r.get();
            if (s != null && s.tex == p.copia()) {
                s.tex = p.original();
                devolvidas++;
            }
        }
        p.usos().clear();
    }

    static boolean destruida(Texture t) {
        zombie.core.textures.TextureID id = t == null ? null : t.getTextureId();
        if (id == null || id.getID() != -1) {
            return false;
        }
        try {
            if (dadosDaTextura == null) {
                Field f = zombie.core.textures.TextureID.class.getDeclaredField("data");
                f.setAccessible(true);
                dadosDaTextura = f;
            }
            return dadosDaTextura.get(id) == null;
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return false;
        }
    }

    static boolean pronta(Texture t) {
        try {
            return t != null && t.isReady();
        } catch (RuntimeException erro) {
            return false;
        }
    }

    static boolean xadrezDe(Texture t) {
        return t != null && (t.isDestroyed() || pronta(t) && destruida(t));
    }

    static boolean persistiu(Texture t, boolean ruim) {
        if (t == null) {
            return false;
        }
        if (!ruim) {
            XADREZ_RUIM.remove(t);
            return false;
        }
        int[] n = XADREZ_RUIM.computeIfAbsent(t, k -> new int[1]);
        n[0]++;
        return n[0] == XADREZ_PERSISTE;
    }

    static void vigiarXadrez() {
        try {
            zombie.characters.IsoPlayer jogador = zombie.characters.IsoPlayer.getInstance();
            if (jogador == null || zombie.iso.IsoWorld.instance == null || zombie.iso.IsoWorld.instance.currentCell == null) {
                return;
            }
            List<zombie.characters.IsoZombie> zumbis = zombie.iso.IsoWorld.instance.currentCell.getZombieList();
            for (int i = 0; i < zumbis.size(); i++) {
                zombie.characters.IsoZombie z = zumbis.get(i);
                if (z == null || Math.abs(z.getX() - jogador.getX()) > RAIO_DO_XADREZ || Math.abs(z.getY() - jogador.getY()) > RAIO_DO_XADREZ
                        || z.legsSprite == null || z.legsSprite.modelSlot == null || z.legsSprite.modelSlot.model == null) {
                    continue;
                }
                ModelInstance corpo = z.legsSprite.modelSlot.model;
                olhar(z, "corpo", corpo.tex);
                for (ModelInstance s : new ArrayList<>(corpo.sub)) {
                    if (s != null) {
                        olhar(z, "sub:" + (s.model == null ? "?" : s.model.name), s.tex);
                    }
                }
                for (ModelInstance s : new ArrayList<>(z.legsSprite.modelSlot.sub)) {
                    if (s != null) {
                        olhar(z, "slot:" + (s.model == null ? "?" : s.model.name), s.tex);
                    }
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void olhar(zombie.characters.IsoZombie z, String qual, Texture t) {
        Texture resultado = t instanceof SmartTexture composta ? composta.result : null;
        Texture vista = t instanceof SmartTexture ? resultado : t;
        if (!persistiu(vista, xadrezDe(vista))) {
            return;
        }
        java.util.Set<Texture> vistas = XADREZ_VISTO.computeIfAbsent(z, k -> Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        if (!vistas.add(t)) {
            return;
        }
        xadrezes++;
        if (xadrezes <= XADREZ_LINHAS_MAXIMAS && GoreRegistro.ligado()) {
            GoreRegistro.anotar("xadrez", "z=" + z.getOnlineID() + "|id=" + z.getID() + "|qual=" + qual + "|textura=" + t.getName()
                    + "|resultado_destruido=" + destruida(resultado) + "|pronta=" + pronta(vista) + "|marcada_destruida=" + (vista != null && vista.isDestroyed())
                    + "|passadas=" + XADREZ_PERSISTE + "|copia_do_gore=" + ORIGINAL_DA_COPIA.containsKey(t) + "|morto=" + z.isDead()
                    + "|no_mundo=" + z.isExistInTheWorld() + "|cortes=" + GoreCorte.cortesDe(z) + "|em=" + GoreRegistro.pos(z.getX(), z.getY()));
        }
    }

    private static Texture propria(Alvo alvo, ModelInstance sub) {
        Object dono = alvo.dono();
        if (dono == null) {
            return null;
        }
        synchronized (PROPRIAS) {
            Texture original = ORIGINAL_DA_COPIA.getOrDefault(sub.tex, sub.tex);
            Propria achada = null;
            for (Propria p : PROPRIAS) {
                if (p.dono().get() == dono && p.original() == original) {
                    achada = p;
                    break;
                }
            }
            if (achada == null) {
                if (PROPRIAS.size() >= PROPRIAS_MAXIMAS || original.getWidthHW() <= 0 || original.getHeightHW() <= 0) {
                    return null;
                }
                Texture nova = new Texture(original.getWidthHW(), original.getHeightHW(), 0);
                if (!criarAgora(nova)) {
                    nova.destroy();
                    copiaSemId++;
                    return null;
                }
                achada = new Propria(new java.lang.ref.WeakReference<>(dono), original, nova, new ArrayList<>());
                PROPRIAS.add(achada);
                ORIGINAL_DA_COPIA.put(nova, original);
                propriasCriadas++;
            }
            Texture copia = achada.copia();
            if (copia.getID() <= 0) {
                copiaSemId++;
                if (alvo.personagem() != null) {
                    recompor(alvo.personagem());
                }
                return null;
            }
            if (original.getID() <= 0) {
                originalSemId++;
                return null;
            }
            if (!copiar(original, copia, original.getWidthHW(), original.getHeightHW())) {
                copiaFalhou++;
                return null;
            }
            sub.tex = copia;
            usar(achada, sub);
            return copia;
        }
    }

    private static boolean criarAgora(Texture textura) {
        if (textura.getID() > 0) {
            return true;
        }
        int ligadaAntes = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            if (criarNaHora == null) {
                criarNaHora = zombie.core.textures.TextureID.class.getDeclaredMethod("createTexture");
                criarNaHora.setAccessible(true);
            }
            criarNaHora.invoke(textura.getTextureId());
        } catch (ReflectiveOperationException | RuntimeException erro) {
            ultimaCopiaFalha = "criar:" + erro.getClass().getSimpleName();
            return false;
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, ligadaAntes);
        }
        return textura.getID() > 0;
    }

    private static boolean copiar(Texture origem, Texture destino, int largura, int altura) {
        int quadroAntes = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        if (leitura == 0) {
            leitura = GL30.glGenFramebuffers();
        }
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, leitura);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, origem.getID(), 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, quadro);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, destino.getID(), 0);
            int lido = GL30.glCheckFramebufferStatus(GL30.GL_READ_FRAMEBUFFER);
            int escrito = GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER);
            if (lido != GL30.GL_FRAMEBUFFER_COMPLETE || escrito != GL30.GL_FRAMEBUFFER_COMPLETE) {
                ultimaCopiaFalha = "fbo:" + Integer.toHexString(lido) + "/" + Integer.toHexString(escrito) + ":" + largura + "x" + altura;
                return false;
            }
            GL30.glBlitFramebuffer(0, 0, largura, altura, 0, 0, largura, altura, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            return true;
        } finally {
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, 0, 0);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, 0, 0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, quadroAntes);
        }
    }

    private static boolean ehDoGore(ModelInstance peca) {
        ItemVisual item = peca.getItemVisual();
        String nome = item == null ? null : item.getClothingItemName();
        return nome != null && nome.startsWith(PREFIXO);
    }

    private static boolean prontoParaDesenhar() {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (programa > 0) {
                return true;
            }
            if (GoreOpenGL.abaixoDa33()) {
                return false;
            }
            int v = compilar(GL20.GL_VERTEX_SHADER, VERTICE);
            int f = compilar(GL20.GL_FRAGMENT_SHADER, FRAGMENTO);
            if (v == 0 || f == 0) {
                desistir(ultimaFalha);
                return false;
            }
            int p = GL20.glCreateProgram();
            GL20.glAttachShader(p, v);
            GL20.glAttachShader(p, f);
            GL20.glLinkProgram(p);
            if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                ultimaFalha = "link:" + GL20.glGetProgramInfoLog(p, 2000).replace('\n', ' ');
                falhas++;
                desistir(ultimaFalha);
                return false;
            }
            programa = p;
            locais = new Locais(GL20.glGetUniformLocation(p, "SmbEstado"), GL20.glGetUniformLocation(p, "SmbCorte"),
                    GL20.glGetUniformLocation(p, "SmbCentro"), GL20.glGetUniformLocation(p, "SmbOssos"), GL20.glGetUniformLocation(p, "SmbBind"),
                    GL20.glGetUniformLocation(p, "SmbPerfil"), GL20.glGetUniformLocation(p, "SmbOssoA"), GL20.glGetUniformLocation(p, "SmbOssoB"),
                    GL20.glGetUniformLocation(p, "SmbFeridas"), GL20.glGetUniformLocation(p, "SmbFerida"),
                    GL20.glGetUniformLocation(p, "SmbFeridaDir"), GL20.glGetUniformLocation(p, "SmbFeridaInfo"),
                    GL20.glGetUniformLocation(p, "SmbPasso"), GL20.glGetUniformLocation(p, "SmbFeridaEixo"),
                    GL20.glGetUniformLocation(p, "SmbFeridaForma"), GL20.glGetUniformLocation(p, "SmbRasgo"));
            quadro = GL30.glGenFramebuffers();
            vao = GL30.glGenVertexArrays();
            return true;
        } finally {
            GoreTempo.terminar("pintura_shader", relogioDoGore);
        }
    }

    private static void desistir(String motivo) {
        desistiu = true;
        GoreRegistro.janela(JANELA);
        GoreRegistro.avisarUmaVez("textura_shader", "pintura das feridas desligada nesta sessao: o shader do GORE nao compilou nesta placa ("
                + GoreRegistro.curto(motivo) + "); os cortes continuam, sem a carne pintada");
    }

    private static int compilar(int tipo, String fonte) {
        int s = GL20.glCreateShader(tipo);
        GL20.glShaderSource(s, fonte);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            ultimaFalha = (tipo == GL20.GL_VERTEX_SHADER ? "vertice:" : "fragmento:") + GL20.glGetShaderInfoLog(s, 2000).replace('\n', ' ');
            falhas++;
            return 0;
        }
        return s;
    }

    private static boolean pintarPeca(ModelInstance peca, Texture destino, List<GoreCorteLivre.Pedido> pedidos, Alvo alvo,
                                   AnimationPlayer esqueleto, boolean roupa) throws ReflectiveOperationException {
        long relogioDoGore = GoreTempo.comecar();
        try {
            Model desenho = peca.model;
            if (destino == null || desenho == null || desenho.isStatic || desenho.mesh == null || desenho.mesh.vb == null || esqueleto == null
                    || esqueleto.getSkinningData() == null || desenho.mesh.skinningData == null) {
                pecasSemDados++;
                return false;
            }
            SkinningData pele = desenho.mesh.skinningData;
            VertexBufferObject vb = desenho.mesh.vb;
            GoreCorteLivre.Conjunto conjunto = pedidos.isEmpty() ? null
                    : GoreCorteLivre.conjuntoGuardado(pedidos, pele, esqueleto.getSkinningData(), vb);
            if (conjunto != null && conjunto.foraDoPedaco()) {
                return false;
            }
            int feridas = GoreCorteLivre.dadosDasFeridas(alvo.dono(), desenho, esqueleto, FERIDA, FERIDA_DIR, FERIDA_INFO, FERIDA_EIXO,
                    FERIDA_FORMA);
            int tipo = feridas > 0 ? GoreCorteLivre.tipoDaMalha(pele, esqueleto.getSkinningData()) : 0;
            if (conjunto == null && feridas == 0) {
                pecasSemDados++;
                return false;
            }
            VertexBufferObject.Vbo vbo = (VertexBufferObject.Vbo) alca.get(vb);
            VertexBufferObject.VertexFormat forma = (VertexBufferObject.VertexFormat) formato.get(vb);
            if (vbo == null || forma == null || vbo.vboId <= 0 || vbo.eboId <= 0 || vbo.numElements <= 0) {
                pecasSemDados++;
                return false;
            }
            int largura = destino.getWidthHW();
            int altura = destino.getHeightHW();
            int textura = destino.getID();
            if (textura <= 0 || largura <= 0 || altura <= 0) {
                pecasSemDados++;
                return false;
            }
            int programaAntes = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            int quadroAntes = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
            int vaoAntes = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            int bufferAntes = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
            int unidadeAntes = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            int texturaAntes = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            QUATRO.clear();
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, QUATRO);
            int[] janela = {QUATRO.get(0), QUATRO.get(1), QUATRO.get(2), QUATRO.get(3)};
            boolean mistura = GL11.glIsEnabled(GL11.GL_BLEND);
            boolean fundo = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            boolean faces = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            boolean recorte = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            boolean estencil = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
            int origemCor = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
            int destinoCor = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
            int origemAlfa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
            int destinoAlfa = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
            try {
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, quadro);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, textura, 0);
                if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                    pecasSemDados++;
                    return false;
                }
                GL11.glViewport(0, 0, largura, altura);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                GL11.glDisable(GL11.GL_STENCIL_TEST);
                GL11.glEnable(GL11.GL_BLEND);
                GL20.glUseProgram(programa);
                subir(conjunto, feridas, tipo, GoreCorteLivre.corpoDaFerida(alvo.dono()));
                GL30.glBindVertexArray(vao);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo.vboId);
                GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, vbo.eboId);
                atributos(forma);
                int[] par = roupa && conjunto != null && roupasPedidas < MEDIDAS_MAXIMAS ? novoPar() : null;
                if (par != null) {
                    roupasPedidas++;
                    GL11.glColorMask(false, false, false, false);
                    amostras(par[0], CONTAR, GL11.GL_ZERO, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE, vbo.numElements);
                    GL11.glColorMask(true, true, true, true);
                }
                passo(SANGUE, GL11.GL_DST_COLOR, GL11.GL_ZERO, GL11.GL_ZERO, GL11.GL_ONE, vbo.numElements);
                passo(TINTA, GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE, vbo.numElements);
                if (par != null) {
                    amostras(par[1], CORTE, GL11.GL_ZERO, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ZERO, vbo.numElements);
                    pendurar(par, descreverRoupa(peca, alvo.cadaver(), pedidos));
                } else {
                    passo(CORTE, GL11.GL_ZERO, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ZERO, vbo.numElements);
                }
                for (int a = 0; a < 5; a++) {
                    GL20.glDisableVertexAttribArray(a);
                }
                if (Core.getInstance().getOptionModelTextureMipmaps()) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0);
                    int daUnidadeZero = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, textura);
                    GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, daUnidadeZero);
                }
                pecasPintadas++;
                return true;
            } finally {
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, 0, 0);
                GL30.glBindVertexArray(vaoAntes);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, bufferAntes);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, quadroAntes);
                GL20.glUseProgram(programaAntes);
                GL13.glActiveTexture(unidadeAntes);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texturaAntes);
                GL11.glViewport(janela[0], janela[1], janela[2], janela[3]);
                GL14.glBlendFuncSeparate(origemCor, destinoCor, origemAlfa, destinoAlfa);
                ligar(GL11.GL_BLEND, mistura);
                ligar(GL11.GL_DEPTH_TEST, fundo);
                ligar(GL11.GL_CULL_FACE, faces);
                ligar(GL11.GL_SCISSOR_TEST, recorte);
                ligar(GL11.GL_STENCIL_TEST, estencil);
            }
        } finally {
            GoreTempo.terminar("pintura_peca", relogioDoGore);
        }
    }

    private static void ligar(int capacidade, boolean ligada) {
        if (ligada) {
            GL11.glEnable(capacidade);
        } else {
            GL11.glDisable(capacidade);
        }
    }

    private static void subir(GoreCorteLivre.Conjunto conjunto, int feridas, int tipo, float corpo) {
        if (conjunto == null) {
            GL20.glUniform4f(locais.estado(), 0.0f, 0.0f, 0.0f, 0.0f);
            GL20.glUniform4fv(locais.ossos(), GoreCorteLivre.zeros());
        } else {
            GL20.glUniform4f(locais.estado(), conjunto.planos().size(), conjunto.parte() ? 1.0f : 0.0f, 0.0f, 0.0f);
            GL20.glUniform4fv(locais.corte(), conjunto.corte().position(0));
            GL20.glUniform4fv(locais.centro(), conjunto.centro().position(0));
            GL20.glUniform4fv(locais.ossos(), conjunto.ossos().position(0));
            GL20.glUniformMatrix4fv(locais.bind(), true, conjunto.bind().position(0));
            if (locais.perfil() >= 0) {
                GL20.glUniform1fv(locais.perfil(), conjunto.perfil().position(0));
            }
            if (locais.ossoA() >= 0) {
                GL20.glUniform4fv(locais.ossoA(), conjunto.ossoA().position(0));
            }
            if (locais.ossoB() >= 0) {
                GL20.glUniform4fv(locais.ossoB(), conjunto.ossoB().position(0));
            }
            if (locais.rasgo() >= 0) {
                GL20.glUniform4fv(locais.rasgo(), conjunto.rasgo().position(0));
            }
        }
        if (feridas > 0 && tipo > 0) {
            GL20.glUniform4f(locais.feridas(), feridas, tipo, 0.0f, corpo);
            GL20.glUniform4fv(locais.ferida(), FERIDA);
            if (locais.feridaEixo() >= 0) {
                GL20.glUniform4fv(locais.feridaEixo(), FERIDA_EIXO);
            }
            if (locais.feridaForma() >= 0) {
                GL20.glUniform4fv(locais.feridaForma(), FERIDA_FORMA);
            }
            GL20.glUniform4fv(locais.feridaDir(), FERIDA_DIR);
            GL20.glUniform4fv(locais.feridaInfo(), FERIDA_INFO);
        } else {
            GL20.glUniform4f(locais.feridas(), 0.0f, 0.0f, 0.0f, 0.0f);
        }
    }

    private static void atributos(VertexBufferObject.VertexFormat forma) {
        int passo = forma.getStride();
        for (int e = 0; e < forma.getNumElements(); e++) {
            VertexBufferObject.VertexElement elemento = forma.getElement(e);
            int local;
            int tamanho;
            switch (elemento.type) {
                case VertexArray -> {
                    local = 0;
                    tamanho = 3;
                }
                case NormalArray -> {
                    local = 1;
                    tamanho = 3;
                }
                case BlendWeightArray -> {
                    local = 2;
                    tamanho = 4;
                }
                case BlendIndexArray -> {
                    local = 3;
                    tamanho = 4;
                }
                case TextureCoordArray -> {
                    local = 4;
                    tamanho = 2;
                }
                default -> {
                    continue;
                }
            }
            GL20.glEnableVertexAttribArray(local);
            GL20.glVertexAttribPointer(local, tamanho, GL11.GL_FLOAT, false, passo, elemento.byteOffset);
        }
    }

    interface Leitor {
        boolean pronta(int consulta);

        int valor(int consulta);
    }

    static final class LeitorGl implements Leitor {
        @Override
        public boolean pronta(int consulta) {
            return GL15.glGetQueryObjecti(consulta, GL15.GL_QUERY_RESULT_AVAILABLE) != 0;
        }

        @Override
        public int valor(int consulta) {
            return GL15.glGetQueryObjecti(consulta, GL15.GL_QUERY_RESULT);
        }
    }

    private static int[] novoPar() {
        int[] par = CONSULTAS_LIVRES.pollFirst();
        if (par != null) {
            return par;
        }
        if (consultasCriadas >= CONSULTAS_MAXIMAS) {
            consultasSemVaga++;
            return null;
        }
        consultasCriadas++;
        return new int[] {GL15.glGenQueries(), GL15.glGenQueries()};
    }

    private static void amostras(int consulta, float qual, int origem, int destino, int origemAlfa, int destinoAlfa, int elementos) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, consulta);
            passo(qual, origem, destino, origemAlfa, destinoAlfa, elementos);
            GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
        } finally {
            GoreTempo.terminar("pintura_consulta", relogioDoGore);
        }
    }

    static void pendurar(int[] par, String descricao) {
        CONSULTAS_PENDENTES.addLast(new Object[] {par, descricao});
    }

    static int pendentes() {
        return CONSULTAS_PENDENTES.size();
    }

    static void lerConsultas(Leitor leitor) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            while (!CONSULTAS_PENDENTES.isEmpty()) {
                Object[] p = CONSULTAS_PENDENTES.peekFirst();
                int[] par = (int[]) p[0];
                if (!leitor.pronta(par[1]) || !leitor.pronta(par[0])) {
                    return;
                }
                CONSULTAS_PENDENTES.pollFirst();
                int coberta = leitor.valor(par[0]);
                int apagada = leitor.valor(par[1]);
                CONSULTAS_LIVRES.addLast(par);
                if (coberta > 0) {
                    anotarRoupa(coberta, apagada, (String) p[1]);
                }
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GoreTempo.terminar("pintura_leitura", relogioDoGore);
        }
    }

    static String descreverRoupa(ModelInstance peca, boolean cadaver, List<GoreCorteLivre.Pedido> pedidos) {
        ItemVisual item = peca.getItemVisual();
        StringBuilder cortes = new StringBuilder();
        for (GoreCorteLivre.Pedido p : pedidos) {
            cortes.append(cortes.isEmpty() ? "" : "+").append(p.osso()).append(p.parte() ? "/parte" : "/corpo");
        }
        return (item == null ? "?" : item.getClothingItemName()) + "|" + (cadaver ? "cadaver" : "vivo") + ":" + cortes;
    }

    static void anotarRoupa(int coberta, int apagada, String descricao) {
        roupasMedidas++;
        if (apagada < coberta * QUASE_TUDO) {
            return;
        }
        roupasApagadas++;
        int corte = descricao.indexOf('|');
        ultimaRoupaApagada = descricao.substring(0, corte) + ":" + (100L * apagada / coberta) + "%:" + descricao.substring(corte + 1);
    }

    static long roupasMedidas() {
        return roupasMedidas;
    }

    private static void passo(float qual, int origem, int destino, int origemAlfa, int destinoAlfa, int elementos) {
        GL20.glUniform1f(locais.passo(), qual);
        GL14.glBlendFuncSeparate(origem, destino, origemAlfa, destinoAlfa);
        GL11.glDrawElements(GL11.GL_TRIANGLES, elementos, GL11.GL_UNSIGNED_INT, 0L);
    }

    private static void falhar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }
}
