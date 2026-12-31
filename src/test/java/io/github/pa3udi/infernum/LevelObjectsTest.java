package io.github.pa3udi.infernum;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class LevelObjectsTest {

    private static final String MAP = new FileHandle("src/main/resources/level1.tmx").readString("UTF-8");

    @BeforeEach
    void start() {
        new HeadlessGame("NORMAL");
    }

    /** level1 bölümünü, haritasında bir metni değiştirerek denetler. */
    private static String problemAfter(String from, String to) {
        assertTrue(MAP.contains(from), from);
        FileHandle dir = FileHandle.tempDirectory("infernum-map");
        try {
            new FileHandle("src/main/resources/grund.tsx").copyTo(dir);
            new FileHandle("src/main/resources/Ground.png").copyTo(dir);
            dir.child("test.tmx").writeString(MAP.replace(from, to), false, "UTF-8");
            TmxMapLoader loader = new TmxMapLoader(name -> new FileHandle(name));
            LevelConfig level = new CampaignManager(null, CampaignManager.LEVEL_ORDER).loadLevel("level1");
            return LevelObjects.findProblem(level, loader.load(dir.child("test.tmx").path()));
        } catch (RuntimeException e) {
            return e.getMessage();
        } finally {
            dir.deleteDirectory();
        }
    }

    @Test
    void positionsMatchTiled() {
        LevelObjects objects = new LevelObjects(new TmxMapLoader().load("level1.tmx"));
        // Tiled'da x=480 y=80 128x224; harita 384 piksel yüksek, y aşağı doğru artar ve ölçek 3.
        assertEquals(new Rectangle(1440, 240, 384, 672), objects.get("spawn").first());
        // Nokta: Tiled'da 224, 192.
        assertEquals(new Rectangle(648, 552, 48, 48), objects.get("pistol").first());
    }

    @Test
    void validMapHasNoProblem() {
        assertNull(problemAfter("objeler", "objects"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "name=\"pistol\" | name=\"pistal\" | pistol",
            "name=\"spawn\"  | name=\"spwan\"  | spwan",
            "name=\"exit\"   | name=\"cikis\"  | exit",
            "name=\"spawn\"  | ''               | isimsiz",
            "<point/>          | <ellipse/>      | dikdörtgen",
            "name=\"dk2\"    | name=\"duvar\"  | dk2",
            "name=\"dk3\"    | name=\"engel\"  | dk3",
            "x=\"112\"       | x=\"0\"         | duvarın içinde",
            "x=\"112\"       | x=\"9999\"      | harita dışında",
    })
    void explainsMapMistakes(String from, String to, String expected) {
        String problem = problemAfter(from, to);
        assertNotNull(problem);
        assertTrue(problem.contains(expected), problem);
    }
}
