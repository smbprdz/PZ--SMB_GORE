package com.simbaproduz.gore.runtime;

import org.joml.Vector3f;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.physics.RagdollBodyPart;
import zombie.inventory.types.HandWeapon;
import zombie.network.GameServer;
import zombie.network.packets.hit.PlayerHitZombiePacket;
import zombie.scripting.objects.PhysicsHitReactionScript;
import zombie.scripting.objects.WeaponCategory;
import zombie.vehicles.BaseVehicle;

public final class GoreGolpe {
    private static final float CARRO_MINIMO = 1.5f;
    private static final float CARRO_MAXIMO = 25.0f;
    private static final float ANDANDO = 0.6f;
    private static final float CORRENDO = 1.0f;
    private static volatile long registrados;
    private static volatile long letaisCorpoACorpo;
    private static volatile long carros;
    private static volatile long espirrosNoContato;
    private static final java.util.Map<IsoZombie, long[]> ESPIRROS_DO_CARRO = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static volatile long mortesDaRede;
    private static volatile long quedasMarcadas;
    private static volatile boolean quedaAnimada = true;
    static final String VARIAVEL_DA_QUEDA = "smbGoreQueda";
    private static final java.util.Map<IsoZombie, String[]> QUEDAS_NO_SERVIDOR = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<IsoZombie, Long> QUEDA_MARCADA_EM = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    static final String CABECA_FRENTE = "cabeca_frente";
    static final String TIRO_PEITO_FRENTE = "tiro_peito_frente";
    static final String TIRO_PEITO_COSTAS = "tiro_peito_costas";
    static final String TIRO_PEITO_LADO = "tiro_peito_lado";
    static final String TIRO_PEITO_LADO_DIREITA = "tiro_peito_lado_direita";
    static final String TIRO_PERNA_FRENTE = "tiro_perna_frente";
    static final String TIRO_PERNA_DIREITA = "tiro_perna_direita";
    static final String TIRO_CABECA_FRENTE = "tiro_cabeca_frente";
    static final String ESCOPETA_PEITO_FRENTE = "escopeta_peito_frente";
    static final String ESCOPETA_PEITO_LADO = "escopeta_peito_lado";
    static final String ESCOPETA_PEITO_LADO_DIREITA = "escopeta_peito_lado_direita";
    static final String MACHADO_CABECA_ESQUERDA = "machado_cabeca_esquerda";
    static final String MACHADO_CABECA_DIREITA = "machado_cabeca_direita";
    static final String EXPLOSAO_PERTO = "ExplosaoPerto";
    static final String EXPLOSAO_MEDIA = "ExplosaoMedia";
    static final String PISAO = "Pisao";
    static final String PISAO_FUNDO = "PisaoFundo";
    static final String CLASSE_PISAO = "pisao";
    static final String[] SITUACOES = {"escopeta_peito_frente", "escopeta_peito_lado", "escopeta_peito_lado_direita", "machado_cabeca_direita",
        "machado_cabeca_esquerda",
        "tiro_cabeca_frente", "tiro_peito_costas", "tiro_peito_frente", "tiro_peito_lado", "tiro_peito_lado_direita",
        "tiro_perna_direita", "tiro_perna_frente"};
    private static final java.util.Map<String, Long> QUEDAS_POR_SITUACAO = new java.util.concurrent.ConcurrentSkipListMap<>();

    private GoreGolpe() {
    }

    enum Tipo {
        TIRO, CORPO, CARRO
    }

    record Golpe(Tipo tipo, String categoria, String reacao, RagdollBodyPart parte, float dx, float dy,
                         float baseHorizontal, float baseVertical, float velocidade, long semente, boolean letal,
                         long quando, float fx, float fy, float movendo, boolean escopeta) {
        Golpe comoLetal() {
            return new Golpe(tipo, categoria, reacao, parte, dx, dy, baseHorizontal, baseVertical, velocidade, semente, true,
                    quando, fx, fy, movendo, escopeta);
        }
    }

    enum Lado {
        FRENTE, COSTAS, ESQUERDA, DIREITA
    }

    public static String contagem() {
        return "golpes_registrados=" + registrados + " corpo_a_corpo_letal=" + letaisCorpoACorpo + " carros=" + carros
                + " carro_espirros_no_contato=" + espirrosNoContato + " mortes_da_rede=" + mortesDaRede + " quedas_marcadas=" + quedasMarcadas + " queda_animada=" + quedaAnimada
                + " quedas_por_situacao=" + QUEDAS_POR_SITUACAO;
    }

    static boolean deitado(boolean noChao, boolean levantando) {
        return noChao || levantando;
    }

    private static boolean ativo() {
        return GoreChave.ligado() && GoreRede.apresentacao();
    }

    static boolean quedaAnimadaLigada() {
        return quedaAnimada;
    }

    public static void ligarQuedaAnimada(boolean valor) {
        quedaAnimada = valor;
    }

    static Lado lado(Golpe golpe) {
        float ax = -golpe.dx();
        float ay = -golpe.dy();
        float frente = ax * golpe.fx() + ay * golpe.fy();
        float esquerda = ax * golpe.fy() - ay * golpe.fx();
        if (Math.abs(frente) >= Math.abs(esquerda)) {
            return frente >= 0.0f ? Lado.FRENTE : Lado.COSTAS;
        }
        return esquerda >= 0.0f ? Lado.ESQUERDA : Lado.DIREITA;
    }

    static boolean pisao(IsoGameCharacter atacante, IsoZombie zumbi) {
        return atacante instanceof zombie.characters.IsoLivingCharacter vivo && vivo.isDoShove() && atacante.isAimAtFloor() && zumbi != null
                && (zumbi.isOnFloor() || zumbi.isKnockedDown() || zumbi.isCrawling() || zumbi.isProne());
    }

    static boolean ePisao(String categoria) {
        return PISAO.equals(categoria) || PISAO_FUNDO.equals(categoria);
    }

    static java.util.List<String> reserva(Golpe golpe) {
        if (!quedaAnimada || golpe == null || !golpe.letal()) {
            return java.util.List.of();
        }
        Lado lado = lado(golpe);
        if (golpe.tipo() == Tipo.CORPO) {
            if ("Unarmed".equals(golpe.categoria()) || ePisao(golpe.categoria())) {
                return java.util.List.of();
            }
            if (lado == Lado.COSTAS) {
                return java.util.List.of(TIRO_PEITO_COSTAS);
            }
            return switch (golpe.reacao() == null ? "" : golpe.reacao()) {
                case "HeadLeft" -> java.util.List.of(MACHADO_CABECA_ESQUERDA);
                case "HeadRight" -> java.util.List.of(MACHADO_CABECA_DIREITA);
                case "HeadTop", "Uppercut" -> java.util.List.of(TIRO_CABECA_FRENTE, CABECA_FRENTE);
                default -> lado == Lado.ESQUERDA ? java.util.List.of(TIRO_PEITO_LADO) : lado == Lado.DIREITA
                        ? java.util.List.of(TIRO_PEITO_LADO_DIREITA) : java.util.List.of(TIRO_PEITO_FRENTE, CABECA_FRENTE);
            };
        }
        if (golpe.tipo() != Tipo.TIRO) {
            return java.util.List.of();
        }
        RagdollBodyPart parte = golpe.parte();
        if (lado == Lado.COSTAS) {
            return java.util.List.of(TIRO_PEITO_COSTAS);
        }
        if (parte == RagdollBodyPart.BODYPART_LEFT_UPPER_LEG || parte == RagdollBodyPart.BODYPART_LEFT_LOWER_LEG) {
            return java.util.List.of(TIRO_PERNA_FRENTE);
        }
        if (parte == RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG || parte == RagdollBodyPart.BODYPART_RIGHT_LOWER_LEG) {
            return java.util.List.of(TIRO_PERNA_DIREITA);
        }
        if (lado == Lado.ESQUERDA) {
            return java.util.List.of(golpe.escopeta() ? ESCOPETA_PEITO_LADO : TIRO_PEITO_LADO);
        }
        if (lado == Lado.DIREITA) {
            return java.util.List.of(golpe.escopeta() ? ESCOPETA_PEITO_LADO_DIREITA : TIRO_PEITO_LADO_DIREITA);
        }
        if (golpe.escopeta()) {
            return java.util.List.of(ESCOPETA_PEITO_FRENTE);
        }
        return parte == RagdollBodyPart.BODYPART_HEAD ? java.util.List.of(TIRO_CABECA_FRENTE, CABECA_FRENTE)
                : java.util.List.of(TIRO_PEITO_FRENTE);
    }

    static String casaDaQueda(IsoZombie zumbi) {
        if (GameServer.server) {
            String[] marca = QUEDAS_NO_SERVIDOR.get(zumbi);
            return marca == null ? "" : marca[0];
        }
        String valor = zumbi.getVariableString(VARIAVEL_DA_QUEDA);
        return valor == null ? "" : valor;
    }

    static String clipeDaQueda(IsoZombie zumbi) {
        if (GameServer.server) {
            String[] marca = QUEDAS_NO_SERVIDOR.get(zumbi);
            return marca == null ? "" : marca[1];
        }
        String valor = zumbi.getVariableString(GoreQuedas.VARIAVEL_DO_CLIPE);
        return valor == null ? "" : valor;
    }

    static long quedaHaMs(IsoZombie zumbi, long agora) {
        Long desde = zumbi == null || QUEDA_MARCADA_EM.isEmpty() ? null : QUEDA_MARCADA_EM.get(zumbi);
        return desde == null ? -1L : agora - desde;
    }

    static void esquecerQueda(IsoZombie zumbi) {
        QUEDA_MARCADA_EM.remove(zumbi);
        QUEDAS_NO_SERVIDOR.remove(zumbi);
        zumbi.clearVariable(VARIAVEL_DA_QUEDA);
        zumbi.clearVariable(GoreQuedas.VARIAVEL_DO_CLIPE);
    }

    static void esquecerQuedaNoServidor(IsoZombie zumbi) {
        QUEDAS_NO_SERVIDOR.remove(zumbi);
    }

    static void marcarNoServidor(IsoZombie zumbi, String valor, int clipe) {
        QUEDAS_NO_SERVIDOR.put(zumbi, new String[] {valor, Integer.toString(clipe)});
    }

    static void marcarQueda(IsoZombie zumbi, String valor, int clipe) {
        if (valor == null || valor.isEmpty() || clipe < 0) {
            return;
        }
        zumbi.setVariable(VARIAVEL_DA_QUEDA, valor);
        zumbi.setVariable(GoreQuedas.VARIAVEL_DO_CLIPE, Integer.toString(clipe));
        if (GameServer.server) {
            marcarNoServidor(zumbi, valor, clipe);
        }
        zumbi.setUsePhysicHitReaction(false);
        if (GoreRegistro.ligado()) {
            QUEDA_MARCADA_EM.put(zumbi, System.currentTimeMillis());
        }
        GoreQueda.comecar(zumbi);
        GoreQuedaLimite.marcou(zumbi);
        GoreTroca.marcou(zumbi);
        quedasMarcadas++;
        QUEDAS_POR_SITUACAO.merge(valor, 1L, Long::sum);
    }

    static boolean noEstouro(HandWeapon arma) {
        return arma.getExplosionPower() > 0 && arma.getAttackTargetSquare(null) != null;
    }

    static float origemX(HandWeapon arma, IsoGameCharacter atacante) {
        return noEstouro(arma) ? arma.getAttackTargetSquare(null).getX() + 0.5f : atacante.getX();
    }

    static float origemY(HandWeapon arma, IsoGameCharacter atacante) {
        return noEstouro(arma) ? arma.getAttackTargetSquare(null).getY() + 0.5f : atacante.getY();
    }

    static String categoriaDoEstouro(float distancia) {
        return distancia <= GoreCorte.EXPLODE_ATE ? EXPLOSAO_PERTO : EXPLOSAO_MEDIA;
    }

    static Golpe montar(IsoZombie zumbi, IsoGameCharacter atacante, HandWeapon arma, String reacao, RagdollBodyPart parte,
                        long semente, boolean letal) {
        float dx = zumbi.getX() - origemX(arma, atacante);
        float dy = zumbi.getY() - origemY(arma, atacante);
        float norma = (float) Math.sqrt(dx * dx + dy * dy);
        if (norma < 0.01f) {
            dx = 1.0f;
            dy = 0.0f;
        } else {
            dx /= norma;
            dy /= norma;
        }
        float[] frente = frente(zumbi);
        if (arma.isRanged()) {
            RagdollBodyPart p = parte == null ? RagdollBodyPart.BODYPART_SPINE : parte;
            float horizontal = arma.getAmmoType() == null ? 0.0f : PhysicsHitReactionScript.getImpulse(p, arma.getAmmoType());
            float vertical = arma.getAmmoType() == null ? 0.0f : PhysicsHitReactionScript.getUpwardImpulse(p, arma.getAmmoType());
            return new Golpe(Tipo.TIRO, "tiro", reacao, p, dx, dy, horizontal, vertical, 0.0f, semente, letal,
                    System.currentTimeMillis(), frente[0], frente[1], movendo(zumbi),
                    arma.getFullType().toLowerCase(java.util.Locale.ROOT).contains("shotgun"));
        }
        return new Golpe(Tipo.CORPO, pisao(atacante, zumbi) ? PISAO : noEstouro(arma) ? categoriaDoEstouro(norma) : categoria(arma), reacao, parte == null ? parteDoCorpoACorpo(reacao) : parte, dx, dy, 0.0f, 0.0f,
                0.0f, semente, letal, System.currentTimeMillis(), frente[0], frente[1], movendo(zumbi), false);
    }

    public static void doPacote(Object pacote) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!ativo() || GameServer.server || !(pacote instanceof PlayerHitZombiePacket golpe)) {
                return;
            }
            IsoGameCharacter alvo = golpe.getTargetCharacter();
            IsoPlayer atacante = golpe.getPlayer();
            HandWeapon arma = golpe.getHandWeapon();
            if (!(alvo instanceof IsoZombie zumbi) || atacante == null || arma == null) {
                return;
            }
            String reacao = alvo.getHitReaction();
            int senha = GoreHits.senhaDosHits(golpe);
            long semente = GoreSemente.misturar(GoreRede.chave(zumbi), GoreRede.chave(atacante), senha, golpe.getHitCount(),
                    arma.getFullType().hashCode());
            boolean letal = alvo.isDead() || alvo.getHealth() <= 0.0f;
            RagdollBodyPart parte = null;
            if (atacante.isLocalPlayer()) {
                GoreAcerto.Acerto acerto = arma.isRanged() ? GoreAcerto.doTiro(golpe, alvo) : null;
                GoreCorte.enviarAcerto(atacante, zumbi, senha, golpe.getHitCount(), acerto, reacao,
                        GoreSequencia.passoDoGolpe(zumbi, arma));
                parte = acerto != null ? acerto.parte() : null;
            }
            if (parte == null && arma.isRanged()) {
                parte = parteDoTiro(reacao);
            }
            Golpe novo = montar(zumbi, atacante, arma, reacao, parte, semente, letal);
            if (letal && novo.tipo() == Tipo.CORPO) {
                letaisCorpoACorpo++;
            }
            registrados++;
            GoreSangue.porrada(alvo, novo);
        } finally {
            GoreTempo.terminar("cli_golpe_pacote", relogioDoGore);
        }
    }

    static void noSolo(IsoZombie zumbi, IsoGameCharacter atacante, HandWeapon arma, String reacao, RagdollBodyPart parte) {
        if (!ativo() || !GoreRede.solo()) {
            return;
        }
        long semente = GoreSemente.misturar(GoreRede.chave(zumbi), atacante.getID(), registrados, 0, arma.getFullType().hashCode());
        boolean letal = zumbi.isDead() || zumbi.getHealth() <= 0.0f;
        RagdollBodyPart p = parte != null ? parte : arma.isRanged() ? parteDoTiro(reacao) : null;
        Golpe novo = montar(zumbi, atacante, arma, reacao, p, semente, letal);
        registrados++;
        GoreSangue.porrada(zumbi, novo);
    }

    public static void golpeDaRede(Object pacote) {
        if (GameServer.server) {
            GoreCorte.depoisDoGolpe(pacote);
            return;
        }
        GoreVerdade.sairDoGolpe();
        doPacote(pacote);
    }

    public static void morteDaRede(Object personagem) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            if (!ativo() || !(personagem instanceof IsoZombie zumbi)) {
                return;
            }
            GoreEvento.morteDaRede(zumbi);
            mortesDaRede++;
        } finally {
            GoreTempo.terminar("morte_da_rede", relogioDoGore);
        }
    }

    public static void carro(Object personagem, Object veiculo) {
        long relogioDoGore = GoreTempo.comecar();
        try {
            boolean ligado = ativo();
            boolean soSangue = ligado && !GoreOpcoes.atropelo();
            if (!ligado || !(personagem instanceof IsoZombie zumbi) || !(veiculo instanceof BaseVehicle carro)) {
                return;
            }
            Vector3f velocidade = carro.getLinearVelocity(new Vector3f());
            float vx = velocidade.x;
            float vy = velocidade.z;
            float rapidez = (float) Math.sqrt(vx * vx + vy * vy);
            if (rapidez < CARRO_MINIMO) {
                return;
            }
            long n = soSangue ? GoreManchas.batidaNova(ESPIRROS_DO_CARRO, zumbi, System.currentTimeMillis()) : 0L;
            if (soSangue && n == 0L) {
                espirrosNoContato++;
                return;
            }
            long semente = GoreSemente.misturar(GoreRede.chave(zumbi), carro.getId(),
                    Float.floatToIntBits(Math.round(rapidez * 10.0f) / 10.0f), n, 0);
            float[] frente = frente(zumbi);
            Golpe novo = new Golpe(Tipo.CARRO, "carro", "", RagdollBodyPart.BODYPART_PELVIS, vx / rapidez, vy / rapidez, 0.0f,
                    0.0f, Math.min(rapidez, CARRO_MAXIMO), semente, zumbi.isDead(), System.currentTimeMillis(), frente[0], frente[1],
                    movendo(zumbi), false);
            carros++;
            GoreSangue.porrada(zumbi, novo);
            if (soSangue && GoreRede.solo()) {
                GoreManchas.batidaDoCarro(zumbi, carro.getX(), carro.getY(), carro.getId());
                if (deitado(zumbi.isProne(), zumbi.isGettingUp())) {
                    GorePneu.latariaSemEpisodio(carro, zumbi, carro.getCurrentAbsoluteSpeedKmHour());
                }
            }
        } finally {
            GoreTempo.terminar("carro_golpe", relogioDoGore);
        }
    }

    static String categoria(HandWeapon arma) {
        if (arma.isOfWeaponCategory(WeaponCategory.AXE)) {
            return "Axe";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SMALL_BLADE)) {
            return "SmallBlade";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.LONG_BLADE)) {
            return "LongBlade";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SPEAR)) {
            return "Spear";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.SMALL_BLUNT)) {
            return "SmallBlunt";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.BLUNT)) {
            return "Blunt";
        }
        if (arma.isOfWeaponCategory(WeaponCategory.UNARMED)) {
            return "Unarmed";
        }
        return "Improvised";
    }

    static RagdollBodyPart parteDoTiro(String reacao) {
        if (reacao == null) {
            return null;
        }
        return switch (reacao) {
            case "ShotBelly", "ShotBellyStep", "ShotBellyStepBehind" -> RagdollBodyPart.BODYPART_PELVIS;
            case "Shot", "ShotChest", "ShotChestL", "ShotChestR", "ShotChestStepL", "ShotChestStepR", "Eating",
                    "OnKnees" -> RagdollBodyPart.BODYPART_SPINE;
            case "ShotHeadFwd", "ShotHeadFwd02", "ShotHeadBwd" -> RagdollBodyPart.BODYPART_HEAD;
            case "ShotLegL" -> RagdollBodyPart.BODYPART_LEFT_UPPER_LEG;
            case "ShotLegR" -> RagdollBodyPart.BODYPART_RIGHT_UPPER_LEG;
            case "ShotShoulderL", "ShotShoulderStepL" -> RagdollBodyPart.BODYPART_LEFT_UPPER_ARM;
            case "ShotShoulderR", "ShotShoulderStepR" -> RagdollBodyPart.BODYPART_RIGHT_UPPER_ARM;
            default -> null;
        };
    }

    static String reacaoDoMotor(String doAtaque, boolean comendo, boolean ajoelhado, boolean levantandoDeBrucos) {
        zombie.combat.HitReaction r = zombie.combat.HitReaction.fromString(doAtaque);
        if (comendo) {
            r = ajoelhado ? zombie.combat.HitReaction.ON_KNEES : zombie.combat.HitReaction.EATING;
        }
        if (r == zombie.combat.HitReaction.FLOOR && levantandoDeBrucos) {
            r = zombie.combat.HitReaction.GETTING_UP_FRONT;
        }
        return r == zombie.combat.HitReaction.NONE ? "" : r.getValue();
    }

    static String reacaoDoGolpeSolo(boolean distancia, String doZumbi, String doAtaque, boolean comendo, boolean ajoelhado,
                                    boolean levantandoDeBrucos) {
        return distancia ? doZumbi : reacaoDoMotor(doAtaque, comendo, ajoelhado, levantandoDeBrucos);
    }

    static RagdollBodyPart parteDoCorpoACorpo(String reacao) {
        if (reacao == null) {
            return RagdollBodyPart.BODYPART_SPINE;
        }
        return switch (reacao) {
            case "HeadLeft", "HeadRight", "HeadTop", "Uppercut", "KnifeDeath" -> RagdollBodyPart.BODYPART_HEAD;
            default -> RagdollBodyPart.BODYPART_SPINE;
        };
    }

    static float[] frente(IsoZombie zumbi) {
        float fx = zumbi.getForwardDirectionX();
        float fy = zumbi.getForwardDirectionY();
        float norma = (float) Math.sqrt(fx * fx + fy * fy);
        return norma < 0.01f ? new float[] {0.0f, 0.0f} : new float[] {fx / norma, fy / norma};
    }

    static float movendo(IsoZombie zumbi) {
        if (zumbi.isCrawling() || !zumbi.isMoving()) {
            return 0.0f;
        }
        return zumbi.isRunning() || zumbi.isSprinting() ? CORRENDO : ANDANDO;
    }
}
