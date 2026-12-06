package net.distant.cosmos.core.client.gui;

import net.distant.cosmos.CosmosCompat;
import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class AddonsPanel extends AbstractWidget {

    public static final int LEFT_PADDING = 5; // where the screen puts the panel
    public static final int Y_OFFSET = -5;

    private static final int ICON_SIZE = IconButton.SIZE;
    private static final int ICON_PADDING = 2;
    private static final int HOVER_TINT=0x40808080;
    private static final int BORDER_COLOR = 0xFFA0A0A0;

    private static final String DISCORD_LINK = "https://discord.gg/q4c5JHBF3n"; // all the addons use this for now

    // every addon is an icon in the panel
    // clicking one switches to its panorama if the mod is loaded, otherwise it opens the link
    // discord has no mod id so it always opens the link
    public enum Addon {
        DISCORD("discord", "Discord", null, DISCORD_LINK),
        SPHEROMATIC("spheromatic", "Spheromatic", CosmosCompat.SPHEROMATIC_ID, DISCORD_LINK),
        EVERY_MANS_SKY("every_mans_sky", "Every Man's Sky", CosmosCompat.EMS_ID, DISCORD_LINK),
        REALIO("realio", "Realio", CosmosCompat.REALIO_ID, DISCORD_LINK),
        MAYHEM("mayhem", "Mayhem", CosmosCompat.MAYHEM_ID, DISCORD_LINK),
        TRAPPIST("trappist", "Trappist", CosmosCompat.TRAPPIST_ID, DISCORD_LINK),
        MACHINE_WORLD("machine_world", "Machine World", CosmosCompat.MACHINE_WORLD_ID, DISCORD_LINK);


        public final String icon;
        public final String title;
        public final String modId;
        public final String link;


        Addon(String icon, String title, String modId, String link) {
            this.icon = icon;
            this.title = title;
            this.modId = modId;
            this.link = link;
        }

        public boolean hasPanorama() {
            return CosmosCompat.isLoaded(modId) && PanoramaEngine.has(modId);
        }
    }

    private static final Addon[] ADDONS = Addon.values();

    public static final int WIDTH = ICON_PADDING * 2 + ICON_SIZE;
    public static final int HEIGHT = ICON_PADDING * (ADDONS.length + 1) + ADDONS.length * ICON_SIZE;

    public AddonsPanel(int panelX, int panelY) {
        super(panelX, panelY, WIDTH, HEIGHT, Component.empty());
        this.active = false; // the icons handle the clicks, not the panel
    }

    public static int rowY(int panelY, int index) {
        return panelY + ICON_PADDING + index * (ICON_SIZE+ICON_PADDING);
    }

    public static int iconX(int panelX) {
        return panelX + ICON_PADDING;
    }

    public static Addon addon(int index) {
        return ADDONS[index];
    }

    public static int addonCount() {
        return ADDONS.length;
    }

    // the panel only shows while a panorama is active
    private static boolean isVisible() {
        return PanoramaEngine.isActive();
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) return;

        int panelLeft = getX();
        int panelTop = getY();

        // the 4 sides of the border, corners are left out
        graphics.fill(panelLeft + 1, panelTop, panelLeft + WIDTH - 1, panelTop + 1, BORDER_COLOR);
        graphics.fill(panelLeft + 1, panelTop + HEIGHT - 1, panelLeft + WIDTH - 1, panelTop + HEIGHT, BORDER_COLOR);
        graphics.fill(panelLeft, panelTop + 1, panelLeft + 1, panelTop + HEIGHT - 1, BORDER_COLOR);
        graphics.fill(panelLeft + WIDTH - 1, panelTop + 1, panelLeft + WIDTH, panelTop + HEIGHT - 1, BORDER_COLOR);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        if(!isVisible()) return false;
        return super.isMouseOver(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if(!isVisible()) return false;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    // the clickable icon , seperate widget per addon so each has its own tooltip
    public static class IconWidget extends AbstractWidget {

        private final Addon addon;
        private final ResourceLocation texture;

        public IconWidget(int iconX, int iconY, Addon addon) {
            super(iconX, iconY, ICON_SIZE, ICON_SIZE, Component.literal(addon.title));
            this.addon = addon;
            this.texture = new ResourceLocation("cosmos", "textures/gui/" + addon.icon + ".png");
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (!isVisible()) {
                setTooltip(null);
                return;
            }
            if (getTooltip() == null) setTooltip(Tooltip.create(getMessage()));

            int iconLeft = getX();
            int iconTop = getY();

            graphics.blit(texture, iconLeft, iconTop, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

            if (isHovered) {
                graphics.fill(iconLeft, iconTop, iconLeft + ICON_SIZE, iconTop + ICON_SIZE, HOVER_TINT);
            }
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            if (!isVisible()) return false;
            return super.isMouseOver(mouseX, mouseY);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if(!isVisible()) return false;
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (addon.hasPanorama()) {
                PanoramaEngine.switchTo(addon.modId);
                return;
            }
            openLink();
        }

        private void openLink() {
            if (addon.link == null) return;
            Minecraft minecraft = Minecraft.getInstance();
            Screen lastScreen = minecraft.screen;
            minecraft.setScreen(new ConfirmLinkScreen(confirmed -> {
                if (confirmed) Util.getPlatform().openUri(addon.link);
                minecraft.setScreen(lastScreen);
            }, addon.link, true));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
