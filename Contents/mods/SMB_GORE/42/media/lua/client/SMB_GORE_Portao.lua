--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE_PORTAO_MOD = "SMB_GORE" -- Mod do produto: os avisos so aparecem quando ele esta ativo.
local SMB_GORE_PORTAO_DADOS_DO_SERVIDOR = "SMB_GOREServerJava" -- ModData global que o servidor preenche dizendo se a parte Java dele rodou.
local SMB_GORE_PORTAO_LARGURA = 450 -- Largura da janela de aviso, a do aviso vanilla do save (MainScreen.displayCheckSavefileModal).
local SMB_GORE_PORTAO_ALTURA = 120 -- Altura inicial da janela de aviso, a do mesmo aviso vanilla; a janela cresce pelo texto e fica no meio.
local SMB_GORE_PORTAO_ATRASO_FALA_MS = 3000 -- Espera para a fala nao sair atras da tela de carregamento.
local SMB_GORE_PORTAO_CONFERIR_MS = 2000 -- Intervalo entre perguntas ao Java se os @Patch estao agindo.
local SMB_GORE_PORTAO_AVISO_MOSTRADO = false -- A janela da parte Java parada aparece uma vez por ciclo do Lua.
local SMB_GORE_PORTAO_FALA_DITA = false -- A fala da parte Java parada sai uma vez por ciclo do Lua.
local SMB_GORE_PORTAO_FALA_EM = nil -- Hora em que a fala vence, depois de o mundo rodar de verdade.
local SMB_GORE_PORTAO_HOSPEDAR_MOSTRADO = false -- O aviso do botao Hospedar aparece uma vez por ciclo do Lua.
local SMB_GORE_PORTAO_HOSPEDAR_PENDENTE = false -- O servidor sem a parte Java: o aviso espera o jogador no mundo.
local SMB_GORE_PORTAO_CONFERIR_EM = nil -- Proxima pergunta ao Java sobre os @Patch.
local SMB_GORE_PORTAO_CONFERIDO = false -- A conferencia termina quando o Java responde que agem ou que pararam.

local function smbGorePortaoContem(lista, id)
    return lista:contains(id)
end

local function smbGorePortaoModAtivo()
    if type(getActivatedMods) ~= "function" then
        return false
    end
    local leu, lista = pcall(getActivatedMods)
    if not leu or lista == nil then
        return false
    end
    local chamou, contem = pcall(smbGorePortaoContem, lista, SMB_GORE_PORTAO_MOD)
    return chamou and contem == true
end

local function smbGorePortaoProblema()
    if type(smbGoreJavaEstado) ~= "function" then
        return getText("UI_SMB_GORE_JavaOff_Missing")
    end
    local aceito, bruto = pcall(smbGoreJavaEstado)
    if not aceito then
        return getText("UI_SMB_GORE_JavaOff_Missing")
    end
    bruto = tostring(bruto)
    if bruto:match('"status"%s*:%s*"([^"]+)"') ~= "ready" then
        return getText("UI_SMB_GORE_JavaOff_Stopped", tostring(bruto:match('"reason"%s*:%s*"([^"]*)"')))
    end
    return nil
end

local function smbGorePortaoJanela(texto)
    local largura = math.min(SMB_GORE_PORTAO_LARGURA, getCore():getScreenWidth() - 40)
    local altura = SMB_GORE_PORTAO_ALTURA
    local janela = ISModalRichText:new(
        getCore():getScreenWidth() / 2 - largura / 2,
        getCore():getScreenHeight() / 2 - altura / 2,
        largura, altura, texto, false, nil, nil, nil, nil)
    janela:initialise()
    janela:addToUIManager()
    janela:setAlwaysOnTop(true)
end

local function smbGorePortaoAvisoParado()
    if SMB_GORE_PORTAO_AVISO_MOSTRADO or ISModalRichText == nil or not smbGorePortaoModAtivo() then
        return false
    end
    local problema = smbGorePortaoProblema()
    if problema == nil then
        return false
    end
    SMB_GORE_PORTAO_AVISO_MOSTRADO = true
    smbGorePortaoJanela(" <SIZE:medium> SMB GORE <LINE> <SIZE:small> <LINE> " .. getText("UI_SMB_GORE_JavaOff_Title")
        .. " <LINE> <LINE> " .. problema)
    print("[SMB GORE] aviso da parte Java parada na tela: " .. problema)
    return true
end

local function smbGorePortaoJogoDoHospedar()
    return type(isClient) == "function" and isClient() and type(isCoopHost) == "function" and isCoopHost()
end

local function smbGorePortaoAvisoHospedar()
    if SMB_GORE_PORTAO_HOSPEDAR_MOSTRADO or ISModalRichText == nil then
        return false
    end
    SMB_GORE_PORTAO_HOSPEDAR_MOSTRADO = true
    smbGorePortaoJanela(" <SIZE:medium> SMB GORE <LINE> <SIZE:small> <LINE> " .. getText("UI_SMB_GORE_HostNotSupported"))
    print("[SMB GORE] aviso do botao Hospedar na tela: o servidor nao tem a parte Java do SMB GORE")
    return true
end

local function smbGorePortaoDadosDoServidor(chave, dados)
    if chave ~= SMB_GORE_PORTAO_DADOS_DO_SERVIDOR or not smbGorePortaoJogoDoHospedar() then
        return
    end
    if type(dados) == "table" and dados.ready == true then
        return
    end
    print("[SMB GORE] o servidor deste jogo nao tem a parte Java do SMB GORE")
    SMB_GORE_PORTAO_HOSPEDAR_PENDENTE = true
end

local function smbGorePortaoConferir()
    if SMB_GORE_PORTAO_CONFERIDO or type(smbGoreJavaConferir) ~= "function" then
        return
    end
    local agora = getTimestampMs()
    if SMB_GORE_PORTAO_CONFERIR_EM ~= nil and agora < SMB_GORE_PORTAO_CONFERIR_EM then
        return
    end
    SMB_GORE_PORTAO_CONFERIR_EM = agora + SMB_GORE_PORTAO_CONFERIR_MS
    local aceito, resultado = pcall(smbGoreJavaConferir)
    resultado = tostring(resultado)
    if aceito and resultado == "esperando" then
        return
    end
    SMB_GORE_PORTAO_CONFERIDO = true
    if aceito and resultado == "ok" then
        print("[SMB GORE] os @Patch do ZombieBuddy estao agindo")
        return
    end
    if not resultado:find("encaixe_sem_efeito", 1, true) then
        return
    end
    print("[SMB GORE] os @Patch do ZombieBuddy pararam: " .. resultado)
    local mostrou, detalhe = pcall(smbGorePortaoAvisoParado)
    if not mostrou then
        print("[SMB GORE] falha no aviso da parte Java parada: " .. tostring(detalhe))
    end
end

local function smbGorePortaoNoJogador(jogador)
    if SMB_GORE_PORTAO_FALA_EM == nil or type(getTimestampMs) ~= "function" or getTimestampMs() < SMB_GORE_PORTAO_FALA_EM then
        return
    end
    smbGorePortaoConferir()
    if not SMB_GORE_PORTAO_FALA_DITA then
        SMB_GORE_PORTAO_FALA_DITA = true
        local problema = smbGorePortaoProblema()
        if problema ~= nil and smbGorePortaoModAtivo() and jogador ~= nil and jogador.Say ~= nil then
            jogador:Say(getText("UI_SMB_GORE_JavaOff_Say"))
            print("[SMB GORE] fala da parte Java parada no mundo: " .. problema)
        end
    end
    if SMB_GORE_PORTAO_HOSPEDAR_PENDENTE then
        SMB_GORE_PORTAO_HOSPEDAR_PENDENTE = false
        local mostrou, detalhe = pcall(smbGorePortaoAvisoHospedar)
        if not mostrou then
            print("[SMB GORE] falha no aviso do botao Hospedar: " .. tostring(detalhe))
        end
    end
end

local function smbGorePortaoNoMenu()
    local mostrou, detalhe = pcall(smbGorePortaoAvisoParado)
    if not mostrou then
        print("[SMB GORE] falha no aviso da parte Java parada: " .. tostring(detalhe))
    end
end

local function smbGorePortaoNoJogo()
    if not SMB_GORE_PORTAO_FALA_DITA and type(getTimestampMs) == "function" then
        SMB_GORE_PORTAO_FALA_EM = getTimestampMs() + SMB_GORE_PORTAO_ATRASO_FALA_MS
    end
    if smbGorePortaoJogoDoHospedar() and type(ModData) == "table" and type(ModData.request) == "function" then
        ModData.request(SMB_GORE_PORTAO_DADOS_DO_SERVIDOR)
    end
end

Events.OnGameStart.Add(smbGorePortaoNoJogo)
if Events.OnMainMenuEnter ~= nil then
    Events.OnMainMenuEnter.Add(smbGorePortaoNoMenu)
end
if Events.OnPlayerUpdate ~= nil then
    Events.OnPlayerUpdate.Add(smbGorePortaoNoJogador)
end
if Events.OnReceiveGlobalModData ~= nil then
    Events.OnReceiveGlobalModData.Add(smbGorePortaoDadosDoServidor)
end
