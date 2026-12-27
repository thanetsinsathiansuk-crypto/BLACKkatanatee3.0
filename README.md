# Black Katana — Minecraft 1.20.1 Forge

## วิธีเล่น
รับดาบจากแท็บ Combat ใน Creative หรือ `/give @s blackkatana:black_katana`
(คราฟต์: Netherite Ingot มุมขวาบน, Crying Obsidian ตรงกลาง, Blaze Rod มุมซ้ายล่าง)

| ปุ่ม | สกิล | ดาเมจ |
|---|---|---|
| กด R ค้าง 10 วินาที | ชักดาบ (คัตซีน + คลื่นดาบทุกทิศทางรวมบนและล่าง ไกล 200 กว้าง 50) ปล่อยก่อน = ยกเลิก | 20 ต่อคลื่น |
| R อีกครั้ง | เก็บดาบเข้าปลอก | - |
| คลิกซ้าย | คลื่นดาบกว้าง 60 ไกล 80 | 20 |
| Z | 50 คลื่นดาบ กว้าง 120 กระจายพัด 150° พุ่ง 300 บล็อกใน 0.5 วิ + sonic boom (คูลดาวน์ 0.5 วิ) | 100 ต่อเป้าต่อการกด |
| X | 2 คลื่นมุมสุ่ม ชนแล้วระเบิดรัศมี 100 | 150 ต่อคลื่น |

ยังไม่ชักดาบจะใช้คลิกซ้าย / Z / X ไม่ได้ เปลี่ยนปุ่มได้ที่ Options > Controls

**คำเตือน:** มอดนี้ทำลายโลกจริงและไม่ดรอปของ ให้ทดสอบในโลกใหม่เท่านั้น (หรือสำรองโลกก่อน)

## สร้างไฟล์ .jar ด้วย GitHub (ไม่ต้องติดตั้งอะไรในเครื่อง)
1. สมัคร/เข้าสู่ระบบที่ https://github.com
2. กด **+** มุมขวาบน > **New repository** ตั้งชื่อ เช่น `blackkatana` แล้วกด **Create repository**
3. แตกไฟล์ .zip ในเครื่อง จะได้โฟลเดอร์ `blackkatana`
4. ในหน้า repo กดลิงก์ **uploading an existing file**
5. เปิดโฟลเดอร์ `blackkatana` แล้วลาก **ของข้างในทั้งหมด** (ไม่ใช่ตัวโฟลเดอร์) ไปวาง:
   `src`, `build.gradle`, `settings.gradle`, `gradle.properties`, `README.md`, `.gitignore`
   จากนั้นกด **Commit changes**
6. สร้างไฟล์ workflow เอง (โฟลเดอร์ที่ขึ้นต้นด้วยจุดมักถูกซ่อนและอัปไม่ติด)
   - กด **Add file > Create new file**
   - ช่องชื่อไฟล์พิมพ์ `.github/workflows/build.yml`
   - เปิดไฟล์ `.github/workflows/build.yml` จาก zip ด้วย Notepad (หรือก๊อปจากด้านล่าง) ไปวาง แล้วกด **Commit changes**
7. ไปแท็บ **Actions** จะเห็นงาน **Build mod** กำลังทำงาน (ครั้งแรกประมาณ 5-10 นาที)
   ถ้าไม่เริ่มเอง ให้กด **Build mod > Run workflow**
8. เมื่อขึ้นเครื่องหมายถูกสีเขียว กดเข้าไปในงานนั้น เลื่อนลงล่างสุด หัวข้อ **Artifacts** ดาวน์โหลด `blackkatana-jar`
9. แตก zip ที่ได้ จะได้ `blackkatana-1.20.1-1.2.0.jar`

### ไฟล์ build.yml
```yaml
name: Build mod
on:
  push:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.8'
      - name: Build
        run: gradle build --stacktrace
      - uses: actions/upload-artifact@v4
        with:
          name: blackkatana-jar
          path: build/libs/*.jar
```

### ถ้าขึ้นกากบาทแดง
กดเข้าไปที่งาน > **build** > ขั้นตอน **Build** แล้วก๊อปข้อความ error ส่วนที่มีคำว่า `error:` หรือ `What went wrong`
ส่งมาให้ Claude แก้ได้เลย

## ติดตั้ง
ลง Forge 1.20.1 (47.3.0 ขึ้นไป) แล้วใส่ .jar ใน `.minecraft/mods`

## ถ้าแลค
แก้ `src/main/java/com/blackkatana/Config.java` แล้ว commit ใหม่ GitHub จะ build ให้อีกรอบ
- `X_BLAST_RADIUS` ลดจาก 100 เป็น 30-50
- `DESTROY_BUDGET_MS` ลด = ลื่นขึ้นแต่หลุมเกิดช้าลง
- คลื่นทำลายได้เฉพาะ chunk ที่โหลดอยู่ ถ้าอยากเห็นครบ 300 บล็อก ตั้ง Render และ Simulation Distance อย่างน้อย 20
- `Z_THICKNESS`, `Z_WIDTH`, `Z_WAVES` ลดลงถ้าสกิล Z หนักเกินไป
