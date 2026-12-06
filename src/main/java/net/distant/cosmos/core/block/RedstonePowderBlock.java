package net.distant.cosmos.core.block;

import net.distant.cosmos.core.registry.CosmosParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RedstonePowderBlock extends FallingBlock {
    private static final VoxelShape FALLING_COLLISION_SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, (double)0.9F, 1.0D);

    public RedstonePowderBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        if (pRandom.nextFloat() < 0.5f) {

            double X = pPos.getX() + pRandom.nextDouble();
            double Y = pPos.getY() + 0.1;
            double Z = pPos.getZ() + pRandom.nextDouble();

            pLevel.addParticle(CosmosParticles.REDSTONE_FALL.get(), X, Y, Z, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public VoxelShape getCollisionShape(BlockState pState, BlockGetter pGetter, BlockPos pPos, CollisionContext pContext) {
        if (pContext instanceof EntityCollisionContext entitycollisioncontext) {
            Entity entity = entitycollisioncontext.getEntity();
            if (entity != null) {
                if (entity.fallDistance > 2.5F) {
                    return FALLING_COLLISION_SHAPE;
                }

                boolean flag = entity instanceof FallingBlockEntity;
                if (flag || canEntityWalkOnRedstonePowder(entity) && pContext.isAbove(Shapes.block(), pPos, false) && !pContext.isDescending()) {
                    return super.getCollisionShape(pState, pGetter, pPos, pContext);
                }
            }
        }

        return Shapes.empty();
    }

    public static boolean canEntityWalkOnRedstonePowder(Entity pEntity) {
        if (pEntity.getType().is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS)) {
            return true;
        }
        if (pEntity instanceof FallingBlockEntity) {
            return true;
        }
        if (pEntity instanceof Player player) {
            return player.isSprinting();
        }

        return false;
    }

    @Override
    public VoxelShape getVisualShape(BlockState pState, BlockGetter pGetter, BlockPos pPos, CollisionContext pContext) {
        return Shapes.empty();
    }

    // prevents the player from being able to look into the ground
    @Override
    public VoxelShape getOcclusionShape(BlockState pState, BlockGetter pGetter, BlockPos pPos) {
        return Shapes.empty();
    }

    @Override
    public boolean skipRendering(BlockState pState, BlockState pStateAdjacent, Direction pDirection) {
        return pStateAdjacent.is(this) ? true : super.skipRendering(pState, pStateAdjacent, pDirection);
    }

    @Override
    public void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        pEntity.makeStuckInBlock(pState, new Vec3(0.9F, 1.5D, 0.9F));

        if (!pLevel.isClientSide) {
            BlockPos eyePos = BlockPos.containing(pEntity.getEyePosition());
            boolean headInside = pLevel.getBlockState(eyePos).is(this);

            if (headInside && pEntity.tickCount % 20 == 0) {
                pEntity.hurt(pLevel.damageSources().inWall(), 1.0F);
            }
        }
    }
}