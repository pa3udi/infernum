package io.github.pa3udi.infernum;

/** Diyalogdaki tek bir satır. Alan adları dialogues/*.json ile aynıdır. */
public class DialogueLine {
    public String speaker;
    /** Resim dosyası; yoksa portre gösterilmez. */
    public String portrait;
    public LocalizedText text;
}
