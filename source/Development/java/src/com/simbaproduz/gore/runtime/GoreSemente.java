package com.simbaproduz.gore.runtime;

import zombie.characters.IsoZombie;

public final class GoreSemente {
    private GoreSemente() {
    }

    static float uniforme(long semente, int canal) {
        long z = semente + 0x9E3779B97F4A7C15L * (canal + 1);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (float) ((z >>> 11) * 0x1.0p-53);
    }

    static float noCone(int i, int n, long semente, int canal) {
        float a = (i + uniforme(semente, canal + i)) / Math.max(1, n);
        return (uniforme(semente, canal + 40 + i) < 0.5f ? -1.0f : 1.0f) * (float) Math.PI * a * a;
    }

    static long misturar(long a, long b, long c, long d, long e) {
        long h = 1469598103934665603L;
        for (long v : new long[] {a, b, c, d, e}) {
            h ^= v;
            h *= 1099511628211L;
        }
        return h;
    }

    static long doZumbi(IsoZombie zumbi) {
        return 0x5EED5EEDL ^ (long) zumbi.getPersistentOutfitID();
    }
}
