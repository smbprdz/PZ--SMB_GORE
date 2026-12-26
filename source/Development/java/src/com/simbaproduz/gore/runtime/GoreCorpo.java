package com.simbaproduz.gore.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.objects.IsoDeadBody;

public final class GoreCorpo {
    private static final String FISICO_DO_PED = "com.simbaproduz.ped.runtime.PedFisico";
    private static final double KG_NEUTRO = 80.0;
    private static final double FORCA_NEUTRA = 5.0;
    private static final ThreadLocal<Object> DONO_ANIMADO = new ThreadLocal<>();
    private static final Map<AnimationPlayer, AnimatedModel> MODELOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Object AUSENTE = new Object();
    private static volatile Object ped;
    private static final Map<Object, Foto> FOTOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile MethodHandle estadoPrincipal;
    private static volatile MethodHandle dadosDoEstado;
    private static volatile MethodHandle prontosDoEstado;
    private static volatile long fotos;
    private static volatile long fotoFalhas;

    record Foto(Object dono, HumanVisual visual) {
    }

    public record Fisico(double kg, double forca) {
    }

    private record Ped(MethodHandle ligado, MethodHandle semente, MethodHandle fisico, MethodHandle kg,
                       MethodHandle forca) {
    }

    private GoreCorpo() {
    }

    public static void entrar(Object modelo) {
        try {
            DONO_ANIMADO.set(modelo instanceof AnimatedModel animado ? donoDoModelo(animado) : null);
        } catch (Throwable erro) {
            DONO_ANIMADO.remove();
        }
    }

    public static void sair() {
        DONO_ANIMADO.remove();
    }

    public static void sair(Object modelo) {
        DONO_ANIMADO.remove();
        if (modelo instanceof AnimatedModel animado) {
            fotografar(animado);
        }
    }

    static void fotografar(AnimatedModel animado) {
        try {
            Object dono = donoDoModelo(animado);
            abrirEstado();
            Object estado = estadoPrincipal.invoke(animado);
            Foto foto = dono instanceof IsoDeadBody ? new Foto(dono, animado.getHumanVisual()) : null;
            for (Object dados : (List<?>) dadosDoEstado.invoke(estado)) {
                guardar(dados, foto);
            }
            for (Object dados : (List<?>) prontosDoEstado.invoke(estado)) {
                guardar(dados, foto);
            }
            if (foto != null) {
                fotos++;
            }
        } catch (Throwable erro) {
            fotoFalhas++;
        }
    }

    private static void abrirEstado() throws ReflectiveOperationException {
        if (estadoPrincipal != null) {
            return;
        }
        MethodHandles.Lookup dentro = MethodHandles.privateLookupIn(AnimatedModel.class, MethodHandles.lookup());
        Class<?> estado = Class.forName(AnimatedModel.class.getName() + "$StateInfo");
        MethodHandles.Lookup doEstado = MethodHandles.privateLookupIn(estado, MethodHandles.lookup());
        dadosDoEstado = doEstado.findGetter(estado, "instData", java.util.ArrayList.class);
        prontosDoEstado = doEstado.findGetter(estado, "readyData", java.util.ArrayList.class);
        estadoPrincipal = dentro.findVirtual(AnimatedModel.class, "stateInfoMain", MethodType.methodType(estado));
    }

    static List<?> dadosDoQuadro(AnimatedModel animado) throws Throwable {
        abrirEstado();
        Object estado = estadoPrincipal.invoke(animado);
        return (List<?>) dadosDoEstado.invoke(estado);
    }

    static void guardar(Object dados, Foto foto) {
        if (foto != null) {
            FOTOS.put(dados, foto);
        } else if (!FOTOS.isEmpty()) {
            FOTOS.remove(dados);
        }
    }

    static Foto foto(Object dados) {
        return dados == null ? null : FOTOS.get(dados);
    }

    static String contagem() {
        return "atlas_fotos=" + fotos + " atlas_foto_falhas=" + fotoFalhas;
    }

    public static void vincular(Object modelo, AnimationPlayer jogador) {
        if (jogador != null && modelo instanceof AnimatedModel animado) {
            MODELOS.put(jogador, animado);
        }
    }

    public static boolean vinculado(Object modelo, Object jogador) {
        return MODELOS.get(jogador) == modelo;
    }

    static AnimatedModel modelo(AnimationPlayer jogador) {
        return MODELOS.get(jogador);
    }

    public static void soltar(AnimationPlayer jogador) {
        MODELOS.remove(jogador);
    }

    static Object dono(AnimationPlayer jogador) {
        Object dono = jogador.getIsoGameCharacter();
        return dono != null ? dono : donoSemPersonagem(jogador);
    }

    private static Object donoSemPersonagem(AnimationPlayer jogador) {
        AnimatedModel animado = MODELOS.get(jogador);
        if (animado != null) {
            return donoDoModelo(animado);
        }
        return DONO_ANIMADO.get();
    }

    private static Object donoDoModelo(AnimatedModel animado) {
        Object agarravel = animado.getGrappleable();
        return agarravel != null ? agarravel : animado.getCharacter();
    }

    public static int semente(Object dono) throws ReflectiveOperationException {
        Ped p = ped();
        if (p == null) {
            return 0;
        }
        try {
            if (!(boolean) p.ligado().invoke()) {
                return 0;
            }
            return (int) p.semente().invoke(dono);
        } catch (ReflectiveOperationException | RuntimeException | Error erro) {
            throw erro;
        } catch (Throwable erro) {
            throw new IllegalStateException(erro);
        }
    }

    public static Fisico fisico(int semente) {
        Ped p = ped();
        if (p == null) {
            return new Fisico(KG_NEUTRO, FORCA_NEUTRA);
        }
        try {
            Object fisico = p.fisico().invoke(semente);
            return new Fisico((double) p.kg().invoke(fisico), (double) p.forca().invoke(fisico));
        } catch (RuntimeException | Error erro) {
            throw erro;
        } catch (Throwable erro) {
            throw new IllegalStateException(erro);
        }
    }

    static boolean comPed() {
        return ped() != null;
    }

    private static Ped ped() {
        Object visto = ped;
        if (visto == null) {
            visto = procurarPed();
            ped = visto;
        }
        return visto instanceof Ped achado ? achado : null;
    }

    private static Object procurarPed() {
        try {
            Class<?> fisico = Class.forName(FISICO_DO_PED, false, GoreCorpo.class.getClassLoader());
            Class<?> registro = Class.forName(FISICO_DO_PED + "$Fisico", false, GoreCorpo.class.getClassLoader());
            MethodHandles.Lookup olhar = MethodHandles.publicLookup();
            return new Ped(
                    olhar.findStatic(fisico, "ligado", MethodType.methodType(boolean.class)),
                    olhar.findStatic(fisico, "semente", MethodType.methodType(int.class, Object.class)),
                    olhar.findStatic(fisico, "fisico", MethodType.methodType(registro, int.class)),
                    olhar.findVirtual(registro, "kg", MethodType.methodType(double.class)),
                    olhar.findVirtual(registro, "forca", MethodType.methodType(double.class)));
        } catch (ReflectiveOperationException | LinkageError | SecurityException ausente) {
            return AUSENTE;
        }
    }
}
