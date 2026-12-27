package com.blackkatana.server;

import com.blackkatana.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** ทำลายบล็อกแบบแบ่งงานหลาย tick เพื่อไม่ให้เซิร์ฟเวอร์ค้าง */
public final class BlockDestroyer {
    private BlockDestroyer() {}

    private static final Deque<Sheet> SHEETS = new ArrayDeque<>();
    private static final List<Crater> CRATERS = new ArrayList<>();
    private static final Map<Integer, int[][]> COLUMNS = new HashMap<>();

    public static void sheet(ServerLevel level, Vec3 origin, Vec3 dir, Vec3 right, Vec3 up,
                             float width, float depth, float thickness, float from, float to) {
        SHEETS.add(new Sheet(level, origin, dir, right, up, width, depth, thickness, from, to));
    }

    public static void crater(ServerLevel level, BlockPos center, int radius) {
        CRATERS.add(new Crater(level, center, radius));
    }

    public static void clear() {
        SHEETS.clear();
        CRATERS.clear();
    }

    private static void destroy(ServerLevel level, BlockPos pos) {
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        if (!Config.BREAK_UNBREAKABLE && state.getDestroySpeed(level, pos) < 0) return;
        // 2 = ส่งให้ client, 16 = ไม่อัปเดตรูปทรงข้างเคียง, 32 = ไม่ดรอปไอเทม
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
    }

    public static void tick() {
        long end = System.nanoTime() + Config.DESTROY_BUDGET_MS * 1_000_000L;
        // เหลือเวลาหนึ่งในสามให้หลุมระเบิด เพื่อไม่ให้ต้องรอคลื่นจนหมด
        long sheetEnd = CRATERS.isEmpty() ? end : end - Config.DESTROY_BUDGET_MS * 333_333L;
        while (!SHEETS.isEmpty() && SHEETS.peek().work(sheetEnd)) SHEETS.poll();
        Iterator<Crater> it = CRATERS.iterator();
        while (it.hasNext()) {
            if (it.next().work(end)) it.remove();
            if (System.nanoTime() > end) return;
        }
    }

    /** เสาบล็อกทั้งหมดในวงกลม เรียงจากใกล้ไปไกล หลุมจึงขยายออกจากจุดระเบิด */
    private static int[][] columns(int r) {
        return COLUMNS.computeIfAbsent(r, k -> {
            List<int[]> list = new ArrayList<>();
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++)
                    if (x * x + z * z <= r * r) list.add(new int[]{x, z});
            list.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1]));
            return list.toArray(new int[0][]);
        });
    }

    /** พื้นผิวที่คลื่นกวาดผ่านในหนึ่ง tick */
    private static final class Sheet {
        private static final float STEP = 0.7f;
        private final ServerLevel level;
        private final Vec3 origin, dir, right, up;
        private final float width, depth, to, half;
        private float d, s, h;

        Sheet(ServerLevel level, Vec3 origin, Vec3 dir, Vec3 right, Vec3 up,
              float width, float depth, float thickness, float from, float to) {
            this.level = level;
            this.origin = origin;
            this.dir = dir;
            this.right = right;
            this.up = up;
            this.width = width;
            this.depth = depth;
            this.to = to;
            this.half = (thickness - 1) / 2;
            this.d = from;
            this.s = -width / 2;
            this.h = -half;
        }

        boolean work(long end) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int n = 0;
            while (d <= to) {
                float t = s / (width / 2), back = d - depth * t * t;
                if (back >= 0) {
                    pos.set(origin.x + dir.x * back + right.x * s + up.x * h,
                            origin.y + dir.y * back + right.y * s + up.y * h,
                            origin.z + dir.z * back + right.z * s + up.z * h);
                    if (pos.getY() >= level.getMinBuildHeight() && pos.getY() < level.getMaxBuildHeight())
                        destroy(level, pos);
                }
                h += STEP;
                if (h > half + 0.01f) {
                    h = -half;
                    s += STEP;
                    if (s > width / 2) {
                        s = -width / 2;
                        d += STEP;
                    }
                }
                if ((++n & 127) == 0 && System.nanoTime() > end) return false;
            }
            return true;
        }
    }

    private static final class Crater {
        private final ServerLevel level;
        private final BlockPos center;
        private final int radius;
        private int column = 0;
        private int y = Integer.MIN_VALUE, bottom;

        Crater(ServerLevel level, BlockPos center, int radius) {
            this.level = level;
            this.center = center;
            this.radius = radius;
        }

        boolean work(long end) {
            int[][] cols = columns(radius);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int n = 0;
            while (column < cols.length) {
                int dx = cols[column][0], dz = cols[column][1];
                int x = center.getX() + dx, z = center.getZ() + dz;
                LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (chunk != null) {
                    int half = (int) Math.sqrt(radius * radius - dx * dx - dz * dz);
                    if (y == Integer.MIN_VALUE) {
                        y = Math.min(center.getY() + half, level.getMaxBuildHeight() - 1);
                        bottom = Math.max(center.getY() - half, level.getMinBuildHeight());
                    }
                    while (y >= bottom) {
                        // ข้ามช่วงความสูงที่เป็นอากาศทั้ง section
                        if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                            y = (y & ~15) - 1;
                            continue;
                        }
                        destroy(level, pos.set(x, y, z));
                        y--;
                        if ((++n & 63) == 0 && System.nanoTime() > end) return false;
                    }
                }
                column++;
                y = Integer.MIN_VALUE;
                if (System.nanoTime() > end) return false;
            }
            return true;
        }
    }
}
