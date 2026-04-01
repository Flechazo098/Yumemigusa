package com.flechazo.yumemigusa.mixin;

import com.flechazo.yumemigusa.client.LeafGpuRenderBridge;
import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import com.flechazo.yumemigusa.physics.AerodynamicModel;
import com.flechazo.yumemigusa.physics.LeafMotionState;
import com.flechazo.yumemigusa.physics.WindField;
import com.flechazo.yumemigusa.system.LeafAnimationClock;
import com.flechazo.yumemigusa.system.WeatherModifier;
import com.mojang.logging.LogUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.slf4j.Logger;

import java.util.concurrent.atomic.AtomicInteger;

@Mixin(FallingLeavesParticle.class)
public abstract class FallingLeavesParticleMixin extends SingleQuadParticle implements LeafMotionState {
    @Unique private static final Logger YUMEMIGUSA_LOGGER = LogUtils.getLogger();
    @Unique private static final AtomicInteger YUMEMIGUSA_CHERRY_REMOVE_LOG_COUNT = new AtomicInteger();
    @Unique private static final AtomicInteger YUMEMIGUSA_CHERRY_SPAWN_LOG_COUNT = new AtomicInteger();
    @Unique private static final AtomicInteger YUMEMIGUSA_CHERRY_TRACE_ASSIGN = new AtomicInteger();
    @Unique private static final int YUMEMIGUSA_DEBUG_LOG_LIMIT = 160;

    @Unique private long yumemigusa$yumemigusaSeed;
    @Unique private double yumemigusa$yumemigusaNoisePhase;
    @Unique private int yumemigusa$yumemigusaInitialLifetime;
    @Unique private int yumemigusa$yumemigusaAliveTicks;
    @Unique private Vec3 yumemigusa$yumemigusaCachedWind = Vec3.ZERO;
    @Unique private float yumemigusa$yumemigusaCachedTotalWind = 1.0F;
    @Unique private Vec3 yumemigusa$yumemigusaCachedHorizontalAccel = Vec3.ZERO;
    @Unique private double yumemigusa$yumemigusaCachedLift;
    @Unique private int yumemigusa$yumemigusaLastDynamicsSampleTick = Integer.MIN_VALUE;
    @Unique private boolean yumemigusa$yumemigusaHasMotionCache;
    @Unique private boolean yumemigusa$cherryLike;
    @Unique private int yumemigusa$traceId = -1;
    @Unique private int yumemigusa$traceLogTicks;

    protected FallingLeavesParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void yumemigusa$onInit(
            ClientLevel level,
            double x,
            double y,
            double z,
            TextureAtlasSprite sprite,
            float fallAcceleration,
            float sideAcceleration,
            boolean swirl,
            boolean flowAway,
            float scale,
            float startVelocity,
            CallbackInfo ci
    ) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        this.yumemigusa$cherryLike = flowAway && !swirl && startVelocity == 0.0F;
        if (!config.enabled()) {
            return;
        }

        this.lifetime = Math.max(1, Mth.floor((float)this.lifetime * (float)config.lifetimeMultiplier()));
        this.yumemigusa$yumemigusaInitialLifetime = this.lifetime;

        float sizeScale = (float)config.sizeMultiplier();
        this.quadSize *= sizeScale;
        this.setSize(this.bbWidth * sizeScale, this.bbHeight * sizeScale);
        this.yd *= config.initialFallSpeedMultiplier();

        if (this.yumemigusa$cherryLike) {
            int trace = YUMEMIGUSA_CHERRY_TRACE_ASSIGN.getAndIncrement();
            if (trace < 6) {
                this.yumemigusa$traceId = trace;
            }
        }
    }

    @Inject(method = "getLayer", at = @At("HEAD"), cancellable = true)
    private void yumemigusa$useGpuLayer(final CallbackInfoReturnable<SingleQuadParticle.Layer> cir) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return;
        }
        if (LeafGpuRenderBridge.isGpuTrajectoryActive(config)) {
            cir.setReturnValue(LeafGpuRenderBridge.gpuLayer());
        }
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/FallingLeavesParticle;move(DDD)V", shift = At.Shift.BEFORE)
    )
    private void yumemigusa$enhancedTick(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return;
        }
        this.yumemigusa$sanitizeMotionState();

        if (this.yumemigusa$yumemigusaSeed == 0L) {
            this.yumemigusa$yumemigusaSeed = (Double.doubleToLongBits(this.x) * 31L) ^ (this.level.getGameTime() * 104729L);
            this.yumemigusa$yumemigusaNoisePhase = (double)(this.yumemigusa$yumemigusaSeed & 0xFFFFL) / 65535.0 * Math.PI * 2.0;
        }
        if (this.yumemigusa$yumemigusaInitialLifetime <= 0) {
            this.yumemigusa$yumemigusaInitialLifetime = Math.max(1, this.lifetime);
        }
        this.yumemigusa$yumemigusaAliveTicks = Math.min(this.yumemigusa$yumemigusaAliveTicks + 1, this.yumemigusa$yumemigusaInitialLifetime);
        float relativeAge = Mth.clamp((float)this.yumemigusa$yumemigusaAliveTicks / (float)this.yumemigusa$yumemigusaInitialLifetime, 0.0F, 1.0F);
        double animationTime = LeafAnimationClock.animationTime(this.level, config);
        if (LeafGpuRenderBridge.isGpuTrajectoryActive(config)) {
            this.yumemigusa$applyGpuApproximateCpuDynamics(config, relativeAge, animationTime);
            return;
        }

        int sampleInterval = this.yumemigusa$resolvePhysicsSampleInterval(config);
        if (!this.yumemigusa$yumemigusaHasMotionCache || this.yumemigusa$yumemigusaAliveTicks - this.yumemigusa$yumemigusaLastDynamicsSampleTick >= sampleInterval) {
            this.yumemigusa$yumemigusaCachedTotalWind = WeatherModifier.totalWindMultiplier(this.level, this.x, this.y, this.z, 1.0F);
            this.yumemigusa$yumemigusaCachedWind = WindField.sample(this.level, this.x, this.y, this.z, this.yumemigusa$yumemigusaAliveTicks, this.yumemigusa$yumemigusaSeed, animationTime);
            this.yumemigusa$yumemigusaLastDynamicsSampleTick = this.yumemigusa$yumemigusaAliveTicks;
            this.yumemigusa$yumemigusaHasMotionCache = true;
        }

        float totalWind = this.yumemigusa$yumemigusaCachedTotalWind;
        Vec3 accel = AerodynamicModel.horizontalAcceleration(
                this.yumemigusa$yumemigusaCachedWind,
                animationTime,
                relativeAge,
                this.yumemigusa$yumemigusaNoisePhase,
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
                this.yumemigusa$yumemigusaSeed,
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
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/FallingLeavesParticle;move(DDD)V", shift = At.Shift.AFTER)
    )
    private void yumemigusa$stabilizeAfterMove(final CallbackInfo ci) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled() || this.removed) {
            return;
        }
        this.yumemigusa$sanitizeMotionState();
        if (this.onGround) {
            this.yumemigusa$logRemoval("POST_MOVE_ON_GROUND");
            return;
        }

        // move(...) can zero one horizontal axis after collision resolution.
        // Vanilla then removes the particle on (xd == 0 || zd == 0), so keep an epsilon here too.
        this.yumemigusa$ensureHorizontalMotionFloor();
        this.yumemigusa$sanitizeMotionState();
        if (this.lifetime < 299 && (this.xd == 0.0 || this.zd == 0.0)) {
            this.yumemigusa$logRemoval("POST_MOVE_AXIS_ZERO");
        }
        this.yumemigusa$logTraceTick();
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/FallingLeavesParticle;remove()V", ordinal = 0)
    )
    private void yumemigusa$logLifetimeRemoval(final CallbackInfo ci) {
        this.yumemigusa$logRemoval("LIFETIME");
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/FallingLeavesParticle;remove()V", ordinal = 1)
    )
    private void yumemigusa$logConditionalRemoval(final CallbackInfo ci) {
        this.yumemigusa$logRemoval("CONDITIONAL");
    }

    @Unique
    private void yumemigusa$applyGpuApproximateCpuDynamics(
            final LeafTrajectoryConfig config,
            final float relativeAge,
            final double animationTime
    ) {
        int sampleInterval = this.yumemigusa$resolveGpuPhysicsSampleInterval(config);
        if (!this.yumemigusa$yumemigusaHasMotionCache || this.yumemigusa$yumemigusaAliveTicks - this.yumemigusa$yumemigusaLastDynamicsSampleTick >= sampleInterval) {
            this.yumemigusa$yumemigusaCachedTotalWind = WeatherModifier.totalWindMultiplier(this.level, this.x, this.y, this.z, 1.0F);
            this.yumemigusa$yumemigusaCachedWind = WindField.sample(this.level, this.x, this.y, this.z, this.yumemigusa$yumemigusaAliveTicks, this.yumemigusa$yumemigusaSeed, animationTime);
            this.yumemigusa$yumemigusaCachedHorizontalAccel = AerodynamicModel.horizontalAcceleration(
                    this.yumemigusa$yumemigusaCachedWind,
                    animationTime,
                    relativeAge,
                    this.yumemigusa$yumemigusaNoisePhase,
                    this.yumemigusa$yumemigusaCachedTotalWind,
                    config
            );
            double horizontalSpeed = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
            this.yumemigusa$yumemigusaCachedLift = AerodynamicModel.flutterLift(
                    animationTime,
                    relativeAge,
                    this.yumemigusa$yumemigusaSeed,
                    this.yumemigusa$yumemigusaCachedTotalWind,
                    horizontalSpeed,
                    config
            );
            this.yumemigusa$yumemigusaLastDynamicsSampleTick = this.yumemigusa$yumemigusaAliveTicks;
            this.yumemigusa$yumemigusaHasMotionCache = true;
        }

        double visibility = config.visibilityBoost();
        this.xd += this.yumemigusa$yumemigusaCachedHorizontalAccel.x * 0.0025 * visibility;
        this.zd += this.yumemigusa$yumemigusaCachedHorizontalAccel.z * 0.0025 * visibility;
        this.yd += this.yumemigusa$yumemigusaCachedLift * visibility;

        float totalWind = this.yumemigusa$yumemigusaCachedTotalWind;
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
        // Vanilla removes leaf particles early when either horizontal velocity axis is exactly zero.
        // Keep both axes at a tiny deterministic epsilon to prevent one-tick disappear.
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
        long hash = this.yumemigusa$yumemigusaSeed == 0L
                ? (Double.doubleToLongBits(this.x) * 31L) ^ (Double.doubleToLongBits(this.z) * 131L)
                : this.yumemigusa$yumemigusaSeed;
        hash ^= (long)this.yumemigusa$yumemigusaAliveTicks * 0x9E3779B97F4A7C15L;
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
            this.y = Double.isFinite(this.yo) ? this.yo : this.level.getMinY() + 1.0;
        }
        if (!Double.isFinite(this.z)) {
            this.z = Double.isFinite(this.zo) ? this.zo : 0.0;
        }
    }

    @Unique
    private void yumemigusa$logRemoval(final String reason) {
        if (!this.yumemigusa$cherryLike) {
            return;
        }
        if (YUMEMIGUSA_CHERRY_REMOVE_LOG_COUNT.getAndIncrement() >= YUMEMIGUSA_DEBUG_LOG_LIMIT) {
            return;
        }

        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        YUMEMIGUSA_LOGGER.warn(
                "[Yumemigusa][CherryRemove:{}] pos=({}, {}, {}), prev=({}, {}, {}), vel=({}, {}, {}), onGround={}, lifetime={}, initialLifetime={}, aliveTicks={}, axisZero=({}, {}), configEnabled={}, gpuReq={}, gpuActive={}",
                reason,
                this.x,
                this.y,
                this.z,
                this.xo,
                this.yo,
                this.zo,
                this.xd,
                this.yd,
                this.zd,
                this.onGround,
                this.lifetime,
                this.yumemigusa$yumemigusaInitialLifetime,
                this.yumemigusa$yumemigusaAliveTicks,
                this.xd == 0.0,
                this.zd == 0.0,
                config.enabled(),
                config.gpuTrajectoryRequested(),
                config.gpuTrajectoryActive()
        );
    }

    @Unique
    private void yumemigusa$logTraceTick() {
        if (this.yumemigusa$traceId < 0) {
            return;
        }
        if (this.yumemigusa$traceLogTicks >= 24) {
            return;
        }

        this.yumemigusa$traceLogTicks++;
        int alive = this.yumemigusa$yumemigusaInitialLifetime > 0
                ? Math.max(0, this.yumemigusa$yumemigusaInitialLifetime - this.lifetime)
                : -1;
    }

    @Override
    public Vec3 yumemigusa$getCachedWind() {
        return this.yumemigusa$yumemigusaCachedWind;
    }

    @Override
    public float yumemigusa$getCachedTotalWind() {
        return this.yumemigusa$yumemigusaCachedTotalWind;
    }

    @Override
    public int yumemigusa$getAliveTicks() {
        return this.yumemigusa$yumemigusaAliveTicks;
    }

    @Override
    public boolean yumemigusa$hasMotionCache() {
        return this.yumemigusa$yumemigusaHasMotionCache;
    }
}
