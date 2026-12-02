package net.seraphina.ninecun_lingtai.common.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

public record SpaceRiftTerrain(byte[] cells, byte[] lighting, int[] states, int[] tints, int sky, float ambient, float daylight, Vec3 origin) {
    public static final int WIDTH = 32;
    public static final int HEIGHT = 24;
    private static final int SIZE = WIDTH * WIDTH * HEIGHT;

    public void write(FriendlyByteBuf buffer) {
        buffer.writeByteArray(cells);
        buffer.writeByteArray(lighting);
        buffer.writeVarIntArray(states);
        buffer.writeVarIntArray(tints);
        buffer.writeInt(sky);
        buffer.writeFloat(ambient);
        buffer.writeFloat(daylight);
        buffer.writeDouble(origin.x);
        buffer.writeDouble(origin.y);
        buffer.writeDouble(origin.z);
    }

    public static SpaceRiftTerrain read(FriendlyByteBuf buffer) {
        byte[] cells = buffer.readByteArray(SIZE);
        if (cells.length != SIZE) throw new IllegalArgumentException("Incomplete rift terrain");
        byte[] lighting = buffer.readByteArray(SIZE);
        if (lighting.length != SIZE) throw new IllegalArgumentException("Incomplete rift lighting");
        int[] states = buffer.readVarIntArray(256);
        int[] tints = buffer.readVarIntArray(256);
        if (states.length == 0 || states.length != tints.length) throw new IllegalArgumentException("Invalid rift palette");
        return new SpaceRiftTerrain(cells, lighting, states, tints, buffer.readInt(), buffer.readFloat(), buffer.readFloat(),
                new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
    }

    public static final class Capture {
        private final byte[] cells = new byte[SIZE];
        private final byte[] lighting = new byte[SIZE];
        private final Map<BlockState, Integer> palette = new HashMap<>();
        private final int[] states = new int[256];
        private final int[] tints = new int[256];
        private int paletteSize = 1;
        private final ServerLevel level;
        private final BlockPos min;
        private final Vec3 destination;
        private int slice;

        public Capture(ServerLevel level, Vec3 destination) {
            this.level = level;
            this.destination = destination;
            this.min = BlockPos.containing(destination).offset(-WIDTH / 2, -8, -WIDTH / 2);
        }

        public boolean sample() {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int end = Math.min(slice + 2, WIDTH);
            for (; slice < end; slice++) {
                int z = min.getZ() + slice;
                for (int x = 0; x < WIDTH; x++) {
                    int worldX = min.getX() + x;
                    LevelChunk chunk = level.getChunkSource().getChunkNow(worldX >> 4, z >> 4);
                    if (chunk == null) return false;
                    for (int y = 0; y < HEIGHT; y++) {
                        pos.set(worldX, min.getY() + y, z);
                        int index = x + WIDTH * (y + HEIGHT * slice);
                        lighting[index] = (byte)(level.getBrightness(LightLayer.BLOCK,pos)
                                | level.getBrightness(LightLayer.SKY,pos) << 4);
                        var state = chunk.getBlockState(pos);
                        if (state.isAir()) continue;
                        Integer material = palette.get(state);
                        if (material == null) {
                            if (paletteSize == states.length) {
                                material = 1;
                            } else {
                                material = paletteSize++;
                                states[material] = Block.getId(state);
                                var biome = level.getBiome(pos).value();
                                tints[material] = state.getFluidState().is(FluidTags.WATER) ? biome.getWaterColor()
                                        : state.getBlock() instanceof LeavesBlock ? biome.getFoliageColor()
                                        : biome.getGrassColor(worldX, z);
                            }
                            palette.put(state, material);
                        }
                        cells[index] = material.byteValue();
                    }
                }
            }
            return slice == WIDTH;
        }

        public SpaceRiftTerrain finish() {
            if (slice != WIDTH) throw new IllegalStateException("Incomplete rift terrain");
            BlockPos pos = BlockPos.containing(destination);
            int sky = level.dimensionType().hasSkyLight() ? level.getBiome(pos).value().getSkyColor()
                    : level.getBiome(pos).value().getFogColor();
            float light = level.dimensionType().hasSkyLight() ? 1.0F - level.getSkyDarken() / 14.0F : 0.65F;
            int lit = ((int)((sky >> 16 & 255) * light) << 16) | ((int)((sky >> 8 & 255) * light) << 8)
                    | (int)((sky & 255) * light);
            return new SpaceRiftTerrain(cells, lighting, Arrays.copyOf(states, paletteSize), Arrays.copyOf(tints, paletteSize),
                    lit, level.dimensionType().ambientLight(), (15 - level.getSkyDarken()) / 15.0F,
                    destination.subtract(Vec3.atLowerCornerOf(min)));
        }
    }
}
