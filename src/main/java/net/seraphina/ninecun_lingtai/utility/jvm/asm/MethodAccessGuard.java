package net.seraphina.ninecun_lingtai.utility.jvm.asm;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTickList;
import net.seraphina.ninecun_lingtai.utility.jvm.ann.ToClass;
import net.seraphina.ninecun_lingtai.utility.jvm.ann.Typer;

@SuppressWarnings("all")
public final class MethodAccessGuard {
    @ToClass(value = EntityTickList.class, ty = Typer.Method)
    public static void ensureActiveIsNotIterated(EntityTickList tickList) {
        if (tickList.iterated == tickList.active) {
            tickList.passive.clear();
            ObjectIterator var1 = Int2ObjectMaps.fastIterable(tickList.active).iterator();

            while(var1.hasNext()) {
                Int2ObjectMap.Entry<Entity> $$0 = (Int2ObjectMap.Entry)var1.next();
                tickList.passive.put($$0.getIntKey(), (Entity)$$0.getValue());
            }

            Int2ObjectMap<Entity> $$1 = tickList.active;
            tickList.active = tickList.passive;
            tickList.passive = $$1;
        }
    }
}
