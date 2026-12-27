#!/usr/bin/env bash
# bash evals/run.sh check      ตรวจว่าข้อสอบใช้ได้ (ไม่เรียก Claude ไม่มีค่าใช้จ่าย)
# bash evals/run.sh train      ให้ Claude ทำชุดฝึก
# bash evals/run.sh holdout    ให้ Claude ทำชุดสอบลับ (คนรันเอง ก่อน merge)
# ตัวเลือก: RUNS=3 รอบต่อข้อ, BUDGET=1 ดอลลาร์สูงสุดต่อรอบ, MVN="mvn" ถ้าไม่ใช้ wrapper
# ทำบางข้อ: bash evals/run.sh train 002 005
set -uo pipefail

mode=${1:-}; shift || true
case "$mode" in check|train|holdout) ;; *) sed -n '2,6p' "$0"; exit 1 ;; esac
RUNS=${RUNS:-1}; BUDGET=${BUDGET:-1}; MVN=${MVN:-sh mvnw}
repo=$(cd "$(dirname "$0")/.." && pwd)
out=$(mktemp -d)
cd "$repo"

# โค้ดก่อนแก้ ไม่มี .git ให้เปิดดูเฉลยย้อนหลัง
prepare() { # task work
  mkdir -p "$2"
  git -C "$repo" -c core.autocrlf=false archive "$(tr -d '\r\n' < "$1/base.txt")" | tar -x -C "$2"
}

# PASS = test ลับผ่าน, FAIL = test รันแล้วไม่ผ่าน, BROKEN = คอมไพล์หรือรัน test ไม่ได้
grade() { # task work
  local name; name=$(tr -d '\r\n' < "$1/test.txt")
  mkdir -p "$2/src/test/java"; cp -r "$1/tests/." "$2/src/test/java/"
  if (cd "$2" && $MVN -B -q test "-Dtest=$name") > "$2/test.log" 2>&1; then echo PASS
  elif ls "$2"/target/surefire-reports/TEST-*"$name".xml > /dev/null 2>&1; then echo FAIL
  else echo BROKEN; fi
}

tasks() { # set ids...
  local set=$1 id; shift
  if [ $# -gt 0 ]; then for id in "$@"; do echo "evals/$set/$id"; done
  else ls -d "evals/$set"/*/ | sed 's:/$::'; fi
}

if [ "$mode" = check ]; then
  bad=0
  for task in $(tasks train) $(tasks holdout); do
    id=$(basename "$task")
    prepare "$task" "$out/$id-before"; before=$(grade "$task" "$out/$id-before")
    prepare "$task" "$out/$id-after"
    (cd "$out/$id-after" && git apply --ignore-whitespace "$repo/evals/solutions/$id.patch") || echo "  ใส่เฉลย $id ไม่ได้"
    after=$(grade "$task" "$out/$id-after")
    if [ "$before $after" = "FAIL PASS" ]; then echo "OK   $id"
    else echo "BAD  $id ก่อนแก้=$before หลังใส่เฉลย=$after (ควรเป็น FAIL แล้ว PASS)"; bad=1; fi
  done
  echo "log: $out"; exit $bad
fi

pass=0; total=0
for task in $(tasks "$mode" "$@"); do
  id=$(basename "$task"); prompt=$(cat "$task/prompt.md")
  for n in $(seq "$RUNS"); do
    work="$out/$id-$n"; prepare "$task" "$work"
    # ใส่ skill และ CLAUDE.md เวอร์ชันที่กำลังทดสอบ
    rm -rf "$work/.claude"; mkdir "$work/.claude"
    cp -r "$repo/.claude/skills" "$repo/.claude/settings.json" "$work/.claude/"; cp "$repo/CLAUDE.md" "$work/"
    rm -rf "$work/.claude/skills/improve-spring-dev"
    if (cd "$work" && claude -p "$prompt" \
          --permission-mode acceptEdits --allowedTools "Bash(sh mvnw *)" \
          --max-turns 40 --max-budget-usd "$BUDGET" \
          --output-format stream-json --verbose < /dev/null) > "$work/claude.log" 2>&1
    then result=$(grade "$task" "$work"); else result=ERROR; fi
    total=$((total + 1)); [ "$result" = PASS ] && pass=$((pass + 1))
    echo "$result  $id  รอบ $n"
  done
done
echo "ผ่าน $pass/$total   log: $out"
