# พลังปีศาจที่ตื่นขึ้น (Awakened Demon Power)
มอด Fabric สำหรับ Minecraft Java 1.20.1 (ใช้กับ TLauncher ได้)

## วิธีสร้างไฟล์ .jar
1. ติดตั้ง JDK 17 หรือ 21
2. เปิด Terminal/CMD ในโฟลเดอร์นี้ แล้วรัน
   - Windows: `gradlew.bat build`
   - Mac/Linux: `./gradlew build`
3. ไฟล์มอดอยู่ที่ `build/libs/demon-awakening-1.0.0.jar` (ไม่ใช่ไฟล์ -sources)

## วิธีติดตั้งใน TLauncher
1. เปิด TLauncher → เลือกเวอร์ชัน **Fabric 1.20.1** (ติ๊ก "Fabric" ตอนเลือกเวอร์ชัน) → เข้าเกมหนึ่งครั้งเพื่อสร้างโฟลเดอร์ mods
2. ดาวน์โหลด **Fabric API 0.92.2+1.20.1** (modrinth.com/mod/fabric-api) ใส่ใน `.minecraft/mods`
3. ใส่ `demon-awakening-1.0.0.jar` ลงใน `.minecraft/mods` เช่นกัน
4. เข้าเกม แล้วลองให้เลือดเหลือ 1 หัวใจ

## ค่าที่ปรับได้ (DemonAwakening.java)
LOW_HEALTH, KILL_GOAL (66), SPEED_BONUS, ATTACK_BONUS, PROTECT_TICKS

## วิธีง่ายสุด (ไม่ต้องลง Java): ให้ GitHub สร้างไฟล์ให้
1. สมัคร github.com (ฟรี) → New repository → ตั้งชื่ออะไรก็ได้
2. กด "uploading an existing file" แล้วลากไฟล์/โฟลเดอร์ทั้งหมดที่แตก zip แล้วเข้าไป (รวมโฟลเดอร์ .github) → Commit
3. ไปแท็บ Actions รอประมาณ 3-5 นาทีจนขึ้นเครื่องหมายถูกสีเขียว
4. กดเข้าไปที่รอบนั้น ดาวน์โหลด demon-awakening-mod จากหัวข้อ Artifacts แล้วแตก zip จะได้ไฟล์ .jar
