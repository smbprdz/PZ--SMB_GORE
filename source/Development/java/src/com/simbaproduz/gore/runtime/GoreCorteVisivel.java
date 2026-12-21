package com.simbaproduz.gore.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.lwjgl.opengl.GL20;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.iso.IsoCamera;
import zombie.network.GameServer;

public final class GoreCorteVisivel {
    static final boolean CHAVE_OPENGL_ABAIXO_DA_33 = true;
    static final boolean CHAVE_SHADER_RECUSADO = true;
    static final boolean CHAVE_VIEWPOINT_NAO_CONFERIDO = true;
    static final String OPENGL_ABAIXO_DA_33 = "opengl_abaixo_da_33";
    static final String SHADER_RECUSADO = "shader_recusado";
    static final String VIEWPOINT_NAO_CONFERIDO = "viewpoint_nao_conferido";
    static final String JANELA_DO_SHADER = "UI_SMB_GORE_CorteForaDoShader";
    static final String JANELA_DO_VIEWPOINT = "UI_SMB_GORE_VigiaCorteCamadaVersao";
    static final String PREFIXO_DA_ROUPA = GoreTextura.PREFIXO;
    static final long REVER_NS = 250_000_000L;
    static final String RECUSA = "recusa";
    static final String PROVAR_SEM_O_GORE = "provar_sem_o_gore";
    static final String NAO_E_DO_GORE = "nao_e_do_gore";
    private static final Set<Object> PEDACOS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<String> ROUPAS = Collections.synchronizedSet(new java.util.TreeSet<>());
    private static final Set<Object> UNIDADES_DO_GORE = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<Object, String> PROGRAMAS_DO_GORE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<String> ULTIMO_LOG = new ThreadLocal<>();
    private static final Map<Object, String> PROVANDO_SEM_O_GORE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicBoolean AVISOU_VIEWPOINT = new AtomicBoolean();
    private static volatile boolean shaderRecusado;
    private static volatile String porqueDoShader = "";
    private static volatile boolean viewpointPresente;
    private static volatile long ultimaConsulta;
    private static volatile long pedacosPulados;
    private static volatile long sombrasPuladas;
    private static volatile long roupasPuladas;
    private static volatile long programasRecompilados;
    private static volatile long programasProvados;
    private static volatile String motivoGuardado;
    private static volatile int quadroGuardado = Integer.MIN_VALUE;
    private static volatile Field idDaUnidade;
    private static volatile Field programaDaUnidade;
    private static volatile Field falhouOPrograma;
    private static volatile Method recompilarOPrograma;

    private GoreCorteVisivel() {
    }

    static String contagem() {
        String porque = motivo();
        return "corte_visivel=" + porque.isEmpty() + " corte_visivel_motivo=" + (porque.isEmpty() ? "-" : porque) + " corte_visivel_chaves="
                + (CHAVE_OPENGL_ABAIXO_DA_33 ? 1 : 0) + (CHAVE_SHADER_RECUSADO ? 1 : 0) + (CHAVE_VIEWPOINT_NAO_CONFERIDO ? 1 : 0)
                + " corte_visivel_shader_recusado=" + shaderRecusado + " corte_visivel_programas_recompilados=" + programasRecompilados
                + " corte_visivel_programas_provados=" + programasProvados
                + " pedacos_escondidos=" + PEDACOS.size() + " pedacos_pulados=" + pedacosPulados + " sombras_puladas=" + sombrasPuladas
                + " roupas_escondidas=" + ROUPAS.size() + " roupas_puladas=" + roupasPuladas;
    }

    static boolean podeDesenhar() {
        return motivo().isEmpty();
    }

    static String motivo() {
        if (GameServer.server) {
            return "";
        }
        int quadro = IsoCamera.frameState.frameCount;
        String guardado = motivoGuardado;
        if (guardado != null && quadro == quadroGuardado) {
            return guardado;
        }
        String porque = calcular();
        motivoGuardado = porque;
        quadroGuardado = quadro;
        return porque;
    }

    static String calcular() {
        String porque = motivo(CHAVE_OPENGL_ABAIXO_DA_33 && GoreOpenGL.abaixoDa33(), CHAVE_SHADER_RECUSADO && shaderRecusado,
                CHAVE_VIEWPOINT_NAO_CONFERIDO && viewpointNaoConferido());
        if (porque == VIEWPOINT_NAO_CONFERIDO && AVISOU_VIEWPOINT.compareAndSet(false, true)) {
            GoreRegistro.janela(JANELA_DO_VIEWPOINT);
            GoreRegistro.avisarUmaVez(VIEWPOINT_NAO_CONFERIDO, "cortes desligados nesta sessao: Viewpoint " + GoreViewpointConferido.versaoParaORegistro()
                    + " nao conferido (" + GoreViewpointConferido.diferente() + "); o GORE nao desenha cortes, pedacos nem tampas nesta sessao, "
                    + "no isometrico e no 3D");
        }
        return porque;
    }

    static String motivo(boolean abaixoDa33, boolean recusado, boolean naoConferido) {
        if (abaixoDa33) {
            return OPENGL_ABAIXO_DA_33;
        }
        if (recusado) {
            return SHADER_RECUSADO;
        }
        if (naoConferido) {
            return VIEWPOINT_NAO_CONFERIDO;
        }
        return "";
    }

    static String motivoPelasChaves(boolean chaveOpenGL, boolean chaveShader, boolean chaveViewpoint, boolean abaixoDa33, boolean recusado,
            boolean naoConferido) {
        return motivo(chaveOpenGL && abaixoDa33, chaveShader && recusado, chaveViewpoint && naoConferido);
    }

    static boolean naoConferido(boolean presente, String diferente) {
        return presente && diferente != null;
    }

    static boolean viewpointNaoConferido() {
        return naoConferido(viewpointPresente(), viewpointPresente() ? GoreViewpointConferido.diferente() : null);
    }

    static boolean viewpointPresente() {
        if (viewpointPresente) {
            return true;
        }
        long agora = System.nanoTime();
        if (ultimaConsulta != 0L && agora - ultimaConsulta < REVER_NS) {
            return false;
        }
        ultimaConsulta = agora;
        try {
            Class.forName(GoreViewpointConferido.CLASSE_DA_VERSAO, false, ClassLoader.getSystemClassLoader());
            viewpointPresente = true;
        } catch (Throwable ausente) {
            viewpointPresente = GorePorte.comPorte();
        }
        return viewpointPresente;
    }

    static boolean voltarAoShaderDoJogo() {
        return CHAVE_SHADER_RECUSADO && shaderRecusado;
    }

    static void shaderRecusado(String porque) {
        if (shaderRecusado) {
            return;
        }
        porqueDoShader = GoreRegistro.curto(porque);
        shaderRecusado = true;
        motivoGuardado = null;
        if (CHAVE_SHADER_RECUSADO && !GameServer.server) {
            GoreRegistro.janela(JANELA_DO_SHADER);
            GoreRegistro.avisarUmaVez(SHADER_RECUSADO, "cortes desligados nesta sessao: " + porqueDoShader
                    + "; o GORE devolve o shader do jogo e nao desenha cortes, pedacos nem tampas nesta sessao");
        }
    }

    static String decidir(boolean temUnidadeDoGore, boolean unidadeDoGoreFalhou, boolean programaFalhou, boolean provandoSemOGore) {
        if (provandoSemOGore) {
            return programaFalhou ? NAO_E_DO_GORE : RECUSA;
        }
        if (!temUnidadeDoGore || !programaFalhou) {
            return "";
        }
        return unidadeDoGoreFalhou ? RECUSA : PROVAR_SEM_O_GORE;
    }

    public static boolean semOGoreNoPrograma(Object unidade) {
        try {
            if (unidade == null || PROVANDO_SEM_O_GORE.isEmpty()) {
                return false;
            }
            Object programa = programaDa(unidade);
            return programa != null && PROVANDO_SEM_O_GORE.containsKey(programa);
        } catch (Throwable erro) {
            return false;
        }
    }

    private static Object programaDa(Object unidade) throws ReflectiveOperationException {
        if (idDaUnidade == null) {
            Field id = unidade.getClass().getDeclaredField("glId");
            Field pai = unidade.getClass().getDeclaredField("parentProgram");
            id.setAccessible(true);
            pai.setAccessible(true);
            programaDaUnidade = pai;
            idDaUnidade = id;
        }
        return programaDaUnidade.get(unidade);
    }

    public static void unidadeInjetada(Object unidade) {
        if (unidade != null) {
            UNIDADES_DO_GORE.add(unidade);
        }
    }

    public static void unidadeCompilada(Object unidade) {
        try {
            if (unidade == null || !UNIDADES_DO_GORE.contains(unidade)) {
                return;
            }
            Object programa = programaDa(unidade);
            if (programa == null) {
                return;
            }
            int id = idDaUnidade.getInt(unidade);
            String nome = String.valueOf(unidade.getClass().getMethod("getFileName").invoke(unidade));
            String recusa = id != 0 && GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == 0
                    ? "compilador de " + nome + ": " + GL20.glGetShaderInfoLog(id).strip() : null;
            synchronized (PROGRAMAS_DO_GORE) {
                String antes = PROGRAMAS_DO_GORE.get(programa);
                if (antes == null || antes.isEmpty()) {
                    PROGRAMAS_DO_GORE.put(programa, recusa == null ? "" : recusa);
                }
            }
        } catch (Throwable erro) {
            GoreRegistro.avisarUmaVez("corte_visivel_unidade", "conferencia da unidade do shader falhou: " + GoreRegistro.motivo(erro));
        }
    }

    public static void logDoPrograma(String log) {
        ULTIMO_LOG.set(log);
    }

    public static void programaCompilado(Object programa) {
        try {
            String daUnidade = programa == null ? null : PROGRAMAS_DO_GORE.remove(programa);
            String log = ULTIMO_LOG.get();
            ULTIMO_LOG.remove();
            boolean provando = programa != null && PROVANDO_SEM_O_GORE.containsKey(programa);
            if (daUnidade == null && !provando) {
                return;
            }
            if (falhouOPrograma == null) {
                Field f = programa.getClass().getDeclaredField("compileFailed");
                Method m = programa.getClass().getDeclaredMethod("onShaderFileChanged");
                f.setAccessible(true);
                m.setAccessible(true);
                recompilarOPrograma = m;
                falhouOPrograma = f;
            }
            boolean falhou = falhouOPrograma.getBoolean(programa);
            String nome = String.valueOf(programa.getClass().getMethod("getName").invoke(programa));
            String doLog = "ligacao: " + (log == null || log.isBlank() ? "sem log do driver" : log.strip());
            String decisao = decidir(daUnidade != null, daUnidade != null && !daUnidade.isEmpty(), falhou, provando);
            if (RECUSA.equals(decisao) && provando) {
                String primeira = PROVANDO_SEM_O_GORE.remove(programa);
                shaderRecusado("o jogo recusou o shader do corte (programa " + nome + " nao ligou com o desenho do corte e ligou sem ele; " + primeira + ")");
            } else if (RECUSA.equals(decisao)) {
                shaderRecusado("o jogo recusou o shader do corte (programa " + nome + ", " + daUnidade + ")");
                if (voltarAoShaderDoJogo()) {
                    recompilarOPrograma.invoke(programa);
                    programasRecompilados++;
                }
            } else if (PROVAR_SEM_O_GORE.equals(decisao) && CHAVE_SHADER_RECUSADO) {
                PROVANDO_SEM_O_GORE.put(programa, doLog);
                programasProvados++;
                GoreRegistro.avisarUmaVez("corte_visivel_prova:" + nome, "o programa " + nome + " nao ligou com o desenho do corte (" + GoreRegistro.curto(doLog)
                        + "); o jogo recompila sem o desenho do corte para saber se a falha e do GORE");
                recompilarOPrograma.invoke(programa);
            } else if (NAO_E_DO_GORE.equals(decisao)) {
                String primeira = PROVANDO_SEM_O_GORE.remove(programa);
                GoreRegistro.avisarUmaVez("corte_visivel_nao_e_do_gore:" + nome, "o programa " + nome + " nao ligou nem sem o desenho do corte ("
                        + GoreRegistro.curto(doLog) + "; com o corte: " + GoreRegistro.curto(primeira) + "); a falha nao e do GORE e os cortes seguem ligados");
            }
        } catch (Throwable erro) {
            GoreRegistro.avisarUmaVez("corte_visivel_programa", "conferencia do programa do shader falhou: " + GoreRegistro.motivo(erro));
        }
    }

    static boolean pedacoEscondido(Object corpo) {
        try {
            return !podeDesenhar() && GoreParte.ehParte(corpo);
        } catch (Throwable erro) {
            return false;
        }
    }

    public static boolean esconderPedaco(Object corpo) {
        try {
            if (!pedacoEscondido(corpo)) {
                return false;
            }
            pedacosPulados++;
            PEDACOS.add(corpo);
            return true;
        } catch (Throwable erro) {
            return false;
        }
    }

    public static boolean esconderSombra(Object corpo) {
        if (!esconderPedaco(corpo)) {
            return false;
        }
        pedacosPulados--;
        sombrasPuladas++;
        return true;
    }

    public static boolean esconderRoupa(Object visual) {
        try {
            if (podeDesenhar() || !(visual instanceof ItemVisual item)) {
                return false;
            }
            String nome = item.getClothingItemName();
            if (nome == null || !nome.startsWith(PREFIXO_DA_ROUPA)) {
                return false;
            }
            roupasPuladas++;
            if (ROUPAS.size() < 200) {
                ROUPAS.add(nome);
            }
            return true;
        } catch (Throwable erro) {
            return false;
        }
    }
}
