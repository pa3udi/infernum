package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** Oyunla gelen bölüm ve diyalog dosyalarını denetler; yeni bölümler kendiliğinden dahil olur. */
class CampaignContentTest {

    private static final Set<String> DIFFICULTIES = Set.of("NORMAL", "ZOR", "Ben Erlik Han'ım");

    private CampaignManager campaign;

    @BeforeEach
    void start() {
        new HeadlessGame("NORMAL");
        campaign = new CampaignManager(null, CampaignManager.LEVEL_ORDER); // ilerleme kaydı gerekmez
    }

    @Test
    void orderListMatchesLevelFiles() {
        Set<String> files = new TreeSet<>();
        for (String name : new File("src/main/resources/levels").list()) files.add(name.replace(".json", ""));
        assertEquals(files, new TreeSet<>(campaign.getLevelIds()));
        assertEquals(files.size(), campaign.getLevelIds().size(), "aynı bölüm iki kez listelenmiş");
    }

    @Test
    void everyLevelIsPlayable() {
        for (String id : campaign.getLevelIds()) {
            LevelConfig level = campaign.loadLevel(id);
            assertTrue(level.difficulty == null || DIFFICULTIES.contains(level.difficulty), id);

            TiledMap map = new TmxMapLoader().load(level.mapFile);
            assertInstanceOf(TiledMapTileLayer.class, map.getLayers().get("dk2"), id);
            assertInstanceOf(TiledMapTileLayer.class, map.getLayers().get("dk3"), id);

            if (level.objectiveType == LevelConfig.ObjectiveType.KILL_COUNT) {
                int enemies = 0;
                for (WaveConfig wave : level.waves) enemies += wave.count;
                assertTrue(enemies >= level.objectiveValue, id + ": hedef için yeterli düşman yok");
            }
        }
    }

    @Test
    void everyDialogueLoadsAndItsCharactersAreInTheFont() {
        FreeTypeFontGenerator font = new FreeTypeFontGenerator(Gdx.files.internal("fonts/font.otf"));
        for (String id : campaign.getLevelIds()) {
            LevelConfig level = campaign.loadLevel(id);
            assertDrawable(font, id, level.displayName.tr + level.displayName.en);
            for (String dialogueId : new String[]{level.introDialogueId, level.outroDialogueId}) {
                if (dialogueId == null) continue;
                Array<DialogueLine> lines = campaign.loadDialogue(dialogueId);
                assertFalse(lines.isEmpty(), dialogueId);
                for (DialogueLine line : lines) {
                    assertNotNull(line.speaker, dialogueId);
                    assertDrawable(font, dialogueId, line.speaker + line.text.tr + line.text.en);
                    assertTrue(line.portrait == null || Gdx.files.internal(line.portrait).exists(), dialogueId);
                }
            }
        }
        font.dispose();
    }

    @Test
    void fontHasEveryTurkishAndEnglishLetter() {
        FreeTypeFontGenerator font = new FreeTypeFontGenerator(Gdx.files.internal("fonts/font.otf"));
        assertDrawable(font, "alfabe", "abcçdefgğhıijklmnoöpqrsştuüvwxyzâîû"
                + "ABCÇDEFGĞHIİJKLMNOÖPQRSŞTUÜVWXYZÂÎÛ0123456789");
        font.dispose();
    }

    private static void assertDrawable(FreeTypeFontGenerator font, String where, String text) {
        for (char c : text.toCharArray()) {
            if (c == '\n') continue;
            assertTrue(Jgame.TURKISH_CHARS.indexOf(c) >= 0, where + ": Jgame.TURKISH_CHARS içinde yok: " + c);
            assertTrue(font.hasGlyph(c), where + ": font.otf içinde yok: " + c);
        }
    }
}
