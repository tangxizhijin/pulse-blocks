package dev.pulseblocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.ticks.TickPriority;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.TRIGGERED;

final class PulseBlock extends DirectionalBlock {
    private final boolean breaks;

    PulseBlock(Properties properties, boolean breaks) {
        super(properties);
        this.breaks = breaks;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TRIGGERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TRIGGERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos,
                                   Block source, Orientation orientation, boolean moved) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(TRIGGERED)) return;
        if (powered) {
            level.scheduleTick(pos, this, 1, breaks ? TickPriority.EXTREMELY_HIGH : TickPriority.EXTREMELY_LOW);
        }
        level.setBlock(pos, state.setValue(TRIGGERED, powered), UPDATE_CLIENTS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Falling edges do not cancel an already scheduled pulse.
        Direction facing = state.getValue(FACING);
        BlockPos target = pos.relative(facing);
        if (breaks) {
            // The snapshot uses world destruction with drops and no hardness or tool check.
            if (!level.getBlockState(target).isAir()) level.destroyBlock(target, true);
        } else {
            Placement.fire(level, pos.relative(facing.getOpposite()), target, facing.getOpposite());
        }
    }
}
