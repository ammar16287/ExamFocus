"""Render Google Play Store graphics for ExamFocus.

Builds HTML for each asset and screenshots it with headless Microsoft Edge
(or Chrome), then flattens to RGB PNG (Play rejects alpha on feature graphics).

Usage (from repo root):
    python play-store/tools/render_assets.py
Inputs:  play-store/screenshots/raw/*.png  (1080x2400 device captures)
Outputs: play-store/icon-512.png
         play-store/feature-graphic-1024x500.png
         play-store/screenshots/phone/*.png  (1080x1920, 9:16)
"""
import os
import pathlib
import subprocess
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[1]
RAW = ROOT / "screenshots" / "raw"
PHONE = ROOT / "screenshots" / "phone"

BROWSERS = [
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
]

# The logo mark, drawn on a 108x108 canvas (same geometry as res/drawable/ic_logo.xml)
MARK = """
<circle cx="54" cy="54" r="22" fill="none" stroke="#fff" stroke-opacity="0.33" stroke-width="5"/>
<path d="M54,32 A22,22 0 1,1 34.95,43" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round"/>
<circle cx="34.95" cy="43" r="3.6" fill="#FBBF24"/>
<path d="M53,50 C49.5,47.6 45.5,46.6 41.5,47 L41.5,59.5 C45.5,59.1 49.5,60.1 53,62.5 Z" fill="#fff"/>
<path d="M55,50 C58.5,47.6 62.5,46.6 66.5,47 L66.5,59.5 C62.5,59.1 58.5,60.1 55,62.5 Z" fill="#fff"/>
"""

BASE_CSS = """
* { margin: 0; padding: 0; box-sizing: border-box; }
html, body { width: 100%; height: 100%; overflow: hidden; }
body { font-family: 'Segoe UI', Roboto, Arial, sans-serif;
       background: linear-gradient(135deg, #4F46E5 0%, #7C3AED 100%); color: #fff; }
"""


def browser() -> str:
    for b in BROWSERS:
        if os.path.exists(b):
            return b
    raise SystemExit("Need Microsoft Edge or Google Chrome installed")


def render(html: str, out: pathlib.Path, w: int, h: int) -> None:
    with tempfile.TemporaryDirectory() as td:
        page = pathlib.Path(td) / "page.html"
        page.write_text(html, encoding="utf-8")
        shot = pathlib.Path(td) / "shot.png"
        subprocess.run(
            [browser(), "--headless=new", "--disable-gpu", "--hide-scrollbars",
             "--force-device-scale-factor=1", f"--window-size={w},{h}",
             "--allow-file-access-from-files", f"--user-data-dir={td}\\profile",
             f"--screenshot={shot}", page.as_uri()],
            check=True, capture_output=True, timeout=120,
        )
        img = Image.open(shot).convert("RGB")
        if img.size != (w, h):
            img = img.crop((0, 0, w, h))
        out.parent.mkdir(parents=True, exist_ok=True)
        img.save(out, optimize=True)
        print(f"  {out.relative_to(ROOT.parent)}  {img.size[0]}x{img.size[1]}")


def icon_512() -> None:
    # Full-bleed square: Play applies its own corner mask, so no rounding or shadow.
    html = f"""<!doctype html><html><head><style>{BASE_CSS}
    svg {{ position:absolute; inset:0; width:512px; height:512px; }}</style></head><body>
    <svg viewBox="0 0 108 108"><g transform="translate(54 54) scale(1.35) translate(-54 -54)">{MARK}</g></svg>
    </body></html>"""
    render(html, ROOT / "icon-512.png", 512, 512)


def feature_graphic() -> None:
    html = f"""<!doctype html><html><head><style>{BASE_CSS}
    body {{ display:flex; align-items:center; padding: 0 72px; gap: 56px; }}
    .logo {{ flex: 0 0 236px; height:236px; border-radius:60px;
             background: rgba(255,255,255,.12); box-shadow: inset 0 0 0 2px rgba(255,255,255,.18); }}
    .logo svg {{ width:236px; height:236px; }}
    h1 {{ font-size: 64px; font-weight: 700; line-height: 1.05; letter-spacing: -1px; }}
    p {{ font-size: 30px; margin-top: 18px; opacity: .92; line-height: 1.3; }}
    .chips {{ margin-top: 26px; display:flex; gap:12px; }}
    .chips span {{ font-size: 20px; padding: 8px 18px; border-radius: 999px;
                   background: rgba(255,255,255,.16); font-weight: 600; }}
    .glow {{ position:absolute; right:-120px; top:-160px; width:520px; height:520px; border-radius:50%;
             background: radial-gradient(circle, rgba(251,191,36,.28), transparent 65%); }}
    </style></head><body><div class="glow"></div>
    <div class="logo"><svg viewBox="0 0 108 108"><g transform="translate(54 54) scale(1.45) translate(-54 -54)">{MARK}</g></svg></div>
    <div><h1>Exam-Week<br>Focus Mode</h1>
    <p>Calm study sessions. Fewer distractions.</p>
    <div class="chips"><span>Focus timer</span><span>App blocking</span><span>Streaks</span></div></div>
    </body></html>"""
    render(html, ROOT / "feature-graphic-1024x500.png", 1024, 500)


SHOTS = [
    ("01-focus-running.png", "Study in calm,<br>deep sessions", "A focus timer that keeps going with the screen off"),
    ("02-home.png", "Your day<br>at a glance", "Streak, daily goal and your next exam"),
    ("03-focus-setup.png", "Pick a pace<br>that suits you", "15 to 90 minute sessions with breaks built in"),
    ("04-buddies.png", "Keep each<br>other going", "Swap streaks with classmates. No account needed"),
    ("05-settings.png", "Make it<br>yours", "Light or dark, five accents, or your wallpaper colours"),
]


def phone_screenshots() -> None:
    for name, title, sub in SHOTS:
        src = (RAW / name).as_uri()
        html = f"""<!doctype html><html><head><style>{BASE_CSS}
        body {{ text-align:center; }}
        h1 {{ font-size: 88px; font-weight: 700; line-height: 1.04; letter-spacing: -1.5px; margin-top: 120px; }}
        p {{ font-size: 40px; margin: 28px auto 0; max-width: 860px; opacity: .9; line-height: 1.3;
             text-wrap: balance; }}
        .phone {{ position:absolute; left:50%; top:560px; transform:translateX(-50%);
                  width: 780px; padding: 18px; border-radius: 76px; background:#0F0F1A;
                  box-shadow: 0 40px 90px rgba(20,10,60,.45); }}
        .screen {{ overflow:hidden; border-radius: 60px; }}
        /* hide the device status bar (top 80px of a 1080-wide capture) */
        .screen img {{ display:block; width:100%; margin-top: calc(-80px * 744 / 1080); }}
        </style></head><body>
        <h1>{title}</h1><p>{sub}</p>
        <div class="phone"><div class="screen"><img src="{src}"></div></div></body></html>"""
        render(html, PHONE / name, 1080, 1920)


if __name__ == "__main__":
    print("Rendering Play Store assets:")
    icon_512()
    feature_graphic()
    phone_screenshots()
