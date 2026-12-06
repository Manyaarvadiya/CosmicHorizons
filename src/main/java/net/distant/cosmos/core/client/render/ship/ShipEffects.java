package net.distant.cosmos.core.client.render.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.controller.AdvancedController;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShipEffects {
    // flame follows the throttle, rises fast and falls slow. SUPER_ / SWELL_ / REVERSE_ are the special shapes,
    // *_TICKS are ticks and the rest are per tick blend fractions
    public static final float NEVER = 1000.0F;
    public static final Frame NONE = new Frame(0.0F, NEVER, 0.0F, 0.0F, 0.0F, false, 0.0F, 1.0F, 1.0F, 1.0F, 2);

    private static final long NO_BURST = -1_000_000L;
    private static final float BRAKE_FOLLOW= 0.35F;
    private static final float THROTTLE_RISE = 0.35F;
    private static final float THROTTLE_FALL = 0.12F;
    private static final float SHAPE_FOLLOW = 0.3F;
    private static final int BOOM_TICKS=40;
    private static final float REVERSE_RISE = 0.12F;
    private static final float REVERSE_FALL= 0.1F;
    private static final float REVERSE_OPEN = 0.9F;
    private static final float REVERSE_MIN_BRAKE = 0.02F;
    private static final float SUPER_THIN = 0.55F;
    private static final float SUPER_LONG = 1.0F;
    private static final float SWELL_WIDE = 0.7F;
    private static final float SWELL_SHORT = 0.35F;
    private static final float RELEASE_TICKS = 5.0F;
    private static final float BURST_TICKS = 24.0F;
    private static final float GLOW_SUPER = 0.6F;
    private static final float GLOW_CHARGE= 0.5F;
    private static final float GLOW_FLASH= 1.2F;
    private static final float FLASH_TICKS = 10.0F;
    private static final int MANUAL_TICKS=50;
    private static final long KEEP_TICKS = 1200L;
    private static final int MAX_STATES = 32;


    private static final Map<UUID, VibesState> STATES = new HashMap<>();

    public record Frame(float superLevel, float burstAge, float brake, float throttle, float charge, boolean boomed,
                        float reverse, float width, float length, float glow, int waves) {
    }

    private ShipEffects(){
    }


    public static Frame frame(Spaceship spaceship, float partialTick) {
        VibesState shipVibes = STATES.computeIfAbsent(spaceship.getUUID(), unseenShipUuid -> new VibesState());

        if(STATES.size() > MAX_STATES){
            long time = spaceship.level().getGameTime();
            STATES.values().removeIf(other -> other != shipVibes && time - other.tick > KEEP_TICKS);
        }

        return shipVibes.frame(spaceship, partialTick);
    }
    public static void clear(){
        STATES.clear();
    }


    private static final class VibesState {

        private boolean started;
        private long tick;
        private long burstTick = NO_BURST;
        private int held;
        private boolean manual;
        private float previousSuper;
        private float currentSuper;
        private float previousBrake;
        private float currentBrake;
        private float previousThrottle;
        private float currentThrottle;
        private float previousCharge;
        private float currentCharge;
        private float previousReverse;
        private float currentReverse;
        private float previousWidth = 1.0F;
        private float currentWidth = 1.0F;
        private float previousLength=1.0F;
        private float currentLength = 1.0F;
        private float previousGlow = 1.0F;
        private float currentGlow = 1.0F;

        Frame frame(Spaceship spaceship, float partialTick){
            long time = spaceship.level().getGameTime();
            float superLvl = spaceship.getSuperLevel();
            float brake= AdvancedController.brakeStrength(speedOf(spaceship));
            float throttle = Mth.clamp(spaceship.getThrottle(), 0.0F, 1.0F);
            boolean flipped = spaceship.getReverseLevel() >= REVERSE_OPEN;

            if(!started){
                started = true;
                tick = time;
                previousSuper = superLvl;
                currentSuper= superLvl;
                previousBrake = brake;
                currentBrake = brake;
                previousThrottle = throttle;
                currentThrottle = throttle;
            } else if (time != tick){
                tick = time;
                previousSuper = currentSuper;
                currentSuper = superLvl;
                previousBrake=currentBrake;
                currentBrake += (brake - currentBrake) * BRAKE_FOLLOW;
                previousThrottle = currentThrottle;
                currentThrottle += (throttle - currentThrottle) * (throttle > currentThrottle ? THROTTLE_RISE : THROTTLE_FALL);

                boolean braking = flipped && currentBrake > REVERSE_MIN_BRAKE;

                previousReverse = currentReverse;
                currentReverse = Mth.clamp(currentReverse+(braking ? REVERSE_RISE : -REVERSE_FALL), 0.0F, 1.0F);

                held= currentSuper > 0.0F && currentSuper >= previousSuper ? held + 1 : 0;

                if (held == BOOM_TICKS) {
                    burstTick = time;
                    manual = false;
                }

                if (spaceship.getController().pollBurst()){
                    burstTick = time;
                    manual =true;
                }
                previousCharge = currentCharge;
                currentCharge= held < BOOM_TICKS ? (float) held / BOOM_TICKS : 0.0F;

                advanceShape();
            }

            float age = burstTick == NO_BURST ? NEVER : (time - burstTick) + partialTick;
            boolean boomed= held >= BOOM_TICKS || (manual && burstTick != NO_BURST && time - burstTick < MANUAL_TICKS);

            return new Frame(
                    Mth.lerp(partialTick, previousSuper, currentSuper),
                    age,
                    Mth.lerp(partialTick, previousBrake, currentBrake),
                    Mth.lerp(partialTick, previousThrottle, currentThrottle),
                    Mth.lerp(partialTick, previousCharge, currentCharge),
                    boomed,
                    Mth.lerp(partialTick, previousReverse, currentReverse),
                    Mth.lerp(partialTick, previousWidth, currentWidth),
                    Mth.lerp(partialTick, previousLength, currentLength),
                    Mth.lerp(partialTick, previousGlow, currentGlow),
                    manual ? 1 : 2
            );
        }
        private void advanceShape() {
            boolean boomed= held >= BOOM_TICKS;
            float age = boomed ? held - BOOM_TICKS : 0.0F;
            float charge=currentCharge;
            float superLvl = currentSuper;

            float targetWidth= 1.0F;
            float tgtLen = 1.0F;
            float tgtGlow = 1.0F + GLOW_FLASH * manualFlash();

            if(superLvl > 0.0F) {
                float released = boomed ? FadeBetween.smooth(0.0F, RELEASE_TICKS, age) : 0.0F;
                float swell = boomed ? 1.0F - FadeBetween.smooth(0.0F, BURST_TICKS, age) : charge * charge;
                float shortened = boomed ? 1.0F - SWELL_SHORT : 1.0F - SWELL_SHORT * charge;
                float flash = boomed ? 1.0F - FadeBetween.smooth(0.0F, FLASH_TICKS, age) : 0.0F;

                targetWidth = Mth.lerp(superLvl * released, 1.0F, SUPER_THIN) * (1.0F + SWELL_WIDE * swell);
                tgtLen= Mth.lerp(released, shortened, 1.0F + SUPER_LONG * superLvl);
                tgtGlow = 1.0F + GLOW_SUPER * superLvl + GLOW_CHARGE * charge + GLOW_FLASH * flash;
            }
            previousWidth = currentWidth;
            previousLength = currentLength;
            previousGlow = currentGlow;


            currentWidth += (targetWidth - currentWidth) * SHAPE_FOLLOW;
            currentLength += (tgtLen - currentLength) * SHAPE_FOLLOW;
            currentGlow += (tgtGlow - currentGlow)*SHAPE_FOLLOW;
        }

        private float manualFlash() {
            if(!manual || burstTick == NO_BURST){
                return 0.0F;
            }

            return 1.0F - FadeBetween.smooth(0.0F, FLASH_TICKS, tick - burstTick);
        }

        // distance moved last tick
        private static float speedOf(Spaceship spaceship){
            double movedX = spaceship.getX() - spaceship.xo;
            double movedY = spaceship.getY() - spaceship.yo;
            double movedZ = spaceship.getZ() - spaceship.zo;
            return (float) Math.sqrt(movedX * movedX + movedY * movedY + movedZ * movedZ);
        }
    }
}
