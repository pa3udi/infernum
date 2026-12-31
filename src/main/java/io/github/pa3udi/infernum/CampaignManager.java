package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.Json;

import java.util.List;

/** Campaign bölümlerinin sırası, dosyaları ve oyuncunun kayıtlı ilerlemesi. */
public class CampaignManager {

    /** Bölüm sırasının tek tanımı. Yeni bölüm: levels/{id}.json + buraya bir satır. */
    static final List<String> LEVEL_ORDER = List.of(
            "level1",
            "level2"
    );

    private static CampaignManager instance;

    private final Preferences progress;
    private final List<String> levelOrder;

    CampaignManager(Preferences progress, List<String> levelOrder) {
        this.progress   = progress;
        this.levelOrder = levelOrder;
    }

    public static CampaignManager getInstance() {
        if (instance == null) {
            instance = new CampaignManager(Gdx.app.getPreferences("infernum-campaign"), LEVEL_ORDER);
        }
        return instance;
    }

    public List<String> getLevelIds() {
        return levelOrder;
    }

    /** Sıradaki bölüm; bu sonuncuysa null. */
    public String getNextLevelId(String levelId) {
        int next = levelOrder.indexOf(levelId) + 1;
        return next > 0 && next < levelOrder.size() ? levelOrder.get(next) : null;
    }

    /** İlk bölüm hep açıktır; diğerleri bir önceki bölüm bitince açılır. */
    public boolean isUnlocked(String levelId) {
        int index = levelOrder.indexOf(levelId);
        return index == 0 || index > 0 && isCompleted(levelOrder.get(index - 1));
    }

    public boolean isCompleted(String levelId) {
        return progress.getBoolean(levelId, false);
    }

    /** Bölümü bitmiş sayar ve hemen diske yazar. */
    public void completeLevel(String levelId) {
        progress.putBoolean(levelId, true);
        progress.flush();
    }

    /** Hata ayıklama için: tüm ilerlemeyi siler. */
    public void resetProgress() {
        progress.clear();
        progress.flush();
    }

    /** @throws GdxRuntimeException dosya yoksa ya da hatalıysa; mesaj dosyayı ve sorunu söyler */
    public LevelConfig loadLevel(String levelId) {
        return readLevel(levelId, Gdx.files.internal("levels/" + levelId + ".json"));
    }

    /** Diyalog isteğe bağlıdır: dosya yoksa ya da hatalıysa boş liste döner, oyun devam eder. */
    public Array<DialogueLine> loadDialogue(String dialogueId) {
        if (dialogueId == null || dialogueId.isEmpty()) return new Array<>();
        return readDialogue(Gdx.files.internal("dialogues/" + dialogueId + ".json"));
    }

    static LevelConfig readLevel(String levelId, FileHandle file) {
        LevelConfig level;
        try {
            level = new Json().fromJson(LevelConfig.class, file);
        } catch (RuntimeException e) {
            throw new GdxRuntimeException("Bölüm okunamadı: " + file, e);
        }
        String problem = findProblem(levelId, level);
        if (problem != null) throw new GdxRuntimeException("Bölüm hatalı: " + file + ": " + problem);
        problem = findMapProblem(level);
        if (problem != null) throw new GdxRuntimeException("Harita hatalı: " + level.mapFile + " (" + levelId + "): " + problem);
        return level;
    }

    private static String findMapProblem(LevelConfig level) {
        TiledMap map = null;
        try {
            map = new TmxMapLoader().load(level.mapFile);
            return LevelObjects.findProblem(level, map);
        } catch (RuntimeException e) {
            return e.getMessage();
        } finally {
            if (map != null) map.dispose();
        }
    }

    /** JSON'da eksik alanlar sessizce boş kalır; oyunun ortasında çökmek yerine burada yakalanır. */
    private static String findProblem(String levelId, LevelConfig level) {
        if (level == null) return "dosya boş";
        if (!levelId.equals(level.id)) return "id '" + level.id + "', dosya adı '" + levelId + "'";
        if (!isComplete(level.displayName)) return "displayName için tr ve en gerekli";
        if (level.mapFile == null || !Gdx.files.internal(level.mapFile).exists()) {
            return "harita yok: " + level.mapFile;
        }
        if (level.objectiveType == null) return "objectiveType eksik";
        if (level.objectiveValue <= 0 && level.objectiveType != LevelConfig.ObjectiveType.REACH_EXIT) return "objectiveValue 0'dan büyük olmalı";
        if (level.waves == null || level.waves.isEmpty()) return "en az bir dalga gerekli";
        for (int i = 0; i < level.waves.size; i++) {
            WaveConfig wave = level.waves.get(i);
            if (wave == null || wave.enemyType == null || wave.count <= 0 || !(wave.delaySeconds >= 0)) {
                return (i + 1) + ". dalga: enemyType, count > 0 ve delaySeconds >= 0 gerekli";
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    static Array<DialogueLine> readDialogue(FileHandle file) {
        if (!file.exists()) {
            Gdx.app.error("Campaign", "Diyalog yok: " + file);
            return new Array<>();
        }
        try {
            Array<DialogueLine> lines = new Json().fromJson(Array.class, DialogueLine.class, file);
            if (lines == null) return new Array<>();
            for (DialogueLine line : lines) {
                if (line == null || !isComplete(line.text)) {
                    throw new GdxRuntimeException("her satırda text için tr ve en gerekli");
                }
            }
            return lines;
        } catch (RuntimeException e) {
            Gdx.app.error("Campaign", "Diyalog hatalı: " + file, e);
            return new Array<>();
        }
    }

    private static boolean isComplete(LocalizedText text) {
        return text != null && text.tr != null && text.en != null;
    }
}
