// 웹 버전 게임 규칙과 단어 점검:  node --test "tests/*.test.mjs"
import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { Game, parseStage, FRAMERATE, STAGE_SELECT, PLAY, ENDING } from '../web/game.js';
import { MEANING, spell } from '../web/words.js';

const web = new URL('../web/', import.meta.url);
const stageData = n => parseStage(fs.readFileSync(new URL(`assets/stage/${n}.tsr`, web), 'utf8'));
function start(n, random = () => 2) {
  const log = { words: [], texts: [], result: null };
  const p = { width: () => 100, height: () => 100, draw() {}, rect() {}, round() {}, triangle() {}, text: t => log.texts.push(t), playBgm() {}, pauseBgm() {},
    playWord: w => log.words.push(w), prepareStage() {}, stageState: stageData, finished: r => { log.result = r; } };
  const g = new Game(p, random);
  g.open(n);
  for (let i = 0; i < 5; i++) g.tick();
  assert.equal(g.scene, PLAY);
  return { g, log };
}
const run = (g, sec) => { for (let i = 0; i < sec * FRAMERATE; i++) { g.tick(); g.render(0); } };

test('스테이지마다 나오는 단어에 그림, 소리, 뜻이 다 있다', () => {
  for (const n of [1, 2, 3, 4]) for (const w of stageData(n).used) {
    for (const f of [`assets/monster/${w}.webp`, `assets/word/${w}.mp3`]) assert.ok(fs.existsSync(new URL(f, web)), f);
    assert.ok(MEANING[w], w);
    assert.match(spell(w), /^[A-Z]+$/);
  }
});

test('옷 이름 코트는 COAT 로 보여 준다', () => { assert.equal(spell('COURT'), 'COAT'); assert.equal(spell('BAG'), 'BAG'); });

test('밟으면 발음이 나오고 뜻이 화면에 보인다', () => {
  const { g, log } = start(1), m = g.map.monsters.find(x => x.floor === 0);
  g.map.monsters = [m]; m.x = g.hero.x + 30; g.hero.changeAction(6); // 착지하는 순간
  run(g, .5);
  assert.deepEqual(log.words, [m.word]);
  assert.ok(log.texts.includes(MEANING[m.word]));
});

test('모두 밟으면 걸린 시간과 만난 단어를 알려 주고 스테이지 선택으로 간다', () => {
  const { g, log } = start(2);
  run(g, 3);
  g.hero.hp = 3; for (const m of g.map.monsters) m.enable = false;
  run(g, 8);
  assert.equal(g.scene, STAGE_SELECT);
  assert.equal(log.result.clear, true); assert.equal(log.result.stage, 2);
  assert.ok(log.result.seconds >= 2 && log.result.seconds <= 4);
  assert.deepEqual([...log.result.words].sort(), [...stageData(2).used].sort());
});

test('시간이 다 되면 게임 오버이고, 거기서 바로 다시 할 수 있다', () => {
  const { g, log } = start(3);
  g.map.monsters.forEach(m => { m.act = () => {}; }); g.limitTime = 1;
  run(g, 12);
  assert.equal(g.scene, ENDING); assert.equal(log.result.clear, false); assert.deepEqual(log.result.words, []);
  g.open(3); for (let i = 0; i < 5; i++) g.tick();
  assert.equal(g.scene, PLAY); assert.equal(g.map.stage, 3); assert.equal(g.hero.hp, 3);
});

test('키보드로 할 때는 이동 버튼을 그리지 않는다', () => {
  const { g } = start(1); let n = 0; g.p.triangle = () => n++;
  g.showPad = true; g.render(0); assert.equal(n, 3);
  n = 0; g.showPad = false; g.render(0); assert.equal(n, 0);
});
