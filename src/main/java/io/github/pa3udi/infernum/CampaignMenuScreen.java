package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** Campaign'in oyun dışı ekranlarının ortak kısmı: kamera, metin çizimi ve menü girdisi. */
abstract class CampaignMenuScreen implements Screen {

    protected static final float UI_WIDTH  = 1024f;
    protected static final float UI_HEIGHT = 768f;

    protected static final Color TITLE    = new Color(1f, 0.3f, 0.2f, 1f);
    protected static final Color SELECTED = new Color(1f, 1f, 0f, 1f);
    protected static final Color NORMAL   = Color.WHITE;
    protected static final Color DIM      = new Color(0.55f, 0.55f, 0.55f, 1f);

    protected final Jgame game;
    protected final SpriteBatch batch = new SpriteBatch();
    protected final MenuInput input = new MenuInput();

    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport viewport = new ExtendViewport(UI_WIDTH, UI_HEIGHT, camera);

    protected CampaignMenuScreen(Jgame game) {
        this.game = game;
        centerCamera();
    }

    /** batch açıkken çağrılır. */
    protected abstract void draw();

    /** Çizimden sonra çağrılır; ekran değiştirmek ve dispose etmek burada güvenlidir. */
    protected abstract void handleInput();

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.08f, 0.02f, 0.03f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        draw();
        batch.end();

        input.update();
        handleInput();
    }

    protected void drawText(int fontSize, String text, float x, float y, float width, int align, Color color) {
        BitmapFont font = game.getFont(fontSize);
        font.setColor(color);
        font.draw(batch, text, x, y, width, align, true);
        font.setColor(Color.WHITE); // fontlar tüm ekranlarda ortak
    }

    protected void drawCentered(int fontSize, String text, float y, Color color) {
        drawText(fontSize, text, 0, y, UI_WIDTH, Align.center, color);
    }

    protected static void playSelect() {
        Assets.getSound(Assets.Sounds.SELECT).play(AbstractGameScreen.getMasterSound());
    }

    protected static void playConfirm() {
        Assets.getSound(Assets.Sounds.CONFIRM).play(AbstractGameScreen.getMasterSound());
    }

    private void centerCamera() {
        camera.position.set(UI_WIDTH / 2f, UI_HEIGHT / 2f, 0);
        camera.update();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        centerCamera();
    }

    @Override public void show()   {}
    @Override public void pause()  {}
    @Override public void resume() {}
    @Override public void hide()   {}

    @Override
    public void dispose() {
        batch.dispose();
    }
}
