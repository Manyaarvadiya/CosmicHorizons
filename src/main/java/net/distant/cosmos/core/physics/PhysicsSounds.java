package net.distant.cosmos.core.physics;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PhysicsSounds {

    private PhysicsSounds() {}

    // bounce sound is just the iron trapdoor sound with a random pitch, sounded closest to a metal ball. volume scales with gravity so low gravity is quieter
    public static void groundBounce(Level level, ItemEntity ballItem, double gravityScale) {
        float volume = Math.min(0.5f, 0.25f * (float) gravityScale);
        play(level, ballItem, volume, 1.2f + (float) Math.random()*0.3f);
    }

    public static void airBump(Level level, ItemEntity ballItem, double gravityScale) {
        float volume = Math.min(0.4f, 0.15f*(float) gravityScale);
        play(level, ballItem, volume, 1.4f + (float) Math.random()*0.3f);
    }

    public static void wallHit(Level level, ItemEntity ballItem){
        play(level,ballItem, 0.2f, 1.1f+(float) Math.random()*0.3f);
    }

    public static void stick(Level level,ItemEntity ballItem) {
        level.playSound(null, ballItem.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE,
                SoundSource.BLOCKS, 0.6f, 0.9f + (float) Math.random()*0.2f);
    }

    // same sound and pitch formula vanilla uses when you pick something up
    public static void pickup(Player player) {
        float pitch = (player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 1.4f + 2.0f;
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP,
                SoundSource.PLAYERS, 0.2f, pitch);
    }

    private static void play(Level level, ItemEntity ballItem, float volume, float pitch) {
        level.playSound(null, ballItem.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN,
                SoundSource.BLOCKS, volume, pitch);
    }
}
