package com.blackkatana.server;

import com.blackkatana.Config;
import com.blackkatana.geo.FxGeometry;
import com.blackkatana.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** คลื่นดาบฝั่งเซิร์ฟเวอร์ (ไม่ใช่ Entity จึงไม่ติดระยะ tracking) */
final class Wave {
    private static int nextId = 1;

    final int id = nextId++;
    final ServerLevel level;
    final ServerPlayer owner;
    private final Vec3 origin, dir, right, up;
    private final float width, speed, range, damage, roll;
    private final boolean explosive;
    private final Set<UUID> hit;
    private float travelled;
    /** 0=ฟันปกติ 1=Z 2=X 3=ชักดาบ */
    int style;
    int delay;

    Wave(ServerPlayer owner, Vec3 origin, Vec3 dir, float width, float speed, float range,
         float damage, boolean explosive, Set<UUID> hit, float roll) {
        this.level = owner.serverLevel();
        this.owner = owner;
        this.origin = origin;
        this.dir = dir.normalize();
        // ใช้ค่า float ชุดเดียวกับที่ส่งให้ client เพื่อให้มุมเอียงตรงกันทั้งสองฝั่ง
        double yaw = Math.atan2((float) this.dir.x, (float) this.dir.z);
        Vec3 flat = new Vec3(Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 top = this.dir.cross(flat).normalize();
        this.right = flat.scale(Math.cos(roll)).add(top.scale(Math.sin(roll)));
        this.up = this.dir.cross(this.right).normalize();
        this.roll = roll;
        this.width = width;
        this.speed = speed;
        this.range = range;
        this.damage = damage;
        this.explosive = explosive;
        this.hit = hit;
    }

    private void announce() {
        Net.toDimension(level, new Net.WaveMsg(id, origin.x, origin.y, origin.z,
                (float) dir.x, (float) dir.y, (float) dir.z, width, speed, range, roll, style));
    }

    /** คืนค่า true เมื่อคลื่นจบแล้ว */
    boolean tick() {
        if (delay >= 0) {
            if (delay-- > 0) return false;
            announce();
        }
        float next = Math.min(range, travelled + speed);
        float depth = FxGeometry.waveDepth(width);
        if (explosive && collide(travelled, next, depth)) return true;
        if (damageSwept(travelled, next, depth)) return true;
        if (!explosive) BlockDestroyer.sheet(level, origin, dir, right, up, width, depth, thickness(), travelled, next);
        travelled = next;
        if (travelled >= range) {
            if (explosive) explode(origin.add(dir.scale(range)));
            return true;
        }
        return false;
    }

    private float thickness() {
        return style == 1 ? Config.Z_THICKNESS : 1;
    }

    /** คลื่นระเบิด (X) ตรวจว่าชนบล็อกหรือยัง */
    private boolean collide(float from, float to, float depth) {
        Set<BlockPos> seen = new HashSet<>();
        for (float d = Math.max(3, from); d <= to; d += 0.5f) {
            for (float s = -width / 2; s <= width / 2; s += 0.5f) {
                float t = s / (width / 2);
                float back = d - depth * t * t;
                if (back < 0) continue;
                Vec3 p = origin.add(dir.scale(back)).add(right.scale(s));
                BlockPos pos = BlockPos.containing(p);
                if (seen.add(pos) && level.hasChunkAt(pos)
                        && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                    explode(p);
                    return true;
                }
            }
        }
        return false;
    }

    /** ดาเมจสิ่งมีชีวิตในช่วงที่คลื่นกวาดผ่าน คืน true ถ้าคลื่นระเบิดแล้ว */
    private boolean damageSwept(float from, float to, float depth) {
        float half = width / 2;
        AABB box = null;
        for (float d : new float[]{Math.max(0, from - depth), to}) {
            Vec3 c = origin.add(dir.scale(d));
            AABB part = new AABB(c.add(right.scale(-half)), c.add(right.scale(half)));
            box = box == null ? part : box.minmax(part);
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box.inflate(1.5),
                e -> e != owner && e.isAlive() && !hit.contains(e.getUUID()))) {
            Vec3 center = target.position().add(0, target.getBbHeight() / 2, 0);
            Vec3 rel = center.subtract(origin);
            double reach = Math.max(target.getBbWidth(), target.getBbHeight()) / 2 + 0.6;
            double side = rel.dot(right), forward = rel.dot(dir), height = rel.dot(up);
            if (Math.abs(side) > half + reach || Math.abs(height) > reach + thickness() / 2) continue;
            double t = Math.min(1, Math.abs(side) / half);
            double front = forward + depth * t * t;
            if (front < from - reach || front > to + reach) continue;
            if (explosive) {
                explode(center);
                return true;
            }
            hit.add(target.getUUID());
            hurt(target, damage);
        }
        return false;
    }

    private void hurt(LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().playerAttack(owner), amount);
    }

    private void explode(Vec3 at) {
        float radius = Config.X_BLAST_RADIUS;
        Net.toDimension(level, new Net.ExplodeMsg(id, at.x, at.y, at.z, radius));
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(BlockPos.containing(at)).inflate(radius),
                e -> e != owner && e.isAlive() && e.position().distanceTo(at) <= radius)) {
            hurt(target, damage);
        }
        BlockDestroyer.crater(level, BlockPos.containing(at), (int) radius);
        SkillManager.protectFromFall(owner);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 12, 0.5f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 12, 0.6f);
        // ให้เจ้าของได้ยินแม้อยู่ไกล
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.5f, 0.6f);
    }
}
