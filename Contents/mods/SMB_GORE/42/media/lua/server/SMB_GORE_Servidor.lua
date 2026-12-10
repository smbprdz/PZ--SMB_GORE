--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

if isClient() then return end

local SMB_GORE_MODULO = "SMBGORE" -- Modulo dos comandos de rede do SMB GORE.
local SMB_GORE_INTERVALO = 60 -- Tiques entre as tarefas lentas do servidor (pendurados, voos e estado dos vivos).
local SMB_GORE_TiquesServidor = 0 -- Tiques desde a ultima tarefa lenta.

function smbGoreServidorDoCliente(modulo, comando, jogador, args)
    if modulo ~= SMB_GORE_MODULO or jogador == nil or args == nil then
        return
    end
    smbGoreDoCliente(jogador, comando, args)
end

function smbGoreServidorMorte(zumbi)
    if zumbi ~= nil then
        smbGoreMorte(zumbi)
    end
end

function smbGoreServidorTique()
    smbGoreQuadroServidor()
    SMB_GORE_TiquesServidor = SMB_GORE_TiquesServidor + 1
    if SMB_GORE_TiquesServidor < SMB_GORE_INTERVALO then
        return
    end
    SMB_GORE_TiquesServidor = 0
    smbGoreTiqueServidor()
end

function smbGoreServidorRegistrar()
    Events.OnClientCommand.Add(smbGoreServidorDoCliente)
    Events.OnZombieDead.Add(smbGoreServidorMorte)
    Events.OnTick.Add(smbGoreServidorTique)
end

function smbGoreServidorComecar()
    smbGoreLigar("servidor")
end

smbGoreAoLigar(smbGoreServidorRegistrar)
Events.OnServerStarted.Add(smbGoreServidorComecar)
