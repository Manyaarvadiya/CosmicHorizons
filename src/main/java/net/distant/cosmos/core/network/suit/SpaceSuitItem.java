package net.distant.cosmos.core.network.suit;

import net.distant.cosmos.core.client.model.SpaceSuitModelFactory;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;


public abstract class SpaceSuitItem extends ArmorItem {

    private static final ArmorMaterial SPACE_SUIT_MATERIAL = new ArmorMaterial() {
        private static final int[] DURABILITY  = {13, 15, 16, 11};
        private static final int[] DEFENSE = {2, 5, 6, 2};

        // iron numbers from vanilla (x15 durability, 2/5/6/2 defense)
        @Override public int getDurabilityForType(ArmorItem.Type type) { return DURABILITY[type.getSlot().getIndex()] * 15; }
        @Override public int getDefenseForType(ArmorItem.Type type)    { return DEFENSE[type.getSlot().getIndex()]; }
        @Override public int getEnchantmentValue() { return 9; }
        // leather sound, couldnt be bothered to make a custom one
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        // nothing repairs it yet
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(); }
        @Override public String getName()                              { return "space_suit"; }
        @Override public float getToughness()                          { return 0f; }
        @Override public float getKnockbackResistance() { return 0f; }
    };

    public SpaceSuitItem(ArmorItem.Type type, Item.Properties properties) {
        super(SPACE_SUIT_MATERIAL,type, properties);
    }


    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer){
        consumer.accept(new IClientItemExtensions(){
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity living, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> defaultModel) {
                return SpaceSuitModelFactory.build(SpaceSuitItem.this.getType(), living, defaultModel);
            }
        });
    }

    public static final class Helmet extends SpaceSuitItem {
        public Helmet() { super(ArmorItem.Type.HELMET, new Item.Properties()); }
    }

    public static final class Chestplate extends SpaceSuitItem {
        public Chestplate() { super(ArmorItem.Type.CHESTPLATE, new Item.Properties()); }
    }

    public static final class Leggings extends SpaceSuitItem {
        public Leggings() { super(ArmorItem.Type.LEGGINGS,new Item.Properties()); }
    }

    public static final class Boots extends SpaceSuitItem {
        public Boots(){ super(ArmorItem.Type.BOOTS, new Item.Properties()); }
    }
}