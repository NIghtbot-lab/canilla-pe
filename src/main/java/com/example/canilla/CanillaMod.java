package com.example.canilla;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;

public class CanillaMod implements ModInitializer {
    public static final String MOD_ID = "canilla";

    @Override
    public void onInitialize() {
        ModBlocks.init();

        // Pestaña "Bloques funcionales" del creativo (y buscador)
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.accept(ModBlocks.FAUCET);
            output.accept(ModBlocks.PIPE);
        });
    }
}
