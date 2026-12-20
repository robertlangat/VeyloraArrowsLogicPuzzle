#!/usr/bin/env bash
# Turns compiler, test and lint failures in build logs into GitHub annotations,
# so failures are visible in the Checks UI without downloading logs.
shopt -s nullglob
n=0
emit() { if [ $n -lt 48 ]; then echo "::error title=$1::$2"; n=$((n+1)); fi; }
for log in logs/*.log; do
  step=$(basename "$log" .log)
  while IFS= read -r line; do emit "$step" "$line"; done < <(grep -E '^e: |error: |^ERROR:|FAILED$|Exception|What went wrong' -A2 "$log" | grep -vE '^--$' | cut -c1-400 | head -40)
done
for f in */build/test-results/*/*.xml */build/test-results/*/*/*.xml; do
  grep -q '<failure' "$f" || continue
  python3 - "$f" <<'PY'
import sys, xml.etree.ElementTree as ET
t = ET.parse(sys.argv[1])
for tc in t.iter('testcase'):
    for fl in tc.findall('failure'):
        msg = (fl.get('message') or fl.text or '').replace('\n', ' ')[:300]
        print(f"::error title=test {tc.get('classname')}.{tc.get('name')}::{msg}")
PY
done
for f in app/build/reports/lint-results-debug.xml; do
  python3 - "$f" <<'PY'
import sys, xml.etree.ElementTree as ET
for i in ET.parse(sys.argv[1]).iter('issue'):
    if i.get('severity') in ('Error', 'Fatal'):
        loc = i.find('location')
        where = f"{loc.get('file')}:{loc.get('line')}" if loc is not None else ''
        print(f"::error title=lint {i.get('id')}::{where} {i.get('message')}"[:400])
PY
done
exit 0
