package com.develup4.tobbit;

import static com.develup4.tobbit.Const.*;

/** CHero + CInputListener */
final class Hero extends Actor {
    private static final int[] ACTIONS = {8, 8, 30, 30, 15, 15, 1, 1, 24, 24, 60, 60, 30, 30, 7, 7, 120, 120};
    private static final int[] FRAMES = {4, 4, 1, 1, 1, 1, 1, 1, 8, 8, 5, 5, 5, 5, 1, 1, 5, 5};

    int hp = MAX_HP;
    boolean left, right, jump;             // 이번 틱의 입력

    Hero(GameMap map) {
        super(map, true, 0, 20, 200, 0, ACTIONS, FRAMES);
    }

    void init() {
        hp = MAX_HP;
        enable = true;
        place(0, 0);
        changeAction(RIGHT_IDLE);
    }

    void increaseHp() {
        if (hp < MAX_HP) hp++;
    }

    void decreaseHp() {
        if (hp > 0 && --hp == 0) changeAction(RIGHT_DIE);
    }

    boolean dying() {
        return action == RIGHT_DIE || action == LEFT_DIE;
    }

    @Override
    int nextAction(int current) {
        int side = current % 2;
        boolean r = right, l = left && !right;
        if (jump) return r ? RIGHT_JUMP : l ? LEFT_JUMP : JUMP_RIGHT + side;
        if (r) return RIGHT_MOVE;
        if (l) return LEFT_MOVE;
        return current >= RIGHT_UNBEATABLE ? current : RIGHT_IDLE + side;
    }
}
