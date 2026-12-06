package net.distant.cosmos.core.block;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import net.distant.cosmos.core.registry.CosmosBlockEntities;

// holds every pole that stands in this block (up to 16, one per 4x4 cell) plus the cloth state of each
public class FlagBlockEntity extends BlockEntity {
    public static final int STRIPS = 20;
    private static final double FIXED_DT = 1.0 / 250.0;

    public static class Pole {
        public final int u;
        public final int v;
        public int rotation;
        public boolean hasBanner;
        public DyeColor color = DyeColor.WHITE;
        @Nullable
        public ListTag patterns;
        @Nullable
        private List<Pair<Holder<BannerPattern>, DyeColor>> patternCache;

        // cloth, sideways offset of every strip in pixels (client only)
        public final float[] disp = new float[STRIPS];
        public final float[] vel = new float[STRIPS];

        @Nullable
        private FlagFrame frame;
        @Nullable
        private Direction frameFacing;
        private int frameRotation;

        public Pole(int u, int v, int rotation) {
            this.u = u;
            this.v = v;
            this.rotation = rotation & 15;
        }

        public int cell() {
            return u + v * 4;
        }

        public List<Pair<Holder<BannerPattern>, DyeColor>> getPatterns() {
            if (patternCache == null) {
                patternCache = BannerBlockEntity.createPatterns(color, patterns);
            }
            return patternCache;
        }

        public FlagFrame frame(Direction facing) {
            if (frame == null || frameFacing != facing || frameRotation != rotation) {
                frame = FlagFrame.of(facing, u, v, rotation);
                frameFacing = facing;
                frameRotation = rotation;
            }
            return frame;
        }

        private ItemStack takeBanner() {
            if (!hasBanner) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = new ItemStack(BannerBlock.byColor(color).asItem());
            if (patterns != null && !patterns.isEmpty()) {
                CompoundTag data = new CompoundTag();
                data.put("Patterns", patterns.copy());
                BlockItem.setBlockEntityData(stack, BlockEntityType.BANNER, data);
            }
            hasBanner = false;
            color = DyeColor.WHITE;
            patterns = null;
            patternCache = null;
            return stack;
        }
    }

    private final List<Pole> poles = new ArrayList<>();
    private final VoxelShape[] shapes = new VoxelShape[2];
    @Nullable
    private Direction shapeFacing;

    private double lastTime = -1;
    private double accumulator;

    public FlagBlockEntity(BlockPos pos, BlockState state) {
        super(CosmosBlockEntities.FLAG.get(), pos, state);
    }

    public List<Pole> getPoles() {
        return poles;
    }

    public int poleCount() {
        return poles.size();
    }

    @Nullable
    public Pole getPole(int u, int v) {
        for (Pole pole : poles) {
            if (pole.u == u && pole.v == v) {
                return pole;
            }
        }
        return null;
    }

    public boolean hasPole(int u, int v) {
        return getPole(u, v) != null;
    }

    // the pole closest to a cell, for when you click the cloth or a gap and not the pole itself
    @Nullable
    public Pole nearestPole(int u, int v) {
        Pole best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Pole pole : poles) {
            int dist = (pole.u - u) * (pole.u - u) + (pole.v - v) * (pole.v - v);
            if (dist < bestDist) {
                bestDist = dist;
                best = pole;
            }
        }
        return best;
    }

    public void addPole(int u, int v, int rotation) {
        if (hasPole(u, v)) {
            return;
        }
        Pole pole = new Pole(u, v, rotation);
        // little bounce so placing one does not look dead
        kick(pole, 10.0f);
        poles.add(pole);
        sync();
    }

    // takes the pole out and returns its banner, or empty if it only had the default white flag
    public ItemStack removePole(Pole pole) {
        ItemStack banner = pole.takeBanner();
        poles.remove(pole);
        sync();
        return banner;
    }

    public void setBanner(Pole pole, DyeColor color, @Nullable ListTag patterns) {
        pole.hasBanner = true;
        pole.color = color;
        pole.patterns = patterns;
        pole.patternCache = null;
        kick(pole, 12.0f);
        sync();
    }

    public ItemStack takeBanner(Pole pole) {
        ItemStack stack = pole.takeBanner();
        if (!stack.isEmpty()) {
            sync();
        }
        return stack;
    }

    public void setRotation(Pole pole, int rotation) {
        pole.rotation = rotation & 15;
        sync();
    }

    private void sync() {
        clearShapes();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void clearShapes() {
        java.util.Arrays.fill(shapes, null);
    }

    // shape of one of the two blocks the poles stand in. just the poles, the cloth has no hitbox
    public VoxelShape getShape(Direction facing, boolean upper) {
        if (shapeFacing != facing) {
            clearShapes();
            shapeFacing = facing;
        }
        int index = upper ? 1 : 0;
        if (shapes[index] == null) {
            VoxelShape out = Shapes.empty();
            for (Pole pole : poles) {
                out = Shapes.or(out, FlagBlock.poleShape(facing, pole.u, pole.v, upper));
            }
            shapes[index] = out;
        }
        return shapes[index];
    }

    // --- cloth physics, client side only ---

    private static void kick(Pole pole, float strength) {
        for (int i = 1; i < STRIPS; i++) {
            pole.vel[i] += strength * i / (STRIPS - 1);
        }
    }

    // how much air there is to blow the cloth around. the cloth waves everywhere, this only makes it stronger
    public float windScale() {
        if (level == null) {
            return 0.0f;
        }
        ResourceLocation dim = level.dimension().location();
        if (dim.getNamespace().equals("minecraft")) {
            return level.dimension() == Level.OVERWORLD ? 1.0f : 0.5f;
        }
        if (dim.getPath().contains("mars")) {
            return 0.25f;
        }
        return 0.0f;
    }

    // slow turning wind with gusts: x, z, strength. only low constant frequencies in here, so it never jumps
    public double[] wind(double sec) {
        double x = worldPosition.getX();
        double z = worldPosition.getZ();
        double dir = 0.9 * Math.sin(sec * 0.11 + x * 0.021) + 0.6 * Math.sin(sec * 0.047 + z * 0.033 + 1.3) + 0.4;
        double gust = 0.55 + 0.3 * Math.sin(sec * 0.31 + x * 0.13 + z * 0.09) + 0.2 * Math.sin(sec * 0.73 + x * 0.05 - z * 0.11);
        gust = Mth.clamp(gust, 0.05, 1.2);
        return new double[]{Math.cos(dir) * gust, Math.sin(dir) * gust, gust};
    }

    // the steady waving is worked out by the renderer. this only handles disturbances: bumps, pushes and the bounce after
    // placing a pole, which ring through the cloth and die out
    public void simulate(float partialTick) {
        if (level == null || poles.isEmpty()) {
            return;
        }

        double now = level.getGameTime() + partialTick;
        if (lastTime < 0 || now < lastTime || now - lastTime > 100) {
            lastTime = now;
            return;
        }
        double dt = Math.min((now - lastTime) / 20.0, 0.1);
        lastTime = now;
        accumulator += dt;

        int steps = 0;
        while (accumulator >= FIXED_DT && steps < 40) {
            for (Pole pole : poles) {
                stepPole(pole, (float) FIXED_DT);
            }
            accumulator -= FIXED_DT;
            steps++;
        }
        if (steps == 40) {
            accumulator = 0;
        }
    }

    // the cloth as a chain of strips held out level. strip 0 is fixed to the pole, the far end is free.
    // pulling on a strip drags its neighbours, so a bump becomes a wave that runs out to the tip
    private static void stepPole(Pole pole, float dt) {
        final float pull = 5600.0f * 0.5f;
        final float visc = 30.0f;
        final float drag = 0.9f;

        float[] u = pole.disp;
        float[] v = pole.vel;
        for (int i = 1; i < STRIPS; i++) {
            float acc = -pull * (u[i] - u[i - 1]);
            if (i < STRIPS - 1) {
                acc += pull * (u[i + 1] - u[i]);
            }
            float neighbours = 0.5f * (v[i - 1] + (i < STRIPS - 1 ? v[i + 1] : v[i]));
            acc -= drag * v[i] + visc * (v[i] - neighbours);
            v[i] += acc * dt;
        }
        for (int i = 1; i < STRIPS; i++) {
            u[i] = Mth.clamp(u[i] + v[i] * dt, -3.0f, 3.0f);
        }
    }

    // players and mobs brushing past push the cloth
    public void clientTick() {
        if (level == null || poles.isEmpty()) {
            return;
        }
        // nobody close, nobody to see it, skip the entity search. this runs for every flag every tick
        if (level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 40.0, false) == null) {
            return;
        }
        AABB box = new AABB(worldPosition).inflate(2.0, 3.0, 2.0);
        List<Entity> entities = level.getEntitiesOfClass(Entity.class, box, e -> !e.isSpectator());
        if (entities.isEmpty()) {
            return;
        }

        Direction facing = getBlockState().getValue(FlagBlock.FACING);
        for (Pole pole : poles) {
            FlagFrame f = pole.frame(facing);
            double[] c = f.toBlock(FlagFrame.START + FlagFrame.LENGTH / 2, 0, f.clothZ());
            double cx = worldPosition.getX() + c[0] / 16.0;
            double cy = worldPosition.getY() + c[1] / 16.0;
            double cz = worldPosition.getZ() + c[2] / 16.0;

            for (Entity e : entities) {
                Vec3 motion = e.getDeltaMovement();
                if (motion.lengthSqr() < 0.0009) {
                    continue;
                }
                double dx = e.getX() - cx;
                double dy = e.getY() + e.getBbHeight() / 2 - cy;
                double dz = e.getZ() - cz;
                double half = e.getBbWidth() / 2;

                // inside the box around the cloth? along the rod, up the cloth, and across it
                double along = dx * f.bx() + dy * f.by() + dz * f.bz();
                double up = dx * f.ux() + dy * f.uy() + dz * f.uz();
                double across = dx * f.nx() + dy * f.ny() + dz * f.nz();
                if (Math.abs(along) > FlagFrame.LENGTH / 32.0 + half + 0.3
                        || Math.abs(up) > FlagFrame.HEIGHT / 32.0 + e.getBbHeight() / 2 + 0.3
                        || Math.abs(across) > 0.5 + half) {
                    continue;
                }

                float push = (float) Mth.clamp((motion.x * f.nx() + motion.y * f.ny() + motion.z * f.nz()) * 30.0, -14.0, 14.0);
                for (int i = 1; i < STRIPS; i++) {
                    pole.vel[i] += push * i / (STRIPS - 1);
                }
            }
        }
    }

    // --- saving ---

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (Pole pole : poles) {
            CompoundTag p = new CompoundTag();
            p.putInt("U", pole.u);
            p.putInt("V", pole.v);
            p.putInt("Rotation", pole.rotation);
            p.putBoolean("HasBanner", pole.hasBanner);
            p.putInt("Color", pole.color.getId());
            if (pole.patterns != null) {
                p.put("Patterns", pole.patterns.copy());
            }
            list.add(p);
        }
        tag.put("Poles", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ListTag list = tag.getList("Poles", Tag.TAG_COMPOUND);
        List<Pole> loaded = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag p = list.getCompound(i);
            int u = Mth.clamp(p.getInt("U"), 0, 3);
            int v = Mth.clamp(p.getInt("V"), 0, 3);

            // keep the old object when there is one so the cloth does not snap on every update
            Pole pole = getPole(u, v);
            if (pole == null) {
                pole = new Pole(u, v, 0);
            }
            pole.rotation = p.getInt("Rotation") & 15;
            pole.hasBanner = p.getBoolean("HasBanner");
            pole.color = DyeColor.byId(p.getInt("Color"));
            pole.patterns = p.contains("Patterns", Tag.TAG_LIST) ? p.getList("Patterns", Tag.TAG_COMPOUND) : null;
            pole.patternCache = null;
            loaded.add(pole);
        }
        poles.clear();
        poles.addAll(loaded);
        clearShapes();
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // poles are 2 blocks tall and the cloth can reach out of the block
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3);
    }
}
