package net.distant.cosmos.core.client.render.universe.shadow;

import net.minecraft.client.Minecraft;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.frame.buffer.config.DepthAttachmentConfig;
import net.soul.shade.api.frame.buffer.config.SoulFBOConfig;
import net.soul.shade.api.sampler.SoulSamplerParameter;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ShadowMaps {

    private ShadowMaps() {}
    public static final class LightMatrices {


        private final Matrix4f view;
        private final Matrix4f projection;
        private final Matrix4f projectionView;
        private final Vector3f lightPos;
        private final Vector3f lightDir;

        private LightMatrices(Matrix4f view, Matrix4f projection, Matrix4f projectionView,
                              Vector3f lightPos, Vector3f lightDir) {
            this.view = new Matrix4f(view);
            this.projection = new Matrix4f(projection);
            this.projectionView = new Matrix4f(projectionView);
            this.lightPos = new Vector3f(lightPos);
            this.lightDir = lightDir != null ? new Vector3f(lightDir) : new Vector3f();
        }

        public Matrix4f view() { return new Matrix4f(view); }
        public Matrix4f projection(){ return new Matrix4f(projection); }
        public Matrix4f projectionView() { return new Matrix4f(projectionView); }
        public Vector3f lightPos() { return new Vector3f(lightPos); }
        public Vector3f lightDir(){ return new Vector3f(lightDir); }
    }

    public static final class Builder {


        private Vector3f lightDir = new Vector3f(0.3f,-1.0f, 0.4f).normalize();
        private Vector3f cameraPos = null;
        private float lightDistance = 100f;

        private float left = -40f;
        private float right = 40f;
        private float bottom = -40f;
        private float top = 40f;
        private float near = 0.05f;
        private float far = 2048f;
        private int shadowMapSize = 2048;
        private boolean texelSnap = true;
        private Builder() {}


        public ShadowMaps.Builder lightDir(Vector3f direction){
            this.lightDir = new Vector3f(direction).normalize();
            return this;
        }
        public ShadowMaps.Builder cameraPos(Vector3f position) {
            this.cameraPos = new Vector3f(position);
            return this;
        }


        public ShadowMaps.Builder lightDistance(float distance) {
            this.lightDistance= distance;
            return this;
        }

        public ShadowMaps.Builder frustumExtent(float extent) {
            return frustumExtentX(extent).frustumExtentY(extent);
        }


        public ShadowMaps.Builder frustumExtentX(float extent) {
            this.left= -Math.abs(extent);
            this.right= Math.abs(extent);
            return this;
        }


        public ShadowMaps.Builder frustumExtentY(float extent) {
            this.bottom = -Math.abs(extent);
            this.top = Math.abs(extent);
            return this;
        }
        public ShadowMaps.Builder frustumExtentLeft(float extent) {
            this.left = -Math.abs(extent);
            return this;
        }

        public ShadowMaps.Builder frustumExtentRight(float extent) {
            this.right = Math.abs(extent);
            return this;
        }

        public ShadowMaps.Builder frustumExtentBottom(float extent){
            this.bottom = -Math.abs(extent);
            return this;
        }

        public ShadowMaps.Builder frustumExtentTop(float extent) {
            this.top = Math.abs(extent);
            return this;
        }

        public ShadowMaps.Builder nearPlane(float near) {
            this.near = near;
            return this;
        }

        public ShadowMaps.Builder farPlane(float far) {
            this.far = far;
            return this;
        }

        public ShadowMaps.Builder shadowMapSize(int size) {
            this.shadowMapSize = size;
            return this;
        }

        public ShadowMaps.Builder texelSnap(boolean shouldSnapInstantly) {
            this.texelSnap = shouldSnapInstantly;
            return this;
        }

        public ShadowMaps.LightMatrices build() {
            Vector3f camPos = cameraPos != null ? cameraPos : ShadowMaps.cameraPosition();

            Vector3f lightPos = computeLightPosition(lightDir, camPos, lightDistance);

            Matrix4f view = buildViewMatrix(lightPos, camPos);
            Matrix4f projectionMatrix= buildProjectionMatrix(left, right, bottom, top, near, far);

            if(texelSnap) snapToTexelGrid(projectionMatrix, view, shadowMapSize);

            return new ShadowMaps.LightMatrices(view, projectionMatrix, combinedMatrix(projectionMatrix, view), lightPos, lightDir);
        }
    }

    // todo check if the other builders are used at all
    public static final class RawBuilder {

        private Matrix4f viewOverride = null;
        private Matrix4f projOverride = null;


        private Vector3f lightPos = null;
        private Vector3f lightDir = null;
        private Vector3f target = null;
        private Vector3f upVector = new Vector3f(0f, 1f,0f);
        private Vector3f cameraPos= null;
        private float lightDistance =100f;

        private float left = -40f;
        private float right = 40f;
        private float bottom = -40f;
        private float top = 40f;
        private float near=0.05f;
        private float far = 2048f;


        private int shadowMapSize = 2048;
        private boolean texelSnap = true;

        private RawBuilder() {}

        public ShadowMaps.RawBuilder viewMatrix(Matrix4f view) {
            this.viewOverride = new Matrix4f(view);
            return this;
        }

        public ShadowMaps.RawBuilder projectionMatrix(Matrix4f proj) {
            this.projOverride = new Matrix4f(proj);
            return this;
        }
        public ShadowMaps.RawBuilder lightPos(Vector3f position) {
            this.lightPos = new Vector3f(position);
            return this;
        }

        public ShadowMaps.RawBuilder lightDir(Vector3f direction) {
            this.lightDir= new Vector3f(direction).normalize();
            return this;
        }

        public ShadowMaps.RawBuilder lightDistance(float distance){
            this.lightDistance = distance;
            return this;
        }

        public ShadowMaps.RawBuilder cameraPos(Vector3f position){
            this.cameraPos = new Vector3f(position);
            return this;
        }
        public ShadowMaps.RawBuilder target(Vector3f target) {
            this.target = new Vector3f(target);
            return this;
        }

        public ShadowMaps.RawBuilder upVector(Vector3f upDirection) {
            this.upVector = new Vector3f(upDirection).normalize();
            return this;
        }

        public ShadowMaps.RawBuilder frustumExtent(float extent) {
            return frustumExtentX(extent).frustumExtentY(extent);
        }
        public ShadowMaps.RawBuilder frustumExtentX(float extent) {
            this.left = -Math.abs(extent);
            this.right = Math.abs(extent);
            return this;
        }

        public ShadowMaps.RawBuilder frustumExtentY(float extent){
            this.bottom = -Math.abs(extent);
            this.top = Math.abs(extent);
            return this;
        }

        public ShadowMaps.RawBuilder frustumLeft(float left){
            this.left = left;
            return this;
        }

        public ShadowMaps.RawBuilder frustumRight(float right){
            this.right=right;
            return this;
        }

        public ShadowMaps.RawBuilder frustumBottom(float bottom){
            this.bottom = bottom;
            return this;
        }

        public ShadowMaps.RawBuilder frustumTop(float top) {
            this.top = top;
            return this;
        }

        public ShadowMaps.RawBuilder nearPlane(float near){
            this.near = near;
            return this;
        }
        public ShadowMaps.RawBuilder farPlane(float far){
            this.far= far;
            return this;
        }

        public ShadowMaps.RawBuilder shadowMapSize(int size) {
            this.shadowMapSize = size;
            return this;
        }
        public ShadowMaps.RawBuilder snapToTexelGrid(boolean shouldSnapInstantly) {
            this.texelSnap = shouldSnapInstantly;
            return this;
        }

        public ShadowMaps.LightMatrices build() {
            Vector3f camPos = cameraPos != null ? cameraPos : ShadowMaps.cameraPosition();

            Vector3f resolvedLightDir= lightDir;
            Vector3f resolvedLightPos;

            if (lightPos != null) {
                resolvedLightPos =lightPos;
                if (resolvedLightDir == null){
                    resolvedLightDir = new Vector3f(camPos).sub(lightPos).normalize();
                }
            }else {
                if(resolvedLightDir == null) {
                    resolvedLightDir = new Vector3f(0.3f, -1.0f, 0.4f).normalize();
                }
                resolvedLightPos = computeLightPosition(resolvedLightDir, camPos, lightDistance);
            }

            Vector3f resolvedTgt = target != null ? target : camPos;

            Matrix4f view =viewOverride != null
                    ? viewOverride
                    : new Matrix4f().lookAt(resolvedLightPos, resolvedTgt, upVector);

            Matrix4f projectionMatrix = projOverride != null
                    ? projOverride
                    : buildProjectionMatrix(left, right, bottom, top, near, far);


            if (texelSnap) ShadowMaps.snapToTexelGrid(projectionMatrix, view, shadowMapSize);
            return new ShadowMaps.LightMatrices(view, projectionMatrix, combinedMatrix(projectionMatrix, view),
                    resolvedLightPos, resolvedLightDir);
        }
    }

    public static ShadowMaps.Builder builder() {
        return new ShadowMaps.Builder();
    }

    public static ShadowMaps.RawBuilder fromScratch() {
        return new ShadowMaps.RawBuilder();
    }

    public static ShadowMaps.LightMatrices buildLightMatrices(Vector3f lightDir, int shadowMapSize) {
        return builder()
                .lightDir(lightDir)
                .shadowMapSize(shadowMapSize)
                .build();
    }

    public static ShadowMaps.LightMatrices buildLightMatrices(Vector3f lightDir, Vector3f cameraPos,
                                                                  float lightDistance, float frustumHalfExtent,
                                                                  float nearPlane, float farPlane,
                                                                  int shadowMapSize){
        return builder()
                .lightDir(lightDir)
                .cameraPos(cameraPos)
                .lightDistance(lightDistance)
                .frustumExtent(frustumHalfExtent)
                .nearPlane(nearPlane)
                .farPlane(farPlane)
                .shadowMapSize(shadowMapSize)
                .build();
    }

    public static Vector3f computeLightPosition(Vector3f lightDir, Vector3f anchor, float distance) {
        return new Vector3f(anchor).sub(new Vector3f(lightDir).mul(distance));
    }
    public static Matrix4f buildViewMatrix(Vector3f lightPos, Vector3f targetPos) {
        return buildViewMatrix(lightPos, targetPos, new Vector3f(0f, 1f, 0f));
    }

    public static Matrix4f buildViewMatrix(Vector3f lightPos, Vector3f targetPos, Vector3f upDirection) {
        return new Matrix4f().lookAt(lightPos, targetPos, upDirection);
    }


    public static Matrix4f buildProjectionMatrix(float halfExtent, float near, float far) {
        return buildProjectionMatrix(-halfExtent, halfExtent, -halfExtent, halfExtent, near,far);
    }

    public static Matrix4f buildProjectionMatrix(float halfExtentX,float halfExtentY,
                                                 float near, float far) {
        return buildProjectionMatrix(-halfExtentX,halfExtentX,-halfExtentY, halfExtentY, near, far);
    }
    public static Matrix4f buildProjectionMatrix(float left, float right,
                                                 float bottom, float top,
                                                 float near, float far) {
        return new Matrix4f().ortho(left, right, bottom, top, near, far);
    }

    public static void snapToTexelGrid(Matrix4f projection, Matrix4f view, int shadowMapSize) {
        // shifts the projection by the rouding error so the origin lands on a texel
        Matrix4f projView = projection.mul(view, new Matrix4f());
        Vector4f originNdc = projView.transform(new Vector4f(0f, 0f, 0f, 1f));
        originNdc.div(originNdc.w);

        float halfTexels = shadowMapSize / 2f;
        float snapOffX = Math.round(originNdc.x * halfTexels) - (originNdc.x * halfTexels);
        float snapOffY = Math.round(originNdc.y * halfTexels) - (originNdc.y * halfTexels);

        projection.m30(projection.m30() + snapOffX / halfTexels);
        projection.m31(projection.m31() + snapOffY / halfTexels);
    }

    public static Matrix4f combinedMatrix(Matrix4f projection, Matrix4f view) {
        return projection.mul(view, new Matrix4f());
    }

    public static SoulFBO buildFBO(int size){
        return buildFBO(size, SoulSamplerParameter.Nearest, SoulSamplerParameter.Nearest);
    }

    public static SoulFBO buildFBO(int size, SoulSamplerParameter minFilter,
                                   SoulSamplerParameter magFilter) {
        return new SoulFBO(SoulFBOConfig
                .create(size, size)
                .withDepthAttachment(
                        DepthAttachmentConfig.depth32fTexture()
                                .minFilter(minFilter)
                                .magFilter(magFilter)
                                .wrap(SoulSamplerParameter.ClampToBorder)
                                .borderColor(1f, 1f, 1f, 1f)
                )
                .autoClear(true)
                .clearBuffers(false, true, false)
                .clearDepthValue(1.0f)
                .build()
        );
    }

    public static Vector3f cameraPosition() {
        return Minecraft.getInstance()
                .gameRenderer
                .getMainCamera()
                .getPosition()
                .toVector3f();
    }
}