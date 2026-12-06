package net.distant.cosmos.core.client.render.universe.light.runtime;

import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.api.universe.light.SunSampler;
import net.distant.cosmos.api.universe.light.engine.DirectionalLightEngine;
import net.distant.cosmos.api.universe.light.engine.RayGeometry;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.distant.cosmos.core.client.render.universe.light.minecraft.BlockSunOpacity;
import net.distant.cosmos.core.client.render.universe.light.minecraft.ClientLightWorld;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
final class EngineHost implements SunSampler {

    // volatile cuz mesh threads read this while the render thread swaps it
    private volatile DirectionalLightEngine engine;
    private ClientLevel clientLevel;
    private ClientLightWorld clientLightWorld;
    private boolean needsInit;
    private long lastBakeMs;

    LightField field(){
        return engine;
    }

    // no engine yet = just say its full sun, looks better than a black world while it boots
    @Override
    public float incoming(int blockX, int blockY, int blockZ){
        DirectionalLightEngine engineNow= engine;
        return engineNow == null ? LightLevel.FULL : engineNow.incoming(blockX, blockY, blockZ);
    }
//    int level(int x, int y, int z) {
//        DirectionalLightEngine engineNow = engine;
//        return engineNow == null ? LightLevel.FULL : engineNow.level(x,y, z);
//    }
    void beginFrame(Minecraft minecraft, ClientLevel levelNow){
        if(levelNow == clientLevel) return;

        // new level object (dimension change / rejoin) so old engine is garbage, wipe it
        clientLevel = levelNow;
        clientLightWorld = new ClientLightWorld(minecraft, levelNow);
        engine = null;
        needsInit= false;
    }
    void sunMoved(Vector3f newSunDirection) {
        DirectionalLightEngine engineNow = engine;
        long rightNow = Util.getMillis();
        if (engineNow != null) {
            float sunDotThingy = engineNow.directionX() * newSunDirection.x()
                    + engineNow.directionY()*newSunDirection.y()
                    + engineNow.directionZ() * newSunDirection.z();
            // sun hasnt moved far enough yet, a new engine means everything goes stale again so dont spam it
            if(sunDotThingy >= Math.cos(Math.toRadians(LightSettings.rebuildAngleDegrees))) return;

            if(rightNow - lastBakeMs < LightSettings.minRebuildIntervalMs) return;
        }
        engine = new DirectionalLightEngine(new RayGeometry(newSunDirection.x(), newSunDirection.y(), newSunDirection.z()), clientLightWorld);
        lastBakeMs = rightNow;
        needsInit = true;
    }


     void rebuild(){
        DirectionalLightEngine engineNow = engine;

        if(engineNow == null) return;
        engine = new DirectionalLightEngine(
                new RayGeometry(engineNow.directionX(), engineNow.directionY(), engineNow.directionZ()), clientLightWorld);
        needsInit = true;
    }

    void release() {
        engine= null;
        needsInit = false;
    }

    void reset(){
        release();
        clientLevel = null;
        clientLightWorld = null;
    }


    // chunks that load before initialize() ran get picked up by initialize itself, thats why needsInit is checked
    void chunkLoaded(ClientLevel eventLevel, int chunkX, int chunkZ) {
        DirectionalLightEngine engineNow = engine;
        if (engineNow != null && !needsInit && eventLevel == clientLevel) engineNow.chunkLoaded(chunkX, chunkZ);
    }

    void chunkUnloaded(ClientLevel eventLevel, int chunkX, int chunkZ){
        DirectionalLightEngine engineNow = engine;
        if (engineNow != null && eventLevel == clientLevel) engineNow.chunkUnloaded(chunkX, chunkZ);
    }

    // only matters if the opacity actually changed, tons of block updates dont touch light at all
    void blockChanged(ClientLevel eventLevel, BlockPos blockPosition, BlockState oldBlockState, BlockState newBlockState) {
        DirectionalLightEngine engineNow = engine;
        if(engineNow == null || eventLevel != clientLevel) return;

        if(BlockSunOpacity.of(oldBlockState) == BlockSunOpacity.of(newBlockState)) return;
        engineNow.blockChanged(blockPosition.getX(), blockPosition.getY(), blockPosition.getZ());
    }
    void update(int centerChunkX, int centerChunkZ, int chunkRadius) {
        DirectionalLightEngine engineNow = engine;

        if (engineNow == null) return;
        if (needsInit) {
            needsInit = false;
            engineNow.initialize(centerChunkX, centerChunkZ, chunkRadius);
        }
        // ms -> nanos
        engineNow.run(LightSettings.updateBudgetMs*1_000_000L, centerChunkX, centerChunkZ, chunkRadius);
    }
    boolean isSectionLit(long sectionKey) {
        DirectionalLightEngine engineNow = engine;
        return engineNow == null || engineNow.isLit(sectionKey);
    }
}
