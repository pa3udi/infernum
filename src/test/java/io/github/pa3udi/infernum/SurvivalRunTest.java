package io.github.pa3udi.infernum;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Bir Survival oyununun yaşam döngüsü: başlama, duraklatma, ölme, kaynak temizliği. */
class SurvivalRunTest {

    private HeadlessGame game;
    private SurvivalGameScreen screen;

    private void start(String difficulty) {
        game = new HeadlessGame(difficulty);
        screen = new SurvivalGameScreen(game);
        game.setScreen(screen);
    }

    @AfterEach
    void resetStatics() {
        AbstractGameScreen.setScore(0);
        AbstractGameScreen.setMasterSound(1f);
    }

    @SuppressWarnings("unchecked")
    private Array<Entity> enemies() {
        return ((EntityManager) HeadlessGame.get(screen, "entityManager")).getAll();
    }

    private Player player() {
        return (Player) HeadlessGame.get(screen, "player");
    }

    private void killPlayer() {
        for (int i = 0; i < 3; i++) player().damage(1);
        screen.playerTakeDamage();
        assertTrue(player().dead);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "NORMAL           | 1.2  | 0.75",
            "ZOR              | 0.95 | 0.3",
            "Ben Erlik Han'ım | 0.5  | 0",
    })
    void difficultyReachesSpawnManager(String difficulty, float base, float min) {
        start(difficulty);
        Object spawner = HeadlessGame.get(screen, "spawnManager");
        assertEquals(base, HeadlessGame.get(spawner, "baseSpawnInterval"));
        assertEquals(min, HeadlessGame.get(spawner, "minSpawnInterval"));
    }

    @Test
    void scoreResetsWhenRunStartsButNotOnResume() {
        AbstractGameScreen.setScore(42);
        start("NORMAL");
        assertEquals(0, AbstractGameScreen.getScore());

        AbstractGameScreen.setScore(7);
        game.press(Input.Keys.ESCAPE);
        game.frame();
        game.press(Input.Keys.ESCAPE);
        game.frame();
        assertSame(screen, game.getScreen());
        assertEquals(7, AbstractGameScreen.getScore());
    }

    @Test
    void pausingRepeatedlyKeepsRunAndLeaksNothing() {
        start("NORMAL");
        for (int i = 0; i < 200; i++) game.frame();
        Object map = HeadlessGame.get(screen, "map");
        int enemyCount = enemies().size;
        assertTrue(enemyCount > 0);
        float x = player().x;
        int tick = ((GameTickManager) HeadlessGame.get(screen, "tickManager")).getCurrentTick();
        Map<String, Integer> before = new HashMap<>(game.glObjects);

        for (int i = 0; i < 10; i++) {
            game.press(Input.Keys.ESCAPE);
            game.frame(0f);
            assertInstanceOf(PauseScreen.class, game.getScreen());
            game.frame();
            game.press(Input.Keys.ESCAPE);
            game.frame();
            assertSame(screen, game.getScreen());
        }

        assertSame(map, HeadlessGame.get(screen, "map"));
        assertEquals(enemyCount, enemies().size);
        assertEquals(x, player().x);
        assertEquals(tick, ((GameTickManager) HeadlessGame.get(screen, "tickManager")).getCurrentTick());
        assertEquals(before, game.glObjects);
        game.frame();
    }

    @Test
    void longFrameDuringDeathDelayOpensOneDeathScreen() {
        game = new HeadlessGame("NORMAL");
        int[] deaths = {0};
        screen = new SurvivalGameScreen(game) {
            @Override
            protected void onPlayerDied() {
                deaths[0]++;
                super.onPlayerDied();
            }
        };
        game.setScreen(screen);
        game.frame();
        killPlayer();

        game.frame(3f); // 60 tick birden; ölüm gecikmesi 20 tick
        assertEquals(1, deaths[0]);
        assertInstanceOf(DeathScreen.class, game.getScreen());
        game.frame();
    }

    @Test
    void deathWaitsTwentyTicks() {
        start("NORMAL");
        game.frame();
        killPlayer();
        for (int i = 0; i < 20; i++) game.frame(1f / 20f);
        assertSame(screen, game.getScreen());
        game.frame(1f / 20f);
        assertInstanceOf(DeathScreen.class, game.getScreen());
    }

    @Test
    void retryStartsFreshSurvivalAndFreesOldRun() {
        start("NORMAL");
        game.frame();
        Map<String, Integer> oneRun = new HashMap<>(game.glObjects);

        int runs = 3;
        for (int run = 0; run < runs; run++) {
            AbstractGameScreen.setScore(9);
            killPlayer();
            game.frame(3f);
            assertEquals(9, HeadlessGame.get(game.getScreen(), "finalScore"));
            game.press(Input.Keys.ENTER);
            game.frame();
            Screen next = game.getScreen();
            assertNotSame(screen, next);
            screen = assertInstanceOf(SurvivalGameScreen.class, next);
            game.frame();
            assertEquals(0, AbstractGameScreen.getScore());
        }
        // box2dlights 1.5, LightMap.dispose() içinde kendi iki shader'ını silmiyor.
        oneRun.merge("Program", 2 * runs, Integer::sum);
        oneRun.merge("Shader", 4 * runs, Integer::sum);
        assertEquals(oneRun, game.glObjects);
    }

    @Test
    void leavingFromPauseFreesTheRun() {
        game = new HeadlessGame("NORMAL");
        game.setScreen(new MainMenuScreen(game));
        game.frame();
        game.press(Input.Keys.ENTER);
        game.frame();
        screen = assertInstanceOf(SurvivalGameScreen.class, game.getScreen());
        game.frame();
        game.press(Input.Keys.ESCAPE);
        game.frame();
        game.press(Input.Keys.DOWN);
        game.frame();
        Map<String, Integer> paused = new HashMap<>(game.glObjects);
        game.press(Input.Keys.ENTER);
        game.frame();
        assertInstanceOf(MainMenuScreen.class, game.getScreen());
        assertTrue((Boolean) HeadlessGame.get(screen, "disposed"));
        assertTrue(game.glObjects.get("Program") < paused.get("Program"));
        game.frame();
    }
}
