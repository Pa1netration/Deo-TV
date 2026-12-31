#!/usr/bin/env python3
"""Read the one authoritative version from app Gradle configuration."""
import re
from pathlib import Path

def read_version(root=Path('.')):
    data=(root/'smarttubetv/build.gradle').read_text()
    codes=re.findall(r'(?m)^\s*versionCode\s+(\d+)\s*$',data)
    names=re.findall(r'(?m)^\s*versionName\s+"([0-9]+(?:\.[0-9]+){1,3})"\s*$',data)
    if len(codes)!=1 or len(names)!=1 or not 2501<=int(codes[0])<=2100000000:
        raise ValueError('Expected exactly one valid Deo versionCode and versionName (1.7+)')
    if data.count('applicationId "org.deotv.stable"')!=1:
        raise ValueError('Unexpected application ID')
    return int(codes[0]), names[0]
if __name__=='__main__':
    print(*read_version())
