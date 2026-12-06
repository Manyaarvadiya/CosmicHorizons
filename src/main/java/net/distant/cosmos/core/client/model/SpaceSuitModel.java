package net.distant.cosmos.core.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class SpaceSuitModel<T extends Entity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation("cosmos", "space_suit"), "main");
    public final ModelPart Helmet;
    public final ModelPart Body;
    public final ModelPart Arms_L;
    public final ModelPart Arms_R;
    public final ModelPart Leggings_L;
    public final ModelPart Leggings_R;
    public final ModelPart Boots_L;
    public final ModelPart Boots_R;

    public SpaceSuitModel(ModelPart root) {
        this.Helmet = root.getChild("Helmet");
        this.Body = root.getChild("Body");
        this.Arms_L = root.getChild("Arms_L");
        this.Arms_R = root.getChild("Arms_R");
        this.Leggings_L = root.getChild("Leggings_L");

        this.Leggings_R = root.getChild("Leggings_R");
        this.Boots_L = root.getChild("Boots_L");
        this.Boots_R = root.getChild("Boots_R");
    }

    public static LayerDefinition createBodyLayer(){
        MeshDefinition meshdefinition = new MeshDefinition();

        PartDefinition partdefinition = meshdefinition.getRoot();
        partdefinition.addOrReplaceChild("Helmet",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.75F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        partdefinition.addOrReplaceChild("Body",
                CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.50F))
                        .texOffs( 0, 32).addBox(-5.5F, -2.0F, 3.25F, 11.0F, 15.0F, 4.0F, new CubeDeformation(0.75F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        partdefinition.addOrReplaceChild("Arms_L",
                CubeListBuilder.create().texOffs(40, 16).mirror()
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.75F)).mirror(false),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        partdefinition.addOrReplaceChild("Arms_R",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.75F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        partdefinition.addOrReplaceChild("Leggings_L",
                CubeListBuilder.create().texOffs(0, 17).mirror()
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)).mirror(false),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        partdefinition.addOrReplaceChild("Leggings_R",
                CubeListBuilder.create().texOffs(0, 17)
                        .addBox(-2.2F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        partdefinition.addOrReplaceChild("Boots_L",
                CubeListBuilder.create().texOffs(30, 42).mirror()
                        .addBox(-2.0F, 7.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.5F)).mirror(false),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        partdefinition.addOrReplaceChild("Boots_R",
                CubeListBuilder.create().texOffs(30, 42)
                        .addBox(-2.2F, 7.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer,
                               int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha){
        Helmet.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);

        Arms_L.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Arms_R.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Leggings_L.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Leggings_R.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Boots_L.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        Boots_R.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch){}
}
