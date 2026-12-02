"""Generates the D3 wireframe and storyboards as SVG. Usage: python3 gen.py <out_dir>"""
import os
import sys
from html import escape

OUT = sys.argv[1]

FONT = "Helvetica, Arial, sans-serif"
INK = "#2b2b2b"
MUTED = "#8a8a8a"
LINE = "#9a9a9a"
FILL = "#f1f1f1"
FILL2 = "#e3e3e3"
GREEN = "#2f6b3a"
ACCENT = "#d9480f"   # user action highlight
RED = "#b3261e"
AMBER = "#b7791f"


# ---------- primitives ----------
def rect(x, y, w, h, fill="#fff", stroke=LINE, rx=4, sw=1.2, dash=None, extra=""):
    d = f' stroke-dasharray="{dash}"' if dash else ""
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d} {extra}/>'


def text(x, y, s, size=11, weight="normal", fill=INK, anchor="start", italic=False):
    st = ' font-style="italic"' if italic else ""
    return (f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{weight}" '
            f'fill="{fill}" text-anchor="{anchor}"{st}>{escape(s)}</text>')


def bars(x, y, widths, h=6, gap=10, fill=FILL2):
    return "".join(rect(x, y + i * gap, w, h, fill=fill, stroke="none", rx=3) for i, w in enumerate(widths))


def wrap(s, n):
    words, lines, cur = s.split(), [], ""
    for w in words:
        if len(cur) + len(w) + 1 > n and cur:
            lines.append(cur)
            cur = w
        else:
            cur = f"{cur} {w}".strip()
    if cur:
        lines.append(cur)
    return lines


def button(x, y, w, h, label, kind="default", size=10):
    if kind == "primary":
        return rect(x, y, w, h, fill=GREEN, stroke=GREEN) + text(x + w / 2, y + h / 2 + size * 0.35, label, size, "bold", "#fff", "middle")
    if kind == "danger":
        return rect(x, y, w, h, fill="#fff", stroke=RED) + text(x + w / 2, y + h / 2 + size * 0.35, label, size, "bold", RED, "middle")
    if kind == "disabled":
        return rect(x, y, w, h, fill=FILL, stroke="#c8c8c8") + text(x + w / 2, y + h / 2 + size * 0.35, label, size, "bold", MUTED, "middle")
    return rect(x, y, w, h, fill="#fff", stroke=LINE) + text(x + w / 2, y + h / 2 + size * 0.35, label, size, "bold", INK, "middle")


def field(x, y, w, label, value="", h=20, select=False, size=9, error=None, placeholder=False):
    out = text(x, y - 4, label, size, "bold")
    out += rect(x, y, w, h, fill="#fff", stroke=RED if error else LINE, rx=3)
    if value:
        out += text(x + 6, y + h / 2 + 3.5, value, size, fill=MUTED if placeholder else INK, italic=placeholder)
    if select:
        out += f'<path d="M{x + w - 14} {y + h / 2 - 2} l4 4 l4 -4" fill="none" stroke="{INK}" stroke-width="1.3"/>'
    if error:
        out += text(x, y + h + 11, error, size - 0.5, fill=RED)
    return out


def badge(x, y, label, color=GREEN, size=8.5):
    w = len(label) * size * 0.58 + 12
    return rect(x, y, w, 14, fill="#fff", stroke=color, rx=7) + text(x + w / 2, y + 10, label, size, "bold", color, "middle")


def alert(x, y, w, msg, kind="error", size=9):
    color = {"error": RED, "success": GREEN, "info": "#1d5b8f", "warning": AMBER}[kind]
    lines = wrap(msg, int(w / (size * 0.52)))
    h = 10 + 12 * len(lines)
    out = rect(x, y, w, h, fill="#fff", stroke=color, rx=3, sw=1.5)
    out += rect(x, y, 4, h, fill=color, stroke="none", rx=1)
    for i, l in enumerate(lines):
        out += text(x + 10, y + 15 + i * 12, l, size, fill=color)
    return out


def map_box(x, y, w, h, meeting=None, start=True):
    out = rect(x, y, w, h, fill="#eef0ea", stroke=LINE, rx=4)
    # faint grid lines (terrain)
    for i in range(1, 4):
        out += f'<line x1="{x}" y1="{y + h * i / 4}" x2="{x + w}" y2="{y + h * i / 4}" stroke="#dcdfd6" stroke-width="1"/>'
        out += f'<line x1="{x + w * i / 4}" y1="{y}" x2="{x + w * i / 4}" y2="{y + h}" stroke="#dcdfd6" stroke-width="1"/>'
    pts = [(0.62, 0.72), (0.40, 0.80), (0.24, 0.62), (0.30, 0.30), (0.50, 0.20), (0.70, 0.45), (0.62, 0.72)]
    path = " ".join(f"{'M' if i == 0 else 'L'}{x + w * a:.1f} {y + h * b:.1f}" for i, (a, b) in enumerate(pts))
    out += f'<path d="{path}" fill="none" stroke="{INK}" stroke-width="2.2"/>'
    if start:
        sx, sy = x + w * 0.62, y + h * 0.72
        out += f'<circle cx="{sx}" cy="{sy}" r="4.5" fill="#fff" stroke="{INK}" stroke-width="2"/>'
    if meeting:
        mx, my = x + w * meeting[0], y + h * meeting[1]
        out += f'<circle cx="{mx}" cy="{my}" r="5.5" fill="{ACCENT}" stroke="#fff" stroke-width="2"/>'
    out += text(x + 5, y + 11, "+", 10, "bold") + text(x + 5, y + 22, "-", 10, "bold")
    return out


def click(x, y, label=None):
    """Highlights where the user clicks: a ring and a cursor arrow."""
    out = f'<circle cx="{x}" cy="{y}" r="11" fill="none" stroke="{ACCENT}" stroke-width="2.2"/>'
    out += (f'<path d="M{x + 4} {y + 4} l0 15 l4 -4 l3 7 l3 -1.5 l-3 -7 l5.5 0 z" fill="#fff" stroke="{INK}" '
            f'stroke-width="1.2" stroke-linejoin="round"/>')
    if label:
        out += text(x + 22, y + 22, label, 8.5, "bold", ACCENT)
    return out


def chip(x, y, initials, name, role):
    out = rect(x, y, 92, 22, fill="#3f7a49", stroke="#6f9c76", rx=11)
    out += f'<circle cx="{x + 11}" cy="{y + 11}" r="8" fill="#f2b705"/>'
    out += text(x + 11, y + 14, initials, 7, "bold", "#2b2100", "middle")
    out += text(x + 23, y + 10, name, 7.5, "bold", "#fff") + text(x + 23, y + 18.5, role, 6.5, fill="#dfe9e0")
    out += f'<path d="M{x + 80} {y + 9} l3 4 l3 -4" fill="#fff"/>'
    return out


def screen(x, y, w, h, url, nav, account, active=None):
    """Browser window with the app top bar. Returns (svg, content_y)."""
    out = rect(x, y, w, h, fill="#fff", stroke="#6b6b6b", rx=6, sw=1.5)
    out += f'<path d="M{x} {y + 16} h{w}" stroke="#6b6b6b" stroke-width="1"/>'
    for i, c in enumerate(["#e5e5e5"] * 3):
        out += f'<circle cx="{x + 9 + i * 8}" cy="{y + 8}" r="2.6" fill="{c}" stroke="#b0b0b0" stroke-width="0.6"/>'
    out += rect(x + 38, y + 3.5, w - 50, 9, fill=FILL, stroke="none", rx=4.5)
    out += text(x + 44, y + 11, url, 7, fill=MUTED)
    # app top bar
    out += f'<rect x="{x + 0.75}" y="{y + 16}" width="{w - 1.5}" height="30" fill="{GREEN}"/>'
    out += f'<path d="M{x + 10} {y + 38} h14 l-5 -10 l-3 5 l-2 -2 z" fill="#fff"/>'
    out += text(x + 28, y + 35, "Cairn Hiking Club", 9, "bold", "#fff")
    nx = x + 116
    for item in nav:
        wdt = len(item) * 4.0 + 8
        if item == active:
            out += rect(nx - 3, y + 22, wdt, 17, fill="#4f8a59", stroke="none", rx=3)
        out += text(nx + 1, y + 34, item, 7, "bold" if item == active else "normal", "#fff")
        nx += wdt + 2
    if account == "signin":
        out += rect(x + w - 62, y + 22, 52, 18, fill="#fff", stroke="#fff", rx=3) + text(x + w - 36, y + 34, "Sign in", 8, "bold", GREEN, "middle")
    elif account:
        out += chip(x + w - 100, y + 20, *account)
    return out, y + 46


def header(x, y, title, subtitle=None, size=13):
    out = text(x, y + 14, title, size, "bold")
    if subtitle:
        out += text(x, y + 27, subtitle, 8, fill=MUTED)
    return out


HIKER_NAV = ["Browse hikes", "My sign-ups", "My profile"]
ORG_NAV = ["Browse hikes", "My organized hikes", "Create hike"]
PUBLIC_NAV = ["Browse hikes", "Register"]
ALEX = ("AH", "Alex", "Hiker")
BEA = ("BO", "Bea", "Organizer")

# ---------- storyboard layout ----------
FW, FH = 420, 280          # frame (screen) size
GAP = 80                   # gap between frames
CAP = 62                   # caption height
COLS = 3


def number(cx, cy, label, alt):
    if alt:
        return (f'<circle cx="{cx}" cy="{cy}" r="13" fill="#fff" stroke="{INK}" stroke-width="2"/>'
                + text(cx, cy + 4.5, label, 11, "bold", INK, "middle"))
    return f'<circle cx="{cx}" cy="{cy}" r="13" fill="{INK}"/>' + text(cx, cy + 4.5, label, 11, "bold", "#fff", "middle")


def caption(x, y, num, s, alt=False):
    out = number(x + 13, y + 14, num, alt)
    for i, l in enumerate(wrap(s, 62)):
        out += text(x + 34, y + 12 + i * 14, l, 11.5)
    return out


def arrow(x1, y1, x2, y2, dashed=False):
    d = ' stroke-dasharray="6 4"' if dashed else ""
    return (f'<line x1="{x1}" y1="{y1}" x2="{x2 - 8}" y2="{y2}" stroke="{INK}" stroke-width="2"{d}/>'
            f'<path d="M{x2} {y2} l-10 -6 l0 12 z" fill="{INK}"/>')


def storyboard(title, intro, frames, alts, filename):
    """frames: list of (caption, draw(x, y) -> svg). alts: list of (number, caption, draw)."""
    M = 40
    rows = (len(frames) + COLS - 1) // COLS
    width = M * 2 + COLS * FW + (COLS - 1) * GAP
    body = ""
    y0 = 96
    rowh = FH + CAP + 50
    pos = []
    for i, (cap, draw) in enumerate(frames):
        r, c = divmod(i, COLS)
        x, y = M + c * (FW + GAP), y0 + r * rowh
        pos.append((x, y))
        body += draw(x, y)
        body += caption(x, y + FH + 12, str(i + 1), cap)
    # main-flow arrows
    for i in range(len(frames) - 1):
        (x1, y1), (x2, y2) = pos[i], pos[i + 1]
        if y1 == y2:
            body += arrow(x1 + FW + 10, y1 + FH / 2, x2 - 10, y2 + FH / 2)
        else:  # wrap to next row
            midy = y1 + FH + CAP + 22
            sx = x1 + FW / 2
            body += (f'<path d="M{sx} {y1 + FH + CAP + 6} V{midy} H{x2 + FW / 2} V{y2 - 18}" fill="none" '
                     f'stroke="{INK}" stroke-width="2"/>')
            body += f'<path d="M{x2 + FW / 2} {y2 - 8} l-6 -10 l12 0 z" fill="{INK}"/>'
    y = y0 + rows * rowh
    if alts:
        body += f'<line x1="{M}" y1="{y}" x2="{width - M}" y2="{y}" stroke="{LINE}" stroke-width="1" stroke-dasharray="4 4"/>'
        body += text(M, y + 28, "Alternative outcomes", 15, "bold")
        y += 48
        for i, (num, cap, draw) in enumerate(alts):
            r, c = divmod(i, COLS)
            x, yy = M + c * (FW + GAP), y + r * rowh
            body += draw(x, yy)
            body += caption(x, yy + FH + 12, num, cap, alt=True)
        y += ((len(alts) + COLS - 1) // COLS) * rowh
    height = y + 10
    head = text(M, 44, title, 22, "bold") + text(M, 70, intro, 12, fill="#555")
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">'
           f'<rect width="100%" height="100%" fill="#fff"/>{head}{body}</svg>')
    open(os.path.join(OUT, filename), "w").write(svg)


# ---------- reusable screens ----------
def browse_screen(x, y, account, nav, active="Browse hikes", url="/", signed_in=True, w=FW, h=FH):
    s, cy = screen(x, y, w, h, url, nav, account, active)
    s += header(x + 14, cy + 8, "Browse hikes", "Upcoming open and full hikes, soonest first.")
    fy = cy + 50
    s += rect(x + 14, fy, w - 28, 34, fill="#fff", stroke=LINE)
    s += field(x + 22, fy + 10, 120, "", "Trail name", h=16, size=7.5, placeholder=True)
    s += field(x + 148, fy + 10, 80, "", "Date", h=16, size=7.5, placeholder=True)
    s += field(x + 234, fy + 10, 90, "", "Difficulty", h=16, size=7.5, select=True, placeholder=True)
    s += button(x + w - 70, fy + 9, 48, 18, "Search", "primary", 7.5)
    for i, (title, spots, elig) in enumerate([("Pink Lake morning loop", "2 spots left", True), ("King Mountain lookout", "Full, waitlist open", False)]):
        cy2 = fy + 44 + i * 70
        s += rect(x + 14, cy2, w - 28, 62, fill="#fff", stroke=LINE)
        s += rect(x + 22, cy2 + 8, 34, 42, fill=FILL, stroke="none")
        s += text(x + 39, cy2 + 22, "DEC", 6.5, "bold", MUTED, "middle") + text(x + 39, cy2 + 38, str(13 + i * 8), 13, "bold", INK, "middle")
        s += text(x + 64, cy2 + 19, title, 9, "bold")
        s += text(x + 64, cy2 + 32, ("Pink Lake Trail · Beginner" if i == 0 else "King Mountain Trail · Intermediate"), 7.5, fill=MUTED)
        s += text(x + 64, cy2 + 46, spots, 7.5)
        if signed_in:
            s += badge(x + 64 + len(spots) * 4.3 + 6, cy2 + 37, "Eligible" if elig else "Above your level", GREEN if elig else AMBER, 7)
        s += button(x + w - 92, cy2 + 21, 66, 20, "View details", size=7.5)
    return s


def detail_screen(x, y, status=None, button_kind="primary", button_label="Sign up", note=None, alert_msg=None, alert_kind="success", filled=10):
    s, cy = screen(x, y, FW, FH, "/hikes/pink-lake", HIKER_NAV, ALEX, "Browse hikes")
    s += text(x + 14, cy + 16, "< Back to hikes", 7.5, fill=GREEN)
    s += header(x + 14, cy + 20, "Pink Lake morning loop", "Sun Dec 13, 9:00 AM · 3 h · Pink Lake Trail · Beginner")
    top = cy + 56
    if alert_msg:
        s += alert(x + 14, top, FW - 28, alert_msg, alert_kind, 8)
        top += 32
    s += map_box(x + 14, top, 230, FH - (top - y) - 12, meeting=(0.66, 0.6))
    px = x + 254
    s += rect(px, top, FW - 268, 128, fill="#fff", stroke=LINE)
    s += text(px + 8, top + 16, "Spots", 7.5, fill=MUTED) + text(px + 8, top + 29, f"{filled} of 12 filled", 9, "bold")
    s += rect(px + 8, top + 34, FW - 284, 5, fill=FILL2, stroke="none", rx=2.5) + rect(px + 8, top + 34, (FW - 284) * filled / 12, 5, fill=AMBER if filled >= 12 else GREEN, stroke="none", rx=2.5)
    s += text(px + 8, top + 54, "Sign-ups close", 7.5, fill=MUTED) + text(px + 8, top + 66, "Sun Dec 6, 9:00 AM", 8.5, "bold")
    if status:
        s += badge(px + 8, top + 76, *status)
    else:
        s += badge(px + 8, top + 76, "Eligible", GREEN, 7.5)
    s += button(px + 8, top + 98, FW - 284, 22, button_label, button_kind, 8.5)
    if note:
        for i, l in enumerate(wrap(note, 28)):
            s += text(px, top + 142 + i * 10, l, 7.5, fill=MUTED)
    return s, (px + 8 + (FW - 284) / 2, top + 109)


# ---------- Sign In ----------
def signin_form(x, y, error=None, filled=True):
    s, cy = screen(x, y, FW, FH, "/login", PUBLIC_NAV, "signin")
    cx = x + FW / 2 - 120
    s += rect(cx, cy + 22, 240, 196 if error else 170, fill="#fff", stroke=LINE)
    s += text(x + FW / 2, cy + 48, "Sign in", 13, "bold", INK, "middle")
    top = cy + 60
    if error:
        s += alert(cx + 14, top, 212, error, "error", 8)
        top += 30
    s += field(cx + 14, top + 14, 212, "Email", "alex@cairn.example" if filled else "", size=8)
    s += field(cx + 14, top + 52, 212, "Password", "••••••••" if filled else "", size=8)
    s += button(cx + 14, top + 82, 212, 22, "Sign in", "primary", 9)
    s += text(x + FW / 2, top + 118, "No account? Register with an invitation code", 7.5, fill=GREEN, anchor="middle")
    return s, (cx + 120, top + 93)


def signin_1(x, y):
    s = browse_screen(x, y, "signin", PUBLIC_NAV, signed_in=False)
    return s + click(x + FW - 36, y + 31)


def signin_2(x, y):
    s, (bx, by) = signin_form(x, y)
    return s + click(bx + 40, by)


def signin_3(x, y):
    s = browse_screen(x, y, ALEX, HIKER_NAV)
    s += f'<rect x="{x + FW - 104}" y="{y + 17}" width="100" height="28" rx="14" fill="none" stroke="{ACCENT}" stroke-width="2" stroke-dasharray="4 3"/>'
    return s


def signin_2a(x, y):
    s, _ = signin_form(x, y, error="Email or password is incorrect.")
    return s


def signin_2b(x, y):
    s, _ = signin_form(x, y, error="This account is suspended. Contact the club.")
    return s


storyboard(
    "Storyboard: Sign In",
    "A visitor signs in with email and password. The nav bar then shows the links for their role.",
    [
        ("A visitor is on Browse hikes. The nav shows only public links. They click Sign in.", signin_1),
        ("On the sign-in page they enter their email and password and click Sign in.", signin_2),
        ("They return to Browse hikes, signed in. The account chip shows their name and role, the nav adds My sign-ups and My profile, and hike cards show eligibility.", signin_3),
    ],
    [
        ("2a", "From step 2: wrong email or password. An error appears above the form, the email stays filled, and the password is cleared.", signin_2a),
        ("2b", "From step 2: the account cannot sign in (for example suspended). The error says why and the user stays signed out.", signin_2b),
    ],
    "storyboard-sign-in.svg",
)


# ---------- Sign Out ----------
def menu_open(x, y):
    s = browse_screen(x, y, ALEX, HIKER_NAV)
    mx, my = x + FW - 150, y + 46
    s += rect(mx, my, 140, 86, fill="#fff", stroke=INK, rx=5, sw=1.4)
    s += text(mx + 10, my + 16, "Alex Hiker", 9, "bold") + text(mx + 10, my + 28, "alex@cairn.example", 7.5, fill=MUTED)
    s += f'<line x1="{mx + 8}" y1="{my + 36}" x2="{mx + 132}" y2="{my + 36}" stroke="{FILL2}"/>'
    s += text(mx + 10, my + 52, "My profile", 8.5)
    s += rect(mx + 4, my + 60, 132, 20, fill=FILL, stroke="none", rx=3) + text(mx + 10, my + 74, "Sign out", 8.5, "bold")
    return s


def signout_1(x, y):
    s = browse_screen(x, y, ALEX, HIKER_NAV)
    return s + click(x + FW - 56, y + 31)


def signout_2(x, y):
    s = menu_open(x, y)
    return s + click(x + FW - 110, y + 46 + 70)


def signout_3(x, y):
    s = browse_screen(x, y, "signin", PUBLIC_NAV, signed_in=False)
    s += f'<rect x="{x + FW - 172}" y="{y + FH - 40}" width="160" height="26" rx="4" fill="#000" opacity="0.12" transform="translate(2 2)"/>'
    s += alert(x + FW - 172, y + FH - 40, 160, "You are signed out.", "info", 8)
    return s


def signout_3a(x, y):
    s, cy = screen(x, y, FW, FH, "/hikes/organized", PUBLIC_NAV, "signin")
    s += header(x + 14, cy + 8, "Sign in required")
    s += rect(x + 14, cy + 40, FW - 28, 70, fill="#fff", stroke=LINE)
    s += text(x + 24, cy + 62, "Sign in to open this page.", 9)
    s += button(x + 24, cy + 74, 70, 22, "Sign in", "primary", 8.5)
    s += text(x + 14, cy + 130, "The page was opened from the browser history", 8, fill=MUTED)
    s += text(x + 14, cy + 142, "after signing out; no hiker data is shown.", 8, fill=MUTED)
    return s


storyboard(
    "Storyboard: Sign Out",
    "A signed-in user signs out from the account menu. Their session ends and protected pages are closed to them.",
    [
        ("A signed-in hiker clicks their account chip in the top bar.", signout_1),
        ("The account menu opens. They click Sign out.", signout_2),
        ("The session ends. They land on Browse hikes as a visitor: the nav shows only public links and a Sign in button.", signout_3),
    ],
    [
        ("3a", "After step 3: going back to a protected page (for example with the Back button) shows Sign in required instead of the page.", signout_3a),
    ],
    "storyboard-sign-out.svg",
)


# ---------- Create Hike ----------
def organized_screen(x, y, flash=None, new_card=False):
    s, cy = screen(x, y, FW, FH, "/hikes/organized", ORG_NAV, BEA, "My organized hikes")
    s += header(x + 14, cy + 8, "My organized hikes", "Hikes you lead and who is coming.")
    s += button(x + FW - 104, cy + 10, 90, 22, "+ Create a hike", "primary", 8)
    top = cy + 46
    if flash:
        s += alert(x + 14, top, FW - 28, flash, "success", 8)
        top += 32
    cards = ([("Sunset walk", "DEC", "20", "0 of 12 spots filled")] if new_card else []) + [("Pink Lake morning loop", "DEC", "13", "2 of 2 spots filled · 1 waitlisted")]
    for i, (t, m, d, spots) in enumerate(cards):
        cy2 = top + i * 66
        s += rect(x + 14, cy2, FW - 28, 58, fill="#fff", stroke=ACCENT if (new_card and i == 0) else LINE, sw=2 if (new_card and i == 0) else 1.2)
        s += rect(x + 22, cy2 + 8, 32, 40, fill=FILL, stroke="none")
        s += text(x + 38, cy2 + 21, m, 6.5, "bold", MUTED, "middle") + text(x + 38, cy2 + 37, d, 12, "bold", INK, "middle")
        s += text(x + 62, cy2 + 19, t, 9, "bold") + badge(x + 62 + len(t) * 5.2 + 6, cy2 + 9, "Open" if i == 0 and new_card else "Full", GREEN if (new_card and i == 0) else AMBER, 7)
        s += text(x + 62, cy2 + 33, spots, 7.5)
        s += rect(x + 62, cy2 + 39, 180, 4, fill=FILL2, stroke="none", rx=2) + rect(x + 62, cy2 + 39, 0 if (new_card and i == 0) else 180, 4, fill=GREEN, stroke="none", rx=2)
        s += button(x + FW - 90, cy2 + 8, 64, 18, "View map", size=7) + button(x + FW - 90, cy2 + 31, 64, 18, "Cancel hike", "danger", 7)
    return s


def create_form(x, y, step, season_error=False, server_error=None):
    """step 2: trail chosen; 3: details+schedule; 4: meeting point."""
    s, cy = screen(x, y, FW, FH, "/hikes/new", ORG_NAV, BEA, "Create hike")
    s += header(x + 14, cy + 8, "Create a hike")
    top = cy + 30
    if server_error:
        s += alert(x + 14, top, 262, server_error, "error", 7.5)
        top += 44
    lw = 262
    # summary panel (right)
    px = x + 288
    s += rect(px, cy + 30, FW - 302, FH - 92, fill="#fff", stroke=LINE)
    s += text(px + 8, cy + 46, "Summary", 8.5, "bold")
    filled = step >= 3 or server_error
    rows = [("Trail", "Pink Lake"), ("Starts", "Dec 20, 4 PM" if filled else "-"), ("Closes", "Dec 17, 4 PM" if filled else "-"),
            ("Capacity", "12"), ("Meeting", "Custom" if step >= 4 else "Trail start")]
    for i, (k, v) in enumerate(rows):
        s += text(px + 8, cy + 62 + i * 15, k, 7, fill=MUTED) + text(px + FW - 310, cy + 62 + i * 15, v, 7, "bold", INK, "end")
    s += button(px + 8, cy + 142, FW - 318, 20, "Create hike", "primary", 8)
    if step == 2:
        s += text(x + 14, top + 10, "1  Choose a trail", 9, "bold")
        s += field(x + 14, top + 26, lw, "", "Pink Lake Trail", h=18, select=True, size=8)
        for i, (k, v) in enumerate([("Difficulty", "Beginner"), ("Season", "Year-round"), ("Route", "8 points")]):
            s += rect(x + 14 + i * 88, top + 52, 82, 30, fill="#fff", stroke=LINE)
            s += text(x + 20 + i * 88, top + 63, k.upper(), 6, fill=MUTED) + text(x + 20 + i * 88, top + 76, v, 8, "bold")
        s += text(x + 14, top + 100, "4  Meeting point (optional)", 9, "bold")
        s += map_box(x + 14, top + 108, lw, FH - (top - y) - 120)
    elif step == 3:
        s += text(x + 14, top + 10, "2  Describe the hike", 9, "bold")
        s += field(x + 14, top + 26, lw, "", "Sunset walk", h=16, size=8)
        s += rect(x + 14, top + 46, lw, 26, fill="#fff", stroke=LINE, rx=3) + text(x + 20, top + 58, "Easy loop, bring water.", 8)
        s += text(x + 14, top + 90, "3  Schedule and size", 9, "bold")
        s += field(x + 14, top + 108, 126, "Start", "2026-12-20 4:00 PM", h=16, size=7.5, error="Pink Lake Trail is closed then." if season_error else None)
        s += field(x + 150, top + 108, 126, "Close sign-ups", "3 days before", h=16, size=7.5, select=True)
        if not season_error:
            s += text(x + 150, top + 136, "Sign-ups close Thu Dec 17, 4 PM.", 6.8, fill=INK)
        s += field(x + 14, top + 160, 126, "Duration", "3 h  0 min", h=16, size=7.5)
        s += field(x + 150, top + 160, 126, "Capacity", "12 hikers", h=16, size=7.5)
    elif step == 4:
        s += text(x + 14, top + 10, "4  Meeting point (optional)", 9, "bold")
        s += text(x + 14, top + 24, "Click the map to set where the group meets.", 7.5, fill=MUTED)
        s += map_box(x + 14, top + 30, lw, FH - (top - y) - 70, meeting=(0.78, 0.35))
        s += text(x + 14, y + FH - 16, "Meeting point: 45.4694, -75.8089", 7.5) + button(x + 168, y + FH - 28, 108, 18, "Use trail start", size=7)
    return s


def create_1(x, y):
    return organized_screen(x, y) + click(x + FW - 60, y + 46 + 21)


def create_2(x, y):
    return create_form(x, y, 2) + click(x + 250, y + 46 + 30 + 35)


def create_3(x, y):
    return create_form(x, y, 3)


def create_4(x, y):
    s = create_form(x, y, 4)
    return s + click(x + 14 + 262 * 0.78, y + 46 + 30 + 30 + (FH - 76 - 70) * 0.35)


def create_5(x, y):
    return organized_screen(x, y, flash='"Sunset walk" was created and is open for sign-ups.', new_card=True)


def create_3a(x, y):
    return create_form(x, y, 3, season_error=True)


def create_5a(x, y):
    return create_form(x, y, 4, server_error="The hike could not be created. Check that your leader certification is valid on the hike date.")


storyboard(
    "Storyboard: Create Hike",
    "A certified organizer creates a hike on a trail, picks a meeting point on the map, and sees it in My organized hikes.",
    [
        ("The organizer opens My organized hikes and clicks + Create a hike.", create_1),
        ("They choose a trail. Its difficulty, season and route appear, and the map shows the route. Difficulty and starting point come from the trail.", create_2),
        ("They enter a title, description, start, duration and capacity, and choose when sign-ups close. The page states the exact closing time.", create_3),
        ("Optional: they click the map to set the meeting point (orange pin). Without one, the group meets at the trail's starting point.", create_4),
        ("They click Create hike and return to My organized hikes, where the new hike is OPEN with a success message.", create_5),
    ],
    [
        ("3a", "From step 3: the trail is closed on that date (out of season). The error shows under Start and the hike cannot be submitted.", create_3a),
        ("5a", "From step 5: the server rejects the hike (for example the certification expires before the hike). An error appears at the top and the form keeps its values.", create_5a),
    ],
    "storyboard-create-hike.svg",
)


# ---------- Sign Up for Hike ----------
def signup_1(x, y):
    return browse_screen(x, y, ALEX, HIKER_NAV) + click(x + FW - 58, y + 46 + 50 + 44 + 31)


def signup_2(x, y):
    s, (bx, by) = detail_screen(x, y)
    return s + click(bx, by)


def signup_3(x, y):
    s, _ = detail_screen(x, y, status=("Confirmed", GREEN, 7.5), button_kind="danger", button_label="Cancel sign-up",
                         alert_msg="You're signed up. A confirmation email is on its way.", alert_kind="success", filled=11)
    return s


def signup_4(x, y):
    s, cy = screen(x, y, FW, FH, "/my-sign-ups", HIKER_NAV, ALEX, "My sign-ups")
    s += header(x + 14, cy + 8, "My sign-ups")
    rows = [("Pink Lake morning loop", "Dec 13, 9:00 AM", ("Confirmed", GREEN)), ("King Mountain lookout", "Dec 21, 9:00 AM", ("Waitlist #2", AMBER))]
    for i, (t, d, (b, c)) in enumerate(rows):
        ry = cy + 40 + i * 52
        s += rect(x + 14, ry, FW - 28, 44, fill="#fff", stroke=ACCENT if i == 0 else LINE, sw=2 if i == 0 else 1.2)
        s += text(x + 24, ry + 18, t, 9, "bold") + text(x + 24, ry + 32, d, 7.5, fill=MUTED)
        s += badge(x + 220, ry + 14, b, c, 7.5) + button(x + FW - 104, ry + 12, 78, 20, "Cancel sign-up", "danger", 7)
    return s


def signup_3a(x, y):
    s, _ = detail_screen(x, y, status=("Waitlisted · #2", AMBER, 7.5), button_kind="danger", button_label="Leave waitlist",
                         alert_msg="This hike is full. You're #2 on the waitlist and will be emailed if a spot opens.", alert_kind="warning", filled=12)
    return s


def signup_2a(x, y):
    s, _ = detail_screen(x, y, status=("Above your level", AMBER, 7.5), button_kind="disabled", button_label="Sign up",
                         note="This hike is more than one level above your skill level.")
    return s


def signup_2b(x, y):
    s, _ = detail_screen(x, y, status=("Closed", MUTED, 7.5), button_kind="disabled", button_label="Sign up",
                         note="Sign-ups closed Sun Dec 6, 9:00 AM.")
    return s


storyboard(
    "Storyboard: Sign Up for Hike",
    "A signed-in hiker finds a hike, signs up, and is either confirmed or placed on the waitlist.",
    [
        ("A signed-in hiker browses hikes. Each card shows spots left and an eligibility badge. They click View details.", signup_1),
        ("The detail page shows the route and meeting point on the map, the spots filled and the deadline. They click Sign up.", signup_2),
        ("A spot was free: the sign-up is CONFIRMED, a message appears and a confirmation email is sent. The button becomes Cancel sign-up.", signup_3),
        ("The hike now appears in My sign-ups with its status.", signup_4),
    ],
    [
        ("2a", "From step 2: the hike is more than one level above the hiker's skill. Sign up is disabled and the reason is shown.", signup_2a),
        ("2b", "From step 2: the registration deadline has passed or the hike is closed. Sign up is disabled.", signup_2b),
        ("3a", "From step 3: the hike is full. The hiker is WAITLISTED with a position and gets a waitlist email.", signup_3a),
    ],
    "storyboard-sign-up-for-hike.svg",
)


# ---------- Wireframe: Browse hikes for a signed-in hiker ----------
def wireframe():
    W = 1400
    sx, sy, sw = 40, 90, 960
    sh = 26 + 56 + 80 + 66 + 96 + 436 + 70
    H = sy + sh + 30
    s = text(40, 44, "Wireframe: shared layout (Browse hikes, signed-in hiker)", 22, "bold")
    s += text(40, 70, "Every page uses this layout. Numbered notes explain each part.", 12, fill="#555")
    # big screen drawn at 1:1 with larger fonts
    s += rect(sx, sy, sw, sh, fill="#fff", stroke="#6b6b6b", rx=8, sw=2)
    s += f'<path d="M{sx} {sy + 26} h{sw}" stroke="#6b6b6b"/>'
    for i in range(3):
        s += f'<circle cx="{sx + 16 + i * 14}" cy="{sy + 13}" r="4.5" fill="#e5e5e5" stroke="#b0b0b0"/>'
    s += rect(sx + 70, sy + 6, sw - 90, 14, fill=FILL, stroke="none", rx=7) + text(sx + 80, sy + 17, "carhms.example/", 10, fill=MUTED)
    # top bar
    ty = sy + 26
    s += f'<rect x="{sx + 1}" y="{ty}" width="{sw - 2}" height="56" fill="{GREEN}"/>'
    s += f'<path d="M{sx + 24} {ty + 38} h26 l-9 -18 l-6 9 l-4 -4 z" fill="#fff"/>'
    s += text(sx + 58, ty + 34, "Cairn Hiking Club", 16, "bold", "#fff")
    nx = sx + 240
    for i, item in enumerate(HIKER_NAV):
        wdt = len(item) * 8 + 20
        if i == 0:
            s += rect(nx - 4, ty + 13, wdt, 30, fill="#4f8a59", stroke="none", rx=5)
        s += text(nx + 6, ty + 33, item, 13, "bold" if i == 0 else "normal", "#fff")
        nx += wdt + 6
    cx = sx + sw - 180
    s += rect(cx, ty + 11, 160, 34, fill="#3f7a49", stroke="#6f9c76", rx=17)
    s += f'<circle cx="{cx + 17}" cy="{ty + 28}" r="12" fill="#f2b705"/>' + text(cx + 17, ty + 32, "AH", 10, "bold", "#2b2100", "middle")
    s += text(cx + 36, ty + 25, "Alex Hiker", 11, "bold", "#fff") + text(cx + 36, ty + 38, "Hiker", 9.5, fill="#dfe9e0")
    s += f'<path d="M{cx + 140} {ty + 25} l5 6 l5 -6" fill="#fff"/>'
    # page header
    py = ty + 80
    s += text(sx + 40, py + 20, "Browse hikes", 26, "bold")
    s += text(sx + 40, py + 44, "Upcoming open and full hikes, soonest first.", 13, fill=MUTED)
    # filters
    fy = py + 66
    s += rect(sx + 40, fy, sw - 80, 74, fill="#fff", stroke=LINE)
    s += field(sx + 60, fy + 32, 300, "Trail name", "Any trail", h=28, size=11, placeholder=True)
    s += field(sx + 376, fy + 32, 170, "Date", "yyyy-mm-dd", h=28, size=11, placeholder=True)
    s += field(sx + 562, fy + 32, 170, "Difficulty", "Any", h=28, size=11, select=True, placeholder=True)
    s += button(sx + sw - 180, fy + 32, 120, 28, "Search", "primary", 12)
    # cards
    cy = fy + 96
    data = [("Pink Lake morning loop", "13", "Pink Lake Trail · Beginner · 9:00 AM, 3 h", "10 of 12 spots filled", ("Eligible", GREEN), 0.83),
            ("King Mountain lookout", "21", "King Mountain Trail · Intermediate · 9:00 AM, 4 h", "10 of 10 spots filled · waitlist open", ("Eligible", GREEN), 1.0),
            ("Luskville Falls climb", "28", "Luskville Falls Trail · Expert · 8:00 AM, 5 h", "3 of 8 spots filled", ("Above your level", AMBER), 0.38)]
    for i, (t, d, meta, spots, (b, bc), frac) in enumerate(data):
        y = cy + i * 150
        s += rect(sx + 40, y, sw - 80, 136, fill="#fff", stroke=LINE, rx=8)
        s += rect(sx + 58, y + 18, 64, 78, fill=FILL, stroke="none", rx=6)
        s += text(sx + 90, y + 40, "DEC", 11, "bold", MUTED, "middle") + text(sx + 90, y + 70, d, 26, "bold", INK, "middle") + text(sx + 90, y + 88, "Sun", 10, fill=MUTED, anchor="middle")
        s += text(sx + 140, y + 38, t, 16, "bold") + badge(sx + 140 + len(t) * 9 + 10, y + 26, b, bc, 10)
        s += text(sx + 140, y + 60, meta, 12, fill=MUTED)
        s += text(sx + 140, y + 86, spots, 12)
        s += rect(sx + 140, y + 94, 300, 7, fill=FILL2, stroke="none", rx=3.5) + rect(sx + 140, y + 94, 300 * frac, 7, fill=AMBER if frac >= 1 else GREEN, stroke="none", rx=3.5)
        s += map_box(sx + 560, y + 16, 180, 104, meeting=(0.75, 0.4) if i == 0 else None)
        s += button(sx + sw - 196, y + 50, 136, 32, "View details", size=12)
    # footer
    fy2 = sy + sh - 34
    s += f'<line x1="{sx + 1}" y1="{fy2 - 10}" x2="{sx + sw - 1}" y2="{fy2 - 10}" stroke="{FILL2}"/>'
    s += text(sx + 40, fy2 + 10, "Cairn Hiking Club · CAR-HMS", 11, fill=MUTED) + text(sx + sw - 40, fy2 + 10, "Map data © OpenStreetMap contributors", 11, fill=MUTED, anchor="end")

    # callouts
    notes = [
        ((sx + 222, ty + 28), "Top bar", "Club name links home. Same on every page."),
        ((sx + 600, ty + 28), "Role-based navigation", "Visitors: Browse hikes, Register. Hikers add My sign-ups and My profile. Organizers add My organized hikes and Create hike. Admins see All hikes, Hikers, Reports and Triggers."),
        ((cx - 20, ty + 28), "Account menu", "Initials, name and role. Opens My profile and Sign out. Visitors see a Sign in button instead."),
        ((sx + 240, py + 12), "Page header", "Page title, one-line explanation, and the page's main action on the right when it has one."),
        ((sx + sw - 50, fy), "Filters", "Trail name (partial match), exact date and difficulty. Results stay visible signed out."),
        ((sx + 40, cy), "Hike card", "Date tile, title, status or eligibility badge, trail, difficulty, time and a bar of spots filled."),
        ((sx + 740, cy + 16), "Map (bonus)", "Trail route with the starting point and the hike's meeting point (orange)."),
        ((sx + sw - 128, cy + 34), "Card action", "Opens the hike detail page, where the hiker signs up."),
        ((sx + sw / 2, fy2 + 6), "Footer", "Club name and map attribution."),
    ]
    nxp = sx + sw + 40
    ny = sy + 10
    for i, ((ax, ay), title, body) in enumerate(notes):
        lines = wrap(body, 44)
        s += f'<circle cx="{ax}" cy="{ay}" r="12" fill="{ACCENT}" stroke="#fff" stroke-width="2"/>' + text(ax, ay + 4.5, str(i + 1), 11, "bold", "#fff", "middle")
        s += f'<circle cx="{nxp + 12}" cy="{ny + 10}" r="12" fill="{ACCENT}"/>' + text(nxp + 12, ny + 14.5, str(i + 1), 11, "bold", "#fff", "middle")
        s += text(nxp + 32, ny + 14, title, 13, "bold")
        for j, l in enumerate(lines):
            s += text(nxp + 32, ny + 32 + j * 15, l, 11.5, fill="#444")
        ny += 30 + len(lines) * 15 + 18
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'
           f'<rect width="100%" height="100%" fill="#fff"/>{s}</svg>')
    open(os.path.join(OUT, "wireframe-layout.svg"), "w").write(svg)


wireframe()
print("done")
