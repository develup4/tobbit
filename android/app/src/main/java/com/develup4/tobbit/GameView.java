package com.develup4.tobbit;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/** 화면 갱신, 고정 30Hz 진행, 터치/키 입력. */
final class GameView extends View {
    private static final float TICK_MS = 1000f / Const.FRAMERATE;

    private final AndroidPlatform platform;
    private final Game game;
    private boolean running;
    private long last;
    private float acc, scale = 1;
    private boolean keyLeft, keyRight, keyJump, touchLeft, touchRight, touchJump;
    private boolean menuTouch;             // 메뉴를 누른 손가락이 그대로 점프로 이어지지 않게

    GameView(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        platform = new AndroidPlatform(context);
        game = new Game(platform, new Random());
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        // 세로 768 에 맞추되, 4:3 보다 좁은 화면이면 가로 1024 에 맞춘다
        scale = Math.min(h / (float) Const.WIN_HEIGHT, w / (float) Const.WIN_WIDTH);
        game.viewWidth = Math.min(w / scale, 2048);
    }

    private float offsetX() {
        return (getWidth() - game.viewWidth * scale) / 2;
    }

    private float offsetY() {
        return (getHeight() - Const.WIN_HEIGHT * scale) / 2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        if (running) {
            acc += Math.min(now - last, 200);
            while (acc >= TICK_MS) {
                acc -= TICK_MS;
                game.heldLeft = keyLeft || touchLeft;
                game.heldRight = keyRight || touchRight;
                game.heldJump = keyJump || touchJump;
                int before = game.scene;
                game.tick();
                if (before != game.scene) acc = 0;
            }
        }
        last = now;

        canvas.drawColor(0xFF000000);
        canvas.save();
        canvas.translate(offsetX(), offsetY());
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, game.viewWidth, Const.WIN_HEIGHT);
        platform.canvas = canvas;
        game.render(acc / TICK_MS);
        platform.canvas = null;
        canvas.restore();
        if (running) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int i = e.getActionIndex();
            if (action == MotionEvent.ACTION_DOWN) menuTouch = game.scene != Game.PLAY || game.paused;
            game.tap(logicalX(e, i), logicalY(e, i));
        }
        touchLeft = touchRight = touchJump = false;
        if (menuTouch || action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) return true;
        int released = action == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i == released) continue;
            float x = logicalX(e, i), y = logicalY(e, i);
            touchLeft |= game.isLeftZone(x, y);
            touchRight |= game.isRightZone(x, y);
            touchJump |= game.isJumpZone(x, y);
        }
        return true;
    }

    private float logicalX(MotionEvent e, int i) {
        return (e.getX(i) - offsetX()) / scale;
    }

    private float logicalY(MotionEvent e, int i) {
        return (e.getY(i) - offsetY()) / scale;
    }

    /** 블루투스 키보드/게임패드 */
    boolean key(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN, first = down && e.getRepeatCount() == 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                keyLeft = down;
                if (first) game.moveCursor(-1, 0);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                keyRight = down;
                if (first) game.moveCursor(1, 0);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (first) game.moveCursor(0, -1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (first) game.moveCursor(0, 1);
                return true;
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_BUTTON_A:
                keyJump = down;
                if (first && game.scene != Game.PLAY) game.confirm();
                else if (first) game.jumpLatch = true;
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_BUTTON_START:
                if (first) game.confirm();
                return true;
            default:
                return false;
        }
    }

    boolean back() {
        game.back();
        return game.quit;
    }

    void resume() {
        running = true;
        last = SystemClock.uptimeMillis();
        platform.resumeApp(game.paused);
        invalidate();
    }

    void pause() {
        running = false;
        keyLeft = keyRight = keyJump = touchLeft = touchRight = touchJump = false;
        game.setPaused(true);
        platform.pauseApp();
    }

    void release() {
        platform.release();
    }
}
