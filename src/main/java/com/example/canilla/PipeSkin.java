package com.example.canilla;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Apariencias de la tubería. Click derecho con el ítem indicado para cambiarla
 * (con el lingote de cobre vuelve a la tubería normal).
 */
public enum PipeSkin implements StringRepresentable {
    COPPER("copper", Items.COPPER_INGOT),
    STONE("stone", Items.STONE),
    COBBLESTONE("cobblestone", Items.COBBLESTONE),
    STONE_BRICKS("stone_bricks", Items.STONE_BRICKS),
    DEEPSLATE_BRICKS("deepslate_bricks", Items.DEEPSLATE_BRICKS),
    BRICKS("bricks", Items.BRICKS),
    SANDSTONE("sandstone", Items.SANDSTONE),
    OAK_PLANKS("oak_planks", Items.OAK_PLANKS),
    SPRUCE_PLANKS("spruce_planks", Items.SPRUCE_PLANKS),
    BIRCH_PLANKS("birch_planks", Items.BIRCH_PLANKS),
    DARK_OAK_PLANKS("dark_oak_planks", Items.DARK_OAK_PLANKS),
    WHITE_CONCRETE("white_concrete", Items.WHITE_CONCRETE),
    ANDESITE("andesite", Items.ANDESITE),
    GRANITE("granite", Items.GRANITE),
    DIORITE("diorite", Items.DIORITE);

    private final String serializedName;
    private final Item item;

    PipeSkin(String serializedName, Item item) {
        this.serializedName = serializedName;
        this.item = item;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** Devuelve la apariencia asociada a un ítem, o null si no hay ninguna. */
    public static PipeSkin fromItem(Item item) {
        for (PipeSkin skin : values()) {
            if (skin.item == item) {
                return skin;
            }
        }
        return null;
    }
}
