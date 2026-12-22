package game;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public class Launcher {
    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true"); // ใช้ AWT วาดข้อความไทย
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("เกมเปิดไพ่จับคู่");
        config.setWindowedMode(440, 768);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new MemoryGame(), config);
    }
}
