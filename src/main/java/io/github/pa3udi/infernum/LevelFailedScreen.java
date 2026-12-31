package io.github.pa3udi.infernum;

/** Campaign'de ölünce açılır: aynı bölümü tekrar dene ya da bölüm seçimine dön. */
public class LevelFailedScreen extends CampaignMenuScreen {

    private static final String[] OPTIONS = {"failed.retry", "failed.levels"};

    private final LevelConfig level;
    private final int score;
    private int selected = 0;

    public LevelFailedScreen(Jgame game, LevelConfig level, int score) {
        super(game);
        this.level = level;
        this.score = score;
    }

    @Override
    protected void draw() {
        drawCentered(Jgame.FONT_SIZE_96, game.bundle.get("failed.title"), 610f, TITLE);
        drawCentered(Jgame.FONT_SIZE_48, level.displayName.get(), 480f, NORMAL);
        drawCentered(Jgame.FONT_SIZE_32, game.bundle.format("game.ui.score", score), 410f, NORMAL);
        for (int i = 0; i < OPTIONS.length; i++) {
            String label = game.bundle.get(OPTIONS[i]);
            drawCentered(Jgame.FONT_SIZE_32, i == selected ? "> " + label + " <" : label,
                    320f - i * 60f, i == selected ? SELECTED : NORMAL);
        }
    }

    @Override
    protected void handleInput() {
        if (input.up && selected > 0) {
            playSelect();
            selected--;
        }
        if (input.down && selected < OPTIONS.length - 1) {
            playSelect();
            selected++;
        }
        if (input.confirm) {
            playConfirm();
            dispose();
            game.setScreen(selected == 0 ? new CampaignGameScreen(game, level) : new LevelSelectScreen(game));
        }
    }
}
