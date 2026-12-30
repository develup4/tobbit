package com.develup4.tobbit;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

final class AndroidPlatform implements Platform {
    private static final String TAG = "Tobbit";
    private static final float BGM_VOLUME = 0.35f;      // 단어 발음이 잘 들리도록 배경음은 낮춘다

    private static final class BitmapSprite extends Sprite {
        Bitmap bitmap;
    }

    private final AssetManager assets;
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint shape = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Path path = new Path();
    private final HashMap<String, Integer> words = new HashMap<String, Integer>();
    private final SoundPool sounds;
    private MediaPlayer bgm;
    Canvas canvas;

    AndroidPlatform(Context context) {
        assets = context.getAssets();
        sounds = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).build();
    }

    @Override
    public Sprite loadImage(String name) {
        InputStream in = null;
        try {
            in = assets.open("Image/" + name + ".png");
            BitmapSprite s = new BitmapSprite();
            s.bitmap = BitmapFactory.decodeStream(in);
            if (s.bitmap == null) return null;
            s.w = s.bitmap.getWidth();
            s.h = s.bitmap.getHeight();
            return s;
        } catch (IOException e) {
            Log.w(TAG, "no image " + name);
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // 읽기 전용
                }
            }
        }
    }

    @Override
    public void freeImage(Sprite s) {
        // 직전 프레임이 아직 그려지는 중일 수 있으므로 recycle() 대신 GC 에 맡긴다
        ((BitmapSprite) s).bitmap = null;
    }

    @Override
    public InputStream openScript(int stage) throws IOException {
        return assets.open("Script/" + stage + ".tsr");
    }

    @Override
    public void playBgm(String file) {
        if (bgm != null) {
            bgm.release();
            bgm = null;
        }
        if (file == null) return;
        MediaPlayer m = new MediaPlayer();
        try {
            AssetFileDescriptor fd = assets.openFd("Sound/BGM/" + file);
            try {
                m.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            } finally {
                fd.close();
            }
            m.setLooping(true);
            m.setVolume(BGM_VOLUME, BGM_VOLUME);
            m.prepare();
            m.start();
            bgm = m;
        } catch (IOException e) {
            Log.w(TAG, "bgm " + file, e);
            m.release();
        }
    }

    @Override
    public void pauseBgm(boolean paused) {
        if (bgm == null) return;
        if (paused) bgm.pause();
        else bgm.start();
    }

    @Override
    public void loadWords(Iterable<String> list) {
        for (int id : words.values()) sounds.unload(id);
        words.clear();
        for (String w : list) {
            try {
                AssetFileDescriptor fd = assets.openFd("Sound/Pronounce/" + w + ".ogg");
                try {
                    words.put(w, sounds.load(fd, 1));
                } finally {
                    fd.close();
                }
            } catch (IOException e) {
                Log.w(TAG, "no sound " + w);
            }
        }
    }

    @Override
    public void playWord(String word) {
        Integer id = words.get(word);
        if (id != null) sounds.play(id, 1, 1, 1, 0, 1);
    }

    void pauseApp() {
        pauseBgm(true);
        sounds.autoPause();
    }

    void resumeApp(boolean gamePaused) {
        sounds.autoResume();
        if (!gamePaused) pauseBgm(false);
    }

    void release() {
        playBgm(null);
        sounds.release();
    }

    @Override
    public void draw(Sprite s, float sx, float sy, float sw, float sh, float dx, float dy, float dw, float dh) {
        Bitmap b = ((BitmapSprite) s).bitmap;
        if (b == null) return;
        src.set((int) sx, (int) sy, (int) (sx + sw), (int) (sy + sh));
        dst.set(dx, dy, dx + dw, dy + dh);
        canvas.drawBitmap(b, src, dst, image);
    }

    @Override
    public void fillRect(int argb, float x, float y, float w, float h) {
        shape.setColor(argb);
        canvas.drawRect(x, y, x + w, y + h, shape);
    }

    @Override
    public void fillRound(int argb, float x, float y, float w, float h, float r) {
        shape.setColor(argb);
        dst.set(x, y, x + w, y + h);
        canvas.drawRoundRect(dst, r, r, shape);
    }

    @Override
    public void fillTriangle(int argb, float x1, float y1, float x2, float y2, float x3, float y3) {
        shape.setColor(argb);
        path.reset();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        canvas.drawPath(path, shape);
    }
}
