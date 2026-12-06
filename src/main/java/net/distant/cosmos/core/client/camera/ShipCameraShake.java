package net.distant.cosmos.core.client.camera;

import net.distant.cosmos.core.client.render.ship.ShipEffects;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

final class ShipCameraShake {

    private static final float SHAKE_SUSTAINED = 0.5F*Mth.DEG_TO_RAD;
    private static final float SHAKE_CHARGE = 0.5F * Mth.DEG_TO_RAD;
    private static final float SHAKE_BURST = 1.6F * Mth.DEG_TO_RAD;
    private static final float SHAKE_BURST_TICKS = 10.0F;
    private static final float SHAKE_BURST_RISE = 2.0F;
    private static final float SHAKE_ECHO_DELAY = 12.0F;
    private static final float SHAKE_ECHO = 0.5F;
    private static final float SHAKE_RATE = 1.2F;
    private static final float TURN_SHAKE = 0.5F * Mth.DEG_TO_RAD;

    private static final Quaternionf shake=new Quaternionf();
    private static float shakeX;
    private static float shakeY;
    private static float shakeZ;
    private static float shakeClock;
    private static float kick;

    private ShipCameraShake(){
    }

    static Quaternionf rotation() {
        return shake;
    }

    // how strong the boom burst is right now, the fov kick follows it
    static float kick(){
        return kick;
    }

    static void clear() {
        kick=0.0F;
        shakeX = 0.0F;
        shakeY = 0.0F;
        shakeZ = 0.0F;
        shake.identity();
    }

    static void update(ShipEffects.Frame effects, float frame, float turnWave){
        float hyperLevel = effects.superLevel();
        float burst = effects.boomed() ? punch(effects.burstAge()) : 0.0F;

        if (hyperLevel <= 0.0F && burst <= 0.001F && turnWave <= 0.01F) {
            clear();
            return;
        }

        float charge = effects.charge();

        kick = burst;
        float amplitude = SHAKE_SUSTAINED * hyperLevel+SHAKE_CHARGE*charge * charge + SHAKE_BURST * burst + TURN_SHAKE * turnWave;
        float follow = 1.0F - (float) Math.exp(-SHAKE_RATE * frame);

        shakeClock += frame;
        shakeX += (wave(shakeClock, 0.83F, 2.11F) * amplitude - shakeX) * follow;
        shakeY += (wave(shakeClock, 1.07F, 1.73F) * amplitude - shakeY) * follow;
        shakeZ += (wave(shakeClock, 1.31F, 2.57F) * amplitude * 0.5F - shakeZ) * follow;

        shake.identity().rotateXYZ(shakeX, shakeY, shakeZ);
    }

    private static float punch(float age) {
        float rise = Mth.clamp(age / SHAKE_BURST_RISE, 0.0F, 1.0F);
        float main = rise * (float) Math.exp(-age / SHAKE_BURST_TICKS);
        float echoAge = age - SHAKE_ECHO_DELAY;
        float echo = echoAge > 0.0F ? SHAKE_ECHO * (float) Math.exp(-echoAge / SHAKE_BURST_TICKS) : 0.0F;

        return main + echo;
    }

    private static float wave(float clock, float slow, float fast) {
        return 0.6F * (float) Math.sin(clock * slow) + 0.4F * (float) Math.sin(clock * fast + 1.7F);
    }
}
