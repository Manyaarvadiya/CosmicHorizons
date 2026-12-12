package net.distant.cosmos.core.client.render.entity.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.api.ship.client.ShipLooks;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.client.render.ship.ShipRenderer;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderEntityQueue;
import net.distant.cosmos.core.client.render.universe.sky.SkyShipLight;
import net.distant.cosmos.core.client.render.universe.sky.SkySun;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.context.SoulMatrixStack;
import org.joml.Vector3f;

public class SpaceshipRenderer extends EntityRenderer<Spaceship> {

    private static final float LIGHT_DISTANCE = 10000.0F;

    public SpaceshipRenderer(EntityRendererProvider.Context context){
        super(context);
    }

    @Override
    public void render(Spaceship entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        if (ShaderCompat.isRenderingShadowPass()) return;
        if (ShaderCompat.isShaderPackInUse()) {
            ShaderEntityQueue.enqueueSpaceship(
                    entity,
                    partialTick,
                    entity.getPosition(partialTick),
                    entity.getModelScale(),
                    SoulMatrixStack.getViewMatrix(),
                    SoulMatrixStack.getProjectionMatrix(),
                    ShipLooks.of(entity).thrusters(),
                    lightPosition(entity, partialTick)
            );
            return;
        }
        ShipRenderer.render(
                entity,
                partialTick,
                entity.getPosition(partialTick),
                entity.getModelScale(),
                SoulMatrixStack.getViewMatrix(),
                SoulMatrixStack.getProjectionMatrix(),
                ShipLooks.of(entity).thrusters(),
                lightPosition(entity, partialTick)
        );
    }

    private static Vector3f lightPosition(Spaceship entity, float partialTick) {
        if(SpaceSuitMovement.isInSpace(entity.level())) return starPosition();

        Vector3f direction=skyDirection();
        if(direction == null) return new Vector3f(0, 0, 0);
        Vec3 position = entity.getPosition(partialTick);

        return new Vector3f(direction).mul(LIGHT_DISTANCE).add((float) position.x, (float) position.y, (float) position.z);
    }

    private static Vector3f skyDirection(){
        if(SkyShipLight.fresh()) return SkyShipLight.toward();

        return SkySun.fresh() ? SkySun.toward() : null;
    }

    private static Vector3f starPosition() {
        StarScape current = Cosmos.getCurrent();
        if(current == null || current.stars().isEmpty()) return new Vector3f(0, 0, 0);

        return new Vector3f(current.stars().get(0).model.position);
    }

    @Override
    public ResourceLocation getTextureLocation(Spaceship entity){
        return null;
    }
}
