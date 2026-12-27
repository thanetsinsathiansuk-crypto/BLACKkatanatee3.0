package com.blackkatana.client;

import com.blackkatana.BlackKatana;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = BlackKatana.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    public static final KeyMapping DRAW = key("draw", GLFW.GLFW_KEY_R);
    public static final KeyMapping SKILL_Z = key("skill_z", GLFW.GLFW_KEY_Z);
    public static final KeyMapping SKILL_X = key("skill_x", GLFW.GLFW_KEY_X);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.blackkatana." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
                code, "key.categories.blackkatana");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(DRAW);
        event.register(SKILL_Z);
        event.register(SKILL_X);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new SayaLayer(renderer));
        }
    }
}
