package net.distant.cosmos.core.client.physics;

import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StuckChargeClientEvents {

    private static final double HOLD_TOLERANCE_SQ = 1e-10;

    private static final Map<Integer, Vec3> ANCHORS = new HashMap<>();

    private StuckChargeClientEvents() {}

    @SubscribeEvent
    // keeps the stuck charges from jittering by pinning them to where they were first seen
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;

        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel == null) {
            ANCHORS.clear();
            return;
        }

        ANCHORS.keySet().removeIf(anchoredEntityId -> !isStuck(clientLevel.getEntity(anchoredEntityId)));

        for (Entity entity : clientLevel.entitiesForRendering()){
            if (!isStuck(entity)) continue;

            ItemEntity charge = (ItemEntity) entity;
            Vec3 anchor = ANCHORS.computeIfAbsent(charge.getId(), chargeId -> charge.position());

            charge.setDeltaMovement(Vec3.ZERO);
            if (charge.position().distanceToSqr(anchor) > HOLD_TOLERANCE_SQ) {
                charge.setPos(anchor.x, anchor.y, anchor.z);
            }
        }
    }

    // a charge item with no gravity is a stuck one
    private static boolean isStuck(Entity entity) {
        return entity instanceof ItemEntity item
                && !item.isRemoved()
                && item.isNoGravity()
                && item.getItem().getItem() instanceof BlastChargeItem;
    }
}