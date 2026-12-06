package net.distant.cosmos.core.event.suit;

import net.distant.cosmos.core.effect.ScorchedEffect;
import net.distant.cosmos.core.registry.CosmosEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ScorchedEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event){
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer serverPlayer)) return;

        boolean alreadyScorched = serverPlayer.hasEffect(CosmosEffects.SCORCHED.get());
        if(ScorchedEffect.shouldBurn(serverPlayer)) {
            if(!alreadyScorched) {
                serverPlayer.addEffect(new MobEffectInstance(CosmosEffects.SCORCHED.get(), MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
            }
        }else if(alreadyScorched){
            serverPlayer.removeEffect(CosmosEffects.SCORCHED.get());
        }
    }

    // while scorched the vanilla burning damage is dropped, otherwise it adds on top of the 2 hearts and can steal the death message
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player victimPlayer) || victimPlayer.level().isClientSide) return;
        if (!victimPlayer.hasEffect(CosmosEffects.SCORCHED.get())) return;
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) event.setCanceled(true);
    }
}
