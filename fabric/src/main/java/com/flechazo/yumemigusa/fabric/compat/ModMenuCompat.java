package com.flechazo.yumemigusa.fabric.compat;

import cc.sighs.oelib.config.ui.screen.ConfigScreen;
import com.flechazo.yumemigusa.Yumemigusa;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuCompat implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new ConfigScreen(parent, Yumemigusa.MOD_ID);
    }
}
