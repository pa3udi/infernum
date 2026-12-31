package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;

/** Bir diyaloğu satır satır gösterir, bitince onFinished'i bir kez çağırır. */
public class DialogueScreen extends CampaignMenuScreen {

    private static final float PORTRAIT_SIZE = 192f;
    private static final float MARGIN        = 80f;

    private final Array<DialogueLine> lines;
    private final Runnable onFinished;
    private int index = 0;
    private Texture portrait;

    public DialogueScreen(Jgame game, String dialogueId, Runnable onFinished) {
        super(game);
        this.lines      = CampaignManager.getInstance().loadDialogue(dialogueId);
        this.onFinished = onFinished;
        loadPortrait();
    }

    @Override
    public void render(float delta) {
        // Constructor'da bitirilemez: bizi açan setScreen, onFinished'in açtığı ekranı ezerdi.
        if (lines.isEmpty()) finish();
        else super.render(delta);
    }

    @Override
    protected void draw() {
        DialogueLine line = lines.get(index);
        float textX = MARGIN;
        if (portrait != null) {
            batch.draw(portrait, MARGIN, 260f, PORTRAIT_SIZE, PORTRAIT_SIZE);
            textX += PORTRAIT_SIZE + 40f;
        }
        float textWidth = UI_WIDTH - MARGIN - textX;
        if (line.speaker != null) {
            drawText(Jgame.FONT_SIZE_48, line.speaker, textX, 452f, textWidth, Align.left, TITLE);
        }
        drawText(Jgame.FONT_SIZE_32, line.text.get(), textX, 380f, textWidth, Align.left, NORMAL);
        drawCentered(Jgame.FONT_SIZE_16, game.bundle.get("dialogue.hint"), 60f, DIM);
    }

    @Override
    protected void handleInput() {
        if (!input.confirm && !Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        playSelect();
        index++;
        if (index < lines.size) loadPortrait();
        else finish();
    }

    private void finish() {
        dispose();
        onFinished.run();
    }

    private void loadPortrait() {
        disposePortrait();
        String path = lines.isEmpty() ? null : lines.get(index).portrait;
        if (path == null) return;
        try {
            portrait = new Texture(Gdx.files.internal(path));
        } catch (GdxRuntimeException e) {
            Gdx.app.error("Campaign", "Portre açılamadı: " + path, e);
        }
    }

    private void disposePortrait() {
        if (portrait != null) portrait.dispose();
        portrait = null;
    }

    @Override
    public void dispose() {
        super.dispose();
        disposePortrait();
    }
}
