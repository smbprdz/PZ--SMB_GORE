--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE3D_MOD = "SMB_GORE3D" -- Id do mod da camada 3D, a chave dele na lista de jars carregados que o ZombieBuddy devolve.
local SMB_GORE3D_LARGURA = 420 -- Largura do aviso; o aviso do jogo cresce pelo texto.
local SMB_GORE3D_ALTURA = 170 -- Altura minima do aviso.
local SMB_GORE3D_Avisado = false -- Se o aviso da camada 3D ja apareceu nesta sessao.
local SMB_GORE3D_Conferindo = false -- Se a conferencia de cada minuto do jogo esta registrada.
local SMB_GORE3D_AVISOS = {versao = "UI_SMB_GORE3D_CamadaVersao", outro_mod = "UI_SMB_GORE3D_CamadaOutroMod"} -- Texto de cada motivo conhecido da camada desligada.
local SMB_GORE3D_AVISO_GERAL = "UI_SMB_GORE3D_CamadaDesligada" -- Texto da camada que nao ligou ou se desligou por outro motivo.

function smbGore3DJarsAtivos()
    return ZombieBuddy.getActiveJavaMods()
end

function smbGore3DEstado()
    if type(ZombieBuddy) ~= "table" and type(ZombieBuddy) ~= "userdata" then
        return "sem_zombiebuddy", "-"
    end
    local ok, carregados = pcall(smbGore3DJarsAtivos)
    if not ok then
        return "erro", tostring(carregados)
    end
    if carregados == nil then
        return "erro", "sem_lista"
    end
    local jar = carregados[SMB_GORE3D_MOD]
    if jar ~= nil then
        return "carregado", tostring(jar.jarPath)
    end
    return "recusado", "fora_dos_jars_carregados"
end

function smbGore3DCamada()
    if type(smbGoreAvisoDaCamada3D) ~= "function" then
        return nil, nil, nil
    end
    local ok, texto = pcall(smbGoreAvisoDaCamada3D)
    if not ok or type(texto) ~= "string" then
        return nil, nil, nil
    end
    local partes = {}
    for parte in string.gmatch(texto .. "|", "([^|]*)|") do
        table.insert(partes, parte)
    end
    return partes[1], partes[2], partes[3]
end

function smbGore3DAvisoDaVez()
    local estado, motivo = smbGore3DEstado()
    local camada, tipo, rota = smbGore3DCamada()
    if camada == "desligada" then
        return SMB_GORE3D_AVISOS[tipo] or SMB_GORE3D_AVISO_GERAL, "camada=" .. camada .. " tipo=" .. tostring(tipo)
    end
    if camada == "nao_ligou" and rota == "runtime" then
        return SMB_GORE3D_AVISO_GERAL, "camada=" .. camada .. " rota=" .. rota
    end
    if (camada == nil or camada == "nao_ligou") and estado == "recusado" then
        return "UI_SMB_GORE3D_JarRecusado", "estado=" .. estado .. " motivo=" .. tostring(motivo)
    end
    return nil, "estado=" .. tostring(estado) .. " camada=" .. tostring(camada)
end

function smbGore3DMostrar(texto)
    local x = getCore():getScreenWidth() / 2 - SMB_GORE3D_LARGURA / 2
    local y = getCore():getScreenHeight() / 2 - SMB_GORE3D_ALTURA / 2
    local aviso = ISModalDialog:new(x, y, SMB_GORE3D_LARGURA, SMB_GORE3D_ALTURA, texto, false)
    aviso:initialise()
    aviso:addToUIManager()
    return aviso
end

function smbGore3DConferir()
    if SMB_GORE3D_Avisado then
        return false
    end
    local chave, detalhe = smbGore3DAvisoDaVez()
    if chave == nil then
        return false
    end
    SMB_GORE3D_Avisado = true
    print("SMB_GORE3D aviso=" .. chave .. " " .. tostring(detalhe))
    if SMB_GORE3D_Conferindo then
        Events.EveryOneMinute.Remove(smbGore3DConferir)
        SMB_GORE3D_Conferindo = false
    end
    smbGore3DMostrar(getText(chave))
    return true
end

function smbGore3DAvisar()
    local estado, motivo = smbGore3DEstado()
    local camada, tipo, rota = smbGore3DCamada()
    print("SMB_GORE3D estado=" .. tostring(estado) .. " motivo=" .. tostring(motivo) .. " camada=" .. tostring(camada) .. " tipo="
        .. tostring(tipo) .. " rota=" .. tostring(rota))
    if smbGore3DConferir() then
        return true
    end
    if camada ~= nil and camada ~= "sem_viewpoint" and not SMB_GORE3D_Conferindo then
        SMB_GORE3D_Conferindo = true
        Events.EveryOneMinute.Add(smbGore3DConferir)
    end
    return false
end

if type(smbGoreAoLigar) == "function" then
    smbGoreAoLigar(smbGore3DAvisar)
end
