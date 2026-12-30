package com.develup4.tobbit;

import java.io.IOException;
import java.io.InputStream;

/** 게임 로직이 안드로이드(또는 PC 테스트)에 요구하는 기능들. */
interface Platform {
    abstract class Sprite {
        int w, h;
    }

    Sprite loadImage(String path);          // assets/Image 기준, 확장자 제외. 없으면 null
    void freeImage(Sprite s);
    InputStream openScript(int stage) throws IOException;

    void playBgm(String file);              // assets/Sound/BGM 기준. null 이면 정지
    void pauseBgm(boolean paused);
    void loadWords(Iterable<String> words); // 발음 미리 읽기
    void playWord(String word);

    void draw(Sprite s, float sx, float sy, float sw, float sh, float dx, float dy, float dw, float dh);
    void fillRect(int argb, float x, float y, float w, float h);
    void fillRound(int argb, float x, float y, float w, float h, float r);
    void fillTriangle(int argb, float x1, float y1, float x2, float y2, float x3, float y3);
}
