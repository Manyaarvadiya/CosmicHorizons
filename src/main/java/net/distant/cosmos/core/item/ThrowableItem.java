package net.distant.cosmos.core.item;

import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.client.render.item.base.LazyItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;


import java.util.function.Consumer;
import java.util.function.Supplier;


public abstract class ThrowableItem extends Item {

    // throw numbers are feel based, 1.4 is a bit stronger than a snowball
    private static final float THROW_POWER = 1.4f;
    private static final float THROW_ARC = 0.15f;
    // private static final double SPAWN_DISTANCE = 0.75;
    private static final double SPAWN_DISTANCE = 0.6;
    private static final int PICKUP_DELAY_TICKS = 20;

    protected ThrowableItem(Properties properties){
        super(properties);
    }

    protected abstract ItemEntity createEntity(Level level, Vec3 position, ItemStack stack);

    protected abstract Supplier<? extends BlockEntityWithoutLevelRenderer> rendererFactory();


    @Override
    // right click: server throws it, creative doesnt use up the item. client just returns success so the arm swings
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand){
        ItemStack heldStack=player.getItemInHand(hand);

        if(!level.isClientSide()){
            throwItem(level, player, heldStack);
            if (!player.getAbilities().instabuild) heldStack.shrink(1);
        }


        return InteractionResultHolder.sidedSuccess(heldStack, level.isClientSide());
    }

    @Override
    // renderer gets made lazily through LazyItemRenderer, the model stuff isnt ready yet when items register
    public void initializeClient(Consumer<IClientItemExtensions> consumer){
        consumer.accept(new LazyItemRenderer(rendererFactory()));
    }

    // spawns a real ItemEntity in front of the eyes, the physics (bouncing, sticking, whatever) comes from the behavior classes later
    private void throwItem(Level currentLevel, Player player, ItemStack heldStack) {
        Vec3 lookDirection = player.getLookAngle();
        double horizontalLookLength = Math.sqrt(lookDirection.x * lookDirection.x + lookDirection.z*lookDirection.z);

        Vec3 spawnPosition = player.getEyePosition().add(lookDirection.scale(SPAWN_DISTANCE));
        ItemEntity thrown = createEntity(currentLevel, spawnPosition, heldStack.copyWithCount(1));
        // look direction * power plus a small upward arc that scales with how horizontal you look, so looking straight up doesnt add extra lift
        thrown.setDeltaMovement(
                lookDirection.x * THROW_POWER,
                lookDirection.y * THROW_POWER + horizontalLookLength * THROW_ARC,
                lookDirection.z*THROW_POWER);
        thrown.setPickUpDelay(PICKUP_DELAY_TICKS);
        currentLevel.addFreshEntity(thrown);

        // makes the physics object right away and gives it a spin based on the throw direction
        BallPhysicsRegistry.getOrCreate(thrown.getId())
                .applyThrowSpin((float) lookDirection.x, (float) lookDirection.z, THROW_POWER);

        // pitch formula is the one vanilla uses for snowballs
        currentLevel.playSound(null,player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS,
                0.5f, 0.4f / (currentLevel.random.nextFloat()*0.4f + 0.8f));
    }
}
