package com.flechazo.yumemigusa.neoforge;

import cc.sighs.oelib.config.ui.screen.ConfigScreen;
import com.flechazo.yumemigusa.Yumemigusa;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Yumemigusa.MOD_ID, dist = Dist.CLIENT)
public class YumemigusaNeoForgeClient {
    public YumemigusaNeoForgeClient (IEventBus bus) {
        ModLoadingContext.get().registerExtensionPoint(IConfigScreenFactory.class, () -> (minecraft, parent) -> new ConfigScreen(parent, Yumemigusa.MOD_ID));
    }
}
