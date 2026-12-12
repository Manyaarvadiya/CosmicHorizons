package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.transform.TransformPatcher", remap = false)
public abstract class OculusTransformPatcherMixin {

    private static final String TRANSFORM =
            "transform(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lnet/irisshaders/iris/pipeline/transform/parameter/Parameters;)Ljava/util/Map;";

    private static final String PATCH_COMPUTE =
            "patchCompute(Ljava/lang/String;Ljava/lang/String;Lnet/irisshaders/iris/shaderpack/texture/TextureStage;Lit/unimi/dsi/fastutil/objects/Object2ObjectMap;)Ljava/lang/String;";

    @ModifyVariable(method = TRANSFORM, at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false, require = 0)
    private static String cosmos$patchVertexSource(String vertex){
        // iris hands the glsl over as a string right here, so the pack gets patched in memory before it compiles
        return ShaderCompat.patchShaderpackGlsl(vertex, false);
    }

    @ModifyVariable(method = TRANSFORM, at = @At("HEAD"), argsOnly = true, ordinal = 5, remap = false, require = 0)
    private static String cosmos$patchFragmentSource(String fragment) {
        return ShaderCompat.patchShaderpackGlsl(fragment, true);
    }

    @ModifyVariable(method = PATCH_COMPUTE, at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false, require = 0)
    private static String cosmos$patchComputeSource(String compute) {
        return ShaderCompat.patchShaderpackGlsl(compute, false);
    }
}
