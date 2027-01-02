// 토빗의 뜻밖의 여정 - 게임 로직. android/ 의 자바 코드(원본은 C++)와 규칙이 같다.
import { MEANING, spell } from './words.js';

export const FRAMERATE = 30;
const PIE = 3.14, FRAME_WIDTH = 113, FRAME_HEIGHT = 190, WIN_WIDTH = 1024, WIN_HEIGHT = 768;
const TILE = 64, NUM_FLOOR = 3, LAND_HEIGHT = 640, FLOOR_HEIGHT = 160, SIGHT = 341;
const MAX_HP = 3, LIMIT_TIME = 180, UI_W = 60, UI_H = 90, ALPHABET = 80, END_W = 803, END_H = 149;
const RIGHT_MOVE = 0, LEFT_MOVE = 1, JUMP_RIGHT = 2, JUMP_LEFT = 3, RIGHT_JUMP = 4, LEFT_JUMP = 5,
  RIGHT_LANDING = 6, LEFT_LANDING = 7, RIGHT_IDLE = 8, LEFT_IDLE = 9, RIGHT_DIE = 10, LEFT_DIE = 11,
  RIGHT_STUN = 12, LEFT_STUN = 13, RIGHT_FALL = 14, LEFT_FALL = 15, RIGHT_UNBEATABLE = 16, LEFT_UNBEATABLE = 17;
const ACTION_END = -1;
export const TITLE = 0, STAGE_SELECT = 1, PLAY = 2, ENDING = 3;

// 스프라이트 시트 안에서 각 액션의 위치 [x, y] (tools/build_assets.py 와 맞춘다)
const MONSTER_SHEET = { [RIGHT_IDLE]: [0, 0], [LEFT_IDLE]: [0, 190], [RIGHT_MOVE]: [0, 380], [LEFT_MOVE]: [452, 380], [RIGHT_DIE]: [0, 570], [LEFT_DIE]: [113, 570] };
const HERO_SHEET = {
  [RIGHT_IDLE]: [0, 0], [LEFT_IDLE]: [0, 190], [RIGHT_MOVE]: [0, 380], [LEFT_MOVE]: [452, 380],
  [RIGHT_DIE]: [0, 570], [LEFT_DIE]: [565, 570], [RIGHT_STUN]: [0, 760], [LEFT_STUN]: [565, 760],
  [RIGHT_UNBEATABLE]: [0, 950], [LEFT_UNBEATABLE]: [565, 950],
};
for (const a of [JUMP_RIGHT, RIGHT_JUMP, RIGHT_LANDING, RIGHT_FALL]) HERO_SHEET[a] = [904, 0];
for (const a of [JUMP_LEFT, LEFT_JUMP, LEFT_LANDING, LEFT_FALL]) HERO_SHEET[a] = [904, 190];

const floorY = floor => LAND_HEIGHT - floor * FLOOR_HEIGHT - FRAME_HEIGHT + 40;

class Actor {
  constructor(map, isHero, x, speed, jumpHeight, floor, numAction, numFrame, sheet) {
    Object.assign(this, { map, isHero, speed, jumpHeight, numAction, numFrame, sheet });
    this.action = RIGHT_IDLE;
    this.actionCount = this.frameCount = 0;
    this.enable = true;
    this.place(x, floor);
  }

  place(x, floor) {
    this.x = this.prevX = x;
    this.floor = floor;
    this.y = this.prevY = this.jumpStart = floorY(floor);
  }

  savePrev() { this.prevX = this.x; this.prevY = this.y; }

  changeAction(a) { this.actionCount = this.frameCount = 0; this.action = a; }

  incAction() {
    if (++this.actionCount === this.numAction[this.action]) this.actionCount = ACTION_END;
    return this.actionCount;
  }

  incFrame() { if (++this.frameCount === this.numFrame[this.action]) this.frameCount = 0; }

  noGround() { return this.isHero && this.floor > 0 && !this.map.tile(this.floor, this.x); }

  clampX() { this.x = Math.max(0, Math.min(this.x, this.map.width * TILE + WIN_WIDTH / 2)); }

  act() {
    const current = this.action, side = current % 2, dir = side ? -1 : 1; // 짝수 = 오른쪽, 홀수 = 왼쪽
    const n = this.numAction[current];
    switch (current) {
      case RIGHT_MOVE: case LEFT_MOVE: {
        this.x += dir * this.speed;
        this.clampX();
        if (this.noGround()) return this.changeAction(RIGHT_FALL + side);
        const next = this.nextAction(current);
        if (next !== current) this.changeAction(next);
        if (this.incAction() % 2 === 1) this.incFrame();
        break;
      }
      case JUMP_RIGHT: case JUMP_LEFT:
        if (this.incAction() === ACTION_END) this.changeAction(RIGHT_LANDING + side);
        this.y = this.jumpStart - Math.trunc(this.jumpHeight * Math.sin(this.actionCount * (PIE / n)));
        // 윗층에 통나무가 있고, 내려가는 중이고, 통나무보다 내려갔다면 올라선다
        if (this.floor !== NUM_FLOOR - 1 && this.map.tile(this.floor + 1, this.x) && this.actionCount > n / 2
          && this.y > LAND_HEIGHT - (this.floor + 1) * FLOOR_HEIGHT - FLOOR_HEIGHT) {
          this.floor++;
          this.y = this.jumpStart = floorY(this.floor);
          this.changeAction(RIGHT_LANDING + side);
        }
        break;
      case RIGHT_JUMP: case LEFT_JUMP:
        this.y = this.jumpStart;
        if (this.incAction() === ACTION_END) {
          if (this.noGround()) return this.changeAction(RIGHT_FALL + side);
          this.changeAction(RIGHT_LANDING + side);
        }
        this.x += dir * (this.speed >> 1);
        this.y = this.jumpStart - Math.trunc((this.jumpHeight >> 1) * Math.sin(this.actionCount * (PIE / n)));
        this.clampX();
        break;
      case RIGHT_LANDING: case LEFT_LANDING:
        if (this.incAction() === ACTION_END) this.changeAction(RIGHT_IDLE + side);
        break;
      case RIGHT_IDLE: case LEFT_IDLE: {
        const next = this.nextAction(current);
        if (next !== current) this.changeAction(next);
        if (this.incAction() % 3 === 2) this.incFrame();
        break;
      }
      case RIGHT_DIE: case LEFT_DIE: {
        const c = this.incAction();
        if (c === ACTION_END) this.enable = false;
        else if (c % 2 === 1) this.incFrame();
        break;
      }
      case RIGHT_STUN: case LEFT_STUN: {
        const c = this.incAction();
        if (c === ACTION_END) this.changeAction(RIGHT_UNBEATABLE + side);
        else if (c % 2 === 1) this.incFrame();
        break;
      }
      case RIGHT_FALL: case LEFT_FALL:
        this.x += dir * 5;
        this.clampX();
        this.y += Math.trunc(FLOOR_HEIGHT / 7);
        if (this.incAction() === ACTION_END) {
          this.floor--;
          this.y = this.jumpStart = floorY(this.floor);
          this.changeAction((this.noGround() ? RIGHT_FALL : RIGHT_LANDING) + side);
        }
        break;
      case RIGHT_UNBEATABLE: case LEFT_UNBEATABLE: {
        const next = this.nextAction(current);
        if (next !== current) return this.changeAction(next);
        const c = this.incAction();
        if (c === ACTION_END) this.changeAction(RIGHT_IDLE + side);
        else if (c % 2 === 1) this.incFrame();
        break;
      }
    }
  }

  lerpX(t) { return this.prevX + (this.x - this.prevX) * t; }
  lerpY(t) { return this.prevY + (this.y - this.prevY) * t; }

  draw(p, image, camera, vw, t) {
    const dx = this.lerpX(t) - camera + vw / 2 - 56;
    if (dx < -FRAME_WIDTH || dx > vw) return;
    const [sx, sy] = this.sheet[this.action];
    p.draw(image, sx + this.frameCount * FRAME_WIDTH, sy, FRAME_WIDTH, FRAME_HEIGHT, dx, this.lerpY(t), FRAME_WIDTH, FRAME_HEIGHT);
  }
}

class Hero extends Actor {
  constructor(map) {
    super(map, true, 0, 20, 200, 0, [8, 8, 30, 30, 15, 15, 1, 1, 24, 24, 60, 60, 30, 30, 7, 7, 120, 120],
      [4, 4, 1, 1, 1, 1, 1, 1, 8, 8, 5, 5, 5, 5, 1, 1, 5, 5], HERO_SHEET);
    this.hp = MAX_HP;
    this.left = this.right = this.jump = false;
  }

  init() {
    this.hp = MAX_HP;
    this.enable = true;
    this.place(0, 0);
    this.changeAction(RIGHT_IDLE);
  }

  decreaseHp() { if (this.hp > 0 && --this.hp === 0) this.changeAction(RIGHT_DIE); }

  get dying() { return this.action === RIGHT_DIE || this.action === LEFT_DIE; }

  nextAction(current) {
    const side = current % 2, r = this.right, l = this.left && !r;
    if (this.jump) return r ? RIGHT_JUMP : l ? LEFT_JUMP : JUMP_RIGHT + side;
    if (r) return RIGHT_MOVE;
    if (l) return LEFT_MOVE;
    return current >= RIGHT_UNBEATABLE ? current : RIGHT_IDLE + side;
  }
}

const M_ACTIONS = [8, 8, 0, 0, 0, 0, 0, 0, 24, 24, 60, 60], M_FRAMES = [4, 4, 0, 0, 0, 0, 0, 0, 8, 8, 1, 1];

class Monster extends Actor {
  constructor(game, x, floor, word) {
    super(game.map, false, x, 3 + game.random(5), 100, floor, M_ACTIONS, M_FRAMES, MONSTER_SHEET);
    this.game = game;
    this.word = word;
  }

  nextAction(current) {
    const { hero, random, p } = this.game;
    const distance = Math.abs(this.x - hero.x), touching = distance <= 56;
    let next = RIGHT_MOVE;
    if (distance < SIGHT && this.canApproach(hero) && !hero.dying) {
      const heroOnLeft = hero.x < this.x;
      next = heroOnLeft ? LEFT_MOVE : RIGHT_MOVE; // 일단 돌격
      switch (hero.action) {
        case RIGHT_LANDING: case LEFT_LANDING:
          if (touching) { // 밟혔다 -> 단어 발음
            p.playWord(this.word);
            return RIGHT_DIE + hero.action % 2;
          }
          break;
        case RIGHT_IDLE: case RIGHT_MOVE: case LEFT_IDLE: case LEFT_MOVE:
          if (touching) {
            hero.changeAction(RIGHT_STUN + hero.action % 2);
            hero.decreaseHp();
          }
          break;
        case RIGHT_STUN: case RIGHT_UNBEATABLE: case JUMP_RIGHT: case LEFT_STUN: case LEFT_UNBEATABLE: case JUMP_LEFT:
          next = heroOnLeft ? RIGHT_MOVE : LEFT_MOVE; // 무적이거나 점프 중이면 도망
          break;
        case LEFT_JUMP: // 자기 쪽으로 점프할 때만 도망
          if (hero.x > this.x) next = LEFT_MOVE;
          break;
        case RIGHT_JUMP:
          if (hero.x < this.x) next = RIGHT_MOVE;
          break;
      }
    } else if (current === RIGHT_MOVE || current === LEFT_MOVE) {
      next = random(FRAMERATE * 2) === 0 ? RIGHT_IDLE + current % 2 : current;
    } else {
      const n = random(FRAMERATE);
      next = n === 0 ? RIGHT_MOVE : n === 1 ? LEFT_MOVE : current;
    }
    if (this.floor > 0) { // 통나무에서 안 떨어지도록
      if (next === LEFT_MOVE && !this.map.tile(this.floor, this.x - TILE)) return RIGHT_MOVE;
      if (!this.map.tile(this.floor, this.x + TILE)) return LEFT_MOVE;
    }
    return next;
  }

  canApproach(hero) {
    if (hero.floor !== this.floor) return false;
    if (this.floor === 0) return true;
    const from = Math.trunc(Math.min(hero.x, this.x) / TILE), to = Math.trunc(Math.max(hero.x, this.x) / TILE);
    for (let i = from; i < to; i++) if (!this.map.tile(this.floor, i * TILE)) return false;
    return true;
  }

  drawWord(p, camera, vw, t) {
    if (this.action !== RIGHT_DIE && this.action !== LEFT_DIE) return;
    const word = spell(this.word), step = ALPHABET - 20, mid = this.lerpX(t) - camera + vw / 2, left = mid - step * word.length / 2;
    for (let i = 0; i < word.length; i++)
      p.draw('alphabet', (word.charCodeAt(i) - 65) * ALPHABET, 0, ALPHABET, ALPHABET, left + i * step, this.y - 50, ALPHABET, ALPHABET);
    p.text(MEANING[this.word] || '', mid, this.y + 62, 44); // 소리를 꺼 둔 폰에서도 뜻을 알 수 있게
  }
}

/** 스테이지 스크립트(.tsr) 해석 */
export function parseStage(text) {
  const tok = text.trim().split(/\s+/);
  let i = 0;
  const words = tok.slice(1, 1 + Number(tok[i])), width = Number(tok[1 + words.length]);
  i = 2 + words.length;
  const codes = [];
  for (let floor = NUM_FLOOR - 1; floor >= 0; floor--, i += width) codes[floor] = tok.slice(i, i + width).map(Number);
  const used = [...new Set(codes.flat().filter(c => c > 2).map(c => words[c - 3]))];
  return { words, width, codes, used };
}

class GameMap {
  constructor() { this.stage = 1; this.width = 0; this.codes = [[], [], []]; this.monsters = []; this.items = []; }

  /** 픽셀 x 위치에 발판이 있는가. 맵 밖은 빈 칸. */
  tile(floor, px) { return px >= 0 && this.codes[floor][Math.trunc(px / TILE)] > 0; }

  load(stage, data, game) {
    Object.assign(this, { stage, width: data.width, codes: data.codes, monsters: [], items: [] });
    for (let floor = NUM_FLOOR - 1; floor >= 0; floor--) data.codes[floor].forEach((code, i) => {
      if (code === 2) this.items.push({ x: i * TILE, floor, enable: true });
      else if (code > 2) this.monsters.push(new Monster(game, i * TILE, floor, data.words[code - 3]));
    });
  }

  act(hero) {
    for (const it of this.items) {
      if (it.enable && hero.floor === it.floor && Math.abs(hero.x - it.x) < UI_W / 2
        && Math.abs(hero.y - (LAND_HEIGHT - it.floor * FLOOR_HEIGHT)) < FRAME_HEIGHT) {
        hero.hp = Math.min(MAX_HP, hero.hp + 1);
        it.enable = false;
      }
    }
    for (const m of this.monsters) {
      m.savePrev();
      if (m.enable) m.act();
    }
  }

  get clear() { return this.monsters.every(m => !m.enable); }

  draw(p, camera, vw, t) {
    p.draw('fixed', 0, 0, WIN_WIDTH, WIN_HEIGHT, 0, 0, WIN_WIDTH, WIN_HEIGHT);
    if (vw > WIN_WIDTH) p.draw('fixed', WIN_WIDTH - 2, 0, 1, WIN_HEIGHT, WIN_WIDTH - 1, 0, vw - WIN_WIDTH + 1, WIN_HEIGHT);
    for (const [name, offset] of [['background', camera / 3], ['foreground', camera]])
      for (let dx = -(offset % 2048); dx < vw; dx += 2048) p.draw(name, 0, 0, 2048, WIN_HEIGHT, dx, 0, 2048, WIN_HEIGHT);
    const shift = vw / 2 - camera;
    const first = Math.max(0, Math.trunc(-shift / TILE) - 1), last = Math.min(this.width - 1, Math.trunc((vw - shift) / TILE) + 1);
    for (let floor = 1; floor < NUM_FLOOR; floor++) for (let i = first; i <= last; i++) {
      if (!this.tile(floor, i * TILE)) continue;
      const part = !this.tile(floor, (i - 1) * TILE) ? 0 : !this.tile(floor, (i + 1) * TILE) ? 2 : 1;
      p.draw('log', part * TILE, 0, TILE, TILE, i * TILE + shift, LAND_HEIGHT - floor * FLOOR_HEIGHT + 16, TILE, TILE);
    }
    for (const it of this.items) if (it.enable) p.draw('carrot', 0, 0, UI_W, UI_H, it.x + shift, LAND_HEIGHT - it.floor * FLOOR_HEIGHT - 45, UI_W, UI_H);
    for (const m of this.monsters) if (m.enable) m.draw(p, m.word, camera, vw, t);
  }
}

export const clock = s => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;
const inside = (x, y, l, t, w, h) => x >= l && x < l + w && y >= t && y < t + h;

export class Game {
  /** @param p 그리기/소리/로딩 담당 (web.js), @param random n 을 받아 0..n-1 정수를 주는 함수 */
  constructor(p, random) {
    this.p = p;
    this.random = random;
    this.map = new GameMap();
    this.hero = new Hero(this.map);
    this.viewWidth = WIN_WIDTH;
    this.insetL = this.insetR = 0; // 노치 여백 (논리 좌표)
    this.showPad = true;  // 키보드로 할 때는 화면의 이동, 점프 버튼을 숨긴다
    this.records = {};    // 스테이지 번호 -> 가장 빨리 깬 시간(초)
    this.heldLeft = this.heldRight = this.heldJump = this.jumpLatch = false;
    this.titleFrame = this.titleTicks = this.tobbitState = this.toroshiState = 0;
    this.titleBlink = false;
    this.selected = 0;
    this.changeScene(TITLE);
  }

  changeScene(next) {
    this.scene = next;
    this.paused = this.jumpLatch = this.failed = false;
    this.loadDelay = -1;
    if (next === PLAY) {
      this.hero.init();
      this.endIndex = this.timeTicks = 0;
      this.limitTime = LIMIT_TIME;
    }
    this.p.playBgm(['Title', 'StageSelect', String(this.map.stage), 'Ending'][next]);
  }

  // ---------------------------------------------------------------- 진행 (초당 30번)

  tick() {
    if (this.scene === TITLE) this.tickTitle();
    else if (this.scene === STAGE_SELECT && this.loadDelay >= 0) {
      if (this.loadDelay > 0) this.loadDelay--;
      if (this.loadDelay === 0) {
        const state = this.p.stageState(this.selected + 1); // 'loading' | 'error' | 해석된 스테이지
        if (state === 'error') { this.loadDelay = -1; this.failed = true; }
        else if (state !== 'loading') { this.map.load(this.selected + 1, state, this); this.changeScene(PLAY); }
      }
    } else if (this.scene === PLAY && !this.paused) this.tickPlay();
  }

  /** 스테이지를 바로 연다 (결과 화면의 다시 하기, 다음 스테이지) */
  open(stage) {
    if (this.scene !== STAGE_SELECT) this.changeScene(STAGE_SELECT);
    if (this.loadDelay >= 0) return;
    this.selected = stage - 1;
    this.confirm();
  }

  /** 원본의 Sleep() 연출 시간을 틱으로 환산 (음악과 박자가 맞는다). */
  tickTitle() {
    if (--this.titleTicks > 0) return;
    if (this.titleFrame < 21) {
      const f = ++this.titleFrame;
      if (f === 13) this.toroshiState++;
      if (f === 15) this.tobbitState++;
      if (f === 18) { this.tobbitState--; this.toroshiState--; }
    }
    if (this.titleFrame >= 21) this.titleBlink = !this.titleBlink;
    const ms = { 1: 2400, 2: 2300, 3: 1170, 20: 1850, 21: 850 }[this.titleFrame] || 2350;
    this.titleTicks = Math.round(ms * FRAMERATE / 1000);
  }

  tickPlay() {
    const { map, hero, p } = this, clear = map.clear, control = hero.enable;
    hero.left = this.heldLeft && control;
    hero.right = this.heldRight && control;
    hero.jump = (this.heldJump || this.jumpLatch) && control;
    this.jumpLatch = false;
    hero.savePrev();
    map.act(hero);
    hero.act();
    if (!clear && hero.enable && ++this.timeTicks >= FRAMERATE) {
      this.timeTicks = 0;
      if (--this.limitTime < 0) { this.limitTime = 0; hero.enable = false; }
    }
    if (map.clear || !hero.enable) {
      this.endIndex += 10;
      if (this.endIndex > END_W + 600) {
        const met = map.monsters.filter(m => !m.enable).map(m => m.word);
        const result = { stage: map.stage, clear: map.clear, seconds: LIMIT_TIME - this.limitTime, words: [...new Set(met)] };
        this.changeScene(map.clear ? STAGE_SELECT : ENDING);
        p.finished(result);
      }
    }
  }

  // ---------------------------------------------------------------- 입력 (논리 좌표)

  get menuX() { return (this.viewWidth - WIN_WIDTH) / 2; }

  tap(x, y) {
    const c = this.viewWidth / 2;
    if (this.scene === TITLE || this.scene === ENDING) this.confirm();
    else if (this.scene === STAGE_SELECT) {
      for (let i = 0; i < 4; i++) if (inside(x - this.menuX, y, 130 + i % 2 * 400, 294 + (i >> 1) * 200, 354, 154)) {
        if (this.loadDelay < 0) this.selected = i;
        this.confirm();
      }
    } else if (this.paused) {
      if (inside(x, y, c - 190, 340, 380, 100)) this.setPaused(false);
      else if (inside(x, y, c - 190, 470, 380, 100)) this.changeScene(STAGE_SELECT);
    } else if (inside(x, y, this.viewWidth - this.insetR - 130, 0, 130 + this.insetR, 130)) this.setPaused(true);
    else if (this.isJumpZone(x, y)) this.jumpLatch = true;
  }

  isLeftZone(x, y) { return y > 300 && x < 235 + this.insetL; }
  isRightZone(x, y) { return y > 300 && x >= 235 + this.insetL && x < this.viewWidth * 0.45; }
  isJumpZone(x, y) { return y > 200 && x > this.viewWidth * 0.55; }

  confirm() {
    if (this.scene === TITLE || this.scene === ENDING) this.changeScene(STAGE_SELECT);
    else if (this.scene === STAGE_SELECT && this.loadDelay < 0) {
      this.failed = false;
      this.loadDelay = 3;
      this.p.prepareStage(this.selected + 1);
    } else if (this.scene === PLAY && this.paused) this.setPaused(false);
  }

  moveCursor(dx, dy) {
    if (this.scene !== STAGE_SELECT || this.loadDelay >= 0) return;
    const cx = Math.max(0, Math.min(1, this.selected % 2 + dx)), cy = Math.max(0, Math.min(1, (this.selected >> 1) + dy));
    this.selected = cy * 2 + cx;
  }

  back() {
    if (this.scene === PLAY) this.setPaused(!this.paused);
    else if (this.scene === ENDING) this.changeScene(STAGE_SELECT);
  }

  setPaused(value) {
    if (this.scene !== PLAY || this.paused === value) return;
    this.paused = value;
    this.p.pauseBgm(value);
  }

  // ---------------------------------------------------------------- 그리기

  render(t) {
    const { p, viewWidth: vw } = this;
    if (this.scene === TITLE) this.renderTitle();
    else if (this.scene === STAGE_SELECT) {
      this.menuBackground('stageBg');
      for (let i = 0; i < 4; i++) if (this.records[i + 1] !== undefined)
        p.text(`★ ${clock(this.records[i + 1])}`, this.menuX + 307 + i % 2 * 400, 294 + (i >> 1) * 200 + 176, 28, '#e08a00', '#fff');
      this.whole('select', this.menuX + 130 + this.selected % 2 * 400, 294 + (this.selected >> 1) * 200);
      if (this.failed) this.whole('loadFailed', (vw - p.width('loadFailed')) / 2, 243);
      if (this.loadDelay >= 0) {
        p.rect('rgba(0,0,0,.5)', 0, 0, vw, WIN_HEIGHT);
        this.whole('loading', (vw - p.width('loading')) / 2, 360);
      }
    } else if (this.scene === PLAY) this.renderPlay(this.paused ? 1 : t);
    else this.menuBackground('endingBg');
  }

  whole(name, x, y) { const w = this.p.width(name), h = this.p.height(name); this.p.draw(name, 0, 0, w, h, x, y, w, h); }

  menuBackground(name) {
    const { p, menuX: m, viewWidth: vw } = this;
    p.rect('#fff', 0, 0, vw, WIN_HEIGHT);
    if (m > 0) for (const [y, h] of [[0, 60], [WIN_HEIGHT - 86, 86]]) { // 위아래 장식 띠를 양옆으로 잇는다
      p.draw('titleBg', WIN_WIDTH - m, y, m, h, 0, y, m + 1, h);
      p.draw('titleBg', 0, y, m, h, m + WIN_WIDTH - 1, y, m + 1, h);
    }
    this.whole(name, m, 0);
  }

  renderTitle() {
    const { p, menuX: m, titleFrame: f } = this;
    const skip = () => p.text('화면을 누르면 바로 시작해요', this.viewWidth / 2, 690, 28, '#666', '#fff');
    if (f <= 1) { p.rect('#fff', 0, 0, this.viewWidth, WIN_HEIGHT); return skip(); }
    this.menuBackground('titleBg');
    if (f < 21) skip();
    if (f >= 21) {
      this.whole('title', m + 206, 170);
      if (this.titleBlink) this.whole('touch', (this.viewWidth - p.width('touch')) / 2, 560);
      return;
    }
    if (f > 2) {
      p.draw('tobbit', this.tobbitState * 180, 0, 180, 380, m + 100, 300, 180, 380);
      p.draw('toroshi', this.toroshiState * 180, 0, 180, 380, m + 730, 300, 180, 380);
    }
    if (f > 3) {
      p.draw('tobbitTalk', 210 * (f - 4), 0, 210, 180, m + 280, 320, 210, 180);
      p.draw('toroshiTalk', 210 * (f - 4), 0, 210, 180, m + 500, 400, 210, 180);
    }
  }

  renderPlay(t) {
    const { p, map, hero, viewWidth: vw, insetL, insetR } = this, camera = hero.lerpX(t), c = vw / 2;
    map.draw(p, camera, vw, t);
    hero.draw(p, 'hero', camera, vw, t);
    for (const m of map.monsters) if (m.enable) m.drawWord(p, camera, vw, t);

    for (let i = 0; i < hero.hp; i++) this.whole('carrot', vw - insetR - 200 - i * UI_W, 10);
    const digit = (n, x) => p.draw('arabic', n * UI_W, 0, UI_W, UI_H, x, 45, UI_W, UI_H), s = this.limitTime;
    digit(Math.trunc(s / 60), c - 80);
    digit(Math.trunc(s % 60 / 10), c);
    digit(s % 10, c + 60);
    p.draw('arabic', 600, 0, 20, 90, c - 20, 45, 20, 90);

    const w = Math.min(this.endIndex, END_W);
    if (w > 0) p.draw(map.clear ? 'stageClear' : 'gameOver', 0, 0, w, END_H, c - END_W / 2, 200, w, END_H);

    if (this.timeTicks + (LIMIT_TIME - this.limitTime) * FRAMERATE < 9 * FRAMERATE && !Object.keys(this.records).length && this.endIndex === 0) {
      p.text('글자 옆으로 뛰어올라 위에서 밟으면 단어가 나와요', c, 190, 34);
      p.text('통나무에는 바로 아래에서 제자리로 점프해요', c, 236, 30);
    }

    if (!this.paused) {
      const glyph = 'rgba(51,51,51,.8)', L = insetL, J = vw - insetR - 160, P = vw - insetR - 70;
      if (this.showPad) {
        this.button(L + 130, 650, 80, this.heldLeft && !this.heldRight);
        p.triangle(glyph, L + 90, 650, L + 150, 612, L + 150, 688);
        this.button(L + 330, 650, 80, this.heldRight);
        p.triangle(glyph, L + 370, 650, L + 310, 612, L + 310, 688);
        this.button(J, 630, 100, this.heldJump);
        p.triangle(glyph, J, 580, J - 47, 660, J + 47, 660);
      }
      this.button(P, 60, 42, false);
      p.rect(glyph, P - 14, 42, 9, 36);
      p.rect(glyph, P + 5, 42, 9, 36);
    } else {
      p.rect('rgba(0,0,0,.6)', 0, 0, vw, WIN_HEIGHT);
      this.whole('paused', c - p.width('paused') / 2, 200);
      p.round('#ffd54a', c - 190, 340, 380, 100, 30);
      this.whole('resume', c - p.width('resume') / 2, 390 - p.height('resume') / 2);
      p.round('#fff', c - 190, 470, 380, 100, 30);
      this.whole('toStages', c - p.width('toStages') / 2, 520 - p.height('toStages') / 2);
    }
  }

  button(cx, cy, r, on) {
    this.p.round('rgba(0,0,0,.33)', cx - r - 5, cy - r - 5, r * 2 + 10, r * 2 + 10, r + 5);
    this.p.round(on ? 'rgba(255,255,255,.7)' : 'rgba(255,255,255,.4)', cx - r, cy - r, r * 2, r * 2, r);
  }
}
