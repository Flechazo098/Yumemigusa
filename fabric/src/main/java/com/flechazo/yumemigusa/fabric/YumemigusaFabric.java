package com.flechazo.yumemigusa.fabric;

import com.flechazo.yumemigusa.Yumemigusa;
import net.fabricmc.api.ModInitializer;

public class YumemigusaFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Yumemigusa.init();
    }
}
