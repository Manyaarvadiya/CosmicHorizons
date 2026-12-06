package net.distant.cosmos.core.client.render.universe.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.shard.Shard;

public final class PolygonOffset {

    private PolygonOffset() {}


    public static void enable(float factor,float units) {
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(factor, units);
    }

    // draw with the offset on, off again after even if the render throws
    public static void render(Shard shard, float factor, float units) {
        enable(factor, units);
        try {
            SoulRenderer.render(shard);
        } finally {
            disable();
        }
    }

    public static void disable(){
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
    }
}
