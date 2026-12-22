package game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

/** สร้าง Texture ของข้อความไทยและกล่องมุมมน (วาดที่ 2 เท่าเพื่อความคมชัด) */
public class Art {
    public static final int SCALE = 2;
    private final Map<String, Texture> cache = new HashMap<>();
    private final Font regular = load("fonts/Sarabun-Regular.ttf");
    private final Font bold = load("fonts/Sarabun-Bold.ttf");

    private static Font load(String path) {
        try (InputStream in = Gdx.files.internal(path).read()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            throw new IllegalStateException("โหลดฟอนต์ไม่ได้: " + path, e);
        }
    }

    public Texture text(String s, int size, boolean isBold, int rgb) {
        return cache.computeIfAbsent("t|" + s + size + isBold + rgb, k -> {
            Font font = (isBold ? bold : regular).deriveFont((float) size * SCALE);
            Graphics2D probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
            FontMetrics m = probe.getFontMetrics(font);
            int w = m.stringWidth(s) + 4, h = m.getHeight();
            probe.dispose();

            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(font);
            g.setColor(new Color(rgb));
            g.drawString(s, 2, m.getAscent());
            g.dispose();
            return toTexture(img);
        });
    }

    /** กล่องมุมมน ไล่สีจาก top ไป bottom; border = -1 คือไม่มีขอบ */
    public Texture box(int w, int h, int radius, int top, int bottom, int border) {
        return cache.computeIfAbsent("b|" + w + "," + h + "," + radius + "," + top + "," + bottom + "," + border, k -> {
            int pw = w * SCALE, ph = h * SCALE, r = radius * SCALE * 2;
            BufferedImage img = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(top), pw, ph, new Color(bottom)));
            g.fillRoundRect(0, 0, pw, ph, r, r);
            if (border >= 0) {
                g.setColor(new Color(border));
                g.setStroke(new BasicStroke(2 * SCALE));
                g.drawRoundRect(SCALE, SCALE, pw - 2 * SCALE, ph - 2 * SCALE, r, r);
            }
            g.dispose();
            return toTexture(img);
        });
    }

    private static Texture toTexture(BufferedImage img) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            byte[] bytes = out.toByteArray();
            Pixmap pixmap = new Pixmap(bytes, 0, bytes.length);
            Texture t = new Texture(pixmap);
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            pixmap.dispose();
            return t;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** เรียกก่อนเริ่มวาดเฟรม เพื่อไม่ให้แคชโตไม่จำกัด */
    public void trim() {
        if (cache.size() > 200) dispose();
    }

    public void dispose() {
        cache.values().forEach(Texture::dispose);
        cache.clear();
    }
}
