package com.example.canilla;

import net.minecraft.world.level.block.Block;

/** Bloque de tubería: solo transporta la "conexión" al agua; la lógica vive en FaucetBlock. */
public class PipeBlock extends Block {
    public PipeBlock(Properties properties) {
        super(properties);
    }
}
