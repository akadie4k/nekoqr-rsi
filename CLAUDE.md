# คำสั่ง
- คอมไพล์: `sh mvnw -B -q test-compile` (ใช้ `sh mvnw` เพราะไฟล์ `mvnw` ยังไม่มีสิทธิ์ execute)
- รัน test คลาสเดียว: `sh mvnw -B -q test -Dtest=ชื่อคลาส`
- `NekoqrApplicationTests` ต้องมี MySQL ที่ localhost:3306 ถ้าไม่มีจะไม่ผ่าน ไม่ได้แปลว่าโค้ดพัง

# ข้อตกลง
- README คือสัญญาของ API ถ้าโค้ดกับ README ไม่ตรงกัน ให้ยึด README
- DTO แยกสามชั้น: controller/dto → service/spec → entity แปลงด้วย MapStruct เท่านั้น
- error ของ API ตอบผ่าน `GlobalExceptionHandler` ด้วย `ErrorResponse`
- ตาราง DB มาจาก `docs/schema.sql` (ddl-auto=validate) ถ้าแก้ entity ต้องแก้ไฟล์นี้ด้วย
