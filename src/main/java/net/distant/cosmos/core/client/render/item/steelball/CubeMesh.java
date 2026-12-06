package net.distant.cosmos.core.client.render.item.steelball;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class CubeMesh {

    // corners are x y z u v, 4 per face. winding order matters, got it backwards at first and half the faces were invisible
    private record Face(float[][] corners, float normalX, float normalY, float normalZ){}

    // top, bottom, south, north, east, west
    private static final Face[] FACES = {
            new Face(new float[][]{
                    {-0.5f, 0.5f, 0.5f, 0, 0}, {0.5f, 0.5f, 0.5f, 1, 0},
                    {0.5f, 0.5f, -0.5f, 1, 1}, {-0.5f, 0.5f, -0.5f, 0, 1}}, 0, 1, 0),
            new Face(new float[][]{
                    {-0.5f, -0.5f, -0.5f, 0, 0}, {0.5f, -0.5f, -0.5f, 1, 0},
                    {0.5f, -0.5f, 0.5f, 1, 1}, {-0.5f, -0.5f, 0.5f, 0, 1}}, 0, -1, 0),
            new Face(new float[][]{
                    {-0.5f, -0.5f, 0.5f, 0, 1}, {0.5f, -0.5f, 0.5f, 1, 1},
                    {0.5f, 0.5f, 0.5f, 1, 0}, {-0.5f, 0.5f, 0.5f, 0, 0}}, 0, 0, 1),
            new Face(new float[][]{
                    {0.5f,-0.5f, -0.5f, 0, 1}, {-0.5f, -0.5f, -0.5f, 1, 1},
                    {-0.5f, 0.5f, -0.5f, 1, 0}, {0.5f, 0.5f, -0.5f, 0, 0}}, 0, 0, -1),
            new Face(new float[][]{
                    {0.5f, -0.5f, 0.5f, 0, 1}, {0.5f, -0.5f, -0.5f, 1, 1},
                    {0.5f, 0.5f, -0.5f, 1, 0}, {0.5f, 0.5f, 0.5f, 0, 0}}, 1, 0, 0),
            new Face(new float[][]{
                    {-0.5f, -0.5f, -0.5f, 0, 1}, {-0.5f, -0.5f, 0.5f, 1, 1},
                    {-0.5f,0.5f, 0.5f, 1, 0}, {-0.5f, 0.5f, -0.5f, 0, 0}}, -1, 0, 0)
    };

    private CubeMesh() {}

    // normals are per face so the lighting is flat per side
    static void render(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        Matrix4f poseMat = poseStack.last().pose();
        Matrix3f normalMat = poseStack.last().normal();

        for(Face face : FACES){
            for (float[] cornerData : face.corners()) {
                consumer.vertex(poseMat, cornerData[0], cornerData[1], cornerData[2])
                        .color(1f, 1f, 1f, 1f)
                        .uv(cornerData[3], cornerData[4])
                        .overlayCoords(overlay)
                        .uv2(light)
                        .normal(normalMat, face.normalX(), face.normalY(), face.normalZ())
                        .endVertex();
            }
        }
    }
}
