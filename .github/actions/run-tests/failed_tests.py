"""Prints Class.method of every test that failed in the Surefire XML reports, one per line.

A test that failed and then passed on a Surefire rerun is flaky, not failed: Surefire writes it as a
<testcase> with <flakyFailure>/<flakyError> children only, so it is not printed.
"""
import glob
import sys
import xml.etree.ElementTree as ET

for path in sorted(glob.glob(f"{sys.argv[1]}/TEST-*.xml")):
    for case in ET.parse(path).getroot().iter("testcase"):
        if case.find("failure") is not None or case.find("error") is not None:
            cls = case.get("classname", "").rsplit(".", 1)[-1]
            print(f"{cls}.{case.get('name')}")
