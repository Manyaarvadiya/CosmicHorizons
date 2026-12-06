package net.distant.cosmos.core.item.marshmallow;

import net.distant.cosmos.core.registry.CosmosItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class RoastingStickItem extends Item {


    public RoastingStickItem(Properties properties){
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("cosmos.marshmallow.roasting_stick.desc").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        for (int i = 0; i < player.getInventory().getContainerSize(); i++){
            ItemStack slot = player.getInventory().getItem(i);
            if (slot.is(CosmosItems.MARSHMALLOW.get())) {
                slot.shrink(1);
                ItemStack stickWithMarshmallow = new ItemStack(CosmosItems.MARSHMALLOW_ON_A_STICK.get());
                player.setItemInHand(hand, stickWithMarshmallow);
                return InteractionResultHolder.sidedSuccess(stickWithMarshmallow, level.isClientSide());
            }
        }

        return InteractionResultHolder.fail(held);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.CROSSBOW;
    }
}
