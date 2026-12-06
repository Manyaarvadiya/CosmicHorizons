package net.distant.cosmos.core.client.render.ship;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ThrustContact {


    private static final float OPEN_RATE = 14.0F;
    private static final float NORMAL_RATE = 16.0F;
    private static final float STRENGTH_RATE = 14.0F;
    private static final float MIN_FIT = 0.03F;
    private static final double BACK_STEP = 0.05D;
    private static final int RAY_COUNT = 9;
    private static final long KEEP_NANOS = 6_000_000_000L;
    private static final int MAX_STATES=64;

    private static final Map<Key, ThrustContact> STATES = new HashMap<>();

    private record Key(UUID shipUuid, int thrustContactIndex){
    }

    private final Vector3f normal = new Vector3f(0.0F, 1.0F, 0.0F);
    private final Vector3f goalNormal = new Vector3f(0.0F, 1.0F, 0.0F);

    private float fit = 1.0F;
    private float strength;
    private boolean held;
    private long lastSeen;
    private long lastFrame;

    private ThrustContact() {
    }

    public static ThrustContact of(UUID spaceshipId, int thrustContactIndex) {
        long now = System.nanoTime();

        if (STATES.size() > MAX_STATES) {
            STATES.values().removeIf(contact -> now-contact.lastSeen > KEEP_NANOS);
        }
        ThrustContact contact = STATES.computeIfAbsent(new Key(spaceshipId, thrustContactIndex), unseenContactKey -> new ThrustContact());
        contact.lastSeen = now;
        return contact;
    }

    public static void clear(){
        STATES.clear();
    }

    public void update(Entity entity, Vec3 origin, Vec3 direction, Vec3 sideX, Vec3 sideZ,
                       double length, double radius, float power) {
        long now = System.nanoTime();
        float deltaSeconds= lastFrame == 0L ? 0.05F : Mth.clamp((now - lastFrame) / 1.0E9F, 0.0F, 0.1F);
        lastFrame = now;

        Vec3 start = origin.subtract(direction.scale(BACK_STEP));
        double reach = length+BACK_STEP;
        double nearest = reach;
        boolean hitBlock = false;
        boolean inside = false;
        Direction face = null;

        // ray 0 is the center, the rest go around the ring
        for(int ray = 0; ray < RAY_COUNT; ray++) {
            Vec3 segmentStart= start;

            if(ray > 0) {
                double angle= (ray - 1) * (Math.PI * 2.0D / (RAY_COUNT - 1));
                segmentStart = start.add(sideX.scale(Math.cos(angle) * radius)).add(sideZ.scale(Math.sin(angle) * radius));
            }

            BlockHitResult hitResult = entity.level().clip(new ClipContext(segmentStart, segmentStart.add(direction.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));

            if(hitResult.getType() != HitResult.Type.BLOCK) continue;
            double distance = hitResult.getLocation().distanceTo(segmentStart);
            if(!hitBlock || distance < nearest) {
                nearest = distance;
                face = hitResult.getDirection();
                inside = hitResult.isInside();
            }

            hitBlock= true;
        }

        float goalFit = 1.0F;

        if(hitBlock){
            goalFit = Mth.clamp((float) ((nearest - BACK_STEP) / length), MIN_FIT, 1.0F);

            if(inside) {
                goalNormal.set((float) -direction.x, (float) -direction.y, (float) -direction.z);
            }else {
                goalNormal.set(face.getStepX(), face.getStepY(), face.getStepZ());
            }

            if (!held) {
                normal.set(goalNormal);
            }
        }

        if (goalFit < fit) {
            fit = goalFit;
        } else {
            fit += (goalFit - fit) * ease(OPEN_RATE, deltaSeconds);
        }

        if (hitBlock) normal.lerp(goalNormal, ease(NORMAL_RATE, deltaSeconds)).normalize();
        held = hitBlock || fit < 0.999F;

        float visible = 0.25F + 0.75F * Mth.clamp(power, 0.0F, 1.0F);
        float proximity = 1.0F - FadeBetween.smooth(0.5F, 1.0F, fit / visible);
        strength += ((held ? proximity : 0.0F) - strength) * ease(STRENGTH_RATE, deltaSeconds);

        if (strength < 0.002F) {
            strength = 0.0F;
        }
    }

    // frame rate independant lerp factor
    private static float ease(float rate, float deltaSeconds) {
        return 1.0F - (float)Math.exp(-rate * deltaSeconds);
    }
    public float fit(){
        return fit;
    }

    public float strength(){
        return strength;
    }

    public boolean active() {
        return fit < 0.999F;
    }

    public Vector3f normal() {
        return new Vector3f(normal);
    }
}
