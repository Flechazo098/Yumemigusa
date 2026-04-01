package com.flechazo.yumemigusa.client;

import com.flechazo.yumemigusa.Yumemigusa;
import com.flechazo.yumemigusa.config.LeafTrajectoryConfig;
import com.flechazo.yumemigusa.mixin.RenderPipelinesAccessor;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public final class LeafGpuRenderBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean initialized;
    private static volatile boolean pipelineReady;
    private static volatile SingleQuadParticle.Layer gpuLayer;

    private LeafGpuRenderBridge() {
    }

    public static boolean isGpuTrajectoryActive(final LeafTrajectoryConfig config) {
        if (!config.gpuTrajectoryRequested()) {
            LeafTrajectoryConfig.setGpuTrajectoryRuntimeActive(false);
            return false;
        }

        ensureInitialized();
        LeafTrajectoryConfig.setGpuTrajectoryRuntimeActive(pipelineReady && gpuLayer != null);
        return pipelineReady && gpuLayer != null;
    }

    public static SingleQuadParticle.Layer gpuLayer() {
        ensureInitialized();
        if (gpuLayer == null) {
            throw new IllegalStateException("GPU leaf layer requested before initialization succeeded");
        }
        return gpuLayer;
    }

    private static void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (LeafGpuRenderBridge.class) {
            if (initialized) {
                return;
            }

            try {
                RenderPipeline pipeline = RenderPipelinesAccessor.yumemigusa$register(
                        RenderPipeline.builder()
                                .withLocation(Identifier.fromNamespaceAndPath(Yumemigusa.MOD_ID, "pipeline/leaf_gpu_particle"))
                                .withVertexShader(Identifier.fromNamespaceAndPath(Yumemigusa.MOD_ID, "core/particle_leaf_gpu"))
                                .withFragmentShader(Identifier.fromNamespaceAndPath(Yumemigusa.MOD_ID, "core/particle_leaf_gpu"))
                                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                                .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                                .withSampler("Sampler0")
                                .withSampler("Sampler2")
                                .withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
                                .withDepthStencilState(DepthStencilState.DEFAULT)
                                .withColorTargetState(ColorTargetState.DEFAULT)
                                .build()
                );
                gpuLayer = new SingleQuadParticle.Layer(false, TextureAtlas.LOCATION_PARTICLES, pipeline);
                pipelineReady = true;
                LOGGER.info("Leaf GPU pipeline registered: {}", pipeline.getLocation());
            } catch (Throwable t) {
                pipelineReady = false;
                gpuLayer = null;
                LOGGER.error("Failed to initialize leaf GPU pipeline, fallback to CPU path", t);
            } finally {
                LeafTrajectoryConfig.setGpuTrajectoryRuntimeActive(pipelineReady && gpuLayer != null);
                initialized = true;
            }
        }
    }
}
