import glob
import re
import sys

sys.stdout.reconfigure(encoding="utf-8")

files = glob.glob(r"wear\build\test-results\testDebugUnitTest\*.xml")
tests = failures = errors = skipped = 0
bad = []
for f in files:
    head = open(f, encoding="utf-8").read(4000)
    m = re.search(
        r'tests="(\d+)"[^>]*skipped="(\d+)"[^>]*failures="(\d+)"[^>]*errors="(\d+)"',
        head,
    )
    if not m:
        m2 = re.search(r'tests="(\d+)"', head)
        if m2:
            tests += int(m2.group(1))
        continue
    tests += int(m.group(1))
    skipped += int(m.group(2))
    failures += int(m.group(3))
    errors += int(m.group(4))
    if int(m.group(3)) or int(m.group(4)):
        bad.append(f)

print("suites=%d tests=%d failures=%d errors=%d skipped=%d" % (len(files), tests, failures, errors, skipped))
for f in bad:
    print("BAD:", f)
