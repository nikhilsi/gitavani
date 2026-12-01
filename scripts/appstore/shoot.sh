#!/bin/bash
# shoot.sh <device-udid> <label>: takes the 1.2 App Store screenshots from the debug build.
D=$1; L=$2; OUT=$(dirname "$0")/raw/$L; mkdir -p "$OUT"
APP=com.nikhilsi.GitaVani.debug
BASE=(-hasSeenOnboarding YES -playbackSpeed 1 -showTransliteration YES -defaultLanguage english)
shot() { name=$1; wait=$2; shift 2
  xcrun simctl launch --terminate-running-process "$D" $APP "${BASE[@]}" "$@" >/dev/null
  sleep "$wait"; xcrun simctl io "$D" screenshot "$OUT/$name.png" >/dev/null 2>&1; echo "$L $name"; }
CONT=$(xcrun simctl get_app_container "$D" $APP data)
# Favorites for shot 10: a JSON list of verse ids, as the app stores it.
HEX=$(printf '%s' '["BG2.47","BG18.66","BG4.7","BG2.20","BG9.22","BG6.5"]' | xxd -p | tr -d '\n')
xcrun simctl spawn "$D" defaults write "$CONT/Library/Preferences/$APP" favoriteVerseIds -data "$HEX"
# Continue Reading on the home screen points at 2.47.
xcrun simctl spawn "$D" defaults write "$CONT/Library/Preferences/$APP" lastReadChapter -int 2
xcrun simctl spawn "$D" defaults write "$CONT/Library/Preferences/$APP" lastReadVerse -int 47
xcrun simctl spawn "$D" defaults write "$CONT/Library/Preferences/$APP" lastReadScreen -string chapter
shot 01-reading-sattva 5 -selectedTheme sattva -GVOpenChapter 2.47
xcrun simctl launch --terminate-running-process "$D" $APP "${BASE[@]}" -selectedTheme parchment -GVOpenChapter 2.47 -GVPlay >/dev/null
for t in 3 4 5 6 7 8; do sleep 1; xcrun simctl io "$D" screenshot "$OUT/02-listening-parchment-t$t.png" >/dev/null 2>&1; done; echo "$L 02 listening"
shot 04-word-by-word-parchment 5 -selectedTheme parchment -showWordByWord YES -GVOpenVerse BG2.47
shot 05-reading-hindi-lotus 5 -selectedTheme lotus -defaultLanguage hindi -GVOpenChapter 2.47
shot 06-home-sattva 5 -selectedTheme sattva
shot 07-verse-dusk 5 -selectedTheme dusk -showWordByWord NO -GVOpenVerse BG2.47
shot 08-commentary-dusk 6 -selectedTheme dusk -showWordByWord NO -GVOpenVerse BG2.47 -GVScrollToCommentary
shot 09-search-sattva 7 -selectedTheme sattva -GVOpenChapter 2 -GVSearch duty
shot 10-favorites-parchment 5 -selectedTheme parchment -GVOpenVerse favorites
xcrun simctl terminate "$D" $APP
echo "$L done"
