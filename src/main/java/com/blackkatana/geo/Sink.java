package com.blackkatana.geo;

/** รับสี่เหลี่ยม 3D จากตัวสร้างโมเดล (ไม่ผูกกับ Minecraft) แต่ละจุดคือ {x,y,z,u,v} */
public interface Sink {
    void quad(String texture, boolean glow, float[] a, float[] b, float[] c, float[] d, int argb);
}
