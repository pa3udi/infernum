package io.github.pa3udi.infernum;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CampaignManagerTest {

    private static final String VALID = "{id:lv, displayName:{tr:a, en:b}, mapFile:flape.tmx, "
            + "objectiveType:SURVIVE_TIME, objectiveValue:30, waves:[{delaySeconds:1.5, enemyType:ENEMY3, count:4}]}";

    @TempDir File dir;
    private final String language = GameConfig.language;

    @BeforeEach
    void start() {
        new HeadlessGame("NORMAL");
    }

    @AfterEach
    void restoreLanguage() {
        GameConfig.language = language;
    }

    /** Her çağrı kaydı diskten yeniden okur: oyunu kapatıp açmak gibi. */
    private CampaignManager reopen() {
        return new CampaignManager(new Lwjgl3Preferences(new FileHandle(new File(dir, "progress"))),
                List.of("a", "b", "c"));
    }

    private FileHandle file(String content) {
        FileHandle file = new FileHandle(new File(dir, "test.json"));
        file.writeString(content, false, "UTF-8");
        return file;
    }

    @Test
    void levelsUnlockInOrderAndProgressIsSavedImmediately() {
        CampaignManager m = reopen();
        assertTrue(m.isUnlocked("a"));
        assertFalse(m.isUnlocked("b"));
        assertFalse(m.isUnlocked("unknown"));

        m.completeLevel("a");
        m = reopen();
        assertTrue(m.isCompleted("a"));
        assertTrue(m.isUnlocked("b"));
        assertFalse(m.isCompleted("b"));
        assertFalse(m.isUnlocked("c"));

        m.completeLevel("b");
        assertTrue(reopen().isUnlocked("c"));
    }

    @Test
    void resetClearsSavedProgress() {
        CampaignManager m = reopen();
        m.completeLevel("a");
        m.resetProgress();
        assertFalse(m.isUnlocked("b"));
        assertFalse(reopen().isCompleted("a"));
    }

    @Test
    void readsLevel() {
        LevelConfig level = CampaignManager.readLevel("lv", file(VALID));
        assertEquals(LevelConfig.ObjectiveType.SURVIVE_TIME, level.objectiveType);
        assertEquals(30, level.objectiveValue);
        assertNull(level.difficulty);
        assertEquals(1, level.waves.size);
        assertEquals(1.5f, level.waves.first().delaySeconds);
        assertEquals(EnemySpawner.EnemyType.ENEMY3, level.waves.first().enemyType);
        assertEquals(4, level.waves.first().count);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "id:lv | id:other",
            "en:b | de:b",
            ", en:b | ''",
            "flape.tmx | missing.tmx",
            "SURVIVE_TIME | DANCE",
            "objectiveType:SURVIVE_TIME, | ''",
            "objectiveValue:30 | objectiveValue:0",
            "ENEMY3 | ENEMY9",
            "enemyType:ENEMY3, | ''",
            "count:4 | count:0",
            "count:4 | cuont:4",
            "1.5 | -1",
            "{delaySeconds:1.5, enemyType:ENEMY3, count:4} | ''",
    })
    void rejectsBrokenLevelNamingTheFile(String from, String to) {
        assertTrue(VALID.contains(from));
        FileHandle broken = file(VALID.replace(from, to));
        GdxRuntimeException e = assertThrows(GdxRuntimeException.class,
                () -> CampaignManager.readLevel("lv", broken));
        assertTrue(e.getMessage().contains("test.json"), e.getMessage());
    }

    @Test
    void missingLevelFileIsReported() {
        assertThrows(GdxRuntimeException.class, () -> reopen().loadLevel("a"));
    }

    @Test
    void dialogueTextFollowsLanguageSetting() {
        DialogueLine line = CampaignManager.readDialogue(
                file("[{speaker:X, text:{tr:\"Işığı söndür\", en:\"Lights out\"}}]")).first();
        GameConfig.language = "tr";
        assertEquals("Işığı söndür", line.text.get());
        GameConfig.language = "en";
        assertEquals("Lights out", line.text.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "[{speaker:X}]", "[{text:{tr:a}}]", "[{txet:{tr:a, en:b}}]", "[{"})
    void unusableDialogueIsEmpty(String content) {
        assertTrue(CampaignManager.readDialogue(file(content)).isEmpty());
    }

    @Test
    void missingDialogueIsEmpty() {
        assertTrue(reopen().loadDialogue(null).isEmpty());
        assertTrue(reopen().loadDialogue("").isEmpty());
        assertTrue(reopen().loadDialogue("no_such_dialogue").isEmpty());
    }
}
