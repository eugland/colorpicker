"""Prints line coverage of the app's hand-written Kotlin, per area and per file.

Run after: ./gradlew :app:createDebugUnitTestCoverageReport
For the device tests, with an emulator running:
    ./gradlew -PdeviceCoverage=true :app:createDebugAndroidTestCoverageReport

    python scripts/test/coverage.py            unit tests: areas, ViewModels and the totals
    python scripts/test/coverage.py --device   device tests only
    python scripts/test/coverage.py --all      unit and device tests together (a line counts
                                               when either covers it)
    python scripts/test/coverage.py --files    also every file (with any of the above)

Generated code (Room *_Impl, Hilt and Dagger factories, ComposableSingletons, BuildConfig) is left
out: it is not ours to test.
"""
import collections
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
REPORT = os.path.join(ROOT, "app", "build", "reports", "coverage", "test", "debug", "report.xml")
DEVICE_REPORT = os.path.join(ROOT, "app", "build", "reports", "coverage", "androidTest", "debug",
                             "connected", "report.xml")
PREFIX = "com/primortex/color"
GENERATED = re.compile(r"(_Impl|_Factory|_HiltModules|^Hilt_|_MembersInjector|_GeneratedInjector"
                       r"|ComposableSingletons|BuildConfig|\.java$)")


def read(report):
    """Covered state of every line, by (package, source file): {line number: covered}."""
    result = {}
    for package in ET.parse(report).getroot().findall("package"):
        name = package.get("name")
        if not name.startswith(PREFIX) or "hilt" in name or "dagger" in name:
            continue
        name = name[len(PREFIX):].strip("/")
        for source in package.findall("sourcefile"):
            if GENERATED.search(source.get("name")):
                continue
            result[(name, source.get("name"))] = {
                int(line.get("nr")): int(line.get("ci")) > 0 for line in source.findall("line")
            }
    return result


def area(package):
    parts = package.split("/")
    if not package:
        return "(root)"
    return "/".join(parts[:2]) if parts[0] == "features" else parts[0]


def pct(covered, total):
    return "%3d%%" % round(100 * covered / total) if total else "   -"


def main():
    reports = []
    if "--device" not in sys.argv:
        reports.append((REPORT, "./gradlew :app:createDebugUnitTestCoverageReport"))
    if "--device" in sys.argv or "--all" in sys.argv:
        reports.append((DEVICE_REPORT, "./gradlew -PdeviceCoverage=true "
                                       ":app:createDebugAndroidTestCoverageReport"))
    merged = collections.defaultdict(dict)
    for report, command in reports:
        if not os.path.exists(report):
            sys.exit("No report. Run: " + command)
        for key, source_lines in read(report).items():
            for number, covered in source_lines.items():
                merged[key][number] = merged[key].get(number, False) or covered
    files = []
    for (name, source), source_lines in merged.items():
        if source_lines:
            files.append((name, source, sum(source_lines.values()), len(source_lines)))

    areas = collections.defaultdict(lambda: [0, 0])
    for name, _, covered, total in files:
        areas[area(name)][0] += covered
        areas[area(name)][1] += total
    view_models = [f for f in files if f[1].endswith("ViewModel.kt")]

    covered = sum(f[2] for f in files)
    total = sum(f[3] for f in files)
    print("Overall      %s  (%d of %d lines)" % (pct(covered, total), covered, total))
    print("service/     %s" % pct(*areas["service"]))
    print("ViewModels   %s" % pct(sum(f[2] for f in view_models), sum(f[3] for f in view_models)))
    print()
    for name, (c, t) in sorted(areas.items(), key=lambda item: -item[1][1]):
        print("%-28s %s  %5d/%5d" % (name, pct(c, t), c, t))
    if "--files" in sys.argv:
        print()
        for name, source, c, t in sorted(files):
            print("%-56s %s  %4d/%4d" % ((name + "/" + source).lstrip("/"), pct(c, t), c, t))


if __name__ == "__main__":
    main()
