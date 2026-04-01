package com.flechazo.yumemigusa.neoforge;


import com.flechazo.yumemigusa.Yumemigusa;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Yumemigusa.MOD_ID)
public class YumemigusaNeoForge {

    public YumemigusaNeoForge(IEventBus eventBus) {
        Yumemigusa.init();
    }
}
