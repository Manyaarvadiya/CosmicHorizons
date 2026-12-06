package net.distant.cosmos.core.event.suit;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;


// cancels out-of-world damage in dimensions that belong to a star system
@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VoidDamageCancelationEvent {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) return;

        String dimensionId  = event.getEntity().level().dimension().location().toString();

        // no void damage in dimensions that are a starscape, so you dont die falling through space
        // now uses same function in cosmos
        StarScape foundScape  = Cosmos.findStarScapeByDimension(dimensionId);
        if (foundScape != null) {
            event.setCanceled(true);
        }
    }
}