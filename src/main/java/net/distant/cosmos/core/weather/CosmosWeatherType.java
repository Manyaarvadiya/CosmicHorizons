package net.distant.cosmos.core.weather;

public enum CosmosWeatherType {
    // meteor shower is a long one with lots of mostly small meteors
    // meteor crash is a short one with big meteors
    // values go in this order - duration, inner, outer, heavy , can just see in intellije ig
    METEOR_SHOWER(2400, 40, 110, 0.08f),
    METEOR_CRASH(600, 30, 80, 0.5f);

    private final int duration; // ticks the event spreads its meteors over
    private final int inner; // closest impact distance from the player
    private final int outer; // farthest impat distance from the player
    private final float heavy; // chance of a tier 3 meteor

    CosmosWeatherType(int duration, int inner, int outer, float heavy) {
        this.duration = duration;
        this.inner = inner;
        this.outer = outer;
        this.heavy = heavy;
    }

    public int duration() {
        return duration;
    }

    public int inner() {
        return inner;
    }

    public int outer() {
        return outer;
    }

    // tier 3 on the heavy chance, then 35% on top for tier 2 and tier 1 for the rest
    // todo : add a way to change it in the json
    public int rollTier(float roll) {
        if (roll < heavy) return 3;
        return roll < heavy + 0.35f ? 2 : 1;
    }
}
