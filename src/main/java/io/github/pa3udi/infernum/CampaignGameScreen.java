package io.github.pa3udi.infernum;

/** Senaryolu mod: dalgalar, hedef ve zorluk LevelConfig'ten gelir. */
public class CampaignGameScreen extends AbstractGameScreen {

    private final LevelConfig level;
    private final EnemySpawner spawner;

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
    }

    @Override
    protected void onModeTick(int currentTick) {
        if (level.objectiveType == LevelConfig.ObjectiveType.SURVIVE_TIME) objectiveProgress++;

        if (allWavesSpawned()) return;
        waveTicks++;
        WaveConfig wave = level.waves.get(waveIndex);
        if (waveTicks >= GameTickManager.toTicks(wave.delaySeconds)) {
            spawner.spawn(wave.enemyType, wave.count);
            waveIndex++;
            waveTicks = 0;
        }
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
                () -> game.setScreen(new LevelSelectScreen(game))));
    }

    /** Hedefe ulaşıldı ya da gelecek ve kalan düşman yok. */
    private boolean isFinished() {
        return isObjectiveMet() || allWavesSpawned() && entityManager.getAll().isEmpty();
    }

    private boolean isObjectiveMet() {
        return switch (level.objectiveType) {
            case KILL_COUNT   -> objectiveProgress >= level.objectiveValue;
            case SURVIVE_TIME -> objectiveProgress >= GameTickManager.toTicks(level.objectiveValue);
        };
    }

    private boolean allWavesSpawned() {
        return waveIndex >= level.waves.size;
    }
}
