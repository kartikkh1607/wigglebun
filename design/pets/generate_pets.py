"""Generates Pip / Toast / Nimbus / Chai / Ember / Sprig / Comet assets in Bun's layer system (viewBox 0 0 200 210)."""
import cairosvg, os, sys, json
OUT = sys.argv[1]
INK="#2B2A3A"; GREY="#E9E5DE"; CHEEK="#F7A58B"; SWEAT="#7FB8F5"; ZCOL="#B9A3F0"

FEET='<ellipse cx="80" cy="192" rx="13" ry="10"/><ellipse cx="120" cy="192" rx="13" ry="10"/>'
COMET_FEET='<ellipse cx="66" cy="192" rx="13" ry="10"/><ellipse cx="134" cy="192" rx="13" ry="10"/>'
ARMS_SIDE='<ellipse cx="36" cy="132" rx="10" ry="17" transform="rotate(28 36 132)"/><ellipse cx="164" cy="132" rx="10" ry="17" transform="rotate(-28 164 132)"/>'
ARMS_UP='<ellipse cx="44" cy="76" rx="10" ry="19" transform="rotate(-22 44 76)"/><ellipse cx="156" cy="76" rx="10" ry="19" transform="rotate(22 156 76)"/>'
CHEEKS=f'<g id="cheeks" fill="{CHEEK}"><ellipse cx="72" cy="118" rx="9" ry="5.5"/><ellipse cx="128" cy="118" rx="9" ry="5.5"/></g>'

EYES = {
 "dots":  f'<g id="eyes" fill="{INK}"><circle cx="84" cy="106" r="5.5"/><circle cx="116" cy="106" r="5.5"/></g>',
 "flat":  f'<g id="eyes" fill="none" stroke="{INK}" stroke-width="3.6" stroke-linecap="round"><path d="M78 106 L90 106"/><path d="M110 106 L122 106"/></g>',
 "closed":f'<g id="eyes" fill="none" stroke="{INK}" stroke-width="3.6" stroke-linecap="round"><path d="M78 104 Q84 110 90 104"/><path d="M110 104 Q116 110 122 104"/></g>',
 "happy": f'<g id="eyes" fill="none" stroke="{INK}" stroke-width="3.6" stroke-linecap="round"><path d="M78 108 Q84 100 90 108"/><path d="M110 108 Q116 100 122 108"/></g>',
}
MOUTHS = {
 "smile": f'<path id="mouth" d="M96 112 Q100 117 104 112 Z" fill="{INK}" stroke="{INK}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>',
 "flat":  f'<path id="mouth" d="M96 114 L104 114" fill="none" stroke="{INK}" stroke-width="3" stroke-linecap="round"/>',
 "frown": f'<path id="mouth" d="M95 117 Q100 112 105 117" fill="none" stroke="{INK}" stroke-width="3" stroke-linecap="round"/>',
 "sleep": f'<path id="mouth" d="M98 114 Q100 116 102 114" fill="none" stroke="{INK}" stroke-width="3" stroke-linecap="round"/>',
 "open":  f'<path id="mouth" d="M92 111 Q100 125 108 111 Z" fill="{INK}" stroke="{INK}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>',
}
BEAK = "#F4A261"
PIP_MOUTHS = {  # Pip's beak replaces the mouth layer.
 "closed": f'<path id="mouth" d="M92 112 Q100 107 108 112 Q100 123 92 112 Z" fill="{BEAK}"/>',
 "open":   f'<g id="mouth" fill="{BEAK}"><path d="M91 110 Q100 104 109 110 Q100 114 91 110 Z"/><path d="M94 115 Q100 113 106 115 Q100 125 94 115 Z"/></g>',
}
CONFETTI = ('<g id="confetti"><rect x="22" y="38" width="10" height="6" rx="2" fill="#F68A6B" transform="rotate(-25 27 41)"/>'
 '<rect x="168" y="46" width="10" height="6" rx="2" fill="#7FB8F5" transform="rotate(30 173 49)"/><circle cx="18" cy="98" r="5" fill="#7DD3B0"/>'
 '<circle cx="184" cy="104" r="5" fill="#B9A3F0"/><rect x="44" y="14" width="9" height="5" rx="2" fill="#F4A3C0" transform="rotate(20 48 16)"/>'
 '<rect x="148" y="10" width="9" height="5" rx="2" fill="#7DD3B0" transform="rotate(-15 152 12)"/></g>')

PETS = {
 "pip": dict(name="Pip", color="#9EDCC3", edge="#7FC9AC",
   sil='<path d="M100 54 C123 54 137 72 145 94 C155 117 166 133 166 153 C166 178 140 190 100 190 C60 190 34 178 34 153 C34 133 45 117 55 94 C63 72 77 54 100 54 Z"/>'
       '<ellipse cx="100" cy="47" rx="7.5" ry="11"/><ellipse cx="88" cy="52" rx="6.5" ry="10" transform="rotate(-32 88 52)"/><ellipse cx="112" cy="52" rx="6.5" ry="10" transform="rotate(32 112 52)"/>',
   arms_side='<ellipse cx="37" cy="134" rx="9" ry="19" transform="rotate(38 37 134)"/><ellipse cx="163" cy="134" rx="9" ry="19" transform="rotate(-38 163 134)"/>',
   arms_up='<ellipse cx="46" cy="80" rx="9" ry="20" transform="rotate(-28 46 80)"/><ellipse cx="154" cy="80" rx="9" ry="20" transform="rotate(28 154 80)"/>',
   sweat=(150, 74), z=(150, 40)),
 "toast": dict(name="Toast", color="#EFC587", edge="#DDAF6B", crust="#C98F4E", crust_grey="#D6CFC4",
   sil='<path d="M42 104 L42 174 Q42 188 56 188 L144 188 Q158 188 158 174 L158 104 C176 98 182 78 170 60 C158 44 132 38 100 38 C68 38 42 44 30 60 C18 78 24 98 42 104 Z"/>',
   arms_side=ARMS_SIDE,
   # The dome hides Bun's raised-arm position, so Toast raises its arms from the sides.
   arms_up='<ellipse cx="28" cy="118" rx="9" ry="18" transform="rotate(-52 28 118)"/><ellipse cx="172" cy="118" rx="9" ry="18" transform="rotate(52 172 118)"/>',
   sweat=(140, 64), z=(176, 30)),
 "nimbus": dict(name="Nimbus", color="#C9B8F2", edge="#B39FE6",
   sil='<path d="M38 142 C38 110 62 98 100 98 C138 98 162 110 162 142 C162 176 140 190 100 190 C60 190 38 176 38 142 Z"/>'
       '<circle cx="63" cy="104" r="26"/><circle cx="100" cy="74" r="38"/><circle cx="137" cy="104" r="26"/>',
   arms_side=ARMS_SIDE,
   arms_up='<ellipse cx="34" cy="86" rx="10" ry="19" transform="rotate(-30 34 86)"/><ellipse cx="166" cy="86" rx="10" ry="19" transform="rotate(30 166 86)"/>',
   sweat=(160, 80), z=(150, 32)),
 # Chai: a clay kulhad (cup) with a wide lip; deeper cheeks than the others; steam rises from
 # the rim while it's happy (STEAM below), stops when stiff and puffs when celebrating.
 "chai": dict(name="Chai", color="#E39A72", edge="#CC8158", cheek="#E0745A",
   sil='<path d="M40 62 L160 62 L140 176 Q138 188 125 188 L75 188 Q62 188 60 176 Z"/>'
       '<ellipse cx="100" cy="58" rx="66" ry="11"/>',
   arms_side=ARMS_SIDE,
   # The lip sits where Bun's raised arms would start: Chai raises them from the sides, lower down.
   arms_up='<ellipse cx="30" cy="86" rx="10" ry="19" transform="rotate(-32 30 86)"/><ellipse cx="170" cy="86" rx="10" ry="19" transform="rotate(32 170 86)"/>',
   sweat=(150, 72), z=(160, 30)),
 # Ember: a little flame, earned by a 14-day streak (never sold). A teardrop with a pointed tip and
 # a warm yellow core (FLAME_CORE) that flickers while idle and flares when celebrating. Yellow
 # cheeks: the usual blush would vanish on the coral.
 "ember": dict(name="Ember", color="#F7845E", edge="#E5683F", cheek="#FFD27A",
   sil='<path d="M100 36 C114 62 162 88 162 138 C162 172 136 190 100 190 C64 190 38 172 38 138 C38 88 86 62 100 36 Z"/>',
   arms_side=ARMS_SIDE, arms_up=ARMS_UP,
   sweat=(150, 78), z=(150, 40)),
 # Sprig: a pink radish with leafy greens on top (LEAVES). The leaves sit above the fill's top, so
 # they drain on their own: green when full, wilting and greying as energy drops.
 "sprig": dict(name="Sprig", color="#F2A7BC", edge="#E48CA5", cheek="#E7739A",
   sil='<path d="M100 40 C142 40 168 76 166 118 C164 156 136 184 100 186 C64 184 36 156 34 118 C32 76 58 40 100 40 Z"/>',
   arms_side=ARMS_SIDE,
   arms_up='<ellipse cx="34" cy="86" rx="10" ry="19" transform="rotate(-30 34 86)"/><ellipse cx="166" cy="86" rx="10" ry="19" transform="rotate(30 166 86)"/>',
   sweat=(152, 74), z=(156, 30)),
 # Comet: a rounded five-point star standing on its lower points (its feet sit under them,
 # COMET_FEET) with a short two-streak tail streaming off to the upper left (TAIL), which swishes
 # while idle; sparkles (SPARKLES) twinkle around it when celebrating. Arms come out from the sides.
 "comet": dict(name="Comet", color="#8EC5F0", edge="#6FAEE3", cheek="#F49AB0",
   sil='<path d="M108.1 50.8 L121.1 71.4 Q127.0 80.8 137.8 83.5 L161.4 89.5 Q176.1 93.3 166.4 105.0 L150.9 123.6 Q143.7 132.2 144.5 143.3 L146.0 167.6 Q147.0 182.7 132.9 177.1 L110.3 168.1 Q100.0 164.0 89.7 168.1 L67.1 177.1 Q53.0 182.7 54.0 167.6 L55.5 143.3 Q56.3 132.2 49.1 123.6 L33.6 105.0 Q23.9 93.3 38.6 89.5 L62.2 83.5 Q73.0 80.8 78.9 71.4 L91.9 50.8 Q100.0 38.0 108.1 50.8 Z"/>',
   arms_side=ARMS_SIDE,
   arms_up='<ellipse cx="26" cy="124" rx="9" ry="18" transform="rotate(-52 26 124)"/><ellipse cx="174" cy="124" rx="9" ry="18" transform="rotate(52 174 124)"/>',
   feet=COMET_FEET, sweat=(156, 66), z=(160, 38)),
}
TAIL = '<path d="M80 68 Q58 44 30 26 Q22 22 26 32 Q44 54 70 78 Z M66 80 Q44 64 18 56 Q10 54 16 62 Q36 76 60 88 Z"/>'
TAIL_COLOR, TAIL_DRAINED = "#CFE6FA", "#ECE9E3"
SPARKLE = 'M0 -9 Q1.5 -1.5 9 0 Q1.5 1.5 0 9 Q-1.5 1.5 -9 0 Q-1.5 -1.5 0 -9 Z'
SPARKLES = [(28, 58, 1.0), (172, 46, 0.8), (182, 150, 0.9), (18, 154, 0.7)]
def sparkles_svg():
    return '<g id="sparkles" fill="#FFC857">' + "".join(f'<path d="{SPARKLE}" transform="translate({x} {y}) scale({k})"/>' for x, y, k in SPARKLES) + '</g>' 
LEAF_COLOR, LEAF_DRAINED = "#8CCB7E", "#D9D4CB"
LEAVES = [(84, 26, 8, 17, -32), (100, 20, 8.5, 19, 0), (116, 26, 8, 17, 32)]  # cx, cy, rx, ry, rotation
LEAF_BASE = (100, 42)
LEAF_WILT = 40  # degrees each side leaf droops at energy 0 (the middle one half that)
def leaves_svg(energy):
    def mix(a, b, t):
        a, b = [int(a[i:i+2], 16) for i in (1, 3, 5)], [int(b[i:i+2], 16) for i in (1, 3, 5)]
        return "#" + "".join(f"{round(x + (y - x) * t):02X}" for x, y in zip(a, b))
    col = mix(LEAF_DRAINED, LEAF_COLOR, energy)
    out = [f'<g id="leaves" fill="{col}">']
    for cx, cy, rx, ry, rot in LEAVES:
        side = -1 if cx < 100 else (1 if cx > 100 else 0)
        wilt = (1 - energy) * LEAF_WILT * (side if side else 0.5)
        out.append(f'<g transform="rotate({wilt:.1f} {LEAF_BASE[0]} {LEAF_BASE[1]})"><ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" transform="rotate({rot} {cx} {cy})"/></g>')
    out.append('</g>')
    return "".join(out)
FLAME_CORE = '<path d="M100 52 C107 64 118 72 117 83 C116 92 108 97 100 97 C92 97 84 92 83 83 C82 72 93 64 100 52 Z"/>'
FLAME_COLOR, FLAME_DRAINED = "#FFC857", "#F1EAE0"
STEAM_COLOR = "#C9BFD3"
STEAM = ('<g id="steam" fill="none" stroke="' + STEAM_COLOR + '" stroke-width="5" stroke-linecap="round">'
         '<path d="M78 42 C72 34 84 28 78 18"/><path d="M100 38 C94 28 106 22 100 10"/><path d="M122 42 C116 34 128 28 122 18"/></g>')
STEAM_PUFFS = ('<g id="steam" fill="' + STEAM_COLOR + '"><circle cx="78" cy="30" r="8"/><circle cx="100" cy="20" r="11"/>'
               '<circle cx="122" cy="30" r="8"/><circle cx="90" cy="8" r="5"/><circle cx="112" cy="6" r="5"/></g>')
STEAM_MOODS = {"happy": STEAM, "tired": STEAM.replace('<g id="steam"', '<g id="steam" opacity="0.5"'), "stretch": STEAM, "celebrate": STEAM_PUFFS}

MOODS = {  # energy, lean (deg, around the feet), eyes, mouth, arms, extra
 "happy":     dict(energy=1.0,  lean=0,  eyes="dots",   mouth="smile", arms="side"),
 "tired":     dict(energy=0.55, lean=2,  eyes="flat",   mouth="flat",  arms="side"),
 "stiff":     dict(energy=0.18, lean=7,  eyes="flat",   mouth="frown", arms="side", sweat=True),
 "sleep":     dict(energy=1.0,  lean=0,  eyes="closed", mouth="sleep", arms="side", z=True),
 "celebrate": dict(energy=1.0,  lean=-4, eyes="happy",  mouth="open",  arms="up",   confetti=True),
 "stretch":   dict(energy=1.0,  lean=0,  eyes="happy",  mouth="smile", arms="up"),
}

def crust_layers(p, fill_top, full):
    band = p["sil"].replace('<path ', '<path fill="none" stroke-width="12" stroke-linejoin="round" ')
    if full:
        return f'<g id="crust" clip-path="url(#sil)" stroke="{p["crust"]}">{band}</g>'
    return (f'<g id="crust_drained" clip-path="url(#sil)" stroke="{p["crust_grey"]}">{band}</g>'
            f'<g id="crust" clip-path="url(#filled)"><g clip-path="url(#sil)" stroke="{p["crust"]}">{band}</g></g>')

def mood_svg(key, mood):
    p, m = PETS[key], MOODS[mood]
    fill_top = round(36 + (1 - m["energy"]) * 160, 1)
    feet = p["color"] if fill_top < 185 else GREY
    arms_col = p["color"] if fill_top < 128 else GREY
    arms = p["arms_up"] if m["arms"] == "up" else p["arms_side"]
    s = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 210" width="400" height="420">',
         f'<defs><clipPath id="sil">{p["sil"]}</clipPath><clipPath id="filled"><rect y="{fill_top}" width="200" height="210"/></clipPath></defs>']
    if m.get("confetti"): s.append(CONFETTI)
    if key == "comet" and mood == "celebrate": s.append(sparkles_svg())
    # Feet stay planted; everything else leans around (100, 192).
    s.append(f'<g id="feet" fill="{feet}">{p.get("feet", FEET)}</g>')
    s.append(f'<g transform="rotate({m["lean"]} 100 192)">')
    if key == "sprig": s.append(leaves_svg(m["energy"]))
    if key == "comet":
        tail_col = TAIL_COLOR if fill_top < 128 else TAIL_DRAINED
        s.append(f'<g id="tail" fill="{tail_col}">{TAIL}</g>')
    s.append(f'<g id="arms_{m["arms"]}" fill="{arms_col}">{arms}</g>')
    s.append(f'<g id="silhouette" clip-path="url(#sil)"><rect width="200" height="210" fill="{GREY}"/>'
             f'<rect y="{fill_top}" width="200" height="210" fill="{p["color"]}"/>')
    if m["energy"] < 1: s.append(f'<rect y="{fill_top}" width="200" height="4" fill="{p["edge"]}"/>')
    s.append('</g>')
    if "crust" in p: s.append(crust_layers(p, fill_top, m["energy"] >= 1))
    if key == "chai" and mood in STEAM_MOODS: s.append(STEAM_MOODS[mood])
    if key == "ember":
        core = FLAME_COLOR if fill_top < 96 else FLAME_DRAINED
        flare = ' transform="translate(100 96) scale(1.3) translate(-100 -96)"' if mood == "celebrate" else ""
        s.append(f'<g id="flame" fill="{core}"{flare}>{FLAME_CORE}</g>')
    s.append(EYES[m["eyes"]]); s.append(CHEEKS.replace(CHEEK, p.get("cheek", CHEEK)))
    if key == "pip": s.append(PIP_MOUTHS["open" if m["mouth"] == "open" else "closed"])
    else: s.append(MOUTHS[m["mouth"]])
    if m.get("sweat"):
        x, y = p["sweat"]; s.append(f'<path id="sweat" d="M{x} {y} Q{x-7} {y+13} {x} {y+18} Q{x+7} {y+13} {x} {y} Z" fill="{SWEAT}"/>')
    s.append('</g>')
    if m.get("z"):
        x, y = p["z"]
        s.append(f'<g id="zzz" fill="{ZCOL}" font-family="sans-serif" font-weight="700"><text x="{x}" y="{y}" font-size="24">z</text><text x="{x+16}" y="{y-18}" font-size="16">z</text></g>')
    s.append('</svg>')
    return "".join(s)

def base_svg(key):
    p = PETS[key]
    s = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 210" width="400" height="420">',
         f'<!-- Wigglebun pet "{p["name"]}". Same layer system as bun_pet.svg. Fill: draw #silhouette grey {GREY}, clip to it, '
         f'draw {p["color"]} from fillTop = 36 + (1 - energy) * 160 down, 4-unit edge {p["edge"]} at fillTop. -->',
         f'<g id="feet" fill="{p["color"]}">{p.get("feet", FEET)}</g>',
         f'<g id="arms_side" fill="{p["color"]}">{p["arms_side"]}</g>',
         f'<g id="arms_up" fill="{p["color"]}" display="none">{p["arms_up"]}</g>',
         f'<g id="silhouette" fill="{p["color"]}">{p["sil"]}</g>']
    if "crust" in p:
        band = p["sil"].replace('<path ', '<path fill="none" stroke-width="12" stroke-linejoin="round" ')
        s.append(f'<defs><clipPath id="sil">{p["sil"]}</clipPath></defs><g id="crust" clip-path="url(#sil)" stroke="{p["crust"]}">{band}</g>')
    if key == "chai": s.append(STEAM)
    if key == "ember": s.append(f'<g id="flame" fill="{FLAME_COLOR}">{FLAME_CORE}</g>')
    if key == "sprig": s.insert(3, leaves_svg(1.0))
    if key == "comet": s.insert(3, f'<g id="tail" fill="{TAIL_COLOR}">{TAIL}</g>')
    s.append(EYES["dots"]); s.append(CHEEKS.replace(CHEEK, p.get("cheek", CHEEK)))
    s.append(PIP_MOUTHS["closed"] if key == "pip" else MOUTHS["smile"])
    s.append('</svg>')
    return "".join(s)

for key in PETS:
    d = f"{OUT}/{key}"; os.makedirs(f"{d}/pet_moods", exist_ok=True); os.makedirs(f"{d}/widget_png", exist_ok=True); os.makedirs(f"{d}/previews", exist_ok=True)
    open(f"{d}/{key}_pet.svg", "w").write(base_svg(key))
    cairosvg.svg2png(bytestring=base_svg(key).encode(), write_to=f"{d}/previews/{key}_pet.png", output_width=400, output_height=420)
    for mood in MOODS:
        svg = mood_svg(key, mood)
        widget_mood = "sleep" if mood == "sleep" else mood
        open(f"{d}/pet_moods/{key}_{mood}.svg", "w").write(svg)
        cairosvg.svg2png(bytestring=svg.encode(), write_to=f"{d}/widget_png/{key}_mood_{widget_mood}.png", output_width=480, output_height=504)
json.dump({k: {kk: vv for kk, vv in v.items() if kk not in ("sil", "arms_side", "arms_up")} for k, v in PETS.items()}, open(f"{OUT}/pets_meta.json", "w"), indent=2)
