package com.develup4.tobbit;

import static com.develup4.tobbit.Const.*;

import java.util.Random;

/** CMonster + CCowardly(인공지능) */
final class Monster extends Actor {
    private static final int[] ACTIONS = {8, 8, 0, 0, 0, 0, 0, 0, 24, 24, 60, 60, 0, 0, 0, 0, 0, 0};
    private static final int[] FRAMES = {4, 4, 0, 0, 0, 0, 0, 0, 8, 8, 1, 1, 0, 0, 0, 0, 0, 0};

    final String word;
    private final Hero hero;
    private final Random random;
    private final Platform platform;

    Monster(GameMap map, Hero hero, Platform platform, Random random, int x, int floor, String word) {
        super(map, false, x, 3 + random.nextInt(5), 100, floor, ACTIONS, FRAMES);
        this.hero = hero;
        this.platform = platform;
        this.random = random;
        this.word = word;
    }

    @Override
    int nextAction(int current) {
        int next = RIGHT_MOVE;
        int distance = Math.abs(x - hero.x);
        boolean touching = distance <= FRAME_WIDTH / 2;

        if (distance < MONSTER_SIGHT_RANGE && isApproach() && !hero.dying()) {
            // 주인공이 시야에 들어오면 일단 돌격
            boolean heroOnLeft = hero.x < x;
            next = heroOnLeft ? LEFT_MOVE : RIGHT_MOVE;
            switch (hero.action) {
                case RIGHT_LANDING:
                case LEFT_LANDING:
                    if (touching) {         // 밟혔다 -> 단어 발음
                        platform.playWord(word);
                        return RIGHT_DIE + hero.action % 2;
                    }
                    break;
                case RIGHT_IDLE:
                case RIGHT_MOVE:
                case LEFT_IDLE:
                case LEFT_MOVE:
                    if (touching) {
                        hero.changeAction(RIGHT_STUN + hero.action % 2);
                        hero.decreaseHp();
                    }
                    break;
                case RIGHT_STUN:
                case RIGHT_UNBEATABLE:
                case JUMP_RIGHT:
                case LEFT_STUN:
                case LEFT_UNBEATABLE:
                case JUMP_LEFT:             // 무적이거나 점프 중이면 도망
                    next = heroOnLeft ? RIGHT_MOVE : LEFT_MOVE;
                    break;
                case LEFT_JUMP:             // 자기 쪽으로 점프할 때만 도망
                    if (hero.x > x) next = LEFT_MOVE;
                    break;
                case RIGHT_JUMP:
                    if (hero.x < x) next = RIGHT_MOVE;
                    break;
                default:
                    break;
            }
        } else if (current == RIGHT_MOVE || current == LEFT_MOVE) {
            next = random.nextInt(FRAMERATE * 2) == 0 ? RIGHT_IDLE + current % 2 : current;
        } else if (current == RIGHT_IDLE || current == LEFT_IDLE) {
            int n = random.nextInt(FRAMERATE);
            next = n == 0 ? RIGHT_MOVE : n == 1 ? LEFT_MOVE : current;
        }

        // 통나무에서 안 떨어지도록
        if (floor > 0) {
            if (next == LEFT_MOVE && map.tile(floor, x - TILE_PIXEL) == 0) return RIGHT_MOVE;
            if (map.tile(floor, x + TILE_PIXEL) == 0) return LEFT_MOVE;
        }
        return next;
    }

    private boolean isApproach() {
        if (hero.floor != floor) return false;
        if (floor == 0) return true;
        int from = Math.min(hero.x, x) / TILE_PIXEL, to = Math.max(hero.x, x) / TILE_PIXEL;
        for (int i = from; i < to; i++) if (map.tile(floor, i * TILE_PIXEL) == 0) return false;
        return true;
    }

    void drawWord(Platform p, Platform.Sprite alphabet, float camera, float viewWidth, float t) {
        if (action != RIGHT_DIE && action != LEFT_DIE) return;
        int step = ALPHABET - 20;
        float left = lerpX(t) - step * word.length() / 2f - camera + viewWidth / 2;
        for (int i = 0; i < word.length(); i++)
            p.draw(alphabet, (word.charAt(i) - 'A') * ALPHABET, 0, ALPHABET, ALPHABET, left + i * step, y - 50, ALPHABET, ALPHABET);
    }
}
