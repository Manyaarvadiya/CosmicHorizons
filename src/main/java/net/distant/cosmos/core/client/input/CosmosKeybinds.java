package net.distant.cosmos.core.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.distant.cosmos.CosmosMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

@OnlyIn(Dist.CLIENT)
public final class CosmosKeybinds {

    public static final String CATEGORY = "key.categories." + CosmosMod.MODID + ".maneuvers";

    public static final KeyMapping THROTTLE = create("throttle", GLFW.GLFW_KEY_SPACE);
    public static final KeyMapping ROLL_MODE = create("roll_mode", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping STABILIZE = create("stabilize", GLFW.GLFW_KEY_X);
    public static final KeyMapping SWIM_MODE = create("swim_mode", GLFW.GLFW_KEY_V);

    private CosmosKeybinds() {
    }

    private static KeyMapping create(String name, int keyCode) {
        return new KeyMapping(
                "key." + CosmosMod.MODID + ".maneuvers." + name,
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                keyCode,
                CATEGORY
        );
    }
}
