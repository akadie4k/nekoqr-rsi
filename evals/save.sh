#!/usr/bin/env bash
# เก็บผลสอบทุกรอบที่ยังไม่ได้เก็บ ใช้หลังรัน train หรือ holdout เสร็จแล้ว
#   bash evals/save.sh
# ตารางผลอยู่ที่ evals/results.csv ส่วน log อยู่ที่ evals/logs (ไม่ขึ้น git)
# อ่านจากโฟลเดอร์ชั่วคราวเท่านั้น ไม่เรียก Claude และรันซ้ำได้ ไม่บันทึกซ้ำ
set -uo pipefail
cd "$(dirname "$0")/.."
csv=evals/results.csv
[ -f "$csv" ] || echo "date,set,exam,round,result,model,cost_usd,guide,run" > "$csv"
root=${TMPDIR:-/tmp}; new=0

for log in "$root"/tmp.*/[0-9][0-9][0-9]-[0-9]*/claude.log; do
  [ -f "$log" ] || continue
  work=$(dirname "$log"); name=$(basename "$work"); run=$(basename "$(dirname "$work")")
  id=${name%%-*}; round=${name#*-}
  if [ -d "evals/train/$id" ]; then set_=train; elif [ -d "evals/holdout/$id" ]; then set_=holdout; else continue; fi
  grep -q ",$id,$round,.*,$run\$" "$csv" && continue

  xml=$(ls "$work"/target/surefire-reports/TEST-*Eval"$id"Test.xml 2>/dev/null | head -1)
  if [ ! -f "$work/test.log" ]; then result=ERROR
  elif [ -z "$xml" ]; then result=BROKEN
  elif grep -qE '<(failure|error)[ >/]' "$xml"; then result=FAIL
  else result=PASS; fi

  model=$(grep -o '"model":"claude[^"]*"' "$log" | head -1 | cut -d'"' -f4)
  cost=$(grep -o '"total_cost_usd":[0-9.eE-]*' "$log" | tail -1 | cut -d: -f2)
  # รหัสของคู่มือที่ใช้สอบ ถ้าคู่มือเปลี่ยน รหัสนี้เปลี่ยน
  guide=$(cat "$work/.claude/skills/spring-dev/SKILL.md" "$work/CLAUDE.md" 2>/dev/null | tr -d '\r' | git hash-object --stdin | cut -c1-7)
  echo "$(date -r "$log" '+%Y-%m-%d %H:%M'),$set_,$id,$round,$result,${model:-unknown},${cost:-0},$guide,$run" >> "$csv"
  mkdir -p "evals/logs/$run/$name"
  cp "$log" "evals/logs/$run/$name/"; [ -f "$work/test.log" ] && cp "$work/test.log" "evals/logs/$run/$name/"
  new=$((new + 1))
done

echo "เก็บเพิ่ม $new รายการ ลงใน $csv"
echo
echo "สรุป (ไม่นับ ERROR เพราะ Claude ทำไม่จบ):"
awk -F, 'NR>1 { k=$2"  "$6"  คู่มือ "$8; if ($5=="ERROR") e[k]++; else { t[k]++; if ($5=="PASS") p[k]++ } s[k]=1 }
  END { for (k in s) printf "  %s  ผ่าน %d/%d%s\n", k, p[k], t[k], (e[k] ? "  (ERROR " e[k] ")" : "") }' "$csv" | sort
