package com.flechazo.yumemigusa.system;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.Arrays;

public final class WeatherModifier {
    private static final int ENV_CACHE_SIZE = 1024;
    private static final int ENV_CACHE_MASK = ENV_CACHE_SIZE - 1;
    private static final long ENV_CACHE_EMPTY = Long.MIN_VALUE;
    private static final long[] ENV_CACHE_KEYS = new long[ENV_CACHE_SIZE];
    private static final float[] ENV_CACHE_VALUES = new float[ENV_CACHE_SIZE];

    static {
        Arrays.fill(ENV_CACHE_KEYS, ENV_CACHE_EMPTY);
    }

    private WeatherModifier() {
    }

    public static float windMultiplier(final ClientLevel level, final float partialTick) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        return weatherWindMultiplier(level, partialTick, config);
    }

    public static float totalWindMultiplier(final ClientLevel level, final double x, final double y, final double z, final float partialTick) {
        LeafTrajectoryConfig config = LeafTrajectoryConfig.get();
        if (!config.enabled()) {
            return 1.0F;
        }

        double weather = finiteOr(weatherWindMultiplier(level, partialTick, config), 1.0);
        double seasonal = finiteOr(BloomCycleController.windMultiplier(level, config), 1.0);
        double environment = finiteOr(environmentalWindMultiplier(level, x, y, z, config), 1.0);
        double total = finiteOr(config.globalWindStrength(), 1.0) * weather * seasonal * environment;
        if (!Double.isFinite(total)) {
            return 1.0F;
        }
        return (float)Mth.clamp(total, 0.1, 8.0);
    }

    private static float weatherWindMultiplier(
            final ClientLevel level,
            final float partialTick,
            final LeafTrajectoryConfig config
    ) {
        float rain = finiteOr(level.getRainLevel(partialTick), 0.0F);
        float thunder = finiteOr(level.getThunderLevel(partialTick), 0.0F);
        double result = 1.0 + rain * finiteOr(config.rainWindInfluence(), 0.0) + thunder * finiteOr(config.thunderWindInfluence(), 0.0);
        return (float)finiteOr(result, 1.0);
    }

    private static float environmentalWindMultiplier(
            final ClientLevel level,
            final double x,
            final double y,
            final double z,
            final LeafTrajectoryConfig config
    ) {
        int cellSize = resolveCellSize(config);
        int tickStep = resolveTickStep(config);

        int blockX = Mth.floor(x);
        int blockY = Mth.floor(y);
        int blockZ = Mth.floor(z);

        int cellX = Math.floorDiv(blockX, cellSize);
        int cellY = Math.floorDiv(blockY, cellSize);
        int cellZ = Math.floorDiv(blockZ, cellSize);
        long timeBucket = Math.floorDiv(level.getGameTime(), tickStep);

        if (config.environmentCacheEnabled()) {
            long cacheKey = BlockPos.asLong(cellX, cellY, cellZ)
                    ^ (timeBucket * 0x9E3779B97F4A7C15L)
                    ^ ((long)cellSize << 42)
                    ^ ((long)tickStep << 51);
            int idx = cacheIndex(cacheKey);
            if (ENV_CACHE_KEYS[idx] == cacheKey) {
                return ENV_CACHE_VALUES[idx];
            }

            float computed = computeEnvironmentMultiplier(level, cellX, cellY, cellZ, cellSize, config);
            if (!Float.isFinite(computed)) {
                computed = 1.0F;
            }
            ENV_CACHE_KEYS[idx] = cacheKey;
            ENV_CACHE_VALUES[idx] = computed;
            return computed;
        }

        return computeEnvironmentMultiplier(level, cellX, cellY, cellZ, cellSize, config);
    }

    private static float computeEnvironmentMultiplier(
            final ClientLevel level,
            final int cellX,
            final int cellY,
            final int cellZ,
            final int cellSize,
            final LeafTrajectoryConfig config
    ) {
        int sampleX = cellX * cellSize + cellSize / 2;
        int sampleY = Mth.clamp(
                cellY * cellSize + cellSize / 2,
                level.getMinBuildHeight() + 1,
                level.getMaxBuildHeight() - 1
        );
        int sampleZ = cellZ * cellSize + cellSize / 2;
        BlockPos samplePos = new BlockPos(sampleX, sampleY, sampleZ);

        boolean skyExposed = level.canSeeSky(samplePos);
        double skyFactor = skyExposed ? finiteOr(config.openSkyBoost(), 1.0) : finiteOr(config.shelterDamping(), 1.0);

        double altitudeFactor = 1.0;
        if (config.altitudeInfluence() > 1.0E-6) {
            double altitudeNorm = Mth.clamp((sampleY - level.getSeaLevel()) / 96.0, -1.0, 1.0);
            altitudeFactor = 1.0 + altitudeNorm * finiteOr(config.altitudeInfluence(), 0.0);
        }

        double temperatureFactor = 1.0;
        if (config.temperatureInfluence() > 1.0E-6) {
            float temperature = level.getBiome(samplePos).value().getBaseTemperature();
            if (!Float.isFinite(temperature)) {
                temperature = 0.8F;
            }
            double temperatureNorm = Mth.clamp((0.8 - temperature) / 1.6, -1.0, 1.0);
            temperatureFactor = 1.0 + temperatureNorm * finiteOr(config.temperatureInfluence(), 0.0);
        }

        double precipitationExposureFactor = 1.0;
        if (config.precipitationExposureBoost() > 1.0E-6 && skyExposed) {
            float rainLevel = level.getRainLevel(1.0F);
            if (rainLevel > 0.01F && level.isRainingAt(samplePos.above())) {
                precipitationExposureFactor += rainLevel * finiteOr(config.precipitationExposureBoost(), 0.0);
            }
        }

        double minEnv = Math.min(finiteOr(config.minEnvironmentMultiplier(), 0.7), finiteOr(config.maxEnvironmentMultiplier(), 1.6));
        double maxEnv = Math.max(finiteOr(config.minEnvironmentMultiplier(), 0.7), finiteOr(config.maxEnvironmentMultiplier(), 1.6));
        double computed = Mth.clamp(
                skyFactor * altitudeFactor * temperatureFactor * precipitationExposureFactor,
                minEnv,
                maxEnv
        );
        return (float)finiteOr(computed, 1.0);
    }

    private static int resolveTickStep(final LeafTrajectoryConfig config) {
        int tickStep = Math.max(1, config.environmentCacheTickStep());
        if (config.gpuTrajectoryRequested() && !config.gpuTrajectoryActive()) {
            tickStep = Math.max(tickStep, 8);
        }
        return switch (config.cpuOptimizationLevel()) {
            case OFF -> tickStep;
            case BALANCED -> Math.max(tickStep, 6);
            case AGGRESSIVE -> Math.max(tickStep, 10);
        };
    }

    private static int resolveCellSize(final LeafTrajectoryConfig config) {
        int cellSize = Math.max(1, config.environmentCacheCellSize());
        if (config.gpuTrajectoryRequested() && !config.gpuTrajectoryActive()) {
            cellSize = Math.max(cellSize, 6);
        }
        return switch (config.cpuOptimizationLevel()) {
            case OFF -> cellSize;
            case BALANCED -> Math.max(cellSize, 4);
            case AGGRESSIVE -> Math.max(cellSize, 6);
        };
    }

    private static int cacheIndex(final long key) {
        long mixed = key;
        mixed ^= mixed >>> 33;
        mixed *= 0xff51afd7ed558ccdL;
        mixed ^= mixed >>> 33;
        mixed *= 0xc4ceb9fe1a85ec53L;
        mixed ^= mixed >>> 33;
        return ((int)mixed) & ENV_CACHE_MASK;
    }

    private static double finiteOr(final double value, final double fallback) {
        return Double.isFinite(value) ? value : fallback;
    }

    private static float finiteOr(final float value, final float fallback) {
        return Float.isFinite(value) ? value : fallback;
    }
}
