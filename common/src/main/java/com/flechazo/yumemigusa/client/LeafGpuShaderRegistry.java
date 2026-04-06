package com.flechazo.yumemigusa.client;

import cc.sighs.oelib.registry.extra.ShaderRegister;
import com.flechazo.yumemigusa.Yumemigusa;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

public final class LeafGpuShaderRegistry {
    private static volatile ShaderInstance leafParticleShader;

    private LeafGpuShaderRegistry() {
    }

    public static ShaderInstance shader() {
        return leafParticleShader;
    }

    public static boolean ready() {
        return leafParticleShader != null;
    }

    public static void set(final ShaderInstance shader) {
        ShaderInstance previous = leafParticleShader;
        leafParticleShader = shader;
        if (previous != null && previous != shader) {
            previous.close();
        }
    }

    public static void register() {
        ShaderRegister.register(ResourceLocation.fromNamespaceAndPath(Yumemigusa.MOD_ID, "particle_leaf_gpu"), DefaultVertexFormat.PARTICLE, LeafGpuShaderRegistry::set);
    }
}
