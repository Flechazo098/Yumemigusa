package com.flechazo.yumemigusa.system;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

public final class BloomCycleController {
    private BloomCycleController() {
    }

    public static float windMultiplier(final ClientLevel level) {
        return windMultiplier(level, LeafTrajectoryConfig.get());
    }

    public static float windMultiplier(final ClientLevel level, final LeafTrajectoryConfig config) {
        if (!config.seasonalCycleEnabled()) {
            return 1.0F;
        }
        long dayTime = level.getGameTime() % 24000L;
        float t = (float)dayTime / 24000.0F;
        float seasonal = (float)Math.sin((double)t * Math.PI * 2.0);
        float min = (float)Math.min(config.seasonalWindMin(), config.seasonalWindMax());
        float max = (float)Math.max(config.seasonalWindMin(), config.seasonalWindMax());
        return Mth.lerp((seasonal + 1.0F) * 0.5F, min, max);
    }
}
