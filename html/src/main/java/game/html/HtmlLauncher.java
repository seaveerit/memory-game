package game.html;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.gwt.GwtApplication;
import com.badlogic.gdx.backends.gwt.GwtApplicationConfiguration;
import game.MemoryGame;

public class HtmlLauncher extends GwtApplication {
    @Override
    public GwtApplicationConfiguration getConfig() {
        return new GwtApplicationConfiguration(true); // ปรับขนาดตามหน้าจอ
    }

    @Override
    public ApplicationListener createApplicationListener() {
        return new MemoryGame();
    }
}
