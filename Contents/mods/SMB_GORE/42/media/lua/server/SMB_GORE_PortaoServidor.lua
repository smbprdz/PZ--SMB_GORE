--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

if isClient() then return end

local SMB_GORE_PORTAO_SERVIDOR_DADOS = "SMB_GOREServerJava" -- ModData global que diz aos clientes se a parte Java roda neste servidor.
local SMB_GORE_PORTAO_SERVIDOR_CONFERIDO = false -- A conferencia dos @Patch do servidor termina na primeira resposta que nao e espera.

local function smbGorePortaoServidorPronto()
    if type(smbGoreJavaEstado) ~= "function" then
        print("[SMB GORE] portao do servidor: sem a parte Java pelo ZombieBuddy")
        return false
    end
    local aceito, bruto = pcall(smbGoreJavaEstado)
    if not aceito or tostring(bruto):match('"status"%s*:%s*"([^"]+)"') ~= "ready" then
        print("[SMB GORE] portao do servidor: a parte Java nao esta pronta: " .. tostring(bruto))
        return false
    end
    return true
end

local function smbGorePortaoServidorPublicar(pronto)
    if type(ModData) ~= "table" or type(ModData.getOrCreate) ~= "function" then
        return
    end
    local dados = ModData.getOrCreate(SMB_GORE_PORTAO_SERVIDOR_DADOS)
    dados.ready = pronto == true
end

local function smbGorePortaoServidorNoInicio()
    smbGorePortaoServidorPublicar(smbGorePortaoServidorPronto())
end

local function smbGorePortaoServidorConferir()
    if SMB_GORE_PORTAO_SERVIDOR_CONFERIDO or type(smbGoreJavaConferir) ~= "function" then
        return
    end
    local aceito, resultado = pcall(smbGoreJavaConferir)
    resultado = tostring(resultado)
    if aceito and resultado == "esperando" then
        return
    end
    SMB_GORE_PORTAO_SERVIDOR_CONFERIDO = true
    print("[SMB GORE] conferencia dos @Patch no servidor: " .. resultado)
    if not aceito or resultado:find("parado", 1, true) == 1 then
        smbGorePortaoServidorPublicar(false)
    end
end

Events.OnServerStarted.Add(smbGorePortaoServidorNoInicio)
Events.OnZombieDead.Add(smbGorePortaoServidorConferir)
