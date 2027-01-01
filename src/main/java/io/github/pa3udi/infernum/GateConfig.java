package io.github.pa3udi.infernum;

/** Haritadaki bir iç kapı. Alan adları levels/*.json ile aynıdır. */
public class GateConfig {
    /** Haritadaki obje; altındaki dk2 tile'ları kapı açılana kadar duvardır. */
    public String object;
    /** Oyuncu bu isimli objeye dokununca (ör. silahı alınca) kapı açılır. */
    public String opensWith;
}
