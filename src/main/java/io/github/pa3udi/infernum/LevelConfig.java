package io.github.pa3udi.infernum;

import com.badlogic.gdx.utils.Array;

/** Bir campaign bölümü. Alan adları levels/*.json ile aynıdır. */
public class LevelConfig {

    public enum ObjectiveType { KILL_COUNT, SURVIVE_TIME, REACH_EXIT }

    /** Dosya adıyla aynı olmalı: levels/{id}.json */
    public String id;
    public LocalizedText displayName;
    public String mapFile;
    /** Boşsa config.json içindeki zorluk kullanılır. */
    public String difficulty;
    /** dialogues/{id}.json; boş olabilir. */
    public String introDialogueId;
    public String outroDialogueId;
    /** Sadece bilgi. Sırayı ve kilitleri CampaignManager.LEVEL_ORDER belirler. */
    public String nextLevelId;
    public ObjectiveType objectiveType;
    /** KILL_COUNT için öldürme sayısı, SURVIVE_TIME için saniye; REACH_EXIT kullanmaz. */
    public int objectiveValue;
    /** Başlangıç silahları; yoksa hepsi, [] ise silahsız. Bıçak da (BAYONET) sayılır. */
    public Array<Weapons.WeaponType> startWeapons;
    public Array<WaveConfig> waves;
    /** İç kapılar; olmayabilir. */
    public Array<GateConfig> gates;
}
