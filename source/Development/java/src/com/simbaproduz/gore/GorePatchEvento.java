package com.simbaproduz.gore;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.Lua.LuaEventManager", methodName = "triggerEvent", strictMatch = true)
public final class GorePatchEvento {
    @Patch.OnEnter(skipOn = true)
    public static boolean entrar(String nome, Object a, Object b, Object c, Object d) {
        return GoreEncaixe.evento(nome, a, b, c, d);
    }
}
