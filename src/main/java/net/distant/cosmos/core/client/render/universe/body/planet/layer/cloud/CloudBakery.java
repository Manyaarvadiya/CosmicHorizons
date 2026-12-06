package net.distant.cosmos.core.client.render.universe.body.planet.layer.cloud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.object.Clouds;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.frame.buffer.config.ColorAttachmentConfig;
import net.soul.shade.api.frame.buffer.config.SoulFBOConfig;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.sampler.SoulSamplerParameter;
import net.soul.shade.api.shader.post.Fragment;
import net.soul.shade.api.storage.shader.post.SoulPostShaderStorage;

// bakes the cloud shape of a planet ONCE into a cube atlas (3 x 2 faces), after that the shell reads one texel per
// pixel and nothing is drawn into the atlas any more, not per frame, not per second.
//
// time: the 3 colour channels of the atlas are 3 keyframes of the morph (keyframe k = the field at k * KEYFRAME_Z_CELLS
// along the lattice z axis, params.glsl). the shell fades from channel to channel with the game clock and wraps from the
// third back to the first, so the animation is pure shader maths. spin is a turn of the lookup, also not baked.
// what a bake depends on: Size, Wind and the face width. changing Speed / Morph / colour / density never rebakes.
//
// memory: at most SLOT_COUNT slots, a slot owns ONE private SoulFBO (made here with new SoulFBO, like the shadow map,
// never registered in the buffer storage) and a Fragment that draws the bake shader into it (like the lens flare).
// the fbo is made with the size of the LOD the planet wants: FULL 512 faces (1536 x 1024), HIGH 256, MEDIUM 128.
// resize() is only called when the LOD of a slot really changes (finer at once, coarser after a hold), and a slot
// nobody asked about for a while gives its fbo (or the whole slot) back. more cloud planets than slots: the farthest
// ones get the cheap still shader (3 octaves, no warp) instead of an atlas.
//
// the first bake is spread over a few frames (FRAME_TEXEL_BUDGET texels per frame for all planets together, a FULL
// planet needs about 4 frames, HIGH / MEDIUM one). a bake call is a scissored draw (only the rows it wants are
// rasterised) with the colour mask on the one channel of its keyframe. until the atlas is complete CloudLayer
// draws the still shader for that planet.
final class CloudBakery {

    // private static final int SLOT_COUNT = 3;
    private static final int SLOT_COUNT = 5;
    // post shader program, program/planet/cloud_bake.json
    private static final String BAKE_SHADER = "planet/cloud_bake";
    private static final String CLOUD_LATTICE_TEXTURE = "cosmos:textures/universe/misc/cloud_lattice.png";

    // face widths fine to coarse, an atlas is 3 x 2 faces
    private static final int FACE_FULL = 512;
    private static final int FACE_HIGH = 256;
    private static final int FACE_MEDIUM = 128;
    private static final int FACES_ACROSS = 3;
    private static final int FACES_DOWN = 2;

    // one per colour channel, same number as the ring in params.glsl / baked_density.glsl
    private static final int KEYFRAME_COUNT = 3;
    // a keyframe is baked in this many horizontal strips of the atlas (has to divide 2 * the smallest face)
    private static final int BANDS = 32;
    // texels all the bake calls of one frame may write together, a FULL keyframe is 1.57M
    private static final long FRAME_TEXEL_BUDGET = 1_200_000L;
    // a planet nobody asked a bake for in this long may lose its slot to a planet that needs one
    private static final long IDLE_NANOS = 1_500_000_000L;
    // the LOD flickers around a border, a slot only shrinks after its planet wanted less for this long
    private static final long COARSER_HOLD_NANOS = 3_000_000_000L;
    // a slot without an owner this long frees its fbo (it is made again on demand)
    private static final long FREE_AFTER_NANOS = 10_000_000_000L;
    // an owner nobody asked about this long gives up the slot (planet far away or not in view for a long time)
    private static final long RELEASE_AFTER_NANOS = 30_000_000_000L;

    // -Dcosmos.cloudbake.off=true: no bake at all, every planet keeps the direct animated shader (to compare against the baked path)
    private static final boolean OFF = Boolean.getBoolean("cosmos.cloudbake.off");
    // -Dcosmos.cloudbake.debug=true: logs slot creation / resize / free, when an atlas is finished and a summary every 5 s
    private static final boolean DEBUG = Boolean.getBoolean("cosmos.cloudbake.debug");
    private static final long DEBUG_INTERVAL_NANOS = 5_000_000_000L;

    private final Slot[] slots = new Slot[SLOT_COUNT];
    // what was bound when the first gl work of this bake call started (SoulFBO leaves framebuffer 0 bound after it
    // creates or resizes an fbo and Fragment.shade() leaves the vanilla main target, neither goes back to the old one)
    private boolean glStateSaved;
    private final BakeGlState glStateBeforeBake = new BakeGlState();
    private SoulSampler latticeSampler;
    private long frameNanos;
    private long texelsLeftThisFrame;
    private long debugStripDraws;
    private long debugLastNanos;

    CloudBakery() {
        for (int i = 0; i < SLOT_COUNT; i++) slots[i] = new Slot();
    }

    static boolean isOff() {
        return OFF;
    }

    static final class Slot {
        private SoulFBO fbo;
        private Fragment fragment;
        private SoulSampler sampler;
        private int texture = -1;
        private SoulSamplerMap samplers;
        // face width the fbo has right now, 0 = no fbo
        private int face;

        private Planet owner;
        private int wantedFace;
        private long lastAskedNanos;
        private long coarserSinceNanos;

        // keyframes that are completely in the atlas (0..3) and bands of the one that is being baked
        private int keyframesDone;
        private int bandsDone;
        private int framesSpentBaking;

        // the look the atlas was baked with, the only inputs of a bake
        private boolean lookSet;
        private float size;
        private float wind;

        private Slot() {
            wipe();
        }

        SoulSamplerMap samplers() {
            return samplers;
        }

        float face() {
            return face;
        }

        private void wipe() {
            keyframesDone = 0;
            bandsDone = 0;
            framesSpentBaking = 0;
            lookSet = false;
        }

        private boolean isComplete() {
            return keyframesDone >= KEYFRAME_COUNT;
        }

        private long bandTexels() {
            return 6L * face * face / BANDS;
        }

        private int atlasWidth() {
            return FACES_ACROSS * face;
        }

        private int atlasHeight() {
            return FACES_DOWN * face;
        }
    }

    static int faceFor(DetailTier tier) {
        return switch (tier) {
            case FULL -> FACE_FULL;
            case HIGH -> FACE_HIGH;
            case MEDIUM -> FACE_MEDIUM;
            default -> 0;
        };
    }

    // MainRenderer calls this once before it asks for the first bake of a frame
    void beginFrame() {
        frameNanos = System.nanoTime();
        texelsLeftThisFrame = FRAME_TEXEL_BUDGET;
        for (Slot slot : slots) {
            long untouchedNanos = frameNanos - slot.lastAskedNanos;
            if (slot.owner != null && untouchedNanos > RELEASE_AFTER_NANOS) release(slot);
            if (slot.owner == null && slot.fbo != null && untouchedNanos > FREE_AFTER_NANOS) {
                saveGlState();
                freeFbo(slot);
            }
        }
        restoreGlState();
        if (DEBUG && frameNanos - debugLastNanos > DEBUG_INTERVAL_NANOS) {
            debugLastNanos = frameNanos;
            StringBuilder line = new StringBuilder("[CloudBakery] ").append(debugStripDraws).append(" strip draws in 5 s; slots:");
            for (int i = 0; i < slots.length; i++) {
                Slot slot = slots[i];
                line.append(" #").append(i).append("{").append(slot.fbo == null ? "no fbo" : slot.face + "px")
                        .append(slot.owner != null ? ", owned" : ", free")
                        .append(", keyframes ").append(slot.keyframesDone).append("/").append(KEYFRAME_COUNT).append("}");
            }
            CosmosMod.LOGGER.info(line.toString());
            debugStripDraws = 0;
        }
    }

    // call outside of any bound fbo (the bake binds its own). finds or makes the slot of this planet, sizes its
    // fbo for the LOD and spends what is left of the frame budget on the keyframes that are missing. never blocks:
    // while the slot is not complete CloudLayer keeps using the still shader for that planet. a planet that is
    // baked at the size it wants costs a loop over the slots and a few compares, no gl at all
    void bake(Planet planet, DetailTier tier) {
        if (OFF) return;
        int wantedFace = faceFor(tier);
        if (wantedFace == 0) return;
        Slot slot = acquire(planet, wantedFace);
        if (slot == null) return;
        slot.wantedFace = wantedFace;
        noteLook(slot, planet.clouds);

        if (slot.isComplete() && slot.face == wantedFace) {
            slot.coarserSinceNanos = 0L;
            return;
        }
        try {
            bakeWhatIsMissing(slot, wantedFace);
        } finally {
            restoreGlState();
        }
    }

    // size and wind are all a bake depends on (speed / morph only move the ring in the shader), a change throws the atlas away
    private void noteLook(Slot slot, Clouds clouds) {
        float size = clouds.size;
        float wind = clouds.wind;
        if (slot.lookSet && slot.size == size && slot.wind == wind) return;
        slot.wipe();
        slot.lookSet = true;
        slot.size = size;
        slot.wind = wind;
    }

    private void bakeWhatIsMissing(Slot slot, int wantedFace) {
        fitTarget(slot, wantedFace);
        boolean spentAnything = false;
        while (!slot.isComplete()) {
            long bandTexels = slot.bandTexels();
            int bands = (int) Math.min(BANDS - slot.bandsDone, texelsLeftThisFrame / bandTexels);
            if (bands <= 0) break;
            int keyframeIndex = slot.keyframesDone;
            int rowsPerBand = slot.atlasHeight() / BANDS;
            // nothing was drawn (shader missing / invalid): do not count the strips as baked, try again next frame
            if (!shadeStrip(slot, keyframeIndex, slot.bandsDone * rowsPerBand, bands * rowsPerBand)) break;
            spentAnything = true;
            texelsLeftThisFrame -= bands * bandTexels;
            slot.bandsDone += bands;
            if (slot.bandsDone >= BANDS) {
                slot.bandsDone = 0;
                slot.keyframesDone++;
            }
        }
        if (spentAnything) slot.framesSpentBaking++;
        if (DEBUG && spentAnything && slot.isComplete()) {
            CosmosMod.LOGGER.info("[CloudBakery] atlas finished, {} px faces, {} frames", slot.face, slot.framesSpentBaking);
        }
    }

    // the slot to draw from, or null when this planet has nothing drawable (never baked, still catching up,
    // got evicted, no free slot). null means the still shader
    Slot current(Planet planet) {
        if (OFF) return null;
        Slot slot = ownedSlot(planet);
        if (slot == null || !slot.isComplete() || slot.samplers == null) return null;
        return slot;
    }

    void evict(Planet planet) {
        Slot slot = ownedSlot(planet);
        if (slot != null) release(slot);
    }

    void clear() {
        saveGlState();
        try {
            for (Slot slot : slots) {
                slot.owner = null;
                slot.wipe();
                freeFbo(slot);
            }
        } finally {
            restoreGlState();
        }
        latticeSampler = null;
    }

    // has to run before the fbo is created / resized / drawn, only the first call of a bake counts
    private void saveGlState() {
        if (glStateSaved) return;
        glStateBeforeBake.capture();
        glStateSaved = true;
    }

    private void restoreGlState() {
        if (!glStateSaved) return;
        glStateBeforeBake.restore();
        glStateSaved = false;
    }

    private Slot ownedSlot(Planet planet) {
        for (Slot slot : slots) {
            if (slot.owner == planet) return slot;
        }
        return null;
    }

    // the slot of this planet, or a slot it may take over. null = every slot is busy with a planet that matters
    // at least as much (the caller walks near to far, so the close planets are served first)
    private Slot acquire(Planet planet, int wantedFace) {
        Slot owned = ownedSlot(planet);
        if (owned != null) {
            owned.lastAskedNanos = frameNanos;
            return owned;
        }
        Slot taken = null;
        // a slot nobody has, one that already has the right size first so nothing has to be resized
        for (Slot slot : slots) {
            if (slot.owner != null) continue;
            if (taken == null || (slot.face == wantedFace && taken.face != wantedFace)) taken = slot;
        }
        // the owner that has been idle longest
        if (taken == null) {
            for (Slot slot : slots) {
                if (frameNanos - slot.lastAskedNanos > IDLE_NANOS && (taken == null || slot.lastAskedNanos < taken.lastAskedNanos)) taken = slot;
            }
        }
        // a planet that only wants a coarser face than this one, the coarsest of them goes first
        if (taken == null) {
            for (Slot slot : slots) {
                if (slot.wantedFace < wantedFace && (taken == null || slot.wantedFace < taken.wantedFace)) taken = slot;
            }
        }
        if (taken == null) return null;
        taken.wipe();
        taken.owner = planet;
        taken.lastAskedNanos = frameNanos;
        taken.coarserSinceNanos = 0L;
        return taken;
    }

    // makes sure the fbo exists and has the face width this planet wants (or is holding the bigger one for a while)
    private void fitTarget(Slot slot, int wantedFace) {
        if (slot.fbo == null) {
            saveGlState();
            makeFbo(slot, wantedFace);
            return;
        }
        if (slot.face == wantedFace) {
            slot.coarserSinceNanos = 0L;
            return;
        }
        if (wantedFace < slot.face) {
            // wants less than it has. keep the big one for a while, a resize is a rebake
            if (slot.coarserSinceNanos == 0L) slot.coarserSinceNanos = frameNanos;
            if (frameNanos - slot.coarserSinceNanos < COARSER_HOLD_NANOS) return;
        }
        saveGlState();
        resizeTo(slot, wantedFace);
    }

    // first use (or after it was freed): made straight at the wanted size, no resize needed
    private void makeFbo(Slot slot, int wantedFace) {
        // one rgb8 colour texture (the 3 channels are the keyframe ring), no depth, never cleared: a clear would
        // wipe the keyframes that are already in. linear + clamp is how the shell samples it
        slot.fbo = new SoulFBO(SoulFBOConfig
                .create(FACES_ACROSS * wantedFace, FACES_DOWN * wantedFace)
                .addColorAttachment(ColorAttachmentConfig.rgb()
                        .filter(SoulSamplerParameter.Linear)
                        .wrap(SoulSamplerParameter.ClampToEdge)
                        .autoClear(false))
                .autoClear(false)
                .clearBuffers(false, false, false)
                .build());
        // linked: shade() binds this fbo (viewport included), draws and unbinds it, the fbo stays ours
        slot.fragment = new Fragment();
        slot.fragment.setBlend(false);
        slot.fragment.setLinkedFBO(slot.fbo);
        slot.fragment.setShader(SoulPostShaderStorage.get(CosmosMod.MODID, BAKE_SHADER));
        slot.fragment.setSampler("CloudLattice", latticeSampler());
        slot.face = wantedFace;
        slot.coarserSinceNanos = 0L;
        slot.wipe();
        refreshSampler(slot);
        if (DEBUG) CosmosMod.LOGGER.info("[CloudBakery] fbo made, {} px faces, texture {}, shader valid {}",
                wantedFace, slot.fbo.getColorTexture(), slot.fragment.isValid());
    }

    // the only place that resizes, and only when the LOD of a slot changed. the content is gone afterwards and the texture id can change
    private void resizeTo(Slot slot, int face) {
        if (DEBUG) CosmosMod.LOGGER.info("[CloudBakery] resize {} px -> {} px", slot.face, face);
        slot.fbo.resize(FACES_ACROSS * face, FACES_DOWN * face);
        slot.face = face;
        slot.coarserSinceNanos = 0L;
        slot.wipe();
        refreshSampler(slot);
    }

    // the shell reads the atlas through this, it has to follow the texture id of the fbo
    private void refreshSampler(Slot slot) {
        int colorTexture = slot.fbo.getColorTexture();
        if (slot.sampler != null && slot.texture == colorTexture) return;
        slot.sampler = new SoulSampler(colorTexture)
                .setMagFilter(SoulSamplerParameter.Linear)
                .setMinFilter(SoulSamplerParameter.Linear);
        slot.samplers = new SoulSamplerMap().set("CloudBake", slot.sampler);
        slot.texture = colorTexture;
    }

    private void freeFbo(Slot slot) {
        if (slot.fbo != null) slot.fbo.cleanup();
        slot.fbo = null;
        // the fragment owns a vao, close it before it is dropped
        if (slot.fragment != null) slot.fragment.close();
        slot.fragment = null;
        slot.sampler = null;
        slot.samplers = null;
        slot.texture = -1;
        slot.face = 0;
        slot.wipe();
    }

    private void release(Slot slot) {
        slot.owner = null;
        slot.wipe();
    }

    private SoulSampler latticeSampler() {
        if (latticeSampler == null) {
            latticeSampler = new SoulSampler(CLOUD_LATTICE_TEXTURE)
                    .setFilter(SoulSamplerParameter.Linear)
                    .setWrapS(SoulSamplerParameter.Repeat)
                    .setWrapT(SoulSamplerParameter.Repeat);
        }
        return latticeSampler;
    }

    // one scissored draw of the bake program into the atlas rows [rowFrom, rowFrom + rowCount), written into
    // the colour channel of the keyframe only. Fragment.shade() binds and unbinds the linked fbo itself and resets the colour mask
    // when it is done, the scissor is ours. false = nothing was drawn
    private boolean shadeStrip(Slot slot, int keyframeIndex, int rowFrom, int rowCount) {
        Fragment fragment = slot.fragment;
        if (!fragment.isValid()) {
            // the post shader was not there when the slot was made (or got reloaded), look it up again
            fragment.setShader(SoulPostShaderStorage.get(CosmosMod.MODID, BAKE_SHADER));
            if (!fragment.isValid()) return false;
        }
        fragment.setUniform("Size", slot.size);
        fragment.setUniform("Wind", slot.wind);
        fragment.setUniform("FacePx", (float) slot.face);
        fragment.setUniform("KeyframeIndex", (float) keyframeIndex);
        // shade() unbinds a linked fbo by binding the vanilla main target and its viewport, not by going back to what was
        // bound before. the bake runs between the sky and the bodies, so whatever target the bodies draw into (bloom) would
        // be lost and the next planet drawn into the wrong target. bake() puts both back when it is done
        saveGlState();
        debugStripDraws++;
        RenderSystem.colorMask(keyframeIndex == 0, keyframeIndex == 1, keyframeIndex == 2, false);
        RenderSystem.enableScissor(0, rowFrom, slot.atlasWidth(), rowCount);
        try {
            fragment.shade();
        } finally {
            RenderSystem.disableScissor();
            RenderSystem.colorMask(true, true, true, true);
        }
        return true;
    }
}
