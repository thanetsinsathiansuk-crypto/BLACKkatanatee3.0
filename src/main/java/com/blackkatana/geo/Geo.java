package com.blackkatana.geo;

/** ฟังก์ชันสร้างรูปทรง 3D พื้นฐาน */
public final class Geo {
    private Geo() {}
    public static final float TAU = (float) (Math.PI * 2);

    public static float[] v(float x, float y, float z, float u, float w) { return new float[]{x, y, z, u, w}; }
    public static float[] p(float x, float y, float z) { return new float[]{x, y, z}; }
    private static float[] uv(float[] a, float u, float w) { return new float[]{a[0], a[1], a[2], u, w}; }

    public static void face(Sink s, String t, boolean glow, float[] a, float[] b, float[] c, float[] d, int argb) {
        s.quad(t, glow, uv(a, 0, 0), uv(b, 1, 0), uv(c, 1, 1), uv(d, 0, 1), argb);
    }

    /** เชื่อมวงหน้าตัดสองวง (จำนวนจุดเท่ากัน) */
    public static void bridge(Sink s, String t, boolean glow, float[][] a, float[][] b, float v0, float v1, int argb) {
        int n = a.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float u0 = (float) i / n, u1 = (float) (i + 1) / n;
            s.quad(t, glow, uv(a[i], u0, v0), uv(a[j], u1, v0), uv(b[j], u1, v1), uv(b[i], u0, v1), argb);
        }
    }

    public static float[][] ellipse(float cx, float y, float cz, float rx, float rz, int n) {
        float[][] r = new float[n][];
        for (int i = 0; i < n; i++) {
            float a = TAU * i / n;
            r[i] = p(cx + (float) Math.cos(a) * rx, y, cz + (float) Math.sin(a) * rz);
        }
        return r;
    }

    /** ทรงกระบอกวงรีมีฝาปิด */
    public static void cylinder(Sink s, String t, boolean glow, float cx, float y0, float y1, float cz,
                                float rx, float rz, int n, int argb) {
        float[][] a = ellipse(cx, y0, cz, rx, rz, n), b = ellipse(cx, y1, cz, rx, rz, n);
        bridge(s, t, glow, a, b, 0, 1, argb);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            face(s, t, glow, p(cx, y0, cz), a[i], a[j], p(cx, y0, cz), argb);
            face(s, t, glow, p(cx, y1, cz), b[i], b[j], p(cx, y1, cz), argb);
        }
    }

    /** ท่อกลมตามแนวเส้น ใช้ทำเชือก มังกร สายฟ้า */
    public static void tube(Sink s, String t, boolean glow, float[][] path, float r0, float r1, int sides, int argb) {
        float[][] prev = null;
        for (int i = 0; i < path.length; i++) {
            float[] a = path[Math.max(0, i - 1)], b = path[Math.min(path.length - 1, i + 1)];
            float[] d = norm(sub(b, a));
            float[] ref = Math.abs(d[1]) > 0.9f ? p(1, 0, 0) : p(0, 1, 0);
            float[] e1 = norm(cross(d, ref)), e2 = cross(d, e1);
            float r = r0 + (r1 - r0) * i / (path.length - 1f);
            float[][] ring = new float[sides][];
            for (int k = 0; k < sides; k++) {
                float an = TAU * k / sides, c = (float) Math.cos(an) * r, sn = (float) Math.sin(an) * r;
                ring[k] = p(path[i][0] + e1[0] * c + e2[0] * sn, path[i][1] + e1[1] * c + e2[1] * sn,
                        path[i][2] + e1[2] * c + e2[2] * sn);
            }
            if (prev != null) bridge(s, t, glow, prev, ring, (i - 1) * 0.5f % 1, (i - 1) * 0.5f % 1 + 0.5f, argb);
            prev = ring;
        }
    }

    /** หนามแหลมทรงพีระมิด */
    public static void spike(Sink s, String t, boolean glow, float[] base, float[] tip, float r, int argb) {
        float[] d = norm(sub(tip, base));
        float[] ref = Math.abs(d[1]) > 0.9f ? p(1, 0, 0) : p(0, 1, 0);
        float[] e1 = norm(cross(d, ref)), e2 = cross(d, e1);
        float[][] q = {add(base, e1, r), add(base, e2, r), add(base, e1, -r), add(base, e2, -r)};
        for (int i = 0; i < 4; i++) face(s, t, glow, q[i], q[(i + 1) % 4], tip, tip, argb);
        face(s, t, glow, q[0], q[1], q[2], q[3], argb);
    }

    /** อัญมณีทรงแปดหน้า */
    public static void gem(Sink s, float x, float y, float z, float r, float depth) {
        float[][] q = {p(x + r, y, z), p(x, y + r, z), p(x - r, y, z), p(x, y - r, z)};
        for (int i = 0; i < 4; i++) {
            face(s, "model/gem", true, q[i], q[(i + 1) % 4], p(x, y, z + depth), p(x, y, z + depth), -1);
            face(s, "model/gem", true, q[i], q[(i + 1) % 4], p(x, y, z - depth), p(x, y, z - depth), -1);
        }
    }

    public static void box(Sink s, String t, boolean glow, float cx, float cy, float cz,
                           float hx, float hy, float hz, int argb) {
        float[][] c = new float[8][];
        for (int i = 0; i < 8; i++)
            c[i] = p(cx + ((i & 1) == 0 ? -hx : hx), cy + ((i & 2) == 0 ? -hy : hy), cz + ((i & 4) == 0 ? -hz : hz));
        int[][] f = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] q : f) face(s, t, glow, c[q[0]], c[q[1]], c[q[2]], c[q[3]], argb);
    }

    public static float[] sub(float[] a, float[] b) { return p(a[0] - b[0], a[1] - b[1], a[2] - b[2]); }
    public static float[] add(float[] a, float[] b, float k) { return p(a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k); }
    public static float[] cross(float[] a, float[] b) {
        return p(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]);
    }
    public static float[] norm(float[] a) {
        float l = (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return l < 1e-6f ? p(0, 1, 0) : p(a[0] / l, a[1] / l, a[2] / l);
    }
    public static int argb(float a, int rgb) {
        return (Math.max(0, Math.min(255, (int) (a * 255))) << 24) | rgb;
    }
}
