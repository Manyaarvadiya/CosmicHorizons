package net.distant.cosmos.core.block;

import net.minecraft.util.StringRepresentable;

public enum QuartzFragmentBlockstate implements StringRepresentable {
    CENTER("center"),

    NORTH_WEST("north_west"),
    NORTH_EAST("north_east"),

    SOUTH_WEST("south_west"),
    SOUTH_EAST("south_east");

    private final String Name;

    QuartzFragmentBlockstate(String Name) {
        this.Name = Name;
    }

    @Override
    public String getSerializedName() {
        return Name;
    }
}
