#!/usr/bin/env python3
"""Ganti ikon & layar pembuka bawaan Capacitor dengan logo Ayam Bakar Mas Tarjo.
Pakai: python3 ikon.py <folder res Android> <logo.png>"""
import sys, glob, os
from PIL import Image, ImageDraw

res, logo_path = sys.argv[1], sys.argv[2]
logo = Image.open(logo_path).convert('RGBA')
logo = logo.crop(logo.getbbox())

def fit(box_w, box_h):
    r = min(box_w / logo.width, box_h / logo.height)
    return logo.resize((max(1, round(logo.width * r)), max(1, round(logo.height * r))), Image.LANCZOS)

def paste_center(canvas, img):
    canvas.alpha_composite(img, ((canvas.width - img.width) // 2, (canvas.height - img.height) // 2))
    return canvas

n = 0
for f in glob.glob(os.path.join(res, '*', '*.png')):
    name = os.path.basename(f)
    w, h = Image.open(f).size
    if name == 'ic_launcher_foreground.png':
        # ikon adaptif: hanya bagian tengah (±66%) yang pasti kelihatan
        out = paste_center(Image.new('RGBA', (w, h), (0, 0, 0, 0)), fit(w * 0.60, h * 0.60))
    elif name in ('ic_launcher.png', 'ic_launcher_round.png'):
        out = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        bg = Image.new('RGBA', (w, h), (255, 255, 255, 255))
        mask = Image.new('L', (w, h), 0)
        d = ImageDraw.Draw(mask)
        if name == 'ic_launcher_round.png':
            d.ellipse((0, 0, w - 1, h - 1), fill=255)
        else:
            d.rounded_rectangle((0, 0, w - 1, h - 1), radius=w // 6, fill=255)
        out.paste(bg, (0, 0), mask)
        paste_center(out, fit(w * 0.72, h * 0.72))
    elif name == 'splash.png':
        s = min(w, h) * 0.45
        out = paste_center(Image.new('RGBA', (w, h), (255, 255, 255, 255)), fit(s, s)).convert('RGB')
    else:
        continue
    out.save(f)
    n += 1
    print('ganti', os.path.relpath(f, res), (w, h))

bgx = os.path.join(res, 'values', 'ic_launcher_background.xml')
if os.path.exists(bgx):
    open(bgx, 'w').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#FFFFFF</color>\n</resources>\n')
if n < 20:
    sys.exit('Ikon yang diganti cuma %d file, cek struktur proyek Android' % n)
print('Selesai:', n, 'gambar diganti logo Mas Tarjo')
