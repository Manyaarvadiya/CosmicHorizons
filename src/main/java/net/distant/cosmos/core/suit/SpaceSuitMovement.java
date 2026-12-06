package net.distant.cosmos.core.suit;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.network.suit.SpaceSuitItem;
import net.distant.cosmos.core.network.suit.SpaceSuitInputPacket;
import net.distant.cosmos.core.network.suit.SpaceSuitSyncPacket;
import net.distant.cosmos.mixins.accessor.ServerGamePacketListenerImplAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// rules for the spacesuit shared by client and server: when the suit counts as active, how rotation input from the client is validated
// and the per tick housekeeping that stops the server from rejecting zero gravity movement.
public class SpaceSuitMovement {
    // swim flag is smuggled in the quat length (x2) so there is no extra packet field
    private static final float SWIM_FLAG_SCALE = 2.0F;
    private static final float SWIM_FLAG_THRESHOLD = 2.0F;

    private static final double PICKUP_RANGE = 1.3D;
    private static final double PICKUP_RANGE_Y = SpaceSuitGeometry.STANDING_HEIGHT * 0.5D + 0.5D;
    private static final EquipmentSlot[] SUIT_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<ResourceKey<Level>, Boolean> SPACE_CACHE = new ConcurrentHashMap<>();

    // cache gets cleared when Cosmos.stamp() changes
    private static volatile long spaceStamp = Long.MIN_VALUE;

    public static boolean isWearingFullSuit(Player player) {
        for (EquipmentSlot slot : SUIT_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);

            if (!(stack.getItem() instanceof SpaceSuitItem)) return false;
        }
        return true;
    }
    // cached per dimension. The cache is dropped whenever Cosmos.stamp() changes, so changes to the universe data are picked up without a restart
    public static boolean isInSpace(Level currentLevel) {
        long stamp = Cosmos.stamp();

        if(stamp != spaceStamp){
            SPACE_CACHE.clear();
            spaceStamp = stamp;
        }
        return SPACE_CACHE.computeIfAbsent(currentLevel.dimension(), SpaceSuitMovement::computeInSpace);
    }
    private static boolean computeInSpace(ResourceKey<Level> dimension) {
        String dimensionId = dimension.location().toString();

        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);
        return starScape != null && dimensionId.equals(starScape.dimensionId);
    }
    // client side. between the old dimension and the ship showing up the player has no vehicle, this stops the suit kicking in
    private static boolean awaitingShip(Player player) {
        return player.level().isClientSide && player.getVehicle() == null && ShipHandoff.isHolding();
    }
    // the suit only takes over movement with a complete set equipped, inside a space dimension, and while the player is not seated, gliding, flying or waiting for a ship
    public static boolean isActive(Player player) {
        if (player.isPassenger() || player.isSpectator() || player.isFallFlying() || awaitingShip(player)) return false;

        if (player.getAbilities().flying) return false;
        return isWearingFullSuit(player) && isInSpace(player.level());
    }
    // like isActive, but also true while the capability reports that it is releasing, so the view can finish its transition out of suit mode
    public static boolean isViewActive(Player player) {
        if (player.isPassenger() || awaitingShip(player)) return false;
        return isActive(player) || player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> suitMovement.isReleasing())
                .orElse(false);
    }
    public static void release(Player player){
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            suitMovement.setSwimming(false);

            suitMovement.setProneAngle(0.0F);
            suitMovement.setBodyRotImmediate(new Quaternionf());
        });
    }
    public static void setSwimming(SpaceSuitMovementCapability suitMovement, boolean swimming, Quaternionf bodyRot) {
        if (swimming && !suitMovement.isSwimming() && suitMovement.getProneAngle() == 0.0F) {
            // remembers the crawl offset at the moment swimming starts
            Quaternionf horizon = SpaceSuitGeometry.getHorizonRot(suitMovement, new Quaternionf(bodyRot).normalize());

            suitMovement.setCrawlOffset(new Vector3f(0.0F, SpaceSuitGeometry.CRAWL_DROP, 0.0F).rotate(horizon));
        }
        suitMovement.setSwimming(swimming);
    }
    public static void collectNearby(Player player) {
        if (player.level().isClientSide || player.getHealth() <= 0.0F || player.isSpectator()) return;

        Vec3 center = player.position().add(SpaceSuitGeometry.getBodyCenter(player, 1.0F));

        AABB pickupBox = new AABB(
                center.x - PICKUP_RANGE, center.y - PICKUP_RANGE_Y, center.z-PICKUP_RANGE,
                center.x + PICKUP_RANGE, center.y + PICKUP_RANGE_Y, center.z + PICKUP_RANGE);
        for(Entity entity : player.level().getEntities(player, pickupBox)){
            if(!entity.isRemoved()){
                // vanilla pickup uses the vanilla aabb which is a tiny cube now, so we call playerTouch by hand
                entity.playerTouch(player);
            }
        }
    }
    // the swimming flag travels inside the rotation: scaling by two makes the squared length four, which is above SWIM_FLAG_THRESHOLD when decoded in applyRotation
    public static Quaternionf encodeInput(Quaternionf rotation, boolean swimming){
        float flagScale = swimming ? SWIM_FLAG_SCALE : 1.0F;
        return new Quaternionf(rotation.x * flagScale, rotation.y * flagScale, rotation.z * flagScale, rotation.w * flagScale);
    }
    // server side handling of an input packet. Non finite values, a near zero length or a suit that is not active all count as no input at all
    public static void applyRotation(ServerPlayer player, SpaceSuitInputPacket input) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            Quaternionf rotation = new Quaternionf(input.rotationX, input.rotationY, input.rotationZ, input.rotationW);

            float lenSq = rotation.lengthSquared();
            boolean valid = input.active
                    && isActive(player)
                    && Float.isFinite(lenSq)
                    && lenSq > 1.0E-6F;
            setSwimming(suitMovement, valid && lenSq > SWIM_FLAG_THRESHOLD, rotation);

            suitMovement.setProneAngle(suitMovement.isSwimming() ? SpaceSuitGeometry.PRONE_ANGLE : 0.0F);
            suitMovement.setBodyRot(valid ? rotation.normalize() : new Quaternionf());
            suitMovement.setThrust(valid ? new Vector3f(input.thrustX, input.thrustY, input.thrustZ) : new Vector3f(),
                    valid && input.boosting, valid && input.stabilizing);
            // box has to be rebuilt every time the rotation changes
            SpaceSuitGeometry.refreshBox(player);

            CosmosNetworkHandler.INSTANCE.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new SpaceSuitSyncPacket(player.getId(), suitMovement.getBodyRot(), suitMovement.getThrust(), suitMovement.isBoosting(), suitMovement.isStabilizing()));
        });
    }
    public static void tick(ServerPlayer player){
        if (!isActive(player)) return;

        player.fallDistance = 0.0F;

        // resets the above ground counter so the server doesnt kick for flying
        ((ServerGamePacketListenerImplAccessor) player.connection).cosmos$setAboveGroundTickCount(0);
    }
}
