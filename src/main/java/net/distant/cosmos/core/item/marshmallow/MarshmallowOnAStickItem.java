package net.distant.cosmos.core.item.marshmallow;

import net.distant.cosmos.core.client.item.marshmallow.MarshmallowOnAStickClientExtensions;
import net.distant.cosmos.core.registry.CosmosItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

// credits to sqyro for thinking of this : )
public class MarshmallowOnAStickItem extends Item {

    // fine tuned these
    public int HEAT_UNTIL_ROAST = 20;
    public int RAW_MAX_ROAST=0;
    public int TOASTED_MAX_ROAST = 40;
    public int GOOEY_MAX_ROAST = 95;
    public int GOLDEN_MAX_ROAST=99;
    public int PERFECT_MAX_ROAST = 100;
    public int CHARRED_MAX_ROAST = 180;
    public int MAX_ROAST = 200;

    public MarshmallowOnAStickItem(Properties properties) {
        super(properties.stacksTo(1).food(new FoodProperties.Builder().alwaysEat().nutrition(2).saturationMod(0.5f).build()));

        DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> {
            ItemProperties.register(this, new ResourceLocation("cosmos", "roastedness"),
                    (stack, world, entity, seed) -> {
                        if (stack.hasTag()) return stack.getTag().getInt("Roastedness") / (float) MAX_ROAST;
                        return 0f;
                    });
            return null;
        });
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new MarshmallowOnAStickClientExtensions());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag stickTag = stack.getOrCreateTag();
        int roastedness = stickTag.getInt("Roastedness");
        if(roastedness == RAW_MAX_ROAST){
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.raw").withStyle(ChatFormatting.WHITE));
        }else if(roastedness <= TOASTED_MAX_ROAST){
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.toasted").withStyle(ChatFormatting.GRAY));
        } else if (roastedness <= GOOEY_MAX_ROAST) {
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.gooey").withStyle(ChatFormatting.YELLOW));
        } else if (roastedness <= GOLDEN_MAX_ROAST) {
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.golden").withStyle(ChatFormatting.GOLD));
        } else if (roastedness <= PERFECT_MAX_ROAST) {
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.perfect").withStyle(ChatFormatting.AQUA));
        }else if(roastedness <= CHARRED_MAX_ROAST){
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.charred").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("cosmos.marshmallow.roastedness.flaming").withStyle(ChatFormatting.DARK_RED));
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        CompoundTag stickTag = stack.getTag();
        return stickTag != null && stickTag.getBoolean("isRoasting") ? UseAnim.NONE : UseAnim.EAT;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        BlockState clickedBlockState = level.getBlockState(hitResult.getBlockPos());

        CompoundTag stickTag = stack.getOrCreateTag();
        stickTag.putBoolean("isRoasting",
                (clickedBlockState.is(Blocks.CAMPFIRE) || clickedBlockState.is(Blocks.SOUL_CAMPFIRE))
                        && clickedBlockState.getValue(CampfireBlock.LIT));
        stickTag.putInt("TicksHeld", 0);

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int count) {
        CompoundTag stickTag = stack.getOrCreateTag();
        int held = stickTag.getInt("TicksHeld");
        if (held < 100) stickTag.putInt("TicksHeld", held + 1);

        if (!(entity instanceof Player player)) return;
        BlockHitResult lookingAt = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        BlockState lookedAtBlockState = level.getBlockState(lookingAt.getBlockPos());

        if (!((lookedAtBlockState.is(Blocks.CAMPFIRE) || lookedAtBlockState.is(Blocks.SOUL_CAMPFIRE)) && lookedAtBlockState.getValue(CampfireBlock.LIT)))
            return;

        int heat = stickTag.getInt("Heat");
        int roastedness = stickTag.getInt("Roastedness");

        if (heat >= HEAT_UNTIL_ROAST || roastedness > CHARRED_MAX_ROAST) {
            if (roastedness < MAX_ROAST){
                if (RandomSource.create().nextFloat() <= 0.67f)
                    stickTag.putInt("Roastedness", roastedness + 1);
            } else {
                if (!level.isClientSide) {
                    level.playSound(null, lookingAt.getBlockPos(), SoundEvents.GENERIC_BURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                    stack.shrink(1);
                }
            }
        } else {
            stickTag.putInt("Heat", heat + 1);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        stack.getOrCreateTag().putBoolean("isRoasting", false);
        stack.getOrCreateTag().putInt("TicksHeld", 0);
        super.releaseUsing(stack, level, entity, timeLeft);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        CompoundTag stickTag = stack.getOrCreateTag();
        stickTag.putInt("TicksHeld", 0);

        if (stickTag.getBoolean("isRoasting")) return stack;

        int roastedness = stickTag.getInt("Roastedness");
        if(roastedness > RAW_MAX_ROAST) {
            if (roastedness <= TOASTED_MAX_ROAST){
                entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 60, 0));
            } else if(roastedness <= GOOEY_MAX_ROAST) {
                entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 120, 0));
            } else if (roastedness <= GOLDEN_MAX_ROAST) {
                entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 300, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
            } else if(roastedness <= PERFECT_MAX_ROAST){
                entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 400, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.LUCK, 12000, 0));
            }else if (roastedness <= CHARRED_MAX_ROAST) {
                entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
            } else {
                entity.hurt(level.damageSources().inFire(), 4.0F);
                entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
            }
        }
        Player player = (Player) entity;
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemStack stick = new ItemStack(CosmosItems.ROASTING_STICK.get());
            if (!player.getInventory().add(stick)) player.drop(stick, false);
        }

        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        CompoundTag stickTag = stack.getTag();
        return stickTag != null && stickTag.getBoolean("isRoasting") ? 72000 : 16;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(entity instanceof Player player)) return;
        if (level.isClientSide) return;
        if (player.isUsingItem() && player.getUseItem() == stack) return;

        CompoundTag stickTag = stack.getOrCreateTag();
        int heat = stickTag.getInt("Heat");
        int roastedness = stickTag.getInt("Roastedness");

        if (roastedness > CHARRED_MAX_ROAST){
            if (roastedness < MAX_ROAST){
                stickTag.putInt("Roastedness", roastedness + 1);
            } else{
                level.playSound(null, player.getOnPos(), SoundEvents.GENERIC_BURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                stack.shrink(1);
            }
        }
        if (heat > 0) stickTag.putInt("Heat", heat - 1);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }
}
