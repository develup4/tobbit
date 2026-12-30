package com.develup4.tobbit;

import static com.develup4.tobbit.Const.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/** CGameMap + CItem */
final class GameMap {
    private static final int ITEM_CODE = 2, SCROLL_DIFFERENCE = 3;

    private static final class Item {
        int x, floor;
        boolean enable = true;
    }

    int stage = 1, width;
    private int[][] tiles = new int[NUM_FLOOR][0];
    final List<Monster> monsters = new ArrayList<Monster>();
    private final List<Item> items = new ArrayList<Item>();
    private final HashMap<String, Platform.Sprite> sprites = new HashMap<String, Platform.Sprite>();
    private Platform.Sprite fixed, background, foreground, log;
    private final Platform.Sprite carrot, alphabet;
    private final Platform p;
    private final Random random;

    GameMap(Platform p, Random random) {
        this.p = p;
        this.random = random;
        carrot = p.loadImage("UI/Carrot");
        alphabet = p.loadImage("UI/Alphabet");
    }

    /** 픽셀 x 위치의 타일. 맵 밖은 빈 칸 (원본은 여기서 예외로 종료됐다). */
    int tile(int floor, int px) {
        int i = px < 0 ? -1 : px / TILE_PIXEL;
        return i < 0 || i >= tiles[floor].length ? 0 : tiles[floor][i];
    }

    void load(int stage, Hero hero) {
        this.stage = stage;
        for (Platform.Sprite s : sprites.values()) if (s != null) p.freeImage(s);
        sprites.clear();
        monsters.clear();
        items.clear();

        LinkedHashSet<String> words = new LinkedHashSet<String>();
        InputStream in = null;
        try {
            in = p.openScript(stage);
            Scanner sc = new Scanner(in, "US-ASCII");
            String[] names = new String[sc.nextInt()];
            for (int i = 0; i < names.length; i++) names[i] = sc.next();
            width = sc.nextInt();
            tiles = new int[NUM_FLOOR][width];
            for (int floor = NUM_FLOOR - 1; floor >= 0; floor--) {
                for (int i = 0; i < width; i++) {
                    int code = sc.nextInt();
                    tiles[floor][i] = code > 0 ? 1 : 0;
                    if (code == ITEM_CODE) {
                        Item item = new Item();
                        item.x = i * TILE_PIXEL;
                        item.floor = floor;
                        items.add(item);
                    } else if (code > ITEM_CODE) {
                        String word = names[code - ITEM_CODE - 1];
                        Monster m = new Monster(this, hero, p, random, i * TILE_PIXEL, floor, word);
                        m.loadSprites(p, "Monster/" + word, sprites);
                        monsters.add(m);
                        words.add(word);
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("stage " + stage, e);
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
                // 읽기 전용이라 무시해도 된다
            }
        }
        p.loadWords(words);
        fixed = mapImage("Fixed");
        background = mapImage("Background");
        foreground = mapImage("Foreground");
        log = mapImage("LogTree");
    }

    private Platform.Sprite mapImage(String name) {
        Platform.Sprite s = p.loadImage("Map/" + stage + "/" + name);
        sprites.put("Map/" + name, s);
        return s;
    }

    void act(Hero hero) {
        for (Item item : items) {
            if (item.enable && hero.floor == item.floor && Math.abs(hero.x - item.x) < UI_W / 2
                    && Math.abs(hero.y - (LAND_HEIGHT - item.floor * FLOOR_HEIGHT)) < FRAME_HEIGHT) {
                hero.increaseHp();
                item.enable = false;
            }
        }
        for (Monster m : monsters) {
            m.savePrev();
            if (m.enable) m.act();
        }
    }

    boolean isStageClear() {
        for (Monster m : monsters) if (m.enable) return false;
        return true;
    }

    private void scroll(Platform.Sprite s, float offset, float viewWidth) {
        for (float dx = -(offset % s.w); dx < viewWidth; dx += s.w) p.draw(s, 0, 0, s.w, s.h, dx, 0, s.w, s.h);
    }

    void draw(float camera, float viewWidth, float t) {
        // 고정 배경: 넓은 화면에서는 오른쪽 끝 색을 이어서 채운다
        p.draw(fixed, 0, 0, fixed.w, fixed.h, 0, 0, fixed.w, fixed.h);
        if (viewWidth > fixed.w) p.draw(fixed, fixed.w - 2, 0, 1, fixed.h, fixed.w - 1, 0, viewWidth - fixed.w + 1, fixed.h);
        scroll(background, camera / SCROLL_DIFFERENCE, viewWidth);
        scroll(foreground, camera, viewWidth);

        float shift = viewWidth / 2 - camera;
        int first = Math.max(0, (int) (-shift / TILE_PIXEL) - 1);
        int last = Math.min(width - 1, (int) ((viewWidth - shift) / TILE_PIXEL) + 1);
        for (int floor = 1; floor < NUM_FLOOR; floor++) {
            for (int i = first; i <= last; i++) {
                if (tiles[floor][i] == 0) continue;
                int part = tile(floor, (i - 1) * TILE_PIXEL) == 0 ? 0 : tile(floor, (i + 1) * TILE_PIXEL) == 0 ? 2 : 1;
                p.draw(log, part * TILE_PIXEL, 0, TILE_PIXEL, TILE_PIXEL,
                        i * TILE_PIXEL + shift, LAND_HEIGHT - floor * FLOOR_HEIGHT + TILE_PIXEL / 4, TILE_PIXEL, TILE_PIXEL);
            }
        }
        for (Item item : items) {
            if (item.enable)
                p.draw(carrot, 0, 0, UI_W, UI_H, item.x + shift, LAND_HEIGHT - item.floor * FLOOR_HEIGHT - UI_H / 2, UI_W, UI_H);
        }
        for (Monster m : monsters) if (m.enable) m.draw(p, camera, viewWidth, t);
    }

    /** 단어는 토빗에게 가려지지 않도록 맨 위에 그린다. */
    void drawWords(float camera, float viewWidth, float t) {
        for (Monster m : monsters) if (m.enable) m.drawWord(p, alphabet, camera, viewWidth, t);
    }
}
