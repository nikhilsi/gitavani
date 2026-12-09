#!/usr/bin/env python3
"""
Check the contrast of GitaVani's theme colors, using the WCAG 2.x formula. Copied from AmritBani's
scripts/check_theme_contrast.py on Dec 1, 2026, with the pairs the reading view uses
(docs/reading-view-spec.md 5.1 and 5.3).

Reads ios/GitaVani/GitaVani/Theme/AppTheme.swift and the Android app's theme/AppTheme.kt, fails if their colors
differ (docs/android-1.2-spec.md 10.2) or if an Android window or splash background in res/values*/themes.xml
isn't its theme's background, and prints, for each theme:
  - primary and secondary text on the background,
  - primary and secondary text on the highlight (the verse being recited, its Roman letters included),
  - the bar color on the background (verse labels, Read more, every player bar control),
  - the margin bar against the highlight (a non-text mark: WCAG asks 3:1).
  - the accent color, used for chapter numbers, verse labels and links, on the background, the card and
    the highlight,
  - Learn's slipped-word color on the background and the card.
Exits 1 when a pair falls below its target.

Targets (Dec 8, 2026, #728; Nikhil: "readability bugs me. and the use of light color fonts drive me nuts"):
gray (secondary) text 7:1, the strict WCAG level, on every background it sits on. Every other text 4.5:1.
The margin bar, a mark and not text, 3:1. The theme colors were changed that day to meet these with some
margin (secondary 7.5:1, accent 5:1): darker in the light themes, a lighter gray in Dusk. In the light themes
the bar uses the accent's shade.

Usage:
    python3 scripts/check_theme_contrast.py
"""

import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SWIFT = os.path.join(ROOT, "ios", "GitaVani", "GitaVani", "Theme", "AppTheme.swift")
KOTLIN = os.path.join(ROOT, "android", "GitaVani", "app", "src", "main", "java", "com", "nikhilsi", "gitavani",
                      "theme", "AppTheme.kt")
RES = os.path.join(ROOT, "android", "GitaVani", "app", "src", "main", "res")
ROLES = ["backgroundColor", "primaryTextColor", "secondaryTextColor", "accentColor", "cardBackgroundColor",
         "slippedColor", "highlightColor", "highlightBarColor"]


def kotlin_themes():
    """Theme name to {role: (r, g, b)} from AppTheme.kt's Color(r, g, b) literals."""
    src = open(KOTLIN, encoding="utf-8").read()
    out = {}
    for name, body in re.findall(r"val (\w+) = AppTheme\((.*?)\n        \)", src, re.S):
        out[name.lower()] = {k: tuple(float(x) for x in v) for k, *v in re.findall(
            r"(\w+) = Color\(([\d.]+)f, ([\d.]+)f, ([\d.]+)f\)", body)}
    return out


def window_backgrounds():
    """(file, theme, item, hex) for each windowBackground and windowSplashScreenBackground in the per-theme styles."""
    out = []
    for folder in sorted(os.listdir(RES)):
        path = os.path.join(RES, folder, "themes.xml")
        if not folder.startswith("values") or not os.path.exists(path):
            continue
        src = open(path, encoding="utf-8").read()
        for name, body in re.findall(r'<style name="Theme\.GitaVani\.(\w+)"[^>]*>(.*?)</style>', src, re.S):
            for item, hex_ in re.findall(r'<item name="android:(window\w*Background)">#FF([0-9A-Fa-f]{6})</item>', body):
                out.append((folder, name.lower(), item, hex_.upper()))
    return out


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
    android = kotlin_themes()
    if sorted(android) != sorted(name for name, _ in themes):
        print("Android themes %s don't match iOS's %s" % (sorted(android), sorted(n for n, _ in themes)))
        failed = True
    windows = window_backgrounds()
    if len(windows) < 12:
        print("expected a window background in each theme and a splash background on Android 12+, found %d" % len(windows))
        failed = True
    for folder, name, item, hex_ in windows:
        want = "%02X%02X%02X" % tuple(round(c * 255) for c in android.get(name, {}).get("backgroundColor", (0, 0, 0)))
        if hex_ != want:
            print("%s/themes.xml %s %s is #%s, the theme's background is #%s" % (folder, name, item, hex_, want))
            failed = True
    for name, body in themes:
        col = {k: tuple(float(x) for x in v) for k, *v in re.findall(
            r"(\w+): Color\(red: ([\d.]+), green: ([\d.]+), blue: ([\d.]+)\)", body)}
        for role in ROLES:
            if android.get(name, {}).get(role) != col.get(role):
                print("%-9s %s differs: iOS %s, Android %s" % (name, role, col.get(role), android.get(name, {}).get(role)))
                failed = True
        checks = [
            ("primary on background", ratio(col["primaryTextColor"], col["backgroundColor"]), 4.5),
            ("secondary on background", ratio(col["secondaryTextColor"], col["backgroundColor"]), 7.0),
            ("secondary on card", ratio(col["secondaryTextColor"], col["cardBackgroundColor"]), 7.0),
            ("primary on highlight", ratio(col["primaryTextColor"], col["highlightColor"]), 4.5),
            ("secondary on highlight", ratio(col["secondaryTextColor"], col["highlightColor"]), 7.0),
            ("accent on background", ratio(col["accentColor"], col["backgroundColor"]), 4.5),
            ("accent on card", ratio(col["accentColor"], col["cardBackgroundColor"]), 4.5),
            ("accent on highlight", ratio(col["accentColor"], col["highlightColor"]), 4.5),
            ("slipped on background", ratio(col["slippedColor"], col["backgroundColor"]), 4.5),
            ("slipped on card", ratio(col["slippedColor"], col["cardBackgroundColor"]), 4.5),
            ("bar on background", ratio(col["highlightBarColor"], col["backgroundColor"]), 4.5),
            ("bar on highlight", ratio(col["highlightBarColor"], col["highlightColor"]), 3.0),
        ]
        line = ", ".join("%s %.2f:1%s" % (label, r, "" if r >= need else " (BELOW %.1f)" % need)
                         for label, r, need in checks)
        print("%-9s %s" % (name, line))
        failed |= any(r < need for _, r, need in checks)
    if failed:
        print("CONTRAST CHECK FAILED")
        sys.exit(1)
    print("contrast check passed")


if __name__ == "__main__":
    main()
