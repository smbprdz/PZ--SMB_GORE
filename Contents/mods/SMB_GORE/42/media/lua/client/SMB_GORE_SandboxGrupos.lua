--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

if type(isServer) == "function" and isServer() then return end
local SMB_GORE_PAGINA_DO_SANDBOX = "SMB_GORE" -- Prefixo das opcoes da unica categoria do GORE no Sandbox.
local SMB_GORE_GRUPOS = { -- Grupos internos de apresentacao, desenhados pelo renderer vanilla de titulos.
    {opcao = "Ligado", titulo = "Ligar"},
    {opcao = "Desmembramento", titulo = "Cortes"},
    {opcao = "Membros", titulo = "Cortes"},
    {opcao = "Decapitacao", titulo = "Cortes"},
    {opcao = "Feridas", titulo = "Cortes"},
    {opcao = "ForcaDoCorte", titulo = "Cortes"},
    {opcao = "PedacosNoMundo", titulo = "Cortes"},
    {opcao = "PisaoAbreCabeca", titulo = "Cortes"},
    {opcao = "ChanceEstouroPisao", titulo = "Cortes"},
    {opcao = "Quedas", titulo = "Quedas"},
    {opcao = "Derrubadas", titulo = "Quedas"},
    {opcao = "CadaverNaPose", titulo = "Quedas"},
    {opcao = "Atropelo", titulo = "Quedas"},
    {opcao = "Reacao", titulo = "Quedas"},
    {opcao = "CansacoNoCadaver", titulo = "Quedas"},
    {opcao = "Sangue", titulo = "Sangue"},
    {opcao = "QuantidadeDeManchas", titulo = "Sangue"},
    {opcao = "RastroSegundos", titulo = "Sangue"},
    {opcao = "ManchasNaParede", titulo = "Sangue"},
    {opcao = "Pegadas", titulo = "Sangue"},
    {opcao = "TetoManchasPorSegundo", titulo = "Avancado"},
    {opcao = "TetoEventosPorSegundo", titulo = "Avancado"}
}
local SMB_GORE_SandboxOriginal = nil -- Leitura vanilla da tabela do Sandbox, guardada antes de ganhar os grupos do GORE.

function smbGoreGrupoDaOpcao(nome)
    local sufixo = string.match(tostring(nome or ""), "^SMB_GORE%.(.+)$")
    if not sufixo then
        return nil
    end
    for _, grupo in ipairs(SMB_GORE_GRUPOS) do
        if sufixo == grupo.opcao then
            return grupo.titulo
        end
    end
    return nil
end

function smbGorePaginaPropria(pagina)
    local primeira = type(pagina) == "table" and type(pagina.settings) == "table" and pagina.settings[1]
    return type(primeira) == "table"
        and string.sub(tostring(primeira.name), 1, #SMB_GORE_PAGINA_DO_SANDBOX + 1) == SMB_GORE_PAGINA_DO_SANDBOX .. "."
end

function smbGoreDecorarSandbox(paginas)
    if type(paginas) ~= "table" then
        return paginas
    end
    for _, pagina in ipairs(paginas) do
        if smbGorePaginaPropria(pagina) then
            local anterior = nil
            for _, opcao in ipairs(pagina.settings) do
                local grupo = smbGoreGrupoDaOpcao(opcao and opcao.name)
                if grupo and grupo ~= anterior then
                    opcao.title = "SMB_GORE_" .. grupo
                    anterior = grupo
                end
            end
        end
    end
    return paginas
end

function smbGoreSandboxComGrupos(...)
    return smbGoreDecorarSandbox(SMB_GORE_SandboxOriginal(...))
end

function smbGoreInstalarGruposDoSandbox()
    if type(ServerSettingsScreen) ~= "table" or type(ServerSettingsScreen.getSandboxSettingsTable) ~= "function" then
        return false
    end
    if ServerSettingsScreen.smbGoreGruposInstalados then
        return true
    end
    SMB_GORE_SandboxOriginal = ServerSettingsScreen.getSandboxSettingsTable
    ServerSettingsScreen.getSandboxSettingsTable = smbGoreSandboxComGrupos
    ServerSettingsScreen.smbGoreGruposInstalados = true
    return true
end

smbGoreInstalarGruposDoSandbox()

function smbGoreGruposAoEntrarNoMenu()
    smbGoreInstalarGruposDoSandbox()
end

Events.OnMainMenuEnter.Add(smbGoreGruposAoEntrarNoMenu)
