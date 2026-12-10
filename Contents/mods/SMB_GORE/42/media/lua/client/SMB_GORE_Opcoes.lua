--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE_OPCOES_ID = "SMB_GORE" -- Id da pagina do GORE nas opcoes de mods do jogador.
local SMB_GORE_Opcoes = nil -- Pagina de opcoes do jogador, criada quando o script carrega.
local SMB_GORE_Carregadas = false -- Se os valores salvos do jogador ja foram lidos do arquivo de opcoes.
local SMB_GORE_OPCAO_FISICA = "usePhysicsHitReaction" -- Opcao do jogo que liga a fisica de reacao, mantida desligada pelo GORE no solo.
local SMB_GORE_CINZA = 0.5 -- Tom do texto de opcao desabilitada no jogo (ISTickBox:getTextColor).

function smbGoreOpcoesValor(id, padrao)
    if SMB_GORE_Opcoes == nil then
        return padrao
    end
    local opcao = SMB_GORE_Opcoes:getOption(id)
    if opcao == nil then
        return padrao
    end
    local valor = opcao:getValue()
    if valor == nil then
        return padrao
    end
    return valor
end

function smbGoreOpcoesAplicar()
    if type(smbGoreOpcoesDoJogador) ~= "function" or SMB_GORE_Opcoes == nil then
        return false
    end
    return smbGoreOpcoesDoJogador({
        SangueQueVejo = tonumber(smbGoreOpcoesValor("SangueQueVejo", 100)) or 100,
        Jorro = smbGoreOpcoesValor("Jorro", true) == true,
        PedacinhosNoChao = tonumber(smbGoreOpcoesValor("PedacinhosNoChao", 25)) or 25,
        ReacaoQueVejo = tonumber(smbGoreOpcoesValor("ReacaoQueVejo", 100)) or 100,
        SombraDosPedacos = smbGoreOpcoesValor("SombraDosPedacos", true) == true,
        VolumeDoBaque = tonumber(smbGoreOpcoesValor("VolumeDoBaque", 100)) or 100
    })
end

function smbGoreOpcoesDaTela(pagina)
    return smbGoreOpcoesAplicar()
end

function smbGoreOpcoesCarregarEAplicar()
    if not SMB_GORE_Carregadas then
        SMB_GORE_Carregadas = true
        pcall(PZAPI.ModOptions.load, PZAPI.ModOptions)
    end
    return smbGoreOpcoesAplicar()
end

function smbGoreOpcoesCriar()
    if type(PZAPI) ~= "table" or type(PZAPI.ModOptions) ~= "table" then
        return false
    end
    local opcoes = PZAPI.ModOptions:create(SMB_GORE_OPCOES_ID, "UI_SMB_GORE_Opcoes")
    opcoes:addDescription("UI_SMB_GORE_Descricao")
    opcoes:addTitle("UI_SMB_GORE_Titulo_Sangue")
    opcoes:addSlider("SangueQueVejo", "UI_SMB_GORE_SangueQueVejo", 0, 200, 10, 100, "UI_SMB_GORE_SangueQueVejo_tooltip")
    opcoes:addTickBox("Jorro", "UI_SMB_GORE_Jorro", true, "UI_SMB_GORE_Jorro_tooltip")
    opcoes:addSlider("PedacinhosNoChao", "UI_SMB_GORE_PedacinhosNoChao", 5, 60, 5, 25, "UI_SMB_GORE_PedacinhosNoChao_tooltip")
    opcoes:addTitle("UI_SMB_GORE_Titulo_Corpo")
    opcoes:addSlider("ReacaoQueVejo", "UI_SMB_GORE_ReacaoQueVejo", 0, 150, 10, 100, "UI_SMB_GORE_ReacaoQueVejo_tooltip")
    opcoes:addTickBox("SombraDosPedacos", "UI_SMB_GORE_SombraDosPedacos", true, "UI_SMB_GORE_SombraDosPedacos_tooltip")
    opcoes:addTitle("UI_SMB_GORE_Titulo_Som")
    opcoes:addSlider("VolumeDoBaque", "UI_SMB_GORE_VolumeDoBaque", 0, 100, 10, 100, "UI_SMB_GORE_VolumeDoBaque_tooltip")
    opcoes.apply = smbGoreOpcoesDaTela
    SMB_GORE_Opcoes = opcoes
    return true
end

function smbGoreFisicaDesligada()
    return type(smbGoreLigado) == "function" and smbGoreLigado() == true and not isClient() and not isServer()
end

function smbGoreFisicaRotulo(caixa)
    local pai = caixa.parent
    if pai == nil or pai.childrenInOrder == nil then
        return nil
    end
    local nome = getText("UI_optionscreen_RagdollUsePhysicsHitReaction")
    for _, filho in ipairs(pai.childrenInOrder) do
        if filho.Type == "ISLabel" and filho.name == nome then
            return filho
        end
    end
    return nil
end

function smbGoreFisicaNaTela(opcao)
    local caixa = opcao.control
    local rotulo = smbGoreFisicaRotulo(caixa)
    if smbGoreFisicaDesligada() then
        caixa:setSelected(1, false)
        caixa:disableOption("", true)
        caixa.tooltip = getText("UI_SMB_GORE_FisicaDoJogo_tooltip")
        if rotulo ~= nil then
            rotulo:setColor(SMB_GORE_CINZA, SMB_GORE_CINZA, SMB_GORE_CINZA)
        end
        return
    end
    caixa:disableOption("", false)
    caixa.tooltip = opcao.smbGoreVanilla.tooltip
    if rotulo ~= nil then
        rotulo:setColor(1, 1, 1)
    end
    opcao.smbGoreVanilla.toUI(opcao)
end

function smbGoreFisicaAplicar(opcao)
    if smbGoreFisicaDesligada() then
        return
    end
    opcao.smbGoreVanilla.apply(opcao)
end

function smbGoreFisicaPrender(telaDeOpcoes)
    if telaDeOpcoes == nil or telaDeOpcoes.gameOptions == nil then
        return false
    end
    local opcao = telaDeOpcoes.gameOptions:get(SMB_GORE_OPCAO_FISICA)
    if opcao == nil or opcao.control == nil or opcao.smbGoreVanilla ~= nil then
        return false
    end
    opcao.smbGoreVanilla = {toUI = opcao.toUI, apply = opcao.apply, tooltip = opcao.control.tooltip}
    opcao.toUI = smbGoreFisicaNaTela
    opcao.apply = smbGoreFisicaAplicar
    return true
end

function smbGoreFisicaCriarTela(self)
    MainOptions.smbGoreCriarVanilla(self)
    smbGoreFisicaPrender(self)
end

function smbGoreFisicaEmbrulhar()
    if type(MainOptions) ~= "table" or type(MainOptions.create) ~= "function" then
        return false
    end
    if MainOptions.smbGoreCriarVanilla == nil then
        MainOptions.smbGoreCriarVanilla = MainOptions.create
    end
    MainOptions.create = smbGoreFisicaCriarTela
    if MainScreen ~= nil and MainScreen.instance ~= nil then
        smbGoreFisicaPrender(MainScreen.instance.mainOptions)
    end
    return true
end

smbGoreOpcoesCriar()
smbGoreAoLigar(smbGoreOpcoesCarregarEAplicar)
smbGoreFisicaEmbrulhar()
