package com.blackkatana.client;

import com.blackkatana.Config;
import com.blackkatana.geo.FxGeometry;
import com.blackkatana.geo.KatanaGeometry;
import com.blackkatana.item.KatanaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class KatanaRenderer extends BlockEntityWithoutLevelRenderer {
    public KatanaRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static float time() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() % 100000) + mc.getFrameTime();
    }

    /** 0..1 ความคืบหน้าการชักดาบ (ช่วงแรกช้า แล้วเร่งตอนท้าย) */
    static float drawProgress(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (KatanaItem.state(stack) != KatanaItem.DRAWING || mc.level == null) return 0;
        float t = (mc.level.getGameTime() - KatanaItem.stateStart(stack) + mc.getFrameTime()) / Config.DRAW_TICKS;
        t = Math.max(0, Math.min(1, t));
        return t < 0.9f ? 0.55f * t / 0.9f : 0.55f + 0.45f * (t - 0.9f) / 0.1f;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        int state = KatanaItem.state(stack);
        boolean third = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        // มุมมองบุคคลที่สามตอนชักดาบ ให้ SayaLayer วาดแทน
        if (third && state == KatanaItem.DRAWING) return;

        pose.pushPose();
        if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED) {
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
            pose.scale(0.66f, 0.66f, 0.66f);
            pose.translate(0, -0.66, 0);
        } else {
            pose.translate(0.22, 0.22, 0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
            pose.mulPose(Axis.YP.rotationDegrees(180)); // หันคมดาบออกจากตัว
        }
        McSink sink = new McSink(pose, buffers, light);
        float time = time();
        KatanaGeometry.sword(sink, time);
        if (state == KatanaItem.DRAWN && context != ItemDisplayContext.GUI && context != ItemDisplayContext.FIXED)
            FxGeometry.bladeAura(sink, time);
        if (state != KatanaItem.DRAWN) {
            float slide = drawProgress(stack) * KatanaGeometry.DRAW_LENGTH;
            pose.translate(0, slide, 0);
            KatanaGeometry.saya(sink, time);
        }
        sink.flush();
        pose.popPose();
    }
}
