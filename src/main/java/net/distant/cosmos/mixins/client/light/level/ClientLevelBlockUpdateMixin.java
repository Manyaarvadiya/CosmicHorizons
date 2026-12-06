package net.distant.cosmos.mixins.client.light.level;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelBlockUpdateMixin {

    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void cosmos$sunBlockChanged(BlockPos position, BlockState oldState, BlockState newState, int updateFlags, CallbackInfo callbackInfo) {
        SunLighting.blockChanged((ClientLevel) (Object) this, position, oldState, newState);
    }
}
