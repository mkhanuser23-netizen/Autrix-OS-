"""Renders the AUTRIX promo video from real app screens.

    AUTRIX_AD_SHOTS=1 ./gradlew :app:testDebugUnitTest --tests com.autrix.CockpitScreenshotTest
    python3 docs/promo/make_promo.py            # 16:9, 1920x1080 -> docs/promo/autrix-promo.mp4
    python3 docs/promo/make_promo.py --vertical # 9:16, 1080x1920 -> docs/promo/autrix-promo-vertical.mp4

The screens are rendered by the app's own UI code. Media, weather and vehicle values in them are
sample/demo data, and the video says so on screen. Motion eases in and out with no overshoot,
matching the app. The soundtrack is generated here (sine-wave pad), so there is nothing to license.
"""
import math
import os
import random
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SHOTS = os.path.join(ROOT, "app", "build", "screenshots")
VERTICAL = "--vertical" in sys.argv
W, H = (1080, 1920) if VERTICAL else (1920, 1080)
FPS = 30
OUT = os.path.join(ROOT, "docs", "promo", "autrix-promo-vertical.mp4" if VERTICAL else "autrix-promo.mp4")

NAVY, DEEP, BLUE, CYAN, ICE = (7, 19, 33), (16, 43, 67), (22, 119, 184), (85, 216, 255), (233, 246, 255)
MUTED = (150, 178, 200)
AMBER = (240, 180, 80)

GROTESK = os.path.join(ROOT, "core", "design", "src", "main", "res", "font", "space_grotesk.ttf")
INTER = "/usr/share/fonts/opentype/inter/Inter-{}.otf"


def grotesk(size, weight=700):
    f = ImageFont.truetype(GROTESK, size)
    f.set_variation_by_axes([weight])
    return f


def inter(size, style="Regular"):
    return ImageFont.truetype(INTER.format(style), size)


def ease(t):  # smooth in-out, never overshoots
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def fade(t, start, end, edge=0.5):
    """1 inside [start, end], easing to 0 over `edge` seconds at both ends."""
    return ease((t - start) / edge) * ease((end - t) / edge)


# ---------- background: navy gradient, star field, horizon glow (like the app) ----------
def make_background():
    bg = Image.new("RGB", (W, H), NAVY)
    d = ImageDraw.Draw(bg)
    for y in range(H):
        k = y / H
        c = tuple(int(NAVY[i] + (DEEP[i] - NAVY[i]) * k * 0.9) for i in range(3))
        d.line([(0, y), (W, y)], fill=c)
    rnd = random.Random(7)
    for _ in range(int(W * H / 9000)):
        x, y = rnd.randrange(W), rnd.randrange(int(H * 0.8))
        b = rnd.randint(60, 200)
        r = rnd.choice([1, 1, 1, 2])
        d.ellipse([x, y, x + r, y + r], fill=(b, b + 20 if b < 235 else 255, 255))
    glow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(glow).ellipse([-W * 0.2, H * 0.78, W * 1.2, H * 1.25], fill=120)
    glow = glow.filter(ImageFilter.GaussianBlur(H // 10))
    bg = Image.composite(Image.new("RGB", (W, H), BLUE), bg, glow.point(lambda v: v * 0.55))
    return bg


BG = make_background()


def load(name):
    return Image.open(os.path.join(SHOTS, name + ".png")).convert("RGB")


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, img.width - 1, img.height - 1], radius, fill=255)
    return mask


SCREEN_CACHE = {}


def screen_layer(name, width):
    """Screenshot as a rounded 'display' with a cyan glow, cached per size."""
    key = (name, width)
    if key not in SCREEN_CACHE:
        img = load(name)
        h = int(img.height * width / img.width)
        img = img.resize((width, h), Image.LANCZOS)
        radius = max(12, width // 60)
        pad = width // 12
        canvas = Image.new("RGBA", (width + 2 * pad, h + 2 * pad), (0, 0, 0, 0))
        glow = Image.new("L", canvas.size, 0)
        ImageDraw.Draw(glow).rounded_rectangle([pad, pad, pad + width, pad + h], radius, fill=150)
        glow = glow.filter(ImageFilter.GaussianBlur(pad // 2.5))
        canvas.paste(Image.new("RGBA", canvas.size, CYAN + (255,)), (0, 0), glow.point(lambda v: v * 0.45))
        bezel = Image.new("RGBA", (width + 8, h + 8), (20, 34, 48, 255))
        canvas.paste(bezel, (pad - 4, pad - 4), rounded(bezel, radius + 4))
        canvas.paste(img, (pad, pad), rounded(img, radius))
        SCREEN_CACHE[key] = (canvas, pad)
    return SCREEN_CACHE[key]


def place(frame, layer, cx, cy, scale, alpha):
    canvas, _ = layer
    if alpha <= 0:
        return
    w, h = int(canvas.width * scale), int(canvas.height * scale)
    img = canvas.resize((w, h), Image.BILINEAR) if abs(scale - 1) > 1e-3 else canvas
    a = img.split()[3].point(lambda v: int(v * alpha))
    frame.paste(img, (int(cx - w / 2), int(cy - h / 2)), a)


def text(frame, xy, s, font, color, alpha, anchor="la", spacing=0):
    if alpha <= 0:
        return
    layer = Image.new("RGBA", frame.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    if spacing:
        x, y = xy
        total = sum(d.textlength(ch, font=font) for ch in s) + spacing * (len(s) - 1)
        if anchor[0] == "m":
            x -= total / 2
        for ch in s:
            col = CYAN if (s == "AUTRIX" and ch == "X") else color
            d.text((x, y), ch, font=font, fill=col + (int(255 * alpha),), anchor="l" + anchor[1])
            x += d.textlength(ch, font=font) + spacing
    else:
        d.text(xy, s, font=font, fill=color + (int(255 * alpha),), anchor=anchor)
    frame.alpha_composite(layer)


def wrap(s, font, max_w):
    d = ImageDraw.Draw(Image.new("L", (1, 1)))
    lines, cur = [], ""
    for word in s.split():
        trial = (cur + " " + word).strip()
        if d.textlength(trial, font=font) <= max_w or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = word
    return lines + ([cur] if cur else [])


# ---------- scenes ----------
S = W / 1920 if not VERTICAL else 1.2  # type scale (vertical is read on phones: larger)
CAPTION_Y = int(H * (0.66 if VERTICAL else 0.86))


def caption(frame, t, start, end, title, sub=None):
    a = fade(t, start + 0.25, end - 0.1, 0.45)
    rise = (1 - ease((t - start - 0.25) / 0.6)) * 18
    if VERTICAL:
        tf, sf = grotesk(int(56 * S)), inter(int(30 * S))
        y = CAPTION_Y + rise
        for line in wrap(title, tf, W * 0.88):
            text(frame, (W / 2, y), line, tf, ICE, a, "mm")
            y += int(66 * S)
        y += int(8 * S)
        for line in wrap(sub or "", sf, W * 0.86):
            text(frame, (W / 2, y), line, sf, MUTED, a, "mm")
            y += int(42 * S)
    else:
        text(frame, (W / 2, CAPTION_Y + rise), title, grotesk(int(54 * S)), ICE, a, "mm")
        if sub:
            text(frame, (W / 2, CAPTION_Y + rise + int(56 * S)), sub, inter(int(28 * S)), MUTED, a, "mm")


FOOTNOTE = "Screens rendered from the AUTRIX app. Media, weather and vehicle values are sample or labelled demo data."


def footnote(frame, t, start, end):
    f = inter(max(16, int(17 * S)))
    lines = wrap(FOOTNOTE, f, W * 0.9)
    for i, line in enumerate(lines):
        y = H - int(26 * S) - (len(lines) - 1 - i) * int(24 * S)
        text(frame, (W / 2, y), line, f, (110, 135, 155), 0.9 * fade(t, start, end, 0.4), "mm")


def device_scene(name, start, end, title, sub, zoom=(1.0, 1.05), pan=(0, 0)):
    def draw(frame, t):
        a = fade(t, start, end, 0.6)
        if a <= 0:
            return
        k = ease((t - start) / (end - start))
        width = int(W * (0.92 if VERTICAL else 0.70)) if load(name).width > load(name).height else int(W * 0.46)
        layer = screen_layer(name, width)
        scale = zoom[0] + (zoom[1] - zoom[0]) * k
        cy = H * (0.40 if VERTICAL else 0.43)
        place(frame, layer, W / 2 + pan[0] * k, cy + pan[1] * k, scale, a)
        caption(frame, t, start, end, title, sub)
        footnote(frame, t, start, end)
    return start, end, draw


def title_scene(start, end):
    def draw(frame, t):
        a = fade(t, start, end, 0.7)
        k = ease((t - start) / 1.4)
        text(frame, (W / 2, H / 2 - int(40 * S) + (1 - k) * 12), "AUTRIX", grotesk(int(150 * S)), ICE, a, "mm", spacing=int(36 * S))
        text(frame, (W / 2, H / 2 + int(70 * S)), "AUTOMOTIVE INTELLIGENCE SYSTEM", grotesk(int(26 * S), 500), MUTED, a * ease((t - start - 0.6) / 0.8), "mm", spacing=int(6 * S))
        line = ease((t - start - 0.3) / 1.2)
        if a > 0 and line > 0:
            layer = Image.new("RGBA", frame.size, (0, 0, 0, 0))
            half = int(W * 0.18 * line)
            ImageDraw.Draw(layer).line([(W / 2 - half, H / 2 + int(122 * S)), (W / 2 + half, H / 2 + int(122 * S))], fill=CYAN + (int(200 * a),), width=max(2, int(3 * S)))
            frame.alpha_composite(layer)
    return start, end, draw


def orientation_scene(start, end):
    def draw(frame, t):
        a = fade(t, start, end, 0.6)
        if a <= 0:
            return
        k = ease((t - start) / 1.6)
        if VERTICAL:
            place(frame, screen_layer("ad-portrait", int(W * 0.40)), W / 2, H * 0.34, 1.0, a)
        else:
            land = screen_layer("ad-home-night", int(W * 0.46))
            port = screen_layer("ad-portrait", int(W * 0.17))
            place(frame, land, W * 0.40 - (1 - k) * 40, H * 0.43, 1.0, a)
            place(frame, port, W * 0.76 + (1 - k) * 40, H * 0.43, 1.0, a)
        caption(frame, t, start, end, "Landscape or portrait.", "Big screens or small: the layout adapts, with nothing cut off.")
        footnote(frame, t, start, end)
    return start, end, draw


def safety_scene(start, end):
    items = [
        ("Big touch targets", "Every control is at least 48dp"),
        ("No video while driving", "Audio only on the road"),
        ("Read-only OBD-II", "It reads engine data and never changes anything"),
        ("Never invents data", "No fake speed, fuel or weather"),
    ]

    def draw(frame, t):
        a = fade(t, start, end, 0.6)
        if a <= 0:
            return
        text(frame, (W / 2, H * (0.22 if VERTICAL else 0.2)), "Designed for driving", grotesk(int(64 * S)), ICE, a, "mm")
        for i, (head, body) in enumerate(items):
            ai = a * ease((t - start - 0.35 - i * 0.3) / 0.5)
            if VERTICAL:
                x, y = W * 0.1, H * 0.32 + i * int(150 * S)
            else:
                x, y = W * (0.14 + 0.37 * (i % 2)), H * (0.38 + 0.24 * (i // 2))
            layer = Image.new("RGBA", frame.size, (0, 0, 0, 0))
            r = int(10 * S)
            ImageDraw.Draw(layer).ellipse([x - r, y - r + int(6 * S), x + r, y + r + int(6 * S)], fill=CYAN + (int(255 * ai),))
            frame.alpha_composite(layer)
            text(frame, (x + int(34 * S), y - int(14 * S)), head, grotesk(int(40 * S), 600), ICE, ai)
            bf = inter(int(26 * S))
            for j, line in enumerate(wrap(body, bf, W - x - int(60 * S))):
                text(frame, (x + int(34 * S), y + int(40 * S) + j * int(34 * S)), line, bf, MUTED, ai)
    return start, end, draw


def end_scene(start, end):
    def draw(frame, t):
        a = fade(t, start, end + 1, 0.7)
        text(frame, (W / 2, H / 2 - int(90 * S)), "AUTRIX", grotesk(int(120 * S)), ICE, a, "mm", spacing=int(30 * S))
        text(frame, (W / 2, H / 2 + int(20 * S)), "Built for the road. Safe by design.", grotesk(int(44 * S), 500), ICE, a * ease((t - start - 0.4) / 0.6), "mm")
        b = a * ease((t - start - 0.9) / 0.6)
        f = inter(int(26 * S))
        lines = wrap("Android launcher for car head units · free test build on GitHub", f, W * 0.88)
        for i, line in enumerate(lines):
            text(frame, (W / 2, H / 2 + int(110 * S) + i * int(36 * S)), line, f, MUTED, b, "mm")
        text(frame, (W / 2, H / 2 + int(160 * S) + (len(lines) - 1) * int(36 * S)), "github.com/mkhanuser23-netizen/Autrix-OS-", inter(int(26 * S) if not VERTICAL else int(22 * S), "Medium"), CYAN, b, "mm")
    return start, end, draw


SCENES = [
    title_scene(0.0, 3.6),
    device_scene("ad-home-night", 3.2, 8.6, "Your car's screen, rebuilt as a cockpit.",
                 "OpenStreetMap maps · speed · weather · music, at a glance", zoom=(1.0, 1.06)),
    device_scene("ad-home-day", 8.2, 12.6, "Night Flight. Day Flight.", "Two themes that switch with a single tap", zoom=(1.04, 1.0)),
    device_scene("ad-media", 12.2, 16.6, "Your music, from any app.", "Track, artwork and controls, without opening the app", zoom=(1.0, 1.05)),
    device_scene("ad-vehicle", 16.2, 20.8, "Live engine data over OBD-II.",
                 "With an ELM327 Bluetooth adapter. Read-only; demo data is labelled.", zoom=(1.0, 1.05)),
    device_scene("ad-weather", 20.4, 24.4, "Real weather, never made up.", "Open-Meteo forecasts, with the update time shown", zoom=(1.04, 1.0)),
    orientation_scene(24.0, 28.2),
    safety_scene(27.8, 32.4),
    end_scene(32.0, 37.0),
]
DURATION = 37.0


def render():
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    audio = OUT.replace(".mp4", ".pad.wav")
    # Soft A-major pad with slow swells, fades in and out. Generated, so nothing to license.
    notes = [110.0, 164.81, 220.0, 277.18, 329.63]
    expr = "+".join(f"{0.11 / (i + 1) ** 0.5:.3f}*sin(2*PI*{f}*t)*(0.75+0.25*sin(2*PI*{0.05 + 0.03 * i:.2f}*t))" for i, f in enumerate(notes))
    subprocess.run([
        "ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", f"aevalsrc='{expr}':s=48000:d={DURATION}",
        "-af", f"lowpass=f=1800,aecho=0.8:0.6:60|120:0.25|0.15,afade=t=in:d=2.5,afade=t=out:st={DURATION - 3}:d=3,volume=1.6",
        audio,
    ], check=True)
    enc = subprocess.Popen([
        "ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
        "-i", audio, "-c:v", "libx264", "-preset", "medium", "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart",
        "-c:a", "aac", "-b:a", "160k", "-shortest", OUT,
    ], stdin=subprocess.PIPE)
    base = BG.convert("RGBA")
    for n in range(int(DURATION * FPS)):
        t = n / FPS
        frame = base.copy()
        for start, end, draw in SCENES:
            if start - 0.1 <= t <= end + 1.1:
                draw(frame, t)
        enc.stdin.write(frame.convert("RGB").tobytes())
    enc.stdin.close()
    enc.wait()
    os.remove(audio)
    print("wrote", OUT)


if __name__ == "__main__":
    render()
