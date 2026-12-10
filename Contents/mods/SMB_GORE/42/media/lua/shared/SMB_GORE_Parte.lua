--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "TimedActions/ISGrabCorpseAction"

local SMB_GORE_PARTE_ITEM = "SMB_GORE.Parte" -- Inicio do tipo dos itens das partes cortadas (cabeca, braco, perna...).
local SMB_GORE_ParteVanilla = nil -- Conclusao vanilla de pegar cadaver, guardada antes de aceitar as partes.

function smbGoreParteConcluir(acao)
    local item = acao.corpse
    if acao.corpseBody == nil or item == nil or string.sub(item:getFullType(), 1, #SMB_GORE_PARTE_ITEM) ~= SMB_GORE_PARTE_ITEM then
        return SMB_GORE_ParteVanilla(acao)
    end
    local mochila = acao.character:getInventory()
    mochila:AddItem(item)
    sendAddItemToContainer(mochila, item)
    acao.corpseBody:getSquare():removeCorpse(acao.corpseBody, false)
    return true
end

function smbGoreParteLigar()
    if SMB_GORE_ParteVanilla == nil and ISGrabCorpseAction ~= nil and ISGrabCorpseAction.complete ~= nil then
        SMB_GORE_ParteVanilla = ISGrabCorpseAction.complete
        ISGrabCorpseAction.complete = smbGoreParteConcluir
    end
end

smbGoreAoLigar(smbGoreParteLigar)
