package com.blackkatana.client;

import com.blackkatana.Config;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** กล้องคัตซีน: ใช้ entity ล่องหนฝั่ง client เป็นตำแหน่งกล้อง */
public final class Cutscene {
    private Cutscene() {}

    private static ArmorStand camera;
    private static int age;
    private static float baseYaw;
    private static CameraType previousType;
    private static boolean previousHideGui;

    public static boolean active() {
        return camera != null;
    }

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || active()) return;
        age = 0;
        baseYaw = mc.player.getYRot();
        previousType = mc.options.getCameraType();
        previousHideGui = mc.options.hideGui;
        camera = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        camera.setInvisible(true);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        update(0);
        mc.setCameraEntity(camera);
    }

    public static void stop() {
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        camera = null;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        mc.options.setCameraType(previousType);
        mc.options.hideGui = previousHideGui;
    }

    public static void tick() {
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive() || mc.level != camera.level()
                || ++age > Config.DRAW_TICKS + 40) stop();
        else mc.player.setDeltaMovement(Vec3.ZERO);
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * smooth(t);
    }

    /** เรียกทุกเฟรม */
    public static void update(float partial) {
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        float t = (age + partial) / Config.DRAW_TICKS; // 0..1
        // {มุมรอบตัว (0 = ด้านหน้า), ระยะ, ความสูง, ความสูงจุดมอง}
        float angle, dist, height, look = 1.1f;
        if (t < 0.18f) {                 // 1: โคลสอัปด้ามดาบ
            float k = t / 0.18f;
            angle = mix(70, 20, k);
            dist = mix(2.0f, 3.0f, k);
            height = mix(0.8f, 1.3f, k);
            look = 0.95f;
        } else if (t < 0.34f) {          // 2: มุมต่ำหมุนรอบ
            float k = (t - 0.18f) / 0.16f;
            angle = mix(-30, -150, k);
            dist = mix(3.5f, 7f, k);
            height = mix(0.4f, 1.8f, k);
        } else if (t < 0.55f) {          // 3: ซูมออกไกล โคจรรอบ
            float k = (t - 0.34f) / 0.21f;
            angle = mix(150, 300, k);
            dist = mix(12, 34, k);
            height = mix(6, 18, k);
        } else if (t < 0.75f) {          // 4: มองจากด้านบน เห็นคลื่น 360 องศา
            float k = (t - 0.55f) / 0.20f;
            angle = mix(0, 140, k);
            dist = mix(10, 18, k);
            height = mix(35, 55, k);
        } else if (t < 0.90f) {          // 5: มุมกว้างกวาดด้านข้าง
            float k = (t - 0.75f) / 0.15f;
            angle = mix(80, 220, k);
            dist = mix(50, 36, k);
            height = mix(12, 24, k);
        } else {                         // 6: พุ่งเข้าหน้าตอนชักดาบสุด
            float k = (t - 0.90f) / 0.08f;
            angle = mix(35, 0, k);
            dist = mix(14, 2.4f, k);
            height = mix(5, 1.5f, k);
            look = 1.35f;
        }
        Vec3 target = mc.player.position().add(0, look, 0);
        double rad = Math.toRadians(baseYaw + angle);
        Vec3 pos = mc.player.position().add(-Math.sin(rad) * dist, height, Math.cos(rad) * dist);
        if (dist < 8) { // ช็อตใกล้ กันกล้องจมในบล็อก
            HitResult hit = mc.level.clip(new ClipContext(target, pos, ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) pos = target.add(hit.getLocation().subtract(target).scale(0.85));
        }
        Vec3 d = target.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        double y = pos.y - camera.getEyeHeight();
        camera.setPos(pos.x, y, pos.z);
        camera.xo = camera.xOld = pos.x;
        camera.yo = camera.yOld = y;
        camera.zo = camera.zOld = pos.z;
        camera.setYRot(yaw);
        camera.setXRot(pitch);
        camera.yRotO = yaw;
        camera.xRotO = pitch;
        camera.yHeadRot = camera.yHeadRotO = yaw;
    }
}
