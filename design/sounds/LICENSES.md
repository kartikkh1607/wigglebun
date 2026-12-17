# Sound licences

| File (`app/src/main/res/raw`) | Source | Licence |
|---|---|---|
| `bun_chirp_1..3.ogg`, `celebrate.ogg`, `sparks.ogg` | Synthesised by `generate_sounds.py` (style A) | Own work, ours to ship |
| `celebrate_2.ogg`, `celebrate_3.ogg`, `sigh.ogg` | Synthesised by `generate_sounds.py` (`celebrate_variant`, `sigh`) | Own work, ours to ship |
| `reminder_chirp.ogg` (break reminder notifications) | Synthesised by `generate_sounds.py` (`reminder_chirp`) | Own work, ours to ship |
| `tap_soft.ogg`, `toggle.ogg`, `break_start.ogg`, `success.ogg` | **Placeholders** synthesised by `generate_sounds.py` | Own work, ours to ship |
| `step_pop.ogg` (break session step change) | **Placeholder** synthesised by `generate_sounds.py` (`python generate_sounds.py step_pop`) | Own work, ours to ship |

Planned: replace the four placeholders with Kenney "Interface Sounds" (CC0, <https://kenney.nl/assets/interface-sounds>)
via `prepare_kenney.py` after downloading the pack by hand (the site returns 403 to scripted downloads).
When that is done, update the rows above to "Kenney Interface Sounds, `<original file>`, CC0 1.0" (no attribution needed).

`design/sounds/candidates/` holds three styles (A, B, C) of the chirps, celebrate and sparks for listening; unused ones are not shipped.
