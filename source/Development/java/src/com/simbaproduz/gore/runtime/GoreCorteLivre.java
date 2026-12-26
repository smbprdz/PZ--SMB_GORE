package com.simbaproduz.gore.runtime;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.HelperFunctions;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelInstanceRenderData;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.shader.Shader;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.IHumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.characters.IsoZombie;
import zombie.iso.objects.IsoDeadBody;
import zombie.Lua.LuaManager;
import zombie.network.GameClient;
import zombie.network.GameServer;
import se.krka.kahlua.vm.KahluaTable;

public final class GoreCorteLivre {
    static final int OSSOS = 60;
    static final int VAGAS = 24;
    static final int CORTES_MAX = 5;
    static final String MANDIBULA = "mandibula";
    private static final ThreadLocal<FloatBuffer> RAIOS = ThreadLocal.withInitial(() -> BufferUtils.createFloatBuffer(CORTES_MAX));
    private static final ThreadLocal<FloatBuffer> MATRIZES = ThreadLocal.withInitial(() -> BufferUtils.createFloatBuffer(CORTES_MAX * 16));
    static final int FAIXA = 32;
    static final float BIND_IGUAL = 1.0e-5f;
    static final float RAIO_SEM_PERFIL = 0.04f;
    static final String MARCA = "SMBGORE_Livre_";
    static final float ENTRADA_MAXIMA = 0.45f;
    static final float ALTURA_DA_CABECA = 0.14f;
    static final String OSSO_DA_CINTURA = "Bip01_Spine";
    static final int PONTO_MAXIMO_DA_CINTURA = 4;
    static final String BORDA_LIMPA = "limpa";
    static final String BORDA_RASGADA = "rasgada";
    static final String BORDA_DERRAMADA = "derramada";
    static final List<String> BORDAS = List.of(BORDA_LIMPA, BORDA_RASGADA, BORDA_DERRAMADA);
    static final int VARIANTES_DA_BORDA = 7;
    static final int CANAL_DA_VARIANTE = 474;
    static final int CAIXAS_DO_RASGO = 32;
    static final int NOS_DO_RASGO = 32;
    static final int AMOSTRAS_DO_RASGO = 720;
    static final int RASGO = 36;
    static final float TETO_DA_PELE = 0.85f;
    static final float TETO_DA_PELE_FEMININA = 0.69f;
    static final float SEM_TETO = 1000.0f;
    static final float MILIMETRO = 0.00058f;
    static final String BORDA_DA_MARCA = MARCA + "borda_";
    static final double[][] RASGOS = {
        {301, 0, 18.53, 72.763, -0.409}, {302, 0, 22.915, 74.81, 2.987}, {303, 0, 17.699, 48.364, 3.491}, {304, 0, 17.989, 77.767, -0.109},
        {305, 0, 15.619, 76.406, -0.199}, {306, 0, 18.633, 60.816, 3.407}, {307, 0, 18.12, 62.852, 0.5},
        {401, 1, 23.478, 41.83, 0.142}, {402, 2, 15.199, 79.167, 2.934}, {403, 1, 16.514, 69.893, 3.361}, {404, 2, 18.986, 72.547, 0.429},
        {405, 1, 23.736, 45.831, 3.625}, {406, 2, 16.421, 73.889, 0.207}, {407, 1, 21.803, 67.138, 3.518}};
    static final int SETORES_DO_TUBO = 14;
    static final float ANEL_DO_PANO = 0.0025f;
    static final float RAIO_DA_LOMBAR = 0.0113f;
    static final float FUNDO_DA_LOMBAR = 0.39f;
    static final float ATRAS_DA_LOMBAR = 0.0126f;
    static final String MODULO = "SMBGORE";
    static final String AVISO = "livre";
    static final Map<String, String> FILHO = Map.of("Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_R_UpperArm",
            "Bip01_R_Forearm", "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_L_Thigh",
            "Bip01_L_Calf", "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_R_Calf",
            "Bip01_R_Foot", "Bip01_Neck", "Bip01_Head", OSSO_DA_CINTURA, "Bip01_Spine1");
    static final Set<String> OSSOS_DOS_MEMBROS = Set.of("Bip01_L_UpperArm", "Bip01_L_Forearm", "Bip01_L_Hand", "Bip01_R_UpperArm",
            "Bip01_R_Forearm", "Bip01_R_Hand", "Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot");
    static final float PERTO_DA_JUNTA = 0.35f;
    static final float PESO_DAS_DUAS_PERNAS = 0.05f;
    static final Set<String> JUNTAS_DO_MEIO = Set.of("Bip01_L_Forearm", "Bip01_R_Forearm", "Bip01_L_Calf", "Bip01_R_Calf");
    static final Set<String> OSSOS_DAS_PERNAS = Set.of("Bip01_L_Thigh", "Bip01_L_Calf", "Bip01_L_Foot", "Bip01_R_Thigh", "Bip01_R_Calf", "Bip01_R_Foot");
    static final Map<String, String> ACIMA = Map.of("Bip01_L_Forearm", "Bip01_L_UpperArm", "Bip01_R_Forearm", "Bip01_R_UpperArm",
            "Bip01_L_Calf", "Bip01_L_Thigh", "Bip01_R_Calf", "Bip01_R_Thigh", GoreCabeca.OSSO, "Bip01_Neck", "Bip01_L_Thigh",
            OSSO_DA_CINTURA, "Bip01_R_Thigh", OSSO_DA_CINTURA);
    static final Map<String, String> OSSO_DA_MARCA = Map.of("bracoE", "Bip01_L_UpperArm", "antebracoE", "Bip01_L_Forearm", "bracoD",
            "Bip01_R_UpperArm", "antebracoD", "Bip01_R_Forearm", "coxaE", "Bip01_L_Thigh", "canelaE", "Bip01_L_Calf", "coxaD",
            "Bip01_R_Thigh", "canelaD", "Bip01_R_Calf", "pescoco", "Bip01_Neck", GorePartes.CINTURA, OSSO_DA_CINTURA);
    static final String LADOS = ladosDeclarados();
    static final String LADOS_ZERADOS = ladosZerados();
    static final String SUMIR = "bool smbSumir()\n{\n\treturn " + maiorLado() + " > 0.0;\n}\n\n";
    static final boolean RESTO_NO_PACOTE = CORTES_MAX % 4 == 1;
    static final String VARIAVEIS = "vec4 smbPacoteA;\nvec4 smbPacoteB;\nvec3 smbPos;\n"
            + "vec4 smbOlho;\nvec3 smbNormal;\nvec3 smbCelPos;\n"
            + "vec3 smbTangente;\nvec3 smbBitangente;\nvec4 smbVista;\nvec3 smbEixoX;\nvec3 smbEixoY;\nvec3 smbEixoZ;\n" + LADOS;
    static final String SOLTAS = "float smbLado;\nfloat smbMembro;\nfloat smbAtivo;\nfloat smbCorpo;\nfloat smbCorteN;\nfloat smbCelVert;\nfloat smbCelRegiao;\n"
            + (RESTO_NO_PACOTE ? "float smbLadoResto;\n" : "") + "\n";
    static final String EMPACOTAR = "void smbEmpacotar()\n{\n\tsmbPacoteA = vec4(smbLado, smbMembro, smbAtivo, smbCorpo);\n"
            + "\tsmbPacoteB = vec4(smbCorteN, smbCelVert, smbCelRegiao, " + (RESTO_NO_PACOTE ? "smbLadoResto" : "0.0") + ");\n}\n\n";
    static final String DESEMPACOTAR = "void smbDesempacotar()\n{\n\tsmbLado = smbPacoteA.x;\n\tsmbMembro = smbPacoteA.y;\n\tsmbAtivo = smbPacoteA.z;\n"
            + "\tsmbCorpo = smbPacoteA.w;\n\tsmbCorteN = smbPacoteB.x;\n\tsmbCelVert = smbPacoteB.y;\n\tsmbCelRegiao = smbPacoteB.z;\n}\n\n";
    static final String CELULA_FUNCOES = """
            float smbCelDentro(float dom, vec3 pos)
            {
            	if (smbCelula(0).x < 0.5)
            		return 0.0;
            	vec4 os = smbCelula(1);
            	vec4 pl = smbCelula(2);
            	if (abs(dom - os.x) < 0.5 || abs(dom - os.y) < 0.5)
            		return 1.0;
            	if (abs(dom - os.z) < 0.5 && dot(pos, pl.xyz) < pl.w)
            		return 1.0;
            	return 0.0;
            }

            float smbCelDistancia(float regiao, vec3 pos)
            {
            	vec4 inf = smbCelula(0);
            	if (inf.x < 0.5)
            		return 1.0e9;
            	if (regiao < 0.5)
            		return -1.0;
            	int n = int(inf.z + 0.5);
            	int dentro = int(inf.y + 0.5);
            	float da = 1.0e9;
            	float db = 1.0e9;
            	vec3 sa = vec3(0.0);
            	vec3 sb = vec3(0.0);
            	for (int i = 0; i < @SITIOS@; i++)
            	{
            		if (i < n)
            		{
            			vec3 s = smbCelula(3 + i).xyz;
            			float d = distance(pos, s);
            			if (i < dentro)
            			{
            				if (d < da)
            				{
            					da = d;
            					sa = s;
            				}
            			}
            			else if (d < db)
            			{
            				db = d;
            				sb = s;
            			}
            		}
            	}
            	if (db >= 1.0e9)
            		return 1.0e9;
            	return (db * db - da * da) / (2.0 * max(distance(sa, sb), 1.0e-6));
            }

            float smbCelDecide(float regiao, vec3 pos)
            {
            	return smbCelDistancia(regiao, pos) < 0.0 ? 1.0 : -1.0;
            }

            bool smbCelAtiva()
            {
            	return smbCelula(0).x > 0.5;
            }

            """.replace("@SITIOS@", Integer.toString(GorePreFratura.SITIOS_MAXIMOS));
    static final String CELULA_VERTICE = "\tsmbCelPos = smbVertice();\n\tsmbCelRegiao = 0.0;\n\tsmbCelVert = -1.0;\n"
            + "\tif (smbCelAtiva())\n\t{\n\t\tfloat smbDom = 0.0;\n\t\tfloat smbDomPeso = -1.0;\n"
            + "\t\tfor (int smbJ = 0; smbJ < 4; smbJ++)\n\t\t{\n"
            + "\t\t\tif (smbPesoDoVertice(smbJ) > smbDomPeso)\n\t\t\t{\n"
            + "\t\t\t\tsmbDomPeso = smbPesoDoVertice(smbJ);\n\t\t\t\tsmbDom = smbOssoDoVertice(smbJ);\n\t\t\t}\n\t\t}\n"
            + "\t\tsmbCelRegiao = smbCelDentro(smbDom, smbCelPos);\n"
            + "\t\tsmbCelVert = smbCelDecide(smbCelRegiao, smbCelPos);\n\t}\n";
    static final String PEDACO_COMECO = "\tif (smbCelAtiva())\n\t{\n\t\tfloat smbBordaP;\n\t\tif (smbForaDoPedaco(smbBordaP))\n\t\t\tdiscard;\n";
    static final String PEDACO_FRENTE = "\t\tsmbMarca = smbBordaDoPedaco(smbBordaP, smbCelPos);\n\t\tsmbEnsopado = max(smbEnsopado, 0.5 * smbBordaP);\n\t}\n";
    static final String ACESSO_VERTICE = "uniform vec4 SmbEstado;\nuniform vec4 SmbCorte[" + CORTES_MAX + "];\nuniform vec4 SmbCentro[" + CORTES_MAX
            + "];\nuniform float SmbRaio[" + CORTES_MAX + "];\n"
            + "uniform vec4 SmbOssos[15];\n"
            + "uniform mat4 SmbBind[24];\nuniform vec4 SmbFeridas;\n\n"
            + "vec4 smbFeridas()\n{\n\treturn SmbFeridas;\n}\n\n"
            + "vec4 smbEstado()\n{\n\treturn SmbEstado;\n}\n\n"
            + "vec4 smbCorte(int c)\n{\n\treturn SmbCorte[c];\n}\n\n"
            + "vec4 smbCentro(int c)\n{\n\treturn SmbCentro[c];\n}\n\n"
            + "float smbRaio(int c)\n{\n\treturn SmbRaio[c];\n}\n\n"
            + "mat4 smbBind(int v)\n{\n\treturn SmbBind[v];\n}\n\n"
            + "float smbOsso(float indice)\n{\n\tint o = int(indice);\n\treturn SmbOssos[o / 4][o - (o / 4) * 4];\n}\n\n"
            + "float smbOssoDoVertice(int i)\n{\n\treturn boneIndices[i];\n}\n\n"
            + "float smbPesoDoVertice(int i)\n{\n\treturn boneWeights[i];\n}\n\n"
            + "vec3 smbVertice()\n{\n\treturn vertex.xyz;\n}\n\n"
            + "uniform vec4 SmbCelula[" + GorePreFratura.TEXELS + "];\n\nvec4 smbCelula(int i)\n{\n\treturn SmbCelula[i];\n}\n\n" + CELULA_FUNCOES;
    static final String VERTICE_DECLARA = VARIAVEIS.replace("float smb", "out float smb").replace("vec2 smb", "out vec2 smb").replace("vec3 smb", "out vec3 smb")
            .replace("vec4 smb", "out vec4 smb") + SOLTAS + EMPACOTAR + ACESSO_VERTICE;
    static final String VERTICE_MEMBRO = "\tvec4 smbSoma[" + CORTES_MAX + "];\n\tfloat smbPesos[" + CORTES_MAX + "];\n"
            + "\tfor (int smbC = 0; smbC < " + CORTES_MAX + "; smbC++)\n\t{\n\t\tsmbSoma[smbC] = vec4(0.0);\n\t\tsmbPesos[smbC] = 0.0;\n\t}\n"
            + "\tfor (int smbI = 0; smbI < 4; smbI++)\n\t{\n"
            + "\t\tfloat smbV = smbOsso(smbOssoDoVertice(smbI));\n"
            + "\t\tif (smbPesoDoVertice(smbI) > 0.0 && smbV > 0.5)\n\t\t{\n"
            + "\t\t\tfloat smbMascara = floor((smbV - 0.5) / 32.0);\n"
            + "\t\t\tint smbVaga = int(smbV + 0.5) - int(smbMascara) * 32 - 1;\n"
            + "\t\t\tfor (int smbC = 0; smbC < " + CORTES_MAX + "; smbC++)\n\t\t\t{\n"
            + "\t\t\t\tif (mod(smbMascara, 2.0) > 0.5)\n\t\t\t\t{\n"
            + "\t\t\t\t\tsmbSoma[smbC] += smbBind(smbVaga) * vec4(smbVertice(), 1.0) * smbPesoDoVertice(smbI);\n"
            + "\t\t\t\t\tsmbPesos[smbC] += smbPesoDoVertice(smbI);\n\t\t\t\t}\n"
            + "\t\t\t\tsmbMascara = floor(smbMascara / 2.0);\n\t\t\t}\n\t\t}\n\t}\n"
            + "\tsmbAtivo = smbEstado().x > 0.5 ? 1.0 : 0.0;\n"
            + "\tfloat smbL[" + CORTES_MAX + "];\n"
            + "\tfor (int smbC = 0; smbC < " + CORTES_MAX + "; smbC++)\n\t{\n"
            + "\t\tvec4 smbPlanoC = smbCorte(smbC);\n\t\tfloat smbPesoC = smbPesos[smbC];\n"
            + "\t\tfloat smbAquiC = dot(smbPesoC > 0.0 ? smbSoma[smbC].xyz / smbPesoC : smbVertice(), smbPlanoC.xyz) - smbPlanoC.w;\n"
            + "\t\tif (abs(smbEstado().y - 1.0 - float(smbC)) < 0.5)\n\t\t\tsmbL[smbC] = smbPesoC >= 0.5 ? -smbAquiC : 1.0;\n"
            + "\t\telse\n\t\t\tsmbL[smbC] = smbPesoC >= 0.5 ? smbAquiC : 0.0;\n"
            + "\t\tsmbL[smbC] = smbAtivo > 0.5 && float(smbC) < smbEstado().x ? smbL[smbC] : 0.0;\n\t}\n"
            + "\tint smbSumiu = -1;\n\tfloat smbMaior = 0.0;\n"
            + "\tfor (int smbC = 0; smbC < " + CORTES_MAX + "; smbC++)\n\t{\n"
            + "\t\tif (smbL[smbC] > smbMaior)\n\t\t{\n\t\t\tsmbMaior = smbL[smbC];\n\t\t\tsmbSumiu = smbC;\n\t\t}\n\t}\n"
            + "\tint smbMelhor = 0;\n\tfloat smbPerto = 1.0e9;\n"
            + "\tfor (int smbC = 0; smbC < " + CORTES_MAX + "; smbC++)\n\t{\n"
            + "\t\tif (float(smbC) < smbEstado().x)\n\t\t{\n"
            + "\t\t\tfloat smbD = smbPesos[smbC] > 0.0 ? -smbPesos[smbC] : smbEstado().y > 0.5 ? (abs(smbEstado().y - 1.0 - float(smbC)) < 0.5 ? 0.0 : 1.0e8)"
            + " : distance(smbVertice(), smbCentro(smbC).xyz) / max(smbRaio(smbC), 1.0e-4);\n"
            + "\t\t\tif (smbD < smbPerto)\n\t\t\t{\n\t\t\t\tsmbPerto = smbD;\n\t\t\t\tsmbMelhor = smbC;\n\t\t\t}\n\t\t}\n\t}\n"
            + "\tsmbMelhor = smbSumiu >= 0 ? smbSumiu : smbMelhor;\n"
            + "\tfloat smbPeso = smbPesos[smbMelhor];\n"
            + "\tsmbCorteN = float(smbMelhor);\n"
            + "\tsmbMembro = smbPeso;\n"
            + "\tvec4 smbPlano = smbCorte(smbMelhor);\n"
            + "\tsmbPos = smbPeso > 0.0 ? smbSoma[smbMelhor].xyz / smbPeso : smbVertice();\n"
            + "\tsmbLado = smbL[smbMelhor];\n"
            + "\tsmbCorpo = smbAtivo > 0.5 && smbCentro(smbMelhor).w > -0.5 ? 1.0 : 0.0;\n"
            + ladosEscritos();
    static final String VERTICE_CORPO = VERTICE_MEMBRO
            + "\tsmbOlho = vec4(0.0, 0.0, 1.0, 0.0);\n\tsmbNormal = vec3(0.0, 1.0, 0.0);\n"
            + "\tsmbTangente = vec3(1.0, 0.0, 0.0);\n\tsmbBitangente = vec3(0.0, 0.0, 1.0);\n"
            + "\tsmbVista = vec4(-normalize((inverse(ModelViewProjection) * vec4(0.0, 0.0, 1.0, 0.0)).xyz), determinant(mat3(ModelViewProjection)) > 0.0 ? 1.0 : -1.0);\n"
            + "\tsmbEixoX = vec3(1.0, 0.0, 0.0);\n\tsmbEixoY = vec3(0.0, 1.0, 0.0);\n\tsmbEixoZ = vec3(0.0, 0.0, 1.0);\n"
            + "\tif (smbCorpo > 0.5)\n\t{\n"
            + "\t\tmat4 smbM = MatrixPalette[int(smbCentro(smbMelhor).w + 0.5)];\n"
            + "\t\tmat4 smbEscala = mat4(1.0);\n"
            + "\t\tsmbEscala[0][0] = FinalScale;\n\t\tsmbEscala[1][1] = FinalScale;\n\t\tsmbEscala[2][2] = FinalScale;\n"
            + "\t\tsmbOlho = inverse(ModelViewProjection * smbEscala * smbM) * vec4(0.0, 0.0, 1.0, 0.0);\n"
            + "\t\tsmbNormal = normalize(mat3(smbM) * smbPlano.xyz) * (abs(smbEstado().y - 1.0 - smbCorteN) < 0.5 ? -1.0 : 1.0);\n"
            + "\t\tvec3 smbU = normalize(cross(smbPlano.xyz, abs(smbPlano.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));\n"
            + "\t\tsmbTangente = normalize(mat3(smbM) * smbU);\n\t\tsmbBitangente = normalize(mat3(smbM) * cross(smbPlano.xyz, smbU));\n"
            + "\t\tsmbEixoX = normalize(mat3(smbM)[0]);\n\t\tsmbEixoY = normalize(mat3(smbM)[1]);\n\t\tsmbEixoZ = normalize(mat3(smbM)[2]);\n"
            + "\t\tfloat smbVT = smbOsso(smbCentro(smbMelhor).w);\n"
            + "\t\tfor (int smbJ = 0; smbJ < 4; smbJ++)\n\t\t{\n"
            + "\t\t\tfloat smbVJ = smbOsso(smbOssoDoVertice(smbJ));\n"
            + "\t\t\tif (smbVT < 0.5 && smbVJ > 0.5 && smbPesoDoVertice(smbJ) > 0.0)\n\t\t\t\tsmbVT = smbVJ;\n\t\t}\n"
            + "\t\tif (smbLado > 0.0 && (smbMembro >= 0.5 || smbEstado().z < 0.5) && (smbVT > 0.5 || smbEstado().z < 0.5))\n\t\t{\n"
            + "\t\t\tint smbVagaT = smbVT > 0.5 ? int(smbVT + 0.5) - int((smbVT - 0.5) / 32.0) * 32 - 1 : -1;\n"
            + "\t\t\tsmbPos = smbPos - smbPlano.xyz * (dot(smbPos, smbPlano.xyz) - smbPlano.w);\n"
            + "\t\t\tvec4 smbQ = smbVagaT < 0 ? vec4(smbPos, 1.0) : inverse(smbBind(smbVagaT)) * vec4(smbPos, 1.0);\n"
            + "\t\t\tvec4 smbO = ModelViewProjection * (smbEscala * (smbM * smbQ));\n"
            + "\t\t\tvec4 smbOrigem = ModelViewProjection * vec4(0.0, 0.0, 0.0, 1.0);\n"
            + "\t\t\tsmbO.z += (smbOrigem.z - smbO.z) * HighResDepthMultiplier;\n"
            + "\t\t\tsmbO.z = ((smbO.z + 1.0) / 2.0 + targetDepth - 0.5) * 2.0 - 1.0;\n"
            + "\t\t\tgl_Position = smbO;\n\t\t}\n\t}\n"
            + "\telse if (smbFeridas().x > 0.5)\n\t{\n"
            + "\t\tint smbForte = 0;\n\t\tfloat smbPesoForte = -1.0;\n"
            + "\t\tfor (int smbJ = 0; smbJ < 4; smbJ++)\n\t\t{\n"
            + "\t\t\tif (smbPesoDoVertice(smbJ) > smbPesoForte)\n\t\t\t{\n"
            + "\t\t\t\tsmbPesoForte = smbPesoDoVertice(smbJ);\n\t\t\t\tsmbForte = int(smbOssoDoVertice(smbJ) + 0.5);\n\t\t\t}\n\t\t}\n"
            + "\t\tmat4 smbEscalaF = mat4(1.0);\n"
            + "\t\tsmbEscalaF[0][0] = FinalScale;\n\t\tsmbEscalaF[1][1] = FinalScale;\n\t\tsmbEscalaF[2][2] = FinalScale;\n"
            + "\t\tsmbOlho = inverse(ModelViewProjection * smbEscalaF * MatrixPalette[smbForte]) * vec4(0.0, 0.0, 1.0, 0.0);\n"
            + "\t\tsmbEixoX = normalize(mat3(MatrixPalette[smbForte])[0]);\n\t\tsmbEixoY = normalize(mat3(MatrixPalette[smbForte])[1]);\n"
            + "\t\tsmbEixoZ = normalize(mat3(MatrixPalette[smbForte])[2]);\n\t}\n"
            + CELULA_VERTICE + "\tsmbEmpacotar();\n";
    static final String ESTATICO_DECLARA = VERTICE_DECLARA.substring(0, VERTICE_DECLARA.indexOf("uniform")) + "\n";
    static final String ESTATICO_CORPO = "\tsmbLado = 0.0;\n\tsmbMembro = 0.0;\n\tsmbAtivo = 0.0;\n\tsmbCorpo = 0.0;\n\tsmbCorteN = 0.0;\n" + LADOS_ZERADOS
            + "\tsmbCelVert = -1.0;\n\tsmbCelRegiao = 0.0;\n\tsmbCelPos = vec3(0.0);\n"
            + "\tsmbPos = vec3(0.0);\n\tsmbOlho = vec4(0.0, 0.0, 1.0, 0.0);\n\tsmbNormal = vec3(0.0, 1.0, 0.0);\n"
            + "\tsmbTangente = vec3(1.0, 0.0, 0.0);\n\tsmbBitangente = vec3(0.0, 0.0, 1.0);\n\tsmbVista = vec4(0.0, 0.0, 1.0, -1.0);\n"
            + "\tsmbEixoX = vec3(1.0, 0.0, 0.0);\n\tsmbEixoY = vec3(0.0, 1.0, 0.0);\n\tsmbEixoZ = vec3(0.0, 0.0, 1.0);\n" + "\tsmbEmpacotar();\n";
    static final String ACESSO_FRAGMENTO = "uniform vec4 SmbCelula[" + GorePreFratura.TEXELS + "];\n\nvec4 smbCelula(int i)\n{\n\treturn SmbCelula[i];\n}\n\n"
            + CELULA_FUNCOES + "uniform vec4 SmbCorte[" + CORTES_MAX + "];\nuniform vec4 SmbCentro[" + CORTES_MAX + "];\nuniform vec4 SmbOssoA["
            + CORTES_MAX + "];\nuniform vec4 SmbOssoB[" + CORTES_MAX + "];\n"
            + "uniform float SmbFrente;\nuniform float SmbPerfil[" + CORTES_MAX * GoreMalha.PERFIL + "];\nuniform vec4 SmbEstado;\nuniform mat4 SmbMatrizCorte[" + CORTES_MAX + "];\n"
            + "uniform vec4 SmbFeridas;\nuniform vec4 SmbFerida[12];\nuniform vec4 SmbFeridaDir[12];\nuniform vec4 SmbFeridaInfo[12];\n"
            + "uniform vec4 SmbFeridaEixo[12];\nuniform vec4 SmbFeridaForma[12];\nuniform vec4 SmbRasgo[" + RASGO / 4 + "];\n"
            + "float smbRasgo(int i)\n{\n\treturn SmbRasgo[i / 4][i - (i / 4) * 4];\n}\n\n"
            + "vec4 smbCorte(int c)\n{\n\treturn SmbCorte[c];\n}\n\n"
            + "vec4 smbCentro(int c)\n{\n\treturn SmbCentro[c];\n}\n\n"
            + "vec4 smbEstado()\n{\n\treturn SmbEstado;\n}\n\n"
            + "mat4 smbMatrizDoCorte(int c)\n{\n\treturn SmbMatrizCorte[c];\n}\n\n"
            + "vec4 smbOssoA(int c)\n{\n\treturn SmbOssoA[c];\n}\n\n"
            + "vec4 smbOssoB(int c)\n{\n\treturn SmbOssoB[c];\n}\n\n"
            + "float smbPerfil(int i)\n{\n\treturn SmbPerfil[i];\n}\n\n"
            + "vec4 smbFeridas()\n{\n\treturn SmbFeridas;\n}\n\n"
            + "vec4 smbFerida(int i)\n{\n\treturn SmbFerida[i];\n}\n\n"
            + "vec4 smbFeridaDir(int i)\n{\n\treturn SmbFeridaDir[i];\n}\n\n"
            + "vec4 smbFeridaInfo(int i)\n{\n\treturn SmbFeridaInfo[i];\n}\n\n"
            + "vec4 smbFeridaEixo(int i)\n{\n\treturn SmbFeridaEixo[i];\n}\n\n"
            + "vec4 smbFeridaForma(int i)\n{\n\treturn SmbFeridaForma[i];\n}\n\n";
    static final String MARCAS = "float smbSangue = 0.0;\nfloat smbDentro = 0.0;\nfloat smbBuraco = 0.0;\nfloat smbEnsopado = 0.0;\nvec4 smbMarca = vec4(0.0);\n"
            + "float smbModo = 0.0;\nfloat smbAspero = -1.0;\nvec2 smbInclina = vec2(0.0);\nfloat smbDistBorda = 1.0e9;\nfloat smbBordaDaTampa = 1.0e9;\n"
            + "vec3 smbRelevo = vec3(0.0);\nvec3 smbRelevoCav = vec3(0.0);\nfloat smbAsperoCav = 0.35;\nvec2 smbRelevoCerebro = vec2(0.0);\n\n";
    static final String LUZ_DO_JOGO = "vec3 smbLuz(vec3 n)\n{\n\tvec3 l = AmbientColour;\n"
            + "\tl += Light0Colour * max(dot(n, normalize(Light0Direction)), 0.0);\n"
            + "\tl += Light1Colour * max(dot(n, normalize(Light1Direction)), 0.0);\n"
            + "\tl += Light2Colour * max(dot(n, normalize(Light2Direction)), 0.0);\n"
            + "\tl += Light3Colour * max(dot(n, normalize(Light3Direction)), 0.0);\n"
            + "\tl += Light4Colour * max(dot(n, normalize(Light4Direction)), 0.0);\n"
            + "\treturn clamp(l, 0.0, 1.0);\n}\n\n"
            + "vec3 smbBrilhoDe(vec3 n, vec3 v, vec3 direcao, vec3 cor, float k)\n{\n"
            + "\tvec3 l = normalize(direcao);\n"
            + "\treturn cor * pow(max(dot(n, normalize(l + v)), 0.0), k) * step(0.0, dot(n, l));\n}\n\n"
            + "vec3 smbBrilho(vec3 n, float aspero)\n{\n\tif (aspero < 0.0)\n\t\treturn vec3(0.0);\n"
            + "\tvec3 v = normalize(smbVista.xyz);\n\tfloat k = mix(90.0, 6.0, aspero);\n"
            + "\tvec3 s = smbBrilhoDe(n, v, Light0Direction, Light0Colour, k) + smbBrilhoDe(n, v, Light1Direction, Light1Colour, k)\n"
            + "\t\t+ smbBrilhoDe(n, v, Light2Direction, Light2Colour, k) + smbBrilhoDe(n, v, Light3Direction, Light3Colour, k)\n"
            + "\t\t+ smbBrilhoDe(n, v, Light4Direction, Light4Colour, k);\n"
            + "\treturn s * (1.0 - aspero) * (1.0 - aspero) * 0.6;\n}\n\n";
    static final String COMUM_ANTES = """
            const vec3 SMB_DERME = vec3(0.549, 0.486, 0.424);
            const vec3 SMB_DERME_RASGADA = vec3(0.424, 0.361, 0.314);
            const vec3 SMB_GORDURA = vec3(0.533, 0.471, 0.282);
            const vec3 SMB_GORDURA_MIOLO = vec3(0.627, 0.557, 0.376);
            const vec3 SMB_FASCIA = vec3(0.478, 0.439, 0.376);
            const vec3 SMB_MUSCULO = vec3(0.345, 0.094, 0.094);
            const vec3 SMB_MUSCULO_SOMBRA = vec3(0.220, 0.031, 0.031);
            const vec3 SMB_MUSCULO_FIBRA = vec3(0.408, 0.157, 0.094);
            const vec3 SMB_MUSCULO_SECO = vec3(0.188, 0.063, 0.063);
            const vec3 SMB_SANGUE = vec3(0.165, 0.024, 0.024);
            const vec3 SMB_SANGUE_SECO = vec3(0.227, 0.047, 0.031);
            const vec3 SMB_OSSO = vec3(0.784, 0.737, 0.627);
            const vec3 SMB_OSSO_MANCHADO = vec3(0.549, 0.455, 0.345);
            const vec3 SMB_MEDULA = vec3(0.290, 0.094, 0.063);
            const vec3 SMB_CARTILAGEM = vec3(0.659, 0.627, 0.549);
            const vec3 SMB_VAZIO = vec3(0.071, 0.016, 0.016);
            const vec3 SMB_PULMAO = vec3(0.290, 0.188, 0.220);
            const vec3 SMB_ALCA = vec3(0.416, 0.314, 0.282);
            const vec3 SMB_ALCA_VERDE = vec3(0.353, 0.353, 0.282);
            const vec3 SMB_ENCEFALO = vec3(0.478, 0.416, 0.408);
            const vec3 SMB_SULCO = vec3(0.290, 0.227, 0.227);
            const vec3 SMB_DURA = vec3(0.353, 0.290, 0.251);
            const vec3 SMB_PODRE = vec3(0.227, 0.227, 0.157);

            vec2 smbAcaso(vec2 p)
            {
            	return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
            }

            vec3 smbCelula(vec2 p)
            {
            	vec2 base = floor(p);
            	vec2 f = p - base;
            	float d1 = 8.0;
            	float d2 = 8.0;
            	float qual = 0.0;
            	for (int j = -1; j <= 1; j++)
            	{
            		for (int i = -1; i <= 1; i++)
            		{
            			vec2 g = vec2(float(i), float(j));
            			vec2 o = smbAcaso(base + g);
            			float d = length(g + o - f);
            			if (d < d1)
            			{
            				d2 = d1;
            				d1 = d;
            				qual = o.x;
            			}
            			else if (d < d2)
            				d2 = d;
            		}
            	}
            	return vec3(d1, d2, qual);
            }

            vec3 smbCelulaV(vec2 p, out vec2 v)
            {
            	vec2 base = floor(p);
            	vec2 f = p - base;
            	float d1 = 8.0;
            	float d2 = 8.0;
            	float qual = 0.0;
            	v = vec2(0.0);
            	for (int j = -1; j <= 1; j++)
            	{
            		for (int i = -1; i <= 1; i++)
            		{
            			vec2 g = vec2(float(i), float(j));
            			vec2 o = smbAcaso(base + g);
            			vec2 r = f - g - o;
            			float d = length(r);
            			if (d < d1)
            			{
            				d2 = d1;
            				d1 = d;
            				qual = o.x;
            				v = r;
            			}
            			else if (d < d2)
            				d2 = d;
            		}
            	}
            	return vec3(d1, d2, qual);
            }

            vec2 smbDirecao(vec2 v)
            {
            	float n = length(v);
            	return n > 1.0e-6 ? v / n : vec2(0.0);
            }

            float smbRuido(float x)
            {
            	float a = floor(x);
            	float t = x - a;
            	t = t * t * (3.0 - 2.0 * t);
            	return mix(fract(sin(a * 127.1) * 43758.5453), fract(sin((a + 1.0) * 127.1) * 43758.5453), t) * 2.0 - 1.0;
            }

            float smbRaioDoCorte(vec2 p, int c)
            {
            	float caixa = (atan(p.y, p.x) + 3.14159265) * 2.54647909;
            	float r = 0.0;
            	for (int i = 0; i < 16; i++)
            	{
            		float d = abs(caixa - (float(i) + 0.5));
            		d = d < 8.0 ? d : 16.0 - d;
            		r += smbPerfil(c * 16 + i) * max(1.0 - d, 0.0);
            	}
            	return r;
            }

            const vec3 SMB_HEMATOMA = vec3(0.231, 0.110, 0.137);
            const vec3 SMB_VINHO_MOLHADO = vec3(0.36, 0.045, 0.06);
            const vec3 SMB_HEMATOMA_VELHO = vec3(0.290, 0.271, 0.173);
            const float SMB_PASSO_COSTELA = 0.0145;
            const float SMB_RAIO_COSTELA = 0.0035;
            const float SMB_TOPO_DA_FALHA = 0.036;
            const float SMB_TRECHO_DA_COSTELA = 0.0070;
            const float SMB_DORSO_DO_TORAX = 0.0203;
            const float SMB_PROCESSO_ESPINHOSO = 0.0029;
            const float SMB_FUNDO_DO_ESPINHOSO = 0.0174;
            const float SMB_MEIA_COLUNA = 0.0116;

            float smbDorsoDoTorax(float lateral)
            {
            	return mix(SMB_DORSO_DO_TORAX, 0.0087, smoothstep(0.016, 0.032, lateral));
            }

            const float SMB_DORSO_LOMBAR = 0.0261;
            const float SMB_ESPINHOSO_LOMBAR = 0.0029;
            const float SMB_FUNDO_DO_ESPINHOSO_LOMBAR = 0.0203;
            const float SMB_MEIA_VERTEBRA_LOMBAR = 0.0133;
            const float SMB_CANAL_LOMBAR = 0.0052;
            const float SMB_FUNDO_DO_CANAL_LOMBAR = 0.0087;
            const float SMB_CORPO_LOMBAR = 0.0186;
            const float SMB_PASSO_LOMBAR = 0.0215;
            const float SMB_PSOAS = 0.0116;

            float smbDorsoLombar(float lateral)
            {
            	return mix(SMB_DORSO_LOMBAR, 0.0116, smoothstep(0.023, 0.046, lateral));
            }

            const vec2 SMB_CORACAO = vec2(0.012, 0.695);
            const vec2 SMB_CORACAO_EIXO = vec2(0.707, -0.707);
            const vec2 SMB_CORACAO_RAIO = vec2(0.035, 0.025);

            vec4 smbSobre(vec4 baixo, vec4 cima)
            {
            	float a = cima.a + baixo.a * (1.0 - cima.a);
            	if (a <= 0.0)
            		return vec4(0.0);
            	return vec4((cima.rgb * cima.a + baixo.rgb * baixo.a * (1.0 - cima.a)) / a, a);
            }

            vec2 smbRuido2v(vec2 p)
            {
            	vec2 a = floor(p);
            	vec2 f = p - a;
            	f = f * f * (3.0 - 2.0 * f);
            	return mix(mix(smbAcaso(a), smbAcaso(a + vec2(1.0, 0.0)), f.x), mix(smbAcaso(a + vec2(0.0, 1.0)), smbAcaso(a + vec2(1.0, 1.0)), f.x), f.y);
            }

            float smbRuido2(vec2 p)
            {
            	return smbRuido2v(p).x;
            }

            vec3 smbEsmagado(vec3 cor, vec3 p)
            {
            	float brilho = smoothstep(0.72, 0.95, smbRuido2(vec2(p.x + p.z, p.y) * 210.0)) * 0.7;
            	vec3 vinho = mix(SMB_SANGUE * 0.85, SMB_VINHO_MOLHADO, brilho);
            	return mix(cor, vinho, 0.82);
            }

            float smbOnda(float ang, float semente)
            {
            	return 0.5 * sin(ang * 3.0 + semente * 5.0) + 0.3 * sin(ang * 7.0 + semente * 9.0) + 0.2 * sin(ang * 13.0 + semente * 2.0);
            }

            vec4 smbRegiao(float reg, float fem)
            {
            	if (reg < 0.5)
            		return vec4(0.00087, mix(0.0041, 0.0081, fem), 0.00029, 0.0064);
            	if (reg < 1.5)
            		return vec4(0.00070, mix(0.0023, 0.0041, fem), 0.00029, 0.0041);
            	if (reg < 2.5)
            		return vec4(0.00087, 0.0012, 0.00017, 0.0035);
            	if (reg < 3.5)
            		return vec4(0.00104, mix(0.0058, 0.0128, fem), 0.00087, 0.0078);
            	if (reg < 4.5)
            		return vec4(0.00093, mix(0.0035, 0.0058, fem), 0.00058, 0.0073);
            	if (reg < 5.5)
            		return vec4(0.00087, 0.0012, 0.00017, 0.0035);
            	if (reg < 6.5)
            		return vec4(0.00087, mix(0.0023, 0.0035, fem), 0.00029, 0.0044);
            	if (reg < 7.5)
            		return vec4(0.00116, mix(0.0046, 0.0070, fem), 0.00058, 0.0060);
            	if (reg < 8.5)
            		return vec4(0.00116, mix(0.0087, 0.0145, fem), 0.00058, 0.0075);
            	if (reg < 9.5)
            		return vec4(0.00116, mix(0.0116, 0.0174, fem), 0.00058, 0.0090);
            	return vec4(0.0029, 0.0, 0.0, 0.0035);
            }

            float smbCortical(float reg)
            {
            	if (reg < 0.5)
            		return 0.0023;
            	if (reg < 1.5)
            		return 0.0017;
            	if (reg < 2.5)
            		return 0.0012;
            	if (reg < 3.5)
            		return 0.0035;
            	if (reg < 4.5)
            		return 0.0029;
            	return 0.0012;
            }

            float smbCurvaDaCostela(float lateral)
            {
            	return 0.30 * abs(lateral) + 8.0 * lateral * lateral;
            }

            float smbDesvioDaCostela(float k, float semente)
            {
            	return 0.32 * (smbAcaso(vec2(k, semente * 7.31)).y - 0.5);
            }

            float smbFilmeDeSangue(float s, float altura, float semente)
            {
            	float n = smbRuido2(vec2(s / 0.012, altura * 3.0 + semente * 1.3));
            	return smoothstep(0.55, 0.80, 0.6 * n + 0.35 * clamp(-altura, -1.0, 1.0) + 0.10);
            }

            float smbTecido(float reg, float fem, float delta, vec3 p, float ax, vec3 frente, vec3 fora, float pele, vec3 onda, vec2 corpo)
            {
            	vec4 c = smbRegiao(reg, fem);
            	if (reg > 9.5)
            	{
            		if (delta < c.x)
            			return 0.0;
            		float e = delta - c.x;
            		if (e < c.w * 0.25 || (e > c.w * 0.75 && e < c.w))
            			return 4.0;
            		if (e < c.w)
            			return 12.0;
            		if (e < c.w + 0.0003)
            			return 11.0;
            		return 10.0;
            	}
            	float x1 = c.x * (1.0 + 0.50 * onda.x);
            	if (delta < x1)
            		return 0.0;
            	float x2 = x1 + c.y * (1.0 + 0.60 * onda.y);
            	if (delta < x2)
            		return 1.0;
            	if (delta < x2 + c.z)
            		return 2.0;
            	float rho = length(p);
            	float naFrente = dot(p, frente);
            	float m = delta - c.x - c.y - c.z;
            	if (reg > 0.5 && reg < 1.5)
            	{
            		float d1 = length(p - frente * 0.0068);
            		float d2 = length(p + frente * 0.0068);
            		if (d1 < 0.0041)
            			return d1 < 0.0024 ? 5.0 : 4.0;
            		if (d2 < 0.0038)
            			return d2 < 0.0021 ? 5.0 : 4.0;
            		return 3.0;
            	}
            	if (reg > 3.5 && reg < 4.5)
            	{
            		float d3 = length(p - (fora * 0.0099 - frente * 0.0087));
            		if (d3 < 0.0038)
            			return d3 < 0.0021 ? 5.0 : 4.0;
            	}
            	if (reg > 5.5 && reg < 6.5 && naFrente > 0.0)
            	{
            		float d4 = length(p - frente * (pele - 0.0139));
            		if (d4 < 0.0052)
            			return d4 < 0.0040 ? 7.0 : 6.0;
            	}
            	if (reg > 6.5 && reg < 7.5 && naFrente > -0.3 * rho)
            	{
            		if (m < 0.0087 * (1.0 + 0.45 * onda.z))
            			return 3.0;
            		if (m < 0.0157)
            			return length(vec2(mod(ax, SMB_PASSO_COSTELA) - 0.5 * SMB_PASSO_COSTELA, m - 0.0122)) < SMB_RAIO_COSTELA ? 4.0 : 13.0;
            		vec2 hc = corpo - SMB_CORACAO;
            		vec2 ha = vec2(dot(hc, SMB_CORACAO_EIXO), dot(hc, vec2(-SMB_CORACAO_EIXO.y, SMB_CORACAO_EIXO.x))) / SMB_CORACAO_RAIO;
            		return length(ha) < 1.0 + 0.10 * onda.x && m > 0.0175 ? 14.0 : 8.0;
            	}
            	if (reg > 6.5 && reg < 7.5)
            	{
            		float lateral = sqrt(max(rho * rho - naFrente * naFrente, 0.0));
            		float vao = mod(ax, SMB_PASSO_COSTELA);
            		if (lateral < SMB_PROCESSO_ESPINHOSO && m < SMB_FUNDO_DO_ESPINHOSO && vao < 0.6 * SMB_PASSO_COSTELA)
            			return 4.0;
            		float dorso = smbDorsoDoTorax(lateral) * (1.0 + 0.45 * onda.z);
            		if (m < dorso)
            			return 3.0;
            		if (lateral < SMB_MEIA_COLUNA)
            			return 4.0;
            		if (m < dorso + 0.0070)
            			return length(vec2(vao - 0.5 * SMB_PASSO_COSTELA, m - dorso - 0.0035)) < SMB_RAIO_COSTELA ? 4.0 : 13.0;
            		return 8.0;
            	}
            	if (reg > 7.5 && reg < 8.5 && naFrente > -0.3 * rho)
            		return m > 0.0064 * (1.0 + 0.45 * onda.z) ? 9.0 : 3.0;
            	if (reg > 7.5 && reg < 8.5)
            	{
            		float lateral = sqrt(max(rho * rho - naFrente * naFrente, 0.0));
            		float vao = mod(ax, SMB_PASSO_LOMBAR);
            		if (lateral < SMB_ESPINHOSO_LOMBAR && m < SMB_FUNDO_DO_ESPINHOSO_LOMBAR && vao < 0.68 * SMB_PASSO_LOMBAR)
            			return 4.0;
            		float dorso = smbDorsoLombar(lateral) * (1.0 + 0.45 * onda.z);
            		bool coluna = lateral < SMB_MEIA_VERTEBRA_LOMBAR;
            		if (m < dorso - (coluna ? 0.0029 : 0.0))
            			return 3.0;
            		if (coluna)
            		{
            			if (m < dorso)
            				return 4.0;
            			if (lateral < SMB_CANAL_LOMBAR && m < dorso + SMB_FUNDO_DO_CANAL_LOMBAR)
            				return 11.0;
            			if (m < dorso + SMB_FUNDO_DO_CANAL_LOMBAR + SMB_CORPO_LOMBAR)
            				return vao < 0.27 * SMB_PASSO_LOMBAR ? 6.0 : 4.0;
            			return 9.0;
            		}
            		return m < dorso + SMB_PSOAS ? 3.0 : 9.0;
            	}
            	if (reg > 8.5 && reg < 9.5)
            	{
            		if (m > 0.023 * (1.0 + 0.25 * onda.z) && m < 0.0276 * (1.0 + 0.25 * onda.z))
            			return 4.0;
            		return m >= 0.0276 ? 9.0 : 3.0;
            	}
            	float cortical = smbCortical(reg);
            	if (rho < c.w - cortical)
            		return 5.0;
            	if (rho < c.w)
            		return 4.0;
            	return 3.0;
            }

            float smbGiro(vec2 c)
            {
            	vec2 p = c / 0.0026;
            	p += 0.9 * vec2(sin(p.y * 0.83 + 1.3), sin(p.x * 0.71 + 2.1));
            	return sin(p.x + 1.7 * sin(p.y * 0.57)) * cos(p.y * 1.13 + 1.4 * sin(p.x * 0.61));
            }

            vec3 smbEncefalo(vec2 c)
            {
            	float s = smbGiro(c);
            	float alto = smoothstep(0.05, 0.75, abs(s));
            	vec3 cor = mix(SMB_SULCO * 0.8, mix(SMB_ENCEFALO, SMB_MUSCULO_FIBRA, 0.15) * 1.22, alto);
            	cor = mix(cor, SMB_SANGUE, (1.0 - smoothstep(0.0, 0.14, abs(s))) * 0.8);
            	return cor * (0.72 + 0.28 * alto);
            }

            vec2 smbGiroRelevo(vec2 c)
            {
            	float passo = 0.00035;
            	float s0 = abs(smbGiro(c));
            	return vec2(abs(smbGiro(c + vec2(passo, 0.0))) - s0, abs(smbGiro(c + vec2(0.0, passo))) - s0) / passo * 0.0009;
            }
            vec3 smbCorTecido(float t, vec2 c, float podre)
            {
            	vec3 cor = SMB_VAZIO;
            	if (t < 0.5)
            		cor = SMB_DERME;
            	else if (t < 1.5)
            	{
            		vec3 b = smbCelula(c / 0.0035);
            		cor = mix(SMB_GORDURA, SMB_GORDURA_MIOLO, smoothstep(0.05, 0.4, b.y - b.x) * b.z);
            	}
            	else if (t < 2.5)
            		cor = SMB_FASCIA;
            	else if (t < 3.5)
            	{
            		vec3 f = smbCelula(vec2(c.x / 0.006, c.y / 0.0012));
            		cor = mix(SMB_MUSCULO_SOMBRA, SMB_MUSCULO, f.z);
            		cor = mix(cor, SMB_MUSCULO_FIBRA, (1.0 - smoothstep(0.02, 0.10, f.y - f.x)) * 0.6);
            		cor = mix(cor, SMB_MUSCULO_FIBRA, 0.15 * (1.0 - podre));
            	}
            	else if (t < 4.5)
            		cor = mix(SMB_OSSO, SMB_OSSO_MANCHADO, smbCelula(c / 0.002).z * 0.4);
            	else if (t < 5.5)
            		cor = SMB_MEDULA;
            	else if (t < 6.5)
            		cor = SMB_CARTILAGEM;
            	else if (t < 7.5)
            		cor = SMB_VAZIO;
            	else if (t < 8.5)
            	{
            		vec3 l = smbCelula(c / 0.0015);
            		cor = mix(SMB_PULMAO * 0.55, SMB_PULMAO * 1.05, smoothstep(0.0, 0.3, l.y - l.x));
            		cor = mix(cor, SMB_SANGUE * 1.3, 0.45 * smoothstep(0.5, 0.9, smbCelula(c / 0.004).z));
            	}
            	else if (t < 9.5)
            	{
            		vec3 a = smbCelula(c / 0.006);
            		cor = mix(SMB_ALCA, SMB_ALCA_VERDE, a.z) * (0.6 + 0.4 * smoothstep(0.0, 0.2, a.y - a.x));
            	}
            	else if (t < 10.5)
            		cor = smbEncefalo(c);
            	else if (t < 11.5)
            		cor = SMB_DURA;
            	else if (t < 12.5)
            		cor = mix(SMB_OSSO * 0.8, SMB_MEDULA, smoothstep(0.3, 0.6, smbCelula(c / 0.0008).x));
            	else if (t < 13.5)
            		cor = mix(SMB_VAZIO, SMB_SANGUE, 0.35);
            	else
            	{
            		vec3 m = smbCelula(c / 0.004);
            		cor = mix(SMB_MUSCULO_SOMBRA * 0.85, SMB_MUSCULO * 0.8, 0.30 + 0.45 * m.z);
            		cor = mix(cor, SMB_SANGUE * 0.7, (1.0 - smoothstep(0.0, 0.08, m.y - m.x)) * 0.55);
            	}
            	return mix(mix(cor, cor * 0.8, podre), SMB_PODRE, 0.15 * podre);
            }

            float smbContorno(float ang, float semente)
            {
            	vec2 circulo = vec2(cos(ang), sin(ang));
            	float grande = smbRuido2(circulo * 0.9 + vec2(semente * 3.1, semente * 1.7)) * 2.0 - 1.0;
            	float medio = smbRuido2(circulo * 3.2 + vec2(semente * 5.3, 2.9)) * 2.0 - 1.0;
            	float fino = 1.0 - 2.0 * abs(smbRuido2(circulo * 11.0 + vec2(1.3, semente * 7.7)) * 2.0 - 1.0);
            	float rasgo = 1.0 - 2.0 * abs(smbRuido2(circulo * 23.0 + vec2(semente * 4.1, 8.3)) * 2.0 - 1.0);
            	float cortes = smbRuido2(circulo * 6.0 + vec2(semente * 2.2, 5.1));
            	return 0.40 * grande + 0.30 * medio + 0.16 * fino + 0.07 * rasgo - 0.65 * smoothstep(0.62, 0.92, cortes);
            }

            float smbContornoSuave(float ang, float semente)
            {
            	vec2 circulo = vec2(cos(ang), sin(ang));
            	return 0.40 * (smbRuido2(circulo * 0.9 + vec2(semente * 3.1, semente * 1.7)) * 2.0 - 1.0)
            		+ 0.30 * (smbRuido2(circulo * 3.2 + vec2(semente * 5.3, 2.9)) * 2.0 - 1.0);
            }

            float smbLarguraDaBorda(float ang, float semente, float minima, float faixa)
            {
            	return minima + faixa * smbRuido2(vec2(cos(ang), sin(ang)) * 2.4 + vec2(semente * 4.7, 3.3));
            }

            float smbBoca(float nivel, float tipo)
            {
            	if (nivel < 0.15 || (tipo > 2.5 && nivel < 0.45))
            		return 0.0;
            	return mix(0.35, 0.85, smoothstep(0.15, 1.0, nivel));
            }

            vec4 smbOsso(vec3 o, vec3 v, vec3 u, vec3 d, float raio, float cortical, float partir, float semente, float limite)
            {
            	float a0 = dot(o, u);
            	float av = dot(v, u);
            	vec3 p0 = o - u * a0;
            	vec3 pv = v - u * av;
            	float qa = dot(pv, pv);
            	float qb = 2.0 * dot(p0, pv);
            	float qc = dot(p0, p0) - raio * raio;
            	float disc = qb * qb - 4.0 * qa * qc;
            	if (qa < 1.0e-14 || disc < 0.0)
            		return vec4(0.0, 0.0, 0.0, -1.0);
            	float s = sqrt(disc);
            	float t1 = (-qb - s) / (2.0 * qa);
            	float t2 = (-qb + s) / (2.0 * qa);
            	if (t1 <= 0.0 || t1 >= limite)
            		return vec4(0.0, 0.0, 0.0, -1.0);
            	vec3 e1 = d - u * dot(d, u);
            	e1 = length(e1) > 1.0e-4 ? normalize(e1) : normalize(cross(u, vec3(0.0, 0.0, 1.0)));
            	vec3 e2 = cross(u, e1);
            	vec3 p = o + v * t1;
            	float ax = dot(p, u);
            	vec3 n = (p - u * ax) / raio;
            	float ang = atan(dot(n, e2), dot(n, e1));
            	float luz = max(dot(n, e1), 0.0);
            	float vao = partir * (1.0 + 0.40 * smbOnda(ang, semente));
            	float vaoMinimo = partir * 0.5;
            	if (abs(ax) >= vao)
            	{
            		float m = smbRuido2(vec2(ax / 0.0025, ang * 1.4) + vec2(semente * 2.0, 0.0));
            		vec3 cor = mix(SMB_OSSO, SMB_OSSO_MANCHADO, 0.35 + 0.45 * m);
            		cor = mix(cor, SMB_SANGUE_SECO, 0.50 * smoothstep(0.6, 0.85, m));
            		cor = mix(cor, SMB_SANGUE * 0.8, 0.45 * (1.0 - smoothstep(0.0, 0.45, luz)));
            		if (partir > 0.0)
            			cor = mix(cor, SMB_SANGUE, 0.6 * (1.0 - smoothstep(vao, vao * 1.6, abs(ax))));
            		return vec4(cor * (0.22 + 0.78 * luz) + vec3(0.10, 0.09, 0.08) * pow(luz, 12.0), t1);
            	}
            	if (abs(ax) > vaoMinimo)
            		return vec4(mix(SMB_OSSO * 0.85, SMB_SANGUE_SECO, 0.35) * (0.45 + 0.40 * luz), t1);
            	if (abs(av) > 1.0e-9)
            	{
            		float tc = ((av > 0.0 ? vaoMinimo : -vaoMinimo) - a0) / av;
            		if (tc > t1 && tc < t2 && tc < limite)
            		{
            			vec3 pc = o + v * tc;
            			vec3 r = pc - u * dot(pc, u);
            			vec2 rc = vec2(dot(r, e1), dot(r, e2));
            			vec3 cel = smbCelula(rc / 0.0008);
            			vec3 medula = mix(SMB_MEDULA * 0.5, SMB_MEDULA * 1.2 + SMB_OSSO * 0.08, smoothstep(0.05, 0.3, cel.y - cel.x));
            			float borda = length(rc) + 0.0004 * smbOnda(atan(rc.y, rc.x), semente + 1.0);
            			vec3 cor = mix(medula, SMB_OSSO * 0.9, smoothstep(raio - cortical - 0.0003, raio - cortical + 0.0003, borda));
            			return vec4(cor * 0.75, tc);
            		}
            	}
            	return vec4(0.0, 0.0, 0.0, -1.0);
            }

            vec4 smbCostelas(vec3 o, vec3 v, vec3 uc, vec3 d, float zc, float fase, float limite, float semente, float topo, float lateral0,
            	float quebradas, float estilhaco, float sujeira)
            {
            	float zv = dot(v, d);
            	if (zv > -1.0e-9)
            		return vec4(0.0, 0.0, 0.0, -1.0);
            	vec3 lado = normalize(cross(uc, d));
            	float z0 = dot(o, d);
            	float tc = (zc - z0) / zv;
            	if (tc <= 0.0)
            		return vec4(0.0, 0.0, 0.0, -1.0);
            	float x0 = dot(o, uc) - fase - smbCurvaDaCostela(lateral0 + o.x + v.x * tc);
            	float xv = dot(v, uc);
            	float s0 = dot(o + v * tc, lado);
            	float k0 = floor((x0 + xv * tc) / SMB_PASSO_COSTELA);
            	float fragmentar = smoothstep(0.45, 0.9, estilhaco);
            	float melhor = limite;
            	vec2 normal = vec2(0.0);
            	float quebra = 0.0;
            	float ponta = 0.0;
            	float largura = SMB_RAIO_COSTELA;
            	float qual = 0.0;
            	for (int j = -1; j <= 1; j++)
            	{
            		float k = k0 + float(j);
            		vec2 h = smbAcaso(vec2(k, semente * 7.31));
            		vec2 h2 = smbAcaso(vec2(k + 17.3, semente * 3.17));
            		float trecho = SMB_TRECHO_DA_COSTELA * (1.0 + 0.85 * fract(h.x * 17.3));
            		float giro = fract(h2.y * 7.9) * 3.0;
            		vec2 hf = smbAcaso(vec2(floor(s0 / trecho + giro) + k * 13.1, semente * 5.7));
            		if (hf.x < 0.25 * fragmentar)
            			continue;
            		float solto = fragmentar * step(0.6, hf.x);
            		float raio = SMB_RAIO_COSTELA * (0.72 + 0.45 * h.x) * (0.80 + 0.40 * smbRuido2(vec2(s0 / 0.008, k * 5.1 + semente)));
            		float onda = (smbRuido2(vec2(s0 / 0.011, k * 2.3 + semente)) - 0.5) * 0.3 * SMB_PASSO_COSTELA;
            		float px = x0 - (k + 0.5 + smbDesvioDaCostela(k, semente)) * SMB_PASSO_COSTELA - onda - solto * (fract(hf.y * 9.7) - 0.5) * SMB_RAIO_COSTELA * 3.0;
            		float pz = z0 - (zc + (h2.x - 0.5) * SMB_RAIO_COSTELA * 0.7 - solto * SMB_RAIO_COSTELA * (0.6 + 2.0 * hf.y));
            		float qa = xv * xv + zv * zv;
            		float qb = 2.0 * (px * xv + pz * zv);
            		float qc = px * px + pz * pz - raio * raio;
            		float disc = qb * qb - 4.0 * qa * qc;
            		if (disc < 0.0)
            			continue;
            		float tt = (-qb - sqrt(disc)) / (2.0 * qa);
            		if (tt <= 0.0 || tt >= melhor)
            			continue;
            		vec2 nn = vec2(px + xv * tt, pz + zv * tt) / raio;
            		float s = dot(o + v * tt, lado);
            		float u = fract(s / trecho + giro);
            		float vaoDoTrecho = fragmentar * (0.15 + 0.50 * fract(hf.y * 5.3) + 0.10 * abs(nn.x));
            		if (u < vaoDoTrecho)
            			continue;
            		float partida = h2.y < quebradas ? 1.0 : 0.0;
            		float ponta1 = (fract(h2.y * 13.7) - 0.5) * topo * 0.9;
            		float ponta2 = (fract(h2.y * 31.1) - 0.5) * topo * 0.9;
            		float ponta3 = (fract(h.y * 23.9) - 0.5) * topo * 0.9;
            		float vao = min(topo, SMB_TOPO_DA_FALHA) * (0.10 + 0.22 * fract(h.x * 29.3))
            			* (1.0 + 0.35 * (smbRuido2(vec2(s / 0.002, k * 3.1)) * 2.0 - 1.0)) * (1.0 + 0.35 * estilhaco);
            		float bisel = raio * estilhaco * (1.6 + 1.4 * fract(h2.x * 7.7)) * (abs(nn.x) + 0.5 * nn.x * sign(fract(h.y * 3.3) - 0.5));
            		float falha2 = fract(h.x * 5.3) < estilhaco ? 1.0 : 0.0;
            		float falha3 = fract(h.x * 8.9) < 0.6 * estilhaco ? 1.0 : 0.0;
            		float perto1 = abs(s - ponta1);
            		float perto2 = falha2 > 0.5 ? abs(s - ponta2) / 0.8 : 1.0e9;
            		float perto3 = falha3 > 0.5 ? abs(s - ponta3) / 0.6 : 1.0e9;
            		float pertoDaFalha = min(perto1, min(perto2, perto3)) - bisel;
            		if (partida > 0.5 && pertoDaFalha < vao)
            			continue;
            		melhor = tt;
            		largura = raio;
            		normal = nn;
            		qual = k;
            		quebra = partida * (1.0 - smoothstep(vao, vao * 1.6 + 0.002, pertoDaFalha));
            		ponta = max(quebra, fragmentar * max(1.0 - smoothstep(0.0, 0.10, u - vaoDoTrecho), smoothstep(0.90, 1.0, u)));
            	}
            	if (melhor < limite)
            	{
            		vec3 p = o + v * melhor;
            		float sv = dot(p, lado);
            		float m = smbRuido2(vec2(sv / 0.003, normal.x * 2.0));
            		vec3 osso = mix(SMB_OSSO, SMB_OSSO_MANCHADO, 0.30 + 0.40 * m);
            		osso = mix(osso, SMB_SANGUE_SECO, 0.45 * smoothstep(0.55, 0.8, m));
            		vec3 cor = mix(osso, SMB_SANGUE * 0.9, 0.75 * quebra);
            		float n1 = smbRuido2(vec2(sv / 0.005, qual * 1.7 + semente));
            		float n2 = smbRuido2(vec2(sv / 0.0015, normal.x * 3.0 + qual));
            		vec3 sujo = mix(SMB_OSSO_MANCHADO * 0.75, SMB_MUSCULO * 0.95, n2);
            		sujo = mix(sujo, SMB_SANGUE_SECO * 1.3, 0.5 * smoothstep(0.45, 0.85, n1));
            		float limpo = max(ponta, smoothstep(0.64, 0.78, n1));
            		cor = mix(cor, mix(sujo, osso * 0.85, limpo), sujeira);
            		cor = mix(cor, SMB_SANGUE * 0.75, 0.75 * smbFilmeDeSangue(sv, dot(p, uc) / max(topo, 1.0e-4), semente) * sujeira);
            		return vec4(cor * (0.28 + 0.72 * max(normal.y, 0.0)) * (0.85 + 0.15 * largura / SMB_RAIO_COSTELA), melhor);
            	}
            	if (tc < limite)
            	{
            		vec3 pp = o + v * tc;
            		float s = dot(pp, lado);
            		float x = x0 + xv * tc;
            		float r = length(pp - d * dot(pp, d)) / max(topo, 1.0e-4);
            		float rasgo = smbRuido2(vec2(s / 0.004, x / 0.003) + vec2(semente * 2.3, 1.7));
            		if (rasgo + 0.5 * (r - 0.35) > 0.32 + 0.40 * estilhaco)
            		{
            			float fibra = smbRuido2(vec2(s / 0.0012, x / 0.0004));
            			vec3 cor = mix(SMB_MUSCULO_SOMBRA * 0.55, SMB_MUSCULO * 0.6, fibra);
            			cor = mix(cor, SMB_SANGUE * 0.8, 0.4) * (0.75 + 0.45 * estilhaco);
            			cor = mix(cor, SMB_SANGUE * 0.75, 0.75 * smbFilmeDeSangue(s, dot(pp, uc) / max(topo, 1.0e-4), semente) * sujeira);
            			return vec4(cor, tc);
            		}
            	}
            	return vec4(0.0, 0.0, 0.0, -1.0);
            }

            vec3 smbCranio(vec2 q, float rho, float furo, float ang, float semente)
            {
            	vec3 placa = smbCelula(q / 0.0065 + vec2(semente * 3.7, 1.3));
            	vec3 cor = mix(SMB_OSSO * 0.94, SMB_CARTILAGEM, 0.30 * placa.z) * (0.88 + 0.16 * placa.z);
            	float perto = 1.0 - smoothstep(furo, furo * 1.3, rho);
            	float trinca = (1.0 - smoothstep(0.015, 0.045, placa.y - placa.x)) * perto;
            	float raio = (1.0 - smoothstep(0.0, 0.05, abs(sin(ang * 2.0 + semente * 3.0 + 0.25 * sin(rho / 0.004 + semente))))) * 0.7;
            	trinca = max(trinca, raio * (1.0 - smoothstep(furo, furo * (1.35 + 0.2 * smbOnda(ang, semente + 2.0)), rho)));
            	cor = mix(cor, SMB_SANGUE_SECO * 0.6, trinca * 0.9);
            	float mancha = smbRuido2(q / 0.004 + vec2(1.9, semente));
            	cor = mix(cor, SMB_SANGUE_SECO, 0.35 * smoothstep(0.6, 0.8, mancha));
            	return mix(cor, SMB_SANGUE, 0.65 * (1.0 - smoothstep(furo, furo * 1.25, rho)));
            }

            vec4 smbOlhoNaCavidade(vec3 raio, float fem, float semente, inout float tOlho)
            {
            	vec4 achado = vec4(0.0);
            	float r = mix(0.0076, 0.0072, fem);
            	for (int k = 0; k < 2; k++)
            	{
            		vec3 e = vec3((k == 0 ? 1.0 : -1.0) * mix(0.0210, 0.0195, fem), mix(0.911, 0.902, fem), mix(-0.0300, -0.0283, fem));
            		vec3 oc = smbPos - e;
            		float a = dot(raio, raio);
            		float bb = dot(oc, raio);
            		float cc = dot(oc, oc) - r * r;
            		float disc = bb * bb - a * cc;
            		if (disc <= 0.0)
            			continue;
            		float te = (-bb - sqrt(disc)) / a;
            		if (te >= tOlho || (te <= 0.0 && cc >= 0.0))
            			continue;
            		tOlho = te;
            		vec3 n = (smbPos + raio * te - e) / r;
            		float frente = dot(n, vec3(0.0, 0.0, -1.0));
            		vec2 q = n.xy * 3.0 + vec2(float(k) * 5.0, semente);
            		vec3 cor = mix(vec3(0.74, 0.64, 0.45), vec3(0.70, 0.52, 0.40), 0.45 * smbRuido2(q * 2.0));
            		float veia = 1.0 - smoothstep(0.0, 0.07, abs(smbRuido2(q * 3.0) - 0.5));
            		cor = mix(cor, SMB_SANGUE * 1.5, veia * 0.8 * (1.0 - smoothstep(0.80, 0.92, frente)));
            		cor = mix(cor, mix(SMB_SANGUE * 1.3, SMB_SANGUE_SECO, 0.4), 0.30 * (1.0 - smoothstep(0.70, 0.90, frente)));
            		cor = mix(cor, mix(vec3(0.40, 0.36, 0.30), vec3(0.58, 0.57, 0.53), 0.5), smoothstep(0.915, 0.93, frente));
            		cor = mix(cor, vec3(0.12, 0.10, 0.10), smoothstep(0.984, 0.990, frente));
            		float escorre = smoothstep(0.50, 0.80, smbRuido2(vec2(n.x * 11.0 + float(k) * 3.0, n.z * 1.4 + semente)));
            		cor = mix(cor, SMB_SANGUE * 1.05, escorre * 0.75);
            		float tecido = clamp((1.0 - smoothstep(0.20, 0.62, frente)) * 0.95 + smoothstep(0.50, 0.72, smbRuido2(n.xy * 2.6 + vec2(float(k) * 2.0, semente))) * 0.8, 0.0, 1.0);
            		vec3 coagulo = mix(SMB_MUSCULO_SOMBRA * 1.2, SMB_SANGUE_SECO * 0.8, smbRuido2(q * 4.0));
            		cor = mix(cor, coagulo, tecido);
            		vec2 grao = smbRuido2v(q * 6.0) - 0.5;
            		smbRelevoCav = normalize(n + vec3(grao, 0.0) * mix(0.15, 0.9, tecido));
            		smbAsperoCav = mix(mix(0.26, 0.17, escorre), 0.62, tecido);
            		achado = vec4(cor, 1.0);
            	}
            	return achado;
            }
            vec4 smbCavidade(vec3 a, vec3 d, vec3 g, vec3 h, float esticar, float topo, float nivel, float tipo, vec4 eixo, float pele, float semente,
            	float energia)
            {
            	vec3 raio = smbOlho.w > 0.5 ? smbPos - smbOlho.xyz : smbOlho.xyz;
            	float dz = dot(raio, d);
            	if (dz >= 0.0)
            		return vec4(0.0);
            	vec3 u = eixo.xyz;
            	float reg = floor(eixo.w * 0.5 + 0.01);
            	float fem = mod(smbFeridas().w, 2.0) > 0.5 ? 1.0 : 0.0;
            	float podre = clamp((floor(smbFeridas().w * 0.5 + 0.01) - 1.0) * 0.5, 0.0, 1.0);
            	vec3 frente = vec3(0.0, 0.0, -1.0) - u * (-u.z);
            	frente = length(frente) > 1.0e-4 ? normalize(frente) : vec3(1.0, 0.0, 0.0);
            	vec3 foraX = vec3(mod(eixo.w, 2.0) > 0.5 ? -1.0 : 1.0, 0.0, 0.0);
            	vec3 fora = foraX - u * dot(foraX, u) - frente * dot(foraX, frente);
            	fora = length(fora) > 1.0e-4 ? normalize(fora) : cross(u, frente);
            	vec4 c = smbRegiao(reg, fem);
            	float osso1 = reg < 6.5 ? c.w : 0.0;
            	vec3 centro1 = vec3(0.0);
            	float osso2 = 0.0;
            	vec3 centro2 = vec3(0.0);
            	float b1 = c.x;
            	float b2 = c.x + c.y + c.z;
            	float b3 = pele - c.w;
            	float b4 = b3 + 1.1 * c.w;
            	if (reg > 9.5)
            	{
            		b2 = c.x * 0.5;
            		b3 = c.x;
            		b4 = c.x + c.w;
            	}
            	else if (reg > 0.5 && reg < 1.5)
            	{
            		osso1 = 0.0041;
            		centro1 = frente * 0.0068;
            		osso2 = 0.0038;
            		centro2 = -frente * 0.0068;
            		b3 = pele - 0.0109;
            		b4 = b3 + 0.0045;
            	}
            	else if (reg > 3.5 && reg < 4.5)
            	{
            		osso2 = 0.0038;
            		centro2 = fora * 0.0099 - frente * 0.0087;
            	}
            	else if (reg > 6.5 && reg < 7.5)
            	{
            		float atras = -dot(d, frente);
            		b3 = b2 + (atras < 0.3 ? 0.0087 : smbDorsoDoTorax(pele * sqrt(max(1.0 - atras * atras, 0.0))));
            		b4 = b3 + 0.0070;
            	}
            	else if (reg > 7.5 && reg < 8.5)
            	{
            		float atras = -dot(d, frente);
            		b3 = b2 + (atras < 0.3 ? 0.0064 : smbDorsoLombar(pele * sqrt(max(1.0 - atras * atras, 0.0))));
            		b4 = b3 + (atras < 0.3 ? 0.0100 : SMB_FUNDO_DO_CANAL_LOMBAR);
            	}
            	else if (reg > 8.5 && reg < 9.5)
            	{
            		b3 = b2 + 0.0230;
            		b4 = b3 + 0.0046;
            	}
            	b3 = max(b3, b2 + 0.0010);
            	b4 = max(b4, b3 + 0.0010);
            	float maisFundo = reg > 9.5 ? b4 + 0.009 : max(b4 + 0.004, pele * 0.9);
            	float prof = nivel < 0.30 ? mix(0.0, b1, (nivel - 0.15) / 0.15)
            		: nivel < 0.45 ? mix(b1, b2, (nivel - 0.30) / 0.15)
            		: nivel < 0.70 ? mix(b2, b3, (nivel - 0.45) / 0.25)
            		: nivel < 0.90 ? mix(b3, b4, (nivel - 0.70) / 0.20)
            		: mix(b4, maisFundo, (nivel - 0.90) / 0.10);
            	if (tipo > 2.5 && reg < 9.5)
            		prof *= 0.6;
            	if (prof <= 0.0)
            		return vec4(0.0);
            	float fundo = tipo < 0.5 ? 0.45 : tipo < 1.5 ? 0.3 : tipo < 2.5 ? 0.55 : 0.75;
            	float giro = semente * 10.166;
            	vec2 inclina = vec2(cos(giro), sin(giro)) * topo * (0.25 + 0.25 * fract(semente * 2.39));
            	vec3 o = smbPos - a;
            	vec3 l0 = vec3(dot(o, g) / esticar, dot(o, h), pele);
            	vec3 l1 = vec3(dot(raio, g) / esticar, dot(raio, h), dz);
            	vec3 lq = vec3(l1.xy + inclina * (l1.z / prof), l1.z);
            	float zb = pele - prof;
            	float k1 = (topo - topo * fundo) / prof;
            	float k0 = topo * fundo - k1 * zb;
            	float ra = k0 + k1 * l0.z;
            	float qa = lq.x * lq.x + lq.y * lq.y - k1 * k1 * lq.z * lq.z;
            	float qb = 2.0 * (l0.x * lq.x + l0.y * lq.y - k1 * lq.z * ra);
            	float qc = l0.x * l0.x + l0.y * l0.y - ra * ra;
            	float t = -1.0;
            	if (abs(qa) > 1.0e-12)
            	{
            		float disc = qb * qb - 4.0 * qa * qc;
            		if (disc >= 0.0)
            		{
            			float s = sqrt(disc);
            			t = max((-qb - s) / (2.0 * qa), (-qb + s) / (2.0 * qa));
            		}
            	}
            	else if (abs(qb) > 1.0e-12)
            		t = -qc / qb;
            	bool noFundo = false;
            	if (t <= 0.0 || l0.z + t * l1.z < zb)
            	{
            		t = (zb - l0.z) / l1.z;
            		noFundo = true;
            	}
            	vec3 base = g * (l0.x * esticar) + h * l0.y + d * l0.z;
            	float partir = tipo < 2.5 ? topo * fundo * 0.5 * smoothstep(0.9, 1.0, nivel) : 0.0;
            	vec4 achado = vec4(0.0, 0.0, 0.0, -1.0);
            	if (osso1 > 0.0)
            		achado = smbOsso(base - centro1, raio, u, d, osso1, smbCortical(reg), partir, semente, t);
            	if (osso2 > 0.0)
            	{
            		vec4 outro = smbOsso(base - centro2, raio, u, d, osso2, 0.0017, partir, semente + 0.5, achado.a > 0.0 ? achado.a : t);
            		if (outro.a > 0.0)
            			achado = outro;
            	}
            	vec3 uc = u;
            	float fase = 0.0;
            	if (reg > 6.5 && reg < 7.5)
            	{
            		uc = normalize(u + normalize(cross(u, d)) * (0.08 + 0.20 * fract(semente * 4.1)));
            		fase = fract(semente * 0.37) * SMB_PASSO_COSTELA;
            		float atras = -dot(d, frente);
            		float lateral = pele * sqrt(max(1.0 - atras * atras, 0.0));
            		if (atras < 0.3 || lateral > SMB_MEIA_COLUNA)
            		{
            			float musculo = atras < 0.3 ? 0.0087 : smbDorsoDoTorax(lateral);
            			float estilhaco = smoothstep(1.0, 1.8, energia) * smoothstep(0.85, 1.0, nivel);
            			float quebradas = mix(0.25, 0.55, smoothstep(0.7, 1.0, nivel)) + 0.45 * estilhaco;
            			achado = smbCostelas(base, raio, uc, d, pele - (c.x + c.y + c.z + musculo + 0.0035), fase, t, semente, topo, a.x, quebradas,
            				estilhaco, smoothstep(1.05, 1.35, energia));
            		}
            	}
            	if (achado.a > 0.0)
            	{
            		float fundura = clamp(-achado.a * dz / prof, 0.0, 1.0);
            		smbRelevoCav = normalize(d + (g * (smbRuido2(base.xy / 0.0007) - 0.5) + h * (smbRuido2(base.yz / 0.0007) - 0.5)) * 0.5);
            		smbAsperoCav = 0.84;
            		return vec4(mix(achado.rgb, achado.rgb * 0.8, podre) * mix(1.0, 0.75, fundura), 1.0);
            	}
            	float tOlho = t;
            	vec4 olho = reg > 9.5 ? smbOlhoNaCavidade(raio, fem, semente, tOlho) : vec4(0.0);
            	if (reg > 9.5)
            	{
            		float zt = pele - c.x;
            		float ta = (zt - l0.z) / l1.z;
            		if (ta > 0.0 && ta < t && !(olho.a > 0.0 && tOlho < ta))
            		{
            			vec2 qa2 = l0.xy + l1.xy * ta - inclina * (c.x / prof);
            			float raA = k0 + k1 * zt;
            			float angA = atan(qa2.y, qa2.x);
            			float furo = raA * (0.64 + 0.10 * smbOnda(angA, semente) + 0.03 * sin(angA * 29.0 + semente * 7.0));
            			float rhoA = length(qa2);
            			if (rhoA > furo)
            			{
            				vec2 trinca = smbRuido2v(qa2 / 0.0011 + vec2(semente, 3.0)) - 0.5;
            				smbRelevoCav = normalize(d + (g * trinca.x + h * trinca.y) * 0.8);
            				smbAsperoCav = 0.82;
            				return vec4(mix(smbCranio(qa2, rhoA, furo, angA, semente), SMB_PODRE, 0.15 * podre), 1.0);
            			}
            			float tf = (zt - c.w - l0.z) / l1.z;
            			vec2 qb2 = l0.xy + l1.xy * tf - inclina * ((c.x + c.w) / prof);
            			float angB = atan(qb2.y, qb2.x);
            			float furoB = raA * 0.97 * (0.64 + 0.10 * smbOnda(angB, semente) + 0.03 * sin(angB * 29.0 + semente * 7.0));
            			float rhoB = length(qb2);
            			if (rhoB > furoB && tf < t)
            			{
            				float e = c.w * clamp((furoB - rhoA) / max(rhoB - rhoA, 1.0e-6), 0.0, 1.0);
            				smbRelevoCav = normalize(-normalize(g * qb2.x + h * qb2.y) * 0.9 + d * 0.5);
            				smbAsperoCav = e < c.w * 0.25 || e > c.w * 0.75 ? 0.80 : 0.55;
            				return vec4(smbCorTecido(e < c.w * 0.25 || e > c.w * 0.75 ? 4.0 : 12.0, qb2, podre) * 0.62, 1.0);
            			}
            		}
            	}
            	if (olho.a > 0.0)
            		return olho;
            	vec3 lp = l0 + l1 * t;
            	vec3 q = a + g * (lp.x * esticar) + h * lp.y + d * lp.z;
            	vec3 rel = q - a;
            	float ax = dot(rel, u);
            	vec3 perp = rel - u * ax;
            	float delta = pele - lp.z;
            	vec2 cc = lp.xy - inclina * (delta / prof);
            	vec2 mancha = cc / (topo * 0.30);
            	vec2 perto = smbRuido2v(mancha + vec2(semente * 3.1, semente * 2.3)) * 2.0 - 1.0;
            	float angP = atan(cc.y, cc.x);
            	vec2 volta = vec2(cos(angP), sin(angP));
            	vec3 onda = vec3(0.45 * perto.x + 0.75 * (smbRuido2(volta * 1.7 + vec2(semente * 6.1, 1.9)) * 2.0 - 1.0),
            		0.45 * perto.y + 0.75 * (smbRuido2(volta * 2.3 + vec2(4.7, semente * 5.3)) * 2.0 - 1.0),
            		smbRuido2(volta * 2.9 + vec2(semente * 2.9, semente * 8.3)) * 2.0 - 1.0);
            	float axCostela = dot(rel, uc) - fase - smbCurvaDaCostela(q.x);
            	axCostela -= smbDesvioDaCostela(floor(axCostela / SMB_PASSO_COSTELA), semente) * SMB_PASSO_COSTELA;
            	float tecido = smbTecido(reg, fem, delta, perp, reg > 6.5 && reg < 7.5 ? axCostela : ax, frente, fora, pele, onda, q.xy);
            	if (partir > 0.0 && tecido > 3.5 && tecido < 5.5 && abs(ax) < partir * 1.4)
            		tecido = 13.0;
            	vec3 cor = smbCorTecido(tecido, vec2(ax, dot(perp, fora) + dot(perp, frente) * 0.7), podre);
            	if (reg > 9.5 && tecido > 9.5 && tecido < 11.5)
            	{
            		vec3 lasca = smbCelula(cc / 0.0016 + vec2(semente * 2.1, 0.4));
            		float rn = length(cc) / max(topo, 1.0e-4);
            		if (lasca.z > 0.80 && lasca.x < 0.32 && rn > 0.35)
            			cor = mix(SMB_OSSO * 0.85, SMB_SANGUE_SECO, smoothstep(0.2, 0.32, lasca.x));
            		cor = mix(cor, SMB_SANGUE, 0.5 * smoothstep(0.45, 0.75, rn));
            	}
            	if (reg > 6.5 && reg < 7.5 && tecido > 7.5 && tecido < 8.5)
            	{
            		float sob = abs(mod(axCostela, SMB_PASSO_COSTELA) - 0.5 * SMB_PASSO_COSTELA);
            		cor *= 0.8 * mix(0.65, 1.0, smoothstep(SMB_RAIO_COSTELA * 0.6, SMB_RAIO_COSTELA * 1.3, sob));
            	}
            	float fundura = clamp(delta / max(prof, 1.0e-4), 0.0, 1.0);
            	bool orgao = reg > 6.5 && reg < 7.5 && (tecido > 13.5 || (tecido > 7.5 && tecido < 8.5));
            	cor *= mix(1.0, reg > 9.5 ? 0.50 : orgao ? 0.85 : 0.6, reg > 9.5 ? sqrt(fundura) : fundura);
            	if (noFundo && !orgao)
            		cor *= reg > 9.5 ? 0.95 : 0.88;
            	cor = mix(cor, SMB_SANGUE, 0.35 * (1.0 - smoothstep(0.0, b1 * 2.5, delta)));
            	if (reg > 6.5 && reg < 7.5)
            		cor = mix(cor, SMB_SANGUE * 0.75, 0.6 * smbFilmeDeSangue(dot(rel, normalize(cross(uc, d))), dot(rel, uc) / max(topo, 1.0e-4), semente)
            			* smoothstep(1.05, 1.35, energia));
            	vec3 nl = noFundo ? vec3(0.0, 0.0, 1.0) : normalize(vec3(-lp.x / esticar, -lp.y, k1 * (k0 + k1 * lp.z)));
            	vec2 mic = (smbRuido2v(cc / 0.0011 + vec2(semente * 5.0, 2.0)) - 0.5) * 0.65;
            	vec2 vc;
            	vec3 coag = smbCelulaV(cc / 0.0018 + vec2(semente * 3.3, 7.1), vc);
            	float coagulo = step(0.60, coag.z) * (1.0 - smoothstep(0.16, 0.40, coag.x));
            	float poca = noFundo ? smoothstep(0.30, 0.60, smbRuido2(cc / 0.0035 + vec2(semente, 4.4))) * (1.0 - coagulo) : 0.0;
            	float rugo = tecido < 0.5 ? 0.62 : tecido < 1.5 ? 0.45 : tecido < 2.5 ? 0.42 : tecido < 3.5 ? 0.30 : tecido < 4.5 ? 0.84 : tecido < 5.5 ? 0.35
            		: tecido > 9.5 && tecido < 10.5 ? 0.22 : tecido > 10.5 && tecido < 11.5 ? 0.35 : tecido > 11.5 && tecido < 12.5 ? 0.55 : 0.32;
            	rugo = mix(rugo, 0.70, (1.0 - smoothstep(0.0, b1 * 2.5, delta)) * 0.6);
            	rugo = mix(rugo, 0.16 + 0.14 * smbRuido2(cc / 0.0009 + vec2(1.0, semente)), poca);
            	rugo = mix(rugo, 0.74, coagulo);
            	cor = mix(cor, SMB_SANGUE * (0.55 + 0.25 * coag.y), poca * 0.85);
            	cor = mix(cor, SMB_SANGUE_SECO * 0.75, coagulo * 0.9);
            	vec3 nb = g * nl.x + h * nl.y + d * nl.z + (g * mic.x + h * mic.y) * mix(0.45, 0.2, coagulo) + (g * vc.x + h * vc.y) * 0.5 * coagulo;
            	if (tecido > 9.5 && tecido < 10.5)
            	{
            		vec2 giro = smbGiroRelevo(vec2(ax, dot(perp, fora) + dot(perp, frente) * 0.7));
            		nb -= (u * giro.x + fora * giro.y) * 0.9;
            	}
            	smbRelevoCav = normalize(nb);
            	smbAsperoCav = rugo;
            	return vec4(cor, 1.0);
            }

            vec4 smbHematoma(vec2 pl, float kLiso, float r, float nivel, float semente, float ang, float alcance)
            {
            	float borda = alcance * (1.0 + 0.22 * smbOnda(ang, semente + 4.0));
            	if (kLiso > borda)
            		return vec4(0.0);
            	vec2 s = vec2(semente * 1.7, semente * 2.9);
            	float n = 0.62 * smbRuido2(pl / (r * 0.45) + s) + 0.38 * smbRuido2(pl / (r * 0.17) + s.yx);
            	float perto = kLiso / borda;
            	float mancha = smoothstep(0.44, 0.49, n + 0.35 * (1.0 - perto) - 0.05);
            	vec3 cor = mix(SMB_HEMATOMA, SMB_HEMATOMA_VELHO, clamp(smoothstep(0.5, 1.0, perto) * 0.55 + 0.2 * n, 0.0, 1.0));
            	return vec4(cor, mancha * (0.45 + 0.30 * nivel) * (1.0 - smoothstep(0.85, 1.0, perto)));
            }

            vec4 smbRespingo(vec2 pl, float kLiso, float r, float nivel, float semente)
            {
            	vec2 p = pl / (r * 0.12) + vec2(semente * 5.3, semente * 1.1);
            	vec2 celula = floor(p);
            	vec2 o = smbAcaso(celula);
            	if (o.x > (0.04 + 0.12 * nivel) * (1.0 - smoothstep(0.9, 1.9, kLiso)))
            		return vec4(0.0);
            	float tam = 0.08 + 0.17 * fract(o.x * 37.0 + o.y);
            	float dist = length(p - celula - (0.25 + 0.5 * o.yx));
            	return vec4(mix(SMB_SANGUE, SMB_SANGUE_SECO, 0.55), 0.9 * (1.0 - smoothstep(tam * 0.7, tam, dist)));
            }

            vec4 smbEscorrido(vec3 w, vec3 d, vec3 g, vec3 h, float esticar, float r, float boca, float nivel, float idade, float semente)
            {
            	vec3 baixo = vec3(0.0, -1.0, 0.0) + d * d.y;
            	float bl = length(baixo);
            	if (bl < 0.3 || nivel < 0.2)
            		return vec4(0.0);
            	baixo /= bl;
            	vec3 lateral = cross(d, baixo);
            	float desce = dot(w, baixo);
            	float lado = dot(w, lateral);
            	float abre = r * max(boca, 0.3);
            	float bocaDesce = abre * length(vec2(esticar * dot(baixo, g), dot(baixo, h)));
            	float bocaLado = abre * length(vec2(esticar * dot(lateral, g), dot(lateral, h)));
            	float maximo = (r + 0.5 * bocaDesce) * (1.0 + 3.5 * nivel) * clamp(idade / 14.0, 0.35, 1.0) * (0.6 + 0.4 * bl);
            	if (desce < 0.0 || desce > bocaDesce + maximo + r * 0.8 || abs(lado) > bocaLado + r * 0.4)
            		return vec4(0.0);
            	float fios = 1.0 + floor(nivel * 2.6);
            	vec2 bE = vec2(dot(baixo, g) / esticar, dot(baixo, h));
            	vec2 lE = vec2(dot(lateral, g) / esticar, dot(lateral, h));
            	float qa = dot(bE, bE);
            	vec4 fio = vec4(0.0);
            	for (int f = 0; f < 4; f++)
            	{
            		if (float(f) >= fios)
            			break;
            		float s1 = fract(semente * 7.13 + float(f) * 0.618);
            		float s2 = fract(semente * 3.71 + float(f) * 0.414);
            		float x0 = (s1 - 0.5) * 1.4 * bocaLado;
            		float qb = 2.0 * x0 * dot(lE, bE);
            		float y0 = (-qb + sqrt(max(qb * qb - 4.0 * qa * (x0 * x0 * dot(lE, lE) - abre * abre), 0.0))) / (2.0 * qa) * 0.95;
            		float comprido = max(maximo, r * 0.3) * (0.25 + 0.75 * s2);
            		float y = desce - y0;
            		if (y < 0.0 || y > comprido + r * 0.8)
            			continue;
            		float t = y / comprido;
            		float curva = r * 0.13 * smbRuido(y / (r * 1.5) + s1 * 17.0) * min(t * 1.5, 1.0) + r * (0.40 * (s2 - 0.5) + 0.18 * (s1 - 0.5) * min(t, 1.0)) * min(t, 1.0);
            		float dx = lado - x0 - curva;
            		float largura = min(r * (0.035 + 0.035 * s1), 0.0020) * (0.8 + 0.4 * nivel);
            		float q = abs(dx) / (largura * (1.0 - 0.6 * min(t, 1.0)));
            		float rompido = f == 1 && t > 0.40 && t < 0.40 + 0.08 + 0.10 * s2 ? 0.0 : 1.0;
            		if (t < 1.0 && q < 1.0 && rompido > 0.5)
            			fio = smbSobre(fio, vec4(mix(SMB_SANGUE * 1.2, SMB_SANGUE_SECO * 0.55, smoothstep(0.3, 0.85, q)),
            				(0.65 + 0.30 * s2) * (1.0 - 0.25 * t) * (0.75 + 0.25 * smbRuido(y / (r * 0.7) + s2 * 31.0)) * (1.0 - smoothstep(0.7, 1.0, q))));
            		float gota = length(vec2(dx, (y - comprido) * 0.85)) / (largura * 0.62);
            		if (gota < 1.0)
            			fio = smbSobre(fio, vec4(mix(SMB_SANGUE * 1.1, SMB_SANGUE_SECO * 0.6, smoothstep(0.4, 0.9, gota)), 0.9 * (1.0 - smoothstep(0.75, 1.0, gota))));
            		float solta = length(vec2(dx, y - comprido - r * (0.25 + 0.45 * s2))) / (largura * (0.35 + 0.30 * s1));
            		if (nivel > 0.45 && solta < 1.0)
            			fio = smbSobre(fio, vec4(SMB_SANGUE_SECO * 0.8, 0.85 * (1.0 - smoothstep(0.7, 1.0, solta))));
            	}
            	return fio;
            }

            bool smbGeometria(int i, out vec3 d, out vec3 w, out vec3 g, out vec3 h, out float fundo, out float esticar, out float a1, out float a2,
            	out float perto, out float r, out float tipo, out vec4 info, out vec4 forma)
            {
            	d = smbFeridaDir(i).xyz;
            	forma = smbFeridaForma(i);
            	float entrada = forma.x;
            	vec3 v = smbPos - smbFerida(i).xyz;
            	fundo = dot(v, d);
            	if (fundo <= 0.0)
            		return false;
            	w = v - d * fundo;
            	vec3 cima = abs(d.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0);
            	vec3 e1 = normalize(cross(d, cima));
            	vec3 e2 = cross(d, e1);
            	info = smbFeridaInfo(i);
            	float membro = info.x > 9.5 ? 1.0 : 0.0;
            	tipo = info.x - 10.0 * membro;
            	g = cos(info.z) * e1 + sin(info.z) * e2;
            	esticar = tipo > 0.5 && tipo < 2.5 ? 3.0 : 1.0;
            	if (tipo < 0.5 && forma.y > 1.001)
            	{
            		vec3 volta = cross(smbFeridaEixo(i).xyz, d);
            		if (dot(volta, volta) > 1.0e-6)
            		{
            			g = normalize(volta);
            			esticar = forma.y;
            		}
            	}
            	h = cross(d, g);
            	a1 = dot(w, g) / esticar;
            	a2 = dot(w, h);
            	float a3 = entrada > 0.0 ? fundo - entrada : 0.0;
            	perto = sqrt(a1 * a1 + a2 * a2 + a3 * a3);
            	r = smbFerida(i).w;
            	return true;
            }

            vec2 smbBocaDoPedaco()
            {
            	vec3 d;
            	vec3 w;
            	vec3 g;
            	vec3 h;
            	float fundo;
            	float esticar;
            	float a1;
            	float a2;
            	float perto;
            	float r;
            	float tipo;
            	vec4 info;
            	vec4 forma;
            	if (smbFeridas().x < 0.5 || !smbGeometria(0, d, w, g, h, fundo, esticar, a1, a2, perto, r, tipo, info, forma))
            		return vec2(1.0e9, 0.0);
            	float nivel = smbFeridaDir(0).w;
            	float boca = smbBoca(nivel, tipo);
            	if (boca <= 0.0)
            		return vec2(1.0e9, 0.0);
            	float ang = atan(a2, a1) + 3.14159265;
            	float rb = max(r * (1.0 + (0.16 + 0.22 * nivel) * smbContorno(ang, info.w)), 0.0005) * boca;
            	return vec2(perto / rb, rb);
            }

            vec3 smbPedacoTorto(vec3 p)
            {
            	return p + 0.007 * vec3(smbRuido2(p.xy * 150.0) - 0.5, smbRuido2(p.yz * 150.0 + vec2(7.3, 1.9)) - 0.5,
            		smbRuido2(p.zx * 150.0 + vec2(3.1, 5.7)) - 0.5);
            }

            bool smbForaDoPedaco(out float borda)
            {
            	if (smbCelRegiao < 0.5)
            	{
            		borda = 0.0;
            		return true;
            	}
            	float dCel = smbCelDistancia(smbCelRegiao, smbPedacoTorto(smbCelPos));
            	vec2 b = smbCelula(0).w > 0.5 ? vec2(0.0, 1.0e9) : smbBocaDoPedaco();
            	float dBoca = (1.0 - b.x) * b.y;
            	float largura = 0.0029 * (0.55 + 0.9 * smbRuido2(vec2(smbCelPos.x + smbCelPos.z, smbCelPos.y) * 300.0));
            	smbDistBorda = min(dCel, dBoca);
            	borda = 1.0 - smoothstep(0.35 * largura, largura, smbDistBorda);
            	return dCel < 0.0 || b.x > 1.0;
            }

            void smbFerir()
            {
            	for (int i = 0; i < 12; i++)
            	{
            		if (float(i) >= smbFeridas().x)
            			break;
            		vec3 d;
            		vec3 w;
            		vec3 g;
            		vec3 h;
            		float fundo;
            		float esticar;
            		float a1;
            		float a2;
            		float perto;
            		float r;
            		float tipo;
            		vec4 info;
            		vec4 forma;
            		if (!smbGeometria(i, d, w, g, h, fundo, esticar, a1, a2, perto, r, tipo, info, forma))
            			continue;
            		float kLiso = perto / max(r, 0.0005);
            		if (smbFeridas().y < 1.5 && kLiso > 1.9 && (tipo > 2.5 || w.y >= 0.0 || kLiso > 14.0 * esticar))
            			continue;
            		float nivel = smbFeridaDir(i).w;
            		float boca = smbBoca(nivel, tipo);
            		if (smbModo > 0.5 && smbModo < 1.5 && smbFeridas().y < 1.5 && kLiso > boca * 1.6)
            			continue;
            		float ang = atan(a2, a1) + 3.14159265;
            		float aspero = kLiso < 2.0 ? (0.16 + 0.22 * nivel) * smbContorno(ang, info.w) : 0.0;
            		float k = perto / max(r * (1.0 + aspero), 0.0005);
            		if (smbFeridas().y > 1.5)
            		{
            			if (tipo < 2.5 && k < 0.8)
            				smbBuraco = 1.0;
            			float espalhar = r * (2.0 + 5.0 * nivel) * clamp(0.4 + info.y * 0.06, 0.0, 1.0);
            			float borrao = 1.0 + 0.25 * sin(ang * 3.0 + info.w * 5.0);
            			smbEnsopado = max(smbEnsopado, 0.8 * (1.0 - smoothstep(espalhar * 0.45 * borrao, espalhar * borrao, perto)));
            			continue;
            		}
            		vec4 marca = vec4(0.0);
            		float rugoso = 0.60;
            		vec3 relevo = vec3(0.0);
            		if (k < boca)
            		{
            			marca = vec4(mix(SMB_MUSCULO_SECO, SMB_SANGUE, 0.5), 1.0);
            			rugoso = 0.20;
            			if (smbModo < 1.5)
            			{
            				vec4 cavidade = smbCavidade(smbFerida(i).xyz, d, g, h, esticar, r * boca * (1.0 + (0.16 + 0.22 * nivel) * smbContornoSuave(ang, info.w)), nivel, tipo,
            						smbFeridaEixo(i), fundo, info.w, forma.w > 0.0 ? forma.w : 1.0);
            				if (cavidade.a > 0.0)
            				{
            					marca.rgb = tipo > 2.5 ? mix(cavidade.rgb, smbEsmagado(cavidade.rgb, smbPos), 0.3) : cavidade.rgb;
            					rugoso = smbAsperoCav;
            					relevo = smbRelevoCav;
            				}
            			}
            		}
            		else if (smbModo < 0.5 || smbModo > 1.5)
            		{
            			vec2 pl = vec2(dot(w, g), dot(w, h));
            			if (tipo > 2.5)
            			{
            				marca = smbHematoma(pl, kLiso, r, nivel, info.w, ang, 1.05 + 0.35 * nivel);
            				rugoso = 0.86;
            				float borda = smbLarguraDaBorda(ang, info.w, 0.14, 0.32) * (0.70 + 0.60 * smbRuido2(pl / max(r * 0.09, 0.0004) + vec2(info.w, 2.0)));
            				if (boca > 0.0 && k < boca + borda)
            				{
            					vec3 lasca = smbCelula(pl / max(r * 0.075, 0.0004) + vec2(info.w * 3.0, 1.7));
            					float beira = 1.0 - smoothstep(0.0, 0.6, (k - boca) / max(borda, 1.0e-4));
            					float solta = step(0.90 - 0.14 * beira, lasca.z) * smoothstep(0.03, 0.08, lasca.y - lasca.x);
            					vec3 esmagado = smbEsmagado(mix(SMB_SANGUE, SMB_SANGUE_SECO, 0.3 + 0.5 * smoothstep(boca, boca + borda, k)), smbPos);
            					vec3 osso = mix(SMB_OSSO * 0.88, SMB_OSSO_MANCHADO, 0.25 + 0.40 * fract(lasca.z * 7.0));
            					osso = mix(osso, SMB_SANGUE * 1.1, 0.35 * smbRuido2(pl / max(r * 0.03, 0.0002)));
            					marca = vec4(mix(esmagado, osso, solta), 0.95);
            					vec2 grao = smbRuido2v(pl / max(r * 0.06, 0.0003) + vec2(2.0, info.w)) - 0.5;
            					float giroDaLasca = lasca.z * 40.0;
            					rugoso = mix(0.30 + 0.40 * smbRuido2(pl / max(r * 0.06, 0.0003)), 0.86, solta);
            					relevo = normalize(d + (g * grao.x + h * grao.y) * 0.6 + (g * cos(giroDaLasca) + h * sin(giroDaLasca)) * 0.9 * solta);
            				}
            			}
            			else if (boca > 0.0 && k < boca + smbLarguraDaBorda(ang, info.w, 0.10, 0.22)
            				* (tipo < 0.5 ? 1.0 + 1.5 * (esticar - 1.0) * max(0.0, -forma.z * a1 / max(perto, 1.0e-6)) : 1.0))
            				marca = vec4(mix(SMB_DERME_RASGADA * 0.7, SMB_SANGUE_SECO, 0.30 + 0.55 * smbRuido2(pl / (r * 0.12) + vec2(info.w, 0.5))),
            					0.95 * (1.0 - 0.4 * smoothstep(boca, boca + 0.32, k)));
            			else if (kLiso < 1.9)
            			{
            				marca = smbHematoma(pl, kLiso, r, nivel, info.w, ang, boca > 0.0 ? 0.92 + 0.25 * nivel : 0.9 + 0.2 * nivel);
            				if (k < 1.0)
            				{
            					float borra = smbRuido2(pl / (r * 0.28) + vec2(info.w * 2.3, 1.1));
            					float risco = boca > 0.0 ? 0.0 : 1.0 - smoothstep(0.0, 1.0, k);
            					float mancha = smoothstep(0.35, 0.50, borra + 0.55 * (1.0 - k) - 0.2);
            					marca = smbSobre(marca, vec4(mix(SMB_SANGUE_SECO, SMB_SANGUE, max(risco, 0.4 * borra)), max(mancha * (0.55 + 0.30 * nivel), risco > 0.0 ? 0.55 + 0.4 * risco : 0.0)));
            				}
            				marca = smbSobre(marca, smbRespingo(pl, kLiso, r, nivel, info.w));
            			}
            			if (tipo < 2.5)
            				marca = smbSobre(marca, smbEscorrido(w, d, g, h, esticar, r, boca, nivel, info.y, info.w));
            		}
            		if (marca.a > smbMarca.a)
            		{
            			smbMarca = marca;
            			smbAspero = rugoso;
            			smbRelevo = relevo;
            		}
            	}
            }

            """;
    static final String COMUM_CORTE = """
            const float SMB_PELE_DO_CORTE = 0.0011;
            const float SMB_COURO = 0.0026;
            const float SMB_CALOTA = 0.0036;
            const float SMB_DURA_FINA = 0.0006;
            const float SMB_CINZENTA = 0.0018;
            const vec3 SMB_SUBSTANCIA_CINZENTA = vec3(0.486, 0.392, 0.392);
            const vec3 SMB_SUBSTANCIA_BRANCA = vec3(0.780, 0.706, 0.651);
            const float SMB_RAIO_CERVICAL = 0.0046;
            const float SMB_GORDURA_DAS_COSTAS = 0.0052;
            const float SMB_GORDURA_DA_BARRIGA = 0.0116;
            const float SMB_PAREDE_DA_BARRIGA = 0.0064;
            const float SMB_PASSO_DA_ALCA = 0.0168;
            const float SMB_RAIO_DA_ALCA = 0.48;

            void smbCamada(inout vec3 cor, inout float aspero, inout vec2 inclina, vec4 camada, vec2 relevo, float cobre)
            {
            	cor = mix(cor, camada.rgb, cobre);
            	aspero = mix(aspero, camada.a, cobre);
            	inclina = mix(inclina, relevo, cobre);
            }

            vec4 smbMusculoCortado(vec2 p, float semente, out vec2 inclina)
            {
            	vec2 v;
            	vec2 torto = p + (smbRuido2v(p / 0.0040 + vec2(semente, 1.7)) - 0.5) * 0.0026;
            	vec3 fino = smbCelulaV(torto / 0.0016 + vec2(semente, 0.0), v);
            	vec3 grosso = smbCelula(torto / 0.0090 + vec2(7.3, 1.9 + semente));
            	float sulco = 1.0 - smoothstep(0.02, 0.10, fino.y - fino.x);
            	float divisa = (1.0 - smoothstep(0.015, 0.05, grosso.y - grosso.x)) * smoothstep(0.30, 0.60, smbRuido2(p / 0.004 + vec2(2.1, 5.3)));
            	vec3 cor = mix(SMB_MUSCULO_SOMBRA * 1.15, SMB_MUSCULO * 1.05, 0.45 + 0.35 * fino.z + 0.2 * smbRuido2(p / 0.0011 + vec2(semente, 3.0)));
            	cor = mix(cor, SMB_SANGUE * 0.85, sulco * 0.35);
            	cor = mix(cor, mix(SMB_FASCIA, SMB_DERME_RASGADA, 0.4) * 0.75, divisa * 0.35);
            	inclina = smbDirecao(v) * 0.22 * smoothstep(0.15, 0.55, fino.x);
            	return vec4(cor, 0.30);
            }

            vec4 smbGorduraCortada(vec2 p)
            {
            	vec3 lobo = smbCelula(p / 0.0011 + vec2(1.7, 3.3));
            	vec3 cor = mix(SMB_GORDURA * 0.62, SMB_GORDURA_MIOLO * 0.80, smoothstep(0.04, 0.30, lobo.y - lobo.x) * (0.45 + 0.55 * lobo.z));
            	cor = mix(cor, SMB_SANGUE * 0.9, 0.28 + 0.40 * smbRuido2(p / 0.0024 + vec2(8.2, 2.4)));
            	return vec4(cor, 0.42);
            }

            vec4 smbPeleRasgada(vec2 p, float e, float espessura)
            {
            	float t = clamp(e / espessura, 0.0, 1.0);
            	vec3 cor = mix(SMB_DERME_RASGADA * 0.80, mix(SMB_DERME, SMB_GORDURA, 0.35) * 0.78, t);
            	cor = mix(cor, SMB_SANGUE_SECO, 0.30 + 0.45 * smbRuido2(p / 0.0016 + vec2(5.5, 6.6)));
            	cor = mix(cor, SMB_SANGUE_SECO * 0.6, 1.0 - smoothstep(0.0, 0.00028, e));
            	return vec4(cor, 0.62);
            }

            vec4 smbFilmeFresco(vec2 p, float onde)
            {
            	float poca = smoothstep(0.48, 0.78, smbRuido2(p / 0.0048 + vec2(0.3, 9.1)) * 0.8 + 0.25 * onde);
            	return vec4(SMB_SANGUE * 1.05, poca * 0.85);
            }

            vec4 smbOssoCortado(vec2 l, float raio, float semente, float esponjoso, float quebra, out vec2 inclina, out float cobre)
            {
            	float ang = atan(l.y, l.x);
            	float dente = smbRuido2(vec2(ang * 1.6 + 3.0, semente)) - 0.5;
            	float fino = 0.6 * (smbRuido2(vec2(ang * 4.1 + 9.0, semente * 2.0 + 3.0)) - 0.5) + 0.4 * (smbRuido2(vec2(ang * 11.0 + 2.0, semente + 5.0)) - 0.5);
            	float lasca = max(0.0, smbRuido2(vec2(ang * 2.3 + 1.0, semente + 7.0)) - 0.58) * 3.0;
            	float falta = max(0.0, smbRuido2(vec2(ang * 1.1 + 4.0, semente * 3.0)) - 0.62) * 2.2;
            	float borda = raio * (1.0 + 0.05 * sin(ang * 2.0 + semente) + 0.06 * dente + quebra * (0.22 * fino + 0.45 * lasca - 0.35 * falta));
            	float d = length(l) / borda;
            	inclina = smbDirecao(l) * 0.6 * smoothstep(0.88, 1.02, d);
            	cobre = 1.0 - smoothstep(1.0, 1.05 - 0.04 * quebra, d);
            	float estilha = quebra * step(0.62, smbRuido2(vec2(ang * 2.6, semente + 11.0))) * step(d, 1.6)
            		* (1.0 - smoothstep(0.0, 0.10 * max(1.6 - d, 0.0), abs(sin(ang * 5.0 + semente * 5.0 + 1.5 * dente))));
            	if (cobre <= 0.0 && estilha > 0.5)
            	{
            		cobre = 1.0;
            		inclina = smbDirecao(vec2(-l.y, l.x)) * 0.5;
            		return vec4(mix(SMB_OSSO * 0.85, SMB_SANGUE_SECO, 0.35 * smbRuido2(l / 0.0005)), 0.82);
            	}
            	if (cobre <= 0.0)
            		return vec4(0.0);
            	vec2 centro = raio * 0.10 * vec2(cos(semente * 3.1), sin(semente * 3.1));
            	float dm = length(l - centro) / borda * (1.0 + 0.10 * fino + 0.08 * dente);
            	vec3 poros = smbCelula(l / 0.00045 + vec2(semente, 7.7));
            	float furo = smoothstep(0.06, 0.22, poros.y - poros.x);
            	vec3 trabecula = mix(mix(SMB_OSSO * 0.86, SMB_OSSO_MANCHADO, 0.25), mix(SMB_OSSO * 0.78, SMB_SANGUE * 1.6, 0.35), esponjoso);
            	vec3 medula = mix(mix(trabecula, SMB_MEDULA * 1.25, furo * 0.8), mix(SMB_MEDULA * 0.70, SMB_MEDULA * 1.10, furo * 0.6), 1.0 - esponjoso);
            	vec3 osso = mix(mix(SMB_OSSO, SMB_OSSO_MANCHADO, 0.15 + 0.25 * smbRuido2(l / 0.0012 + vec2(semente, 2.0))), trabecula * 1.08, esponjoso * 0.5);
            	float cortex = mix(0.64, 0.88, esponjoso) + 0.07 * sin(ang + semente * 1.7);
            	float anel = smoothstep(cortex - 0.05, cortex + 0.02, dm);
            	vec3 cor = mix(medula, osso, anel);
            	float racha = (1.0 - smoothstep(0.0, 0.07, abs(sin(ang * 3.0 + semente * 3.0 + 2.5 * dente)))) * smoothstep(0.35, 0.8, d) * quebra;
            	cor = mix(cor, SMB_SANGUE_SECO * 0.6, racha * 0.85);
            	cor = mix(cor, SMB_SANGUE * 1.1, (1.0 - anel) * 0.20 + anel * (0.18 + 0.20 * quebra) * smoothstep(0.55, 0.85, smbRuido2(l / 0.0020 + vec2(1.0, semente))));
            	float periosteo = smoothstep(0.95, 1.01, d) * (1.0 - 0.6 * quebra);
            	cor = mix(cor, mix(SMB_FASCIA, SMB_SANGUE_SECO, 0.45), periosteo);
            	inclina += smbDirecao(vec2(-l.y, l.x)) * racha * 0.5;
            	return vec4(cor, mix(mix(0.36, 0.60, esponjoso), 0.84, anel * (1.0 - periosteo)));
            }
            vec4 smbTraqueiaCortada(vec2 l, float raio, vec2 atras, out vec2 inclina, out float cobre)
            {
            	vec2 dir = smbDirecao(l);
            	float costas = dot(dir, atras);
            	float d = length(l) / raio * (1.0 + 0.30 * smoothstep(0.25, 0.85, costas) + 0.06 * sin(atan(l.y, l.x) * 3.0 + 2.0)
            		+ 0.06 * (smbRuido2(l / 0.0015) - 0.5));
            	inclina = -dir * 0.65 * smoothstep(0.40, 0.58, d) * (1.0 - smoothstep(0.58, 0.66, d));
            	cobre = 1.0 - smoothstep(1.0, 1.06, d);
            	float anel = smoothstep(0.62, 0.70, d) * (1.0 - smoothstep(0.90, 0.98, d)) * (1.0 - smoothstep(0.30, 0.60, costas));
            	vec3 luz = mix(SMB_VAZIO * 1.4, SMB_SANGUE * 0.6, 0.5 * smbRuido2(l / 0.0010));
            	luz = mix(luz, SMB_SANGUE * 0.85, smoothstep(0.15, 0.65, costas) * smoothstep(0.25, 0.45, d) * 0.8);
            	vec3 cor = mix(luz, mix(SMB_DERME_RASGADA * 0.9, SMB_SANGUE, 0.5), smoothstep(0.48, 0.60, d));
            	cor = mix(cor, SMB_MUSCULO_SOMBRA * 1.3, smoothstep(0.62, 0.70, d));
            	cor = mix(cor, mix(mix(SMB_CARTILAGEM, SMB_OSSO, 0.25), SMB_SANGUE, 0.25), anel);
            	return vec4(cor, mix(0.18, 0.50, anel));
            }
            vec4 smbVertebraCortada(vec2 l, float raio, vec2 atras, vec2 lado, float quebra, out vec2 inclina, out float cobre)
            {
            	float s = dot(l, atras);
            	float x = dot(l, lado);
            	inclina = vec2(0.0);
            	cobre = 0.0;
            	float ruido = (smbRuido2(l / 0.0012 + vec2(4.0, 1.0)) - 0.5) * (0.12 + 0.20 * quebra);
            	vec2 corpo = vec2(x / (raio * 1.18), (s + raio * 0.10) / (raio * 0.86));
            	float dc = length(corpo) * (1.0 + ruido) + 0.55 * max(0.0, 0.42 - abs(corpo.x)) * smoothstep(0.35, 0.95, corpo.y);
            	float sc = raio * 0.80 + 0.0021;
            	vec2 canal = vec2(x / 1.15, s - sc);
            	float dk = length(canal) * (1.0 + 0.12 * sin(atan(canal.y, canal.x) * 3.0 + 1.5));
            	float arco = dk > 0.0019 && dk < 0.0031 + 0.0004 * ruido && s > raio * 0.55 ? 1.0 : 0.0;
            	float espinho = s - (sc + 0.0026);
            	float naPonta = espinho > -0.0006 && espinho < 0.0034 && abs(x) < 0.0010 * (1.0 - max(espinho, 0.0) / 0.0040) + 0.0002 ? 1.0 : 0.0;
            	float asa = abs(s - (sc - 0.0004)) < 0.0007 * (1.0 + ruido) && abs(x) > 0.0024 && abs(x) < 0.0052 + 0.0006 * ruido ? 1.0 : 0.0;
            	vec3 poros = smbCelula(l / 0.00045 + vec2(2.0, 7.7));
            	float furo = smoothstep(0.06, 0.22, poros.y - poros.x);
            	vec3 esponja = mix(mix(SMB_OSSO * 0.80, SMB_SANGUE * 1.6, 0.32), SMB_MEDULA * 1.2, furo * 0.7);
            	vec3 cortical = mix(SMB_OSSO * 0.92, SMB_OSSO_MANCHADO, 0.25 + 0.3 * smbRuido2(l / 0.0011));
            	if (dc < 1.0)
            	{
            		cobre = 1.0 - smoothstep(0.94, 1.0, dc);
            		inclina = smbDirecao(corpo) * 0.5 * smoothstep(0.85, 1.0, dc);
            		return vec4(mix(esponja, cortical, smoothstep(0.86, 0.93, dc)), mix(0.55, 0.84, smoothstep(0.86, 0.93, dc)));
            	}
            	if (dk < 0.0019)
            	{
            		cobre = 1.0;
            		vec3 cor = mix(SMB_SANGUE * 0.65, mix(SMB_SUBSTANCIA_BRANCA, SMB_SUBSTANCIA_CINZENTA, 0.35), 1.0 - smoothstep(0.0011, 0.0014, dk));
            		return vec4(cor, 0.22);
            	}
            	if (arco + naPonta + asa > 0.5)
            	{
            		cobre = 1.0;
            		inclina = smbDirecao(canal) * 0.4;
            		return vec4(mix(cortical, SMB_SANGUE_SECO, 0.25 * smbRuido2(l / 0.0007)), 0.80);
            	}
            	return vec4(0.0);
            }

            vec4 smbPescocoCortado(vec2 p, vec2 vertebra, float raioV, vec2 traqueia, float raioT, float quebra, out vec2 inclina, out float cobre)
            {
            	vec2 atras = smbDirecao(vertebra - traqueia);
            	vec2 lado = vec2(-atras.y, atras.x);
            	vec4 osso = smbVertebraCortada(p - vertebra, raioV, atras, lado, quebra, inclina, cobre);
            	if (cobre > 0.0)
            		return osso;
            	vec2 eso = p - (traqueia + atras * (raioT + 0.0019));
            	vec2 e2 = vec2(dot(eso, lado) / 0.0027, dot(eso, atras) / 0.0014);
            	float de = length(e2) * (1.0 + 0.12 * smbRuido2(eso / 0.0012));
            	if (de < 1.05)
            	{
            		vec3 cor = mix(SMB_MUSCULO * 1.1, SMB_DERME_RASGADA, 0.25);
            		cor = mix(cor, SMB_SANGUE * 0.6, (1.0 - smoothstep(0.08, 0.16, abs(e2.y))) * (1.0 - smoothstep(0.55, 0.75, abs(e2.x))));
            		inclina = smbDirecao(e2) * 0.35 * smoothstep(0.7, 1.0, de);
            		cobre = 1.0 - smoothstep(0.95, 1.05, de);
            		return vec4(cor, 0.28);
            	}
            	vec2 art = p - (traqueia + lado * 0.0095 + atras * 0.002);
            	if (length(art) > 0.0017)
            		art = p - (traqueia - lado * 0.0095 + atras * 0.002);
            	float da = length(art) * (1.0 + 0.12 * sin(atan(art.y, art.x) * 2.0 + 0.7));
            	inclina = -smbDirecao(art) * 0.5 * (1.0 - smoothstep(0.0007, 0.0012, da));
            	cobre = 1.0 - smoothstep(0.0014, 0.0016, da);
            	vec3 parede = mix(SMB_FASCIA * 0.75, SMB_SANGUE, 0.55);
            	return vec4(mix(parede, SMB_SANGUE * 0.55, 1.0 - smoothstep(0.0011, 0.0013, da)), da < 0.0012 ? 0.12 : 0.40);
            }

            vec4 smbAlcaCortada(vec2 p, out vec2 inclina)
            {
            	vec2 g = p / SMB_PASSO_DA_ALCA + vec2(3.7, 1.9);
            	vec2 base = floor(g);
            	float dist = 9.0;
            	float dist2 = 9.0;
            	float tipo = 0.0;
            	float tom = 0.0;
            	vec2 dir = vec2(0.0);
            	for (int j = -1; j <= 1; j++)
            	{
            		for (int i = -1; i <= 1; i++)
            		{
            			vec2 cel = base + vec2(float(i), float(j));
            			vec2 o = smbAcaso(cel);
            			vec2 o2 = smbAcaso(cel + vec2(7.7, 7.7));
            			vec2 s = cel + 0.2 + 0.6 * o - g;
            			float giro = o2.x * 3.14159265;
            			float cg = cos(giro);
            			float sg = sin(giro);
            			vec2 uv = vec2((s.x * cg + s.y * sg) / (1.0 + 1.1 * o2.y * o2.y), -s.x * sg + s.y * cg);
            			float dd = length(uv) / (SMB_RAIO_DA_ALCA * (0.82 + 0.3 * o.x));
            			if (dd < dist)
            			{
            				dist2 = dist;
            				dist = dd;
            				tipo = o.y;
            				tom = o2.y;
            				dir = -s;
            			}
            			else if (dd < dist2)
            				dist2 = dd;
            		}
            	}
            	inclina = vec2(0.0);
            	if (dist >= 1.0 || dist2 - dist < 0.08)
            		return vec4(mix(SMB_GORDURA * 0.9, SMB_SANGUE * 1.6, 0.30 + 0.30 * smbRuido2(p / 0.0128 + vec2(4.0, 1.0))), 0.45);
            	vec3 serosa = mix(vec3(0.557, 0.416, 0.361), vec3(0.471, 0.447, 0.345), tom * 0.7);
            	vec3 mucosa = mix(vec3(0.416, 0.251, 0.212), vec3(0.361, 0.227, 0.188), smbRuido2(p / 0.0012 + vec2(tipo * 9.0, 2.0)));
            	vec3 conteudo = tipo > 0.6 ? mix(mucosa, vec3(0.180, 0.102, 0.078), 0.5)
            		: mix(vec3(0.227, 0.220, 0.125), vec3(0.173, 0.133, 0.078), tipo);
            	inclina = smbDirecao(dir) * (0.45 * smoothstep(0.80, 0.98, dist) - 0.30 * smoothstep(0.50, 0.62, dist) * (1.0 - smoothstep(0.62, 0.70, dist)));
            	if (dist > 0.80)
            		return vec4(serosa * (0.80 + 0.32 * (1.0 - smoothstep(0.86, 1.0, dist))), 0.25);
            	return vec4(mix(mucosa, conteudo, 1.0 - smoothstep(0.45, 0.62, dist)), 0.15);
            }

            vec4 smbLombarCortada(vec2 p, vec2 vertebra, float raioV, vec2 esquerda, float e, float quebra, out vec2 inclina, out float cobre)
            {
            	vec2 atras = smbDirecao(vertebra);
            	vec2 lado = smbDirecao(esquerda - atras * dot(esquerda, atras));
            	vec2 l = p - vertebra;
            	float s = dot(l, atras);
            	float x = dot(l, lado);
            	vec4 osso = smbVertebraCortada(l * (SMB_RAIO_CERVICAL / raioV), SMB_RAIO_CERVICAL, atras, lado, quebra, inclina, cobre);
            	if (cobre > 0.0)
            		return osso;
            	inclina = vec2(0.0);
            	cobre = 0.0;
            	float naFrente = smoothstep(-0.3, 0.7, -dot(smbDirecao(p), atras));
            	float fundo = e - SMB_PELE_DO_CORTE - mix(SMB_GORDURA_DAS_COSTAS, SMB_GORDURA_DA_BARRIGA, naFrente)
            		* (0.75 + 0.5 * smbRuido2(p / 0.020 + vec2(2.3, 8.1)));
            	if (fundo < 0.0)
            	{
            		cobre = 1.0;
            		return smbGorduraCortada(p);
            	}
            	vec2 aorta = l + atras * (raioV * 1.35) - lado * 0.0070;
            	float da = length(aorta) / 0.0055;
            	if (da < 1.0)
            	{
            		cobre = 1.0 - smoothstep(0.92, 1.0, da);
            		inclina = smbDirecao(aorta) * 0.4 * smoothstep(0.6, 1.0, da);
            		return vec4(mix(SMB_SANGUE * 0.5, mix(SMB_FASCIA, SMB_SANGUE, 0.45), smoothstep(0.55, 0.70, da)), da < 0.6 ? 0.12 : 0.45);
            	}
            	float ax = abs(x);
            	if (s > -raioV * 0.3 && ax < 0.046 && fundo < smbDorsoLombar(ax))
            	{
            		cobre = 0.6 * (1.0 - smoothstep(0.0002, 0.0005, min(abs(ax - 0.0145), abs(ax - 0.026))));
            		return vec4(mix(SMB_FASCIA, SMB_SANGUE_SECO, 0.3), 0.50);
            	}
            	float dm = min(length(vec2(ax - raioV * 1.6, s + raioV * 0.35) / vec2(0.0105, 0.0085)),
            		length(vec2(ax - 0.034, s - raioV * 0.2) / vec2(0.0099, 0.0052)));
            	if (dm < 1.0)
            	{
            		cobre = 0.6 * smoothstep(0.90, 0.98, dm);
            		return vec4(mix(SMB_FASCIA, SMB_SANGUE_SECO, 0.3), 0.50);
            	}
            	if (s > raioV * 0.2)
            		return vec4(0.0);
            	if (naFrente > 0.15 && fundo < SMB_PAREDE_DA_BARRIGA + 0.0006)
            	{
            		cobre = smoothstep(SMB_PAREDE_DA_BARRIGA - 0.0001, SMB_PAREDE_DA_BARRIGA, fundo);
            		return vec4(mix(SMB_FASCIA, SMB_SANGUE, 0.3), 0.30);
            	}
            	cobre = 1.0;
            	return smbAlcaCortada(p, inclina);
            }
            vec2 smbSulco(float prof, float arco, float meio)
            {
            	float torce = (smbRuido2(vec2(arco / 0.012, prof / 0.006) + vec2(5.1, 0.3)) - 0.5) * 1.6;
            	float u = arco / 0.0105 + 0.8 * smbRuido2(vec2(arco / 0.013, 3.7)) + torce * smoothstep(0.0, 0.009, prof);
            	float ds = abs(fract(u) - 0.5) * 0.0105;
            	float sorteio = smbRuido2(vec2(floor(u + 0.5) * 1.37, 8.1));
            	float fundo = 0.0040 + 0.0090 * sorteio;
            	float u2 = u + 0.5;
            	float ds2 = abs(fract(u2) - 0.5) * 0.0105;
            	float fundo2 = 0.0035 * smbRuido2(vec2(floor(u2 + 0.5) * 2.11, 1.9));
            	float dg = prof < fundo ? min(prof, ds) : min(prof, length(vec2(ds, prof - fundo)));
            	dg = min(dg, prof < fundo2 ? ds2 : length(vec2(ds2, prof - fundo2)));
            	dg = min(dg, meio);
            	float fenda = min(min(prof < fundo ? ds : 1.0, prof < fundo2 ? ds2 : 1.0), meio);
            	return vec2(dg, fenda);
            }

            float smbLarguraDoGiro(vec2 p)
            {
            	return 0.0018 + 0.0014 * smbRuido2(p / 0.0090 + vec2(3.1, 7.7));
            }

            vec2 smbCampoDoGiro(vec2 p)
            {
            	vec2 torto = (smbRuido2v(p / 0.0070 + vec2(5.0, 1.0)) - 0.5) * 0.0040;
            	return (p + torto) * 0.80 * (0.70 + 0.30 * smbRuido2(p / 0.0200 + vec2(1.3, 2.9))) + vec2(0.7, 2.3);
            }

            float smbAlturaDoCorte(vec2 s, float dobra, float prof, float largura)
            {
            	float giro = smoothstep(0.0, largura, min(s.y, dobra * 0.0034));
            	return giro * (2.0 - giro) - 0.6 * (1.0 - smoothstep(0.0, 0.0016, prof));
            }

            vec4 smbCerebroCortado(vec2 p, float prof, float arco, float meio)
            {
            	vec2 s = smbSulco(prof, arco, meio);
            	float dobra = abs(smbGiro(smbCampoDoGiro(p)));
            	float largura = smbLarguraDoGiro(p);
            	float passo = 0.00030;
            	vec2 radial = smbDirecao(p);
            	float h0 = smbAlturaDoCorte(s, dobra, prof, largura);
            	float hx = smbAlturaDoCorte(s, abs(smbGiro(smbCampoDoGiro(p + vec2(passo, 0.0)))), prof - radial.x * passo, largura);
            	float hy = smbAlturaDoCorte(s, abs(smbGiro(smbCampoDoGiro(p + vec2(0.0, passo)))), prof - radial.y * passo, largura);
            	smbRelevoCerebro = -vec2(hx - h0, hy - h0) / passo * 0.00070;
            	float distancia = min(s.x, dobra * 0.0034);
            	float fenda = min(s.y, dobra * 0.0034);
            	float alto = smoothstep(0.0, largura, fenda);
            	float espessura = 0.0016 * (0.85 + 0.35 * smbRuido2(p / 0.0040 + vec2(9.3, 4.4)));
            	float cinza = 1.0 - smoothstep(espessura * 0.85, espessura * 1.15, distancia + (smbRuido2(p / 0.0009) - 0.5) * 0.0003);
            	vec3 branca = mix(vec3(0.76, 0.65, 0.61), vec3(0.79, 0.68, 0.63), smbRuido2(p / 0.0060 + vec2(2.0, 2.0)));
            	vec3 cinzenta = mix(vec3(0.60, 0.46, 0.45), vec3(0.65, 0.50, 0.48), smbRuido2(p / 0.0015 + vec2(1.0, 6.0)));
            	vec3 cor = mix(branca, cinzenta, cinza) * (0.74 + 0.32 * alto);
            	cor = mix(cor, SMB_SANGUE * 1.1, 0.35 * smoothstep(0.90, 0.98, smbRuido2(p / 0.00035 + vec2(2.0, 9.0))) * (1.0 - cinza));
            	float sulco = 1.0 - smoothstep(0.00006, 0.00018, fenda);
            	cor = mix(cor, SMB_VINHO_MOLHADO * 0.85, sulco * 0.90);
            	cor = mix(cor, SMB_SANGUE * 0.8, (1.0 - smoothstep(0.0, 0.0012, prof)) * 0.6);
            	float mancha = smoothstep(0.62, 0.82, smbRuido2(p / 0.0050 + vec2(0.3, 9.1)) * 0.7 + 0.3 * smbRuido2(p / 0.0016 + vec2(4.0, 0.0)));
            	cor = mix(cor, SMB_SANGUE * 1.0, mancha * 0.25 * (1.0 - smoothstep(0.004, 0.012, prof)));
            	return vec4(cor, mix(mix(0.20, 0.30, alto) - 0.04 * smbRuido2(p / 0.0007), 0.15, max(sulco, mancha)));
            }
            vec4 smbDuraPorDentro(vec2 p)
            {
            	vec3 cor = mix(SMB_SANGUE * 1.3, SMB_DURA * 0.9, 0.20 + 0.25 * smbRuido2(p / 0.0030 + vec2(4.0, 1.0)));
            	float veia = 1.0 - smoothstep(0.0, 0.12, abs(smbRuido2(p / 0.0060 + vec2(7.7, 2.2)) - 0.5));
            	cor = mix(cor, SMB_SANGUE * 0.7, veia * 0.25);
            	float colado = smoothstep(0.62, 0.80, smbRuido2(p / 0.0045 + vec2(1.1, 6.6)) * 0.8 + 0.2 * smbRuido2(p / 0.0011));
            	vec3 massa = mix(SMB_SUBSTANCIA_CINZENTA * 1.05, SMB_SUBSTANCIA_BRANCA * 0.9, 0.45 * smbRuido2(p / 0.0010 + vec2(3.0, 3.0)));
            	cor = mix(cor, mix(massa, SMB_SANGUE, 0.25), colado);
            	vec4 filme = smbFilmeFresco(p, 0.0);
            	cor = mix(cor, filme.rgb, filme.a * 0.5);
            	return vec4(cor, mix(mix(0.20, 0.24, colado), 0.12, filme.a));
            }
            vec4 smbCascaCortada(vec2 p, float e, float couro, float calota, float dentro, float arco, float meio)
            {
            	if (e < couro)
            	{
            		vec4 pele = smbPeleRasgada(p, e, couro);
            		return vec4(mix(pele.rgb, mix(SMB_DERME_RASGADA * 0.85, SMB_SANGUE, 0.5), smoothstep(0.45, 0.9, e / couro) * 0.7), pele.a);
            	}
            	if (e < couro + calota)
            	{
            		float t = (e - couro) / calota;
            		float diploe = smoothstep(0.20, 0.40, t) * (1.0 - smoothstep(0.60, 0.80, t));
            		vec3 poros = smbCelula(p / 0.0005 + vec2(4.4, 0.9));
            		float furo = 1.0 - smoothstep(0.04, 0.20, poros.y - poros.x);
            		vec3 tabua = mix(SMB_OSSO * 0.96, SMB_OSSO_MANCHADO, 0.10 + 0.30 * smbRuido2(p / 0.0015 + vec2(9.1, 3.3)));
            		vec3 cor = mix(tabua, mix(tabua * 0.86, SMB_MEDULA * 1.3, furo * 0.75), diploe);
            		float mancha = smoothstep(0.45, 0.80, smbRuido2(p / 0.0030 + vec2(0.7, 5.9)) * 0.75 + 0.35 * smbRuido2(p / 0.0009 + vec2(3.3, 1.2)));
            		cor = mix(cor, SMB_SANGUE * 1.1, mancha * 0.85);
            		return vec4(cor, mix(mix(0.86, 0.55, diploe), 0.15, mancha));
            	}
            	float prof = e - couro - calota;
            	if (dentro > 0.5)
            	{
            		if (prof < SMB_DURA_FINA)
            			return vec4(mix(SMB_DURA, SMB_SANGUE, dentro < 1.5 ? 0.35 : 0.75) * (dentro < 1.5 ? 1.0 : 0.55), 0.30);
            		if (dentro < 1.5)
            			return smbCerebroCortado(p, prof - SMB_DURA_FINA, arco, meio);
            		return smbDuraPorDentro(p);
            	}
            	vec2 inclina;
            	return smbMusculoCortado(p, 3.1, inclina);
            }

            float smbQuebraDoCorte(int c)
            {
            	float perto = 0.09;
            	float quebra = 0.0;
            	for (int i = 0; i < 12; i++)
            	{
            		if (float(i) >= smbFeridas().x)
            			break;
            		float d = distance(smbFerida(i).xyz, smbCentro(c).xyz);
            		if (d < perto)
            		{
            			perto = d;
            			float tipo = smbFeridaInfo(i).x;
            			tipo -= tipo > 9.5 ? 10.0 : 0.0;
            			quebra = tipo > 2.5 || tipo < 0.5 ? 1.0 : 0.0;
            		}
            	}
            	return quebra;
            }
            vec4 smbOlhoC;
            vec3 smbNormalC;
            vec3 smbTangenteC;
            vec3 smbBitangenteC;

            vec4 smbDesfaz(mat4 m, vec4 v)
            {
            	vec3 a = m[0].xyz;
            	vec3 b = m[1].xyz;
            	vec3 c = m[2].xyz;
            	vec3 y = v.xyz - m[3].xyz * v.w;
            	float det = dot(a, cross(b, c));
            	return vec4(vec3(dot(cross(b, c), y), dot(cross(c, a), y), dot(cross(a, b), y)) / det, v.w);
            }

            vec3 smbGira(mat4 m, vec3 v)
            {
            	return m[0].xyz * v.x + m[1].xyz * v.y + m[2].xyz * v.z;
            }

            int smbEscolherTampa(int atual)
            {
            	smbOlhoC = smbOlho;
            	smbNormalC = smbNormal;
            	smbTangenteC = smbTangente;
            	smbBitangenteC = smbBitangente;
            	if (smbEstado().x < 1.5)
            		return atual;
            	vec4 noModelo = smbMatrizDoCorte(atual) * smbOlho;
            	int melhor = -1;
            	float perto = 1.0e9;
            	vec4 olhoMelhor = smbOlho;
            	for (int c = 0; c < @CORTES@; c++)
            	{
            		if (float(c) < smbEstado().x && smbCentro(c).w > -0.5)
            		{
            			vec4 o = smbDesfaz(smbMatrizDoCorte(c), noModelo);
            			vec3 paraOlho = o.w > 0.5 ? o.xyz - smbPos : -o.xyz;
            			vec3 n = smbCorte(c).xyz;
            			float frente = dot(n, paraOlho);
            			if (abs(frente) > 1.0e-7)
            			{
            				float t = (smbCorte(c).w - dot(n, smbPos)) / frente;
            				if (t > 0.0 && (o.w < 0.5 || t < 1.0) && t < perto)
            				{
            					vec3 rq = smbPos + paraOlho * t - smbCentro(c).xyz;
            					vec3 u = normalize(cross(n, abs(n.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            					vec3 w = cross(n, u);
            					vec2 p = vec2(dot(rq, u), dot(rq, w));
            					float limite = smbRaioDoCorte(p, c);
            					if (limite > 0.0 && length(p) <= limite * 1.02)
            					{
            						perto = t;
            						melhor = c;
            						olhoMelhor = o;
            					}
            				}
            			}
            		}
            	}
            	if (melhor < 0 || melhor == atual)
            		return atual;
            	mat4 m = smbMatrizDoCorte(melhor);
            	vec3 n2 = smbCorte(melhor).xyz;
            	vec3 u2 = normalize(cross(n2, abs(n2.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            	smbOlhoC = olhoMelhor;
            	smbNormalC = normalize(smbGira(m, n2)) * (abs(smbEstado().y - 1.0 - float(melhor)) < 0.5 ? -1.0 : 1.0);
            	smbTangenteC = normalize(smbGira(m, u2));
            	smbBitangenteC = normalize(smbGira(m, cross(n2, u2)));
            	return melhor;
            }

            vec3 smbTampa(int c)
            {
            	vec3 n = smbCorte(c).xyz;
            	vec3 raioDoOlho = smbPos * smbOlhoC.w - smbOlhoC.xyz;
            	float frente = dot(n, raioDoOlho);
            	vec3 q = smbPos;
            	if (abs(frente) > 1.0e-7)
            		q = smbPos + raioDoOlho * ((smbCorte(c).w - dot(n, smbPos)) / frente);
            	vec3 rq = q - smbCentro(c).xyz;
            	vec3 rp = smbPos - smbCentro(c).xyz;
            	rp -= n * dot(rp, n);
            	vec3 u = normalize(cross(n, abs(n.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            	vec3 w = cross(n, u);
            	vec2 p = vec2(dot(rq, u), dot(rq, w));
            	float contorno = smbRaioDoCorte(p, c);
            	float raio = contorno > 0.0 ? contorno : max(length(rp), 0.004);
            	vec4 osA = smbOssoA(c);
            	vec4 osB = smbOssoB(c);
            	bool casca = osA.w == 0.0 && osB.x > 0.0;
            	vec2 pA = vec2(dot(osA.xyz, u), dot(osA.xyz, w));
            	vec2 pB = vec2(dot(osB.xyz, u), dot(osB.xyz, w));
            	vec3 olho = normalize(smbOlhoC.w > 0.5 ? smbOlhoC.xyz - smbPos : -smbOlhoC.xyz);
            	vec2 deslize = vec2(dot(olho, u), dot(olho, w)) / max(abs(dot(olho, n)), 0.35);
            	float rasgo = (smbRuido2(p / 0.0021 + vec2(3.7, 1.1)) - 0.5) * 0.0012 + (smbRuido2(p / 0.0005 + vec2(1.3, 8.1)) - 0.5) * 0.0004;
            	float e = raio - length(p) + rasgo;
            	float faixa = SMB_COURO + SMB_CALOTA;
            	vec3 elipse = (rq - osA.xyz) / (casca ? osB.xyz : vec3(1.0));
            	float h = -0.0003 * (1.0 - smoothstep(0.0, SMB_PELE_DO_CORTE * 2.0, e));
            	if (casca)
            	{
            		h += 0.0004 * smoothstep(SMB_COURO, SMB_COURO + 0.0005, e) * (1.0 - smoothstep(faixa - 0.0005, faixa, e));
            		h -= 0.0004 * smoothstep(faixa, faixa + 0.0012, e) * (1.0 - step(1.0, length(elipse)));
            	}
            	else
            	{
            		if (osA.w > 0.0)
            			h += 0.0006 * (1.0 - smoothstep(0.85, 1.05, length(p - pA) / osA.w));
            		else if (osA.w < 0.0)
            			h += 0.0006 * (1.0 - smoothstep(0.85, 1.05, length(p - pA) / (-osA.w * 1.18)));
            		if (osB.w > 0.0)
            			h += 0.0006 * (1.0 - smoothstep(0.85, 1.05, length(p - pB) / osB.w));
            		if (osB.w < 0.0)
            			h -= 0.0016 * (1.0 - smoothstep(0.50, 0.66, length(p - pB) / -osB.w));
            	}
            	p += deslize * h;
            	e = raio - length(p) + rasgo;
            	vec2 radial = smbDirecao(p);
            	vec3 cor;
            	float aspero;
            	vec2 inclina;
            	vec2 relevo;
            	float cobre;
            	if (casca)
            	{
            		vec3 borda = ((u * radial.x + w * radial.y) * raio - osA.xyz) / osB.xyz;
            		float garganta = (1.0 - smoothstep(-1.25, -1.05, borda.y)) * smoothstep(-0.95, -0.70, borda.z);
            		float calota = SMB_CALOTA * (0.55 + 0.90 * smbRuido2(p / 0.0042 + vec2(6.4, 1.8))) * (1.0 - smoothstep(0.35, 0.75, garganta));
            		float couro = SMB_COURO * (0.60 + 0.80 * smbRuido2(p / 0.0050 + vec2(2.2, 7.1)));
            		float ell = length(elipse);
            		float meio = abs(u.x * p.x + w.x * p.y + smbCentro(c).x + (smbRuido2(p / 0.0060 + vec2(2.7, 0.4)) - 0.5) * 0.0030
            			+ (smbRuido2(p / 0.0018 + vec2(0.9, 5.4)) - 0.5) * 0.0010);
            		smbRelevoCerebro = vec2(0.0);
            		vec4 camada = smbCascaCortada(p, e, couro, calota, ell < 1.0 ? 1.0 : 0.0, atan(p.y, p.x) * raio, meio);
            		cor = camada.rgb;
            		aspero = camada.a;
            		inclina = smbRelevoCerebro + radial * (0.45 * smoothstep(couro - 0.0004, couro, e) * (1.0 - smoothstep(couro, couro + 0.0005, e))
            			- 0.45 * smoothstep(couro + calota - 0.0005, couro + calota, e) * (1.0 - smoothstep(couro + calota, couro + calota + 0.0006, e)));
            		float base = smoothstep(0.90, 0.95, ell) * (1.0 - smoothstep(1.0, 1.06, ell)) * smoothstep(couro + calota, couro + calota + 0.0008, e)
            			* (1.0 - smoothstep(-0.45, -0.25, elipse.y));
            		smbCamada(cor, aspero, inclina, vec4(mix(SMB_OSSO * 0.9, SMB_OSSO_MANCHADO, 0.3), 0.80), inclina, base);
            		if (ell >= 1.0 && e > couro + calota)
            		{
            			vec4 filme = smbFilmeFresco(p, 0.0);
            			smbCamada(cor, aspero, inclina, vec4(filme.rgb, 0.12), inclina * 0.25, filme.a);
            		}
            	}
            	else
            	{
            		bool pescoco = osA.w > 0.0 && osB.w < 0.0;
            		float quebra = smbQuebraDoCorte(c);
            		vec4 camada = smbMusculoCortado(p, 0.0, inclina);
            		cor = camada.rgb;
            		aspero = camada.a;
            		float gordura = (0.0004 + 0.0018 * smbRuido2(p / 0.006 + vec2(4.1, 0.7))) * (pescoco ? 0.5 : 1.0);
            		float naGordura = smoothstep(SMB_PELE_DO_CORTE, SMB_PELE_DO_CORTE + 0.0002, e)
            			* (1.0 - smoothstep(SMB_PELE_DO_CORTE + gordura - 0.0002, SMB_PELE_DO_CORTE + gordura, e));
            		if (naGordura > 0.0)
            			smbCamada(cor, aspero, inclina, smbGorduraCortada(p), vec2(0.0), naGordura);
            		vec4 filme = smbFilmeFresco(p, 0.0);
            		smbCamada(cor, aspero, inclina, vec4(filme.rgb, 0.12), inclina * 0.25, filme.a);
            		if (pescoco)
            		{
            			camada = smbPescocoCortado(p, pA, osA.w, pB, -osB.w, quebra, relevo, cobre);
            			smbCamada(cor, aspero, inclina, camada, relevo, cobre);
            		}
            		if (osA.w < 0.0)
            		{
            			camada = smbLombarCortada(p, pA, -osA.w, pB, e, quebra, relevo, cobre);
            			smbCamada(cor, aspero, inclina, camada, relevo, cobre);
            		}
            		if (osA.w > 0.0 && !pescoco)
            		{
            			camada = smbOssoCortado(p - pA, osA.w, 1.3 + smbCentro(c).y * 7.0, 0.0, quebra, relevo, cobre);
            			smbCamada(cor, aspero, inclina, camada, relevo, cobre);
            		}
            		if (osB.w > 0.0)
            		{
            			camada = smbOssoCortado(p - pB, osB.w, 4.7 + smbCentro(c).y * 7.0, 0.0, quebra, relevo, cobre);
            			smbCamada(cor, aspero, inclina, camada, relevo, cobre);
            		}
            		else if (osB.w < 0.0)
            		{
            			camada = smbTraqueiaCortada(p - pB, -osB.w, smbDirecao(pA - pB), relevo, cobre);
            			smbCamada(cor, aspero, inclina, camada, relevo, cobre);
            		}
            		float naPele = 1.0 - smoothstep(SMB_PELE_DO_CORTE - 0.0002, SMB_PELE_DO_CORTE + 0.0001, e);
            		if (naPele > 0.0)
            			smbCamada(cor, aspero, inclina, smbPeleRasgada(p, e, SMB_PELE_DO_CORTE), inclina, naPele);
            	}
            	inclina += radial * 0.6 * (1.0 - smoothstep(0.0, SMB_PELE_DO_CORTE * 1.5, e));
            	smbAspero = aspero;
            	smbInclina = inclina;
            	smbBordaDaTampa = e;
            	return cor;
            }

            vec3 smbTampaDaMalha(int c, vec3 pano)
            {
            	vec3 cor = smbTampa(c);
            	if (smbEstado().z > 0.5 && smbBordaDaTampa < SMB_ANEL_DO_PANO)
            	{
            		cor = pano * SMB_DENTRO_DA_ROUPA;
            		smbAspero = 0.9;
            		smbInclina = vec2(0.0);
            	}
            	return cor;
            }

            int smbRolha()
            {
            	smbOlhoC = smbOlho;
            	smbNormalC = smbNormal;
            	smbTangenteC = smbTangente;
            	smbBitangenteC = smbBitangente;
            	int atual = int(smbCorteN + 0.5);
            	vec4 noModelo = smbMatrizDoCorte(atual) * smbOlho;
            	bool noPlano = abs(dot(smbPos, smbCorte(atual).xyz) - smbCorte(atual).w) <= 1.0e-4;
            	int melhor = -1;
            	float longe = -1.0e9;
            	vec4 olhoMelhor = smbOlho;
            	for (int c = 0; c < @CORTES@; c++)
            	{
            		if (float(c) < smbEstado().x && smbCentro(c).w > -0.5 && (!noPlano || c == atual))
            		{
            			vec4 o = smbDesfaz(smbMatrizDoCorte(c), noModelo);
            			vec3 paraOlho = o.w > 0.5 ? o.xyz - smbPos : -o.xyz;
            			vec3 n = smbCorte(c).xyz;
            			float frente = dot(n, paraOlho);
            			if (abs(frente) > 1.0e-7)
            			{
            				float t = (smbCorte(c).w - dot(n, smbPos)) / frente;
            				if ((o.w < 0.5 || t < 1.0) && t > longe)
            				{
            					vec3 rq = smbPos + paraOlho * t - smbCentro(c).xyz;
            					vec3 u = normalize(cross(n, abs(n.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            					vec3 w = cross(n, u);
            					vec2 p = vec2(dot(rq, u), dot(rq, w));
            					float limite = smbRaioDoCorte(p, c);
            					if (limite > 0.0 && length(p) <= limite * 1.02)
            					{
            						longe = t;
            						melhor = c;
            						olhoMelhor = o;
            					}
            				}
            			}
            		}
            	}
            	if (melhor < 0 || melhor == atual)
            		return melhor;
            	mat4 m = smbMatrizDoCorte(melhor);
            	vec3 n2 = smbCorte(melhor).xyz;
            	vec3 u2 = normalize(cross(n2, abs(n2.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            	smbOlhoC = olhoMelhor;
            	smbNormalC = normalize(smbGira(m, n2)) * (abs(smbEstado().y - 1.0 - float(melhor)) < 0.5 ? -1.0 : 1.0);
            	smbTangenteC = normalize(smbGira(m, u2));
            	smbBitangenteC = normalize(smbGira(m, cross(n2, u2)));
            	return melhor;
            }

            vec3 smbParaMundo(vec3 v)
            {
            	return v.x * smbEixoX + v.y * smbEixoY + v.z * smbEixoZ;
            }

            vec3 smbNormalDaMarca(vec3 n)
            {
            	return dot(smbRelevo, smbRelevo) > 0.25 ? normalize(mix(n, normalize(smbParaMundo(smbRelevo)), 0.85)) : n;
            }
            vec3 smbNormalDaTampa()
            {
            	return normalize(normalize(smbNormalC) + smbInclina.x * smbTangenteC + smbInclina.y * smbBitangenteC);
            }

            vec4 smbBordaDoPedaco(float borda, vec3 p)
            {
            	float n = smbRuido2(vec2(p.x + p.z, p.y) * 420.0);
            	vec3 cru = mix(SMB_MUSCULO * 0.9, SMB_SANGUE * 1.2, 0.5 + 0.4 * n);
            	vec3 rasgada = mix(SMB_DERME_RASGADA * 0.75, SMB_SANGUE_SECO, 0.35 + 0.4 * n);
            	vec3 cor = mix(rasgada, cru, smoothstep(0.55, 0.95, borda));
            	if (smbCelula(1).w > 0.5)
            		cor = mix(cor, mix(SMB_OSSO * 0.92, SMB_SANGUE_SECO, 0.3 * n), smoothstep(0.82, 0.97, borda));
            	smbAspero = mix(0.70, 0.20, smoothstep(0.20, 0.70, borda));
            	return vec4(cor, 0.95 * smoothstep(0.0, 0.35, borda));
            }

            vec3 smbCarneDoPedaco(vec3 p)
            {
            	float tipo = smbCelula(1).w;
            	vec2 q = vec2(p.x + p.z, p.y);
            	if (tipo > 0.5)
            	{
            		vec3 r = p - vec3(0.0, 0.912, 0.020);
            		q = vec2(atan(r.z, r.x), atan(r.y, length(r.xz))) * 0.05;
            	}
            	float d = smbDistBorda + (smbRuido2(q * 520.0) - 0.5) * 0.0006;
            	vec4 camada;
            	if (tipo > 0.5)
            	{
            		float couro = 0.0010;
            		float calota = 0.0040 * (0.75 + 0.50 * smbRuido2(q * 140.0 + vec2(6.4, 1.8)));
            		camada = smbCascaCortada(q, d, couro, calota, tipo < 1.5 ? 2.0 : 0.0, 0.0, 1.0);
            		camada.rgb = mix(camada.rgb, SMB_SANGUE_SECO * 0.55, 1.0 - smoothstep(0.0, 0.00025, d));
            	}
            	else
            	{
            		vec2 inclina;
            		camada = smbMusculoCortado(q, 5.3, inclina);
            		float gordura = 0.0004 + 0.0014 * smbRuido2(q * 160.0 + vec2(4.1, 0.7));
            		camada = mix(camada, smbGorduraCortada(q), smoothstep(0.0007, 0.0009, d) * (1.0 - smoothstep(0.0007 + gordura, 0.0009 + gordura, d)));
            		camada = mix(camada, smbPeleRasgada(q, d, 0.0008), 1.0 - smoothstep(0.0006, 0.0009, d));
            		vec4 filme = smbFilmeFresco(q, 0.0);
            		camada = mix(camada, vec4(filme.rgb, 0.12), filme.a * smoothstep(0.0040, 0.0070, d));
            	}
            	smbAspero = camada.a;
            	return camada.rgb;
            }

            float smbBorda(int c)
            {
            	vec3 r = smbPos - smbCentro(c).xyz;
            	float casca = smbOssoA(c).w == 0.0 && smbOssoB(c).x > 0.0 ? 1.0 : 0.0;
            	float n1 = smbRuido2(vec2(r.x + r.z, r.y) / 0.0065 + vec2(1.3, 4.1));
            	float n2 = smbRuido2(vec2(r.y - r.z, r.x) / 0.0024 + vec2(6.2, 0.4));
            	float largura = mix(0.014, 0.0055, casca) * (0.35 + 0.85 * n1 + 0.30 * n2);
            	return 0.85 * smoothstep(-largura, -0.15 * largura, smbLado);
            }
            """.replace("@CORTES@", Integer.toString(CORTES_MAX));
    static final String CONSTANTES_DO_PANO = "const float SMB_ANEL_DO_PANO = " + ANEL_DO_PANO + ";\nconst float SMB_DENTRO_DA_ROUPA = "
            + GoreCorteLivre.DENTRO_DA_ROUPA + ";\n";
    static final String COMUM_RASGO = """
            const float SMB_MILIMETRO = 0.00058;
            const float SMB_FAIXA_DAS_MANCHAS = 95.0;
            const float SMB_ALTO_DO_RASGO = 200.0;
            const float SMB_RAIO_DO_ARCO = 140.0;
            const vec3 SMB_RASGO_CRU = vec3(0.541, 0.086, 0.063);
            const vec3 SMB_RASGO_VIVO = vec3(0.604, 0.063, 0.063);
            const vec3 SMB_RASGO_VIVO_CLARO = vec3(0.722, 0.110, 0.102);
            const vec3 SMB_RASGO_COAGULO = vec3(0.102, 0.016, 0.016);

            bool smbTemRasgo(int c)
            {
            	return int(smbRasgo(32) + 0.5) - 1 == c;
            }

            float smbFinoDoRasgo(vec2 circulo, float semente)
            {
            	float onda = (smbRuido2(circulo * 11.0 + vec2(semente * 3.1, semente * 1.7)) - 0.5) * 3.2;
            	float crista = (1.0 - 2.0 * abs(2.0 * smbRuido2(circulo * 23.0 + vec2(semente * 5.3, 2.9 + semente)) - 1.0)) * 0.9;
            	return onda + crista;
            }

            float smbAlturaDoRasgo(vec2 p, vec2 circulo)
            {
            	float caixa = (atan(p.y, p.x) + 3.14159265) * 5.09295818 - 0.5;
            	float base = floor(caixa);
            	int i0 = int(base);
            	i0 = i0 < 0 ? i0 + 32 : (i0 > 31 ? i0 - 32 : i0);
            	int i1 = i0 == 31 ? 0 : i0 + 1;
            	float altura = mix(smbRasgo(i0), smbRasgo(i1), caixa - base) + smbFinoDoRasgo(circulo, smbRasgo(34));
            	return min(altura, smbRasgo(33));
            }

            float smbBordaDoRasgo(int c, float sobra)
            {
            	vec3 r = smbPos - smbCentro(c).xyz;
            	float n1 = smbRuido2(vec2(r.x + r.z, r.y) / 0.0065 + vec2(1.3, 4.1));
            	float n2 = smbRuido2(vec2(r.y - r.z, r.x) / 0.0024 + vec2(6.2, 0.4));
            	float largura = 0.014 * (0.35 + 0.85 * n1 + 0.30 * n2);
            	return 0.85 * smoothstep(-largura, -0.15 * largura, -sobra * SMB_MILIMETRO);
            }

            float smbManchaFbm(vec2 q)
            {
            	return (smbRuido2(q) + 0.5 * smbRuido2(q * 2.0 + vec2(13.1, 7.3)) + 0.25 * smbRuido2(q * 4.0 + vec2(26.2, 14.6))) / 1.75;
            }

            vec4 smbManchasCruas(vec2 circulo, float arco, float sobra, float semente)
            {
            	vec2 q = vec2(arco, sobra);
            	float costas = smoothstep(0.1, 0.8, -circulo.y);
            	float lugar = 0.30 + 0.70 * max(pow(abs(circulo.x), 1.5), costas);
            	float n1 = smbManchaFbm(q / vec2(34.0, 26.0) + vec2(semente * 1.9, 0.7));
            	float limite = 0.40 + 0.34 * smoothstep(0.0, 85.0, sobra) + 0.22 * (1.0 - lugar);
            	if (n1 > limite)
            	{
            		vec3 cel = smbCelula(q / 5.5 + vec2(semente * 2.3, 0.4));
            		float rach = 1.0 - smoothstep(0.02, 0.09, cel.y - cel.x);
            		vec3 cru = mix(SMB_RASGO_CRU, SMB_RASGO_VIVO_CLARO, smbRuido2(q / 3.0 + vec2(semente, 3.3)));
            		cru = mix(cru, SMB_RASGO_COAGULO, clamp(rach * 0.9 + 0.6 * smoothstep(0.55, 0.75, smbRuido2(q / 9.0 + vec2(semente + 2.0, 5.9))), 0.0, 1.0));
            		return vec4(cru, 1.0);
            	}
            	if (sobra < 4.0 + 6.0 * smbRuido2(vec2(arco / 12.0 + semente, 1.0)))
            		return vec4(SMB_RASGO_VIVO * 0.9, 0.45);
            	if (n1 > limite - 0.035)
            		return vec4(SMB_RASGO_VIVO * 0.545, 0.55);
            	return vec4(0.0);
            }

            bool smbRasgar(int c)
            {
            	vec3 n = smbCorte(c).xyz;
            	float acima = (smbEstado().y > 0.5 ? 1.0 : -1.0) * (dot(smbPos, n) - smbCorte(c).w) / SMB_MILIMETRO;
            	if (acima > SMB_ALTO_DO_RASGO)
            		return false;
            	vec3 r = smbPos - smbCentro(c).xyz;
            	vec3 u = normalize(cross(n, abs(n.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)));
            	vec3 w = cross(n, u);
            	vec2 p = vec2(dot(r, u), dot(r, w));
            	vec2 circulo = p / max(length(p), 1.0e-6);
            	float sobra = acima - smbAlturaDoRasgo(p, circulo);
            	if (sobra < 0.0)
            		return true;
            	if (smbFeridas().z < 0.5)
            		smbSangue = smbBordaDoRasgo(c, sobra);
            	if (sobra > SMB_FAIXA_DAS_MANCHAS || smbRasgo(35) < 0.5)
            		return false;
            	float angulo = atan(p.y, p.x);
            	float semente = smbRasgo(34);
            	vec4 mancha = smbManchasCruas(circulo, (angulo + 3.14159265) * SMB_RAIO_DO_ARCO, sobra, semente);
            	float costura = 0.5 * (1.0 - smoothstep(0.0, 0.35, 3.14159265 - abs(angulo)));
            	if (costura > 0.0)
            	{
            		float volta = (angulo + (angulo > 0.0 ? -3.14159265 : 9.42477796)) * SMB_RAIO_DO_ARCO;
            		mancha = mix(mancha, smbManchasCruas(circulo, volta, sobra, semente), costura);
            	}
            	if (mancha.a > smbMarca.a)
            	{
            		smbMarca = mancha;
            		smbAspero = mancha.a > 0.9 ? 0.25 : 0.55;
            	}
            	return false;
            }

            """;
    static final String COMUM_FRAGMENTO = String.join("", COMUM_ANTES, CONSTANTES_DO_PANO, COMUM_CORTE, COMUM_RASGO);
    static final float CHAVE_DA_CLASSE = 3.0f;
    static final String COR_DA_CLASSE = "\nuniform float SmbFace;\n\nvoid smbClasse(float classe)\n{\n\tif (abs(SmbFrente) < 2.0 || smbAtivo < 0.5)\n\t\treturn;\n"
            + "\tbool perto = dot(normalize(vertNormal), smbVista.xyz) > 0.0;\n"
            + "\tvec3 cor = classe > 1.5 ? vec3(0.0, 0.0, 1.0) : classe > 0.5 ? (perto ? vec3(1.0, 0.0, 0.0) : vec3(1.0, 0.0, 1.0))"
            + " : (perto ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 1.0, 0.0));\n"
            + "\tgl_FragColor = vec4(cor * ((SmbFace >= 0.0) ? 1.0 : 0.5) * gl_FragColor.a, gl_FragColor.a);\n}\n\n";
    static final String RASGO_NA_FRENTE = "\t\telse if (smbMembro >= 0.5 && smbTemRasgo(smbC))\n\t\t{\n\t\t\tif (smbRasgar(smbC))\n\t\t\t\tdiscard;\n\t\t}\n";
    static final String FRAGMENTO_DECLARA = VARIAVEIS.replace("float smb", "varying float smb").replace("vec2 smb", "varying vec2 smb")
            .replace("vec3 smb", "varying vec3 smb").replace("vec4 smb", "varying vec4 smb") + SOLTAS + DESEMPACOTAR + ACESSO_FRAGMENTO + SUMIR + MARCAS + LUZ_DO_JOGO + COMUM_FRAGMENTO + COR_DA_CLASSE;
    static final String FRAGMENTO_COMECO = "\n\tsmbDesempacotar();\n" + PEDACO_COMECO
            + "\t\tif ((smbVista.w < 0.0) != (SmbFace >= 0.0))\n\t\t{\n"
            + "\t\t\tvec3 smbDentroN = -normalize(vertNormal);\n\t\t\tvec3 smbCarne = smbCarneDoPedaco(smbCelPos);\n"
            + "\t\t\tgl_FragColor = vec4(Alpha * (smbCarne * smbLuz(smbDentroN) + smbBrilho(smbDentroN, smbAspero)), Alpha);\n\t\t\treturn;\n\t\t}\n"
            + PEDACO_FRENTE
            + "\tsmbModo = SmbFeridas.z > 0.5 ? 1.0 : 0.0;\n"
            + "\tif (smbSumir())\n\t{\n"
            + "\t\tif (smbAtivo < 0.5 || smbCorpo < 0.5 || (smbVista.w < 0.0) == (SmbFace >= 0.0) && abs(dot(smbPos, smbCorte(int(smbCorteN + 0.5)).xyz) - smbCorte(int(smbCorteN + 0.5)).w) > 1.0e-4 || texture2D(Texture, texCoords).w < 0.01 && abs(dot(smbPos, smbCorte(int(smbCorteN + 0.5)).xyz) - smbCorte(int(smbCorteN + 0.5)).w) > 1.0e-4)\n"
            + "\t\t\tdiscard;\n"
            + "\t\tint smbR = smbRolha();\n\t\tif (smbR < 0)\n\t\t\tdiscard;\n"
            + "\t\tvec3 smbCorR = smbTampaDaMalha(smbR, texture2D(Texture, texCoords).rgb);\n\t\tvec3 smbNR = smbNormalDaTampa();\n"
            + "\t\tgl_FragColor = vec4(Alpha * (smbCorR * smbLuz(smbNR) + smbBrilho(smbNR, smbAspero)), Alpha);\n"
            + "\t\tsmbClasse(2.0);\n\t\treturn;\n\t}\n"
            + "\tif (smbAtivo > 0.5)\n\t{\n"
            + "\t\tint smbC = int(smbCorteN + 0.5);\n"
            + "\t\tbool smbFora = (smbVista.w < 0.0) == (SmbFace >= 0.0);\n"
            + "\t\tif (!smbFora && smbCorpo > 0.5)\n\t\t{\n"
            + "\t\t\tif (texture2D(Texture, texCoords).w < 0.01)\n\t\t\t\tdiscard;\n"
            + "\t\t\tsmbC = smbEscolherTampa(smbC);\n"
            + "\t\t\tvec3 smbCor = smbTampaDaMalha(smbC, texture2D(Texture, texCoords).rgb);\n\t\t\tvec3 smbN = smbNormalDaTampa();\n"
            + "\t\t\tgl_FragColor = vec4(Alpha * (smbCor * smbLuz(smbN) + smbBrilho(smbN, smbAspero)), Alpha);\n"
            + "\t\t\tsmbClasse(1.0);\n\t\t\treturn;\n\t\t}\n"
            + "\t\tif (!smbFora)\n\t\t\tdiscard;\n"
            + RASGO_NA_FRENTE
            + "\t\telse if (smbMembro > 0.5 && SmbFeridas.z < 0.5)\n\t\t\tsmbSangue = smbBorda(smbC);\n\t}\n"
            + "\tif (SmbFeridas.x > 0.5 && SmbFeridas.y > 0.5 && !smbCelAtiva() && (smbAtivo < 0.5 || (smbVista.w < 0.0) == (SmbFace >= 0.0)))\n\t{\n"
            + "\t\tsmbFerir();\n"
            + "\t\tif (smbBuraco > 0.5)\n\t\t\tdiscard;\n\t}\n";
    static final float DENTRO_DA_ROUPA = 0.8f;
    static final String FRAGMENTO_FIM = "\tgl_FragColor.rgb = mix(gl_FragColor.rgb, gl_FragColor.rgb * vec3(0.45, 0.10, 0.09), smbSangue);\n"
            + "\tif (smbDentro > 0.5)\n\t{\n\t\tvec3 smbPano = texture2D(Texture, texCoords).xyz;\n"
            + "\t\tif (HueChange != 0.0)\n\t\t\tsmbPano = hueShift(smbPano, HueChange);\n"
            + "\t\tgl_FragColor.rgb = Alpha * smbPano * TintColour * vertColour * " + DENTRO_DA_ROUPA + " * smbLuz(-normalize(vertNormal));\n\t}\n"
            + "\tif (smbMarca.a > 0.0)\n"
            + "\t{\n\t\tvec3 smbNm = smbNormalDaMarca(normalize(vertNormal));\n"
            + "\t\tgl_FragColor.rgb = mix(gl_FragColor.rgb, Alpha * (smbMarca.rgb * smbLuz(smbNm) + smbBrilho(smbNm, smbAspero)), smbMarca.a);\n\t}\n"
            + "\tif (smbEnsopado > 0.0)\n"
            + "\t\tgl_FragColor.rgb = mix(gl_FragColor.rgb, gl_FragColor.rgb * vec3(0.30, 0.08, 0.07), smbEnsopado);\n"
            + "\tsmbClasse(0.0);\n";
    private static volatile boolean corDaClasse;
    private static final Map<IsoGameCharacter, List<Pedido>> CORTES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<HumanVisual, Lido> LIDOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, Map<List<Pedido>, Optional<Conjunto>>> CONJUNTOS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, String> MALHAS = new ConcurrentSkipListMap<>();
    private static final Map<Integer, Locais> LOCAIS = new ConcurrentHashMap<>();
    private static final int CONJUNTOS_POR_MALHA = 256;
    static final Conjunto FORA_DO_PEDACO = foraDoPedaco();
    private static volatile long malhasSuperadas;
    private static volatile long conjuntosDescartados;
    private static volatile long vagasCheias;
    private static volatile long semPaleta;
    private static final Map<Object, Object[]> GEOMETRIAS = Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final Map<String, Integer> SHADERS = new ConcurrentSkipListMap<>();
    private static final FloatBuffer ZEROS = BufferUtils.createFloatBuffer(OSSOS);
    private static final FloatBuffer ZEROS_DA_CELULA = BufferUtils.createFloatBuffer(GorePreFratura.TEXELS * 4);
    private static final FloatBuffer FERIDA = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_DIR = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_INFO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_EIXO = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final FloatBuffer FERIDA_FORMA = BufferUtils.createFloatBuffer(GoreFeridaVisivel.MAXIMO * 4);
    private static final Map<SkinningData, Map<String, Vector3f>> POSICOES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, Integer> TIPO_DA_MALHA = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long quadrosComFerida;
    private static volatile long cortes;
    private static volatile long quadros;
    private static volatile long quadrosDaParte;
    private static volatile long marcasLidas;
    private static volatile long semPersonagem;
    private static volatile long semDono;
    private static volatile long deCadaver;
    private static volatile long pedidosDaParte;
    private static volatile long doModeloAnimado;
    private static volatile long atlasDoCadaver;
    private static volatile long atlasDivergentes;
    private static final java.util.Set<String> ATLAS_ANOTADOS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static volatile long semPele;
    private static volatile long chamadas;
    private static volatile long comCelula;
    private static volatile long comPedido;
    private static volatile long semPlano;
    private static volatile long malhasForaDoPedaco;
    private static volatile long falhas;
    private static volatile long marcados;
    private static volatile long avisosEnviados;
    private static volatile long avisosNoZumbi;
    private static volatile long avisosNoCadaver;
    private static volatile long avisosSemAlvo;
    private static volatile String ultimaFalha = "";
    private static volatile String ultimoPlano = "";

    record Pedido(String osso, float fracao, boolean parte, String plano, boolean feminino, String borda, int variante) {
        Pedido(String osso, float fracao) {
            this(osso, fracao, false, null, false, null, 0);
        }

        Pedido(String osso, float fracao, boolean parte) {
            this(osso, fracao, parte, null, false, null, 0);
        }

        Pedido(String osso, float fracao, boolean parte, String plano, boolean feminino) {
            this(osso, fracao, parte, plano, feminino, null, 0);
        }

        Pedido doSexo(boolean mulher) {
            return plano == null && borda == null || mulher == feminino ? this : new Pedido(osso, fracao, parte, plano, mulher, borda, variante);
        }
    }

    record Plano(float nx, float ny, float nz, float d, float cx, float cy, float cz, int tampa, float[] anatomia, Set<String> membro,
            String descricao, float[] perfil) {
    }

    record Conjunto(List<Plano> planos, FloatBuffer ossos, FloatBuffer bind, boolean parte, FloatBuffer corte, FloatBuffer centro,
            FloatBuffer ossoA, FloatBuffer ossoB, FloatBuffer perfil, FloatBuffer rasgo, boolean foraDoPedaco) {
    }

    private record Lido(List<String> marcas, boolean feminino, List<Pedido> pedidos) {
    }

    private static final class Locais {
        final int estado;
        final int corte;
        final int ossos;
        final int bind;
        final int centro;
        final int raio;
        final int ossoA;
        final int ossoB;
        final int frente;
        final int face;
        final int perfil;
        final int feridas;
        final int ferida;
        final int feridaDir;
        final int feridaInfo;
        final int feridaEixo;
        final int feridaForma;
        final int celula;
        final int rasgo;
        final int matrizCorte;
        boolean zerado;

        Locais(int programa) {
            estado = GL20.glGetUniformLocation(programa, "SmbEstado");
            rasgo = GL20.glGetUniformLocation(programa, "SmbRasgo");
            matrizCorte = GL20.glGetUniformLocation(programa, "SmbMatrizCorte");
            celula = GL20.glGetUniformLocation(programa, "SmbCelula");
            corte = GL20.glGetUniformLocation(programa, "SmbCorte");
            ossos = GL20.glGetUniformLocation(programa, "SmbOssos");
            bind = GL20.glGetUniformLocation(programa, "SmbBind");
            centro = GL20.glGetUniformLocation(programa, "SmbCentro");
            raio = GL20.glGetUniformLocation(programa, "SmbRaio");
            ossoA = GL20.glGetUniformLocation(programa, "SmbOssoA");
            ossoB = GL20.glGetUniformLocation(programa, "SmbOssoB");
            frente = GL20.glGetUniformLocation(programa, "SmbFrente");
            face = GL20.glGetUniformLocation(programa, "SmbFace");
            perfil = GL20.glGetUniformLocation(programa, "SmbPerfil");
            feridas = GL20.glGetUniformLocation(programa, "SmbFeridas");
            ferida = GL20.glGetUniformLocation(programa, "SmbFerida");
            feridaDir = GL20.glGetUniformLocation(programa, "SmbFeridaDir");
            feridaInfo = GL20.glGetUniformLocation(programa, "SmbFeridaInfo");
            feridaEixo = GL20.glGetUniformLocation(programa, "SmbFeridaEixo");
            feridaForma = GL20.glGetUniformLocation(programa, "SmbFeridaForma");
        }
    }

    private GoreCorteLivre() {
    }

    static FloatBuffer matrizesDoCorte(FloatBuffer paleta, FloatBuffer centro, FloatBuffer saida) {
        saida.clear();
        int inicio = paleta.position();
        for (int c = 0; c < CORTES_MAX; c++) {
            int osso = (int) (centro.get(c * 4 + 3) + 0.5f);
            int at = inicio + osso * 16;
            boolean tem = osso >= 0 && at + 16 <= paleta.limit();
            for (int k = 0; k < 16; k++) {
                saida.put(c * 16 + k, tem ? paleta.get(at + k) : 0.0f);
            }
        }
        saida.position(0).limit(CORTES_MAX * 16);
        return saida;
    }

    static float etiqueta(int mascara, int vaga) {
        return mascara * FAIXA + vaga + 1;
    }

    static int mascaraDa(float etiqueta) {
        return etiqueta > 0.5f ? (int) Math.floor((etiqueta - 0.5f) / FAIXA) : 0;
    }

    static int vagaDa(float etiqueta) {
        return Math.round(etiqueta) - mascaraDa(etiqueta) * FAIXA - 1;
    }

    static String lado(int c) {
        int g = c / 4;
        int k = Math.min(4, CORTES_MAX - g * 4);
        if (k == 1) {
            return "smbPacoteB.w";
        }
        return "smbLados" + g + "." + "xyzw".charAt(c - g * 4);
    }

    static String ladosDeclarados() {
        StringBuilder s = new StringBuilder();
        for (int g = 0; g * 4 < CORTES_MAX; g++) {
            int k = Math.min(4, CORTES_MAX - g * 4);
            if (k > 1) {
                s.append("vec").append(k).append(" smbLados").append(g).append(";\n");
            }
        }
        return s.toString();
    }

    static String ladosZerados() {
        StringBuilder s = new StringBuilder();
        for (int g = 0; g * 4 < CORTES_MAX; g++) {
            int k = Math.min(4, CORTES_MAX - g * 4);
            s.append(k == 1 ? "\tsmbLadoResto = 0.0;\n" : "\tsmbLados" + g + " = vec" + k + "(0.0);\n");
        }
        return s.toString();
    }

    static String ladosEscritos() {
        StringBuilder s = new StringBuilder();
        for (int g = 0; g * 4 < CORTES_MAX; g++) {
            int k = Math.min(4, CORTES_MAX - g * 4);
            s.append(k == 1 ? "\tsmbLadoResto = " : "\tsmbLados" + g + " = vec" + k + "(");
            for (int j = 0; j < k; j++) {
                s.append(j == 0 ? "" : ", ").append("smbL[").append(g * 4 + j).append("]");
            }
            s.append(k == 1 ? ";\n" : ");\n");
        }
        return s.toString();
    }

    static String maiorLado() {
        String e = lado(0);
        for (int c = 1; c < CORTES_MAX; c++) {
            e = "max(" + e + ", " + lado(c) + ")";
        }
        return e;
    }

    static String contagem() {
        return "corte_livre_shaders=" + SHADERS.toString().replace(" ", "") + " corte_livre_cortes=" + cortes + " corte_livre_quadros="
                + quadros + " corte_livre_avessos=" + avessos + " corte_livre_quadros_da_parte=" + quadrosDaParte + " corte_livre_marcas=" + marcasLidas
                + " corte_livre_marcados=" + marcados + " corte_livre_avisos=" + avisosEnviados + "/" + avisosNoZumbi + "/"
                + avisosNoCadaver + "/" + avisosSemAlvo
                + " corte_livre_sem_personagem=" + semPersonagem + " corte_livre_sem_dono=" + semDono + " corte_livre_de_cadaver="
                + deCadaver + " corte_livre_pedidos_da_parte=" + pedidosDaParte + " corte_livre_modelo_animado=" + doModeloAnimado
                + " atlas_cadaver_desenhos=" + atlasDoCadaver + " atlas_dono_antigo_divergente=" + atlasDivergentes + " " + GoreCorpo.contagem()
                + " quadros_com_ferida=" + quadrosComFerida
                + " corte_livre_chamadas=" + chamadas + " corte_livre_com_pedido=" + comPedido + " corte_livre_sem_plano="
                + semPlano + " corte_livre_malhas_fora_do_pedaco=" + malhasForaDoPedaco + " corte_livre_vagas_cheias=" + vagasCheias + " corte_livre_malhas_superadas=" + malhasSuperadas + " corte_livre_sem_paleta=" + semPaleta + " corte_livre_sem_pele=" + semPele + " corte_livre_falhas=" + falhas
                + " corte_livre_malhas=" + MALHAS.toString().replace(" ", "")
                + " " + GoreMalha.contagem()
                + (ultimoPlano.isEmpty() ? "" : " corte_livre_plano=" + ultimoPlano)
                + (ultimaFalha.isEmpty() ? "" : " corte_livre_ultima_falha=" + ultimaFalha);
    }

    static String corDaClasse(boolean ligar) {
        corDaClasse = ligar;
        return "cor_da_classe=" + corDaClasse;
    }

    static boolean corDaClasseLigada() {
        return corDaClasse;
    }

    public static String shader(String codigo, String arquivo) {
        if (codigo == null || arquivo == null || GoreOpenGL.abaixoDa33() || GoreCorteVisivel.voltarAoShaderDoJogo()) {
            return codigo;
        }
        try {
            String nome = doJogo(arquivo);
            if (nome == null) {
                return codigo;
            }
            String novo = switch (nome) {
                case "basiceffect.vert" -> injetar(codigo, VERTICE_DECLARA, "", VERTICE_CORPO);
                case "basiceffect_static.vert" -> injetar(codigo, ESTATICO_DECLARA, "", ESTATICO_CORPO);
                case "basiceffect.frag" -> injetar(codigo, FRAGMENTO_DECLARA, FRAGMENTO_COMECO, FRAGMENTO_FIM);
                default -> null;
            };
            if (novo == null) {
                return codigo;
            }
            SHADERS.merge(nome, 1, Integer::sum);
            return novo;
        } catch (Throwable erro) {
            contar(erro);
            GoreCorteVisivel.shaderRecusado("o desenho do corte nao entrou no shader " + arquivo + " (edicao do texto: " + GoreRegistro.motivo(erro) + ")");
            return codigo;
        }
    }

    static String doJogo(String arquivo) {
        String caminho = arquivo.replace('\\', '/').toLowerCase(Locale.ROOT);
        return switch (caminho) {
            case "media/shaders/basiceffect.vert", "media/shaders/basiceffect_static.vert", "media/shaders/basiceffect.frag" ->
                    caminho.substring(caminho.lastIndexOf('/') + 1);
            default -> null;
        };
    }

    static String injetar(String codigo, String declaracao, String comeco, String fim) {
        int principal = codigo.indexOf("void main()");
        int abre = principal < 0 ? -1 : codigo.indexOf('{', principal);
        int fecha = codigo.lastIndexOf('}');
        if (abre < 0 || fecha < abre) {
            throw new IllegalStateException("main ausente");
        }
        return codigo.substring(0, principal) + declaracao + codigo.substring(principal, abre + 1) + comeco
                + codigo.substring(abre + 1, fecha) + fim + codigo.substring(fecha);
    }

    public static void cortar(Object personagem, Object osso, Object fracao) {
        try {
            if (!(personagem instanceof IsoGameCharacter alvo) || !(osso instanceof String nome)) {
                return;
            }
            float f = fracao instanceof Number numero ? numero.floatValue() : 0.5f;
            if (f < 0.0f) {
                CORTES.remove(alvo);
                return;
            }
            String plano = planoDoNome(nome);
            if (plano == null && !FILHO.containsKey(nome) || plano != null && !GoreCabeca.PLANOS.containsKey(plano)) {
                throw new IllegalArgumentException("corte sem tabela: " + nome);
            }
            List<Pedido> lista = new ArrayList<>(CORTES.getOrDefault(alvo, List.of()));
            lista.add(plano != null ? new Pedido(GoreCabeca.OSSO, 0.5f, false, plano, alvo.isFemale())
                    : new Pedido(nome, Math.min(OSSO_DA_CINTURA.equals(nome) ? PONTO_MAXIMO_DA_CINTURA / 10.0f : 0.95f, Math.max(0.05f, f))));
            CORTES.put(alvo, arrumar(lista));
            cortes++;
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static boolean marcar(Object personagem, Object osso, Object fracao) {
        if (!(personagem instanceof IsoZombie zumbi)) {
            return false;
        }
        return marcar(zumbi, osso, fracao, 0L, zumbi.getX() + 1.0f, zumbi.getY());
    }

    static String planoDoNome(String nome) {
        return nome.startsWith(GoreCabeca.NA_MARCA + "_") ? nome.substring(GoreCabeca.NA_MARCA.length() + 1) : null;
    }

    static boolean marcar(IsoZombie zumbi, Object osso, Object fracao, long semente, float deX, float deY) {
        if (!(osso instanceof String nome)) {
            return false;
        }
        float f = fracao instanceof Number numero ? numero.floatValue() : 0.5f;
        String plano = planoDoNome(nome);
        return marcarItem(zumbi, plano != null ? marcaDaCabeca(plano, false) : OSSO_DA_CINTURA.equals(nome)
                ? marcaDaCintura(f, false, BORDA_LIMPA, semente) : marca(nome, f, false), semente, deX, deY);
    }

    static boolean marcarItem(IsoZombie zumbi, String item, long semente, float deX, float deY) {
        try {
            if (!GoreRede.autoridade() || !GoreOpcoes.marcaLiberada(item)) {
                return false;
            }
            if (item == null || zumbi.getHumanVisual() == null || !existe(item) || temMarcaNaDecisao(zumbi, item)) {
                return false;
            }
            GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CORTE, item, () -> colocar(zumbi.getHumanVisual(), item));
            GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CORTE);
            marcados++;
            if (GoreRede.autoridade()) {
                KahluaTable aviso = GoreRede.tabela(zumbi);
                aviso.rawset("marca", item);
                aviso.rawset("s", Long.toString(semente));
                aviso.rawset("x", (double) deX);
                aviso.rawset("y", (double) deY);
                GoreRede.avisarPerto(zumbi.getX(), zumbi.getY(), AVISO, aviso);
                avisosEnviados++;
            }
            return true;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    public static boolean avisoDoServidor(Object pedido) {
        try {
            if (!GoreRede.apresentacao() || !(pedido instanceof KahluaTable aviso)) {
                return false;
            }
            String item = GoreRede.texto(aviso, "marca", GoreRede.TEXTO_MAXIMO);
            Long sementeLida = GoreRede.semente(aviso, "s", 0L);
            Integer idLido = GoreRede.inteiro(aviso, "id", Short.MIN_VALUE, Short.MAX_VALUE, -1);
            if (item == null || daMarca(item) == null) {
                return GoreRede.invalido("livre_marca");
            }
            if (sementeLida == null || idLido == null
                    || GoreRede.numero(aviso, "x", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f) == null
                    || GoreRede.numero(aviso, "y", -GoreRede.COORDENADA_MAXIMA, GoreRede.COORDENADA_MAXIMA, 0.0f) == null) {
                return GoreRede.invalido("livre_campo");
            }
            short chave = idLido.shortValue();
            boolean feito = false;
            IsoZombie zumbi = GoreRede.zumbi(aviso);
            if (zumbi != null) {
                Pedido cortado = daMarca(item);
                String junta = cortado.plano() != null ? "pescoco" : GoreFerida.JUNTA.get(cortado.osso());
                boolean solo = GoreRede.solo();
                boolean nova = solo || !temMarca(zumbi.getHumanVisual(), item) && !GoreVisual.marcasPendentes(zumbi).contains(item);
                if (nova) {
                    GoreVisual.mudar(zumbi, GoreVisual.EVENTO_CORTE, solo ? null : item, () -> {
                        colocar(zumbi.getHumanVisual(), item);
                        tirarDoRamo(zumbi, cortado, junta, solo);
                    });
                }
                if (nova) {
                    long semente = sementeLida;
                    float deX = aviso.rawget("x") instanceof Double x ? x.floatValue() : zumbi.getX();
                    float deY = aviso.rawget("y") instanceof Double y ? y.floatValue() : zumbi.getY();
                    if (junta != null) {
                        if (!solo) {
                            GoreCorte.sangrarCoto(zumbi, junta);
                        }
                        GoreSangue.jorro(zumbi, new GoreCorte.Decisao(junta, false), semente, deX, deY);
                    }
                    if (cortado.osso().endsWith("_Thigh") || cortado.osso().endsWith("_Calf") || OSSO_DA_CINTURA.equals(cortado.osso())) {
                        GoreCorte.semPerna(zumbi, cortado.osso());
                    }
                }
                GoreVivo.lembrar(zumbi);
                GoreVisual.trocar(zumbi, GoreVisual.EVENTO_CORTE);
                avisosNoZumbi++;
                feito = true;
            }
            IsoDeadBody cadaver = GameClient.client ? GoreCorte.cadaverRecente(chave) : null;
            if (cadaver != null) {
                colocar(cadaver.getHumanVisual(), item);
                GoreCorte.tirarFixosQueForam(cadaver, daMarca(item));
                GoreCadaver.redesenhar(cadaver);
                avisosNoCadaver++;
                feito = true;
            }
            if (!feito) {
                avisosSemAlvo++;
            }
            return feito;
        } catch (Throwable erro) {
            falhar(erro);
            return false;
        }
    }

    static void esquecer(HumanVisual visual) {
        LIDOS.remove(visual);
    }

    static void esquecerZumbi(IsoZombie zumbi) {
        CORTES.remove(zumbi);
        LIDOS.remove(zumbi.getHumanVisual());
    }

    static boolean existe(String item) {
        zombie.scripting.objects.Item roteiro = zombie.scripting.ScriptManager.instance == null ? null
                : zombie.scripting.ScriptManager.instance.getItemForClothingItem(itemDaMarca(item));
        return roteiro != null && roteiro.getClothingItemAsset() != null;
    }

    static boolean temMarcaNaDecisao(IsoGameCharacter personagem, String item) {
        return temMarca(visualDe(personagem), item) || GoreVisual.marcasPendentes(personagem).contains(item);
    }

    static List<Pedido> pedidosDaDecisao(IsoGameCharacter personagem) {
        HumanVisual visual = visualDe(personagem);
        List<String> pendentes = GoreVisual.marcasPendentes(personagem);
        return pendentes.isEmpty() ? pedidosDoVisual(visual) : pedidosDasMarcas(visual, pendentes);
    }

    static List<Pedido> pedidosDasMarcas(HumanVisual visual, List<String> pendentes) {
        boolean feminino = visual != null && visual.isFemale();
        List<Pedido> lista = new ArrayList<>();
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            Pedido p = nome == null || !nome.startsWith(MARCA) ? null : daMarca(nome);
            if (p != null) {
                lista.add(p.doSexo(feminino));
            }
        }
        for (String nome : pendentes) {
            Pedido p = nome == null || !nome.startsWith(MARCA) ? null : daMarca(nome);
            if (p != null) {
                lista.add(p.doSexo(feminino));
            }
        }
        return arrumar(lista);
    }

    static boolean temMarca(HumanVisual visual, String item) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            if (item.equals(corpo.get(i).getClothingItemName())) {
                return true;
            }
        }
        return false;
    }

    static void tirarDoRamo(IsoZombie zumbi, Pedido cortado, String junta, boolean roupas) {
        if (roupas && cortado.plano() != null) {
            GoreCorte.tirarDaCabeca(zumbi, cortado.plano());
        } else if (roupas && GorePartes.CINTURA.equals(junta)) {
            GoreCorte.tirarDoMembro(zumbi, GoreCorte.roupasDaCintura(cortado.fracao()));
        } else if (roupas && junta != null) {
            GoreCorte.tirarDoMembro(zumbi, junta);
        }
        if (GameClient.client) {
            GoreCorte.tirarPresosDoRamo(zumbi, cortado);
            HumanVisual visual = zumbi.getHumanVisual();
            visual.getBodyVisuals().removeAll(GoreCorte.fixosQueVao(visual, cortado));
        }
    }

    static boolean colocar(HumanVisual visual, String item) {
        if (visual == null) {
            return false;
        }
        ItemVisuals corpo = visual.getBodyVisuals();
        boolean cintura = daCintura(item) != null;
        for (int i = 0; corpo != null && i < corpo.size(); i++) {
            if (item.equals(corpo.get(i).getClothingItemName())) {
                if (cintura) {
                    acertarBorda(visual);
                }
                return false;
            }
        }
        ItemVisual novo = visual.addBodyVisualFromClothingItemName(itemDaMarca(item));
        if (novo != null && !item.equals(novo.getClothingItemName())) {
            novo.setClothingItemName(item);
        }
        boolean feito = novo != null;
        Pedido pedido = feito ? daMarca(item) : null;
        if (pedido != null && !pedido.parte()) {
            String junta = GoreFerida.JUNTA.get(pedido.osso());
            if (junta != null && GoreCorte.PENDURAVEIS.contains(junta)) {
                GoreCorte.tirarPendurado(visual, junta);
            }
        }
        if (feito && cintura) {
            acertarBorda(visual);
        }
        LIDOS.remove(visual);
        return feito;
    }

    static String marca(String osso, float fracao, boolean parte) {
        String chave = null;
        for (Map.Entry<String, String> e : OSSO_DA_MARCA.entrySet()) {
            if (e.getValue().equals(osso)) {
                chave = e.getKey();
            }
        }
        if (chave == null) {
            return null;
        }
        int teto = OSSO_DA_CINTURA.equals(osso) ? PONTO_MAXIMO_DA_CINTURA : 9;
        int ponto = Math.max(1, Math.min(teto, Math.round(fracao * 10.0f))) * 10;
        return MARCA + chave + "_" + (parte ? "parte" : "corpo") + "_" + ponto;
    }

    static String marcaDaCintura(float fracao, boolean parte, String borda, long semente) {
        String base = marca(OSSO_DA_CINTURA, fracao, parte);
        return base == null || !BORDAS.contains(borda) ? null : base + "_" + borda + "_" + Long.toHexString(semente);
    }

    static String[] daCintura(String nome) {
        if (nome == null || !nome.startsWith(MARCA + GorePartes.CINTURA + "_")) {
            return null;
        }
        String[] partes = nome.substring(MARCA.length()).split("_");
        return partes.length == 5 && BORDAS.contains(partes[3]) && partes[4].matches("[0-9a-f]{1,16}") ? partes : null;
    }

    static String itemDaMarca(String nome) {
        String[] partes = daCintura(nome);
        return partes == null ? nome : MARCA + partes[0] + "_" + partes[1] + "_" + partes[2];
    }

    static String bordaDaMarca(String nome) {
        String[] partes = daCintura(nome);
        return partes == null ? null : partes[3];
    }

    static long sementeDaMarca(String nome) {
        String[] partes = daCintura(nome);
        return partes == null ? 0L : Long.parseUnsignedLong(partes[4], 16);
    }

    static String marcaDaCabeca(String plano, boolean parte) {
        return plano == null || !GoreCabeca.PLANOS.containsKey(plano) ? null
                : MARCA + GoreCabeca.NA_MARCA + "_" + (parte ? "parte" : "corpo") + "_" + plano;
    }

    static Pedido daMarca(String nome) {
        if (nome == null || !nome.startsWith(MARCA)) {
            return null;
        }
        String[] partes = nome.substring(MARCA.length()).split("_");
        if (partes.length == 3 && GoreCabeca.NA_MARCA.equals(partes[0])) {
            return GoreCabeca.PLANOS.containsKey(partes[2]) && ("corpo".equals(partes[1]) || "parte".equals(partes[1]))
                    ? new Pedido(GoreCabeca.OSSO, 0.5f, "parte".equals(partes[1]), partes[2], false) : null;
        }
        boolean cintura = GorePartes.CINTURA.equals(partes[0]);
        if (cintura ? daCintura(nome) == null : partes.length != 3 || !OSSO_DA_MARCA.containsKey(partes[0])) {
            return null;
        }
        try {
            int ponto = Integer.parseInt(partes[2]);
            if (ponto < 1 || ponto > (cintura ? PONTO_MAXIMO_DA_CINTURA * 10 : 99)) {
                return null;
            }
            if (cintura && !BORDA_LIMPA.equals(partes[3])) {
                return new Pedido(OSSO_DA_MARCA.get(partes[0]), ponto / 100.0f, "parte".equals(partes[1]), null, false, partes[3],
                        varianteDaBorda(Long.parseUnsignedLong(partes[4], 16)));
            }
            return new Pedido(OSSO_DA_MARCA.get(partes[0]), ponto / 100.0f, "parte".equals(partes[1]));
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    static List<Pedido> arrumar(List<Pedido> pedidos) {
        for (Pedido p : pedidos) {
            if (p.parte()) {
                return comOsDeBaixo(p, pedidos);
            }
        }
        Map<String, Pedido> porOsso = new HashMap<>();
        for (Pedido p : pedidos) {
            Pedido antes = porOsso.get(chave(p));
            if (antes == null || maisPertoDoTronco(p, antes)) {
                porOsso.put(chave(p), p);
            }
        }
        List<Pedido> saida = new ArrayList<>();
        for (Pedido p : pedidos) {
            if (porOsso.get(chave(p)) != p || cortadoAcima(p.osso(), porOsso.keySet())) {
                continue;
            }
            saida.add(p);
        }
        if (saida.size() > CORTES_MAX) {
            saida.removeIf(p -> MANDIBULA.equals(p.plano()));
        }
        return List.copyOf(saida.subList(0, Math.min(CORTES_MAX, saida.size())));
    }

    static List<Pedido> comOsDeBaixo(Pedido parte, List<Pedido> pedidos) {
        Map<String, Pedido> porOsso = new HashMap<>();
        for (Pedido p : pedidos) {
            Pedido antes = porOsso.get(chave(p));
            if (abaixoDaParte(p, parte) && (antes == null || maisPertoDoTronco(p, antes))) {
                porOsso.put(chave(p), p);
            }
        }
        List<Pedido> saida = new ArrayList<>();
        saida.add(parte);
        for (Pedido p : pedidos) {
            if (porOsso.get(chave(p)) == p && !cortadoAcima(p.osso(), porOsso.keySet()) && saida.size() < CORTES_MAX) {
                saida.add(p);
            }
        }
        return List.copyOf(saida);
    }

    static String chave(Pedido p) {
        return p.plano() == null ? p.osso() : p.osso() + ":" + p.plano();
    }

    static boolean abaixoDaParte(Pedido p, Pedido parte) {
        if (p != null && parte != null && p.plano() != null && p.borda() == null) {
            return GoreCabecaEtapas.leva(parte, p);
        }
        if (p == null || parte == null || p.parte() || !parte.parte() || p.plano() != null || p.borda() != null
                || !OSSOS_DOS_MEMBROS.contains(p.osso())) {
            return false;
        }
        if (OSSO_DA_CINTURA.equals(parte.osso())) {
            return OSSOS_DAS_PERNAS.contains(p.osso());
        }
        if (!OSSOS_DOS_MEMBROS.contains(parte.osso())) {
            return false;
        }
        if (p.osso().equals(parte.osso())) {
            return p.fracao() > parte.fracao();
        }
        for (String filho = FILHO.get(parte.osso()); filho != null; filho = FILHO.get(filho)) {
            if (filho.equals(p.osso())) {
                return true;
            }
        }
        return false;
    }

    static boolean maisPertoDoTronco(Pedido p, Pedido outro) {
        return p.osso().equals(outro.osso()) && p.plano() == null && outro.plano() == null && !OSSO_DA_CINTURA.equals(p.osso())
                && p.fracao() < outro.fracao();
    }

    static boolean cortadoAcima(String osso, Set<String> cortados) {
        for (String acima = ACIMA.get(osso); acima != null; acima = ACIMA.get(acima)) {
            if (cortados.contains(acima)) {
                return true;
            }
        }
        return false;
    }

    static List<Pedido> pedidosDoVisual(HumanVisual visual) {
        if (visual == null) {
            return List.of();
        }
        ItemVisuals corpo = visual.getBodyVisuals();
        int tamanho = corpo == null ? 0 : corpo.size();
        if (tamanho == 0) {
            return List.of();
        }
        boolean feminino = visual.isFemale();
        Lido lido = LIDOS.get(visual);
        if (lido != null && lido.feminino() == feminino && mesmasMarcas(lido.marcas(), corpo, tamanho)) {
            return lido.pedidos();
        }
        List<String> marcas = new ArrayList<>();
        for (int i = 0; i < tamanho; i++) {
            ItemVisual item = corpo.get(i);
            String nome = item == null ? null : item.getClothingItemName();
            if (nome != null && nome.startsWith(MARCA)) {
                marcas.add(nome);
            }
        }
        List<Pedido> lista = new ArrayList<>();
        for (String nome : marcas) {
            Pedido p = daMarca(nome);
            if (p != null) {
                lista.add(p.doSexo(feminino));
            }
        }
        List<Pedido> pronto = arrumar(lista);
        LIDOS.put(visual, new Lido(List.copyOf(marcas), feminino, pronto));
        if (!pronto.isEmpty()) {
            marcasLidas++;
        }
        return pronto;
    }

    static boolean mesmasMarcas(List<String> guardadas, ItemVisuals corpo, int tamanho) {
        int k = 0;
        for (int i = 0; i < tamanho; i++) {
            ItemVisual item = corpo.get(i);
            String nome = item == null ? null : item.getClothingItemName();
            if (nome != null && nome.startsWith(MARCA)) {
                if (k >= guardadas.size() || !nome.equals(guardadas.get(k))) {
                    return false;
                }
                k++;
            }
        }
        return k == guardadas.size();
    }

    static HumanVisual visualDe(Object dono) {
        if (dono instanceof IsoDeadBody cadaver) {
            return cadaver.getHumanVisual();
        }
        if (dono instanceof IHumanVisual humano) {
            return humano.getHumanVisual();
        }
        return null;
    }

    static List<Pedido> pedidosDe(ModelSlotRenderData slot) {
        Object dono = slot.character != null ? slot.character : slot.animPlayer == null ? null : GoreCorpo.dono(slot.animPlayer);
        if (slot.character == null) {
            semPersonagem++;
            if (dono == null) {
                semDono++;
            }
        }
        return pedidosDe(visualDe(dono), slot.character, dono instanceof IsoDeadBody);
    }

    static List<Pedido> pedidosDe(HumanVisual visual, IsoGameCharacter personagem, boolean cadaver) {
        return pedidosDe(visual, personagem, cadaver, true);
    }

    static List<Pedido> pedidosDe(HumanVisual visual, IsoGameCharacter personagem, boolean cadaver, boolean desenho) {
        if (cadaver) {
            deCadaver++;
        }
        List<Pedido> doVisual = pedidosDoVisual(visual);
        if (!doVisual.isEmpty() && doVisual.get(0).parte()) {
            pedidosDaParte++;
        }
        List<Pedido> deTeste = personagem == null || CORTES.isEmpty() ? null : CORTES.get(personagem);
        if (deTeste == null || deTeste.isEmpty()) {
            return doVisual;
        }
        if (doVisual.isEmpty()) {
            return deTeste;
        }
        List<Pedido> juntos = new ArrayList<>(doVisual);
        juntos.addAll(deTeste);
        return arrumar(juntos);
    }

    public static void uniformes(Object efeito, Object fatia, Object dados) {
        try {
            if (!GoreChave.ligado() || !(efeito instanceof Shader shader) || !(fatia instanceof ModelSlotRenderData slot)
                    || !(dados instanceof ModelInstanceRenderData inst)) {
                return;
            }
            if (GoreRegistro.ligado()) {
                GoreFaixas.noDesenho(slot, inst);
            }
            Object dono = slot.character != null ? slot.character : slot.animPlayer == null ? null : GoreCorpo.dono(slot.animPlayer);
            GoreVigia.desenhado(dono);
            zombie.scripting.objects.ModelScript roteiro = inst.modelInstance == null ? null : inst.modelInstance.modelScript;
            int face = roteiro == null ? -1 : roteiro.cullFace;
            desenhar(shader, pedidosDe(slot), slot.animPlayer, inst.model, inst.modelInstance, dono, face != GL11.GL_BACK, inst);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    public static void uniformesDoModelo(Object modelo, Object dados) {
        try {
            if (!GoreChave.ligado() || !(modelo instanceof AnimatedModel animado) || !(dados instanceof AnimatedModel.AnimatedModelInstanceRenderData d)
                    || d.modelInstance == null) {
                return;
            }
            ModelInstance instancia = d.modelInstance;
            Model desenho = instancia.model;
            if (desenho == null || desenho.effect == null) {
                return;
            }
            doModeloAnimado++;
            Object antigo = animado.getGrappleable() != null ? animado.getGrappleable() : animado.getCharacter();
            HumanVisual visualAntigo = animado.getHumanVisual();
            GoreCorpo.Foto foto = GoreCorpo.foto(d);
            Object dono = foto != null ? foto.dono() : antigo;
            GoreVigia.desenhado(dono);
            HumanVisual visual = foto != null ? foto.visual() : visualAntigo;
            AnimationPlayer esqueleto = instancia.animPlayer != null ? instancia.animPlayer : animado.getAnimationPlayer();
            List<Pedido> pedidos = pedidosDe(visual, animado.getCharacter(), dono instanceof IsoDeadBody);
            if (dono instanceof IsoDeadBody cadaver) {
                atlasDoCadaver++;
                boolean diverge = foto != null && (antigo != foto.dono() || visualAntigo != foto.visual());
                if (diverge) {
                    atlasDivergentes++;
                }
                if (GoreRegistro.ligado()) {
                    String antigoId = antigo instanceof IsoDeadBody outro ? String.valueOf(outro.getObjectID().getObjectID())
                            : antigo == null ? "-" : antigo.getClass().getSimpleName();
                    String chave = cadaver.getObjectID().getObjectID() + "|" + antigoId + "|" + (visualAntigo == visual);
                    if (ATLAS_ANOTADOS.add(chave)) {
                        List<Pedido> pedidosAntigos = pedidosDe(visualAntigo, animado.getCharacter(), antigo instanceof IsoDeadBody);
                        GoreRegistro.anotar("cli_atlas", "id=" + cadaver.getObjectID().getObjectID() + "|z=" + cadaver.getCharacterOnlineID()
                                + "|foto=" + (foto != null) + "|antigo=" + antigoId + "|visual_igual=" + (visualAntigo == visual)
                                + "|marcas=" + String.join("+", GoreAtlas.marcas(visual)) + "|y=" + (!pedidos.isEmpty() && pedidos.get(0).parte() ? 1 : 0)
                                + "|y_antigo=" + (!pedidosAntigos.isEmpty() && pedidosAntigos.get(0).parte() ? 1 : 0)
                                + "|assinatura=" + GoreAtlas.assinatura(visual, dono));
                    }
                }
            }
            desenhar(desenho.effect, pedidos, esqueleto, desenho, instancia, dono, null, d);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static void subirCelulas(Locais locais, FloatBuffer celulas) {
        if (locais.celula < 0) {
            return;
        }
        if (celulas != null) {
            GL20.glUniform4fv(locais.celula, celulas.position(0));
            return;
        }
        ZEROS_DA_CELULA.position(0);
        GL20.glUniform4fv(locais.celula, ZEROS_DA_CELULA);
    }

    static FloatBuffer zeros() {
        ZEROS.position(0);
        return ZEROS;
    }

    static Conjunto conjuntoGuardado(List<Pedido> pedidos, SkinningData pele, SkinningData base, VertexBufferObject vb) {
        Map<List<Pedido>, Optional<Conjunto>> daPele = CONJUNTOS.computeIfAbsent(pele, p -> Collections.synchronizedMap(new HashMap<>()));
        Optional<Conjunto> pronto = daPele.get(pedidos);
        if (pronto == null) {
            if (daPele.size() >= CONJUNTOS_POR_MALHA) {
                daPele.clear();
                conjuntosDescartados++;
            }
            pronto = Optional.ofNullable(conjunto(pedidos, pele, base, vb));
            daPele.put(pedidos, pronto);
        }
        return pronto.orElse(null);
    }

    static boolean marcaSuperada(Pedido marca, List<Pedido> pedidos) {
        if (marca == null || pedidos == null) {
            return false;
        }
        Set<String> ossos = new HashSet<>();
        for (Pedido p : pedidos) {
            if (!p.parte()) {
                if (maisPertoDoTronco(p, marca)) {
                    return true;
                }
                ossos.add(p.osso());
            }
        }
        if (MANDIBULA.equals(marca.plano()) && pedidos.size() == CORTES_MAX && pedidos.stream().noneMatch(p -> MANDIBULA.equals(p.plano()))) {
            return true;
        }
        return cortadoAcima(marca.osso(), ossos);
    }

    private static ModelMesh deveOAvesso;
    private static int faceDoAvesso;
    private static boolean costasDoAvesso;
    private static volatile long avessos;

    private static void deverOAvesso(Locais locais, ModelMesh malha, boolean costas) {
        if (locais.face < 0 || malha == null) {
            GL11.glDisable(GL11.GL_CULL_FACE);
            return;
        }
        deveOAvesso = malha;
        faceDoAvesso = locais.face;
        costasDoAvesso = costas;
    }

    public static void avesso(Object malha, Object shader) {
        ModelMesh devida = deveOAvesso;
        if (devida == null || devida != malha) {
            return;
        }
        deveOAvesso = null;
        long relogioDoGore = GoreTempo.comecar();
        try {
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(costasDoAvesso ? GL11.GL_BACK : GL11.GL_FRONT);
            GL20.glUniform1f(faceDoAvesso, costasDoAvesso ? 1.0f : -1.0f);
            if (devida.vb != null && shader instanceof Shader s) {
                devida.vb.Draw(s);
                avessos++;
            }
        } catch (Throwable erro) {
            falhar(erro);
        } finally {
            GL11.glCullFace(costasDoAvesso ? GL11.GL_FRONT : GL11.GL_BACK);
            GL20.glUniform1f(faceDoAvesso, costasDoAvesso ? -1.0f : 1.0f);
            GoreTempo.terminar("corte_malha_avesso", relogioDoGore);
        }
    }

    static void desenhar(Shader shader, List<Pedido> pedidosDoPersonagem, AnimationPlayer esqueleto, Model desenho, ModelInstance peca,
                         Object donoDoPersonagem, Boolean facesDeTras, Object dados) {
        long relogioDoGore = GoreTempo.comecar();
        deveOAvesso = null;
        try {
            try {
                if (shader.isStatic() || shader.getShaderProgram() == null) {
                    return;
                }
                GoreTextura.aquecer();
                boolean doGore = GorePeca.doGore(peca);
                boolean semCorte = doGore || !GoreCorteVisivel.podeDesenhar();
                List<Pedido> pedidos = semCorte ? List.of() : pedidosDoPersonagem;
                Object dono = semCorte ? null : donoDoPersonagem;
                int programa = shader.getShaderProgram().getShaderID();
                Locais locais = LOCAIS.computeIfAbsent(programa, Locais::new);
                if (locais.estado < 0 || locais.corte < 0 || locais.ossos < 0 || locais.bind < 0 || locais.centro < 0) {
                    return;
                }
                chamadas++;
                Conjunto conjunto = null;
                if (!pedidos.isEmpty()) {
                    comPedido++;
                    SkinningData pele = desenho == null || desenho.mesh == null ? null : desenho.mesh.skinningData;
                    if (pele == null || esqueleto == null || esqueleto.getSkinningData() == null) {
                        semPele++;
                    } else {
                        VertexBufferObject vb = desenho.mesh.vb;
                        conjunto = conjuntoGuardado(pedidos, pele, esqueleto.getSkinningData(), vb);
                        if (conjunto == null) {
                            semPlano++;
                        }
                        if (MALHAS.size() < 10) {
                            MALHAS.computeIfAbsent(String.valueOf(desenho.name), n -> descrever(pedidos.get(0), pele, esqueleto));
                        }
                    }
                }
                if (conjunto == null && desenho != null && GoreCorteVisivel.podeDesenhar() && GorePeca.tocoEscondido(peca, pedidosDoPersonagem, donoDoPersonagem)) {
                    conjunto = FORA_DO_PEDACO;
                    malhasSuperadas++;
                }
                if (doGore) {
                    GoreTocosDesenhados.anotar(donoDoPersonagem, peca, conjunto != FORA_DO_PEDACO);
                }
                if (GoreRegistro.ligado() && doPescoco(pedidos)) {
                    medirTampa(dados, esqueleto, desenho, dono, pedidos, conjunto);
                }
                boolean naTextura = GoreTextura.naTextura(dono, pedidos);
                int feridas = conjunto == null && GoreFeridaVisivel.de(dono).isEmpty() || conjunto != null && conjunto.foraDoPedaco() ? 0
                        : subirFeridas(locais, dono, desenho, esqueleto, naTextura);
                FloatBuffer celulas = semCorte || desenho == null || desenho.mesh == null ? null
                        : GorePreFratura.ficha(GorePreFratura.doCorpo(dono), desenho.mesh.skinningData);
                if (conjunto == null && feridas == 0 && celulas == null) {
                    if (!locais.zerado) {
                        ZEROS.position(0);
                        GL20.glUniform4fv(locais.ossos, ZEROS);
                        GL20.glUniform4f(locais.estado, 0.0f, 0.0f, 0.0f, 0.0f);
                        if (locais.feridas >= 0) {
                            GL20.glUniform4f(locais.feridas, 0.0f, 0.0f, 0.0f, 0.0f);
                        }
                        subirCelulas(locais, null);
                        locais.zerado = true;
                    }
                    return;
                }
                locais.zerado = false;
                if (feridas > 0) {
                    quadrosComFerida++;
                }
                subirCelulas(locais, celulas);
                if (conjunto == null) {
                    GL20.glUniform4f(locais.estado, 0.0f, 0.0f, 0.0f, 0.0f);
                    ZEROS.position(0);
                    GL20.glUniform4fv(locais.ossos, ZEROS);
                    if (celulas != null) {
                        boolean costasDaCelula = facesDeTras != null ? facesDeTras
                                : !GL11.glIsEnabled(GL11.GL_CULL_FACE) || GL11.glGetInteger(GL11.GL_CULL_FACE_MODE) != GL11.GL_BACK;
                        deverOAvesso(locais, desenho.mesh, costasDaCelula);
                        if (locais.frente >= 0) {
                            GL20.glUniform1f(locais.frente, costasDaCelula ? -1.0f : 1.0f);
                        }
                        comCelula++;
                    }
                    return;
                }
                if (naTextura && feridas == 0 && locais.feridas >= 0) {
                    GL20.glUniform4f(locais.feridas, 0.0f, 0.0f, 1.0f, 0.0f);
                }
                boolean costas = facesDeTras != null ? facesDeTras
                        : !GL11.glIsEnabled(GL11.GL_CULL_FACE) || GL11.glGetInteger(GL11.GL_CULL_FACE_MODE) != GL11.GL_BACK;
                deverOAvesso(locais, desenho.mesh, costas);
                GL20.glUniform4f(locais.estado, conjunto.planos().size(), conjunto.parte() ? 1.0f : 0.0f,
                        desenho.mesh.skinningData != esqueleto.getSkinningData() ? 1.0f : 0.0f,
                        desenho.mesh.skinningData != esqueleto.getSkinningData()
                                && tipoDaMalha(desenho.mesh.skinningData, esqueleto.getSkinningData()) == 2 ? 1.0f : 0.0f);
                GL20.glUniform4fv(locais.corte, conjunto.corte().position(0));
                GL20.glUniform4fv(locais.centro, conjunto.centro().position(0));
                if (locais.raio >= 0) {
                    GL20.glUniform1fv(locais.raio, raios(conjunto));
                }
                if (locais.ossoA >= 0) {
                    GL20.glUniform4fv(locais.ossoA, conjunto.ossoA().position(0));
                }
                if (locais.ossoB >= 0) {
                    GL20.glUniform4fv(locais.ossoB, conjunto.ossoB().position(0));
                }
                if (locais.frente >= 0) {
                    GL20.glUniform1f(locais.frente, (costas ? -1.0f : 1.0f) * (corDaClasse ? CHAVE_DA_CLASSE : 1.0f));
                }
                if (locais.perfil >= 0) {
                    GL20.glUniform1fv(locais.perfil, conjunto.perfil().position(0));
                }
                if (locais.rasgo >= 0) {
                    GL20.glUniform4fv(locais.rasgo, conjunto.rasgo().position(0));
                }
                GL20.glUniform4fv(locais.ossos, conjunto.ossos().position(0));
                GL20.glUniformMatrix4fv(locais.bind, true, conjunto.bind().position(0));
                if (locais.matrizCorte >= 0) {
                    FloatBuffer paleta = dados instanceof AnimatedModel.AnimatedModelInstanceRenderData r ? r.matrixPalette : null;
                    if (paleta == null) {
                        semPaleta++;
                    } else {
                        GL20.glUniformMatrix4fv(locais.matrizCorte, true, matrizesDoCorte(paleta, conjunto.centro(), MATRIZES.get()));
                    }
                }
                locais.zerado = false;
                quadros++;
                if (conjunto.parte()) {
                    quadrosDaParte++;
                }
            } catch (Throwable erro) {
                falhar(erro);
            }
        } finally {
            GoreTempo.terminar("corte_malha_desenho", relogioDoGore);
        }
    }

    static final Set<String> CADEIA_DO_PESCOCO = Set.of("Bip01_Neck", "Bip01_Neck1", "Bip01_Head");
    static final float LONGE_SEM_BIND_CM = 25.0f;
    static final long JANELA_DA_MEDIDA_MS = 15000L;
    static final long PASSO_DA_MEDIDA_MS = 200L;
    static final long PASSO_DO_MOVIMENTO_MS = 50L;
    static final float ANDOU_CM = 3.0f;
    private static final Map<Object, Map<String, Medida>> MEDIDAS_DA_TAMPA = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, String[]> NOMES_DA_PELE = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long linhasDaTampa;

    static final class Medida {
        long inicio;
        long reset = Long.MIN_VALUE;
        long ultimo = Long.MIN_VALUE;
        String chave = "";
        float x = Float.NaN;
        float y = Float.NaN;
        float z = Float.NaN;
        Object pedidos;
    }

    static boolean doPescoco(List<Pedido> pedidos) {
        for (int i = 0; pedidos != null && i < pedidos.size(); i++) {
            String osso = pedidos.get(i).osso();
            if (GoreCabeca.OSSO.equals(osso) || "Bip01_Neck".equals(osso)) {
                return true;
            }
        }
        return false;
    }

    static Medida medida(Map<Object, Map<String, Medida>> medidas, Object dono, String peca, Object pedidos, long reset, long agora) {
        Map<String, Medida> doDono = medidas.computeIfAbsent(dono, d -> Collections.synchronizedMap(new HashMap<>()));
        Medida m = doDono.computeIfAbsent(peca, p -> new Medida());
        if (m.pedidos == null || !m.pedidos.equals(pedidos)) {
            m.pedidos = pedidos;
            m.inicio = agora;
            m.chave = "";
            m.ultimo = Long.MIN_VALUE;
        }
        if (reset != m.reset) {
            if (reset >= 0L) {
                m.inicio = Math.max(m.inicio, reset);
            }
            m.reset = reset;
        }
        return m;
    }

    static boolean anotarAgora(Medida m, long agora, String chave, float x, float y, float z) {
        boolean mudou = !chave.equals(m.chave);
        float dx = x - m.x;
        float dy = y - m.y;
        float dz = z - m.z;
        boolean andou = Float.isNaN(m.x) || !(dx * dx + dy * dy + dz * dz <= ANDOU_CM * ANDOU_CM / 10000.0f);
        boolean anota = mudou || andou && agora - m.ultimo >= PASSO_DO_MOVIMENTO_MS
                || agora - m.inicio <= JANELA_DA_MEDIDA_MS && agora - m.ultimo >= PASSO_DA_MEDIDA_MS;
        if (anota) {
            m.chave = chave;
            m.ultimo = agora;
            m.x = x;
            m.y = y;
            m.z = z;
        }
        return anota;
    }

    static String[] nomesDaPele(SkinningData pele) {
        String[] nomes = NOMES_DA_PELE.get(pele);
        if (nomes == null) {
            int maior = -1;
            for (Integer i : pele.boneIndices.values()) {
                maior = Math.max(maior, i);
            }
            nomes = new String[maior + 1];
            for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
                if (e.getValue() >= 0) {
                    nomes[e.getValue()] = e.getKey();
                }
            }
            NOMES_DA_PELE.put(pele, nomes);
        }
        return nomes;
    }

    static float[] noModelo(AnimationPlayer jogador, SkinningData base, String osso) {
        Integer i = base.boneIndices.get(osso);
        if (i == null || i < 0 || i >= jogador.getModelTransformsCount()) {
            return null;
        }
        Matrix4f m = jogador.getModelTransformAt(i);
        return new float[] {m.m03, m.m13, m.m23};
    }

    static String xyz(float[] p) {
        return p == null ? "-" : String.format(Locale.ROOT, "%.3f,%.3f,%.3f", p[0], p[1], p[2]);
    }

    static String ossoDoPlano(Plano plano) {
        String d = plano == null || plano.descricao() == null ? "" : plano.descricao();
        int fim = d.length();
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (c == '@' || c == ':') {
                fim = i;
                break;
            }
        }
        return fim == 0 ? null : d.substring(0, fim);
    }

    static float limiteDoMembroCm(SkinningData base, String osso) {
        Integer i = osso == null ? null : base.boneIndices.get(osso);
        Integer f = osso == null || FILHO.get(osso) == null ? null : base.boneIndices.get(FILHO.get(osso));
        float bind = i == null || f == null ? -1.0f : GoreCorte.distancia(GoreCorte.bindDoOsso(base, i), GoreCorte.bindDoOsso(base, f));
        return bind > 0.0f ? 2.0f * bind * 100.0f : LONGE_SEM_BIND_CM;
    }

    static String corpoDaTampa(String quem, String malha, SkinningData pele, SkinningData base, int[] tampas, String[] ossos, FloatBuffer paleta,
                               AnimationPlayer jogador, long desdeReset, long desdeCorte, float[] saida) {
        float[] pescoco = noModelo(jogador, base, "Bip01_Neck");
        float[] cabeca = noModelo(jogador, base, GoreCabeca.OSSO);
        Integer iPescoco = base.boneIndices.get("Bip01_Neck");
        Integer iCabeca = base.boneIndices.get(GoreCabeca.OSSO);
        float bind = iPescoco == null || iCabeca == null ? -1.0f
                : GoreCorte.distancia(GoreCorte.bindDoOsso(base, iPescoco), GoreCorte.bindDoOsso(base, iCabeca));
        float limiteCm = bind > 0.0f ? 2.0f * bind * 100.0f : LONGE_SEM_BIND_CM;
        String[] nomes = nomesDaPele(pele);
        StringBuilder s = new StringBuilder(320);
        s.append(quem).append("|malha=").append(malha).append("|pele_base=").append(pele == base ? 1 : 0).append("|planos=").append(tampas.length)
                .append("|jogador=").append(Integer.toHexString(System.identityHashCode(jogador))).append("|pescoco=").append(xyz(pescoco))
                .append("|cabeca=").append(xyz(cabeca)).append("|pescoco_cabeca_bind_cm=").append(String.format(Locale.ROOT, "%.2f", bind * 100.0f));
        boolean longe = false;
        boolean errado = false;
        float px = pescoco == null ? Float.NaN : pescoco[0];
        float py = pescoco == null ? Float.NaN : pescoco[1];
        float pz = pescoco == null ? Float.NaN : pescoco[2];
        for (int k = 0; k < tampas.length; k++) {
            int w = tampas[k];
            s.append("|p").append(k).append("=w:").append(w);
            if (w < 0) {
                s.append(",osso:-");
                continue;
            }
            String nome = w < nomes.length && nomes[w] != null ? nomes[w] : "?";
            String doPlano = ossos != null && k < ossos.length && ossos[k] != null ? ossos[k] : nome;
            boolean doPescoco = CADEIA_DO_PESCOCO.contains(doPlano);
            String referencia = doPescoco ? "Bip01_Neck" : doPlano;
            float[] alvo = doPescoco ? pescoco : noModelo(jogador, base, doPlano);
            float limiteDoPlano = doPescoco ? limiteCm : limiteDoMembroCm(base, doPlano);
            boolean esteErrado = doPescoco ? !CADEIA_DO_PESCOCO.contains(nome) : !(nome.equals(doPlano) || nome.equals(FILHO.get(doPlano)));
            float[] bindDoOsso = GoreCorte.bindDoOsso(pele, w);
            int b = w * 16;
            if (paleta == null || bindDoOsso.length < 3 || b + 11 >= paleta.limit()) {
                s.append(",osso:").append(nome).append(",ref:").append(referencia).append(",paleta:-,osso_errado:").append(esteErrado ? 1 : 0);
                errado |= esteErrado;
                continue;
            }
            float[] naPaleta = {paleta.get(b) * bindDoOsso[0] + paleta.get(b + 1) * bindDoOsso[1] + paleta.get(b + 2) * bindDoOsso[2] + paleta.get(b + 3),
                paleta.get(b + 4) * bindDoOsso[0] + paleta.get(b + 5) * bindDoOsso[1] + paleta.get(b + 6) * bindDoOsso[2] + paleta.get(b + 7),
                paleta.get(b + 8) * bindDoOsso[0] + paleta.get(b + 9) * bindDoOsso[1] + paleta.get(b + 10) * bindDoOsso[2] + paleta.get(b + 11)};
            float distCm = alvo == null ? -1.0f : GoreCorte.distancia(naPaleta, alvo) * 100.0f;
            boolean esteLonge = !(distCm >= 0.0f && distCm <= limiteDoPlano);
            longe |= esteLonge;
            errado |= esteErrado;
            if (k == 0) {
                px = naPaleta[0];
                py = naPaleta[1];
                pz = naPaleta[2];
            }
            s.append(",osso:").append(nome).append(",ref:").append(referencia).append(",paleta:").append(xyz(naPaleta)).append(",dist_cm:")
                    .append(String.format(Locale.ROOT, "%.2f", distCm))
                    .append(",longe:").append(esteLonge ? 1 : 0).append(",osso_errado:").append(esteErrado ? 1 : 0);
        }
        s.append("|longe=").append(longe ? 1 : 0).append("|osso_errado=").append(errado ? 1 : 0).append("|desde_reset_ms=").append(desdeReset)
                .append("|desde_corte_ms=").append(desdeCorte);
        if (saida != null && saida.length >= 5) {
            saida[0] = px;
            saida[1] = py;
            saida[2] = pz;
            saida[3] = longe ? 1.0f : 0.0f;
            saida[4] = errado ? 1.0f : 0.0f;
        }
        return s.toString();
    }

    static String quemDesenha(Object dono, List<Pedido> pedidos) {
        boolean parte = pedidos != null && !pedidos.isEmpty() && pedidos.get(0).parte();
        if (dono instanceof IsoZombie z) {
            return "z=" + z.getOnlineID() + "|dono=" + (parte ? "parte" : "vivo") + "|dono_id=" + Integer.toHexString(System.identityHashCode(dono));
        }
        if (dono instanceof IsoDeadBody c) {
            return "c=" + c.getObjectID().getObjectID() + "|dono=" + (parte ? "parte" : "cadaver") + "|dono_id="
                    + Integer.toHexString(System.identityHashCode(dono));
        }
        return "-=-|dono=" + (dono == null ? "-" : dono.getClass().getSimpleName()) + "|dono_id=" + Integer.toHexString(System.identityHashCode(dono));
    }

    static void medirTampa(Object dados, AnimationPlayer esqueleto, Model desenho, Object dono, List<Pedido> pedidos, Conjunto conjunto) {
        if (!GoreRegistro.ligado() || GameServer.server || esqueleto == null || desenho == null || desenho.mesh == null || dono == null) {
            return;
        }
        try {
            SkinningData pele = desenho.mesh.skinningData;
            SkinningData base = esqueleto.getSkinningData();
            if (pele == null || base == null || pele.boneIndices == null || base.boneIndices == null) {
                return;
            }
            int[] tampas = new int[conjunto == null ? 0 : conjunto.planos().size()];
            String[] ossos = new String[tampas.length];
            for (int k = 0; k < tampas.length; k++) {
                tampas[k] = conjunto.planos().get(k).tampa();
                ossos[k] = ossoDoPlano(conjunto.planos().get(k));
            }
            FloatBuffer paleta = dados instanceof AnimatedModel.AnimatedModelInstanceRenderData d ? d.matrixPalette : null;
            long agora = System.currentTimeMillis();
            long reset = GoreReguas.ultimoReset(dono);
            String malha = String.valueOf(desenho.name);
            Medida m = medida(MEDIDAS_DA_TAMPA, dono, malha, pedidos, reset, agora);
            float[] saida = new float[5];
            String corpo = corpoDaTampa(quemDesenha(dono, pedidos), malha, pele, base, tampas, ossos, paleta, esqueleto,
                    reset < 0L ? -1L : agora - reset, agora - m.inicio, saida);
            StringBuilder chave = new StringBuilder().append(pele == base).append(tampas.length).append('/').append(System.identityHashCode(esqueleto))
                    .append('/').append(saida[3]).append('/').append(saida[4]);
            for (int w : tampas) {
                chave.append('/').append(w);
            }
            if (!anotarAgora(m, agora, chave.toString(), saida[0], saida[1], saida[2])) {
                return;
            }
            linhasDaTampa++;
            GoreRegistro.anotar("cli_tampa", corpo);
        } catch (Throwable erro) {
            falhar(erro);
        }
    }

    static int dadosDasFeridas(Object dono, Model desenho, AnimationPlayer esqueleto, FloatBuffer posicao, FloatBuffer direcao,
                               FloatBuffer info, FloatBuffer eixo, FloatBuffer forma) {
        return dadosDasFeridas(dono, desenho == null || desenho.mesh == null ? null : desenho.mesh.skinningData,
                esqueleto == null ? null : esqueleto.getSkinningData(), desenho == null || desenho.mesh == null ? null
                        : GoreMalha.lida(desenho.mesh.vb), posicao, direcao, info, eixo, forma);
    }

    static float corpoDaFerida(Object dono) {
        boolean mulher = dono instanceof IsoGameCharacter p ? p.isFemale() : dono instanceof IsoDeadBody c && c.isFemale();
        HumanVisual visual = visualDe(dono);
        int podre = visual == null ? 1 : Math.max(1, Math.min(3, visual.zombieRotStage));
        return (mulher ? 1.0f : 0.0f) + 2.0f * podre;
    }

    static float regiao(String osso, float fracao) {
        return switch (osso) {
            case "Bip01_L_UpperArm", "Bip01_R_UpperArm" -> 0.0f;
            case "Bip01_L_Forearm", "Bip01_R_Forearm" -> 1.0f;
            case "Bip01_L_Hand", "Bip01_R_Hand" -> 2.0f;
            case "Bip01_L_Thigh", "Bip01_R_Thigh" -> 3.0f;
            case "Bip01_L_Calf", "Bip01_R_Calf" -> 4.0f;
            case "Bip01_L_Foot", "Bip01_R_Foot" -> 5.0f;
            case "Bip01_Neck" -> 6.0f;
            case "Bip01_Spine" -> fracao < 0.4f ? 8.0f : 7.0f;
            case "Bip01_Pelvis" -> 9.0f;
            case "Bip01_Head" -> 10.0f;
            default -> 3.0f;
        };
    }

    static int dadosDasFeridas(Object dono, SkinningData pele, SkinningData base, FloatBuffer posicao, FloatBuffer direcao,
                               FloatBuffer info, FloatBuffer eixo) {
        return dadosDasFeridas(dono, pele, base, null, posicao, direcao, info, eixo, null);
    }

    static int dadosDasFeridas(Object dono, SkinningData pele, SkinningData base, GoreMalha.Lida malha, FloatBuffer posicao,
                               FloatBuffer direcao, FloatBuffer info, FloatBuffer eixo, FloatBuffer forma) {
        List<GoreFeridaVisivel.Ferida> lista = GoreFeridaVisivel.de(dono);
        if (lista.isEmpty() || pele == null || base == null || tipoDaMalha(pele, base) == 0) {
            return 0;
        }
        long agora = System.currentTimeMillis();
        posicao.clear();
        direcao.clear();
        info.clear();
        eixo.clear();
        if (forma != null) {
            forma.clear();
        }
        float[][] geometrias = geometrias(dono, lista, base, malha);
        int n = 0;
        for (int k = 0; k < lista.size(); k++) {
            GoreFeridaVisivel.Ferida f = lista.get(k);
            float[] dados = geometrias[k];
            if (dados == null || n >= GoreFeridaVisivel.MAXIMO) {
                continue;
            }
            float idade = idadeDaFerida(f.nasceu(), agora);
            posicao.put(dados[0]).put(dados[1]).put(dados[2]).put(f.raio());
            direcao.put(dados[3]).put(dados[4]).put(dados[5]).put(f.nivel());
            if (forma != null) {
                forma.put(dados.length > 10 ? dados[10] : 0.0f).put(f.alongamento()).put(Math.signum(f.obliquo())).put(f.escala());
            }
            info.put(f.tipo() + (f.membro() ? 10.0f : 0.0f)).put(idade).put(f.giro()).put(f.semente());
            eixo.put(dados[6]).put(dados[7]).put(dados[8]).put(dados[9]);
            n++;
        }
        posicao.flip();
        direcao.flip();
        info.flip();
        eixo.flip();
        if (forma != null) {
            forma.flip();
        }
        return n;
    }

    static float idadeDaFerida(long nasceu, long agora) {
        return nasceu <= 0L ? GoreFeridaVisivel.IDADE_DO_CADAVER : Math.min(GoreFeridaVisivel.IDADE_DO_CADAVER, (agora - nasceu) / 1000.0f);
    }

    static boolean feridaJovem(List<GoreFeridaVisivel.Ferida> lista, long agora) {
        for (int k = 0; k < lista.size(); k++) {
            long nasceu = lista.get(k).nasceu();
            if (nasceu > 0L && (agora - nasceu) / 1000.0f < GoreFeridaVisivel.IDADE_DO_CADAVER) {
                return true;
            }
        }
        return false;
    }

    static int subirFeridas(Locais locais, Object dono, Model desenho, AnimationPlayer esqueleto, boolean naTextura) {
        if (locais.feridas < 0 || locais.ferida < 0 || locais.feridaDir < 0 || locais.feridaInfo < 0) {
            return 0;
        }
        int n = dadosDasFeridas(dono, desenho, esqueleto, FERIDA, FERIDA_DIR, FERIDA_INFO, FERIDA_EIXO, FERIDA_FORMA);
        if (n == 0) {
            GL20.glUniform4f(locais.feridas, 0.0f, 0.0f, naTextura ? 1.0f : 0.0f, 0.0f);
            return 0;
        }
        int tipoDaMalha = tipoDaMalha(desenho.mesh.skinningData, esqueleto.getSkinningData());
        GL20.glUniform4f(locais.feridas, n, tipoDaMalha, naTextura ? 1.0f : 0.0f, corpoDaFerida(dono));
        GL20.glUniform4fv(locais.ferida, FERIDA);
        if (locais.feridaEixo >= 0) {
            GL20.glUniform4fv(locais.feridaEixo, FERIDA_EIXO);
        }
        if (locais.feridaForma >= 0) {
            GL20.glUniform4fv(locais.feridaForma, FERIDA_FORMA);
        }
        GL20.glUniform4fv(locais.feridaDir, FERIDA_DIR);
        GL20.glUniform4fv(locais.feridaInfo, FERIDA_INFO);
        return n;
    }

    static int tipoDaMalha(SkinningData pele, SkinningData base) {
        if (pele == base) {
            return 1;
        }
        return TIPO_DA_MALHA.computeIfAbsent(pele, p -> {
            Integer naMalha = p.boneIndices.get("Bip01_Spine1");
            Integer naBase = base.boneIndices.get("Bip01_Spine1");
            if (naMalha == null || naBase == null || p.boneOffset == null || p.boneOffset.size() <= naMalha
                    || base.boneOffset.size() <= naBase) {
                return 0;
            }
            Vector3f a = posicao(p.boneOffset.get(naMalha));
            Vector3f b = posicao(base.boneOffset.get(naBase));
            return Vector3f.sub(a, b, new Vector3f()).length() < 0.01f ? 2 : 0;
        });
    }

    static float[][] geometrias(Object dono, List<GoreFeridaVisivel.Ferida> lista, SkinningData base) {
        return geometrias(dono, lista, base, null);
    }

    static float[][] geometrias(Object dono, List<GoreFeridaVisivel.Ferida> lista, SkinningData base, GoreMalha.Lida malha) {
        Object[] guardada = GEOMETRIAS.get(dono);
        if (guardada != null && guardada[0] == lista && guardada[1] == base && guardada[3] == malha) {
            return (float[][]) guardada[2];
        }
        float[][] dados = new float[lista.size()][];
        for (int k = 0; k < lista.size(); k++) {
            float[] geo = geometria(base, lista.get(k));
            if (geo != null) {
                geo = java.util.Arrays.copyOf(geo, 11);
                geo[10] = entradaNaPele(malha, geo);
            }
            dados[k] = geo;
        }
        if (dono != null) {
            GEOMETRIAS.put(dono, new Object[] {lista, base, dados, malha});
        }
        return dados;
    }

    static float entradaNaPele(GoreMalha.Lida malha, float[] geo) {
        if (malha == null || geo == null) {
            return 0.0f;
        }
        float[] p = malha.posicoes();
        int[] t = malha.triangulos();
        float melhor = Float.MAX_VALUE;
        for (int i = 0; i + 2 < t.length; i += 3) {
            int a = t[i] * 3;
            int b = t[i + 1] * 3;
            int c = t[i + 2] * 3;
            float e1x = p[b] - p[a];
            float e1y = p[b + 1] - p[a + 1];
            float e1z = p[b + 2] - p[a + 2];
            float e2x = p[c] - p[a];
            float e2y = p[c + 1] - p[a + 1];
            float e2z = p[c + 2] - p[a + 2];
            float hx = geo[4] * e2z - geo[5] * e2y;
            float hy = geo[5] * e2x - geo[3] * e2z;
            float hz = geo[3] * e2y - geo[4] * e2x;
            float det = e1x * hx + e1y * hy + e1z * hz;
            if (Math.abs(det) < 1.0e-12f) {
                continue;
            }
            float inv = 1.0f / det;
            float sx = geo[0] - p[a];
            float sy = geo[1] - p[a + 1];
            float sz = geo[2] - p[a + 2];
            float u = (sx * hx + sy * hy + sz * hz) * inv;
            if (u < 0.0f || u > 1.0f) {
                continue;
            }
            float qx = sy * e1z - sz * e1y;
            float qy = sz * e1x - sx * e1z;
            float qz = sx * e1y - sy * e1x;
            float v = (geo[3] * qx + geo[4] * qy + geo[5] * qz) * inv;
            if (v < 0.0f || u + v > 1.0f) {
                continue;
            }
            float distancia = (e2x * qx + e2y * qy + e2z * qz) * inv;
            if (distancia > 0.0f && distancia < melhor) {
                melhor = distancia;
            }
        }
        return melhor < ENTRADA_MAXIMA ? melhor : 0.0f;
    }

    static float[] geometria(SkinningData base, GoreFeridaVisivel.Ferida f) {
        String filho = GoreAcerto.filhoDoSegmento(f.osso());
        if (filho == null) {
            return null;
        }
        Map<String, Vector3f> posicoes = POSICOES.computeIfAbsent(base, b -> new java.util.concurrent.ConcurrentHashMap<>());
        Vector3f a = osso(posicoes, base, f.osso());
        Vector3f b = osso(posicoes, base, filho);
        Vector3f pescoco = a != null && b == null && GoreCabeca.OSSO.equals(f.osso()) ? osso(posicoes, base, "Bip01_Neck") : null;
        return geometria(a == null ? null : new float[] {a.x, a.y, a.z}, b == null ? null : new float[] {b.x, b.y, b.z},
                pescoco == null ? null : new float[] {pescoco.x, pescoco.y, pescoco.z}, f);
    }

    static float[] geometria(float[] a, float[] b, float[] pescoco, GoreFeridaVisivel.Ferida f) {
        if (a != null && b == null && pescoco != null && GoreCabeca.OSSO.equals(f.osso())) {
            float[] subida = GoreAcerto.normal(a[0] - pescoco[0], a[1] - pescoco[1], a[2] - pescoco[2]);
            b = new float[] {a[0] + subida[0] * ALTURA_DA_CABECA, a[1] + subida[1] * ALTURA_DA_CABECA, a[2] + subida[2] * ALTURA_DA_CABECA};
        }
        if (a == null || b == null) {
            return null;
        }
        float[] eixo = GoreAcerto.normal(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
        float[] d = GoreAcerto.direcaoNoQuadro(eixo, f.angulo(), new float[] {0.0f, 0.0f, -1.0f}, new float[] {0.0f, 1.0f, 0.0f});
        float lado = a[0] + b[0] < 0.0f ? 1.0f : 0.0f;
        return new float[] {a[0] + (b[0] - a[0]) * f.fracao(), a[1] + (b[1] - a[1]) * f.fracao(), a[2] + (b[2] - a[2]) * f.fracao(), d[0], d[1],
            d[2], eixo[0], eixo[1], eixo[2], regiao(f.osso(), f.fracao()) * 2.0f + lado};
    }

    private static Vector3f osso(Map<String, Vector3f> posicoes, SkinningData base, String nome) {
        Vector3f p = posicoes.get(nome);
        if (p != null) {
            return p;
        }
        Integer i = base.boneIndices.get(nome);
        if (i == null || base.boneOffset == null || base.boneOffset.size() <= i) {
            return null;
        }
        p = posicao(base.boneOffset.get(i));
        posicoes.put(nome, p);
        return p;
    }

    static Conjunto conjunto(List<Pedido> pedidos, SkinningData pele, SkinningData base, VertexBufferObject vb) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            GoreMalha.Lida malha = GoreMalha.lida(vb);
            return conjunto(pedidos, pele, base, malha, ossosComPeso(malha));
        } finally {
            GoreTempo.terminar("corte_malha_conjunto", relogioDoGore);
        }
    }

    static Conjunto conjunto(List<Pedido> pedidos, SkinningData pele, SkinningData base, GoreMalha.Lida malha, boolean[] comPeso) {
        List<Plano> planos = new ArrayList<>();
        FloatBuffer rasgo = BufferUtils.createFloatBuffer(RASGO);
        boolean doPedaco = !pedidos.isEmpty() && pedidos.get(0).parte();
        for (Pedido pedido : pedidos) {
            Plano plano = plano(pedido, pele, base, malha, comPeso);
            if (plano != null) {
                planos.add(plano);
                float[] doPedido = pedido.borda() == null || doPedaco && !pedido.parte() ? null : rasgo(pedido.borda(), pedido.variante(), pedido.parte(), tetoDoRasgo(pedido, base));
                if (doPedido != null && rasgo.get(CAIXAS_DO_RASGO) < 0.5f) {
                    rasgo.put(0, doPedido);
                    rasgo.put(CAIXAS_DO_RASGO, planos.size());
                }
            }
        }
        if (planos.isEmpty()) {
            return null;
        }
        FloatBuffer ossos = BufferUtils.createFloatBuffer(OSSOS);
        FloatBuffer bind = BufferUtils.createFloatBuffer(VAGAS * 16);
        FloatBuffer nova = BufferUtils.createFloatBuffer(16);
        int vaga = 0;
        Efetivos efetivo = efetivos(pele, base);
        for (int c = 0; c < planos.size(); c++) {
            for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
                int i = e.getValue();
                int k = efetivo.de(i);
                String nome = k == i ? e.getKey() : efetivo.nome()[k];
                Integer naBase = base.boneIndices.get(nome);
                if (i < 0 || i >= OSSOS || !planos.get(c).membro().contains(nome) || naBase == null
                        || comPeso != null && !comPeso[i] || pele.boneOffset == null || pele.boneOffset.size() <= Math.max(i, k)
                        || base.boneOffset.size() <= naBase) {
                    continue;
                }
                if (ossos.get(i) > 0.5f) {
                    ossos.put(i, etiqueta(mascaraDa(ossos.get(i)) | 1 << c, vagaDa(ossos.get(i))));
                    continue;
                }
                Matrix4f paraOCorpo = Matrix4f.mul(pele.boneOffset.get(k), Matrix4f.invert(base.boneOffset.get(naBase), new Matrix4f()),
                        new Matrix4f());
                int igual = vagaIgual(bind, vaga, paraOCorpo, nova);
                if (igual < 0 && vaga >= VAGAS) {
                    vagasCheias++;
                    continue;
                }
                if (igual < 0) {
                    bind.position(vaga * 16);
                    paraOCorpo.store(bind);
                    igual = vaga++;
                }
                ossos.put(i, etiqueta(1 << c, igual));
            }
        }
        bind.position(0);
        boolean semMembro = vaga == 0;
        if (semMembro && !doPedaco) {
            return null;
        }
        if (semMembro) {
            malhasForaDoPedaco++;
            return FORA_DO_PEDACO;
        }
        FloatBuffer corte = BufferUtils.createFloatBuffer(CORTES_MAX * 4);
        FloatBuffer centro = BufferUtils.createFloatBuffer(CORTES_MAX * 4);
        FloatBuffer ossoA = BufferUtils.createFloatBuffer(CORTES_MAX * 4);
        FloatBuffer ossoB = BufferUtils.createFloatBuffer(CORTES_MAX * 4);
        FloatBuffer perfil = BufferUtils.createFloatBuffer(CORTES_MAX * GoreMalha.PERFIL);
        for (int c = 0; c < CORTES_MAX; c++) {
            Plano p = c < planos.size() ? planos.get(c) : null;
            corte.put(c * 4, p == null ? 0.0f : p.nx()).put(c * 4 + 1, p == null ? 0.0f : p.ny())
                    .put(c * 4 + 2, p == null ? 0.0f : p.nz()).put(c * 4 + 3, p == null ? 0.0f : p.d());
            centro.put(c * 4, p == null ? 0.0f : p.cx()).put(c * 4 + 1, p == null ? 0.0f : p.cy())
                    .put(c * 4 + 2, p == null ? 0.0f : p.cz()).put(c * 4 + 3, p == null ? -1.0f : p.tampa());
            for (int k = 0; k < 4; k++) {
                ossoA.put(c * 4 + k, p == null ? 0.0f : p.anatomia()[k]);
                ossoB.put(c * 4 + k, p == null ? 0.0f : p.anatomia()[4 + k]);
            }
            for (int k = 0; k < GoreMalha.PERFIL; k++) {
                perfil.put(c * GoreMalha.PERFIL + k, p == null || p.perfil() == null ? 0.0f : p.perfil()[k]);
            }
        }
        return new Conjunto(List.copyOf(planos), ossos, bind, doPedaco, corte, centro, ossoA, ossoB, perfil, rasgo, false);
    }

    static Conjunto foraDoPedaco() {
        FloatBuffer centro = BufferUtils.createFloatBuffer(CORTES_MAX * 4);
        for (int c = 0; c < CORTES_MAX; c++) {
            centro.put(c * 4 + 3, -1.0f);
        }
        Plano plano = new Plano(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, -1, new float[8], Set.of(), "fora_do_pedaco", null);
        return new Conjunto(List.of(plano), BufferUtils.createFloatBuffer(OSSOS), BufferUtils.createFloatBuffer(VAGAS * 16), true,
                BufferUtils.createFloatBuffer(CORTES_MAX * 4), centro, BufferUtils.createFloatBuffer(CORTES_MAX * 4),
                BufferUtils.createFloatBuffer(CORTES_MAX * 4), BufferUtils.createFloatBuffer(CORTES_MAX * GoreMalha.PERFIL),
                BufferUtils.createFloatBuffer(RASGO), true);
    }

    static int varianteDaBorda(long semente) {
        return 1 + Math.min(VARIANTES_DA_BORDA - 1, (int) (GoreSemente.uniforme(semente, CANAL_DA_VARIANTE) * VARIANTES_DA_BORDA));
    }

    static double[] varianteDoRasgo(String borda, int variante) {
        if (variante < 1 || variante > VARIANTES_DA_BORDA || !BORDA_RASGADA.equals(borda) && !BORDA_DERRAMADA.equals(borda)) {
            return null;
        }
        return RASGOS[(BORDA_DERRAMADA.equals(borda) ? VARIANTES_DA_BORDA : 0) + variante - 1];
    }

    static float tetoDaPele(boolean feminino) {
        return feminino ? TETO_DA_PELE_FEMININA : TETO_DA_PELE;
    }

    static float tetoDoRasgo(Pedido pedido, SkinningData base) {
        Integer a = base.boneIndices.get(OSSO_DA_CINTURA);
        Integer b = base.boneIndices.get(FILHO.get(OSSO_DA_CINTURA));
        if (pedido.parte() || a == null || b == null || base.boneOffset == null || base.boneOffset.size() <= Math.max(a, b)) {
            return SEM_TETO;
        }
        float comprimento = Vector3f.sub(posicao(base.boneOffset.get(b)), posicao(base.boneOffset.get(a)), new Vector3f()).length() / MILIMETRO;
        return Math.max(0.0f, (tetoDaPele(pedido.feminino()) - pedido.fracao()) * comprimento);
    }

    private static final float[][] BINS_PRONTOS = new float[VARIANTES_DA_BORDA * 4][];

    static float[] rasgo(String borda, int variante, boolean parte, float teto) {
        double[] v = varianteDoRasgo(borda, variante);
        if (v == null) {
            return null;
        }
        int chave = ((BORDA_DERRAMADA.equals(borda) ? VARIANTES_DA_BORDA : 0) + variante - 1) * 2 + (parte ? 1 : 0);
        float[] nos = BINS_PRONTOS[chave];
        if (nos == null) {
            nos = nosDoRasgo(binsDoRasgo((int) v[0], (int) v[1], v[2], v[3], v[4], !parte));
            BINS_PRONTOS[chave] = nos;
        }
        float[] r = new float[RASGO];
        System.arraycopy(nos, 0, r, 0, NOS_DO_RASGO);
        r[CAIXAS_DO_RASGO + 1] = teto;
        r[CAIXAS_DO_RASGO + 2] = sementeDoFino(borda, variante, parte);
        r[CAIXAS_DO_RASGO + 3] = 1.0f;
        return r;
    }

    static double tendaDoRasgo(double[] bins, double teta) {
        double caixa = (teta + Math.PI) / (2 * Math.PI) * CAIXAS_DO_RASGO;
        double r = 0.0;
        for (int i = 0; i < CAIXAS_DO_RASGO; i++) {
            double d = Math.abs(caixa - (i + 0.5));
            d = Math.min(d, CAIXAS_DO_RASGO - d);
            r += bins[i] * Math.max(1.0 - d, 0.0);
        }
        return r;
    }

    static float[] nosDoRasgo(double[] bins) {
        float[] nos = new float[NOS_DO_RASGO];
        for (int k = 0; k < NOS_DO_RASGO; k++) {
            int j = NOS_DO_RASGO - 1 - k;
            nos[k] = (float) tendaDoRasgo(bins, -Math.PI + (j + 0.5) * 2 * Math.PI / NOS_DO_RASGO);
        }
        return nos;
    }

    static float sementeDoFino(String borda, int variante, boolean parte) {
        return variante + (BORDA_DERRAMADA.equals(borda) ? VARIANTES_DA_BORDA : 0) + (parte ? 0.5f : 0.0f);
    }

    static double[] binsDoRasgo(int semente, int origem, double peleMin, double amplitude, double entrada, boolean cima) {
        double sem = semente * 0.173 + (cima ? 0.0 : 41.7);
        double passo = (Math.PI - -Math.PI) / AMOSTRAS_DO_RASGO;
        double[] n = new double[AMOSTRAS_DO_RASGO];
        double menor = Double.MAX_VALUE;
        double maior = -Double.MAX_VALUE;
        for (int i = 0; i < AMOSTRAS_DO_RASGO; i++) {
            double t = i * passo + -Math.PI;
            double v = 0.42 * (2 * ruidoNoCirculo(t, 0.9, sem) - 1) + 0.30 * (2 * ruidoNoCirculo(t, 2.4, sem + 1) - 1);
            v = v + 0.18 * (2 * ruidoNoCirculo(t, 5.5, sem + 2) - 1) + 0.10 * (1 - 2 * Math.abs(2 * ruidoNoCirculo(t, 13.0, sem + 3) - 1));
            if (origem == 0) {
                double longe = suave(0.3, 2.6, Math.abs(diferencaDeAngulo(t, entrada)));
                v = v * (0.30 + 0.70 * longe) - 0.55 * (1 - longe);
            } else if (origem == 1) {
                double frente = suave(0.15, 0.9, -Math.sin(t));
                v = v + 0.9 * frente * (cima ? 1.0 : 0.6);
            } else {
                v = v + 0.25 * (2 * ruidoNoCirculo(t, 3.7, sem + 4) - 1);
            }
            double costas = suave(0.2, 0.9, Math.sin(t));
            double flanco = Math.abs(Math.cos(t));
            v = v + 0.22 * (flanco * flanco) + 0.12 * costas;
            n[i] = v;
            menor = Math.min(menor, v);
            maior = Math.max(maior, v);
        }
        double[] soma = new double[CAIXAS_DO_RASGO];
        int[] quantos = new int[CAIXAS_DO_RASGO];
        for (int i = 0; i < AMOSTRAS_DO_RASGO; i++) {
            double t = i * passo + -Math.PI;
            int k = Math.floorMod((int) Math.floor((t + Math.PI) / (2 * Math.PI) * CAIXAS_DO_RASGO), CAIXAS_DO_RASGO);
            soma[k] += peleMin + amplitude * ((n[i] - menor) / Math.max(maior - menor, 1.0e-6));
            quantos[k]++;
        }
        double[] bins = new double[CAIXAS_DO_RASGO];
        for (int k = 0; k < CAIXAS_DO_RASGO; k++) {
            bins[k] = quantos[k] == 0 ? peleMin : soma[k] / quantos[k];
        }
        return bins;
    }

    static double acasoDoRasgo(double x, double y, double semente) {
        double a = Math.sin(x * 127.1 + y * 311.7 + semente * 74.7) * 43758.5453;
        return a - Math.floor(a);
    }

    static double ruidoDoRasgo(double x, double y, double semente) {
        double x0 = Math.floor(x);
        double y0 = Math.floor(y);
        double fx = x - x0;
        double fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = acasoDoRasgo(x0, y0, semente);
        double b = acasoDoRasgo(x0 + 1, y0, semente);
        double c = acasoDoRasgo(x0, y0 + 1, semente);
        double d = acasoDoRasgo(x0 + 1, y0 + 1, semente);
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy;
    }

    static double ruidoNoCirculo(double teta, double escala, double semente) {
        return ruidoDoRasgo(Math.cos(teta) * escala + semente * 3.1, Math.sin(teta) * escala + semente * 1.7, semente);
    }

    static double suave(double a, double b, double x) {
        double t = Math.min(1.0, Math.max(0.0, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    static double diferencaDeAngulo(double a, double b) {
        double x = a - b + Math.PI;
        return x - 2 * Math.PI * Math.floor(x / (2 * Math.PI)) - Math.PI;
    }

    static String companheiroDaMarca(String marca) {
        String[] partes = daCintura(marca);
        if (partes == null || BORDA_LIMPA.equals(partes[3])) {
            return null;
        }
        return BORDA_DA_MARCA + partes[3] + varianteDaBorda(Long.parseUnsignedLong(partes[4], 16)) + "_" + partes[1] + "_" + partes[2];
    }

    static boolean companheiro(String nome) {
        return nome != null && (nome.startsWith(BORDA_DA_MARCA) || GoreTripa.companheiro(nome));
    }

    static List<String> companheirosQueFicam(List<String> nomes) {
        String doCorpo = null;
        String daParte = null;
        for (String nome : nomes) {
            String[] partes = daCintura(nome);
            if (partes != null && "parte".equals(partes[1]) && daParte == null) {
                daParte = nome;
            } else if (partes != null && "corpo".equals(partes[1]) && doCorpo == null) {
                doCorpo = nome;
            }
        }
        List<String> saida = new ArrayList<>(3);
        String borda = companheiroDaMarca(daParte != null ? daParte : doCorpo);
        String tripa = daParte == null ? GoreTripa.tripaDaMarca(doCorpo) : null;
        String monte = GoreTripa.monteDaMarca(daParte);
        for (String nome : new String[] {borda, tripa, monte}) {
            if (nome != null) {
                saida.add(nome);
            }
        }
        return saida;
    }

    static String companheiroQueFica(List<String> nomes) {
        String doCorpo = null;
        String daParte = null;
        for (String nome : nomes) {
            String[] partes = daCintura(nome);
            if (partes != null && "parte".equals(partes[1]) && daParte == null) {
                daParte = nome;
            } else if (partes != null && "corpo".equals(partes[1]) && doCorpo == null) {
                doCorpo = nome;
            }
        }
        return companheiroDaMarca(daParte != null ? daParte : doCorpo);
    }

    static boolean acertarBorda(HumanVisual visual) {
        ItemVisuals corpo = visual == null ? null : visual.getBodyVisuals();
        if (corpo == null) {
            return false;
        }
        List<String> nomes = new ArrayList<>();
        for (int i = 0; i < corpo.size(); i++) {
            nomes.add(corpo.get(i) == null ? null : corpo.get(i).getClothingItemName());
        }
        List<String> quer = companheirosQueFicam(nomes);
        boolean[] tem = new boolean[quer.size()];
        boolean mudou = false;
        for (int i = corpo.size() - 1; i >= 0; i--) {
            String nome = corpo.get(i) == null ? null : corpo.get(i).getClothingItemName();
            if (!companheiro(nome)) {
                continue;
            }
            int k = quer.indexOf(nome);
            if (k >= 0 && !tem[k]) {
                tem[k] = true;
            } else {
                corpo.remove(i);
                mudou = true;
            }
        }
        for (int k = 0; k < quer.size(); k++) {
            if (!tem[k] && visual.addBodyVisualFromClothingItemName(quer.get(k)) != null) {
                mudou = true;
            }
        }
        if (mudou) {
            LIDOS.remove(visual);
        }
        return mudou;
    }

    static FloatBuffer raios(Conjunto conjunto) {
        FloatBuffer saida = RAIOS.get();
        for (int c = 0; c < CORTES_MAX; c++) {
            saida.put(c, raio(conjunto, c));
        }
        return saida.position(0);
    }

    static float raio(Conjunto conjunto, int c) {
        float r = 0.0f;
        for (int k = 0; k < GoreMalha.PERFIL; k++) {
            r = Math.max(r, conjunto.perfil().get(c * GoreMalha.PERFIL + k));
        }
        return r > 0.0f ? r : RAIO_SEM_PERFIL;
    }

    static boolean[] ossosComPeso(GoreMalha.Lida malha) {
        if (malha == null) {
            return null;
        }
        boolean[] usados = new boolean[OSSOS];
        for (int k = 0; k < malha.ossos().length && k < malha.pesos().length; k++) {
            int o = Math.round(malha.ossos()[k]);
            if (o >= 0 && o < OSSOS && malha.pesos()[k] > 0.0f) {
                usados[o] = true;
            }
        }
        return usados;
    }

    static int vagaIgual(FloatBuffer bind, int vagas, Matrix4f m, FloatBuffer nova) {
        nova.clear();
        m.store(nova);
        for (int v = 0; v < vagas; v++) {
            boolean igual = true;
            for (int k = 0; k < 16 && igual; k++) {
                igual = Math.abs(bind.get(v * 16 + k) - nova.get(k)) < BIND_IGUAL;
            }
            if (igual) {
                return v;
            }
        }
        return -1;
    }

    static FloatBuffer marcas(SkinningData pele, Set<String> membro) {
        FloatBuffer marcas = BufferUtils.createFloatBuffer(OSSOS);
        for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
            if (e.getValue() >= 0 && e.getValue() < OSSOS && membro.contains(e.getKey())) {
                marcas.put(e.getValue(), 1.0f);
            }
        }
        return marcas;
    }

    static FloatBuffer marcas(SkinningData pele, SkinningData base, Set<String> membro) {
        FloatBuffer marcas = BufferUtils.createFloatBuffer(OSSOS);
        Efetivos efetivo = efetivos(pele, base);
        for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
            int i = e.getValue();
            int k = efetivo.de(i);
            if (i >= 0 && i < OSSOS && membro.contains(k == i ? e.getKey() : efetivo.nome()[k])) {
                marcas.put(i, 1.0f);
            }
        }
        return marcas;
    }

    record Efetivos(int[] indice, String[] nome) {
        int de(int i) {
            return i >= 0 && i < indice.length && indice[i] >= 0 ? indice[i] : i;
        }
    }

    static Efetivos efetivos(SkinningData pele, SkinningData base) {
        int total = pele.skeletonHierarchy == null ? 0 : pele.skeletonHierarchy.size();
        for (Integer i : pele.boneIndices.values()) {
            if (i != null) {
                total = Math.max(total, i + 1);
            }
        }
        String[] noCorpo = new String[total];
        for (Map.Entry<String, Integer> e : pele.boneIndices.entrySet()) {
            Integer i = e.getValue();
            if (i != null && i >= 0 && i < total && base.boneIndices.containsKey(e.getKey())
                    && (noCorpo[i] == null || e.getKey().compareTo(noCorpo[i]) < 0)) {
                noCorpo[i] = e.getKey();
            }
        }
        int[] indice = new int[total];
        for (int i = 0; i < total; i++) {
            indice[i] = -1;
            int atual = i;
            for (int passo = 0; atual >= 0 && atual < total && passo <= total; passo++) {
                if (noCorpo[atual] != null) {
                    indice[i] = atual;
                    break;
                }
                Integer pai = pele.skeletonHierarchy != null && atual < pele.skeletonHierarchy.size() ? pele.skeletonHierarchy.get(atual) : null;
                atual = pai == null ? -1 : pai;
            }
        }
        return new Efetivos(indice, noCorpo);
    }

    static Plano planoDaCabeca(Pedido pedido, SkinningData pele, SkinningData base, GoreMalha.Lida malha) {
        Integer osso = base.boneIndices.get(GoreCabeca.OSSO);
        float[] local = GoreCabeca.local(pedido.plano(), pedido.feminino());
        List<Matrix4f> inversas = base.boneOffset;
        if (osso == null || local == null || inversas == null || inversas.size() <= osso) {
            return null;
        }
        Matrix4f junta = Matrix4f.invert(inversas.get(osso), new Matrix4f());
        float[] p = GoreCabeca.noBind(junta, local);
        if (p == null) {
            return null;
        }
        Set<String> membro = membro(base, osso);
        Integer tampa = pele == base ? pele.boneIndices.get(GoreCabeca.OSSO) : null;
        float[] contorno = tampa == null || malha == null ? null
                : GoreMalha.perfil(malha, marcas(pele, base, membro), p[0], p[1], p[2], p[3], p[4], p[5], p[6]);
        String descricao = String.format(Locale.ROOT, "%s:%s:%s%s:junta(%.3f,%.3f,%.3f)eixo(%.3f,%.3f,%.3f)n(%.3f,%.3f,%.3f)d=%.4f,membro=%d",
                GoreCabeca.OSSO, pedido.plano(), pedido.feminino() ? "F" : "M", pedido.parte() ? ":parte" : "", junta.m03, junta.m13,
                junta.m23, junta.m00, junta.m10, junta.m20, p[0], p[1], p[2], p[3], membro.size());
        ultimoPlano = descricao;
        return new Plano(p[0], p[1], p[2], p[3], p[4], p[5], p[6], tampa == null ? -1 : tampa,
                GoreCabeca.anatomia(pedido.feminino(), p[4], p[5], p[6]), membro, descricao, contorno);
    }

    static Plano plano(Pedido pedido, SkinningData pele, SkinningData base, GoreMalha.Lida malha) {
        return plano(pedido, pele, base, malha, ossosComPeso(malha));
    }

    static boolean pertoDaJunta(Pedido pedido) {
        return pedido.plano() == null && JUNTAS_DO_MEIO.contains(pedido.osso()) && pedido.fracao() <= PERTO_DA_JUNTA;
    }

    static boolean ligaAsDuasPernas(SkinningData pele, GoreMalha.Lida malha, Vector3f eixo, float d) {
        if (malha == null) {
            return false;
        }
        int[] lado = new int[OSSOS];
        for (String osso : OSSOS_DAS_PERNAS) {
            Integer i = pele.boneIndices.get(osso);
            if (i != null && i >= 0 && i < OSSOS) {
                lado[i] = osso.startsWith("Bip01_L_") ? 1 : 2;
            }
        }
        float[] peso = new float[3];
        for (int v = 0; v < malha.vertices(); v++) {
            if (malha.posicoes()[v * 3] * eixo.x + malha.posicoes()[v * 3 + 1] * eixo.y + malha.posicoes()[v * 3 + 2] * eixo.z < d) {
                continue;
            }
            peso[1] = 0.0f;
            peso[2] = 0.0f;
            for (int k = 0; k < 4; k++) {
                int o = Math.round(malha.ossos()[v * 4 + k]);
                if (o >= 0 && o < OSSOS) {
                    peso[lado[o]] += malha.pesos()[v * 4 + k];
                }
            }
            if (peso[1] > PESO_DAS_DUAS_PERNAS && peso[2] > PESO_DAS_DUAS_PERNAS) {
                return true;
            }
        }
        return false;
    }

    static boolean temPeleNoMembro(SkinningData pele, SkinningData base, Set<String> membro, boolean[] comPeso) {
        FloatBuffer marcas = marcas(pele, base, membro);
        for (int i = 0; i < OSSOS; i++) {
            if (marcas.get(i) > 0.5f && !semPeleNoOsso(comPeso, i)) {
                return true;
            }
        }
        return false;
    }

    static boolean semPeleNoOsso(boolean[] comPeso, Integer osso) {
        return comPeso != null && osso != null && (osso < 0 || osso >= comPeso.length || !comPeso[osso]);
    }

    static Plano plano(Pedido pedido, SkinningData pele, SkinningData base, GoreMalha.Lida malha, boolean[] comPeso) {
        if (pedido.plano() != null) {
            return planoDaCabeca(pedido, pele, base, malha);
        }
        Integer osso = base.boneIndices.get(pedido.osso());
        Integer filho = base.boneIndices.get(FILHO.get(pedido.osso()));
        List<Matrix4f> inversas = base.boneOffset;
        if (osso == null || filho == null || inversas == null || inversas.size() <= Math.max(osso, filho)) {
            return null;
        }
        Vector3f inicio = posicao(inversas.get(osso));
        Vector3f fim = posicao(inversas.get(filho));
        Vector3f eixo = Vector3f.sub(fim, inicio, new Vector3f());
        float comprimento = eixo.length();
        if (comprimento < 1.0e-5f) {
            return null;
        }
        eixo.scale(1.0f / comprimento);
        Vector3f ponto = new Vector3f(inicio.x + (fim.x - inicio.x) * pedido.fracao(), inicio.y + (fim.y - inicio.y)
                * pedido.fracao(), inicio.z + (fim.z - inicio.z) * pedido.fracao());
        boolean cintura = OSSO_DA_CINTURA.equals(pedido.osso());
        if (cintura) {
            eixo.negate();
        }
        Set<String> membro = cintura ? metadeDeBaixo(base) : membro(base, osso);
        float d = Vector3f.dot(eixo, ponto);
        boolean naJunta = pertoDaJunta(pedido) && temPeleNoMembro(pele, base, membro, comPeso)
                && !(pedido.parte() && pele != base && ligaAsDuasPernas(pele, malha, eixo, d));
        if (naJunta) {
            membro.add(ACIMA.get(pedido.osso()));
        }
        Integer tampa = pele.boneIndices.get(pedido.osso());
        float[] contorno = null;
        if (tampa != null && malha != null) {
            contorno = GoreMalha.perfil(malha, marcas(pele, base, membro), eixo.x, eixo.y, eixo.z, d, ponto.x, ponto.y, ponto.z);
            contorno = naJunta && pele == base ? GoreMalha.atrasDoToco(contorno) : contorno;
        }
        if (pele != base && !tuboFechado(contorno) || semPeleNoOsso(comPeso, tampa)) {
            tampa = null;
            contorno = null;
        }
        String descricao = String.format(Locale.ROOT, "%s@%.2f%s:inicio(%.3f,%.3f,%.3f)fim(%.3f,%.3f,%.3f)comprimento=%.3f,membro=%d%s",
                pedido.osso(), pedido.fracao(), pedido.parte() ? ":parte" : "", inicio.x, inicio.y, inicio.z, fim.x, fim.y, fim.z,
                comprimento, membro.size(), contorno == null ? "" : String.format(Locale.ROOT, ",contorno=%.3f..%.3f", minimo(contorno),
                        maximo(contorno)));
        ultimoPlano = descricao;
        return new Plano(eixo.x, eixo.y, eixo.z, d, ponto.x, ponto.y, ponto.z, tampa == null ? -1 : tampa,
                cintura ? anatomiaDaCintura(eixo, contorno) : anatomia(pedido.osso(), eixo, ponto), membro, descricao, contorno);
    }

    static boolean tuboFechado(float[] contorno) {
        if (contorno == null) {
            return false;
        }
        int cheios = 0;
        for (float r : contorno) {
            cheios += r > 0.0f ? 1 : 0;
        }
        return cheios >= SETORES_DO_TUBO;
    }

    static float minimo(float[] v) {
        float m = Float.MAX_VALUE;
        for (float x : v) {
            m = Math.min(m, x);
        }
        return m;
    }

    static float maximo(float[] v) {
        float m = 0.0f;
        for (float x : v) {
            m = Math.max(m, x);
        }
        return m;
    }

    static Set<String> membro(SkinningData dados, int osso) {
        Set<String> nomes = new HashSet<>();
        Map<Integer, String> doIndice = new HashMap<>();
        for (Map.Entry<String, Integer> e : dados.boneIndices.entrySet()) {
            doIndice.put(e.getValue(), e.getKey());
        }
        for (int i : ramo(doIndice, dados.skeletonHierarchy, osso)) {
            nomes.add(doIndice.get(i));
        }
        return nomes;
    }

    static Set<String> metadeDeBaixo(SkinningData dados) {
        Map<Integer, String> doIndice = new HashMap<>();
        for (Map.Entry<String, Integer> e : dados.boneIndices.entrySet()) {
            doIndice.put(e.getValue(), e.getKey());
        }
        Set<String> nomes = new HashSet<>();
        for (int i = 0; i < dados.skeletonHierarchy.size(); i++) {
            if (doIndice.get(i) != null && naMetadeDeBaixo(doIndice, dados.skeletonHierarchy, i)) {
                nomes.add(doIndice.get(i));
            }
        }
        return nomes;
    }

    static boolean naMetadeDeBaixo(Map<Integer, String> doIndice, List<Integer> pais, int i) {
        String nome = doIndice.get(i);
        return OSSO_DA_CINTURA.equals(nome) || "Bip01_Pelvis".equals(nome) || nome.startsWith("Bip01_Dress")
                || doRamo(doIndice, pais, i, "Bip01_L_Thigh") || doRamo(doIndice, pais, i, "Bip01_R_Thigh");
    }

    static boolean doRamo(Map<Integer, String> doIndice, List<Integer> pais, int i, String raiz) {
        for (int p = i, passos = 0; p >= 0 && p < pais.size() && passos < OSSOS; p = pais.get(p), passos++) {
            if (raiz.equals(doIndice.get(p))) {
                return true;
            }
        }
        return false;
    }

    static int[] fechadosDaCintura(Map<Integer, String> doIndice, List<Integer> pais, boolean parte) {
        List<Integer> dentro = new ArrayList<>();
        for (int i = 0; i < pais.size(); i++) {
            String nome = doIndice.get(i);
            if (nome != null && (parte ? doRamo(doIndice, pais, i, "Bip01_Spine1")
                    : naMetadeDeBaixo(doIndice, pais, i) && !OSSO_DA_CINTURA.equals(nome) && !"Bip01_Pelvis".equals(nome))) {
                dentro.add(i);
            }
        }
        return dentro.stream().mapToInt(Integer::intValue).toArray();
    }

    static int[] ramo(Map<Integer, String> doIndice, List<Integer> pais, int osso) {
        List<Integer> dentro = new ArrayList<>();
        for (int i = 0; i < pais.size(); i++) {
            int p = i;
            boolean clavicula = false;
            while (p >= 0 && p != osso && p < pais.size()) {
                String nome = doIndice.get(p);
                clavicula |= nome != null && nome.contains("Clavicle");
                p = pais.get(p);
            }
            if (p == osso && !clavicula && doIndice.containsKey(i)) {
                dentro.add(i);
            }
        }
        return dentro.stream().mapToInt(Integer::intValue).toArray();
    }

    static float[] anatomia(String osso, Vector3f n, Vector3f centro) {
        Vector3f frente = new Vector3f(0.0f, 0.0f, -1.0f);
        Vector3f fora = new Vector3f(centro.x < 0.0f ? -1.0f : 1.0f, 0.0f, 0.0f);
        Vector3f lado = Vector3f.cross(n, frente, new Vector3f());
        if (lado.lengthSquared() > 1.0e-6f) {
            lado.normalise();
        }
        float[] a = new float[8];
        if (osso.endsWith("_Thigh")) {
            colocar(a, 0, n, 0.0f, frente, 0.0f, fora, 0.0074f);
        } else if (osso.endsWith("_Calf")) {
            colocar(a, 0, n, 0.004f, frente, 0.0f, fora, 0.0072f);
            colocar(a, 4, n, -0.004f, frente, 0.013f, fora, 0.0035f);
        } else if (osso.endsWith("_UpperArm")) {
            colocar(a, 0, n, 0.0f, frente, 0.0f, fora, 0.0062f);
        } else if (osso.endsWith("_Forearm")) {
            colocar(a, 0, n, 0.0f, frente, 0.005f, lado, 0.0042f);
            colocar(a, 4, n, 0.0f, frente, -0.005f, lado, 0.0040f);
        } else if (osso.equals("Bip01_Neck")) {
            colocar(a, 0, n, -0.007f, frente, 0.0f, fora, 0.0046f);
            colocar(a, 4, n, 0.016f, frente, 0.0f, fora, -0.0058f);
        }
        return a;
    }

    static float[] anatomiaDaCintura(Vector3f n, float[] contorno) {
        Vector3f frente = new Vector3f(0.0f, 0.0f, -1.0f);
        Vector3f esquerda = new Vector3f(1.0f, 0.0f, 0.0f);
        float costas = raioNoPerfil(contorno, n, 0.0f, 0.0f, 1.0f);
        float barriga = raioNoPerfil(contorno, n, 0.0f, 0.0f, -1.0f);
        float atras = costas > 0.0f && barriga > 0.0f ? costas - FUNDO_DA_LOMBAR * (costas + barriga) : ATRAS_DA_LOMBAR;
        float[] a = new float[8];
        colocar(a, 0, n, -atras, frente, 0.0f, esquerda, -RAIO_DA_LOMBAR);
        colocar(a, 4, n, 0.0f, frente, 1.0f, esquerda, 0.0f);
        return a;
    }

    static float raioNoPerfil(float[] contorno, Vector3f n, float x, float y, float z) {
        if (contorno == null || contorno.length < GoreMalha.PERFIL) {
            return 0.0f;
        }
        float[] u = GoreMalha.base(n.x, n.y, n.z);
        float wx = n.y * u[2] - n.z * u[1];
        float wy = n.z * u[0] - n.x * u[2];
        float wz = n.x * u[1] - n.y * u[0];
        double caixa = (Math.atan2(x * wx + y * wy + z * wz, x * u[0] + y * u[1] + z * u[2]) + Math.PI) * GoreMalha.PERFIL / (2.0 * Math.PI);
        float r = 0.0f;
        for (int i = 0; i < GoreMalha.PERFIL; i++) {
            double d = Math.abs(caixa - (i + 0.5));
            d = d < GoreMalha.PERFIL / 2.0 ? d : GoreMalha.PERFIL - d;
            r += contorno[i] * (float) Math.max(1.0 - d, 0.0);
        }
        return r;
    }

    static void colocar(float[] a, int i, Vector3f n, float paraFrente, Vector3f frente, float paraFora, Vector3f fora, float raio) {
        Vector3f p = new Vector3f(frente.x * paraFrente + fora.x * paraFora, frente.y * paraFrente + fora.y * paraFora,
                frente.z * paraFrente + fora.z * paraFora);
        float noEixo = Vector3f.dot(p, n);
        a[i] = p.x - n.x * noEixo;
        a[i + 1] = p.y - n.y * noEixo;
        a[i + 2] = p.z - n.z * noEixo;
        a[i + 3] = raio;
    }

    static String descrever(Pedido pedido, SkinningData pele, AnimationPlayer esqueleto) {
        Integer osso = pele.boneIndices.get(pedido.osso());
        String daMalha = "sem_osso";
        if (osso != null && pele.boneOffset != null && pele.boneOffset.size() > osso) {
            Vector3f p = posicao(pele.boneOffset.get(osso));
            daMalha = String.format(Locale.ROOT, "(%.3f,%.3f,%.3f)", p.x, p.y, p.z);
        }
        SkinningData dados = esqueleto.getSkinningData();
        Integer base = dados.boneIndices.get(pedido.osso());
        String doEsqueleto = "sem_osso";
        if (base != null && dados.boneOffset != null && dados.boneOffset.size() > base) {
            Vector3f p = posicao(dados.boneOffset.get(base));
            doEsqueleto = String.format(Locale.ROOT, "(%.3f,%.3f,%.3f)", p.x, p.y, p.z);
        }
        return "ossos=" + pele.boneIndices.size() + ",inversas=" + (pele.boneOffset == null ? 0 : pele.boneOffset.size())
                + ",mesma=" + (pele == esqueleto.getSkinningData()) + ",malha=" + daMalha + ",esqueleto=" + doEsqueleto;
    }

    static Vector3f posicao(Matrix4f inversa) {
        Matrix4f osso = Matrix4f.invert(inversa, new Matrix4f());
        return HelperFunctions.getPosition(osso, new Vector3f());
    }

    private static void contar(Throwable erro) {
        falhas++;
        ultimaFalha = erro.getClass().getSimpleName() + ":" + erro.getMessage();
    }

    private static void falhar(Throwable erro) {
        contar(erro);
        GoreRegistro.avisarUmaVez("corte_livre:" + ultimaFalha, "falha no corte: " + GoreRegistro.motivo(erro));
    }
}
