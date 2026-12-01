#!/usr/bin/env python3
"""
Check the contrast of GitaVani's theme colors, using the WCAG 2.x formula. Copied from AmritBani's
scripts/check_theme_contrast.py on Dec 1, 2026, with the pairs the reading view uses
(docs/reading-view-spec.md 5.1 and 5.3).

Reads ios/GitaVani/GitaVani/Theme/AppTheme.swift and prints, for each theme:
  - primary and secondary text on the background,
  - primary and secondary text on the highlight (the verse being recited, its Roman letters included),
  - the bar color on the background (verse labels, Read more, every player bar control),
  - the margin bar against the highlight (a non-text mark: WCAG asks 3:1).
Exits 1 when any text pair falls below 4.5:1 or the margin bar below 3:1.

The accent on the background and on the card is printed for information only. Those pairs predate the
reading view and are used across the app; Parchment and Lotus fall below 4.5:1 there.

Usage:
    python3 scripts/check_theme_contrast.py
"""

import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SWIFT = os.path.join(ROOT, "ios", "GitaVani", "GitaVani", "Theme", "AppTheme.swift")


def lum(rgb):
    def ch(c):
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (ch(c) for c in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def main():
    src = open(SWIFT, encoding="utf-8").read()
    themes = re.findall(r"static let (\w+) = AppTheme\((.*?)\n    \)", src, re.S)
    if len(themes) != 4:
        print("expected 4 themes, found %d" % len(themes))
        sys.exit(1)
    failed = False
    for name, body in themes:
        col = {k: tuple(float(x) for x in v) for k, *v in re.findall(
            r"(\w+): Color\(red: ([\d.]+), green: ([\d.]+), blue: ([\d.]+)\)", body)}
        checks = [
            ("primary on background", ratio(col["primaryTextColor"], col["backgroundColor"]), 4.5),
            ("secondary on background", ratio(col["secondaryTextColor"], col["backgroundColor"]), 4.5),
            ("primary on highlight", ratio(col["primaryTextColor"], col["highlightColor"]), 4.5),
            ("secondary on highlight", ratio(col["secondaryTextColor"], col["highlightColor"]), 4.5),
            ("bar on background", ratio(col["highlightBarColor"], col["backgroundColor"]), 4.5),
            ("bar on highlight", ratio(col["highlightBarColor"], col["highlightColor"]), 3.0),
        ]
        info = [
            ("accent on background", ratio(col["accentColor"], col["backgroundColor"])),
            ("accent on card", ratio(col["accentColor"], col["cardBackgroundColor"])),
        ]
        line = ", ".join("%s %.2f:1%s" % (label, r, "" if r >= need else " (BELOW %.1f)" % need)
                         for label, r, need in checks)
        print("%-9s %s" % (name, line))
        print("%-9s info: %s" % ("", ", ".join("%s %.2f:1" % (label, r) for label, r in info)))
        failed |= any(r < need for _, r, need in checks)
    if failed:
        print("CONTRAST CHECK FAILED")
        sys.exit(1)
    print("contrast check passed")


if __name__ == "__main__":
    main()
