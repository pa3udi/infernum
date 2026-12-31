package io.github.pa3udi.infernum;

/** Bir düşman dalgası. Alan adları levels/*.json ile aynıdır. */
public class WaveConfig {
    /** Önceki dalgadan (ilk dalgada bölüm başından) sonra geçecek süre. */
    public float delaySeconds;
    public EnemySpawner.EnemyType enemyType;
    public int count;
}
