package net.distant.cosmos.core.client.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import static net.distant.cosmos.core.weather.WeatherMath.TAU_F;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
// client data of a single storm - debris pieces, block palette, ground color and lean
final class StormVisual {

    // the palette is the list of block colours the funnel is made of, it gets resampled every
    // PALETTE_INTERVAL ticks and DECAY / DROP_BELOW age the old blocks out of it
    private static final float LEAN = 0.06f;
    private static final float BOW = 0.02f; // slow side to side bow of the funnel
    private static final float BOW_RATE = 0.004f;

    private static final float TILT_MIN = 0.03f;
    private static final float TILT_MAX = 0.1f; // biggest random tilt of the funnel
    private static final int PALETTE_SIZE = 16;
    private static final int PALETTE_INTERVAL = 20;

    private static final int SAMPLES_PER_FUNNEL = 6;

    private static final int PROBE_DEPTH = 6;

    private static final int SEED_BOOST = 8;
    private static final float DECAY = 0.85f; // how fast old blocks fade out of the palette
    private static final float DROP_BELOW = 0.15f;

    private static final float RIP_WEIGHT = 2.5f;

    private static final double SAMPLE_SPREAD = 2.2;

    private static final float GROUND_EASE = 0.04f;
    private static final float GROUND_GRIT = 0.2f; // how much dust color is mixed into the ground color
    private static final float GROUND_DARK = 0.8f;
    private static final double GROUND_LIFT = 3.0;
    private static final Vector3f DUST = new Vector3f(0.34f, 0.29f, 0.24f);

    private static final Map<Integer, StormVisual> VISUALS = new HashMap<>();

    // one flying block - orbit, phase, spin, rise, size, tumble, which block it picks and wobble
    // piece = one flying block, numbers are rolled once from a seeded random so every client sees the same debris
    record Piece(float orbit, float phase, float spin, float rise, float size, float tumbleX, float tumbleY, int pick, float turns, float wobble) {}

    final Vector3f lean = new Vector3f();
    private final Vector3f tilt = new Vector3f();
    private final Vector3f trail = new Vector3f();
    final boolean[] touched = new boolean[StormType.MAX_FUNNELS]; // if the funnel already did its touchdown effects
    final int[] shock = new int[StormType.MAX_FUNNELS]; // age of the touchdown wave - -1 means none
    final StormType type;
    final int variant;
    final Piece[][] pieces;
    final BlockState[][] shown; // block each piece is showing right now
    final int[][] laps; // lap each piece is on - it draws a new block every lap
    final Vector3f[] ground; // smoothed ground color per funnel

    private final Vector3f[] groundTarget;
    private final boolean[] groundSeen;
    private final Map<BlockState, Float> weights = new HashMap<>(); // how common each block is around the storm
    private BlockState[] palette = {Blocks.DIRT.defaultBlockState()};
    private float[] cumulative = {1f}; // running total of the weights for drawing
    private boolean leaning;
    private boolean seeded; // if the palette has real blocks yet
    private long paletteTime = Long.MIN_VALUE;


    // seeded by storm id so the debris looks the same after a reload and when the storm gets recreated
    private StormVisual(StormEntity storm) {
        type = storm.type();
        variant = storm.variant();
        int funnelTotal = storm.funnelCount();

        pieces = new Piece[funnelTotal][];
        shown = new BlockState[funnelTotal][];
        laps=new int[funnelTotal][];
        ground = new Vector3f[funnelTotal];
        groundTarget = new Vector3f[funnelTotal];
        groundSeen = new boolean[funnelTotal];
        Arrays.fill(shock, -1);
        float tiltAngle = StormLife.unit(storm.getId(), 0, 11) * TAU_F;
        float tiltAmt = TILT_MIN + StormLife.unit(storm.getId(), 0, 12)*(TILT_MAX - TILT_MIN);
        tilt.set(Mth.cos(tiltAngle) * tiltAmt, 0f, Mth.sin(tiltAngle) * tiltAmt);

        for (int funnelIndex = 0; funnelIndex < funnelTotal; funnelIndex++) {
            int debris = storm.funnelType(funnelIndex).debris();
            pieces[funnelIndex] = new Piece[debris];
            shown[funnelIndex] = new BlockState[debris];
            laps[funnelIndex] = new int[debris];
            ground[funnelIndex] = new Vector3f(DUST);
            groundTarget[funnelIndex] = new Vector3f(DUST);

            Arrays.fill(laps[funnelIndex], -1);
            Random debrisRng = new Random(storm.getId() * 31L + funnelIndex);
            for(int i = 0; i < debris; i++) {
                // rand * rand skews it to small pieces, a few big ones
                float size = 0.8f + debrisRng.nextFloat() * debrisRng.nextFloat() * 2.2f;

                pieces[funnelIndex][i] = new Piece(
                        0.9f + debrisRng.nextFloat() * 0.6f,
                        debrisRng.nextFloat(),
                        0.6f + debrisRng.nextFloat() * 0.4f,
                        (0.0025f + debrisRng.nextFloat() * 0.0035f) / (0.7f+size*0.3f),
                        size,
                        (1.2f + debrisRng.nextFloat() * 3f) / (0.6f + size * 0.4f),
                        (1.2f + debrisRng.nextFloat() * 3f) / (0.6f + size * 0.4f),
                        debrisRng.nextInt(1 << 16),
                        0.3f + debrisRng.nextFloat() * 0.6f,
                        debrisRng.nextFloat() * TAU_F);
            }
        }
    }

    // rebuilds the visual if the storm type or variant changed, otherwise keeps the old one
    static StormVisual of(StormEntity storm) {
        StormVisual visual = VISUALS.get(storm.getId());
        if(visual == null || visual.type != storm.type() || visual.variant != storm.variant()) {
            visual = new StormVisual(storm);
            VISUALS.put(storm.getId(), visual);
        }
        return visual;
    }

    static List<StormEntity> active(ClientLevel clientLevel) {
        List<StormEntity> storms = new ArrayList<>();
        for (Entity entity : clientLevel.entitiesForRendering()) if (entity instanceof StormEntity storm && storm.ready()) storms.add(storm);
        return storms;
    }

    // drops the data of storms that are gone
    static void retain(List<StormEntity> storms) {
        Set<Integer> alive = new HashSet<>();
        for (StormEntity storm : storms) alive.add(storm.getId());
        VISUALS.keySet().retainAll(alive);
    }

    static void clear() {
        VISUALS.clear();
    }

    // adds the blocks the server ripped to every palette
    static void feed(int[] states) {
        for (StormVisual visual : VISUALS.values()) {
            for (int packedStateId : states){
                BlockState blockState = Block.stateById(packedStateId);

                if (usable(blockState)) visual.add(blockState, RIP_WEIGHT);
            }
            visual.rebuild();
        }
    }

    // lean = trail behind the movement + fixed tilt + slow bow, lerped so it doesnt snap. ground color also eases here
    void follow(StormEntity storm) {
        double moveX = storm.getX() - storm.xo;
        double moveZ = storm.getZ() - storm.zo;
        double moveLen = WeatherMath.horizontalDistance(moveX, moveZ);

        if (moveLen > 1.0E-4) trail.set((float) (-moveX / moveLen * LEAN), 0f, (float) (-moveZ / moveLen * LEAN));

        float phase = storm.tickCount * BOW_RATE + storm.getId() * 1.7f;
        Vector3f target = new Vector3f(trail).add(tilt).add(Mth.cos(phase) * BOW, 0f, Mth.sin(phase) * BOW);
        if (leaning) lean.lerp(target, 0.03f);
        else lean.set(target);
        leaning = true;

        for (int funnelIndex=0; funnelIndex < ground.length; funnelIndex++) ground[funnelIndex].lerp(groundTarget[funnelIndex], GROUND_EASE);
    }
    boolean seeded() {
        return seeded;
    }

    // picks a block weighted by how common it is around the storm
    // cumulative weights + a linear scan, palette is max 16 so no need for binary search
    BlockState draw(float roll) {
        float target = Mth.clamp(roll, 0f, 0.9999f) * cumulative[cumulative.length - 1];
        for (int i = 0; i < cumulative.length; i++) if (target < cumulative[i]) return palette[i];
        return palette[palette.length - 1];
    }

    // updates the palette and the ground color from the blocks under the funnels
    void refresh(ClientLevel clientLevel, StormEntity storm, long currentGameTime) {
        if (currentGameTime - paletteTime < PALETTE_INTERVAL) return;
        paletteTime = currentGameTime;
        RandomSource random = clientLevel.getRandom();

        for (Map.Entry<BlockState, Float> entry : weights.entrySet()) entry.setValue(entry.getValue() * DECAY);
        weights.values().removeIf(weight -> weight < DROP_BELOW);
        for (int funnelIndex = 0; funnelIndex < storm.funnelCount(); funnelIndex++) {
            Vec3 funnelGroundPoint = storm.funnelBase(funnelIndex, 0f);
            double spread = storm.funnelType(funnelIndex).core() * SAMPLE_SPREAD;
            int samples = seeded ? SAMPLES_PER_FUNNEL : SAMPLES_PER_FUNNEL * SEED_BOOST;
            for (int i = 0; i < samples; i++) sample(clientLevel, random, funnelGroundPoint, spread);

            tone(clientLevel, funnelIndex, funnelGroundPoint);
        }
        rebuild();
    }

    private void tone(ClientLevel clientLevel, int funnelIndex, Vec3 funnelGroundPoint) {
        int packedRgb = StormGround.tone(clientLevel, funnelGroundPoint.x, funnelGroundPoint.y + GROUND_LIFT, funnelGroundPoint.z);
        if (packedRgb == 0) return;
        float red = (packedRgb >> 16 & 255) / 255f;
        float green = (packedRgb >> 8 & 255) / 255f;

        float blue = (packedRgb & 255) / 255f;
        groundTarget[funnelIndex].set(Mth.lerp(GROUND_GRIT, red, DUST.x) * GROUND_DARK, Mth.lerp(GROUND_GRIT, green, DUST.y) * GROUND_DARK, Mth.lerp(GROUND_GRIT, blue, DUST.z) * GROUND_DARK);
        if (groundSeen[funnelIndex]) return;
        groundSeen[funnelIndex] = true;
        ground[funnelIndex].set(groundTarget[funnelIndex]);
    }

    private void sample(ClientLevel clientLevel, RandomSource random, Vec3 funnelGroundPoint, double spread) {
        double angle = random.nextDouble() * Math.PI*2.0;
        double distance=Math.sqrt(random.nextDouble())*spread;
        int xValue = Mth.floor(funnelGroundPoint.x + Math.cos(angle) * distance);
        int zValue = Mth.floor(funnelGroundPoint.z + Math.sin(angle) * distance);
        if (!clientLevel.hasChunk(xValue >> 4, zValue >> 4)) return;

        int surfaceY = clientLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, xValue, zValue) - 1;
        float pick = random.nextFloat();
        // cubed so it mostly samples the surface and only rarely digs down
        int columnDepth = (int) (pick * pick * pick*PROBE_DEPTH);
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();

        for (int probeStep = columnDepth; probeStep >= 0; probeStep--) {
            BlockState blockState = clientLevel.getBlockState(position.set(xValue, surfaceY - probeStep, zValue));
            if (!usable(blockState)) continue;
            add(blockState, 1f);
            return;
        }
    }

    private void add(BlockState blockState, float amount) {
        weights.merge(blockState, amount, Float::sum);
    }

    // sorts by weight, keeps the top 16 and builds the running total for draw()
    // allocates new arrays every rebuild, only every 20 ticks
    private void rebuild() {
        if (weights.isEmpty()) return;
        seeded = true;

        List<Map.Entry<BlockState, Float>> entries = new ArrayList<>(weights.entrySet());
        entries.sort((first, second) -> Float.compare(second.getValue(), first.getValue()));
        int size = Math.min(PALETTE_SIZE, entries.size());
        palette = new BlockState[size];
        cumulative = new float[size];

        float total = 0f;
        for (int i = 0; i < size; i++) {
            palette[i] = entries.get(i).getKey();
            total += entries.get(i).getValue();
            cumulative[i] = total;
        }
    }

    private static boolean usable(BlockState blockState) {
        return !blockState.isAir() && blockState.getFluidState().isEmpty() && !blockState.hasBlockEntity() && blockState.getRenderShape() == RenderShape.MODEL;
    }
}
