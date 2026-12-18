#!/bin/bash
# macOS has no single, official "what's playing system-wide" API the way Windows and
# Linux do (that's MediaRemote, a private framework Apple doesn't expose for scripting).
# This covers the two apps with a public, scriptable interface - Spotify and Apple
# Music - via AppleScript. A YouTube Music browser tab isn't reachable this way.
set -u

esc_json() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }

is_running() {
  osascript -e "tell application \"System Events\" to (name of processes) contains \"$1\"" 2>/dev/null
}

query_spotify() {
  osascript <<'OSA' 2>/dev/null
set sep to (ASCII character 31)
tell application "Spotify"
  if player state is playing or player state is paused then
    set t to name of current track
    set a to artist of current track
    set al to album of current track
    set durMs to duration of current track   -- Spotify's native unit is already ms
    set posMs to (round (player position * 1000))
    set st to player state as string
    return t & sep & a & sep & al & sep & (durMs as string) & sep & (posMs as string) & sep & st
  end if
end tell
OSA
}

query_music() {
  osascript <<'OSA' 2>/dev/null
set sep to (ASCII character 31)
tell application "Music"
  if player state is playing or player state is paused then
    set t to name of current track
    set a to artist of current track
    set al to album of current track
    set durMs to (round ((duration of current track) * 1000))   -- Music's native unit is seconds
    set posMs to (round (player position * 1000))
    set st to player state as string
    return t & sep & a & sep & al & sep & (durMs as string) & sep & (posMs as string) & sep & st
  end if
end tell
OSA
}

run_once() {
  local raw="" src=""
  if [ "$(is_running "Spotify")" = "true" ]; then
    raw=$(query_spotify)
    [ -n "$raw" ] && src="spotify"
  fi
  if [ -z "$raw" ] && [ "$(is_running "Music")" = "true" ]; then
    raw=$(query_music)
    [ -n "$raw" ] && src="music"
  fi

  if [ -z "$raw" ]; then
    printf '{"active":false}\n'
    return
  fi

  IFS=$'\x1f' read -r title artist album dur_ms pos_ms status <<< "$raw"
  [ -z "$dur_ms" ] && dur_ms=0
  [ -z "$pos_ms" ] && pos_ms=0
  case "$status" in
    playing) pstatus="Playing" ;;
    paused) pstatus="Paused" ;;
    *) pstatus="Stopped" ;;
  esac

  printf '{"active":true,"appId":"%s","title":"%s","artist":"%s","album":"%s","status":"%s","posMs":%d,"durMs":%d,"thumbB64":""}\n' \
    "$src" "$(esc_json "$title")" "$(esc_json "$artist")" "$(esc_json "$album")" "$pstatus" "$pos_ms" "$dur_ms"
}

while true; do
  run_once
  sleep 2
done
