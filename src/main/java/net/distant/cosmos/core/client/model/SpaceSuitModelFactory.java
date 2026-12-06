package net.distant.cosmos.core.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import java.util.Collections;
import java.util.Map;

public final class SpaceSuitModelFactory {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("cosmos", "textures/entity/steel_spacesuit.png");

    private SpaceSuitModelFactory(){}

    private static ModelPart empty(){
        return new ModelPart(Collections.emptyList(), Collections.emptyMap());
    }

    private static SpaceSuitModel<Entity> getSuit() {
        return new SpaceSuitModel<>(
                Minecraft.getInstance().getEntityModels().bakeLayer(SpaceSuitModel.LAYER_LOCATION));
    }

    public static HumanoidModel<?> build(ArmorItem.Type type, LivingEntity living, HumanoidModel<?> defaultModel) {
        SpaceSuitModel<Entity> suit=getSuit();

        ModelPart head = empty(), body = empty(), rightArm = empty(), leftArm = empty(),
                rightLeg = empty(), leftLeg = empty();
        switch(type) {
            case HELMET -> head = suit.Helmet;
            case CHESTPLATE -> {
                body = suit.Body;
                rightArm = suit.Arms_R;
                leftArm=suit.Arms_L;
            }

            case LEGGINGS -> {
                rightLeg = suit.Leggings_R;

                leftLeg = suit.Leggings_L;
            }

            case BOOTS -> {
                rightLeg = suit.Boots_R;
                leftLeg = suit.Boots_L;
            }
        }

        Map<String, ModelPart> parts = Map.of(
                "head", head,
                "hat", empty(),
                "body", body,
                "right_arm", rightArm,
                "left_arm", leftArm,
                "right_leg", rightLeg,
                "left_leg", leftLeg
        );
        HumanoidModel<LivingEntity> model = new HumanoidModel<>(new ModelPart(Collections.emptyList(), parts)) {
            @Override
            public void renderToBuffer(PoseStack poseStack, VertexConsumer ignored,
                                       int packedLight, int packedOverlay,
                                       float red, float green, float blue, float alpha) {
                super.renderToBuffer(
                        poseStack,
                        Minecraft.getInstance().renderBuffers().bufferSource()
                                .getBuffer(RenderType.entityTranslucent(TEXTURE)),
                        packedLight, packedOverlay, red, green, blue, alpha
                );
            }
        };

        model.crouching = living.isShiftKeyDown();
        model.riding = defaultModel.riding;
        model.young = living.isBaby();
        return model;
    }
}
