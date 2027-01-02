package io.github.pa3udi.infernum;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

public class HUD {
    private BitmapFont font;
    private ShapeRenderer shapeRenderer;
    private Texture heartTex;
    private Texture heartEmptyTex;
    private Texture regenHeartTex;
    private Texture hotbar1;
    private Texture hotbar2;
    private Texture hotbar3;
    private Texture timeGunTex;
    private SlowTime slowTime;
    private Jgame game;
    private EntityManager entityManager;
    private OrthographicCamera worldCamera;
    private OrthographicCamera uiCamera;

    public static String hudcolornum = "WHITE";
    private static Color hudcolor = Color.WHITE;
    private final Color barColor = new Color();
    public static float hudScale = 1f;

    private static final Weapons.WeaponType[] HOTBAR_ORDER =
            {Weapons.WeaponType.PISTOL, Weapons.WeaponType.SHOTGUN, Weapons.WeaponType.SMG};

    private static final float HOTBAR_PIXEL = 5f;

    private static final float UI_WIDTH  = 1024f;
    private static final float UI_HEIGHT = 768f;

    public HUD(BitmapFont font, ShapeRenderer shapeRenderer,
               Texture heartTex, Texture heartEmptyTex, Texture regenHeartTex,
               Texture hotbar1, Texture hotbar2, Texture hotbar3,
               Texture timeGunTex, SlowTime slowTime,
               Jgame game, EntityManager entityManager,
               OrthographicCamera worldCamera, OrthographicCamera uiCamera) {
        this.font          = font;
        this.shapeRenderer = shapeRenderer;
        this.heartTex      = heartTex;
        this.heartEmptyTex = heartEmptyTex;
        this.regenHeartTex = regenHeartTex;
        this.hotbar1       = hotbar1;
        this.hotbar2       = hotbar2;
        this.hotbar3       = hotbar3;
        this.timeGunTex    = timeGunTex;
        this.slowTime      = slowTime;
        this.game          = game;
        this.entityManager = entityManager;
        this.worldCamera   = worldCamera;
        this.uiCamera      = uiCamera;
    }

    public void render(SpriteBatch batch, Player player,
                       boolean isSlowed, float slowRemaining,
                       int score, GameTickManager.TickTimer bayonetCooldown,
                       int currentTick) {
        if (slowTime.isActive(currentTick)) drawSlowTimeTint();
        drawHealthBars(batch);
        batch.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        renderUI(batch, isSlowed, slowRemaining, score);
        renderHotbar(batch, player);
        renderHearts(batch, player);
        if (player.hasWeapon(Weapons.WeaponType.BAYONET)) {
            renderBayonetCooldownBar(batch, bayonetCooldown, currentTick);
        }
        if (player.hasWeapon(Weapons.WeaponType.TIME_GUN)) renderSlowTimeBar(batch, currentTick);
        batch.end();
    }

    private void renderUI(SpriteBatch batch, boolean isSlowed, float slowRemaining, int score) {
        font.setColor(hudcolor);
        if (isSlowed) {
            font.getData().setScale(hudScale);
            font.draw(batch, game.bundle.format("game.ui.slowed", slowRemaining), UI_WIDTH / 2, UI_HEIGHT - 20);
            font.getData().setScale(hudScale);
        }
        font.getData().setScale(hudScale);
        font.draw(batch, game.bundle.format("game.ui.score", score), UI_WIDTH / 2, 38);
        font.getData().setScale(hudScale);
    }

    private void renderHotbar(SpriteBatch batch, Player player) {
        float hotbarWidth  = 100;
        float hotbarHeight = 260;
        float hotbarX      = UI_WIDTH + (hotbarWidth / 2);
        float hotbarY      = (UI_HEIGHT / 2) - (hotbarHeight / 2);

        if (player != null && player.getWeapon() == null) return;

        Weapons.WeaponType selected = player == null ? Weapons.WeaponType.PISTOL : player.getWeapon().getType();
        boolean timeGunSelected = selected == Weapons.WeaponType.TIME_GUN;
        boolean hasTimeGun = player != null && player.hasWeapon(Weapons.WeaponType.TIME_GUN);
        if (hasTimeGun && !timeGunSelected) renderTimeGunSlot(batch, hotbarX, hotbarY + hotbarHeight, false);

        Texture current = switch (selected) {
            case SHOTGUN -> hotbar2;
            case SMG -> hotbar3;
            default -> hotbar1;
        };
        // Resimde üç kutu üst üste: 17 piksel arayla, 18 piksel boyunda. Sadece sahip olunanlar çizilir.
        for (int i = 0; i < HOTBAR_ORDER.length; i++) {
            if (player != null && !player.hasWeapon(HOTBAR_ORDER[i])) continue;
            int top = i * 17;
            int bottom = top + 18;
            if (!timeGunSelected) {
                drawHotbarRows(batch, current, hotbarX, hotbarY + hotbarHeight, top, bottom);
                continue;
            }
            // Üçü de seçili değil: ilk kutu hotbar3'te, geri kalanı hotbar1'de seçilmemiş haliyle var.
            if (top < 18) drawHotbarRows(batch, hotbar3, hotbarX, hotbarY + hotbarHeight, top, Math.min(bottom, 18));
            if (bottom > 18) drawHotbarRows(batch, hotbar1, hotbarX, hotbarY + hotbarHeight, Math.max(top, 18), bottom);
        }

        if (timeGunSelected) renderTimeGunSlot(batch, hotbarX, hotbarY + hotbarHeight, true);
    }

    private void drawHotbarRows(SpriteBatch batch, Texture hotbar, float x, float topY, int fromRow, int toRow) {
        batch.draw(hotbar, x, topY - toRow * HOTBAR_PIXEL, hotbar.getWidth() * HOTBAR_PIXEL, (toRow - fromRow) * HOTBAR_PIXEL,
                0, fromRow, hotbar.getWidth(), toRow - fromRow, false, false);
    }

    /** Hotbar resimlerinde olmayan 4. kutu; çerçevesi ilk kutudan alınır. */
    private void renderTimeGunSlot(SpriteBatch batch, float x, float topY, boolean selected) {
        Texture frame = selected ? hotbar1 : hotbar3;
        float px = HOTBAR_PIXEL;
        float width = frame.getWidth() * px, height = 18 * px;
        float y = topY - 51 * px - height;
        batch.draw(frame, x, y + height - px, width, px, 0, 0, frame.getWidth(), 1, false, false);
        batch.draw(frame, x, y, width, px, 0, 0, frame.getWidth(), 1, false, false);
        batch.draw(frame, x, y, px, height, 0, 0, 1, 18, false, false);
        batch.draw(frame, x + width - px, y, px, height, 0, 0, 1, 18, false, false);

        float iconWidth = 16 * px;
        float iconHeight = iconWidth * timeGunTex.getHeight() / timeGunTex.getWidth();
        batch.draw(timeGunTex, x + (width - iconWidth) / 2f, y + (height - iconHeight) / 2f, iconWidth, iconHeight);
    }

    private void renderHearts(SpriteBatch batch, Player player) {
        int   maxHp    = 3;
        float heartSize = 64 * hudScale;
        float startX   = 20;
        float startY   = UI_HEIGHT - 58 * hudScale;

        for (int i = 0; i < maxHp; i++) {
            Texture heart;
            if (i < player.getHp()) {
                heart = player.isRegenHeart(i) ? regenHeartTex : heartTex;
            } else {
                heart = heartEmptyTex;
            }
            batch.draw(heart, startX + i * (heartSize + 5), startY, heartSize, heartSize);
        }
    }

    private void drawHealthBars(SpriteBatch batch) {
        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (Entity e : entityManager.getAll()) {
            if (!e.isDead()) drawBar(e.getX(), e.getY(), e.getHp(), e.getMaxHp());
        }
        shapeRenderer.end();
    }

    private void drawBar(float x, float y, int hp, int maxHp) {
        if (hp <= 0) return;
        float bw = 64f, bh = 7f;
        float bx = x, by = y + 68f;

        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.85f);
        shapeRenderer.rect(bx, by, bw, bh);

        float ratio = MathUtils.clamp((float) hp / maxHp, 0f, 1f);
        if (ratio > 0.5f) shapeRenderer.setColor(0.2f, 0.85f, 0.2f, 1f);
        else               shapeRenderer.setColor(0.85f, 0.3f, 0.1f, 1f);
        shapeRenderer.rect(bx, by, bw * ratio, bh);
    }
    public static boolean setHudColor(String colorName) {
        if (colorName == null) return false;
        Color c = switch (colorName.toUpperCase()) {
            case "WHITE"        -> Color.WHITE;
            case "BLACK"        -> Color.BLACK;
            case "RED"          -> Color.RED;
            case "GREEN"        -> Color.GREEN;
            case "BLUE"         -> Color.BLUE;
            case "YELLOW"       -> Color.YELLOW;
            case "ORANGE"       -> Color.ORANGE;
            case "PINK"         -> Color.PINK;
            case "GRAY", "GREY" -> Color.GRAY;
            case "CYAN"         -> Color.CYAN;
            case "MAGENTA"      -> Color.MAGENTA;
            case "PURPLE"       -> Color.PURPLE;
            case "BROWN"        -> Color.BROWN;
            case "MAROON"       -> Color.MAROON;
            case "GOLD"         -> Color.GOLD;
            case "OLIVE"        -> Color.OLIVE;
            case "LIME"         -> Color.LIME;
            case "NAVY"         -> Color.NAVY;
            default             -> null;
        };
        if (c == null) return false;
        hudcolor    = c;
        hudcolornum = colorName.toUpperCase();
        return true;
    }

    private void renderBayonetCooldownBar(SpriteBatch batch, GameTickManager.TickTimer bayonetCooldown, int currentTick) {
        boolean running = bayonetCooldown != null && bayonetCooldown.isRunning();
        float progress = running ? bayonetCooldown.getProgress(currentTick) : 1f;
        if (progress >= 1f) barColor.set(0.2f, 0.8f, 0.2f, 1f);
        else barColor.set(1f - progress * 0.5f, progress * 0.8f, 0.1f, 1f);

        String label = game.bundle.get("game.ui.bayonet") + (running
                ? game.bundle.format("game.ui.bayonet.cooldown", bayonetCooldown.getRemainingSeconds(currentTick))
                : game.bundle.get("game.ui.bayonet.ready"));
        renderBar(batch, 40, progress, label);
    }

    private void renderSlowTimeBar(SpriteBatch batch, int currentTick) {
        if (slowTime.isActive(currentTick)) barColor.set(0.3f, 0.6f, 1f, 1f);
        else if (slowTime.isReady(currentTick)) barColor.set(0.2f, 0.8f, 0.2f, 1f);
        else barColor.set(0.5f, 0.5f, 0.5f, 1f);

        String label = game.bundle.get("game.ui.slowtime") + (slowTime.isReady(currentTick)
                ? game.bundle.get("game.ui.bayonet.ready")
                : game.bundle.format("game.ui.bayonet.cooldown", slowTime.getRemainingSeconds(currentTick)));
        renderBar(batch, 40 + 50 * hudScale, slowTime.getCharge(currentTick), label);
    }

    /** Sağ altta, üstünde yazısı olan bir doluluk çubuğu; rengi barColor'dan alır. */
    private void renderBar(SpriteBatch batch, float barY, float progress, String label) {
        batch.end();

        float barWidth  = 200 * hudScale;
        float barHeight = 20 * hudScale;
        float barX      = UI_WIDTH - barWidth - 20;

        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.8f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);
        shapeRenderer.setColor(barColor);
        shapeRenderer.rect(barX, barY, barWidth * progress, barHeight);
        shapeRenderer.end();
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(1f, 1f, 1f, 1f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);
        shapeRenderer.end();

        batch.begin();
        font.setColor(hudcolor);
        font.getData().setScale(hudScale / 2);
        font.draw(batch, label, barX, barY + barHeight + 18);
        font.getData().setScale(hudScale);
    }

    /** Zaman yavaşken ekranı hafif maviye boyar. */
    private void drawSlowTimeTint() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); // ışıklar başka bir ayar bırakıyor
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.2f, 0.4f, 1f, 0.15f);
        shapeRenderer.rect(-UI_WIDTH, -UI_HEIGHT, UI_WIDTH * 3f, UI_HEIGHT * 3f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
}
