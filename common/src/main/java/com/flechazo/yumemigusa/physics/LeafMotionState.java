package com.flechazo.yumemigusa.physics;

import net.minecraft.world.phys.Vec3;

public interface LeafMotionState {
    Vec3 yumemigusa$getCachedWind();

    float yumemigusa$getCachedTotalWind();

    int yumemigusa$getAliveTicks();

    boolean yumemigusa$hasMotionCache();
}