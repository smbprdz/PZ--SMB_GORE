package com.simbaproduz.gore.runtime;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.characters.IsoZombie;
import zombie.inventory.types.HandWeapon;
import zombie.iso.objects.IsoDeadBody;

final class GoreLancamento {
    static final long VALIDADE_MS = 3000L;
    static final float ALTURA_DA_ARMA_DE_FOGO = 1.35f;
    static final float ALTURA_DO_GOLPE = 1.2f;
    static final float ALTURA_DO_PISAO = 0.5f;
    static final float CENTRO_DA_CABECA_ACIMA_DO_OSSO = 0.08f;
    static final float[] RADIAL_DA_CELULA = {1.5f, 3.0f};
    static final float[] RADIAL_RENTE = {0.5f, 1.2f};
    static final float SUBIDA_MAXIMA_DA_CELULA = 2.9f;
    static final float SUBIDA_MAXIMA_RENTE = 0.5f;
    static final float SOBRA_DO_MOMENTO = 1.1f;
    static final float CORPO_MAXIMO = 3.0f;
    static final long PASSADA_DO_CORPO_MS = 50L;
    static final long AMOSTRA_DO_CORPO_MS = 100L;
    static final long CORPO_VALIDO_MS = 500L;
    static final float SALTO_DO_CORPO = 6.0f;
    private static final Map<IsoZombie, double[]> CORPOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long ultimaPassada;
    private static volatile long corpoAmostrado;
    private static volatile long corpoDoQuadro;
    private static volatile int fonteDaSaida = -1;
    private static final Map<IsoZombie, Object[]> IMPULSOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IsoZombie, Object[]> NUVENS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile long lancados;
    private static volatile long semImpulso;
    private static volatile long semOsso;
    private static volatile long mesmaCasa;
    private static volatile long momentoCortado;
    private static volatile long nuvensNoTeto;
    private static volatile long celulasEmNuvem;
    private static volatile float corpoMaximo;

    private GoreLancamento() {
    }

    static String contagem() {
        return "lancamento_pedacos=" + lancados + " lancamento_sem_impulso=" + semImpulso + " lancamento_sem_osso=" + semOsso
                + " lancamento_mesma_casa=" + mesmaCasa + " lancamento_momento_cortado=" + momentoCortado + " lancamento_nuvem_no_teto=" + nuvensNoTeto
                + " lancamento_celulas_em_nuvem=" + celulasEmNuvem + " lancamento_corpo_max=" + Math.round(corpoMaximo * 100.0f) / 100.0f
                + " lancamento_corpo_amostrado=" + corpoAmostrado + " lancamento_corpo_do_quadro=" + corpoDoQuadro + " "
                + GoreBalistica.contagem() + " " + GoreSoltura.contagem();
    }

    static void esquecer(IsoZombie zumbi) {
        IMPULSOS.remove(zumbi);
        NUVENS.remove(zumbi);
        CORPOS.remove(zumbi);
    }

    static float[] ossoDaSoltura(IsoZombie zumbi, String osso) {
        float[] p = GoreSoltura.osso(zumbi, osso);
        if (p != null) {
            fonteDaSaida = (int) p[3];
        }
        return p;
    }

    static double[] amostrarCorpo(double[] a, float x, float y, long agora) {
        if (a == null) {
            return new double[] {x, y, agora, 0.0, 0.0, agora};
        }
        double dt = agora - a[2];
        if (dt < AMOSTRA_DO_CORPO_MS) {
            return a;
        }
        double vx = (x - a[0]) * 1000.0 / dt;
        double vy = (y - a[1]) * 1000.0 / dt;
        if (Math.hypot(vx, vy) > SALTO_DO_CORPO) {
            vx = 0.0;
            vy = 0.0;
        }
        a[0] = x;
        a[1] = y;
        a[2] = agora;
        a[3] = vx;
        a[4] = vy;
        a[5] = agora;
        return a;
    }

    static float[] doAmostrado(double[] a, long agora) {
        if (a == null || agora - a[5] > CORPO_VALIDO_MS) {
            return null;
        }
        float vx = (float) a[3];
        float vy = (float) a[4];
        float v = (float) Math.hypot(vx, vy);
        if (v > CORPO_MAXIMO) {
            vx *= CORPO_MAXIMO / v;
            vy *= CORPO_MAXIMO / v;
        }
        return new float[] {vx, vy, 0.0f};
    }

    static void amostrarCorpos(java.util.List<IsoZombie> lista) {
        long agora = System.currentTimeMillis();
        if (lista == null || agora - ultimaPassada < PASSADA_DO_CORPO_MS) {
            return;
        }
        ultimaPassada = agora;
        for (int i = 0; i < lista.size(); i++) {
            IsoZombie z = lista.get(i);
            if (z == null || z.isDead()) {
                continue;
            }
            boolean daRede = zombie.network.GameServer.server && z.isRemoteZombie() && (z.realx != 0.0f || z.realy != 0.0f);
            double[] a = CORPOS.get(z);
            double[] b = amostrarCorpo(a, daRede ? z.realx : z.getX(), daRede ? z.realy : z.getY(), agora);
            if (b != a) {
                CORPOS.put(z, b);
            }
        }
    }

    static void impulso(IsoZombie zumbi, GoreCorte.Classe classe, String categoria, Object arma, float ax, float ay, float az) {
        if (zumbi == null) {
            return;
        }
        String municao = arma instanceof HandWeapon h && h.getAmmoType() != null ? String.valueOf(h.getAmmoType().getItemKey()) : null;
        IMPULSOS.put(zumbi, new Object[] {classe, categoria, municao, ax, ay, az, System.currentTimeMillis(), new float[1]});
    }

    static Object[] impulsoDe(IsoZombie zumbi) {
        Object[] i = IMPULSOS.get(zumbi);
        return i == null || System.currentTimeMillis() - (Long) i[6] > VALIDADE_MS ? null : i;
    }

    static void nuvem(IsoZombie zumbi, int n, long semente, boolean rente, String osso, float fracao) {
        if (zumbi != null) {
            NUVENS.put(zumbi, new Object[] {Math.max(1, n), new int[1], semente, rente, System.currentTimeMillis(), null,
                osso == null ? GoreCabeca.OSSO : osso, fracao});
        }
    }

    static boolean nuvemDaCabeca(Object[] nv) {
        return nv == null || GoreCabeca.OSSO.equals(nv[6]);
    }

    static Object[] nuvemDe(IsoZombie zumbi) {
        Object[] n = NUVENS.get(zumbi);
        return n == null || System.currentTimeMillis() - (Long) n[4] > VALIDADE_MS ? null : n;
    }

    static float reservar(float[] gasto, float pedido, float j) {
        if (gasto == null) {
            return pedido;
        }
        float livre = Math.max(0.0f, SOBRA_DO_MOMENTO * j - gasto[0]);
        float dado = Math.min(pedido, livre);
        gasto[0] += dado;
        if (dado < pedido - 1.0e-6f) {
            momentoCortado++;
        }
        return dado;
    }

    static float[] velocidadeDoCorpo(float dx, float dy, float dt) {
        if (dt <= 1.0e-4f) {
            return new float[] {0.0f, 0.0f, 0.0f};
        }
        float vx = dx / dt;
        float vy = dy / dt;
        float v = (float) Math.hypot(vx, vy);
        if (v > CORPO_MAXIMO) {
            vx *= CORPO_MAXIMO / v;
            vy *= CORPO_MAXIMO / v;
        }
        return new float[] {vx, vy, 0.0f};
    }

    static float[] velocidadeDoCorpo(IsoZombie zumbi) {
        try {
            float[] amostrado = doAmostrado(CORPOS.get(zumbi), System.currentTimeMillis());
            if (amostrado != null) {
                corpoAmostrado++;
                corpoMaximo = Math.max(corpoMaximo, (float) Math.hypot(amostrado[0], amostrado[1]));
                return amostrado;
            }
            corpoDoQuadro++;
            var m = zumbi.getMovementLastFrame();
            float dt = zombie.GameTime.getInstance().getRealworldSecondsSinceLastUpdate();
            float[] v = m == null ? new float[] {0.0f, 0.0f, 0.0f} : velocidadeDoCorpo(m.x, m.y, dt);
            corpoMaximo = Math.max(corpoMaximo, (float) Math.hypot(v[0], v[1]));
            return v;
        } catch (Throwable erro) {
            return new float[] {0.0f, 0.0f, 0.0f};
        }
    }

    static boolean lamina(String categoria) {
        return "Axe".equals(categoria) || "LongBlade".equals(categoria) || "SmallBlade".equals(categoria) || "Spear".equals(categoria);
    }

    static GoreBalistica.Peca peca(IsoDeadBody parte, GoreCorte.Decisao decisao) {
        if (GorePreFratura.doCorpo(parte) != null) {
            return GoreBalistica.CELULA;
        }
        for (GoreCorteLivre.Pedido p : GoreCorteLivre.pedidosDoVisual(parte.getHumanVisual())) {
            if (!p.parte()) {
                continue;
            }
            if (p.plano() != null) {
                return GoreBalistica.daParte(null, p.plano(), null, 0.0f);
            }
            return GoreCorte.naCabeca(p.osso()) ? GoreBalistica.CABECA : GoreBalistica.daParte(null, null, p.osso(), p.fracao());
        }
        return decisao == null ? null : GoreBalistica.daParte(decisao.corte(), null, null, 0.0f);
    }

    static boolean daCabeca(GoreBalistica.Peca peca) {
        return peca == GoreBalistica.CABECA || peca == GoreBalistica.CELULA || peca.nome().startsWith("cabeca");
    }

    static float[] somar(float[] a, float[] b, float k) {
        return new float[] {a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
    }

    static float[] emMetros(float[] p) {
        return p == null ? null : new float[] {p[0], p[1], p[2] * GoreBalistica.ANDAR};
    }

    static float[] saida(IsoZombie zumbi, IsoDeadBody parte, GoreCorte.Decisao decisao, GoreBalistica.Peca peca, float alturaDoCoto) {
        Object[] nv = peca == GoreBalistica.CELULA ? nuvemDe(zumbi) : null;
        if (!nuvemDaCabeca(nv)) {
            String osso = (String) nv[6];
            String filho = GoreCorteLivre.FILHO.get(osso);
            float[] a = emMetros(ossoDaSoltura(zumbi, osso));
            float[] b = filho == null ? null : emMetros(ossoDaSoltura(zumbi, filho));
            if (a != null) {
                return GoreCorte.pontoNoOsso(a, b, (Float) nv[7]);
            }
            semOsso++;
            return new float[] {zumbi.getX(), zumbi.getY(), zumbi.getZ() * GoreBalistica.ANDAR + alturaDoCoto * GoreBalistica.ANDAR};
        }
        float[] cabeca = emMetros(ossoDaSoltura(zumbi, GoreCabeca.OSSO));
        if (peca == GoreBalistica.CELULA || peca.nome().startsWith("cabeca")) {
            if (cabeca != null) {
                return GoreSoltura.centroDaCabeca(cabeca, emMetros(GoreSoltura.osso(zumbi, GoreSoltura.TOPO_DA_CABECA)), CENTRO_DA_CABECA_ACIMA_DO_OSSO);
            }
        } else {
            for (GoreCorteLivre.Pedido p : GoreCorteLivre.pedidosDoVisual(parte.getHumanVisual())) {
                if (!p.parte() || p.osso() == null || GoreCorte.naCabeca(p.osso())) {
                    continue;
                }
                String filho = GoreCorteLivre.FILHO.get(p.osso());
                boolean perna = p.osso().endsWith("_Thigh") || p.osso().endsWith("_Calf");
                String lado = p.osso().contains("_L_") ? "_L_" : "_R_";
                float[] a = emMetros(ossoDaSoltura(zumbi, p.osso()));
                float[] b = filho == null ? null : emMetros(ossoDaSoltura(zumbi, filho));
                float[] fim = emMetros(ossoDaSoltura(zumbi, "Bip01" + lado + (perna ? "Foot" : "Hand")));
                if (a != null && b != null && fim != null) {
                    return somar(somar(a, b, p.fracao()), fim, perna ? GoreVoo3D.CENTRO_DA_PERNA : GoreVoo3D.CENTRO_DO_BRACO);
                }
            }
            String raiz = decisao == null ? null : GoreCorte.RAMO.get(decisao.corte());
            float[] r = raiz == null ? null : emMetros(ossoDaSoltura(zumbi, raiz));
            if (r != null) {
                return r;
            }
        }
        semOsso++;
        return new float[] {zumbi.getX(), zumbi.getY(), zumbi.getZ() * GoreBalistica.ANDAR + alturaDoCoto * GoreBalistica.ANDAR};
    }

    static float[] centroDeRepouso(IsoDeadBody parte) {
        try {
            float[] c = new float[3];
            int[] tipo = GoreVoo3D.tipoECentro(parte, GorePose.esqueletoDaPose(parte), c);
            return tipo == null ? null : c;
        } catch (Throwable erro) {
            return null;
        }
    }

    static float[] direcao(float[] s, float ax, float ay, float az, boolean pisao, boolean tiro) {
        float fonte = az + (pisao ? ALTURA_DO_PISAO : tiro ? ALTURA_DA_ARMA_DE_FOGO : ALTURA_DO_GOLPE);
        float dx = s[0] - ax;
        float dy = s[1] - ay;
        float dh = (float) Math.hypot(dx, dy);
        float dz = pisao ? -Math.max(0.3f, s[2] - fonte + 0.5f) : 0.0f;
        float n = (float) Math.sqrt(dh * dh + dz * dz);
        return n < 1.0e-4f ? new float[] {1.0f, 0.0f, 0.0f} : new float[] {dx / n, dy / n, dz / n};
    }

    static float[] celula(float[] vCorpo, float[] partilhada, int k, int n, long semente, boolean rente) {
        float[] radial = rente ? RADIAL_RENTE : RADIAL_DA_CELULA;
        float rapidez = radial[0] + (radial[1] - radial[0]) * GoreSemente.uniforme(semente, 2502);
        float fase = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 2505));
        float psi = (float) (2.0 * Math.PI * GoreSemente.uniforme(semente, 2506));
        float[] r = GoreBalistica.rajada(k, n, rapidez, fase, rente ? GoreBalistica.INCLINACAO_RENTE : GoreBalistica.INCLINACAO_DA_NUVEM, psi);
        float[] v = {vCorpo[0] + partilhada[0] + r[0], vCorpo[1] + partilhada[1] + r[1], vCorpo[2] + partilhada[2] + r[2]};
        float teto = rente ? SUBIDA_MAXIMA_RENTE : SUBIDA_MAXIMA_DA_CELULA;
        boolean noTeto = false;
        if (v[2] > teto) {
            v[2] = teto;
            noTeto = true;
        }
        float total = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (total > GoreBalistica.TETO_DO_FRAGMENTO) {
            float s = GoreBalistica.TETO_DO_FRAGMENTO / total;
            v[0] *= s;
            v[1] *= s;
            v[2] *= s;
            noTeto = true;
        }
        if (noTeto) {
            nuvensNoTeto++;
        }
        return v;
    }

    static float pedidoDaNuvem(float f, float j, int n) {
        float massaDasCelulas = Math.max(1, n) * GoreBalistica.CELULA.massa();
        return f * j * Math.min(1.0f, massaDasCelulas / Math.max(GoreBalistica.CABECA.massa(), massaDasCelulas));
    }

    static float[] partilhada(float[] dir, float impulso, int n) {
        float k = impulso / (Math.max(1, n) * GoreBalistica.CELULA.massa());
        return new float[] {dir[0] * k, dir[1] * k, dir[2] * k};
    }

    static float[] lancar(IsoZombie zumbi, IsoDeadBody parte, GoreCorte.Decisao decisao, long semente, float deX, float deY, float[] rumo,
                          float alturaDoCoto, GoreBalistica.Parede parede) {
        GoreBalistica.Peca peca = peca(parte, decisao);
        Object[] imp = impulsoDe(zumbi);
        if (imp == null) {
            semImpulso++;
        }
        boolean escopeta = imp != null && imp[0] == GoreCorte.Classe.ESCOPETA;
        boolean tiro = imp != null && (imp[0] == GoreCorte.Classe.ESCOPETA || imp[0] == GoreCorte.Classe.FUZIL || imp[0] == GoreCorte.Classe.PISTOLA);
        String categoria = imp == null ? (decisao.explodido() ? "Blunt" : "Axe") : imp[0] == GoreCorte.Classe.FUZIL ? "fuzil" : (String) imp[1];
        boolean pisao = GoreGolpe.ePisao(categoria);
        float j = GoreBalistica.momento(categoria, imp == null ? null : (String) imp[2], escopeta);
        float[] gasto = imp == null ? null : (float[]) imp[7];
        fonteDaSaida = -1;
        GoreSoltura.esquecerSoltura();
        float[] s = saida(zumbi, parte, decisao, peca, alturaDoCoto);
        String fonteDoPlano = fonteDaSaida < 0 ? "sem_osso" : GoreSoltura.FONTES[fonteDaSaida];
        float ax = imp == null ? deX : (Float) imp[3];
        float ay = imp == null ? deY : (Float) imp[4];
        float az = imp == null ? zumbi.getZ() * GoreBalistica.ANDAR : (Float) imp[5] * GoreBalistica.ANDAR;
        float[] dir = direcao(s, ax, ay, az, pisao, tiro);
        float dh = (float) Math.hypot(dir[0], dir[1]);
        float[] horizontal = dh < 1.0e-4f ? new float[] {1.0f, 0.0f} : new float[] {dir[0] / dh, dir[1] / dh};
        boolean celula = peca == GoreBalistica.CELULA;
        boolean rente = rumo != null && rumo.length > 4;
        float[] vCorpo = velocidadeDoCorpo(zumbi);
        float massa = peca.massa();
        float f;
        float[] v;
        float[] daCabeca;
        float[] impulsoDaPeca;
        int flags = 0;
        if (celula) {
            flags |= GoreBalistica.FLAG_NUVEM;
            celulasEmNuvem++;
            Object[] nv = nuvemDe(zumbi);
            int n = nv == null ? 1 : (Integer) nv[0];
            int k = nv == null ? 0 : ((int[]) nv[1])[0]++;
            long sn = nv == null ? semente : (Long) nv[2];
            f = GoreBalistica.fracao(tiro, lamina(categoria), GoreSemente.uniforme(sn, 2501));
            float[] comum = nv == null ? null : (float[]) nv[5];
            if (comum == null) {
                comum = partilhada(dir, reservar(gasto, pedidoDaNuvem(f, j, n), j), n);
                if (nv != null) {
                    nv[5] = comum;
                }
            }
            daCabeca = new float[] {vCorpo[0] + comum[0], vCorpo[1] + comum[1], vCorpo[2] + comum[2]};
            v = celula(vCorpo, comum, k, n, sn, rente);
            float p = GoreBalistica.CELULA.massa() * (float) Math.sqrt(comum[0] * comum[0] + comum[1] * comum[1] + comum[2] * comum[2]);
            impulsoDaPeca = new float[] {dir[0] * p, dir[1] * p, dir[2] * p};
        } else {
            f = GoreBalistica.fracao(tiro, lamina(categoria), GoreSemente.uniforme(semente, 2501));
            float dado = reservar(gasto, f * j, j);
            v = GoreBalistica.velocidade(vCorpo, dir, dado, massa, peca.teto());
            daCabeca = v;
            impulsoDaPeca = new float[] {dir[0] * dado, dir[1] * dado, dir[2] * dado};
        }
        float[] w = GoreBalistica.giro(GoreBalistica.alavanca(peca, horizontal, GoreSemente.uniforme(semente, 2504)), impulsoDaPeca, peca.inercia());
        float[] centro = centroDeRepouso(parte);
        float[] deslocamento = centro == null ? new float[] {0.0f, 0.0f, peca.meiaAltura()} : GoreBalistica.deslocamentoNoMundo(centro, parte.getAngle());
        if (centro == null) {
            flags |= GoreBalistica.FLAG_SEM_PELE;
        }
        float chao = (float) Math.floor(zumbi.getZ()) * GoreBalistica.ANDAR;
        GoreBalistica.Plano plano = GoreBalistica.planejar(peca, s, v, w, chao, Math.max(peca.meiaAltura(), deslocamento[2]),
                new float[] {deslocamento[0], deslocamento[1], deslocamento[2]}, parede, flags);
        float[] fim = GoreBalistica.origemNoTempo(plano, plano.total());
        parte.getModData().rawset(GoreCorte.CHAVE_VOO, GoreBalistica.texto(plano));
        lancados++;
        GoreRegistro.anotar("srv_voo_plano", "z=" + zumbi.getOnlineID() + "|peca=" + peca.nome() + "|m=" + GoreRegistro.num(massa) + "|J="
                + GoreRegistro.num(j) + "|f=" + GoreRegistro.num(f) + "|saida=" + metros(s) + "|vc=" + metros(vCorpo) + "|v0="
                + metros(new float[] {plano.vx(), plano.vy(), plano.vz()}) + "|w0=" + metros(new float[] {plano.wx(), plano.wy(), plano.wz()}) + "|t="
                + String.format(Locale.ROOT, "%.3f", plano.tempo()) + "|pico=" + String.format(Locale.ROOT, "%.3f", GoreBalistica.picoDoPlano(plano))
                + "|pouso=" + metros(GoreBalistica.centro(plano, plano.tempo())) + "|repouso=" + metros(GoreBalistica.centro(plano, plano.total()))
                + "|origem=" + metros(new float[] {fim[0], fim[1], fim[2]}) + "|flags=" + plano.flags() + "|fonte=" + fonteDoPlano
                + "|clipe=" + (fonteDaSaida == GoreSoltura.CLIPE || fonteDaSaida == GoreSoltura.DEITADO ? GoreSoltura.ultimo() : "-")
                + GoreSoltura.soltura());
        if (daCabeca(peca) && (!celula || nuvemDaCabeca(nuvemDe(zumbi)))) {
            GoreChapeu.comACabeca(zumbi, daCabeca, w, parede);
        }
        return new float[] {fim[0], fim[1], (float) Math.floor(zumbi.getZ())};
    }

    static float[] daCabecaSemPeca(IsoZombie zumbi) {
        Object[] imp = impulsoDe(zumbi);
        float[] vCorpo = velocidadeDoCorpo(zumbi);
        if (imp == null) {
            return vCorpo;
        }
        boolean tiro = imp[0] == GoreCorte.Classe.ESCOPETA || imp[0] == GoreCorte.Classe.FUZIL || imp[0] == GoreCorte.Classe.PISTOLA;
        String categoria = imp[0] == GoreCorte.Classe.FUZIL ? "fuzil" : (String) imp[1];
        boolean pisao = GoreGolpe.ePisao(categoria);
        float j = GoreBalistica.momento(categoria, (String) imp[2], imp[0] == GoreCorte.Classe.ESCOPETA);
        float f = GoreBalistica.fracao(tiro, lamina(categoria), 0.5f);
        float[] s = {zumbi.getX(), zumbi.getY(), zumbi.getZ() * GoreBalistica.ANDAR + 1.6f};
        float[] dir = direcao(s, (Float) imp[3], (Float) imp[4], (Float) imp[5] * GoreBalistica.ANDAR, pisao, tiro);
        return GoreBalistica.velocidade(vCorpo, dir, f * j, GoreBalistica.CABECA.massa(), GoreBalistica.CABECA.teto());
    }

    static String metros(float[] v) {
        return String.format(Locale.ROOT, "%.3f,%.3f,%.3f", v[0], v[1], v[2]);
    }

    static float[] largada(float[] inicio, float[] aqui) {
        float dx = aqui[0] - inicio[0];
        float dy = aqui[1] - inicio[1];
        float dz = aqui[2] - inicio[2];
        return new float[] {(float) Math.sqrt(dx * dx + dy * dy + dz * dz), (float) Math.hypot(dx, dy), dz};
    }

    static void medirLargada(IsoZombie dono, IsoDeadBody parte, GoreBalistica.Plano plano) {
        if (!GoreRegistro.ligado() || parte == null || plano == null) {
            return;
        }
        try {
            float[] inicio = {plano.sx(), plano.sy(), plano.sz()};
            String comeco = "z=" + (dono == null ? "-" : Integer.toString(dono.getOnlineID())) + "|p=" + System.identityHashCode(parte) + "|plano="
                    + metros(inicio);
            GoreBalistica.Peca peca = dono == null ? null : peca(parte, null);
            if (peca == null) {
                GoreRegistro.anotar("cli_largada", comeco + "|medida=" + (dono == null ? "sem_zumbi" : "sem_peca"));
                return;
            }
            int antes = fonteDaSaida;
            fonteDaSaida = -1;
            float[] aqui = saida(dono, parte, null, peca, 0.0f);
            int fonte = fonteDaSaida;
            fonteDaSaida = antes;
            float[] d = largada(inicio, aqui);
            GoreRegistro.anotar("cli_largada", comeco + "|medida=ok|peca=" + peca.nome() + "|largada_cm=" + GoreRegistro.num(d[0] * 100.0f)
                    + "|horizontal_cm=" + GoreRegistro.num(d[1] * 100.0f) + "|vertical_cm=" + GoreRegistro.num(d[2] * 100.0f) + "|fonte="
                    + (fonte < 0 ? "sem_osso" : GoreSoltura.FONTES[fonte]) + "|remoto=" + dono.isRemoteZombie() + "|morto=" + dono.isDead()
                    + "|aqui=" + metros(aqui) + "|zumbi=" + GoreRegistro.pos(dono.getX(), dono.getY()));
        } catch (Throwable erro) {
            GoreRegistro.anotar("cli_largada", "medida=falha|erro=" + erro.getClass().getSimpleName());
        }
    }

    static boolean mesmaCasa(int ax, int ay, int bx, int by) {
        boolean igual = ax == bx && ay == by;
        if (igual) {
            mesmaCasa++;
        }
        return igual;
    }
}
