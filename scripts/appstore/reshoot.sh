#!/bin/bash
# reshoot.sh <udid> <label>: retakes word by word (04), search (09) and favorites (10).
D=$1; L=$2; OUT=$(dirname "$0")/raw/$L; APP=com.nikhilsi.GitaVani.debug
CONT=$(xcrun simctl get_app_container "$D" $APP data); PREF="$CONT/Library/Preferences/$APP"
BASE=(-hasSeenOnboarding YES -playbackSpeed 1 -defaultLanguage english)
shot() { name=$1; wait=$2; shift 2
  xcrun simctl launch --terminate-running-process "$D" $APP "${BASE[@]}" "$@" >/dev/null
  sleep "$wait"; xcrun simctl io "$D" screenshot "$OUT/$name.png" >/dev/null 2>&1; echo "$L $name"; }
xcrun simctl terminate "$D" $APP 2>/dev/null
xcrun simctl spawn "$D" defaults write "$PREF" showWordByWord -bool true
shot 04-word-by-word-parchment 5 -selectedTheme parchment -GVOpenVerse BG2.47
xcrun simctl terminate "$D" $APP 2>/dev/null
xcrun simctl spawn "$D" defaults write "$PREF" showWordByWord -bool false
shot 09-search-sattva 8 -selectedTheme sattva -GVOpenChapter 2 -GVSearch duty -GVSearchHideKeyboard
shot 10-favorites-parchment 5 -selectedTheme parchment -GVOpenVerse favorites
xcrun simctl terminate "$D" $APP
echo "$L done"
