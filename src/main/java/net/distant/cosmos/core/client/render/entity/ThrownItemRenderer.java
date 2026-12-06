package net.distant.cosmos.core.client.render.entity;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.client.physics.ClientBallSimulation;
import net.distant.cosmos.core.client.render.entity.blackhole.BlackholeGrenadeEntityRenderer;
import net.distant.cosmos.core.client.render.entity.blastcharge.BlastChargeEntityRenderer;
import net.distant.cosmos.core.client.render.entity.steelball.SteelBallEntityRenderer;
import net.distant.cosmos.core.item.blackhole.BlackholeGrenadeItem;
import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.distant.cosmos.core.item.steelball.SteelBallItem;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public final class ThrownItemRenderer {

    private enum Kind {
        STEEL_BALL,
        BLACKHOLE_GRENADE,
        BLAST_CHARGE
    }

    private static final float CENTER_HEIGHT = 0.1875f; // same as the pull center of the blackhole

    private static final Map<Integer, Kind> kinds = new HashMap<>(); // cached so the item isnt checked every frame
    private static final Map<Integer, SteelBallType> ballTypes = new HashMap<>();

    private ThrownItemRenderer() {}

    // false if its not one of ours so vanilla can render it
    public static boolean render(ItemEntity ent, float partialTick) {
        Kind kind = findKind(ent);
        if (kind == null) return false;

        int entityId = ent.getId();
        Vector3f position = interpolatedPosition(ent, partialTick);
        BallPhysics physics = ClientBallSimulation.ensure(ent);
        Vector3f rot = physics.renderRotation(partialTick);

        switch (kind) {
            case STEEL_BALL -> SteelBallEntityRenderer.render(position, rot, ballTypes.get(entityId));
            case BLAST_CHARGE -> BlastChargeEntityRenderer.render(position, rot);
            case BLACKHOLE_GRENADE -> BlackholeGrenadeEntityRenderer.render(entityId, position, rot, physics, partialTick);
        }

        return true;
    }

    public static void forget(int entityId){
        kinds.remove(entityId);
        ballTypes.remove(entityId);
    }

    private static Kind findKind(ItemEntity ent) {
        int entityId = ent.getId();

        Kind known = kinds.get(entityId);
        if (known != null) return known;

        Item item = ent.getItem().getItem();

        if (item instanceof SteelBallItem ball){
            ballTypes.put(entityId, ball.getBallType());
            kinds.put(entityId, Kind.STEEL_BALL);
        } else if (item instanceof BlackholeGrenadeItem) {
            kinds.put(entityId, Kind.BLACKHOLE_GRENADE);
        } else if(item instanceof BlastChargeItem) kinds.put(entityId, Kind.BLAST_CHARGE);

        return kinds.get(entityId);
    }

    private static Vector3f interpolatedPosition(ItemEntity ent, float partialTick) {
        double interpolatedX = Mth.lerp(partialTick, ent.xOld, ent.getX());
        // system.out.println("x: " + x);
        double interpolatedY = Mth.lerp(partialTick, ent.yOld, ent.getY());
        //System.out.println(y);
        double interpolatedZ = Mth.lerp(partialTick, ent.zOld, ent.getZ());

        return new Vector3f((float) interpolatedX, (float) (interpolatedY + CENTER_HEIGHT), (float) interpolatedZ);
    }
}