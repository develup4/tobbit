package com.develup4.tobbit;

/** 원본 CGameObject.h 등의 상수. */
final class Const {
    static final int FRAMERATE = 30;
    static final double PIE = 3.14;
    static final int FRAME_WIDTH = 113, FRAME_HEIGHT = 190;
    static final int WIN_WIDTH = 1024, WIN_HEIGHT = 768;
    static final int TILE_PIXEL = 64, NUM_FLOOR = 3, LAND_HEIGHT = 640, FLOOR_HEIGHT = 160;
    static final int MONSTER_SIGHT_RANGE = WIN_WIDTH / 3;
    static final int MAX_HP = 3, LIMIT_TIME = 180;
    static final int UI_W = 60, UI_H = 90, ALPHABET = 80;
    static final int END_IMAGE_WIDTH = 803, END_IMAGE_HEIGHT = 149;

    // 액션 상수 (CActionDicider.h)
    static final int RIGHT_MOVE = 0, LEFT_MOVE = 1, JUMP_RIGHT = 2, JUMP_LEFT = 3, RIGHT_JUMP = 4, LEFT_JUMP = 5,
            RIGHT_LANDING = 6, LEFT_LANDING = 7, RIGHT_IDLE = 8, LEFT_IDLE = 9, RIGHT_DIE = 10, LEFT_DIE = 11,
            RIGHT_STUN = 12, LEFT_STUN = 13, RIGHT_FALL = 14, LEFT_FALL = 15, RIGHT_UNBEATABLE = 16, LEFT_UNBEATABLE = 17,
            NUM_STATE = 18;

    static final String[] ACTION_IMAGE = {
            "RightMove", "LeftMove", "RightJump", "LeftJump", "RightJump", "LeftJump", "RightJump", "LeftJump",
            "RightIdle", "LeftIdle", "RightDie", "LeftDie", "RightStun", "LeftStun", "RightJump", "LeftJump",
            "RightUnbeatable", "LeftUnbeatable"};

    private Const() { }
}
