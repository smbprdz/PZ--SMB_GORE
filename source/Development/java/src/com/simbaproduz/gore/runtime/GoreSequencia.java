package com.simbaproduz.gore.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.AnimationTrack;
import zombie.inventory.types.HandWeapon;
import zombie.network.GameServer;
import zombie.scripting.objects.WeaponCategory;

public final class GoreSequencia {
    static final String CORTE_DE_DUAS_MAOS = "corte_duas_maos";
    static final String PERFURANTE = "perfurante";
    static final String FACA = "faca";
    static final String LANCA = "lanca";
    static final String EXPLOSAO = "explosao";
    static final String CONTUNDENTE_LEVE = "contundente_leve";
    static final String CONTUNDENTE_PESADO = "contundente_pesado";
    static final String CORTE_LEVE = "corte_leve";
    static final String SITUACAO_PARADO = "parado";
    static final String SITUACAO_AVANCO = "avanco";
    static final String SITUACAO_CORRENDO = "correndo";
    static final String SITUACAO_ATACANDO = "atacando";
    static final String ORIGEM_TRILHA = "trilha";
    static final String ORIGEM_MEMORIA = "memoria";
    static final String ORIGEM_CLIENTE = "cliente";
    static final String ORIGEM_SERVIDOR = "servidor";
    static final String ORIGEM_NENHUMA = "nenhuma";
    static final String COERENTE = "coerente";
    static final String CLIENTE_AUSENTE = "ausente";
    static final String CLIENTE_FORA_DO_MAPA = "fora_do_mapa";
    static final String CLIENTE_NAO_E_DONO = "nao_e_dono";
    static final String QUADRO_INVALIDO = "invalido";
    static final String QUADRO_FORA_DO_ALCANCE = "fora_do_alcance";
    static final String QUADRO_ATACANTE_LONGE = "atacante_longe";
    static final String QUADRO_SALTO = "salto";
    static final float ALCANCE_DO_EMPURRAO = 3.0f;
    static final float ATACANTE_FORA_DO_LUGAR = 3.0f;
    static final float VELOCIDADE_MAXIMA_DO_ZUMBI = 5.0f;
    static final float JANELA_DO_DONO_S = 4.25f;
    static final float FOLGA_DO_SALTO = 1.5f;
    static final float SALTO_MAXIMO = FOLGA_DO_SALTO + VELOCIDADE_MAXIMA_DO_ZUMBI * JANELA_DO_DONO_S;
    static final String SEM_ESTADO = "sem_estado";
    static final java.util.Set<String> REACOES_DE_FRENTE = java.util.Set.of("HeadTop", "Uppercut");
    static final long MEMORIA_DA_LOCOMOCAO_MS = 3000L;
    static final String LOCOMOCAO_ANDAR = "andar";
    static final String LOCOMOCAO_ATAQUE = "ataque";
    private static final Map<IsoZombie, Object[]> LOCOMOCAO = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final Map<IsoZombie, Object[]> SITUACOES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    static final String ANDAR_PARADO = "Zombie_Idle";
    static final String ANDAR_AVANCO = "Zombie_Lunge";
    static final List<String> CLIPES_DO_AVANCO = List.of(ANDAR_AVANCO, "Zombie_Sprint06", "Zombie_Walk5_Faster");
    static final List<String> CLIPES_DA_CORRIDA = List.of("Zombie_Sprint", "Zombie_Sprint02", "Zombie_Sprint03", "Zombie_Sprint05");
    static final List<String> CLIPES_DO_ATAQUE = List.of("Zombie_Bite_Start", "Zombie_Bite_Success", "Zombie_Bite_Fail", "Zombie_Idle_Lunge");
    static final List<String> CLIPES_DO_ANDAR = List.of("Zombie_Walk", "Zombie_Walk2", "Zombie_Walk3", "Zombie_Walk4", "Zombie_Walk5", "Zombie_WalkTrees");
    static final Map<String, String> ESTADO_DA_ENTRADA = estadosDasEntradas();
    static final java.util.Set<String> ESTADOS_DO_GOLPE = java.util.Set.of("andando", "parado", "avanco", "correndo", "atacando");
    static final float ULTIMA_FRACAO = Math.nextDown(1.0f);
    static final String ENTRADA_NENHUMA = "nenhuma";
    static final String ENTRADA_OUTRA = "outra";
    static final String CLASSE_FOGO = "fogo";
    static final String ANDANDO = "andando";
    static final int CELULAS = 8;
    static final int MINIMO_DA_CELULA = 6;
    static final Map<String, Integer> ABERTURA_DA_CELULA = Map.ofEntries(Map.entry("Zombie_Idle", 4), Map.entry("Zombie_Idle_Lunge", 7),
        Map.entry("Zombie_Walk", 4), Map.entry("Zombie_Walk2", 4), Map.entry("Zombie_Walk4", 4), Map.entry("Zombie_Walk5", 4),
        Map.entry("Zombie_Walk5_Faster", 4), Map.entry("Zombie_Lunge", 2), Map.entry("Zombie_Sprint", 4), Map.entry("Zombie_Bite_Fail", 5),
        Map.entry("Zombie_Walk3", 1), Map.entry("Zombie_Bite_Success", 1), Map.entry("Zombie_Sprint02", 1), Map.entry("Zombie_Sprint05", 1));
    static final String CELULA_ABERTA = "a";
    static final String EMPURRAO = "empurrao";
    static final String MAO_VAZIA = "mao_vazia";
    static final float CONE_DO_EMPURRAO = 45.57f;
    static final float LARGURA_DA_FAIXA = 15.0f;
    static final int FAIXAS_DO_CONE = 4;
    static final int FAIXAS_DA_VOLTA = Math.round(360.0f / LARGURA_DA_FAIXA);
    static final float SETOR_GRAUS = 45.0f;
    static final String FAMILIA_DERRUBA = "derruba";
    static final String FAMILIA_CAMBALEIO = "cambaleio";
    static final java.util.Set<Integer> SETORES_DA_FRENTE = java.util.Set.of(0, 1, 7);
    static final float FORCA_DO_CAMBALEIO_FRACO = 0.4f;
    static final String FAIXA_DO_EMPURRAO_FORTE = "empurrao_forte";
    static final String FAIXA_DO_EMPURRAO_FRACO = "empurrao_fraco";
    static final String FAMILIA_GOLPE = "golpe";
    static final String FAMILIA_QUEDA_MEIO = "queda_meio";
    static final String MORRE = "morre";
    static final java.util.Set<String> DESFECHOS = java.util.Set.of(MORRE, FAMILIA_DERRUBA, FAMILIA_CAMBALEIO);
    static final String LATERAL = "lateral";
    static final String DE_CIMA = "de_cima";
    static final String ESTOCADA = "estocada";
    static final String ESTOCADA_COSTAS = "estocada_costas";
    static final String ESTOCADA_LADO = "estocada_lado";
    static final String DECAPITACAO = "decapitacao";
    static final String QUALQUER = "qualquer";
    static final String FAIXA_DO_TIRO = "tiro";
    static final String[][] EXPLOSOES = {{"explosao_perto_frente", "explosao_perto_lado", "explosao_perto_costas"},
        {"explosao_media_frente", "explosao_media_lado", "explosao_media_costas"}};
    static final String CHAVE = "chave";
    static final String RESERVA_ESTADO = "reserva_estado";
    static final String RESERVA_GOLPE = "reserva_golpe";
    static final String RESERVA_GENERICA = "reserva_generica";
    static final String NENHUM = "nenhum";
    static final String SEM_FAIXA = "sem_faixa";
    static final String SEM_LADO = "sem_lado";
    static final String FORA_DO_ANDAR = "fora_do_andar";
    static final String SEM_LINHA = "sem_linha";
    static final String EXECUCAO_SEM_PAR = "execucao_sem_par";
    static final String SEM_ESPACO = "sem_espaco";
    static final String FORA_DO_NO = "fora_do_no";
    static final String FORA_DO_CONE = "fora_do_cone";
    static final String SEM_SETOR = "sem_casa_no_setor";
    static final String TIPO_MORTE = "morte";
    static final String TIPO_DERRUBA = "derruba";
    private static final long[] empurraoPorSetor = new long[8];
    private static volatile long empurraoSemCasaNoSetor;
    private static volatile long empurraoSetorVizinho;
    private static volatile long empurraoCambaleioForte;
    private static volatile long empurraoCambaleioFraco;
    private static final Map<String, Float> DURACOES = new ConcurrentHashMap<>();
    private static volatile long decididas;
    private static volatile long andarCasado;
    private static final Map<String, Long> situacoes = new ConcurrentHashMap<>();
    private static volatile long lungeCasado;
    private static volatile long deFrente;
    private static volatile long lungePeloAndar;
    private static volatile long andarSemClipe;
    private static volatile long semFaixa;
    private static volatile long semLado;
    private static volatile long foraDoAndar;
    private static volatile long execucoesSemPar;
    private static volatile long situacoesLembradas;
    private static volatile long faseLida;
    private static volatile long faseDoCliente;
    private static volatile long faseDesconhecida;
    private static volatile long semCelula;
    private static volatile long celulaAberta;
    private static volatile long semClipe;
    private static volatile long derrubaSemNo;
    private static volatile long semEspaco;
    private static volatile long falhas;
    private static volatile long empurroes;
    private static volatile long empurraoParaEsquerda;
    private static volatile long empurraoParaDireita;
    private static volatile long foraDoCone;
    private static volatile long empurraoSemClipe;
    private static volatile long empurraoAlargado;
    private static volatile long tiros;
    private static volatile long tirosNaReserva;
    private static volatile long chaveCasou;
    private static final Map<String, Long> reservas = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> motivos = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> entradasAtivas = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> mortesPorDegrau = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> empurraoPorSituacao = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> empurraoCoerencia = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static final Map<String, Long> empurraoQuadro = new java.util.concurrent.ConcurrentSkipListMap<>();
    private static volatile long acertoFaseDesconhecida;
    private static volatile long acertoEntradaRecusada;
    private static volatile long passoFaseDesconhecida;
    private static volatile long semLinha;

    private GoreSequencia() {
    }

    record Linha(String familia, String golpe, String desfecho, String faixa, String estado, char lado, float fase, String entrada,
                 boolean espelho, float direcao, int setor, String estadoDoCampo, float raiz, String no) {
        static Linha ler(String texto) {
            Map<String, String> m = new HashMap<>();
            for (String par : texto.split(";")) {
                int i = par.indexOf('=');
                if (i <= 0 || m.put(par.substring(0, i), par.substring(i + 1)) != null) {
                    return null;
                }
            }
            String faixa = m.get("faixa");
            String estado = m.get("estado");
            String lado = m.get("lado");
            String entrada = m.get("entrada");
            String espelho = m.get("espelho");
            String familia = m.get("familia");
            String golpe = m.get("golpe");
            String desfecho = m.get("desfecho");
            boolean empurrao = EMPURRAO.equals(familia);
            if (!(FAMILIA_GOLPE.equals(familia) || empurrao || FAMILIA_QUEDA_MEIO.equals(familia)) || golpe == null || !golpe.matches("[a-z0-9_]{1,32}") || desfecho == null
                    || !DESFECHOS.contains(desfecho)
                    || faixa == null || !faixa.matches("[a-z_]{1,24}") || estado == null || !estado.matches("[a-z_]{1,24}")
                    || !("e".equals(lado) || "d".equals(lado)) || !entradaValida(entrada) || !("0".equals(espelho) || "1".equals(espelho))
                    || empurrao != m.containsKey("setor")) {
                return null;
            }
            String no = m.get("no");
            if (no != null && !(GoreDerruba.NOS.contains(no) && FAMILIA_GOLPE.equals(familia) && FAMILIA_DERRUBA.equals(desfecho)
                    && GoreDerruba.ladoDoNo(no) == lado.charAt(0))) {
                return null;
            }
            try {
                float fase = Float.parseFloat(m.getOrDefault("fase", ""));
                float direcao = m.containsKey("direcao") ? Float.parseFloat(m.get("direcao")) : Float.NaN;
                int setor = empurrao ? Integer.parseInt(m.get("setor")) : -1;
                float raiz = m.containsKey("raiz") ? Float.parseFloat(m.get("raiz")) : Float.NaN;
                if (!(fase >= 0.0f) || fase > 60.0f || m.containsKey("direcao") && !(Math.abs(direcao) <= 180.0f)
                        || m.containsKey("raiz") && !(raiz >= 0.0f && raiz <= 10.0f)
                        || empurrao != m.containsKey("direcao") || empurrao && (setor < 0 || setor > 7)) {
                    return null;
                }
                return new Linha(familia, golpe, desfecho, faixa, estadoPelaEntrada(entrada, estado), lado.charAt(0), fase, entrada, "1".equals(espelho),
                        direcao, setor, estado, raiz, no);
            } catch (NumberFormatException erro) {
                return null;
            }
        }
    }

    record Pedido(String familia, List<String> golpes, String desfecho, String faixa, String estado, char lado, int setor) {
        Pedido comEstado(String outro) {
            return new Pedido(familia, golpes, desfecho, faixa, outro, lado, setor);
        }

        String texto() {
            return familia + "/" + String.join("+", golpes) + "/" + desfecho + "/" + (faixa == null ? "*" : faixa) + "/" + estado + "/" + lado
                    + "/" + (setor < 0 ? "*" : Integer.toString(setor));
        }
    }

    record Degrau(String nome, Pedido pedido) {
    }

    record Plano(List<Degrau> degraus, String motivo, String estado, boolean semReserva) {
        Plano(List<Degrau> degraus, String motivo, String estado) {
            this(degraus, motivo, estado, false);
        }
    }

    record Situacao(String estado, String ativo, String origem) {
    }

    record Tipo(String golpe, char lado) {
    }

    record Recorte(int[] ids, String rotulo, String filtro) {
    }

    record Decisao(String casa, GoreQuedas.Escolha escolha, String degrau, String golpe) {
    }

    record Passo(String entrada, float fracao) {
    }

    record Saco(int[] ids, int faixa, int largura) {
        int total() {
            return ids.length;
        }
    }

    record Empurrao(Pedido pedido, Saco saco, String degrau, int setor, String motivo) {
    }

    static String contagem() {
        return "seq_de_frente=" + deFrente + " seq_lunge_casado=" + lungeCasado + " seq_lunge_pelo_andar=" + lungePeloAndar + " seq_situacoes=" + situacoes + " seq_andar_casado=" + andarCasado + " seq_andar_sem_clipe=" + andarSemClipe + " seq_decididas=" + decididas + " seq_sem_faixa=" + semFaixa + " seq_sem_lado=" + semLado + " seq_fora_do_andar="
                + foraDoAndar + " seq_execucao_sem_par=" + execucoesSemPar + " seq_situacao_lembrada=" + situacoesLembradas + " seq_fase_lida=" + faseLida + " seq_fase_do_cliente=" + faseDoCliente + " seq_fase_desconhecida=" + faseDesconhecida + " seq_sem_celula="
                + semCelula + " seq_celula_aberta=" + celulaAberta + " seq_sem_clipe=" + semClipe + " seq_derruba_sem_no=" + derrubaSemNo + " seq_sem_espaco=" + semEspaco + " seq_falhas=" + falhas
                + " seq_chave_casou=" + chaveCasou + " seq_chave_reserva=" + reservas + " seq_chave_motivo=" + motivos + " seq_chave_sem_linha=" + semLinha
                + " empurrao_decididos=" + empurroes + " empurrao_para_esquerda=" + empurraoParaEsquerda + " empurrao_para_direita="
                + empurraoParaDireita + " empurrao_fora_do_cone=" + foraDoCone + " empurrao_sem_clipe=" + empurraoSemClipe
                + " empurrao_faixa_alargada=" + empurraoAlargado + " empurrao_por_setor=" + java.util.Arrays.toString(empurraoPorSetor).replace(" ", "")
                + " empurrao_sem_casa_no_setor=" + empurraoSemCasaNoSetor + " empurrao_setor_vizinho=" + empurraoSetorVizinho + " empurrao_cambaleio_forte=" + empurraoCambaleioForte + " empurrao_cambaleio_fraco=" + empurraoCambaleioFraco + " seq_tiros=" + tiros + " seq_tiros_na_reserva=" + tirosNaReserva
                + " seq_entrada_ativa=" + entradasAtivas.toString().replace(" ", "") + " seq_mortes_por_degrau="
                + mortesPorDegrau.toString().replace(" ", "") + " seq_empurrao_situacao=" + empurraoPorSituacao.toString().replace(" ", "")
                + " seq_empurrao_coerencia=" + empurraoCoerencia.toString().replace(" ", "")
                + " seq_empurrao_quadro=" + empurraoQuadro.toString().replace(" ", "")
                + " seq_acerto_fase_desconhecida=" + acertoFaseDesconhecida + " seq_acerto_entrada_recusada=" + acertoEntradaRecusada
                + " seq_passo_fase_desconhecida=" + passoFaseDesconhecida;
    }

    static boolean entradaValida(String entrada) {
        return entrada != null && entrada.matches("[A-Za-z0-9_]{1,64}");
    }

    static Map<String, String> estadosDasEntradas() {
        Map<String, String> mapa = new HashMap<>();
        mapa.put(ANDAR_PARADO, SITUACAO_PARADO);
        CLIPES_DO_AVANCO.forEach(c -> mapa.put(c, SITUACAO_AVANCO));
        CLIPES_DA_CORRIDA.forEach(c -> mapa.put(c, SITUACAO_CORRENDO));
        CLIPES_DO_ATAQUE.forEach(c -> mapa.put(c, SITUACAO_ATACANDO));
        CLIPES_DO_ANDAR.forEach(c -> mapa.put(c, ANDANDO));
        mapa.put(QUALQUER, QUALQUER);
        return Map.copyOf(mapa);
    }

    static String estadoDaEntrada(String entrada) {
        return entrada == null ? null : ESTADO_DA_ENTRADA.get(entrada);
    }

    static String estadoPelaEntrada(String entrada, String doCampo) {
        String daEntrada = estadoDaEntrada(entrada);
        return daEntrada != null ? daEntrada : doCampo;
    }

    static java.util.Set<String> doAndar(java.util.Set<String> entradas) {
        java.util.Set<String> so = new java.util.LinkedHashSet<>();
        for (String e : entradas) {
            String estado = estadoDaEntrada(e);
            if (estado == null || ANDANDO.equals(estado)) {
                so.add(e);
            }
        }
        return so;
    }

    static java.util.Set<String> clipesDaAcao(String classe, java.util.Set<String> entradas) {
        if (ANDAR_AVANCO.equals(classe)) {
            return new java.util.LinkedHashSet<>(CLIPES_DO_AVANCO);
        }
        if (LOCOMOCAO_ATAQUE.equals(classe)) {
            return new java.util.LinkedHashSet<>(CLIPES_DO_ATAQUE);
        }
        if (LOCOMOCAO_ANDAR.equals(classe)) {
            java.util.Set<String> clipes = doAndar(entradas);
            clipes.addAll(CLIPES_DO_ANDAR);
            clipes.addAll(CLIPES_DA_CORRIDA);
            return clipes;
        }
        return java.util.Set.of();
    }

    static String situacaoDoEstadoVanilla(String estado, String tipoDeAndar, boolean querCorrer, boolean nasArvores) {
        String classe = situacaoDaAcao(estado);
        if (ANDAR_PARADO.equals(classe)) {
            return SITUACAO_PARADO;
        }
        if (ANDAR_AVANCO.equals(classe)) {
            return SITUACAO_AVANCO;
        }
        if (LOCOMOCAO_ATAQUE.equals(classe)) {
            return SITUACAO_ATACANDO;
        }
        if (LOCOMOCAO_ANDAR.equals(classe)) {
            return querCorrer && !nasArvores && tipoDeAndar != null && tipoDeAndar.startsWith("sprint") ? SITUACAO_CORRENDO : ANDANDO;
        }
        return null;
    }

    static String situacaoVanilla(IsoZombie zumbi) {
        if (zumbi == null || zumbi.realState == null) {
            return null;
        }
        return situacaoDoEstadoVanilla(zumbi.getRealState(), zumbi.getWalkType(), zumbi.getVariableBoolean("shouldSprint"), zumbi.isInTreesNoBush());
    }

    static String situacaoDoServidor(IsoZombie zumbi) {
        String vanilla = situacaoVanilla(zumbi);
        if (zumbi == null) {
            return vanilla;
        }
        long agora = System.currentTimeMillis();
        String situacao = situacaoLembrada(vanilla, zumbi.getCurrentActionContextStateName(), zumbi.realState == null ? null : zumbi.realState.toString(),
                SITUACOES.get(zumbi), agora);
        if (situacao != null) {
            SITUACOES.put(zumbi, new Object[] {situacao, agora});
            if (vanilla == null) {
                situacoesLembradas++;
            }
        }
        return situacao;
    }

    static String situacaoLembrada(String vanilla, String acao, String real, Object[] memoria, long agora) {
        if (vanilla != null) {
            return vanilla;
        }
        if (memoria == null || agora - (Long) memoria[1] > MEMORIA_DA_LOCOMOCAO_MS || GoreDerruba.semQueda(acao) || GoreDerruba.semQueda(real)
                || !(reacaoDePe(acao) || reacaoDePe(real))) {
            return null;
        }
        return (String) memoria[0];
    }

    static boolean reacaoDePe(String estado) {
        if (estado == null) {
            return false;
        }
        String e = estado.toLowerCase(java.util.Locale.ROOT);
        if (e.equals("staggerback") || e.equals("hitwhilestaggered")) {
            return true;
        }
        return e.startsWith("hitreaction") && !e.contains("ragdoll") && !e.startsWith("hitreaction-onfloor") && !e.startsWith("hitreaction-gettingup")
                && !e.startsWith("hitreaction-whilesitting");
    }

    static Situacao escolherSituacao(boolean trilha, String daTrilha, String origemDaTrilha, Passo doCliente, String vanilla) {
        if (trilha) {
            return new Situacao(situacaoDoClipe(daTrilha), daTrilha, daTrilha == null ? ORIGEM_NENHUMA : origemDaTrilha);
        }
        String doClienteAtivo = doCliente == null ? null : doCliente.entrada();
        String peloCliente = situacaoDoClipe(doClienteAtivo);
        if (peloCliente != null) {
            return new Situacao(peloCliente, doClienteAtivo, ORIGEM_CLIENTE);
        }
        if (vanilla != null) {
            return new Situacao(vanilla, doClienteAtivo, ORIGEM_SERVIDOR);
        }
        return new Situacao(null, doClienteAtivo, doClienteAtivo == null ? ORIGEM_NENHUMA : ORIGEM_CLIENTE);
    }

    static Situacao situacaoNoGolpe(IsoZombie zumbi, java.util.Set<String> entradas, Passo doCliente) {
        boolean trilha = trilhaPropria(GameServer.server, GameServer.guiCommandline);
        if (!trilha) {
            boolean doVanilla = situacaoVanilla(zumbi) != null;
            Situacao s = escolherSituacao(false, null, ORIGEM_NENHUMA, doCliente, situacaoDoServidor(zumbi));
            return !doVanilla && ORIGEM_SERVIDOR.equals(s.origem()) ? new Situacao(s.estado(), s.ativo(), ORIGEM_MEMORIA) : s;
        }
        String daAcao = zumbi == null ? null : situacaoDaAcao(zumbi.getCurrentActionContextStateName());
        return escolherSituacao(true, locomocao(zumbi, entradas), daAcao != null ? ORIGEM_TRILHA : ORIGEM_MEMORIA, doCliente, null);
    }

    static Passo passoDoAviso(String entrada, Float fase) {
        if (!entradaValida(entrada)) {
            acertoEntradaRecusada++;
            return null;
        }
        if (fase == null || !(fase >= 0.0f) || fase >= 1.0f) {
            acertoFaseDesconhecida++;
            return new Passo(entrada, -1.0f);
        }
        return new Passo(entrada, fase);
    }

    static float fracaoDoClipe(float tempo, float duracao, boolean laco) {
        float f = tempo / duracao;
        if (laco) {
            return (float) (f - Math.floor(f));
        }
        return Math.max(0.0f, Math.min(f, ULTIMA_FRACAO));
    }

    static boolean casa(Linha l, Pedido p) {
        return l != null && p.familia().equals(l.familia()) && p.golpes().contains(l.golpe()) && p.desfecho().equals(l.desfecho())
                && (p.faixa() == null || p.faixa().equals(l.faixa())) && p.estado().equals(l.estado())
                && (p.lado() == '*' || p.lado() == l.lado()) && (p.setor() < 0 || p.setor() == l.setor());
    }

    static int[] cabemNoNo(List<GoreQuedas.Clipe> todas, int[] ids, GoreDerruba.No no) {
        return java.util.Arrays.stream(ids).filter(i -> GoreDerruba.cabe(todas.get(i), no)).toArray();
    }

    static int[] linhas(GoreQuedas.Indice indice, Pedido p) {
        if (indice == null || p == null) {
            return new int[0];
        }
        List<Integer> achadas = new ArrayList<>();
        for (String golpe : p.golpes()) {
            for (int id : indice.grupo(p.familia(), p.desfecho(), golpe)) {
                if (casa(indice.todas().get(id).seq(), p)) {
                    achadas.add(id);
                }
            }
        }
        achadas.sort(null);
        return achadas.stream().mapToInt(Integer::intValue).toArray();
    }

    static boolean temGolpe(GoreQuedas.Indice indice, String familia, String desfecho, String golpe, String faixa) {
        if (indice == null) {
            return false;
        }
        for (int id : indice.grupo(familia, desfecho, golpe)) {
            if (faixa == null || faixa.equals(indice.todas().get(id).seq().faixa())) {
                return true;
            }
        }
        return false;
    }

    static int originaisDoPar(GoreQuedas.Indice indice, String golpe, String faixa, List<String> estados) {
        if (indice == null) {
            return 0;
        }
        List<Integer> ids = new ArrayList<>();
        for (String estado : estados) {
            for (int id : linhas(indice, new Pedido(FAMILIA_GOLPE, List.of(golpe), MORRE, faixa, estado, '*', -1))) {
                ids.add(id);
            }
        }
        return distintos(indice.todas(), ids.stream().mapToInt(Integer::intValue).toArray());
    }

    static boolean temDeCima(String faixa, GoreQuedas.Indice indice) {
        return temGolpe(indice, FAMILIA_GOLPE, MORRE, DE_CIMA, faixa);
    }

    static boolean temDecapitacao(String faixa, Map<String, List<GoreQuedas.Clipe>> tabela) {
        if (faixa == null || faixa.isEmpty() || tabela == null) {
            return false;
        }
        for (List<GoreQuedas.Clipe> lista : tabela.values()) {
            for (GoreQuedas.Clipe c : lista) {
                Linha l = c.seq();
                if (l != null && FAMILIA_GOLPE.equals(l.familia()) && DECAPITACAO.equals(l.golpe()) && MORRE.equals(l.desfecho())
                        && faixa.equals(l.faixa())) {
                    return true;
                }
            }
        }
        return false;
    }

    static String situacaoDaAcao(String acao) {
        String a = acao == null ? "" : acao.toLowerCase(java.util.Locale.ROOT);
        if (a.equals("idle")) {
            return ANDAR_PARADO;
        }
        if (a.startsWith("lunge")) {
            return ANDAR_AVANCO;
        }
        if (a.startsWith("walktoward") || a.equals("pathfind")) {
            return LOCOMOCAO_ANDAR;
        }
        if (a.equals("attack") || a.equals("attack-network")) {
            return LOCOMOCAO_ATAQUE;
        }
        return null;
    }

    static String clipeDaLocomocao(String acao, String daTrilha, Object[] memoria, long agora) {
        String daAcao = situacaoDaAcao(acao);
        if (daAcao != null) {
            if (ANDAR_PARADO.equals(daAcao)) {
                return ANDAR_PARADO;
            }
            return ANDAR_AVANCO.equals(daAcao) && daTrilha == null ? ANDAR_AVANCO : daTrilha;
        }
        if (memoria != null && agora - (Long) memoria[1] <= MEMORIA_DA_LOCOMOCAO_MS) {
            return (String) memoria[0];
        }
        return null;
    }

    static String locomocao(IsoZombie zumbi, java.util.Set<String> entradas) {
        if (zumbi == null) {
            return null;
        }
        long agora = System.currentTimeMillis();
        String acao = zumbi.getCurrentActionContextStateName();
        String classe = situacaoDaAcao(acao);
        String daTrilha = classe == null || ANDAR_PARADO.equals(classe) ? null : andarDoZumbi(zumbi, clipesDaAcao(classe, entradas), null, true);
        String clipe = clipeDaLocomocao(acao, daTrilha, LOCOMOCAO.get(zumbi), agora);
        if (classe != null) {
            LOCOMOCAO.put(zumbi, new Object[] {clipe, agora});
        }
        return clipe;
    }

    static int setorDoEmpurrao(float angulo) {
        return Math.floorMod(Math.round(angulo / SETOR_GRAUS), 8);
    }

    static String familiaDoEmpurrao(boolean caiu, boolean cambaleia, String lado) {
        if (caiu) {
            return "FRONT".equals(lado) ? FAMILIA_DERRUBA : null;
        }
        return null;
    }

    static boolean ladoLateral(String lado) {
        return "LEFT".equals(lado) || "RIGHT".equals(lado);
    }

    static int setorPermitido(String familia, String lado, float angulo) {
        return setorPermitido(null, familia, lado, angulo, null);
    }

    static int linhasDoSetor(GoreQuedas.Indice indice, int setor, String familia, String estado) {
        if (indice == null) {
            return 0;
        }
        int conta = 0;
        for (int id : indice.grupo(EMPURRAO, familia, EMPURRAO)) {
            Linha l = indice.todas().get(id).seq();
            if (l.setor() == setor && l.estado().equals(estado)) {
                conta++;
            }
        }
        return conta;
    }

    static int setorPermitido(GoreQuedas.Indice indice, String familia, String lado, float angulo, String estado) {
        int setor = setorDoEmpurrao(angulo);
        if (FAMILIA_CAMBALEIO.equals(familia)) {
            return setor;
        }
        if (!FAMILIA_DERRUBA.equals(familia)) {
            return -1;
        }
        if ("FRONT".equals(lado)) {
            return SETORES_DA_FRENTE.contains(setor) ? setor : 0;
        }
        return -1;
    }

    static boolean frenteDoJogo(float angulo) {
        return Math.abs(angulo) <= CONE_DO_EMPURRAO;
    }

    static String classe(HandWeapon arma) {
        if (arma == null) {
            return "";
        }
        try {
            return classe(arma.isAimedFirearm() || arma.isRanged(), arma.getExplosionPower(), arma.getSwingAnim(), arma.getSubCategory(),
                    arma.isExplosive(), arma.isOfWeaponCategory(WeaponCategory.UNARMED), arma.isOfWeaponCategory(WeaponCategory.AXE),
                    arma.isOfWeaponCategory(WeaponCategory.LONG_BLADE), arma.isTwoHandWeapon());
        } catch (Throwable erro) {
            falhas++;
            return "";
        }
    }

    static float anguloDoEmpurrao(float dx, float dy, float fx, float fy) {
        float lateral = dx * fy - dy * fx;
        float paraTras = -(dx * fx + dy * fy);
        return (float) Math.toDegrees(Math.atan2(lateral, paraTras));
    }

    static int faixaDoEmpurrao(float angulo) {
        return Math.round(angulo / LARGURA_DA_FAIXA);
    }

    static int distanciaDeFaixa(int a, int b) {
        int d = Math.floorMod(a - b, FAIXAS_DA_VOLTA);
        return Math.min(d, FAIXAS_DA_VOLTA - d);
    }

    static Pedido pedidoDoEmpurrao(String familia, int setor, String estado) {
        return pedidoDoEmpurrao(familia, setor, estado, null);
    }

    static Pedido pedidoDoEmpurrao(String familia, int setor, String estado, String faixa) {
        return new Pedido(EMPURRAO, List.of(EMPURRAO), familia, faixa, estado, '*', setor);
    }

    static String faixaDoCambaleio(float forca) {
        return forca < FORCA_DO_CAMBALEIO_FRACO ? FAIXA_DO_EMPURRAO_FRACO : FAIXA_DO_EMPURRAO_FORTE;
    }

    static boolean setorComAsDuasForcas(GoreQuedas.Indice indice, int setor, String familia) {
        boolean forte = false;
        boolean fraca = false;
        if (indice != null) {
            for (int id : indice.grupo(EMPURRAO, familia, EMPURRAO)) {
                Linha l = indice.todas().get(id).seq();
                if (l.setor() == setor) {
                    forte |= FAIXA_DO_EMPURRAO_FORTE.equals(l.faixa());
                    fraca |= FAIXA_DO_EMPURRAO_FRACO.equals(l.faixa());
                }
            }
        }
        return forte && fraca;
    }

    static Saco sacoDoEmpurrao(GoreQuedas.Indice indice, Pedido pedido, float angulo) {
        int faixa = faixaDoEmpurrao(angulo);
        int[] todas = linhas(indice, pedido);
        for (int largura = 0; largura <= 2 * FAIXAS_DO_CONE; largura++) {
            List<Integer> dentro = new ArrayList<>();
            for (int id : todas) {
                Linha l = indice.todas().get(id).seq();
                if (!Float.isNaN(l.direcao()) && distanciaDeFaixa(faixaDoEmpurrao(l.direcao()), faixa) <= largura) {
                    dentro.add(id);
                }
            }
            if (!dentro.isEmpty()) {
                return new Saco(dentro.stream().mapToInt(Integer::intValue).toArray(), faixa, largura);
            }
        }
        return new Saco(new int[0], faixa, -1);
    }

    static boolean temSetor(GoreQuedas.Indice indice, int setor, String familia) {
        if (indice == null) {
            return false;
        }
        for (int id : indice.grupo(EMPURRAO, familia, EMPURRAO)) {
            if (indice.todas().get(id).seq().setor() == setor) {
                return true;
            }
        }
        return false;
    }

    static float distanciaAoSetor(float angulo, int setor) {
        float d = (angulo - setor * SETOR_GRAUS) % 360.0f;
        if (d < 0.0f) {
            d += 360.0f;
        }
        return Math.min(d, 360.0f - d);
    }

    static int setorVizinho(GoreQuedas.Indice indice, int setor, String familia, float angulo) {
        int antes = Math.floorMod(setor - 1, 8);
        int depois = Math.floorMod(setor + 1, 8);
        boolean comAntes = temSetor(indice, antes, familia);
        boolean comDepois = temSetor(indice, depois, familia);
        if (comAntes && comDepois) {
            return distanciaAoSetor(angulo, antes) <= distanciaAoSetor(angulo, depois) ? antes : depois;
        }
        return comAntes ? antes : comDepois ? depois : -1;
    }

    static Empurrao empurraoDoGolpe(GoreQuedas.Indice indice, String familia, String lado, float angulo, String situacao) {
        return empurraoDoGolpe(indice, familia, lado, angulo, situacao, Float.NaN);
    }

    static Empurrao empurraoDoGolpe(GoreQuedas.Indice indice, String familia, String lado, float angulo, String situacao, float forca) {
        int setor = ladoLateral(lado) && SITUACAO_PARADO.equals(situacao) ? -1 : setorPermitido(indice, familia, lado, angulo, situacao);
        if (setor < 0) {
            return new Empurrao(null, new Saco(new int[0], faixaDoEmpurrao(angulo), -1), NENHUM, setor, FORA_DO_CONE);
        }
        boolean derruba = FAMILIA_DERRUBA.equals(familia);
        if (!(derruba && setor == 0) && !temSetor(indice, setor, familia)) {
            int vizinho = derruba ? (setor == 1 || setor == 7 ? 0 : -1) : setorVizinho(indice, setor, familia, angulo);
            if (vizinho < 0) {
                return new Empurrao(null, new Saco(new int[0], faixaDoEmpurrao(angulo), -1), NENHUM, setor, SEM_SETOR);
            }
            setor = vizinho;
        }
        String faixa = FAMILIA_CAMBALEIO.equals(familia) && !Float.isNaN(forca) && setorComAsDuasForcas(indice, setor, familia)
                ? faixaDoCambaleio(forca) : null;
        Pedido pedido = pedidoDoEmpurrao(familia, setor, situacao == null ? ANDANDO : situacao, faixa);
        Saco saco = sacoDoEmpurrao(indice, pedido, angulo);
        String degrau = CHAVE;
        for (String outro : reservasDoEmpurrao(situacao)) {
            if (saco.total() > 0) {
                break;
            }
            pedido = pedido.comEstado(outro);
            saco = sacoDoEmpurrao(indice, pedido, angulo);
            degrau = RESERVA_ESTADO;
        }
        return new Empurrao(pedido, saco, degrau, setor, "");
    }

    static Decisao escolherEmpurrao(IsoZombie zumbi, GoreGolpe.Golpe golpe, long semente) {
        return escolherEmpurrao(zumbi, golpe, null, false, null, false, null, semente);
    }

    static Decisao escolherEmpurrao(IsoZombie zumbi, GoreGolpe.Golpe golpe, Passo doCliente, boolean doDono, long semente) {
        return escolherEmpurrao(zumbi, golpe, doCliente, doDono, null, false, null, semente);
    }

    static Decisao escolherEmpurrao(IsoZombie zumbi, GoreGolpe.Golpe golpe, Passo doCliente, boolean doDono, Quadro quadroDoCliente,
                                    boolean quadroDoDono, Quadro quadroDoServidor, long semente) {
        try {
            if (golpe == null || golpe.tipo() != GoreGolpe.Tipo.CORPO) {
                return null;
            }
            if (zumbi.isOnFloor() || zumbi.isGrappling() || zumbi.isBeingGrappled()) {
                foraDoAndar++;
                return null;
            }
            GoreQuedas.conferencia().limpar();
            boolean trilha = trilhaPropria(GameServer.server, GameServer.guiCommandline);
            float anguloDoServidor = anguloDoEmpurrao(golpe.dx(), golpe.dy(), golpe.fx(), golpe.fy());
            Geometria geometria = trilha ? new Geometria(null, null, ORIGEM_TRILHA, ORIGEM_TRILHA, anguloDoServidor)
                    : geometriaDoEmpurrao(quadroDoCliente, quadroDoDono, quadroDoServidor, anguloDoServidor);
            if (!trilha) {
                empurraoQuadro.merge(geometria.coerencia(), 1L, Long::sum);
            }
            float angulo = geometria.angulo();
            GoreQuedas.Indice indice = GoreQuedas.indice();
            String lado = zumbi.getPlayerAttackPosition();
            String familia = familiaDoEmpurrao(zumbi.isKnockedDown(), zumbi.isStaggerBack(), lado);
            String doServidor = trilha ? null : situacaoVanilla(zumbi);
            Situacao vista = trilha ? situacaoNoGolpe(zumbi, java.util.Set.of(), doCliente) : situacaoDoEmpurrao(doCliente, doDono, doServidor);
            if (!trilha) {
                empurraoCoerencia.merge(coerenciaDoCliente(doCliente, doDono), 1L, Long::sum);
            }
            contarEntradaAtiva(vista.ativo());
            String situacao = vista.estado();
            Empurrao plano = empurraoDoGolpe(indice, familia, lado, angulo, situacao, zumbi.getHitForce());
            if (FORA_DO_CONE.equals(plano.motivo())) {
                foraDoCone++;
                registrarEmpurrao(zumbi, null, NENHUM, FORA_DO_CONE, 0, "*", null, vista, trilha, doCliente, doDono, doServidor, geometria, plano.setor());
                return null;
            }
            if (SEM_SETOR.equals(plano.motivo())) {
                empurraoSemCasaNoSetor++;
                registrarEmpurrao(zumbi, null, NENHUM, SEM_SETOR, 0, "*", null, vista, trilha, doCliente, doDono, doServidor, geometria, plano.setor());
                return null;
            }
            if (FAMILIA_CAMBALEIO.equals(familia) && plano.setor() != setorDoEmpurrao(angulo)) {
                empurraoSetorVizinho++;
            }
            if (plano.pedido() != null && FAIXA_DO_EMPURRAO_FRACO.equals(plano.pedido().faixa())) {
                empurraoCambaleioFraco++;
            } else if (plano.pedido() != null && FAIXA_DO_EMPURRAO_FORTE.equals(plano.pedido().faixa())) {
                empurraoCambaleioForte++;
            }
            empurraoPorSituacao.merge((situacao == null ? SEM_ESTADO : situacao) + "/" + vista.origem(), 1L, Long::sum);
            Pedido pedido = plano.pedido();
            Saco saco = plano.saco();
            String degrau = plano.degrau();
            int setor = plano.setor();
            if (SITUACAO_AVANCO.equals(situacao)) {
                if (RESERVA_ESTADO.equals(degrau) || saco.total() == 0) {
                    lungePeloAndar++;
                } else {
                    lungeCasado++;
                }
            }
            if (saco.total() == 0) {
                empurraoSemClipe++;
                contarNenhum(SEM_LINHA);
                registrarEmpurrao(zumbi, pedido, NENHUM, SEM_LINHA, 0, "*", null, vista, trilha, doCliente, doDono, doServidor, geometria, plano.setor());
                return null;
            }
            if (saco.largura() > 0) {
                empurraoAlargado++;
            }
            String chaveDoSaco = "emp|" + degrau + "|" + pedido.texto() + "|f" + saco.faixa() + "|l" + saco.largura();
            Quadro doDonoNoEspaco = quadroDoEspaco(geometria);
            GoreQuedas.Escolha e = doDonoNoEspaco == null ? GoreQuedas.escolherEntre(zumbi, indice, saco.ids(), chaveDoSaco, semente)
                    : GoreQuedas.escolherEntre(zumbi, indice, saco.ids(), chaveDoSaco, semente, doDonoNoEspaco.zx(), doDonoNoEspaco.zy(),
                            anguloDaFrente(doDonoNoEspaco));
            if (e == null) {
                empurraoSemClipe++;
                contarNenhum(SEM_ESPACO);
                registrarEmpurrao(zumbi, pedido, NENHUM, SEM_ESPACO, saco.total(), "f" + saco.faixa(), null, vista, trilha, doCliente, doDono, doServidor, geometria, plano.setor());
                return null;
            }
            empurroes++;
            empurraoPorSetor[setor]++;
            if (e.clipe().seq().direcao() >= 0.0f) {
                empurraoParaEsquerda++;
            } else {
                empurraoParaDireita++;
            }
            contar(degrau, CHAVE.equals(degrau) ? "" : SEM_LINHA);
            registrarEmpurrao(zumbi, pedido, degrau, CHAVE.equals(degrau) ? "" : SEM_LINHA, saco.total(), "f" + saco.faixa(), e, vista, trilha, doCliente,
                    doDono, doServidor, geometria, plano.setor());
            return new Decisao(e.clipe().casa(), e, degrau, EMPURRAO);
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static String classe(boolean fogo, int explosao, String balanco, String subcategoria, boolean explosivo, boolean semArma,
                         boolean machado, boolean lamina, boolean duasMaos) {
        String b = balanco == null ? "" : balanco.toLowerCase(Locale.ROOT);
        String s = subcategoria == null ? "" : subcategoria.toLowerCase(Locale.ROOT);
        if (fogo || "firearm".equals(s)) {
            return CLASSE_FOGO;
        }
        if (explosao > 0) {
            return "explosao";
        }
        if ("throw".equals(b) || explosivo) {
            return "";
        }
        if (semArma || "shove".equals(b)) {
            return "mao_vazia";
        }
        if ("spear".equals(s) || "spear".equals(b)) {
            return "lanca";
        }
        if ("stab".equals(s) || "stab".equals(b)) {
            return "perfurante";
        }
        if ("heavy".equals(b)) {
            return "pesado_de_cima";
        }
        if (machado || lamina) {
            return duasMaos ? CORTE_DE_DUAS_MAOS : "corte_uma_mao";
        }
        return duasMaos ? "contundente_pesado" : "contundente_leve";
    }

    static String faixa(String classe, boolean machado) {
        if (PERFURANTE.equals(classe)) {
            return FACA;
        }
        if ("lanca".equals(classe)) {
            return LANCA;
        }
        if ("explosao".equals(classe)) {
            return EXPLOSAO;
        }
        if (CONTUNDENTE_LEVE.equals(classe) || CONTUNDENTE_PESADO.equals(classe)) {
            return classe;
        }
        if ("pesado_de_cima".equals(classe)) {
            return machado ? "machado" : CONTUNDENTE_PESADO;
        }
        if ("corte_uma_mao".equals(classe)) {
            return CORTE_LEVE;
        }
        return CORTE_DE_DUAS_MAOS.equals(classe) ? machado ? "machado" : "espada" : "";
    }

    static boolean estoca(String faixa) {
        return FACA.equals(faixa) || LANCA.equals(faixa);
    }

    static boolean temExplosao(GoreQuedas.Indice indice) {
        for (String[] distancia : EXPLOSOES) {
            for (String nome : distancia) {
                if (temGolpe(indice, FAMILIA_GOLPE, MORRE, nome, EXPLOSAO)) {
                    return true;
                }
            }
        }
        return false;
    }

    static Tipo tipoDaExplosao(GoreGolpe.Golpe golpe) {
        int distancia = GoreGolpe.EXPLOSAO_PERTO.equals(golpe.categoria()) ? 0 : GoreGolpe.EXPLOSAO_MEDIA.equals(golpe.categoria()) ? 1 : -1;
        GoreGolpe.Lado deOnde = GoreGolpe.lado(golpe);
        if (distancia < 0) {
            return null;
        }
        if (deOnde == GoreGolpe.Lado.ESQUERDA || deOnde == GoreGolpe.Lado.DIREITA) {
            return new Tipo(EXPLOSOES[distancia][1], ladoDaFacaDeLado(deOnde));
        }
        return new Tipo(EXPLOSOES[distancia][deOnde == GoreGolpe.Lado.COSTAS ? 2 : 0], '*');
    }

    static char ladoDoGolpe(String faixa, GoreGolpe.Golpe golpe) {
        if (estoca(faixa)) {
            GoreGolpe.Lado lado = GoreGolpe.lado(golpe);
            if (lado == GoreGolpe.Lado.FRENTE || lado == GoreGolpe.Lado.COSTAS) {
                return '*';
            }
            return lado == null ? ' ' : ladoDaFacaDeLado(lado);
        }
        return lado(golpe.reacao());
    }

    static String faixa(HandWeapon arma) {
        if (arma == null) {
            return "";
        }
        try {
            return faixa(classe(arma), arma.isOfWeaponCategory(WeaponCategory.AXE));
        } catch (Throwable erro) {
            falhas++;
            return "";
        }
    }

    static char ladoDaFacaDeLado(GoreGolpe.Lado lado) {
        if (lado != GoreGolpe.Lado.ESQUERDA && lado != GoreGolpe.Lado.DIREITA) {
            return ' ';
        }
        return lado == GoreGolpe.Lado.ESQUERDA ? 'e' : 'd';
    }

    static String situacaoDoClipe(String ativo) {
        String estado = estadoDaEntrada(ativo);
        return estado != null && ESTADOS_DO_GOLPE.contains(estado) ? estado : null;
    }

    static boolean facaDeLado(String faixa, GoreGolpe.Lado lado) {
        return FACA.equals(faixa) && (lado == GoreGolpe.Lado.ESQUERDA || lado == GoreGolpe.Lado.DIREITA);
    }

    static boolean andando(GoreGolpe.Golpe golpe) {
        return golpe.movendo() > 0.0f && golpe.movendo() < 1.0f;
    }

    static String estadoDoGolpe(String situacao, GoreGolpe.Golpe golpe, boolean noChao) {
        if (noChao) {
            return null;
        }
        if (situacao != null && ESTADOS_DO_GOLPE.contains(situacao)) {
            return situacao;
        }
        return andando(golpe) ? ANDANDO : null;
    }

    static Tipo tipoDaMorte(GoreGolpe.Golpe golpe, String faixa, boolean decapitado, GoreQuedas.Indice indice) {
        return tipoDaMorte(golpe, faixa, decapitado, indice, Float.NaN);
    }

    static Tipo tipoDoPar(GoreGolpe.Golpe golpe, String faixa, GoreGolpe.Lado deOnde, float distancia, GoreQuedas.Indice indice,
                          List<String> estados) {
        int tipo = GorePar.tipo(faixa, golpe.reacao(), deOnde);
        if (tipo >= 0) {
            int i = GorePar.maisProxima(tipo, distancia);
            String nome = i >= 0 ? GorePar.golpe(tipo, i) : null;
            boolean temPar = nome != null && (estados == null ? temGolpe(indice, FAMILIA_GOLPE, MORRE, nome, faixa)
                    : originaisDoPar(indice, nome, faixa, estados) >= MINIMO_DA_CELULA);
            return temPar ? new Tipo(nome, '*') : null;
        }
        String naoCritico = !FACA.equals(faixa) ? null : deOnde == GoreGolpe.Lado.FRENTE ? GorePar.GOLPE_NAO_CRITICO
                : deOnde == GoreGolpe.Lado.COSTAS ? GorePar.GOLPE_NAO_CRITICO_COSTAS : null;
        return naoCritico != null && temGolpe(indice, FAMILIA_GOLPE, MORRE, naoCritico, faixa) ? new Tipo(naoCritico, '*') : null;
    }

    static Tipo tipoDaMorte(GoreGolpe.Golpe golpe, String faixa, boolean decapitado, GoreQuedas.Indice indice, float distancia) {
        return tipoDaMorte(golpe, faixa, decapitado, indice, distancia, null);
    }

    static Tipo tipoDaMorte(GoreGolpe.Golpe golpe, String faixa, boolean decapitado, GoreQuedas.Indice indice, float distancia,
                            List<String> estados) {
        if (faixa == null || faixa.isEmpty()) {
            return null;
        }
        if (EXPLOSAO.equals(faixa)) {
            return tipoDaExplosao(golpe);
        }
        char lado = ladoDoGolpe(faixa, golpe);
        if (decapitado && lado != ' ') {
            return new Tipo(DECAPITACAO, lado);
        }
        GoreGolpe.Lado deOnde = GoreGolpe.lado(golpe);
        boolean frente = REACOES_DE_FRENTE.contains(golpe.reacao()) && deOnde != GoreGolpe.Lado.COSTAS && !LANCA.equals(faixa)
                && temDeCima(faixa, indice);
        if (estoca(faixa)) {
            Tipo par = tipoDoPar(golpe, faixa, deOnde, distancia, indice, estados);
            if (par != null) {
                return par;
            }
            if (deOnde == GoreGolpe.Lado.ESQUERDA || deOnde == GoreGolpe.Lado.DIREITA) {
                return new Tipo(ESTOCADA_LADO, ladoDaFacaDeLado(deOnde));
            }
            if (deOnde == GoreGolpe.Lado.COSTAS) {
                return new Tipo(ESTOCADA_COSTAS, '*');
            }
            return new Tipo(frente ? DE_CIMA : ESTOCADA, '*');
        }
        if (lado != ' ') {
            return new Tipo(LATERAL, lado);
        }
        if (frente) {
            deFrente++;
            return new Tipo(DE_CIMA, '*');
        }
        return null;
    }

    static Tipo tipoDaDerrubada(GoreGolpe.Golpe golpe, String faixa) {
        return tipoDaDerrubada(golpe, faixa, false);
    }

    static Tipo tipoDaDerrubada(GoreGolpe.Golpe golpe, String faixa, boolean deTras) {
        if (faixa == null || faixa.isEmpty()) {
            return null;
        }
        char lado = ladoDoGolpe(faixa, golpe);
        if (lado == ' ') {
            return null;
        }
        return estoca(faixa) ? new Tipo(deTras ? ESTOCADA_COSTAS : ESTOCADA, '*') : new Tipo(LATERAL, lado);
    }

    static List<String> reservasDaMorte(String estado, boolean anda) {
        if (SITUACAO_ATACANDO.equals(estado)) {
            return List.of(SITUACAO_AVANCO);
        }
        if (SITUACAO_PARADO.equals(estado)) {
            return List.of();
        }
        return estado != null && !ANDANDO.equals(estado) && anda ? List.of(ANDANDO) : List.of();
    }

    static List<String> reservasDaDerrubada(String estado, boolean anda) {
        return reservasDaMorte(estado, anda);
    }

    static List<String> reservasDoEmpurrao(String situacao) {
        if (SITUACAO_ATACANDO.equals(situacao)) {
            return List.of(SITUACAO_AVANCO);
        }
        if (SITUACAO_PARADO.equals(situacao)) {
            return List.of();
        }
        return situacao != null && !ANDANDO.equals(situacao) ? List.of(ANDANDO) : List.of();
    }

    static String tiroDaEscopetaDeLado(List<String> reserva) {
        if (reserva.size() != 1) {
            return null;
        }
        return GoreGolpe.ESCOPETA_PEITO_LADO.equals(reserva.get(0)) ? GoreGolpe.TIRO_PEITO_LADO
                : GoreGolpe.ESCOPETA_PEITO_LADO_DIREITA.equals(reserva.get(0)) ? GoreGolpe.TIRO_PEITO_LADO_DIREITA : null;
    }

    static List<String> genericosDoTiro(List<String> reserva) {
        String tiro = tiroDaEscopetaDeLado(reserva);
        return tiro == null ? reserva : List.of(reserva.get(0), tiro);
    }

    static Plano planoDaMorte(GoreGolpe.Golpe golpe, String faixa, boolean decapitado, String situacao, boolean noChao, GoreQuedas.Indice indice) {
        return planoDaMorte(golpe, faixa, decapitado, situacao, noChao, indice, Float.NaN);
    }

    static Plano planoDaMorte(GoreGolpe.Golpe golpe, String faixa, boolean decapitado, String situacao, boolean noChao, GoreQuedas.Indice indice,
                              float distancia) {
        List<Degrau> degraus = new ArrayList<>();
        if (golpe == null || golpe.tipo() == GoreGolpe.Tipo.CARRO) {
            return new Plano(degraus, NENHUM, null);
        }
        List<String> reserva = GoreGolpe.reserva(golpe);
        if (golpe.tipo() == GoreGolpe.Tipo.TIRO && golpe.escopeta() && reserva.size() == 1
                && (GoreGolpe.ESCOPETA_PEITO_LADO.equals(reserva.get(0)) || GoreGolpe.ESCOPETA_PEITO_LADO_DIREITA.equals(reserva.get(0)))
                && !temGolpe(indice, FAMILIA_GOLPE, MORRE, reserva.get(0), null)) {
            reserva = List.of(GoreGolpe.ESCOPETA_PEITO_LADO.equals(reserva.get(0)) ? GoreGolpe.TIRO_PEITO_LADO : GoreGolpe.TIRO_PEITO_LADO_DIREITA);
        }
        if (reserva.isEmpty() && !decapitado) {
            return new Plano(degraus, NENHUM, null);
        }
        String estado = estadoDoGolpe(situacao, golpe, noChao);
        List<String> reservas = reservasDaMorte(estado, !noChao && andando(golpe));
        String motivo = "";
        if (golpe.tipo() == GoreGolpe.Tipo.TIRO) {
            if (estado != null) {
                Pedido p = new Pedido(FAMILIA_GOLPE, reserva, MORRE, FAIXA_DO_TIRO, estado, '*', -1);
                degraus.add(new Degrau(CHAVE, p));
                for (String outro : reservas) {
                    degraus.add(new Degrau(RESERVA_ESTADO, p.comEstado(outro)));
                }
                String tiro = tiroDaEscopetaDeLado(reserva);
                if (tiro != null) {
                    degraus.add(new Degrau(RESERVA_GOLPE, new Pedido(FAMILIA_GOLPE, List.of(tiro), MORRE, FAIXA_DO_TIRO, estado, '*', -1)));
                }
            } else {
                motivo = FORA_DO_ANDAR;
            }
            degraus.add(new Degrau(RESERVA_GENERICA, new Pedido(FAMILIA_GOLPE, genericosDoTiro(reserva), MORRE, null, QUALQUER, '*', -1)));
            return new Plano(degraus, motivo, estado);
        }
        List<String> estadosDoPar = new ArrayList<>();
        if (estado != null) {
            estadosDoPar.add(estado);
            estadosDoPar.addAll(reservas);
        }
        Tipo tipo = tipoDaMorte(golpe, faixa, decapitado, indice, distancia, estadosDoPar);
        if (tipo == null) {
            motivo = faixa == null || faixa.isEmpty() ? SEM_FAIXA : SEM_LADO;
        } else if (estado == null) {
            motivo = FORA_DO_ANDAR;
        } else {
            Pedido p = new Pedido(FAMILIA_GOLPE, List.of(tipo.golpe()), MORRE, faixa, estado, tipo.lado(), -1);
            degraus.add(new Degrau(CHAVE, p));
            for (String outro : reservas) {
                degraus.add(new Degrau(RESERVA_ESTADO, p.comEstado(outro)));
            }
        }
        if (reserva.isEmpty()) {
            return new Plano(degraus, motivo, estado);
        }
        if (GorePar.critico(faixa, golpe.reacao())) {
            return new Plano(degraus, motivo, estado, true);
        }
        if (estado != null && !SITUACAO_ATACANDO.equals(estado)) {
            Pedido p = new Pedido(FAMILIA_GOLPE, reserva, MORRE, null, estado, '*', -1);
            degraus.add(new Degrau(RESERVA_GOLPE, p));
            for (String outro : reservas) {
                degraus.add(new Degrau(RESERVA_GOLPE, p.comEstado(outro)));
            }
        }
        List<String> genericos = new ArrayList<>(reserva);
        if (tipo != null && !genericos.contains(tipo.golpe())) {
            genericos.add(tipo.golpe());
        }
        degraus.add(new Degrau(RESERVA_GENERICA, new Pedido(FAMILIA_GOLPE, List.copyOf(genericos), MORRE, null, QUALQUER, '*', -1)));
        return new Plano(degraus, motivo, estado);
    }

    static Plano planoDaDerrubada(GoreGolpe.Golpe golpe, String faixa, String situacao, boolean noChao) {
        return planoDaDerrubada(golpe, faixa, situacao, noChao, false);
    }

    static Plano planoDaDerrubada(GoreGolpe.Golpe golpe, String faixa, String situacao, boolean noChao, boolean deTras) {
        List<Degrau> degraus = new ArrayList<>();
        if (golpe == null || golpe.tipo() != GoreGolpe.Tipo.CORPO) {
            return new Plano(degraus, NENHUM, null);
        }
        Tipo tipo = tipoDaDerrubada(golpe, faixa, deTras);
        String estado = estadoDoGolpe(situacao, golpe, noChao);
        if (tipo == null) {
            return new Plano(degraus, faixa == null || faixa.isEmpty() ? SEM_FAIXA : SEM_LADO, estado);
        }
        if (estado == null) {
            return new Plano(degraus, FORA_DO_ANDAR, null);
        }
        Pedido p = new Pedido(FAMILIA_GOLPE, List.of(tipo.golpe()), FAMILIA_DERRUBA, faixa, estado, tipo.lado(), -1);
        degraus.add(new Degrau(CHAVE, p));
        for (String outro : reservasDaDerrubada(estado, !noChao && andando(golpe))) {
            degraus.add(new Degrau(RESERVA_ESTADO, p.comEstado(outro)));
        }
        return new Plano(degraus, "", estado);
    }

    static java.util.Set<String> entradasDaFaixa(String faixa, GoreQuedas.Indice indice) {
        java.util.Set<String> todas = new java.util.LinkedHashSet<>();
        if (indice != null && faixa != null && !faixa.isEmpty()) {
            for (GoreQuedas.Clipe c : indice.todas()) {
                Linha l = c.seq();
                if (l != null && FAMILIA_GOLPE.equals(l.familia()) && faixa.equals(l.faixa()) && ESTADOS_DO_GOLPE.contains(l.estado())) {
                    todas.add(l.entrada());
                }
            }
        }
        todas.add(ANDAR_PARADO);
        todas.add(ANDAR_AVANCO);
        return todas;
    }

    static int celula(float fracao) {
        double f = fracao - Math.floor(fracao);
        return Math.floorMod((int) Math.floor(f * CELULAS), CELULAS);
    }

    static int celulaDoClipe(Linha l, float duracaoDoAndar) {
        if (!(duracaoDoAndar > 0.0f)) {
            return -1;
        }
        if (SITUACAO_ATACANDO.equals(l.estado())) {
            return celula(fracaoDoClipe(l.fase(), duracaoDoAndar, false));
        }
        return celula(l.fase() / duracaoDoAndar + (l.espelho() ? 0.5f : 0.0f));
    }

    static float duracaoDoAndar(String entrada) {
        Float pronta = DURACOES.get(entrada);
        if (pronta != null) {
            return pronta;
        }
        AnimationClip clipe = ModelManager.instance == null ? null : ModelManager.instance.getAnimationClip(entrada);
        float d = clipe == null ? -1.0f : clipe.getDuration();
        if (d > 0.0f) {
            DURACOES.put(entrada, d);
        }
        return d;
    }

    static void duracaoConhecida(String entrada, float duracao) {
        if (entrada != null && duracao > 0.0f) {
            DURACOES.put(entrada, duracao);
        }
    }

    static float faseDoAndar(IsoZombie zumbi, String entrada) {
        try {
            AnimationPlayer p = zumbi.getAnimationPlayer();
            if (p == null || p.getMultiTrack() == null) {
                return -1.0f;
            }
            for (AnimationTrack t : p.getMultiTrack().getTracks()) {
                AnimationClip c = t == null ? null : t.currentClip;
                float d = t == null ? 0.0f : t.getDuration();
                if (c != null && c.name != null && c.name.equals(entrada) && d > 0.0f) {
                    return fracaoDoClipe(t.getCurrentAnimationTime(), d, t.isLooping());
                }
            }
            for (AnimationTrack t : p.getMultiTrack().getTracks()) {
                AnimationClip c = t == null ? null : t.currentClip;
                float d = t == null ? 0.0f : t.getDuration();
                if (c != null && c.name != null && c.name.startsWith(entrada) && d > 0.0f) {
                    return fracaoDoClipe(t.getCurrentAnimationTime(), d, t.isLooping());
                }
            }
            return -1.0f;
        } catch (Throwable erro) {
            falhas++;
            return -1.0f;
        }
    }

    static boolean trilhaPropria(boolean servidor, boolean comInterface) {
        return !servidor || comInterface;
    }

    static char origemDaFase(String entrada, Passo doCliente, boolean trilhaPropria) {
        if (doCliente != null && doCliente.entrada().equals(entrada)) {
            return 'c';
        }
        return trilhaPropria ? 't' : ' ';
    }

    static Passo passoDoGolpe(IsoZombie zumbi, HandWeapon arma) {
        try {
            if (MAO_VAZIA.equals(classe(arma))) {
                return passoDoEmpurrao(zumbi);
            }
            String faixa = faixa(arma);
            boolean tiro = faixa.isEmpty() && CLASSE_FOGO.equals(classe(arma));
            if (zumbi == null || faixa.isEmpty() && !tiro) {
                return null;
            }
            GoreQuedas.Indice indice = GoreQuedas.indice();
            java.util.Set<String> entradas = entradasDaFaixa(tiro ? FAIXA_DO_TIRO : faixa, indice);
            String andar = locomocao(zumbi, entradas);
            if (andar != null && duracaoDoAndar(andar) > 0.0f) {
                float fase = faseDoAndar(zumbi, andar);
                if (tiro) {
                    return fase >= 0.0f && fase < 1.0f ? new Passo(andar, fase) : null;
                }
                if (fase >= 0.0f && fase < 1.0f) {
                    return new Passo(andar, fase);
                }
                passoFaseDesconhecida++;
                return new Passo(andar, -1.0f);
            }
            if (tiro) {
                return null;
            }
            java.util.Set<String> deAndar = doAndar(entradas);
            if (deAndar.isEmpty()) {
                return null;
            }
            String doZumbi = andarDoZumbi(zumbi, deAndar, null, true);
            String entrada = doZumbi != null ? doZumbi : deAndar.iterator().next();
            float fase = duracaoDoAndar(entrada) > 0.0f ? faseDoAndar(zumbi, entrada) : -1.0f;
            return fase >= 0.0f && fase < 1.0f ? new Passo(entrada, fase) : null;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static char lado(String reacao) {
        return "HeadLeft".equals(reacao) ? 'e' : "HeadRight".equals(reacao) ? 'd' : ' ';
    }

    static java.util.Set<String> entradas(List<GoreQuedas.Clipe> lista) {
        java.util.Set<String> todas = new java.util.LinkedHashSet<>();
        for (GoreQuedas.Clipe c : lista) {
            if (c.seq() != null && c.seq().entrada() != null) {
                todas.add(c.seq().entrada());
            }
        }
        return todas;
    }

    static java.util.Set<String> entradas(List<GoreQuedas.Clipe> todas, int[] ids) {
        java.util.Set<String> achadas = new java.util.LinkedHashSet<>();
        for (int id : ids) {
            Linha l = todas.get(id).seq();
            if (l != null && l.entrada() != null) {
                achadas.add(l.entrada());
            }
        }
        return achadas;
    }

    static String andarDoZumbi(IsoZombie zumbi, java.util.Set<String> entradas, Passo doCliente, boolean trilhaPropria) {
        if (entradas == null || entradas.isEmpty()) {
            return null;
        }
        if (doCliente != null && entradas.contains(doCliente.entrada())) {
            return doCliente.entrada();
        }
        if (!trilhaPropria || zumbi == null) {
            return null;
        }
        try {
            AnimationPlayer p = zumbi.getAnimationPlayer();
            if (p == null || p.getMultiTrack() == null) {
                return null;
            }
            String melhor = null;
            float peso = 0.0f;
            for (AnimationTrack t : p.getMultiTrack().getTracks()) {
                AnimationClip c = t == null ? null : t.currentClip;
                if (c != null && c.name != null && entradas.contains(c.name) && t.getBlendWeight() > peso) {
                    melhor = c.name;
                    peso = t.getBlendWeight();
                }
            }
            return melhor;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static int[] candidatos(List<GoreQuedas.Clipe> todas, int[] ids, String filtro, int celula, float duracaoDoAndar) {
        List<Integer> achados = new ArrayList<>();
        for (int id : ids) {
            Linha l = todas.get(id).seq();
            if (l != null && (filtro == null || filtro.equals(l.entrada())) && (celula < 0 || celulaDoClipe(l, duracaoDoAndar) == celula)) {
                achados.add(id);
            }
        }
        return achados.stream().mapToInt(Integer::intValue).toArray();
    }

    static Recorte recortar(List<GoreQuedas.Clipe> todas, int[] ids, String andar, float fase, float duracao) {
        if (ids.length == 0) {
            return new Recorte(ids, "*", null);
        }
        Linha primeira = todas.get(ids[0]).seq();
        if (primeira == null || QUALQUER.equals(primeira.estado())) {
            return new Recorte(ids, "*", null);
        }
        String filtro = andar != null && candidatos(todas, ids, andar, -1, duracao).length > 0 ? andar : null;
        int[] porLado = candidatos(todas, ids, filtro, -1, duracao);
        if (fase >= 0.0f && duracao > 0.0f) {
            int c = celula(fase);
            int[] porCelula = candidatos(todas, ids, filtro, c, duracao);
            int abertura = porCelula.length > 0 && distintos(todas, porCelula) < MINIMO_DA_CELULA ? abertura(todas, porLado, filtro) : 0;
            for (int raio = 1; raio <= abertura; raio++) {
                int[] perto = candidatosAte(todas, porLado, c, raio, duracao);
                if (distintos(todas, perto) >= MINIMO_DA_CELULA || raio == abertura) {
                    return new Recorte(perto, perto.length == porLado.length ? CELULA_ABERTA : CELULA_ABERTA + c + "r" + raio, filtro);
                }
            }
            if (porCelula.length > 0) {
                return new Recorte(porCelula, "c" + c, filtro);
            }
        }
        return new Recorte(porLado, "*", filtro);
    }

    static int abertura(List<GoreQuedas.Clipe> todas, int[] ids, String filtro) {
        String entrada = filtro;
        for (int id : ids) {
            Linha l = todas.get(id).seq();
            if (l == null || entrada != null && !entrada.equals(l.entrada()) || EXPLOSAO.equals(l.faixa())) {
                return 0;
            }
            entrada = l.entrada();
        }
        return entrada == null ? 0 : ABERTURA_DA_CELULA.getOrDefault(entrada, 0);
    }

    static int[] candidatosAte(List<GoreQuedas.Clipe> todas, int[] ids, int celula, int raio, float duracaoDoAndar) {
        List<Integer> achados = new ArrayList<>();
        for (int id : ids) {
            Linha l = todas.get(id).seq();
            int k = l == null ? -1 : celulaDoClipe(l, duracaoDoAndar);
            if (k < 0) {
                continue;
            }
            int d = Math.abs(k - celula);
            if (!SITUACAO_ATACANDO.equals(l.estado())) {
                d = Math.min(d, CELULAS - d);
            }
            if (d <= raio) {
                achados.add(id);
            }
        }
        return achados.stream().mapToInt(Integer::intValue).toArray();
    }

    static int distintos(List<GoreQuedas.Clipe> todas, int[] ids) {
        java.util.Set<String> nomes = new java.util.HashSet<>();
        for (int id : ids) {
            String nome = todas.get(id).nome();
            nomes.add(nome.endsWith(GoreEspelho.SUFIXO) ? nome.substring(0, nome.length() - GoreEspelho.SUFIXO.length()) : nome);
        }
        return nomes.size();
    }

    static boolean noChao(IsoZombie zumbi) {
        return zumbi == null || zumbi.isOnFloor() || zumbi.isGrappling() || zumbi.isBeingGrappled();
    }

    static Decisao decidirMorte(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, Passo doCliente, long semente, boolean decapitado) {
        return decidirMorte(zumbi, golpe, faixa, doCliente, semente, decapitado, Float.NaN);
    }

    static Decisao decidirMorte(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, Passo doCliente, long semente, boolean decapitado,
                                float distancia) {
        try {
            if (golpe == null || golpe.tipo() == GoreGolpe.Tipo.CARRO || zumbi == null) {
                return null;
            }
            GoreQuedas.Indice indice = GoreQuedas.indice();
            boolean tiro = golpe.tipo() == GoreGolpe.Tipo.TIRO;
            String daFaixa = tiro ? FAIXA_DO_TIRO : faixa;
            Situacao vista = situacaoNoGolpe(zumbi, entradasDaFaixa(daFaixa, indice), doCliente);
            Plano plano = planoDaMorte(golpe, faixa, decapitado, vista.estado(), noChao(zumbi), indice, distancia);
            Decisao d = decidir(zumbi, TIPO_MORTE, plano, vista, doCliente, semente, indice);
            if (tiro && d != null) {
                if (CHAVE.equals(d.degrau()) || RESERVA_ESTADO.equals(d.degrau())) {
                    tiros++;
                } else {
                    tirosNaReserva++;
                }
            }
            return d;
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    static Decisao escolherDerrubada(IsoZombie zumbi, GoreGolpe.Golpe golpe, String faixa, Passo doCliente, long semente) {
        try {
            if (golpe == null || golpe.tipo() != GoreGolpe.Tipo.CORPO || zumbi == null) {
                return null;
            }
            GoreDerruba.No no = GoreDerruba.noDoJogo(golpe.reacao(), zumbi.isHitFromBehind());
            if (no == null) {
                derrubaSemNo++;
                return null;
            }
            GoreQuedas.Indice indice = GoreQuedas.indice();
            Situacao vista = situacaoNoGolpe(zumbi, entradasDaFaixa(faixa, indice), doCliente);
            return decidir(zumbi, TIPO_DERRUBA, planoDaDerrubada(golpe, faixa, vista.estado(), noChao(zumbi), zumbi.isHitFromBehind()), vista,
                    doCliente, semente, indice, no);
        } catch (Throwable erro) {
            falhas++;
            return null;
        }
    }

    private static Decisao decidir(IsoZombie zumbi, String tipo, Plano plano, Situacao vista, Passo doCliente, long semente, GoreQuedas.Indice indice) {
        return decidir(zumbi, tipo, plano, vista, doCliente, semente, indice, null);
    }

    private static Decisao decidir(IsoZombie zumbi, String tipo, Plano plano, Situacao vista, Passo doCliente, long semente, GoreQuedas.Indice indice,
                                   GoreDerruba.No no) {
        contarEntradaAtiva(vista.ativo());
        String situacao = vista.estado();
        String motivo = plano.motivo();
        if (SEM_FAIXA.equals(motivo)) {
            semFaixa++;
        } else if (SEM_LADO.equals(motivo)) {
            semLado++;
        } else if (FORA_DO_ANDAR.equals(motivo)) {
            foraDoAndar++;
        }
        if (plano.degraus().isEmpty()) {
            if (TIPO_MORTE.equals(tipo)) {
                contarExecucaoSemPar(plano);
                registrar(zumbi, tipo, null, NENHUM, motivoDoNenhum(plano, motivo), 0, "*", null, vista);
            }
            return null;
        }
        Pedido ultimo = plano.degraus().get(0).pedido();
        int linhasDoUltimo = 0;
        for (Degrau degrau : plano.degraus()) {
            ultimo = degrau.pedido();
            int[] doPedido = linhas(indice, degrau.pedido());
            int[] ids = no == null ? doPedido : cabemNoNo(indice.todas(), doPedido, no);
            linhasDoUltimo = ids.length;
            if (ids.length == 0) {
                if (motivo.isEmpty()) {
                    motivo = doPedido.length > 0 ? FORA_DO_NO : SEM_LINHA;
                }
                continue;
            }
            Recorte recorte = recortarNoZumbi(zumbi, indice, ids, doCliente);
            if (recorte.ids().length == 0) {
                semClipe++;
                if (motivo.isEmpty()) {
                    motivo = SEM_LINHA;
                }
                continue;
            }
            String chave = "seq|" + degrau.nome() + "|" + degrau.pedido().texto() + "|" + recorte.rotulo();
            GoreQuedas.Escolha e = GoreQuedas.escolherEntre(zumbi, indice, recorte.ids(), chave, semente);
            if (e == null) {
                semEspaco++;
                if (motivo.isEmpty()) {
                    motivo = SEM_ESPACO;
                }
                continue;
            }
            decididas++;
            boolean naChave = CHAVE.equals(degrau.nome());
            String estado = degrau.pedido().estado();
            if (naChave && situacao != null && situacao.equals(estado)) {
                situacoes.merge(situacao, 1L, Long::sum);
            }
            if (SITUACAO_AVANCO.equals(situacao) && ESTADOS_DO_GOLPE.contains(estado)) {
                if (SITUACAO_AVANCO.equals(estado)) {
                    lungeCasado++;
                } else {
                    lungePeloAndar++;
                }
            }
            contar(degrau.nome(), naChave ? "" : motivo);
            contarMorte(tipo, plano.estado(), degrau.nome(), estado);
            registrar(zumbi, tipo, degrau.pedido(), degrau.nome(), naChave ? "" : motivo, ids.length, recorte.rotulo(), e, vista);
            return new Decisao(e.clipe().casa(), e, degrau.nome(), e.clipe().seq() == null ? "" : e.clipe().seq().golpe());
        }
        contarExecucaoSemPar(plano);
        contarNenhum(motivoDoNenhum(plano, motivo));
        contarMorte(tipo, plano.estado(), NENHUM, null);
        registrar(zumbi, tipo, ultimo, NENHUM, motivoDoNenhum(plano, motivo), linhasDoUltimo, "*", null, vista);
        return null;
    }

    static String motivoDoNenhum(Plano plano, String motivo) {
        String colhido = motivo == null || motivo.isEmpty() ? SEM_LINHA : motivo;
        if (!plano.semReserva()) {
            return colhido;
        }
        return SEM_LINHA.equals(colhido) ? EXECUCAO_SEM_PAR : EXECUCAO_SEM_PAR + "+" + colhido;
    }

    private static void contarExecucaoSemPar(Plano plano) {
        if (plano.semReserva()) {
            execucoesSemPar++;
        }
    }

    static String chaveDaMorte(String estadoDoZumbi, String degrau, String estadoDoPedido) {
        return (estadoDoZumbi == null ? SEM_ESTADO : estadoDoZumbi) + "/" + degrau + "/" + (estadoDoPedido == null ? "-" : estadoDoPedido);
    }

    static void contarMorte(String tipo, String estadoDoZumbi, String degrau, String estadoDoPedido) {
        if (TIPO_MORTE.equals(tipo)) {
            mortesPorDegrau.merge(chaveDaMorte(estadoDoZumbi, degrau, estadoDoPedido), 1L, Long::sum);
        }
    }

    private static Recorte recortarNoZumbi(IsoZombie zumbi, GoreQuedas.Indice indice, int[] ids, Passo doCliente) {
        List<GoreQuedas.Clipe> todas = indice.todas();
        Linha primeira = todas.get(ids[0]).seq();
        if (primeira == null || QUALQUER.equals(primeira.estado())) {
            return new Recorte(ids, "*", null);
        }
        boolean trilha = trilhaPropria(GameServer.server, GameServer.guiCommandline);
        String andar = andarDoZumbi(zumbi, entradas(todas, ids), doCliente, trilha);
        String entrada = andar != null ? andar : primeira.entrada();
        float duracao = duracaoDoAndar(entrada);
        char origem = duracao > 0.0f ? origemDaFase(entrada, doCliente, trilha) : ' ';
        float fase = origem == 'c' ? (doCliente.fracao() >= 0.0f && doCliente.fracao() < 1.0f ? doCliente.fracao() : -1.0f)
                : origem == 't' ? faseDoAndar(zumbi, entrada) : -1.0f;
        if (fase >= 0.0f && origem == 'c') {
            faseDoCliente++;
        } else if (fase >= 0.0f) {
            faseLida++;
        } else {
            faseDesconhecida++;
        }
        Recorte recorte = recortar(todas, ids, andar, fase, duracao);
        if (recorte.filtro() != null) {
            andarCasado++;
        } else if (andar != null) {
            andarSemClipe++;
        }
        if (fase >= 0.0f && "*".equals(recorte.rotulo())) {
            semCelula++;
        } else if (recorte.rotulo().startsWith(CELULA_ABERTA)) {
            celulaAberta++;
        }
        return recorte;
    }

    private static void contar(String degrau, String motivo) {
        if (CHAVE.equals(degrau)) {
            chaveCasou++;
            return;
        }
        reservas.merge(degrau.replace("reserva_", ""), 1L, Long::sum);
        motivos.merge(motivo == null || motivo.isEmpty() ? SEM_LINHA : motivo, 1L, Long::sum);
    }

    private static void contarNenhum(String motivo) {
        semLinha++;
        motivos.merge(motivo, 1L, Long::sum);
    }

    static String chaveDaEntradaAtiva(String ativo) {
        return ativo == null || ativo.isEmpty() ? ENTRADA_NENHUMA : ESTADO_DA_ENTRADA.containsKey(ativo) ? ativo : ENTRADA_OUTRA;
    }

    static void contarEntradaAtiva(String ativo) {
        entradasAtivas.merge(chaveDaEntradaAtiva(ativo), 1L, Long::sum);
    }

    static String numOuTraco(float v) {
        return Float.isNaN(v) ? "-" : GoreRegistro.num(v);
    }

    static String leituraDaMorte(Pedido pedido) {
        GorePar.Medida m = GorePar.medida();
        if (!m.ativa) {
            return "";
        }
        m.ativa = false;
        int id = pedido == null || pedido.golpes().isEmpty() ? -1 : GorePar.identificar(pedido.golpes().get(0));
        String canonica = id < 0 ? "-" : GoreRegistro.num(GorePar.canonica(id >> 4, id & 15));
        String residuo = id < 0 ? "-" : numOuTraco(GorePar.residuo(id >> 4, id & 15, m.distancia));
        String residuoAngulo = id < 0 ? "-" : numOuTraco(GorePar.angulo180(m.anguloDoZumbi - GorePar.anguloCanonico(id >> 4)));
        return "|dist=" + numOuTraco(m.distancia) + "|ang_zumbi=" + numOuTraco(m.anguloDoZumbi) + "|ang_atacante=" + numOuTraco(m.anguloDoAtacante)
                + "|arma=" + m.arma + "|reacao=" + m.reacao + "|canonica=" + canonica + "|residuo_dist=" + residuo + "|residuo_ang=" + residuoAngulo
                + "|medida=" + (m.recusa.isEmpty() ? "cliente" : "servidor") + "|dist_cliente=" + numOuTraco(m.distanciaDoCliente) + "|ang_cliente="
                + numOuTraco(m.anguloDoCliente) + "|dif_dist=" + numOuTraco(m.distanciaDoCliente - m.distancia) + "|dif_ang="
                + numOuTraco(GorePar.angulo180(m.anguloDoCliente - m.anguloDoZumbi)) + "|recusa=" + (m.recusa.isEmpty() ? "-" : m.recusa);
    }

    static String corpoDoRegistro(int zumbi, String tipo, Pedido pedido, String degrau, String motivo, int linhas, String celula, String casa,
                                  String clipe, Situacao vista) {
        String ativo = vista == null ? null : vista.ativo();
        return "z=" + zumbi + "|tipo=" + tipo + "|pedido=" + (pedido == null ? "-" : pedido.texto()) + "|degrau=" + degrau + "|motivo="
                + (motivo == null || motivo.isEmpty() ? "-" : motivo) + "|linhas=" + linhas + "|celula=" + celula + "|casa=" + (casa == null ? "-" : casa)
                + "|clipe=" + (clipe == null ? "-" : clipe) + "|entrada_ativa=" + (ativo == null || ativo.isEmpty() ? "-" : ativo) + "|situacao="
                + (vista == null || vista.estado() == null ? "-" : vista.estado()) + "|origem=" + (vista == null ? ORIGEM_NENHUMA : vista.origem());
    }

    private static void registrar(IsoZombie zumbi, String tipo, Pedido pedido, String degrau, String motivo, int linhas, String celula,
                                  GoreQuedas.Escolha e, Situacao vista) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        GoreRegistro.anotar("srv_chaves", corpoDoRegistro(zumbi == null ? -1 : zumbi.getOnlineID(), tipo, pedido, degrau, motivo, linhas, celula,
                e == null ? null : e.clipe().casa(), e == null ? null : e.clipe().nome(), vista)
                + (TIPO_MORTE.equals(tipo) ? leituraDaMorte(pedido) : "") + leituraDoGolpeAberto(zumbi) + leituraDoCorpo(zumbi));
    }

    static String leituraDoCorpo(IsoZombie zumbi) {
        if (zumbi == null) {
            return "|chao=-|real=-|acao=-";
        }
        String acao = zumbi.getCurrentActionContextStateName();
        return "|chao=" + noChao(zumbi) + "|real=" + (zumbi.realState == null ? "-" : zumbi.realState.toString()) + "|acao="
                + (acao == null || acao.isEmpty() ? "-" : acao);
    }

    private static void registrarEmpurrao(IsoZombie zumbi, Pedido pedido, String degrau, String motivo, int linhas, String celula,
                                          GoreQuedas.Escolha e, Situacao vista, boolean trilha, Passo doCliente, boolean doDono, String doServidor,
                                          Geometria geometria, int setor) {
        if (!GoreRegistro.ligado()) {
            return;
        }
        GoreRegistro.anotar("srv_chaves", corpoDoRegistro(zumbi == null ? -1 : zumbi.getOnlineID(), EMPURRAO, pedido, degrau, motivo, linhas, celula,
                e == null ? null : e.clipe().casa(), e == null ? null : e.clipe().nome(), vista) + leituraDoEmpurrao(trilha, doCliente, doDono, doServidor)
                + leituraDoQuadro(geometria, setor) + leituraDoEspaco(GoreQuedas.conferencia(), geometria) + leituraDoCorpo(zumbi));
    }

    static Quadro quadroDoEspaco(Geometria g) {
        return g != null && ORIGEM_CLIENTE.equals(g.origem()) && g.cliente() != null ? g.cliente() : null;
    }

    static float anguloDaFrente(Quadro q) {
        return (float) Math.atan2(q.fy(), q.fx());
    }

    static String leituraDoEspaco(GoreQuedas.Conferencia c, Geometria g) {
        if (c == null || !c.feita) {
            return "|espaco=-|espaco_em=-|espaco_casa=-|espaco_frente=-|espaco_testados=0|espaco_motivo=-|espaco_barra=-";
        }
        String origem = c.doDono ? ORIGEM_CLIENTE : g != null && ORIGEM_TRILHA.equals(g.origem()) ? ORIGEM_TRILHA : ORIGEM_SERVIDOR;
        String motivo = c.motivo >= 0 && c.motivo < GoreCaminho.MOTIVOS.length ? GoreCaminho.MOTIVOS[c.motivo] : c.tetou ? "teto" : "-";
        String barra = c.barraX == Integer.MIN_VALUE || c.barraY == Integer.MIN_VALUE ? "-" : c.barraX + "," + c.barraY;
        return "|espaco=" + origem + "|espaco_em=" + GoreRegistro.pos(c.x, c.y) + "|espaco_casa=" + (int) Math.floor(c.x) + "," + (int) Math.floor(c.y) + ","
                + c.z + "|espaco_frente=" + GoreRegistro.num((float) Math.toDegrees(c.angulo)) + "|espaco_testados=" + c.testados + "|espaco_motivo="
                + motivo + "|espaco_barra=" + barra;
    }

    record Quadro(float zx, float zy, float fx, float fy, float ax, float ay, float rx, float ry) {
        Quadro(float zx, float zy, float fx, float fy, float ax, float ay) {
            this(zx, zy, fx, fy, ax, ay, Float.NaN, Float.NaN);
        }
    }

    record Geometria(Quadro cliente, Quadro servidor, String coerencia, String origem, float angulo) {
    }

    static String leituraDoQuadro(Geometria g, int setor) {
        return "|zumbi_cliente=" + posicaoDoQuadro(g == null ? null : g.cliente(), 0) + "|frente_cliente=" + posicaoDoQuadro(g == null ? null : g.cliente(), 1)
                + "|atacante_cliente=" + posicaoDoQuadro(g == null ? null : g.cliente(), 2) + "|zumbi_servidor=" + posicaoDoQuadro(g == null ? null : g.servidor(), 0)
                + "|frente_servidor=" + posicaoDoQuadro(g == null ? null : g.servidor(), 1) + "|atacante_servidor="
                + posicaoDoQuadro(g == null ? null : g.servidor(), 2) + "|quadro=" + (g == null ? "-" : g.origem()) + "|quadro_coerencia="
                + (g == null ? "-" : g.coerencia()) + "|angulo=" + (g == null ? "-" : GoreRegistro.num(g.angulo())) + "|setor=" + setor;
    }

    static String leituraDoGolpe(Quadro cliente, Quadro servidor) {
        return "|zumbi_cliente=" + posicaoDoQuadro(cliente, 0) + "|frente_cliente=" + posicaoDoQuadro(cliente, 1) + "|atacante_cliente="
                + posicaoDoQuadro(cliente, 2) + "|rumo_atacante_cliente=" + posicaoDoQuadro(cliente, 3) + "|zumbi_servidor=" + posicaoDoQuadro(servidor, 0)
                + "|frente_servidor=" + posicaoDoQuadro(servidor, 1) + "|atacante_servidor=" + posicaoDoQuadro(servidor, 2) + "|rumo_atacante_servidor="
                + posicaoDoQuadro(servidor, 3);
    }

    static String leituraDoGolpeAberto(IsoZombie zumbi) {
        GoreEvento.Aberto a = zumbi == null ? null : GoreEvento.aberto(zumbi);
        return leituraDoGolpe(a == null ? null : a.quadroDoCliente, a == null ? null : a.quadroDoServidor);
    }

    static String posicaoDoQuadro(Quadro q, int qual) {
        if (q == null) {
            return "-";
        }
        if (qual == 3) {
            return Float.isFinite(q.rx()) && Float.isFinite(q.ry()) ? GoreRegistro.pos(q.rx(), q.ry()) : "-";
        }
        return qual == 0 ? GoreRegistro.pos(q.zx(), q.zy()) : qual == 1 ? GoreRegistro.pos(q.fx(), q.fy()) : GoreRegistro.pos(q.ax(), q.ay());
    }

    static float distanciaNoChao(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    static boolean quadroValido(Quadro q) {
        if (!Float.isFinite(q.zx()) || !Float.isFinite(q.zy()) || !Float.isFinite(q.fx()) || !Float.isFinite(q.fy()) || !Float.isFinite(q.ax())
                || !Float.isFinite(q.ay())) {
            return false;
        }
        float norma = (float) Math.sqrt(q.fx() * q.fx() + q.fy() * q.fy());
        return norma >= 0.5f && norma <= 1.5f;
    }

    static String coerenciaDoQuadro(Quadro cliente, boolean doDono, Quadro servidor) {
        if (cliente == null) {
            return CLIENTE_AUSENTE;
        }
        if (!quadroValido(cliente)) {
            return QUADRO_INVALIDO;
        }
        if (!doDono) {
            return CLIENTE_NAO_E_DONO;
        }
        if (distanciaNoChao(cliente.zx(), cliente.zy(), cliente.ax(), cliente.ay()) > ALCANCE_DO_EMPURRAO) {
            return QUADRO_FORA_DO_ALCANCE;
        }
        if (servidor != null && distanciaNoChao(cliente.ax(), cliente.ay(), servidor.ax(), servidor.ay()) > ATACANTE_FORA_DO_LUGAR) {
            return QUADRO_ATACANTE_LONGE;
        }
        if (servidor != null && distanciaNoChao(cliente.zx(), cliente.zy(), servidor.zx(), servidor.zy()) > SALTO_MAXIMO) {
            return QUADRO_SALTO;
        }
        return COERENTE;
    }

    static float anguloDoQuadro(Quadro q) {
        return anguloDoEmpurrao(q.zx() - q.ax(), q.zy() - q.ay(), q.fx(), q.fy());
    }

    static Geometria geometriaDoEmpurrao(Quadro cliente, boolean doDono, Quadro servidor, float anguloDoServidor) {
        String coerencia = coerenciaDoQuadro(cliente, doDono, servidor);
        if (COERENTE.equals(coerencia)) {
            return new Geometria(cliente, servidor, coerencia, ORIGEM_CLIENTE, anguloDoQuadro(cliente));
        }
        return new Geometria(cliente, servidor, coerencia, ORIGEM_SERVIDOR, anguloDoServidor);
    }

    static String leituraDoEmpurrao(boolean trilha, Passo doCliente, boolean doDono, String doServidor) {
        if (trilha) {
            return "|cliente=-|servidor=-|coerencia=" + ORIGEM_TRILHA;
        }
        String peloCliente = doCliente == null ? null : situacaoDoClipe(doCliente.entrada());
        return "|cliente=" + (peloCliente == null ? "-" : peloCliente) + "|servidor=" + (doServidor == null ? "-" : doServidor) + "|coerencia="
                + coerenciaDoCliente(doCliente, doDono);
    }

    static String coerenciaDoCliente(Passo doCliente, boolean doDono) {
        if (doCliente == null) {
            return CLIENTE_AUSENTE;
        }
        if (situacaoDoClipe(doCliente.entrada()) == null) {
            return CLIENTE_FORA_DO_MAPA;
        }
        return doDono ? COERENTE : CLIENTE_NAO_E_DONO;
    }

    static Situacao situacaoDoEmpurrao(Passo doCliente, boolean doDono, String doServidor) {
        String ativo = doCliente == null ? null : doCliente.entrada();
        if (COERENTE.equals(coerenciaDoCliente(doCliente, doDono))) {
            return new Situacao(situacaoDoClipe(ativo), ativo, ORIGEM_CLIENTE);
        }
        return new Situacao(doServidor, ativo, doServidor == null ? ORIGEM_NENHUMA : ORIGEM_SERVIDOR);
    }

    static boolean clienteEDono(IsoZombie zumbi, Object atacante) {
        if (!GameServer.server || zumbi == null || !(atacante instanceof zombie.characters.IsoPlayer jogador)) {
            return false;
        }
        zombie.core.raknet.UdpConnection dono = zumbi.getOwner();
        return dono != null && dono == GameServer.getConnectionFromPlayer(jogador);
    }

    static Passo passoDoEmpurrao(IsoZombie zumbi) {
        String clipe = locomocao(zumbi, java.util.Set.of());
        if (!entradaValida(clipe)) {
            return null;
        }
        float fase = faseDoAndar(zumbi, clipe);
        return new Passo(clipe, fase >= 0.0f && fase < 1.0f ? fase : -1.0f);
    }
}
