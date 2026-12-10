--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

SMB_GORE = SMB_GORE or {} -- Estado do SMB GORE dividido entre os scripts de cliente e de servidor.
local SMB_GORE_PAGINA = "SMB_GORE" -- Pagina das opcoes do GORE no Sandbox.
local SMB_GORE_Registros = {} -- Funcoes de cada lado que registram seus eventos quando o GORE liga.
local SMB_GORE_Registrado = false -- Se os eventos desta sessao ja foram registrados.

function smbGoreOpcao(nome, padrao)
    local opcoes = SandboxVars and SandboxVars[SMB_GORE_PAGINA]
    if opcoes == nil or opcoes[nome] == nil then
        return padrao
    end
    return opcoes[nome]
end

function smbGoreOpcoesDoServidor()
    local desmembramento = smbGoreOpcao("Desmembramento", true) == true
    return {
        Membros = smbGoreOpcao("Membros", desmembramento) == true,
        Decapitacao = smbGoreOpcao("Decapitacao", desmembramento) == true,
        Feridas = smbGoreOpcao("Feridas", desmembramento) == true,
        ForcaDoCorte = tonumber(smbGoreOpcao("ForcaDoCorte", 2)) or 2,
        Derrubadas = smbGoreOpcao("Derrubadas", true) == true,
        CadaverNaPose = smbGoreOpcao("CadaverNaPose", true) == true,
        Atropelo = smbGoreOpcao("Atropelo", false) == true,
        PisaoAbreCabeca = smbGoreOpcao("PisaoAbreCabeca", true) == true,
        ChanceEstouroPisao = tonumber(smbGoreOpcao("ChanceEstouroPisao", 40)) or 40,
        QuantidadeDeManchas = tonumber(smbGoreOpcao("QuantidadeDeManchas", 2)) or 2,
        RastroSegundos = tonumber(smbGoreOpcao("RastroSegundos", 90)) or 90,
        ManchasNaParede = smbGoreOpcao("ManchasNaParede", true) == true,
        Pegadas = smbGoreOpcao("Pegadas", true) == true,
        TetoManchasPorSegundo = tonumber(smbGoreOpcao("TetoManchasPorSegundo", 40)) or 40,
        TetoEventosPorSegundo = tonumber(smbGoreOpcao("TetoEventosPorSegundo", 60)) or 60
    }
end

function smbGoreAoLigar(registro)
    table.insert(SMB_GORE_Registros, registro)
end

function smbGoreLigar(origem)
    local ligar = smbGoreOpcao("Ligado", true) == true
    if type(smbGoreJavaLigar) == "function" then
        pcall(smbGoreJavaLigar, ligar, origem)
    end
    if type(smbGoreLigado) ~= "function" or not smbGoreLigado() then
        return false
    end
    smbGoreConfigurar(smbGoreOpcao("Quedas", true) == true, smbGoreOpcao("Desmembramento", true) == true,
        smbGoreOpcao("Sangue", true) == true, smbGoreOpcao("Reacao", true) == true)
    if type(smbGoreConfigurarMais) == "function" then
        smbGoreConfigurarMais(smbGoreOpcoesDoServidor())
    end
    if type(smbGoreTetoDePedacos) == "function" then
        smbGoreTetoDePedacos(tonumber(smbGoreOpcao("PedacosNoMundo", 64)) or 64)
    end
    if type(smbGoreCansacoNoCadaver) == "function" then
        smbGoreCansacoNoCadaver(tonumber(smbGoreOpcao("CansacoNoCadaver", 2.0)) or 2.0)
    end
    if not SMB_GORE_Registrado then
        SMB_GORE_Registrado = true
        for _, registro in ipairs(SMB_GORE_Registros) do
            registro()
        end
    end
    return true
end

function smbGoreDesligar(origem)
    if type(smbGoreJavaLigar) == "function" then
        pcall(smbGoreJavaLigar, false, origem)
    end
end
