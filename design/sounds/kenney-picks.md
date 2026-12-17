# Kenney sounds: what B1 needs

B1 (replace the placeholder sounds and add new sound moments with Kenney CC0 sounds) is waiting on
the Kenney files. Put them in `design/sounds/kenney/`, the folder that `prepare_kenney.py` reads.
Nothing is downloaded by a script or taken from any other source.

**Source:** Kenney "Interface Sounds" (CC0), <https://kenney.nl/assets/interface-sounds>. The site
refuses scripted downloads, so download and unzip it by hand. Kenney's other CC0 packs (e.g.
"UI Audio", "Digital Audio") are fine too if a pick fits better.

| Moment | What to pick | Becomes `res/raw/` | Length |
|---|---|---|---|
| Primary buttons | a soft click | `tap_soft.ogg` (replaces placeholder) | < 1 s |
| Switches | a switch click | `toggle.ogg` (replaces placeholder) | < 1 s |
| Break starts | a short rising tone | `break_start.ogg` (replaces placeholder) | < 1 s |
| Each break step | a soft pop | `step_pop.ogg` (replaces the own-made one from A3) | < 1 s |
| Pet adopted / accessory bought | a short happy jingle | `success.ogg` (replaces placeholder) | < 3 s |
| Streak milestones 3/7/14/30 (once each) | a longer jingle | `streak_milestone.ogg` (new) | < 3 s |

Either drop the whole unzipped pack into `design/sounds/kenney/` (and say which file is which, or
let Claude choose by listening to the waveforms and lengths), or drop just the six picks named after
the `res/raw` name they become (`tap_soft.ogg`, …).

Each one is then made mono, 44.1 kHz, with the leading silence trimmed and the loudness matched
(`prepare_kenney.py`), and gets its row in `LICENSES.md` (source, original file name, CC0).
