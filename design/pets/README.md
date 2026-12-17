# Collection pets: Pip, Toast, Nimbus, Chai, Ember, Sprig, Comet

Same system as Bun (`design/bun_pet.svg`): viewBox `0 0 200 210`, same layer names, same face
positions (eyes y 106, cheeks y 118, mouth y 112), same feet (y 192), same pivot (100, 192) for
mood lean, same energy fill: grey `#E9E5DE` silhouette, pet colour clipped from
`fillTop = 36 + (1 - energy) * 160`, 4-unit edge colour at `fillTop` when energy < 1.
Feet are coloured when `fillTop < 185`, arms when `fillTop < 128` (same as Bun).
Feet stay planted in every mood (only the rest leans).

| Pet | Body | Edge | Notes |
|---|---|---|---|
| Pip (bird) | `#9EDCC3` | `#7FC9AC` | 3-feather tuft is part of the silhouette. **Beak replaces the mouth**: closed beak `#F4A261` in every mood except CELEBRATE (open beak). Wing-shaped `arms_side`. |
| Toast (bread) | `#EFC587` | `#DDAF6B` | Extra `crust` layer: the silhouette stroked 12 wide, clipped inside (6-unit band), `#C98F4E`. The crust drains with the fill: grey `#D6CFC4` above `fillTop`, crust colour below. The wide dome hides Bun's raised-arm position, so Toast's `arms_up` come out from the sides (y 118). |
| Nimbus (cloud) | `#C9B8F2` | `#B39FE6` | Silhouette = base + three circles (union). `arms_up` sit lower and wider (y 86). |
| Chai (clay cup) | `#E39A72` | `#CC8158` | Tapering cup + the lip ellipse (union). Deeper cheeks `#E0745A`. Extra `steam` layer above the rim (`#C9BFD3`, stroke 5): three wisps when happy / stretching, at half opacity when tired, none when stiff or asleep, round puffs when celebrating. `arms_up` from the sides (y 86). |
| Ember (flame) | `#F7845E` | `#E5683F` | Teardrop whose tip stops at y 36 (the fill's top, so a full Ember is all colour). Yellow cheeks `#FFD27A`. Extra `flame` core (`#FFC857`, pale `#F1EAE0` once the fill drops below y 96) that flickers while idle and flares (×1.3) when celebrating. Earned by a 14-day streak, never sold. |
| Sprig (radish) | `#F2A7BC` | `#E48CA5` | Round bulb. Deeper cheeks `#E7739A`. Extra `leaves` layer (three ovals above y 42, drawn behind the bulb): above the fill's top, so they drain on their own, blending from `#8CCB7E` to `#D9D4CB` with energy and wilting (each side leaf turns down and out by up to 40° about (100, 42), the middle one half that). `arms_up` from the sides (y 86). |
| Comet (star) | `#8EC5F0` | `#6FAEE3` | Rounded five-point star standing on its lower points; its feet sit under them at x 66 / 134 (y 192 like every pet). Cheeks `#F49AB0`. Extra two-streak `tail` layer streaming off to the upper left (`#CFE6FA`, `#ECE9E3` once the fill drops below the arms), swishing about (74, 76) while idle; four `sparkles` (`#FFC857`) around it when celebrating. `arms_up` from the sides (y 124); the shrug pose's arms move (-12, +10). |

No `ears_inner` on any of them. Cheeks `#F7A58B` (Chai `#E0745A`), ink `#2B2A3A` as Bun.

Per-pet extras (viewBox units):
- Sweat drop (STIFF) start point: Pip (150, 74), Toast (140, 64), Nimbus (160, 80), Chai (150, 72), Ember (150, 78), Sprig (152, 74), Comet (156, 66). Same drop shape as Bun.
- Sleep "z z" first z baseline: Pip (150, 40), Toast (176, 30), Nimbus (150, 32), Chai (160, 30), Ember (150, 40), Sprig (156, 30), Comet (160, 38); second z at (+16, -18).
- `arms_up` ovals for STRETCH / CELEBRATE are in each `<name>_pet.svg` (hidden group `arms_up`).

Files per pet:
- `<name>/<name>_pet.svg`: layered base (happy), the source of truth for PetSpec.
- `<name>/pet_moods/<name>_<mood>.svg`: happy, tired (0.55), stiff (0.18), sleep, celebrate, stretch.
- `<name>/widget_png/<name>_mood_<mood>.png`: 480×504 transparent exports of the SVGs. The app
  does not use these: its widget images (`res/drawable-nodpi/<name>_mood_<mood>.png`) are
  rendered from `PetView` by `WidgetPetImageTest`, as Bun's are (CLAUDE.md §8). Don't copy these
  over them.
- `<name>/previews/<name>_pet.png`.
- `all_moods_preview.png`, `collection_preview.png` (full / tired / locked silhouette): just for looking.
- `generate_pets.py`: regenerates everything (needs `cairosvg`): `python generate_pets.py <out_dir>`.

Break poses: reuse Bun's PoseSpec data. Arm positions in poses may need per-pet offsets
(especially Toast, whose dome covers the area above y ~104). Check every pose per pet in a
screenshot; don't invent new body shapes. In the app these are `PetSpec.poseArmOffsets`, checked
in `app/src/test/screenshots/pet_all_poses_<name>.png`.
