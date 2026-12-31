package io.github.pa3udi.infernum;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Vector2;

import java.util.Random;

/**
 * Düşman oluşturma ve harita kenarına yerleştirme. Düşmanın ne zaman geleceğine karar
 * vermez; onu çağıran (ör. SpawnManager) belirler.
 */
public class EnemySpawner {

    public enum EnemyType { ENEMY, ENEMY2, ENEMY3 }

    private final EntityManager entityManager;
    private final Texture enemyTex;
    private final Texture enemy2Tex;
    private final Texture enemy3Tex;
    private final Random rnd;
    private TiledMapTileLayer groundLayer;

    public EnemySpawner(EntityManager entityManager, Texture enemyTex, Texture enemy2Tex,
                        Texture enemy3Tex, Random rnd) {
        this.entityManager = entityManager;
        this.enemyTex      = enemyTex;
        this.enemy2Tex     = enemy2Tex;
        this.enemy3Tex     = enemy3Tex;
        this.rnd           = rnd;
    }

    public void setGroundLayer(TiledMapTileLayer groundLayer) {
        this.groundLayer = groundLayer;
    }

    /** Rastgele tipte bir düşman: %40 ENEMY, %40 ENEMY2, %20 ENEMY3. */
    public void spawnRandom() {
        // Sıra önemli: önce konum, sonra tip. Değişirse aynı seed farklı düşmanlar üretir.
        Vector2 position = randomEdgePosition();
        int roll = rnd.nextInt(10);
        EnemyType type = roll < 4 ? EnemyType.ENEMY : roll < 8 ? EnemyType.ENEMY2 : EnemyType.ENEMY3;
        add(type, position);
    }

    /** Verilen tipten, her biri ayrı bir rastgele kenar noktasında count adet düşman. */
    public void spawn(EnemyType type, int count) {
        for (int i = 0; i < count; i++) add(type, randomEdgePosition());
    }

    private Vector2 randomEdgePosition() {
        float mapWidth  = groundLayer.getWidth()  * groundLayer.getTileWidth()  * 3f;
        float mapHeight = groundLayer.getHeight() * groundLayer.getTileHeight() * 3f;
        return switch (rnd.nextInt(4)) {
            case 0  -> new Vector2(-50, rnd.nextFloat() * mapHeight);
            case 1  -> new Vector2(mapWidth + 50, rnd.nextFloat() * mapHeight);
            case 2  -> new Vector2(rnd.nextFloat() * mapWidth, mapHeight + 50);
            default -> new Vector2(rnd.nextFloat() * mapWidth, -50);
        };
    }

    private void add(EnemyType type, Vector2 position) {
        entityManager.add(switch (type) {
            case ENEMY  -> new Enemy(position.x, position.y, enemyTex);
            case ENEMY2 -> new Enemy2(position.x, position.y, enemy2Tex);
            case ENEMY3 -> new Enemy3(position.x, position.y, enemy3Tex);
        });
    }
}
