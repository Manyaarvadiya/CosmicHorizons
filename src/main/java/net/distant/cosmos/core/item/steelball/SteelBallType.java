package net.distant.cosmos.core.item.steelball;

import net.soul.shade.api.shard.Color;

public enum SteelBallType {
    WHITE("white", Color.WHITE),
    RED("red", Color.RED),
    ORANGE("orange", new Color(1.0F, 0.4F, 0.2F, 1.0F)),
    YELLOW("yellow", Color.YELLOW),
    GREEN("green", Color.GREEN),
    CYAN("cyan", Color.CYAN),
    BLUE("blue", Color.BLUE),
    MAGENTA("magenta", Color.MAGENTA),
    PINK("pink", new Color(1.0F, 0.59F, 0.6F, 1.0F));

    public final String id;
    public final Color lightColor;

    SteelBallType(String id, Color lightColor) {
        this.id = id;
        this.lightColor = lightColor;
    }

    public String registryName() {
        return "steel_ball_" + id;
    }

    public String entityTexturePath() {
        return "cosmos:textures/item/steel_ball_" + id + ".png";
    }
}
