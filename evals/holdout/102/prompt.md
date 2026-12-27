README บอกว่าทุก error ตอบ JSON รูปแบบเดียวกัน (status, error, message, timestamp)
แต่เมื่อส่ง body ที่เป็น JSON เสียไปที่ `POST /api/v1/links` หรือเรียก `GET /api/v1/links?page=abc`
คำตอบไม่ตรงรูปแบบนั้น ช่วยแก้ให้ทั้งสองกรณีตอบ 400 ตามรูปแบบใน README
