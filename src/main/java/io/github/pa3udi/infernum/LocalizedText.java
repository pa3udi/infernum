package io.github.pa3udi.infernum;

/** JSON dosyalarındaki iki dilli metin: {"tr": "...", "en": "..."} */
public class LocalizedText {
    public String tr;
    public String en;

    /** Ayarlarda seçili dildeki metin; kural Jgame.loadBundle ile aynıdır. */
    public String get() {
        return "en".equals(ConfigManager.getConfig().language) ? en : tr;
    }
}
