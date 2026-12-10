--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE_MODULO = "SMBGORE" -- Modulo dos comandos de rede do SMB GORE.
local SMB_GORE_INTERVALO = 30 -- Tiques entre as conferencias lentas do cliente (zumbis novos e cadaveres recentes).
local SMB_GORE_ICONE = "media/textures/Item_SMBGORE_" -- Inicio do caminho do icone do item de cada parte cortada.
local SMB_GORE_Tiques = 0 -- Tiques desde a ultima conferencia lenta.
local SMB_GORE_AgarrarVanilla = nil -- Opcao vanilla de agarrar cadaver, guardada antes de ganhar o nome da parte.
local SMB_GORE_VIGIA_LARGURA = 420 -- Largura do aviso de efeito que nao aparece; o aviso do jogo cresce pelo texto.
local SMB_GORE_VIGIA_ALTURA = 170 -- Altura minima do aviso de efeito que nao aparece.
local SMB_GORE_VIGIA_TEXTOS = {corte = "UI_SMB_GORE_VigiaCorte", sangue = "UI_SMB_GORE_VigiaSangue"} -- Texto de cada efeito que outro mod deixou de desenhar.
local SMB_GORE_VIGIA_PZOPT = "pzopt" -- Origem reconhecida pelo nome de quem chama o desenho; ganha o texto com a opcao a desligar.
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
    if origem == SMB_GORE_VIGIA_PZOPT then
        chave = chave .. "Pzopt"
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
    local x = getCore():getScreenWidth() / 2 - SMB_GORE_VIGIA_LARGURA / 2
    local y = getCore():getScreenHeight() / 2 - SMB_GORE_VIGIA_ALTURA / 2
    local janela = ISModalDialog:new(x, y, SMB_GORE_VIGIA_LARGURA, SMB_GORE_VIGIA_ALTURA, getText(chave), false)
    janela:initialise()
    janela:addToUIManager()
    return true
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
