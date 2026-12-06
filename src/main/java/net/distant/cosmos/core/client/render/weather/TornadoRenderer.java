package net.distant.cosmos.core.client.render.weather;

import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.CosmosTexture;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.sampler.SoulSamplerParameter;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

public class TornadoRenderer {

    // TWISTER_TOP / TORNADO_TOP are the model heights for the two storm types (model units).
    // SHELL is how much wider the outer layer is, SINK_START is where the funnel starts
    // sinking into the ground and the rest is spin and the lightning flash colour
    private static final float MODEL_BOTTOM = 0f;
    private static final float TWISTER_TOP = 2.0121f;
    private static final float TORNADO_TOP = 2.0131f;
    private static final float ALPHA = 0.8f;
    private static final float SHELL = 1.05f;
    private static final float SPIN_RATE = 0.0314f;
    private static final float SEED_TURN = 0.6f;
    private static final float SINK_START = 0.985f;
    private static final Vector3f FLASH = new Vector3f(0.72f, 0.66f, 0.92f);

    public record TornadoData(Vector3f baseColor, Vector3f lightColor, Vector3f lightDir, Vector3f sky,
                              float alpha, float flashChance, Vector3f flashColor, float churn, float foot, float dust) {

        public static TornadoData of(StormType storm, StormType part, Vector3f tint, Vector3f lightDir, Vector3f vanillaSkyColor) {
            float peak = Math.max(1f, Math.max(tint.x, Math.max(tint.y, tint.z)));
            Vector3f flash = new Vector3f(FLASH).lerp(new Vector3f(tint).div(peak), 0.3f);
            return new TornadoData(new Vector3f(tint), new Vector3f(1f), lightDir, vanillaSkyColor, ALPHA, storm.flash(), flash, part.churn(), part.base(), part == StormType.TWISTER ? 0f : 1f);
        }
    }

    public record Form(float reach, float thin, float fade, float strike, float seed,Vector3f lean, Vector3f ground) {}

    private static final Shard twister = new Shard();
    private static SoulSamplerMap samplers;
    static {
        twister.setName("twister")
                .setDepthTest(true)
                .setDepthMask(true)
                .setCull(false)
                .setBlend(false)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    private static SoulSamplerMap samplers() {
        if (samplers == null) {
            samplers = new SoulSamplerMap().set("Noise",
                    CosmosTexture.NOISE.sampler()
                            .setFilter(SoulSamplerParameter.Linear)
                            .setWrapS(SoulSamplerParameter.Repeat)
                            .setWrapT(SoulSamplerParameter.Repeat)
            );
        }
        return samplers;
    }

    public record Draw(Vec3 pos,StormType type, float age, TornadoData data, Form form) {}

    public static void render(List<Draw> draws, Matrix4f viewMat, Matrix4f projMat) {
        if (draws.isEmpty()) return;
        boolean squared= WeatherSettings.cubicalTornado();

        for (Draw draw : draws) pass(draw, false, squared, viewMat, projMat);
        // shells blend over each other so far ones first
        draws.sort(Comparator.comparingDouble((Draw draw) -> draw.pos().lengthSqr()).reversed());
        for (Draw draw : draws) pass(draw, true, squared, viewMat, projMat);

        SoulBloomRenderer.bind();
    }


    // the shell is the same mesh a bit wider, drawn after the core without depth writes so it fades over it
    private static void pass(Draw draw, boolean shell, boolean squared, Matrix4f viewMat, Matrix4f projMat) {
        float width = shell ? draw.type().width() * SHELL : draw.type().width();
        bind(draw, viewMat, projMat);
        twister.setModel(draw.pos(), Vec3.ZERO, new Vec3(width, stretch(draw.type()), width));
        twister.setUniformMap(uniforms(draw, shell, squared));
        twister.setDepthMask(!shell);
        twister.setCull(shell);
        twister.setBlend(true);
        SoulRenderer.render(twister);
    }

    private static void bind(Draw draw, Matrix4f viewMat, Matrix4f projMat) {
        CosmosShape shape = draw.type() == StormType.TWISTER ? CosmosShape.TWISTER : CosmosShape.TORNADO;
        shape.bind(twister);
        twister.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.STORM.path()));
        twister.setView(viewMat);
        twister.setProjection(projMat);
        twister.setSamplerMap(samplers());
    }

    private static float top(StormType type) {
        return type == StormType.TWISTER ? TWISTER_TOP : TORNADO_TOP;
    }


    private static float stretch(StormType type) {
        return (type.height() + type.sink()) / (top(type) - MODEL_BOTTOM);
    }

    private static SoulUniformMap uniforms(Draw draw, boolean layer, boolean squared){
        StormType type = draw.type();
        TornadoData tornadoData = draw.data();
        Form form = draw.form();
        float spin = (float) ((draw.age() * type.spin() * SPIN_RATE+form.seed()*SEED_TURN) % TAU);
        float sink = type.sink() * StormLife.smooth((form.reach() - SINK_START) / (1f - SINK_START));

        return new SoulUniformMap()
                .setBool("Layer", layer)
                .setBool("Squared", squared)
                .setFloat("Reach", form.reach())
                .setFloat("Thin", form.thin())
                .setFloat("Churn", tornadoData.churn())
                .setFloat("Foot", tornadoData.foot())
                .setFloat("Spin", spin)
                .setFloat("Dust", tornadoData.dust())
                .setFloat("Sink", sink)
                .setFloat("Appear", form.fade())
                .setVec3("Sky",tornadoData.sky())
                .setFloat("Strike", form.strike())
                .setFloat("Seed", form.seed())
                .setVec3("Lean", form.lean())
                .setVec3("Ground", form.ground())
                .setFloat("ModelBottom", MODEL_BOTTOM)
                .setFloat("ModelTop",top(type))
                .setVec3("BaseColor", tornadoData.baseColor())
                .setVec3("LightColor", tornadoData.lightColor())
                .setVec3("LightDir", tornadoData.lightDir())
                .setFloat("Alpha", tornadoData.alpha())
                .setFloat("FlashChance", tornadoData.flashChance())
                .setVec3("FlashColor", tornadoData.flashColor());
    }
}
