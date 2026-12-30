package com.develup4.tobbit;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** 안드로이드 없이 같은 게임 로직을 돌려 화면을 저장하고 자동 플레이로 검증한다. 인자: assets 폴더, 출력 폴더 */
public final class DesktopTest implements Platform {
    static final class Img extends Sprite { BufferedImage b; }
    final File assets, out;
    Graphics2D g;
    int missing, spoken;
    DesktopTest(File a, File o) { assets = a; out = o; }

    public Sprite loadImage(String path) {
        File f = new File(assets, "Image/" + path + ".png");
        if (!f.exists()) { missing++; System.out.println("MISSING " + f); return null; }
        try { Img i = new Img(); i.b = ImageIO.read(f); i.w = i.b.getWidth(); i.h = i.b.getHeight(); return i; }
        catch (IOException e) { throw new RuntimeException(e); }
    }
    public void freeImage(Sprite s) { ((Img) s).b = null; }
    public InputStream openScript(int n) throws IOException { return new FileInputStream(new File(assets, "Script/" + n + ".tsr")); }
    void need(String p) { if (!new File(assets, p).exists()) { missing++; System.out.println("MISSING " + p); } }
    public void playBgm(String f) { if (f != null) need("Sound/BGM/" + f); }
    public void pauseBgm(boolean p) { }
    public void loadWords(Iterable<String> w) { for (String s : w) need("Sound/Pronounce/" + s + ".ogg"); }
    public void playWord(String w) { spoken++; }
    public void draw(Sprite s, float sx, float sy, float sw, float sh, float dx, float dy, float dw, float dh) {
        if (g == null) return;
        Graphics2D c = (Graphics2D) g.create();
        c.clip(new Rectangle2D.Float(dx, dy, dw, dh));
        c.translate(dx, dy); c.scale(dw / sw, dh / sh); c.translate(-sx, -sy);
        c.drawImage(((Img) s).b, 0, 0, null); c.dispose();
    }
    public void fillRect(int a, float x, float y, float w, float h) { if (g != null) { g.setColor(new Color(a, true)); g.fill(new Rectangle2D.Float(x, y, w, h)); } }
    public void fillRound(int a, float x, float y, float w, float h, float r) { if (g != null) { g.setColor(new Color(a, true)); g.fill(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2)); } }
    public void fillTriangle(int a, float x1, float y1, float x2, float y2, float x3, float y3) {
        if (g == null) return;
        Path2D p = new Path2D.Float(); p.moveTo(x1, y1); p.lineTo(x2, y2); p.lineTo(x3, y3); p.closePath(); g.setColor(new Color(a, true)); g.fill(p);
    }
    void shot(Game game, String name) throws IOException {
        BufferedImage b = new BufferedImage((int) game.viewWidth, 768, BufferedImage.TYPE_INT_RGB);
        g = b.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        game.render(1); g.dispose(); g = null; ImageIO.write(b, "png", new File(out, name + ".png"));
    }
    static void check(boolean ok, String m) { System.out.println((ok ? "ok   " : "FAIL ") + m); if (!ok) System.exitValue = 1; }
    static final class System { static int exitValue; static final PrintStream out = java.lang.System.out; }
    static void ticks(Game g, int n) { for (int i = 0; i < n; i++) g.tick(); }

    static void start(Game g, int stage) {
        g.tap((g.viewWidth - 1024) / 2 + 200 + stage % 2 * 400, 350 + stage / 2 * 200);
        ticks(g, 4);
        check(g.scene == Game.PLAY && g.map.stage == stage + 1, "stage " + (stage + 1) + " starts from a tap, monsters " + g.map.monsters.size());
    }

    public static void main(String[] a) throws Exception {
        DesktopTest p = new DesktopTest(new File(a[0]), new File(a[1]));
        Game g = new Game(p, new Random(7));
        g.viewWidth = 768 * 20f / 9;
        // 오프닝
        int n = 0; boolean s1 = false;
        while (n < 1800) { g.tick(); n++; if (n == 400) p.shot(g, "opening"); if (n == 1500) p.shot(g, "title"); }
        g.tap(500, 300); p.shot(g, "select"); check(g.scene == Game.STAGE_SELECT, "title tap -> stage select");

        for (int st = 0; st < 4; st++) {
            start(g, st);
            Random r = new Random(st);
            int t = 0, clear = -1, saw = 0, maxFloor = 0, stomp0 = p.spoken, total = g.map.monsters.size(); boolean shot = false;
            // 자동 플레이: 체력/시간은 고정하고 가까운 몬스터를 밟으러 다닌다
            while (g.scene == Game.PLAY && t < 400000) {
                Hero h = g.hero; if (clear < 0) { h.hp = 3; g.limitTime = 180 - t / 30 % 60; }
                Monster m = null; for (Monster c : g.map.monsters) if (c.enable && c.action != Const.RIGHT_DIE && c.action != Const.LEFT_DIE && c.floor <= h.floor + 1 && (m == null || Math.abs(c.x - h.x) + 300 * Math.abs(c.floor - h.floor) < Math.abs(m.x - h.x) + 300 * Math.abs(m.floor - h.floor))) m = c;
                boolean wander = t / 150 % 4 == 3;
                g.heldLeft = g.heldRight = g.heldJump = false;
                if (m != null && !wander) { int d = m.x - h.x; g.heldRight = d > 40; g.heldLeft = d < -40; g.heldJump = Math.abs(d) < 220 && r.nextInt(3) > 0 || m.floor > h.floor && g.map.tile(h.floor + 1, h.x) != 0; if (m.floor > h.floor && g.heldJump) g.heldLeft = g.heldRight = false; }
                else { boolean right = (t / 600) % 2 == 0; g.heldRight = right; g.heldLeft = !right; g.heldJump = r.nextInt(12) == 0; if (r.nextInt(8) == 0) { g.heldLeft = g.heldRight = false; g.heldJump = true; } }
                g.tick(); t++; maxFloor = Math.max(maxFloor, h.floor);
                if (h.y > 490 || h.floor < 0 || h.floor > 2 || h.x < 0) check(false, "hero out of world " + h.x + "," + h.y + "," + h.floor);
                if (!shot && t > 60) for (Monster c : g.map.monsters) if (c.enable && c.actionCount > 10 && (c.action == Const.RIGHT_DIE || c.action == Const.LEFT_DIE) && Math.abs(c.x - h.x) < 300 && h.floor > 0) { p.shot(g, "stage" + (st + 1)); shot = true; break; }
                if (g.map.isStageClear()) { if (clear < 0) clear = t; if (t == clear + 90) p.shot(g, "clear" + (st + 1)); }
            }
            check(g.scene == Game.STAGE_SELECT && p.spoken - stomp0 == total && maxFloor == 2, "stage " + (st + 1) + " cleared by bot, ticks " + clear + ", words spoken " + (p.spoken - stomp0) + "/" + total);
        }
        g.heldLeft = g.heldRight = g.heldJump = false;

        // 맵 오른쪽 끝에서 점프 (원본은 예외로 종료되던 곳), 다음 판 초기화
        start(g, 0); check(g.hero.y == 490 && g.hero.floor == 0 && g.hero.x == 0 && g.hero.hp == 3 && g.limitTime == 180, "hero state reset for next stage");
        g.hero.x = 160 * 64 + 500; g.heldJump = true; ticks(g, 40); g.heldRight = true; ticks(g, 60); g.heldJump = g.heldRight = false;
        check(true, "jump past the map edge does not crash");
        // 일시정지
        g.tap(g.viewWidth - 60, 60); int lt = g.limitTime; ticks(g, 90); check(g.paused && g.limitTime == lt, "pause stops the timer"); p.shot(g, "paused");
        g.tap(g.viewWidth / 2, 390); check(!g.paused, "resume");
        // 시간 초과
        g.limitTime = 0; g.hero.place(0, 0); for (int i = 0; i < 40 && g.hero.enable; i++) { g.hero.hp = 3; g.tick(); } ticks(g, 100); p.shot(g, "gameover"); ticks(g, 60);
        check(g.scene == Game.ENDING, "time over -> ending"); p.shot(g, "ending"); g.tap(10, 10); check(g.scene == Game.STAGE_SELECT, "ending tap -> stage select");
        // 가만히 서 있으면 세 번 맞고 게임오버
        start(g, 0); g.hero.x = 14 * 64; int lost = 0, hp = 3; for (int i = 0; i < 5000 && g.hero.enable; i++) { g.tick(); if (g.hero.hp < hp) { hp = g.hero.hp; lost++; } }
        check(lost == 3 && !g.hero.enable, "3 hits -> game over"); ticks(g, 160); check(g.scene == Game.ENDING, "death -> ending");
        g.back(); g.back(); g.back(); check(g.quit, "back x3 -> exit");
        check(p.missing == 0, "no missing assets");
        g.viewWidth = 1024; g.quit = false; start2(g); ticks(g, 10); p.shot(g, "ratio43");
        java.lang.System.exit(System.exitValue);
    }
    static void start2(Game g) { g.confirm(); start(g, 1); }
}
