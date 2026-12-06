package net.distant.cosmos.core.client.render.universe.body.pass;

public enum RenderPass {

    WORLD,
    SKY;
    public boolean isSky() {
        return this == SKY;
    }
}