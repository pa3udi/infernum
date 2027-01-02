package io.github.pa3udi.infernum;

/**
 * Sonsuz oyun modu: skor arttıkça SpawnManager daha sık
 * düşman spawn ediyor, oyuncu ölünce DeathScreen'e gidiliyor.
 * Ana menüden "Hızlı Oyun / Survival" seçildiğinde bu ekran açılmalı.
 */
public class SurvivalGameScreen extends AbstractGameScreen {

    private final SpawnManager spawnManager;

    public SurvivalGameScreen(final Jgame game) {
        super(game);

        String difficulty = resolveDifficulty(config);
        float baseSpawnInterval;
        float minSpawnInterval;
        if ("ZOR".equals(difficulty)) {
            baseSpawnInterval = 0.95f;
            minSpawnInterval  = 0.3f;
        } else if ("Ben Erlik Han'ım".equals(difficulty)) {
            baseSpawnInterval = 0.5f;
            minSpawnInterval  = 0f;
        } else { // Normal
            baseSpawnInterval = 1.2f;
            minSpawnInterval  = 0.75f;
        }

        spawnManager = new SpawnManager(entityManager, enemyTex, enemy2Tex, enemy3Tex, enemy4Tex, enemy5Tex,
                game.rnd, baseSpawnInterval, minSpawnInterval);
    }

    @Override
    protected String getMapFileName() {
        return "flape.tmx";
    }

    @Override
    protected String resolveDifficulty(GameConfig config) {
        return config.difficulty;
    }

    @Override
    protected void onMapLoaded() {
        spawnManager.setGroundLayer(groundLayer);
    }

    @Override
    protected void onModeTick(int currentTick) {
        if (worldTicked) spawnManager.handleEnemySpawn(worldTick, score);
    }

    @Override
    protected void onEnemyKilled(Entity e) {
        score++;
    }

    @Override
    protected void onPlayerDied() {
        game.setScreen(new DeathScreen(game, score));
    }

    @Override
    protected void checkLevelState() {
        // Survival'da "bitiş" diye bir şey yok, sadece ölüm var (onPlayerDied ile hallediliyor).
    }
}