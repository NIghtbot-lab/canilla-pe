package com.example.canilla;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Canilla con forma de gancho de trampa (tripwire hook).
 * FACING = hacia donde apunta el pico; el "respaldo" está del lado opuesto.
 */
public class FaucetBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Máximo de tuberías que se recorren buscando agua. */
    private static final int MAX_PIPES = 256;

    // Cajas (x1,y1,z1,x2,y2,z2) para FACING = NORTE. Deben coincidir con models/block/faucet.json
    private static final double[][] BOXES = {
            {6, 7, 14, 10, 11, 16},  // placa de montaje
            {7, 8, 5, 9, 10, 14},    // brazo
            {7, 4, 5, 9, 10, 7},     // pico hacia abajo
            {5, 10, 9, 11, 11, 11}   // manija
    };

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.NORTH, buildShape(0));
        SHAPES.put(Direction.EAST, buildShape(1));
        SHAPES.put(Direction.SOUTH, buildShape(2));
        SHAPES.put(Direction.WEST, buildShape(3));
    }

    private static VoxelShape buildShape(int quarterTurns) {
        VoxelShape shape = Shapes.empty();
        for (double[] box : BOXES) {
            double[] b = box.clone();
            for (int t = 0; t < quarterTurns; t++) {
                // giro de 90° horario sobre Y: (x, z) -> (16 - z, x)
                b = new double[]{16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]};
            }
            shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        return shape;
    }

    public FaucetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) {
            return null; // solo se coloca de costado, como un gancho de trampa
        }
        return defaultBlockState().setValue(FACING, face);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    // Balde vacío en mano -> balde de agua
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.BUCKET)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!hasWater(level, pos, state)) {
            player.sendSystemMessage(Component.translatable("message.canilla.no_water"));
            return InteractionResult.CONSUME;
        }
        ItemStack water = new ItemStack(Items.WATER_BUCKET);
        stack.shrink(1);
        if (stack.isEmpty()) {
            player.setItemInHand(hand, water);
        } else if (!player.getInventory().add(water)) {
            popResource(level, pos, water);
        }
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    // Mano vacía (o cualquier otro ítem) -> llena el caldero que esté justo debajo
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        boolean emptyCauldron = belowState.is(Blocks.CAULDRON);
        boolean notFullWater = belowState.is(Blocks.WATER_CAULDRON)
                && belowState.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL;
        if (!emptyCauldron && !notFullWater) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!hasWater(level, pos, state)) {
            player.sendSystemMessage(Component.translatable("message.canilla.no_water"));
            return InteractionResult.CONSUME;
        }
        level.setBlockAndUpdate(below, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL));
        level.playSound(null, below, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    // ---- Lógica de conexión por tuberías ----

    private static boolean hasWater(Level level, BlockPos faucetPos, BlockState state) {
        // Busca la conexión detrás de la canilla, atravesando hasta 2 bloques cualquiera
        // (por ejemplo una pared), para poder esconder las tuberías del otro lado.
        Direction backDir = state.getValue(FACING).getOpposite();
        BlockPos p = faucetPos.relative(backDir);
        for (int i = 0; i < 3; i++) {
            if (connectedToWater(level, p)) {
                return true;
            }
            if (level.getBlockState(p).isAir()) {
                return false;
            }
            p = p.relative(backDir);
        }
        return false;
    }

    private static boolean connectedToWater(Level level, BlockPos start) {
        if (isWaterSource(level, start)) {
            return true;
        }
        if (!level.getBlockState(start).is(ModBlocks.PIPE)) {
            return false;
        }
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() <= MAX_PIPES) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = current.relative(dir);
                if (seen.contains(next) || !level.hasChunkAt(next)) {
                    continue;
                }
                if (isWaterSource(level, next)) {
                    return true;
                }
                if (level.getBlockState(next).is(ModBlocks.PIPE)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return false;
    }

    private static boolean isWaterSource(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0;
    }
}
