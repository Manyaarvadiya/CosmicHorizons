package net.distant.cosmos.core.weather.meteor;

import net.distant.cosmos.api.universe.registry.CosmosTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Locale;

// the meteor types - 3 materials with 3 sizes each
public enum MeteorType {
    // carbon, iron and stone each come in 3 tiers
    // tier 1 is the smallest and 3 is the biggest
    CARBON_METEOR_1("carbon_meteor_1", 1),
    CARBON_METEOR_2("carbon_meteor_2", 2),
    CARBON_METEOR_3("carbon_meteor_3", 3),
    IRON_METEOR_1("iron_meteor_1", 1),
    IRON_METEOR_2("iron_meteor_2", 2),
    IRON_METEOR_3("iron_meteor_3", 3),
    STONE_METEOR_1("stone_meteor_1", 1),
    STONE_METEOR_2("stone_meteor_2", 2),
    STONE_METEOR_3("stone_meteor_3", 3);

    public final String bufferKey; // key of the model buffer
    public final String texturePath; // all of them share the meteor atlas tho
    public final int tier;

    MeteorType(String name, int tier) {
        this.bufferKey = "asteroid/" + name;
        this.texturePath = CosmosTexture.METEOR_ATLAS.location();
        this.tier = tier;
    }

    // the structure file that gets buried on impact
    // todo : make them rotate accoridngly
    // now they rotate accordingly tho the crater is a little buggy
    // nvm they dont rotate correctly so imma just leave it as it is
    public ResourceLocation structure() {
        return new ResourceLocation("cosmos", name().toLowerCase(Locale.ROOT));
    }

    public static MeteorType byOrdinal(int ordinal){
        MeteorType[] values = values();
        return values[Mth.clamp(ordinal, 0, values.length - 1)];
    }

    // 3 tiers per material so they sit next to each other
    public static MeteorType of(int material, int tier) {
        return byOrdinal(material * 3 + tier - 1);
    }

    public static int materials(){
        return values().length / 3;
    }
}
