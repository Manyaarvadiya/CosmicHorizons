package net.distant.cosmos.core.item.marshmallow;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

public class MarshmallowItem extends Item {

    public MarshmallowItem(Properties properties) {
        super(properties.food(new FoodProperties.Builder().nutrition(2).saturationMod(0.5f).alwaysEat().build()));
    }
}
