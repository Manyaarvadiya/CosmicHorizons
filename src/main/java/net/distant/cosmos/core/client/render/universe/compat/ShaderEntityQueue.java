package net.distant.cosmos.core.client.render.universe.compat;

import net.distant.cosmos.core.client.render.entity.blackhole.BlackholeGrenadeEntityRenderer;
import net.distant.cosmos.core.client.render.entity.blastcharge.BlastChargeEntityRenderer;
import net.distant.cosmos.core.client.render.entity.steelball.SteelBallEntityRenderer;
import net.distant.cosmos.core.client.render.ship.ShipRenderer;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.distant.cosmos.core.physics.BallPhysics;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class ShaderEntityQueue {

    // under a pack these get drawn after the pack finished its frame, not in the middle of its passes
    private static final List<Runnable> pendingDraws = new ArrayList<>();
    // renderers check this so the flush draws for real and doesnt queue again
    private static boolean flushing;


    private ShaderEntityQueue() {
    }

    public static void clear() {
        pendingDraws.clear();
    }

    public static boolean isFlushing() {
        return flushing;
    }

    public static boolean hasPending() {
        return !pendingDraws.isEmpty();
    }

    public static void enqueueSpaceship(Spaceship spaceship, float partialTick, Vec3 position, float scale,
                                        Matrix4f viewMat, Matrix4f projMat,
                                        List<ShipRenderer.ThrustData> thrusters, Vector3f lightPosition) {
        if (spaceship == null || position == null || viewMat == null || projMat == null || lightPosition == null) return;
        // copies, the draw runs later and the caller can have changed its own by then
        Matrix4f viewCopy = new Matrix4f(viewMat);
        Matrix4f projCopy = new Matrix4f(projMat);
        Vector3f lightCopy = new Vector3f(lightPosition);
        pendingDraws.add(() -> ShipRenderer.render(
                spaceship, partialTick, position, scale, viewCopy, projCopy, thrusters, lightCopy));
    }

    public static void enqueueSteelBall(Vector3f position, Vector3f rot, SteelBallType type) {
        if (position == null || rot == null || type == null) return;
        Vector3f posCopy = new Vector3f(position);
        Vector3f rotCopy = new Vector3f(rot);
        pendingDraws.add(() -> SteelBallEntityRenderer.renderDirect(posCopy, rotCopy, type));
    }

    public static void enqueueBlackholeGrenade(int entityId, Vector3f position, Vector3f rot,
                                               BallPhysics physics, float partialTick) {
        if(position == null || rot == null) return;
        Vector3f posCopy = new Vector3f(position);
        Vector3f rotCopy = new Vector3f(rot);
        pendingDraws.add(() -> BlackholeGrenadeEntityRenderer.renderDirect(entityId, posCopy, rotCopy, physics, partialTick));
    }

    public static void enqueueBlastCharge(Vector3f position, Vector3f rot){
        if(position == null || rot == null) return;
        Vector3f posCopy = new Vector3f(position);
        Vector3f rotCopy = new Vector3f(rot);
        pendingDraws.add(() -> BlastChargeEntityRenderer.renderDirect(posCopy, rotCopy));
    }

    public static void flush(){
        if (pendingDraws.isEmpty()) return;
        flushing = true;
        try {
            for(int i = 0; i < pendingDraws.size(); i++) {
                pendingDraws.get(i).run();
            }
        } finally {
            flushing = false;
            pendingDraws.clear();
        }
    }
}
