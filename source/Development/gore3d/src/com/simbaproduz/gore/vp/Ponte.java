package com.simbaproduz.gore.vp;

import com.simbaproduz.gore.runtime.GoreCadaver3D;
import com.simbaproduz.gore.runtime.GoreCamada3D;
import com.simbaproduz.gore.runtime.GoreConserto3D;
import com.simbaproduz.gore.runtime.GoreCorChao;
import com.simbaproduz.gore.runtime.GoreGotas;
import com.simbaproduz.gore.runtime.GoreNatural;
import com.simbaproduz.gore.runtime.GoreReguas;
import zombie.iso.IsoChunk;
import zombie.iso.IsoFloorBloodSplat;

public final class Ponte {
    static final String PREFIXO = "[SMB GORE 3D] ";
    static final String NOME_DO_GORE = "com.simbaproduz.gore.runtime.GoreCamada3D";
    private static final long ESPERA_NS = 1_000_000_000L;
    private static volatile boolean semGore;
    private static volatile boolean comGore;
    private static boolean jaProcurou;
    private static boolean avisouEspera;
    private static long ultimaProcura;

    private Ponte() {
    }

    private static void semOGore(Throwable erro) {
        if (!semGore) {
            semGore = true;
            System.out.println(PREFIXO + "camada 3D sem o modulo do GORE (ou com outra versao dele): " + erro);
        }
    }

    static String versaoDoViewpoint() {
        try {
            return String.valueOf(Class.forName("viewpoint.platform.Build").getField("VERSION").get(null));
        } catch (Throwable erro) {
            return null;
        }
    }

    static boolean goreCarregado() {
        try {
            Class.forName(NOME_DO_GORE, false, Ponte.class.getClassLoader());
            return true;
        } catch (Throwable erro) {
            return false;
        }
    }

    static String iniciar() {
        if (!goreCarregado()) {
            return "esperando_o_gore";
        }
        comGore = true;
        return conferirAgora();
    }

    private static String conferirAgora() {
        try {
            return GoreCamada3D.conferir() ? "conferida" : "desligada";
        } catch (Throwable erro) {
            semOGore(erro);
            return "sem_gore";
        }
    }

    private static boolean gore() {
        return comGore || procurar();
    }

    private static synchronized boolean procurar() {
        if (comGore) {
            return true;
        }
        long agora = System.nanoTime();
        if (jaProcurou && agora - ultimaProcura < ESPERA_NS) {
            return false;
        }
        jaProcurou = true;
        ultimaProcura = agora;
        if (!goreCarregado()) {
            if (!avisouEspera) {
                avisouEspera = true;
                System.out.println(PREFIXO + "o GORE ainda nao carregou; a camada procura de novo no desenho do Viewpoint");
            }
            return false;
        }
        comGore = true;
        System.out.println(PREFIXO + "GORE achado no desenho do Viewpoint; camada " + conferirAgora());
        return true;
    }

    public static String ler(String nome, String texto) {
        if (!gore()) {
            return texto;
        }
        try {
            return GoreCamada3D.injetar(nome, texto);
        } catch (Throwable erro) {
            semOGore(erro);
            return texto;
        }
    }

    public static void antesDeLigar(Object programa, Object pacote) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.antesDeLigar(programa, pacote);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void ligou(Object programa, Object ligado) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.programaRefeito();
            GoreCamada3D.ligou(programa, ligado);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void capturaComeca(Object quadro) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.capturaComeca(quadro);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void capturaTermina(Object quadro, Object dados, Object dono, Object pose) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.capturaTermina(quadro, dados, dono, pose);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void capturaTermina(Object quadro, Object dono) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.capturaTermina(quadro, dono);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void preparar(Object cena) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.preparar(cena);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void preparado(Object passe, Object cena) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.aquecer(passe);
            GoreReguas.preparado(passe, cena);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void rendererPronto() {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.aquecerNaCarga();
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void comecar() {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.comecar();
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void zerar(Object desenhos) {
        if (!gore()) {
            return;
        }
        try {
            GoreCamada3D.zerar(desenhos);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void cartoes(Object quadro) {
        if (!gore()) {
            return;
        }
        try {
            GoreGotas.cartoes(quadro);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void sangueDosObjetos(Object nivel, Object quadrado, int x, int y) {
        if (!gore()) {
            return;
        }
        try {
            com.simbaproduz.gore.runtime.GoreObjetos3D.noViewpoint(nivel, quadrado, x, y);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void idadeDoSangueDosObjetos(Object valores, int base, float agora) {
        if (!gore()) {
            return;
        }
        try {
            com.simbaproduz.gore.runtime.GoreObjetos3D.idade((float[]) valores, base, agora);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static zombie.core.textures.Texture arteDoChao(Object mancha, zombie.core.textures.Texture doJogo) {
        if (!gore()) {
            return doJogo;
        }
        try {
            return com.simbaproduz.gore.runtime.GoreSangueArte.textura(mancha, (float) zombie.GameTime.getInstance().getWorldAgeHours(), doJogo);
        } catch (Throwable erro) {
            semOGore(erro);
            return doJogo;
        }
    }

    public static long resumoDoChao(Object pedaco, int nivel, long doJogo) {
        if (!gore()) {
            return doJogo;
        }
        try {
            return com.simbaproduz.gore.runtime.GoreSangueArte.resumoDoChao(pedaco, nivel, doJogo);
        } catch (Throwable erro) {
            semOGore(erro);
            return doJogo;
        }
    }

    public static void tintaDoChao(Object mancha, float agora, float[] rgba) {
        if (!gore()) {
            return;
        }
        try {
            GoreCorChao.noViewpointTinta(mancha, agora, rgba);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void cadaveresNovos(Object quadro, Object classe) {
        if (!gore()) {
            return;
        }
        try {
            GoreConserto3D.comecou(quadro);
            GoreCadaver3D.listar(classe);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void posesFeitas(Object classe) {
        if (!gore()) {
            return;
        }
        try {
            GoreConserto3D.posesFeitas(classe);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static void texturasProntas(Object desenhos) {
        if (!gore()) {
            return;
        }
        try {
            GoreConserto3D.texturasProntas(desenhos);
        } catch (Throwable erro) {
            semOGore(erro);
        }
    }

    public static boolean desenhavel(boolean doViewpoint, Object pose) {
        if (!gore()) {
            return doViewpoint;
        }
        try {
            return GoreConserto3D.desenhavel(doViewpoint, pose);
        } catch (Throwable erro) {
            semOGore(erro);
            return doViewpoint;
        }
    }

    public static boolean pegada(IsoFloorBloodSplat mancha) {
        if (!gore()) {
            return false;
        }
        try {
            return GoreNatural.pegadaForaDaLista(mancha);
        } catch (Throwable erro) {
            semOGore(erro);
            return false;
        }
    }

    public static boolean pegadaVisivel(IsoFloorBloodSplat mancha, int nivel) {
        if (!pegada(mancha)) {
            return false;
        }
        try {
            int i = mancha.index;
            return i < 1 || i > 10 || IsoChunk.renderByIndex[nivel - 1][i - 1] != 0;
        } catch (Throwable erro) {
            return false;
        }
    }

    public static zombie.core.textures.Texture texturaDaPegada(IsoFloorBloodSplat mancha) {
        if (!gore()) {
            return null;
        }
        try {
            return GoreNatural.texturaDaPegada(mancha);
        } catch (Throwable erro) {
            semOGore(erro);
            return null;
        }
    }
}
