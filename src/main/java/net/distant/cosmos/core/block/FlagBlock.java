package net.distant.cosmos.core.block;

import net.distant.cosmos.core.registry.CosmosBlockEntities;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

// flag pole with a 4x4 base. a face of the block is a 4x4 grid of cells and every cell can hold one pole,
// so up to 16 poles share one block. the cloth is drawn by FlagRenderer
public class FlagBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    // cell of the pole that was placed last (u + 4 * v). the real list lives in the block entity, this is
    // only here so the block has a sensible shape before the block entity exists
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, 15);

    // item tag that carries the banner of one pole, written when you pick a flag block and read when it is placed
    public static final String BANNER_TAG = "FlagBanner";

    private static final VoxelShape[][][] POLE_SHAPES = buildPoleShapes();

    public FlagBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(1.0f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(CELL, 5));
    }

    // surface space -> block space, all in pixels. a and b run along the surface, d goes out of it.
    // up/down use x,z. north/south use x,y. east/west use z,y. null facing is plain xyz
    public static double[] toBlock(Direction facing, double a, double b, double d) {
        if (facing == null) {
            return new double[]{a, b, d};
        }
        return switch (facing) {
            case UP -> new double[]{a, d, b};
            case DOWN -> new double[]{a, 16 - d, b};
            case NORTH -> new double[]{a, b, 16 - d};
            case SOUTH -> new double[]{a, b, d};
            case EAST -> new double[]{d, b, a};
            case WEST -> new double[]{16 - d, b, a};
        };
    }

    // a box given in the lower block's pixels, cut down to the block it is for. the pole is 2 blocks long, the second half
    // sits in the block in front of the first one
    private static VoxelShape partBox(Direction f, boolean upper, double[] p, double[] q) {
        double sx = upper ? 16.0 * f.getStepX() : 0;
        double sy = upper ? 16.0 * f.getStepY() : 0;
        double sz = upper ? 16.0 * f.getStepZ() : 0;
        double x0 = Mth.clamp(Math.min(p[0], q[0]) - sx, 0, 16);
        double y0 = Mth.clamp(Math.min(p[1], q[1]) - sy, 0, 16);
        double z0 = Mth.clamp(Math.min(p[2], q[2]) - sz, 0, 16);
        double x1 = Mth.clamp(Math.max(p[0], q[0]) - sx, 0, 16);
        double y1 = Mth.clamp(Math.max(p[1], q[1]) - sy, 0, 16);
        double z1 = Mth.clamp(Math.max(p[2], q[2]) - sz, 0, 16);
        if (x1 - x0 < 0.001 || y1 - y0 < 0.001 || z1 - z0 < 0.001) {
            return Shapes.empty();
        }
        return Block.box(x0, y0, z0, x1, y1, z1);
    }

    private static VoxelShape faceBox(Direction f, boolean upper, double a0, double b0, double d0, double a1, double b1, double d1) {
        return partBox(f, upper, toBlock(f, a0, b0, d0), toBlock(f, a1, b1, d1));
    }

    // base and pole of one cell, for the lower block (base + first half) or the upper one (second half)
    public static VoxelShape poleShape(Direction f, int u, int v, boolean upper) {
        return POLE_SHAPES[upper ? 1 : 0][f.ordinal()][u + v * 4];
    }

    private static VoxelShape[][][] buildPoleShapes() {
        VoxelShape[][][] out = new VoxelShape[2][6][16];
        for (Direction f : Direction.values()) {
            for (int u = 0; u < 4; u++) {
                for (int v = 0; v < 4; v++) {
                    double a = u * 4;
                    double b = v * 4;
                    out[0][f.ordinal()][u + v * 4] = Shapes.or(
                            faceBox(f, false, a, b, 0, a + 4, b + 4, 2),
                            faceBox(f, false, a + 1, b + 1, 2, a + 3, b + 3, 16));
                    out[1][f.ordinal()][u + v * 4] = faceBox(f, true, a + 1, b + 1, 16, a + 3, b + 3, 32);
                }
            }
        }
        return out;
    }

    // which cell of the surface a point (relative to the block, in blocks) is over
    private static int[] cellOf(Direction face, Vec3 local) {
        double a;
        double b;
        switch (face.getAxis()) {
            case Y -> {
                a = local.x * 16;
                b = local.z * 16;
            }
            case X -> {
                a = local.z * 16;
                b = local.y * 16;
            }
            default -> {
                a = local.x * 16;
                b = local.y * 16;
            }
        }
        return new int[]{Mth.clamp((int) Math.floor(a / 4.0), 0, 3), Mth.clamp((int) Math.floor(b / 4.0), 0, 3)};
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (level.getBlockEntity(pos) instanceof FlagBlockEntity flag && flag.poleCount() > 0) {
            return flag.getShape(facing, false);
        }
        return poleShape(facing, state.getValue(CELL) & 3, state.getValue(CELL) >> 2, false);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // pole and cloth are both drawn by the block entity renderer
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    // clicking the same face again, next to an existing pole, adds another pole to this block
    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(this.asItem()) || context.getClickedFace() != state.getValue(FACING)) {
            return false;
        }
        BlockPos pos = context.getClickedPos();
        int[] cell = cellOf(context.getClickedFace(), context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
        return context.getLevel().getBlockEntity(pos) instanceof FlagBlockEntity flag && !flag.hasPole(cell[0], cell[1]);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockPos pos = context.getClickedPos();

        BlockState state = this.defaultBlockState().setValue(FACING, face);
        if (!state.canSurvive(context.getLevel(), pos)) {
            return null;
        }

        int[] cell = cellOf(face, context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));

        BlockState existing = context.getLevel().getBlockState(pos);
        if (!existing.is(this)) {
            // the pole is 2 blocks long, the other half needs room
            BlockPos upperPos = pos.relative(face);
            if (!context.getLevel().isInWorldBounds(upperPos) || !context.getLevel().getBlockState(upperPos).canBeReplaced()) {
                return null;
            }
        }
        if (existing.is(this)) {
            if (existing.getValue(FACING) != face) {
                return null;
            }
            if (context.getLevel().getBlockEntity(pos) instanceof FlagBlockEntity flag && flag.hasPole(cell[0], cell[1])) {
                return null;
            }
        }

        return state.setValue(CELL, cell[0] + cell[1] * 4);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level.getBlockEntity(pos) instanceof FlagBlockEntity flag) {
            int cell = state.getValue(CELL);
            // same 16 step rotation the standing banner uses
            int rotation = placer == null ? 0 : Mth.floor((double) ((180.0F + placer.getYRot()) * 16.0F / 360.0F) + 0.5D) & 15;
            flag.addPole(cell & 3, cell >> 2, rotation);

            CompoundTag banner = stack.getTagElement(BANNER_TAG);
            FlagBlockEntity.Pole placed = flag.getPole(cell & 3, cell >> 2);
            if (banner != null && placed != null) {
                ListTag patterns = banner.contains("Patterns", Tag.TAG_LIST) ? banner.getList("Patterns", Tag.TAG_COMPOUND).copy() : null;
                flag.setBanner(placed, DyeColor.byId(banner.getInt("Color")), patterns);
            }

            Direction facing = state.getValue(FACING);
            BlockPos upperPos = pos.relative(facing);
            if (!level.getBlockState(upperPos).is(CosmosBlocks.FLAG_TOP.get())) {
                level.setBlock(upperPos, CosmosBlocks.FLAG_TOP.get().defaultBlockState().setValue(FlagTopBlock.FACING, facing), 3);
            }
        }
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        if (dir == facing.getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        // the second half of the pole is gone, so is the pole
        if (dir == facing && !level.isClientSide() && !neighbor.is(CosmosBlocks.FLAG_TOP.get())) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    // where the player's ray hit, pushed a hair into the block. hits on the side of a base land exactly on the edge of its cell,
    // this makes sure the cell that is picked is the one the pole is in
    public static Vec3 hitLocal(Player player, Vec3 hit, BlockPos pos) {
        Vec3 inside = hit.add(player.getViewVector(1.0F).scale(0.02));
        return inside.subtract(pos.getX(), pos.getY(), pos.getZ());
    }

    @Nullable
    private static FlagBlockEntity.Pole poleAt(FlagBlockEntity flag, BlockState state, Vec3 local) {
        int[] cell = cellOf(state.getValue(FACING), local);
        return flag.nearestPole(cell[0], cell[1]);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return interact(level, pos, state, player, hand, hitLocal(player, hit.getLocation(), pos));
    }

    // right click on any part of the flag, lower or upper block. lowerPos is always the block that holds the poles.
    // hitLocal is relative to the block that was clicked, the sideways position is the same in both
    public static InteractionResult interact(Level level, BlockPos lowerPos, BlockState lowerState, Player player, InteractionHand hand, Vec3 hitLocal) {
        ItemStack held = player.getItemInHand(hand);
        boolean banner = held.getItem() instanceof BannerItem;
        boolean takeOff = held.isEmpty() && player.isShiftKeyDown();
        if (!banner && !takeOff) {
            return InteractionResult.PASS;
        }

        if (!(level.getBlockEntity(lowerPos) instanceof FlagBlockEntity flag)) {
            return InteractionResult.PASS;
        }
        FlagBlockEntity.Pole pole = poleAt(flag, lowerState, hitLocal);
        if (pole == null) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return banner || pole.hasBanner ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        if (banner) {
            BannerItem item = (BannerItem) held.getItem();
            CompoundTag data = BlockItem.getBlockEntityData(held);
            ListTag patterns = null;
            if (data != null && data.contains("Patterns", Tag.TAG_LIST)) {
                patterns = data.getList("Patterns", Tag.TAG_COMPOUND).copy();
            }

            ItemStack old = flag.takeBanner(pole);
            flag.setBanner(pole, item.getColor(), patterns);

            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            giveBack(player, old);
            level.playSound(null, lowerPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            return InteractionResult.CONSUME;
        }

        // shift + empty hand takes the banner off again
        ItemStack old = flag.takeBanner(pole);
        if (old.isEmpty()) {
            return InteractionResult.PASS;
        }
        giveBack(player, old);
        level.playSound(null, lowerPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
        return InteractionResult.CONSUME;
    }

    private static void giveBack(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // the pole the player is looking at, found by shooting the view ray at the pole boxes of both blocks. no dependence on which block
    // was clicked, so lower half, upper half and the client / server picks all land on the same pole
    @Nullable
    private static FlagBlockEntity.Pole pickPole(Player player, BlockPos lowerPos, BlockState lowerState, FlagBlockEntity flag) {
        Direction facing = lowerState.getValue(FACING);
        BlockPos upperPos = lowerPos.relative(facing);
        Vec3 from = player.getEyePosition(1.0F);
        Vec3 dir = player.getViewVector(1.0F);
        Vec3 to = from.add(dir.scale(8.0));

        FlagBlockEntity.Pole best = null;
        double bestDist = Double.MAX_VALUE;
        for (FlagBlockEntity.Pole pole : flag.getPoles()) {
            double dist = Math.min(
                    rayDistance(poleShape(facing, pole.u, pole.v, false), lowerPos, from, to),
                    rayDistance(poleShape(facing, pole.u, pole.v, true), upperPos, from, to));
            if (dist < bestDist) {
                bestDist = dist;
                best = pole;
            }
        }
        if (best != null) {
            return best;
        }

        // the ray missed everything (server turned a hair since the click), take the pole whose middle is closest to the ray
        double nearest = Double.MAX_VALUE;
        for (FlagBlockEntity.Pole pole : flag.getPoles()) {
            double[] mid = toBlock(facing, pole.u * 4 + 2, pole.v * 4 + 2, 16);
            Vec3 center = new Vec3(lowerPos.getX() + mid[0] / 16.0, lowerPos.getY() + mid[1] / 16.0, lowerPos.getZ() + mid[2] / 16.0);
            double along = Mth.clamp(center.subtract(from).dot(dir), 0.0, 8.0);
            double dist = center.distanceToSqr(from.add(dir.scale(along)));
            if (dist < nearest) {
                nearest = dist;
                best = pole;
            }
        }
        return best;
    }

    private static double rayDistance(VoxelShape shape, BlockPos pos, Vec3 from, Vec3 to) {
        BlockHitResult hit = shape.clip(from, to, pos);
        return hit == null ? Double.MAX_VALUE : hit.getLocation().distanceToSqr(from);
    }

    // breaking any part of a flag (either block) takes out only the pole you are looking at. the last pole takes both blocks.
    // the client only plays the break sound and particles, the server does the actual removal and the block updates come back from it
    public static boolean breakTargeted(Level level, BlockPos lowerPos, Player player) {
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!(lowerState.getBlock() instanceof FlagBlock) || !(level.getBlockEntity(lowerPos) instanceof FlagBlockEntity flag) || flag.poleCount() == 0) {
            return false;
        }

        // the default onDestroyedByPlayer does this, we skip that one so the sound has to be played here
        lowerState.getBlock().playerWillDestroy(level, lowerPos, lowerState, player);
        if (level.isClientSide) {
            return true;
        }

        FlagBlockEntity.Pole target = pickPole(player, lowerPos, lowerState, flag);
        if (target == null) {
            target = flag.getPoles().get(0);
        }

        ItemStack banner = flag.removePole(target);
        if (!player.getAbilities().instabuild) {
            Block.popResource(level, lowerPos, new ItemStack(CosmosBlocks.FLAG.get().asItem()));
            if (!banner.isEmpty()) {
                Block.popResource(level, lowerPos, banner);
            }
        }

        if (flag.poleCount() > 0) {
            level.setBlock(lowerPos, lowerState.setValue(CELL, flag.getPoles().get(0).cell()), 3);
            // forge tells the client a block without a block entity is gone before onDestroyedByPlayer even runs, and the top
            // half has none. wich left the client thinking the top was air and the other poles could not be hit from up there
            if (player instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundBlockUpdatePacket(level, lowerPos.relative(lowerState.getValue(FACING))));
            }
        } else {
            // the top block goes with it (onRemove). taking the top first would make this block drop itself as well
            level.removeBlock(lowerPos, false);
        }
        return true;
    }

    // what ctrl + middle click gives: a flag that carries the banner of the pole you point at, placing it puts that banner back on
    public static ItemStack cloneFor(BlockGetter level, BlockPos lowerPos, BlockPos clickedPos, HitResult target, Player player) {
        ItemStack stack = new ItemStack(CosmosBlocks.FLAG.get().asItem());
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!(lowerState.getBlock() instanceof FlagBlock) || !(level.getBlockEntity(lowerPos) instanceof FlagBlockEntity flag) || !(target instanceof BlockHitResult hit)) {
            return stack;
        }
        FlagBlockEntity.Pole pole = poleAt(flag, lowerState, hitLocal(player, hit.getLocation(), clickedPos));
        if (pole == null || !pole.hasBanner) {
            return stack;
        }
        CompoundTag banner = new CompoundTag();
        banner.putInt("Color", pole.color.getId());
        if (pole.patterns != null && !pole.patterns.isEmpty()) {
            banner.put("Patterns", pole.patterns.copy());
        }
        stack.getOrCreateTag().put(BANNER_TAG, banner);
        return stack;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (breakTargeted(level, pos, player)) {
            // already handled, including the drops
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos upperPos = pos.relative(state.getValue(FACING));
            if (level.getBlockState(upperPos).is(CosmosBlocks.FLAG_TOP.get())) {
                level.removeBlock(upperPos, false);
            }
        }
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof FlagBlockEntity flag) {
            // the loot table gives one flag, the rest and every banner are dropped here
            for (int i = 1; i < flag.poleCount(); i++) {
                Block.popResource(level, pos, new ItemStack(this.asItem()));
            }
            for (FlagBlockEntity.Pole pole : flag.getPoles()) {
                ItemStack banner = flag.takeBanner(pole);
                if (!banner.isEmpty()) {
                    Block.popResource(level, pos, banner);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return cloneFor(level, pos, pos, target, player);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlagBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide || type != CosmosBlockEntities.FLAG.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<FlagBlockEntity>) (l, p, s, flag) -> flag.clientTick();
    }
}
