package net.distant.cosmos.api.universe.registry;

import net.distant.cosmos.CosmosMod;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.storage.buffer.frame.SoulFBOStorage;

// holds references of all open framebuffers, not counting ones inside the post effects
public enum CosmosFramebuffer {

    IMGUI("imgui/model"), // used in editor later
    Atmosphere("atmosphere"), // shuold be uppercase, ill fix it later
    COPY("copy"), // used in editor later
    DEFERRED("deferred"), // used as a blit
    FLARE("flare"), // lower resolution output of the actual lensflare to save performance
    SKYBOX("skybox"), // baked skybox
    VISUAL_DATA("visual_data"); // data input of screen space position and color for lensflare

    private final String name;

    CosmosFramebuffer(String name) {
        this.name = name;
    }

    public String key() {
        return name;
    }


    public SoulFBO get() {
        return SoulFBOStorage.get(CosmosMod.MODID, name);
    }
}