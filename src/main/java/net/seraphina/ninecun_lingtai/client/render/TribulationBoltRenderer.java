package net.seraphina.ninecun_lingtai.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.seraphina.ninecun_lingtai.common.entity.tribulation.ThunderTribulationEntity;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.WeakHashMap;

public final class TribulationBoltRenderer extends EntityRenderer<ThunderTribulationEntity> {
    private record Channel(Vec3[] points, float width, boolean branch) {}
    private final WeakHashMap<ThunderTribulationEntity, List<Channel>> channels = new WeakHashMap<>();

    public TribulationBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static Vec3 source(ThunderTribulationEntity bolt) {
        long bits = bolt.getUUID().getLeastSignificantBits();
        double angle = (bits & 65535L) * (Math.PI * 2 / 65536.0);
        double reach = 9 + ((bits >>> 16) & 7);
        double cloudHeight = Minecraft.getInstance().level == null
                ? 192.33D
                : Minecraft.getInstance().level.effects().getCloudHeight();
        if (!Double.isFinite(cloudHeight)) {
            cloudHeight = bolt.getY() + 31.0D;
        }
        return new Vec3(
                Math.cos(angle) * reach,
                Math.max(31.0D, cloudHeight + 0.33D - bolt.getY()),
                Math.sin(angle) * reach
        );
    }

    @Override
    public boolean shouldRender(ThunderTribulationEntity bolt, Frustum frustum, double x, double y, double z) {
        return bolt.shouldRender(x, y, z) && frustum.isVisible(new AABB(bolt.position().add(-27, -1, -27),
                bolt.position().add(27, source(bolt).y + 2.0D, 27)));
    }

    @Override
    public void render(ThunderTribulationEntity bolt, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = bolt.dischargeAge(partial);
        if (age < 0 || age > 14) return;
        float energy = (float)(Math.exp(-age*0.36) + 0.90*Math.exp(-Math.abs(age-4.0)*1.35)
                + 0.28*Math.exp(-Math.abs(age-7.5)*1.5));
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(bolt.position());
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        for (Channel channel : channels.computeIfAbsent(bolt, TribulationBoltRenderer::buildChannels)) {
            float power = channel.branch ? energy * Mth.clamp(1.25F-age*0.13F, 0, 1) : energy;
            if (power < 0.018F) continue;
            ribbon(buffer, pose.last().pose(), channel, eye, power, bolt.getIntensity());
        }
    }

    private static List<Channel> buildChannels(ThunderTribulationEntity bolt) {
        Random random = new Random(bolt.getUUID().getMostSignificantBits() ^ bolt.getUUID().getLeastSignificantBits());
        List<Channel> paths = new ArrayList<>();
        Vec3[] trunk = subdivide(source(bolt), Vec3.ZERO, 32, random, 0.17);
        paths.add(new Channel(trunk, 0.084F, false));
        for (int i=0; i<7; i++) {
            int split = 2+i*3+random.nextInt(3);
            Vec3 root = trunk[split];
            double angle = random.nextDouble()*Math.PI*2;
            double span = 2.4 + random.nextDouble()*Math.min(10, root.y*0.65);
            Vec3 tip = root.add(Math.cos(angle)*span, -Math.min(root.y-0.4, span*(0.4+random.nextDouble())),
                    Math.sin(angle)*span);
            Vec3[] fork = subdivide(root, tip, 16, random, 0.24);
            paths.add(new Channel(fork, 0.047F, true));
            if (i%2 == 0) {
                Vec3 twig = fork[6];
                paths.add(new Channel(subdivide(twig, twig.add(Math.cos(angle+1.2)*span*0.55,
                        -Math.min(twig.y-0.25, span*0.32), Math.sin(angle+1.2)*span*0.55), 8, random, 0.25),
                        0.027F, true));
            }
        }
        return paths;
    }

    private static Vec3[] subdivide(Vec3 start, Vec3 end, int segments, Random random, double roughness) {
        Vec3[] points = new Vec3[segments+1];
        points[0] = start;
        points[segments] = end;
        for (int span=segments; span>=2; span/=2) {
            for (int i=0; i<segments; i+=span) {
                Vec3 a=points[i], b=points[i+span];
                double scale = a.distanceTo(b)*roughness;
                points[i+span/2] = a.lerp(b, 0.42+random.nextDouble()*0.16)
                        .add((random.nextDouble()*2-1)*scale, (random.nextDouble()-0.5)*scale*0.35,
                                (random.nextDouble()*2-1)*scale);
            }
        }
        return points;
    }

    private static void ribbon(VertexConsumer out, Matrix4f matrix, Channel channel, Vec3 eye,
                               float energy, float intensity) {
        Vec3[] points = channel.points;
        Vec3 previousNormal = null;
        float alpha = Math.min(1, energy);
        for (int i=0; i<points.length; i++) {
            Vec3 p = points[i];
            Vec3 tangent = points[Math.min(i+1,points.length-1)].subtract(points[Math.max(0,i-1)]);
            Vec3 normal = tangent.cross(eye.subtract(p)).normalize();
            float width = channel.width * Mth.clamp(intensity, 1, 2.4F) * (0.70F+0.30F*alpha);
            if (channel.branch) width *= 1.0F-0.94F*i/(points.length-1);
            normal = normal.scale(width);
            if (previousNormal != null) {
                if (normal.dot(previousNormal) < 0) normal = normal.scale(-1);
                Vec3 a = points[i-1];
                for (int side=-1; side<=1; side+=2) {
                    strip(out,matrix,a,p,previousNormal,normal,side,side*6, 0.22F,0.48F,1,alpha*0.55F,0);
                    strip(out,matrix,a,p,previousNormal,normal,0,side, 0.86F,0.96F,1,alpha,alpha*0.76F);
                }
            }
            previousNormal = normal;
        }
    }

    private static void strip(VertexConsumer out, Matrix4f mat, Vec3 a, Vec3 b, Vec3 na, Vec3 nb,
                              float inner, float outer, float r, float g, float blue, float ai, float ao) {
        // Both halves face the camera, including when the lightning batch enables culling.
        float left = Math.min(inner, outer);
        float right = Math.max(inner, outer);
        float leftAlpha = left == inner ? ai : ao;
        float rightAlpha = right == outer ? ao : ai;
        vertex(out, mat, a, na, left, r, g, blue, leftAlpha);
        vertex(out, mat, a, na, right, r, g, blue, rightAlpha);
        vertex(out, mat, b, nb, right, r, g, blue, rightAlpha);
        vertex(out, mat, b, nb, left, r, g, blue, leftAlpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f mat, Vec3 p, Vec3 n, float width,
                               float r,float g,float b,float alpha) {
        out.vertex(mat,(float)(p.x+n.x*width),(float)(p.y+n.y*width),(float)(p.z+n.z*width))
                .color(r,g,b,alpha).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ThunderTribulationEntity bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
