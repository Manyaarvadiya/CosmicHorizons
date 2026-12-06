package net.distant.cosmos.core.client.physics;

import net.distant.cosmos.core.physics.BallConstants;
import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.physics.BounceMotion;
import net.distant.cosmos.core.client.render.entity.ThrownItemRenderer;
import net.distant.cosmos.core.physics.grenade.GrenadePhase;
import net.distant.cosmos.core.item.blackhole.BlackholeGrenadeItem;
import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientBallSimulation {

    private static final float THROW_POWER = 1.4f;
    private static final double MIN_THROW_SPEED = 0.2;

    private ClientBallSimulation() {}

    // creates the client physics the first time the item is seen
    public static BallPhysics ensure(ItemEntity item) {
        BallPhysics existing = BallPhysicsRegistry.clientGet(item.getId());
        if (existing != null) return existing;

        BallPhysics physics = BallPhysicsRegistry.clientGetOrCreate(item.getId());
        if (item.getItem().getItem() instanceof BlackholeGrenadeItem) physics.radius = BallConstants.RADIUS * 2f;
        startSpin(item, physics);
        return physics;
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ItemEntity item)) return;

        BallPhysicsRegistry.clientRemove(item.getId());
        ThrownItemRenderer.forget(item.getId());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event){
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if(clientLevel == null || minecraft.isPaused()) return;

        for (Map.Entry<Integer, BallPhysics> entry : BallPhysicsRegistry.clientAll().entrySet()) {
            if (!(clientLevel.getEntity(entry.getKey()) instanceof ItemEntity item) || item.isRemoved()) continue;

            tick(item, entry.getValue(), clientLevel);
        }
    }

    // uses the server physics when it exists (singleplayer) for the grenade phases
    private static void tick(ItemEntity item, BallPhysics physics, Level currentLevel) {
        BallPhysics server = BallPhysicsRegistry.get(item.getId());

        if (server != null && server.grenadePhase != GrenadePhase.NONE) {
            physics.mirror(server);
        } else if (physics.serverDriven) {
            // dedicated server, the packet is the only thing that moves it
        } else if (item.isNoGravity()) {
            holdStill(physics, server);
        } else if (item.getItem().getItem() instanceof BlastChargeItem) {
            flyCharge(item, physics);
        }else {
            BounceMotion.tick(item, physics, currentLevel);
        }
    }

    private static void holdStill(BallPhysics physics, BallPhysics server) {
        if (server != null) {
            physics.mirror(server);
        } else {
            physics.freezeRotation();
        }
    }

    private static void flyCharge(ItemEntity item, BallPhysics physics){
        Vec3 velocity = item.getDeltaMovement();
        physics.tickRotation(false, velocity.x, velocity.z);
    }

    private static void startSpin(ItemEntity item, BallPhysics physics) {
        Vec3 velocity = item.getDeltaMovement();
        double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z*velocity.z);
        if (horizontal < MIN_THROW_SPEED) return;

        physics.applyThrowSpin((float) (velocity.x / horizontal), (float) (velocity.z / horizontal), THROW_POWER);
    }
}