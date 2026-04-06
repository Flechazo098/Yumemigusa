package com.flechazo.yumemigusa.config;

public enum FallingLeavesCompatMode {
    /**
     * Apply Yumemigusa forces on top of FallingLeaves' own physics.
     */
    OVERLAY,
    /**
     * Override FallingLeaves' per-tick velocity changes with Yumemigusa's 26.1 trajectory logic.
     */
    OVERRIDE
}

