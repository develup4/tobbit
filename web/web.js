// 브라우저 쪽: 그리기, 소리, 로딩, 터치/키 입력
import { Game, parseStage, clock, FRAMERATE, PLAY, ENDING } from './game.js';
import { MEANING, spell } from './words.js';

const COMMON = ['alphabet', 'arabic', 'carrot', 'gameOver', 'hero', 'loadFailed', 'loading', 'paused', 'resume', 'select', 'stageBg',
  'stageClear', 'title', 'titleBg', 'toStages', 'tobbit', 'tobbitTalk', 'toroshi', 'toroshiTalk', 'touch', 'endingBg'];
const canvas = document.getElementById('screen'), ctx = canvas.getContext('2d', { alpha: false });
const gate = document.getElementById('gate'), startButton = document.getElementById('start'), message = document.getElementById('message');
const images = {};
let scale = 1, offsetX = 0, offsetY = 0, rotated = false;

// ---------------------------------------------------------------- 로딩

const fetchOk = url => fetch(url).then(r => { if (!r.ok) throw new Error(url + ' ' + r.status); return r; });
const loadImage = src => new Promise((ok, fail) => {
  const im = new Image();
  im.onload = () => ok(im);
  im.onerror = () => fail(new Error(src));
  im.src = src;
});

const stage = { number: 0, state: 'loading', names: [] };
async function loadStage(n) {
  if (stage.number === n && stage.state !== 'error') { return; }
  Object.assign(stage, { number: n, state: 'loading' });
  try {
    const data = parseStage(await (await fetchOk(`assets/stage/${n}.tsr`)).text());
    const jobs = [...['fixed', 'background', 'foreground', 'log'].map(k => [k, `assets/map/${n}/${k}.webp`]), ...data.used.map(w => [w, `assets/monster/${w}.webp`])];
    const [loaded] = await Promise.all([Promise.all(jobs.map(([, src]) => loadImage(src))), loadWords(data.used)]);
    if (stage.number !== n) return;
    for (const name of stage.names) delete images[name];
    jobs.forEach(([name], i) => { images[name] = loaded[i]; });
    stage.names = jobs.map(j => j[0]);
    stage.state = data;
  } catch (e) {
    console.warn(e);
    if (stage.number === n) stage.state = 'error';
  }
}

// ---------------------------------------------------------------- 소리
// 배경음은 <audio>, 발음은 Web Audio. 아이폰은 코드로 <audio> 음량을 못 바꾸므로 배경음 파일 자체를 작게 만들어 두었다.

const bgm = new Audio();
bgm.loop = true;
bgm.preload = 'auto';
let audio = null, bgmWanted = false, words = {};

function wakeAudio() {
  if (audio && audio.state !== 'running') audio.resume().catch(() => {});
  if (bgmWanted && bgm.paused && !document.hidden) bgm.play().catch(() => {});
}

async function loadWords(list) {
  if (!audio) return;
  const next = {};
  await Promise.all(list.map(async w => {
    try {
      const data = await (await fetchOk(`assets/word/${w}.mp3`)).arrayBuffer();
      next[w] = await new Promise((ok, fail) => audio.decodeAudioData(data, ok, fail));
    } catch (e) { console.warn('word', w, e); } // 소리가 없어도 게임은 진행
  }));
  words = next;
}

// ---------------------------------------------------------------- 그리기
// 이어 붙이는 배경과 통나무 사이에 틈이 안 보이도록 실제 픽셀에 맞춰 그린다.

const X = x => offsetX + Math.round(x * scale), Y = y => offsetY + Math.round(y * scale);
const platform = {
  width: n => images[n].naturalWidth,
  height: n => images[n].naturalHeight,
  draw(name, sx, sy, sw, sh, dx, dy, dw, dh) {
    const x = X(dx), y = Y(dy);
    ctx.drawImage(images[name], sx, sy, sw, sh, x, y, X(dx + dw) - x, Y(dy + dh) - y);
  },
  rect(color, x, y, w, h) { ctx.fillStyle = color; ctx.fillRect(X(x), Y(y), X(x + w) - X(x), Y(y + h) - Y(y)); },
  round(color, x, y, w, h, r) {
    const l = X(x), t = Y(y), R = l + w * scale, B = t + h * scale, q = r * scale;
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.moveTo(l + q, t);
    ctx.arcTo(R, t, R, B, q); ctx.arcTo(R, B, l, B, q); ctx.arcTo(l, B, l, t, q); ctx.arcTo(l, t, R, t, q);
    ctx.fill();
  },
  triangle(color, ...p) {
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.moveTo(X(p[0]), Y(p[1])); ctx.lineTo(X(p[2]), Y(p[3])); ctx.lineTo(X(p[4]), Y(p[5]));
    ctx.fill();
  },
  text(str, x, y, size, color = '#fff', edge = '#1b1b1b') {
    ctx.font = `800 ${Math.round(size * scale)}px -apple-system, "Apple SD Gothic Neo", "Malgun Gothic", "Noto Sans KR", sans-serif`;
    ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.lineJoin = 'round';
    ctx.lineWidth = size * scale * .22; ctx.strokeStyle = edge; ctx.fillStyle = color;
    ctx.strokeText(str, X(x), Y(y)); ctx.fillText(str, X(x), Y(y));
  },
  finished: showResult,
  playBgm(name) {
    bgmWanted = true;
    bgm.src = `assets/bgm/${name}.mp3`;
    wakeAudio();
  },
  pauseBgm(paused) {
    bgmWanted = !paused;
    if (paused) bgm.pause(); else wakeAudio();
  },
  playWord(word) {
    if (!words[word]) return;
    const s = audio.createBufferSource();
    s.buffer = words[word];
    s.connect(audio.destination);
    s.start();
  },
  prepareStage: loadStage,
  stageState: n => (stage.number === n ? stage.state : 'loading'),
};

// ---------------------------------------------------------------- 결과: 만난 단어 다시 보기, 기록

const SAVE = 'tobbit_records', board = document.getElementById('board');
const records = (() => { try { return JSON.parse(localStorage.getItem(SAVE)) || {}; } catch { return {}; } })();
const make = (tag, text, parent, cls) => { const e = document.createElement(tag); e.textContent = text; if (cls) e.className = cls; parent.append(e); return e; };

function showResult({ stage: n, clear, seconds, words: met }) {
  const before = records[n], best = clear && (before === undefined || seconds < before);
  if (best) { records[n] = seconds; try { localStorage.setItem(SAVE, JSON.stringify(records)); } catch { /* 저장 못 해도 게임은 된다 */ } }
  board.replaceChildren();
  board.className = clear ? '' : 'low'; // 게임 오버 뒤에는 원작의 만든 사람들 화면이 보이게 버튼만 아래에 둔다
  const box = make('div', '', board);
  const acts = make('div', '', box, 'acts'), act = (text, f) => make('button', text, acts).addEventListener('click', () => { board.hidden = true; f(); });
  if (!clear) act('다시 하기', () => game.open(n));
  else if (n < 4) act('다음 스테이지', () => game.open(n + 1));
  act('스테이지 고르기', () => { if (game.scene === ENDING) game.confirm(); });
  board.hidden = false;
  acts.firstChild.focus();
  if (!clear) return;
  make('h2', `클리어! ${clock(seconds)}`, box);
  make('p', (before === undefined ? '' : best ? `신기록이에요. 이전 기록은 ${clock(before)}이에요. ` : `최고 기록은 ${clock(before)}이에요. `) + '이번에 만난 단어를 누르면 다시 들려줘요.', box);
  const list = make('div', '', box, 'words');
  for (const w of met) {
    const b = make('button', '', list);
    make('b', spell(w), b); make('span', MEANING[w] || '', b);
    b.addEventListener('click', () => { wakeAudio(); platform.playWord(w); });
  }
  box.append(acts);
}

// ---------------------------------------------------------------- 화면 크기
// 폰을 세로로 들고 있으면(회전 잠금 포함) 화면을 90도 돌려 그린다.

const coarse = matchMedia('(pointer: coarse)').matches;
let game = null;

function layout() {
  const vw = innerWidth, vh = innerHeight;
  rotated = coarse && vh > vw;
  const w = rotated ? vh : vw, h = rotated ? vw : vh;
  const dpr = Math.min(devicePixelRatio || 1, 1200 / h, 2560 / w, 3);
  canvas.width = Math.round(w * dpr);
  canvas.height = Math.round(h * dpr);
  canvas.style.width = w + 'px';
  canvas.style.height = h + 'px';
  canvas.style.transform = rotated ? `translateX(${vw}px) rotate(90deg)` : 'none';
  for (const k of ['width', 'height', 'transform']) board.style[k] = canvas.style[k];
  if (!game) return;
  scale = Math.min(canvas.height / 768, canvas.width / 1024);
  game.viewWidth = Math.min(canvas.width / scale, 2048);
  offsetX = Math.round((canvas.width - game.viewWidth * scale) / 2);
  offsetY = Math.round((canvas.height - 768 * scale) / 2);
  const css = getComputedStyle(document.getElementById('insets')), px = k => parseFloat(css[k]) || 0;
  game.insetL = px(rotated ? 'paddingTop' : 'paddingLeft') * dpr / scale;
  game.insetR = px(rotated ? 'paddingBottom' : 'paddingRight') * dpr / scale;
}
addEventListener('resize', layout);
addEventListener('orientationchange', () => setTimeout(layout, 300));

// ---------------------------------------------------------------- 입력

const pointers = new Map(), keys = { left: false, right: false, jump: false };
let menuTouch = false; // 메뉴를 누른 손가락이 그대로 점프로 이어지지 않게

function logical(e) {
  const r = canvas.width / parseFloat(canvas.style.width);
  const x = rotated ? e.clientY : e.clientX, y = rotated ? innerWidth - e.clientX : e.clientY;
  return [(x * r - offsetX) / scale, (y * r - offsetY) / scale];
}

canvas.addEventListener('pointerdown', e => {
  if (!game) return;
  if (e.pointerType !== 'mouse') game.showPad = true;
  if (pointers.size === 0) menuTouch = game.scene !== PLAY || game.paused;
  const at = logical(e);
  pointers.set(e.pointerId, at);
  try { canvas.setPointerCapture(e.pointerId); } catch { /* 이미 끝난 터치 */ }
  game.tap(...at);
  if (board.className === 'low' && game.scene !== ENDING) board.hidden = true;
});
canvas.addEventListener('pointermove', e => { if (pointers.has(e.pointerId)) pointers.set(e.pointerId, logical(e)); });
for (const type of ['pointerup', 'pointercancel']) canvas.addEventListener(type, e => { pointers.delete(e.pointerId); wakeAudio(); });
// 아이폰의 확대, 스크롤, 길게 누르기 메뉴 방지
for (const type of ['touchstart', 'touchmove']) canvas.addEventListener(type, e => e.preventDefault(), { passive: false });
canvas.addEventListener('touchend', wakeAudio);
for (const type of ['contextmenu', 'gesturestart', 'dblclick']) document.addEventListener(type, e => e.preventDefault());

const KEYS = { ArrowLeft: 'left', ArrowRight: 'right', Space: 'jump' };
addEventListener('keydown', e => {
  if (!game || !board.hidden) return; // 결과 화면에서는 버튼이 키보드를 받는다
  const k = KEYS[e.code];
  if (k || e.code.startsWith('Arrow') || e.code === 'Enter') e.preventDefault();
  if (k) { keys[k] = true; game.showPad = false; }
  if (e.repeat) return;
  if (e.code === 'ArrowLeft') game.moveCursor(-1, 0);
  else if (e.code === 'ArrowRight') game.moveCursor(1, 0);
  else if (e.code === 'ArrowUp') game.moveCursor(0, -1);
  else if (e.code === 'ArrowDown') game.moveCursor(0, 1);
  else if (e.code === 'Escape') game.back();
  else if (e.code === 'Enter') game.confirm();
  else if (k === 'jump') { if (game.scene === PLAY) game.jumpLatch = true; else game.confirm(); }
  wakeAudio();
});
addEventListener('keyup', e => { if (KEYS[e.code]) keys[KEYS[e.code]] = false; });

function release() { pointers.clear(); keys.left = keys.right = keys.jump = false; }
addEventListener('blur', release);
document.addEventListener('visibilitychange', () => {
  if (!game) return;
  release();
  if (document.hidden) { game.setPaused(true); bgm.pause(); } else wakeAudio();
});

// ---------------------------------------------------------------- 시작

const TICK = 1000 / FRAMERATE;
let last = 0, acc = 0;
function frame(now) {
  requestAnimationFrame(frame);
  acc += Math.min(now - last, 200);
  last = now;
  const active = menuTouch ? [] : [...pointers.values()];
  game.heldLeft = keys.left || active.some(p => game.isLeftZone(...p));
  game.heldRight = keys.right || active.some(p => game.isRightZone(...p));
  game.heldJump = keys.jump || active.some(p => game.isJumpZone(...p));
  while (acc >= TICK) {
    acc -= TICK;
    const before = game.scene;
    game.tick();
    if (before !== game.scene) acc = 0;
  }
  ctx.fillStyle = '#000';
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  game.render(acc / TICK);
}

async function preload() {
  startButton.disabled = true;
  let done = 0;
  try {
    await Promise.all(COMMON.filter(n => !images[n]).map(async n => {
      images[n] = await loadImage(`assets/ui/${n}.webp`);
      message.textContent = `불러오는 중 ${Math.round(++done / COMMON.length * 100)}%`;
    }));
    startButton.textContent = '시작하기';
    message.textContent = coarse ? '폰을 가로로 돌리면 더 편해요' : '← → 이동 · 스페이스 점프 · Esc 일시정지';
  } catch (e) {
    console.warn(e);
    startButton.textContent = '다시 시도';
    message.textContent = '불러오지 못했어요. 인터넷 연결을 확인해 주세요.';
  }
  startButton.disabled = false;
}

startButton.addEventListener('click', () => {
  if (COMMON.some(n => !images[n])) return void preload();
  // 아이폰은 이 순간(사용자가 누른 직후)에만 소리를 켤 수 있다
  try { if (navigator.audioSession) navigator.audioSession.type = 'playback'; } catch { /* 지원 안 함 */ }
  const AC = window.AudioContext || window.webkitAudioContext;
  if (AC) audio = new AC();
  if (coarse && document.documentElement.requestFullscreen) {
    document.documentElement.requestFullscreen({ navigationUI: 'hide' }).then(() => screen.orientation.lock('landscape')).catch(() => {});
  }
  gate.remove();
  game = new Game(platform, n => Math.floor(Math.random() * n));
  if (new URLSearchParams(location.search).has('debug')) window.tobbit = game;
  game.showPad = coarse;
  game.records = records;
  layout();
  last = performance.now();
  requestAnimationFrame(frame);
});

layout();
preload();
