package com.flechazo.yumemigusa.config;

import cc.sighs.oelib.config.ConfigManager;
import cc.sighs.oelib.config.ConfigRecordCodecBuilder;
import cc.sighs.oelib.config.ConfigUnit;
import cc.sighs.oelib.config.field.ConfigField;
import cc.sighs.oelib.config.model.ConfigStorageFormat;
import com.flechazo.yumemigusa.Yumemigusa;
import net.minecraft.resources.ResourceLocation;

public final class LeafTrajectoryConfig {
    private static final String BASE_PATH = "leaf_trajectory";
    private static final LeafTrajectoryConfig INSTANCE = new LeafTrajectoryConfig();
    private static volatile boolean GPU_TRAJECTORY_RUNTIME_ACTIVE;

    public static final ConfigUnit<General> GENERAL_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_general"),
            instance -> instance.group(
                    ConfigField.bool("enabled").defaultValue(true).comment("Enable custom leaf trajectory system.").tooltip().forGetter(General::enabled),
                    ConfigField.doubleRange("visibilityBoost", 0.25, 4.0).defaultValue(1.35).comment("Global visibility/intensity boost.").tooltip().forGetter(General::visibilityBoost),
                    ConfigField.doubleRange("globalWindStrength", 0.0, 3.0).defaultValue(1.1).comment("Global wind strength multiplier.").tooltip().forGetter(General::globalWindStrength),
                    ConfigField.doubleRange("sizeMultiplier", 0.5, 3.0).defaultValue(1.2).comment("Leaf particle size multiplier.").tooltip().forGetter(General::sizeMultiplier),
                    ConfigField.doubleRange("lifetimeMultiplier", 0.5, 4.0).defaultValue(1.4).comment("Leaf particle lifetime multiplier.").tooltip().forGetter(General::lifetimeMultiplier),
                    ConfigField.doubleRange("initialFallSpeedMultiplier", 0.2, 2.0).defaultValue(0.9).comment("Initial downward speed multiplier.").tooltip().forGetter(General::initialFallSpeedMultiplier)
            ).apply(instance, General::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_general").format(ConfigStorageFormat.TOML)
    );

    public static final ConfigUnit<Physics> PHYSICS_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_physics"),
            instance -> instance.group(
                    ConfigField.doubleRange("baseSideStrength", 0.0, 20.0).defaultValue(2.2).comment("Base horizontal side force.").tooltip().forGetter(Physics::baseSideStrength),
                    ConfigField.doubleRange("horizontalAccelerationMultiplier", 0.0, 5.0).defaultValue(1.2).comment("Horizontal acceleration multiplier.").tooltip().forGetter(Physics::horizontalAccelerationMultiplier),
                    ConfigField.doubleRange("gustBase", 0.0, 2.0).defaultValue(0.3).comment("Base gust amount.").tooltip().forGetter(Physics::gustBase),
                    ConfigField.doubleRange("gustAgeMultiplier", 0.0, 2.0).defaultValue(0.85).comment("Gust growth with age.").tooltip().forGetter(Physics::gustAgeMultiplier),
                    ConfigField.doubleRange("gustAgeExponent", 0.1, 3.0).defaultValue(1.15).comment("Gust age exponent.").tooltip().forGetter(Physics::gustAgeExponent),
                    ConfigField.doubleRange("stormBoostMultiplier", 0.0, 2.0).defaultValue(0.6).comment("Extra acceleration in strong wind.").tooltip().forGetter(Physics::stormBoostMultiplier),
                    ConfigField.doubleRange("horizontalMicroJitter", 0.0, 1.0).defaultValue(0.2).comment("Micro jitter strength.").tooltip().forGetter(Physics::horizontalMicroJitter),
                    ConfigField.doubleRange("liftBase", 0.0, 0.005).defaultValue(0.0007).comment("Base flutter lift.").tooltip().forGetter(Physics::liftBase),
                    ConfigField.doubleRange("liftSpeedInfluence", 0.0, 0.003).defaultValue(0.00035).comment("Lift contribution from horizontal speed.").tooltip().forGetter(Physics::liftSpeedInfluence),
                    ConfigField.doubleRange("liftWindInfluence", 0.0, 0.002).defaultValue(0.0002).comment("Lift contribution from wind strength.").tooltip().forGetter(Physics::liftWindInfluence),
                    ConfigField.doubleRange("liftOscillationScale", 0.0, 2.0).defaultValue(1.0).comment("Lift oscillation scale.").tooltip().forGetter(Physics::liftOscillationScale),
                    ConfigField.doubleRange("liftAgeEnvelopeSharpness", 0.0, 1.5).defaultValue(0.5).comment("Age envelope sharpness for lift.").tooltip().forGetter(Physics::liftAgeEnvelopeSharpness),
                    ConfigField.doubleRange("baseFriction", 0.7, 1.0).defaultValue(0.98).comment("Base airborne friction.").tooltip().forGetter(Physics::baseFriction),
                    ConfigField.doubleRange("stormFrictionScale", 0.0, 0.05).defaultValue(0.0065).comment("Extra friction per wind unit.").tooltip().forGetter(Physics::stormFrictionScale),
                    ConfigField.doubleRange("maxFriction", 0.7, 1.0).defaultValue(1.0).comment("Maximum friction cap.").tooltip().forGetter(Physics::maxFriction),
                    ConfigField.doubleRange("frictionStormThreshold", 0.8, 3.0).defaultValue(1.08).comment("Wind threshold for friction boost.").tooltip().forGetter(Physics::frictionStormThreshold)
            ).apply(instance, Physics::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_physics").format(ConfigStorageFormat.TOML)
    );

    public static final ConfigUnit<Wind> WIND_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_wind"),
            instance -> instance.group(
                    ConfigField.doubleRange("windTemporalScale", 0.001, 1.0).defaultValue(0.02).comment("Game-time contribution to wind sampling.").tooltip().forGetter(Wind::windTemporalScale),
                    ConfigField.doubleRange("windAgeTemporalScale", 0.0, 1.0).defaultValue(0.03).comment("Particle-age contribution to wind sampling.").tooltip().forGetter(Wind::windAgeTemporalScale),
                    ConfigField.doubleRange("windMacroScale", 0.0, 3.0).defaultValue(1.1).comment("Macro wind scale.").tooltip().forGetter(Wind::windMacroScale),
                    ConfigField.doubleRange("windMicroScale", 0.0, 2.0).defaultValue(0.35).comment("Micro turbulence scale.").tooltip().forGetter(Wind::windMicroScale),
                    ConfigField.doubleRange("windMicroFrequency", 0.1, 10.0).defaultValue(4.5).comment("Micro turbulence frequency.").tooltip().forGetter(Wind::windMicroFrequency),
                    ConfigField.doubleRange("chunkStrengthMin", 0.0, 2.0).defaultValue(0.55).comment("Chunk wind min strength.").tooltip().forGetter(Wind::chunkStrengthMin),
                    ConfigField.doubleRange("chunkStrengthMax", 0.0, 3.0).defaultValue(1.0).comment("Chunk wind max strength.").tooltip().forGetter(Wind::chunkStrengthMax),
                    ConfigField.doubleRange("chunkDriftSpeed", 0.0, 1.0).defaultValue(0.08).comment("Chunk wind drift speed.").tooltip().forGetter(Wind::chunkDriftSpeed),
                    ConfigField.doubleRange("chunkDriftAmplitude", 0.0, 2.0).defaultValue(0.55).comment("Chunk wind drift amplitude.").tooltip().forGetter(Wind::chunkDriftAmplitude)
            ).apply(instance, Wind::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_wind").format(ConfigStorageFormat.TOML)
    );

    public static final ConfigUnit<Environment> ENVIRONMENT_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_environment"),
            instance -> instance.group(
                    ConfigField.doubleRange("rainWindInfluence", 0.0, 1.0).defaultValue(0.3).comment("Rain contribution to wind.").tooltip().forGetter(Environment::rainWindInfluence),
                    ConfigField.doubleRange("thunderWindInfluence", 0.0, 2.0).defaultValue(0.65).comment("Thunder contribution to wind.").tooltip().forGetter(Environment::thunderWindInfluence),
                    ConfigField.bool("seasonalCycleEnabled").defaultValue(true).comment("Enable daily seasonal wind cycle.").tooltip().forGetter(Environment::seasonalCycleEnabled),
                    ConfigField.doubleRange("seasonalWindMin", 0.5, 2.0).defaultValue(0.9).comment("Seasonal wind lower bound.").tooltip().forGetter(Environment::seasonalWindMin),
                    ConfigField.doubleRange("seasonalWindMax", 0.5, 2.0).defaultValue(1.2).comment("Seasonal wind upper bound.").tooltip().forGetter(Environment::seasonalWindMax),
                    ConfigField.doubleRange("openSkyBoost", 0.5, 2.0).defaultValue(1.1).comment("Wind boost in open sky.").tooltip().forGetter(Environment::openSkyBoost),
                    ConfigField.doubleRange("shelterDamping", 0.1, 1.5).defaultValue(0.78).comment("Wind damping under shelter.").tooltip().forGetter(Environment::shelterDamping),
                    ConfigField.doubleRange("altitudeInfluence", 0.0, 1.0).defaultValue(0.18).comment("Altitude influence on wind.").tooltip().forGetter(Environment::altitudeInfluence),
                    ConfigField.doubleRange("temperatureInfluence", 0.0, 1.0).defaultValue(0.12).comment("Temperature influence on wind.").tooltip().forGetter(Environment::temperatureInfluence),
                    ConfigField.doubleRange("precipitationExposureBoost", 0.0, 1.0).defaultValue(0.2).comment("Extra wind when exposed to precipitation.").tooltip().forGetter(Environment::precipitationExposureBoost),
                    ConfigField.doubleRange("minEnvironmentMultiplier", 0.2, 2.0).defaultValue(0.7).comment("Minimum environment multiplier.").tooltip().forGetter(Environment::minEnvironmentMultiplier),
                    ConfigField.doubleRange("maxEnvironmentMultiplier", 0.2, 3.0).defaultValue(1.6).comment("Maximum environment multiplier.").tooltip().forGetter(Environment::maxEnvironmentMultiplier),
                    ConfigField.intRange("environmentCacheTickStep", 1, 40).defaultValue(6).comment("Environment cache time step.").tooltip().forGetter(Environment::environmentCacheTickStep),
                    ConfigField.intRange("environmentCacheCellSize", 1, 16).defaultValue(4).comment("Environment cache spatial cell size.").tooltip().forGetter(Environment::environmentCacheCellSize)
            ).apply(instance, Environment::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_environment").format(ConfigStorageFormat.TOML)
    );

    public static final ConfigUnit<Tumble> TUMBLE_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_tumble"),
            instance -> instance.group(
                    ConfigField.bool("tumbleEnabled").defaultValue(false).comment("Enable tumble rendering.").tooltip().forGetter(Tumble::tumbleEnabled),
                    ConfigField.doubleRange("tumbleIntensity", 0.0, 3.0).defaultValue(1.1).comment("Global tumble intensity.").tooltip().forGetter(Tumble::tumbleIntensity),
                    ConfigField.doubleRange("baseTiltDegrees", 0.0, 90.0).defaultValue(46.0).comment("Base tilt angle in degrees.").tooltip().forGetter(Tumble::baseTiltDegrees),
                    ConfigField.doubleRange("maxTiltDegrees", 0.0, 89.0).defaultValue(67.0).comment("Maximum allowed tilt to avoid disappearing edge-on leaves.").tooltip().forGetter(Tumble::maxTiltDegrees),
                    ConfigField.doubleRange("pitchPrimaryAmplitudeRad", 0.0, 2.0).defaultValue(0.42).comment("Primary pitch amplitude.").tooltip().forGetter(Tumble::pitchPrimaryAmplitudeRad),
                    ConfigField.doubleRange("pitchSecondaryAmplitudeRad", 0.0, 1.0).defaultValue(0.12).comment("Secondary pitch amplitude.").tooltip().forGetter(Tumble::pitchSecondaryAmplitudeRad),
                    ConfigField.doubleRange("yawAmplitudeRad", 0.0, 1.5).defaultValue(0.3).comment("Yaw amplitude.").tooltip().forGetter(Tumble::yawAmplitudeRad),
                    ConfigField.doubleRange("rollAmplitudeRad", 0.0, 1.5).defaultValue(0.26).comment("Roll amplitude.").tooltip().forGetter(Tumble::rollAmplitudeRad),
                    ConfigField.doubleRange("pitchPrimaryFrequency", 0.01, 1.0).defaultValue(0.1).comment("Primary pitch frequency.").tooltip().forGetter(Tumble::pitchPrimaryFrequency),
                    ConfigField.doubleRange("pitchSecondaryFrequency", 0.01, 2.0).defaultValue(0.32).comment("Secondary pitch frequency.").tooltip().forGetter(Tumble::pitchSecondaryFrequency),
                    ConfigField.doubleRange("yawFrequency", 0.01, 1.0).defaultValue(0.07).comment("Yaw frequency.").tooltip().forGetter(Tumble::yawFrequency),
                    ConfigField.doubleRange("rollFrequency", 0.01, 2.0).defaultValue(0.16).comment("Roll frequency.").tooltip().forGetter(Tumble::rollFrequency),
                    ConfigField.bool("tumbleSmoothingEnabled").defaultValue(true).comment("Enable inertial smoothing for tumble angles to reduce abrupt motion.").tooltip().forGetter(Tumble::tumbleSmoothingEnabled),
                    ConfigField.doubleRange("tumbleSmoothingResponsiveness", 1.0, 30.0).defaultValue(8.0).comment("Higher values track target angles faster; lower values look softer.").tooltip().forGetter(Tumble::tumbleSmoothingResponsiveness),
                    ConfigField.doubleRange("minFacingDot", 0.05, 0.98).defaultValue(0.22).comment("Minimum camera-facing dot before applying protection.").tooltip().forGetter(Tumble::minFacingDot),
                    ConfigField.doubleRange("cameraFacingProtection", 0.0, 1.0).defaultValue(0.35).comment("How aggressively to prevent edge-on disappearance.").tooltip().forGetter(Tumble::cameraFacingProtection)
            ).apply(instance, Tumble::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_tumble").format(ConfigStorageFormat.TOML)
    );

    public static final ConfigUnit<Performance> PERFORMANCE_UNIT = ConfigRecordCodecBuilder.createClient(
            ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, BASE_PATH + "_performance"),
            instance -> instance.group(
                    ConfigField.bool("useGpuTrajectoryWhenAvailable").defaultValue(false).comment("Enable GPU render takeover for leaf particles when available, while keeping cached CPU-like dynamics for trajectory consistency.").tooltip().forGetter(Performance::useGpuTrajectoryWhenAvailable),
                    ConfigField.enumValue("fallingLeavesCompatMode", FallingLeavesCompatMode.class).defaultValue(FallingLeavesCompatMode.OVERLAY).comment("How to integrate with the FallingLeaves mod when installed.").tooltip().forGetter(Performance::fallingLeavesCompatMode),
                    ConfigField.enumValue("cpuOptimizationLevel", CpuOptimizationLevel.class).defaultValue(CpuOptimizationLevel.BALANCED).comment("CPU optimization preset.").tooltip().forGetter(Performance::cpuOptimizationLevel),
                    ConfigField.intRange("physicsSampleIntervalTicks", 1, 8).defaultValue(1).comment("Ticks between physics wind/environment resampling.").tooltip().forGetter(Performance::physicsSampleIntervalTicks),
                    ConfigField.intRange("renderSampleIntervalTicks", 1, 8).defaultValue(2).comment("Ticks between render-side tumble resampling.").tooltip().forGetter(Performance::renderSampleIntervalTicks),
                    ConfigField.bool("smoothInterpolation").defaultValue(true).comment("Use real-time smooth interpolation for animation phases; disable to use tick-locked timing.").tooltip().forGetter(Performance::smoothInterpolation),
                    ConfigField.bool("reusePhysicsWindForRender").defaultValue(true).comment("Reuse physics cached wind in render to reduce per-frame cost.").tooltip().forGetter(Performance::reusePhysicsWindForRender),
                    ConfigField.bool("skipTumbleWhenFar").defaultValue(true).comment("Skip expensive tumble animation for far leaves.").tooltip().forGetter(Performance::skipTumbleWhenFar),
                    ConfigField.doubleRange("tumbleMaxDistance", 8.0, 256.0).defaultValue(96.0).comment("Maximum tumble distance when distance culling is enabled.").tooltip().forGetter(Performance::tumbleMaxDistance),
                    ConfigField.bool("environmentCacheEnabled").defaultValue(true).comment("Enable environment multiplier cache.").tooltip().forGetter(Performance::environmentCacheEnabled)
            ).apply(instance, Performance::new),
            meta -> meta.directory(Yumemigusa.MOD_ID).fileName(BASE_PATH + "_performance").format(ConfigStorageFormat.TOML)
    );

    private LeafTrajectoryConfig() {
    }

    public static LeafTrajectoryConfig get() {
        return INSTANCE;
    }

    public static void register() {
        ConfigManager.registerClient(GENERAL_UNIT);
        ConfigManager.registerClient(PHYSICS_UNIT);
        ConfigManager.registerClient(WIND_UNIT);
        ConfigManager.registerClient(ENVIRONMENT_UNIT);
        ConfigManager.registerClient(TUMBLE_UNIT);
        ConfigManager.registerClient(PERFORMANCE_UNIT);
    }

    public boolean enabled() {
        return GENERAL_UNIT.get().enabled();
    }

    public double visibilityBoost() {
        return GENERAL_UNIT.get().visibilityBoost();
    }

    public double globalWindStrength() {
        return GENERAL_UNIT.get().globalWindStrength();
    }

    public double sizeMultiplier() {
        return GENERAL_UNIT.get().sizeMultiplier();
    }

    public double lifetimeMultiplier() {
        return GENERAL_UNIT.get().lifetimeMultiplier();
    }

    public double initialFallSpeedMultiplier() {
        return GENERAL_UNIT.get().initialFallSpeedMultiplier();
    }

    public double baseSideStrength() {
        return PHYSICS_UNIT.get().baseSideStrength();
    }

    public double horizontalAccelerationMultiplier() {
        return PHYSICS_UNIT.get().horizontalAccelerationMultiplier();
    }

    public double gustBase() {
        return PHYSICS_UNIT.get().gustBase();
    }

    public double gustAgeMultiplier() {
        return PHYSICS_UNIT.get().gustAgeMultiplier();
    }

    public double gustAgeExponent() {
        return PHYSICS_UNIT.get().gustAgeExponent();
    }

    public double stormBoostMultiplier() {
        return PHYSICS_UNIT.get().stormBoostMultiplier();
    }

    public double horizontalMicroJitter() {
        return PHYSICS_UNIT.get().horizontalMicroJitter();
    }

    public double liftBase() {
        return PHYSICS_UNIT.get().liftBase();
    }

    public double liftSpeedInfluence() {
        return PHYSICS_UNIT.get().liftSpeedInfluence();
    }

    public double liftWindInfluence() {
        return PHYSICS_UNIT.get().liftWindInfluence();
    }

    public double liftOscillationScale() {
        return PHYSICS_UNIT.get().liftOscillationScale();
    }

    public double liftAgeEnvelopeSharpness() {
        return PHYSICS_UNIT.get().liftAgeEnvelopeSharpness();
    }

    public double windTemporalScale() {
        return WIND_UNIT.get().windTemporalScale();
    }

    public double windAgeTemporalScale() {
        return WIND_UNIT.get().windAgeTemporalScale();
    }

    public double windMacroScale() {
        return WIND_UNIT.get().windMacroScale();
    }

    public double windMicroScale() {
        return WIND_UNIT.get().windMicroScale();
    }

    public double windMicroFrequency() {
        return WIND_UNIT.get().windMicroFrequency();
    }

    public double chunkStrengthMin() {
        return WIND_UNIT.get().chunkStrengthMin();
    }

    public double chunkStrengthMax() {
        return WIND_UNIT.get().chunkStrengthMax();
    }

    public double chunkDriftSpeed() {
        return WIND_UNIT.get().chunkDriftSpeed();
    }

    public double chunkDriftAmplitude() {
        return WIND_UNIT.get().chunkDriftAmplitude();
    }

    public double rainWindInfluence() {
        return ENVIRONMENT_UNIT.get().rainWindInfluence();
    }

    public double thunderWindInfluence() {
        return ENVIRONMENT_UNIT.get().thunderWindInfluence();
    }

    public boolean seasonalCycleEnabled() {
        return ENVIRONMENT_UNIT.get().seasonalCycleEnabled();
    }

    public double seasonalWindMin() {
        return ENVIRONMENT_UNIT.get().seasonalWindMin();
    }

    public double seasonalWindMax() {
        return ENVIRONMENT_UNIT.get().seasonalWindMax();
    }

    public double openSkyBoost() {
        return ENVIRONMENT_UNIT.get().openSkyBoost();
    }

    public double shelterDamping() {
        return ENVIRONMENT_UNIT.get().shelterDamping();
    }

    public double altitudeInfluence() {
        return ENVIRONMENT_UNIT.get().altitudeInfluence();
    }

    public double temperatureInfluence() {
        return ENVIRONMENT_UNIT.get().temperatureInfluence();
    }

    public double precipitationExposureBoost() {
        return ENVIRONMENT_UNIT.get().precipitationExposureBoost();
    }

    public double minEnvironmentMultiplier() {
        return ENVIRONMENT_UNIT.get().minEnvironmentMultiplier();
    }

    public double maxEnvironmentMultiplier() {
        return ENVIRONMENT_UNIT.get().maxEnvironmentMultiplier();
    }

    public int environmentCacheTickStep() {
        return ENVIRONMENT_UNIT.get().environmentCacheTickStep();
    }

    public int environmentCacheCellSize() {
        return ENVIRONMENT_UNIT.get().environmentCacheCellSize();
    }

    public double baseFriction() {
        return PHYSICS_UNIT.get().baseFriction();
    }

    public double stormFrictionScale() {
        return PHYSICS_UNIT.get().stormFrictionScale();
    }

    public double maxFriction() {
        return PHYSICS_UNIT.get().maxFriction();
    }

    public double frictionStormThreshold() {
        return PHYSICS_UNIT.get().frictionStormThreshold();
    }

    public boolean tumbleEnabled() {
        return TUMBLE_UNIT.get().tumbleEnabled();
    }

    public double tumbleIntensity() {
        return TUMBLE_UNIT.get().tumbleIntensity();
    }

    public double baseTiltDegrees() {
        return TUMBLE_UNIT.get().baseTiltDegrees();
    }

    public double maxTiltDegrees() {
        return TUMBLE_UNIT.get().maxTiltDegrees();
    }

    public double pitchPrimaryAmplitudeRad() {
        return TUMBLE_UNIT.get().pitchPrimaryAmplitudeRad();
    }

    public double pitchSecondaryAmplitudeRad() {
        return TUMBLE_UNIT.get().pitchSecondaryAmplitudeRad();
    }

    public double yawAmplitudeRad() {
        return TUMBLE_UNIT.get().yawAmplitudeRad();
    }

    public double rollAmplitudeRad() {
        return TUMBLE_UNIT.get().rollAmplitudeRad();
    }

    public double pitchPrimaryFrequency() {
        return TUMBLE_UNIT.get().pitchPrimaryFrequency();
    }

    public double pitchSecondaryFrequency() {
        return TUMBLE_UNIT.get().pitchSecondaryFrequency();
    }

    public double yawFrequency() {
        return TUMBLE_UNIT.get().yawFrequency();
    }

    public double rollFrequency() {
        return TUMBLE_UNIT.get().rollFrequency();
    }

    public boolean tumbleSmoothingEnabled() {
        return TUMBLE_UNIT.get().tumbleSmoothingEnabled();
    }

    public double tumbleSmoothingResponsiveness() {
        return TUMBLE_UNIT.get().tumbleSmoothingResponsiveness();
    }

    public double minFacingDot() {
        return TUMBLE_UNIT.get().minFacingDot();
    }

    public double cameraFacingProtection() {
        return TUMBLE_UNIT.get().cameraFacingProtection();
    }

    public boolean gpuTrajectoryRequested() {
        return PERFORMANCE_UNIT.get().useGpuTrajectoryWhenAvailable();
    }

    public FallingLeavesCompatMode fallingLeavesCompatMode() {
        return PERFORMANCE_UNIT.get().fallingLeavesCompatMode();
    }

    public boolean gpuTrajectoryActive() {
        return GPU_TRAJECTORY_RUNTIME_ACTIVE;
    }

    public static void setGpuTrajectoryRuntimeActive(final boolean active) {
        GPU_TRAJECTORY_RUNTIME_ACTIVE = active;
    }

    public CpuOptimizationLevel cpuOptimizationLevel() {
        return PERFORMANCE_UNIT.get().cpuOptimizationLevel();
    }

    public int physicsSampleIntervalTicks() {
        return PERFORMANCE_UNIT.get().physicsSampleIntervalTicks();
    }

    public int renderSampleIntervalTicks() {
        return PERFORMANCE_UNIT.get().renderSampleIntervalTicks();
    }

    public boolean reusePhysicsWindForRender() {
        return PERFORMANCE_UNIT.get().reusePhysicsWindForRender();
    }

    public boolean smoothInterpolation() {
        return PERFORMANCE_UNIT.get().smoothInterpolation();
    }

    public boolean skipTumbleWhenFar() {
        return PERFORMANCE_UNIT.get().skipTumbleWhenFar();
    }

    public double tumbleMaxDistance() {
        return PERFORMANCE_UNIT.get().tumbleMaxDistance();
    }

    public boolean environmentCacheEnabled() {
        return PERFORMANCE_UNIT.get().environmentCacheEnabled();
    }

    public record General(
            boolean enabled,
            double visibilityBoost,
            double globalWindStrength,
            double sizeMultiplier,
            double lifetimeMultiplier,
            double initialFallSpeedMultiplier
    ) {
    }

    public record Physics(
            double baseSideStrength,
            double horizontalAccelerationMultiplier,
            double gustBase,
            double gustAgeMultiplier,
            double gustAgeExponent,
            double stormBoostMultiplier,
            double horizontalMicroJitter,
            double liftBase,
            double liftSpeedInfluence,
            double liftWindInfluence,
            double liftOscillationScale,
            double liftAgeEnvelopeSharpness,
            double baseFriction,
            double stormFrictionScale,
            double maxFriction,
            double frictionStormThreshold
    ) {
    }

    public record Wind(
            double windTemporalScale,
            double windAgeTemporalScale,
            double windMacroScale,
            double windMicroScale,
            double windMicroFrequency,
            double chunkStrengthMin,
            double chunkStrengthMax,
            double chunkDriftSpeed,
            double chunkDriftAmplitude
    ) {
    }

    public record Environment(
            double rainWindInfluence,
            double thunderWindInfluence,
            boolean seasonalCycleEnabled,
            double seasonalWindMin,
            double seasonalWindMax,
            double openSkyBoost,
            double shelterDamping,
            double altitudeInfluence,
            double temperatureInfluence,
            double precipitationExposureBoost,
            double minEnvironmentMultiplier,
            double maxEnvironmentMultiplier,
            int environmentCacheTickStep,
            int environmentCacheCellSize
    ) {
    }

    public record Tumble(
            boolean tumbleEnabled,
            double tumbleIntensity,
            double baseTiltDegrees,
            double maxTiltDegrees,
            double pitchPrimaryAmplitudeRad,
            double pitchSecondaryAmplitudeRad,
            double yawAmplitudeRad,
            double rollAmplitudeRad,
            double pitchPrimaryFrequency,
            double pitchSecondaryFrequency,
            double yawFrequency,
            double rollFrequency,
            boolean tumbleSmoothingEnabled,
            double tumbleSmoothingResponsiveness,
            double minFacingDot,
            double cameraFacingProtection
    ) {
    }

    public record Performance(
            boolean useGpuTrajectoryWhenAvailable,
            FallingLeavesCompatMode fallingLeavesCompatMode,
            CpuOptimizationLevel cpuOptimizationLevel,
            int physicsSampleIntervalTicks,
            int renderSampleIntervalTicks,
            boolean smoothInterpolation,
            boolean reusePhysicsWindForRender,
            boolean skipTumbleWhenFar,
            double tumbleMaxDistance,
            boolean environmentCacheEnabled
    ) {
    }

    public enum CpuOptimizationLevel {
        OFF,
        BALANCED,
        AGGRESSIVE
    }
}
