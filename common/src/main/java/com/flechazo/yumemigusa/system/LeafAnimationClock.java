package com.flechazo.yumemigusa.system;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Util;

public final class LeafAnimationClock {
    private LeafAnimationClock() {
    }

    public static double animationTime(final ClientLevel level, final LeafTrajectoryConfig config) {
        return animationTime(level, 0.0F, config);
    }

    public static double animationTime(final ClientLevel level, final float partialTick, final LeafTrajectoryConfig config) {
        if (config.smoothInterpolation()) {
            return (double) Util.getMillis() * 0.02;
        }
        return (double)level.getGameTime() + (double)partialTick;
    }
}
