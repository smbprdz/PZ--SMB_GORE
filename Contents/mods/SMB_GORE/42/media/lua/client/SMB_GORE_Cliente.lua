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
local SMB_GORE_MOD_ID = "SMB_GORE" -- Mod ID que o jogo usa para achar a pasta do mod em mod_storage (42.23); na 42.22.2 o arquivo fica em Zomboid/Lua.
local SMB_GORE_UMA_VEZ = {UI_SMB_GORE_OpenGL = "SMB_GORE_janela_opengl.txt"} -- Janela de condicao permanente deste computador: aparece uma vez so; o arquivo guarda que ja apareceu.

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

function smbGoreClienteLoja()
    if type(getModStorage) ~= "function" then
        return nil
    end
    local ok, loja = pcall(getModStorage, SMB_GORE_MOD_ID)
    if not ok or loja == nil or type(loja.reader) ~= "function" or type(loja.writer) ~= "function" then
        return nil
    end
    return loja
end

function smbGoreClienteAbrir(loja, comLoja, semLoja, ...)
    if loja ~= nil then
        local ok, aberto = pcall(loja[comLoja], loja, ...)
        return ok and aberto or nil, "mod_storage"
    end
    if type(semLoja) ~= "function" then
        return nil, "nenhum"
    end
    local ok, aberto = pcall(semLoja, ...)
    return ok and aberto or nil, "lua"
end

function smbGoreClienteJaMostrada(arquivo)
    local loja = smbGoreClienteLoja()
    local leitor
    if loja ~= nil then
        leitor = smbGoreClienteAbrir(loja, "reader", nil, arquivo)
    else
        leitor = smbGoreClienteAbrir(nil, "reader", getFileReader, arquivo, false)
    end
    if leitor == nil or type(leitor.readLine) ~= "function" or type(leitor.close) ~= "function" then
        return false
    end
    local lido, linha = pcall(leitor.readLine, leitor)
    pcall(leitor.close, leitor)
    return lido and linha == "mostrada"
end

function smbGoreClienteMarcarMostrada(arquivo)
    local loja = smbGoreClienteLoja()
    local escritor, onde
    if loja ~= nil then
        escritor, onde = smbGoreClienteAbrir(loja, "writer", nil, arquivo)
    else
        escritor, onde = smbGoreClienteAbrir(nil, "writer", getFileWriter, arquivo, true, false)
    end
    if escritor == nil or type(escritor.write) ~= "function" or type(escritor.close) ~= "function" then
        return false, onde
    end
    local gravou = pcall(escritor.write, escritor, "mostrada")
    pcall(escritor.close, escritor)
    return gravou, onde
end

function smbGoreClienteJanelaDeFalha(chave)
    local arquivo = SMB_GORE_UMA_VEZ[chave]
    if arquivo ~= nil and smbGoreClienteJaMostrada(arquivo) then
        print("SMB_GORE janela=" .. chave .. " ja_mostrada_neste_computador")
        return nil
    end
    print("SMB_GORE janela=" .. chave)
    if arquivo ~= nil then
        local gravou, onde = smbGoreClienteMarcarMostrada(arquivo)
        print("SMB_GORE janela_guardada=" .. tostring(gravou) .. " em=" .. tostring(onde))
    end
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
    if corpse ~= nil and type(smbGorePedacoEscondido) == "function" and smbGorePedacoEscondido(corpse) then
        return nil
    end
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
