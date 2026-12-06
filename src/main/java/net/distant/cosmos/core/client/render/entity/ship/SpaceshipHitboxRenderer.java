package net.distant.cosmos.core.client.render.entity.ship;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.hull.HullBox;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class SpaceshipHitboxRenderer {

    private SpaceshipHitboxRenderer(){
    }
    public static void render(PoseStack poseStack, VertexConsumer consumer, Spaceship spaceship, float partialTick) {
        // one red box per hull part, a ship is made of a few boxes not just one
        for (HullBox hull : spaceship.getHullBoxes()){
            Vector3f halfSize = hull.half();
            Vector3f hullMid = hull.center();

            poseStack.pushPose();
            // rotate first, THEN translate to the hull center, so the offset rotates with the ship (flipped it once and boxes floated away from the ship)
            poseStack.mulPose(spaceship.getRotations(partialTick));
            poseStack.translate(hullMid.x, hullMid.y, hullMid.z);
            LevelRenderer.renderLineBox(
                    poseStack,
                    consumer,
                    -halfSize.x,-halfSize.y, -halfSize.z,
                    halfSize.x, halfSize.y, halfSize.z,
                    1.0F,0.2F, 0.2F, 1.0F
            );
            poseStack.popPose();
        }
    }
}
