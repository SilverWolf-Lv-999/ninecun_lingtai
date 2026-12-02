package net.seraphina.ninecun_lingtai.utility.jvm.asm;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTickList;
import net.seraphina.ninecun_lingtai.utility.jvm.ann.ToClass;
import net.seraphina.ninecun_lingtai.utility.jvm.ann.Typer;
import net.seraphina.ninecun_lingtai.utility.jvm.map.MyIObjectLinkedOpenHashMap;

@SuppressWarnings("all")
public final class FieldAccessGuard {
    @ToClass(value = EntityTickList.class, target = "active", ty = Typer.Field)
    public static Int2ObjectMap<Entity> getActive(EntityTickList tickList) {
        tickList.active = guardMap(tickList.active);
        return tickList.active;
    }

    @ToClass(value = EntityTickList.class, target = "active", ty = Typer.Field)
    public static void setActive(EntityTickList tickList, Int2ObjectMap<Entity> active) {
        tickList.active = guardMap(active);
    }

    @ToClass(value = EntityTickList.class, target = "passive", ty = Typer.Field)
    public static Int2ObjectMap<Entity> getPassive(EntityTickList tickList) {
        tickList.passive = guardMap(tickList.passive);
        return tickList.passive;
    }

    @ToClass(value = EntityTickList.class, target = "passive", ty = Typer.Field)
    public static void setPassive(EntityTickList tickList, Int2ObjectMap<Entity> passive) {
        tickList.passive = guardMap(passive);
    }

    @ToClass(value = EntityTickList.class, target = "iterated", ty = Typer.Field)
    public static Int2ObjectMap<Entity> getIterated(EntityTickList tickList) {
        tickList.iterated = guardMap(tickList.iterated);
        return tickList.iterated;
    }

    @ToClass(value = EntityTickList.class, target = "iterated", ty = Typer.Field)
    public static void setIterated(EntityTickList tickList, Int2ObjectMap<Entity> iterated) {
        tickList.iterated = guardMap(iterated);
    }

    private static <T extends Entity> Int2ObjectMap<T> guardMap(Int2ObjectMap<T> map) {
        if (map == null || map instanceof MyIObjectLinkedOpenHashMap<?>) {
            return map;
        }
        MyIObjectLinkedOpenHashMap<T> guardedMap = new MyIObjectLinkedOpenHashMap<>();
        guardedMap.putAll(map);
        return guardedMap;
    }
}
