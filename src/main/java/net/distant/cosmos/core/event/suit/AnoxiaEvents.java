package net.distant.cosmos.core.event.suit;

import net.distant.cosmos.core.effect.AnoxiaEffect;
import net.distant.cosmos.core.registry.CosmosEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class AnoxiaEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer serverPlayer)) return;

        boolean alreadyChoking = serverPlayer.hasEffect(CosmosEffects.ANOXIA.get());
        if (AnoxiaEffect.shouldChoke(serverPlayer)) {
            // infinite, only comes off when shouldChoke goes false (suit on / left space)
            if (!alreadyChoking) {
                serverPlayer.addEffect(new MobEffectInstance(CosmosEffects.ANOXIA.get(), MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
            }
        } else if (alreadyChoking) {
            serverPlayer.removeEffect(CosmosEffects.ANOXIA.get());
        }
    }
}
