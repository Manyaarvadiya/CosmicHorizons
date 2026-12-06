package net.distant.cosmos.mixins.suit.living;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityBodyTurnMixin {
    @ModifyVariable(method = "tickHeadTurn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float cosmos$followView(float targetYaw) {
        if ((Object) this instanceof Player player && SpaceSuitMovement.isActive(player)) {
            return player.getYRot();
        }
        return targetYaw;
    }
}
