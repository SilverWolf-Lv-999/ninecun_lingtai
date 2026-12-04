package net.seraphina.ninecun_lingtai.utility.jvm.asm;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTickList;
import net.seraphina.ninecun_lingtai.utility.CultivationDefenseUtility;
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

    @ToClass(value = ChunkMap.class, ty = Typer.Method)
    public static void removeEntity(ChunkMap object, Entity pEntity) {
        if (pEntity instanceof LivingEntity living
                && CultivationDefenseUtility.hasActiveDefense(living)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) return;

        if (pEntity instanceof ServerPlayer serverplayer) {
            object.updatePlayerStatus(serverplayer, false);
            ObjectIterator var3 = object.entityMap.values().iterator();

            while(var3.hasNext()) {
                ChunkMap.TrackedEntity chunkmap$trackedentity = (ChunkMap.TrackedEntity)var3.next();
                chunkmap$trackedentity.removePlayer(serverplayer);
            }
        }

        ChunkMap.TrackedEntity chunkmap$trackedentity1 = (ChunkMap.TrackedEntity)object.entityMap.remove(pEntity.getId());
        if (chunkmap$trackedentity1 != null) {
            chunkmap$trackedentity1.broadcastRemoved();
        }
    }

    @ToClass(value = ServerChunkCache.class, ty = Typer.Method)
    public static void removeEntity(ServerChunkCache object, Entity pEntity) {
        if (pEntity instanceof LivingEntity living
                && CultivationDefenseUtility.hasActiveDefense(living)
                && pEntity.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION) return;
        object.chunkMap.removeEntity(pEntity);
    }
}
