package net.seraphina.ninecun_lingtai.client.space;

import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.common.network.packet.SpaceRiftTransitPacket;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID, value = Dist.CLIENT)
public final class ClientRiftTransit {
    private static final LinkedHashMap<UUID, Preview> previews = new LinkedHashMap<>();
    private static long ticks;
    private static Preview arriving;

    private static final class Preview {
        final ResourceLocation dimension;
        final ArrayDeque<ClientboundLevelChunkWithLightPacket> chunks = new ArrayDeque<>();
        long expires;
        Vec3 velocity;

        Preview(ResourceLocation dimension) {
            this.dimension = dimension;
        }
    }

    public static void receive(SpaceRiftTransitPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        Preview preview = previews.computeIfAbsent(packet.gate(), key -> new Preview(packet.dimension()));
        if (previews.size() > 4) previews.remove(previews.keySet().iterator().next());
        if (!preview.dimension.equals(packet.dimension())) return;
        preview.expires = ticks + 220;
        switch (packet.stage()) {
            case CHUNK -> {
                if (preview.chunks.size() >= 9) return;
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(packet.data()));
                try {
                    preview.chunks.add(new ClientboundLevelChunkWithLightPacket(buf));
                } finally {
                    buf.release();
                }
            }
            case CROSSING -> {
                preview.velocity = mc.player.getDeltaMovement();
                ClientRiftTransitView.crossing(packet.gate());
            }
            case ARRIVED -> {
                previews.remove(packet.gate());
                if (preview.velocity == null || !mc.level.dimension().location().equals(preview.dimension)) return;
                mc.player.setDeltaMovement(preview.velocity);
                ChunkPos center = mc.player.chunkPosition();
                mc.level.getChunkSource().updateViewCenter(center.x, center.z);
                arriving = preview;
                applyNext(mc);
                ClientRiftTransitView.arrived(packet.gate());
            }
        }
    }

    private static void applyNext(Minecraft mc) {
        if (arriving == null) return;
        if (mc.level == null || mc.player == null || mc.getConnection() == null
                || !mc.level.dimension().location().equals(arriving.dimension) || arriving.chunks.isEmpty()) {
            arriving = null;
            return;
        }
        var chunk = arriving.chunks.remove();
        ChunkPos center = mc.player.chunkPosition();
        if (Math.abs(center.x - chunk.getX()) <= 2 && Math.abs(center.z - chunk.getZ()) <= 2
                && mc.level.getChunkSource().getChunk(chunk.getX(), chunk.getZ(), ChunkStatus.FULL, false) == null) {
            chunk.handle(mc.getConnection());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        previews.values().removeIf(preview -> preview.expires < ticks);
        applyNext(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        arriving = null;
        previews.clear();
        ClientRiftTransitView.clear();
    }
}
