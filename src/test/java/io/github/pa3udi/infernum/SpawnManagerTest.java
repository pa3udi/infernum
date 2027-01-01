package io.github.pa3udi.infernum;

import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SpawnManager'ın mevcut davranışını sabitler: spawn aralıkları (tick) ve
 * sabit seed ile üretilen düşman tipi/konum sırası. OpenGL gerektirmez.
 */
class SpawnManagerTest {

    private static final float ONE_TICK = 1f / 20f;

    private final EntityManager entities = new EntityManager();
    private final GameTickManager ticks = new GameTickManager();

    private void start(long seed, float baseInterval, float minInterval, int score) {
        SpawnManager spawner = new SpawnManager(entities, null, null, null, null, null,
                new Random(seed), baseInterval, minInterval);
        spawner.setGroundLayer(new TiledMapTileLayer(50, 50, 16, 16)); // flape.tmx boyutları
        ticks.addListener(tick -> spawner.handleEnemySpawn(tick, score, ticks));
    }

    /** Aralıklar SurvivalGameScreen'deki zorluk değerleridir: Normal, ZOR, Ben Erlik Han'ım. */
    @ParameterizedTest(name = "base={0} min={1} score={2} -> {3} tick")
    @CsvSource({
            "1.2,  0.75, 0,   24",
            "1.2,  0.75, 20,  20",
            "1.2,  0.75, 45,  15",
            "1.2,  0.75, 100, 15",
            "0.95, 0.3,  0,   19",
            "0.95, 0.3,  20,  15",
            "0.95, 0.3,  65,  6",
            "0.95, 0.3,  100, 6",
            "0.5,  0,    0,   10",
            "0.5,  0,    20,  6",
            "0.5,  0,    45,  1",
            "0.5,  0,    100, 1", // aralık 0 -> her tick'te bir düşman
    })
    void spawnsAtExpectedTicks(float base, float min, int score, int interval) {
        start(1L, base, min, score);

        for (int tick = 0; tick <= interval * 3; tick++) {
            int before = entities.getAll().size;
            ticks.update(ONE_TICK);
            int spawned = entities.getAll().size - before;

            // Aralık 0 iken ilk düşman tick 0'da gelir; diğerlerinde ilk aralık beklenir.
            boolean zeroInterval = Math.max(min, base - score * 0.01f) <= 0f;
            boolean expected = tick % interval == 0 && (tick > 0 || zeroInterval);
            assertEquals(expected ? 1 : 0, spawned, "tick " + tick);
        }
    }

    /** Konumlar refactor öncesinden kalma kayıttır; tipler ENEMY4 ve ENEMY5 eklenince yeniden kaydedildi. */
    @Test
    void fixedSeedProducesRecordedSequence() {
        Class<?>[] types = {
                Enemy.class, Enemy.class, Enemy.class, Enemy.class, Enemy2.class, Enemy.class,
                Enemy.class, Enemy3.class, Enemy.class, Enemy5.class, Enemy.class, Enemy3.class
        };
        float[][] positions = {
                {2450.0f, 1231.7029f}, {1999.4192f, -50.0f}, {2450.0f, 299.2035f},
                {-50.0f, 837.8768f}, {2450.0f, 2193.232f}, {-50.0f, 379.83957f},
                {630.35834f, -50.0f}, {-50.0f, 157.40404f}, {814.8983f, -50.0f},
                {798.2072f, 2450.0f}, {1556.4271f, 2450.0f}, {2450.0f, 842.0693f}
        };

        start(12345L, 0f, 0f, 0);
        for (int i = 0; i < types.length; i++) ticks.update(ONE_TICK);

        Array<Entity> spawned = entities.getAll();
        assertEquals(types.length, spawned.size);
        for (int i = 0; i < types.length; i++) {
            assertEquals(types[i], spawned.get(i).getClass(), "type " + i);
            assertEquals(positions[i][0], spawned.get(i).getX(), "x " + i);
            assertEquals(positions[i][1], spawned.get(i).getY(), "y " + i);
        }
    }
}
