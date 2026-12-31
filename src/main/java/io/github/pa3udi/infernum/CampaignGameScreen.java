package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.util.HashSet;
import java.util.Set;

/** Senaryolu mod: dalgalar, hedef ve zorluk LevelConfig'ten gelir. */
public class CampaignGameScreen extends AbstractGameScreen {

    private static final float PICKUP_SCALE = 3f;

    private final LevelConfig level;
    private final EnemySpawner spawner;

    private LevelObjects objects;
    /** Oyuncunun şimdiye kadar dokunduğu objelerin isimleri. */
    private final Set<String> touched = new HashSet<>();

    /** Sıradaki dalga ve bir önceki dalgadan beri geçen tick. */
    private int waveIndex = 0;
    private int waveTicks = 0;
    /** KILL_COUNT için öldürme sayısı, SURVIVE_TIME için geçen tick. */
    private int objectiveProgress = 0;

    public CampaignGameScreen(Jgame game, LevelConfig level) {
        super(game);
        this.level = level;
        spawner = new EnemySpawner(entityManager, enemyTex, enemy2Tex, enemy3Tex, game.rnd);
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
        if (level.objectiveType == LevelConfig.ObjectiveType.SURVIVE_TIME) objectiveProgress++;
        if (!player.dead) touchObjects();

        if (allWavesSpawned()) return;
        WaveConfig wave = level.waves.get(waveIndex);
        if (wave.trigger != null && !touched.contains(wave.trigger)) return;
        waveTicks++;
        if (waveTicks >= GameTickManager.toTicks(wave.delaySeconds)) {
            String area = wave.spawnArea == null ? LevelObjects.SPAWN : wave.spawnArea;
            spawner.spawn(wave.enemyType, wave.count, objects.get(area));
            waveIndex++;
            waveTicks = 0;
        }
    }

    private void touchObjects() {
        for (String name : objects.names()) {
            if (touched.contains(name) || !isPlayerIn(name)) continue;
            touched.add(name);
            Weapons.WeaponType weapon = LevelObjects.weapon(name);
            if (weapon != null) {
                player.pickUpWeapon(weapon);
                SoundVariation.play(popSound, getMasterSound());
            }
        }
    }

    private boolean isPlayerIn(String name) {
        Rectangle body = new Rectangle(player.x, player.y,
                player.getTexture().getWidth(), player.getTexture().getHeight());
        Array<Rectangle> areas = objects.get(name);
        for (int i = 0; i < areas.size; i++) if (body.overlaps(areas.get(i))) return true;
        return false;
    }

    /** Alınmamış silahlar ve açıksa kapı. */
    @Override
    protected void drawGroundObjects() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (String name : objects.names()) {
            Weapons.WeaponType weapon = LevelObjects.weapon(name);
            if (weapon == null || touched.contains(name)) continue;
            Texture texture = Assets.getTexture(new Weapons(weapon).getGunTexturePath());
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
