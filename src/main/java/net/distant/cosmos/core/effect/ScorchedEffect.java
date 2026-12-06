package net.distant.cosmos.core.effect;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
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
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Collections;
import java.util.List;

public class ScorchedEffect extends MobEffect {

    // 2 hearts every second
    public static final float DAMAGE = 4.0F;
    public static final int HIT_EVERY = 20;
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(CosmosMod.MODID, "scorched"));

    public ScorchedEffect() {
        super(MobEffectCategory.HARMFUL, 0xd9541e);
    }

    public static boolean shouldBurn(Player player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) return false;
        return insideStar(player);
    }

    // only the space dimension has stars in it. box is the star model cube, rotated like PlanetEntry does it
    public static boolean insideStar(Player player) {
        if (!SpaceSuitMovement.isInSpace(player.level())) return false;
        StarScape ss = Cosmos.findStarScapeByDimension(player.level().dimension().location().toString());
        if (ss == null) return false;

        Vector3f playerPosition = player.position().toVector3f();
        for (Star star : ss.stars()) {
            float half = star.model.scale / 2.0F;
            if (half <= 0.0F) continue;

            // cheap sphere check first, the invert is the slow part
            if (playerPosition.distanceSquared(star.model.position) > 3.15F * half * half) continue;

            Vector3f third = star.model.position;
            Vector3f rot = star.model.rotation;
            Matrix4f box = new Matrix4f().translation(third.x, third.y, third.z)
                    .rotateY((float) Math.toRadians(-rot.y))
                    .rotateX((float) Math.toRadians(rot.x))
                    .rotateZ((float) Math.toRadians(-rot.z))
                    .scale(half);
            Vector4f l = box.invert().transform(new Vector4f(playerPosition.x, playerPosition.y, playerPosition.z, 1.0F));
            if (Math.abs(l.x) <= 1.0F && Math.abs(l.y) <= 1.0F && Math.abs(l.z) <= 1.0F) return true;
        }
        return false;
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amp) {
        return true;
    }


    // runs every tick. fire is only for show (ScorchedEvents cancels the vanilla fire damage), the real damage is the hit once a second
    @Override
    public void applyEffectTick(LivingEntity entity, int amp) {
        if (entity.level().isClientSide) return;
        if (!(entity instanceof Player p) || !shouldBurn(p)) return;

        if(p.getRemainingFireTicks() < 40) p.setRemainingFireTicks(40);
        if (p.tickCount % HIT_EVERY != 0) return;

        DamageSource damageSource = new DamageSource(p.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE));
        p.invulnerableTime = 0;
        p.hurt(damageSource, DAMAGE);
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }
}
