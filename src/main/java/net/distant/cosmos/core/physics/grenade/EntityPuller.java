package net.distant.cosmos.core.physics.grenade;

import net.distant.cosmos.core.physics.entity.BlackholeGrenadeEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class EntityPuller {

    private static final float PLAYER_DAMAGE = 6f;
    private static final double PLAYER_PUSH_SPEED = 0.3;
    private static final double PLAYER_PUSH_MARGIN = 0.25;
    private static final double MIN_FALLOFF = 0.05;
    private static final double PULL_FACTOR = 0.6;

    private EntityPuller() {}

    // pulls every entity in the box around the hole. inside the event horizon they die (players get hurt and pushed out instead), outside they get dragged in
    // creative / spectator players are ignored
    static void pull(Level level, ItemEntity grenade, Vec3 center, double radius, float strength) {
        AABB area = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius,center.y + radius, center.z+radius);

        for (Entity victim : level.getEntities(grenade, area, candidateEntity -> isPullable(candidateEntity, grenade))) {
            if (isSafePlayer(victim)) continue;

            double distance = victim.position().distanceTo(center);
            if (distance < GrenadeSettings.EVENT_HORIZON_RADIUS){
                consume(victim, center);
            } else {
                drag(victim, center, distance, radius, strength);
            }
        }
    }


    // not the grenade itself, not other grenades or holes, not our own flying blocks (tagged)
    private static boolean isPullable(Entity pulledEntity, ItemEntity grenade) {
        // tag lookup last and only for falling blocks, up to 90 of them sit in this box every tick
        return pulledEntity != grenade
                && pulledEntity.isAlive()
                && !(pulledEntity instanceof BlackholeGrenadeEntity)
                && !BlackholeField.contains(pulledEntity.getId())
                && !(pulledEntity instanceof FallingBlockEntity && pulledEntity.getTags().contains(SuckedBlocks.TAG));
    }

    private static boolean isSafePlayer(Entity pulledEntity) {
        return pulledEntity instanceof Player player && (player.getAbilities().instabuild || player.isSpectator());
    }

    private static void consume(Entity pulledEntity, Vec3 center) {
        if (pulledEntity instanceof Player player) {
            pushPlayerOut(player, center);
        } else {
            pulledEntity.remove(Entity.RemovalReason.KILLED);
        }
    }

    // players dont die, they take damage and get teleported just outside the horizon with a push
    private static void pushPlayerOut(Player player, Vec3 center) {
        player.hurt(player.damageSources().magic(), PLAYER_DAMAGE);

        Vec3 direction = player.position().subtract(center).normalize();
        if (direction.lengthSqr() < 1e-6) direction = new Vec3(0, 1, 0);

        Vec3 safe = center.add(direction.scale(GrenadeSettings.EVENT_HORIZON_RADIUS + PLAYER_PUSH_MARGIN));
        // system.out.println(safe + " " + center);
        player.teleportTo(safe.x, safe.y, safe.z);
        player.setDeltaMovement(direction.scale(PLAYER_PUSH_SPEED));
        player.hurtMarked = true;
    }

    // pull is quadratic in closeness with a small minimum, so far entities still move a bit
    private static void drag(Entity pulledEntity, Vec3 center, double distance, double radius, float strength) {
        Vec3 toCenter = center.subtract(pulledEntity.position()).normalize();
        double falloff = Mth.clamp(1.0 - (distance / radius), MIN_FALLOFF, 1.0);
        double pull = strength * falloff * falloff * PULL_FACTOR;

        pulledEntity.setDeltaMovement(pulledEntity.getDeltaMovement().add(toCenter.scale(pull)));
        pulledEntity.hurtMarked = true;
    }
}