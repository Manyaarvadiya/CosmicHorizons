package net.distant.cosmos.core.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class IconButton extends AbstractWidget {

    public static final int SIZE = 20; // default size of the button
    private static final int HOVER_TINT = 0x40FFFFFF; // light overlay when hovered

    private final ResourceLocation texture;
    private final Runnable onClick;

    public IconButton(int buttonX, int buttonY, int size, ResourceLocation texture, Component message, Runnable onClick) {
        super(buttonX, buttonY, size, size, message);
        this.texture = texture;
        this.onClick = onClick;
        this.setTooltip(net.minecraft.client.gui.components.Tooltip.create(message));
    }

    public IconButton(int buttonX, int buttonY, ResourceLocation texture, Component message, Runnable onClick){
        this(buttonX, buttonY, SIZE, texture, message, onClick);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick){
        int buttonLeft = getX();
        int buttonTop = getY();
        int size = getWidth();
        graphics.blit(texture, buttonLeft, buttonTop, 0, 0, size, size, size, size);

        if (isHovered) {
            graphics.fill(buttonLeft, buttonTop, buttonLeft+size, buttonTop + size, HOVER_TINT);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        onClick.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output){
        output.add(NarratedElementType.TITLE, getMessage());
    }
}