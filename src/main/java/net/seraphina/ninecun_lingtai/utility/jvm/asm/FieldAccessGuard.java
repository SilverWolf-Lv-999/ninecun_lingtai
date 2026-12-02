package net.seraphina.ninecun_lingtai.utility.jvm.asm;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTickList;
import net.seraphina.ninecun_lingtai.utility.jvm.ann.ToClass;
import net.seraphina.ninecun_lingtai.utility.jvm.map.MyIObjectLinkedOpenHashMap;

@SuppressWarnings("all")
public final class FieldAccessGuard {
    @ToClass(EntityTickList.class)
    public static MyIObjectLinkedOpenHashMap<Entity> getActive() {
        return new MyIObjectLinkedOpenHashMap<>();
    }
}
