package net.distant.cosmos.mixins.weather;

import net.distant.cosmos.core.weather.NoVanillaWeather;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherMixin {

    // cancelling the whole cycle also skips the rain packets it would send to the dimension every tick
    @Inject(method = "advanceWeatherCycle", at = @At("HEAD"), cancellable = true)
    private void cosmos$noWeather(CallbackInfo callbackInfo) {
        ServerLevel serverLevel = (ServerLevel) (Object) this;
        if (!NoVanillaWeather.applies(serverLevel)) return;

        // setRainLevel sets the old value too, so nothing gets interpolated or sent
        if (serverLevel.getRainLevel(1.0f) > 0.0f) serverLevel.setRainLevel(0.0f);
        if (serverLevel.getThunderLevel(1.0f) > 0.0f) serverLevel.setThunderLevel(0.0f);
        callbackInfo.cancel();
    }
}
