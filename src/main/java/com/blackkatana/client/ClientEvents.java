package com.blackkatana.client;

import com.blackkatana.BlackKatana;
import com.blackkatana.item.KatanaItem;
import com.blackkatana.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BlackKatana.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    private static boolean rWasDown, holdingDraw, attackHeld;

    private static boolean holdingKatana() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getMainHandItem().is(BlackKatana.KATANA.get());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyAttack.isDown()) attackHeld = false;
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.player == null || mc.level == null) {
            ClientFx.clear();
            Cutscene.stop();
            rWasDown = holdingDraw = false;
            return;
        }
        if (mc.isPaused()) return;
        ClientFx.tick();
        Cutscene.tick();

        boolean down = mc.screen == null && ClientSetup.DRAW.isDown();
        if (down && !rWasDown && holdingKatana()) {
            ItemStack stack = mc.player.getMainHandItem();
            int state = KatanaItem.state(stack);
            if (state == KatanaItem.SHEATHED) {
                Net.toServer(Net.Action.DRAW_START);
                holdingDraw = true;
            } else if (state == KatanaItem.DRAWN) {
                Net.toServer(Net.Action.SHEATHE);
            }
        } else if (!down && holdingDraw) {
            Net.toServer(Net.Action.DRAW_CANCEL); // เซิร์ฟเวอร์จะเมินถ้าชักเสร็จแล้ว
            holdingDraw = false;
        }
        rWasDown = down;

        while (ClientSetup.SKILL_Z.consumeClick()) if (holdingKatana()) Net.toServer(Net.Action.SKILL_Z);
        while (ClientSetup.SKILL_X.consumeClick()) if (holdingKatana()) Net.toServer(Net.Action.SKILL_X);
    }

    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || !holdingKatana()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        // กดค้างใส่บล็อกจะยิง event ซ้ำทุก tick: ปล่อยคลื่นครั้งเดียวต่อการคลิก
        if (!attackHeld) {
            attackHeld = true;
            Net.toServer(Net.Action.SLASH);
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) Cutscene.update(event.renderTickTime);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            ClientFx.render(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float shake = ClientFx.shake(event.getCamera().getPosition());
        if (Cutscene.active()) shake += 0.25f;
        if (shake <= 0) return;
        float time = KatanaRenderer.time();
        event.setYaw(event.getYaw() + (float) Math.sin(time * 2.9f) * shake * 0.6f);
        event.setPitch(event.getPitch() + (float) Math.sin(time * 3.7f) * shake * 0.6f);
        event.setRoll(event.getRoll() + (float) Math.sin(time * 2.1f) * shake);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (Cutscene.active()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Cutscene.stop();
        ClientFx.clear();
    }
}
