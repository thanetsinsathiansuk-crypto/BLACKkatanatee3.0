package com.blackkatana.server;

import com.blackkatana.BlackKatana;
import com.blackkatana.Config;
import com.blackkatana.item.KatanaItem;
import com.blackkatana.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public final class SkillManager {
    private SkillManager() {}

    private static final class Draw {
        int ticks;
        final int slot;
        final ServerLevel level;
        Draw(ServerPlayer p) {
            slot = p.getInventory().selected;
            level = p.serverLevel();
        }
    }

    private static final Map<UUID, Draw> DRAWS = new HashMap<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final Map<UUID, Long> Z_READY = new HashMap<>(), X_READY = new HashMap<>(),
            LAST_SLASH = new HashMap<>(), NO_FALL = new HashMap<>();
    private static final Random RANDOM = new Random();

    public static boolean isDrawing(ServerPlayer p) {
        return DRAWS.containsKey(p.getUUID());
    }

    static void protectFromFall(ServerPlayer p) {
        NO_FALL.put(p.getUUID(), p.serverLevel().getGameTime() + 600);
    }

    public static void handle(ServerPlayer player, Net.Action action) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(BlackKatana.KATANA.get()) || player.isSpectator()) return;
        long now = player.serverLevel().getGameTime();
        int state = KatanaItem.state(stack);

        switch (action) {
            case DRAW_START -> {
                if (state != KatanaItem.SHEATHED || isDrawing(player)) return;
                DRAWS.put(player.getUUID(), new Draw(player));
                player.setNoGravity(true); // ลอยนิ่ง แม้พื้นใต้เท้าถูกฟันหาย
                KatanaItem.setState(stack, KatanaItem.DRAWING, now);
                anim(player, 3);
                sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.6f);
            }
            case DRAW_CANCEL -> {
                if (!isDrawing(player)) return;
                DRAWS.remove(player.getUUID());
                release(player);
                KatanaItem.setState(stack, KatanaItem.SHEATHED, now);
                anim(player, 4);
            }
            case SHEATHE -> {
                if (state != KatanaItem.DRAWN) return;
                KatanaItem.setState(stack, KatanaItem.SHEATHED, now);
                sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.5f, 0.7f);
            }
            case SLASH, SKILL_Z, SKILL_X -> {
                if (state != KatanaItem.DRAWN) {
                    player.displayClientMessage(Component.translatable("message.blackkatana.sheathed"), true);
                    return;
                }
                if (action == Net.Action.SLASH) slash(player, now);
                else if (action == Net.Action.SKILL_Z) skillZ(player, now);
                else skillX(player, now);
            }
        }
    }

    private static Vec3 chest(ServerPlayer p) {
        return new Vec3(p.getX(), p.getEyeY() - 0.45, p.getZ());
    }

    private static void slash(ServerPlayer p, long now) {
        if (LAST_SLASH.getOrDefault(p.getUUID(), -1L) == now) return;
        LAST_SLASH.put(p.getUUID(), now);
        WAVES.add(new Wave(p, chest(p), p.getLookAngle(), Config.SLASH_WIDTH, Config.SLASH_SPEED,
                Config.SLASH_RANGE, Config.SLASH_DAMAGE, false, new HashSet<>(), 0));
        anim(p, 0);
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f);
        sound(p, SoundEvents.TRIDENT_THROW, 1.5f, 0.6f);
    }

    private static void skillZ(ServerPlayer p, long now) {
        if (now < Z_READY.getOrDefault(p.getUUID(), 0L)) return;
        Z_READY.put(p.getUUID(), now + Config.Z_COOLDOWN);
        Set<UUID> hit = new HashSet<>(); // ดาเมจ 100 ครั้งเดียวต่อเป้าต่อการกดหนึ่งครั้ง
        Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + 90);
        for (int i = 0; i < Config.Z_WAVES; i++) {
            float f = i / (Config.Z_WAVES - 1f) - 0.5f; // -0.5 .. 0.5 ซ้ายไปขวา
            float yaw = p.getYRot() + f * Config.Z_SPREAD + (RANDOM.nextFloat() - 0.5f) * 4;
            float pitch = p.getXRot() + (RANDOM.nextFloat() - 0.5f) * 30;
            Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
            float roll = switch (i % 3) {
                case 0 -> 0;
                case 1 -> (float) Math.PI / 2;
                default -> RANDOM.nextFloat() * (float) Math.PI;
            };
            // จุดปล่อยเรียงเป็นแนวกว้าง ไม่ออกจากจุดเดียว
            Vec3 from = chest(p).add(side.scale(f * 40)).add(dir.scale(5));
            Wave wave = new Wave(p, from, dir, Config.Z_WIDTH, Config.Z_SPEED, Config.Z_RANGE,
                    Config.Z_DAMAGE, false, hit, roll);
            wave.style = 1;
            wave.delay = i % 2;
            WAVES.add(wave);
        }
        protectFromFall(p);
        anim(p, 1);
        // Sonic boom
        sound(p, SoundEvents.WARDEN_SONIC_BOOM, 16, 0.7f);
        sound(p, SoundEvents.GENERIC_EXPLODE, 16, 1.6f);
        sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 16, 1.5f);
        sound(p, SoundEvents.TRIDENT_THUNDER, 3, 1.4f);
    }

    private static void skillX(ServerPlayer p, long now) {
        if (now < X_READY.getOrDefault(p.getUUID(), 0L)) return;
        X_READY.put(p.getUUID(), now + Config.X_COOLDOWN);
        // มุมแบบไม้โปรแทรกเตอร์: 90 องศา = ตรงหน้า สุ่มช่วง 40-140
        float a = 40 + RANDOM.nextFloat() * 40;
        float b = 90 + RANDOM.nextFloat() * 50;
        for (float angle : new float[]{a, b}) {
            Vec3 dir = Vec3.directionFromRotation(p.getXRot(), p.getYRot() + (angle - 90));
            Wave wave = new Wave(p, chest(p), dir, Config.X_WIDTH, Config.X_SPEED, Config.X_RANGE,
                    Config.X_DAMAGE, true, new HashSet<>(), 0);
            wave.style = 2;
            WAVES.add(wave);
        }
        anim(p, 2);
        sound(p, SoundEvents.WARDEN_SONIC_BOOM, 3, 0.8f);
    }

    /** กระจายทิศให้ทั่วทรงกลม รวมตรงบนหัวและใต้เท้า แต่ละชุดกระจายไม่กระจุก */
    private static Vec3 sphereDirection(int index, int total) {
        int k = Math.floorMod(index * 37, total);
        double y = 1 - 2.0 * k / (total - 1);
        double r = Math.sqrt(Math.max(0, 1 - y * y));
        double a = k * 2.399963; // มุมทองคำ
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static void anim(ServerPlayer p, int type) {
        Net.toDimension(p.serverLevel(), new Net.AnimMsg(p.getId(), type));
    }

    private static void sound(ServerPlayer p, SoundEvent sound, float volume, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void release(ServerPlayer p) {
        p.setNoGravity(false);
        protectFromFall(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DRAWS.remove(p.getUUID()) != null) p.setNoGravity(false);
    }

    private static void tickDraws(net.minecraft.server.MinecraftServer server) {
        Iterator<Map.Entry<UUID, Draw>> it = DRAWS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Draw> e = it.next();
            Draw draw = e.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            ItemStack stack = p.getInventory().getItem(draw.slot);
            if (!p.isAlive() || p.getInventory().selected != draw.slot || p.serverLevel() != draw.level
                    || !stack.is(BlackKatana.KATANA.get())) {
                if (stack.is(BlackKatana.KATANA.get()))
                    KatanaItem.setState(stack, KatanaItem.SHEATHED, p.serverLevel().getGameTime());
                anim(p, 4);
                release(p);
                it.remove();
                continue;
            }
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            int t = ++draw.ticks;
            // 5 คลื่นต่อ 0.5 วินาที = ปล่อยทีละคลื่นทุก 2 tick วนรอบ 360 องศา
            int step = Config.DRAW_WAVE_INTERVAL / Config.DRAW_WAVES_PER_BURST;
            if (t % step == 0) {
                Vec3 dir = sphereDirection(t / step - 1, Config.DRAW_TICKS / step);
                Vec3 from = p.position().add(0, 1, 0).add(dir.scale(3));
                Wave wave = new Wave(p, from, dir, Config.DRAW_WIDTH, Config.DRAW_SPEED, Config.DRAW_RANGE,
                        Config.DRAW_DAMAGE, false, new HashSet<>(), RANDOM.nextFloat() * (float) Math.PI);
                wave.style = 3;
                WAVES.add(wave);
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f + RANDOM.nextFloat() * 0.6f);
            }
            if (t % 40 == 0) sound(p, SoundEvents.TRIDENT_THUNDER, 3, 0.5f + t / 200f);
            if (t >= Config.DRAW_TICKS) {
                KatanaItem.setState(stack, KatanaItem.DRAWN, p.serverLevel().getGameTime());
                anim(p, 4);
                anim(p, 5);
                sound(p, SoundEvents.WARDEN_SONIC_BOOM, 16, 0.5f);
                sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 1.2f);
                sound(p, SoundEvents.ANVIL_LAND, 1, 1.8f);
                release(p);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickDraws(event.getServer());
        WAVES.removeIf(w -> w.owner.hasDisconnected() || w.tick());
        BlockDestroyer.tick();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        DRAWS.clear();
        WAVES.clear();
        Z_READY.clear();
        X_READY.clear();
        LAST_SLASH.clear();
        NO_FALL.clear();
        BlockDestroyer.clear();
    }

    /** ระหว่างคัตซีนผู้เล่นอมตะ */
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isDrawing(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p
                && NO_FALL.getOrDefault(p.getUUID(), 0L) > p.serverLevel().getGameTime()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onMelee(AttackEntityEvent event) {
        if (event.getEntity().getMainHandItem().is(BlackKatana.KATANA.get())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().getMainHandItem().is(BlackKatana.KATANA.get())) event.setCanceled(true);
    }
}
