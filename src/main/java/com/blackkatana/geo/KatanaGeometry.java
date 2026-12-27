package com.blackkatana.geo;

import static com.blackkatana.geo.Geo.*;

/**
 * โมเดลดาบและปลอกดาบ แกน +Y ชี้ไปปลายดาบ, +X คือด้านคม, จุด (0,0,0) คือกลางด้าม
 */
public final class KatanaGeometry {
    private KatanaGeometry() {}

    private static final float BLADE_START = 0.24f, BLADE_END = 1.60f;
    public static final float DRAW_LENGTH = BLADE_END - BLADE_START;

    /** ความโค้งของดาบ (โค้งไปทางสันดาบ) */
    private static float bend(float y) {
        float t = Math.max(0, (y - BLADE_START) / (BLADE_END - BLADE_START));
        return -0.13f * t * t;
    }

    public static void sword(Sink s, float time) {
        blade(s, time);
        guard(s, time);
        handle(s);
        tassel(s, time);
    }

    private static float[][] section(float y) {
        float t = (y - BLADE_START) / (BLADE_END - BLADE_START);
        float w = 0.052f - 0.012f * t, th = 0.017f - 0.006f * t;
        float edge = w, spine = -w;
        if (t > 0.86f) {                       // ปลายดาบ (kissaki)
            float k = (t - 0.86f) / 0.14f;
            edge = w - (2 * w - 0.004f) * (float) Math.pow(k, 1.8);
            th *= 1 - 0.9f * k;
        }
        float x = bend(y), mid = spine + (edge - spine) * 0.45f;
        return new float[][]{p(x + edge, y, 0), p(x + mid, y, th), p(x + spine, y, th * 0.6f),
                p(x + spine, y, -th * 0.6f), p(x + mid, y, -th)};
    }

    private static void blade(Sink s, float time) {
        int n = 44;
        for (int i = 0; i < n; i++) {
            float y0 = BLADE_START + (BLADE_END - BLADE_START) * i / n;
            float y1 = BLADE_START + (BLADE_END - BLADE_START) * (i + 1) / n;
            float[][] a = section(y0), b = section(y1);
            bridge(s, "model/blade", false, a, b, i / 8f % 1, i / 8f % 1 + 0.125f, -1);
            // ลายฮามอนเรืองแสงทั้งสองด้าน
            float w0 = 0.30f + 0.14f * (float) Math.sin(i * 1.3f), w1 = 0.30f + 0.14f * (float) Math.sin((i + 1) * 1.3f);
            for (int side = 1; side >= -1; side -= 2) {
                int m = side > 0 ? 1 : 4;
                float[] e0 = p(a[0][0] + 0.002f, y0, side * 0.0015f), e1 = p(b[0][0] + 0.002f, y1, side * 0.0015f);
                float[] in0 = add(a[0], sub(a[m], a[0]), w0), in1 = add(b[0], sub(b[m], b[0]), w1);
                in0[2] += side * 0.0015f;
                in1[2] += side * 0.0015f;
                face(s, "model/hamon", true, e0, e1, in1, in0, -1);
            }
            // ร่องเลือดเรืองแสงตามแนวสัน
            if (i > 1 && i < n - 9) {
                for (int side = 1; side >= -1; side -= 2) {
                    float z0 = side * 0.0178f * (1 - 0.3f * i / n), z1 = side * 0.0178f * (1 - 0.3f * (i + 1) / n);
                    float x0 = bend(y0) - 0.014f, x1 = bend(y1) - 0.014f;
                    face(s, "model/rune", true, p(x0 - 0.004f, y0, z0), p(x0 + 0.004f, y0, z0),
                            p(x1 + 0.004f, y1, z1), p(x1 - 0.004f, y1, z1), -1);
                }
            }
        }
        // อักขระและหนามที่สันดาบ
        for (int i = 0; i < 7; i++) {
            float y = BLADE_START + 0.14f + i * 0.14f;
            float pulse = 0.008f + 0.0025f * (float) Math.sin(time * 0.25f - i);
            gem(s, bend(y) - 0.014f, y, 0, pulse, 0.023f);
        }
        for (int i = 0; i < 4; i++) {
            float y = BLADE_START + 0.05f + i * 0.065f, x = bend(y) - 0.048f;
            spike(s, "model/iron", false, p(x, y, 0), p(x - 0.045f + i * 0.007f, y + 0.06f, 0), 0.012f, -1);
        }
    }

    private static void guard(Sink s, float time) {
        // ฮาบากิ
        box(s, "model/gold", false, 0, 0.265f, 0, 0.062f, 0.038f, 0.025f, -1);
        box(s, "model/gold", false, 0, 0.308f, 0, 0.055f, 0.006f, 0.028f, -1);
        // แหวนรอง + กระบังดาบ
        cylinder(s, "model/gold", false, 0, 0.213f, 0.228f, 0, 0.085f, 0.060f, 16, -1);
        cylinder(s, "model/iron", false, 0, 0.183f, 0.213f, 0, 0.130f, 0.092f, 8, -1);
        cylinder(s, "model/gold", false, 0, 0.170f, 0.183f, 0, 0.085f, 0.060f, 16, -1);
        float[][] rim = new float[25][];
        for (int i = 0; i <= 24; i++) {
            float a = TAU * i / 24;
            rim[i] = p((float) Math.cos(a) * 0.14f, 0.198f, (float) Math.sin(a) * 0.10f);
        }
        tube(s, "model/gold", false, rim, 0.014f, 0.014f, 6, -1);
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8, c = (float) Math.cos(a), sn = (float) Math.sin(a);
            float len = i % 2 == 0 ? 0.11f : 0.06f;
            float[] base = p(c * 0.14f, 0.198f, sn * 0.10f);
            float[] tip = p(c * (0.14f + len), 0.198f + (i % 2 == 0 ? 0.07f : 0.02f), sn * (0.10f + len * 0.7f));
            spike(s, "model/gold", false, base, tip, 0.020f, -1);
            gem(s, c * 0.112f, 0.217f, sn * 0.078f, 0.012f, 0.012f);
        }
    }

    private static void handle(Sink s) {
        int n = 16;
        float y0 = -0.24f, y1 = 0.17f;
        for (int i = 0; i < n; i++) {
            float a = y0 + (y1 - y0) * i / n, b = y0 + (y1 - y0) * (i + 1) / n;
            float wa = 0.043f - 0.006f * (float) Math.sin(Math.PI * i / n);
            float wb = 0.043f - 0.006f * (float) Math.sin(Math.PI * (i + 1) / n);
            bridge(s, "model/tsuka", false, ellipse(0, a, 0, wa, wa * 0.72f, 12),
                    ellipse(0, b, 0, wb, wb * 0.72f, 12), (float) i / n, (float) (i + 1) / n, -1);
        }
        // เชือกพันด้ามนูนแบบกากบาท
        for (int dir = -1; dir <= 1; dir += 2) {
            float[][] path = new float[65][];
            for (int i = 0; i <= 64; i++) {
                float t = i / 64f, a = dir * t * TAU * 4;
                path[i] = p((float) Math.cos(a) * 0.043f, y0 + 0.02f + t * (y1 - y0 - 0.04f), (float) Math.sin(a) * 0.032f);
            }
            tube(s, "model/iron", false, path, 0.007f, 0.007f, 5, 0xFF9A80B0);
        }
        for (int side = -1; side <= 1; side += 2) {     // เมนุกิ
            gem(s, 0, -0.035f, side * 0.037f, 0.018f, 0.012f);
            spike(s, "model/gold", false, p(0, -0.03f, side * 0.035f), p(0.018f, 0.055f, side * 0.04f), 0.009f, -1);
            spike(s, "model/gold", false, p(0, -0.04f, side * 0.035f), p(-0.018f, -0.125f, side * 0.04f), 0.009f, -1);
        }
        cylinder(s, "model/gold", false, 0, 0.135f, 0.17f, 0, 0.050f, 0.038f, 14, -1);
        cylinder(s, "model/gold", false, 0, -0.29f, -0.235f, 0, 0.050f, 0.038f, 14, -1);
        gem(s, 0, -0.262f, 0.040f, 0.017f, 0.012f);
        gem(s, 0, -0.262f, -0.040f, 0.017f, 0.012f);
        spike(s, "model/gold", false, p(0, -0.29f, 0), p(0, -0.355f, 0), 0.028f, -1);
    }

    private static void tassel(Sink s, float time) {
        for (int k = -1; k <= 1; k++) {
            float[][] path = new float[12][];
            for (int i = 0; i < 12; i++) {
                float t = i / 11f;
                float sway = (float) Math.sin(time * 0.15f + i * 0.45f + k) * 0.025f * t;
                path[i] = p(-0.04f - t * (0.13f + 0.03f * k) + sway, -0.27f - t * 0.17f + t * t * 0.03f, k * 0.035f * t + sway);
            }
            tube(s, "model/cord", false, path, 0.008f, 0.004f, 5, -1);
            float[] e = path[11];
            gem(s, e[0], e[1], e[2], 0.014f, 0.014f);
            for (int j = -1; j <= 1; j++)
                spike(s, "model/cord", false, e, p(e[0] - 0.03f, e[1] - 0.07f, e[2] + j * 0.018f), 0.006f, -1);
        }
    }

    /** ปลอกดาบ: ปากปลอกอยู่ที่ y = BLADE_START */
    public static void saya(Sink s, float time) {
        int n = 30;
        float start = BLADE_START - 0.005f, end = BLADE_END + 0.045f;
        for (int i = 0; i < n; i++) {
            float y0 = start + (end - start) * i / n, y1 = start + (end - start) * (i + 1) / n;
            bridge(s, "model/saya", false, sayaRing(y0, 1), sayaRing(y1, 1), i / 6f % 1, i / 6f % 1 + 1 / 6f, -1);
        }
        band(s, "model/gold", start - 0.008f, start + 0.07f, 1.16f);   // ปากปลอก
        band(s, "model/iron", start + 0.085f, start + 0.10f, 1.14f);
        band(s, "model/gold", 0.62f, 0.65f, 1.14f);
        band(s, "model/gold", 1.18f, 1.205f, 1.14f);
        band(s, "model/gold", end - 0.11f, end, 1.18f);                // ปลายปลอก
        spike(s, "model/gold", false, p(bend(end), end, 0), p(bend(end) - 0.04f, end + 0.11f, 0), 0.035f, -1);
        for (float y : new float[]{start + 0.035f, 0.635f, end - 0.055f}) {
            gem(s, bend(y), y, 0.056f, 0.017f, 0.012f);
            gem(s, bend(y), y, -0.056f, 0.017f, 0.012f);
        }
        dragon(s, time);
        // เส้นอักขระเรืองแสงด้านคมของปลอก
        float[][] line = new float[24][];
        for (int i = 0; i < 24; i++) {
            float y = start + 0.1f + (end - start - 0.22f) * i / 23f;
            line[i] = p(bend(y) + 0.069f, y, 0);
        }
        tube(s, "model/rune", true, line, 0.0045f, 0.0045f, 4, -1);
        // ซาเกโอะ (เชือกแดง)
        for (int k = 0; k < 6; k++) {
            float y = 0.43f + k * 0.021f;
            float[][] loop = new float[17][];
            for (int i = 0; i <= 16; i++) {
                float a = TAU * i / 16;
                loop[i] = p(bend(y) + (float) Math.cos(a) * 0.075f, y + (float) Math.sin(a) * 0.008f, (float) Math.sin(a) * 0.053f);
            }
            tube(s, "model/cord", false, loop, 0.010f, 0.010f, 5, -1);
        }
        for (int k = -1; k <= 1; k += 2) {
            float[][] hang = new float[10][];
            for (int i = 0; i < 10; i++) {
                float t = i / 9f;
                hang[i] = p(bend(0.5f) - 0.075f - t * 0.11f + (float) Math.sin(time * 0.12f + i * 0.5f + k) * 0.015f * t,
                        0.49f + k * 0.04f * t + t * t * 0.2f, k * 0.02f + k * 0.04f * t);
            }
            tube(s, "model/cord", false, hang, 0.009f, 0.007f, 5, -1);
            gem(s, hang[9][0], hang[9][1], hang[9][2], 0.016f, 0.016f);
        }
    }

    private static float[][] sayaRing(float y, float scale) {
        return ellipse(bend(y), y, 0, 0.066f * scale, 0.047f * scale, 14);
    }

    private static void band(Sink s, String tex, float y0, float y1, float scale) {
        float[][] a = sayaRing(y0, scale), b = sayaRing(y1, scale);
        bridge(s, tex, false, a, b, 0, 0.3f, -1);
        bridge(s, tex, false, a, sayaRing(y0, 0.9f), 0, 0.1f, -1);
        bridge(s, tex, false, b, sayaRing(y1, 0.9f), 0, 0.1f, -1);
    }

    /** มังกรทองพันรอบปลอกดาบ หัวอยู่ใกล้ปากปลอก */
    private static void dragon(Sink s, float time) {
        int n = 90;
        float[][] body = new float[n][];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1f), y = 0.74f + t * 0.73f, a = t * TAU * 3.25f + 1.2f;
            body[i] = p(bend(y) + (float) Math.cos(a) * 0.078f, y, (float) Math.sin(a) * 0.060f);
        }
        tube(s, "model/scale", false, body, 0.020f, 0.004f, 7, -1);
        for (int i = 3; i < n - 6; i += 4) {
            float[] c = body[i], out = norm(p(c[0] - bend(c[1]), 0, c[2]));
            spike(s, "model/gold", false, add(c, out, 0.012f), add(add(c, out, 0.042f), p(0, 1, 0), 0.022f), 0.007f, -1);
        }
        float[] h = body[0], out = norm(p(h[0] - bend(h[1]), 0, h[2])), side = norm(cross(out, p(0, 1, 0)));
        float[] neck = add(h, out, 0.012f), snout = add(add(neck, p(0, -1, 0), 0.10f), out, 0.022f);
        spike(s, "model/scale", false, neck, snout, 0.034f, -1);
        spike(s, "model/scale", false, neck, add(add(snout, out, -0.018f), p(0, 1, 0), 0.022f), 0.022f, -1);
        for (int k = -1; k <= 1; k += 2) {
            float[] horn = add(add(add(neck, side, k * 0.055f), p(0, 1, 0), 0.085f), out, 0.025f);
            spike(s, "model/gold", false, add(neck, side, k * 0.018f), horn, 0.010f, -1);
            float[] eye = add(add(add(neck, side, k * 0.022f), out, 0.028f), p(0, -1, 0), 0.028f);
            gem(s, eye[0], eye[1], eye[2], 0.009f, 0.009f);
            float[][] whisker = new float[8][];
            for (int i = 0; i < 8; i++) {
                float t = i / 7f;
                whisker[i] = add(add(add(snout, side, k * (0.01f + 0.07f * t)), p(0, 1, 0), t * t * 0.09f),
                        out, (float) Math.sin(time * 0.2f + t * 4) * 0.008f);
            }
            tube(s, "model/gold", false, whisker, 0.0035f, 0.0015f, 4, -1);
        }
    }
}
