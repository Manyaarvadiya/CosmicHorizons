package net.distant.cosmos.mixins.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerShipMoveMixin {


    // biggest jump accepted from the pilot in one packet, way above top speed so only teleports and junk get dropped
    private static final double MAX_STEP_SQR = 224.0D * 224.0D;

    @Shadow
    public ServerPlayer player;

    @Shadow
    private Entity lastVehicle;

    @Shadow
    private double vehicleLastGoodX;

    @Shadow
    private double vehicleLastGoodY;

    @Shadow
    private double vehicleLastGoodZ;

    @Shadow
    private boolean clientVehicleIsFloating;

    @Shadow
    private int aboveGroundVehicleTickCount;

    @Inject(method = "handleMoveVehicle", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$acceptShipMove(ServerboundMoveVehiclePacket moveVehiclePacket, CallbackInfo callbackInfo) {
        PacketUtils.ensureRunningOnSameThread(moveVehiclePacket, (ServerGamePacketListenerImpl) (Object) this, this.player.serverLevel());

        Entity vehicle = this.player.getRootVehicle();

        if(!(vehicle instanceof Spaceship ship) || vehicle != this.lastVehicle || ship.getControllingPassenger() != this.player) {
            return;
        }

        if (!ship.isFlightMode()) return;

        double reportedX = moveVehiclePacket.getX();
        double reportedY = moveVehiclePacket.getY();
        double reportedZ = moveVehiclePacket.getZ();

        if(!Double.isFinite(reportedX) || !Double.isFinite(reportedY) || !Double.isFinite(reportedZ)) return;

        Vec3 reference = ship.pilotReference();
        double referenceDeltaX = reportedX - reference.x;
        double referenceDeltaY = reportedY - reference.y;
        double referenceDeltaZ=reportedZ - reference.z;
        if (referenceDeltaX * referenceDeltaX + referenceDeltaY * referenceDeltaY + referenceDeltaZ * referenceDeltaZ > MAX_STEP_SQR) return;
        ServerLevel serverLevel = this.player.serverLevel();
        ship.reserveChunks(reportedX, reportedY, reportedZ);

        if(serverLevel.hasChunkAt(BlockPos.containing(reportedX, reportedY, reportedZ))){
            ship.acceptPilotPosition(reportedX, reportedY, reportedZ, Mth.wrapDegrees(moveVehiclePacket.getYRot()), Mth.wrapDegrees(moveVehiclePacket.getXRot()));
            serverLevel.getChunkSource().move(this.player);
        } else{
            ship.holdPilotPosition(reportedX, reportedY, reportedZ);
        }

        this.vehicleLastGoodX = reportedX;
        this.vehicleLastGoodY = reportedY;
        this.vehicleLastGoodZ = reportedZ;
        this.clientVehicleIsFloating = false;
        this.aboveGroundVehicleTickCount = 0;
        callbackInfo.cancel();
    }
}
