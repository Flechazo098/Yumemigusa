package com.flechazo.yumemigusa.client;

import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * 1.21.1 GPU render takeover: switch leaf particles to a custom core shader.
 *
 * <p>This is the 1.21.1-equivalent of the 26.1 pipeline takeover: we keep CPU
 * trajectory, but force a custom shader + render type (GPU path) for rendering.</p>
 */
public final class LeafGpuRenderBridge {
    private static final ParticleRenderType GPU_PARTICLE_SHEET_OPAQUE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(final Tesselator tesselator, final TextureManager textureManager) {
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> {
                if (LeafGpuShaderRegistry.ready()) {
                    return LeafGpuShaderRegistry.shader();
                }
                return GameRenderer.getParticleShader();
            });
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.disableBlend();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "YUMEMIGUSA_LEAF_GPU_SHEET_OPAQUE";
        }
    };

    private static final ParticleRenderType GPU_PARTICLE_SHEET_TRANSLUCENT = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(final Tesselator tesselator, final TextureManager textureManager) {
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> {
                if (LeafGpuShaderRegistry.ready()) {
                    return LeafGpuShaderRegistry.shader();
                }
                return GameRenderer.getParticleShader();
            });
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "YUMEMIGUSA_LEAF_GPU_SHEET_TRANSLUCENT";
        }
    };

    private LeafGpuRenderBridge() {
    }

    public static boolean isGpuTrajectoryActive(final LeafTrajectoryConfig config) {
        if (!config.gpuTrajectoryRequested()) {
            LeafTrajectoryConfig.setGpuTrajectoryRuntimeActive(false);
            return false;
        }

        boolean active = LeafGpuShaderRegistry.ready();
        LeafTrajectoryConfig.setGpuTrajectoryRuntimeActive(active);
        return active;
    }

    public static ParticleRenderType gpuRenderType() {
        return GPU_PARTICLE_SHEET_TRANSLUCENT;
    }

    public static ParticleRenderType gpuRenderTypeOpaque() {
        return GPU_PARTICLE_SHEET_OPAQUE;
    }

}
