package net.distant.cosmos.core.client.render.entity.ship;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.render.ship.ShipEffects;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

@Mod.EventBusSubscriber(modid= CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SpeedStreaks {

    // COUNT is the max, BASE_COUNT is what you get without hyper, SIZE is the box that wraps round the camera
    private static final int COUNT = 8;
    private static final int BASE_COUNT = 5;
    private static final double SIZE = 56.0D;
    private static final float CAMERA_CLEARANCE_SQR= 2.0F * 2.0F;
    private static final float SHIP_CLEARANCE_SQR = 3.5F * 3.5F;
    private static final float MIN_SPEED = 0.2F;
    private static final float LENGTH_PER_SPEED = 4.5F;
    private static final float HYPER_LENGTH=0.35F;
    private static final float HYPER_ALPHA = 0.15F;
    private static final double FLOW = 1.8D;
    private static final float WIDTH = 0.05F;
    private static final float MAX_ALPHA = 0.7F;
    private static final float TAIL_TAPER = 0.3F;
    private static final float EDGE_START = 0.75F;
    private static final float[] HEAD_COLOR = {0.75F, 0.88F, 1.0F};
    private static final float[] HEAD_HYPER = {0.55F, 0.78F, 1.0F};
    private static final float[] TAIL_COLOR = {0.75F, 0.88F, 1.0F};
    private static final float[] TAIL_HYPER = {0.2F, 0.45F, 1.0F};

    // seeds for the streak positions, filled once in the static block
    private static final double[] seedX = new double[COUNT];
    private static final double[] seedY = new double[COUNT];
    private static final double[] seedZ = new double[COUNT];
    private static final float[] brightness = new float[COUNT];

    static {
        // fixed seed so streaks look the same every launch (7319 is just a number i typed)
        Random rng = new Random(7319L);

        for (int i = 0; i < COUNT; i++) {
            seedX[i] = rng.nextDouble() * SIZE;
            seedY[i] = rng.nextDouble() * SIZE;
            seedZ[i] = rng.nextDouble() * SIZE;
            brightness[i] = 0.4F + rng.nextFloat() * 0.6F;
        }
    }

    private SpeedStreaks() {
    }

    @SubscribeEvent
    // draws the speed lines while the ship is going fast, runs after particles
    public static void render(RenderLevelStageEvent event) {
        if(event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Spaceship spaceship = minecraft.player == null ? null : SpaceshipRider.shipOf(minecraft.player);

        if(spaceship == null) {
            return;
        }

        Vec3 velocity = spaceship.getDeltaMovement();
        float speed = (float) velocity.length();
        float topSpeed = (float)spaceship.getMaxSpaceSpeed();
        // 0 at 20% of top speed, 1 at full speed
        // landing level > 0 = ship is landing, no streaks then
        float strength = Mth.clamp((speed - topSpeed * MIN_SPEED) / (topSpeed * (1.0F-MIN_SPEED)), 0.0F, 1.0F);

        if(strength <= 0.0F || spaceship.getLandingLevel() > 0.0F) return;

        // smoothstep written out by hand (same as smoothstep(0,1,strength))
        strength = strength * strength * (3.0F - 2.0F * strength);

        // hyper = super speed level, makes streaks bluer, longer and adds more of them
        float hyperLevel=Mth.clamp(ShipEffects.frame(spaceship, event.getPartialTick()).superLevel(), 0.0F, 1.0F);
        float[] head = blend(HEAD_COLOR, HEAD_HYPER, hyperLevel);
        float[] tail = blend(TAIL_COLOR, TAIL_HYPER, hyperLevel);
        int visibleCount = BASE_COUNT+Math.round((COUNT - BASE_COUNT) * hyperLevel);

        Vec3 camPos = event.getCamera().getPosition();
        Vec3 shipOff = spaceship.getPosition(event.getPartialTick()).subtract(camPos);
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        // lightning render type = glowy translucent stuff with no texture, got the idea from how LightningBoltRenderer draws
        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());

        Vector3f direction = new Vector3f((float) (velocity.x / speed), (float) (velocity.y / speed), (float)(velocity.z / speed));
        float length = speed*LENGTH_PER_SPEED * (1.0F + HYPER_LENGTH * hyperLevel);

        for(int i = 0; i < visibleCount; i++) {
            // streak positions are relative to the camera. wrap() keeps them inside a box around you and they slide past as you move (camera * FLOW)
            float wrapX = wrap(seedX[i] - camPos.x * FLOW);
            float wrapY = wrap(seedY[i] - camPos.y * FLOW);
            float wrapZ = wrap(seedZ[i] - camPos.z * FLOW);

            // too close to the camera = giant streak in your face, skip
            // squared distances so no sqrt
            if(wrapX * wrapX + wrapY * wrapY + wrapZ * wrapZ < CAMERA_CLEARANCE_SQR) {
                continue;
            }

            float shipDx = wrapX - (float)shipOff.x;
            float shipDy = wrapY - (float) shipOff.y;
            float shipDz = wrapZ - (float)shipOff.z;
            // system.out.println("shipDz " + shipDz);


            if (shipDx * shipDx + shipDy * shipDy + shipDz * shipDz < SHIP_CLEARANCE_SQR){
                continue;
            }

            // fade near the box border so streaks dont pop in and out
            float edgeDist = Math.max(Math.abs(wrapX),Math.max(Math.abs(wrapY), Math.abs(wrapZ))) / (float) (SIZE * 0.5D);
            float alpha = MAX_ALPHA * (1.0F + HYPER_ALPHA * hyperLevel)*strength * brightness[i] * (1.0F - Mth.clamp((edgeDist - EDGE_START) / (1.0F-EDGE_START), 0.0F, 1.0F));

            alpha = Math.min(alpha, 1.0F);

            if (alpha <= 0.01F){
                continue;
            }

            Vector3f headPoint = new Vector3f(wrapX, wrapY, wrapZ);
            // side = direction x headPoint, so the ribbon always faces the camera (billboard thing)
            Vector3f sideVec= direction.cross(headPoint, new Vector3f());

            // streak points right at the camera, cross product is ~0 and normalize would explode
            if (sideVec.lengthSquared() < 1.0E-6F){
                continue;
            }

            sideVec.normalize(WIDTH * (0.6F + brightness[i]));
            Vector3f tailPoint = new Vector3f(direction).mul(length).add(headPoint);

            quad(consumer, pose, headPoint, tailPoint, sideVec, alpha, head, tail);
        }
        buffers.endBatch(RenderType.lightning());
    }

    // quad is written twice, second time reversed, so you see it from both sides (no culling for this render type but better safe)
    // tail alpha is 0 so the streak fades out
    private static void quad(VertexConsumer consumer, Matrix4f pose, Vector3f head, Vector3f tail, Vector3f side,
                             float alpha, float[] headColor, float[] tailColor) {
        float tailOffX=side.x*TAIL_TAPER;
        float tailOffY = side.y*TAIL_TAPER;
        float tailOffZ = side.z * TAIL_TAPER;
        corner(consumer, pose, head.x - side.x,head.y - side.y, head.z - side.z, headColor, alpha);
        corner(consumer, pose, head.x + side.x, head.y + side.y, head.z + side.z, headColor, alpha);
        corner(consumer, pose, tail.x + tailOffX, tail.y + tailOffY, tail.z + tailOffZ, tailColor, 0.0F);
        corner(consumer,pose, tail.x - tailOffX, tail.y - tailOffY, tail.z - tailOffZ, tailColor, 0.0F);

        corner(consumer, pose, tail.x - tailOffX, tail.y - tailOffY, tail.z - tailOffZ, tailColor, 0.0F);
        corner(consumer, pose, tail.x + tailOffX, tail.y + tailOffY, tail.z + tailOffZ, tailColor, 0.0F);
        corner(consumer, pose, head.x + side.x, head.y + side.y, head.z + side.z,headColor, alpha);
        corner(consumer, pose, head.x - side.x, head.y-side.y, head.z - side.z, headColor, alpha);
    }

    private static void corner(VertexConsumer consumer, Matrix4f pose, float xValue, float yValue, float zValue, float[] color, float alpha){
        consumer.vertex(pose, xValue, yValue, zValue).color(color[0], color[1], color[2], alpha).endVertex();
    }
    private static float[] blend(float[] fromValues, float[] toValues, float amount){
        return new float[]{
                Mth.lerp(amount, fromValues[0], toValues[0]),
                Mth.lerp(amount, fromValues[1], toValues[1]),
                Mth.lerp(amount, fromValues[2], toValues[2])
        };
    }

    // wraps offset into -SIZE/2..SIZE/2, the floor(x + 0.5) part is what centers it on 0
    private static float wrap(double offset) {
        return (float) (offset-SIZE * Math.floor(offset / SIZE + 0.5D));
    }
}
