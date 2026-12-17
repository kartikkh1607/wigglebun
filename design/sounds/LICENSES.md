# Sound licences

| File (`app/src/main/res/raw`) | Source | Licence |
|---|---|---|
| `bun_chirp_1..3.ogg`, `celebrate.ogg`, `sparks.ogg` | Synthesised by `generate_sounds.py` (style A) | Own work, ours to ship |
| `celebrate_2.ogg`, `celebrate_3.ogg`, `sigh.ogg` | Synthesised by `generate_sounds.py` (`celebrate_variant`, `sigh`) | Own work, ours to ship |
| `reminder_chirp.ogg` (break reminder notifications) | Synthesised by `generate_sounds.py` (`reminder_chirp`) | Own work, ours to ship |
| `tap_soft.ogg` (primary buttons) | Kenney Interface Sounds, `click_002.ogg` | CC0 1.0 |
| `toggle.ogg` (switches) | Kenney Interface Sounds, `toggle_001.ogg` | CC0 1.0 |
| `break_start.ogg` (a break session starts) | Kenney Interface Sounds, `maximize_002.ogg` | CC0 1.0 |
| `step_pop.ogg` (break session step change) | Kenney Interface Sounds, `drop_002.ogg` | CC0 1.0 |
| `success.ogg` (pet adopted, accessory bought, purchase confirmed) | Kenney Interface Sounds, `confirmation_001.ogg` | CC0 1.0 |
| `streak_milestone.ogg` (a 3 / 7 / 14 / 30-day streak milestone is paid) | Kenney Interface Sounds, `confirmation_002.ogg` | CC0 1.0 |

The Kenney rows come from Kenney "Interface Sounds" 1.0 (<https://kenney.nl/assets/interface-sounds>,
CC0 1.0, no attribution needed). The unzipped pack, with its own `License.txt`, is kept in
`design/sounds/kenney/` (added by hand, since the site refuses scripted downloads). Each file was
made mono at 44.1 kHz, its leading silence trimmed and its loudness matched by `prepare_kenney.py`:

    python3 design/sounds/prepare_kenney.py design/sounds/kenney tap_soft=Audio/click_002.ogg \
      toggle=Audio/toggle_001.ogg break_start=Audio/maximize_002.ogg step_pop=Audio/drop_002.ogg \
      success=Audio/confirmation_001.ogg streak_milestone=Audio/confirmation_002.ogg

`design/sounds/candidates/` holds three styles (A, B, C) of the chirps, celebrate and sparks for listening; unused ones are not shipped.
