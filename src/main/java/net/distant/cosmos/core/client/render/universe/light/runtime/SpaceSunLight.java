package net.distant.cosmos.core.client.render.universe.light.runtime;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.light.SunSource;
import net.distant.cosmos.api.universe.light.SunState;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.shadow.ShadowRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.soul.shade.impl.client.setting.ShadeGraphicsStorage;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class SpaceSunLight implements SunSource {

    private static final SpaceSunLight INSTANCE = new SpaceSunLight();

    // cache the parsed dimension id so we dont parse the string every frame
    private String cachedDimensionId;
    private ResourceLocation cachedDimensionLocation;


    private SpaceSunLight() {
    }

    public static void beginLevelPass() {
        SunLighting.setRenderingLevel(true);
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel= minecraft.level;
        if (clientLevel != null) SunLighting.frame(minecraft, clientLevel, INSTANCE);
    }

    public static void endLevelPass() {
        SunLighting.setRenderingLevel(false);
    }
    public static boolean isActive(){
        return SunLighting.isActive();
    }

    public static Vector3f sunDirection(){
        return SunLighting.sun().direction();
    }

    public static Vector3f sunColor() {
        return SunLighting.sun().color();
    }
    // value gets flipped here (enabled when the setting is false)
    @Override
    // todo: tab names need to be move to constants someday
    public boolean isEnabled(){
        // a pack does its own directional light and shadows (kept on our star through ShaderCompat),
        // so leave the vanilla diffuse directions and the lightmaps alone
        if (ShaderCompat.isShaderPackInUse()) return false;
        if(!inSystemDimension()) return false;
        return !(Boolean) ShadeGraphicsStorage.tab("Cosmic Horizons").tab("Space Light").get("Space Light");
    }

    // sun dir = normalized vector from the camera to the star light position
    @Override
    public void resolve(double originX, double originY, double originZ, SunState sunStateToFill){
        StarScape currentStarScape = Cosmos.getCurrent();
        Vector3f starLightPosition = ShadowRenderer.getLightPosition(currentStarScape);
        double toStarX =starLightPosition.x - originX;
        double toStarY = starLightPosition.y - originY;
        double toStarZ = starLightPosition.z - originZ;
        double distanceSquaredToStar = toStarX * toStarX + toStarY * toStarY + toStarZ * toStarZ;
        // camera basically ON the star, no direction to normalize so just point up
        if(distanceSquaredToStar < 1.0E-4D) {
            sunStateToFill.direction().set(0.0F, 1.0F, 0.0F);
        }else{
            double inverseDistance = 1.0D / Math.sqrt(distanceSquaredToStar);
            sunStateToFill.direction().set((float) (toStarX*inverseDistance), (float) (toStarY * inverseDistance), (float) (toStarZ * inverseDistance));
        }
        sunStateToFill.color().set(currentStarScape.lightColor.x(), currentStarScape.lightColor.y(), currentStarScape.lightColor.z());
    }

    private boolean inSystemDimension(){
        Player player = Minecraft.getInstance().player;
        if(player == null) return false;
        StarScape currentStarScape = Cosmos.getCurrent();
        if(currentStarScape == null || currentStarScape.dimensionId == null) return false;
        String dimensionIdString = currentStarScape.dimensionId;
        if(!dimensionIdString.equals(cachedDimensionId)) {
            cachedDimensionId = dimensionIdString;
            cachedDimensionLocation = ResourceLocation.tryParse(dimensionIdString);
        }
        return cachedDimensionLocation != null && cachedDimensionLocation.equals(player.level().dimension().location());
    }
}
