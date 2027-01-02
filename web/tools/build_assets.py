"""android 의 assets 를 웹용으로 묶는다. 사용법 (web 폴더에서): python3 tools/build_assets.py ../android/app/src/main/assets ../win32/target ."""
import os, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageDraw, ImageFont
A, SRC, W = sys.argv[1:4]
I = A + '/Image/'
def op(p): return Image.open(I + p + '.png').convert('RGBA')
def save(im, p, lossless=True):
    p = f'{W}/assets/{p}.webp'; os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, lossless=lossless, quality=90, method=6)
ui = dict(alphabet='UI/Alphabet', arabic='UI/Arabic', carrot='UI/Carrot', gameOver='UI/GameOver', stageClear='UI/StageClear', loading='UI/Loading',
          paused='UI/Paused', resume='UI/Resume', toStages='UI/ToStages', touch='UI/TouchToStart', select='UI/StageSelect/Select', stageBg='UI/StageSelect/Background',
          title='UI/Title/Title', titleBg='UI/Title/Background', tobbit='UI/Title/Tobbit', toroshi='UI/Title/Toroshi', tobbitTalk='UI/Title/TobbitTalkBallon', toroshiTalk='UI/Title/ToroshiTalkBallon')
for k, v in ui.items(): save(op(v), 'ui/' + k)
f = ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Black.ttc', 34, index=1)
t = '불러오지 못했어요. 다시 눌러 주세요'; b = ImageDraw.Draw(Image.new('L', (1, 1))).textbbox((0, 0), t, font=f)
im = Image.new('RGBA', (b[2] - b[0] + 4, b[3] - b[1] + 4)); ImageDraw.Draw(im).text((2 - b[0], 2 - b[1]), t, font=f, fill='#d32f2f'); save(im, 'ui/loadFailed')

def sheet(d, cells, size):
    s = Image.new('RGBA', size)
    for name, (x, y, w) in cells.items():
        im = op(f'{d}/{name}'); s.paste(im.crop((0, 0, min(w, im.width), min(190, im.height))), (x, y))
    return s
base = {'RightIdle': (0, 0, 904), 'LeftIdle': (0, 190, 904), 'RightMove': (0, 380, 452), 'LeftMove': (452, 380, 452)}
save(sheet('Hero', {**base, 'RightDie': (0, 570, 565), 'LeftDie': (565, 570, 565), 'RightStun': (0, 760, 565), 'LeftStun': (565, 760, 565),
                    'RightUnbeatable': (0, 950, 565), 'LeftUnbeatable': (565, 950, 565), 'RightJump': (904, 0, 113), 'LeftJump': (904, 190, 113)}, (1130, 1140)), 'ui/hero')
words = sorted(os.listdir(I + 'Monster'))
def clean(s):
    """BELT, CLOCK, DRESSES 의 밟힌 그림은 투명색이 두 가지 회색으로 섞여 있어 둘레가 지글거렸다. 남은 회색을 마저 지운다."""
    d = s.crop((0, 570, 226, 760)); px = list(d.getdata()); edge = [q[:3] for q in px[:226 * 8] if q[3]]
    if len(edge) < 226: return s
    key = max(set(edge), key=edge.count)
    d.putdata([(0, 0, 0, 0) if max(abs(q[i] - key[i]) for i in range(3)) <= 8 else q for q in px]); s.paste(d, (0, 570)); return s
def mon(w): save(clean(sheet('Monster/' + w, {**base, 'RightDie': (0, 570, 113), 'LeftDie': (113, 570, 113)}, (904, 760))), 'monster/' + w)
with ThreadPoolExecutor(8) as ex: list(ex.map(mon, words))
os.makedirs(W + '/assets/stage', exist_ok=True)
for n in '1234':
    for k, v in dict(fixed='Fixed', background='Background', foreground='Foreground', log='LogTree').items(): save(op(f'Map/{n}/{v}'), f'map/{n}/{k}')
    open(f'{W}/assets/stage/{n}.tsr', 'w').write(open(f'{A}/Script/{n}.tsr').read())

# 엔딩: 링크로 공개되는 화면이라 얼굴, 학번, 이메일은 빼고 팀 소개와 이름만 남긴다
src = op('UI/Ending/Ending'); e = op('UI/Title/Background'); e.paste(src.crop((90, 180, 460, 455)), (90, 230))
head = op('Hero/RightIdle').crop((0, 0, 113, 100)); head = head.crop(head.getbbox()); head = head.resize((round(head.width * .82), round(head.height * .82)), Image.LANCZOS)
for i, box in enumerate([(772, 172, 840, 208), (668, 277, 736, 313), (774, 384, 846, 420), (776, 493, 847, 530), (784, 602, 853, 638)]):
    n = src.crop(box); n = n.resize((round(n.width * 1.7), round(n.height * 1.7)), Image.LANCZOS); y = 110 + i * 114
    e.alpha_composite(head, (640, y)); e.paste(n, (750, y + 14))
save(e, 'ui/endingBg')

def mp3(a): os.makedirs(os.path.dirname(a[1]), exist_ok=True); subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', a[0], '-vn', '-map_metadata', '-1', *a[2], a[1]], check=True)
quiet = ['-af', 'volume=-9dB', '-b:a', '128k']
jobs = [(f'{SRC}/Sound/BGM/{n}.wav', f'{W}/assets/bgm/{n}.mp3', quiet) for n in ('Title', 'StageSelect', 'Ending')]
jobs += [(f'{SRC}/Sound/BGM/{n}.mp3', f'{W}/assets/bgm/{n}.mp3', quiet) for n in '1234']
jobs += [(f'{SRC}/Sound/Pronounce/{w}.wav', f'{W}/assets/word/{w}.mp3', ['-ac', '1', '-b:a', '96k']) for w in words]
with ThreadPoolExecutor(8) as ex: list(ex.map(mp3, jobs))

os.makedirs(W + '/icons', exist_ok=True)
sky = Image.open(f'{SRC}/Image/Map/1/Fixed.bmp').convert('RGB').crop((600, 0, 1000, 768)).resize((512, 512)).convert('RGBA')
h = op('Hero/RightIdle').crop((0, 0, 113, 100)); h = h.crop(h.getbbox()); k = 512 * .7 / max(h.size); h = h.resize((round(h.width * k), round(h.height * k)), Image.LANCZOS)
sky.alpha_composite(h, ((512 - h.width) // 2, (512 - h.height) // 2))
for n in (180, 192, 512): sky.convert('RGB').resize((n, n), Image.LANCZOS).save(f'{W}/icons/{n}.png', optimize=True)
