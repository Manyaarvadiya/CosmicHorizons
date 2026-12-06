package net.distant.cosmos.api.universe.light.shading;

import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.api.universe.light.SunSampler;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ModelFaceShader {

    // got these numbers by reading vanillas entity shader files in the jar
    // vanilla entity shader does ambient + power * (dot0 + dot1), these are those numbers
    private static final float SHADER_AMBIENT = 0.4F;
    private static final float SHADER_POWER = 0.6F;
    // how close to a block border (in blocks) counts as "on the edge" for sampleSun
    private static final double CELL_EDGE = 0.002D;

    private final SunSampler sunSampler;
    private final Vector3f sunDirectionInView = new Vector3f(0.0F, 1.0F, 0.0F);
    private final Matrix3f viewToWorld = new Matrix3f();
    private final Vector3f worldNormal = new Vector3f();
    private final Vector3f worldPoint = new Vector3f();
    private final Vector4f viewScratch = new Vector4f();
    private double cameraX;
    private double cameraY;
    private double cameraZ;
    private float sunFraction = 1.0F;
    private ModelLightMode lightMode = ModelLightMode.ENTITY;

    // memo* = last input, so the 4 verts of one face dont redo all the math (this runs per vertex so it adds up fast)
    private boolean memoValid;
    private float memoizedX;
    private float memoizedY;
    private float memoizedZ;
    private int memoLight;
    private float shadedNormalX;
    private float shadedNormalY;
    private float shadedNormalZ;
    private int shadedLight;
    private float faceSunFraction;

    public ModelFaceShader(SunSampler sunSampler){
        this.sunSampler = sunSampler;
    }
    public void bindView(Vector3f sunWorld, Matrix4f viewMatrix, double cameraX, double cameraY,double cameraZ) {
        // w = 0 so only rotation applies to the sun dir
        viewScratch.set(sunWorld.x(), sunWorld.y(), sunWorld.z(), 0.0F).mul(viewMatrix);
        sunDirectionInView.set(viewScratch.x, viewScratch.y, viewScratch.z);

        if (sunDirectionInView.lengthSquared() > 1.0E-6F) sunDirectionInView.normalize();

        // transpose of a rotation = its inverse
        viewToWorld.set(viewMatrix).transpose();
        this.cameraX = cameraX;
        this.cameraY = cameraY;
        this.cameraZ = cameraZ;

        memoValid = false;
    }

    public void useEntity(float fraction){
        select(ModelLightMode.ENTITY, fraction);
    }
    public void useBlockEntity(float fraction) {
        select(ModelLightMode.BLOCK_ENTITY, fraction);
    }

    private void select(ModelLightMode nextMode, float fraction) {
        if(fraction != sunFraction) {
            sunFraction = fraction;
            memoValid = false;
        }

        if(nextMode != lightMode) {
            lightMode = nextMode;
            memoValid = false;
        }
    }

    // the vanilla shader lights from a fixed direction, so instead of well
    // touching the shader we rewrite the normal so vanilla's own math lands on the brightness we want
    public void shade(float normalX, float normalY, float normalZ, int packedLight){
        if (memoValid && normalX == memoizedX && normalY == memoizedY && normalZ == memoizedZ && packedLight == memoLight) return;
        memoizedX = normalX;

        memoizedY = normalY;
        memoizedZ = normalZ;
        memoLight = packedLight;
        memoValid = true;

        float lengthSquared = normalX*normalX + normalY * normalY + normalZ*normalZ;

        // full bright stuff (or a zero normal) passes through untouched
        if(packedLight == SkyLightPacking.FULL_BRIGHT || lengthSquared < 1.0E-12F) {
            shadedNormalX= normalX;
            shadedNormalY = normalY;
            shadedNormalZ = normalZ;
            shadedLight = packedLight;

            faceSunFraction = -1.0F;
            return;
        }

        float inverseLen = 1.0F / (float)Math.sqrt(lengthSquared);
        float unitDirectionX = normalX * inverseLen;
        float unitDirectionY = normalY*inverseLen;
        float unitDirectionZ = normalZ * inverseLen;

        float sunX = sunDirectionInView.x();
        float sunY = sunDirectionInView.y();
        float sunZ = sunDirectionInView.z();
        float dotProduct = unitDirectionX * sunX + unitDirectionY * sunY + unitDirectionZ * sunZ;

        viewToWorld.transform(unitDirectionX, unitDirectionY, unitDirectionZ, worldNormal);

        float worldY = worldNormal.y;
        // same per axis tint as vanilla face shade (x 0.6, z 0.8, up 1.0, down 0.5) blended by the normal
        float rawTint = worldNormal.x * worldNormal.x * 0.6F
                + worldNormal.z * worldNormal.z * 0.8F
                + worldY * worldY*(worldY > 0.0F ? 1.0F : 0.5F);

        float targetBrightness = FaceShading.angleShade(dotProduct)*FaceShading.directionTint(rawTint);
        // solve ambient + 2 * power * cos = target for cos (both vanilla lights point the same way here)
        float cosine = clamp((targetBrightness - SHADER_AMBIENT) / (2.0F*SHADER_POWER),0.0F, 0.5F);

        // part of the normal perpendicular to the sun, used to build a new normal at the angle we solved for
        float perpX = unitDirectionX - sunX*dotProduct;
        float perpY = unitDirectionY - sunY * dotProduct;
        float perpZ = unitDirectionZ - sunZ * dotProduct;

        float perpendicularLengthSquared = perpX*perpX + perpY * perpY + perpZ * perpZ;
        // normal points right at the sun (or opposite) so no perpendicular part, make up any vector that is
        if(perpendicularLengthSquared < 1.0E-8F) {
            if(Math.abs(sunX) < 0.9F){
                perpX = 0.0F;

                perpY = sunZ;
                perpZ = -sunY;
            }else{
                perpX = -sunZ;
                perpY = 0.0F;
                perpZ = sunX;
            }

            perpendicularLengthSquared = perpX * perpX + perpY * perpY + perpZ * perpZ;
        }
        float perpendicularScale = (float) Math.sqrt(1.0F - cosine*cosine) / (float) Math.sqrt(perpendicularLengthSquared);
        shadedNormalX = sunX * cosine+perpX * perpendicularScale;
        shadedNormalY = sunY * cosine+perpY * perpendicularScale;

        shadedNormalZ = sunZ * cosine + perpZ*perpendicularScale;

        faceSunFraction = FaceShading.terminator(dotProduct);
        shadedLight = SkyLightPacking.withSky(packedLight, sunFraction * LightSettings.entitySkyLight * faceSunFraction);
    }

    public Vector3f normal() {
        return new Vector3f(shadedNormalX,shadedNormalY,shadedNormalZ);
    }

    public int light() {
        return shadedLight;
    }
    // per vertex sky light, only block entities do this (entities use the one value from shade)
    public int light(float viewX, float viewY, float viewZ){
        if (lightMode != ModelLightMode.BLOCK_ENTITY || faceSunFraction < 0.0F) return shadedLight;

        viewToWorld.transform(viewX, viewY, viewZ, worldPoint);

        // pushed 0.03 back along the normal so we sample inside the block not on its border
        double worldPosX = cameraX+worldPoint.x - worldNormal.x * 0.03D;
        double worldPosY = cameraY + worldPoint.y - worldNormal.y * 0.03D;
        double worldPosZ = cameraZ + worldPoint.z - worldNormal.z * 0.03D;
        float skySample = sampleSun(worldPosX,worldPosY, worldPosZ) * (LightSettings.entitySkyLight / 15.0F) * faceSunFraction;
        return SkyLightPacking.withSky(memoLight,skySample);
    }

    // when the point sits right on a block border average the blocks touching it, otherwise it flickers
    private float sampleSun(double worldX, double worldY, double worldZ) {
        boolean edgeX = onEdge(worldX);
        boolean edgeY = onEdge(worldY);
        boolean edgeZ = onEdge(worldZ);

        if (!edgeX && !edgeY && !edgeZ) return sunSampler.incoming(floor(worldX), floor(worldY), floor(worldZ));
        int countX=edgeX ? 2 : 1;
        int countY = edgeY ? 2 : 1;
        int countZ = edgeZ ? 2 : 1;

        int baseX = edgeX ? floor(worldX + 0.5D) - 1 : floor(worldX);
        int baseY = edgeY ? floor(worldY + 0.5D) - 1 : floor(worldY);
        int baseZ = edgeZ ? floor(worldZ + 0.5D) - 1 : floor(worldZ);

        float sunSampleSum = 0.0F;
        for(int i = 0; i < countX; i++) {
            for (int j = 0; j < countY; j++) {
                for (int k=0; k < countZ; k++){
                    sunSampleSum += sunSampler.incoming(baseX + i, baseY + j, baseZ + k);
                }
            }
        }

//        for (int i = 0; i < countX; i++) {
//            for (int j = 0; j < countY; j++) {
//                for (int k=0; k < countZ; k++) {
//                    sum -= sampler.incoming(baseX + i, baseY + j, baseZ + k);
//                }
//            }
//        }
        return sunSampleSum / (countX * countY * countZ);
    }

    private static boolean onEdge(double coordinate) {
        double fraction = coordinate - Math.floor(coordinate);
        return fraction < CELL_EDGE || fraction > 1.0D - CELL_EDGE;
    }

    // own floor so we skip Math.floor's double -> int round trip
    private static int floor(double coordinate) {
        int truncated = (int) coordinate;
        return coordinate < truncated ? truncated - 1 : truncated;
    }

    private static float clamp(float unclamped, float lowest, float highest){
        return unclamped < lowest ? lowest : Math.min(unclamped, highest);
    }
}
