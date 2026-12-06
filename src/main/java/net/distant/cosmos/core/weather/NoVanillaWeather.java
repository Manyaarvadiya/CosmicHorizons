package net.distant.cosmos.core.weather;

import net.distant.cosmos.CosmosMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// vanilla rain / snow / thunder follow the overworld into every other dimension (they share its level data), so mars and the moon got snow layers, well not anymore
// the mixin stops the weather cycle in these dimensions, this class says which ones and blocks /weather there
@Mod.EventBusSubscriber
public final class NoVanillaWeather {

    private NoVanillaWeather() {}

    // everything in the cosmos namespace - mars, moon, the star systems, universe
    public static boolean applies(Level level) {
        return level.dimension().location().getNamespace().equals(CosmosMod.MODID);
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        var nodes = event.getParseResults().getContext().getNodes();
        if(nodes.isEmpty() || !nodes.get(0).getNode().getName().equals("weather")) return;

        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (!applies(source.getLevel())) return;
        source.sendFailure(Component.literal("No weather commands in space."));
        event.setCanceled(true);
    }
}
