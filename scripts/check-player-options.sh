#!/usr/bin/env bash
# Run against a phone with the debug APK installed. Pass adb selectors such as -s SERIAL.
# The receiver uses in-memory profiles and draws the same miniature as the editor.
set -euo pipefail
package=com.svartifoss.snfell
directory=files/preview_sweep
keys=album_art_style,album_art_filter,wear_carousel_card_shape,wear_note_cover_shape,wear_chat_cover_shape,wear_metadata_cover_shape
keys+=,wear_note_show_cover,wear_chat_show_cover,wear_metadata_show_cover
keys+=,wear_font,wear_title_font,wear_artist_font,wear_title_font_weight,wear_title_color_mode,wear_artist_color_mode
keys+=,wear_progress_style,wear_edge_progress_visible,wear_internal_progress_visible,wear_show_track_title,wear_show_track_artist
keys+=,wear_show_source_icon,always_show_time,wear_track_time_mode,wear_acoustic_strings,wear_countdown_title_position,wear_countdown_artist_position,wear_countdown_drain

device=(adb "$@")
completion() {
    "${device[@]}" shell run-as "$package" stat -c %y "$directory/options.done" 2>/dev/null || true
}
previous=$(completion)
"${device[@]}" shell am broadcast -n "$package/.debug.PreviewSweepReceiver" \
    --es mode options --es keys "$keys" --ei cap 3 --es with album_art_style=cover
for attempt in {1..180}; do
    sleep 3
    current=$(completion)
    if [[ -n "$current" && "$current" != "$previous" ]]; then
        "${device[@]}" exec-out run-as "$package" cat "$directory/options-with.tsv" |
            awk -F '\t' -v keys="$keys" '
            NR == 1 { expected = split(keys, list, ","); next }
            { seen[$2]++; if ($12 != "") { print $2, $3, $12; failed = 1 } }
            END {
                for (face in seen) if (seen[face] != expected) {
                    print face, "incomplete run", seen[face], "of", expected; failed = 1
                }
                print NR - 1, "layout and option pairs checked"
                exit failed || NR < 2
            }'
        exit 0
    fi
done
echo "Timed out waiting for the preview sweep" >&2
exit 1
