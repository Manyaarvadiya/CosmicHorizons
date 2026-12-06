package net.distant.cosmos.core.effect;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class AnoxiaEffect extends MobEffect {

    // 1 heart every second, so a full bar lasts about 10s
    public static final float DAMAGE = 2.0F;
    public static final int HIT_EVERY = 20;
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(CosmosMod.MODID, "anoxia"));

    public AnoxiaEffect() {
        super(MobEffectCategory.HARMFUL, 0x3b2f5c);
    }

    // true when the player should be choking right now. survival / adventure only
    // cosmos dimension = space or any planet dimension, vanilla ones are skipped inside CosmosGravity
    public static boolean shouldChoke(Player player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) return false;
        if (!CosmosGravity.isCosmosDimension(player)) return false;
        return !SpaceSuitMovement.isWearingFullSuit(player);
    }

    // effect is infinite so duration is really the entity tickCount here
    @Override
    public boolean isDurationEffectTick(int duration, int amp) {
        return duration % HIT_EVERY == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amp) {
        if (entity.level().isClientSide) return;
        if (!(entity instanceof Player p) || !shouldChoke(p)) return;

        DamageSource damageSource = new DamageSource(entity.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE));
        // other hits would eat the invulnerable frames and swallow ours
        entity.invulnerableTime = 0;
        entity.hurt(damageSource, DAMAGE);
    }

    // milk etc cant clear it, the tick handler takes it off when you get air back
    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }
}
