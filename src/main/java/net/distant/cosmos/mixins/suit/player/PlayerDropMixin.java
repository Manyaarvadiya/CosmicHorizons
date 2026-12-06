package net.distant.cosmos.mixins.suit.player;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.network.suit.PlayerImpulsePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerDropMixin {
    private static final double PUSH_CAP = 0.35D;

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void cosmos$dropFromBody(ItemStack droppedStack, boolean dropAround, boolean includeThrower,
                                     CallbackInfoReturnable<ItemEntity> callbackInfoReturnable) {
        ItemEntity droppedEntity = callbackInfoReturnable.getReturnValue();
        Player player = (Player) (Object) this;
        if (droppedEntity == null || dropAround) return;

        boolean suited=SpaceSuitMovement.isActive(player);

        if(!suited && !SpaceSuitMovement.isInSpace(player.level())) return;

        float pitchRadians=player.getXRot() * Mth.DEG_TO_RAD;
        float yawRadians=player.getYRot() * Mth.DEG_TO_RAD;

        Vec3 baseVelocity = new Vec3(
                -Mth.sin(yawRadians)*Mth.cos(pitchRadians) * 0.3F,
                -Mth.sin(pitchRadians) * 0.3F,
                Mth.cos(yawRadians) * Mth.cos(pitchRadians) * 0.3F);
        Vec3 throwVelocity = baseVelocity;

        if(suited){
            Vec3 randomSpread = droppedEntity.getDeltaMovement().subtract(baseVelocity);
            Vec3 eyePosition = player.getEyePosition();
            throwVelocity = SpaceSuitGeometry.toWorld(player, baseVelocity.x, baseVelocity.y, baseVelocity.z);
            droppedEntity.setPos(eyePosition.x, eyePosition.y - 0.3D, eyePosition.z);
            droppedEntity.setDeltaMovement(throwVelocity.add(randomSpread));
        }
        // newton: whatever you throw one way shoves you the other way
        // stacks only add a little on top, a full 64 is 1.25x of a single item. and the push never takes you past PUSH_CAP unless you were already faster
        if (player.level().isClientSide || player.isSpectator()) return;
        double throwMass = 1.0D + 0.25D * (droppedEntity.getItem().getCount() - 1) / 63.0D;
        if(!(player instanceof ServerPlayer serverPlayer)) return;
        Vec3 recoilImpulse = throwVelocity.scale(-0.04D * throwMass);
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                new PlayerImpulsePacket(recoilImpulse.x, recoilImpulse.y, recoilImpulse.z, PUSH_CAP));
    }
}
