package io.github.caioneves214.newbiomesplux.client.halo;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import io.github.caioneves214.newbiomesplux.client.ClientConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws the light of luminous blocks over the fog, which would otherwise hide them.
 *
 * <p>Each halo is a ball of lit air. The shader adds up the light between the eye and whatever is drawn at each pixel, so
 * trunks and ground in front of a halo hide it, and those inside it cut it softly. That takes the depth of the scene, which
 * Sodium fills the same way as the game.
 */
public final class HaloRenderer {
    /** The far halos have a share of their own, so that the lights near the player never crowd them out. */
    private static final int FAR_SHARE = 4;
    /** How much of the forest's fog is around the camera, from 0 to 1, as {@code ForestFog} last saw it. */
    private static volatile float forestShare;
    /** Set by {@link HaloMeter}, which turns the halos off and on to measure what they cost. */
    private static boolean paused;
    /** How many halos there were at the last tick, for the meter. */
    private static int count;
    private final HaloFinder finder = new HaloFinder();
    private final Glints glints = new Glints();
    private List<Halo> halos = List.of();
    @Nullable
    private ShaderInstance shader;
    /** A copy of the depth, because the screen's own cannot be read while drawing to it. */
    @Nullable
    private RenderTarget sceneDepth;
    private float fogStart;
    private float fogEnd;

    private HaloRenderer() {
    }

    /** Told every tick by the fog: the deeper in the forest, the fainter the tree's light from afar. */
    public static void setForestShare(float share) {
        forestShare = share;
    }

    /** Off as if the limit were 0, finder and glints included, so that the meter counts all they cost. */
    static void pause(boolean pause) {
        paused = pause;
    }

    static int count() {
        return count;
    }

    public static void register(IEventBus modBus, IEventBus gameBus) {
        HaloRenderer renderer = new HaloRenderer();
        modBus.addListener(renderer::loadShader);
        Glints.register(modBus);
        HaloMeter.register(gameBus);
        gameBus.addListener(renderer::tick);
        gameBus.addListener(renderer::draw);
    }

    private void loadShader(RegisterShadersEvent event) {
        try {
            ShaderInstance halo = new ShaderInstance(event.getResourceProvider(), NewBiomesPlux.id("halo"), DefaultVertexFormat.POSITION_TEX_COLOR);
            event.registerShader(halo, loaded -> this.shader = loaded);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        int limit = ClientConfig.MAX_HALOS.get();
        if (minecraft.level == null || limit == 0 || paused) {
            this.finder.clear();
            this.glints.clear();
            this.halos = List.of();
            count = 0;
            return;
        }

        Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
        this.finder.tick(minecraft.level, eye);
        this.glints.tick(minecraft, this.finder.farLights());
        List<Halo> halos = new ArrayList<>(this.finder.nearest(eye, limit));
        int far = Math.max(1, limit / FAR_SHARE);
        List<Halo> glints = this.glints.halos(eye);
        halos.addAll(this.finder.far(eye, far - Math.min(glints.size(), far / 2)));
        halos.addAll(glints.subList(0, Math.min(glints.size(), far / 2)));
        this.halos = halos;
        count = halos.size();
    }

    private void draw(RenderLevelStageEvent event) {
        if (this.halos.isEmpty() || isBlinded(event.getCamera())) {
            return;
        }

        // The solid world is drawn, with its fog. Both the fog and, with Fabulous graphics, the depth are gone by the end.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            this.fogStart = RenderSystem.getShaderFogStart();
            this.fogEnd = RenderSystem.getShaderFogEnd();
            this.copyDepth(Minecraft.getInstance().getMainRenderTarget());
        }

        // Everything but the player's hand is drawn.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            MeshData mesh = this.buildMesh(event.getCamera().getPosition(), event.getFrustum());
            if (mesh != null) {
                this.drawMesh(mesh, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
        }
    }

    private void drawMesh(MeshData mesh, Matrix4f modelView, Matrix4f projection) {
        RenderSystem.setShader(() -> this.shader);
        RenderSystem.setShaderTexture(0, this.sceneDepth.getDepthTextureId());
        this.shader.safeGetUniform("InverseProjMat").set(new Matrix4f(projection).invert());
        RenderSystem.getModelViewStack().pushMatrix().mul(modelView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        // Adds light on top of light without ever burning out to white.
        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR);
        RenderSystem.disableDepthTest(); // the shader does it, softly
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        BufferUploader.drawWithShader(mesh);

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** One square per halo. The shader turns it to the camera and gives it the size of the ball. */
    @Nullable
    private MeshData buildMesh(Vec3 eye, Frustum frustum) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float farLight = Halo.farLight(forestShare);
        for (Halo halo : this.halos) {
            double distance = halo.distanceTo(eye.x, eye.y, eye.z);
            float fog = Halo.rise(distance, this.fogStart, this.fogEnd);
            float radius = halo.radius(fog);
            // Fades out before the camera gets inside the ball.
            float strength = halo.strength(distance, this.finder.reach(), fog) * Mth.clamp((float)distance / radius - 1.2F, 0.0F, 1.0F)
                * (halo.far() ? farLight : 1.0F);
            if (strength <= 0.0F || !frustum.isVisible(AABB.ofSize(new Vec3(halo.x(), halo.y(), halo.z()), 2.0 * radius, 2.0 * radius, 2.0 * radius))) {
                continue;
            }

            float x = (float)(halo.x() - eye.x);
            float y = (float)(halo.y() - eye.y);
            float z = (float)(halo.z() - eye.z);
            int color = FastColor.ARGB32.color(Math.min(255, Math.round(strength * 255.0F)), halo.glow().color());
            buffer.addVertex(x, y, z).setUv(-radius, -radius).setColor(color);
            buffer.addVertex(x, y, z).setUv(radius, -radius).setColor(color);
            buffer.addVertex(x, y, z).setUv(radius, radius).setColor(color);
            buffer.addVertex(x, y, z).setUv(-radius, radius).setColor(color);
        }

        return buffer.build();
    }

    private void copyDepth(RenderTarget screen) {
        if (this.sceneDepth == null) {
            this.sceneDepth = new TextureTarget(screen.width, screen.height, true, Minecraft.ON_OSX);
        } else if (this.sceneDepth.width != screen.width || this.sceneDepth.height != screen.height) {
            this.sceneDepth.resize(screen.width, screen.height, Minecraft.ON_OSX);
        }

        // Another mod may have changed the format of the screen's depth, and a copy demands equal formats.
        if (screen.isStencilEnabled()) {
            this.sceneDepth.enableStencil();
        }

        this.sceneDepth.copyDepthFrom(screen);
        screen.bindWrite(true);
    }

    /** The halos ignore the fog of the forest, not what takes the player's sight away. */
    private static boolean isBlinded(Camera camera) {
        FogType fluid = camera.getFluidInCamera();
        return fluid == FogType.LAVA
            || fluid == FogType.POWDER_SNOW
            || camera.getEntity() instanceof LivingEntity viewer && (viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS));
    }
}
