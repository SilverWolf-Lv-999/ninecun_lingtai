package net.seraphina.ninecun_lingtai.utility.jvm.map;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;

import java.util.function.BiConsumer;

public class MyIObjectLinkedOpenHashMap<V extends Entity> extends Int2ObjectLinkedOpenHashMap<V> {
    @Override
    public V remove(int key) {
        V value = super.get(key);
        if (isProtected(value)) {
            return null;
        }
        return super.remove(key);
    }

    @Override
    public void forEach(BiConsumer<? super Integer, ? super V> consumer) {
        super.forEach(consumer);
    }

    @Override
    public boolean remove(Object key, Object value) {
        if (value instanceof Entity entity && isProtected(entity)) {
            return false;
        }
        return super.remove(key, value);
    }

    @Override
    public void clear() {
        super.clear();
    }

    private static boolean isProtected(Entity entity) {
        return entity instanceof LivingEntity livingEntity
                && CultivationDefenseUtility.hasActiveDefense(livingEntity);
    }
}
