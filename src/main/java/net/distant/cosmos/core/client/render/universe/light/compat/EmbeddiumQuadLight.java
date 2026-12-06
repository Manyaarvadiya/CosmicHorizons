package net.distant.cosmos.core.client.render.universe.light.compat;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

// embeddium never goes through ModelBlockRenderer.putQuadData so the redirect in BlockRendererQuadMixin does nothing there.
// its light pipelines fill a QuadLightData per quad, we patch the sky half of that after they are done.
// everything about embeddium is looked up by name so this compiles and runs without it, if a name is not there we just switch off
@OnlyIn(Dist.CLIENT)
public final class EmbeddiumQuadLight {

    private static final String QUAD_VIEW = "me.jellysquid.mods.sodium.client.model.quad.ModelQuadView";
    private static final String LIGHT_DATA = "me.jellysquid.mods.sodium.client.model.light.data.QuadLightData";
    private static final String LIGHT_ACCESS = "me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess";

    // chunk meshing runs on worker threads
    private static final ThreadLocal<float[]> POSITIONS = ThreadLocal.withInitial(() -> new float[12]);

    private static volatile Binding binding;
    private static volatile boolean broken;

    private static final class Binding {
        MethodHandle quadX;
        MethodHandle quadY;
        MethodHandle quadZ;
        Field lightsField;
        Field lightCacheField;
        Method levelGetter;
    }

    private EmbeddiumQuadLight() {
    }

    public static void apply(Object pipeline, Object quad, BlockPos position, Object out, Direction lightFace) {
        if (broken || !SunLighting.isActive() || lightFace == null) return;

        try {
            Binding found = binding;
            if (found == null) {
                found = bind(pipeline, quad);
                binding = found;
            }

            Object lightCache = found.lightCacheField.get(pipeline);
            BlockAndTintGetter blockReaderLevel = (BlockAndTintGetter) found.levelGetter.invoke(lightCache);
            if (blockReaderLevel == null) return;

            float[] positions = POSITIONS.get();
            for (int i = 0; i < 4; i++) {
                positions[i*3] = (float) found.quadX.invoke(quad, i);
                positions[i*3 + 1] = (float) found.quadY.invoke(quad, i);
                positions[i*3 + 2] = (float) found.quadZ.invoke(quad, i);
            }

            int[] cornerLightmaps = (int[]) found.lightsField.get(out);
            int[] shadedCornerLights = SunLighting.shadeQuadPositions(blockReaderLevel, position, lightFace, positions, cornerLightmaps[0], cornerLightmaps[1], cornerLightmaps[2], cornerLightmaps[3]);
            if (shadedCornerLights == null) return;

            cornerLightmaps[0] = shadedCornerLights[0];
            cornerLightmaps[1] = shadedCornerLights[1];
            cornerLightmaps[2] = shadedCornerLights[2];
            cornerLightmaps[3] = shadedCornerLights[3];
        } catch (Throwable embeddiumFailure) {
            // wrong version of embeddium or something, stop trying, vanilla light stays
            broken = true;
        }
    }

    private static Binding bind(Object pipeline, Object quad) throws Throwable {
        ClassLoader loader = pipeline.getClass().getClassLoader();
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodType getter = MethodType.methodType(float.class, int.class);
        Class<?> quadView = Class.forName(QUAD_VIEW, false, loader);

        Binding made = new Binding();
        made.quadX = lookup.findVirtual(quadView, "getX", getter).asType(MethodType.methodType(float.class, Object.class, int.class));
        made.quadY = lookup.findVirtual(quadView, "getY", getter).asType(MethodType.methodType(float.class, Object.class, int.class));
        made.quadZ = lookup.findVirtual(quadView, "getZ", getter).asType(MethodType.methodType(float.class, Object.class, int.class));

        made.lightsField = Class.forName(LIGHT_DATA, false, loader).getField("lm");

        made.lightCacheField = pipeline.getClass().getDeclaredField("lightCache");
        made.lightCacheField.setAccessible(true);

        // called getWorld in some embeddium builds and getLevel in others
        Class<?> lightAccess = Class.forName(LIGHT_ACCESS, false, loader);
        try {
            made.levelGetter = lightAccess.getMethod("getLevel");
        } catch (NoSuchMethodException noGetLevel) {
            made.levelGetter = lightAccess.getMethod("getWorld");
        }
        return made;
    }
}
