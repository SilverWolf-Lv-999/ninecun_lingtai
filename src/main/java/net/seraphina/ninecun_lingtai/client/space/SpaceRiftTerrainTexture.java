package net.seraphina.ninecun_lingtai.client.space;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.seraphina.ninecun_lingtai.ModMain;
import net.seraphina.ninecun_lingtai.common.ability.SpaceRiftTerrain;
import net.seraphina.ninecun_lingtai.common.entity.ability.SpaceRiftEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ModMain.MOD_ID, value = Dist.CLIENT)
public final class SpaceRiftTerrainTexture {
    private static final Map<UUID, ResourceLocation> TEXTURES = new HashMap<>();

    public static ResourceLocation get(SpaceRiftEntity rift) {
        return get(rift.getUUID(), rift.terrain());
    }

    public static ResourceLocation get(UUID gate, SpaceRiftTerrain terrain) {
        return TEXTURES.computeIfAbsent(gate, id -> {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath(ModMain.MOD_ID, "rift_view/" + id);
            Minecraft.getInstance().getTextureManager().register(key, new DynamicTexture(image(terrain)));
            return key;
        });
    }

    static NativeImage image(SpaceRiftTerrain terrain) {
        int width = SpaceRiftTerrain.WIDTH;
        int rows = width * SpaceRiftTerrain.HEIGHT;
        NativeImage image = new NativeImage(width, rows + terrain.states().length, true);
        for (int i = 0; i < terrain.cells().length; i++) {
            image.setPixelRGBA(i % width, i / width, (terrain.cells()[i] & 255) | ((terrain.lighting()[i] & 255) << 8));
        }
        Minecraft mc = Minecraft.getInstance();
        RandomSource random = RandomSource.create(42);
        for (int i = 1; i < terrain.states().length; i++) {
            var state = Block.stateById(terrain.states()[i]);
            var model = mc.getBlockRenderer().getBlockModel(state);
            for (Direction face : Direction.values()) {
                TextureAtlasSprite sprite;
                boolean tinted;
                if (state.getBlock() instanceof LiquidBlock) {
                    var fluid = IClientFluidTypeExtensions.of(state.getFluidState());
                    sprite = mc.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(fluid.getStillTexture());
                    tinted = state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
                } else {
                    random.setSeed(42);
                    var quads = model.getQuads(state, face, random);
                    sprite = quads.isEmpty() ? model.getParticleIcon() : quads.get(0).getSprite();
                    tinted = !quads.isEmpty() && quads.get(0).isTinted();
                }
                int x = face.get3DDataValue() * 3;
                image.setPixelRGBA(x, rows + i, uv(sprite.getU0(), sprite.getV0()));
                image.setPixelRGBA(x + 1, rows + i, uv(sprite.getU1(), sprite.getV1()));
                int rgb = tinted ? terrain.tints()[i] : 0xffffff;
                image.setPixelRGBA(x + 2, rows + i, 0xff000000 | ((rgb & 255) << 16) | (rgb & 0xff00) | (rgb >>> 16));
            }
        }
        return image;
    }

    private static int uv(float u, float v) {
        return Math.round(u * 65535) | (Math.round(v * 65535) << 16);
    }

    public static void bindLightmap() {
        int previous = com.mojang.blaze3d.systems.RenderSystem.getShaderTexture(2);
        Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(4,com.mojang.blaze3d.systems.RenderSystem.getShaderTexture(2));
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(2,previous);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof SpaceRiftEntity rift) {
            release(rift.getUUID());
        }
    }

    public static void release(UUID id) {
        ResourceLocation key = TEXTURES.remove(id);
        if (key != null) Minecraft.getInstance().getTextureManager().release(key);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) clear();
    }

    public static void clear() {
        TEXTURES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        TEXTURES.clear();
    }
}
