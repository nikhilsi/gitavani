#!/usr/bin/env python3
"""
Word timings for listen and read along (#688): when each word of a verse line starts in the reciter's
recording, so the reading view can light the word being recited inside the highlighted verse.

Writes data/word_times.json and its app copy (ios/GitaVani/GitaVani/Resources/word_times.json):

    { "source": ..., "verses": { "BG2.47": [[0.22, 2.82, 3.27, 4.62], [6.78, 8.34, 9.54, 11.16]], ... } }

One list per verse line of chant_data.json (speaker lines included), holding the start of each of the
line's words in seconds, or null when the line didn't get word times. A null line lights as a whole
verse, as before.

The method is AmritBani's #673 (scripts/word_timings.py and audio_tools.align_words there, same author,
MIT), fitted to GitaVani's data:

- The line's words are its Devanagari words from chant_data.json (verse_lines: dandas, the verse number
  and alternate readings removed), turned into sound keys through IAST.
- Apple's recognizer (scripts/chant_tools/transcribe.swift, hi-IN, TIMINGS=1) transcribes each verse
  recording once, with a start and end for every word it heard. Transcripts are cached on this Mac.
- Each line's span comes from Learn's line timings (chant_data.json "audio"). The heard words whose
  middle falls inside the span, a quarter second either side, are aligned to the line's words. A word
  matches at GOOD_WORD or better.
- A line gets word times only when at least half its words matched. Word 1 starts where it was heard
  when that's later than the line's start (Learn's spans sometimes start early: BG2.72, BG10.42), else
  with the line. A matched word starts where it was heard if that's after the word before it and before
  the line's end. Two words matched to one heard word: the second is placed as unmatched. An unmatched
  word is placed between its neighbors by its length in letters.
- One-word lines (speaker lines like "arjuna uvāca") get the line's start. They're counted apart, since
  nothing about them was heard.

Dev tools only (ffmpeg, Swift, macOS 26 or later). Nothing here ships but the JSON.

Usage:
    python3 -I scripts/build_word_timings.py            # transcribe what isn't cached, then write
    python3 -I scripts/build_word_timings.py --check    # report only, write nothing
"""

import json
import os
import re
import shutil
import statistics
import subprocess
import sys
from functools import lru_cache

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_chant_data as chant  # noqa: E402  (verse lines, IAST, sound key)
import build_line_timings as timing  # noqa: E402  (decode to 16 kHz WAV, the transcriber, the cache folder)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
CHANT = os.path.join(ROOT, "data", "chant_data.json")
OUT = os.path.join(ROOT, "data", "word_times.json")
APP_COPY = os.path.join(ROOT, "ios", "GitaVani", "GitaVani", "Resources", "word_times.json")
TRANSCRIPTS = os.path.join(timing.CACHE, "word_transcripts.json")   # verse id -> raw transcript with times
BATCH = 40
GOOD_WORD = 0.45    # a matched word counts when its normalized cost is at most this (AmritBani)
PAD = 0.25          # heard words this close outside a line's span still count for it
EPS = 0.02          # a word must start at least this much after the one before


# ---------------------------------------------------------------------------
# Transcripts
# ---------------------------------------------------------------------------

def transcribe_all(vids):
    """Word-timed transcripts of whole verse recordings, cached. Apple's recognizer sometimes stalls:
    batches have a time limit, and a stalled batch resumes after the file it stopped on."""
    cache = {}
    if os.path.exists(TRANSCRIPTS):
        with open(TRANSCRIPTS, encoding="utf-8") as f:
            cache = json.load(f)
    todo = [v for v in vids if v not in cache]
    print("transcribing %d of %d verses (the rest are cached)..." % (len(todo), len(vids)))
    env = dict(os.environ, TIMINGS="1")
    stalls = {}
    while todo:
        batch = todo[:BATCH]
        paths = []
        for vid in batch:
            timing.decode(vid)
            paths.append(os.path.join(timing.CACHE, vid + ".wav"))
        try:
            out = subprocess.run([timing.transcriber(), "hi-IN"] + paths, capture_output=True, text=True,
                                 env=env, timeout=60 + 10 * len(batch)).stdout
        except subprocess.TimeoutExpired as e:
            out = e.stdout.decode() if isinstance(e.stdout, bytes) else (e.stdout or "")
        done = {}
        # Each file prints "hi-IN BG2.47.wav: <text>" followed by "   timings: w@s-e ..." lines.
        for m in re.finditer(r"^hi-IN (\S+)\.wav: (.*?)(?=^hi-IN \S+\.wav: |\Z)", out, re.S | re.M):
            done[m.group(1)] = m.group(2)
        rest = [v for v in batch if v not in done]
        for vid, text in done.items():
            cache[vid] = text
        if rest:
            stuck = rest[0]
            stalls[stuck] = stalls.get(stuck, 0) + 1
            print("  transcriber stopped at %s (%d left in batch)" % (stuck, len(rest)))
            if stalls[stuck] >= 2:
                cache[stuck] = ""
                rest = rest[1:]
        todo = rest + todo[BATCH:]
        with open(TRANSCRIPTS, "w", encoding="utf-8") as f:
            json.dump(cache, f, ensure_ascii=False)
        print("  %d left" % len(todo))
    return cache


def key_of(word):
    """Sound key for a recognizer word, which may come back in Roman or Devanagari letters."""
    if re.search(r"[ऀ-ॿ]", word):
        word = chant.deva_to_iast(word)
    return chant.sound_key(word)


def heard_words(text):
    """The recognizer's words as (sound key, start, end), in time order."""
    got = []
    for w, s, e in re.findall(r"(\S+)@(\d+(?:\.\d+)?)-(\d+(?:\.\d+)?)", text or ""):
        k = key_of(w)
        if k:
            got.append((k, float(s), float(e)))
    got.sort(key=lambda g: g[1])
    return got


# ---------------------------------------------------------------------------
# Alignment (AmritBani audio_tools.cost and align_words)
# ---------------------------------------------------------------------------

def _sub(a, b):
    if a == b:
        return 0.0
    return 0.5 if a in "aeiou" and b in "aeiou" else 1.0


def _indel(c):
    return 0.3 if c in "ahmy" else 1.0   # sandhi often adds or drops these


@lru_cache(maxsize=200_000)
def cost(a, b):
    """Normalized weighted edit distance between two sound keys (0 the same, 1 unrelated)."""
    if not a or not b:
        return 1.0
    n, m = len(a), len(b)
    prev = [0.0] * (m + 1)
    for j in range(1, m + 1):
        prev[j] = prev[j - 1] + _indel(b[j - 1])
    for i in range(1, n + 1):
        cur = [prev[0] + _indel(a[i - 1])] + [0.0] * m
        for j in range(1, m + 1):
            cur[j] = min(prev[j - 1] + _sub(a[i - 1], b[j - 1]),
                         prev[j] + _indel(a[i - 1]),
                         cur[j - 1] + _indel(b[j - 1]))
        prev = cur
    return min(1.0, prev[m] / max(n, m))


def align_words(exp, got):
    """Word-level alignment of expected keys to heard words (one-to-one, one-to-two, two-to-one).
    exp: [key]; got: [(key, start, end)]. Returns {expected index: (first heard, last heard, cost)}."""
    n, m = len(exp), len(got)
    INF = float("inf")
    D = {(0, 0): (0.0, None)}

    def get(i, j):
        return D.get((i, j), (INF, None))[0]

    for i in range(0, n + 1):
        for j in range(0, m + 1):
            if i == 0 and j == 0:
                continue
            best, how = INF, None
            if i > 0 and j > 0:
                c = get(i - 1, j - 1) + cost(exp[i - 1], got[j - 1][0])
                if c < best: best, how = c, (1, 1)
            if i > 0 and j > 1:
                c = get(i - 1, j - 2) + cost(exp[i - 1], got[j - 2][0] + got[j - 1][0]) + 0.1
                if c < best: best, how = c, (1, 2)
            if i > 1 and j > 0:
                c = get(i - 2, j - 1) + cost(exp[i - 2] + exp[i - 1], got[j - 1][0]) + 0.1
                if c < best: best, how = c, (2, 1)
            if i > 0:
                c = get(i - 1, j) + 0.9
                if c < best: best, how = c, (1, 0)
            if j > 0:
                c = get(i, j - 1) + 0.7
                if c < best: best, how = c, (0, 1)
            if how:
                D[(i, j)] = (best, how)
    i, j = n, m
    match = {}
    while i > 0 or j > 0:
        di, dj = D[(i, j)][1]
        if di and dj:
            c = cost("".join(exp[k] for k in range(i - di, i)), "".join(got[k][0] for k in range(j - dj, j)))
            for k in range(i - di, i):
                match[k] = (j - dj, j - 1, c)
        i, j = i - di, j - dj
    return match


# ---------------------------------------------------------------------------
# Word starts
# ---------------------------------------------------------------------------

def line_words(deva):
    return deva.split()


def word_starts(words, span, got, stats=None):
    """Start of each word in one line, or None when fewer than half its words were heard. `stats`, when
    given, gets "heard" and "placed": words placed where they were heard, and words in timed lines."""
    start, end = span
    keys = [chant.sound_key(chant.deva_to_iast(w)) for w in words]
    inside = [g for g in got if start - PAD <= (g[1] + g[2]) / 2 <= end + PAD]
    if len(words) == 1:
        return [round(start, 2)]
    match = align_words(keys, inside) if inside else {}
    heard = [None] * len(words)
    used = set()
    for k, (gs, ge, c) in match.items():
        if c <= GOOD_WORD and gs not in used:
            heard[k] = inside[gs][1]
            used.add(gs)
    if sum(h is not None for h in heard) * 2 < len(words):
        return None
    starts = [None] * len(words)
    starts[0] = heard[0] if heard[0] is not None and start < heard[0] < end - EPS else start
    last = starts[0]                    # the latest start placed so far
    placed_heard = 1 if heard[0] is not None else 0
    for k in range(1, len(words)):
        h = heard[k]
        if h is not None and last + EPS < h < end - EPS:
            starts[k] = h
            last = h
            placed_heard += 1
    # Unmatched words: between their neighbors, by length in letters. The word before a gap and the
    # gap's words share the stretch up to the next known start (or the line's end).
    letters = [max(1, len(k)) for k in keys]
    k = 1
    while k < len(words):
        if starts[k] is not None:
            k += 1
            continue
        j = k
        while j < len(words) and starts[j] is None:
            j += 1
        lo = starts[k - 1]
        hi = starts[j] if j < len(words) else end
        total = sum(letters[k - 1:j])
        acc = letters[k - 1]
        for g in range(k, j):
            starts[g] = lo + (hi - lo) * acc / total
            acc += letters[g]
        k = j
    out = [round(s, 2) for s in starts]
    for a, b in zip(out, out[1:]):
        if not b > a:
            return None                 # rounding or a tight gap left two words at one time
    if stats is not None:
        stats["heard"] += placed_heard
        stats["placed"] += len(words)
    return out


def build(check=False):
    with open(CHANT, encoding="utf-8") as f:
        chant_data = json.load(f)
    verses = chant_data["verses"]
    vids = sorted(verses, key=lambda v: tuple(int(x) for x in v[2:].split(".")))
    transcripts = transcribe_all(vids)
    result = {}
    lines_total = lines_timed = one_word = 0
    stats = {"heard": 0, "placed": 0}
    for vid in vids:
        rows = []
        got = heard_words(transcripts.get(vid, ""))
        for line in verses[vid]["lines"]:
            span = line.get("audio")
            words = line_words(line["deva"])
            if not span or not words:
                rows.append(None)
                continue
            if len(words) == 1:
                one_word += 1
                rows.append(word_starts(words, span, got))
                continue
            lines_total += 1
            starts = word_starts(words, span, got, stats)
            rows.append(starts)
            if starts:
                lines_timed += 1
        result[vid] = rows
    share = lines_timed / max(1, lines_total)
    print("lines of two or more words with word times: %d of %d (%.1f%%); one-word lines: %d"
          % (lines_timed, lines_total, 100 * share, one_word))
    print("words in those lines placed where they were heard: %d of %d (%.1f%%)"
          % (stats["heard"], stats["placed"], 100 * stats["heard"] / max(1, stats["placed"])))
    by_chapter = {}
    for vid, rows in result.items():
        ch = int(vid[2:].split(".")[0])
        t, n = by_chapter.get(ch, (0, 0))
        by_chapter[ch] = (t + sum(r is not None for r in rows), n + len(rows))
    print("by chapter: " + ", ".join("%d %d/%d" % (c, t, n) for c, (t, n) in sorted(by_chapter.items())))
    gaps = [b - a for rows in result.values() for r in rows if r for a, b in zip(r, r[1:])]
    if gaps:
        print("word gap seconds: median %.2f, shortest %.2f, longest %.2f"
              % (statistics.median(gaps), min(gaps), max(gaps)))
    if check:
        return result
    out = {"source": "Apple SpeechAnalyzer (hi-IN) word times, aligned by scripts/build_word_timings.py",
           "verses": result}
    text = json.dumps(out, ensure_ascii=False, separators=(",", ":"))
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(text)
    shutil.copyfile(OUT, APP_COPY)
    print("wrote %s (%d KB) and the app copy" % (os.path.relpath(OUT, ROOT), len(text.encode()) // 1024))
    return result


if __name__ == "__main__":
    build(check="--check" in sys.argv)
