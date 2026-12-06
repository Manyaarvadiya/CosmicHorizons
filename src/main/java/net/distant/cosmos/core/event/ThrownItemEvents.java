package net.distant.cosmos.core.event;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.physics.PhysicsSounds;
import net.distant.cosmos.core.physics.behavior.ThrownBehavior;
import net.distant.cosmos.core.physics.behavior.ThrownBehaviors;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;


@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ThrownItemEvents {

    // pickup is custom: you have to look at the item with an empty hand and right click, because vanilla walk-over pickup doesnt fit a ball that bounces around
    private static final double PICKUP_REACH = 4.5;
    private static final double PICKUP_HITBOX_MARGIN  = 0.1;

    private ThrownItemEvents() {}

    @SubscribeEvent
    // the actual driver. every server tick (END phase) go trough all registered thrown items and run their behavior
    // entries are by entity id so we look the entity up each time and skip it if its gone
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        if(event.level.isClientSide()) return;

        Level tickedLevel = event.level;

        for(Map.Entry<Integer, BallPhysics> physicsEntry : BallPhysicsRegistry.all().entrySet()){
            if(!(tickedLevel.getEntity(physicsEntry.getKey()) instanceof ItemEntity thrownItem) || thrownItem.isRemoved()) continue;
            ThrownBehavior behavior = ThrownBehaviors.forItem(thrownItem.getItem().getItem());
            if(behavior != null) behavior.tick(thrownItem, physicsEntry.getValue(), tickedLevel);
        }
    }

    @SubscribeEvent
    // custom pickup. main hand only, empty hand only, and you must be aiming at it (see isLookingAt)
    // behavior can veto it (black hole grenade)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if(!(event.getTarget() instanceof ItemEntity thrownItem)) return;


        ThrownBehavior behavior = ThrownBehaviors.forItem(thrownItem.getItem().getItem());
        if (behavior == null) return;

        BallPhysics physics = BallPhysicsRegistry.get(thrownItem.getId());
        if (physics != null && behavior.blocksPickup(physics)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.PASS);
            return;
        }


        Player player = event.getEntity();
        if (!player.getMainHandItem().isEmpty()) return;
        if (!isLookingAt(player, thrownItem)) return;


        ItemStack stack = thrownItem.getItem();
        if (stack.isEmpty()) return;

        // pickup delay would block inventory.add / take, so clear it first
        // if the inventory is full we just cancel the click and nothing happens
        thrownItem.setNoPickUpDelay();
        if (player.getInventory().add(stack.copy())) {
            player.take(thrownItem, stack.getCount());
            thrownItem.discard();
            release(thrownItem.getId(), behavior);
            PhysicsSounds.pickup(player);
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(false));
    }


    @SubscribeEvent
    // creates the physics object + runs onJoin. server only
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ItemEntity joiningItem)) return;
        ThrownBehavior behavior = ThrownBehaviors.forItem(joiningItem.getItem().getItem());
        if (behavior == null) return;

        behavior.onJoin(joiningItem, BallPhysicsRegistry.getOrCreate(joiningItem.getId()));
    }

    @SubscribeEvent
    // gone for whatever reason (killed, unloaded, picked up): drop its physics and behavior state
    // no side check here, release only removes ids
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if(!(event.getEntity() instanceof ItemEntity leavingItem)) return;
        releaseIfThrown(leavingItem);
    }

    @SubscribeEvent
    // despawn timer ran out, same cleanup
    public static void onItemExpire(ItemExpireEvent event) {
        releaseIfThrown(event.getEntity());
    }

    // ray from the eye along the look vector against the item box (inflated a bit so its easier to hit)
    private static boolean isLookingAt(Player player, ItemEntity itemEntity) {
        Vec3 eyePos = player.getEyePosition(1.0f);
        Vec3 rayEnd = eyePos.add(player.getLookAngle().scale(PICKUP_REACH));
        AABB pickBox = itemEntity.getBoundingBox().inflate(PICKUP_HITBOX_MARGIN);
        return pickBox.clip(eyePos, rayEnd).isPresent();
    }

    private static void releaseIfThrown(ItemEntity thrownItem) {
        ThrownBehavior behavior = ThrownBehaviors.forItem(thrownItem.getItem().getItem());
        if(behavior != null) release(thrownItem.getId(), behavior);
    }


    private static void release(int itemEntityId, ThrownBehavior behavior) {
        BallPhysicsRegistry.remove(itemEntityId);
        behavior.forget(itemEntityId);
    }
}