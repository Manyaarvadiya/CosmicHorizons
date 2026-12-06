package net.distant.cosmos.api.universe.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;

// override only what you need - the after ones follow the level render stages in order
public interface CosmosRenderer {

    default void onInit(RenderData renderData){}

    default void afterSky(RenderData renderData){}

    default void afterSolidBlocks(RenderData renderData) {}

    default void afterCutoutMippedBlocks(RenderData renderData) {}

    default void afterCutoutBlocks(RenderData renderData){}

    default void afterEntities(RenderData renderData) {}

    default void afterBlockEntities(RenderData renderData) {}

    default void afterTranslucentBlocks(RenderData renderData) {}

    default void afterTripwireBlocks(RenderData renderData) {}

    default void afterParticles(RenderData renderData) {}

    default void afterWeather(RenderData renderData) {}

    default void afterLevel(RenderData renderData) {}

    default void renderTickStart(RenderData renderData){}

    default void renderTickEnd(RenderData renderData){}

    default void beforeGui(RenderData renderData, GuiGraphics graphics) {}

    default void afterGui(RenderData renderData, GuiGraphics graphics) {}

    default void onPreRenderLivingEntity(RenderData renderData, PoseStack poseStack) {}

    default void onPostRenderLivingEntity(RenderData renderData, PoseStack poseStack) {}

    default void onReload(RenderData renderData) {}

    // live data was swapped in place, drop only what points at the old objects
    default void onEdit(RenderData renderData) {}
}