"""Фоны циферблатов: Обелиск и храм Василия Блаженного. Рисунки свои, размыты и затемнены.
Запуск из корня проекта: python3 art/make_bg.py (нужны Pillow и rsvg-convert)."""
import io, subprocess
from PIL import Image, ImageFilter, ImageEnhance

PW, H = 454, 306

def svg(body):
    s = f'<svg xmlns="http://www.w3.org/2000/svg" width="{PW}" height="{H}">{body}</svg>'
    return Image.open(io.BytesIO(subprocess.run(['rsvg-convert'], input=s.encode(),
                      stdout=subprocess.PIPE, check=True).stdout)).convert('RGB')

def dome(cx, base, r, a, b, drum):
    """Луковица с полосами: base — низ луковицы, r — полуширина."""
    h = r * 2.5
    path = (f'M{cx-r*.62},{base} C{cx-r*1.35},{base-h*.28} {cx-r*1.0},{base-h*.58} {cx-r*.3},{base-h*.76} '
            f'Q{cx-r*.06},{base-h*.86} {cx},{base-h} Q{cx+r*.06},{base-h*.86} {cx+r*.3},{base-h*.76} '
            f'C{cx+r*1.0},{base-h*.58} {cx+r*1.35},{base-h*.28} {cx+r*.62},{base} Z')
    cid = f'c{int(cx)}'
    stripes = ''.join(f'<path d="M{cx+k*r*.5-r*.13},{base} Q{cx+k*r*.75},{base-h*.45} {cx},{base-h} '
                      f'Q{cx+k*r*.75+r*.3},{base-h*.45} {cx+k*r*.5+r*.13},{base}Z" fill="{b}"/>' for k in (-1.4, -.5, .4, 1.2))
    return (f'<rect x="{cx-r*.62}" y="{base}" width="{r*1.24}" height="{H-base}" fill="{drum}"/>'
            f'<rect x="{cx-r*.75}" y="{base}" width="{r*1.5}" height="7" fill="#f3e3c8"/>'
            f'<rect x="{cx-r*.75}" y="{base+34}" width="{r*1.5}" height="6" fill="#f3e3c8"/>'
            f'<clipPath id="{cid}"><path d="{path}"/></clipPath><path d="{path}" fill="{a}"/>'
            f'<g clip-path="url(#{cid})">{stripes}</g>'
            f'<path d="M{cx},{base-h-16}V{base-h+4}M{cx-5},{base-h-9}H{cx+5}" stroke="#ffd76a" stroke-width="3"/>')

def moscow():
    c = 227
    b = ('<defs><linearGradient id="s" x2="0" y2="1"><stop stop-color="#5a2350"/>'
         '<stop offset="1" stop-color="#e0704a"/></linearGradient></defs>'
         f'<rect width="{PW}" height="{H}" fill="url(#s)"/>')
    b += dome(c-62, 150, 25, '#2f9e6e', '#f0c34a', '#a63a2c') + dome(c+62, 150, 25, '#2f6fc0', '#f4f0e6', '#a63a2c')
    b += (f'<path d="M{c-34},170 L{c-9},52 H{c+9} L{c+34},170Z" fill="#c8492f"/>'
          f'<path d="M{c-12},170 L{c-3},52 H{c+3} L{c+12},170Z" fill="#f0d9b0"/>'
          f'<rect x="{c-36}" y="168" width="72" height="140" fill="#b23f2d"/>'
          f'<rect x="{c-40}" y="168" width="80" height="8" fill="#f3e3c8"/>')
    b += dome(c, 52, 13, '#ffcf4d', '#fff0b0', '#c8492f').replace(f'height="{H-52}"', 'height="6"').replace(f'y="{52+34}"', 'y="52"')
    b += dome(c-112, 205, 29, '#c8372f', '#3fae74', '#9c3427') + dome(c+112, 205, 29, '#e0a52f', '#2c8a5c', '#9c3427')
    b += dome(c-36, 225, 23, '#3a7fd0', '#f4f0e6', '#b8452f') + dome(c+36, 225, 23, '#2f9e6e', '#e8513a', '#b8452f')
    return svg(b + f'<rect y="286" width="{PW}" height="20" fill="#5a2a2a"/>')

def buenos_aires():
    c = 82  # сбоку, чтобы время по центру не легло на белое
    b = ('<defs><linearGradient id="s" x2="0" y2="1"><stop stop-color="#3f93d6"/><stop offset=".55" stop-color="#a9d7f5"/>'
         '<stop offset="1" stop-color="#5aa5dd"/></linearGradient></defs>'
         f'<rect width="{PW}" height="{H}" fill="url(#s)"/>'
         '<g fill="#fff" opacity=".85"><ellipse cx="215" cy="60" rx="70" ry="17"/><ellipse cx="385" cy="85" rx="90" ry="15"/></g>')
    for x, y, w in ((0,225,40),(130,228,50),(180,205,44),(224,236,76),(300,222,50),(350,180,46),(396,208,58)):
        b += f'<rect x="{x}" y="{y}" width="{w}" height="{H-y}" fill="#2f6ea8"/>'
    b += (f'<path d="M{c-25},290 L{c-17},48 L{c},14 L{c},290Z" fill="#ffffff"/>'
          f'<path d="M{c+25},290 L{c+17},48 L{c},14 L{c},290Z" fill="#cfdde8"/>'
          f'<rect x="{c-3}" y="52" width="6" height="12" fill="#48657c"/>')
    return svg(b + f'<rect y="286" width="{PW}" height="20" fill="#2c6a45"/>')

def finish(img, blur, dark):
    return ImageEnhance.Brightness(img.filter(ImageFilter.GaussianBlur(blur))).enhance(dark)

if __name__ == '__main__':
    out = 'app/src/main/res/drawable-nodpi/'
    finish(buenos_aires(), 5, .58).save(out + 'bg_buenos_aires.webp', quality=92)
    finish(moscow(), 5, .56).save(out + 'bg_moscow.webp', quality=92)
