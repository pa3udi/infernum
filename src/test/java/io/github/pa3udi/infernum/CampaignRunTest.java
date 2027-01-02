package io.github.pa3udi.infernum;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Campaign akışı: menü, bölüm seçimi, diyalog, oyun ve bitiş ekranları. */
class CampaignRunTest {

    private static final float TICK = 1f / 20f;

    private HeadlessGame game;
    private CampaignGameScreen screen;

    @BeforeEach
    void start() {
        game = new HeadlessGame("ZOR");
    }

    @AfterEach
    void resetStatics() {
        AbstractGameScreen.setScore(0);
    }

    private static LevelConfig level(LevelConfig.ObjectiveType type, int value, WaveConfig... waves) {
        LevelConfig level = new LevelConfig();
        level.id = "level1";
        level.displayName = new LocalizedText();
        level.displayName.tr = "Deneme";
        level.displayName.en = "Test";
        level.mapFile = "flape.tmx";
        level.objectiveType = type;
        level.objectiveValue = value;
        level.waves = new Array<>(waves);
        return level;
    }

    private static WaveConfig wave(float delay, EnemySpawner.EnemyType type, int count) {
        WaveConfig wave = new WaveConfig();
        wave.delaySeconds = delay;
        wave.enemyType = type;
        wave.count = count;
        return wave;
    }

    private void play(LevelConfig level) {
        screen = new CampaignGameScreen(game, level);
        game.setScreen(screen);
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) game.frame(TICK);
    }

    private Array<Entity> enemies() {
        return ((EntityManager) HeadlessGame.get(screen, "entityManager")).getAll();
    }

    /** Ortak kill hook'u üzerinden öldürür. */
    private void kill(int count) {
        for (int i = 0; i < count; i++) {
            Entity e = enemies().get(i);
            e.setDead(true);
            screen.onEnemyKilled(e);
        }
    }

    private void killPlayer() {
        Player player = (Player) HeadlessGame.get(screen, "player");
        for (int i = 0; i < 3; i++) player.damage(1);
        screen.playerTakeDamage();
        assertTrue(player.dead);
    }

    private void press(int key) {
        game.press(key);
        game.frame();
    }

    private <T extends Screen> T shows(Class<T> type) {
        return assertInstanceOf(type, game.getScreen());
    }

    private static boolean completed() {
        return CampaignManager.getInstance().isCompleted("level1");
    }

    @Test
    void unarmedStartPistolThenDoorToSecondLevel() {
        game.setScreen(new MainMenuScreen(game));
        press(Input.Keys.DOWN);
        press(Input.Keys.ENTER);
        shows(LevelSelectScreen.class);
        game.frame();
        press(Input.Keys.ENTER);
        shows(DialogueScreen.class);
        press(Input.Keys.SPACE);
        shows(DialogueScreen.class);
        game.click(Input.Buttons.LEFT);
        game.frame();
        screen = shows(CampaignGameScreen.class);

        // Silahsız başlar; tabancayı almadan düşman gelmez, ateş edilemez ve kapı açılmaz.
        Player player = player();
        assertNull(player.getWeapon());
        ticks(100);
        game.click(Input.Buttons.LEFT);
        game.click(Input.Buttons.RIGHT);
        press(Input.Keys.NUM_2);
        assertNull(player.getWeapon());
        assertEquals(0, ((Array<?>) HeadlessGame.get(screen, "bullets")).size);
        assertFalse((Boolean) HeadlessGame.get(screen, "showBayonetAnim"));
        assertEquals(0, enemies().size);
        moveTo("exit");
        ticks(2);
        assertSame(screen, game.getScreen());

        moveTo("pistol");
        ticks(1);
        assertEquals(Weapons.WeaponType.PISTOL, player.getWeapon().getType());
        press(Input.Keys.NUM_3);
        assertEquals(Weapons.WeaponType.PISTOL, player.getWeapon().getType());
        game.click(Input.Buttons.LEFT);
        game.frame();
        assertEquals(1, ((Array<?>) HeadlessGame.get(screen, "bullets")).size);

        moveTo("player");
        int killed = 0;
        for (int i = 0; i < 20 * 30; i++) {
            int alive = enemies().size;
            for (int k = 0; k < alive; k++) assertInstanceOf(Enemy.class, enemies().get(k));
            kill(alive);
            killed += alive;
            game.frame(TICK);
        }
        assertEquals(9, killed);
        assertSame(screen, game.getScreen()); // temizlemek yetmez, kapıya girmek gerekir
        assertFalse(completed());

        moveTo("exit");
        ticks(1);
        shows(DialogueScreen.class);
        assertTrue(completed());
        assertTrue((Boolean) HeadlessGame.get(screen, "disposed"));
        press(Input.Keys.ENTER);
        shows(DialogueScreen.class); // level2'nin girişi yok: ilk karede geçilir
        game.frame();
        screen = shows(CampaignGameScreen.class);
        assertEquals("level2", ((LevelConfig) HeadlessGame.get(screen, "level")).id);
        assertEquals(Weapons.WeaponType.PISTOL, player().getWeapon().getType());
        game.frame();
    }

    private Player player() {
        return (Player) HeadlessGame.get(screen, "player");
    }

    /** Oyuncuyu haritadaki objenin ortasına koyar. */
    private void moveTo(String object) {
        Vector2 center = ((LevelObjects) HeadlessGame.get(screen, "objects")).get(object).first()
                .getCenter(new Vector2());
        player().x = center.x - 32;
        player().y = center.y - 32;
    }

    @Test
    void enemiesSpawnInsideTheMapArea() {
        LevelConfig level = CampaignManager.getInstance().loadLevel("level1");
        level.waves = new Array<>(new WaveConfig[]{wave(0, EnemySpawner.EnemyType.ENEMY, 50)});
        level.waves.first().spawnArea = "spawn";
        play(level);
        game.frame(TICK);
        Rectangle area = ((LevelObjects) HeadlessGame.get(screen, "objects")).get("spawn").first();
        float moved = 280 * TICK + 1; // düşmanlar aynı karede yürümeye başlar
        assertEquals(50, enemies().size);
        for (int i = 0; i < 50; i++) {
            Entity e = enemies().get(i);
            assertTrue(e.getX() + 32 >= area.x - moved && e.getX() + 32 <= area.x + area.width + moved, "x " + e.getX());
            assertTrue(e.getY() + 32 >= area.y - moved && e.getY() + 32 <= area.y + area.height + moved, "y " + e.getY());
        }
    }

    @Test
    void pickedUpKnifeWorksWithoutLeavingTheHand() {
        LevelConfig level = CampaignManager.getInstance().loadLevel("level1");
        play(level);
        moveTo("pistol");
        ticks(1);
        player().pickUpWeapon(Weapons.WeaponType.BAYONET);
        assertEquals(Weapons.WeaponType.PISTOL, player().getWeapon().getType());
        game.click(Input.Buttons.RIGHT);
        game.frame();
        assertTrue((Boolean) HeadlessGame.get(screen, "showBayonetAnim"));
    }

    private void playLevel2() {
        play(CampaignManager.getInstance().loadLevel("level2"));
    }

    private boolean timeStopped() {
        return (Integer) HeadlessGame.get(screen, "quickTimeLeft") > 0;
    }

    /** Birinci odayı temizler, bıçağı alır ve pusunun ortasında zaman durana kadar bekler. */
    private void enterAmbush() {
        for (int i = 0; i < 20 * 6; i++) {
            kill(enemies().size);
            game.frame(TICK);
        }
        moveTo("bayonet");
        ticks(1);
        moveTo("ambush");
        for (int i = 0; i < 400 && !timeStopped(); i++) game.frame();
        assertTrue(timeStopped());
    }

    @Test
    void knifeAppearsAfterFirstRoomAndOpensTheGate() {
        playLevel2();
        Player player = player();
        moveTo("bayonet");
        ticks(1);
        assertFalse(player.hasWeapon(Weapons.WeaponType.BAYONET));

        TiledMapTileLayer walls = (TiledMapTileLayer) HeadlessGame.get(screen, "wallLayer");
        moveTo("player");
        for (int i = 0; i < 20 * 6; i++) {
            kill(enemies().size);
            game.frame(TICK);
        }
        assertNotNull(walls.getCell(14, 23));
        moveTo("bayonet");
        ticks(1);
        assertTrue(player.hasWeapon(Weapons.WeaponType.BAYONET));
        for (int x = 13; x <= 16; x++) for (int y = 22; y <= 24; y++) assertNull(walls.getCell(x, y));
        assertNotNull(walls.getCell(12, 23));
        assertNotNull(walls.getCell(17, 23));

        // Açılan kapıdan yürüyerek geçilir ve ikinci odada pusu başlar.
        assertEquals(0, enemies().size);
        game.keys.add(Input.Keys.W);
        for (int i = 0; i < 120 && enemies().size < 6; i++) game.frame();
        game.keys.clear();
        assertEquals(6, enemies().size);
        assertNull(player.getWeapon());
    }

    @Test
    void ambushStopsTimeAndOnlyTheKnifeEndsIt() {
        playLevel2();
        enterAmbush();
        float x = enemies().first().getX();
        game.keys.add(Input.Keys.D);
        float playerX = player().x;
        game.click(Input.Buttons.LEFT);
        press(Input.Keys.NUM_1);
        game.keys.clear();
        assertEquals(x, enemies().first().getX());
        assertEquals(playerX, player().x);
        assertEquals(0, ((Array<?>) HeadlessGame.get(screen, "bullets")).size);

        int before = enemies().size;
        game.click(Input.Buttons.RIGHT);
        game.frame();
        assertFalse(timeStopped());
        assertTrue(enemies().size < before);

        for (int i = 0; i < 600 && enemies().size > 0; i++) {
            if (timeStopped()) game.click(Input.Buttons.RIGHT);
            game.frame();
        }
        assertEquals(0, enemies().size);
        assertEquals(3, player().getHp());
        ticks(1);
        assertEquals(Weapons.WeaponType.PISTOL, player().getWeapon().getType());
        moveTo("exit");
        ticks(1);
        assertTrue(CampaignManager.getInstance().isCompleted("level2"));
    }

    @Test
    void missingTheQuickTimeCostsOneHeartThenGivesAnotherChance() {
        playLevel2();
        enterAmbush();
        for (int i = 0; i < 120 && timeStopped(); i++) game.frame();
        assertFalse(timeStopped());
        assertEquals(2, player().getHp());
        for (int i = 0; i < 120 && !timeStopped(); i++) game.frame();
        assertTrue(timeStopped());
        assertEquals(2, player().getHp());

        // Hiç basılmazsa oyuncu ölür ve oyun takılmaz.
        for (int i = 0; i < 1200 && game.getScreen() == screen; i++) game.frame();
        shows(LevelFailedScreen.class);
    }

    @Test
    void finishingLastLevelReturnsToLevelSelect() {
        LevelConfig level = CampaignManager.getInstance().loadLevel("level1");
        level.id = CampaignManager.LEVEL_ORDER.get(CampaignManager.LEVEL_ORDER.size() - 1);
        level.outroDialogueId = null;
        level.waves = new Array<>(new WaveConfig[]{wave(0, EnemySpawner.EnemyType.ENEMY, 1)});
        play(level);
        ticks(1);
        kill(1);
        moveTo("exit");
        ticks(2);
        shows(LevelSelectScreen.class);
    }

    @Test
    void wavesSpawnOnTheirTicksEvenInOneLongFrame() {
        LevelConfig level = level(LevelConfig.ObjectiveType.KILL_COUNT, 99,
                wave(1f, EnemySpawner.EnemyType.ENEMY, 2),
                wave(0.5f, EnemySpawner.EnemyType.ENEMY3, 3),
                wave(0f, EnemySpawner.EnemyType.ENEMY2, 1));
        play(level);
        ((Player) HeadlessGame.get(screen, "player")).x = -5000;
        GameTickManager clock = (GameTickManager) HeadlessGame.get(screen, "tickManager");
        int[] expectedAtTick = new int[40];
        for (int t = 0; t < 40; t++) expectedAtTick[t] = t < 20 ? 0 : t < 30 ? 2 : t < 31 ? 5 : 6;
        while (clock.getCurrentTick() < 39) {
            game.frame(TICK / 2);
            assertEquals(expectedAtTick[clock.getCurrentTick()], enemies().size, "tick " + clock.getCurrentTick());
        }

        play(level);
        game.frame(2f);
        assertEquals(6, enemies().size);
    }

    @Test
    void killObjectiveCompletesWithEnemiesAndWavesLeft() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 2,
                wave(0, EnemySpawner.EnemyType.ENEMY, 3), wave(60, EnemySpawner.EnemyType.ENEMY, 1)));
        ticks(2);
        kill(1);
        ticks(1);
        assertSame(screen, game.getScreen());
        kill(1);
        ticks(1);
        assertTrue(completed());
        assertEquals(2, AbstractGameScreen.getScore());
        ticks(1); // outro yok: doğrudan bölüm seçimi
        shows(LevelSelectScreen.class);
    }

    @Test
    void surviveObjectiveCompletesOnTime() {
        play(level(LevelConfig.ObjectiveType.SURVIVE_TIME, 2, wave(60, EnemySpawner.EnemyType.ENEMY, 1)));
        GameTickManager clock = (GameTickManager) HeadlessGame.get(screen, "tickManager");
        while (game.getScreen() == screen && clock.getCurrentTick() < 100) game.frame(TICK / 2);
        assertEquals(40, clock.getCurrentTick());
        assertTrue(completed());
    }

    @Test
    void clearingAllWavesCompletesEvenIfObjectiveIsUnmet() {
        play(level(LevelConfig.ObjectiveType.SURVIVE_TIME, 600, wave(0, EnemySpawner.EnemyType.ENEMY, 2)));
        ticks(2);
        assertSame(screen, game.getScreen());
        kill(2);
        ticks(1);
        assertTrue(completed());
    }

    @Test
    void deathBeatsObjectiveAndRetryRestartsTheLevel() {
        LevelConfig level = level(LevelConfig.ObjectiveType.KILL_COUNT, 2, wave(0, EnemySpawner.EnemyType.ENEMY, 4));
        play(level);
        ticks(2);
        kill(2);
        killPlayer();
        game.frame(3f);
        LevelFailedScreen failed = shows(LevelFailedScreen.class);
        assertFalse(completed());
        assertEquals(2, HeadlessGame.get(failed, "score"));
        press(Input.Keys.ENTER);
        screen = shows(CampaignGameScreen.class);
        assertSame(level, HeadlessGame.get(screen, "level"));
        assertEquals(0, AbstractGameScreen.getScore());
        assertEquals(0, enemies().size);
        ticks(2);
        assertEquals(4, enemies().size);

        killPlayer();
        game.frame(3f);
        press(Input.Keys.DOWN);
        press(Input.Keys.ENTER);
        shows(LevelSelectScreen.class);
    }

    @Test
    void levelDifficultyOverridesConfig() {
        LevelConfig level = level(LevelConfig.ObjectiveType.KILL_COUNT, 1, wave(9, EnemySpawner.EnemyType.ENEMY, 1));
        play(level);
        assertEquals("ZOR", HeadlessGame.get(screen, "difficulty"));
        level.difficulty = "Ben Erlik Han'ım";
        play(level);
        assertEquals("Ben Erlik Han'ım", HeadlessGame.get(screen, "difficulty"));
    }

    @Test
    void pausingKeepsWaveTimer() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 9, wave(5, EnemySpawner.EnemyType.ENEMY, 1)));
        ticks(30);
        Object before = HeadlessGame.get(screen, "waveTicks");
        game.press(Input.Keys.ESCAPE);
        game.frame(0f);
        shows(PauseScreen.class);
        ticks(200);
        game.press(Input.Keys.ESCAPE);
        game.frame(0f);
        assertSame(screen, game.getScreen());
        assertEquals(before, HeadlessGame.get(screen, "waveTicks"));
    }

    @Test
    void missingDialogueFinishesOnceOnFirstFrame() {
        int[] finished = {0};
        game.setScreen(new DialogueScreen(game, "no_such_dialogue", () -> {
            finished[0]++;
            game.setScreen(new LevelSelectScreen(game));
        }));
        assertEquals(0, finished[0]);
        game.frame();
        game.frame();
        assertEquals(1, finished[0]);
        shows(LevelSelectScreen.class);
    }

    @Test
    void menusAndDialoguesFreeTheirResources() {
        game.setScreen(new LevelSelectScreen(game));
        game.frame();
        Map<String, Integer> before = new HashMap<>(game.glObjects);
        for (int i = 0; i < 3; i++) {
            Screen old = game.getScreen();
            game.setScreen(new DialogueScreen(game, "level1_intro",
                    () -> game.setScreen(new LevelSelectScreen(game))));
            old.dispose();
            press(Input.Keys.ENTER);
            press(Input.Keys.ENTER);
            shows(LevelSelectScreen.class);
            game.frame();
        }
        assertEquals(before, game.glObjects);
    }

    /** Oyuncunun yanında duran tek bir ENEMY4; başka dalga gelmez. */
    private Entity meetEnemy4() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 2,
                wave(0, EnemySpawner.EnemyType.ENEMY4, 1), wave(999, EnemySpawner.EnemyType.ENEMY, 1)));
        ticks(1);
        Enemy4 enemy = (Enemy4) enemies().first();
        enemy.x = player().x + 100;
        enemy.y = player().y;
        enemy.speed = 0;
        return enemy;
    }

    @ParameterizedTest
    @CsvSource({"AMMO, 6, 2", "AMMO_PISTOL, 1, 5", "AMMO_SMG, 1, 8"})
    @SuppressWarnings("unchecked")
    void enemy4SurvivesAFullShotFromEveryGun(Bullet.BulletType type, int bulletsPerShot, int shotsToKill) {
        Entity enemy = meetEnemy4();
        Array<Bullet> bullets = (Array<Bullet>) HeadlessGame.get(screen, "bullets");
        for (int shot = 1; shot <= shotsToKill; shot++) {
            assertFalse(enemy.isDead(), "atış " + shot);
            for (int i = 0; i < bulletsPerShot; i++) {
                bullets.add(new Bullet(enemy.getX() + 32, enemy.getY() + 32, 0, type));
            }
            for (int i = 0; i < 10; i++) game.frame(); // delip geçen mermi her karede yeniden vururdu
        }
        assertTrue(enemy.isDead());
    }

    @Test
    void enemy4NeedsTwoKnifeHits() {
        Entity enemy = meetEnemy4();
        player().useBayonet();
        assertFalse(enemy.isDead());
        ticks(200); // bıçağın bekleme süresi
        player().useBayonet();
        assertTrue(enemy.isDead());
    }

    private Entity meetEnemy5() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 2,
                wave(0, EnemySpawner.EnemyType.ENEMY5, 1), wave(999, EnemySpawner.EnemyType.ENEMY, 1)));
        ticks(1);
        Enemy5 enemy = (Enemy5) enemies().first();
        enemy.x = player().x + 100;
        enemy.y = player().y;
        enemy.speed = 0;
        return enemy;
    }

    @ParameterizedTest
    @EnumSource(Bullet.BulletType.class)
    @SuppressWarnings("unchecked")
    void enemy5DiesFromOneBulletOfAnyGun(Bullet.BulletType type) {
        Entity enemy = meetEnemy5();
        ((Array<Bullet>) HeadlessGame.get(screen, "bullets"))
                .add(new Bullet(enemy.getX() + 32, enemy.getY() + 32, 0, type));
        game.frame();
        assertTrue(enemy.isDead());
    }

    @Test
    void enemy5DiesFromOneKnifeHit() {
        Entity enemy = meetEnemy5();
        player().useBayonet();
        assertTrue(enemy.isDead());
    }

    /** Silah tuşuna basar, ateş eder ve çıkan mermi sayısını döner. */
    private int fire(int weaponKey) {
        Array<?> bullets = (Array<?>) HeadlessGame.get(screen, "bullets");
        bullets.clear();
        press(weaponKey);
        game.click(Input.Buttons.LEFT);
        game.frame();
        return bullets.size;
    }

    @Test
    void switchingWeaponsDoesNotSkipTheCooldown() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 1, wave(999, EnemySpawner.EnemyType.ENEMY, 1)));
        assertEquals(6, fire(Input.Keys.NUM_2));
        assertEquals(0, fire(Input.Keys.NUM_2)); // aynı silahı yeniden seçmek
        assertEquals(0, fire(Input.Keys.NUM_1)); // başka silaha geçmek
        assertEquals(0, fire(Input.Keys.NUM_2));

        int pistol = new Weapons(Weapons.WeaponType.PISTOL).getFireRateTicks();
        int shotgun = new Weapons(Weapons.WeaponType.SHOTGUN).getFireRateTicks();
        ticks(pistol + 1);
        assertEquals(1, fire(Input.Keys.NUM_1)); // tabancanın kendi süresi doldu
        ticks(shotgun - 5);
        assertEquals(0, fire(Input.Keys.NUM_2)); // son atıştan beri pompalının süresi geçmedi
        ticks(7);
        assertEquals(6, fire(Input.Keys.NUM_2)); // bekleme tabanca eldeyken doldu
    }

    @Test
    void holdingTheTriggerKeepsTheOldFireRate() {
        play(level(LevelConfig.ObjectiveType.KILL_COUNT, 1, wave(999, EnemySpawner.EnemyType.ENEMY, 1)));
        press(Input.Keys.NUM_3);
        game.buttons.add(Input.Buttons.LEFT);
        int shots = 0;
        Array<?> bullets = (Array<?>) HeadlessGame.get(screen, "bullets");
        for (int i = 0; i < 40; i++) {
            bullets.clear();
            ticks(1);
            shots += bullets.size;
        }
        game.buttons.clear();
        assertEquals(10, shots); // SMG: 4 tick'te bir
    }
}
