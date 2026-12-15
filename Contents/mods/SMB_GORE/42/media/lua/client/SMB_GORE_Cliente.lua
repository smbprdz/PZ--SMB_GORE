--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE_MODULO = "SMBGORE" -- Modulo dos comandos de rede do SMB GORE.
local SMB_GORE_INTERVALO = 30 -- Tiques entre as conferencias lentas do cliente (zumbis novos e cadaveres recentes).
local SMB_GORE_ICONE = "media/textures/Item_SMBGORE_" -- Inicio do caminho do icone do item de cada parte cortada.
local SMB_GORE_Tiques = 0 -- Tiques desde a ultima conferencia lenta.
local SMB_GORE_AgarrarVanilla = nil -- Opcao vanilla de agarrar cadaver, guardada antes de ganhar o nome da parte.
local SMB_GORE_VIGIA_LARGURA = 450 -- Largura do aviso, a do aviso vanilla do save (MainScreen.displayCheckSavefileModal); o texto quebra em linhas.
local SMB_GORE_VIGIA_ALTURA = 120 -- Altura inicial do aviso, a do mesmo aviso vanilla; a janela cresce pelo texto e fica no meio da tela.
local SMB_GORE_VIGIA_TEXTOS = {corte = "UI_SMB_GORE_VigiaCorte", sangue = "UI_SMB_GORE_VigiaSangue"} -- Texto de cada efeito que outro mod deixou de desenhar.
local SMB_GORE_VIGIA_PZOPT = "pzopt" -- Origem reconhecida pelo nome de quem chama o desenho; ganha o texto com a opcao a desligar.
local SMB_GORE_VIGIA_VIEWPOINT = "viewpoint" -- Origem do corte desenhado pela camera 3D do Viewpoint sem o SMB GORE 3D; ganha o texto que pede a camada.
local SMB_GORE_VIGIA_CAMADA = "camada" -- Origem do corte no 3D com a camada desligada; a janela da propria camada ja explicou, o vigia fica calado.
local SMB_GORE_VigiaAvisado = false -- Se o aviso de efeito que nao aparece ja saiu nesta sessao.

function smbGoreClienteDoServidor(modulo, comando, args)
    if modulo ~= SMB_GORE_MODULO or args == nil then
        return
    end
    smbGoreDoServidor(comando, args)
end

function smbGoreClienteGolpeNoCadaver(dono, arma)
    if dono ~= nil and arma ~= nil then
        smbGoreGolpeNoCadaver(dono, arma)
    end
end

function smbGoreClienteQuadro()
    smbGoreQuadro()
    SMB_GORE_Tiques = SMB_GORE_Tiques + 1
    if SMB_GORE_Tiques < SMB_GORE_INTERVALO then
        return
    end
    SMB_GORE_Tiques = 0
    smbGoreTique()
    smbGoreClienteVigia()
    smbGoreClienteFalhas()
end

function smbGoreClienteFalhas()
    if type(smbGoreProximaJanela) ~= "function" then
        return false
    end
    local ok, chave = pcall(smbGoreProximaJanela)
    if not ok or type(chave) ~= "string" or chave == "" then
        return false
    end
    smbGoreClienteJanelaDeFalha(chave)
    return true
end

function smbGoreClienteJanelaDeFalha(chave)
    print("SMB_GORE janela=" .. chave)
    return smbGoreClienteJanelaDoAviso(getText(chave))
end

function smbGoreClienteAvisoDaVigia()
    if SMB_GORE_VigiaAvisado or type(smbGoreAvisoDoDesenho) ~= "function" then
        return nil, nil
    end
    local ok, aviso = pcall(smbGoreAvisoDoDesenho, false)
    if not ok or type(aviso) ~= "string" or aviso == "" then
        return nil, nil
    end
    local efeito, origem = string.match(aviso, "^([^|]*)|(.*)$")
    local chave = SMB_GORE_VIGIA_TEXTOS[efeito or aviso]
    if chave == nil then
        return nil, aviso
    end
    if origem == SMB_GORE_VIGIA_CAMADA then
        return nil, aviso
    end
    if origem == SMB_GORE_VIGIA_PZOPT then
        chave = chave .. "Pzopt"
    elseif origem == SMB_GORE_VIGIA_VIEWPOINT and efeito == "corte" then
        chave = chave .. "Viewpoint"
    end
    return chave, aviso
end

function smbGoreClienteVigia()
    local chave, aviso = smbGoreClienteAvisoDaVigia()
    if chave == nil then
        return false
    end
    SMB_GORE_VigiaAvisado = true
    print("SMB_GORE aviso=" .. chave .. " vigia=" .. tostring(aviso))
    smbGoreClienteJanelaDoAviso(getText(chave))
    return true
end

function smbGoreClienteJanelaDoAviso(texto)
    local largura = math.min(SMB_GORE_VIGIA_LARGURA, getCore():getScreenWidth() - 40)
    local janela = ISModalRichText:new(getCore():getScreenWidth() / 2 - largura / 2, getCore():getScreenHeight() / 2 - SMB_GORE_VIGIA_ALTURA / 2,
        largura, SMB_GORE_VIGIA_ALTURA, texto, false)
    janela:initialise()
    janela:addToUIManager()
    janela:setAlwaysOnTop(true)
    return janela
end

function smbGoreClienteGotas()
    smbGoreGotas()
end

function smbGoreClienteAgarrar(player, worldobjects, subMenuGrab, corpse)
    local antes = subMenuGrab.numOptions
    local resposta = SMB_GORE_AgarrarVanilla(player, worldobjects, subMenuGrab, corpse)
    local item = corpse ~= nil and smbGoreItemDaParte(corpse) or nil
    if item ~= nil and subMenuGrab.numOptions > antes then
        local opcao = subMenuGrab.options[subMenuGrab.numOptions - 1]
        opcao.name = getItemNameFromFullType(item)
        opcao.iconTexture = getTexture(SMB_GORE_ICONE .. string.gsub(item, "^SMB_GORE%.", "") .. ".png")
        subMenuGrab:setWidth(subMenuGrab:calcWidth())
    end
    return resposta
end

function smbGoreClienteFiltrarAgarrar()
    if ISWorldObjectContextMenu == nil or ISWorldObjectContextMenu.addGrabCorpseSubmenuOption == nil then
        return
    end
    if SMB_GORE_AgarrarVanilla == nil then
        SMB_GORE_AgarrarVanilla = ISWorldObjectContextMenu.addGrabCorpseSubmenuOption
        ISWorldObjectContextMenu.addGrabCorpseSubmenuOption = smbGoreClienteAgarrar
    end
end

function smbGoreClienteRegistrar()
    Events.OnServerCommand.Add(smbGoreClienteDoServidor)
    Events.OnWeaponSwingHitPoint.Add(smbGoreClienteGolpeNoCadaver)
    Events.OnTick.Add(smbGoreClienteQuadro)
    Events.OnPreUIDraw.Add(smbGoreClienteGotas)
    smbGoreClienteFiltrarAgarrar()
end

function smbGoreClienteComecar()
    smbGoreLigar("cliente")
end

function smbGoreClienteSair()
    smbGoreDesligar("cliente_saiu")
end

smbGoreAoLigar(smbGoreClienteRegistrar)
Events.OnGameStart.Add(smbGoreClienteComecar)
Events.OnMainMenuEnter.Add(smbGoreClienteSair)
Events.OnDisconnect.Add(smbGoreClienteSair)
