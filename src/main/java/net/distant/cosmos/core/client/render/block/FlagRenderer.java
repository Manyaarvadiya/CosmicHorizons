package net.distant.cosmos.core.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.block.FlagBlock;
import net.distant.cosmos.core.block.FlagBlockEntity;
import net.distant.cosmos.core.block.FlagFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.List;

public class FlagRenderer implements BlockEntityRenderer<FlagBlockEntity> {
    private static final ResourceLocation POLE_TEXTURE = new ResourceLocation(CosmosMod.MODID, "textures/block/flag.png");

    private static final int STRIPS = FlagBlockEntity.STRIPS;
    // the cloth is one continuous mesh of rows from the pole to the tip, so it bends without any cuts. far away flags get fewer rows
    // few rows on purpose, every row gets its own light so the cloth reads blocky and not like real fabric
    private static final int ROWS_NEAR = 8;
    private static final int ROWS_MID = 6;
    private static final int ROWS_FAR = 4;

    private static final double MID_DISTANCE_SQR = 20.0 * 20.0;

    private static final double FAR_DISTANCE_SQR = 40.0 * 40.0;
    private static final float SCALE = (float) FlagFrame.CLOTH_SCALE;
    private static final Quaternionf QUARTER_TURN = Axis.ZP.rotationDegrees(90.0f);

    private static final Quaternionf NO_TURN = new Quaternionf();

    // uv boxes in pixels of the 32x32 pole texture: u0, v0, u1, v1 (same ones the json model uses)
    private static final float[] BASE_SIDE = {6, 0, 10, 2};
    private static final float[] BASE_TOP = {2, 4, 6, 8};
    private static final float[] BASE_BOTTOM = {2, 0, 6, 4};
    private static final float[] POLE_SIDE = {0, 0, 2, 30};
    private static final float[] POLE_TOP = {6, 2, 8, 4};

    // base is 6 quads, the pole above it is 5 (no bottom, it would sit on the base and flicker)
    private static final int BASE_VERTICES = 24;

    private static final int POLE_VERTICES = 20;

    private static final int FLOATS_PER_VERTEX = 8;

    // x y z u v nx ny nz of base + pole, built once per facing and cell. the pole never changes so there is no reason to redo the maths every frame
    private static final float[][][] GEOMETRY = new float[6][16][];

    // the item has its pole in the middle of the block, no cell is centred there so it gets its own mesh and a fixed cloth shape
    private static float[] itemPole;
    private static float[] itemShape;

    public FlagRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FlagBlockEntity flag, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState blockState = flag.getBlockState();
        Level level = flag.getLevel();

        if (!(blockState.getBlock() instanceof FlagBlock) || level == null) {
            return;
        }
        List<FlagBlockEntity.Pole> poles = flag.getPoles();
        int count = poles.size();
        if (count == 0) {
            return;
        }

        flag.simulate(partialTick);
        Direction facing = blockState.getValue(FlagBlock.FACING);
        double sec = (level.getGameTime() + partialTick) / 20.0;
        int rows = rowsFor(flag.getBlockPos());

        FlagFrame[] frames = new FlagFrame[count];
        Quaternionf[] turns = new Quaternionf[count];
        float[][] shapes = new float[count][];
        int[] lights = new int[count];
        long lastKey = Long.MIN_VALUE;

        int lastLight = light;
        for (int i = 0; i < count; i++) {
            FlagBlockEntity.Pole pole = poles.get(i);
            FlagFrame frame = pole.frame(facing);
            frames[i] = frame;

            turns[i] = new Quaternionf().setFromNormalized(new Matrix3f(
                    (float) frame.bx(), (float) frame.by(), (float) frame.bz(),
                    (float) frame.ux(), (float) frame.uy(), (float) frame.uz(),
                    (float) frame.nx(), (float) frame.ny(), (float) frame.nz()));
            shapes[i] = clothShape(flag, pole, frame, sec, rows);

            // the cloth usually sits in the block above the base, light it from where it actually is. most poles share a spot
            double[] mid = frame.toBlock(FlagFrame.START + FlagFrame.LENGTH / 2, 0, frame.clothZ());
            BlockPos clothPos = flag.getBlockPos().offset(
                    (int) Math.floor(mid[0] / 16.0), (int) Math.floor(mid[1] / 16.0), (int) Math.floor(mid[2] / 16.0));
            if (clothPos.asLong() != lastKey) {
                lastKey = clothPos.asLong();

                lastLight = LevelRenderer.getLightColor(level, clothPos);
            }
            lights[i] = lastLight;
        }

        // every pole of the block in one go per buffer. going pole by pole switched buffers three times for each one and every switch is a draw call,
        // with a full block of poles that was the lag
        VertexConsumer poleBuffer = buffers.getBuffer(RenderType.entityCutoutNoCull(POLE_TEXTURE));
        PoseStack.Pose last = pose.last();

        for (int i = 0; i < count; i++) {
            float[] geometry = geometry(facing, poles.get(i).cell());
            emit(poleBuffer, last, geometry, 0, BASE_VERTICES, light, overlay);
            emit(poleBuffer, last, geometry, BASE_VERTICES, POLE_VERTICES, lights[i], overlay);
        }

        VertexConsumer baseBuffer = ModelBakery.BANNER_BASE.buffer(buffers, RenderType::entitySolid);

        for (int i = 0; i < count; i++) {
            orient(pose, frames[i], turns[i]);
            clothLayer(baseBuffer, pose.last(), lights[i], overlay, 1.0f, 1.0f, 1.0f, shapes[i], rows);
            pose.popPose();
        }

        int layers = 0;
        for (FlagBlockEntity.Pole pole : poles) {
            layers = Math.max(layers, Math.min(17, pole.getPatterns().size()));
        }
        for (int layer = 0; layer < layers; layer++) {
            for (int i = 0; i < count; i++) {
                List<Pair<Holder<BannerPattern>, DyeColor>> patterns = poles.get(i).getPatterns();

                if (layer >= patterns.size()) {
                    continue;
                }
                Pair<Holder<BannerPattern>, DyeColor> entry = patterns.get(layer);

                // this version wants the registry key of the pattern, not the holder
                Material material = entry.getFirst().unwrapKey().map(Sheets::getBannerMaterial).orElse(null);

                if (material == null) {
                    continue;
                }
                float[] color = entry.getSecond().getTextureDiffuseColors();
                orient(pose, frames[i], turns[i]);
                clothLayer(material.buffer(buffers, RenderType::entityNoOutline), pose.last(), lights[i], overlay, color[0], color[1], color[2], shapes[i], rows);

                pose.popPose();
            }
        }
    }

    // the flag as an item. one pole in the middle of the block and a banner reaching out of it, no wind and no block entity.
    // layers are the banner layers (base colour first), white default flag is just the base layer in white
    public static void renderItem(PoseStack pose, MultiBufferSource buffers, int light, int overlay, List<Pair<Holder<BannerPattern>, DyeColor>> layers) {
        if (itemPole == null) {
            itemPole = buildPole(Direction.UP, 6, 6);
            itemShape = new float[ROWS_NEAR + 1];
            for (int j = 0; j <= ROWS_NEAR; j++) {
                double rowFraction = j / (double) ROWS_NEAR;

                itemShape[j] = (float) (-Math.pow(rowFraction, 1.3) * 0.5 * Math.sin(rowFraction * 5.0) / SCALE);
            }
        }
        VertexConsumer poleBuffer = buffers.getBuffer(RenderType.entityCutoutNoCull(POLE_TEXTURE));
        emit(poleBuffer, pose.last(), itemPole, 0, BASE_VERTICES + POLE_VERTICES, light, overlay);

        // same hinge height as a placed one, but over the middle of the pole (8, 8) and not over a cell. cloth runs out along +x, front is +z
        FlagFrame frame = new FlagFrame(8, FlagFrame.HINGE_DEPTH, 8, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0);

        VertexConsumer baseBuffer = ModelBakery.BANNER_BASE.buffer(buffers, RenderType::entitySolid);
        orient(pose, frame, NO_TURN);
        clothLayer(baseBuffer, pose.last(), light, overlay, 1.0f, 1.0f, 1.0f, itemShape, ROWS_NEAR);
        pose.popPose();

        for (int i = 0; i < Math.min(17, layers.size()); i++) {
            Pair<Holder<BannerPattern>, DyeColor> entry = layers.get(i);
            Material material = entry.getFirst().unwrapKey().map(Sheets::getBannerMaterial).orElse(null);
            if (material == null) {
                continue;
            }
            float[] color = entry.getSecond().getTextureDiffuseColors();

            orient(pose, frame, NO_TURN);
            clothLayer(material.buffer(buffers, RenderType::entityNoOutline), pose.last(), light, overlay, color[0], color[1], color[2], itemShape, ROWS_NEAR);
            pose.popPose();
        }
    }

    private static int rowsFor(BlockPos flagPosition) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = flagPosition.getX() + 0.5 - cam.x;
        double dy = flagPosition.getY() + 0.5 - cam.y;
        double dz = flagPosition.getZ() + 0.5 - cam.z;

        double distSqr = dx * dx + dy * dy + dz * dz;

        if (distSqr > FAR_DISTANCE_SQR) {
            return ROWS_FAR;
        }
        return distSqr > MID_DISTANCE_SQR ? ROWS_MID : ROWS_NEAR;
    }

    // leaves the pose pushed. the cloth sits on the pole, its top edge is the one on the pole and it runs out along the frame's x
    private static void orient(PoseStack pose, FlagFrame frame, Quaternionf turn) {
        pose.pushPose();
        pose.translate(frame.hx() / 16.0, frame.hy() / 16.0, frame.hz() / 16.0);
        pose.mulPose(turn);

        pose.translate(FlagFrame.START / 16.0, 0.0, frame.clothZ() / 16.0);
        pose.mulPose(QUARTER_TURN);
        pose.scale(SCALE, -SCALE, -SCALE);
    }

    // sideways offset of the cloth along its length, in model units (negative because of the flip the cloth is drawn with).
    // a wave runs from the pole out to the tip and gets bigger towards the tip, plus whatever the physics added
    private static float[] clothShape(FlagBlockEntity flag, FlagBlockEntity.Pole pole, FlagFrame frame, double sec, int rows) {
        float windScale = flag.windScale();
        double[] wind = flag.wind(sec);

        // wind pushing along the way the cloth faces bellies it out, wind from the side makes no difference
        float belly = (float) (0.6 * windScale * (wind[0] * frame.nx() + wind[1] * frame.nz()));

        // always waves a bit, more with air and gusts
        float amplitude = (float) (0.55 + 0.8 * windScale * wind[2]);
        double seed = pole.cell() * 1.7;

        float[] out = new float[rows + 1];
        for (int j = 0; j <= rows; j++) {
            double rowFraction = j / (double) rows;
            double strip = rowFraction * (STRIPS - 1);
            int lo = (int) Math.floor(strip);
            int hi = Math.min(lo + 1, STRIPS - 1);
            float frac = (float) (strip - lo);

            float disturbance = pole.disp[lo] * (1 - frac) + pole.disp[hi] * frac;

            // nothing at the pole, most at the tip. fixed speeds, only the size changes with the gusts,
            // so it can never speed up and flicker
            double envelope = Math.pow(rowFraction, 1.3);
            double w1 = Math.sin(sec * 4.0 - strip * 0.38 + seed);
            double w2 = 0.25 * Math.sin(sec * 6.5 - strip * 0.7 + seed * 2.1);

            float px = disturbance + (float) (envelope * (amplitude * (w1 + w2) + belly));
            out[j] = -px / SCALE;
        }
        return out;
    }

    // front and back of the cloth in banner model units: 20 wide (x), 40 long (y), uv rectangles as in the vanilla banner
    // texture (front at u 1..21, back at u 22..42, both from v 1 to 41)
    private static void clothLayer(VertexConsumer vertexConsumer, PoseStack.Pose last, int light, int overlay, float red, float green, float blue, float[] waveDepths, int rows) {
        final float half = 0.2f;
        final float length = 40.0f;

        for (int j = 0; j < rows; j++) {
            float y0 = j * length / rows;
            float y1 = (j + 1) * length / rows;
            float z0 = waveDepths[j];
            float z1 = waveDepths[j + 1];

            float textureV0 = (1.0f + y0) / 64.0f;
            float textureV1 = (1.0f + y1) / 64.0f;

            // normal follows the slope of the cloth so the light moves over the waves
            float slope = (z1 - z0) / (y1 - y0);
            float len = (float) Math.sqrt(1.0f + slope * slope);
            float normalY = -slope / len;
            float normalZ = 1.0f / len;

            // front (model -z, the face that ends up pointing out of the cloth)
            vertex(vertexConsumer, last, light, overlay, red, green, blue, 10, y0, z0 - half, 21.0f / 64.0f, textureV0, 0, -normalY, -normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, -10, y0, z0 - half, 1.0f / 64.0f, textureV0, 0, -normalY, -normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, -10, y1, z1 - half, 1.0f / 64.0f, textureV1, 0, -normalY, -normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, 10, y1, z1 - half, 21.0f / 64.0f, textureV1, 0, -normalY, -normalZ);

            // back (model +z), the texture runs the other way round on this side
            vertex(vertexConsumer, last, light, overlay, red, green, blue, -10, y0, z0 + half, 42.0f / 64.0f, textureV0, 0, normalY, normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, 10, y0, z0 + half, 22.0f / 64.0f, textureV0, 0, normalY, normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, 10, y1, z1 + half, 22.0f / 64.0f, textureV1, 0, normalY, normalZ);
            vertex(vertexConsumer, last, light, overlay, red, green, blue, -10, y1, z1 + half, 42.0f / 64.0f, textureV1, 0, normalY, normalZ);
        }
    }

    private static void vertex(VertexConsumer vertexConsumer, PoseStack.Pose last, int light, int overlay, float red, float green, float blue,
                               float vertexX, float vertexY, float vertexZ, float textureU, float textureV, float normalX, float normalY, float normalZ) {
        vertexConsumer.vertex(last.pose(), vertexX / 16.0f, vertexY / 16.0f, vertexZ / 16.0f)
                .color(red, green, blue, 1.0f)
                .uv(textureU, textureV)
                .overlayCoords(overlay)
                .uv2(light)
                .normal(last.normal(), normalX, normalY, normalZ)
                .endVertex();
    }

    private static void emit(VertexConsumer vertexConsumer, PoseStack.Pose last, float[] geometry, int first, int vertices, int light, int overlay) {
        Matrix4f poseMatrix = last.pose();
        Matrix3f normalMatrix = last.normal();
        for (int i = first; i < first + vertices; i++) {
            int floatOffset = i * FLOATS_PER_VERTEX;

            vertexConsumer.vertex(poseMatrix, geometry[floatOffset], geometry[floatOffset + 1], geometry[floatOffset + 2])
                    .color(255, 255, 255, 255)
                    .uv(geometry[floatOffset + 3], geometry[floatOffset + 4])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(normalMatrix, geometry[floatOffset + 5], geometry[floatOffset + 6], geometry[floatOffset + 7])
                    .endVertex();
        }
    }

    private static float[] geometry(Direction facing, int cell) {
        float[] cached = GEOMETRY[facing.ordinal()][cell];
        if (cached == null) {
            cached = buildGeometry(facing, cell & 3, cell >> 2);
            GEOMETRY[facing.ordinal()][cell] = cached;
        }
        return cached;
    }

    private static float[] buildGeometry(Direction facing, int cellColumn, int cellRow) {
        return buildPole(facing, cellColumn * 4, cellRow * 4);
    }

    // a0 / b0 is the corner of the 4x4 base on the surface, in pixels
    private static float[] buildPole(Direction facing, double a0, double b0) {
        float[] out = new float[(BASE_VERTICES + POLE_VERTICES) * FLOATS_PER_VERTEX];
        int[] cursor = {0};
        box(out, cursor, facing, a0, b0, 0, a0 + 4, b0 + 4, 2, BASE_SIDE, BASE_TOP, BASE_BOTTOM);
        box(out, cursor, facing, a0 + 1, b0 + 1, 2, a0 + 3, b0 + 3, 32, POLE_SIDE, POLE_TOP, null);
        return out;
    }

    // axis aligned cuboid in surface space (a, b along the surface, d out of it). a null bottom skips that face
    private static void box(float[] out, int[] cursor, Direction facing,
                            double a0, double b0, double d0, double a1, double b1, double d1,
                            float[] side, float[] top, float[] bottom) {
        face(out, cursor, facing, 1, 0, 0, side, a1, b0, d1, a1, b1, d1, a1, b1, d0, a1, b0, d0);

        face(out, cursor, facing, -1, 0, 0, side, a0, b1, d1, a0, b0, d1, a0, b0, d0, a0, b1, d0);
        face(out, cursor, facing, 0, 1, 0, side, a1, b1, d1, a0, b1, d1, a0, b1, d0, a1, b1, d0);
        face(out, cursor, facing, 0, -1, 0, side, a0, b0, d1, a1, b0, d1, a1, b0, d0, a0, b0, d0);
        face(out, cursor, facing, 0, 0, 1, top, a0, b0, d1, a1, b0, d1, a1, b1, d1, a0, b1, d1);
        if (bottom != null) {
            face(out, cursor, facing, 0, 0, -1, bottom, a0, b1, d0, a1, b1, d0, a1, b0, d0, a0, b0, d0);
        }
    }

    // corners = 4 triples of a, b, depth in winding order. flip two of them and the face just vanishs (backface culling)
    private static void face(float[] out, int[] cursor, Direction facing, double normalAlongA, double normalAlongB, double normalAlongDepth, float[] uvRect, double... corners) {
        double[] origin = FlagBlock.toBlock(facing, 0, 0, 0);
        double[] nTip = FlagBlock.toBlock(facing, normalAlongA, normalAlongB, normalAlongDepth);
        float normalX = (float) (nTip[0] - origin[0]);
        float normalY = (float) (nTip[1] - origin[1]);
        float normalZ = (float) (nTip[2] - origin[2]);

        float[] cornerUs = {uvRect[0], uvRect[2], uvRect[2], uvRect[0]};
        float[] cornerVs = {uvRect[1], uvRect[1], uvRect[3], uvRect[3]};
        for (int i = 0; i < 4; i++) {
            double[] blockCorner = FlagBlock.toBlock(facing, corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2]);
            int floatOffset = cursor[0]++ * FLOATS_PER_VERTEX;
            out[floatOffset] = (float) (blockCorner[0] / 16.0);

            out[floatOffset + 1] = (float) (blockCorner[1] / 16.0);
            out[floatOffset + 2] = (float) (blockCorner[2] / 16.0);
            out[floatOffset + 3] = cornerUs[i] / 32.0f;
            out[floatOffset + 4] = cornerVs[i] / 32.0f;
            out[floatOffset + 5] = normalX;

            out[floatOffset + 6] = normalY;
            out[floatOffset + 7] = normalZ;
        }
    }
}
