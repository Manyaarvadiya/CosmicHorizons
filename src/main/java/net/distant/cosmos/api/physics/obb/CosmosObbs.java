package net.distant.cosmos.api.physics.obb;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class CosmosObbs {

    private static final List<Entity> trackedSources = new CopyOnWriteArrayList<>();
    private static final List<ObbSource> extraObbSources = new CopyOnWriteArrayList<>();
    private static final Map<Entity, HullSnapshot> snapshots = new ConcurrentHashMap<>();

    private static final double REGION_MARGIN = 0.5D;
    private static final double FOOT_REACH = 0.1D;
    private static final int BISECT_STEPS = 10;

    private CosmosObbs() {}

    private static final class HullSnapshot {

        final int tick;
        final double snapshotX;
        final double snapshotY;
        final double snapshotZ;
        final List<OrientedBox> boxes;
        final List<AABB> boxBounds;
        final AABB union;

        HullSnapshot(Entity entity, List<OrientedBox> boxes) {
            this.tick = entity.tickCount;
            this.snapshotX = entity.getX();
            this.snapshotY = entity.getY();
            this.snapshotZ = entity.getZ();
            this.boxes = boxes;
            this.boxBounds = new ArrayList<>(boxes.size());

            AABB combined = null;
            for (OrientedBox hullBox : boxes) {
                AABB bounds = hullBox.bounds();
                this.boxBounds.add(bounds);
                combined = combined == null ? bounds : combined.minmax(bounds);
            }
            this.union = combined;
        }

        boolean fresh(Entity entity) {
            return tick == entity.tickCount && snapshotX == entity.getX() && snapshotY == entity.getY() && snapshotZ == entity.getZ();
        }
    }

    public static void register(ObbSource obbSource) {
        if (!extraObbSources.contains(obbSource)) extraObbSources.add(obbSource);
    }

    public static void unregister(ObbSource obbSource) {
        extraObbSources.remove(obbSource);
    }

    static void track(Entity entity) {
        if (entity instanceof ObbSource || entity instanceof Player) trackedSources.add(entity);
    }

    static void untrack(Entity entity){
        trackedSources.remove(entity);
        snapshots.remove(entity);
    }

    public static List<OrientedBox> boxesOf(Entity entity) {
        if (entity instanceof ObbSource obbSource) return obbSource.obbBoxes();
        if (entity instanceof Player suitedPlayer && SpaceSuitMovement.isActive(suitedPlayer)) return List.of(SpaceSuitCollision.createHitBox(suitedPlayer));

        return List.of();
    }

    private static HullSnapshot snapshotOf(Entity entity) {
        HullSnapshot known = snapshots.get(entity);
        if (known != null && known.fresh(entity)) return known;

        List<OrientedBox> boxes = boxesOf(entity);
        if (boxes.isEmpty()) {
            snapshots.remove(entity);
            return null;
        }

        HullSnapshot built = new HullSnapshot(entity, boxes);
        snapshots.put(entity, built);
        return built;
    }

    public static List<OrientedBox> near(Entity requester, AABB searchRegion, boolean forEntities) {
        List<OrientedBox> nearbyBoxes = new ArrayList<>();
        Level requesterLevel = requester.level();

        for (Entity oddThing : trackedSources) {
            if (oddThing == requester || oddThing.level() != requesterLevel || oddThing.isRemoved()) continue;
            if(sameRide(requester, oddThing)) continue;
            if (oddThing instanceof ObbSource obbSource && !(forEntities ? obbSource.solidToEntities() : obbSource.solidToObbs())) continue;

            HullSnapshot hullSnapshot = snapshotOf(oddThing);
            if (hullSnapshot == null || !hullSnapshot.union.intersects(searchRegion)) continue;

            for (int i = 0; i < hullSnapshot.boxes.size(); i++) {
                if (hullSnapshot.boxBounds.get(i).intersects(searchRegion)) nearbyBoxes.add(hullSnapshot.boxes.get(i));
            }
        }

        for (ObbSource obbSource : extraObbSources) {
            if (obbSource.obbLevel() != requesterLevel || obbSource.obbOwner() == requester) continue;
            if (!(forEntities ? obbSource.solidToEntities() : obbSource.solidToObbs())) continue;

            for (OrientedBox hullBox : obbSource.obbBoxes()) {
                if (hullBox.bounds().intersects(searchRegion)) nearbyBoxes.add(hullBox);
            }
        }

        return nearbyBoxes;
    }

    public static List<OrientedBox> near(Entity requester, AABB searchRegion) {
        return near(requester, searchRegion, false);
    }

    public static Vec3 collideEntity(Entity entity, Vec3 motion) {
        if (motion.lengthSqr() == 0.0D || trackedSources.isEmpty() && extraObbSources.isEmpty()) return motion;

        AABB entityBox = entity.getBoundingBox();
        List<OrientedBox> hullBoxes = near(entity, entityBox.expandTowards(motion).inflate(REGION_MARGIN), true);
        if (hullBoxes.isEmpty()) return motion;

        OrientedBox body = boxOf(entityBox);

        Vec3 flatSlide = body.slide(List.of(), hullBoxes, flatPart(motion));
        // system.out.println(flatSlide);
        OrientedBox settled = body.translated(flatSlide.x, flatSlide.y, flatSlide.z);
        double verticalMove = verticalTravel(settled, hullBoxes, motion.y);
        Vec3 adjustedMotion = new Vec3(flatSlide.x, flatSlide.y + verticalMove, flatSlide.z);

        double wantedFlatDistance = flatLen(motion);
        float stepHeight = entity.maxUpStep();
        boolean hitWall = flatLen(flatSlide) < wantedFlatDistance - 1.0E-6D && flatSlide.y < 1.0E-4D;

        if(stepHeight > 0.0F && hitWall && (entity.onGround() || motion.y <= 0.0D)) {
            double lift = verticalTravel(body, hullBoxes, stepHeight);
            OrientedBox lifted = body.translated(0.0D, lift, 0.0D);
            Vec3 overStep = lifted.slide(List.of(), hullBoxes, flatPart(motion));

            if (flatLen(overStep) > flatLen(flatSlide) + 1.0E-6D){
                double drop = verticalTravel(lifted.translated(overStep.x, overStep.y, overStep.z), hullBoxes, -lift);
                adjustedMotion = new Vec3(overStep.x, lift + drop, overStep.z);
            }
        }

        OrientedBox landed = body.translated(adjustedMotion.x, adjustedMotion.y, adjustedMotion.z);
        for (OrientedBox hullBox : hullBoxes){
            if (landed.overlaps(hullBox)) adjustedMotion = adjustedMotion.add(landed.pushOut(List.of(), List.of(hullBox)));
        }

        return adjustedMotion;
    }

    private static double verticalTravel(OrientedBox start, List<OrientedBox> hullBoxes, double wanted) {
        if (wanted == 0.0D) return 0.0D;
        if (!touchesAny(start.translated(0.0D, wanted, 0.0D), hullBoxes)) return wanted;
        if (touchesAny(start, hullBoxes)) return wanted > 0.0D ? wanted : 0.0D;

        double reached = 0.0D;
        double blockedAt = 1.0D;
        for (int i = 0; i < BISECT_STEPS; i++) {
            double bisectFraction = (reached + blockedAt) * 0.5D;
            if (touchesAny(start.translated(0.0D, wanted * bisectFraction, 0.0D), hullBoxes)) blockedAt = bisectFraction;
            else reached = bisectFraction;
        }

        return wanted * reached;
    }

    private static boolean touchesAny(OrientedBox entityObb, List<OrientedBox> hullBoxes) {
        for (OrientedBox hullBox : hullBoxes) {
            if (entityObb.overlaps(hullBox)) return true;
        }
        return false;
    }

    public static void carry(Level currentLevel) {
        for (Entity carrier : trackedSources) {
            if (!(carrier instanceof ObbSource obbSource) || carrier.level() != currentLevel || carrier.isRemoved()) continue;

            Vec3 carrierMovement = carrier.position().subtract(carrier.xo, carrier.yo, carrier.zo);
            Quaternionf carrierSpin = obbSource.obbSpin();
            boolean isTurning = Math.abs(carrierSpin.w) < 0.99999999F;
            if ((carrierMovement.lengthSqr() < 1.0E-10D && !isTurning) || carrierMovement.lengthSqr() > 100.0D) continue;

            HullSnapshot hullSnapshot = snapshotOf(carrier);
            if (hullSnapshot == null) continue;

            Vector3f spunOffset = new Vector3f();
            for (Entity randomDude : currentLevel.getEntities(carrier, hullSnapshot.union.inflate(1.0D), candidateEntity -> canCarry(candidateEntity, carrier))) {
                AABB entityBox = randomDude.getBoundingBox();
                AABB footSlab = new AABB(entityBox.minX, entityBox.minY - FOOT_REACH, entityBox.minZ, entityBox.maxX, entityBox.minY + 0.02D, entityBox.maxZ);

                boolean standingOnHull = false;
                for (OrientedBox hullBox : hullSnapshot.boxes) {
                    if(hullBox.overlaps(footSlab)) { standingOnHull = true; break; }
                }
                if (!standingOnHull) continue;

                Vec3 offsetFromCarrier = randomDude.position().subtract(carrier.xo, carrier.yo, carrier.zo);
                carrierSpin.transform((float) offsetFromCarrier.x, (float) offsetFromCarrier.y, (float) offsetFromCarrier.z, spunOffset);

                Vec3 carriedTarget = carrier.position().add(spunOffset.x, spunOffset.y, spunOffset.z);
                randomDude.move(MoverType.SHULKER_BOX, carriedTarget.subtract(randomDude.position()));
            }
        }
    }

    private static boolean canCarry(Entity entity, Entity carrier){
        if (entity == carrier || entity.isPassenger() || entity.isRemoved() || entity instanceof ObbSource || !entity.onGround()) return false;

        return !(entity instanceof Player suitedPlayer && SpaceSuitMovement.isActive(suitedPlayer));
    }

    private static OrientedBox boxOf(AABB entityBox) {
        double[][] axes = {{1.0D, 0.0D, 0.0D}, {0.0D, 1.0D, 0.0D}, {0.0D, 0.0D, 1.0D}};

        return new OrientedBox((entityBox.minX + entityBox.maxX)*0.5D, (entityBox.minY + entityBox.maxY) * 0.5D, (entityBox.minZ + entityBox.maxZ) * 0.5D,
                axes, (entityBox.maxX - entityBox.minX) * 0.5D, (entityBox.maxY - entityBox.minY) * 0.5D, (entityBox.maxZ - entityBox.minZ) * 0.5D);
    }

    private static Vec3 flatPart(Vec3 vector) {
        return new Vec3(vector.x, 0.0D, vector.z);
    }

    private static double flatLen(Vec3 vector) {
        return Math.sqrt(vector.x * vector.x + vector.z * vector.z);
    }

    private static boolean sameRide(Entity first, Entity second) {
        return first.getRootVehicle() == second.getRootVehicle();
    }
}
