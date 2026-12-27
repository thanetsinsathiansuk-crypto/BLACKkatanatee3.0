package com.blackkatana.client;

import com.blackkatana.BlackKatana;
import com.blackkatana.geo.Sink;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.*;

/** แปลงรูปทรงจาก geo เป็น vertex ของ Minecraft */
public final class McSink implements Sink {
    private static final Map<String, RenderType> SOLID = new HashMap<>(), GLOW = new HashMap<>();
    private static final int FULL_BRIGHT = 0xF000F0;

    private record Vert(float x, float y, float z, float u, float v, float nx, float ny, float nz,
                        int argb, boolean glow) {}

    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light;
    private final Map<RenderType, List<Vert>> batches = new LinkedHashMap<>();

    public McSink(PoseStack pose, MultiBufferSource buffers, int light) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(BlackKatana.MODID, "textures/" + name + ".png");
    }

    @Override
    public void quad(String name, boolean glow, float[] a, float[] b, float[] c, float[] d, int argb) {
        RenderType type = glow
                ? GLOW.computeIfAbsent(name, n -> RenderType.entityTranslucentEmissive(texture(n)))
                : SOLID.computeIfAbsent(name, n -> RenderType.entityCutoutNoCull(texture(n)));
        float ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        float vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        Vector3f n = new Vector3f(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx);
        if (n.lengthSquared() < 1e-18f) n.set(0, 1, 0);
        pose.last().normal().transform(n.normalize());
        Matrix4f m = pose.last().pose();
        List<Vert> list = batches.computeIfAbsent(type, t -> new ArrayList<>());
        for (float[] p : new float[][]{a, b, c, d}) {
            Vector3f at = m.transformPosition(new Vector3f(p[0], p[1], p[2]));
            list.add(new Vert(at.x, at.y, at.z, p[3], p[4], n.x, n.y, n.z, argb, glow));
        }
    }

    /** เขียน vertex ทั้งหมดลง buffer ทีละ texture แล้วคืนรายชื่อ RenderType ที่ใช้ */
    public Set<RenderType> flush() {
        batches.forEach((type, list) -> {
            VertexConsumer out = buffers.getBuffer(type);
            for (Vert v : list) {
                int argb = v.argb();
                out.vertex(v.x(), v.y(), v.z())
                        .color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, argb >>> 24)
                        .uv(v.u(), v.v())
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(v.glow() ? FULL_BRIGHT : light)
                        .normal(v.nx(), v.ny(), v.nz())
                        .endVertex();
            }
        });
        Set<RenderType> used = new LinkedHashSet<>(batches.keySet());
        batches.clear();
        return used;
    }
}
