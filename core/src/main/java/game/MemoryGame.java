package game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MemoryGame extends ApplicationAdapter {
    private static final float W = 440, H = 768;
    private static final int DARK = 0x2e1065, PURPLE = 0x6b21a8, LIGHT = 0xa78bfa,
            WHITE = 0xffffff, GREEN = 0xbbf7d0, BUTTON = 0xac82f4, BG = 0xf5f3ff;

    private static final String[] EMOJIS = {"1f435", "1f431", "1f436", "1f43c", "1f438", "1f981",
            "1f98a", "1f430", "1f42f", "1f428", "1f437", "1f419"};
    private static final String[] LEVEL_NAMES = {"ง่าย", "ปกติ", "ยาก"};
    private static final int[] PAIRS = {6, 8, 12};
    private static final int[] COLS = {3, 4, 4};

    private static class Card {
        int emoji;
        float x, y, size;
        float flip;          // 0 = คว่ำ, 1 = หงาย
        boolean open, done;
    }

    private SpriteBatch batch;
    private FitViewport viewport;
    private Art art;
    private Preferences prefs;
    private final Texture[] faces = new Texture[EMOJIS.length];
    private Texture joker, party;

    private final List<Card> cards = new ArrayList<>();
    private int level = 1;
    private Card first, second;   // second ไม่เป็น null = รอพลิกกลับ (ล็อกการกด)
    private float wait, elapsed;
    private int moves, found;
    private boolean started, won, newBest;

    @Override
    public void create() {
        batch = new SpriteBatch();
        viewport = new FitViewport(W, H);
        art = new Art();
        prefs = Gdx.app.getPreferences("memory-game");
        for (int i = 0; i < EMOJIS.length; i++) faces[i] = emoji(EMOJIS[i]);
        joker = emoji("1f0cf");
        party = emoji("1f389");
        startGame();
    }

    private Texture emoji(String code) {
        Texture t = new Texture(Gdx.files.internal("emoji/" + code + ".png"));
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return t;
    }

    private void startGame() {
        first = second = null;
        moves = found = 0;
        elapsed = wait = 0;
        started = won = newBest = false;

        int pairs = PAIRS[level], cols = COLS[level], rows = pairs * 2 / cols;
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < pairs; i++) {
            deck.add(i);
            deck.add(i);
        }
        Collections.shuffle(deck);

        float gap = 10;
        float size = (float) Math.floor(Math.min((408 - gap * (cols - 1)) / cols, (500 - gap * (rows - 1)) / rows));
        float left = (W - (size * cols + gap * (cols - 1))) / 2;

        cards.clear();
        for (int i = 0; i < deck.size(); i++) {
            Card c = new Card();
            c.emoji = deck.get(i);
            c.size = size;
            c.x = left + (i % cols) * (size + gap);
            c.y = 112 + (i / cols) * (size + gap);
            cards.add(c);
        }
    }

    private void flipCard(Card card) {
        if (second != null || card.open) return;
        started = true;
        card.open = true;

        if (first == null) {
            first = card;
            return;
        }
        moves++;
        if (first.emoji == card.emoji) {
            first.done = card.done = true;
            first = null;
            if (++found == PAIRS[level]) winGame();
        } else {
            second = card;
            wait = 0.8f;
        }
    }

    private void winGame() {
        won = true;
        int old = prefs.getInteger("best-" + level, 0);
        if (old == 0 || moves < old) {
            newBest = true;
            prefs.putInteger("best-" + level, moves);
            prefs.flush();
        }
    }

    private void update(float dt) {
        if (started && !won) elapsed += dt;
        if (second != null && (wait -= dt) <= 0) {
            first.open = second.open = false;
            first = second = null;
        }
        for (Card c : cards) {
            c.flip = c.open ? Math.min(1, c.flip + dt / 0.4f) : Math.max(0, c.flip - dt / 0.4f);
        }
    }

    @Override
    public void render() {
        update(Gdx.graphics.getDeltaTime());

        // ตำแหน่ง y ทั้งหมดนับจากขอบบนของจอ
        float tx = -1, ty = -1;
        if (Gdx.input.justTouched()) {
            Vector2 p = viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
            tx = p.x;
            ty = H - p.y;
        }
        for (Card c : cards) {
            if (hit(tx, ty, c.x, c.y, c.size, c.size)) flipCard(c);
        }

        ScreenUtils.clear(((BG >> 16) & 255) / 255f, ((BG >> 8) & 255) / 255f, (BG & 255) / 255f, 1);
        art.trim();
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        draw(joker, 70, 28, 30, 30);
        label("เกมเปิดไพ่จับคู่", W / 2 + 18, 43, 24, true, DARK);

        int best = prefs.getInteger("best-" + level, 0);
        label("ครั้งที่เปิด: " + moves, 80, 86, 16, false, PURPLE);
        label("เวลา: " + (int) elapsed + " วิ", W / 2, 86, 16, false, PURPLE);
        label("สถิติ: " + (best == 0 ? "-" : best + " ครั้ง"), 360, 86, 16, false, PURPLE);

        for (Card c : cards) drawCard(c);

        if (won) {
            draw(art.box(408, 44, 12, GREEN, GREEN, -1), 16, 620, 408, 44);
            draw(party, 24, 630, 24, 24);
            label("เก่งมาก! ใช้ " + moves + " ครั้ง " + (int) elapsed + " วินาที"
                    + (newBest ? " (สถิติใหม่!)" : ""), W / 2 + 14, 642, 15, true, DARK);
        }

        int chosen = -1;
        for (int i = 0; i < LEVEL_NAMES.length; i++) {
            float x = 80 + i * 96;
            boolean on = i == level;
            int fill = on ? DARK : BG;
            draw(art.box(88, 40, 20, fill, fill, on ? DARK : LIGHT), x, 674, 88, 40);
            label(LEVEL_NAMES[i], x + 44, 694, 16, false, on ? WHITE : DARK);
            if (hit(tx, ty, x, 674, 88, 40)) chosen = i;
        }
        draw(art.box(120, 40, 20, BUTTON, BUTTON, -1), 160, 722, 120, 40);
        label("เริ่มใหม่", W / 2, 742, 16, false, WHITE);
        batch.end();

        if (chosen >= 0) {
            level = chosen;
            startGame();
        } else if (hit(tx, ty, 160, 722, 120, 40)) {
            startGame();
        }
    }

    private void drawCard(Card c) {
        float width = c.size * Math.abs(1 - 2 * c.flip);   // จำลองการพลิกด้วยการบีบความกว้าง
        float x = c.x + (c.size - width) / 2;
        int s = (int) c.size;
        if (c.flip < 0.5f) {
            draw(art.box(s, s, 12, 0x7c3aed, LIGHT, -1), x, c.y, width, c.size);
            if (c.flip == 0) label("?", c.x + c.size / 2, c.y + c.size / 2, 26, true, WHITE);
        } else {
            int fill = c.done ? GREEN : WHITE;
            draw(art.box(s, s, 12, fill, fill, LIGHT), x, c.y, width, c.size);
            float icon = c.size * 0.6f, iw = icon * width / c.size;
            draw(faces[c.emoji], c.x + (c.size - iw) / 2, c.y + (c.size - icon) / 2, iw, icon);
        }
    }

    private void draw(Texture t, float x, float top, float w, float h) {
        batch.draw(t, x, H - top - h, w, h);
    }

    private void label(String s, float cx, float cy, int size, boolean bold, int color) {
        Texture t = art.text(s, size, bold, color);
        float w = t.getWidth() / (float) Art.SCALE, h = t.getHeight() / (float) Art.SCALE;
        draw(t, cx - w / 2, cy - h / 2, w, h);
    }

    private static boolean hit(float px, float py, float x, float y, float w, float h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        for (Texture t : faces) t.dispose();
        joker.dispose();
        party.dispose();
        art.dispose();
        batch.dispose();
    }
}
