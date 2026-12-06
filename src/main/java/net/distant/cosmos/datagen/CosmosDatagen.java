package net.distant.cosmos.datagen;

import net.distant.cosmos.CosmosMod;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CosmosDatagen {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var packOutput = generator.getPackOutput();
        var lookupProvider = event.getLookupProvider();
        var fileHelper = event.getExistingFileHelper();

        // server
        generator.addProvider(event.includeServer(), new CosmosBlockTagsProvider(packOutput, lookupProvider, fileHelper));
        generator.addProvider(event.includeServer(), new CosmosLootTableProvider(packOutput));
        generator.addProvider(event.includeServer(), new CosmosRecipeProvider(packOutput));

        // client
        generator.addProvider(event.includeClient(), new CosmosBlockStateProvider(packOutput, fileHelper));
        generator.addProvider(event.includeClient(), new CosmosItemModelProvider(packOutput, fileHelper));
    }
}