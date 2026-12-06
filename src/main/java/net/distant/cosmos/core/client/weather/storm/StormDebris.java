package net.distant.cosmos.core.client.weather.storm;

import static net.distant.cosmos.core.weather.WeatherMath.TAU_F;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormShape;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
// the blocks flying around inside the funnels, client side
final class StormDebris {

    // LOD_* thins the pieces out with distance, WOBBLE and BOB are the per piece motion
    // the two hash ints are just odd numbers to scramble pick and lap, nothing special about them
    private static final double RANGE_SQR = 260.0*260.0;
    private static final float LOD_NEAR = 70f; // distance where the debris starts to thin out
    private static final float LOD_SPAN = 170f;
    private static final float LOD_CUT = 0.7f;
    private static final float LOD_GROW = 0.6f;
    private static final int MIN_PIECES = 3; // never drws fewer pieces than this
    private static final float SPAN_LIMIT = 90f;
    private static final float SPIN_RATE = 0.02f;
    private static final float MAX_SIZE = 6f;
    private static final float MIN_SIZE = 0.15f; // pieces smaller than this are skipped
    private static final float LIGHT_LIFT = 8f;
    private static final float DRAW_IN = 0.2f;
    private static final float DRAW_OUT = 0.6f;
    private static final float FLING_START = 0.7f; // share of the climb where they start flying outward
    private static final float FLING_OUT = 1f;
    private static final float WOBBLE = 0.18f;
    private static final float WOBBLE_RATE = 0.04f;
    private static final float BOB = 1.5f; // how much the pices bob up and down
    private static final float BOB_RATE = 0.06f;
    private static final int HASH_PICK = 0x9E3779B1;
    private static final int HASH_LAP = 0x85EBCA6B;

    private StormDebris() {}

    // debris only shows once the funnel is close to the ground (reach above 0.7), fades in with amount
    static void render(StormEntity storm, PoseStack poseEntry, MultiBufferSource buffers, Vec3 cameraPosition, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel clientLevel = client.level;
        if (clientLevel == null) return;

        StormVisual visual = StormVisual.of(storm);
        if (!visual.seeded()) return;
        BlockRenderDispatcher blockRenderer = client.getBlockRenderer();
        float gameTimeWithPartial = clientLevel.getGameTime() + partialTick;
        float stormAgeTicks = gameTimeWithPartial - storm.startTime();

        for (int funnelIndex = 0; funnelIndex < storm.funnelCount(); funnelIndex++) {
            StormType type = storm.funnelType(funnelIndex);
            StormLife.State life = storm.funnelState(funnelIndex, gameTimeWithPartial);
            float amount = StormLife.smooth((life.reach() - 0.7f) / 0.3f)*life.fade();
            if(amount < 0.02f) continue;

            Vec3 funnelGroundPoint = storm.funnelBase(funnelIndex, partialTick);
            double distSqr = funnelGroundPoint.distanceToSqr(cameraPosition);
            if (distSqr > RANGE_SQR) continue;

            float span = Math.min(type.height() * 0.55f, SPAN_LIMIT);

            // lod: far away you get fewer pieces but they are bigger, so it doesnt look empty
            float detail = 1f - StormLife.smooth(((float) Math.sqrt(distSqr) - LOD_NEAR) / LOD_SPAN) * LOD_CUT;
            StormVisual.Piece[] pieces = visual.pieces[funnelIndex];
            int shownCount = Math.min(pieces.length, Math.max(MIN_PIECES, Math.round(pieces.length*detail)));
            float sizeUnit = (0.6f + type.width()*0.045f) * (1f + (1f - detail) * LOD_GROW);
            int light = LevelRenderer.getLightColor(clientLevel, BlockPos.containing(funnelGroundPoint.x, funnelGroundPoint.y + LIGHT_LIFT, funnelGroundPoint.z));

            for (int i = 0; i < shownCount; i++) {
                StormVisual.Piece piece = pieces[i];
                // each piece climbs in a loop: cycle goes 0..1 then wraps. the whole part before the % is the lap
                float cycleRaw = piece.phase() + stormAgeTicks * piece.rise();
                float cycle = cycleRaw % 1f;
                // shrinks to nothing at both ends of the climb so pieces dont pop
                float edge = StormLife.smooth(Math.min(cycle * 6f, (1f - cycle)*6f));
                float size = Math.min(piece.size() * sizeUnit, MAX_SIZE) * amount*edge;
                if(size < MIN_SIZE) continue;

                // new lap = new random block from the palette, or every piece would show the same block forever
                int lap = (int) cycleRaw;
                if (visual.laps[funnelIndex][i] != lap){
                    visual.laps[funnelIndex][i] = lap;
                    visual.shown[funnelIndex][i] = visual.draw(roll(piece.pick(), lap));
                }


                float climb = cycle * span / type.height();
                float held = (1f - life.reach()) + life.reach() * climb;
                float bend = StormShape.bend(held, type.height());
                float draw = 1f + (1f - StormLife.smooth(cycle / DRAW_IN)) * DRAW_OUT;
                float fling = 1f + StormLife.smooth((cycle - FLING_START) / (1f - FLING_START)) * FLING_OUT;
                float wobble = 1f + Mth.sin(stormAgeTicks * WOBBLE_RATE+piece.wobble())*WOBBLE;
                float radius = StormShape.radius(type, climb, life.reach(), life.thin()) * piece.orbit() * draw * fling * wobble;
                // start angle from the pick (pick is 16 bits) + spin over time + turns per lap
                float angle = piece.pick() / 65536f * TAU_F + stormAgeTicks * piece.spin()*type.spin() * SPIN_RATE + cycleRaw * piece.turns() * TAU_F;
                float bob = Mth.sin(stormAgeTicks * BOB_RATE + piece.wobble()) * BOB;

                double worldX = funnelGroundPoint.x + Math.cos(angle) * radius+visual.lean.x * bend;
                double worldZ = funnelGroundPoint.z + Math.sin(angle) * radius + visual.lean.z * bend;
                Vec3 camRel = new Vec3(worldX - cameraPosition.x, funnelGroundPoint.y+1.0 + cycle*span + bob - cameraPosition.y, worldZ - cameraPosition.z);
                BlockState blockState = visual.shown[funnelIndex][i];

                poseEntry.pushPose();
                poseEntry.translate(camRel.x, camRel.y, camRel.z);
                poseEntry.mulPose(Axis.XP.rotationDegrees(stormAgeTicks * piece.tumbleX()));
                poseEntry.mulPose(Axis.YP.rotationDegrees(stormAgeTicks * piece.tumbleY()));
                poseEntry.scale(size, size, size);
                // scale first, then move back by half so the block scales around its own middle
                poseEntry.translate(-0.5f, -0.5f, -0.5f);
                blockRenderer.renderSingleBlock(blockState, poseEntry, buffers, light, OverlayTexture.NO_OVERLAY);
                poseEntry.popPose();
            }
        }
    }

    // new random 0 to 1 for a piece every lap
    // int hash for a stable random per piece and lap. constants are the usual fibonacci / murmur ones
    private static float roll(int pick, int lap) {
        int mixed = pick * HASH_PICK + lap * HASH_LAP;
        mixed ^= mixed >>> 15;
        mixed *= 0x2c1b3c6d;
        mixed ^= mixed >>> 12;
        return (mixed & 0xFFFFFF) / (float) 0x1000000;
    }
}
