package com.flechazo.yumemigusa.neoforge.mixin;

import com.flechazo.yumemigusa.compat.YumemigusaFallingLeafParticle;
import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import com.flechazo.yumemigusa.physics.LeafMotionState;
import com.flechazo.yumemigusa.physics.WindField;
import com.flechazo.yumemigusa.system.LeafAnimationClock;
import com.flechazo.yumemigusa.system.WeatherModifier;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FallingLeaves NeoForge overrides {@code render} and bypasses {@link net.minecraft.client.particle.SingleQuadParticle#render},
 * so the common {@code SingleQuadParticleMixin} can't apply our tumble logic. Patch it here.
 */
@Pseudo
@Mixin(de.cheaterpaul.fallingleaves.util.FallingLeafParticle.class)
public abstract class FallingLeavesNeoRenderTumbleMixin extends TextureSheetParticle {
    @Unique private boolean yumemigusa$tumbleInit;
    @Unique private long yumemigusa$tumbleSeed;
    @Unique private double yumemigusa$tumblePhase;
    @Unique private int yumemigusa$initialLifetime;
    @Unique private long yumemigusa$lastRenderSampleTick = Long.MIN_VALUE;
    @Unique private Vec3 yumemigusa$renderWind = Vec3.ZERO;
    @Unique private float yumemigusa$renderTotalWind = 1.0F;
    @Unique private boolean yumemigusa$hasSmoothedAngles;
    @Unique private float yumemigusa$smoothedYaw;
    @Unique private float yumemigusa$smoothedPitch;
    @Unique private float yumemigusa$smoothedRoll;
    @Unique private double yumemigusa$lastAngleTime = Double.NaN;

    protected FallingLeavesNeoRenderTumbleMixin(final ClientLevel level, final double x, final double y, final double z) {
        super(level, x, y, z);
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/particle/TextureSheetParticle;renderRotatedQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;Lorg/joml/Quaternionf;F)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void yumemigusa$tiltAndTumble(
            final VertexConsumer buffer,
            final Camera camera,
            final float partialTick,
            final CallbackInfo ci,
            @Local final Quaternionf q
    ) {
        if (!(this instanceof YumemigusaFallingLeafParticle) || this.onGround || this.removed) {
            return;
        }

        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled() || !config.tumbleEnabled()) {
            return;
        }

        if (config.skipTumbleWhenFar()) {
            double maxDistance = config.tumbleMaxDistance();
            Vec3 camPos = camera.getPosition();
            double dx = this.x - camPos.x;
            double dy = this.y - camPos.y;
            double dz = this.z - camPos.z;
            if (dx * dx + dy * dy + dz * dz > maxDistance * maxDistance) {
                return;
            }
        }

        if (!this.yumemigusa$tumbleInit) {
            this.yumemigusa$tumbleSeed = (Double.doubleToLongBits(this.x) * 31L)
                    ^ (Double.doubleToLongBits(this.z) * 131L)
                    ^ this.random.nextLong();
            this.yumemigusa$tumblePhase = (double)(this.yumemigusa$tumbleSeed & 0xFFFFL) / 65535.0 * Math.PI * 2.0;
            this.yumemigusa$initialLifetime = Math.max(1, this.lifetime);
            this.yumemigusa$tumbleInit = true;
        }

        int alive = Math.max(0, this.yumemigusa$initialLifetime - this.lifetime);
        long gameTick = this.level.getGameTime();
        double animationTime = LeafAnimationClock.animationTime(this.level, partialTick, config);

        Vec3 wind;
        float totalWind;
        if (config.reusePhysicsWindForRender() && (Object)this instanceof LeafMotionState motionState && motionState.yumemigusa$hasMotionCache()) {
            wind = motionState.yumemigusa$getCachedWind();
            totalWind = motionState.yumemigusa$getCachedTotalWind();
            alive = motionState.yumemigusa$getAliveTicks();
        } else {
            int renderInterval = this.yumemigusa$resolveRenderSampleInterval(config);
            if (this.yumemigusa$lastRenderSampleTick == Long.MIN_VALUE || gameTick - this.yumemigusa$lastRenderSampleTick >= renderInterval) {
                this.yumemigusa$renderTotalWind = WeatherModifier.totalWindMultiplier(this.level, this.x, this.y, this.z, partialTick);
                this.yumemigusa$renderWind = WindField.sample(this.level, this.x, this.y, this.z, alive, this.yumemigusa$tumbleSeed, animationTime);
                this.yumemigusa$lastRenderSampleTick = gameTick;
            }
            wind = this.yumemigusa$renderWind;
            totalWind = this.yumemigusa$renderTotalWind;
        }

        float windYaw = (float)Math.atan2(wind.z, wind.x) - (float)(Math.PI / 2.0);
        float ageFactor = Mth.clamp((float)alive / (float)Math.max(1, this.yumemigusa$initialLifetime), 0.0F, 1.0F);
        float tumbleIntensity = (float)Mth.clamp(config.tumbleIntensity(), 0.0, 2.0) * (0.35F + 0.65F * ageFactor);
        tumbleIntensity *= (float)Mth.clamp(totalWind, 0.1, 4.0);

        double time = animationTime;
        double wobble1 = Math.sin(time * config.pitchPrimaryFrequency() + this.yumemigusa$tumblePhase);
        double wobble2 = Math.sin(time * config.pitchSecondaryFrequency() + this.yumemigusa$tumblePhase * 0.5);

        float baseTilt = (float)Math.toRadians(config.baseTiltDegrees());
        float maxTilt = (float)Math.toRadians(config.maxTiltDegrees());
        float pitch = (float)(
                baseTilt
                        + (wobble1 * config.pitchPrimaryAmplitudeRad() + wobble2 * config.pitchSecondaryAmplitudeRad()) * tumbleIntensity
        );
        pitch = Mth.clamp(pitch, -maxTilt, maxTilt);

        float yaw = windYaw + (float)(Math.cos(time * config.yawFrequency() + this.yumemigusa$tumblePhase) * config.yawAmplitudeRad() * tumbleIntensity);
        float roll = (float)(Math.sin(time * config.rollFrequency() + this.yumemigusa$tumblePhase) * config.rollAmplitudeRad() * tumbleIntensity);

        float safetyScale = this.yumemigusa$edgeOnSafetyScale(yaw, pitch, roll, config);
        yaw *= safetyScale;
        pitch *= safetyScale;
        roll *= safetyScale;

        if (config.tumbleSmoothingEnabled()) {
            float deltaTicks;
            if (Double.isNaN(this.yumemigusa$lastAngleTime)) {
                deltaTicks = 0.0F;
            } else {
                deltaTicks = (float)Mth.clamp(time - this.yumemigusa$lastAngleTime, 0.0, 5.0);
            }
            this.yumemigusa$lastAngleTime = time;

            float responsiveness = (float)Mth.clamp(config.tumbleSmoothingResponsiveness(), 1.0, 30.0);
            float alpha;
            if (config.smoothInterpolation()) {
                alpha = 1.0F - (float)Math.exp(-responsiveness * deltaTicks * 0.35F);
                alpha = Mth.clamp(alpha, 0.04F, 1.0F);
            } else {
                alpha = Mth.clamp(responsiveness / 18.0F, 0.08F, 1.0F);
            }

            if (!this.yumemigusa$hasSmoothedAngles) {
                this.yumemigusa$smoothedYaw = yaw;
                this.yumemigusa$smoothedPitch = pitch;
                this.yumemigusa$smoothedRoll = roll;
                this.yumemigusa$hasSmoothedAngles = true;
            } else {
                this.yumemigusa$smoothedYaw += this.yumemigusa$wrapRadians(yaw - this.yumemigusa$smoothedYaw) * alpha;
                this.yumemigusa$smoothedPitch += (pitch - this.yumemigusa$smoothedPitch) * alpha;
                this.yumemigusa$smoothedRoll += this.yumemigusa$wrapRadians(roll - this.yumemigusa$smoothedRoll) * alpha;
            }

            yaw = this.yumemigusa$smoothedYaw;
            pitch = this.yumemigusa$smoothedPitch;
            roll = this.yumemigusa$smoothedRoll;
        } else {
            this.yumemigusa$hasSmoothedAngles = false;
            this.yumemigusa$lastAngleTime = time;
        }

        q.rotateY(yaw);
        q.rotateX(pitch);
        q.rotateZ(roll);
    }

    @Unique
    private int yumemigusa$resolveRenderSampleInterval(final LeafTrajectoryConfig config) {
        if (config.smoothInterpolation()) {
            return 1;
        }
        int interval = Math.max(1, config.renderSampleIntervalTicks());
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
    private float yumemigusa$wrapRadians(final float angle) {
        float wrapped = angle;
        while (wrapped > (float)Math.PI) {
            wrapped -= (float)(Math.PI * 2.0);
        }
        while (wrapped < (float)-Math.PI) {
            wrapped += (float)(Math.PI * 2.0);
        }
        return wrapped;
    }

    @Unique
    private float yumemigusa$edgeOnSafetyScale(
            final float yaw,
            final float pitch,
            final float roll,
            final LeafTrajectoryConfig config
    ) {
        Quaternionf testRotation = new Quaternionf().rotateY(yaw).rotateX(pitch).rotateZ(roll);
        Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F).rotate(testRotation);
        float facingDot = Math.abs(normal.z);
        float minFacingDot = (float)Mth.clamp(config.minFacingDot(), 0.05, 0.98);
        if (facingDot >= minFacingDot) {
            return 1.0F;
        }

        float ratio = Mth.clamp(facingDot / minFacingDot, 0.0F, 1.0F);
        float protectionFloor = (float)Mth.clamp(config.cameraFacingProtection(), 0.0, 1.0);
        return Mth.lerp(ratio, protectionFloor, 1.0F);
    }
}
