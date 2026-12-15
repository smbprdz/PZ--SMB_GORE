--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local SMB_GORE3D_MOD = "SMB_GORE3D" -- Id do mod da camada 3D, a chave dele na lista de jars carregados que o ZombieBuddy devolve.
local SMB_GORE3D_LARGURA = 450 -- Largura do aviso, a do aviso vanilla do save (MainScreen.displayCheckSavefileModal); o texto quebra em linhas.
local SMB_GORE3D_ALTURA = 120 -- Altura inicial do aviso, a do mesmo aviso vanilla; a janela cresce pelo texto e fica no meio da tela.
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
    if camada == "desligada" and type(smbGoreProximaJanela) == "function" then
        return nil, "camada=desligada tipo=" .. tostring(tipo) .. " janela_do_SMB_GORE"
    end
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
    local largura = math.min(SMB_GORE3D_LARGURA, getCore():getScreenWidth() - 40)
    local aviso = ISModalRichText:new(getCore():getScreenWidth() / 2 - largura / 2, getCore():getScreenHeight() / 2 - SMB_GORE3D_ALTURA / 2,
        largura, SMB_GORE3D_ALTURA, texto, false)
    aviso:initialise()
    aviso:addToUIManager()
    aviso:setAlwaysOnTop(true)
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
