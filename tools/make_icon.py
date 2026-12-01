# Gahvoria v2: genera el nuevo emblema Prism "G" (grafito y coral + las 11 paletas)
# como iconos del lanzador (legado PNG), capa adaptativa PNG/vectorial XML, monocromo y banner TV.
# Uso: python3 tools/make_icon.py
import math
import os
from PIL import Image, ImageDraw, ImageFilter

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res") + "/"

# Palettes kept in sync with core/Palette.kt (id, dark.bg, dark.bg2, dark.accent, dark.accent2, dark.accent3)
PALETTES = [
    ("grafito",    "#0D0E12", "#1C1D26", "#FF7A6B", "#FFB38A", "#A9B4FF"),
    ("medianoche", "#080B17", "#131A33", "#FFC15E", "#FF9B5E", "#F4D9A8"),
    ("esmeralda",  "#050F0C", "#0D2119", "#3FE0A0", "#A7F3D0", "#E6D6A0"),
    ("vino",       "#12070B", "#2A0F19", "#F5C2A8", "#EE8B7F", "#F8E6CC"),
    ("violeta",    "#0A0717", "#160E33", "#6FE6F5", "#B79CFF", "#FF6FBE"),
    ("oceano",     "#06111A", "#0E2536", "#2FB7FF", "#6EE7E0", "#B4C8FF"),
    ("atardecer",  "#170A14", "#321527", "#FF8A5C", "#FF5F8F", "#FFD08A"),
    ("menta",      "#0A1411", "#162A23", "#9BE7C4", "#D7F5A8", "#F3E2B0"),
    ("sakura",     "#160C14", "#2C1727", "#FF9FC7", "#FFC6A8", "#D6B3FF"),
    ("carbon",     "#0B0B0B", "#1B1A17", "#E5B94C", "#F0D98A", "#C8C8C8"),
    ("hielo",      "#0A1118", "#14212C", "#9FD8FF", "#C9E7FF", "#FFD1E8"),
]


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def grad3(a1, a2, a3, t):
    t = max(0.0, min(1.0, t))
    return lerp(a1, a2, t * 2.0) if t < 0.5 else lerp(a2, a3, (t - 0.5) * 2.0)


# Geometry of the Gahvoria v2 Prism "G" emblem in 108x108 adaptive-icon coordinates:
#  - Bold octagonal-faceted "G" ring spanning 24..84 (centered at 54,54), open on upper-right
#  - Crisp Play-Chevron spark inside the center-right forming the crossbar of the G
G_OUTER = [
    (78.5, 36.0), (68.0, 25.5), (40.0, 25.5), (25.5, 40.0),
    (25.5, 68.0), (40.0, 82.5), (68.0, 82.5), (82.5, 68.0),
    (82.5, 51.0), (60.5, 51.0), (60.5, 61.0), (71.5, 61.0),
    (71.5, 64.5), (63.5, 72.0), (44.5, 72.0), (36.0, 63.5),
    (36.0, 44.5), (44.5, 36.0), (63.5, 36.0), (70.5, 43.0),
]

G_SPARK = [
    (43.5, 46.0), (57.5, 54.0), (43.5, 62.0), (46.5, 54.0),
]

G_SHINE = [
    (40.0, 25.5), (68.0, 25.5), (63.5, 36.0), (44.5, 36.0),
]


def pts_to_path(pts):
    parts = [f"M{pts[0][0]:.2f},{pts[0][1]:.2f}"]
    for x, y in pts[1:]:
        parts.append(f"L{x:.2f},{y:.2f}")
    parts.append("Z")
    return "".join(parts)


def write_vector_fg(pid, bg, a1, a2, a3):
    g_path = pts_to_path(G_OUTER)
    spark_path = pts_to_path(G_SPARK)
    shine_path = pts_to_path(G_SHINE)
    xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="{g_path}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="25.5" android:startY="25.5" android:endX="82.5" android:endY="82.5">
                <item android:offset="0" android:color="#FF{a1.lstrip('#')}"/>
                <item android:offset="0.52" android:color="#FF{a2.lstrip('#')}"/>
                <item android:offset="1" android:color="#FF{a3.lstrip('#')}"/>
            </gradient>
        </aapt:attr>
    </path>
    <path android:fillColor="#38FFFFFF" android:pathData="{shine_path}"/>
    <path android:fillColor="#FF{a1.lstrip('#')}" android:pathData="{spark_path}"/>
</vector>
"""
    with open(os.path.join(RES, "drawable", f"ic_fg_{pid}.xml"), "w", encoding="utf-8") as f:
        f.write(xml)


def render_bg(size, c0, c1, accent):
    img = Image.new("RGBA", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = (x * 0.65 + y * 0.85) / (1.5 * size)
            base = lerp(c0, c1, max(0.0, min(1.0, t)))
            dx = (x - size * 0.78) / (size * 0.75)
            dy = (y - size * 0.18) / (size * 0.75)
            d = math.sqrt(dx * dx + dy * dy)
            glow = max(0.0, 1.0 - d) ** 2 * 0.24
            col = lerp(base, accent, glow)
            px[x, y] = col + (255,)
    return img


def render_emblem(size, a1, a2, a3, mono=False):
    scale = size / 108.0
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    grd = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = grd.load()
    for y in range(size):
        for x in range(size):
            t = ((x + y) / (2.0 * size) - 0.22) / 0.56
            col = (255, 255, 255) if mono else grad3(a1, a2, a3, t)
            px[x, y] = col + (255,)

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).polygon([(x * scale, y * scale) for x, y in G_OUTER], fill=255)
    layer.paste(grd, (0, 0), mask)

    if not mono:
        shine = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        ImageDraw.Draw(shine).polygon([(x * scale, y * scale) for x, y in G_SHINE], fill=(255, 255, 255, 56))
        layer.alpha_composite(shine)

    spark_col = (255, 255, 255, 255) if mono else a1 + (255,)
    ImageDraw.Draw(layer).polygon([(x * scale, y * scale) for x, y in G_SPARK], fill=spark_col)
    return layer


def compose_full(size, c0, c1, a1, a2, a3):
    base = render_bg(size, c0, c1, a1)
    emb = render_emblem(size, a1, a2, a3, mono=False)
    glow = emb.filter(ImageFilter.GaussianBlur(size * 0.045))
    alpha = glow.split()[3].point(lambda v: int(v * 0.42))
    glow.putalpha(alpha)
    base.alpha_composite(glow)
    base.alpha_composite(emb)
    return base


# 1. Regenerate all 11 palette adaptive foreground vectors
for pid, bg, bg2, a1, a2, a3 in PALETTES:
    write_vector_fg(pid, bg, a1, a2, a3)

# 2. Generate default Grafito y coral PNGs (legacy mipmaps, adaptive fg/monochrome, TV banner)
_, g_bg, g_bg2, g_a1, g_a2, g_a3 = PALETTES[0]
c0, c1 = hex_rgb(g_bg), hex_rgb(g_bg2)
a1, a2, a3 = hex_rgb(g_a1), hex_rgb(g_a2), hex_rgb(g_a3)

full = compose_full(1024, c0, c1, a1, a2, a3)
legacy = {"mipmap-mdpi": 48, "mipmap-hdpi": 72, "mipmap-xhdpi": 96, "mipmap-xxhdpi": 144, "mipmap-xxxhdpi": 192}
for folder, px in legacy.items():
    full.resize((px, px), Image.LANCZOS).convert("RGB").save(os.path.join(RES, folder, "ic_launcher.png"))

render_emblem(432, a1, a2, a3, mono=False).save(os.path.join(RES, "drawable-nodpi", "ic_launcher_foreground.png"))
render_emblem(432, a1, a2, a3, mono=True).save(os.path.join(RES, "drawable-nodpi", "ic_launcher_monochrome.png"))

banner = render_bg(320, c0, c1, a1).crop((0, 70, 320, 250))
emb_b = render_emblem(164, a1, a2, a3, mono=False)
banner.alpha_composite(emb_b, ((320 - 164) // 2, (180 - 164) // 2))
banner.convert("RGB").save(os.path.join(RES, "mipmap-xhdpi", "ic_banner.png"))

print("Gahvoria v2 Prism G icons generated OK")
