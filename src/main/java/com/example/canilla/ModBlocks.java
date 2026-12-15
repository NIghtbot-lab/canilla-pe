package com.example.canilla;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    public static final Block PIPE = register("pipe", PipeBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F, 6.0F).requiresCorrectToolForDrops());

    public static final Block FAUCET = register("faucet", FaucetBlock::new,
            BlockBehaviour.Properties.of().strength(1.5F).noOcclusion());

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
                                                BlockBehaviour.Properties props) {
        Identifier id = Identifier.fromNamespaceAndPath(CanillaMod.MOD_ID, name);

        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        T block = factory.apply(props.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    /** Fuerza la carga de la clase (y con ella el registro de bloques). */
    public static void init() {
    }

    private ModBlocks() {
    }
}
