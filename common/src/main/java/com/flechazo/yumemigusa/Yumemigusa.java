package com.flechazo.yumemigusa;

import com.flechazo.yumemigusa.client.LeafGpuShaderRegistry;
import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;

import java.util.concurrent.atomic.AtomicBoolean;

public class Yumemigusa {
    public static final String MOD_ID = "yumemigusa";
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    public static void init() {
        if (INITIALIZED.compareAndSet(false, true)) {
            LeafTrajectoryConfig.register();
        }
        LeafGpuShaderRegistry.register();
    }
}
