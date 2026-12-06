package net.distant.cosmos.core.client.render.universe.light.minecraft;

import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class EntitySunSampler {

    private static final int SAMPLES = 3;

    private EntitySunSampler() {
    }

    // averages the sun level at 3 heights in the middle of the hitbox (15%, 50%, 85% up), result is 0..1
    public static float sample(LightField field, Entity entity) {
        if (field == null) return 1.0F;
        AABB entityBox = entity.getBoundingBox();
        int midX = floor((entityBox.minX + entityBox.maxX) * 0.5D);
        int midZ = floor((entityBox.minZ+entityBox.maxZ)*0.5D);
        double height = entityBox.maxY-entityBox.minY;
        int entitySunLevelSum = 0;
        for(int i = 0; i < SAMPLES; i++){
            entitySunLevelSum += field.level(midX, floor(entityBox.minY + height * (0.15D + 0.35D * i)), midZ);
        }
        return entitySunLevelSum / (float) (LightLevel.FULL * SAMPLES);
    }

    // (int) cast rounds toward zero so negatives need the fix, same as Math.floor but no double
    private static int floor(double coordinate){
        int chopped = (int) coordinate;
        return coordinate < chopped ? chopped - 1 : chopped;
    }
}
