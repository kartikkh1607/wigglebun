# Kenney sounds: which file became which

The Kenney "Interface Sounds" pack (CC0) is in `design/sounds/kenney/` (with its `License.txt`).
These picks were turned into `res/raw` files by `prepare_kenney.py` (mono, 44.1 kHz, leading
silence trimmed, loudness matched). Picked by length and by where the sound's energy sits and
how it moves (the brightness of its first and second half), since the files can't be auditioned
here; swap any of them by re-running the script with another file.

| Moment | Kenney file | `res/raw/` | Length after trim |
|---|---|---|---|
| Primary buttons (soft click, low and dull) | `Audio/click_002.ogg` | `tap_soft.ogg` | 0.01 s |
| Switches | `Audio/toggle_001.ogg` | `toggle.ogg` | 0.14 s |
| Break starts (short rising tone) | `Audio/maximize_002.ogg` | `break_start.ogg` | 0.25 s |
| Each break step (soft low pop) | `Audio/drop_002.ogg` | `step_pop.ogg` | 0.19 s |
| Pet adopted / accessory bought / purchase (short happy jingle) | `Audio/confirmation_001.ogg` | `success.ogg` | 0.29 s |
| Streak milestones 3/7/14/30, once each (the pack's longest jingle) | `Audio/confirmation_002.ogg` | `streak_milestone.ogg` (new) | 0.54 s |

Licences: `LICENSES.md`.
