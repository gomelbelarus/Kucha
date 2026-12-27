"""
Демонстрационные макеты «Бурта» для README (media/signature-27-*.png) — смартфон Motorola Signature 27.

Устройство рисуется программно (PIL + numpy): алюминиевая рамка Pantone Coal Smoke, тонкие ровные
рамки экрана, отверстие фронтальной камеры по центру, кнопки справа; задняя панель — Pantone
Capulet Olive с «текстильной» фактурой, широкий камерный блок с тремя объективами сверху,
четвёртым датчиком, вспышкой и логотипом. В экран вставляются скриншоты из CI
(workflow «Screenshots», артефакт `screenshots`).

Запуск:  python3 tools/mockups/make_mockups.py <папка со скриншотами> [шрифт.ttf]
"""

import os
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MEDIA = os.path.join(ROOT, "media")
SHOTS = sys.argv[1] if len(sys.argv) > 1 else "shots"
FONT = sys.argv[2] if len(sys.argv) > 2 else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"

SS = 2  # суперсэмплинг для гладких краёв

# Цвета устройства
COAL = (58, 56, 54)          # Pantone Coal Smoke — рамка
COAL_HI = (132, 128, 122)    # блик на алюминии
OLIVE = (92, 98, 66)         # Pantone Capulet Olive — задняя панель
OLIVE_DARK = (70, 75, 50)


def rounded_mask(size, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=radius, fill=255)
    return m


def hgrad(size, stops):
    """Горизонтальный градиент: stops = [(t, (r,g,b)), ...]."""
    w, h = size
    xs = np.linspace(0, 1, w)
    out = np.zeros((w, 3))
    ts = [s[0] for s in stops]
    for ch in range(3):
        out[:, ch] = np.interp(xs, ts, [s[1][ch] for s in stops])
    arr = np.repeat(out[None, :, :], h, axis=0).astype(np.uint8)
    return Image.fromarray(arr, "RGB")


def vgrad(size, top, bottom):
    w, h = size
    t = np.linspace(0, 1, h)[:, None, None]
    arr = (np.array(top)[None, None, :] * (1 - t) + np.array(bottom)[None, None, :] * t)
    arr = np.repeat(arr, w, axis=1).astype(np.uint8)
    return Image.fromarray(arr, "RGB")


def aluminum(size):
    """Рамка: тёмный алюминий с бликами по краям (контурный корпус)."""
    w, h = size
    base = hgrad(size, [(0, COAL_HI), (0.035, COAL), (0.5, (48, 46, 44)), (0.965, COAL), (1, COAL_HI)])
    shade = vgrad(size, (255, 255, 255), (150, 150, 150))
    return ImageChops.multiply(base, shade)


def front(screen, screen_h):
    """Фронт Motorola Signature 27 со скриншотом [screen] (высота экрана [screen_h] px)."""
    sh = screen_h * SS
    sw = round(sh * screen.width / screen.height)
    bezel = round(sw * 0.022)
    frame = round(sw * 0.014)
    W = sw + 2 * (bezel + frame)
    H = sh + 2 * (bezel + frame)
    R = round(W * 0.135)
    btn = round(W * 0.007)
    img = Image.new("RGBA", (W + 2 * btn, H), (0, 0, 0, 0))

    # Кнопки справа: громкость и питание (чуть выступают из рамки)
    d = ImageDraw.Draw(img)
    x0 = W + btn - 2
    for top, length in ((0.205, 0.105), (0.335, 0.06)):
        d.rounded_rectangle([x0 - btn * 2, round(H * top), x0 + btn, round(H * (top + length))], radius=btn, fill=(96, 92, 88, 255))
        d.rounded_rectangle([x0 - btn * 2, round(H * top) + 2, x0 + btn - 3, round(H * (top + length)) - 2], radius=btn, fill=(70, 67, 64, 255))

    body = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    body.paste(aluminum((W, H)), (0, 0), rounded_mask((W, H), R))
    # Тонкая светлая фаска по внешнему краю
    ImageDraw.Draw(body).rounded_rectangle([1, 1, W - 2, H - 2], radius=R, outline=(150, 146, 140, 200), width=max(2, SS))
    # Стекло с чёрной рамкой экрана
    gw, gh = W - 2 * frame, H - 2 * frame
    glass = Image.new("RGBA", (gw, gh), (6, 6, 8, 255))
    body.paste(glass, (frame, frame), rounded_mask((gw, gh), R - frame))
    # Экран
    scr = screen.convert("RGB").resize((sw, sh), Image.LANCZOS)
    body.paste(scr, (frame + bezel, frame + bezel), rounded_mask((sw, sh), R - frame - bezel))
    # Отверстие фронтальной камеры — по центру сверху
    cd = ImageDraw.Draw(body)
    cx, cy, cr = W // 2, frame + bezel + round(sh * 0.0215), round(sw * 0.0175)
    cd.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(4, 4, 6, 255))
    cd.ellipse([cx - cr * 0.45, cy - cr * 0.45, cx + cr * 0.15, cy + cr * 0.15], fill=(22, 26, 40, 255))
    # Лёгкий блик на стекле
    glare = Image.new("L", (W, H), 0)
    gd = ImageDraw.Draw(glare)
    gd.polygon([(0, 0), (W * 0.62, 0), (W * 0.02, H * 0.42), (0, H * 0.42)], fill=16)
    glare = glare.filter(ImageFilter.GaussianBlur(W * 0.04))
    glare = ImageChops.multiply(glare, rounded_mask((W, H), R))
    white = Image.new("RGBA", (W, H), (255, 255, 255, 0))
    white.putalpha(glare)
    body = Image.alpha_composite(body, white)

    img.alpha_composite(body, (0, 0))
    return img.resize((img.width // SS, img.height // SS), Image.LANCZOS)


def textile(size, base, seed=7):
    """Фактура «текстиль»: мелкое диагональное плетение и шум."""
    w, h = size
    rng = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:h, 0:w]
    weave = (np.sin((xx + yy) * 0.9) * np.sin((xx - yy) * 0.9)) * 6
    noise = rng.normal(0, 4, (h, w))
    shade = np.linspace(10, -14, h)[:, None]
    arr = np.clip(np.array(base)[None, None, :] + (weave + noise + shade)[:, :, None], 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGB")


def lens(d, cx, cy, r, ring=(150, 148, 144)):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(34, 34, 36))
    d.ellipse([cx - r * 0.92, cy - r * 0.92, cx + r * 0.92, cy + r * 0.92], fill=ring)
    d.ellipse([cx - r * 0.82, cy - r * 0.82, cx + r * 0.82, cy + r * 0.82], fill=(14, 14, 18))
    d.ellipse([cx - r * 0.55, cy - r * 0.55, cx + r * 0.55, cy + r * 0.55], fill=(24, 28, 44))
    d.ellipse([cx - r * 0.3, cy - r * 0.3, cx + r * 0.3, cy + r * 0.3], fill=(10, 10, 16))
    d.ellipse([cx - r * 0.42, cy - r * 0.46, cx - r * 0.14, cy - r * 0.18], fill=(120, 130, 170))


def back(height, color=OLIVE):
    """Задняя панель Motorola Signature 27 (Capulet Olive)."""
    H = height * SS
    W = round(H * 0.4685)
    R = round(W * 0.135)
    frame = round(W * 0.014)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    img.paste(aluminum((W, H)), (0, 0), rounded_mask((W, H), R))
    pw, ph = W - 2 * frame, H - 2 * frame
    panel = textile((pw, ph), color)
    img.paste(panel, (frame, frame), rounded_mask((pw, ph), R - frame))

    # Камерный блок: керамика во всю ширину сверху, мягкий переход в корпус
    bx0, by0 = frame + round(W * 0.035), frame + round(W * 0.035)
    bx1, by1 = W - frame - round(W * 0.035), round(H * 0.275)
    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle([bx0, by0 + 10 * SS, bx1, by1 + 16 * SS], radius=R * 0.8, fill=120)
    shadow = shadow.filter(ImageFilter.GaussianBlur(10 * SS))
    dark = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    dark.putalpha(ImageChops.multiply(shadow, rounded_mask((W, H), R)))
    img = Image.alpha_composite(img, dark)
    # Керамика камерного блока — тон корпуса, чуть темнее
    block = vgrad((bx1 - bx0, by1 - by0), tuple(int(v * 0.8) for v in color), tuple(int(v * 0.62) for v in color))
    img.paste(block, (bx0, by0), rounded_mask((bx1 - bx0, by1 - by0), round(R * 0.8)))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([bx0, by0, bx1, by1], radius=round(R * 0.8), outline=tuple(min(255, int(v * 1.25)) for v in color), width=2 * SS)
    # Металлическая полоса под объективами
    sy0, sy1 = by0 + round((by1 - by0) * 0.62), by1 - round((by1 - by0) * 0.08)
    strip = hgrad((bx1 - bx0 - 40 * SS, sy1 - sy0), [(0, (110, 110, 106)), (0.5, (170, 170, 164)), (1, (110, 110, 106))])
    img.paste(strip, (bx0 + 20 * SS, sy0), rounded_mask(strip.size, (sy1 - sy0) // 2))
    d = ImageDraw.Draw(img)
    # Три объектива сверху
    lr = round(W * 0.115)
    ly = by0 + round((by1 - by0) * 0.31)
    for fx in (0.215, 0.5, 0.785):
        lens(d, round(W * fx), ly, lr)
    # Нижний ряд: датчик, надпись, вспышка
    ry = (sy0 + sy1) // 2
    lens(d, round(W * 0.215), ry, round(lr * 0.62), ring=(90, 90, 88))
    fr = round(lr * 0.42)
    fx = round(W * 0.785)
    d.ellipse([fx - fr, ry - fr, fx + fr, ry + fr], fill=(70, 70, 70))
    d.ellipse([fx - fr * 0.7, ry - fr * 0.7, fx + fr * 0.7, ry + fr * 0.7], fill=(236, 226, 196))
    try:
        f = ImageFont.truetype(FONT, round(W * 0.05))
        d.text((W // 2, ry), "B&O", font=f, fill=(60, 60, 58), anchor="mm")
    except Exception:
        pass
    # Логотип Motorola: кольцо и «крылья»
    lx, lyy, rr = W // 2, round(H * 0.47), round(W * 0.085)
    d.ellipse([lx - rr, lyy - rr, lx + rr, lyy + rr], outline=(150, 152, 128), width=3 * SS)
    k = rr * 0.62
    d.line([(lx - k, lyy + k * 0.55), (lx - k * 0.45, lyy - k * 0.6), (lx, lyy + k * 0.3), (lx + k * 0.45, lyy - k * 0.6), (lx + k, lyy + k * 0.55)],
           fill=(150, 152, 128), width=3 * SS, joint="curve")
    return img.resize((W // SS, H // SS), Image.LANCZOS)


def background(size):
    """Мягкий светлый фон, как в макетах «Журнала»."""
    w, h = size
    yy, xx = np.mgrid[0:h, 0:w]
    r = np.sqrt(((xx - w * 0.5) / (w * 0.75)) ** 2 + ((yy - h * 0.42) / (h * 0.85)) ** 2)
    c0 = np.array([228, 234, 232])
    c1 = np.array([196, 206, 202])
    t = np.clip(r, 0, 1)[:, :, None]
    arr = (c0 * (1 - t) + c1 * t).astype(np.uint8)
    return Image.fromarray(arr, "RGB").convert("RGBA")


def drop_shadow(canvas, obj, pos, blur=28, offset=(0, 26), alpha=110):
    a = obj.split()[-1]
    sh = Image.new("RGBA", (obj.width + blur * 6, obj.height + blur * 6), (0, 0, 0, 0))
    m = Image.new("L", sh.size, 0)
    m.paste(a.point(lambda v: alpha if v > 0 else 0), (blur * 3, blur * 3))
    m = m.filter(ImageFilter.GaussianBlur(blur))
    sh.putalpha(m)
    canvas.alpha_composite(sh, (pos[0] - blur * 3 + offset[0], pos[1] - blur * 3 + offset[1]))
    canvas.alpha_composite(obj, pos)


def shot(name):
    return Image.open(os.path.join(SHOTS, name + ".png"))


def scene(items, size=(2400, 1560), name="out.png"):
    """items: список (картинка RGBA, центр x, верх y) — слева направо, задние первыми."""
    canvas = background(size)
    for im, cx, top in items:
        drop_shadow(canvas, im, (round(cx - im.width / 2), top))
    canvas.convert("RGB").save(os.path.join(MEDIA, name), optimize=True)
    print("saved", name, size)


def trio(a, b, c, name, screen_h=1260):
    pa, pb, pc = front(shot(a), screen_h), front(shot(b), screen_h), front(shot(c), screen_h)
    top = (1560 - pa.height) // 2 - 10
    scene([(pa, 520, top), (pb, 1200, top), (pc, 1880, top)], name=name)


def hero(dark=True):
    """Задняя панель и два экрана: список буртов и бурт с корректировкой."""
    sh = 1260
    # главный экран после корректировки (home2), чтобы итоги совпадали с карточкой бурта
    hn = "home2" if os.path.exists(os.path.join(SHOTS, "home2.png")) else "home"
    home = front(shot(hn if dark else "home-light"), sh)
    pile = front(shot("pile-corr" if dark else "pile-light"), sh)
    bk = back(home.height - 40, OLIVE if dark else (88, 86, 82))
    top = (1560 - home.height) // 2 - 10
    scene([(bk, 560, top + 20), (home, 1200, top), (pile, 1840, top)],
          name="signature-27-dark.png" if dark else "signature-27-light.png")


def landscape():
    # Телефон повёрнут против часовой стрелки: верх корпуса (камера) — слева, кнопки — сверху
    p = front(shot("land").rotate(-90, expand=True), 1900).rotate(90, expand=True)
    canvas_size = (2400, 1400)
    scene([(p, 1200, (canvas_size[1] - p.height) // 2 - 10)], size=canvas_size, name="signature-27-landscape.png")


def share():
    """Экран «Поделиться» и сам лист A4, который получает собеседник."""
    phone = front(shot("share"), 1260)
    a4 = Image.open(os.path.join(SHOTS, "share-a4.png")).convert("RGB")
    ph = phone.height - 60
    pw = round(ph * a4.width / a4.height)
    if pw > 1000:
        pw = 1000
        ph = round(pw * a4.height / a4.width)
    paper = a4.resize((pw, ph), Image.LANCZOS).convert("RGBA")
    paper.putalpha(rounded_mask(paper.size, 10))
    top = (1560 - phone.height) // 2 - 10
    scene([(phone, 760, top), (paper, 1600, top + 30)], name="signature-27-share.png")


if __name__ == "__main__":
    os.makedirs(MEDIA, exist_ok=True)
    hero(True)
    hero(False)
    trio("corr1", "corr2", "keyboard", "signature-27-input.png")
    trio("bulk-list", "bulk-filled", "bulk-menu", "signature-27-bulk.png")
    share()
    landscape()
