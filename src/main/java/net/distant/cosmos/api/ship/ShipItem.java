package net.distant.cosmos.api.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

// so nobody has to copy SteelShipItem for their own ship, no subclass needed: new ShipItem(new Item.Properties().stacksTo(1), MY_SHIP::get, 3.2)
// the type is a supplier because registry objects arent filled yet when the item is registered
public class ShipItem extends Item {

    private final Supplier<? extends EntityType<? extends Spaceship>> shipType;
    private final double spawnDistance;

    // spawnDistance is blocks in front of the player, a bit more than half the hull length or it spawns inside you
    public ShipItem(Properties properties, Supplier<? extends EntityType<? extends Spaceship>> shipType, double spawnDistance) {
        super(properties);
        this.shipType = shipType;
        this.spawnDistance = spawnDistance;
    }

    @Override
    // server spawns the ship and uses up the item (creative keeps it), client only returns success so the arm swings
    public InteractionResultHolder<ItemStack> use(Level currentLevel, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!currentLevel.isClientSide()) {
            EntityType<? extends Spaceship> type = shipType.get();
            // create() hands back null for a disabled type, so check first and keep the item
            if (!type.isEnabled(currentLevel.enabledFeatures())) return InteractionResultHolder.fail(stack);

            ShipLauncher.launch(currentLevel, player, level -> type.create(level), spawnDistance);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(stack, currentLevel.isClientSide());
    }
}
