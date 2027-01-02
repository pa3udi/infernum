package io.github.pa3udi.infernum;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;

public class SpawnManager {
    private final EnemySpawner spawner;

    private float baseSpawnInterval;
    private float minSpawnInterval;
    private int lastSpawnTick = 0;

    public SpawnManager(EntityManager entityManager,
                        com.badlogic.gdx.graphics.Texture enemyTex,
                        com.badlogic.gdx.graphics.Texture enemy2Tex,
                        com.badlogic.gdx.graphics.Texture enemy3Tex,
                        com.badlogic.gdx.graphics.Texture enemy4Tex,
                        com.badlogic.gdx.graphics.Texture enemy5Tex,
                        java.util.Random rnd,
                        float baseSpawnInterval,
                        float minSpawnInterval) {
        this.spawner           = new EnemySpawner(entityManager, enemyTex, enemy2Tex, enemy3Tex, enemy4Tex, enemy5Tex, rnd);
        this.baseSpawnInterval = baseSpawnInterval;
        this.minSpawnInterval  = minSpawnInterval;
    }

    public void handleEnemySpawn(int currentTick, int score, GameTickManager tickManager) {
        float currentSpawnInterval = Math.max(minSpawnInterval, baseSpawnInterval - (score * 0.01f));
        int spawnIntervalTicks = (int)(currentSpawnInterval * 20);
        if (tickManager.hasTicksPassed(lastSpawnTick, spawnIntervalTicks)) {
            spawner.spawnRandom();
            lastSpawnTick = currentTick;
        }
    }

    public void setGroundLayer(TiledMapTileLayer groundLayer) {
        spawner.setGroundLayer(groundLayer);
    }
}
