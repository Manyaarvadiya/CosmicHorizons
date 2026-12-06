package net.distant.cosmos.core.client.render.suit;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus=Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class SpaceSuitOverlayEvents {
    // kills the dark inside-a-block screen overlay while the suit is active, vanilla one looked wrong when moving through blocks
    @SubscribeEvent
    public static void blockOverlay(RenderBlockScreenEffectEvent event){
        if(event.getOverlayType() != RenderBlockScreenEffectEvent.OverlayType.BLOCK) return;

        Player suitedPlayer = event.getPlayer();

        // only cancel if the eye isnt really buried, otherwise you would see through solid blocks
        if(!SpaceSuitMovement.isActive(suitedPlayer) || SpaceSuitCollision.isEyeBuried(suitedPlayer)) return;

        event.setCanceled(true);
    }
}
