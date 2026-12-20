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
# ---- notices: what actually ran ----
python3 - <<'PY'
import glob, os, xml.etree.ElementTree as ET
for mod in ("engine", "app"):
    files = glob.glob(f"{mod}/build/test-results/**/*.xml", recursive=True)
    if not files:
        print(f"::notice title=tests {mod}::no test result files")
        continue
    t = f = e = s = 0
    classes = []
    for x in files:
        r = ET.parse(x).getroot()
        t += int(r.get("tests", 0)); f += int(r.get("failures", 0)); e += int(r.get("errors", 0)); s += int(r.get("skipped", 0))
        classes.append(f"{r.get('name','').split('.')[-1]}={r.get('tests')}")
    print(f"::notice title=tests {mod}::tests={t} failures={f} errors={e} skipped={s} :: " + ", ".join(sorted(classes))[:600])
for pattern in ("app/build/outputs/apk/debug/*.apk", "app/build/outputs/bundle/release/*.aab"):
    for p in glob.glob(pattern):
        print(f"::notice title=output::{p} {os.path.getsize(p)/1048576:.2f} MB")
lint = "app/build/reports/lint-results-debug.xml"
if os.path.exists(lint):
    sev = {}
    for i in ET.parse(lint).iter("issue"):
        sev[i.get("severity")] = sev.get(i.get("severity"), 0) + 1
    print(f"::notice title=lint::{sev}")
PY
echo "::notice title=steps::engine=$ENGINE assemble=$ASSEMBLE unit=$UNIT lint=$LINT bundle=$BUNDLE"
exit 0
