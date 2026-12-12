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

@OnlyIn(Dist.CLIENT)
public final class EmbeddiumQuadLight {

    private static final String QUAD_VIEW = "me.jellysquid.mods.sodium.client.model.quad.ModelQuadView";
    private static final String LIGHT_DATA = "me.jellysquid.mods.sodium.client.model.light.data.QuadLightData";
    private static final String LIGHT_ACCESS = "me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess";


    // meshing happens on worker threads, cant share one array
    private static final ThreadLocal<float[]> POSITIONS = ThreadLocal.withInitial(() -> new float[12]);

    private static volatile Binding binding;
    private static volatile boolean broken;

    // everything is looked up by name once, embeddium is not a compile dependency
    private static final class Binding {
        MethodHandle quadX;
        MethodHandle quadY;
        MethodHandle quadZ;
        Field lightsField;
        Field lightCacheField;
        Method levelGetter;
    }

    private EmbeddiumQuadLight(){
    }

    public static void apply(Object pipeline, Object quad, BlockPos position, Object lightData, Direction lightFace){
        if (broken || !SunLighting.isActive() || lightFace == null) return;

        try {
            Binding handles = binding;
            if (handles == null){
                handles = bind(pipeline, quad);
                binding = handles;
            }

            Object lightCache = handles.lightCacheField.get(pipeline);
            BlockAndTintGetter level = (BlockAndTintGetter) handles.levelGetter.invoke(lightCache);
            if (level == null) return;
            float[] cornerXyz = POSITIONS.get();
            // 4 corners, x y z each
            for (int corner = 0; corner < 4; corner++){
                cornerXyz[corner*3] = (float) handles.quadX.invoke(quad, corner);
                cornerXyz[corner*3 + 1] = (float) handles.quadY.invoke(quad, corner);
                cornerXyz[corner*3 + 2] = (float) handles.quadZ.invoke(quad, corner);
            }

            // only lm (the lightmap of each corner) is changed. embeddium's brightness values and the diagonal flip stay as they are
            int[] lightmaps = (int[]) handles.lightsField.get(lightData);
            int[] shadedLightmaps = SunLighting.shadeQuadPositions(level, position, lightFace, cornerXyz, lightmaps[0], lightmaps[1], lightmaps[2], lightmaps[3]);
            if (shadedLightmaps == null) return;

            lightmaps[0] = shadedLightmaps[0];
            lightmaps[1] = shadedLightmaps[1];
            lightmaps[2] = shadedLightmaps[2];
            lightmaps[3] = shadedLightmaps[3];
        } catch(Throwable failure) {
            // some other embeddium build, no point retrying evry quad
            broken = true;
        }
    }

    private static Binding bind(Object pipeline, Object quad) throws Throwable {
        ClassLoader loader = pipeline.getClass().getClassLoader();
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodType coordType = MethodType.methodType(float.class, int.class);
        Class<?> quadView = Class.forName(QUAD_VIEW, false, loader);

        Binding fresh = new Binding();
        fresh.quadX = lookup.findVirtual(quadView, "getX", coordType).asType(MethodType.methodType(float.class, Object.class, int.class));
        fresh.quadY = lookup.findVirtual(quadView, "getY", coordType).asType(MethodType.methodType(float.class, Object.class, int.class));
        fresh.quadZ = lookup.findVirtual(quadView, "getZ", coordType).asType(MethodType.methodType(float.class, Object.class, int.class));

        fresh.lightsField = Class.forName(LIGHT_DATA, false, loader).getField("lm");

        fresh.lightCacheField = pipeline.getClass().getDeclaredField("lightCache");
        fresh.lightCacheField.setAccessible(true);


        // getWorld on older embeddium builds, getLevel on newer ones
        Class<?> lightAccess = Class.forName(LIGHT_ACCESS, false, loader);
        try {
            fresh.levelGetter = lightAccess.getMethod("getLevel");
        } catch (NoSuchMethodException noGetLevel) {
            fresh.levelGetter = lightAccess.getMethod("getWorld");
        }
        return fresh;
    }
}
