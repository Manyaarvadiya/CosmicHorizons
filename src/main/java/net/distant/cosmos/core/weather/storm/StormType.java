package net.distant.cosmos.core.weather.storm;

import javax.annotation.Nullable;
import java.util.Locale;

public enum StormType {
    // twister is the small thin one
    // tornado is the big wide one
    // thunder is a supercell with several funnels - the variant picks which ones
    // values go in this order - funnels, width, height, speed, life, flash, churn, damage, scour, debris, bolts, spin, pull, base
    TWISTER(1, 12f, 70f, 0.12f, 1500, 0.0f, 0.5f, 1f, 12, 10, 0, 1.8f, 0.8f, 0.42f),
    TORNADO(1, 26f, 170f, 0.16f, 2800, 0.12f, 0.6f, 3f, 48, 28, 0, 1.0f, 1.3f, 0.46f),
    THUNDER(3, 18f, 160f, 0.15f, 3600, 0.55f, 0.55f, 3f, 45, 12, 40, 1.2f, 1.1f, 0.44f);

    public static final int MAX_FUNNELS = 5;
    public static final int VARIANTS = 3; // amount of thunder variants

    private static final int[] VARIANT_FUNNELS = {5, 3, 3};
    private static final float VARIANT_FIVE = 0.5f; // roll under this gives the five twister variant
    private static final float VARIANT_MIXED = 0.8f;
    private static final float MIN_SINK = 3f;
    private static final float SINK_SHARE = 0.4f;

    private final int funnels; // how many funnels at once
    private final float width; // width of the funnel in blocks
    private final float height; // height of the funnel in blocks
    private final float speed; // blocks it moves per tick
    private final int life; // ticks it stays before leaving
    private final float flashStrength;
    private final float churn;
    private final float damage; // hurt at the core - also decides which blocks it can rip
    private final int scour; // block rip attempts per pass
    private final int debris; // amount of debris - dust and contact particles derive from it
    private final int bolts; // 1 in this many ticks a bolt can strike - 0 means no lightning
    private final float spinSpeed;
    private final float pullStrength; // strength of the suction
    private final float base; // width of the ground end as a fraction of the width

    StormType(int funnels, float width, float height, float speed, int life, float flash,
              float churn, float damage, int scour, int debris, int bolts, float spin, float pull, float base) {
        this.funnels = funnels;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.life = life;
        this.flashStrength = flash;
        this.churn = churn;
        this.damage = damage;
        this.scour = scour;
        this.debris = debris;
        this.bolts = bolts;
        this.spinSpeed = spin;
        this.pullStrength = pull;
        this.base = base;
    }

    public int funnels() {
        return funnels;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public float speed() {
        return speed;
    }

    public int life() {
        return life;
    }

    public float flash() {
        return flashStrength;
    }

    public float churn() {
        return churn;
    }

    public float damage() {
        return damage;
    }

    public int scour() {
        return scour;
    }

    public int debris() {
        return debris;
    }

    public int bolts() {
        return bolts;
    }

    public float spin() {
        return spinSpeed;
    }

    public float pull() {
        return pullStrength;
    }

    public float base() {
        return base;
    }

    // width of the funnel at the ground
    public double foot() {
        return width * base;
    }

    // the core radius where the wind is strongest
    public double core() {
        return foot() * 1.1;
    }

    public float sink() {
        return Math.max(MIN_SINK, (float) foot()*SINK_SHARE);
    }

    public float rip() {
        return 0.4f+damage * 0.85f;
    }

    public int peel() {
        return 1 + Math.round(damage);
    }

    // how far the pull reaches
    public double reach() {
        return width*2.4;
    }

    // how far lightning can strike around it
    public double radius() {
        return width * 3.2;
    }

    public float approach() {
        return height * 0.18f;
    }

    public int dust() {
        return Math.max(2, debris / 12);
    }

    public int contact(){
        return 1 + debris / 24;
    }

    public static int rollVariant(float roll){
        if (roll < VARIANT_FIVE) return 0;
        return roll < VARIANT_MIXED ? 1 : 2;
    }

    // thunder variants - 0 is five twisters, 1 is a tornado with two twisters, 2 is three tornadoes
    public static int funnelCount(StormType storm, int variant) {
        if (storm != THUNDER) return storm.funnels;
        return VARIANT_FUNNELS[Math.max(0, Math.min(variant, VARIANTS - 1))];
    }


    public static StormType part(StormType storm, int variant, int funnelIndex) {
        if (storm != THUNDER) return storm;
        if (variant == 0) return TWISTER;
        if (variant == 1) return funnelIndex == 0 ? TORNADO : TWISTER;
        return TORNADO;
    }

    @Nullable
    public static StormType byName(String name) {
        String typeKey = name.toUpperCase(Locale.ROOT);
        for (StormType type : values()) if (type.name().equals(typeKey)) return type;
        return null;
    }

    public static StormType byOrdinal(int ordinal) {
        StormType[] values = values();
        return values[Math.max(0, Math.min(ordinal, values.length - 1))];
    }
}
