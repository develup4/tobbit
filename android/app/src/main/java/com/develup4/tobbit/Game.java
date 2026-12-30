package com.develup4.tobbit;

import static com.develup4.tobbit.Const.*;

import java.util.HashMap;
import java.util.Random;

/** CGame + 각 씬(CTitle, CStageSelect, CPlay, CEnding). 논리 해상도는 세로 768 고정, 가로는 화면 비율에 맞춘다. */
final class Game {
    static final int TITLE = 0, STAGE_SELECT = 1, PLAY = 2, ENDING = 3;
    private static final int OPENING_END_FRAME = 21;
    private static final int BUTTON = 0x66FFFFFF, BUTTON_ON = 0xB3FFFFFF, GLYPH = 0xCC333333;

    final Platform p;
    final GameMap map;
    final Hero hero;
    int scene = -1;
    boolean paused, quit;
    float viewWidth = WIN_WIDTH;

    // 입력: held 는 누르고 있는 상태, jumpLatch 는 틱 사이의 짧은 탭을 놓치지 않기 위한 것
    boolean heldLeft, heldRight, heldJump, jumpLatch;

    private final Platform.Sprite tobbit, toroshi, tobbitTalk, toroshiTalk, titleBg, title, touch;
    private final Platform.Sprite stageBg, select, endingBg, carrot, arabic, gameOver, stageClear, pausedText, resume, toStages, loading;

    private int titleFrame, titleTicks, tobbitState, toroshiState;
    private boolean titleBlink;
    int selected;
    private int loadDelay = -1;
    private int endImageIndex, timeTicks;
    int limitTime;

    Game(Platform p, Random random) {
        this.p = p;
        map = new GameMap(p, random);
        hero = new Hero(map);
        hero.loadSprites(p, "Hero", new HashMap<String, Platform.Sprite>());
        tobbit = p.loadImage("UI/Title/Tobbit");
        toroshi = p.loadImage("UI/Title/Toroshi");
        tobbitTalk = p.loadImage("UI/Title/TobbitTalkBallon");
        toroshiTalk = p.loadImage("UI/Title/ToroshiTalkBallon");
        titleBg = p.loadImage("UI/Title/Background");
        title = p.loadImage("UI/Title/Title");
        touch = p.loadImage("UI/TouchToStart");
        stageBg = p.loadImage("UI/StageSelect/Background");
        select = p.loadImage("UI/StageSelect/Select");
        endingBg = p.loadImage("UI/Ending/Ending");
        carrot = p.loadImage("UI/Carrot");
        arabic = p.loadImage("UI/Arabic");
        gameOver = p.loadImage("UI/GameOver");
        stageClear = p.loadImage("UI/StageClear");
        pausedText = p.loadImage("UI/Paused");
        resume = p.loadImage("UI/Resume");
        toStages = p.loadImage("UI/ToStages");
        loading = p.loadImage("UI/Loading");
        changeScene(TITLE);
    }

    private void changeScene(int next) {
        scene = next;
        paused = false;
        jumpLatch = false;
        loadDelay = -1;
        switch (next) {
            case TITLE:
                p.playBgm("Title.ogg");
                break;
            case STAGE_SELECT:
                p.playBgm("StageSelect.ogg");
                break;
            case PLAY:
                hero.init();
                endImageIndex = 0;
                limitTime = LIMIT_TIME;
                timeTicks = 0;
                p.playBgm(map.stage + ".mp3");
                break;
            default:
                p.playBgm("Ending.ogg");
                break;
        }
    }

    // ---------------------------------------------------------------- 진행 (초당 30번)

    void tick() {
        switch (scene) {
            case TITLE:
                tickTitle();
                break;
            case STAGE_SELECT:
                // "불러오는 중"이 화면에 한 번 나온 뒤에 읽는다
                if (loadDelay > 0 && --loadDelay == 0) {
                    map.load(selected + 1, hero);
                    changeScene(PLAY);
                }
                break;
            case PLAY:
                if (!paused) tickPlay();
                break;
            default:
                break;
        }
    }

    /** 원본의 Sleep() 연출 시간을 틱으로 환산 (음악과 박자가 맞는다). */
    private static int titleDuration(int frame) {
        int ms = frame == 1 ? 2400 : frame == 2 ? 2300 : frame == 3 ? 1170 : frame == 20 ? 350 + 1500
                : frame < OPENING_END_FRAME ? 850 + 1500 : 850;
        return Math.round(ms * FRAMERATE / 1000f);
    }

    private void tickTitle() {
        if (--titleTicks > 0) return;
        if (titleFrame < OPENING_END_FRAME) {
            titleFrame++;
            if (titleFrame == 13) toroshiState++;
            if (titleFrame == 15) tobbitState++;
            if (titleFrame == 18) {
                tobbitState--;
                toroshiState--;
            }
        }
        if (titleFrame >= OPENING_END_FRAME) titleBlink = !titleBlink;
        titleTicks = titleDuration(titleFrame);
    }

    private void tickPlay() {
        boolean clear = map.isStageClear();
        boolean control = hero.enable;
        hero.left = heldLeft && control;
        hero.right = heldRight && control;
        hero.jump = (heldJump || jumpLatch) && control;
        jumpLatch = false;

        hero.savePrev();
        map.act(hero);
        hero.act();

        if (!clear && hero.enable && ++timeTicks >= FRAMERATE) {
            timeTicks = 0;
            if (--limitTime < 0) {
                limitTime = 0;
                hero.enable = false;
            }
        }
        if (map.isStageClear() || !hero.enable) {
            endImageIndex += 10;
            if (endImageIndex > END_IMAGE_WIDTH + 600) changeScene(map.isStageClear() ? STAGE_SELECT : ENDING);
        }
    }

    // ---------------------------------------------------------------- 입력

    private float menuX() {
        return (viewWidth - WIN_WIDTH) / 2;
    }

    private static boolean in(float x, float y, float l, float t, float w, float h) {
        return x >= l && x < l + w && y >= t && y < t + h;
    }

    /** 손가락이 닿는 순간. 좌표는 논리 좌표. */
    void tap(float x, float y) {
        switch (scene) {
            case TITLE:
            case ENDING:
                confirm();
                break;
            case STAGE_SELECT:
                for (int i = 0; i < 4; i++) {
                    if (in(x - menuX(), y, 130 + i % 2 * 400, 294 + i / 2 * 200, 354, 154)) {
                        if (loadDelay < 0) selected = i;
                        confirm();
                        return;
                    }
                }
                break;
            default:
                if (paused) {
                    if (in(x, y, viewWidth / 2 - 190, 340, 380, 100)) setPaused(false);
                    else if (in(x, y, viewWidth / 2 - 190, 470, 380, 100)) changeScene(STAGE_SELECT);
                } else if (in(x, y, viewWidth - 130, 0, 130, 130)) {
                    setPaused(true);
                } else if (isJumpZone(x, y)) {
                    jumpLatch = true;
                }
                break;
        }
    }

    boolean isLeftZone(float x, float y) {
        return y > 300 && x < 235;
    }

    boolean isRightZone(float x, float y) {
        return y > 300 && x >= 235 && x < viewWidth * 0.45f;
    }

    boolean isJumpZone(float x, float y) {
        return y > 200 && x > viewWidth * 0.55f;
    }

    /** 엔터 키에 해당 */
    void confirm() {
        if (scene == TITLE || scene == ENDING) changeScene(STAGE_SELECT);
        else if (scene == STAGE_SELECT && loadDelay < 0) loadDelay = 3;
        else if (scene == PLAY && paused) setPaused(false);
    }

    /** 스테이지 선택 커서 이동 (게임패드/키보드) */
    void moveCursor(int dx, int dy) {
        if (scene != STAGE_SELECT || loadDelay >= 0) return;
        int cx = Math.max(0, Math.min(1, selected % 2 + dx)), cy = Math.max(0, Math.min(1, selected / 2 + dy));
        selected = cy * 2 + cx;
    }

    void back() {
        if (scene == TITLE) quit = true;
        else if (scene == STAGE_SELECT) changeScene(TITLE);
        else if (scene == ENDING) changeScene(STAGE_SELECT);
        else setPaused(!paused);
    }

    void setPaused(boolean value) {
        if (scene != PLAY || paused == value) return;
        paused = value;
        p.pauseBgm(value);
    }

    // ---------------------------------------------------------------- 그리기

    /** @param t 직전 틱과 현재 틱 사이의 보간 비율 (0~1) */
    void render(float t) {
        switch (scene) {
            case TITLE:
                renderTitle();
                break;
            case STAGE_SELECT:
                renderMenuBackground(stageBg);
                whole(select, menuX() + 130 + selected % 2 * 400, 294 + selected / 2 * 200);
                if (loadDelay >= 0) {
                    p.fillRect(0x80000000, 0, 0, viewWidth, WIN_HEIGHT);
                    whole(loading, (viewWidth - loading.w) / 2, 360);
                }
                break;
            case PLAY:
                renderPlay(paused ? 1 : t);
                break;
            default:
                renderMenuBackground(endingBg);
                break;
        }
    }

    private void whole(Platform.Sprite s, float x, float y) {
        p.draw(s, 0, 0, s.w, s.h, x, y, s.w, s.h);
    }

    /** 메뉴 화면은 1024x768 그대로 가운데 두고, 위아래 장식 띠만 양옆으로 이어 붙인다. */
    private void renderMenuBackground(Platform.Sprite s) {
        float m = menuX();
        p.fillRect(0xFFFFFFFF, 0, 0, viewWidth, WIN_HEIGHT);
        if (m > 0) {
            for (int i = 0; i < 2; i++) {
                int y = i == 0 ? 0 : WIN_HEIGHT - 86;
                int h = i == 0 ? 60 : 86;
                p.draw(titleBg, WIN_WIDTH - m, y, m, h, 0, y, m + 1, h);
                p.draw(titleBg, 0, y, m, h, m + WIN_WIDTH - 1, y, m + 1, h);
            }
        }
        whole(s, m, 0);
    }

    private void renderTitle() {
        if (titleFrame <= 1) {
            p.fillRect(0xFFFFFFFF, 0, 0, viewWidth, WIN_HEIGHT);
            return;
        }
        float m = menuX();
        renderMenuBackground(titleBg);
        if (titleFrame >= OPENING_END_FRAME) {
            whole(title, m + 206, 170);
            if (titleBlink) whole(touch, (viewWidth - touch.w) / 2, 560);
            return;
        }
        if (titleFrame > 2) {
            p.draw(tobbit, tobbitState * 180, 0, 180, 380, m + 100, 300, 180, 380);
            p.draw(toroshi, toroshiState * 180, 0, 180, 380, m + 730, 300, 180, 380);
        }
        if (titleFrame > 3) {
            int sx = 210 * (titleFrame - 4);
            p.draw(tobbitTalk, sx, 0, 210, 180, m + 280, 320, 210, 180);
            p.draw(toroshiTalk, sx, 0, 210, 180, m + 500, 400, 210, 180);
        }
    }

    private void digit(int n, float x) {
        p.draw(arabic, n * UI_W, 0, UI_W, UI_H, x, 45, UI_W, UI_H);
    }

    private void renderPlay(float t) {
        float camera = hero.lerpX(t), c = viewWidth / 2;
        map.draw(camera, viewWidth, t);
        hero.draw(p, camera, viewWidth, t);
        map.drawWords(camera, viewWidth, t);

        // HP 당근, 제한시간
        for (int i = 0; i < hero.hp; i++) whole(carrot, viewWidth - 200 - i * UI_W, 10);
        digit(limitTime / 60, c - 80);
        digit(limitTime % 60 / 10, c);
        digit(limitTime % 10, c + 60);
        p.draw(arabic, 600, 0, 20, 90, c - 20, 45, 20, 90);

        boolean clear = map.isStageClear();
        if (clear || !hero.enable) {
            int w = Math.min(endImageIndex, END_IMAGE_WIDTH);
            if (w > 0) p.draw(clear ? stageClear : gameOver, 0, 0, w, END_IMAGE_HEIGHT, c - END_IMAGE_WIDTH / 2f, 200, w, END_IMAGE_HEIGHT);
        }

        if (!paused) {
            button(130, 650, 80, heldLeft && !heldRight);
            p.fillTriangle(GLYPH, 90, 650, 150, 612, 150, 688);
            button(330, 650, 80, heldRight);
            p.fillTriangle(GLYPH, 370, 650, 310, 612, 310, 688);
            button(viewWidth - 160, 630, 100, heldJump);
            p.fillTriangle(GLYPH, viewWidth - 160, 580, viewWidth - 207, 660, viewWidth - 113, 660);
            button(viewWidth - 70, 60, 42, false);
            p.fillRect(GLYPH, viewWidth - 84, 42, 9, 36);
            p.fillRect(GLYPH, viewWidth - 65, 42, 9, 36);
        } else {
            p.fillRect(0x99000000, 0, 0, viewWidth, WIN_HEIGHT);
            whole(pausedText, (viewWidth - pausedText.w) / 2f, 200);
            p.fillRound(0xFFFFD54A, c - 190, 340, 380, 100, 30);
            whole(resume, c - resume.w / 2f, 390 - resume.h / 2f);
            p.fillRound(0xFFFFFFFF, c - 190, 470, 380, 100, 30);
            whole(toStages, c - toStages.w / 2f, 520 - toStages.h / 2f);
        }
    }

    private void button(float cx, float cy, float r, boolean on) {
        p.fillRound(0x55000000, cx - r - 5, cy - r - 5, r * 2 + 10, r * 2 + 10, r + 5);
        p.fillRound(on ? BUTTON_ON : BUTTON, cx - r, cy - r, r * 2, r * 2, r);
    }
}
