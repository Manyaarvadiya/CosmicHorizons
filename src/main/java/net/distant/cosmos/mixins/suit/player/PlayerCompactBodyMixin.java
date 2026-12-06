package net.distant.cosmos.mixins.suit.player;

import net.distant.cosmos.core.suit.SpaceSuitBody;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerCompactBodyMixin implements SpaceSuitBody {
    @Unique private static final EntityDimensions COSMOS$COMPACT =
            EntityDimensions.scalable(SpaceSuitGeometry.COMPACT_SIZE, SpaceSuitGeometry.STANDING_HEIGHT);
    @Unique private boolean cosmos$compact;

    @Override
    public boolean cosmos$isCompact() {
        return this.cosmos$compact;
    }

    @Override
    public void cosmos$setCompact(boolean compact) {
        this.cosmos$compact = compact;
    }

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable=true)
    private void cosmos$compactDimensions(Pose poseEntry, CallbackInfoReturnable<EntityDimensions> callbackInfoReturnable){
        if(this.cosmos$compact) callbackInfoReturnable.setReturnValue(COSMOS$COMPACT);
    }

    @Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
    private void cosmos$freeEdges(Vec3 movement, MoverType moverType, CallbackInfoReturnable<Vec3> callbackInfoReturnable){
        if (this.cosmos$compact){
            callbackInfoReturnable.setReturnValue(movement);
        }
    }

    @Inject(method = "getStandingEyeHeight", at = @At("RETURN"), cancellable = true)
    private void cosmos$compactEyeHeight(Pose poseEntry, EntityDimensions dimensions, CallbackInfoReturnable<Float> callbackInfoReturnable){
        if (this.cosmos$compact){
            callbackInfoReturnable.setReturnValue(SpaceSuitGeometry.COMPACT_EYE);
        }
    }
}
