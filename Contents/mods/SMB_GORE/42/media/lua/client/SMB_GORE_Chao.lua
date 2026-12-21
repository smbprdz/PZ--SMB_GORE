--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "TimedActions/ISGrabCorpseAction"
require "TimedActions/ISGrabCorpseItem"
require "TimedActions/ISInventoryTransferUtil"

local SMB_GORE_CHAO_FASE = "beforeFloor" -- Fase do refresh do painel de saque em que o jogo deixa por item na aba Chao.
local SMB_GORE_CHAO_SEM_EFEITO = { "ContextMenu_Equip_Primary", "ContextMenu_Equip_Secondary", "ContextMenu_Equip_Two_Hands" } -- Opcoes do menu que um pedaco no chao nao cumpre.
local SMB_GORE_ChaoItens = {} -- Por jogador local, pedaco no chao -> item que o mostra na aba Chao (so os da ultima atualizacao).
local SMB_GORE_ChaoCorpos = {} -- Por jogador local, item da aba Chao -> pedaco que ele mostra.
local SMB_GORE_ChaoPegarVanilla = nil -- ISGrabCorpseItem.new vanilla; a troca repete os nomes character e item, que o MP le para mandar a acao.
local SMB_GORE_ChaoTransferirVanilla = nil -- ISInventoryTransferUtil.newInventoryTransferAction vanilla, guardada antes de desviar o pedaco.

function smbGoreChaoCorpoDoItem(item)
    if item == nil then
        return nil
    end
    for _, corpos in pairs(SMB_GORE_ChaoCorpos) do
        if corpos[item] ~= nil then
            return corpos[item]
        end
    end
    return nil
end

function smbGoreChaoEscondido(corpo)
    return type(smbGorePedacoEscondido) == "function" and smbGorePedacoEscondido(corpo) == true
end

function smbGoreChaoAlcanca(jogador, daqui, casa)
    if casa == nil or casa ~= daqui and daqui ~= nil and not daqui:canReachTo(casa) then
        return false
    end
    return not isClient() or SafeHouse.isSafehouseAllowLoot(casa, jogador)
end

function smbGoreChaoDaCasa(casa, chao, antes, itens, corpos)
    local objetos = casa:getStaticMovingObjects()
    for i = 0, objetos:size() - 1 do
        local corpo = objetos:get(i)
        local tipo = nil
        if instanceof(corpo, "IsoDeadBody") and corpo:getContainer() == nil and not corpo:isAnimal() and not smbGoreChaoEscondido(corpo) then
            tipo = smbGoreItemDaParte(corpo)
        end
        local item = tipo ~= nil and antes[corpo] or nil
        if tipo ~= nil and (item == nil or item:getFullType() ~= tipo) then
            item = instanceItem(tipo)
        end
        if item ~= nil then
            itens[corpo] = item
            corpos[item] = corpo
            chao:AddItem(item)
        end
    end
end

function smbGoreChaoListar(pagina, fase)
    if fase ~= SMB_GORE_CHAO_FASE or pagina == nil or pagina.onCharacter then
        return
    end
    local jogador = getSpecificPlayer(pagina.player)
    if jogador == nil then
        return
    end
    local antes = SMB_GORE_ChaoItens[pagina.player + 1] or {}
    local itens = {}
    local corpos = {}
    local chao = ISInventoryPage.GetFloorContainer(pagina.player)
    local daqui = jogador:getCurrentSquare()
    for dy = -1, 1 do
        for dx = -1, 1 do
            local casa = getCell():getGridSquare(jogador:getX() + dx, jogador:getY() + dy, jogador:getZ())
            if smbGoreChaoAlcanca(jogador, daqui, casa) then
                smbGoreChaoDaCasa(casa, chao, antes, itens, corpos)
            end
        end
    end
    SMB_GORE_ChaoItens[pagina.player + 1] = itens
    SMB_GORE_ChaoCorpos[pagina.player + 1] = corpos
end

function smbGoreChaoPegar(jogador, item, corpo)
    if jogador == nil or item:getWorldItem() ~= nil or corpo:getSquare() == nil or corpo:getStaticMovingObjectIndex() < 0 then
        return nil
    end
    return ISGrabCorpseAction:new(jogador, corpo)
end

function smbGoreChaoPegarCadaverItem(classe, character, item)
    local corpo = smbGoreChaoCorpoDoItem(item)
    if corpo == nil then
        return SMB_GORE_ChaoPegarVanilla(classe, character, item)
    end
    local acao = smbGoreChaoPegar(character, item, corpo)
    if acao == nil then
        acao = SMB_GORE_ChaoPegarVanilla(classe, character, item)
        acao.ignoreAction = true
    end
    return acao
end

function smbGoreChaoTransferir(character, item, srcContainer, destContainer, time)
    local corpo = smbGoreChaoCorpoDoItem(item)
    if corpo == nil then
        return SMB_GORE_ChaoTransferirVanilla(character, item, srcContainer, destContainer, time)
    end
    local acao = nil
    if destContainer ~= nil and destContainer:isInCharacterInventory(character) then
        acao = smbGoreChaoPegar(character, item, corpo)
    end
    if acao == nil then
        acao = SMB_GORE_ChaoTransferirVanilla(character, item, srcContainer, destContainer, time)
        acao.ignoreAction = true
    end
    return acao
end

function smbGoreChaoMenu(numero, menu, selecao)
    local item = nil
    local corpo = nil
    for _, esse in ipairs(ISInventoryPane.getActualItems(selecao)) do
        local dele = smbGoreChaoCorpoDoItem(esse)
        if dele == nil then
            return
        end
        if corpo == nil then
            item = esse
            corpo = dele
        end
    end
    if corpo == nil then
        return
    end
    for _, nome in ipairs(SMB_GORE_CHAO_SEM_EFEITO) do
        menu:removeOptionByName(getText(nome))
    end
    local opcao = menu:addOptionOnTop(getText("ContextMenu_Grab"), nil, ISWorldObjectContextMenu.onGrabCorpseItem, corpo, numero)
    opcao.iconTexture = item:getTex()
end

function smbGoreChaoEsquecer()
    SMB_GORE_ChaoItens = {}
    SMB_GORE_ChaoCorpos = {}
end

function smbGoreChaoRegistrar()
    if type(smbGoreItemDaParte) ~= "function" or ISGrabCorpseItem == nil or ISInventoryTransferUtil == nil then
        return
    end
    if SMB_GORE_ChaoPegarVanilla == nil and ISGrabCorpseItem.new ~= nil then
        SMB_GORE_ChaoPegarVanilla = ISGrabCorpseItem.new
        ISGrabCorpseItem.new = smbGoreChaoPegarCadaverItem
    end
    if SMB_GORE_ChaoTransferirVanilla == nil and ISInventoryTransferUtil.newInventoryTransferAction ~= nil then
        SMB_GORE_ChaoTransferirVanilla = ISInventoryTransferUtil.newInventoryTransferAction
        ISInventoryTransferUtil.newInventoryTransferAction = smbGoreChaoTransferir
    end
    Events.OnRefreshInventoryWindowContainers.Add(smbGoreChaoListar)
    Events.OnFillInventoryObjectContextMenu.Add(smbGoreChaoMenu)
end

smbGoreAoLigar(smbGoreChaoRegistrar)
Events.OnMainMenuEnter.Add(smbGoreChaoEsquecer)
