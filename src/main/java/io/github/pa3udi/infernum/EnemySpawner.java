package io.github.pa3udi.infernum;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.Random;

/**
 * Düşman oluşturma ve harita kenarına yerleştirme. Düşmanın ne zaman geleceğine karar
 * vermez; onu çağıran (ör. SpawnManager) belirler.
 */
public class EnemySpawner {

    public enum EnemyType { ENEMY, ENEMY2, ENEMY3, ENEMY4, ENEMY5 }

    private static final float ENEMY_SIZE = 64f;

    private final EntityManager entityManager;
    private final Texture enemyTex;
    private final Texture enemy2Tex;
    private final Texture enemy3Tex;
    private final Texture enemy4Tex;
    private final Texture enemy5Tex;
    private final Random rnd;
    private TiledMapTileLayer groundLayer;

    public EnemySpawner(EntityManager entityManager, Texture enemyTex, Texture enemy2Tex,
                        Texture enemy3Tex, Texture enemy4Tex, Texture enemy5Tex, Random rnd) {
        this.entityManager = entityManager;
        this.enemyTex      = enemyTex;
        this.enemy2Tex     = enemy2Tex;
        this.enemy3Tex     = enemy3Tex;
        this.enemy4Tex     = enemy4Tex;
        this.enemy5Tex     = enemy5Tex;
        this.rnd           = rnd;
    }

    public void setGroundLayer(TiledMapTileLayer groundLayer) {
        this.groundLayer = groundLayer;
    }

    /** Harita kenarında rastgele tipte bir düşman çıkarır. */
    public void spawnRandom() {
        // Sıra önemli: önce konum, sonra tip. Değişirse aynı seed farklı düşmanlar üretir.
        Vector2 position = randomEdgePosition();
        add(randomType(), position);
    }

    private EnemyType randomType() {
        int roll = rnd.nextInt(20); // her sayı %5
        if (roll < 7)  return EnemyType.ENEMY;  // %35 7*5
        if (roll < 14) return EnemyType.ENEMY2; // %35 7*5
        if (roll < 17) return EnemyType.ENEMY3; // %15 3*5
        if (roll < 18) return EnemyType.ENEMY4; // %5 1*5
        return EnemyType.ENEMY5;                // %10 2*5
    }

    /** Verilen tipten, her biri ayrı bir rastgele kenar noktasında count adet düşman. */
    public void spawn(EnemyType type, int count) {
        for (int i = 0; i < count; i++) add(type, randomEdgePosition());
    }

    /** Düşmanları verilen alanlardan rastgele birinin içinde çıkarır; alan yoksa harita kenarında. */
    public void spawn(EnemyType type, int count, Array<Rectangle> areas) {
        if (areas.isEmpty()) {
            spawn(type, count);
            return;
        }
        for (int i = 0; i < count; i++) {
            Rectangle area = areas.get(rnd.nextInt(areas.size));
            add(type, new Vector2(area.x + rnd.nextFloat() * area.width  - ENEMY_SIZE / 2f,
                                  area.y + rnd.nextFloat() * area.height - ENEMY_SIZE / 2f));
        }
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
            case ENEMY4 -> new Enemy4(position.x, position.y, enemy4Tex);
            case ENEMY5 -> new Enemy5(position.x, position.y, enemy5Tex);
        });
    }
}
