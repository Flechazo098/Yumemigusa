package com.flechazo.yumemigusa.physics;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AerodynamicModel {
    private AerodynamicModel() {}

    public static Vec3 horizontalAcceleration(
            final Vec3 sampledWind,
            final double animationTime,
            final float relativeAge,
            final double noisePhase,
            final float totalWindMultiplier,
            final LeafTrajectoryConfig config
    ) {
        double age = finiteOr(Mth.clamp(relativeAge, 0.0, 1.0), 0.0);
        double gustiness = finiteOr(config.gustBase(), 0.3) + finiteOr(config.gustAgeMultiplier(), 0.85) * Math.pow(age, finiteOr(config.gustAgeExponent(), 1.0));
        double baseSideStrength = finiteOr(config.baseSideStrength(), 2.2) * finiteOr(config.horizontalAccelerationMultiplier(), 1.0);
        double windX = finiteOr(sampledWind.x, 0.0);
        double windZ = finiteOr(sampledWind.z, 0.0);

        double xa = windX * baseSideStrength * gustiness;
        double za = windZ * baseSideStrength * gustiness;

        double safeTotalWind = finiteOr(totalWindMultiplier, 1.0F);
        if (safeTotalWind > 1.0F) {
            double stormBoost = (safeTotalWind - 1.0F) * finiteOr(config.stormBoostMultiplier(), 0.0);
            xa += windX * stormBoost;
            za += windZ * stormBoost;
        }

        double microPhase = finiteOr(animationTime, 0.0) * 0.15 + finiteOr(noisePhase, 0.0);
        double microJitter = finiteOr(config.horizontalMicroJitter(), 0.0);
        xa += Math.sin(microPhase) * baseSideStrength * microJitter;
        za += Math.cos(microPhase * 0.85) * baseSideStrength * microJitter;

        if (!Double.isFinite(xa)) {
            xa = 0.0;
        }
        if (!Double.isFinite(za)) {
            za = 0.0;
        }
        return new Vec3(xa, 0.0, za);
    }

    public static double flutterLift(
            final double animationTime,
            final float relativeAge,
            final long seed,
            final float totalWindMultiplier,
            final double horizontalSpeed,
            final LeafTrajectoryConfig config
    ) {
        double age = finiteOr(Mth.clamp(relativeAge, 0.0, 1.0), 0.0);
        double phase = finiteOr(animationTime, 0.0) * 0.06 + (double)(seed & 0xFFFFL) * 0.0002;
        double liftOsc = (Math.sin(phase) * 0.6 + Math.sin(phase * 1.5) * 0.3 + Math.sin(phase * 0.3) * 0.1) * finiteOr(config.liftOscillationScale(), 1.0);

        double safeSpeed = finiteOr(horizontalSpeed, 0.0);
        double speedBoost = Mth.clamp(safeSpeed / 0.15, 0.0, 1.0);
        double safeWind = finiteOr(totalWindMultiplier, 1.0F);
        double windBoost = Math.max(0.0, safeWind - 1.0F);
        if (!Double.isFinite(windBoost)) {
            windBoost = 0.0;
        }
        double amp = finiteOr(config.liftBase(), 0.0)
                + finiteOr(config.liftSpeedInfluence(), 0.0) * speedBoost
                + finiteOr(config.liftWindInfluence(), 0.0) * windBoost;
        double ageEnvelope = Mth.clamp(1.0 - Math.abs(age - 0.5) * finiteOr(config.liftAgeEnvelopeSharpness(), 0.5), 0.0, 1.2);

        double lift = liftOsc * amp * ageEnvelope;
        return Double.isFinite(lift) ? lift : 0.0;
    }

    private static double finiteOr(final double value, final double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }

    private static float finiteOr(final float value, final float fallback) {
        return Float.isFinite(value) ? value : fallback;
    }
}
