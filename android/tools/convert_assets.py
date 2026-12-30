"""원본 저장소의 target/ 폴더를 안드로이드용 assets 로 변환. 사용법 (android 폴더에서): python3 tools/convert_assets.py ../win32/target app/src/main"""
import os, subprocess, sys, shutil
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from concurrent.futures import ThreadPoolExecutor
SRC, MAIN = sys.argv[1], sys.argv[2]
DST = os.path.join(MAIN, 'assets')
KEY = (95, 95, 95)                      # TRANSPARNET_COLOR
OPAQUE = {'UI/Title/Background', 'UI/Title/Title', 'UI/StageSelect/Background', 'UI/Ending/Ending'}
words = set()
for s in os.listdir(SRC + '/Script'):
    t = open(f'{SRC}/Script/{s}').read().split()
    words |= set(t[1:1 + int(t[0])])
    os.makedirs(DST + '/Script', exist_ok=True); shutil.copy(f'{SRC}/Script/{s}', DST + '/Script/' + s)

def conv(a):
    src, name = a
    im = Image.open(src).convert('RGB')
    if name not in OPAQUE and not name.endswith('/Fixed'):
        p = np.array(im); alpha = np.where((p == KEY).all(axis=2), 0, 255).astype('uint8')
        p[alpha == 0] = 0
        im = Image.fromarray(np.dstack([p, alpha]))
    out = f'{DST}/Image/{name}.png'; os.makedirs(os.path.dirname(out), exist_ok=True); im.save(out, optimize=True)
jobs = []
for d, _, fs in os.walk(SRC + '/Image'):
    for f in fs:
        if not f.endswith('.bmp'): continue
        rel = os.path.relpath(os.path.join(d, f), SRC + '/Image')[:-4].replace('LefttDie', 'LeftDie')
        if rel.startswith('Monster/') and rel.split('/')[1] not in words: continue
        if rel == 'UI/Title/PressEnterKey': continue
        jobs.append((os.path.join(d, f), rel))
def ogg(a): subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', a[0], '-vn', '-c:a', 'libvorbis', '-q:a', a[2], a[1]], check=True)
os.makedirs(DST + '/Sound/BGM', exist_ok=True); os.makedirs(DST + '/Sound/Pronounce', exist_ok=True)
snd = [(f'{SRC}/Sound/Pronounce/{w}.wav', f'{DST}/Sound/Pronounce/{w}.ogg', '5') for w in sorted(words)]
snd += [(f'{SRC}/Sound/BGM/{n}.wav', f'{DST}/Sound/BGM/{n}.ogg', '4') for n in ('Title', 'StageSelect', 'Ending')]
for i in '1234': shutil.copy(f'{SRC}/Sound/BGM/{i}.mp3', f'{DST}/Sound/BGM/{i}.mp3')
with ThreadPoolExecutor(8) as ex: list(ex.map(conv, jobs)); list(ex.map(ogg, snd))

# 터치용 문구
def label(text, name, size=44, fill='white', stroke='black', sw=5):
    f = ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Black.ttc', size, index=1)
    b = ImageDraw.Draw(Image.new('L', (1, 1))).textbbox((0, 0), text, font=f, stroke_width=sw)
    im = Image.new('RGBA', (b[2] - b[0] + 4, b[3] - b[1] + 4)); ImageDraw.Draw(im).text((2 - b[0], 2 - b[1]), text, font=f, fill=fill, stroke_width=sw, stroke_fill=stroke)
    im.save(f'{DST}/Image/UI/{name}.png')
label('화면을 터치하세요', 'TouchToStart'); label('일시정지', 'Paused', 64, sw=7)
label('계속하기', 'Resume', 42, '#1b1b1b', '#1b1b1b', 0); label('스테이지 선택', 'ToStages', 42, '#1b1b1b', '#1b1b1b', 0); label('불러오는 중…', 'Loading')

# 앱 아이콘: 토빗 얼굴
h = Image.open(f'{DST}/Image/Hero/RightIdle.png').crop((0, 0, 113, 190)); face = h.crop((0, 0, 113, 100)); face = face.crop(face.getbbox())
sky = Image.open(f'{SRC}/Image/Map/1/Fixed.bmp').convert('RGB').crop((600, 0, 1000, 768)).resize((432, 432))
def fg(n, frac):
    im = Image.new('RGBA', (n, n)); s = n * frac / max(face.size); r = face.resize((round(face.width * s), round(face.height * s)), Image.LANCZOS)
    im.alpha_composite(r, ((n - r.width) // 2, (n - r.height) // 2)); return im
def save(im, p): os.makedirs(f'{MAIN}/res/{os.path.dirname(p)}', exist_ok=True); im.save(f'{MAIN}/res/{p}', optimize=True)
save(fg(432, .56), 'mipmap-xxxhdpi/ic_launcher_fg.png'); save(sky, 'mipmap-xxxhdpi/ic_launcher_bg.png')
for q, n in dict(mdpi=48, hdpi=72, xhdpi=96, xxhdpi=144, xxxhdpi=192).items():
    b = sky.resize((768, 768)).convert('RGBA'); b.alpha_composite(fg(768, .8)); m = Image.new('L', (768, 768)); ImageDraw.Draw(m).rounded_rectangle((16, 16, 751, 751), 150, fill=255); b.putalpha(m)
    save(b.resize((n, n), Image.LANCZOS), f'mipmap-{q}/ic_launcher.png')
