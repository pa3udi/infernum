package io.github.pa3udi.infernum;

/** Bir düşman dalgası. Alan adları levels/*.json ile aynıdır. */
public class WaveConfig {
    /** Haritadaki bu isimli objeye dokunulmadan dalga başlamaz; boşsa beklemez. */
    public String trigger;
    /** Düşmanların çıkacağı obje; boşsa "spawn" objeleri, onlar da yoksa harita kenarı. */
    public String spawnArea;
    /** Önceki dalgadan (ilk dalgada bölüm başından), trigger varsa dokunulduktan sonra geçecek süre. */
    public float delaySeconds;
    public EnemySpawner.EnemyType enemyType;
    public int count;
}
