package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.util.ArrayList;
import java.util.List;

/** Bölümleri sırayla listeler; seçilen açık bölümü giriş diyaloğuyla başlatır. */
public class LevelSelectScreen extends CampaignMenuScreen {

    private static final int   VISIBLE_ROWS = 8;
    private static final float ROW_HEIGHT   = 55f;
    private static final float LIST_TOP     = 560f;

    private final CampaignManager campaign = CampaignManager.getInstance();
    private final List<String> ids = campaign.getLevelIds();
    /** ids ile aynı sırada; dosyası hatalı olan bölüm için null. */
    private final List<LevelConfig> levels = new ArrayList<>();
    private int selected = 0;

    public LevelSelectScreen(Jgame game) {
        super(game);
        for (String id : ids) levels.add(load(id));
        // İmleç sıradaki bitmemiş bölümde başlasın.
        for (int i = 0; i < ids.size(); i++) {
            if (campaign.isUnlocked(ids.get(i)) && !campaign.isCompleted(ids.get(i))) {
                selected = i;
                break;
            }
        }
    }

    private LevelConfig load(String id) {
        try {
            return campaign.loadLevel(id);
        } catch (GdxRuntimeException e) {
            Gdx.app.error("Campaign", e.getMessage(), e);
            return null;
        }
    }

    @Override
    protected void draw() {
        drawCentered(Jgame.FONT_SIZE_64, game.bundle.get("campaign.title"), 690f, TITLE);

        int first = Math.max(0, Math.min(selected - VISIBLE_ROWS / 2, ids.size() - VISIBLE_ROWS));
        int last  = Math.min(ids.size(), first + VISIBLE_ROWS);
        for (int i = first; i < last; i++) {
            float y = LIST_TOP - (i - first) * ROW_HEIGHT;
            LevelConfig level = levels.get(i);
            String name = (i + 1) + ". " + (level == null ? ids.get(i) : level.displayName.get());
            Color color = i == selected ? SELECTED : canStart(i) ? NORMAL : DIM;
            if (i == selected) drawText(Jgame.FONT_SIZE_32, ">", 140f, y, 30f, Align.left, color);
            drawText(Jgame.FONT_SIZE_32, name, 172f, y, 470f, Align.left, color);
            drawText(Jgame.FONT_SIZE_32, status(i), 660f, y, 300f, Align.left, color);
        }
        drawCentered(Jgame.FONT_SIZE_16, game.bundle.get("campaign.hint"), 60f, DIM);
    }

    private String status(int i) {
        if (levels.get(i) == null)                return game.bundle.get("campaign.broken");
        if (campaign.isCompleted(ids.get(i)))     return game.bundle.get("campaign.completed");
        if (!campaign.isUnlocked(ids.get(i)))     return game.bundle.get("campaign.locked");
        return "";
    }

    private boolean canStart(int i) {
        return levels.get(i) != null && campaign.isUnlocked(ids.get(i));
    }

    @Override
    protected void handleInput() {
        if (input.up && selected > 0) {
            playSelect();
            selected--;
        }
        if (input.down && selected < ids.size() - 1) {
            playSelect();
            selected++;
        }
        if (input.back) {
            dispose();
            game.setScreen(new MainMenuScreen(game));
        } else if (input.confirm && canStart(selected)) {
            playConfirm();
            LevelConfig level = levels.get(selected);
            dispose();
            game.setScreen(new DialogueScreen(game, level.introDialogueId,
                    () -> game.setScreen(new CampaignGameScreen(game, level))));
        }
    }
}
