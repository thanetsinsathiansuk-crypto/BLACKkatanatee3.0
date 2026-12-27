package com.blackkatana.client;

import com.blackkatana.item.KatanaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class KatanaClientExtensions implements IClientItemExtensions {
    private BlockEntityWithoutLevelRenderer renderer;

    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("BLACK_KATANA", false,
            (model, entity, arm) -> pose(model, entity, arm));

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new KatanaRenderer();
        return renderer;
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND ? POSE : null;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * Math.max(0, Math.min(1, t));
    }

    /** ท่าทางมุมมองบุคคลที่สาม */
    private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1 : -1;
        var main = right ? model.rightArm : model.leftArm;
        var off = right ? model.leftArm : model.rightArm;
        ItemStack stack = entity.getMainHandItem();

        if (KatanaItem.state(stack) == KatanaItem.DRAWING) {
            float p = KatanaRenderer.drawProgress(stack);
            float shake = (float) Math.sin(KatanaRenderer.time() * 2.5f) * 0.03f;
            main.xRot = lerp(-0.7f, -1.5f, p) + shake;
            main.yRot = side * lerp(-0.8f, 0.5f, p);
            off.xRot = -0.55f + shake;
            off.yRot = side * 0.25f;
            model.body.yRot = side * lerp(0.35f, -0.2f, p);
            return;
        }
        ClientFx.Anim anim = ClientFx.anim(entity.getId());
        if (anim == null) return;
        float t = anim.progress();
        float swing = 1 - (float) Math.pow(1 - Math.min(1, t * 1.8f), 3);
        if (anim.type == 2) {          // X: ฟันกากบาท สองจังหวะ
            float half = t < 0.5f ? t * 2 : (t - 0.5f) * 2;
            float dir = t < 0.5f ? 1 : -1;
            main.xRot = lerp(-2.7f, -0.3f, half * 1.6f);
            main.yRot = side * dir * lerp(-0.9f, 0.9f, half * 1.6f);
            off.xRot = -1.2f;
            off.yRot = side * 0.4f;
        } else {                       // ฟันแนวนอน
            main.xRot = -1.55f;
            main.yRot = side * lerp(1.3f, -1.4f, swing);
            off.xRot = -0.4f;
            off.zRot = -side * 0.5f;
            model.body.yRot = side * lerp(0.5f, -0.5f, swing);
        }
    }

    /** ท่าทางมุมมองบุคคลที่หนึ่ง */
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * 0.56, -0.52 - equip * 0.6, -0.72);
        if (KatanaItem.state(stack) == KatanaItem.DRAWING) {
            float p = KatanaRenderer.drawProgress(stack);
            pose.translate(-side * 0.45, 0.08, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(side * lerp(65, 25, p)));
            return true;
        }
        ClientFx.Anim anim = ClientFx.anim(player.getId());
        if (anim != null) {
            float t = anim.progress();
            float arc = (float) Math.sin(Math.PI * t);
            if (anim.type == 2) {
                float half = t < 0.5f ? t * 2 : (t - 0.5f) * 2;
                float dir = t < 0.5f ? 1 : -1;
                pose.translate(side * dir * lerp(0.3f, -0.9f, half), 0.25 - half * 0.5, -0.1);
                pose.mulPose(Axis.ZP.rotationDegrees(side * dir * lerp(-30, 90, half)));
                pose.mulPose(Axis.XP.rotationDegrees(-40 * arc));
            } else {
                pose.translate(side * lerp(0.35f, -1.3f, t * 1.8f), 0.2 * arc, -0.15 * arc);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 75 * arc));
                pose.mulPose(Axis.YP.rotationDegrees(side * lerp(-40, 60, t * 1.8f) * arc));
                pose.mulPose(Axis.XP.rotationDegrees(-55 * arc));
            }
        }
        return true;
    }
}
