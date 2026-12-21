# TkaraOK - Build APK on GitHub

1. สร้าง repo ใหม่ใน GitHub (Public หรือ Private ก็ได้)
2. อัพโหลดไฟล์ทั้งหมดในโฟลเดอร์นี้ขึ้น repo (ต้องเห็น www, resources, .github, package.json อยู่ชั้นบนสุด)
3. ไปแท็บ Actions > Build TkaraOK APK > Run workflow
4. รอเขียว แล้วกดเข้าไปโหลด Artifact ชื่อ TkaraOK-APK
5. แตก zip จะได้ app-debug.apk ติดตั้งได้เลย

หมายเหตุ: เป็น debug APK สำหรับทดสอบ/แจกตรง ถ้าจะลง Play Store ต้องทำ release .aab + keystore แยก
