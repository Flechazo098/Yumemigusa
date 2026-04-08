package com.flechazo.yumemigusa.neoforge.mixin;

import com.flechazo.yumemigusa.client.LeafGpuRenderBridge;
import com.flechazo.yumemigusa.client.LeafGpuShaderRegistry;
import com.flechazo.yumemigusa.compat.YumemigusaFallingLeafParticle;
import com.flechazo.yumemigusa.config.FallingLeavesCompatMode;
import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import com.flechazo.yumemigusa.physics.AerodynamicModel;
import com.flechazo.yumemigusa.physics.LeafMotionState;
import com.flechazo.yumemigusa.physics.WindField;
import com.flechazo.yumemigusa.system.LeafAnimationClock;
import com.flechazo.yumemigusa.system.WeatherModifier;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.cheaterpaul.fallingleaves.data.LeafTypeLoader;
import de.cheaterpaul.fallingleaves.util.FallingLeafParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(FallingLeafParticle.class)
public abstract class FallingLeavesNeoCompatMixin extends TextureSheetParticle implements LeafMotionState, YumemigusaFallingLeafParticle {
    @Unique
    private static final ParticleRenderType YUMEMIGUSA_GPU_LEAVES_SHEET_TRANSLUCENT = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(final Tesselator tesselator, final TextureManager textureManager) {
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> {
                if (LeafGpuShaderRegistry.ready()) {
                    return LeafGpuShaderRegistry.shader();
                }
                return GameRenderer.getParticleShader();
            });
            RenderSystem.setShaderTexture(0, LeafTypeLoader.LEAVES_ATLAS);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "YUMEMIGUSA_FALLINGLEAVES_GPU_SHEET_TRANSLUCENT";
        }
    };

    @Unique private long yumemigusaSeed;
    @Unique private double yumemigusaNoisePhase;
    @Unique private int yumemigusaInitialLifetime;
    @Unique private int yumemigusaAliveTicks;
    @Unique private Vec3 yumemigusaCachedWind = Vec3.ZERO;
    @Unique private float yumemigusaCachedTotalWind = 1.0F;
    @Unique private Vec3 yumemigusaCachedHorizontalAccel = Vec3.ZERO;
    @Unique private double yumemigusaCachedLift;
    @Unique private int yumemigusaLastDynamicsSampleTick = Integer.MIN_VALUE;
    @Unique private boolean yumemigusaHasMotionCache;
    @Unique private double yumemigusaBaseXd;
    @Unique private double yumemigusaBaseYd;
    @Unique private double yumemigusaBaseZd;
    @Unique private boolean yumemigusaHasBaseVelocity;

    protected FallingLeavesNeoCompatMixin(final ClientLevel level, final double x, final double y, final double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void yumemigusa$onInit(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return;
        }

        this.lifetime = Math.max(1, Mth.floor((float)this.lifetime * (float)config.lifetimeMultiplier()));
        this.yumemigusaInitialLifetime = this.lifetime;

        float sizeScale = (float)config.sizeMultiplier();
        this.quadSize *= sizeScale;
        this.setSize(this.bbWidth * sizeScale, this.bbHeight * sizeScale);
        this.yd *= config.initialFallSpeedMultiplier();
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void yumemigusa$useGpuRenderType(final CallbackInfoReturnable<ParticleRenderType> cir) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return;
        }
        if (LeafGpuRenderBridge.isGpuTrajectoryActive(config)) {
            // FallingLeaves NeoForge uses a custom atlas; bind it here to avoid invisible particles.
            cir.setReturnValue(YUMEMIGUSA_GPU_LEAVES_SHEET_TRANSLUCENT);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void yumemigusa$captureBaseVelocity(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            this.yumemigusaHasBaseVelocity = false;
            return;
        }
        if (config.fallingLeavesCompatMode() != FallingLeavesCompatMode.OVERRIDE) {
            this.yumemigusaHasBaseVelocity = false;
            return;
        }

        this.yumemigusa$sanitizeMotionState();
        this.yumemigusaBaseXd = this.xd;
        this.yumemigusaBaseYd = this.yd;
        this.yumemigusaBaseZd = this.zd;
        this.yumemigusaHasBaseVelocity = true;
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lde/cheaterpaul/fallingleaves/util/FallingLeafParticle;move(DDD)V", shift = At.Shift.BEFORE)
    )
    private void yumemigusa$enhancedTick(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return;
        }
        this.yumemigusa$sanitizeMotionState();

        if (config.fallingLeavesCompatMode() == FallingLeavesCompatMode.OVERRIDE && this.yumemigusaHasBaseVelocity) {
            this.xd = this.yumemigusaBaseXd;
            this.yd = this.yumemigusaBaseYd - 0.04D * (double)this.gravity;
            this.zd = this.yumemigusaBaseZd;
            this.yumemigusa$sanitizeMotionState();
        }

        if (this.yumemigusaSeed == 0L) {
            this.yumemigusaSeed = (Double.doubleToLongBits(this.x) * 31L) ^ (this.level.getGameTime() * 104729L);
            this.yumemigusaNoisePhase = (double)(this.yumemigusaSeed & 0xFFFFL) / 65535.0 * Math.PI * 2.0;
        }
        if (this.yumemigusaInitialLifetime <= 0) {
            this.yumemigusaInitialLifetime = Math.max(1, this.lifetime);
        }
        this.yumemigusaAliveTicks = Math.min(this.yumemigusaAliveTicks + 1, this.yumemigusaInitialLifetime);

        float relativeAge = Mth.clamp((float)this.yumemigusaAliveTicks / (float)this.yumemigusaInitialLifetime, 0.0F, 1.0F);
        double animationTime = LeafAnimationClock.animationTime(this.level, config);

        if (LeafGpuRenderBridge.isGpuTrajectoryActive(config)) {
            this.yumemigusa$applyGpuApproximateCpuDynamics(config, relativeAge, animationTime);
            return;
        }

        int sampleInterval = this.yumemigusa$resolvePhysicsSampleInterval(config);
        if (!this.yumemigusaHasMotionCache || this.yumemigusaAliveTicks - this.yumemigusaLastDynamicsSampleTick >= sampleInterval) {
            this.yumemigusaCachedTotalWind = WeatherModifier.totalWindMultiplier(this.level, this.x, this.y, this.z, 1.0F);
            this.yumemigusaCachedWind = WindField.sample(this.level, this.x, this.y, this.z, this.yumemigusaAliveTicks, this.yumemigusaSeed, animationTime);
            this.yumemigusaLastDynamicsSampleTick = this.yumemigusaAliveTicks;
            this.yumemigusaHasMotionCache = true;
        }

        float totalWind = this.yumemigusaCachedTotalWind;
        Vec3 accel = AerodynamicModel.horizontalAcceleration(
                this.yumemigusaCachedWind,
                animationTime,
                relativeAge,
                this.yumemigusaNoisePhase,
                totalWind,
                config
        );

        double visibility = config.visibilityBoost();
        this.xd += accel.x * 0.0025 * visibility;
        this.zd += accel.z * 0.0025 * visibility;

        double horizontalSpeed = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
        this.yd += AerodynamicModel.flutterLift(
                animationTime,
                relativeAge,
                this.yumemigusaSeed,
                totalWind,
                horizontalSpeed,
                config
        ) * visibility;

        float baseFriction = (float)Mth.clamp(config.baseFriction(), 0.7, 1.0);
        float maxFriction = (float)Mth.clamp(config.maxFriction(), baseFriction, 1.0);
        if (totalWind > config.frictionStormThreshold()) {
            this.friction = Math.min(maxFriction, (float)(baseFriction + totalWind * config.stormFrictionScale()));
        } else {
            this.friction = baseFriction;
        }

        this.yumemigusa$ensureHorizontalMotionFloor();
        this.yumemigusa$sanitizeMotionState();
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lde/cheaterpaul/fallingleaves/util/FallingLeafParticle;move(DDD)V", shift = At.Shift.AFTER)
    )
    private void yumemigusa$stabilizeAfterMove(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled() || this.removed) {
            return;
        }

        this.xd *= this.friction;
        this.yd *= this.friction;
        this.zd *= this.friction;

        this.yumemigusa$sanitizeMotionState();
        if (this.onGround) {
            return;
        }

        // move(...) can zero horizontal axes after collision resolution; keep an epsilon to avoid one-tick vanish.
        this.yumemigusa$ensureHorizontalMotionFloor();
        this.yumemigusa$sanitizeMotionState();
    }

    @Unique
    private void yumemigusa$applyGpuApproximateCpuDynamics(
            final LeafTrajectoryConfig config,
            final float relativeAge,
            final double animationTime
    ) {
        int sampleInterval = this.yumemigusa$resolveGpuPhysicsSampleInterval(config);
        if (!this.yumemigusaHasMotionCache || this.yumemigusaAliveTicks - this.yumemigusaLastDynamicsSampleTick >= sampleInterval) {
            this.yumemigusaCachedTotalWind = WeatherModifier.totalWindMultiplier(this.level, this.x, this.y, this.z, 1.0F);
            this.yumemigusaCachedWind = WindField.sample(this.level, this.x, this.y, this.z, this.yumemigusaAliveTicks, this.yumemigusaSeed, animationTime);
            this.yumemigusaCachedHorizontalAccel = AerodynamicModel.horizontalAcceleration(
                    this.yumemigusaCachedWind,
                    animationTime,
                    relativeAge,
                    this.yumemigusaNoisePhase,
                    this.yumemigusaCachedTotalWind,
                    config
            );
            double horizontalSpeed = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
            this.yumemigusaCachedLift = AerodynamicModel.flutterLift(
                    animationTime,
                    relativeAge,
                    this.yumemigusaSeed,
                    this.yumemigusaCachedTotalWind,
                    horizontalSpeed,
                    config
            );
            this.yumemigusaLastDynamicsSampleTick = this.yumemigusaAliveTicks;
            this.yumemigusaHasMotionCache = true;
        }

        double visibility = config.visibilityBoost();
        this.xd += this.yumemigusaCachedHorizontalAccel.x * 0.0025 * visibility;
        this.zd += this.yumemigusaCachedHorizontalAccel.z * 0.0025 * visibility;
        this.yd += this.yumemigusaCachedLift * visibility;

        float totalWind = this.yumemigusaCachedTotalWind;
        float baseFriction = (float)Mth.clamp(config.baseFriction(), 0.7, 1.0);
        float maxFriction = (float)Mth.clamp(config.maxFriction(), baseFriction, 1.0);
        if (totalWind > config.frictionStormThreshold()) {
            this.friction = Math.min(maxFriction, (float)(baseFriction + totalWind * config.stormFrictionScale()));
        } else {
            this.friction = baseFriction;
        }

        this.yumemigusa$ensureHorizontalMotionFloor();
        this.yumemigusa$sanitizeMotionState();
    }

    @Unique
    private int yumemigusa$resolveGpuPhysicsSampleInterval(final LeafTrajectoryConfig config) {
        int interval = Math.max(1, config.physicsSampleIntervalTicks());
        return switch (config.cpuOptimizationLevel()) {
            case OFF -> interval;
            case BALANCED -> Math.max(interval, 2);
            case AGGRESSIVE -> Math.max(interval, 3);
        };
    }

    @Unique
    private int yumemigusa$resolvePhysicsSampleInterval(final LeafTrajectoryConfig config) {
        int interval = Math.max(1, config.physicsSampleIntervalTicks());
        if (config.gpuTrajectoryRequested() && !config.gpuTrajectoryActive()) {
            interval = Math.max(interval, 3);
        }

        return switch (config.cpuOptimizationLevel()) {
            case OFF -> interval;
            case BALANCED -> Math.max(interval, 2);
            case AGGRESSIVE -> Math.max(interval, 4);
        };
    }

    @Unique
    private void yumemigusa$ensureHorizontalMotionFloor() {
        final double floor = 1.0E-4;
        if (Math.abs(this.xd) < floor) {
            this.xd = this.yumemigusa$axisFloor(floor, true);
        }
        if (Math.abs(this.zd) < floor) {
            this.zd = this.yumemigusa$axisFloor(floor, false);
        }
    }

    @Unique
    private double yumemigusa$axisFloor(final double floor, final boolean xAxis) {
        long hash = this.yumemigusaSeed == 0L
                ? (Double.doubleToLongBits(this.x) * 31L) ^ (Double.doubleToLongBits(this.z) * 131L)
                : this.yumemigusaSeed;
        hash ^= (long)this.yumemigusaAliveTicks * 0x9E3779B97F4A7C15L;
        hash ^= xAxis ? 0xA24BAED4963EE407L : 0x9FB21C651E98DF25L;
        return ((hash & 1L) == 0L) ? floor : -floor;
    }

    @Unique
    private void yumemigusa$sanitizeMotionState() {
        if (!Double.isFinite(this.xd)) {
            this.xd = this.yumemigusa$axisFloor(1.0E-4, true);
        }
        if (!Double.isFinite(this.yd)) {
            this.yd = -7.5E-4;
        }
        if (!Double.isFinite(this.zd)) {
            this.zd = this.yumemigusa$axisFloor(1.0E-4, false);
        }
        if (!Double.isFinite(this.x)) {
            this.x = Double.isFinite(this.xo) ? this.xo : 0.0;
        }
        if (!Double.isFinite(this.y)) {
            this.y = Double.isFinite(this.yo) ? this.yo : this.level.getMinBuildHeight() + 1.0;
        }
        if (!Double.isFinite(this.z)) {
            this.z = Double.isFinite(this.zo) ? this.zo : 0.0;
        }
    }

    @Override
    public Vec3 yumemigusa$getCachedWind() {
        return this.yumemigusaCachedWind;
    }

    @Override
    public float yumemigusa$getCachedTotalWind() {
        return this.yumemigusaCachedTotalWind;
    }

    @Override
    public int yumemigusa$getAliveTicks() {
        return this.yumemigusaAliveTicks;
    }

    @Override
    public boolean yumemigusa$hasMotionCache() {
        return this.yumemigusaHasMotionCache;
    }
}
