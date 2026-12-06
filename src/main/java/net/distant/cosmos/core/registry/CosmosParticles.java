package net.distant.cosmos.core.registry;
import net.distant.cosmos.CosmosMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
public final class CosmosParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, CosmosMod.MODID);
    public static final RegistryObject<SimpleParticleType> SHIMMER = PARTICLES.register("shimmer", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> REDSTONE_FALL = PARTICLES.register("redstone_fall", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> DUST_STORM = PARTICLES.register("dust_storm", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> METEOR_SMOKE = PARTICLES.register("meteor_smoke", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> METEOR_FIRE = PARTICLES.register("meteor_fire", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> METEOR_EMBER = PARTICLES.register("meteor_ember", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> STORM_CONTACT = PARTICLES.register("storm_contact", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> STORM_DUST = PARTICLES.register("storm_dust", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> STORM_MIST = PARTICLES.register("storm_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> THRUSTER = PARTICLES.register("thruster", () -> new SimpleParticleType(false));
    private CosmosParticles() {}
}
