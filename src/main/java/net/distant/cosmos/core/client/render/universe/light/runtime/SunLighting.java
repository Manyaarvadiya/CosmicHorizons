package net.distant.cosmos.core.client.render.universe.light.runtime;

import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.api.universe.light.SunSource;
import net.distant.cosmos.api.universe.light.SunState;
import net.distant.cosmos.api.universe.light.shading.BlockFace;
import net.distant.cosmos.api.universe.light.shading.FaceShading;
import net.distant.cosmos.api.universe.light.shading.ModelFaceShader;
import net.distant.cosmos.api.universe.light.shading.SkyLightPacking;
import net.distant.cosmos.core.client.render.universe.light.minecraft.QuadLightSampler;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
public final class SunLighting {


    // everything static on purpose, the mixins just call these from all over the place
    private static final SunState SUN = new SunState();
    private static final EngineHost HOST = new EngineHost();
    private static final ModelFaceShader MODEL_SHADER = new ModelFaceShader(HOST);

    private static volatile boolean active;
    private static volatile boolean renderingLevel;
    private static ClientLevel frameLevel;

    private SunLighting() {
    }

    public static boolean isActive() {
        return active;
    }
    public static boolean isRenderingLevel() {
        return renderingLevel;
    }
    public static void setRenderingLevel(boolean rendering) {
        renderingLevel = rendering;
    }

    public static SunState sun(){
        return SUN;
    }

    public static ModelFaceShader modelShader() {
        return MODEL_SHADER;
    }

    // called once per frame at the start of the level pass
    public static void frame(Minecraft minecraft, ClientLevel clientLevel, SunSource sunSource) {
        if(minecraft.player == null) return;
        if (clientLevel != frameLevel){
            frameLevel = clientLevel;
            active = false;
        }
        HOST.beginFrame(minecraft, clientLevel);
        Camera mainCamera = minecraft.gameRenderer.getMainCamera();
        if (mainCamera != null && mainCamera.isInitialized()) refresh(minecraft, mainCamera, sunSource);
        if (active) {
            // >> 4 = block pos to chunk pos
            HOST.update(minecraft.player.getBlockX() >> 4, minecraft.player.getBlockZ() >> 4,
                    minecraft.options.getEffectiveRenderDistance());
        }
    }


    private static void refresh(Minecraft minecraft, Camera camera, SunSource sunSource) {
        boolean sunEnabled = sunSource.isEnabled();
        if(sunEnabled != active) {
            active = sunEnabled;
            if(sunEnabled) {
                HOST.rebuild();
            }else {
                // switched off, drop the engine and make vanilla remesh everything with its own light again
                HOST.release();
                minecraft.levelRenderer.allChanged();
            }
        }
        if(!sunEnabled) return;
        Vec3 cameraWorldPosition = camera.getPosition();
        sunSource.resolve(cameraWorldPosition.x, cameraWorldPosition.y, cameraWorldPosition.z, SUN);
        HOST.sunMoved(SUN.direction());
    }

    public static void reset(){
        active = false;
        renderingLevel = false;
        frameLevel = null;
        HOST.reset();
        EntityLightSmoother.clear();
    }

    public static void bindView(Matrix4f viewMatrix){
        Vec3 cameraWorldPosition = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        MODEL_SHADER.bindView(SUN.direction(), viewMatrix, cameraWorldPosition.x, cameraWorldPosition.y, cameraWorldPosition.z);
    }

    public static void chunkLoaded(ClientLevel clientLevel, int chunkX, int chunkZ) {
        HOST.chunkLoaded(clientLevel, chunkX, chunkZ);
    }

    public static void chunkUnloaded(ClientLevel clientLevel, int chunkX, int chunkZ) {
        HOST.chunkUnloaded(clientLevel, chunkX, chunkZ);
    }

    public static void blockChanged(ClientLevel clientLevel, BlockPos blockPosition, BlockState oldBlockState, BlockState newBlockState) {
        if (active) HOST.blockChanged(clientLevel, blockPosition, oldBlockState, newBlockState);
    }

    public static boolean isSectionLit(SectionPos position){
        return HOST.isSectionLit(position.asLong());
    }

//    public static int sunLevel(int x,int y, int z) {
//        return HOST.level(x, y, z);
//    }
//
//    public static float incomingSun(int x, int y, int z) {
//        return HOST.incoming(x, y, z);
//    }

    // no engine yet so, pretend the sun points straight up so blocks arent shaded oddly on the first frames
    public static float blockFaceShade(Direction direction, boolean shade) {
        if(!shade) return 1.0F;
        BlockFace blockFace = BlockFace.of(direction.get3DDataValue());
        LightField field = HOST.field();
        if(field == null) return FaceShading.blockShade(blockFace, 0.0F, 1.0F,0.0F);
        return FaceShading.blockShade(blockFace, field.directionX(), field.directionY(), field.directionZ());
    }

    public static int[] shadeQuad(BlockGetter blockReaderLevel, BlockPos blockPosition, Direction face, int[] vertices,
                                  int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3) {
        LightField field = HOST.field();
        if(field == null) return null;
        return QuadLightSampler.shade(field, LightSettings.shadowFilter, blockReaderLevel,blockPosition, face, vertices, cornerLight0, cornerLight1, cornerLight2, cornerLight3);
    }

    // embeddium version of shadeQuad, positions are x y z per vertex
    public static int[] shadeQuadPositions(BlockGetter blockReaderLevel, BlockPos blockPosition, Direction face, float[] vertexPositions,
                                           int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3) {
        LightField field = HOST.field();
        if(field == null) return null;
        return QuadLightSampler.shadeFromPositions(field, LightSettings.shadowFilter, blockReaderLevel, blockPosition, face, vertexPositions, cornerLight0, cornerLight1, cornerLight2, cornerLight3);
    }

    // also tells the model shader how much sun this entity gets, it reads that later in the vertex redirect
    public static int entitySkyLight(Entity entity) {
        float entitySunFraction = EntityLightSmoother.sunFraction(entity, HOST.field());
        MODEL_SHADER.useEntity(entitySunFraction);
        return Math.round(LightSettings.entitySkyLight*entitySunFraction);
    }

    public static int cellLight(int vanillaPackedLight, int blockX, int blockY, int blockZ) {
        if (vanillaPackedLight == SkyLightPacking.FULL_BRIGHT) return vanillaPackedLight;
        float sunLevelAtCell=HOST.incoming(blockX, blockY, blockZ);

        // model shader isnt thread safe so only touch it from the main thread while rendering the level
        if (renderingLevel && Minecraft.getInstance().isSameThread()) MODEL_SHADER.useBlockEntity(sunLevelAtCell / 15.0F);
        return SkyLightPacking.withSky(vanillaPackedLight, sunLevelAtCell * (LightSettings.entitySkyLight / 15.0F));
    }
}
