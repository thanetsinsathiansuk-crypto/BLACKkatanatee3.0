package com.blackkatana.client;

import com.blackkatana.BlackKatana;
import com.blackkatana.geo.KatanaGeometry;
import com.blackkatana.item.KatanaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;

/** ปลอกดาบที่เอว */
public class SayaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SayaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(BlackKatana.KATANA.get()) || player.isInvisible()) return;
        int state = KatanaItem.state(stack);
        if (state == KatanaItem.SHEATHED) return;

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0.31, 0.64, -0.3);
        pose.mulPose(Axis.XP.rotationDegrees(68));
        pose.mulPose(Axis.YP.rotationDegrees(-90)); // คาตานะเหน็บเอวโดยหันคมขึ้น
        pose.translate(0, -0.24, 0); // ให้ปากปลอกดาบอยู่ที่จุดนี้
        McSink sink = new McSink(pose, buffers, light);
        float time = KatanaRenderer.time();
        KatanaGeometry.saya(sink, time);
        if (state == KatanaItem.DRAWING) {
            pose.translate(0, -KatanaRenderer.drawProgress(stack) * KatanaGeometry.DRAW_LENGTH, 0);
            KatanaGeometry.sword(sink, time);
        }
        sink.flush();
        pose.popPose();
    }
}
