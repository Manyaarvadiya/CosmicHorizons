package net.distant.cosmos.core.client.weather.storm;

import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.distant.cosmos.core.registry.CosmosParticles;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormShape;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;

@Mod.EventBusSubscriber(Dist.CLIENT)
// the ground particles of the storms (dust ring, touchdown burst and wave). the dust and mist around the player is in StormAmbience
public final class StormParticles {

    private static final double RANGE_SQR = 220.0 * 220.0;
    private static final int SHOCK_TICKS = 22; // ticks the touchdown wave lasts

    private StormParticles() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel clientLevel = client.level;
        if (clientLevel == null || client.isPaused()) return;
        List<StormEntity> storms = StormVisual.active(clientLevel);
        StormVisual.retain(storms);
        if (storms.isEmpty()) return;
        Vec3 cameraPosition = client.gameRenderer.getMainCamera().getPosition();
        // the particle setting scales everything
        float density = switch (client.options.particles().get()) {
            case ALL -> 1f;
            case DECREASED -> 0.5f;
            case MINIMAL -> 0.2f;
        };

        for (StormEntity storm : storms) tick(clientLevel, storm, cameraPosition, density);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        StormVisual.clear();
    }

    // per storm: for every funnel decide between nothing (too far up), approach dust (not grounded yet) or the full touchdown stuff
    private static void tick(ClientLevel clientLevel, StormEntity storm, Vec3 cameraPosition, float density) {
        StormVisual visual = StormVisual.of(storm);
        visual.follow(storm);
        visual.refresh(clientLevel, storm, clientLevel.getGameTime());
        RandomSource random = clientLevel.getRandom();

        for (int i = 0; i < storm.funnelCount(); i++) {
            StormType type = storm.funnelType(i);
            StormLife.State life = storm.funnelState(i, clientLevel.getGameTime());
            float gap = life.gap(type.height());
            // funnel is still far above the ground, no particles and the touchdown effects reset
            if(gap > type.approach()){
                visual.touched[i] = false;
                visual.shock[i] = -1;
                continue;
            }

            Vec3 funnelGroundPoint = storm.funnelBase(i, 0f);
            if (funnelGroundPoint.distanceToSqr(cameraPosition) > RANGE_SQR) continue;

            if (!life.grounded()) {
                float closing = StormLife.smooth(1f - gap / type.approach());
                int pending = Math.round(type.dust() * closing * life.fade() * density);
                for (int particleIndex = 0; particleIndex < pending; particleIndex++) approach(clientLevel, random, type, funnelGroundPoint, closing);
                contact(clientLevel, random, type, funnelGroundPoint, closing * 0.35f * life.fade(), density);
                continue;
            }

            // touchdown happens once: burst of blocks, then the shock wave runs for SHOCK_TICKS ticks
            if (!visual.touched[i]) {
                visual.touched[i] = true;
                visual.shock[i] = 0;
                burst(clientLevel, random, type, funnelGroundPoint, visual);
            }
            if (visual.shock[i] >= 0) {
                wave(clientLevel, random, type, funnelGroundPoint, visual, visual.shock[i], density);
                visual.shock[i] = visual.shock[i] < SHOCK_TICKS ? visual.shock[i] + 1 : -1;
            }
            contact(clientLevel, random, type, funnelGroundPoint, life.fade() * life.thin(), density);

            int particleCount = Math.round(type.dust() * life.fade() * life.thin() * density);
            for (int particleIndex = 0; particleIndex < particleCount; particleIndex++) skirt(clientLevel, random, type, funnelGroundPoint, visual, particleIndex % 2 == 0);
        }

        StormAmbience.drift(clientLevel, random, storm, visual, cameraPosition, density);
    }

    // bigger funnels push the particles faster
    private static double drive(StormType type) {
        return 0.6 + type.width() * 0.03;
    }

    // dust gathering on the ground before the funnel touches down
    private static void approach(ClientLevel clientLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint, float closing) {
        double angle = random.nextDouble() * TAU;
        double reach = StormShape.ground(type) * (1.0 + (1.0 - closing) * 1.2 + random.nextDouble() * 0.5);
        double sampleX = funnelGroundPoint.x + Math.cos(angle) * reach;
        double sampleZ = funnelGroundPoint.z + Math.sin(angle) * reach;
        double inward = (0.03 + closing * 0.05) * drive(type);
        double swirl = (0.05 + closing*0.06) * drive(type);

        clientLevel.addAlwaysVisibleParticle(CosmosParticles.STORM_CONTACT.get(),
                sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.3 + random.nextDouble() * 1.0, sampleZ,
                -Math.cos(angle)*inward - Math.sin(angle) * swirl, 0.02 + random.nextDouble() * 0.04, -Math.sin(angle) * inward + Math.cos(angle)*swirl);
    }

    // the dust ring around the base
    private static void contact(ClientLevel clientLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint,
                                float strength, float density) {
        int particleCount = Math.round(type.contact() * strength * density);
        double ground = StormShape.ground(type);

        for (int i = 0; i < particleCount; i++) {
            double angle = random.nextDouble() * TAU;
            double reach = ground * (0.95 + random.nextDouble()*0.5);
            double sampleX = funnelGroundPoint.x + Math.cos(angle) * reach;
            double sampleZ = funnelGroundPoint.z + Math.sin(angle) * reach;
            double outward = (0.02 + random.nextDouble() * 0.04) * drive(type);
            double swirl = (0.1 + random.nextDouble() * 0.1) * drive(type);

            clientLevel.addAlwaysVisibleParticle(CosmosParticles.STORM_CONTACT.get(),
                    sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.15, sampleZ,
                    Math.cos(angle) * outward - Math.sin(angle) * swirl, 0.04 + random.nextDouble()*0.07, Math.sin(angle) * outward + Math.cos(angle)*swirl);
        }
    }

    // the shock wave after the touchdown
    private static void wave(ClientLevel clientLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint,
                             StormVisual visual, int stormAgeTicks, float density) {
        double radius = StormShape.ground(type) * (0.9 + stormAgeTicks * 0.2);
        int particleCount = Math.round((5 + type.debris() / 8) * density);

        for (int i = 0; i < particleCount; i++) {
            double angle = random.nextDouble() * TAU;
            double sampleX = funnelGroundPoint.x + Math.cos(angle) * radius;
            double sampleZ = funnelGroundPoint.z + Math.sin(angle) * radius;
            double push = (0.2 + random.nextDouble()*0.12) * drive(type);

            clientLevel.addAlwaysVisibleParticle(CosmosParticles.STORM_CONTACT.get(),
                    sampleX,StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.3, sampleZ, Math.cos(angle) * push, 0.04 + random.nextDouble() * 0.06, Math.sin(angle) * push);
            if (i % 3 == 0) {
                BlockState blockState = visual.draw(random.nextFloat());
                clientLevel.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                        sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.4, sampleZ, Math.cos(angle) * push * 1.5, 0.2 + random.nextDouble() * 0.2, Math.sin(angle) * push*1.5);
            }
        }
    }

    // dust and chunks swirling up from the base
    private static void skirt(ClientLevel clientLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint,
                              StormVisual visual, boolean chunk) {
        double angle = random.nextDouble()*TAU;
        double reach = StormShape.ground(type) * (1.0 + random.nextDouble() * 0.6);
        double sampleX = funnelGroundPoint.x + Math.cos(angle) * reach;
        double sampleZ = funnelGroundPoint.z + Math.sin(angle)*reach;
        double speed = (0.12 + random.nextDouble() * 0.14) * drive(type);

        clientLevel.addAlwaysVisibleParticle(CosmosParticles.STORM_CONTACT.get(),
                sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.3 + random.nextDouble() * 2.0, sampleZ,
                -Math.sin(angle) * speed, 0.08 + random.nextDouble() * 0.14, Math.cos(angle) * speed);

        if (!chunk) return;
        BlockState blockState = visual.draw(random.nextFloat());
        clientLevel.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y)+0.5, sampleZ,
                -Math.sin(angle) * speed * 1.4, 0.3 + random.nextDouble() * 0.25, Math.cos(angle) * speed * 1.4);
    }

    // the blocks thrown out on touchdown
    private static void burst(ClientLevel clientLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint, StormVisual visual) {
        int particleCount = 8 + type.debris() / 2;
        double ground = StormShape.ground(type);

        for (int i = 0; i < particleCount; i++) {
            double angle = random.nextDouble() * TAU;
            double speed = (0.5 + random.nextDouble() * 0.6) * drive(type);
            double sampleX = funnelGroundPoint.x + Math.cos(angle) * ground * 0.8;
            double sampleZ = funnelGroundPoint.z + Math.sin(angle) * ground * 0.8;
            BlockState blockState = visual.draw(random.nextFloat());
            clientLevel.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                    sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.4, sampleZ, Math.cos(angle) * speed, 0.3 + random.nextDouble()*0.4, Math.sin(angle) * speed);
            if (i % 2 == 0) {
                clientLevel.addAlwaysVisibleParticle(CosmosParticles.STORM_CONTACT.get(),
                        sampleX, StormGround.top(clientLevel, sampleX, sampleZ, funnelGroundPoint.y) + 0.6, sampleZ, Math.cos(angle) * speed * 0.6, 0.15 + random.nextDouble() * 0.2, Math.sin(angle) * speed * 0.6);
            }
        }
    }
}
