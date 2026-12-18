#!/bin/bash
# Reads "now playing" from whichever MPRIS-compatible player (most Linux media apps:
# browsers, Spotify client, VLC, etc.) is currently playing, via D-Bus, and prints one
# line of JSON per cycle - same contract as the Windows and macOS helpers.
set -u

bus() { gdbus call --session "$@" 2>/dev/null; }

gv_str() {   # pulls a single-quoted string value out of a gdbus GVariant blob
  printf '%s' "$1" | grep -oP "(?<=$2': <)'[^']*'" | head -1 | tr -d "'"
}
gv_strlist_first() {   # xesam:artist is an array of strings - take the first
  printf '%s' "$1" | grep -oP "(?<=$2': <\[)'[^']*'" | head -1 | tr -d "'"
}
gv_int() {   # for a value inside a dict, e.g. 'mpris:length': <int64 185000000>
  printf '%s' "$1" | grep -oP "$2': <(int64|uint64|int32|uint32) \K[0-9]+" | head -1
}
gv_int_bare() {   # for a standalone property reply with no dict wrapper, e.g. (<int64 42000000>,)
  printf '%s' "$1" | grep -oP "<(int64|uint64|int32|uint32) \K[0-9]+" | head -1
}

emit_inactive() { printf '{"active":false}\n'; }

run_once() {
names=$(bus --dest org.freedesktop.DBus --object-path /org/freedesktop/DBus \
  --method org.freedesktop.DBus.ListNames | grep -oP "org\.mpris\.MediaPlayer2\.[^']*")

chosen=""
chosen_status=""
for n in $names; do
  status_raw=$(bus --dest "$n" --object-path /org/mpris/MediaPlayer2 \
    --method org.freedesktop.DBus.Properties.Get org.mpris.MediaPlayer2.Player PlaybackStatus)
  status=$(printf '%s' "$status_raw" | grep -oP "(?<=<')[^']*")
  if [ "$status" = "Playing" ]; then
    chosen="$n"; chosen_status="Playing"; break
  elif [ -z "$chosen" ] && [ -n "$status" ]; then
    chosen="$n"; chosen_status="$status"
  fi
done

if [ -z "$chosen" ]; then
  emit_inactive
else
  meta_raw=$(bus --dest "$chosen" --object-path /org/mpris/MediaPlayer2 \
    --method org.freedesktop.DBus.Properties.Get org.mpris.MediaPlayer2.Player Metadata)
  pos_raw=$(bus --dest "$chosen" --object-path /org/mpris/MediaPlayer2 \
    --method org.freedesktop.DBus.Properties.Get org.mpris.MediaPlayer2.Player Position)

  title=$(gv_str "$meta_raw" "xesam:title")
  artist=$(gv_strlist_first "$meta_raw" "xesam:artist")
  album=$(gv_str "$meta_raw" "xesam:album")
  art_url=$(gv_str "$meta_raw" "mpris:artUrl")
  length_us=$(gv_int "$meta_raw" "mpris:length")
  pos_us=$(gv_int_bare "$pos_raw")
  [ -z "$length_us" ] && length_us=0
  [ -z "$pos_us" ] && pos_us=0
  dur_ms=$(( length_us / 1000 ))
  pos_ms=$(( pos_us / 1000 ))

  thumb_b64=""
  if [ -n "$art_url" ]; then
    if [[ "$art_url" == file://* ]]; then
      path="${art_url#file://}"
      [ -r "$path" ] && thumb_b64=$(base64 -w0 "$path" 2>/dev/null)
    elif [[ "$art_url" == http*://* ]]; then
      thumb_b64=$(curl -s -m 3 --max-filesize 8000000 "$art_url" 2>/dev/null | base64 -w0 2>/dev/null)
    fi
  fi

  # escape for JSON: backslashes and quotes only (titles/artists are plain text in practice)
  esc() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }

  printf '{"active":true,"appId":"%s","title":"%s","artist":"%s","album":"%s","status":"%s","posMs":%d,"durMs":%d,"thumbB64":"%s"}\n' \
    "$(esc "$chosen")" "$(esc "$title")" "$(esc "$artist")" "$(esc "$album")" "$(esc "$chosen_status")" \
    "$pos_ms" "$dur_ms" "$thumb_b64"
fi
}

while true; do
  run_once || emit_inactive
  sleep 2
done
