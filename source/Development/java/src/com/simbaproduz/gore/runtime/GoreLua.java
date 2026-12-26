package com.simbaproduz.gore.runtime;

import se.krka.kahlua.integration.annotations.LuaMethod;
import se.krka.kahlua.integration.expose.LuaJavaClassExposer;
import se.krka.kahlua.vm.KahluaTable;

public final class GoreLua {
    private static final GoreLua SUPERFICIE = new GoreLua();
    private static final Object TRAVA = new Object();
    private static LuaJavaClassExposer instalado;

    private GoreLua() {
    }

    static void instalar(Object exposer) {
        if (!(exposer instanceof LuaJavaClassExposer expositor)) {
            throw new IllegalArgumentException("SMB GORE Lua exposer type mismatch: "
                    + (exposer == null ? "null" : exposer.getClass().getName()));
        }
        synchronized (TRAVA) {
            if (instalado == expositor) {
                return;
            }
            expositor.exposeGlobalFunctions(SUPERFICIE);
            instalado = expositor;
        }
    }

    @LuaMethod(name = "smbGoreLigado", global = true)
    public boolean ligado() {
        return GoreChave.ligado();
    }

    @LuaMethod(name = "smbGoreConfigurar", global = true)
    public boolean configurar(boolean quedas, boolean desmembramento, boolean sangue, boolean reacao) {
        if (!GoreChave.ligado()) {
            return false;
        }
        GoreOpcoes.aplicar(quedas, desmembramento, sangue, reacao);
        GoreQuedas.registrarEspelhos();
        return true;
    }

    @LuaMethod(name = "smbGoreConfigurarMais", global = true)
    public boolean configurarMais(Object opcoes) {
        if (!GoreChave.ligado() || !(opcoes instanceof KahluaTable tabela)) {
            return false;
        }
        GoreOpcoes.aplicarSandbox(tabela);
        return true;
    }

    @LuaMethod(name = "smbGoreOpcoesDoJogador", global = true)
    public boolean opcoesDoJogador(Object opcoes) {
        if (!(opcoes instanceof KahluaTable tabela)) {
            return false;
        }
        GoreOpcoes.aplicarJogador(tabela);
        return true;
    }

    @LuaMethod(name = "smbGoreTetoDePedacos", global = true)
    public boolean tetoDePedacos(Object teto) {
        if (!GoreChave.ligado() || !(teto instanceof Number numero)) {
            return false;
        }
        GoreCorte.tetoDePedacos(numero.intValue());
        return true;
    }

    @LuaMethod(name = "smbGoreCansacoNoCadaver", global = true)
    public boolean cansacoNoCadaver(Object vezes) {
        if (!GoreChave.ligado() || !(vezes instanceof Number numero)) {
            return false;
        }
        GoreCansaco.vezes(numero.floatValue());
        return true;
    }

    @LuaMethod(name = "smbGoreConsertoDoViewpoint", global = true)
    public boolean consertoDoViewpoint(boolean ligar) {
        return GoreConserto3D.chave(ligar);
    }

    @LuaMethod(name = "smbGoreCamada3D", global = true)
    public boolean camada3D(boolean ligar) {
        return GoreCamada3D.chave(ligar);
    }

    @LuaMethod(name = "smbGoreDoServidor", global = true)
    public boolean doServidor(String comando, Object args) {
        return GoreChave.ligado() && GoreRede.doServidor(comando, args);
    }

    @LuaMethod(name = "smbGoreDoCliente", global = true)
    public boolean doCliente(Object jogador, String comando, Object args) {
        return GoreChave.ligado() && GoreRede.doCliente(jogador, comando, args);
    }

    @LuaMethod(name = "smbGoreQuadro", global = true)
    public boolean quadro() {
        if (!GoreChave.ligado() || !GoreRede.apresentacao()) {
            return false;
        }
        GoreSangue.tique();
        GoreManchas.quadro();
        GorePegada.quadro();
        GorePegadaMedida.quadro();
        GoreCorte.tique();
        GoreMetadeBaixo.quadro();
        GoreTextura.tique();
        GoreEmpurrao.tique();
        GoreAtropelo.quadro();
        GoreDerruba.quadro();
        if (zombie.iso.IsoWorld.instance != null && zombie.iso.IsoWorld.instance.getCell() != null) {
            if (GoreRede.solo()) {
                GoreLancamento.amostrarCorpos(zombie.iso.IsoWorld.instance.getCell().getZombieList());
                GoreTrilha.tique();
                GorePocaViva.tique();
                GoreCarrega.tique();
                GoreSemSaque.tique();
            }
        }
        GoreTrajeto.tique();
        GoreTroca.tique();
        GoreVisual.aquecer();
        GoreVisual.tique();
        GoreQueda.amostrar();
        GoreQuedaLimite.quadro();
        GoreDesenho.tique();
        GoreChegada.quadro();
        GoreApoiado.quadro();
        GoreObjetos.quadro();
        GoreEtapa2.quadro();
        return true;
    }

    @LuaMethod(name = "smbGoreQuadroServidor", global = true)
    public boolean quadroServidor() {
        if (!GoreChave.ligado() || !zombie.network.GameServer.server) {
            return false;
        }
        if (zombie.iso.IsoWorld.instance != null && zombie.iso.IsoWorld.instance.getCell() != null) {
            GoreLancamento.amostrarCorpos(zombie.iso.IsoWorld.instance.getCell().getZombieList());
            GoreTrilha.tique();
            GorePegada.tique();
            GorePocaViva.tique();
            GoreCarrega.tique();
            GoreManchas.pintarProntas();
            GoreChuva.tique();
            GoreSemSaque.tique();
        }
        GoreTrajeto.tique();
        GoreApoiado.quadroServidor();
        GoreObjetos.quadroServidor();
        GoreEtapa2.quadroServidor();
        return true;
    }

    @LuaMethod(name = "smbGoreTique", global = true)
    public boolean tique() {
        if (!GoreChave.ligado()) {
            return false;
        }
        GoreVivo.tiqueCliente();
        GoreOpcoes.conferirCortes();
        GorePegada.tique();
        GoreCadaver.tique();
        GoreVigia.tique();
        if (zombie.iso.IsoWorld.instance != null && zombie.iso.IsoWorld.instance.getCell() != null) {
            GoreVisual.preaquecerZumbis(zombie.iso.IsoWorld.instance.getCell().getZombieList());
            GoreChuva.tique();
        }
        return true;
    }

    @LuaMethod(name = "smbGoreObjetosPousar", global = true)
    public boolean objetosPousar(Object quadrado, Object x, Object y, Object tipo, Object espessura, Object trilha) {
        return GoreChave.ligado() && GoreObjetos.pousouDaSonda(quadrado, x, y, tipo, espessura, trilha);
    }

    @LuaMethod(name = "smbGoreObjetosDiagnostico", global = true)
    public String objetosDiagnostico(Object objeto) {
        return GoreObjetos.diagnostico(objeto);
    }

    @LuaMethod(name = "smbGoreObjetosDoObjeto", global = true)
    public String objetosDoObjeto(Object objeto) {
        return GoreObjetos.daSonda(objeto);
    }

    @LuaMethod(name = "smbGoreGotas", global = true)
    public boolean gotas() {
        if (!GoreChave.ligado() || !GoreRede.apresentacao()) {
            return false;
        }
        GoreGotas.desenhar();
        return true;
    }

    @LuaMethod(name = "smbGoreGolpeNoCadaver", global = true)
    public boolean golpeNoCadaver(Object dono, Object arma) {
        return GoreChave.ligado() && GoreCorteCadaver.golpe(dono, arma);
    }

    @LuaMethod(name = "smbGoreTiqueServidor", global = true)
    public boolean tiqueServidor() {
        if (!GoreChave.ligado() || !GoreRede.autoridade()) {
            return false;
        }
        GoreCorte.tiqueServidor();
        GoreVivo.tiqueServidor();
        GoreChapeu.tiqueServidor();
        GoreDerruba.aquecer();
        if (zombie.network.GameServer.server) {
            GoreAtropelo.quadro();
            GoreDerruba.quadro();
            GoreChegada.tiqueServidor();
        }
        return true;
    }

    @LuaMethod(name = "smbGoreMorte", global = true)
    public boolean morte(Object zumbi) {
        if (!GoreChave.ligado() || !GoreRede.autoridade()) {
            return false;
        }
        GoreManchas.morte(zumbi);
        GoreVivo.esquecer(zumbi);
        return true;
    }

    @LuaMethod(name = "smbGoreItemDaParte", global = true)
    public String itemDaParte(Object corpo) {
        return GoreChave.ligado() ? GoreParte.tipoDaParte(corpo) : null;
    }

    @LuaMethod(name = "smbGorePedacoEscondido", global = true)
    public boolean pedacoEscondido(Object corpo) {
        return GoreChave.ligado() && GoreCorteVisivel.pedacoEscondido(corpo);
    }

    @LuaMethod(name = "smbGoreAvisoDaCamada3D", global = true)
    public String avisoDaCamada3D() {
        return GoreCamada3D.paraOAviso();
    }

    @LuaMethod(name = "smbGoreProximaJanela", global = true)
    public String proximaJanela() {
        return GoreRegistro.proximaJanela();
    }

    @LuaMethod(name = "smbGoreAvisoDoDesenho", global = true)
    public String avisoDoDesenho(Object detalhe) {
        return Boolean.TRUE.equals(detalhe) ? GoreVigia.contagem() : GoreVigia.paraOAviso();
    }

    @LuaMethod(name = "smbGoreContagem", global = true)
    public String contagem() {
        return GoreDiagnostico.contagem();
    }

    @LuaMethod(name = "smbGoreRegistro", global = true)
    public String registro(Object pedido) {
        if (!GoreChave.ligado()) {
            return "";
        }
        boolean ligar = pedido instanceof Boolean b ? b : pedido instanceof KahluaTable t && !Boolean.FALSE.equals(t.rawget("ligar"));
        if (ligar && pedido instanceof KahluaTable t && t.rawget(GoreDerruba.CAMPO_DA_TELA) instanceof Number ms) {
            GoreDerruba.abrirTela(ms.doubleValue(), System.currentTimeMillis());
        }
        return GoreRegistro.esvaziar(ligar);
    }

    @LuaMethod(name = "smbGoreMedirTempo", global = true)
    public String medirTempo(boolean ligar) {
        return medirTempoAgora(ligar);
    }

    @LuaMethod(name = "smbGoreMedirRede", global = true)
    public String medirRede(boolean ligar) {
        return medirRedeAgora(ligar);
    }

    @LuaMethod(name = "smbGoreMedirPegada", global = true)
    public String medirPegada(Object modo) {
        if (modo instanceof Boolean ligar) {
            return GorePegadaMedida.ligar(ligar);
        }
        String daEtapa2 = GoreEtapa2.chave(modo);
        if (daEtapa2 != null) {
            return daEtapa2;
        }
        if (modo instanceof String idadePedida && idadePedida.startsWith("idade_de_teste_")) {
            try {
                GoreCorChao.idadeDeTeste(Float.parseFloat(idadePedida.substring("idade_de_teste_".length())));
            } catch (NumberFormatException erro) {
                return "idade_de_teste=invalida";
            }
            return "idade_de_teste=" + GoreCorChao.idadeDeTeste();
        }
        if ("zumbi_com_pegada".equals(modo) || "zumbi_sem_pegada".equals(modo)) {
            GorePegada.pegadaDeZumbiNoJogo("zumbi_com_pegada".equals(modo));
            return "zumbi_com_pegada=" + GorePegada.pegadaDeZumbiNoJogo();
        }
        if ("chao_do_jogo".equals(modo) || "chao_da_arte".equals(modo)) {
            GoreSangueArte.estiloDoJogo("chao_do_jogo".equals(modo));
            return "chao_do_jogo=" + GoreSangueArte.chaoDoJogo();
        }
        return "zumbi_sempre_calcado".equals(modo) ? GorePegada.zumbiDescalco(false) : "zumbi_pela_roupa".equals(modo) ? GorePegada.zumbiDescalco(true) : "modo_desconhecido";
    }

    @LuaMethod(name = "smbGoreMedidaPegada", global = true)
    public String medidaPegada() {
        return GorePegadaMedida.esvaziar();
    }

    @LuaMethod(name = "smbGoreCorDaClasse", global = true)
    public String corDaClasse(Object ligar) {
        return GoreCorteLivre.corDaClasse(Boolean.TRUE.equals(ligar));
    }

    @LuaMethod(name = "smbGorePedacoLimpo", global = true)
    public String pedacoLimpo(Object nome, Object limpar) {
        if (!(nome instanceof String chave)) {
            return GorePedacoLimpo.estado();
        }
        return "padrao".equals(chave) ? GorePedacoLimpo.padrao() : GorePedacoLimpo.chave(chave, Boolean.TRUE.equals(limpar));
    }

    @LuaMethod(name = "smbGoreProximoCorteDoCadaver", global = true)
    public String proximoCorteDoCadaver(Object nome) {
        return nome instanceof String corte ? GoreCorteCadaver.fixarProximo(corte) : GoreCorteCadaver.estadoDoFixo();
    }

    @LuaMethod(name = "smbGoreTocosDesenhados", global = true)
    public String tocosDesenhados(Object alvo) {
        if (alvo instanceof String chave) {
            return GoreTocosDesenhados.ligar("ligar".equals(chave));
        }
        return alvo == null ? GoreTocosDesenhados.estado() : GoreTocosDesenhados.ler(alvo);
    }

    @LuaMethod(name = "smbGoreMedirPose", global = true)
    public String medirPose(boolean ligar) {
        return GoreMedirPose.ligar(ligar);
    }

    @LuaMethod(name = "smbGoreMedidaPose", global = true)
    public String medidaPose() {
        return GoreMedirPose.esvaziar();
    }

    static String medirTempoAgora(boolean ligar) {
        if (ligar && !GoreTempo.medir) {
            GoreTempo.zerar();
        }
        boolean estava = GoreTempo.medir;
        GoreTempo.medir = ligar;
        if (estava && !ligar) {
            GoreTempo.anotarResumo();
        }
        return ligar ? "ligado" : "desligado";
    }

    static String medirRedeAgora(boolean ligar) {
        GoreRede.medirBytes = ligar;
        return ligar ? "ligado" : "desligado";
    }
}
