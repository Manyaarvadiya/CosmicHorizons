package net.distant.cosmos.core.client.suit;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.distant.cosmos.core.network.suit.PlayerImpulsePacket;
import net.distant.cosmos.core.network.suit.SpaceSuitRestorePacket;
import net.distant.cosmos.core.network.suit.SpaceSuitSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class SpaceSuitClientHandlers {
    private SpaceSuitClientHandlers(){}

    public static void sync(SpaceSuitSyncPacket packet) {
        Level currentLevel = Minecraft.getInstance().level;
        if(currentLevel == null) return;
        Entity entity = currentLevel.getEntity(packet.entityId);
        if (entity == null) return;

        entity.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            suitMovement.setBodyRot(new Quaternionf(packet.rotationX, packet.rotationY, packet.rotationZ, packet.rotationW));
            suitMovement.setThrust(new Vector3f(packet.thrustX, packet.thrustY, packet.thrustZ), packet.boosting, packet.stabilizing);
        });
        if (entity instanceof Player player) SpaceSuitGeometry.refreshBox(player);
    }
    public static void restore(SpaceSuitRestorePacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        Quaternionf rotation = new Quaternionf(packet.rotationX, packet.rotationY, packet.rotationZ, packet.rotationW);

        if (!rotation.isFinite() || rotation.lengthSquared() < 1.0E-6F) return;
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            suitMovement.setBodyRotImmediate(rotation.normalize());
            suitMovement.setSwimming(packet.swimming);
            suitMovement.setProneAngle(packet.proneAngle);
            suitMovement.setCrawlOffset(new Vector3f(packet.crawlX, packet.crawlY, packet.crawlZ));

            suitMovement.setLive(true);
        });
        SpaceSuitInputState.setSwimming(packet.swimming);
        SpaceSuitGeometry.refreshBox(player);
    }
    public static void impulse(PlayerImpulsePacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        Vec3 velocityBeforeImpulse = player.getDeltaMovement();
        Vec3 velocityAfterImpulse = velocityBeforeImpulse.add(packet.impulseX, packet.impulseY, packet.impulseZ);
        double speedLimit = Math.max(velocityBeforeImpulse.length(), packet.impulseCap);
        if (velocityAfterImpulse.length() > speedLimit) velocityAfterImpulse = velocityAfterImpulse.scale(speedLimit / velocityAfterImpulse.length());
        player.setDeltaMovement(velocityAfterImpulse);
    }
}
