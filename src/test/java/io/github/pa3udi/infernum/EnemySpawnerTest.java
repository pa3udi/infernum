package io.github.pa3udi.infernum;

import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnemySpawnerTest {

    private static final float MAP = 50 * 16 * 3f;

    @ParameterizedTest
    @CsvSource({"ENEMY, Enemy", "ENEMY2, Enemy2", "ENEMY3, Enemy3", "ENEMY4, Enemy4", "ENEMY5, Enemy5"})
    void spawnsRequestedTypeAndCountAtMapEdges(EnemySpawner.EnemyType type, String className) {
        EntityManager entities = new EntityManager();
        EnemySpawner spawner = new EnemySpawner(entities, null, null, null, null, null, new Random(1));
        spawner.setGroundLayer(new TiledMapTileLayer(50, 50, 16, 16));

        spawner.spawn(type, 0);
        assertEquals(0, entities.getAll().size);
        spawner.spawn(type, 25);
        assertEquals(25, entities.getAll().size);

        for (Entity e : entities.getAll()) {
            assertEquals(className, e.getClass().getSimpleName());
            boolean sideEdge = e.getX() == -50 || e.getX() == MAP + 50;
            boolean topOrBottom = e.getY() == -50 || e.getY() == MAP + 50;
            assertTrue(sideEdge ^ topOrBottom, e.getX() + ", " + e.getY());
            assertTrue(sideEdge ? e.getY() >= 0 && e.getY() <= MAP : e.getX() >= 0 && e.getX() <= MAP);
        }
    }

    @Test
    void newEnemiesAreRareInRandomSpawns() {
        EntityManager entities = new EntityManager();
        EnemySpawner spawner = new EnemySpawner(entities, null, null, null, null, null, new Random(1));
        spawner.setGroundLayer(new TiledMapTileLayer(50, 50, 16, 16));
        for (int i = 0; i < 10_000; i++) spawner.spawnRandom();

        int enemy4 = 0, enemy5 = 0;
        for (Entity e : entities.getAll()) {
            if (e instanceof Enemy4) enemy4++;
            if (e instanceof Enemy5) enemy5++;
        }
        assertEquals(500, enemy4, 100);  // %5
        assertEquals(1000, enemy5, 150); // %10
    }
}
