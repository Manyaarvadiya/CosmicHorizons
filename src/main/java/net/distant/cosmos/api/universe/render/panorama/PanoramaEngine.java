package net.distant.cosmos.api.universe.render.panorama;

import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class PanoramaEngine {

    // added this so it can be changed to something else for realio
    public static final String HOME = "cosmos"; // the cosmos panorama is the default one

    private static final float TRANSITION_DURATION = 2.2f; // seconds for a scene change
    private static final float FADE_SPEED = 0.55f; // seconds for each fade step
    private static final float MAX_DELTA = 0.05f; // caps the delta so a lag spike doesnt skip the animation

    // idle is nothing happening
    // out goes to full fade and then the new panorama gets applied
    // in goes the other way to -1 and settle brings it back to 0 - vanilla skips the settle
    private enum Fade { IDLE, OUT, IN, SETTLE }

    private static final Map<String, Panorama> panoramas = new LinkedHashMap<>();

    private static Panorama active;
    private static boolean vanilla;
    private static boolean screenOpen;

    private static int currentScene;
    private static int targetScene;
    private static float transition = 1f;

    private static Fade fade = Fade.IDLE;
    // 0 to 1 on OUT, 1 to -1 on IN, -1 to 0 on SETTLE. the vignette shader reads this
    private static float fadeAmount;
    private static String pendingId;
    private static boolean pendingVanilla;

    private static long lastSceneNanos = -1L;
    private static long lastFadeNanos = -1L;

    public static void register(Panorama panorama){
        if (panorama == null) return;
        Panorama replacedPanorama=panoramas.put(panorama.modId, panorama);
        if (active == null || active == replacedPanorama || HOME.equals(panorama.modId)) {
            active = panorama;
            resetScenes();
        }
    }

    public static void unregister(String modId) {
        Panorama gone = panoramas.remove(modId);
        if (gone == null) return;
        if (modId.equals(pendingId)) pendingId = null;
        if(active != gone) return;
        active=panoramas.containsKey(HOME) ? panoramas.get(HOME) : first();
        resetScenes();
    }

    public static void unregisterAll(){
        panoramas.clear();
        active = null;
        pendingId = null;
        resetScenes();
    }
    public static boolean has(String modId){
        return modId != null && panoramas.containsKey(modId);
    }

    public static boolean hasAny() {
        return !panoramas.isEmpty();
    }


    public static Panorama get(String modId) {
        return panoramas.get(modId);
    }

    public static List<Panorama> all() {
        return Collections.unmodifiableList(new ArrayList<>(panoramas.values()));
    }

    public static Panorama active() {
        return active;
    }

    public static String activeId() {
        return active == null ? null : active.modId;
    }

    public static boolean isActive() {
        return screenOpen && !vanilla && active != null && active.isRenderable();
    }

    public static boolean isShowingVanilla() {
        return vanilla;
    }

    public static boolean isBusy() {
        return fade != Fade.IDLE;
    }

    public static void switchTo(String modId) {
        if(fade != Fade.IDLE) return;
        Panorama tgt = panoramas.get(modId);
        if (tgt == null) return;
        if (!vanilla && tgt == active) return;
        pendingId = modId;
        pendingVanilla = false;
        fade = Fade.OUT;
    }

    public static void showVanilla(){
        if (fade != Fade.IDLE || vanilla) return;
        pendingId = null;
        pendingVanilla = true;
        fade = Fade.OUT;
    }

    public static void toggleHome() {
        if(fade != Fade.IDLE) return;
        Panorama home = panoramas.containsKey(HOME) ? panoramas.get(HOME) : first();
        if(home == null) return;
        if (!vanilla && home == active) {
            showVanilla();
        } else {
            switchTo(home.modId);
        }
    }

    // the last scene of a switch ship goes to the next panorama, otherwise it just advances the scene
    public static void triggerShip(int shipIndex) {
        if (active == null) return;
        Panorama.Ship ship = active.ship(shipIndex);
        if(ship == null) return;

        boolean atEnd = targetScene == active.sceneCount() - 1 && transition >= 1f;
        if (ship.action == Panorama.ShipAction.SWITCH_PANORAMA && atEnd && ship.targetModId != null) {
            switchTo(ship.targetModId);
            return;
        }
        advanceScene();
    }

    // pressing again in the middle of a transition reverses it
    public static void advanceScene() {
        if (active == null || active.sceneCount() == 0) return;
        if (transition < 1f) {
            int tmp =currentScene;
            currentScene = targetScene;
            targetScene = tmp;
            transition = 1f - transition;
        } else {
            targetScene = (currentScene + 1) % active.sceneCount();
            transition = 0f;
        }
    }

    public static void jumpToScene(int sceneIndex) {
        if(active == null) return;
        if(sceneIndex < 0 || sceneIndex >= active.sceneCount()) return;
        currentScene = sceneIndex;
        targetScene = sceneIndex;
        transition = 1f;
    }

    public static void resetScenes() {
        currentScene = 0;
        targetScene = 0;
        transition = 1f;
    }

    public static int currentSceneIndex() {
        return currentScene;
    }

    public static int targetSceneIndex() {
        return targetScene;
    }

    public static Panorama.Scene fromScene() {
        return active == null ? null : active.scene(currentScene);
    }

    public static Panorama.Scene toScene() {
        return active == null ? null : active.scene(targetScene);
    }

    // eased 0 to 1 of the scene transition
    public static float blend() {
        return PanoramaEngine.smoother(transition);
    }

    // returns the delta time in seconds
    public static float tickScenes() {
        long now = System.nanoTime();
        float dt = lastSceneNanos < 0L ? 0f : Math.min((now - lastSceneNanos) / 1_000_000_000f, MAX_DELTA);
        lastSceneNanos = now;

        if(transition < 1f) {
            transition += dt / TRANSITION_DURATION;
            if (transition >= 1f) {
                transition = 1f;
                currentScene = targetScene;
            }
        }
        return dt;
    }

    public static void tickFade(){
        long now = System.nanoTime();
        float dt = lastFadeNanos < 0L ? 0f : Math.min((now - lastFadeNanos) / 1_000_000_000f, MAX_DELTA);
        lastFadeNanos = now;

        switch (fade) {
            case OUT -> {
                fadeAmount = Math.min(fadeAmount + dt / FADE_SPEED, 1f);
                if (fadeAmount >= 1f){
                    applyPending();
                    fade = Fade.IN;
                }
            }
            case IN -> {
                fadeAmount = Math.max(fadeAmount - dt / FADE_SPEED, -1f);
                if(fadeAmount <= -1f) {
                    fadeAmount = -1f;
                    fade = vanilla ? Fade.IDLE : Fade.SETTLE;
                }
            }
            case SETTLE -> {
                fadeAmount = Math.min(fadeAmount + dt / FADE_SPEED, 0f);
                if(fadeAmount >= 0f) {
                    fadeAmount = 0f;
                    fade= Fade.IDLE;
                }
            }
            case IDLE -> {}
        }
    }

    public static float fadeAmount() {
        return fadeAmount;
    }

    public static void resetTimers(){
        lastSceneNanos = -1L;
        lastFadeNanos = -1L;
    }

    @SubscribeEvent
    public static void onScreenOpen(ScreenEvent.Opening event) {
        if(!(event.getScreen() instanceof TitleScreen)) return;
        screenOpen = true;
        resetTimers();
    }

    @SubscribeEvent
    public static void onScreenClose(ScreenEvent.Closing event) {
        if(!(event.getScreen() instanceof TitleScreen)) return;
        screenOpen = false;
        vanilla=false;
        fade = Fade.IDLE;
        fadeAmount = 0f;
        pendingId = null;
        pendingVanilla = false;
        resetTimers();
    }

    private static void applyPending(){
        if (pendingId != null) {
            Panorama tgt = panoramas.get(pendingId);
            if (tgt != null){
                active = tgt;
                vanilla=false;
                resetScenes();
            }
            pendingId = null;
            pendingVanilla = false;
            return;
        }
        if (pendingVanilla) {
            vanilla = true;
            pendingVanilla=false;
        }
    }

    // loop just to grab the first entry out of the LinkedHashMap, returns on the first round
    private static Panorama first(){
        for(Panorama panorama : panoramas.values()) return panorama;
        return null;
    }

    public static float smoother(float fraction) {
        if (fraction <= 0f) return 0f;
        if (fraction >= 1f) return 1f;
        return fraction * fraction * fraction * (fraction * (fraction * 6f - 15f) + 10f);
    }
}
