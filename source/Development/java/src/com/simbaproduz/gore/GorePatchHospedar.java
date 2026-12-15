package com.simbaproduz.gore;

import com.simbaproduz.gore.hospedar.Hospedar;
import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.CoopMaster", methodName = "getGarbageCollector", strictMatch = true)
public final class GorePatchHospedar {
    @Patch.OnExit
    public static void sair(@Patch.Return(readOnly = false) String coletor) {
        coletor = Hospedar.coletor(coletor);
    }
}
