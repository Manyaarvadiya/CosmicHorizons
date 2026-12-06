package net.distant.cosmos.api.universe.render.lod;

public enum DetailTier {

    // level 1 is the most detailed and 5 the least
    FULL(1),
    HIGH(2),
    MEDIUM(3),
    LOW(4),
    MINIMAL(5);
    private static final DetailTier[] TIERS = values();

    private final int level;

    DetailTier(int detailLevel){
        this.level = detailLevel;
    }

    public int level(){
        return level;
    }

    public boolean isAtLeastAsFineAs(DetailTier other){
        return level <= other.level;
    }

    public boolean isCoarserThan(DetailTier other) {
        return level > other.level;
    }

    public static DetailTier of(int lod) {
        return TIERS[Math.max(1, Math.min(lod, TIERS.length)) - 1];
    }
}