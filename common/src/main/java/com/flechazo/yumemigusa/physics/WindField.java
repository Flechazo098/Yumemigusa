package com.flechazo.yumemigusa.physics;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class WindField {
    private WindField() {
    }

    public static Vec3 sample(final ClientLevel level, final double x, final double y, final double z, final float aliveTicks, final long seed) {
        return sample(level, x, y, z, aliveTicks, seed, (double)level.getGameTime());
    }

    public static Vec3 sample(
            final ClientLevel level,
            final double x,
            final double y,
            final double z,
            final float aliveTicks,
            final long seed,
            final double animationTime
    ) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        double safeTime = Double.isFinite(animationTime) ? animationTime : (double)level.getGameTime();
        double windTemporalScale = finiteOr(config.windTemporalScale(), 0.02);
        double windAgeTemporalScale = finiteOr(config.windAgeTemporalScale(), 0.03);
        double t = safeTime * windTemporalScale + (double)aliveTicks * windAgeTemporalScale;
        if (!Double.isFinite(t)) {
            t = (double)level.getGameTime() * windTemporalScale;
        }

        int fx = Mth.floor(x);
        int fz = Mth.floor(z);
        int chunkX = fx >> 4;
        int chunkZ = fz >> 4;

        double localX = x - (double)(chunkX << 4);
        double localZ = z - (double)(chunkZ << 4);
        double u = Mth.clamp(localX / 16.0, 0.0, 1.0);
        double v = Mth.clamp(localZ / 16.0, 0.0, 1.0);
        double su = u * u * (3.0 - 2.0 * u);
        double sv = v * v * (3.0 - 2.0 * v);

        Vec3 c00 = chunkVector(chunkX, chunkZ, seed, t, config);
        Vec3 c10 = chunkVector(chunkX + 1, chunkZ, seed, t, config);
        Vec3 c01 = chunkVector(chunkX, chunkZ + 1, seed, t, config);
        Vec3 c11 = chunkVector(chunkX + 1, chunkZ + 1, seed, t, config);

        double baseX0 = Mth.lerp(su, c00.x, c10.x);
        double baseZ0 = Mth.lerp(su, c00.z, c10.z);
        double baseX1 = Mth.lerp(su, c01.x, c11.x);
        double baseZ1 = Mth.lerp(su, c01.z, c11.z);

        double baseX = Mth.lerp(sv, baseX0, baseX1);
        double baseZ = Mth.lerp(sv, baseZ0, baseZ1);

        double windMicroFrequency = finiteOr(config.windMicroFrequency(), 4.5);
        double windMicroScale = finiteOr(config.windMicroScale(), 0.35);
        double microPhase = t * windMicroFrequency + (double)(seed & 0xFFFFL) * 0.0002;
        double microX = Math.sin(microPhase + u * Math.PI * 2.0 + v * Math.PI) * windMicroScale;
        double microZ = Math.cos(microPhase * 1.07 + v * Math.PI * 2.0 - u * Math.PI) * windMicroScale;

        double windMacroScale = finiteOr(config.windMacroScale(), 1.0);
        double windX = baseX * windMacroScale + microX;
        double windZ = baseZ * windMacroScale + microZ;
        if (!Double.isFinite(windX) || !Double.isFinite(windZ)) {
            return Vec3.ZERO;
        }

        double mag = Math.sqrt(windX * windX + windZ * windZ);
        if (mag > 1.0E-6) {
            double inv = 1.0 / Math.max(1.0, mag);
            windX *= inv;
            windZ *= inv;
        }

        return new Vec3(windX, 0.0, windZ);
    }

    private static Vec3 chunkVector(
            final int chunkX,
            final int chunkZ,
            final long seed,
            final double t,
            final LeafTrajectoryConfig config
    ) {
        long h = seed ^ (long)chunkX * 341873128712L ^ (long)chunkZ * 132897987541L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;

        double baseAngle = ((double)(h & 0xFFFFL) / 65535.0) * Math.PI * 2.0;
        double minStrength = Math.min(finiteOr(config.chunkStrengthMin(), 0.2), finiteOr(config.chunkStrengthMax(), 1.0));
        double maxStrength = Math.max(finiteOr(config.chunkStrengthMin(), 0.2), finiteOr(config.chunkStrengthMax(), 1.0));
        double strength = Mth.lerp((double)((h >>> 16) & 0xFFFFL) / 65535.0, minStrength, maxStrength);
        double drift = Math.sin(t * finiteOr(config.chunkDriftSpeed(), 0.08) + (double)((h >>> 32) & 0xFFFFL) * 0.0002) * finiteOr(config.chunkDriftAmplitude(), 0.0);

        double angle = baseAngle + drift;
        double vx = Math.cos(angle) * strength;
        double vz = Math.sin(angle) * strength;
        if (!Double.isFinite(vx) || !Double.isFinite(vz)) {
            return Vec3.ZERO;
        }
        return new Vec3(vx, 0.0, vz);
    }

    private static double finiteOr(final double value, final double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }
}
