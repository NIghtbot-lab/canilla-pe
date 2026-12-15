package com.example.canilla;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tubería. Con la apariencia COPPER se ve como una unión de caños;
 * con cualquier otra apariencia es un cubo completo que imita ese bloque (para esconderla en una pared).
 */
public class PipeBlock extends Block {
    public static final EnumProperty<PipeSkin> SKIN = EnumProperty.create("skin", PipeSkin.class);

    private static final VoxelShape CROSS = Shapes.or(
            Block.box(4, 4, 4, 12, 12, 12),
            Block.box(5, 5, 0, 11, 11, 16),
            Block.box(5, 0, 5, 11, 16, 11),
            Block.box(0, 5, 5, 16, 11, 11));

    public PipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SKIN, PipeSkin.COPPER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SKIN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SKIN) == PipeSkin.COPPER ? CROSS : Shapes.block();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        PipeSkin skin = PipeSkin.fromItem(stack.getItem());
        if (skin == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel && state.getValue(SKIN) != skin) {
            level.setBlockAndUpdate(pos, state.setValue(SKIN, skin));
        }
        return InteractionResult.SUCCESS;
    }
}
