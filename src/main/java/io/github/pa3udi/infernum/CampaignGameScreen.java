package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.util.HashSet;
import java.util.Set;

/** Senaryolu mod: dalgalar, hedef ve zorluk LevelConfig'ten gelir. */
public class CampaignGameScreen extends AbstractGameScreen {

    private static final float PICKUP_SCALE = 3f;
    /** Pusudaki düşman oyuncuya bu kadar yaklaşınca zaman durur; temas 64, bıçağın menzili 150. */
    private static final float QUICK_TIME_DISTANCE = 100f;

    private final LevelConfig level;
    private final EnemySpawner spawner;

    private LevelObjects objects;
    /** Oyuncunun şimdiye kadar dokunduğu objelerin isimleri. */
    private final Set<String> touched = new HashSet<>();

    /** Haritada olup henüz ortaya çıkmamış objeler. */
    private final Set<String> hidden = new HashSet<>();

    /** Son gelen dalga pusuysa bıçak için tanınan tick, değilse 0. */
    private int quickTimeTicks = 0;
    /** Zaman durmuşsa kalan tick, değilse 0. */
    private int quickTimeLeft = 0;

    /** Sıradaki dalga ve bir önceki dalgadan beri geçen tick. */
    private int waveIndex = 0;
    private int waveTicks = 0;
    /** KILL_COUNT için öldürme sayısı, SURVIVE_TIME için geçen tick. */
    private int objectiveProgress = 0;

    public CampaignGameScreen(Jgame game, LevelConfig level) {
        super(game);
        this.level = level;
        spawner = new EnemySpawner(entityManager, enemyTex, enemy2Tex, enemy3Tex, enemy4Tex, enemy5Tex, game.rnd);
        for (int i = 0; i < level.waves.size; i++) {
            if (level.waves.get(i).reveals != null) hidden.add(level.waves.get(i).reveals);
        }
    }

    /** Bölümü giriş diyaloğuyla başlatır. */
    static void startWithIntro(Jgame game, LevelConfig level) {
        game.setScreen(new DialogueScreen(game, level.introDialogueId,
                () -> game.setScreen(new CampaignGameScreen(game, level))));
    }

    @Override
    protected String getMapFileName() {
        return level.mapFile;
    }

    @Override
    protected String resolveDifficulty(GameConfig config) {
        return level.difficulty == null || level.difficulty.isEmpty() ? config.difficulty : level.difficulty;
    }

    @Override
    protected void onMapLoaded() {
        spawner.setGroundLayer(groundLayer);
        objects = new LevelObjects(map);
        Vector2 start = objects.playerStart();
        player.x = start.x;
        player.y = start.y;
    }

    @Override
    protected void spawnPlayer() {
        super.spawnPlayer();
        if (level.startWeapons != null) player.setOwnedWeapons(level.startWeapons);
    }

    @Override
    protected void onModeTick(int currentTick) {
        if (quickTimeLeft > 0) {
            if (--quickTimeLeft == 0) failQuickTime(currentTick);
            return;
        }
        if (level.objectiveType == LevelConfig.ObjectiveType.SURVIVE_TIME && worldTicked) objectiveProgress++;
        if (entityManager.getAll().isEmpty()) revealObjects();
        if (!player.dead) touchObjects();
        spawnNextWave();
        player.setGunsLowered(isAmbush());
    }

    private void spawnNextWave() {
        if (allWavesSpawned()) return;
        WaveConfig wave = level.waves.get(waveIndex);
        if (wave.trigger != null && !touched.contains(wave.trigger)) return;
        if (!worldTicked) return;
        waveTicks++;
        if (waveTicks >= GameTickManager.toTicks(wave.delaySeconds)) {
            String area = wave.spawnArea == null ? LevelObjects.SPAWN : wave.spawnArea;
            spawner.spawn(wave.enemyType, wave.count, objects.get(area));
            quickTimeTicks = wave.quickTimeSeconds > 0 ? Math.max(1, GameTickManager.toTicks(wave.quickTimeSeconds)) : 0;
            waveIndex++;
            waveTicks = 0;
        }
    }

    private void revealObjects() {
        for (int i = 0; i < waveIndex; i++) {
            if (hidden.remove(level.waves.get(i).reveals)) SoundVariation.play(popSound, getMasterSound());
        }
    }

    private boolean isAmbush() {
        return quickTimeTicks > 0 && !entityManager.getAll().isEmpty();
    }

    /** Pusuda düşman yaklaşınca dünyayı durdurur; bıçak kullanılınca ya da süre bitince devam ettirir. */
    @Override
    protected boolean holdWorld() {
        if (player.dead) return false;
        if (quickTimeLeft == 0) {
            if (!isAmbush() || hitCooldown.isRunning() || !isEnemyClose()) return false;
            quickTimeLeft = quickTimeTicks;
            bayonetCooldown.stop();
        }
        if (!player.isBayonetJustPressed()) return true;
        quickTimeLeft = 0;
        player.useBayonet();
        return false;
    }

    private boolean isEnemyClose() {
        Array<Entity> enemies = entityManager.getAll();
        for (int i = 0; i < enemies.size; i++) {
            Entity e = enemies.get(i);
            if (Vector2.dst(e.getX() + 32, e.getY() + 32, player.getCenterX(), player.getCenterY())
                    < QUICK_TIME_DISTANCE) return true;
        }
        return false;
    }

    /** Hasar alınır; düşman hâlâ yakınsa dokunulmazlık bitince yeni bir şans verilir. */
    private void failQuickTime(int currentTick) {
        if (CollisionHandler.godMode) {
            hitCooldown.start(currentTick);
            return;
        }
        damageFlashManager.triggerPlayerFlash(currentTick);
        playerTakeDamage();
    }

    private void touchObjects() {
        for (String name : objects.names()) {
            if (touched.contains(name) || hidden.contains(name) || !isPlayerIn(name)) continue;
            touched.add(name);
            openGates(name);
            Weapons.WeaponType weapon = LevelObjects.weapon(name);
            if (weapon != null) {
                player.pickUpWeapon(weapon);
                SoundVariation.play(popSound, getMasterSound());
            }
        }
    }

    private void openGates(String touchedName) {
        if (level.gates == null) return;
        for (int i = 0; i < level.gates.size; i++) {
            GateConfig gate = level.gates.get(i);
            if (!touchedName.equals(gate.opensWith)) continue;
            for (Rectangle area : objects.get(gate.object)) removeWalls(area);
            SoundVariation.play(woodSound, getMasterSound());
        }
    }

    private boolean isPlayerIn(String name) {
        Rectangle body = new Rectangle(player.x, player.y,
                player.getTexture().getWidth(), player.getTexture().getHeight());
        Array<Rectangle> areas = objects.get(name);
        for (int i = 0; i < areas.size; i++) if (body.overlaps(areas.get(i))) return true;
        return false;
    }

    private boolean isPickupVisible(String name) {
        return LevelObjects.weapon(name) != null && !touched.contains(name) && !hidden.contains(name);
    }

    /** Işığın dışında kalan silahlar da fark edilsin. */
    private void drawPickupGlow() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.85f, 0.3f, 0.35f + 0.2f * MathUtils.sin(shaderTime * 4f));
        for (String name : objects.names()) {
            if (!isPickupVisible(name)) continue;
            for (Rectangle area : objects.get(name)) {
                shapeRenderer.circle(area.x + area.width / 2f, area.y + area.height / 2f, 48f);
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    /** Alınmamış silahlar ve açıksa kapı. */
    @Override
    protected void drawGroundObjects() {
        drawPickupGlow();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (String name : objects.names()) {
            if (!isPickupVisible(name)) continue;
            Texture texture = Assets.getTexture(new Weapons(LevelObjects.weapon(name)).getGunTexturePath());
            for (Rectangle area : objects.get(name)) {
                float width  = texture.getWidth()  * PICKUP_SCALE;
                float height = texture.getHeight() * PICKUP_SCALE;
                batch.draw(texture, area.x + (area.width - width) / 2f, area.y + (area.height - height) / 2f,
                        width, height);
            }
        }
        batch.end();

        if (level.objectiveType != LevelConfig.ObjectiveType.REACH_EXIT || !isCleared()) return;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.85f, 0.3f, 0.35f + 0.2f * MathUtils.sin(shaderTime * 4f));
        for (Rectangle area : objects.get(LevelObjects.EXIT)) {
            shapeRenderer.rect(area.x, area.y, area.width, area.height);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    protected void renderGame() {
        super.renderGame();
        if (quickTimeLeft > 0) drawQuickTime();
    }

    /** Ekranı karartıp yapılacak hareketi ve kalan süreyi gösterir. */
    private void drawQuickTime() {
        float left = (float) quickTimeLeft / quickTimeTicks;
        float barWidth = 400f;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, 0.2f);
        shapeRenderer.rect(-UI_WIDTH, -UI_HEIGHT, UI_WIDTH * 3f, UI_HEIGHT * 3f);
        shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.9f);
        shapeRenderer.rect((UI_WIDTH - barWidth) / 2f, 540f, barWidth, 20f);
        shapeRenderer.setColor(1f, 0.25f, 0.15f, 1f);
        shapeRenderer.rect((UI_WIDTH - barWidth) / 2f, 540f, barWidth * left, 20f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        BitmapFont big = game.getFont(Jgame.FONT_SIZE_64);
        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        big.setColor(1f, 0.9f, 0.3f, 1f);
        big.draw(batch, game.bundle.get("quicktime.knife"), 0f, 640f, UI_WIDTH, Align.center, false);
        big.setColor(Color.WHITE); // fontlar tüm ekranlarda ortak
        batch.end();
    }

    @Override
    protected void onEnemyKilled(Entity e) {
        score++;
        if (level.objectiveType == LevelConfig.ObjectiveType.KILL_COUNT) objectiveProgress++;
    }

    @Override
    protected void onPlayerDied() {
        game.setScreen(new LevelFailedScreen(game, level, score));
    }

    @Override
    protected void checkLevelState() {
        // Ölüm gecikmesi sürerken hedef tamamlansa da bölüm kaybedilmiştir.
        if (player.dead || !isFinished() || !endRun()) return;
        CampaignManager.getInstance().completeLevel(level.id);
        game.setScreen(new DialogueScreen(game, level.outroDialogueId,
                this::openNextScreen));
    }

    /** Kapıdan geçen oyuncu sıradaki bölüme girer; diğer hedeflerde bölüm seçimine dönülür. */
    private void openNextScreen() {
        CampaignManager campaign = CampaignManager.getInstance();
        String next = level.objectiveType == LevelConfig.ObjectiveType.REACH_EXIT
                ? campaign.getNextLevelId(level.id) : null;
        if (next != null) {
            try {
                startWithIntro(game, campaign.loadLevel(next));
                return;
            } catch (GdxRuntimeException e) {
                Gdx.app.error("Campaign", e.getMessage(), e); // bölüm seçiminde "dosya hatalı" görünür
            }
        }
        game.setScreen(new LevelSelectScreen(game));
    }

    /** Hedefe ulaşıldı ya da gelecek ve kalan düşman yok. Kapılı bölümde ikisi birden gerekir. */
    private boolean isFinished() {
        if (level.objectiveType == LevelConfig.ObjectiveType.REACH_EXIT) return isCleared() && isObjectiveMet();
        return isObjectiveMet() || isCleared();
    }

    private boolean isCleared() {
        return allWavesSpawned() && entityManager.getAll().isEmpty();
    }

    private boolean isObjectiveMet() {
        return switch (level.objectiveType) {
            case KILL_COUNT   -> objectiveProgress >= level.objectiveValue;
            case SURVIVE_TIME -> objectiveProgress >= GameTickManager.toTicks(level.objectiveValue);
            case REACH_EXIT   -> isPlayerIn(LevelObjects.EXIT);
        };
    }

    private boolean allWavesSpawned() {
        return waveIndex >= level.waves.size;
    }
}
