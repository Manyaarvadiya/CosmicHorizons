package net.distant.cosmos.core.client.render.panorama;

import com.mojang.blaze3d.platform.Window;
import net.distant.cosmos.api.universe.render.panorama.Panorama;
import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class PanoramaClickHandler {

    // click radius in ndc units (-1..1), 0.15 felt ok to hit with a mouse
    private static final float CLICK_RADIUS_NDC = 0.15f;

    @SubscribeEvent
    // click a ship on the title screen to trigger it. only left button press, and only when the panorama isnt busy
    public static void onMouseClick(InputEvent.MouseButton.Pre event) {
        if(event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        if (event.getAction() != GLFW.GLFW_PRESS) return;

        Minecraft client = Minecraft.getInstance();
        if (!(client.screen instanceof TitleScreen)) return;
        if (!PanoramaEngine.isActive() || PanoramaEngine.isBusy()) return;

        Panorama panorama = PanoramaEngine.active();
        if(panorama == null) return;


        Matrix4f proj=PanoramaRenderer.getProjMat();
        Matrix4f view = PanoramaRenderer.getViewMat();
        if (proj == null || view == null) return;

        Window window = client.getWindow();

        double mouseX = client.mouseHandler.xpos();
        double mouseY = client.mouseHandler.ypos();
        float cursorNdcX = (float) ((mouseX / window.getScreenWidth()) * 2.0 - 1.0);
        // y is flipped, mouse y goes down but ndc y goes up
        float cursorNdcY = (float) (1.0 - (mouseY / window.getScreenHeight()) * 2.0);

        for(int i = 0; i < panorama.shipCount(); i++) {
            Vec3 shipPos = PanoramaRenderer.getShipPos(i);
            if(shipPos == null) continue;
            if(hitsShip(shipPos, view, proj, cursorNdcX, cursorNdcY)) {
                PanoramaEngine.triggerShip(i);
                return;
            }
        }
    }

    private static boolean hitsShip(Vec3 worldPos, Matrix4f view, Matrix4f proj, float cursorNdcX, float cursorNdcY) {
        // project the ship to the screen: view first, then proj, then divide by w
        Vector4f clipPos = new Vector4f((float) worldPos.x, (float) worldPos.y, (float) worldPos.z, 1f);
        clipPos.mul(view);
        clipPos.mul(proj);
        // w <= 0 = ship is behind the camera
        if (clipPos.w <= 0f) return false;

        float ndcX = clipPos.x / clipPos.w;
        float ndcY = clipPos.y / clipPos.w;

        float offX = cursorNdcX - ndcX;
        float offY=cursorNdcY - ndcY;

        // todo circle is an ellipse on wide screens
        return offX * offX+offY * offY <= CLICK_RADIUS_NDC * CLICK_RADIUS_NDC;
    }
}