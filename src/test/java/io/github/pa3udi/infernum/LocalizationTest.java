package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.Reader;
import java.util.Locale;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class LocalizationTest {

    private final Locale systemLocale = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(systemLocale);
    }

    @ParameterizedTest
    @ValueSource(strings = {"en-US", "tr-TR", "de-DE"})
    void languageChosenInSettingsIsUsedAndSurvivesRestart(String system) {
        Locale.setDefault(Locale.forLanguageTag(system));
        HeadlessGame game = new HeadlessGame("ZOR");
        game.loadBundle();
        assertEquals("Settings", game.bundle.get("menu.settings"));

        game.setScreen(new SettingsScreen(game));
        for (int i = 0; i < 3; i++) {
            game.press(Input.Keys.DOWN);
            game.frame();
        }
        game.press(Input.Keys.ENTER);
        game.frame();
        assertEquals("Ayarlar", game.bundle.get("menu.settings"));

        game.bundle = null;
        game.loadBundle(); // açılışta olduğu gibi dosyadan okur
        assertEquals("Ayarlar", game.bundle.get("menu.settings"));
        assertEquals("ZOR", ConfigManager.getConfig().difficulty);

        // Oyun ekranı config.json dosyasını kendisi okuyor.
        game.setScreen(new SurvivalGameScreen(game));
        game.frame();
    }

    @Test
    void bundledConfigIsReadable() {
        GameConfig config = new Json().fromJson(GameConfig.class,
                new FileHandle("src/main/resources/config.json"));
        assertEquals("en", config.language);
    }

    @ParameterizedTest
    @ValueSource(strings = {"strings", "strings_en"})
    void everyMenuCharacterIsInTheFont(String file) throws IOException {
        new HeadlessGame("NORMAL");
        Properties strings = new Properties();
        try (Reader reader = Gdx.files.internal("i18n/" + file + ".properties").reader("UTF-8")) {
            strings.load(reader);
        }
        FreeTypeFontGenerator font = new FreeTypeFontGenerator(Gdx.files.internal("fonts/font.otf"));
        strings.forEach((key, text) -> CampaignContentTest.assertDrawable(font, file + ": " + key, (String) text));
        font.dispose();
    }
}
