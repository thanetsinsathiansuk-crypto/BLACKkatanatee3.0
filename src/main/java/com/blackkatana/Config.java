package com.blackkatana;

/** ปรับค่าความแรง/ระยะได้ที่ไฟล์นี้ไฟล์เดียว (20 tick = 1 วินาที) */
public final class Config {
    private Config() {}

    // ฟันปกติ
    public static final float SLASH_DAMAGE = 20, SLASH_WIDTH = 60, SLASH_RANGE = 80, SLASH_SPEED = 4;
    // ชักดาบ (Cut Screen)
    public static final int DRAW_TICKS = 200, DRAW_WAVE_INTERVAL = 10, DRAW_WAVES_PER_BURST = 5;
    public static final float DRAW_DAMAGE = 20, DRAW_WIDTH = 50, DRAW_RANGE = 200, DRAW_SPEED = 5;
    // Z
    public static final int Z_COOLDOWN = 10, Z_WAVES = 50;
    public static final float Z_DAMAGE = 100, Z_WIDTH = 120, Z_RANGE = 300, Z_SPEED = 30; // 30 บล็อก/tick = 300 บล็อกใน 0.5 วินาที
    public static final float Z_THICKNESS = 3;          // ความหนาของคลื่น Z (บล็อก)
    public static final float Z_SPREAD = 150;           // องศาการกระจายของพัดคลื่น
    // X
    public static final int X_COOLDOWN = 0;
    public static final float X_DAMAGE = 150, X_WIDTH = 10, X_RANGE = 128, X_SPEED = 4;
    public static final int X_BLAST_RADIUS = 100;       // ลดเป็น 30-50 ถ้าเครื่องแลค

    // ประสิทธิภาพ
    public static final long DESTROY_BUDGET_MS = 30;    // เวลาทำลายบล็อกสูงสุดต่อ tick
    public static final boolean BREAK_UNBREAKABLE = false; // true = ทำลายเบดร็อกด้วย
}
