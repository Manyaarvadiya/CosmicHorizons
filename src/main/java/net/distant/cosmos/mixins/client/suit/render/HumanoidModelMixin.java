package net.distant.cosmos.mixins.client.suit.render;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.client.suit.SpaceSuitSway;
import net.distant.cosmos.core.client.render.suit.SpaceSuitMenuState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
    private void cosmos$spaceSuitSway(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                      float netHeadYaw, float headPitch, CallbackInfo callbackInfo) {
        if(ageInTicks == 0.0F || SpaceSuitMenuState.isRendering() || !(entity instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;

        SpaceSuitSway.apply((HumanoidModel<?>) (Object) this, player, ageInTicks);
    }
}
