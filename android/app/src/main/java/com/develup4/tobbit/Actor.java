package com.develup4.tobbit;

import static com.develup4.tobbit.Const.*;

import java.util.HashMap;

/** CCharacter + CAction 파생 클래스들. 액션별 동작은 원본 수식을 그대로 옮겼다. */
abstract class Actor {
    static final int ACTION_END = -1;

    final GameMap map;
    final boolean isHero;
    final int[] numAction, numFrame;
    final Platform.Sprite[] sprite = new Platform.Sprite[NUM_STATE];
    int x, y, speed, floor, jumpHeight, jumpStartHeight;
    int action = RIGHT_IDLE, actionCount, frameCount;
    int prevX, prevY;                      // 화면 보간용
    boolean enable = true;

    Actor(GameMap map, boolean isHero, int x, int speed, int jumpHeight, int floor, int[] numAction, int[] numFrame) {
        this.map = map;
        this.isHero = isHero;
        this.speed = speed;
        this.jumpHeight = jumpHeight;
        this.numAction = numAction;
        this.numFrame = numFrame;
        place(x, floor);
    }

    static int floorY(int floor) {
        return LAND_HEIGHT - floor * FLOOR_HEIGHT - FRAME_HEIGHT + 40;
    }

    void place(int x, int floor) {
        this.x = prevX = x;
        this.floor = floor;
        y = prevY = jumpStartHeight = floorY(floor);
    }

    /** 이미지 로딩. 점프/착지/낙하는 같은 그림을 쓰므로 이름별로 한 번만 읽는다. */
    void loadSprites(Platform p, String dir, HashMap<String, Platform.Sprite> cache) {
        for (int i = 0; i < NUM_STATE; i++) {
            if (numAction[i] == 0) continue;
            String path = dir + "/" + ACTION_IMAGE[i];
            if (!cache.containsKey(path)) cache.put(path, p.loadImage(path));
            sprite[i] = cache.get(path);
        }
    }

    abstract int nextAction(int current);

    void savePrev() {
        prevX = x;
        prevY = y;
    }

    void changeAction(int a) {
        actionCount = 0;
        frameCount = 0;
        action = a;
    }

    int increaseActionCount() {
        actionCount++;
        if (actionCount == numAction[action]) actionCount = ACTION_END;
        return actionCount;
    }

    void increaseFrameCount() {
        frameCount++;
        if (frameCount == numFrame[action]) frameCount = 0;
    }

    private boolean noGround() {
        return isHero && floor > 0 && map.tile(floor, x) == 0;
    }

    void act() {
        // 짝수 = 오른쪽, 홀수 = 왼쪽
        int side = action % 2;
        int dir = side == 0 ? 1 : -1;
        int current = action;
        switch (current) {
            case RIGHT_MOVE:
            case LEFT_MOVE: {
                x += dir * speed;
                clampX();
                if (noGround()) {
                    changeAction(RIGHT_FALL + side);
                    return;
                }
                int next = nextAction(current);
                if (next != current) changeAction(next);
                if (increaseActionCount() % 2 == 1) increaseFrameCount();
                break;
            }
            case JUMP_RIGHT:
            case JUMP_LEFT: {
                int n = numAction[current];
                if (increaseActionCount() == ACTION_END) changeAction(RIGHT_LANDING + side);
                y = jumpStartHeight - (int) (jumpHeight * Math.sin(actionCount * (PIE / n)));
                // 윗층에 통나무가 있고, 내려가는 중이고, 통나무보다 내려갔다면 올라선다
                if (floor != NUM_FLOOR - 1 && map.tile(floor + 1, x) != 0
                        && actionCount > n / 2 && y > LAND_HEIGHT - (floor + 1) * FLOOR_HEIGHT - FLOOR_HEIGHT) {
                    floor++;
                    y = jumpStartHeight = floorY(floor);
                    changeAction(RIGHT_LANDING + side);
                }
                break;
            }
            case RIGHT_JUMP:
            case LEFT_JUMP: {
                int n = numAction[current];
                y = jumpStartHeight;
                if (increaseActionCount() == ACTION_END) {
                    if (noGround()) {
                        changeAction(RIGHT_FALL + side);
                        return;
                    }
                    changeAction(RIGHT_LANDING + side);
                }
                x += dir * (speed / 2);
                y = jumpStartHeight - (int) (jumpHeight / 2 * Math.sin(actionCount * (PIE / n)));
                clampX();
                break;
            }
            case RIGHT_LANDING:
            case LEFT_LANDING:
                if (increaseActionCount() == ACTION_END) changeAction(RIGHT_IDLE + side);
                break;
            case RIGHT_IDLE:
            case LEFT_IDLE: {
                int next = nextAction(current);
                if (next != current) changeAction(next);
                if (increaseActionCount() % 3 == 2) increaseFrameCount();
                break;
            }
            case RIGHT_DIE:
            case LEFT_DIE: {
                int c = increaseActionCount();
                if (c == ACTION_END) enable = false;
                else if (c % 2 == 1) increaseFrameCount();
                break;
            }
            case RIGHT_STUN:
            case LEFT_STUN: {
                int c = increaseActionCount();
                if (c == ACTION_END) changeAction(RIGHT_UNBEATABLE + side);
                else if (c % 2 == 1) increaseFrameCount();
                break;
            }
            case RIGHT_FALL:
            case LEFT_FALL:
                x += dir * 5;
                clampX();
                y += FLOOR_HEIGHT / 7;
                if (increaseActionCount() == ACTION_END) {
                    floor--;
                    y = jumpStartHeight = floorY(floor);
                    // 한 층 더 떨어져야 한다면 다시 낙하. (원본은 왼쪽 낙하만 LEFT_IDLE 이라 몬스터를 못 밟았다)
                    changeAction((noGround() ? RIGHT_FALL : RIGHT_LANDING) + side);
                }
                break;
            case RIGHT_UNBEATABLE:
            case LEFT_UNBEATABLE: {
                int next = nextAction(current);
                if (next != current) {
                    changeAction(next);
                    return;
                }
                int c = increaseActionCount();
                if (c == ACTION_END) changeAction(RIGHT_IDLE + side);
                else if (c % 2 == 1) increaseFrameCount();
                break;
            }
            default:
                break;
        }
    }

    private void clampX() {
        x = Math.max(0, Math.min(x, map.width * TILE_PIXEL + WIN_WIDTH / 2));
    }

    float lerpX(float t) {
        return prevX + (x - prevX) * t;
    }

    float lerpY(float t) {
        return prevY + (y - prevY) * t;
    }

    void draw(Platform p, float camera, float viewWidth, float t) {
        float dx = lerpX(t) - camera + viewWidth / 2 - FRAME_WIDTH / 2;
        Platform.Sprite s = sprite[action];
        if (s == null || dx < -FRAME_WIDTH || dx > viewWidth) return;
        p.draw(s, frameCount * FRAME_WIDTH, 0, FRAME_WIDTH, s.h, dx, lerpY(t), FRAME_WIDTH, s.h);
    }
}
